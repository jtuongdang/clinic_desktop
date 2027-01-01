#!/usr/bin/env bash
# Quay lại cảnh trên dữ liệu sạch. Dùng: quay-lai.sh [từ phần] [đến phần]  (bỏ trống = tất cả; từ phần 1 thì nạp lại database)
set -euo pipefail
cd "$(dirname "$0")"; source ./moi-truong.sh
TU="${1:-1}"; DEN="${2:-9}"; Q="$LAM/quay"; PIDS=()
trap '[ ${#PIDS[@]} -eq 0 ] || kill "${PIDS[@]}" 2>/dev/null || true' EXIT
[ "$TU" != 1 ] || ./chuan-bi.sh
bat_sql
nghe() { lsof -nP -iTCP:"$1" -sTCP:LISTEN >/dev/null 2>&1; }
nghe 8080 || { ./api.sh & PIDS+=($!); }
nghe 8000 || { ./ai.sh & PIDS+=($!); }
for _ in $(seq 90); do nghe 8080 && nghe 8000 && break; sleep 1; done
nghe 8080 && nghe 8000 || { echo "API hoặc dịch vụ AI không lên. Xem $LAM/api.log, $LAM/cxr.log" >&2; exit 1; }

gui() { # các tệp cảnh
  local f ra
  for f in "$@"; do
    ra="$(./lai.sh < "$f")" || { echo "$ra"; echo "Quá giờ ở $f" >&2; exit 1; }
    case "$ra" in *LỖI*) echo "$ra"; echo "Hỏng ở $f" >&2; exit 1 ;; esac
    echo "  xong $(basename "$f" .txt)"
  done
}
phan() { # số phần, có đăng nhập sẵn hay không, các tệp cảnh
  local so=$1 dn=$2; shift 2
  [ "$so" -ge "$TU" ] && [ "$so" -le "$DEN" ] || return 0
  echo "Phần $so"; ./mo.sh >/dev/null
  [ "$dn" = khong ] || gui vao.txt
  gui "$@"
}
phan 1 khong canh/01-*
phan 2 co canh/0[2-7]-*
phan 3 co canh/0[89]-* canh/1[0-3]-*
phan 4 co canh/1[5-9]-* canh/2[0-3]-*
phan 5 co canh/2[4-7]-*
phan 6 co canh/2[89]-* canh/3[0-2]-*
phan 7 co canh/3[3-5]-*
phan 8 co canh/3[6-9]-* canh/4[01]-*
# Cảnh khóa phiên cần thời gian chờ 1 phút thay vì 480 phút; quay xong trả lại.
dat_cho() { sql "$DB" <<<"SET NOCOUNT ON; UPDATE dbo.ThamSoHeThong SET giaTri=N'$1' WHERE maThamSo='SESSION_IDLE_TIMEOUT_MINUTES';"; }
[ "$DEN" -lt 9 ] || { dat_cho 1; phan 9 co canh/42-*; dat_cho 480; }
echo thoat | ./lai.sh >/dev/null 2>&1 || true
echo "Đã quay xong: $(ls "$Q/canh" | wc -l | tr -d ' ') cảnh."
