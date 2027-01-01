#!/usr/bin/env bash
# API bệnh nhân (cổng 8080) trên database demo, cần cho cảnh quét QR VNPay mô phỏng.
set -euo pipefail
source "$(dirname "$0")/moi-truong.sh"
API_JWT_SECRET="$(cat "$RT/jwt")"; export API_JWT_SECRET API_PORT=8080 API_FACILITY_ID=1
cd "$RT/app"; exec "$JAVA" -jar "$BUILD/desktop/clinic-api/target/clinic-api-1.0.0-SNAPSHOT.jar" > "$LAM/api.log" 2>&1
