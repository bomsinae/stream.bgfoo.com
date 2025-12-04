# Cloudflare Stream Admin

Cloudflare Stream API를 사용한 동영상 관리 Admin 페이지

## 아키텍처

```
인터넷
  │
  └─→ stream.bgfoo.com
         │
         Nginx
         ├─→ / (프론트엔드)
         │   → frontend/dist/ (정적 파일)
         │
         ├─→ /api/* (백엔드 API)
         │   → 127.0.0.1:5000 (Gunicorn → Flask)
         │
         └─→ /webhook/* (Cloudflare Webhook)
             → 127.0.0.1:5000 (Gunicorn → Flask)
```

### 보안 및 장점
- 백엔드는 `127.0.0.1:5000`만 리스닝 (외부 직접 접근 불가)
- **같은 도메인 사용으로 CORS 문제 없음**
- Nginx가 리버스 프록시로 `/api/*` 요청만 백엔드로 전달
- 프론트엔드와 백엔드가 같은 도메인에서 동작

## 프로젝트 구조

```
stream.bgfoo.com/
├── backend/              # Flask 백엔드 API
├── frontend/             # React 프론트엔드
├── logs/                 # 애플리케이션 로그 (자동 생성)
├── tmp/                  # PID 파일 (자동 생성)
├── nginx.conf.example    # Nginx 설정 예제
├── start-backend.sh      # 백엔드 시작/중지 스크립트
├── start-frontend.sh     # 프론트엔드 빌드 스크립트
├── deploy.sh             # 원클릭 배포 스크립트
├── stop-all.sh           # 백엔드 중지
├── status.sh             # 서비스 상태 확인
└── DEPLOYMENT.md         # 상세 배포 가이드
```

## 빠른 시작

### 1. 환경 설정

```bash
# 루트 .env 파일 생성
cp .env.example .env
# .env 파일을 편집하여 Cloudflare 자격증명 입력

# 가상환경 생성 및 활성화
python3 -m venv .venv
source .venv/bin/activate

# 백엔드 의존성 설치
pip install -r backend/requirements.txt

# 프론트엔드 의존성 설치
cd frontend
npm install
cd ..
```

### 2. 프론트엔드 빌드

```bash
# 프론트엔드 빌드
./start-frontend.sh build

# 빌드 결과: frontend/dist 디렉토리
```

### 3. Nginx 설정

```bash
# Nginx 설정 파일 복사
sudo cp nginx.conf.example /etc/nginx/sites-available/stream.bgfoo.com

# 설정 파일 편집 (경로 확인 및 수정)
sudo nano /etc/nginx/sites-available/stream.bgfoo.com

# 심볼릭 링크 생성
sudo ln -s /etc/nginx/sites-available/stream.bgfoo.com /etc/nginx/sites-enabled/

# 설정 테스트
sudo nginx -t

# Nginx 재시작
sudo systemctl reload nginx
```

### 4. 백엔드 시작

```bash
# 백엔드 시작 (백그라운드)
./start-backend.sh

# 백엔드 제어
./start-backend.sh stop     # 중지
./start-backend.sh restart  # 재시작
./start-backend.sh status   # 상태 확인
```

### 5. 상태 확인

```bash
# 전체 상태 확인
./status.sh

# 백엔드만 중지
./stop-all.sh
```

### 또는 원클릭 배포

```bash
# 모든 단계를 한 번에 실행 (Nginx 설정 제외)
./deploy.sh
```

### 4. 로그 확인

```bash
# 실시간 로그 보기
tail -f logs/backend.log
tail -f logs/frontend.log

# 최근 로그 보기
tail -50 logs/backend.log
tail -50 logs/frontend.log
```

## 개발 환경

```bash
# 백엔드 개발 서버 (터미널 1)
source .venv/bin/activate
cd backend
python app.py

# 프론트엔드 개발 서버 (터미널 2)
cd frontend
npm run dev
```

프로덕션 환경에서는 Nginx가 정적 파일을 직접 서빙하므로 Node.js 프로세스가 필요 없습니다.

## 주요 기능

- ✅ TUS 프로토콜 기반 대용량 동영상 업로드
- ✅ 업로드 진행률 실시간 표시
- ✅ 동영상 목록 조회 및 관리
- ✅ Webhook을 통한 인코딩 상태 알림
- ✅ 백그라운드 프로세스 관리
- ✅ 로그 파일 자동 생성
- ✅ Nginx를 통한 정적 파일 서빙 (프론트엔드)

## API 엔드포인트

### 백엔드 (기본: localhost:5000)

- `POST /api/get-tus-url` - TUS 업로드 URL 발급
- `GET /api/videos` - 동영상 목록 조회
- `POST /webhook/stream` - Cloudflare Stream Webhook
### 프론트엔드

- **개발**: Vite Dev Server (localhost:5173)
- **프로덕션**: Nginx가 정적 파일 서빙 (https://stream.bgfoo.com)
- 프로덕션: https://stream.bgfoo.com

## 환경 변수

### 백엔드 (.env)

```bash
CLOUDFLARE_ACCOUNT_ID=your_account_id
CLOUDFLARE_API_TOKEN=your_api_token
CF_STREAM_WEBHOOK_SECRET=your_webhook_secret
FLASK_ENV=production
FLASK_DEBUG=False
HOST=127.0.0.1  # Nginx에서만 접근 가능
PORT=5000
```

### 프론트엔드 (frontend/.env)

```bash
# 프로덕션: 같은 도메인 사용 (CORS 문제 없음)
VITE_API_URL=https://stream.bgfoo.com

# 개발
# VITE_API_URL=http://localhost:5000
```

## 배포

프로덕션 환경 배포에 대한 상세 가이드는 [DEPLOYMENT.md](./DEPLOYMENT.md)를 참조하세요.

## 트러블슈팅

### 서비스가 시작되지 않을 때

```bash
# PID 파일 확인 및 삭제
rm -f /tmp/stream-backend.pid
rm -f /tmp/stream-frontend.pid

# 로그 확인
cat logs/backend.log
cat logs/frontend.log
```

### 포트가 이미 사용 중일 때

```bash
# 포트 사용 프로세스 확인
lsof -i :5000  # 백엔드
lsof -i :3000  # 프론트엔드

# 프로세스 종료
kill -9 <PID>
```

## 라이선스

MIT

## 문의

프로젝트 관련 문의사항은 이슈를 등록해주세요.
