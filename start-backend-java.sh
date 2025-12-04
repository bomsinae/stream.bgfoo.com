#!/bin/bash

# Cloudflare Stream Backend (Java) 관리 스크립트
# Python 백엔드는 backend/ 디렉토리에 보관되어 있습니다.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$SCRIPT_DIR/backend-java"
PID_FILE="$SCRIPT_DIR/tmp/stream-backend-java.pid"
LOG_FILE="$SCRIPT_DIR/logs/backend-java.log"
JAR_FILE="$BACKEND_DIR/build/libs/stream-backend.jar"

# 디렉토리 생성
mkdir -p "$SCRIPT_DIR/tmp"
mkdir -p "$SCRIPT_DIR/logs"

# 환경변수 로드
if [ -f "$SCRIPT_DIR/.env" ]; then
    export $(cat "$SCRIPT_DIR/.env" | grep -v '^#' | xargs)
fi

# 함수: 프로세스 상태 확인
is_running() {
    if [ -f "$PID_FILE" ]; then
        PID=$(cat "$PID_FILE")
        if ps -p "$PID" > /dev/null 2>&1; then
            return 0
        fi
    fi
    return 1
}

# 함수: 백엔드 시작
start() {
    if is_running; then
        echo "⚠️  Backend is already running (PID: $(cat $PID_FILE))"
        return 1
    fi

    echo "🔨 Building Java backend..."
    cd "$BACKEND_DIR" || exit 1
    
    # Gradle 빌드
    ./gradlew clean build -x test
    
    if [ ! -f "$JAR_FILE" ]; then
        echo "❌ Build failed. JAR file not found."
        return 1
    fi

    echo "🚀 Starting backend (Java)..."
    
    # JAR 실행 (백그라운드)
    nohup java -jar "$JAR_FILE" \
        > "$LOG_FILE" 2>&1 &
    
    echo $! > "$PID_FILE"
    
    echo "✅ Backend started successfully"
    echo "   PID: $(cat $PID_FILE)"
    echo "   Log: $LOG_FILE"
    echo ""
    echo "💡 Check status: ./start-backend.sh status"
}

# 함수: 백엔드 중지
stop() {
    if ! is_running; then
        echo "⚠️  Backend is not running"
        rm -f "$PID_FILE"
        return 1
    fi

    PID=$(cat "$PID_FILE")
    echo "🛑 Stopping backend (PID: $PID)..."
    
    kill "$PID"
    
    # 프로세스가 종료될 때까지 대기 (최대 10초)
    for i in {1..10}; do
        if ! ps -p "$PID" > /dev/null 2>&1; then
            break
        fi
        sleep 1
    done
    
    # 강제 종료
    if ps -p "$PID" > /dev/null 2>&1; then
        echo "⚠️  Process did not stop gracefully, forcing..."
        kill -9 "$PID"
    fi
    
    rm -f "$PID_FILE"
    echo "✅ Backend stopped"
}

# 함수: 백엔드 재시작
restart() {
    echo "🔄 Restarting backend..."
    stop
    sleep 2
    start
}

# 함수: 상태 확인
status() {
    if is_running; then
        PID=$(cat "$PID_FILE")
        echo "✅ Backend is running"
        echo "   PID: $PID"
        echo "   Port: 5000 (localhost only)"
        echo ""
        echo "Recent logs:"
        tail -20 "$LOG_FILE"
    else
        echo "❌ Backend is not running"
        if [ -f "$LOG_FILE" ]; then
            echo ""
            echo "Last logs:"
            tail -20 "$LOG_FILE"
        fi
        return 1
    fi
}

# 함수: 로그 보기
logs() {
    if [ -f "$LOG_FILE" ]; then
        tail -f "$LOG_FILE"
    else
        echo "❌ Log file not found: $LOG_FILE"
        return 1
    fi
}

# 메인 로직
case "${1:-start}" in
    start)
        start
        ;;
    stop)
        stop
        ;;
    restart)
        restart
        ;;
    status)
        status
        ;;
    logs)
        logs
        ;;
    *)
        echo "Usage: $0 {start|stop|restart|status|logs}"
        echo ""
        echo "Commands:"
        echo "  start   - Start the backend server"
        echo "  stop    - Stop the backend server"
        echo "  restart - Restart the backend server"
        echo "  status  - Check backend status"
        echo "  logs    - Follow backend logs"
        exit 1
        ;;
esac
