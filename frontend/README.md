# Cloudflare Stream Frontend

React + Vite 기반의 Cloudflare Stream 동영상 관리 Admin 페이지입니다.

## 환경 설정

1. 환경 변수 파일 생성:
```bash
cp .env.example .env
```

2. `.env` 파일에서 백엔드 API URL 설정:
```
VITE_API_URL=http://localhost:5000
```

프로덕션 환경에서는:
```
VITE_API_URL=https://stream.bgfoo.com
```

## 개발 서버 실행

```bash
npm install
npm run dev
```

## 빌드

```bash
npm run build
```
