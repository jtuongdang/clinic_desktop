# Clinic Desktop

**Phần mềm quản lý phòng khám trên máy tính, phát triển bởi J TUONG (JTuongTech).**

Clinic Desktop kết nối quầy đón tiếp, phòng khám, khu xét nghiệm, thu ngân và nhà thuốc qua cùng một lượt khám. Mỗi nhân viên đăng nhập theo vai trò và phạm vi cơ sở, khoa phòng để làm việc trên các phân hệ được cấp quyền.

![Trang chủ Clinic Desktop với thanh công cụ các phân hệ](docs/screenshots/home.webp)

## Hệ thống hoạt động ra sao

Nhân viên đón tiếp đăng ký bệnh nhân và xếp lượt vào hàng đợi của phòng khám. Bác sĩ mở hồ sơ để xem lịch sử, ghi kết quả khám, kê đơn hoặc chỉ định xét nghiệm. Khi có xét nghiệm, nhân viên phụ trách cập nhật kết quả vào lượt khám để bác sĩ theo dõi.

Thu ngân tra các khoản phí theo lượt khám và lập phiếu thu. Nhà thuốc kiểm tra đơn chờ cấp, theo dõi phiếu nhập xuất, tồn kho, lô thuốc và hạn sử dụng. Các phân hệ báo cáo và in biểu mẫu hỗ trợ tổng hợp và tra cứu công việc hằng ngày.

## Giao diện thực tế

Ảnh chụp từ bản phát triển trên macOS với dữ liệu giả lập.

### Đón tiếp

![Màn hình đón tiếp với danh sách đăng ký, số thứ tự và phòng khám](docs/screenshots/reception.webp)

### Khám bệnh

![Màn hình khám bệnh với hàng đợi, hồ sơ bệnh nhân và lịch sử khám](docs/screenshots/examination.webp)

### Thu ngân

![Màn hình viện phí với các khoản thu và số tiền cần thanh toán](docs/screenshots/billing.webp)

### Nhà thuốc

![Màn hình kho nhà thuốc với phiếu nhập mẫu và đơn thuốc chờ thanh toán](docs/screenshots/pharmacy.webp)

## Chạy thử từ mã nguồn

Cần **JDK 17**, **Maven** và một cơ sở dữ liệu **SQL Server dùng riêng để thử nghiệm**. Tạo sẵn cơ sở dữ liệu, đặt `DB_URL`, `DB_USERNAME` và `DB_PASSWORD` trong môi trường, rồi chạy từ thư mục gốc của repo.

```bash
mvn -DskipTests clean package
java -jar clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar
```

Đăng nhập bằng tài khoản được thiết lập trong cơ sở dữ liệu thử nghiệm.
