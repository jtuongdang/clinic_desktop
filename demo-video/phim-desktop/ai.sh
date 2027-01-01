#!/usr/bin/env bash
# Dịch vụ AI X-quang chạy từ bản sao trong .runtime, để không ghi tệp kết quả vào kho mã.
set -euo pipefail
source "$(dirname "$0")/moi-truong.sh"
[ -x "$LAM/ai-venv/bin/python" ] || { echo "Thiếu $LAM/ai-venv. Tạo venv rồi cài ai-services/cxr-pneumoai/requirements.txt." >&2; exit 1; }
S="$GOC/ai-services/cxr-pneumoai"; T="$LAM/cxr"; mkdir -p "$T/results" "$T/test_images"
cp -R "$S/app" "$S/main.py" "$T/"; ln -sfn "$S/weights" "$T/weights"
cd "$T"; exec "$LAM/ai-venv/bin/python" -m uvicorn main:app --host 127.0.0.1 --port 8000 > "$LAM/cxr.log" 2>&1
