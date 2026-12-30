#!/usr/bin/env bash
# =============================================================
# ScriptWander 一键部署脚本（Ubuntu 22.04 / 24.04）
# 用法：解压部署包后，在部署包目录执行 sudo bash install.sh
# 可选环境变量：
#   ADMIN_INIT_PASSWORD=123456   管理员初始密码（仅首次初始化数据库时生效）
#   MAIL_SMTP_HOST / MAIL_SMTP_USERNAME / MAIL_SMTP_PASSWORD / MAIL_SMTP_FROM
#   FORCE_DB_INIT=1              强制重新导入 SQL（会清空业务数据！）
# =============================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_DIR="/opt/scriptwander"
WEB_DIR="/var/www/scriptwander"
SERVICE_NAME="scriptwander"
DB_NAME="scriptwander"
DB_USER="scriptwander"

if [ "$(id -u)" -ne 0 ]; then
  echo "请使用 root 运行：sudo bash install.sh"
  exit 1
fi

echo "==> [1/7] 安装 Java 17 / MySQL 8 / Nginx"
export DEBIAN_FRONTEND=noninteractive
apt-get update -y
apt-get install -y openjdk-17-jre mysql-server nginx curl ca-certificates

echo "==> [2/7] 启动 MySQL"
systemctl enable --now mysql

mkdir -p "$APP_DIR/data/uploads" "$APP_DIR/logs"

# 读取或生成服务器密钥（重复执行时沿用旧密码，避免后端连不上已有数据库）
if [ -f "$APP_DIR/.env" ]; then
  # shellcheck disable=SC1091
  set -a; . "$APP_DIR/.env"; set +a
fi
if [ -z "${DB_PASSWORD:-}" ]; then
  DB_PASSWORD="$(openssl rand -hex 12 2>/dev/null || echo "Sw$(date +%s)Db")"
fi
if [ -z "${JWT_SECRET:-}" ]; then
  JWT_SECRET="$(openssl rand -hex 32 2>/dev/null || echo "scriptwander-$(date +%s)-$(hostname)")"
fi
ADMIN_INIT_PASSWORD="${ADMIN_INIT_PASSWORD:-123456}"

echo "==> [3/7] 初始化数据库（已有数据时自动跳过）"
TABLE_COUNT="$(mysql -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='${DB_NAME}';" 2>/dev/null || echo 0)"
if [ "${TABLE_COUNT:-0}" = "0" ] || [ "${FORCE_DB_INIT:-0}" = "1" ]; then
  if [ "${FORCE_DB_INIT:-0}" = "1" ]; then
    echo "    FORCE_DB_INIT=1，将重新导入 SQL（业务数据会被覆盖）"
  fi
  for f in $(ls "$ROOT_DIR"/db/*.sql 2>/dev/null | sort); do
    echo "    导入 $(basename "$f")"
    mysql < "$f"
  done
else
  echo "    检测到数据库已有 ${TABLE_COUNT} 张表，跳过 SQL 导入"
fi

mysql <<SQL
CREATE USER IF NOT EXISTS '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
ALTER USER '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
CREATE USER IF NOT EXISTS '${DB_USER}'@'127.0.0.1' IDENTIFIED BY '${DB_PASSWORD}';
ALTER USER '${DB_USER}'@'127.0.0.1' IDENTIFIED BY '${DB_PASSWORD}';
GRANT ALL PRIVILEGES ON \`${DB_NAME}\`.* TO '${DB_USER}'@'localhost';
GRANT ALL PRIVILEGES ON \`${DB_NAME}\`.* TO '${DB_USER}'@'127.0.0.1';
FLUSH PRIVILEGES;
SQL

echo "==> [4/7] 部署后端与上传目录"
JAR_SRC=""
for candidate in "$ROOT_DIR/backend/app.jar" "$ROOT_DIR"/backend/target/*.jar; do
  if [ -f "$candidate" ] && [[ "$candidate" != *original* ]]; then
    JAR_SRC="$candidate"
    break
  fi
done
if [ -z "$JAR_SRC" ]; then
  echo "找不到后端 jar，请先运行 deploy/package.ps1 生成部署包"
  exit 1
fi
install -m 644 "$JAR_SRC" "$APP_DIR/app.jar"

if [ -d "$ROOT_DIR/uploads" ]; then
  cp -a "$ROOT_DIR/uploads/." "$APP_DIR/data/uploads/" 2>/dev/null || true
fi

cat > "$APP_DIR/.env" <<ENV
SPRING_PROFILES_ACTIVE=prod
DB_URL=jdbc:mysql://127.0.0.1:3306/${DB_NAME}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
DB_USERNAME=${DB_USER}
DB_PASSWORD=${DB_PASSWORD}
JWT_SECRET=${JWT_SECRET}
JWT_EXPIRE_MINUTES=120
ADMIN_INIT_USERNAME=admin
ADMIN_INIT_PASSWORD=${ADMIN_INIT_PASSWORD}
FILE_LOCAL_DIR=${APP_DIR}/data/uploads
FILE_URL_PREFIX=/api/uploads
PASSWORD_RESET_EXPOSE_CODE=false
MAIL_SMTP_HOST=${MAIL_SMTP_HOST:-}
MAIL_SMTP_PORT=${MAIL_SMTP_PORT:-465}
MAIL_SMTP_USERNAME=${MAIL_SMTP_USERNAME:-}
MAIL_SMTP_PASSWORD=${MAIL_SMTP_PASSWORD:-}
MAIL_SMTP_FROM=${MAIL_SMTP_FROM:-}
MAIL_SMTP_SSL=${MAIL_SMTP_SSL:-true}
MAIL_SMTP_STARTTLS=${MAIL_SMTP_STARTTLS:-false}
ENV
chmod 600 "$APP_DIR/.env"

echo "==> [5/7] 部署前端静态文件"
if [ ! -d "$ROOT_DIR/frontend/dist" ]; then
  echo "找不到 frontend/dist，请先运行 deploy/package.ps1 生成部署包"
  exit 1
fi
rm -rf "$WEB_DIR"
mkdir -p "$WEB_DIR"
cp -a "$ROOT_DIR/frontend/dist/." "$WEB_DIR/"

echo "==> [6/7] 配置 systemd 与 Nginx"
cat > "/etc/systemd/system/${SERVICE_NAME}.service" <<UNIT
[Unit]
Description=ScriptWander Spring Boot Backend
After=network.target mysql.service
Wants=mysql.service

[Service]
Type=simple
WorkingDirectory=${APP_DIR}
EnvironmentFile=${APP_DIR}/.env
ExecStart=/usr/bin/java -Xms128m -Xmx512m -jar ${APP_DIR}/app.jar
Restart=always
RestartSec=5
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
UNIT

cat > /etc/nginx/sites-available/scriptwander <<'NGINX'
server {
    listen 80 default_server;
    listen [::]:80 default_server;
    server_name _;

    client_max_body_size 30m;

    root /var/www/scriptwander;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_read_timeout 120s;
    }
}
NGINX
rm -f /etc/nginx/sites-enabled/default
ln -sf /etc/nginx/sites-available/scriptwander /etc/nginx/sites-enabled/scriptwander

systemctl daemon-reload
systemctl enable "$SERVICE_NAME"
systemctl restart "$SERVICE_NAME"
nginx -t
systemctl enable nginx
systemctl restart nginx

echo "==> [7/7] 等待后端启动"
BACKEND_OK=0
for i in $(seq 1 30); do
  CODE="$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8080/api/auth/me || true)"
  if [ "$CODE" = "401" ] || [ "$CODE" = "200" ]; then
    BACKEND_OK=1
    break
  fi
  sleep 2
done

PUBLIC_IP="$(curl -s --max-time 5 https://ifconfig.me || true)"
if [ -z "$PUBLIC_IP" ]; then
  PUBLIC_IP="$(hostname -I | awk '{print $1}')"
fi

echo ""
if [ "$BACKEND_OK" = "1" ]; then
  echo "✅ 部署成功！"
else
  echo "⚠️ 后端还未就绪，可执行 journalctl -u scriptwander -n 100 --no-pager 查看日志"
fi
echo "访问链接： http://${PUBLIC_IP}"
echo "后端日志： journalctl -u scriptwander -f"
echo "Nginx日志： tail -f /var/log/nginx/error.log"
echo "管理员账号： admin / ${ADMIN_INIT_PASSWORD}（如果数据库里已有管理员则沿用旧密码）"
echo "数据库配置保存在 ${APP_DIR}/.env，请勿泄露"