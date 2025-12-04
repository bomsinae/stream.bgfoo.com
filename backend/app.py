import os
import requests
import hmac
import hashlib
from flask import Flask, request, jsonify
from flask_cors import CORS
from dotenv import load_dotenv

load_dotenv()

app = Flask(__name__)

# CORS 설정 - Nginx 프록시 사용 시
# Nginx가 프록시 역할을 하므로 CORS는 Nginx에서 처리하거나 최소화
# 개발 환경을 위해 localhost만 허용
CORS(app, resources={
    r"/api/*": {
        "origins": [
            "http://localhost:5173",  # 개발 환경 (Vite)
            "http://localhost:4173",  # Vite preview
            "http://127.0.0.1:5173",  # 로컬호스트 IP
        ],
        "methods": ["GET", "POST", "OPTIONS"],
        "allow_headers": ["Content-Type", "Authorization"],
        "expose_headers": ["Location"]
    },
    r"/webhook/*": {
        "origins": "*"  # Webhook은 Cloudflare에서 오므로 모든 origin 허용
    }
})

# Nginx 프록시 사용 시 실제 IP 주소 얻기 위한 설정
# X-Forwarded-For, X-Real-IP 헤더 신뢰

ACCOUNT_ID = os.getenv("CLOUDFLARE_ACCOUNT_ID")
API_TOKEN = os.getenv("CLOUDFLARE_API_TOKEN")
WEBHOOK_SECRET = os.getenv("CF_STREAM_WEBHOOK_SECRET")


@app.route('/api/get-tus-url', methods=['POST', 'OPTIONS'])
def get_tus_url():
    # Handle CORS preflight
    if request.method == 'OPTIONS':
        response = app.make_response('')
        response.status_code = 200
        response.headers['Access-Control-Allow-Origin'] = '*'
        response.headers['Access-Control-Allow-Methods'] = 'POST, OPTIONS'
        response.headers['Access-Control-Allow-Headers'] = '*'
        response.headers['Access-Control-Expose-Headers'] = 'Location'
        return response

    if not ACCOUNT_ID or not API_TOKEN:
        return jsonify({"error": "Missing Cloudflare credentials"}), 500

    # Get file size from request body
    data = request.get_json() or {}
    file_size = data.get('fileSize')

    if not file_size:
        return jsonify({"error": "Missing fileSize in request"}), 400

    # Cloudflare Stream TUS endpoint with direct_user=true
    cf_endpoint = f"https://api.cloudflare.com/client/v4/accounts/{ACCOUNT_ID}/stream?direct_user=true"

    headers = {
        "Authorization": f"Bearer {API_TOKEN}",
        "Tus-Resumable": "1.0.0",
        "Upload-Length": str(file_size),
    }

    # Add Upload-Metadata if provided
    if 'uploadMetadata' in data:
        headers['Upload-Metadata'] = data['uploadMetadata']

    try:
        # Make POST request to Cloudflare to create TUS upload
        cf_response = requests.post(cf_endpoint, headers=headers)
        cf_response.raise_for_status()

        # Get the upload URL from Location header
        upload_url = cf_response.headers.get('Location')

        if not upload_url:
            return jsonify({"error": "No Location header in response"}), 500

        # Return the upload URL in Location header
        response = app.make_response('')
        response.status_code = 200
        response.headers['Location'] = upload_url
        response.headers['Access-Control-Expose-Headers'] = 'Location'
        response.headers['Access-Control-Allow-Origin'] = '*'

        return response
    except requests.exceptions.RequestException as e:
        print(f"Error getting TUS URL: {e}")
        print(
            f"Response status: {cf_response.status_code if 'cf_response' in locals() else 'N/A'}")
        print(
            f"Response body: {cf_response.text if 'cf_response' in locals() else 'N/A'}")
        return jsonify({"error": str(e)}), 500


@app.route('/api/videos', methods=['GET'])
def list_videos():
    if not ACCOUNT_ID or not API_TOKEN:
        return jsonify({"error": "Missing Cloudflare credentials"}), 500

    url = f"https://api.cloudflare.com/client/v4/accounts/{ACCOUNT_ID}/stream"
    headers = {
        "Authorization": f"Bearer {API_TOKEN}",
        "Content-Type": "application/json"
    }

    try:
        response = requests.get(url, headers=headers)
        response.raise_for_status()
        result = response.json().get("result")
        return jsonify(result)
    except requests.exceptions.RequestException as e:
        return jsonify({"error": str(e)}), 500


@app.route('/webhook/stream', methods=['POST'])
def handle_stream_webhook():
    if not WEBHOOK_SECRET:
        return jsonify({"error": "Missing Webhook Secret"}), 500

    signature_header = request.headers.get('Webhook-Signature')
    if not signature_header:
        return "Missing Signature", 400

    # 1. Parse Header
    parts = {k: v for k, v in [x.split('=')
                               for x in signature_header.split(',')]}
    timestamp = parts.get('time')
    signature = parts.get('sig1')

    # 2. Create Verification String
    request_body = request.get_data()
    string_to_sign = f"{timestamp}.".encode('utf-8') + request_body

    # 3. Create HMAC SHA-256 Hash
    generated_sig = hmac.new(
        WEBHOOK_SECRET.encode('utf-8'),
        string_to_sign,
        hashlib.sha256
    ).hexdigest()

    # 4. Compare Signatures
    if not hmac.compare_digest(generated_sig, signature):
        print("❌ Invalid Signature")
        return "Invalid Signature", 401

    # 5. Process Business Logic
    data = request.json
    uid = data.get('uid')
    status = data.get('status', {}).get('state')

    print(f"🔔 Webhook Received: Video [{uid}] is [{status}]")

    # In a real app, you would update the DB here

    return "OK", 200


if __name__ == '__main__':
    # 환경 변수에서 설정 가져오기
    host = os.getenv('HOST', '0.0.0.0')
    port = int(os.getenv('PORT', 5000))
    debug = os.getenv('FLASK_DEBUG', 'False').lower() == 'true'

    app.run(host=host, port=port, debug=debug)
