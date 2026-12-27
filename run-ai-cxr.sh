#!/usr/bin/env bash
# Chạy dịch vụ AI chẩn đoán X-quang ngực (PneumoAI).
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DIR="$ROOT_DIR/ai-services/cxr-pneumoai"
cd "$DIR"

echo "=========================================================="
echo "  PneumoAI CADe/CADx Diagnostic PACS Service"
echo "  Decoupled U-Net++ & YOLOv11 Multi-Lesion Workstation"
echo "=========================================================="

if [ ! -d "venv" ]; then
    echo "[ERROR] Virtual environment 'venv' not found in $DIR!" >&2
    exit 1
fi

if [ ! -f "weights/best_unet_plus_plus.pth" ]; then
    echo "[WARNING] U-Net++ weights 'weights/best_unet_plus_plus.pth' not found!"
fi

if [ ! -f "weights/best_B_m1280.pt" ]; then
    echo "[WARNING] YOLO weights 'weights/best_B_m1280.pt' not found!"
fi

HOST="${CXR_AI_HOST:-127.0.0.1}"
PORT="${CXR_AI_PORT:-8000}"
echo "[INFO] Starting Web Server on http://${HOST}:${PORT} ..."
echo "[INFO] Health check: http://${HOST}:${PORT}/health"
echo "=========================================================="

exec ./venv/bin/uvicorn main:app --host "$HOST" --port "$PORT" "$@"
