#!/usr/bin/env bash
# Web admin HIS; Vite proxy /api đến backend cổng 8081.
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
case "${1:-}" in
  -h|--help)
    echo "Cách dùng: ./run-web-admin.sh"
    echo "Web: http://127.0.0.1:5175; API HIS: http://127.0.0.1:8081."
    echo "Chạy ./run-api.sh trong Terminal khác trước. Ctrl+C để dừng web."
    exit 0 ;;
  "") ;;
  *) echo "Tham số không hợp lệ. Dùng --help để xem hướng dẫn." >&2; exit 1 ;;
esac
command -v npm >/dev/null 2>&1 || { echo "Cần cài Node.js và npm." >&2; exit 1; }
cd "$PROJECT_DIR/web-his"
if [ ! -d node_modules ] || [ ! -x node_modules/.bin/vite ]; then
  echo "Đang cài thư viện web admin..."
  npm ci
fi
echo "Web admin: http://127.0.0.1:5175"
echo "Proxy API: http://127.0.0.1:8081 (chạy ./run-api.sh trong Terminal khác)."
exec npm run dev -- --host 127.0.0.1 --port 5175 --strictPort
