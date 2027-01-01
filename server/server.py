#!/usr/bin/env python3
"""
Wander Theory (溜达理论) - Lightweight Cloud Auth & Two-Way Sync Server
Zero third-party dependencies (Python 3.8+ standard library + SQLite WAL).
Typical resident memory: ~18-30 MB.
"""

import email.utils
import hashlib
import hmac
import io
import json
import os
import re
import secrets
import smtplib
import sqlite3
import ssl
import sys
import threading
import time
import zipfile
from email.header import Header
from email.mime.text import MIMEText
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlparse

APP_VERSION = "1.0.0"
EMAIL_RE = re.compile(r"^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$")
SHA256_RE = re.compile(r"^[0-9a-f]{64}$")

# Configuration loaded from environment / config.env
DATA_DIR = Path(os.environ.get("WT_DATA_DIR", "./data")).resolve()
UPLOAD_DIR = DATA_DIR / "uploads"
DB_PATH = DATA_DIR / "wandertheory.db"
HOST = os.environ.get("WT_HOST", "127.0.0.1")
PORT = int(os.environ.get("WT_PORT", "8766"))

SMTP_HOST = os.environ.get("SMTP_HOST", "smtp.qq.com")
SMTP_PORT = int(os.environ.get("SMTP_PORT", "465"))
SMTP_USER = os.environ.get("SMTP_USER", "").strip()
SMTP_PASS = os.environ.get("SMTP_PASS", "").strip()
SMTP_FROM_NAME = os.environ.get("SMTP_FROM_NAME", "溜达理论 Wander Theory")
SMTP_DEBUG_LOG_OTP = os.environ.get("SMTP_DEBUG_LOG_OTP", "0") == "1"

OTP_TTL_SECONDS = 300          # 5 minutes
OTP_COOLDOWN_SECONDS = 60      # 1 email per 60s
OTP_MAX_ATTEMPTS = 5
TOKEN_TTL_SECONDS = 60 * 60 * 24 * 60  # 60 days
MAX_IMAGE_BYTES = 15 * 1024 * 1024     # 15 MB per image
MAX_JSON_BYTES = 10 * 1024 * 1024      # 10 MB per JSON request

DB_LOCK = threading.Lock()
IP_OTP_HITS = {}  # ip -> [timestamps]


def now_ms() -> int:
    return int(time.time() * 1000)


def get_db() -> sqlite3.Connection:
    conn = sqlite3.connect(str(DB_PATH), timeout=30.0, check_same_thread=False)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA journal_mode=WAL;")
    conn.execute("PRAGMA synchronous=NORMAL;")
    conn.execute("PRAGMA foreign_keys=ON;")
    return conn


def init_storage():
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    UPLOAD_DIR.mkdir(parents=True, exist_ok=True)
    with DB_LOCK:
        conn = get_db()
        try:
            conn.executescript(
                """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    email TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    created_at INTEGER NOT NULL,
                    updated_at INTEGER NOT NULL
                );

                CREATE TABLE IF NOT EXISTS sessions (
                    token_hash TEXT PRIMARY KEY,
                    user_id INTEGER NOT NULL,
                    created_at INTEGER NOT NULL,
                    expires_at INTEGER NOT NULL,
                    FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
                );

                CREATE TABLE IF NOT EXISTS otp_codes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    email TEXT NOT NULL,
                    purpose TEXT NOT NULL,
                    code_hash TEXT NOT NULL,
                    expires_at INTEGER NOT NULL,
                    attempts INTEGER NOT NULL DEFAULT 0,
                    used INTEGER NOT NULL DEFAULT 0,
                    created_at INTEGER NOT NULL
                );
                CREATE INDEX IF NOT EXISTS idx_otp_email_purpose ON otp_codes(email, purpose, created_at DESC);

                CREATE TABLE IF NOT EXISTS user_sync_state (
                    user_id INTEGER PRIMARY KEY,
                    current_seq INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
                );

                CREATE TABLE IF NOT EXISTS plans (
                    user_id INTEGER NOT NULL,
                    plan_id TEXT NOT NULL,
                    payload_json TEXT NOT NULL,
                    updated_at INTEGER NOT NULL,
                    deleted_at INTEGER,
                    server_seq INTEGER NOT NULL,
                    PRIMARY KEY (user_id, plan_id),
                    FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
                );
                CREATE INDEX IF NOT EXISTS idx_plans_user_seq ON plans(user_id, server_seq);
                """
            )
            conn.commit()
        finally:
            conn.close()


def hash_password(password: str) -> str:
    salt = secrets.token_bytes(16)
    dk = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt, 200_000)
    return f"pbkdf2_sha256$200000${salt.hex()}${dk.hex()}"


def verify_password(password: str, stored: str) -> bool:
    try:
        algo, iters_s, salt_hex, dk_hex = stored.split("$", 3)
        if algo != "pbkdf2_sha256":
            return False
        dk = hashlib.pbkdf2_hmac(
            "sha256", password.encode("utf-8"), bytes.fromhex(salt_hex), int(iters_s)
        )
        return hmac.compare_digest(dk.hex(), dk_hex)
    except Exception:
        return False


def hash_token(raw: str) -> str:
    return hashlib.sha256(raw.encode("utf-8")).hexdigest()


def send_otp_email(recipient: str, code: str, purpose: str):
    if not SMTP_USER or not SMTP_PASS:
        if SMTP_DEBUG_LOG_OTP:
            print(f"[DEBUG OTP] to={recipient} purpose={purpose} code={code}", flush=True)
            return
        raise RuntimeError("SMTP_USER / SMTP_PASS is not configured on server")

    purpose_label = {
        "register": "注册账号 / Registration",
        "login": "登录验证 / Sign In",
        "reset": "重置密码 / Password Reset",
    }.get(purpose, "邮箱验证 / Verification")

    body = (
        f"你好！\n\n"
        f"你正在「溜达理论 · Wander Theory」进行 {purpose_label}。\n"
        f"本次邮箱验证码为：{code}\n\n"
        f"验证码 5 分钟内有效，请勿泄露给他人。\n"
        f"如非本人操作，请忽略此邮件。\n\n"
        f"—— 溜达理论 · Wander Theory"
    )

    msg = MIMEText(body, "plain", "utf-8")
    msg["From"] = email.utils.formataddr((str(Header(SMTP_FROM_NAME, "utf-8")), SMTP_USER))
    msg["To"] = recipient
    msg["Subject"] = Header(f"【溜达理论】邮箱验证码：{code}", "utf-8")

    context = ssl.create_default_context()
    with smtplib.SMTP_SSL(SMTP_HOST, SMTP_PORT, context=context, timeout=15) as server:
        server.login(SMTP_USER, SMTP_PASS)
        server.sendmail(SMTP_USER, [recipient], msg.as_string())


def verify_and_consume_otp(conn: sqlite3.Connection, user_email: str, purpose: str, code: str):
    row = conn.execute(
        """
        SELECT id, code_hash, expires_at, attempts, used
        FROM otp_codes
        WHERE email = ? AND purpose = ?
        ORDER BY created_at DESC LIMIT 1
        """,
        (user_email, purpose),
    ).fetchone()
    if not row:
        return False, "请先获取邮箱验证码"
    if row["used"]:
        return False, "验证码已使用，请重新获取"
    if int(time.time()) > row["expires_at"]:
        return False, "验证码已过期，请重新获取"
    if row["attempts"] >= OTP_MAX_ATTEMPTS:
        return False, "验证失败次数过多，请重新获取验证码"

    if not hmac.compare_digest(row["code_hash"], hash_token(f"{user_email}:{purpose}:{code}")):
        conn.execute("UPDATE otp_codes SET attempts = attempts + 1 WHERE id = ?", (row["id"],))
        conn.commit()
        return False, "验证码错误"

    conn.execute("UPDATE otp_codes SET used = 1 WHERE id = ?", (row["id"],))
    conn.commit()
    return True, ""


def create_session(conn: sqlite3.Connection, user_id: int) -> str:
    raw_token = secrets.token_urlsafe(36)
    now_s = int(time.time())
    conn.execute(
        "INSERT INTO sessions(token_hash, user_id, created_at, expires_at) VALUES (?, ?, ?, ?)",
        (hash_token(raw_token), user_id, now_s, now_s + TOKEN_TTL_SECONDS),
    )
    conn.execute(
        "INSERT OR IGNORE INTO user_sync_state(user_id, current_seq) VALUES (?, 0)",
        (user_id,),
    )
    conn.commit()
    return raw_token


def user_upload_dir(user_id: int) -> Path:
    d = UPLOAD_DIR / str(user_id)
    d.mkdir(parents=True, exist_ok=True)
    return d


def find_user_image_path(user_id: int, sha: str) -> Path:
    d = user_upload_dir(user_id)
    for ext in ("jpg", "jpeg", "png", "webp", "bin"):
        p = d / f"{sha}.{ext}"
        if p.exists():
            return p
    return d / f"{sha}.jpg"


class WanderHandler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):
        sys.stdout.write(f"[{time.strftime('%Y-%m-%d %H:%M:%S')}] {self.address_string()} {fmt % args}\n")
        sys.stdout.flush()

    def _send_json(self, status: int, data: dict):
        body = json.dumps(data, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Headers", "Authorization, Content-Type")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, PUT, OPTIONS")
        self.end_headers()
        self.wfile.write(body)

    def _read_json(self):
        length = int(self.headers.get("Content-Length", "0"))
        if length <= 0:
            return {}
        if length > MAX_JSON_BYTES:
            raise ValueError("Payload too large")
        raw = self.rfile.read(length)
        return json.loads(raw.decode("utf-8"))

    def _authenticate(self):
        auth = self.headers.get("Authorization", "")
        if not auth.startswith("Bearer "):
            return None
        token = auth[7:].strip()
        if not token:
            return None
        t_hash = hash_token(token)
        now_s = int(time.time())
        with DB_LOCK:
            conn = get_db()
            try:
                row = conn.execute(
                    """
                    SELECT u.id, u.email, s.expires_at
                    FROM sessions s JOIN users u ON u.id = s.user_id
                    WHERE s.token_hash = ?
                    """,
                    (t_hash,),
                ).fetchone()
                if not row or row["expires_at"] < now_s:
                    return None
                return {"id": row["id"], "email": row["email"], "token_hash": t_hash}
            finally:
                conn.close()

    def _check_ip_rate_limit(self) -> bool:
        ip = self.headers.get("X-Real-IP") or self.headers.get("X-Forwarded-For", "").split(",")[0].strip() or self.client_address[0]
        now_s = time.time()
        hits = [t for t in IP_OTP_HITS.get(ip, []) if now_s - t < 3600]
        if len(hits) >= 20:
            IP_OTP_HITS[ip] = hits
            return False
        hits.append(now_s)
        IP_OTP_HITS[ip] = hits
        return True

    def do_OPTIONS(self):
        self.send_response(204)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Headers", "Authorization, Content-Type")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, PUT, OPTIONS")
        self.send_header("Content-Length", "0")
        self.end_headers()

    def do_GET(self):
        path = urlparse(self.path).path

        if path == "/health":
            self._send_json(200, {"ok": True, "service": "wander-theory-sync", "version": APP_VERSION})
            return

        if path == "/api/auth/me":
            user = self._authenticate()
            if not user:
                self._send_json(401, {"error": "Unauthorized"})
                return
            with DB_LOCK:
                conn = get_db()
                try:
                    count_row = conn.execute(
                        "SELECT COUNT(*) AS cnt FROM plans WHERE user_id = ? AND deleted_at IS NULL",
                        (user["id"],),
                    ).fetchone()
                    seq_row = conn.execute(
                        "SELECT current_seq FROM user_sync_state WHERE user_id = ?",
                        (user["id"],),
                    ).fetchone()
                finally:
                    conn.close()
            self._send_json(
                200,
                {
                    "ok": True,
                    "email": user["email"],
                    "planCount": count_row["cnt"] if count_row else 0,
                    "latestSeq": seq_row["current_seq"] if seq_row else 0,
                },
            )
            return

        if path.startswith("/api/images/"):
            user = self._authenticate()
            if not user:
                self._send_json(401, {"error": "Unauthorized"})
                return
            sha = path[len("/api/images/"):].split(".")[0].lower()
            if not SHA256_RE.match(sha):
                self._send_json(400, {"error": "Invalid image hash"})
                return
            img_path = find_user_image_path(user["id"], sha)
            if not img_path.exists():
                self._send_json(404, {"error": "Image not found"})
                return
            data = img_path.read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", "application/octet-stream")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)
            return

        if path == "/api/export.zip":
            user = self._authenticate()
            if not user:
                self._send_json(401, {"error": "Unauthorized"})
                return
            with DB_LOCK:
                conn = get_db()
                try:
                    rows = conn.execute(
                        "SELECT payload_json FROM plans WHERE user_id = ? AND deleted_at IS NULL ORDER BY updated_at DESC",
                        (user["id"],),
                    ).fetchall()
                finally:
                    conn.close()

            plans = [json.loads(r["payload_json"]) for r in rows]
            archive_obj = {
                "format": "wander-theory-archive",
                "version": 1,
                "type": "cloud_export",
                "exportedAt": now_ms(),
                "email": user["email"],
                "plans": plans,
            }
            buf = io.BytesIO()
            with zipfile.ZipFile(buf, "w", compression=zipfile.ZIP_DEFLATED) as zf:
                zf.writestr("plans.json", json.dumps(archive_obj, ensure_ascii=False, indent=2))
                written = set()
                for plan in plans:
                    for fname in plan.get("imageFiles", []):
                        leaf = fname.rsplit("/", 1)[-1]
                        if not leaf or leaf in written:
                            continue
                        sha = leaf.split(".")[0].lower()
                        if SHA256_RE.match(sha):
                            p = find_user_image_path(user["id"], sha)
                            if p.exists():
                                zf.writestr(f"images/{leaf}", p.read_bytes())
                                written.add(leaf)
            zip_bytes = buf.getvalue()
            self.send_response(200)
            self.send_header("Content-Type", "application/zip")
            self.send_header("Content-Disposition", 'attachment; filename="WanderTheory_CloudExport.zip"')
            self.send_header("Content-Length", str(len(zip_bytes)))
            self.end_headers()
            self.wfile.write(zip_bytes)
            return

        self._send_json(404, {"error": "Not found"})

    def do_PUT(self):
        path = urlparse(self.path).path
        if path.startswith("/api/images/"):
            user = self._authenticate()
            if not user:
                self._send_json(401, {"error": "Unauthorized"})
                return
            leaf = path[len("/api/images/"):].lower()
            parts = leaf.split(".")
            sha = parts[0]
            ext = parts[1] if len(parts) > 1 and parts[1] in ("jpg", "jpeg", "png", "webp") else "jpg"
            if not SHA256_RE.match(sha):
                self._send_json(400, {"error": "Invalid image hash"})
                return
            length = int(self.headers.get("Content-Length", "0"))
            if length <= 0 or length > MAX_IMAGE_BYTES:
                self._send_json(400, {"error": "Invalid image size"})
                return
            raw = self.rfile.read(length)
            actual_sha = hashlib.sha256(raw).hexdigest()
            if actual_sha != sha:
                self._send_json(400, {"error": "SHA-256 checksum mismatch"})
                return
            dest = user_upload_dir(user["id"]) / f"{sha}.{ext}"
            if not dest.exists():
                dest.write_bytes(raw)
            self._send_json(200, {"ok": True, "hash": sha, "size": len(raw)})
            return

        self._send_json(404, {"error": "Not found"})

    def do_POST(self):
        path = urlparse(self.path).path
        try:
            body = self._read_json()
        except Exception as e:
            self._send_json(400, {"error": f"Invalid JSON: {e}"})
            return

        if path == "/api/auth/send-code":
            user_email = str(body.get("email", "")).strip().lower()
            purpose = str(body.get("purpose", "login")).strip().lower()
            if not EMAIL_RE.match(user_email):
                self._send_json(400, {"error": "邮箱格式不正确"})
                return
            if purpose not in ("register", "login", "reset"):
                self._send_json(400, {"error": "Invalid purpose"})
                return
            if not self._check_ip_rate_limit():
                self._send_json(429, {"error": "请求过于频繁，请稍后再试"})
                return

            now_s = int(time.time())
            with DB_LOCK:
                conn = get_db()
                try:
                    existing_user = conn.execute("SELECT id FROM users WHERE email = ?", (user_email,)).fetchone()
                    if purpose == "register" and existing_user:
                        self._send_json(409, {"error": "该邮箱已注册，请直接登录"})
                        return
                    if purpose in ("login", "reset") and not existing_user:
                        self._send_json(404, {"error": "该邮箱尚未注册，请先注册"})
                        return

                    recent = conn.execute(
                        "SELECT created_at FROM otp_codes WHERE email = ? ORDER BY created_at DESC LIMIT 1",
                        (user_email,),
                    ).fetchone()
                    if recent and (now_s - recent["created_at"]) < OTP_COOLDOWN_SECONDS:
                        remain = OTP_COOLDOWN_SECONDS - (now_s - recent["created_at"])
                        self._send_json(429, {"error": f"请等待 {remain} 秒后再重新发送"})
                        return

                    code = f"{secrets.randbelow(1_000_000):06d}"
                    try:
                        send_otp_email(user_email, code, purpose)
                    except Exception as e:
                        self._send_json(500, {"error": f"邮件发送失败: {e}"})
                        return

                    conn.execute(
                        """
                        INSERT INTO otp_codes(email, purpose, code_hash, expires_at, created_at)
                        VALUES (?, ?, ?, ?, ?)
                        """,
                        (
                            user_email,
                            purpose,
                            hash_token(f"{user_email}:{purpose}:{code}"),
                            now_s + OTP_TTL_SECONDS,
                            now_s,
                        ),
                    )
                    conn.commit()
                finally:
                    conn.close()

            self._send_json(200, {"ok": True, "expiresIn": OTP_TTL_SECONDS})
            return

        if path == "/api/auth/register":
            user_email = str(body.get("email", "")).strip().lower()
            code = str(body.get("code", "")).strip()
            password = str(body.get("password", ""))
            if not EMAIL_RE.match(user_email):
                self._send_json(400, {"error": "邮箱格式不正确"})
                return
            if len(password) < 6:
                self._send_json(400, {"error": "密码至少需要 6 位"})
                return

            with DB_LOCK:
                conn = get_db()
                try:
                    if conn.execute("SELECT id FROM users WHERE email = ?", (user_email,)).fetchone():
                        self._send_json(409, {"error": "该邮箱已注册"})
                        return
                    ok, msg = verify_and_consume_otp(conn, user_email, "register", code)
                    if not ok:
                        self._send_json(400, {"error": msg})
                        return
                    ts = now_ms()
                    cur = conn.execute(
                        "INSERT INTO users(email, password_hash, created_at, updated_at) VALUES (?, ?, ?, ?)",
                        (user_email, hash_password(password), ts, ts),
                    )
                    user_id = cur.lastrowid
                    token = create_session(conn, user_id)
                finally:
                    conn.close()

            self._send_json(200, {"ok": True, "email": user_email, "token": token})
            return

        if path == "/api/auth/login-password":
            user_email = str(body.get("email", "")).strip().lower()
            password = str(body.get("password", ""))
            with DB_LOCK:
                conn = get_db()
                try:
                    row = conn.execute(
                        "SELECT id, password_hash FROM users WHERE email = ?", (user_email,)
                    ).fetchone()
                    if not row or not verify_password(password, row["password_hash"]):
                        self._send_json(401, {"error": "邮箱或密码错误"})
                        return
                    token = create_session(conn, row["id"])
                finally:
                    conn.close()
            self._send_json(200, {"ok": True, "email": user_email, "token": token})
            return

        if path == "/api/auth/login-code":
            user_email = str(body.get("email", "")).strip().lower()
            code = str(body.get("code", "")).strip()
            with DB_LOCK:
                conn = get_db()
                try:
                    row = conn.execute("SELECT id FROM users WHERE email = ?", (user_email,)).fetchone()
                    if not row:
                        self._send_json(404, {"error": "该邮箱尚未注册"})
                        return
                    ok, msg = verify_and_consume_otp(conn, user_email, "login", code)
                    if not ok:
                        self._send_json(400, {"error": msg})
                        return
                    token = create_session(conn, row["id"])
                finally:
                    conn.close()
            self._send_json(200, {"ok": True, "email": user_email, "token": token})
            return

        if path == "/api/auth/reset-password":
            user_email = str(body.get("email", "")).strip().lower()
            code = str(body.get("code", "")).strip()
            new_password = str(body.get("password", ""))
            if len(new_password) < 6:
                self._send_json(400, {"error": "新密码至少需要 6 位"})
                return
            with DB_LOCK:
                conn = get_db()
                try:
                    row = conn.execute("SELECT id FROM users WHERE email = ?", (user_email,)).fetchone()
                    if not row:
                        self._send_json(404, {"error": "该邮箱尚未注册"})
                        return
                    ok, msg = verify_and_consume_otp(conn, user_email, "reset", code)
                    if not ok:
                        self._send_json(400, {"error": msg})
                        return
                    conn.execute(
                        "UPDATE users SET password_hash = ?, updated_at = ? WHERE id = ?",
                        (hash_password(new_password), now_ms(), row["id"]),
                    )
                    # Revoke old sessions and issue a fresh one
                    conn.execute("DELETE FROM sessions WHERE user_id = ?", (row["id"],))
                    token = create_session(conn, row["id"])
                finally:
                    conn.close()
            self._send_json(200, {"ok": True, "email": user_email, "token": token})
            return

        if path == "/api/auth/logout":
            user = self._authenticate()
            if user:
                with DB_LOCK:
                    conn = get_db()
                    try:
                        conn.execute("DELETE FROM sessions WHERE token_hash = ?", (user["token_hash"],))
                        conn.commit()
                    finally:
                        conn.close()
            self._send_json(200, {"ok": True})
            return

        if path == "/api/images/check":
            user = self._authenticate()
            if not user:
                self._send_json(401, {"error": "Unauthorized"})
                return
            hashes = body.get("hashes", [])
            missing = []
            for h in hashes:
                sha = str(h).split(".")[0].lower()
                if SHA256_RE.match(sha) and not find_user_image_path(user["id"], sha).exists():
                    missing.append(sha)
            self._send_json(200, {"ok": True, "missing": missing})
            return

        if path == "/api/sync":
            user = self._authenticate()
            if not user:
                self._send_json(401, {"error": "Unauthorized"})
                return
            last_sync_seq = int(body.get("lastSyncSeq", 0))
            incoming_changes = body.get("changes", [])
            if not isinstance(incoming_changes, list):
                self._send_json(400, {"error": "changes must be a list"})
                return

            with DB_LOCK:
                conn = get_db()
                try:
                    conn.execute(
                        "INSERT OR IGNORE INTO user_sync_state(user_id, current_seq) VALUES (?, 0)",
                        (user["id"],),
                    )
                    cur_seq = conn.execute(
                        "SELECT current_seq FROM user_sync_state WHERE user_id = ?",
                        (user["id"],),
                    ).fetchone()["current_seq"]

                    # Merge incoming changes with Last-Write-Wins (updatedAt)
                    for item in incoming_changes:
                        plan_id = str(item.get("id", "")).strip()
                        if not plan_id:
                            continue
                        inc_updated = int(item.get("updatedAt", now_ms()))
                        inc_deleted = item.get("deletedAt")
                        inc_deleted_int = int(inc_deleted) if inc_deleted is not None else None

                        existing = conn.execute(
                            "SELECT updated_at FROM plans WHERE user_id = ? AND plan_id = ?",
                            (user["id"], plan_id),
                        ).fetchone()

                        if existing is None or inc_updated >= existing["updated_at"]:
                            cur_seq += 1
                            payload_str = json.dumps(item, ensure_ascii=False)
                            conn.execute(
                                """
                                INSERT INTO plans(user_id, plan_id, payload_json, updated_at, deleted_at, server_seq)
                                VALUES (?, ?, ?, ?, ?, ?)
                                ON CONFLICT(user_id, plan_id) DO UPDATE SET
                                    payload_json = excluded.payload_json,
                                    updated_at = excluded.updated_at,
                                    deleted_at = excluded.deleted_at,
                                    server_seq = excluded.server_seq
                                """,
                                (user["id"], plan_id, payload_str, inc_updated, inc_deleted_int, cur_seq),
                            )

                    conn.execute(
                        "UPDATE user_sync_state SET current_seq = ? WHERE user_id = ?",
                        (cur_seq, user["id"]),
                    )

                    # Pull all changes newer than client's lastSyncSeq
                    rows = conn.execute(
                        """
                        SELECT payload_json, server_seq
                        FROM plans
                        WHERE user_id = ? AND server_seq > ?
                        ORDER BY server_seq ASC
                        """,
                        (user["id"], last_sync_seq),
                    ).fetchall()
                    conn.commit()
                finally:
                    conn.close()

            remote_changes = [json.loads(r["payload_json"]) for r in rows]
            self._send_json(
                200,
                {
                    "ok": True,
                    "latestSeq": cur_seq,
                    "changes": remote_changes,
                },
            )
            return

        self._send_json(404, {"error": "Not found"})


def main():
    init_storage()
    server = ThreadingHTTPServer((HOST, PORT), WanderHandler)
    print(f"Wander Theory Sync Server v{APP_VERSION} listening on http://{HOST}:{PORT}", flush=True)
    print(f"Data directory: {DATA_DIR}", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("Shutting down...", flush=True)
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
