English | [Tiếng Việt](#tiếng-việt)

[Full setup guide (Vietnamese)](#full-setup-guide-vietnamese) · [Project report (PDF)](docx/BaoCao_QLPhongKhamTuNhan_DA2_DaChinhSuaQuyDinh.pdf) · [Diagrams](docx/pngA3/)

# Clinic Desktop

> **One clinic, one database, four ways in.** A Swing desktop app for staff, a web version for staff, a patient portal and an iOS app, with an experimental X-ray assistant.

[![License: PolyForm Noncommercial](https://img.shields.io/badge/License-PolyForm%20NC%201.0.0-yellow.svg)](LICENSE)
[![X-ray service: AGPL-3.0](https://img.shields.io/badge/X--ray%20service-AGPL--3.0-blue.svg)](ai-services/cxr-pneumoai/LICENSE)
[![Maven Verify](https://github.com/jtuongdang/clinic_desktop/actions/workflows/maven-verify.yml/badge.svg)](https://github.com/jtuongdang/clinic_desktop/actions/workflows/maven-verify.yml)
![Java 17](https://img.shields.io/badge/Java-17-e76f00)
![Spring Boot](https://img.shields.io/badge/API-Spring%20Boot-6db33f)
![React](https://img.shields.io/badge/Web-React%2019-3178c6)
![SwiftUI](https://img.shields.io/badge/iOS-SwiftUI-f05138)
![SQL Server](https://img.shields.io/badge/Database-SQL%20Server-cc2927)

![Examination screen with the patient queue and medical record](desktop/docs/screenshots/examination.webp)

---

## Overview

Clinic Desktop covers a patient's visit from the front desk to the cashier. Every app works on the same SQL Server database, so a booking made on the web can reach the reception desk.

```
Patient books on the web or iPhone
  → Reception checks them in
  → Doctor examines, orders tests or X-rays, prescribes
  → Pharmacy and lab handle their part
  → Cashier collects payment, or the patient pays by simulated QR
```

The interface is in Vietnamese. This is a student project and uses sample data.

---

## Showcase

**Billing on the desktop app**

![Billing screen with services, payment method and totals](desktop/docs/screenshots/billing.webp)

---

## Features

- **Reception**: registration, queues and appointments
- **Examination**: medical records, orders and prescriptions
- **Lab and imaging**: samples, results and image viewing
- **Pharmacy and supply cabinets**
- **Billing**: receipts, refunds and simulated VNPay QR payment
- **HR, reports and printing**
- **Permissions** by facility, role and department
- **X-ray assistant**: U-Net++ and YOLO suggest regions to look at; a person writes the conclusion

> The X-ray assistant is experimental and is not a diagnostic device.

### What runs where

| Part | Technology | Address |
| --- | --- | --- |
| Desktop app | Java Swing | On your computer |
| Patient API | Java | `http://127.0.0.1:8080` |
| Staff API | Spring Boot | `http://127.0.0.1:8081` |
| Patient portal | React, TypeScript | `http://127.0.0.1:5174` |
| Staff web app | React, TypeScript | `http://127.0.0.1:5175` |
| X-ray service | FastAPI, PyTorch | `http://127.0.0.1:8000` |
| iOS app | SwiftUI | Uses the patient API |

---

## Installation

These steps are for macOS and Linux. For Windows, follow the [full setup guide](#full-setup-guide-vietnamese).

You need Git LFS, JDK 17, Maven, SQL Server and Node.js 22.12 or later. The X-ray service also needs Python 3.11, and the iOS app needs Xcode.

**1. Get the code and model weights**

```bash
git lfs install
git clone https://github.com/jtuongdang/clinic_desktop.git
cd clinic_desktop
git lfs pull
```

**2. Create the database**

Create an empty SQL Server database named `clinicDb_DoAn2`, then run [clinic_database_full.sql](desktop/scripts/clinic_database_full.sql) in it. The script should report 83 tables.

**3. Set the connection**

```bash
cp desktop/clinic-infrastructure/src/main/resources/db.properties.example desktop/db.properties
chmod 600 desktop/db.properties
```

Edit `desktop/db.properties` with your SQL Server login. Git ignores this file.

**4. Build**

```bash
mvn -f desktop/pom.xml -Dmaven.test.skip=true clean package
```

---

## Usage

Start only what you need, each in its own terminal:

```bash
./run-desktop.sh          # Desktop app
./run-api.sh --build      # Both APIs
./run-web-patient.sh      # Patient portal
./run-web-admin.sh        # Staff web app
```

The X-ray service needs its own Python environment the first time:

```bash
cd ai-services/cxr-pneumoai
python3.11 -m venv venv
./venv/bin/python -m pip install -r requirements.txt
cd ../..
./run-ai-cxr.sh
```

For the iOS app, open `ios-patient/ClinicPatient.xcodeproj` and run the `ClinicPatient` scheme in the simulator.

Sample staff accounts are listed in the [setup guide](#full-setup-guide-vietnamese). Change them before using anything but sample data.

---

## Testing

```bash
mvn -f desktop/pom.xml -Djava.awt.headless=true clean verify
```

Some tests need SQL Server or a graphical session.

---

## File structure

```
clinic_desktop/
├── desktop/
│   ├── clinic-domain/          # Entities and business rules
│   ├── clinic-application/     # Use cases and permissions
│   ├── clinic-infrastructure/  # SQL Server access and migrations
│   ├── clinic-desktop/         # Swing app
│   ├── clinic-api/             # Patient API
│   ├── clinic-springboot/      # Staff API
│   └── scripts/                # Full database script
├── frontend/                   # Patient portal
├── web-his/                    # Staff web app
├── ios-patient/                # iOS app
├── ai-services/cxr-pneumoai/   # X-ray service
└── docx/                       # Report and diagrams
```

---

## Troubleshooting

| Symptom | Cause | Fix |
|---------|-------|-----|
| Cannot sign in to SQL Server | Wrong login, port or authentication mode | Check `desktop/db.properties` and enable Mixed Mode |
| Tables are missing | The app points to another database | Check the name in `db.url` |
| X-ray models do not load | The weights are Git LFS pointers | Run `git lfs pull`; expect about 213 MB and 41 MB |
| Web bookings do not reach the desk | The portal is using browser storage | Check `VITE_API_BASE_URL` and that the API is running |

More cases are in the [setup guide](#full-setup-guide-vietnamese).

---

## Full setup guide (Vietnamese)

<details>
<summary><strong>Hướng dẫn cài đặt chi tiết cho Windows, macOS và Linux</strong></summary>

Mã nguồn gồm ứng dụng Desktop Java Swing, cổng web bệnh nhân, Web HIS dành cho nhân viên, hai API Java, dịch vụ AI X-quang PneumoAI và ứng dụng bệnh nhân iOS. Tài liệu này gồm cấu trúc, cài đặt, khởi chạy và kiểm tra kết nối.

### Hướng dẫn cài đặt từ máy mới

Đường dẫn trong các lệnh được tính từ thư mục gốc `clinic_desktop`, trừ những đoạn đã có lệnh chuyển thư mục. Mỗi tiến trình chạy lâu cần một cửa sổ Terminal hoặc PowerShell riêng. Khi mở cửa sổ mới, chuyển vào thư mục gốc trước khi thực hiện đoạn lệnh tương ứng.

Thứ tự thực hiện:

1. Cài phần mềm ở mục 2, sau đó tải mã nguồn và trọng số bằng Git LFS ở mục 3.
2. Tạo database, cấu hình kết nối và cài bằng SQL Full theo mục 4 và 5.1.
3. Cài, bật AI theo mục 9 và kiểm tra đủ hai mô hình đã được nạp.
4. Trên **Windows**, chạy Desktop và hai API theo mục 7; chạy hai giao diện web theo mục 8.
5. Trên **macOS/Linux**, chạy Desktop và hai API theo mục 6; chạy hai giao diện web theo mục 8.
6. Kiểm tra đăng nhập, dữ liệu SQL và AI tích hợp theo mục 10. Nếu có lỗi, đối chiếu mục 12.

Tài khoản SQL và các khóa chạy thử được tạo riêng trên máy cài đặt.

### 1. Cấu trúc và địa chỉ truy cập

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

### 2. Chuẩn bị môi trường

- Git và Git LFS để tải mã nguồn cùng trọng số AI.
- JDK 17 và Maven. Chạy `java -version` và `mvn -version`; Maven cần dùng JDK đã chọn.
- SQL Server, tài khoản SQL có quyền sử dụng cơ sở dữ liệu thử. Tài khoản khởi tạo cần quyền tạo bảng, khóa và chỉ mục để chạy migration.
- Node.js 22.12 trở lên và npm.
- Python 3.11 để dùng các phiên bản PyTorch trong `requirements.txt`.
- Xcode trên macOS nếu chạy iOS. Các phần Desktop, web và AI không yêu cầu Xcode.
- Khuyến nghị RAM 16 GB khi chạy đồng thời SQL Server, hai API và AI. Cần Internet để tải thư viện và trọng số lần đầu.

Trên Windows có thể cài SQL Server Developer/Express và dùng SQL Server Management Studio. Trên macOS cần một SQL Server có thể truy cập, chẳng hạn máy chủ riêng hoặc môi trường Docker tương thích. Nếu SQL Server đã có dữ liệu, sử dụng cơ sở dữ liệu thử riêng; không chạy các script reset hoặc dọn dữ liệu để cài ứng dụng.

#### Nguồn tải và kiểm tra môi trường

| Phần mềm | Nguồn tải chính thức |
| --- | --- |
| Git | [git-scm.com](https://git-scm.com/downloads) |
| Git LFS | [git-lfs.com](https://git-lfs.com/) |
| JDK 17 | [Eclipse Temurin 17](https://adoptium.net/temurin/releases/?version=17) |
| Maven | [Apache Maven](https://maven.apache.org/download.cgi) |
| SQL Server | [Microsoft SQL Server](https://www.microsoft.com/sql-server/sql-server-downloads) |
| Công cụ SQL | [SQL Server Management Studio](https://learn.microsoft.com/sql/ssms/download-sql-server-management-studio-ssms) |
| Node.js | [nodejs.org](https://nodejs.org/en/download) |
| Python 3.11 | [python.org](https://www.python.org/downloads/) |

Trên Windows, chọn thêm Python vào PATH khi cài. Với Maven, thêm thư mục `bin` vào PATH. Sau khi cài, mở lại Terminal/PowerShell rồi kiểm tra:

```text
java -version
javac -version
mvn -version
node -v
npm -v
git --version
git lfs version
```

Java và phiên bản Java mà Maven báo phải là JDK 17. Kiểm tra Python trên Windows bằng `py -3.11 --version`; trên macOS/Linux bằng `python3.11 --version`. Nếu chưa nhận lệnh, sửa PATH hoặc `JAVA_HOME` trước khi build. Trên Linux, script API còn cần `lsof` và `openssl`.

### 3. Tải mã nguồn và trọng số

Cài Git LFS rồi chạy:

```bash
git lfs install
git clone https://github.com/jtuongdang/clinic_desktop.git
cd clinic_desktop
git lfs pull
git lfs fsck
```

Không đưa token GitHub vào đường dẫn clone hoặc file cấu hình dự án.

Hai file sau phải được tải đầy đủ:

| File trong `ai-services/cxr-pneumoai/weights/` | Kích thước |
| --- | --- |
| `best_unet_plus_plus.pth` | 213.067.799 byte, khoảng 213 MB |
| `best_B_m1280.pt` | 40.674.284 byte, khoảng 41 MB |

File chỉ vài trăm byte và bắt đầu bằng `version https://git-lfs.github.com/spec/v1` là con trỏ LFS. Khi gặp trường hợp này, chạy lại `git lfs pull` và kiểm tra quyền truy cập. Download ZIP có thể chỉ chứa con trỏ, tùy cấu hình GitHub.

### 4. Tạo database và cấu hình cục bộ

#### 4.1. Chuẩn bị SQL Server

Trên Windows, cài SQL Server Developer hoặc Express. Nếu dùng tài khoản SQL theo file mẫu, bật **SQL Server and Windows Authentication mode (Mixed Mode)**, đặt mật khẩu riêng cho tài khoản quản trị và khởi động lại dịch vụ sau khi đổi chế độ xác thực.

Trong SQL Server Configuration Manager, vào **SQL Server Network Configuration**, chọn **Protocols** của instance đang dùng và bật **TCP/IP**. Nếu dùng cổng 1433 như ví dụ, cấu hình cổng TCP tĩnh 1433, bỏ giá trị TCP Dynamic Ports tương ứng và khởi động lại dịch vụ. Kiểm tra bằng SSMS rằng có thể kết nối `127.0.0.1,1433`. Nếu dùng instance hoặc cổng khác, sửa `db.url` theo máy thực tế.

Trên macOS, dùng một SQL Server có thể truy cập qua mạng hoặc môi trường container/máy ảo tương thích. Với Apple Silicon, cần kiểm tra khả năng chạy image SQL Server x86_64 trong môi trường ARM; có thể dùng SQL Server trên một máy Windows khác. Khi dùng SQL từ xa, thay `127.0.0.1` bằng địa chỉ máy chủ và cho phép kết nối đến đúng cổng SQL trên máy chủ.

#### 4.2. Tạo database và login SQL

Đăng nhập SSMS hoặc công cụ truy vấn SQL bằng tài khoản có quyền tạo database/login. Tạo database thử riêng:

```sql
USE master;
GO
IF DB_ID(N'clinicDb_DoAn2') IS NULL
    CREATE DATABASE clinicDb_DoAn2;
GO
```

Nếu chưa có tài khoản SQL để chạy đồ án, có thể tạo login riêng theo đoạn sau. **Thay `THAY_BANG_MAT_KHAU_RIENG` bằng mật khẩu mạnh tự đặt trước khi chạy**; dấu nháy đơn trong mật khẩu phải được escape đúng cú pháp SQL.

```sql
USE master;
GO
CREATE LOGIN clinic_doan2
WITH PASSWORD = 'THAY_BANG_MAT_KHAU_RIENG';
GO
USE clinicDb_DoAn2;
GO
CREATE USER clinic_doan2 FOR LOGIN clinic_doan2 WITH DEFAULT_SCHEMA = dbo;
ALTER ROLE db_owner ADD MEMBER clinic_doan2;
GO
```

Nếu database hoặc tài khoản đã có, chỉ thực hiện phần còn thiếu; không xóa dữ liệu để chạy lại ví dụ. Quyền `db_owner` ở đây phục vụ khởi tạo và chạy thử đồ án trên database riêng, vì migration cần tạo và sửa cấu trúc. Login SQL này tách biệt với tài khoản `admin` đăng nhập ứng dụng.

#### 4.3. Tạo file kết nối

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

`YOUR_LOCAL_DB_USER` và `SET_LOCALLY` là chỗ cần thay. Nếu vừa tạo login ở mục 4.2, dùng `db.username=clinic_doan2` và mật khẩu đã tự đặt. Nếu SQL Server chạy trên máy khác hoặc cổng khác, sửa địa chỉ/cổng trong `db.url`. Dòng `db.url` trong file cấu hình là một dòng duy nhất.

Không dùng mật khẩu tài khoản đăng nhập ứng dụng làm mật khẩu SQL Server. Mật khẩu SQL của máy phát triển không được cung cấp trong repository. `trustServerCertificate=true` phù hợp môi trường thử dùng chứng chỉ tự ký; môi trường triển khai thật cần cấu hình chứng chỉ phù hợp.

Các biến `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` có thể ghi đè file. Nếu từng cấu hình `DB_CONNECTION_STRING`, hãy kiểm tra hoặc bỏ biến này vì nó được ưu tiên khi tạo kết nối. Không đưa mật khẩu SQL hoặc khóa JWT vào biến `VITE_*`: các biến đó thuộc phần mã chạy trên trình duyệt.

File cấu hình thật bị Git bỏ qua và không được đóng gói vào JAR hạ tầng. Giữ cấu hình tại `desktop/db.properties` hoặc cung cấp các biến môi trường khi chạy. Không sao chép mật khẩu thật vào file `.example`.

### 5. Biên dịch và khởi tạo cấu trúc dữ liệu

Từ thư mục gốc repository, biên dịch các ứng dụng Java rồi chờ Maven báo `BUILD SUCCESS`.

```bash
mvn -f desktop/pom.xml -Dmaven.test.skip=true clean package
```

#### 5.1. Cài mới bằng SQL Full

1. Tạo database thử mới ở mục 4.2 và trỏ `desktop/db.properties` về đúng database đó theo mục 4.3. Trong SSMS, kết nối bằng login đã được cấp quyền `db_owner` trên database thử và dùng lược đồ mặc định `dbo`.
2. Từ thư mục dự án đã clone, mở [clinic_database_full.sql](desktop/scripts/clinic_database_full.sql) bằng **File → Open → File**. Trong cửa sổ truy vấn mới, chọn `clinicDb_DoAn2` ở danh sách database. Nếu dùng tên khác, chọn đúng tên đã ghi trong `db.url`. Trên macOS/Linux, thực hiện tương tự trong công cụ truy vấn SQL Server đang dùng.
3. Bỏ chọn văn bản trong cửa sổ truy vấn rồi bấm **Execute** hoặc **F5** trong SSMS để chạy toàn bộ file một lần. Script yêu cầu database chưa có bảng và hoàn tác lần cài nếu gặp lỗi.
4. Kết quả phải ghi đúng `database_name` và có `table_count = 83`, `column_count = 1275`, `primary_key_count = 83`, `foreign_key_count = 158`. SQL Full có cả bảng danh mục báo cáo và giao dịch thanh toán QR. Bảng `dbo.__schema_migrations` đã ghi các migration có trong bản cài, nên có thể chuyển thẳng sang mục 6 hoặc 7.

#### 5.2. Cập nhật database hiện có bằng migration

Với database thử đã cài từ bản trước, dùng trình chạy migration sau khi build và kiểm tra `desktop/db.properties` trỏ đúng database đó.

```bash
java -cp desktop/clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay
```

Kết quả cần thấy là `Hoàn tất migration cơ sở dữ liệu.` Ứng dụng ghi các bước đã chạy vào `dbo.__schema_migrations`. Các script được đăng ký đến V66, trong đó V32–V34 dành cho kiểm thử. Nếu có lỗi, kiểm tra kết nối và quyền SQL rồi đọc thông báo của bước bị lỗi. Giữ bảng theo dõi migration để chạy tiếp.

#### 5.3. Tài khoản ứng dụng mẫu

Với database mới dùng seed V2/V3:

| Loại tài khoản | Tên đăng nhập | Mật khẩu / cách tạo |
| --- | --- | --- |
| Nhân viên quản trị, dùng cho Desktop và Web HIS | `admin` | `Password123!` |
| Bác sĩ seed | `tiennv` | `Password123!` |
| Bệnh nhân trên web | Số điện thoại thử nghiệm | Dùng chức năng đăng ký để tạo tài khoản mới |

Đây là thông tin tài khoản ứng dụng thử nghiệm, không phải mật khẩu SQL. Database được phục hồi từ bản khác có thể đã đổi thông tin đăng nhập. Sau khi đăng nhập Desktop hoặc Web HIS, chọn cơ sở, vai trò và khoa nếu giao diện yêu cầu.

Các file SQL hỗ trợ tạo dữ liệu demo, rà soát và bảo trì được lưu cục bộ trong `desktop/scripts/sql-phu/`. Những tiện ích bảo trì cần các file này được chạy từ bản dự án có thư mục đó. Database tạo bằng SQL Full có dữ liệu seed của đồ án. Lịch khám và chỉ định thực tế cần được tạo khi chạy thử.

### 6. Chạy Desktop và hai API trên macOS/Linux

Mở các Terminal từ thư mục gốc dự án. Mỗi lệnh chạy trong một Terminal riêng:

```bash
./run-desktop.sh
```

```bash
./run-api.sh --build
```

`run-api.sh` ở thư mục gốc chạy cả API bệnh nhân 8080 và HIS 8081. Script tự tạo khóa ngẫu nhiên riêng cho máy tại `.runtime/api-jwt-secret` và `.runtime/vnpay-mock-secret` nếu chưa có. HIS dùng `CLINIC_HIS_JWT_SECRET`, mặc định do script lấy từ khóa API cục bộ. Các file này có quyền đọc hạn chế và bị Git bỏ qua.

Trên macOS, khi chưa đặt `JAVA_HOME`, các script Java tìm JDK 17 đã cài qua `/usr/libexec/java_home`. Nếu máy không tìm được JDK, đặt `JAVA_HOME` theo thư mục JDK 17 của máy. Nhấn Ctrl+C trong Terminal API sẽ dừng cả hai API do script đó khởi động.

Nếu xuất hiện `Permission denied`, cấp quyền chạy cho script:

```bash
chmod +x run-*.sh
```

### 7. Chạy Java trên Windows PowerShell

Trên Windows, dùng PowerShell để chạy Java trực tiếp. Sau khi build và chuẩn bị database theo mục 5, mở PowerShell cho Desktop tại thư mục gốc.

```powershell
$env:CLINIC_CXR_AI_URL = 'http://127.0.0.1:8000'
Set-Location desktop
java -jar clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar
```

Mở một PowerShell khác tại thư mục gốc để chuẩn bị khóa cục bộ và chạy API bệnh nhân. Đoạn lệnh chỉ tạo khóa ngẫu nhiên khi chưa có file và không in giá trị khóa:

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
        $fullPath = Join-Path (Get-Location).Path $path
        [System.IO.File]::WriteAllText($fullPath, $hex)
    }
}
$env:API_JWT_SECRET = (Get-Content .runtime/api-jwt-secret -Raw).Trim()
$env:VNPAY_MOCK_SECRET = (Get-Content .runtime/vnpay-mock-secret -Raw).Trim()
$env:API_PORT = '8080'
$env:API_FACILITY_ID = '1'
$env:API_CORS_ORIGIN = 'http://127.0.0.1:5174'
Set-Location desktop
java -jar clinic-api/target/clinic-api-1.0.0-SNAPSHOT.jar
```

Hoàn thành bước tạo file khóa ở trên, sau đó mở PowerShell HIS tại thư mục gốc:

```powershell
$env:CLINIC_HIS_JWT_SECRET = (Get-Content .runtime/api-jwt-secret -Raw).Trim()
$env:CLINIC_CXR_AI_URL = 'http://127.0.0.1:8000'
$env:HIS_API_PORT = '8081'
Set-Location desktop
java -jar clinic-springboot/target/clinic-springboot-1.0.0-SNAPSHOT.jar
```

Khóa HIS phải được cấu hình riêng và có ít nhất 32 ký tự. Không còn khóa mặc định dùng chung trong cấu hình Spring. Khi chạy Java bằng IDE, khai báo các biến môi trường tương ứng trong Run Configuration hoặc chạy API qua script gốc.

Các biến `$env:` chỉ có hiệu lực trong PowerShell đã đặt chúng. Khi mở cửa sổ mới, đọc lại file khóa và đặt các biến tương ứng. Giữ nguyên các file khóa riêng cho máy trong `.runtime`, không nộp chúng kèm mã nguồn.

### 8. Chạy hai giao diện web

macOS/Linux, từ thư mục gốc, hai Terminal riêng:

```bash
./run-web-patient.sh
```

```bash
./run-web-admin.sh
```

Các script tự chạy `npm ci` khi chưa có thư viện. Khi cập nhật `package-lock.json` sau khi đã cài, chạy lại `npm ci` trong đúng thư mục giao diện. Trên Windows, mở PowerShell mới từ thư mục gốc cho mỗi giao diện:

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

### 9. Cài và chạy AI

Tạo môi trường Python mới trên máy cài đặt; không dùng lại `venv` sao chép từ hệ điều hành khác. Hoàn tất `git lfs pull` trước khi kiểm tra mô hình.

Mỗi đoạn dưới bắt đầu từ thư mục gốc trong một Terminal/PowerShell riêng. Không cần chạy `activate`, vì các lệnh gọi trực tiếp Python trong môi trường `venv`.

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

Mở `http://127.0.0.1:8000` để chạy thử giao diện AI trực tiếp, chọn ca mẫu hoặc tải một ảnh trong `ai-services/cxr-pneumoai/test_images/demo_cases_raw/` rồi thực hiện phân tích. Kiểm tra có kết quả và bốn lớp ảnh: gốc, chồng lớp, phân vùng và phát hiện. Lần đầu có thể cần tải thêm tài nguyên mà thư viện mô hình yêu cầu; giữ Internet trong quá trình cài và nạp mô hình.

Desktop và HIS mặc định gọi AI ở `http://127.0.0.1:8000`. Nếu đổi địa chỉ dịch vụ, đặt `CLINIC_CXR_AI_URL` cho các tiến trình Java rồi khởi động lại. Trên Desktop, hộp thoại ảnh CĐHA có chức năng phân tích và xem lớp ảnh. Trên Web HIS, kết quả AI có thể được chèn vào nháp để người dùng rà soát trước khi lưu.

PneumoAI là chức năng thử nghiệm hỗ trợ xem ảnh và gợi ý nội dung. Kết quả chạy trên năm ảnh mẫu không thay thế việc đánh giá độ chính xác chẩn đoán hoặc kết luận chuyên môn. Các chỉ số ước tính được cài trong `app/core/clinical_metrics.py`.

### 10. Kiểm tra sau khi khởi động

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

#### Kiểm tra AI tích hợp

1. Chạy phân tích ảnh mẫu trên giao diện AI trực tiếp trước để xác nhận mô hình hoạt động.
2. Trên Desktop, đăng nhập bằng tài khoản có quyền chẩn đoán hình ảnh, mở ảnh kết quả X-quang ngực và chọn **Phân tích AI (CXR)** trong hộp thoại ảnh. Kiểm tra kết quả và các lớp ảnh hiển thị được.
3. Trên Web HIS, mở chức năng chẩn đoán hình ảnh, chọn chỉ định X-quang ngực có ảnh, bấm **Kiểm tra AI** rồi **Phân tích AI**. Thử **Chèn vào nháp KQ**, rà soát mô tả/kết luận trước khi lưu.

Database mới có thể chưa có chỉ định và ảnh nghiệp vụ. Cần tạo lượt khám, chỉ định phù hợp và tải ảnh thử trước khi kiểm tra luồng tích hợp. Nếu AI trực tiếp chạy được nhưng ứng dụng không kết nối được, kiểm tra `CLINIC_CXR_AI_URL` của tiến trình Java rồi khởi động lại. Web HIS còn cần đăng nhập đúng quyền và API HIS 8081 đang chạy.

#### Những lần chạy sau và cách dừng

Không cần clone lại hoặc tạo lại database mỗi lần mở. Bật SQL Server trước, sau đó bật AI, hai API, Desktop và các web cần dùng. Trên Windows, đặt lại các biến môi trường trong mỗi PowerShell mới theo mục 7–8. Trên macOS/Linux dùng các script ở thư mục gốc. Chỉ cài lại thư viện khi thiếu hoặc khi cập nhật các file khai báo phụ thuộc.

Nhấn `Ctrl+C` trong từng Terminal/PowerShell để dừng tiến trình tương ứng; đóng Desktop qua giao diện ứng dụng. Riêng `run-api.sh` ở thư mục gốc dừng cả hai API khi nhấn `Ctrl+C`. Chờ tiến trình dừng trước khi mở bản khác trên cùng cổng.

### 11. iOS và các API chính

#### Thanh toán viện phí bằng VNPay-QR mô phỏng

- **Web bệnh nhân**. Đăng nhập, mở **Tài khoản → Viện phí của tôi** rồi chọn **Thanh toán QR** trên hóa đơn còn nợ.
- **App iOS**. Đăng nhập, mở **Sổ y bạ**, chọn lượt khám rồi bấm **Thanh toán QR** tại mục **Viện phí**.

Hóa đơn phải được lập cho đúng hồ sơ bệnh nhân đang đăng nhập. Bạn có thể bấm **Xác nhận thanh toán mô phỏng** ngay trên màn hình hoặc quét mã từ thiết bị cùng mạng để mở trang xác nhận. Xác nhận thành công ghi một phiếu thu chuyển khoản và cập nhật số tiền còn lại. Mã hết hạn sau 15 phút. Mọi giao dịch trong luồng này đều là mô phỏng.

Mã QR dùng địa chỉ mạng nội bộ do API bệnh nhân phát hiện. Nếu máy chạy API có nhiều card mạng hoặc đặt sau proxy, có thể đặt `CLINIC_QR_PUBLIC_BASE_URL` thành URL của API mà thiết bị quét truy cập được rồi khởi động lại API.

#### Chạy ứng dụng iOS

Mở `ios-patient/ClinicPatient.xcodeproj` bằng Xcode, chọn scheme `ClinicPatient` và iOS Simulator. `ClinicAPIBaseURL` trong `ClinicPatient/Info.plist` mặc định trỏ đến `http://127.0.0.1:8080`. Máy thật cần địa chỉ mạng của máy chạy API và cấu hình mạng phù hợp; `127.0.0.1` trên điện thoại không phải máy tính.

Ứng dụng có năm thẻ Trang chủ, Đặt khám, Lịch hẹn, Sổ y bạ và Cá nhân. Một số giới hạn hiện tại: lịch hẹn/sổ y bạ lấy trang đầu tối đa 100 dòng; chưa có API đổi mật khẩu, danh sách hóa đơn hay hồ sơ BHYT riêng. Số điện thoại là tài khoản đăng nhập; thông tin BHYT khi đặt khám được lưu trong lý do lịch hẹn theo cách xử lý của phiên bản hiện tại.

Các API bệnh nhân gồm `/api/auth/register`, `/api/auth/login`, `/api/auth/me`, `/api/auth/profile`, `/api/auth/appointments`, `/api/auth/visits`. Danh mục và đặt khám công khai nằm dưới `/api/public/`. Hủy lịch cá nhân dùng `PATCH /api/auth/appointments/{code}/cancel`. HIS có đăng nhập và chọn phạm vi qua `/api/his/auth/login` và `/api/his/auth/select-scope`.

### 12. Lỗi cài đặt thường gặp

| Hiện tượng | Cách kiểm tra |
| --- | --- |
| `Repository not found` | Kiểm tra lại địa chỉ clone |
| Maven hoặc Java không đúng phiên bản | Kiểm tra `java -version`, `mvn -version`, `JAVA_HOME` |
| `npm.ps1` bị chặn trên Windows | Có thể dùng `npm.cmd` thay `npm`; không cần đổi Execution Policy toàn máy |
| Không đăng nhập được SQL | Kiểm tra tài khoản SQL, chế độ xác thực, cổng và `desktop/db.properties`; không dùng mật khẩu tài khoản demo ứng dụng |
| Không tìm thấy bảng | Kiểm tra database trong `db.url`. Đối chiếu kết quả SQL Full ở mục 5.1 khi cài mới hoặc log migration ở mục 5.2 khi cập nhật. |
| HIS báo thiếu khóa cấu hình | Dùng script API gốc hoặc đặt `CLINIC_HIS_JWT_SECRET` riêng |
| API báo cổng đang sử dụng | Dừng đúng tiến trình cũ của dự án; không khởi động hai bản API cùng cổng |
| Web không thấy lịch ở quầy | Kiểm tra `VITE_API_BASE_URL`, API và database dùng chung |
| AI nạp mô hình thất bại | Kiểm tra Python 3.11, `pip install -r requirements.txt`, Git LFS và kích thước hai file trọng số |
| AI chạy chậm lần đầu | Chờ nạp mô hình; CPU có thể chậm hơn GPU. Tránh gửi nhiều yêu cầu đồng thời khi đang kiểm tra cài đặt |
| AI trả lỗi kết nối | Kiểm tra cổng 8000 và `CLINIC_CXR_AI_URL`; khởi động lại Java sau khi đổi biến |
| iOS Simulator không kết nối | Dùng patient API 8080, không dùng HIS API 8081 |

Khi gửi lỗi để hỗ trợ, cung cấp bước vừa thực hiện và thông báo lỗi đã che thông tin riêng. Không gửi `desktop/db.properties` thật, khóa trong `.runtime` hoặc token GitHub.

### 13. Kiểm thử và dữ liệu cục bộ

Biên dịch để chạy thử: `mvn -f desktop/pom.xml -Dmaven.test.skip=true clean package`. Kiểm thử Java có thể chạy bằng `mvn -f desktop/pom.xml -Djava.awt.headless=true clean verify`. Một số test cần SQL Server, môi trường giao diện hoặc dữ liệu riêng; kết quả đóng gói không thay thế kiểm thử toàn bộ nghiệp vụ.

Mỗi giao diện web có thể kiểm tra bằng `npm ci` và `npm run build` tại thư mục tương ứng. Python có thể kiểm tra cú pháp trước khi chạy dịch vụ; kiểm tra AI thực tế vẫn cần nạp đủ trọng số và phân tích ảnh mẫu.

Git bỏ qua mật khẩu cấu hình, `.env` cục bộ, `.runtime`, backup SQL, dữ liệu tải lên, kết quả AI và thư mục build. Không thêm các file đó bằng `git add -f`. Giữ nguyên các file `.example` ở dạng mẫu. Sau khi lịch sử Git được làm sạch, các bản clone cũ cần clone lại hoặc đồng bộ đúng lịch sử mới trước khi tiếp tục đẩy code; không đẩy lại các nhánh cũ chứa cấu hình riêng.

### 14. Hình ảnh và giấy phép

Logo giao diện web được lấy từ tài nguyên logo của dự án Desktop. Các ảnh minh họa cổng bệnh nhân được tạo bằng ImageGen, thể hiện nhân vật giả định, không phải nhân viên hay bệnh nhân thật. Các tên, số liệu và dữ liệu seed dùng cho trình diễn cần được thay bằng thông tin đã được phê duyệt trước khi triển khai thực tế.

Giấy phép mã nguồn của dự án nằm trong file [LICENSE](LICENSE), theo PolyForm Noncommercial 1.0.0. Việc sử dụng thư viện và mô hình bên thứ ba vẫn phải tuân thủ giấy phép tương ứng.

### 15. Báo cáo, hướng dẫn và sơ đồ

Bộ tài liệu đồ án nằm trong thư mục [`docx/`](docx/), gồm báo cáo với ERD 79 bảng, hướng dẫn cài đặt, sơ đồ Draw.io và bộ in A3. Thư mục `SoDo/` ghi trong chú thích báo cáo tương ứng với [`docx/pngA3/`](docx/pngA3/) trên GitHub.

| Tài liệu | Đường dẫn |
| --- | --- |
| Báo cáo Đồ án 2 | [Bản Word](docx/BaoCao_QLPhongKhamTuNhan_DA2_DaChinhSuaQuyDinh.docx), [bản PDF in A4](docx/BaoCao_QLPhongKhamTuNhan_DA2_DaChinhSuaQuyDinh.pdf) |
| Hướng dẫn cài đặt | [Bản Word](docx/HuongDan_CaiDat_QLPhongKhamTuNhan_DA2.docx), [bản TXT để sao chép lệnh](docx/HuongDan_CaiDat_QLPhongKhamTuNhan_DA2.txt) |
| Bộ sơ đồ tổng hợp | [SoDo_PhongKham_AI.drawio](docx/SoDo_PhongKham_AI.drawio) |
| Class tổng thể | [File drawio](docx/Class_TongThe_PhongKham_AI.drawio), [ảnh và PDF A3](docx/pngA3/Class/) |
| ERD tổng thể | [File drawio](docx/ERD_TongThe_clinicDb_Demo.drawio), [ảnh và PDF A3](docx/pngA3/ERD/) |
| **14 tờ cần in A3 riêng** | [PDF theo thứ tự hình trong báo cáo](docx/SoDo_InRieng_A3_14Hinh.pdf) |
| 16 sơ đồ tuần tự (bộ đầy đủ) | [Ảnh và PDF A3 từng hình](docx/pngA3/Sequence/), [PDF tổng hợp](docx/SoDo_TuanTu_16Hinh_A3.pdf) |
| Bộ ảnh gốc A3 | [Thư mục pngA3](docx/pngA3/), [file ZIP](docx/pngA3.zip) |

Mở các file `.drawio` bằng diagrams.net để xem và chỉnh sửa. In bản PDF báo cáo trên giấy A4 ở tỷ lệ 100%, giữ chiều ngang của Hình 3.25, 3.27, 3.28 và 3.29. In riêng PDF 14 tờ trên giấy A3 ở tỷ lệ 100%. Tệp này gồm 12 sơ đồ tuần tự còn lại, sơ đồ lớp và ERD. Bộ 16 sơ đồ tuần tự dùng để tra cứu.

</details>

## Tiếng Việt

<details>
<summary><strong>Xem bản tiếng Việt</strong></summary>

> **Một phòng khám, một cơ sở dữ liệu, bốn cách sử dụng.** Ứng dụng Swing và bản web cho nhân viên, cổng web và ứng dụng iOS cho bệnh nhân, kèm trợ lý X-quang thử nghiệm.

### Tổng quan

Clinic Desktop theo một lượt khám từ quầy tiếp nhận đến thu ngân. Các ứng dụng dùng chung một cơ sở dữ liệu SQL Server, nên lịch đặt trên web có thể tới thẳng quầy.

```
Bệnh nhân đặt lịch trên web hoặc iPhone
  → Quầy tiếp nhận
  → Bác sĩ khám, chỉ định xét nghiệm hoặc X-quang, kê đơn
  → Nhà thuốc và xét nghiệm xử lý phần của mình
  → Thu ngân thu tiền, hoặc bệnh nhân trả bằng QR mô phỏng
```

Đây là đồ án sinh viên và dùng dữ liệu mẫu.

### Tính năng

- **Tiếp nhận**: đăng ký, hàng chờ và lịch hẹn
- **Khám bệnh**: bệnh án, chỉ định và đơn thuốc
- **Xét nghiệm và chẩn đoán hình ảnh**: mẫu, kết quả và xem ảnh
- **Nhà thuốc và tủ trực, vật tư**
- **Thu ngân**: phiếu thu, hoàn tiền và VNPay QR mô phỏng
- **Nhân sự, báo cáo và in ấn**
- **Phân quyền** theo cơ sở, vai trò và khoa
- **Trợ lý X-quang**: U-Net++ và YOLO gợi ý vùng cần xem, kết luận do người dùng viết

> Trợ lý X-quang là chức năng thử nghiệm, không phải thiết bị chẩn đoán.

#### Các thành phần

| Thành phần | Công nghệ | Địa chỉ |
| --- | --- | --- |
| Ứng dụng Desktop | Java Swing | Trên máy tính |
| API bệnh nhân | Java | `http://127.0.0.1:8080` |
| API nhân viên | Spring Boot | `http://127.0.0.1:8081` |
| Cổng bệnh nhân | React, TypeScript | `http://127.0.0.1:5174` |
| Web nhân viên | React, TypeScript | `http://127.0.0.1:5175` |
| Dịch vụ X-quang | FastAPI, PyTorch | `http://127.0.0.1:8000` |
| Ứng dụng iOS | SwiftUI | Dùng API bệnh nhân |

### Cài đặt

Các bước dưới đây dành cho macOS và Linux. Với Windows, xem [hướng dẫn chi tiết](#full-setup-guide-vietnamese).

Cần Git LFS, JDK 17, Maven, SQL Server và Node.js từ 22.12. Dịch vụ X-quang cần thêm Python 3.11, ứng dụng iOS cần Xcode.

**1. Tải mã nguồn và trọng số**

```bash
git lfs install
git clone https://github.com/jtuongdang/clinic_desktop.git
cd clinic_desktop
git lfs pull
```

**2. Tạo cơ sở dữ liệu**

Tạo database SQL Server trống tên `clinicDb_DoAn2`, rồi chạy [clinic_database_full.sql](desktop/scripts/clinic_database_full.sql) trong đó. Kết quả phải báo 83 bảng.

**3. Cấu hình kết nối**

```bash
cp desktop/clinic-infrastructure/src/main/resources/db.properties.example desktop/db.properties
chmod 600 desktop/db.properties
```

Điền tài khoản SQL Server của bạn vào `desktop/db.properties`. Git bỏ qua tệp này.

**4. Biên dịch**

```bash
mvn -f desktop/pom.xml -Dmaven.test.skip=true clean package
```

### Sử dụng

Chỉ mở phần bạn cần, mỗi lệnh một Terminal:

```bash
./run-desktop.sh          # Ứng dụng Desktop
./run-api.sh --build      # Cả hai API
./run-web-patient.sh      # Cổng bệnh nhân
./run-web-admin.sh        # Web nhân viên
```

Lần đầu chạy dịch vụ X-quang cần tạo môi trường Python:

```bash
cd ai-services/cxr-pneumoai
python3.11 -m venv venv
./venv/bin/python -m pip install -r requirements.txt
cd ../..
./run-ai-cxr.sh
```

Với iOS, mở `ios-patient/ClinicPatient.xcodeproj` và chạy scheme `ClinicPatient` trên Simulator.

Tài khoản mẫu có trong [hướng dẫn cài đặt](#full-setup-guide-vietnamese). Hãy đổi trước khi dùng với dữ liệu khác dữ liệu mẫu.

### Kiểm thử

```bash
mvn -f desktop/pom.xml -Djava.awt.headless=true clean verify
```

Một số bài cần SQL Server hoặc môi trường có giao diện.

### Cấu trúc thư mục

```
clinic_desktop/
├── desktop/
│   ├── clinic-domain/          # Thực thể và quy tắc nghiệp vụ
│   ├── clinic-application/     # Nghiệp vụ và phân quyền
│   ├── clinic-infrastructure/  # SQL Server và migration
│   ├── clinic-desktop/         # Ứng dụng Swing
│   ├── clinic-api/             # API bệnh nhân
│   ├── clinic-springboot/      # API nhân viên
│   └── scripts/                # Script tạo cơ sở dữ liệu
├── frontend/                   # Cổng bệnh nhân
├── web-his/                    # Web nhân viên
├── ios-patient/                # Ứng dụng iOS
├── ai-services/cxr-pneumoai/   # Dịch vụ X-quang
└── docx/                       # Báo cáo và sơ đồ
```

### Xử lý sự cố

| Hiện tượng | Nguyên nhân | Cách xử lý |
|---------|-------|-----|
| Không đăng nhập được SQL Server | Sai tài khoản, cổng hoặc chế độ xác thực | Kiểm tra `desktop/db.properties` và bật Mixed Mode |
| Không tìm thấy bảng | Ứng dụng trỏ sang database khác | Kiểm tra tên trong `db.url` |
| Mô hình X-quang không nạp | Trọng số mới là con trỏ Git LFS | Chạy `git lfs pull`; hai tệp khoảng 213 MB và 41 MB |
| Lịch đặt trên web không tới quầy | Cổng bệnh nhân đang lưu trong trình duyệt | Kiểm tra `VITE_API_BASE_URL` và API đang chạy |

Xem thêm trong [hướng dẫn cài đặt](#full-setup-guide-vietnamese).

### Giấy phép

[PolyForm Noncommercial 1.0.0](LICENSE) © 2026 J Tuong. Thành phần bên thứ ba giữ giấy phép riêng, liệt kê trong [THIRD_PARTY_NOTICES.txt](THIRD_PARTY_NOTICES.txt).

**Dịch vụ X-quang:** chương trình riêng trong `ai-services/cxr-pneumoai` phát hành theo [GNU Affero General Public License v3.0](ai-services/cxr-pneumoai/LICENSE), vì dùng Ultralytics YOLO. Ảnh X-quang mẫu giữ điều khoản của bộ dữ liệu gốc.

</details>

## License

[PolyForm Noncommercial 1.0.0](LICENSE) © 2026 J Tuong. Third-party components keep their own licenses, listed in [THIRD_PARTY_NOTICES.txt](THIRD_PARTY_NOTICES.txt).

**X-ray service:** the separate program in `ai-services/cxr-pneumoai` is licensed under the [GNU Affero General Public License v3.0](ai-services/cxr-pneumoai/LICENSE), because it uses Ultralytics YOLO. Its sample X-rays keep the terms of the dataset they come from.
