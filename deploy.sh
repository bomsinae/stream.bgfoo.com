#!/bin/bash

# 프로덕션 배포 헬퍼 스크립트

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" &> /dev/null && pwd )"
cd "$SCRIPT_DIR"

echo "=== Cloudflare Stream Admin 배포 ==="
echo ""

# 백엔드 선택
BACKEND="java"  # "java" 또는 "python"
if [ "$1" = "python" ]; then
    BACKEND="python"
fi

echo "현재 백엔드: $BACKEND"
echo ""

# 1. 프론트엔드 빌드
echo "1. 프론트엔드 빌드 중..."
./start-frontend.sh build
if [ $? -ne 0 ]; then
    echo "✗ 프론트엔드 빌드 실패"
    exit 1
fi
echo ""

# 2. 백엔드 재시작
echo "2. 백엔드 재시작 중..."
if [ "$BACKEND" = "java" ]; then
    ./start-backend-java.sh stop 2>/dev/null
    sleep 1
    ./start-backend-java.sh start
else
    ./start-backend.sh stop 2>/dev/null
    sleep 1
    ./start-backend.sh start
fi

if [ $? -ne 0 ]; then
    echo "✗ 백엔드 시작 실패"
    exit 1
fi
echo ""

# 3. Nginx 설정 확인
echo "3. Nginx 설정 확인..."
if command -v nginx &> /dev/null; then
    if sudo nginx -t 2>/dev/null; then
        echo "✓ Nginx 설정 유효"
        echo "  Nginx 재시작: sudo systemctl reload nginx"
    else
        echo "⚠ Nginx 설정을 확인하세요"
        echo "  설정 파일: /etc/nginx/sites-available/stream.bgfoo.com"
    fi
else
    echo "⚠ Nginx가 설치되지 않았습니다"
    echo "  설치: sudo apt install nginx"
fi
echo ""

# 4. 상태 확인
echo "4. 서비스 상태:"
./status.sh

echo ""
echo "=== 배포 완료 ==="
echo ""
echo "다음 단계:"
echo "  1. Nginx 설정이 없다면: sudo cp nginx.conf.example /etc/nginx/sites-available/stream.bgfoo.com"
echo "  2. 심볼릭 링크: sudo ln -s /etc/nginx/sites-available/stream.bgfoo.com /etc/nginx/sites-enabled/"
echo "  3. Nginx 재시작: sudo systemctl reload nginx"
echo ""
echo "백엔드 변경: ./deploy.sh python  # Python 백엔드 사용"
