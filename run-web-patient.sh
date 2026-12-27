#!/usr/bin/env bash
# Web bệnh nhân dùng chung API với app iOS.
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
case "${1:-}" in
  -h|--help)
    echo "Cách dùng: ./run-web-patient.sh"
    echo "Web: http://127.0.0.1:5174; API mặc định: http://127.0.0.1:8080."
    echo "Chạy ./run-api.sh trong Terminal khác trước. Ctrl+C để dừng web."
    exit 0 ;;
  "") ;;
  *) echo "Tham số không hợp lệ. Dùng --help để xem hướng dẫn." >&2; exit 1 ;;
esac
command -v npm >/dev/null 2>&1 || { echo "Cần cài Node.js và npm." >&2; exit 1; }
cd "$PROJECT_DIR/frontend"
if [ ! -d node_modules ] || [ ! -x node_modules/.bin/vite ]; then
  echo "Đang cài thư viện web bệnh nhân..."
  npm ci
fi
export VITE_API_BASE_URL="${VITE_API_BASE_URL:-http://127.0.0.1:8080}"
echo "Web bệnh nhân: http://127.0.0.1:5174"
echo "API: $VITE_API_BASE_URL (chạy ./run-api.sh trong Terminal khác)."
exec npm run dev -- --host 127.0.0.1 --port 5174 --strictPort
