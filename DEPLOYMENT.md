# Cloudflare Stream Admin 프로덕션 배포 가이드

## 도메인 구성
- **단일 도메인**: https://stream.bgfoo.com
  - `/` - 프론트엔드 (정적 파일)
  - `/api/*` - 백엔드 API (프록시)
  - `/webhook/*` - Cloudflare Webhook (프록시)

## 1. 서버 준비

### 필수 요구사항
- Python 3.8 이상
- Node.js 18 이상
- Nginx (리버스 프록시용)

## 2. 환경 변수 설정

### 루트 디렉토리에 `.env` 파일 생성
```bash
cp .env.example .env
```

`.env` 파일 내용 수정:
```bash
CLOUDFLARE_ACCOUNT_ID=your_actual_account_id
CLOUDFLARE_API_TOKEN=your_actual_api_token
CF_STREAM_WEBHOOK_SECRET=your_actual_webhook_secret

FLASK_ENV=production
FLASK_DEBUG=False
HOST=0.0.0.0
PORT=5000
```

## 3. 백엔드 배포

```bash
# 가상환경 생성 및 활성화
python3 -m venv .venv
source .venv/bin/activate

# 의존성 설치
pip install -r backend/requirements.txt

# 백엔드 시작 (스크립트 사용)
chmod +x start-backend.sh
./start-backend.sh
```

또는 수동으로:
```bash
cd backend
gunicorn -w 4 -b 0.0.0.0:5000 app:app
```

## 4. 프론트엔드 배포

```bash
# 프론트엔드 빌드 및 시작
chmod +x start-frontend.sh
./start-frontend.sh
```

또는 수동으로:
```bash
cd frontend
npm install
npm run build

# 정적 파일 서빙
npx serve -s dist -l 3000
```

## 5. Nginx 설정

### `/etc/nginx/sites-available/stream.bgfoo.com` 생성

```nginx
# 프론트엔드 - stream.bgfoo.com
server {
    listen 80;
    server_name stream.bgfoo.com;

    # HTTPS로 리다이렉트
    return 301 https://$server_name$request_uri;
}

server {
    listen 443 ssl http2;
    server_name stream.bgfoo.com;

    # SSL 인증서 (Let's Encrypt 등)
    ssl_certificate /etc/letsencrypt/live/stream.bgfoo.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/stream.bgfoo.com/privkey.pem;

    # 프론트엔드 정적 파일
    location / {
        proxy_pass http://localhost:3000;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection 'upgrade';
        proxy_set_header Host $host;
        proxy_cache_bypass $http_upgrade;
    }
}

# DEPLOYMENT.md는 더 이상 최신 아키텍처를 반영하지 않습니다.
# 최신 배포 방식은 nginx.conf.example과 README.md를 참조하세요.

## 6. SSL 인증서 설정 (Let's Encrypt)

```bash
sudo apt install certbot python3-certbot-nginx

# 도메인 인증서
sudo certbot --nginx -d stream.bgfoo.com
```

## 7. Systemd 서비스 설정 (자동 시작)

### 백엔드 서비스: `/etc/systemd/system/stream-backend.service`
```ini
[Unit]
Description=Cloudflare Stream Backend API
After=network.target

[Service]
Type=simple
User=ubuntu
WorkingDirectory=/home/ubuntu/Projects/stream.bgfoo.com
Environment="PATH=/home/ubuntu/Projects/stream.bgfoo.com/.venv/bin"
EnvironmentFile=/home/ubuntu/Projects/stream.bgfoo.com/.env
ExecStart=/home/ubuntu/Projects/stream.bgfoo.com/.venv/bin/gunicorn -w 4 -b 0.0.0.0:5000 app:app --chdir /home/ubuntu/Projects/stream.bgfoo.com/backend
Restart=always

[Install]
WantedBy=multi-user.target
```

### 프론트엔드 서비스: `/etc/systemd/system/stream-frontend.service`
```ini
[Unit]
Description=Cloudflare Stream Frontend
After=network.target

[Service]
Type=simple
User=ubuntu
WorkingDirectory=/home/ubuntu/Projects/stream.bgfoo.com/frontend
ExecStart=/usr/bin/npx serve -s dist -l 3000
Restart=always

[Install]
WantedBy=multi-user.target
```

### 서비스 시작
```bash
sudo systemctl daemon-reload
sudo systemctl enable stream-backend
sudo systemctl enable stream-frontend
sudo systemctl start stream-backend
sudo systemctl start stream-frontend

# 상태 확인
sudo systemctl status stream-backend
sudo systemctl status stream-frontend
```

## 8. Cloudflare Webhook 설정

Cloudflare Dashboard에서 Webhook URL을 다음과 같이 설정:
```
https://stream.bgfoo.com/webhook/stream
```

## 9. DNS 설정

Cloudflare DNS에서 다음 레코드 추가:
```
Type: A
Name: stream
Content: [서버 IP 주소]
Proxy: Enabled (주황색 구름)
```

단일 도메인만 사용하므로 `api.stream` 서브도메인은 필요 없습니다.

## 10. 방화벽 설정

```bash
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw allow 22/tcp  # SSH
sudo ufw enable
```

## 11. 로그 확인

```bash
# 백엔드 로그
sudo journalctl -u stream-backend -f

# 프론트엔드 로그
sudo journalctl -u stream-frontend -f

# Nginx 로그
sudo tail -f /var/log/nginx/access.log
sudo tail -f /var/log/nginx/error.log
```

## 12. 업데이트 배포

```bash
# 코드 업데이트 후
cd /home/ubuntu/Projects/stream.bgfoo.com

# 백엔드 재시작
sudo systemctl restart stream-backend

# 프론트엔드 재빌드 및 재시작
cd frontend
npm run build
sudo systemctl restart stream-frontend
```

## 트러블슈팅

### CORS 에러 발생 시
- 백엔드 `app.py`의 CORS 설정 확인
- 프론트엔드 `.env.production`의 API URL 확인

### 파일 업로드 실패 시
- Nginx `client_max_body_size` 설정 확인
- 방화벽 설정 확인

### SSL 인증서 오류 시
```bash
sudo certbot renew --dry-run
```
