# Hệ thống quản lý phòng khám đa khoa

Mã nguồn gồm ứng dụng Desktop Java Swing, cổng web bệnh nhân, Web HIS dành cho nhân viên, hai API Java, dịch vụ AI X-quang PneumoAI và ứng dụng bệnh nhân iOS. README này là tài liệu Markdown chính của dự án, bao gồm cấu trúc, cài đặt, khởi chạy và kiểm tra kết nối.

## 1. Cấu trúc và địa chỉ truy cập

| Thư mục / thành phần | Công nghệ | Địa chỉ mặc định |
| --- | --- | --- |
| `desktop/clinic-domain` | Thực thể và quy tắc nghiệp vụ Java | Thư viện dùng chung |
| `desktop/clinic-application` | Điều phối nghiệp vụ và phân quyền | Thư viện dùng chung |
| `desktop/clinic-infrastructure` | JDBC, SQL Server và migration | Kết nối SQL Server |
| `desktop/clinic-desktop` | Java Swing | Ứng dụng trên máy tính |
| `desktop/clinic-api` | Java HttpServer; API bệnh nhân và QR mô phỏng | `http://127.0.0.1:8080` |
| `desktop/clinic-springboot` | Spring Boot; API nhân viên HIS | `http://127.0.0.1:8081` |
| `frontend/` | React, TypeScript, Vite; cổng bệnh nhân | `http://127.0.0.1:5174` |
| `web-his/` | React, TypeScript, Vite; Web HIS | `http://127.0.0.1:5175` |
| `ai-services/cxr-pneumoai/` | FastAPI, PyTorch, U-Net++, YOLO | `http://127.0.0.1:8000` |
| `ios-patient/` | SwiftUI và dự án Xcode | Sử dụng API bệnh nhân cổng 8080 |

Desktop truy cập tầng hạ tầng JDBC trong cùng tiến trình. Cổng bệnh nhân và iOS dùng API 8080. Web HIS dùng API 8081; Vite chuyển tiếp `/api` đến API này. Desktop gọi AI trực tiếp; Web HIS gọi thông qua API HIS. Các ứng dụng Java sử dụng cùng cơ sở dữ liệu đã cấu hình.

## 2. Chuẩn bị môi trường

- Git và Git LFS để tải mã nguồn cùng trọng số AI.
- JDK 17 và Maven. Chạy `java -version` và `mvn -version`; Maven cần dùng JDK đã chọn.
- SQL Server, tài khoản SQL có quyền sử dụng cơ sở dữ liệu thử. Tài khoản khởi tạo cần quyền tạo bảng, khóa và chỉ mục để chạy migration.
- Node.js 22.12 trở lên và npm.
- Python 3.11 để dùng các phiên bản PyTorch trong `requirements.txt`.
- Xcode trên macOS nếu chạy iOS. Các phần Desktop, web và AI không yêu cầu Xcode.
- Khuyến nghị RAM 16 GB khi chạy đồng thời SQL Server, hai API và AI. Cần Internet để tải thư viện và trọng số lần đầu.

Trên Windows có thể cài SQL Server Developer/Express và dùng SQL Server Management Studio. Trên macOS cần một SQL Server có thể truy cập, chẳng hạn máy chủ riêng hoặc môi trường Docker tương thích. Nếu SQL Server đã có dữ liệu, sử dụng cơ sở dữ liệu thử riêng; không chạy các script reset hoặc dọn dữ liệu để cài ứng dụng.

## 3. Tải mã nguồn và trọng số

Cài Git LFS rồi chạy:

```bash
git lfs install
git clone https://github.com/jtuongdang/clinic_desktop.git
cd clinic_desktop
git lfs pull
git lfs fsck
```

Repository riêng tư yêu cầu tài khoản GitHub đã được cấp quyền. Không đưa token GitHub vào đường dẫn clone hoặc file cấu hình dự án.

Hai file sau phải được tải đầy đủ:

| File trong `ai-services/cxr-pneumoai/weights/` | Kích thước xấp xỉ |
| --- | --- |
| `best_unet_plus_plus.pth` | 213 MB |
| `best_B_m1280.pt` | 41 MB |

File chỉ vài trăm byte và bắt đầu bằng `version https://git-lfs.github.com/spec/v1` là con trỏ LFS. Khi gặp trường hợp này, chạy lại `git lfs pull` và kiểm tra quyền truy cập. Download ZIP có thể chỉ chứa con trỏ, tùy cấu hình GitHub.

## 4. Tạo database và cấu hình cục bộ

Trong SQL Server Management Studio hoặc công cụ truy vấn SQL, tạo một cơ sở dữ liệu thử:

```sql
IF DB_ID(N'clinicDb_DoAn2') IS NULL
    CREATE DATABASE clinicDb_DoAn2;
GO
```

Từ thư mục gốc dự án, sao chép file mẫu.

macOS/Linux:

```bash
cp desktop/clinic-infrastructure/src/main/resources/db.properties.example desktop/db.properties
chmod 600 desktop/db.properties
```

Windows PowerShell:

```powershell
Copy-Item desktop\clinic-infrastructure\src\main\resources\db.properties.example desktop\db.properties
notepad desktop\db.properties
```

Sửa `desktop/db.properties` bằng tài khoản SQL của máy cài đặt:

```properties
db.url=jdbc:sqlserver://127.0.0.1:1433;databaseName=clinicDb_DoAn2;encrypt=true;trustServerCertificate=true
db.username=YOUR_LOCAL_DB_USER
db.password=SET_LOCALLY
db.driver=com.microsoft.sqlserver.jdbc.SQLServerDriver
db.pool.maxSize=10
```

`YOUR_LOCAL_DB_USER` và `SET_LOCALLY` là chỗ cần thay. Không dùng mật khẩu tài khoản đăng nhập ứng dụng làm mật khẩu SQL Server. Mật khẩu SQL của máy phát triển không được cung cấp trong repository.

Các biến `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` có thể ghi đè file. Nếu từng cấu hình `DB_CONNECTION_STRING`, hãy kiểm tra hoặc bỏ biến này vì nó được ưu tiên khi tạo kết nối. Không đưa mật khẩu SQL hoặc khóa JWT vào biến `VITE_*`: các biến đó thuộc phần mã chạy trên trình duyệt.

File cấu hình thật bị Git bỏ qua và không được đóng gói vào JAR hạ tầng. Giữ cấu hình tại `desktop/db.properties` hoặc cung cấp các biến môi trường khi chạy. Không sao chép mật khẩu thật vào file `.example`.

## 5. Biên dịch và khởi tạo cấu trúc dữ liệu

Từ thư mục gốc repository:

```bash
mvn -f desktop/pom.xml -Dmaven.test.skip=true clean package
java -cp desktop/clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay
```

Chỉ thực hiện bước sau khi Maven báo `BUILD SUCCESS`. Migration sử dụng danh sách script được đăng ký trong mã nguồn và ghi kết quả vào `__schema_migrations`. Nó tạo cấu trúc cùng dữ liệu ban đầu trong database đã tạo. Nếu migration báo lỗi, kiểm tra kết nối và quyền SQL trước khi tiếp tục; không tự xóa bảng theo dõi migration để chạy lại.

Với database mới dùng seed V2/V3, tài khoản ứng dụng mẫu là `admin` hoặc `tiennv`, mật khẩu `Password123!`. Đây là thông tin của tài khoản ứng dụng thử nghiệm, không phải mật khẩu SQL. Database được phục hồi từ bản khác có thể dùng tài khoản khác.

Các script trong `desktop/scripts/` phục vụ những đợt tạo dữ liệu và kiểm thử riêng. Một số script gắn tên database hoặc có thao tác reset. Không chạy toàn bộ thư mục script như một bước cài đặt. Dữ liệu nhiều tháng trên máy phát triển không tự xuất hiện chỉ bằng cách clone mã nguồn.

## 6. Chạy Desktop và hai API trên macOS/Linux

Mở các Terminal từ thư mục gốc dự án. Mỗi lệnh chạy trong một Terminal riêng:

```bash
./run-desktop.sh
```

```bash
./run-api.sh --build
```

`run-api.sh` ở thư mục gốc chạy cả API bệnh nhân 8080 và HIS 8081. Script tự tạo khóa ngẫu nhiên riêng cho máy tại `.runtime/api-jwt-secret` và `.runtime/vnpay-mock-secret` nếu chưa có. HIS dùng `CLINIC_HIS_JWT_SECRET`, mặc định do script lấy từ khóa API cục bộ. Các file này có quyền đọc hạn chế và bị Git bỏ qua.

Trên macOS, khi chưa đặt `JAVA_HOME`, các script Java tìm JDK 17 đã cài qua `/usr/libexec/java_home`. Nếu máy không tìm được JDK, đặt `JAVA_HOME` theo thư mục JDK 17 của máy.

`desktop/run-api.sh` là script cũ chỉ chạy API bệnh nhân. Dùng script ở thư mục gốc để khởi động đủ hai API. Nhấn Ctrl+C trong Terminal API sẽ dừng cả hai API do script đó khởi động.

Nếu xuất hiện `Permission denied`, cấp quyền chạy cho script:

```bash
chmod +x run-*.sh desktop/run-app.sh ai-services/cxr-pneumoai/run.sh
```

## 7. Chạy Java trên Windows PowerShell

Các script `.sh` không bắt buộc trên Windows. Sau khi hoàn thành bước build và migration, mở Terminal Desktop tại thư mục gốc:

```powershell
Set-Location desktop
java -jar clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar
```

Mở một PowerShell khác tại thư mục gốc để chuẩn bị khóa cục bộ và chạy API bệnh nhân:

```powershell
New-Item -ItemType Directory -Force .runtime | Out-Null
foreach ($name in @('api-jwt-secret', 'vnpay-mock-secret')) {
    $path = Join-Path '.runtime' $name
    if (-not (Test-Path $path)) {
        $bytes = New-Object byte[] 32
        $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
        $rng.GetBytes($bytes)
        $rng.Dispose()
        $hex = [System.BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
        [System.IO.File]::WriteAllText((Join-Path (Get-Location) $path), $hex)
    }
}
$env:API_JWT_SECRET = (Get-Content .runtime/api-jwt-secret -Raw).Trim()
$env:VNPAY_MOCK_SECRET = (Get-Content .runtime/vnpay-mock-secret -Raw).Trim()
$env:API_FACILITY_ID = '1'
$env:API_CORS_ORIGIN = 'http://127.0.0.1:5174'
Set-Location desktop
java -jar clinic-api/target/clinic-api-1.0.0-SNAPSHOT.jar
```

Mở PowerShell HIS tại thư mục gốc:

```powershell
$env:CLINIC_HIS_JWT_SECRET = (Get-Content .runtime/api-jwt-secret -Raw).Trim()
$env:CLINIC_CXR_AI_URL = 'http://127.0.0.1:8000'
Set-Location desktop
java -jar clinic-springboot/target/clinic-springboot-1.0.0-SNAPSHOT.jar
```

Khóa HIS phải được cấu hình riêng và có ít nhất 32 ký tự. Không còn khóa mặc định dùng chung trong cấu hình Spring. Khi chạy Java bằng IDE, khai báo các biến môi trường tương ứng trong Run Configuration hoặc chạy API qua script gốc.

## 8. Chạy hai giao diện web

macOS/Linux, từ thư mục gốc, hai Terminal riêng:

```bash
./run-web-patient.sh
```

```bash
./run-web-admin.sh
```

Các script tự chạy `npm ci` khi chưa có thư viện. Trên Windows, hoặc khi muốn chạy trực tiếp bằng npm:

```powershell
Set-Location frontend
npm ci
$env:VITE_API_BASE_URL = 'http://127.0.0.1:8080'
npm run dev -- --host 127.0.0.1 --port 5174 --strictPort
```

Terminal khác cho Web HIS:

```powershell
Set-Location web-his
npm ci
npm run dev -- --host 127.0.0.1 --port 5175 --strictPort
```

Trên Bash, thay dòng đặt biến PowerShell bằng `export VITE_API_BASE_URL='http://127.0.0.1:8080'`. Có thể sao chép `frontend/.env.example` thành `frontend/.env.local` thay cho việc đặt biến trong Terminal; khởi động lại Vite sau khi thay đổi.

Dùng nhất quán địa chỉ `127.0.0.1` và các cổng trên khi kiểm tra. Nếu cổng bệnh nhân không có `VITE_API_BASE_URL`, giao diện có thể dùng dữ liệu lưu cục bộ trên trình duyệt; việc tạo lịch trong chế độ này chưa xác nhận lịch đã được lưu vào SQL Server.

## 9. Cài và chạy AI

Tạo môi trường Python mới trên máy cài đặt; không dùng lại `venv` sao chép từ hệ điều hành khác. Hoàn tất `git lfs pull` trước khi kiểm tra mô hình.

macOS/Linux:

```bash
cd ai-services/cxr-pneumoai
python3.11 -m venv venv
./venv/bin/python -m pip install --upgrade pip
./venv/bin/python -m pip install -r requirements.txt
./venv/bin/python -m uvicorn main:app --host 127.0.0.1 --port 8000
```

Windows PowerShell:

```powershell
Set-Location ai-services/cxr-pneumoai
py -3.11 -m venv venv
.\venv\Scripts\python.exe -m pip install --upgrade pip
.\venv\Scripts\python.exe -m pip install -r requirements.txt
.\venv\Scripts\python.exe -m uvicorn main:app --host 127.0.0.1 --port 8000
```

Khi đã có môi trường Python hợp lệ trên macOS/Linux, có thể dùng `./run-ai-cxr.sh` từ thư mục gốc. Dịch vụ tạo ảnh kết quả trong `ai-services/cxr-pneumoai/results/`.

Mở `http://127.0.0.1:8000/health`. Cần có `unet_model_loaded: true` và `yolo_model_loaded: true`; chỉ thấy `status: online` chưa xác nhận đủ mô hình. Thiết bị xử lý có thể là CPU, MPS hoặc CUDA tùy máy và môi trường. Thư mục `test_images/demo_cases_raw/` có năm ảnh mẫu để kiểm tra.

Desktop và HIS mặc định gọi AI ở `http://127.0.0.1:8000`. Nếu đổi địa chỉ dịch vụ, đặt `CLINIC_CXR_AI_URL` cho các tiến trình Java rồi khởi động lại. Trên Desktop, hộp thoại ảnh CĐHA có chức năng phân tích và xem lớp ảnh. Trên Web HIS, kết quả AI có thể được chèn vào nháp để người dùng rà soát trước khi lưu.

PneumoAI là chức năng thử nghiệm hỗ trợ xem ảnh và gợi ý nội dung. Kết quả chạy trên năm ảnh mẫu không thay thế việc đánh giá độ chính xác chẩn đoán hoặc kết luận chuyên môn. Các chỉ số ước tính được cài trong `app/core/clinical_metrics.py`.

## 10. Kiểm tra sau khi khởi động

| Kiểm tra | Kết quả cần thấy |
| --- | --- |
| `http://127.0.0.1:8080/api/health` | JSON có `status: ok` |
| `http://127.0.0.1:8080/api/public/departments` | Đọc được danh mục từ database |
| `http://127.0.0.1:8081/api/his/health` | JSON có `status: ok` |
| Web bệnh nhân 5174 | Mở giao diện; dữ liệu API tải được |
| Web HIS 5175 | Đăng nhập và chọn phạm vi làm việc được |
| AI `/health` | Hai mô hình được nạp |
| Phân tích ảnh mẫu AI | Có dữ liệu kết quả và bốn lớp ảnh |
| Desktop | Mở màn hình đăng nhập; đăng nhập được bằng tài khoản trong database |

API health có thể trả lời khi SQL Server chưa kết nối được, vì vậy cần kiểm tra thêm danh mục và đăng nhập. Lịch bác sĩ và dữ liệu chấm công được tạo cho những ngày cụ thể; không có giờ trống hoặc hàng chờ vào ngày hiện tại chưa đủ để kết luận lỗi cài đặt.

## 11. iOS và các API chính

Mở `ios-patient/ClinicPatient.xcodeproj` bằng Xcode, chọn scheme `ClinicPatient` và iOS Simulator. `ClinicAPIBaseURL` trong `ClinicPatient/Info.plist` mặc định trỏ đến `http://127.0.0.1:8080`. Máy thật cần địa chỉ mạng của máy chạy API và cấu hình mạng phù hợp; `127.0.0.1` trên điện thoại không phải máy tính.

Ứng dụng có năm thẻ Trang chủ, Đặt khám, Lịch hẹn, Sổ y bạ và Cá nhân. Một số giới hạn hiện tại: lịch hẹn/sổ y bạ lấy trang đầu tối đa 100 dòng; chưa có API đổi mật khẩu, danh sách hóa đơn hay hồ sơ BHYT riêng. Số điện thoại là tài khoản đăng nhập; thông tin BHYT khi đặt khám được lưu trong lý do lịch hẹn theo cách xử lý của phiên bản hiện tại.

Các API bệnh nhân gồm `/api/auth/register`, `/api/auth/login`, `/api/auth/me`, `/api/auth/profile`, `/api/auth/appointments`, `/api/auth/visits`. Danh mục và đặt khám công khai nằm dưới `/api/public/`. Hủy lịch cá nhân dùng `PATCH /api/auth/appointments/{code}/cancel`. HIS có đăng nhập và chọn phạm vi qua `/api/his/auth/login` và `/api/his/auth/select-scope`.

## 12. Lỗi cài đặt thường gặp

| Hiện tượng | Cách kiểm tra |
| --- | --- |
| Maven hoặc Java không đúng phiên bản | Kiểm tra `java -version`, `mvn -version`, `JAVA_HOME` |
| Không đăng nhập được SQL | Kiểm tra tài khoản SQL, chế độ xác thực, cổng và `desktop/db.properties`; không dùng mật khẩu tài khoản demo ứng dụng |
| Không tìm thấy bảng | Chạy migration bằng đúng JAR và đúng database; kiểm tra log migration |
| HIS báo thiếu khóa cấu hình | Dùng script API gốc hoặc đặt `CLINIC_HIS_JWT_SECRET` riêng |
| API báo cổng đang sử dụng | Dừng đúng tiến trình cũ của dự án; không khởi động hai bản API cùng cổng |
| Web không thấy lịch ở quầy | Kiểm tra `VITE_API_BASE_URL`, API và database dùng chung |
| AI nạp mô hình thất bại | Kiểm tra Python 3.11, `pip install -r requirements.txt`, Git LFS và kích thước hai file trọng số |
| AI trả lỗi kết nối | Kiểm tra cổng 8000 và `CLINIC_CXR_AI_URL`; khởi động lại Java sau khi đổi biến |
| iOS Simulator không kết nối | Dùng patient API 8080, không dùng HIS API 8081 |

## 13. Kiểm thử và dữ liệu cục bộ

Biên dịch để chạy thử: `mvn -f desktop/pom.xml -Dmaven.test.skip=true clean package`. Kiểm thử Java có thể chạy bằng `mvn -f desktop/pom.xml -Djava.awt.headless=true clean verify`. Một số test cần SQL Server, môi trường giao diện hoặc dữ liệu riêng; kết quả đóng gói không thay thế kiểm thử toàn bộ nghiệp vụ.

Mỗi giao diện web có thể kiểm tra bằng `npm ci` và `npm run build` tại thư mục tương ứng. Python có thể kiểm tra cú pháp trước khi chạy dịch vụ; kiểm tra AI thực tế vẫn cần nạp đủ trọng số và phân tích ảnh mẫu.

Git bỏ qua mật khẩu cấu hình, `.env` cục bộ, `.runtime`, backup SQL, dữ liệu tải lên, kết quả AI và thư mục build. Không thêm các file đó bằng `git add -f`. Giữ nguyên các file `.example` ở dạng mẫu. Sau khi lịch sử Git được làm sạch, các bản clone cũ cần clone lại hoặc đồng bộ đúng lịch sử mới trước khi tiếp tục đẩy code; không đẩy lại các nhánh cũ chứa cấu hình riêng.

## 14. Hình ảnh và giấy phép

Logo giao diện web được lấy từ tài nguyên logo của dự án Desktop. Các ảnh minh họa cổng bệnh nhân được tạo bằng ImageGen, thể hiện nhân vật giả định, không phải nhân viên hay bệnh nhân thật. Các tên, số liệu và dữ liệu seed dùng cho trình diễn cần được thay bằng thông tin đã được phê duyệt trước khi triển khai thực tế.

Giấy phép mã nguồn của dự án nằm trong file [LICENSE](LICENSE), theo PolyForm Noncommercial 1.0.0. Việc sử dụng thư viện và mô hình bên thứ ba vẫn phải tuân thủ giấy phép tương ứng.
