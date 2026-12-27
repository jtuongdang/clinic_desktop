#!/usr/bin/env bash
# Chạy ứng dụng Desktop Java Swing (tự phát hiện code mới để build lại JAR).
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DIR="$PROJECT_DIR/desktop"
cd "$DIR"

if [ -z "${JAVA_HOME:-}" ] && [ -x /usr/libexec/java_home ]; then
    JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
    [ -z "$JAVA_HOME" ] || export JAVA_HOME
fi
JAVA_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}java"
command -v "$JAVA_BIN" >/dev/null 2>&1 || { echo "Cần cài JDK 17 hoặc đặt JAVA_HOME." >&2; exit 1; }

APP_JAR="$DIR/clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar"
BUILD_REQUIRED=false
if [ ! -f "$APP_JAR" ]; then
    BUILD_REQUIRED=true
elif [ -n "$(find "$DIR/pom.xml" \
    "$DIR/clinic-domain/pom.xml" "$DIR/clinic-domain/src" \
    "$DIR/clinic-application/pom.xml" "$DIR/clinic-application/src" \
    "$DIR/clinic-infrastructure/pom.xml" "$DIR/clinic-infrastructure/src" \
    "$DIR/clinic-desktop/pom.xml" "$DIR/clinic-desktop/src" \
    -type f -newer "$APP_JAR" -print -quit)" ]; then
    BUILD_REQUIRED=true
fi

if [ "$BUILD_REQUIRED" = true ]; then
    echo "Đang đóng gói code mới trước khi mở ứng dụng..."
    if ! (cd "$DIR" && mvn -q -Dmaven.test.skip=true package); then
        echo "Build không thành công. Chưa khởi động ứng dụng; vui lòng kiểm tra lỗi Maven." >&2
        exit 1
    fi
fi

if [ -f "$APP_JAR" ]; then
    echo "=========================================================="
    echo " Khởi động Hệ Thống Quản Lý Phòng Khám (Desktop)          "
    echo " CSDL: dùng DB_* hoặc desktop/db.properties trên máy này  "
    echo " Artifact: clinic-desktop-1.0.0-SNAPSHOT.jar              "
    echo "=========================================================="
    exec "$JAVA_BIN" -jar "$APP_JAR" "$@"
else
    echo "Không tìm thấy JAR Desktop sau khi build." >&2
    exit 1
fi
