# ScriptWander 一键部署说明

## 零成本临时链接（不买服务器，10 秒）

如果只是明天演示要个免费链接，不用云服务器额度，直接在自己的电脑上：

1. 启动后端 8080 和前端 `npm run dev`（5173 保持运行）
2. 项目根目录执行：

```powershell
powershell -ExecutionPolicy Bypass -File deploy\free-tunnel.ps1
```

脚本会自动下载 cloudflared 并开启 Cloudflare 免费临时隧道，窗口里会输出类似 `https://xxxx.trycloudflare.com` 的链接，复制即可访问。

注意：电脑不能关机/休眠；窗口不能关；地址重启后会变化，且不需要注册账号、不花额度。

## 适合场景

一台 Ubuntu 22.04 / 24.04 云服务器（2 核 2G 即可），一条命令把前端、后端、MySQL、Nginx 全部装好，最终得到 `http://服务器公网IP` 链接。

## 免费额度怎么领

自己实名注册云账号后，在活动页领取免费试用/学生机：

- 腾讯云：轻量应用服务器新用户免费试用 / 学生优惠
- 阿里云：ECS 免费试用 / 高校学生优惠

购买时选 **Ubuntu 22.04 LTS**，记下公网 IP 和 root 密码；在控制台防火墙放行 **22 / 80** 端口。

## 三步部署

### 1. 本地打包（Windows PowerShell）

在项目根目录执行：

```powershell
powershell -ExecutionPolicy Bypass -File deploy\package.ps1
```

会生成 `scriptwander-deploy.tar.gz`（包含后端 jar、前端 dist、数据库 SQL、现有上传图片和安装脚本）。

### 2. 上传到服务器

```powershell
scp scriptwander-deploy.tar.gz root@你的服务器IP:/root/
```

### 3. 登录服务器一键安装

```powershell
ssh root@你的服务器IP
```

在服务器里执行：

```bash
tar -xzf /root/scriptwander-deploy.tar.gz -C /root
cd /root/scriptwander-deploy
sudo bash install.sh
```

等待脚本输出 `✅ 部署成功！访问链接： http://你的IP` 即可。

## 可选配置

在服务器执行 `install.sh` 前可以带上环境变量，例如配置好 QQ 邮箱真实发验证码：

```bash
sudo ADMIN_INIT_PASSWORD=你的管理员密码 \
  MAIL_SMTP_HOST=smtp.qq.com \
  MAIL_SMTP_PORT=465 \
  MAIL_SMTP_USERNAME=你的QQ邮箱@qq.com \
  MAIL_SMTP_PASSWORD=QQ邮箱授权码 \
  MAIL_SMTP_FROM=你的QQ邮箱@qq.com \
  bash install.sh
```

这些值会保存到 `/opt/scriptwander/.env`，之后修改它并执行 `sudo systemctl restart scriptwander` 即可生效。

## 日常维护

```bash
# 查看后端状态
systemctl status scriptwander
# 查看后端日志
journalctl -u scriptwander -f
# 重启后端
systemctl restart scriptwander
# 重启 Nginx
systemctl restart nginx
```

- 上传图片保存在 `/opt/scriptwander/data/uploads`
- 数据库账号密码在 `/opt/scriptwander/.env`
- 重新部署只需再次上传新包并执行 `sudo bash install.sh`；已有数据库和上传图片默认不会被清空
- 如确实要重置数据库（会清空业务数据）：`sudo FORCE_DB_INIT=1 bash install.sh`