#!/usr/bin/env bash
set -euo pipefail

INSTALL_DIR="/opt/wandertheory-server"
SERVICE_NAME="wandertheory-server"

cp -f server.py "$INSTALL_DIR/server.py"
chmod +x "$INSTALL_DIR/server.py"
systemctl restart "${SERVICE_NAME}"
sleep 1
systemctl status "${SERVICE_NAME}" --no-pager -l | head -n 15
