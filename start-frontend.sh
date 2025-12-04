#!/bin/bash

# Frontend build script for Nginx deployment

# Get script directory
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" &> /dev/null && pwd )"
cd "$SCRIPT_DIR"

# Create logs directory if it doesn't exist
mkdir -p "$SCRIPT_DIR/logs"

# Handle command line arguments
case "$1" in
    build)
        echo "Building Cloudflare Stream Frontend..."
        cd frontend
        
        # Install dependencies if needed
        if [ ! -d "node_modules" ]; then
            echo "Installing dependencies..."
            npm install
        fi
        
        # Build for production
        echo "Building for production..."
        npm run build
        
        if [ $? -eq 0 ]; then
            echo "✓ Build completed"
            echo "  Output: $SCRIPT_DIR/frontend/dist"
            echo "  Configure Nginx to serve this directory"
        else
            echo "✗ Build failed"
            exit 1
        fi
        exit 0
        ;;
    clean)
        echo "Cleaning build files..."
        rm -rf frontend/dist
        echo "✓ Clean completed"
        exit 0
        ;;
    *)
        echo "Frontend Build Script for Nginx"
        echo ""
        echo "Usage:"
        echo "  ./start-frontend.sh build   - Build the frontend"
        echo "  ./start-frontend.sh clean   - Clean build files"
        echo ""
        echo "Note: This script only builds the frontend."
        echo "      Use Nginx to serve the built files from: frontend/dist"
        echo ""
        echo "Nginx configuration example:"
        echo "  root $SCRIPT_DIR/frontend/dist;"
        exit 0
        ;;
esac
