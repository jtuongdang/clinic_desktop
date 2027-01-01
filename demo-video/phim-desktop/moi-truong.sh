# Biến môi trường trỏ vào database demo. Dùng chung cho các script trong thư mục này. Gọi bằng "source".
GOC="$(cd "$(dirname "${BASH_SOURCE[0]:-$0}")/../.." && pwd)"; RT="$GOC/.runtime/demo"; LAM="$RT/phim-desktop"; BUILD="$RT/build"
MAY=clinic-demo-video; DB=clinicDb_VideoDemo; CONG=14401
[ -s "$RT/sa" ] && [ -s "$RT/mat-khau" ] || { echo "Chưa có môi trường demo. Chạy demo-video/demo.sh khoi-phuc trước." >&2; return 1; }
unset DB_CONNECTION_STRING DB_DRIVER
export DB_URL="jdbc:sqlserver://127.0.0.1:$CONG;databaseName=$DB;encrypt=true;trustServerCertificate=true" DB_USERNAME=sa
DB_PASSWORD="$(cat "$RT/sa")"; DEMO_MAT_KHAU="$(cat "$RT/mat-khau")"; VNPAY_MOCK_SECRET="$(cat "$RT/qr")"; export DB_PASSWORD DEMO_MAT_KHAU VNPAY_MOCK_SECRET
JAVA_HOME="$(/usr/libexec/java_home -v 17)"; export JAVA_HOME; JAVA="$JAVA_HOME/bin/java"
JAR="$BUILD/desktop/clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar"
sql() { SQLCMDPASSWORD="$DB_PASSWORD" docker exec -i -e SQLCMDPASSWORD "$MAY" sh -c 'exec $(ls /opt/mssql-tools*/bin/sqlcmd | head -1) -C -S localhost -U sa -d "$0" -I -f 65001 -W -h -1 -b -i /dev/stdin' "$1"; }
bat_sql() { docker start "$MAY" >/dev/null; for _ in $(seq 60); do sql master <<<"SELECT 1" >/dev/null 2>&1 && return 0; sleep 1; done; echo "SQL demo không khởi động được." >&2; return 1; }
