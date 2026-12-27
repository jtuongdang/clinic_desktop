# Hệ thống quản lý phòng khám đa khoa

Mã nguồn hệ thống gồm ứng dụng Desktop Java Swing, cổng web bệnh nhân, Web HIS cho nhân viên, hai API Java, dịch vụ phân tích ảnh X-quang PneumoAI và ứng dụng bệnh nhân iOS.

## Cấu trúc

```text
clinic_desktop/
├── desktop/                  # Maven: domain, application, infrastructure, desktop, api, springboot
├── frontend/                 # Cổng web người bệnh: React, TypeScript, Vite
├── web-his/                  # Web HIS nhân viên: React, TypeScript, Vite
├── ai-services/cxr-pneumoai/  # FastAPI, U-Net++, YOLO và trọng số Git LFS
├── ios-patient/              # Ứng dụng SwiftUI và dự án Xcode
├── run-api.sh                # Khởi động hai API 8080 và 8081
├── run-web-patient.sh        # Cổng web bệnh nhân 5174
├── run-web-admin.sh          # Web HIS 5175
└── run-ai-cxr.sh             # Dịch vụ AI 8000
```

Các lệnh Maven chạy trong `desktop/`. Các script `run-*.sh` ở thư mục gốc dùng Bash trên macOS/Linux. Trên Windows có thể chạy các JAR và lệnh npm/Python trực tiếp.

## Tải mã nguồn và trọng số AI

Cài Git và Git LFS trước khi clone. Hai file trọng số được quản lý bằng Git LFS; bản Download ZIP có thể chỉ chứa con trỏ LFS tùy cấu hình GitHub.

```bash
git lfs install
git clone https://github.com/jtuongdang/clinic_desktop.git
cd clinic_desktop
git lfs pull
git lfs ls-files
```

Phải có `ai-services/cxr-pneumoai/weights/best_unet_plus_plus.pth` khoảng 213 MB và `best_B_m1280.pt` khoảng 41 MB. File chỉ vài trăm byte là con trỏ, chưa phải trọng số đã tải.

## Môi trường

- JDK 17 và Maven để biên dịch sáu mô-đun Java.
- SQL Server và một cơ sở dữ liệu riêng cho chạy thử.
- Node.js 22.12 trở lên và npm cho hai giao diện web.
- Python 3.11 để cài các phiên bản PyTorch trong `requirements.txt`.
- Xcode trên macOS nếu chạy ứng dụng iOS.

## Cấu hình và biên dịch Java

Tạo cơ sở dữ liệu thử trong SQL Server, sau đó đặt `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` theo máy cài đặt. Các tiến trình Java phải dùng cùng cơ sở dữ liệu. Ví dụ Bash dưới đây dùng tên `clinicDb_DoAn2`; thay tài khoản và mật khẩu trước khi chạy.

```bash
export DB_URL='jdbc:sqlserver://127.0.0.1:1433;databaseName=clinicDb_DoAn2;encrypt=true;trustServerCertificate=true'
export DB_USERNAME='YOUR_LOCAL_DB_USER'
export DB_PASSWORD='SET_LOCALLY'
export CLINIC_CXR_AI_URL='http://127.0.0.1:8000'
cd desktop
mvn -Dmaven.test.skip=true clean package
java -cp clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay
java -jar clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar
```

Lệnh migration tạo cấu trúc và dữ liệu khởi tạo trong cơ sở dữ liệu đã tạo, đồng thời ghi phiên bản vào `__schema_migrations`. Dừng và kiểm tra nếu migration báo lỗi. Tài khoản seed là `admin` hoặc `tiennv`, mật khẩu `Password123!` theo migration V2/V3; chỉ áp dụng cho cơ sở dữ liệu mới dùng seed mặc định.

Có thể dùng `desktop/db.properties` thay cho các biến môi trường khi chạy trực tiếp JAR. File mẫu nằm tại `desktop/clinic-infrastructure/src/main/resources/db.properties.example`. Các biến môi trường có quyền ưu tiên cao hơn cấu hình file. Không đưa cấu hình chứa mật khẩu thật lên Git.

## Chạy API và web

Từ thư mục gốc repository, mở từng Terminal riêng. Mỗi Terminal chạy Java cần cùng các biến kết nối SQL Server ở trên. Script API tự tạo JWT secret cục bộ trong `.runtime/` khi chưa cấu hình.

```bash
# Terminal API: chạy cả patient API 8080 và HIS API 8081
./run-api.sh --build
```

```bash
# Terminal web bệnh nhân
./run-web-patient.sh
```

```bash
# Terminal Web HIS
./run-web-admin.sh
```

| Thành phần | Địa chỉ |
| --- | --- |
| Cổng web bệnh nhân | http://127.0.0.1:5174 |
| Web HIS nhân viên | http://127.0.0.1:5175 |
| Kiểm tra patient API | http://127.0.0.1:8080/api/health |
| Kiểm tra HIS API | http://127.0.0.1:8081/api/his/health |
| Giao diện AI / trạng thái mô hình | http://127.0.0.1:8000 / http://127.0.0.1:8000/health |

`desktop/run-api.sh` là script cũ chỉ chạy patient API. Để chạy đầy đủ hai API, dùng script `run-api.sh` ở thư mục gốc. Khi đặt `VITE_API_BASE_URL`, cổng bệnh nhân gửi dữ liệu đến API; nếu bỏ cấu hình này và chạy Vite thủ công, giao diện có thể chuyển sang dữ liệu trình diễn cục bộ.

## Chạy AI

Tạo môi trường Python mới trên máy cài đặt; không sao chép môi trường `venv` từ máy khác. Trước khi chạy, hoàn tất `git lfs pull`.

```bash
cd ai-services/cxr-pneumoai
python3.11 -m venv venv
./venv/bin/python -m pip install --upgrade pip
./venv/bin/python -m pip install -r requirements.txt
./venv/bin/python -m uvicorn main:app --host 127.0.0.1 --port 8000
```

Trên Windows, thay `python3.11` bằng `py -3.11` và `./venv/bin/python` bằng `venv\Scripts\python.exe`. Endpoint `/health` phải trả `unet_model_loaded: true` và `yolo_model_loaded: true`. Thư mục `test_images/demo_cases_raw/` có năm ảnh mẫu. Desktop và HIS gọi AI qua `CLINIC_CXR_AI_URL`, mặc định là cổng 8000.

PneumoAI là chức năng thử nghiệm hỗ trợ xem ảnh và tạo gợi ý để người dùng rà soát. Kết quả thử trên ảnh mẫu không thay thế đánh giá độ chính xác chẩn đoán.

Xem thêm [mã và ghi chú AI](ai-services/cxr-pneumoai/README.md), [cổng bệnh nhân](frontend/README.md), [ứng dụng iOS](ios-patient/README.md) và [Desktop](desktop/README.md).

## Kiểm tra mã nguồn

```bash
cd desktop
mvn -Djava.awt.headless=true clean verify
```

Ở mỗi thư mục `frontend/` và `web-his/`, chạy `npm ci` rồi `npm run build`. Các bài kiểm thử yêu cầu SQL Server hoặc giao diện đồ họa có điều kiện chạy riêng; kết quả build không thay thế nghiệm thu toàn bộ luồng trên dữ liệu thử.
