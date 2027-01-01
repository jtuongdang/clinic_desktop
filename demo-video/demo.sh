#!/usr/bin/env bash
# Môi trường quay video demo: SQL Server riêng, dữ liệu giả, hai API và hai web.
# Không đọc desktop/db.properties và không đụng tới database đang dùng.
set -euo pipefail

GOC="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RT="$GOC/.runtime/demo"; BUILD="$RT/build"
MAY=clinic-demo-video; DB=clinicDb_VideoDemo; CONG=14401

dung_cach() {
  cat <<'H'
Cách dùng: demo-video/demo.sh <lệnh>
  khoi-phuc   Xóa dữ liệu demo cũ và nạp lại từ đầu theo ngày giờ hiện tại. Chạy ngay trước khi quay.
  kiem-tra    Chạy thử các cảnh qua API khi "chay" đang mở. Xong phải khoi-phuc lại.
  chay        Mở hai API và hai web để quay. Ctrl+C để dừng. Tự build khi thiếu.
  may-tinh    Mở ứng dụng máy tính (Swing) trên database demo.
  tai-khoan   Hiện tài khoản và mật khẩu demo.
  dung-video  Quay lại mọi cảnh rồi dựng hai video (cần "chay" đang mở). Thêm "ghep" để chỉ dựng hình, không quay lại.
              Dòng liên hệ cuối video đặt ở .runtime/demo/video/lien-he.json: { "dong": "Gọi xem demo: ..." }
  tat         Tắt SQL Server demo, giữ dữ liệu.
  xoa         Xóa hẳn SQL Server demo và dữ liệu của nó.
H
}
loi() { echo "$*" >&2; exit 1; }
bi_mat() { # tên tệp, lệnh sinh giá trị
  mkdir -p "$RT"; chmod 700 "$GOC/.runtime" "$RT"
  [ -s "$RT/$1" ] || (umask 077; printf '%s\n' "$2" > "$RT/$1")
  cat "$RT/$1"
}
mat_khau_sa() { bi_mat sa "Dv$(openssl rand -hex 14)!7"; }
mat_khau_demo() { bi_mat mat-khau "Demo@$(openssl rand -hex 4)"; }

sql() { # database; đọc SQL từ stdin
  SQLCMDPASSWORD="$(mat_khau_sa)" docker exec -i -e SQLCMDPASSWORD "$MAY" \
    sh -c 'exec $(ls /opt/mssql-tools*/bin/sqlcmd | head -1) -C -S localhost -U sa -d "$0" -I -f 65001 -W -h -1 -b -i /dev/stdin' "$1"
}
bat_sql() {
  command -v docker >/dev/null || loi "Chưa cài Docker."
  docker info >/dev/null 2>&1 || loi "Docker chưa chạy. Hãy mở Docker Desktop."
  if ! docker container inspect "$MAY" >/dev/null 2>&1; then
    MSSQL_SA_PASSWORD="$(mat_khau_sa)" docker run -d --name "$MAY" --label clinic.demo=video -p "127.0.0.1:$CONG:1433" \
      -v clinic-demo-video-data:/var/opt/mssql -e ACCEPT_EULA=Y -e MSSQL_SA_PASSWORD \
      -e MSSQL_MEMORY_LIMIT_MB=1400 -e TZ=Asia/Ho_Chi_Minh mcr.microsoft.com/mssql/server:2022-latest >/dev/null
  fi
  docker start "$MAY" >/dev/null
  for _ in $(seq 60); do sql master <<<"SELECT 1" >/dev/null 2>&1 && return; sleep 1; done
  loi "SQL Server demo không khởi động được. Xem: docker logs $MAY"
}
moi_truong() { # mọi biến kết nối đều đặt ở đây, nên cấu hình database thật không thể lọt vào
  unset DB_CONNECTION_STRING DB_DRIVER
  export DB_URL="jdbc:sqlserver://127.0.0.1:$CONG;databaseName=$DB;encrypt=true;trustServerCertificate=true"
  export DB_USERNAME=sa; DB_PASSWORD="$(mat_khau_sa)"; export DB_PASSWORD
  API_JWT_SECRET="$(bi_mat jwt "$(openssl rand -hex 32)")"; VNPAY_MOCK_SECRET="$(bi_mat qr "$(openssl rand -hex 32)")"
  export API_JWT_SECRET VNPAY_MOCK_SECRET CLINIC_HIS_JWT_SECRET="$API_JWT_SECRET"
  export API_PORT=8080 HIS_API_PORT=8081 API_FACILITY_ID=1 API_CORS_ORIGIN=http://127.0.0.1:5174
  if [ -x /usr/libexec/java_home ]; then JAVA_HOME="$(/usr/libexec/java_home -v 17)"; export JAVA_HOME; fi
  JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
}
build() { # build trên bản sao không có db.properties; mã nguồn không đổi thì bỏ qua
  cd "$GOC"; mkdir -p "$BUILD" "$RT/app"
  local dau; dau="$( { git rev-parse HEAD; git diff HEAD -- desktop web-his frontend; } | shasum | cut -d' ' -f1)"
  [ "$(cat "$RT/da-build" 2>/dev/null)" = "$dau" ] && return
  for p in 5174 5175 8080 8081; do ! lsof -nP -iTCP:$p -sTCP:LISTEN >/dev/null 2>&1 || loi "Mã nguồn đã đổi, cần build lại. Hãy dừng \"demo.sh chay\" (Ctrl+C) rồi làm lại."; done
  echo "Đang build bản demo..."
  git ls-files -co --exclude-standard desktop web-his frontend | grep -vE 'db\.properties$|^desktop/(backups|reports|uploads)/' \
    | while read -r f; do [ ! -f "$f" ] || echo "$f"; done | rsync -a --files-from=- ./ "$BUILD/"
  # Cổng bệnh nhân và trang QR ghi cứng tên, địa chỉ phòng khám: chỉ thay trong bản sao để quay.
  grep -rlE "Phòng khám Đa khoa Cần Thơ|CẦN THƠ|128 Nguyễn Văn Cừ|phone: '0[0-9]{9}'" "$BUILD/frontend/src" "$BUILD/frontend/index.html" "$BUILD/desktop/clinic-api/src/main" \
    | while read -r f; do sed -i.goc -e 's/Phòng khám Đa khoa Cần Thơ/Phòng khám Mẫu JTuongTech/g' -e 's/PHÒNG KHÁM ĐA KHOA</PHÒNG KHÁM MẪU</' -e 's/CẦN THƠ/JTUONGTECH/g' -e 's/128 Nguyễn Văn Cừ, Ninh Kiều, TP. Cần Thơ/Số 1 Đường Mẫu, Phường Mẫu, TP. Mẫu/g' -e "s/phone: '0[0-9]\{9\}'/phone: '0900000000'/" "$f"; rm "$f.goc"; done
  (cd "$BUILD/desktop" && mvn -q -Dmaven.test.skip=true package)
  for w in web-his frontend; do (cd "$BUILD/$w" && npm ci --no-audit --no-fund --silent); done
  echo "$dau" > "$RT/da-build"
}

tinh_luong() { # dùng đúng phần tính lương của ứng dụng, jar máy tính đã gói sẵn driver SQL Server
  (cd "$RT/app" && "$JAVA" -cp "$BUILD/desktop/clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar" "$GOC/demo-video/TaoKyLuong.java" 2> "$RT/luong.log") || loi "Không tính được lương. Xem $RT/luong.log"
}
khoi_phuc() {
  bat_sql; moi_truong; build
  echo "Đang tạo lại database demo..."
  sql master <<<"IF DB_ID('$DB') IS NOT NULL BEGIN ALTER DATABASE $DB SET SINGLE_USER WITH ROLLBACK IMMEDIATE; DROP DATABASE $DB; END; CREATE DATABASE $DB; ALTER DATABASE $DB SET RECOVERY SIMPLE;" >/dev/null
  sql "$DB" < "$GOC/desktop/scripts/clinic_database_full.sql" > "$RT/cai-dat.log"
  DEMO_MAT_KHAU="$(mat_khau_demo)" python3 "$GOC/demo-video/tao_du_lieu.py" > "$RT/du-lieu.sql"
  sql "$DB" < "$RT/du-lieu.sql"; rm -f "$RT/du-lieu.sql"
  rm -rf "$RT/app/uploads"
  tinh_luong
  echo "Xong. Lịch hẹn và hàng chờ tính theo $(date '+%H:%M %d/%m/%Y')."
}
chay() {
  for p in 8080 8081 5174 5175; do ! lsof -nP -iTCP:$p -sTCP:LISTEN >/dev/null 2>&1 || loi "Cổng $p đang bận. Hãy dừng server khác trước."; done
  bat_sql; moi_truong; build
  [ "$(sql master <<<"SET NOCOUNT ON; SELECT ISNULL(DB_ID('$DB'),0)" | head -1)" != 0 ] || loi "Chưa có dữ liệu. Chạy: demo-video/demo.sh khoi-phuc"
  cd "$RT/app"; PIDS=()
  trap 'trap - EXIT INT TERM; kill "${PIDS[@]}" 2>/dev/null; wait; exit 0' EXIT INT TERM
  "$JAVA" -jar "$BUILD/desktop/clinic-api/target/clinic-api-1.0.0-SNAPSHOT.jar" > "$RT/api.log" 2>&1 & PIDS+=($!)
  "$JAVA" -jar "$BUILD/desktop/clinic-springboot/target/clinic-springboot-1.0.0-SNAPSHOT.jar" > "$RT/his.log" 2>&1 & PIDS+=($!)
  (cd "$BUILD/web-his" && exec node_modules/.bin/vite --host 127.0.0.1 --port 5175 --strictPort) > "$RT/web.log" 2>&1 & PIDS+=($!)
  (cd "$BUILD/frontend" && VITE_API_BASE_URL=http://127.0.0.1:8080 exec node_modules/.bin/vite --host 127.0.0.1 --port 5174 --strictPort) > "$RT/cong.log" 2>&1 & PIDS+=($!)
  # Mật khẩu demo chỉ tồn tại trong database demo, nên đăng nhập được nghĩa là API đang nối đúng chỗ.
  local ok=
  for _ in $(seq 60); do
    if printf '{"username":"admin","password":"%s"}' "$(mat_khau_demo)" | curl -fsS -o /dev/null -H 'Content-Type: application/json' --data-binary @- http://127.0.0.1:8081/api/his/auth/login 2>/dev/null; then ok=1; break; fi
    sleep 1
  done
  [ -n "$ok" ] || loi "API không đăng nhập được vào database demo. Xem $RT/his.log"
  cat <<H
Đã sẵn sàng (database demo, dữ liệu giả):
  Web nhân viên:  http://127.0.0.1:5175
  Web bệnh nhân:  http://127.0.0.1:5174
  Tài khoản:      demo-video/demo.sh tai-khoan
Nhấn Ctrl+C để dừng.
H
  while :; do for p in "${PIDS[@]}"; do kill -0 "$p" 2>/dev/null || loi "Một chương trình đã dừng. Xem các tệp .log trong $RT"; done; sleep 2; done
}

case "${1:-}" in
  khoi-phuc) khoi_phuc ;;
  chay) chay ;;
  may-tinh) bat_sql; moi_truong; build; cd "$RT/app"; exec "$JAVA" -jar "$BUILD/desktop/clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar" ;;
  kiem-tra) DEMO_MAT_KHAU="$(mat_khau_demo)" python3 "$GOC/demo-video/kiem_tra_canh.py" ;;
  dung-video)
    DV="$GOC/demo-video/dung-video"; VD="$RT/video"; RA="$GOC/outputs/video-demo"; mkdir -p "$VD" "$RA"; command -v ffmpeg >/dev/null || loi "Cần cài ffmpeg."
    python3 "$DV/giong-doc.py" "$VD/tieng"
    if [ "${2:-}" != ghep ]; then
      python3 "$DV/anh-minh-hoa.py" "$VD/xquang-minh-hoa.png"; "$0" khoi-phuc
      node "$DV/quay.mjs" "$VD" "$(mat_khau_demo)" "$VD/xquang-minh-hoa.png"
      "$0" chup-may-tinh "$VD/maytinh" "Đón Tiếp" "Khám Bệnh" > "$RT/may-tinh.log" 2>&1
    fi
    python3 "$DV/dung.py" "$VD" lap; node "$DV/lop-chu.mjs" "$VD" "$BUILD/frontend/node_modules/@fontsource-variable/inter/files"
    python3 "$DV/dung.py" "$VD" ve; python3 "$DV/dung.py" "$VD" ghep; cp "$VD"/ra/* "$RA/"; echo "Xong: $RA" ;;
  chup-may-tinh) # dùng khi dựng video: thư mục ra, rồi tên các nút cần bấm
    moi_truong; mkdir -p "$2"; cd "$RT/app"; DEMO_MAT_KHAU="$(mat_khau_demo)" exec "$JAVA" -cp "$BUILD/desktop/clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar" \
      "$GOC/demo-video/dung-video/ChupMayTinh.java" "$2" vn.clinicmanagement.desktop.Main "${@:3}" ;;
  tinh-luong) moi_truong; tinh_luong ;;
  tai-khoan)
    echo "Quản trị: admin | Bác sĩ: bs.khoa, bs.ha, bs.yen, bs.long | Lễ tân: letan | Kỹ thuật viên: ktv | Dược sĩ: duocsi | Thu ngân: thungan"
    echo "Web bệnh nhân: chị Lan, số điện thoại 0900000001"
    echo "Mật khẩu chung: $(mat_khau_demo)" ;;
  tat) docker stop "$MAY" >/dev/null; echo "Đã tắt SQL Server demo." ;;
  xoa) docker rm -f "$MAY" >/dev/null; docker volume rm clinic-demo-video-data >/dev/null; echo "Đã xóa database demo." ;;
  ""|-h|--help) dung_cach ;;
  *) dung_cach >&2; exit 1 ;;
esac
