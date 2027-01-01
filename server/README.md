# 溜达理论 (Wander Theory) Linux 轻量云同步服务端

零第三方依赖（仅需 Linux 自带 Python 3.8+），采用 **SQLite WAL 模式 + 按 SHA-256 哈希去重存储图片**，常驻内存仅约 **18–30 MB**（`systemd` 默认配置 `MemoryMax=128M` 上限）。

## 1. 一键部署

```bash
cd server
sudo bash install.sh          # 默认监听 0.0.0.0:8766（可传自定义端口如 sudo bash install.sh 9000）
```

> **重要**：在云服务器（阿里云 / 腾讯云 / 华为云等）控制台的 **安全组 / 防火墙** 中放行 **TCP `8766`** 入站端口，即可直接通过公网 IP 连接，无需域名与 Nginx。

## 2. 配置 QQ 邮箱 SMTP 授权码

1. 登录网页版 QQ 邮箱 → **设置** → **账号** → 向下滚动找到 **POP3/IMAP/SMTP/Exchange/CardDAV/CalDAV 服务**。
2. 开启 **POP3/SMTP 服务**（按提示用绑定的手机发短信验证），获取 **16 位授权码**（不是 QQ 登录密码）。
3. 编辑配置文件：

```bash
sudo nano /opt/wandertheory-server/config.env
```

填入你的 QQ 邮箱与 16 位授权码：

```env
SMTP_USER=123456789@qq.com
SMTP_PASS=abcdefghijklmnop
```

保存后重启服务：

```bash
sudo systemctl restart wandertheory-server
```

## 3. 验证与连接

```bash
curl http://你的公网IP:8766/health
```

在手机 App 中「设置 → 登录 / 注册账号」里，服务器地址直接填写 **`你的公网IP:8766`**（会自动识别为 `http://你的公网IP:8766`）即可注册登录并开启双向同步。

> 如后续希望挂到已有 HTTPS 域名下，也可以参考同目录的 [nginx.conf.example](nginx.conf.example)。

## 4. 常用运维命令

- 热更新代码（保留全部数据）：`sudo bash update.sh`
- 查看实时日志：`sudo journalctl -u wandertheory-server -f`
- 备份数据：直接备份 `/opt/wandertheory-server/data/` 目录（含 `wandertheory.db` 与 `uploads/`）。
