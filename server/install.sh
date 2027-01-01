#!/usr/bin/env bash
set -euo pipefail

INSTALL_DIR="/opt/wandertheory-server"
SERVICE_NAME="wandertheory-server"
PORT="${1:-8766}"

echo "[1/4] Creating directory $INSTALL_DIR ..."
mkdir -p "$INSTALL_DIR/data"
cp -f server.py "$INSTALL_DIR/server.py"
chmod +x "$INSTALL_DIR/server.py"

if [ -f "config.env" ]; then
    cp -f config.env "$INSTALL_DIR/config.env"
    sed -i "s/^WT_PORT=.*/WT_PORT=${PORT}/" "$INSTALL_DIR/config.env"
    chmod 600 "$INSTALL_DIR/config.env"
    echo "[OK] Installed local config.env -> $INSTALL_DIR/config.env"
elif [ ! -f "$INSTALL_DIR/config.env" ]; then
    cp -f config.env.example "$INSTALL_DIR/config.env"
    sed -i "s/^WT_PORT=.*/WT_PORT=${PORT}/" "$INSTALL_DIR/config.env"
    chmod 600 "$INSTALL_DIR/config.env"
    echo "[!] Created $INSTALL_DIR/config.env from example - please edit SMTP_USER and SMTP_PASS!"
fi

echo "[2/4] Writing systemd unit /etc/systemd/system/${SERVICE_NAME}.service ..."
cat >/etc/systemd/system/${SERVICE_NAME}.service <<EOF
[Unit]
Description=Wander Theory Offline-First Cloud Sync Server
After=network.target

[Service]
Type=simple
WorkingDirectory=${INSTALL_DIR}
EnvironmentFile=${INSTALL_DIR}/config.env
ExecStart=/usr/bin/python3 ${INSTALL_DIR}/server.py
Restart=always
RestartSec=3
MemoryMax=128M

[Install]
WantedBy=multi-user.target
EOF

echo "[3/4] Enabling and starting service ..."
systemctl daemon-reload
systemctl enable --now "${SERVICE_NAME}"

echo "[4/4] Health check:"
sleep 1
curl -s "http://127.0.0.1:${PORT}/health" || true
echo ""

if grep -q "你的QQ号@qq.com\|your_qq_number@qq.com" "$INSTALL_DIR/config.env"; then
    echo "[!] Reminder: edit SMTP_USER in $INSTALL_DIR/config.env to your QQ email, then run:"
    echo "    sudo systemctl restart ${SERVICE_NAME}"
else
    echo "[OK] Wander Theory Sync Server is ready on port ${PORT}!"
fi
