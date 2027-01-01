#!/usr/bin/env bash
# Mở lại ứng dụng ở chế độ chờ lệnh: đóng bản đang chạy, biên dịch, chạy nền và đợi sẵn sàng.
cd "$(dirname "$0")"; source ./moi-truong.sh; Q="$LAM/quay"
if pgrep -f "May $Q" >/dev/null; then echo thoat | ./lai.sh >/dev/null 2>&1; sleep 2; fi
rm -f "$Q/xong" "$Q/lenh.txt"
nohup ./lai.sh chay > "$LAM/may.log" 2>&1 &
for _ in $(seq 90); do [ -f "$Q/xong" ] && { cat "$Q/xong"; echo; sleep 1; exit 0; }; sleep 1; done
echo "Ứng dụng không mở được, xem $LAM/may.log" >&2; exit 1
