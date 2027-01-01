# 溜达理论 (Wander Theory) Linux 轻量云同步服务端

零第三方依赖（仅需 Linux 自带 Python 3.8+），采用 **SQLite WAL 模式 + 按 SHA-256 哈希去重存储图片**，常驻内存仅约 **18–30 MB**（`systemd` 默认配置 `MemoryMax=128M` 上限）。

## 1. 一键部署

```bash
cd server
sudo bash install.sh          # 默认监听 127.0.0.1:8766
```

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

## 3. 挂载到已有的 HTTPS 域名

参考 [nginx.conf.example](nginx.conf.example)，在你已有的 HTTPS Nginx 配置里加入一段 `location /wander/` 反向代理即可（记得设置 `client_max_body_size 20M;` 以支持高分辨率参考图上传）：

```bash
sudo nginx -t && sudo systemctl reload nginx
curl https://你的域名/wander/health
```

在 App 中「设置 → 登录 / 注册账号」里填入服务器地址：`https://你的域名/wander` 即可使用。

## 4. 常用运维命令

- 热更新代码（保留全部数据）：`sudo bash update.sh`
- 查看实时日志：`sudo journalctl -u wandertheory-server -f`
- 备份数据：直接备份 `/opt/wandertheory-server/data/` 目录（含 `wandertheory.db` 与 `uploads/`）。
