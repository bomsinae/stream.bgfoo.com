#!/bin/bash

# Stop all backend services

echo "Stopping all backend services..."
echo ""

echo "Stopping Java backend..."
./start-backend-java.sh stop 2>/dev/null

echo "Stopping Python backend..."
./start-backend.sh stop 2>/dev/null

echo ""
echo "Done."
echo ""
echo "Note: Frontend is served by Nginx (no process to stop)"
