#!/bin/bash

# Production startup script for backend

# Get script directory
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" &> /dev/null && pwd )"
cd "$SCRIPT_DIR"

PIDFILE="$SCRIPT_DIR/tmp/stream-backend.pid"
LOGFILE="$SCRIPT_DIR/logs/backend.log"

# Create directories if they don't exist
mkdir -p "$SCRIPT_DIR/tmp"
mkdir -p "$SCRIPT_DIR/logs"

# Function to check if process is running
is_running() {
    [ -f "$PIDFILE" ] && kill -0 $(cat "$PIDFILE") 2>/dev/null
}

# Function to stop the service
stop_service() {
    if is_running; then
        echo "Stopping Cloudflare Stream Backend..."
        kill $(cat "$PIDFILE")
        rm -f "$PIDFILE"
        echo "Backend stopped."
    else
        echo "Backend is not running."
    fi
}

# Handle command line arguments
case "$1" in
    stop)
        stop_service
        exit 0
        ;;
    restart)
        stop_service
        sleep 2
        ;;
    status)
        if is_running; then
            echo "Backend is running (PID: $(cat "$PIDFILE"))"
        else
            echo "Backend is not running."
        fi
        exit 0
        ;;
esac

# Check if already running
if is_running; then
    echo "Backend is already running (PID: $(cat "$PIDFILE"))"
    echo "Use './start-backend.sh stop' to stop it first."
    exit 1
fi

echo "Starting Cloudflare Stream Backend..."

# Activate virtual environment
source .venv/bin/activate

# Set production environment
export FLASK_ENV=production
export FLASK_DEBUG=False
export HOST=127.0.0.1  # Nginx에서만 접근 가능하도록 localhost로 제한
export PORT=5000

# Run with gunicorn for production
if ! command -v gunicorn &> /dev/null; then
    echo "Gunicorn not found. Installing..."
    pip install gunicorn
fi

echo "Starting with Gunicorn in background..."
cd backend
nohup gunicorn -w 4 -b 0.0.0.0:5000 app:app >> "$LOGFILE" 2>&1 &
echo $! > "$PIDFILE"

cd "$SCRIPT_DIR"

if is_running; then
    echo "✓ Backend started successfully (PID: $(cat "$PIDFILE"))"
    echo "  Log file: $LOGFILE"
    echo "  Use './start-backend.sh stop' to stop"
    echo "  Use './start-backend.sh status' to check status"
    echo "  Use 'tail -f $LOGFILE' to view logs"
else
    echo "✗ Failed to start backend"
    exit 1
fi
