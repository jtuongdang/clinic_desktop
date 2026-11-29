# Clinic Desktop

**Phần mềm quản lý phòng khám trên máy tính, phát triển bởi J TUONG (JTuongTech).**

Clinic Desktop kết nối công việc của quầy đón tiếp, phòng khám, khu xét nghiệm, thu ngân và nhà thuốc qua cùng một lượt khám. Nhân viên đăng nhập theo vai trò và phạm vi cơ sở, khoa phòng để mở các màn hình được phân quyền.

![Trang chủ Clinic Desktop với thanh công cụ nghiệp vụ và các phân hệ](docs/screenshots/home.webp)

## Một lượt khám trong Clinic Desktop

Nhân viên đón tiếp đăng ký bệnh nhân và đưa lượt khám vào hàng đợi theo phòng. Bác sĩ mở lượt khám để xem lịch sử, ghi chẩn đoán, kê đơn hoặc chỉ định xét nghiệm. Thu ngân tra chi phí theo lượt khám. Nhà thuốc xử lý đơn thuốc và theo dõi phiếu nhập xuất, lô và hạn sử dụng.

![Sơ đồ tuần tự UML của một lượt khám ngoại trú, từ đón tiếp đến thu ngân và nhà thuốc](docs/architecture/outpatient-flow.png)

## Giao diện thực tế

Ảnh chụp từ bản phát triển chạy trên macOS. Hồ sơ bệnh nhân, chi phí và phiếu kho trong ảnh là dữ liệu giả lập trên cơ sở dữ liệu demo riêng.

### Đón tiếp · Danh sách đăng ký

Theo dõi lượt đã đăng ký, phòng khám và số thứ tự của bệnh nhân.

![Danh sách đón tiếp với các lượt khám mẫu](docs/screenshots/reception.webp)

### Khám bệnh · Hàng đợi và hồ sơ

Chọn lượt khám từ hàng đợi để xem thông tin người bệnh, lịch sử và các khu vực nhập diễn biến, chẩn đoán, chỉ định, đơn thuốc.

![Hồ sơ một lượt khám mẫu bên cạnh hàng đợi khám bệnh](docs/screenshots/examination.webp)

### Thu ngân · Viện phí

Tra cứu lượt khám, kiểm tra các khoản thu và số tiền cần thanh toán, lập phiếu thu hoặc hoàn trả khi có quyền.

![Màn hình viện phí với các khoản thu của lượt khám mẫu](docs/screenshots/billing.webp)

### Nhà thuốc · Kho và phiếu nhập xuất

Theo dõi giao dịch theo kho. Phân hệ nhà thuốc cũng có danh sách đơn chờ cấp, tra cứu tồn kho, lô thuốc và hạn sử dụng.

![Kho nhà thuốc với hai phiếu nhập mẫu và một đơn chờ thu tiền](docs/screenshots/pharmacy.webp)

## Kiến trúc

Ứng dụng desktop gọi các ca sử dụng Java ngay trong tiến trình. Lớp nghiệp vụ xử lý thao tác và quyền theo ngữ cảnh phiên làm việc. Lớp hạ tầng đọc ghi SQL Server qua JDBC và áp dụng migration khi ứng dụng khởi động.

![Sơ đồ thành phần UML giữa Swing Desktop, Application, Domain, Infrastructure và SQL Server](docs/architecture/components.png)

| Module | Vai trò |
| --- | --- |
| `clinic-desktop` | Giao diện Swing/FlatLaf, điều hướng theo phiên và in biểu mẫu |
| `clinic-application` | Ca sử dụng, kiểm tra quyền và các cổng truy cập dữ liệu |
| `clinic-domain` | Mô hình và quy tắc nghiệp vụ |
| `clinic-infrastructure` | Repository JDBC, giao dịch, kết nối SQL Server và migration |

Mã nguồn sơ đồ UML nằm trong thư mục [`docs/architecture`](docs/architecture/).

## Chạy thử từ mã nguồn

Cần **JDK 17**, **Maven** và một cơ sở dữ liệu **SQL Server dùng riêng để thử nghiệm**. Tạo sẵn cơ sở dữ liệu, cấu hình `DB_URL`, `DB_USERNAME` và `DB_PASSWORD` trong môi trường chạy, rồi chạy từ thư mục gốc của repo.

```bash
mvn -DskipTests clean package
java -jar clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar
```

Ứng dụng áp dụng migration còn thiếu khi mở. Dùng tài khoản được thiết lập trong cơ sở dữ liệu thử nghiệm để đăng nhập.
