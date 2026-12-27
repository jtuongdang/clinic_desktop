-- SQL Server UAT only. Run after schema migrations and initial catalog seed.
-- Patient codes UAT26-YYYYMMDD-[A-F] are stable; existing scenarios are left intact.
-- A: lịch hẹn hoàn tất, kết quả xét nghiệm đã duyệt, đã thu đủ.
-- B: chờ lấy mẫu, đã thu tiền khám, còn công nợ xét nghiệm.
-- C: đơn thuốc đã duyệt và thanh toán, chờ cấp phát từ Kho Tổng.
-- D: lượt khám đã hủy. E: hàng đợi phòng khám. F: có hồ sơ, chưa có lượt khám.
-- E và F chỉ có ngày 29/11. Dùng F để thao tác từ tiếp đón đến xuất thuốc trên Swing.
-- Sau nạp liệu, chạy verify_uat_sep_nov_2026.sql trước khi thao tác trên các ca mẫu.
SET NOCOUNT ON;
SET XACT_ABORT ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET ARITHABORT ON;
SET NUMERIC_ROUNDABORT OFF;

IF LEFT(DB_NAME(), 16) <> N'clinic_test_uat_'
    THROW 51050, N'Chỉ chạy seed trong database riêng có tiền tố clinic_test_uat_.', 1;

BEGIN TRY
    BEGIN TRANSACTION;
    DECLARE @lockResult int;
    EXEC @lockResult = sys.sp_getapplock
        @Resource = N'UAT26-Sep-Nov', @LockMode = 'Exclusive', @LockOwner = 'Transaction', @LockTimeout = 10000;
    IF @lockResult < 0
        THROW 51051, N'Không lấy được khóa nạp dữ liệu UAT.', 1;

    DECLARE @start date = '20260901', @end date = '20261129';
    DECLARE @room int, @department int, @facility int, @labRoom int, @labDepartment int;
    SELECT TOP (1) @room = p.id, @department = k.id, @facility = c.id
    FROM dbo.PhongKham p JOIN dbo.Khoa k ON k.id = p.maKhoa JOIN dbo.CoSo c ON c.id = k.maCoSo
    WHERE p.tenPhong = N'PK Nội tổng quát' AND p.hoatDong = 1 AND k.hoatDong = 1
      AND p.isDeleted = 0 AND k.isDeleted = 0 AND c.isDeleted = 0 ORDER BY p.id;
    SELECT TOP (1) @labRoom = p.id, @labDepartment = k.id
    FROM dbo.PhongKham p JOIN dbo.Khoa k ON k.id = p.maKhoa
    WHERE p.tenPhong = N'Phòng Xét Nghiệm Huyết Học' AND p.hoatDong = 1 AND k.hoatDong = 1
      AND p.isDeleted = 0 AND k.isDeleted = 0 AND k.maCoSo = @facility ORDER BY p.id;

    DECLARE @exam int, @labService int, @item int, @icd int, @warehouse int;
    DECLARE @examName nvarchar(255), @labName nvarchar(255), @drugName nvarchar(255);
    DECLARE @examPrice decimal(18,2), @labPrice decimal(18,2), @drugPrice decimal(18,2);
    SELECT @exam = id, @examName = tenDichVu, @examPrice = donGia
    FROM dbo.DanhMucDichVu WHERE maDichVu = 'DV_KHAM_NOI' AND isDeleted = 0 AND hoatDong = 1;
    SELECT @labService = id, @labName = tenDichVu, @labPrice = donGia
    FROM dbo.DanhMucDichVu WHERE maDichVu = 'XN_CTM' AND isDeleted = 0 AND hoatDong = 1;
    SELECT @item = id, @drugName = tenItem, @drugPrice = giaBanMacDinh
    FROM dbo.Item WHERE maItem = 'THUOC003' AND isDeleted = 0 AND hoatDong = 1;
    SELECT @icd = id FROM dbo.ICD WHERE maICD = 'R50.9' AND isDeleted = 0 AND hoatDong = 1;
    SELECT TOP (1) @warehouse = id FROM dbo.Kho
    WHERE maCoSo = @facility AND loaiKho IN ('KHO_TONG','TONG_HOP') AND trangThai = 'HOAT_DONG' AND isDeleted = 0 ORDER BY id;

    IF @room IS NULL OR @labRoom IS NULL OR @exam IS NULL OR @labService IS NULL
       OR @item IS NULL OR @icd IS NULL OR @warehouse IS NULL
       OR ISNULL(@examPrice, 0) <= 0 OR ISNULL(@labPrice, 0) <= 0 OR ISNULL(@drugPrice, 0) <= 0
        THROW 51052, N'Thiếu danh mục phòng, dịch vụ, ICD hoặc kho thuốc demo.', 1;

    DECLARE @staff table (code varchar(25), username varchar(25), label nvarchar(50), roleName varchar(25), department int);
    INSERT INTO @staff VALUES
        ('UAT26-REC', 'uat26_rec', N'Tiếp đón', 'RECEPTIONIST', @department),
        ('UAT26-DOC', 'uat26_doc', N'Bác sĩ', 'DOCTOR', @department),
        ('UAT26-LAB', 'uat26_lab', N'Xét nghiệm', 'LAB_TECH', @labDepartment),
        ('UAT26-CASH', 'uat26_cash', N'Thu ngân', 'CASHIER', @department),
        ('UAT26-PHAR', 'uat26_phar', N'Dược sĩ', 'PHARMACIST', @department);
    IF EXISTS (SELECT 1 FROM @staff s WHERE NOT EXISTS
              (SELECT 1 FROM dbo.VaiTro r WHERE r.tenVaiTro = s.roleName AND r.isDeleted = 0))
        THROW 51053, N'Thiếu vai trò demo.', 1;

    -- Fixed hash is the public demo password Password123!, only for this test database.
    DECLARE @baseSalary decimal(18,2) = 18000000;
    INSERT INTO dbo.NhanVien (maNhanVien, ho, ten, username, passwordHash, ngayVaoLam, luongCoBan)
    SELECT s.code, N'UAT 2026', s.label, s.username,
           'pbkdf2_sha256$210000$1CmHHyyKRFqB70+3bqIiAQ==$HccuNSaYa4j7W001EdKDppnLGOPBpdK99ClDkwnkfWA=', @start,
           CASE WHEN s.roleName = 'DOCTOR' THEN @baseSalary ELSE 0 END
    FROM @staff s WHERE NOT EXISTS (SELECT 1 FROM dbo.NhanVien e WHERE e.maNhanVien = s.code);

    INSERT INTO dbo.NhanVienVaiTro (maNhanVien, maVaiTro)
    SELECT e.id, r.id FROM @staff s JOIN dbo.NhanVien e ON e.maNhanVien = s.code
    JOIN dbo.VaiTro r ON r.tenVaiTro = s.roleName AND r.isDeleted = 0
    WHERE NOT EXISTS (SELECT 1 FROM dbo.NhanVienVaiTro x WHERE x.maNhanVien = e.id AND x.maVaiTro = r.id);
    INSERT INTO dbo.PhanQuyenCoSo (maNhanVien, maCoSo)
    SELECT e.id, @facility FROM @staff s JOIN dbo.NhanVien e ON e.maNhanVien = s.code
    WHERE NOT EXISTS (SELECT 1 FROM dbo.PhanQuyenCoSo x WHERE x.maNhanVien = e.id AND x.maCoSo = @facility);
    INSERT INTO dbo.NhanVienKhoa (maNhanVien, maKhoa)
    SELECT e.id, s.department FROM @staff s JOIN dbo.NhanVien e ON e.maNhanVien = s.code
    WHERE NOT EXISTS (SELECT 1 FROM dbo.NhanVienKhoa x WHERE x.maNhanVien = e.id AND x.maKhoa = s.department);

    DECLARE @rec int = (SELECT id FROM dbo.NhanVien WHERE maNhanVien = 'UAT26-REC');
    DECLARE @doctor int = (SELECT id FROM dbo.NhanVien WHERE maNhanVien = 'UAT26-DOC');
    DECLARE @lab int = (SELECT id FROM dbo.NhanVien WHERE maNhanVien = 'UAT26-LAB');
    DECLARE @cash int = (SELECT id FROM dbo.NhanVien WHERE maNhanVien = 'UAT26-CASH');

    DECLARE @shiftType int = (SELECT TOP (1) id FROM dbo.LoaiCa WHERE tenLoaiCa = N'Ca UAT 2026' ORDER BY id);
    IF @shiftType IS NULL
    BEGIN
        INSERT INTO dbo.LoaiCa (tenLoaiCa) VALUES (N'Ca UAT 2026');
        SET @shiftType = CONVERT(int, SCOPE_IDENTITY());
    END;
    DECLARE @shift int = (SELECT TOP (1) id FROM dbo.CaTruc WHERE maLoaiCa = @shiftType ORDER BY id);
    IF @shift IS NULL
    BEGIN
        INSERT INTO dbo.CaTruc (maLoaiCa, tenCa, gioBatDau, gioKetThuc, hoatDong)
        VALUES (@shiftType, N'Ca sáng UAT 2026', '07:00', '11:00', 1);
        SET @shift = CONVERT(int, SCOPE_IDENTITY());
    END;

    DECLARE @day date = @start, @scenario int, @code varchar(25), @dateCode char(8);
    DECLARE @patient int, @appointment int, @visit int, @orderId int, @invoice int, @prescription int;
    DECLARE @queue int, @checkedIn datetime2, @examAt datetime2, @labAt datetime2, @resultAt datetime2, @settledAt datetime2;
    DECLARE @total decimal(18,2), @paid decimal(18,2), @visitStatus varchar(25), @label nvarchar(100);
    DECLARE @addedVisits int = 0, @addedPatients int = 0;
    DECLARE @workday int, @lateMinutes int, @shiftStart datetime2;

    WHILE @day <= @end
    BEGIN
        SET @dateCode = CONVERT(char(8), @day, 112);
        IF NOT EXISTS (SELECT 1 FROM dbo.LichLamViec WHERE maNhanVien = @doctor AND ngayLamViec = @day)
        BEGIN
            SET @shiftStart = DATEADD(hour, 7, CAST(@day AS datetime2));
            SET @lateMinutes = CASE WHEN DAY(@day) % 5 = 0 THEN 15 ELSE 0 END;
            INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, maKhoa, maPhongKham,
                ngayLamViec, trangThai, nguonLich, ghiChu, createdAt, createdBy)
            VALUES (@doctor, @shift, @facility, @department, @room, @day, 'LAM_VIEC',
                    'HE_THONG', N'Ca làm giả lập UAT 2026', @shiftStart, @rec);
            SET @workday = CONVERT(int, SCOPE_IDENTITY());
            INSERT INTO dbo.ChamCong (maLichLamViec, thoiGianCheckIn, thoiGianCheckOut, trangThai,
                soGioLam, soGioDiMuon, createdAt, createdBy)
            VALUES (@workday, DATEADD(minute, @lateMinutes, @shiftStart), DATEADD(hour, 4, @shiftStart),
                    CASE WHEN @lateMinutes > 0 THEN 'DI_MUON' ELSE 'DUNG_GIO' END,
                    4 - @lateMinutes / 60.0, @lateMinutes / 60.0, DATEADD(hour, 4, @shiftStart), @rec);
        END;
        SET @scenario = 1;
        WHILE @scenario <= CASE WHEN @day = @end THEN 6 ELSE 4 END
        BEGIN
            SET @code = CONCAT('UAT26-', @dateCode, '-', CHAR(64 + @scenario));
            IF NOT EXISTS (SELECT 1 FROM dbo.BenhNhan WHERE maBenhNhanFormat = @code)
            BEGIN
                SET @label = CHOOSE(@scenario, N'Hoàn tất', N'Chờ xét nghiệm', N'Chờ cấp thuốc',
                                    N'Đã hủy', N'Chờ khám', N'Chưa tiếp đón');
                SET @checkedIn = DATEADD(minute, 420 + @scenario * 10, CAST(@day AS datetime2));
                SET @examAt = DATEADD(minute, 5, @checkedIn);
                SET @labAt = DATEADD(minute, 10, @examAt);
                SET @resultAt = DATEADD(minute, 20, @labAt);
                SET @settledAt = DATEADD(minute, 5, @resultAt);

                INSERT INTO dbo.BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, createdAt, createdBy)
                VALUES (@code, N'Bệnh nhân UAT', @label, '19950215', 'M', @checkedIn, @rec);
                SET @patient = CONVERT(int, SCOPE_IDENTITY());
                SET @addedPatients += 1;

                INSERT INTO dbo.BenhNhanCoSo (maBenhNhan, maCoSo, ngayDangKy, createdAt, createdBy)
                VALUES (@patient, @facility, @checkedIn, @checkedIn, @rec);

                IF @scenario <= 5
                BEGIN
                    SET @appointment = NULL;
                    IF @scenario = 1
                    BEGIN
                        INSERT INTO dbo.LichHen (maBenhNhan, maBacSi, maCoSo, maKhoa, thoiGianBatDau,
                                                 thoiGianKetThuc, trangThai, lyDo, createdAt, createdBy)
                        VALUES (@patient, @doctor, @facility, @department, @examAt, DATEADD(minute, 20, @examAt),
                                'HOAN_THANH', @label, DATEADD(day, -1, @checkedIn), @rec);
                        SET @appointment = CONVERT(int, SCOPE_IDENTITY());
                    END;

                    SELECT @queue = ISNULL(MAX(soThuTu), 0) + 1 FROM dbo.LuotKham WITH (UPDLOCK, HOLDLOCK)
                    WHERE maPhongKham = @room AND ngayKham = @day;
                    SET @visitStatus = CHOOSE(@scenario, 'HOAN_THANH', 'CHO_CLS', 'DA_KHAM', 'DA_HUY', 'CHO_KHAM');
                    INSERT INTO dbo.LuotKham (maBenhNhan, maBacSi, maLichHen, maCoSo, maKhoa, maPhongKham,
                        trangThai, soThuTu, soThuTuDisplay, ngayKham, thoiGianTiepNhan, thoiGianBatDauKham,
                        thoiGianKetThucKham, lyDoKham, doiTuongKham, maDichVuKham, createdAt, createdBy)
                    VALUES (@patient, CASE WHEN @scenario <= 3 THEN @doctor END, @appointment,
                        @facility, @department, @room, @visitStatus, @queue,
                        CASE WHEN @queue < 10 THEN CONCAT('0', @queue) ELSE CONVERT(varchar(12), @queue) END,
                        @day, @checkedIn, CASE WHEN @scenario <= 3 THEN @examAt END,
                        CASE WHEN @scenario IN (1, 3) THEN @settledAt END, CONCAT(@code, N' / ', @label),
                        'THU_PHI', @exam, @checkedIn, @rec);
                    SET @visit = CONVERT(int, SCOPE_IDENTITY());
                    SET @addedVisits += 1;

                    INSERT INTO dbo.DangKyKhamGia (maLuotKham, maDichVu, tenDichVu, soLuong, donGia, createdAt, createdBy)
                    VALUES (@visit, @exam, @examName, 1, @examPrice, @checkedIn, @rec);
                END;

                IF @scenario IN (1, 3)
                    INSERT INTO dbo.ChanDoan (maLuotKham, maICD, chanDoanText, laChinh, createdAt, createdBy)
                    VALUES (@visit, @icd, N'Kết luận giả lập UAT', 1, @settledAt, @doctor);

                IF @scenario IN (1, 2)
                BEGIN
                    INSERT INTO dbo.ChiDinhDichVu (maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien,
                        bacSiThucHien, donGia, trangThai, thoiGianChiDinh, thoiGianThucHien, thoiGianTraKetQua,
                        maPhieuChiDinh, soBarcode, thoiGianBatDauLayMau, thoiGianKetThucLayMau, nguoiLayMau,
                        noiLayMau, ketQua, ketLuan, createdAt, createdBy)
                    VALUES (@visit, @labService, @doctor, @labRoom, CASE WHEN @scenario = 1 THEN @lab END, @labPrice,
                        CASE WHEN @scenario = 1 THEN 'DA_DUYET_KET_QUA' ELSE 'CHO_THUC_HIEN' END,
                        @examAt, CASE WHEN @scenario = 1 THEN @labAt END, CASE WHEN @scenario = 1 THEN @resultAt END,
                        @code, CONCAT('UAT', @dateCode, @scenario),
                        CASE WHEN @scenario = 1 THEN DATEADD(minute, -5, @labAt) END,
                        CASE WHEN @scenario = 1 THEN @labAt END, CASE WHEN @scenario = 1 THEN @lab END,
                        N'Lấy mẫu huyết học', CASE WHEN @scenario = 1 THEN N'Kết quả giả lập' END,
                        CASE WHEN @scenario = 1 THEN N'Đã duyệt kết quả UAT' END, @examAt, @doctor);
                    SET @orderId = CONVERT(int, SCOPE_IDENTITY());
                    IF @scenario = 1
                        INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri,
                            donViDo, khoangThamChieu, createdAt, createdBy)
                        VALUES (@orderId, N'WBC', N'7.0', N'10^9/L', N'4.0–10.0', @resultAt, @lab);
                END;

                IF @scenario = 3
                BEGIN
                    INSERT INTO dbo.DonThuoc (maLuotKham, maBacSi, maCoSo, maKhoXuat, ngayKe,
                        trangThai, ghiChu, createdAt, createdBy)
                    VALUES (@visit, @doctor, @facility, @warehouse, @settledAt, 'DA_DUYET', @code, @settledAt, @doctor);
                    SET @prescription = CONVERT(int, SCOPE_IDENTITY());
                    INSERT INTO dbo.ChiTietDonThuoc (maDonThuoc, maItem, soLuongKe, donGiaKe, huongDan, createdAt, createdBy)
                    VALUES (@prescription, @item, 2, @drugPrice, N'Dòng thuốc giả lập để kiểm thử xuất kho', @settledAt, @doctor);
                END;

                IF @scenario IN (1, 2, 3)
                BEGIN
                    SET @total = @examPrice + CASE WHEN @scenario IN (1, 2) THEN @labPrice ELSE 2 * @drugPrice END;
                    SET @paid = CASE WHEN @scenario = 2 THEN @examPrice ELSE @total END;
                    INSERT INTO dbo.HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap, tongTien,
                        soTienBenhNhanChiTra, daThanhToan, trangThai, ghiChu, createdAt, createdBy)
                    VALUES (@code, @visit, @patient, @facility, @checkedIn, @total, @total, @paid,
                        CASE WHEN @scenario = 2 THEN 'THANH_TOAN_MOT_PHAN' ELSE 'DA_THANH_TOAN' END,
                        @label, @checkedIn, @rec);
                    SET @invoice = CONVERT(int, SCOPE_IDENTITY());

                    INSERT INTO dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong,
                        donGia, doiTuongThanhToan, soTienBenhNhan, createdAt, createdBy)
                    VALUES (@invoice, 'DICH_VU_KHAM', @exam, @examName, 1, @examPrice, N'THU_PHI',
                            @examPrice, @checkedIn, @rec);
                    IF @scenario IN (1, 2)
                        INSERT INTO dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong,
                            donGia, doiTuongThanhToan, soTienBenhNhan, createdAt, createdBy)
                        VALUES (@invoice, 'DICH_VU_CLS', @orderId, @labName, 1, @labPrice, N'THU_PHI',
                                @labPrice, @examAt, @doctor);
                    IF @scenario = 3
                        INSERT INTO dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong,
                            donGia, doiTuongThanhToan, soTienBenhNhan, createdAt, createdBy)
                        VALUES (@invoice, 'DON_THUOC', @prescription, @drugName, 2, @drugPrice, N'THU_PHI',
                                2 * @drugPrice, @settledAt, @doctor);

                    INSERT INTO dbo.PhieuThu (maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu,
                        soThu, daChotSo, createdAt, createdBy)
                        VALUES (@invoice, @paid, DATEADD(minute, 1, @settledAt),
                            CASE WHEN DAY(@day) % 2 = 0 THEN 'CHUYEN_KHOAN' ELSE 'TIEN_MAT' END,
                            @cash, @code, N'Sổ thu UAT', CASE WHEN @day < @end THEN 1 ELSE 0 END,
                            DATEADD(minute, 1, @settledAt), @cash);

                    IF @scenario = 2
                        INSERT INTO dbo.CongNoBenhNhan (maHoaDon, maBenhNhan, soTienNo, hanThanhToan, createdAt, createdBy)
                        VALUES (@invoice, @patient, @total - @paid, DATEADD(day, 7, @day), @settledAt, @cash);
                END;
            END;
            SET @scenario += 1;
        END;
        SET @day = DATEADD(day, 1, @day);
    END;

    -- Payroll snapshots support reports for two closed periods and one open period.
    DECLARE @month int = 9, @period int, @periodStart date, @periodEnd date;
    WHILE @month <= 11
    BEGIN
        SET @periodStart = DATEFROMPARTS(2026, @month, 1);
        SET @periodEnd = EOMONTH(@periodStart);
        SET @period = (SELECT TOP (1) id FROM dbo.KyLuong
                       WHERE nam = 2026 AND thang = @month AND isDeleted = 0 ORDER BY id);
        IF @period IS NULL
        BEGIN
            INSERT INTO dbo.KyLuong (tenKy, thang, nam, tuNgay, denNgay, daChot)
            VALUES (CONCAT(N'Kỳ lương UAT 2026-', @month), @month, 2026, @periodStart, @periodEnd,
                    CASE WHEN @month < 11 THEN 1 ELSE 0 END);
            SET @period = CONVERT(int, SCOPE_IDENTITY());
        END;
        IF NOT EXISTS (SELECT 1 FROM dbo.BangLuong WHERE maKyLuong = @period AND maNhanVien = @doctor)
            INSERT INTO dbo.BangLuong (maKyLuong, maNhanVien, luongCoBan, heSoLuong, thucLinh)
            VALUES (@period, @doctor, @baseSalary, 1, @baseSalary);
        SET @month += 1;
    END;

    COMMIT TRANSACTION;
    SELECT DB_NAME() AS databaseName, @start AS fromDate, @end AS throughDate,
           @addedPatients AS insertedPatients, @addedVisits AS insertedVisits;
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
