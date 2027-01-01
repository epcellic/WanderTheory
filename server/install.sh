#!/usr/bin/env bash
set -euo pipefail

INSTALL_DIR="/opt/wandertheory-server"
SERVICE_NAME="wandertheory-server"
PORT="${1:-8766}"

echo "[1/4] Creating directory $INSTALL_DIR ..."
mkdir -p "$INSTALL_DIR/data"
cp -f server.py "$INSTALL_DIR/server.py"
chmod +x "$INSTALL_DIR/server.py"

if [ ! -f "$INSTALL_DIR/config.env" ]; then
    cp -f config.env.example "$INSTALL_DIR/config.env"
    sed -i "s/^WT_PORT=.*/WT_PORT=${PORT}/" "$INSTALL_DIR/config.env"
    chmod 600 "$INSTALL_DIR/config.env"
    echo "[!] Created $INSTALL_DIR/config.env - please edit SMTP_USER and SMTP_PASS!"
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
echo "Done! Next step: edit $INSTALL_DIR/config.env with your QQ SMTP auth code, then run:"
echo "  sudo systemctl restart ${SERVICE_NAME}"
