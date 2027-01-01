#!/usr/bin/env bash
# Nạp lại database demo từ đầu rồi thêm dữ liệu riêng cho video bản máy tính. Xóa dữ liệu demo cũ.
set -euo pipefail
source "$(dirname "$0")/moi-truong.sh"
[ -f "$JAR" ] || { echo "Chưa có bản build. Chạy demo-video/demo.sh khoi-phuc một lần." >&2; exit 1; }
bat_sql
sql master <<<"IF DB_ID('$DB') IS NOT NULL BEGIN ALTER DATABASE $DB SET SINGLE_USER WITH ROLLBACK IMMEDIATE; DROP DATABASE $DB; END; CREATE DATABASE $DB; ALTER DATABASE $DB SET RECOVERY SIMPLE;" >/dev/null
sql "$DB" < "$GOC/desktop/scripts/clinic_database_full.sql" > "$RT/cai-dat.log"
mkdir -p "$LAM"
DEMO_MAT_KHAU="$DEMO_MAT_KHAU" python3 "$GOC/demo-video/tao_du_lieu.py" > "$LAM/du-lieu.sql"
sql "$DB" < "$LAM/du-lieu.sql"; rm -f "$LAM/du-lieu.sql"
sql "$DB" < "$(dirname "$0")/bo_sung.sql"
rm -rf "$RT/app/uploads"
(cd "$RT/app" && "$JAVA" -cp "$JAR" "$GOC/demo-video/TaoKyLuong.java" 2> "$RT/luong.log")
"$RT/giong/venv/bin/python" "$(dirname "$0")/logo.py" "$GOC/desktop/clinic-desktop/src/main/resources/images" "$LAM/cp"
# Phim ngực thẳng bình thường, CC0, tác giả Mikael Häggström, trên Wikimedia Commons.
X="$LAM/xquang-that/xquang-nguc-CC0.jpg"
[ -s "$X" ] || { mkdir -p "$LAM/xquang-that"; curl -fsS -A "demo-video-builder/1.0" -o "$X" "https://upload.wikimedia.org/wikipedia/commons/a/a1/Normal_posteroanterior_%28PA%29_chest_radiograph_%28X-ray%29.jpg"; }
echo "Đã chuẩn bị xong lúc $(date '+%H:%M %d/%m/%Y')."
