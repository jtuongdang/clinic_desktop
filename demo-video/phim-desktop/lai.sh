#!/usr/bin/env bash
# lai.sh chay        : biên dịch và mở ứng dụng ở chế độ chờ lệnh (chạy nền)
# lai.sh < lệnh      : gửi các dòng lệnh, chờ xong và in kết quả
set -euo pipefail
source "$(dirname "$0")/moi-truong.sh"
D="$(cd "$(dirname "$0")" && pwd)"; mkdir -p "$LAM/lop" "$LAM/quay"
if [ "${1:-}" = chay ]; then
  bat_sql
  "$JAVA_HOME/bin/javac" -encoding utf-8 -cp "$JAR" -d "$LAM/lop" "$D/May.java"
  rm -f "$LAM/quay/xong" "$LAM/quay/lenh.txt"; cd "$RT/app"
  exec "$JAVA" -Ddemo.nhanh="${DEMO_NHANH:-false}" -cp "$LAM/cp:$LAM/lop:$JAR" May "$LAM/quay"
fi
rm -f "$LAM/quay/xong"; cat > "$LAM/quay/lenh.tmp"; mv "$LAM/quay/lenh.tmp" "$LAM/quay/lenh.txt"
for _ in $(seq 1100); do [ -f "$LAM/quay/xong" ] && { sleep .1; cat "$LAM/quay/xong"; exit 0; }; sleep .1; done
echo "Quá 110 giây chưa xong." >&2; exit 1
