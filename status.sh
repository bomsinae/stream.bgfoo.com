#!/bin/bash

# Check status of services

echo "=== Service Status ==="
echo ""

echo "Backend (Java):"
./start-backend-java.sh status
echo ""

echo "Backend (Python):"
./start-backend.sh status
echo ""

echo "Frontend:"
if [ -d "frontend/dist" ]; then
    echo "✓ Built (served by Nginx)"
    echo "  Build directory: frontend/dist"
    BUILD_DATE=$(stat -c %y frontend/dist 2>/dev/null | cut -d'.' -f1)
    if [ -n "$BUILD_DATE" ]; then
        echo "  Last built: $BUILD_DATE"
    fi
else
    echo "✗ Not built"
    echo "  Run './start-frontend.sh build' to build"
fi
echo ""

echo "=== Nginx Status ==="
if command -v nginx &> /dev/null; then
    if systemctl is-active --quiet nginx; then
        echo "✓ Nginx is running"
    else
        echo "✗ Nginx is not running"
    fi
else
    echo "⚠ Nginx is not installed"
fi
echo ""

echo "=== Recent Backend Logs ==="
if [ -f "logs/backend-java.log" ]; then
    echo "Java Backend:"
    tail -3 logs/backend-java.log
    echo ""
fi

if [ -f "logs/backend.log" ]; then
    echo "Python Backend:"
    tail -3 logs/backend.log
else
    echo "No backend logs found"
fi
