#!/usr/bin/env bash
# Chạy hai backend cho web bệnh nhân, app iOS và web admin.
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [ -z "${JAVA_HOME:-}" ] && [ -x /usr/libexec/java_home ]; then
  JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
  [ -z "$JAVA_HOME" ] || export JAVA_HOME
fi
JAVA_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}java"
REBUILD=false
case "${1:-}" in
  --build) REBUILD=true ;;
  -h|--help)
    echo "Cách dùng: ./run-api.sh [--build]"
    echo "Chạy API bệnh nhân :8080 và HIS/admin :8081. Ctrl+C dừng cả hai."
    echo "Đọc desktop/db.properties; có thể ghi đè bằng DB_URL/DB_USERNAME/DB_PASSWORD."
    echo "Tự build khi thiếu JAR hoặc có code mới; --build buộc build lại."
    exit 0 ;;
  "") ;;
  *) echo "Tham số không hợp lệ. Dùng --help để xem hướng dẫn." >&2; exit 1 ;;
esac
if [ "$#" -gt 1 ]; then
  echo "Chỉ nhận tối đa một tham số --build." >&2
  exit 1
fi

for tool in "$JAVA_BIN" lsof; do
  command -v "$tool" >/dev/null 2>&1 || { echo "Chưa cài $tool." >&2; exit 1; }
done
# Giữ đúng các cổng mà iOS và hai giao diện web đang sử dụng.
export API_PORT=8080
export HIS_API_PORT=8081
for port in "$API_PORT" "$HIS_API_PORT"; do
  if lsof -nP -iTCP:"$port" -sTCP:LISTEN >/dev/null 2>&1; then
    echo "Cổng $port đang được sử dụng. Hãy dừng server cũ trước khi chạy lại." >&2
    exit 1
  fi
done

cd "$PROJECT_DIR/desktop"
PATIENT_JAR="$PWD/clinic-api/target/clinic-api-1.0.0-SNAPSHOT.jar"
ADMIN_JAR="$PWD/clinic-springboot/target/clinic-springboot-1.0.0-SNAPSHOT.jar"
if [ ! -f "$PATIENT_JAR" ] || [ ! -f "$ADMIN_JAR" ]; then
  REBUILD=true
else
  for artifact in "$PATIENT_JAR" "$ADMIN_JAR"; do
    if [ -n "$(find pom.xml clinic-domain/pom.xml clinic-domain/src \
      clinic-application/pom.xml clinic-application/src \
      clinic-infrastructure/pom.xml clinic-infrastructure/src \
      clinic-api/pom.xml clinic-api/src \
      clinic-springboot/pom.xml clinic-springboot/src \
      -type f -newer "$artifact" -print -quit)" ]; then
      REBUILD=true
      break
    fi
  done
fi
if [ "$REBUILD" = true ]; then
  command -v mvn >/dev/null 2>&1 || { echo "Cần Maven (mvn) để build API." >&2; exit 1; }
  echo "Đang build hai API..."
  mvn -pl clinic-api,clinic-springboot -am -Dmaven.test.skip=true package
fi

# Tạo secret riêng cho môi trường local một lần, giữ phiên qua các lần chạy.
# Không in secret hoặc mật khẩu database ra Terminal.
if [ -z "${API_JWT_SECRET:-}" ]; then
  SECRET_FILE="$PROJECT_DIR/.runtime/api-jwt-secret"
  if [ ! -s "$SECRET_FILE" ]; then
    command -v openssl >/dev/null 2>&1 || { echo "Cần openssl để tạo JWT secret local." >&2; exit 1; }
    (umask 077; mkdir -p "$PROJECT_DIR/.runtime"; openssl rand -hex 32 > "$SECRET_FILE")
  fi
  export API_JWT_SECRET="$(cat "$SECRET_FILE")"
fi
if [ "${#API_JWT_SECRET}" -lt 32 ]; then
  echo "API_JWT_SECRET phải có ít nhất 32 ký tự." >&2
  exit 1
fi
export CLINIC_HIS_JWT_SECRET="${CLINIC_HIS_JWT_SECRET:-$API_JWT_SECRET}"
chmod 700 "$PROJECT_DIR/.runtime" 2>/dev/null || true
if [ -n "${SECRET_FILE:-}" ]; then chmod 600 "$SECRET_FILE"; fi
if [ -z "${VNPAY_MOCK_SECRET:-}" ]; then
  PAYMENT_SECRET_FILE="$PROJECT_DIR/.runtime/vnpay-mock-secret"
  if [ ! -s "$PAYMENT_SECRET_FILE" ]; then
    command -v openssl >/dev/null 2>&1 || { echo "Cần openssl để tạo khóa QR mô phỏng." >&2; exit 1; }
    (umask 077; mkdir -p "$PROJECT_DIR/.runtime"; openssl rand -hex 32 > "$PAYMENT_SECRET_FILE")
  fi
  chmod 600 "$PAYMENT_SECRET_FILE"
  export VNPAY_MOCK_SECRET="$(cat "$PAYMENT_SECRET_FILE")"
fi
if [ "${#CLINIC_HIS_JWT_SECRET}" -lt 32 ] || [ "${#VNPAY_MOCK_SECRET}" -lt 32 ]; then
  echo "Khóa HIS và QR mô phỏng phải có ít nhất 32 ký tự." >&2
  exit 1
fi
export API_FACILITY_ID="${API_FACILITY_ID:-1}"
export API_CORS_ORIGIN="${API_CORS_ORIGIN:-http://127.0.0.1:5174}"

PATIENT_PID=""
ADMIN_PID=""
cleanup() {
  trap '' INT TERM
  echo "Đang dừng hai API..."
  for pid in "$PATIENT_PID" "$ADMIN_PID"; do
    if [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null; then
      kill -TERM "$pid" 2>/dev/null || true
    fi
  done
  # Chỉ chờ các tiến trình do script này khởi động.
  for pid in "$PATIENT_PID" "$ADMIN_PID"; do
    if [ -n "$pid" ]; then wait "$pid" 2>/dev/null || true; fi
  done
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

echo "API bệnh nhân/iOS: http://127.0.0.1:8080"
echo "API admin HIS:     http://127.0.0.1:8081"
echo "Database: dùng desktop/db.properties hoặc biến môi trường DB_*."
echo "Chờ log khởi động thành công. Nhấn Ctrl+C để dừng cả hai API."
"$JAVA_BIN" -jar "$PATIENT_JAR" &
PATIENT_PID=$!
"$JAVA_BIN" -jar "$ADMIN_JAR" &
ADMIN_PID=$!

# Tương thích Bash 3 có sẵn trên macOS (không dùng wait -n).
while kill -0 "$PATIENT_PID" 2>/dev/null && kill -0 "$ADMIN_PID" 2>/dev/null; do
  sleep 1 &
  wait "$!" || true
done
echo "Một API đã dừng. Xem lỗi ở log phía trên; đang dừng API còn lại." >&2
exit 1
