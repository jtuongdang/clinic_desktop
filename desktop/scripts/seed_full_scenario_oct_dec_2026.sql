-- ==============================================================================
-- KỊCH BẢN DỮ LIỆU TOÀN BỘ TỪ 01/10/2026 ĐẾN 09/12/2026 (HÔM NAY)
-- Database: clinicDb (Bệnh viện Sản Nhi Bắc Ninh)
-- Tính chất: Idempotent (chạy lại không trùng lặp), giữ nguyên dữ liệu hiện có.
-- Bao phủ đầy đủ phân hệ:
--   1. Bệnh nhân, BHYT, Tiền sử bệnh
--   2. Lịch hẹn (quá khứ hoàn thành/hủy + hôm nay & sắp tới)
--   3. Tiếp đón, Lượt khám, Sinh hiệu, Chẩn đoán ICD (70 ngày + đủ trạng thái hôm nay)
--   4. Cận lâm sàng (Xét nghiệm + CĐHA + Chi tiết kết quả XN)
--   5. Đơn thuốc, Nhập kho, Thanh toán NCC, Xuất kho, InventoryTransaction
--   6. Hóa đơn, Chi tiết hóa đơn (BHYT & Thu phí), Phiếu thu, Công nợ, Phiếu hoàn trả
--   7. Lịch làm việc & Chấm công nối tiếp (24/11/2026 -> 09/12/2026) + Kỳ lương T12/2026
-- ==============================================================================
USE clinicDb;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET ARITHABORT ON;
SET NUMERIC_ROUNDABORT OFF;
GO

BEGIN TRY
    BEGIN TRANSACTION;

    DECLARE @facility INT = 1;
    DECLARE @deptExam INT = 1;
    DECLARE @deptLab  INT = 4;
    DECLARE @warehouse INT = (SELECT TOP (1) id FROM dbo.Kho
        WHERE maCoSo=@facility AND loaiKho IN ('KHO_TONG','TONG_HOP')
          AND trangThai='HOAT_DONG' AND isDeleted=0 ORDER BY id);
    IF @warehouse IS NULL THROW 51020, N'Không tìm thấy Kho Tổng đang hoạt động.', 1;

    -- Nhân sự hiện có trong clinicDb
    DECLARE @adminId INT = ISNULL((SELECT TOP 1 id FROM dbo.NhanVien WHERE username = 'admin' AND isDeleted = 0), 1);
    DECLARE @doc1Id  INT = ISNULL((SELECT TOP 1 id FROM dbo.NhanVien WHERE username = 'tiennv' AND isDeleted = 0), 2);
    DECLARE @doc2Id  INT = ISNULL((SELECT TOP 1 id FROM dbo.NhanVien WHERE username = 'ductm' AND isDeleted = 0), 5);
    DECLARE @recId   INT = ISNULL((SELECT TOP 1 id FROM dbo.NhanVien WHERE username = 'hapt' AND isDeleted = 0), 6);
    DECLARE @pharId  INT = ISNULL((SELECT TOP 1 id FROM dbo.NhanVien WHERE username = 'baonq' AND isDeleted = 0), 7);
    DECLARE @cashId  INT = ISNULL((SELECT TOP 1 id FROM dbo.NhanVien WHERE username = 'lanvn' AND isDeleted = 0), 8);
    DECLARE @labId   INT = ISNULL((SELECT TOP 1 id FROM dbo.NhanVien WHERE username = 'huyhg' AND isDeleted = 0), 9);

    -- ==========================================================================
    -- 1. BỔ SUNG 30 BỆNH NHÂN THỰC TẾ + BHYT + TIỀN SỬ BỆNH
    -- ==========================================================================
    DECLARE @PatientSeed TABLE (
        seq INT PRIMARY KEY,
        code VARCHAR(30),
        ho NVARCHAR(100),
        ten NVARCHAR(50),
        ngaySinh DATE,
        gioiTinh CHAR(1),
        dienThoai VARCHAR(20),
        cccd VARCHAR(20),
        diaChi NVARCHAR(255),
        hasBHYT BIT,
        mucHuong INT,
        soBHYT VARCHAR(30),
        tienSuLoai VARCHAR(30),
        tienSuMoTa NVARCHAR(255)
    );

    INSERT INTO @PatientSeed VALUES
    (1,  'BN2610-001', N'Nguyễn Minh',    N'Anh',    '2021-03-14', 'F', '0913100001', '027321000101', N'Phường Ninh Xá, TP. Bắc Ninh',        1, 100, 'TE1272726000001', 'DI_UNG',       N'Dị ứng nhẹ với phấn hoa'),
    (2,  'BN2610-002', N'Trần Quốc',      N'Bình',   '1988-07-22', 'M', '0913100002', '027088000102', N'Phường Suối Hoa, TP. Bắc Ninh',       1, 80,  'DN4272726000002', 'BENH_MAN_TINH',N'Tăng huyết áp độ 1, đang theo dõi'),
    (3,  'BN2610-003', N'Lê Thị Hồng',    N'Châu',   '1994-11-05', 'F', '0913100003', '027194000103', N'Phường Tiền An, TP. Bắc Ninh',        0, 0,   NULL,              'SAN_KHOA',     N'Sinh thường lần 1 năm 2022'),
    (4,  'BN2610-004', N'Phạm Gia',       N'Dũng',   '2019-06-18', 'M', '0913100004', '027219000104', N'Phường Võ Cường, TP. Bắc Ninh',       1, 100, 'TE1272726000004', NULL,           NULL),
    (5,  'BN2610-005', N'Hoàng Thanh',    N'Hà',     '1979-02-11', 'F', '0913100005', '027179000105', N'Phường Đại Phúc, TP. Bắc Ninh',       1, 80,  'DN4272726000005', 'BENH_MAN_TINH',N'Đái tháo đường typ 2 kiểm soát tốt'),
    (6,  'BN2610-006', N'Vũ Đức',         N'Hải',    '1965-09-29', 'M', '0913100006', '027065000106', N'TP. Từ Sơn, Bắc Ninh',                1, 100, 'HT2272726000006', 'BENH_MAN_TINH',N'Tăng huyết áp và rối loạn lipid máu'),
    (7,  'BN2610-007', N'Đỗ Thị Kim',     N'Huệ',    '1996-04-17', 'F', '0913100007', '027196000107', N'Thị xã Quế Võ, Bắc Ninh',             0, 0,   NULL,              'DI_UNG',       N'Dị ứng thuốc kháng sinh nhóm Penicillin'),
    (8,  'BN2610-008', N'Bùi Quang',      N'Huy',    '2023-08-03', 'M', '0913100008', '027223000108', N'Huyện Tiên Du, Bắc Ninh',             1, 100, 'TE1272726000008', NULL,           NULL),
    (9,  'BN2610-009', N'Đặng Thùy',      N'Linh',   '1991-12-25', 'F', '0913100009', '027191000109', N'Phường Kinh Bắc, TP. Bắc Ninh',       0, 0,   NULL,              'SAN_KHOA',     N'Thai kỳ tuần 28, khám định kỳ'),
    (10, 'BN2610-010', N'Ngô Văn',        N'Long',   '1984-01-30', 'M', '0913100010', '027084000110', N'Thị xã Thuận Thành, Bắc Ninh',        1, 80,  'DN4272726000010', 'BENH_MAN_TINH',N'Viêm dạ dày trào ngược thực quản'),
    (11, 'BN2610-011', N'Dương Bảo',      N'Ngọc',   '2020-05-09', 'F', '0913100011', '027320000111', N'Phường Vũ Ninh, TP. Bắc Ninh',        1, 100, 'TE1272726000011', 'BENH_MAN_TINH',N'Viêm mũi dị ứng theo mùa'),
    (12, 'BN2610-012', N'Nguyễn Hoàng',   N'Nam',    '1990-10-12', 'M', '0913100012', '027090000112', N'Huyện Yên Phong, Bắc Ninh',           0, 0,   NULL,              NULL,           NULL),
    (13, 'BN2610-013', N'Trần Thị Thu',   N'Phương', '1993-03-08', 'F', '0913100013', '027193000113', N'Phường Thị Cầu, TP. Bắc Ninh',        1, 80,  'DN4272726000013', 'SAN_KHOA',     N'Tiền sử mổ lấy thai năm 2023'),
    (14, 'BN2610-014', N'Lý Gia',         N'Phúc',   '2022-01-19', 'M', '0913100014', '027222000114', N'Phường Hạp Lĩnh, TP. Bắc Ninh',       1, 100, 'TE1272726000014', NULL,           NULL),
    (15, 'BN2610-015', N'Phạm Văn',       N'Quân',   '1972-06-27', 'M', '0913100015', '027072000115', N'Huyện Gia Bình, Bắc Ninh',            1, 80,  'DN4272726000015', 'BENH_MAN_TINH',N'Hen phế quản nhẹ'),
    (16, 'BN2610-016', N'Nguyễn Khánh',   N'Vy',     '2017-11-14', 'F', '0913100016', '027317000116', N'TP. Từ Sơn, Bắc Ninh',                0, 0,   NULL,              NULL,           NULL),
    (17, 'BN2610-017', N'Trịnh Công',     N'Sơn',    '1986-08-04', 'M', '0913100017', '027086000117', N'Phường Khắc Niệm, TP. Bắc Ninh',      0, 0,   NULL,              'PHAU_THUAT',   N'Phẫu thuật nội soi ruột thừa năm 2019'),
    (18, 'BN2610-018', N'Lê Ngọc',        N'Thảo',   '1998-09-16', 'F', '0913100018', '027198000118', N'Phường Suối Hoa, TP. Bắc Ninh',       0, 0,   NULL,              NULL,           NULL),
    (19, 'BN2610-019', N'Hoàng Minh',     N'Triết',  '2024-02-20', 'M', '0913100019', '027224000119', N'Phường Võ Cường, TP. Bắc Ninh',       1, 100, 'TE1272726000019', NULL,           NULL),
    (20, 'BN2610-020', N'Vũ Thị Thanh',   N'Tâm',    '1968-05-02', 'F', '0913100020', '027168000120', N'Huyện Lương Tài, Bắc Ninh',           0, 0,   NULL,              'BENH_MAN_TINH',N'Thoái hóa khớp gối, tăng huyết áp'),
    (21, 'BN2610-021', N'Nguyễn Tuấn',    N'Kiệt',   '2018-07-11', 'M', '0913100021', '027218000121', N'Phường Đại Phúc, TP. Bắc Ninh',       0, 0,   NULL,              NULL,           NULL),
    (22, 'BN2610-022', N'Đoàn Thị Mai',   N'Hương',  '1995-01-23', 'F', '0913100022', '027195000122', N'Huyện Tiên Du, Bắc Ninh',             0, 0,   NULL,              'DI_UNG',       N'Dị ứng hải sản mức độ nhẹ'),
    (23, 'BN2610-023', N'Phan Văn',       N'Thành',  '1981-04-06', 'M', '0913100023', '027081000123', N'Phường Ninh Xá, TP. Bắc Ninh',        0, 0,   NULL,              'BENH_MAN_TINH',N'Rối loạn mỡ máu'),
    (24, 'BN2610-024', N'Tạ Quỳnh',       N'Nhi',    '2021-10-30', 'F', '0913100024', '027321000124', N'Phường Kinh Bắc, TP. Bắc Ninh',       0, 0,   NULL,              NULL,           NULL),
    (25, 'BN2610-025', N'Cao Đức',        N'Thịnh',  '1976-12-15', 'M', '0913100025', '027076000125', N'Thị xã Quế Võ, Bắc Ninh',             0, 0,   NULL,              'BENH_MAN_TINH',N'Viêm xoang mạn tính'),
    (26, 'BN2610-026', N'Nguyễn Phương',  N'Uyên',   '1997-06-09', 'F', '0913100026', '027197000126', N'Phường Tiền An, TP. Bắc Ninh',        0, 0,   NULL,              NULL,           NULL),
    (27, 'BN2610-027', N'Bùi Anh',        N'Tú',     '2020-09-21', 'M', '0913100027', '027220000127', N'Phường Vũ Ninh, TP. Bắc Ninh',        0, 0,   NULL,              NULL,           NULL),
    (28, 'BN2610-028', N'Đinh Thị Ngọc',  N'Lan',    '1989-03-19', 'F', '0913100028', '027189000128', N'TP. Từ Sơn, Bắc Ninh',                0, 0,   NULL,              'SAN_KHOA',     N'Khám phụ khoa định kỳ'),
    (29, 'BN2610-029', N'Lê Hữu',         N'Nghĩa',  '1963-11-08', 'M', '0913100029', '027063000129', N'Phường Suối Hoa, TP. Bắc Ninh',       0, 0,   NULL,              'BENH_MAN_TINH',N'Tăng huyết áp, suy giãn tĩnh mạch'),
    (30, 'BN2610-030', N'Phạm Bảo',       N'Trâm',   '2019-12-01', 'F', '0913100030', '027319000130', N'Phường Võ Cường, TP. Bắc Ninh',       0, 0,   NULL,              NULL,           NULL);

    INSERT INTO dbo.BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, dienThoai, soCCCD, diaChi, createdAt, createdBy)
    SELECT p.code, p.ho, p.ten, p.ngaySinh, p.gioiTinh, p.dienThoai, p.cccd, p.diaChi, '2026-10-01 07:00:00', @recId
    FROM @PatientSeed p
    WHERE NOT EXISTS (SELECT 1 FROM dbo.BenhNhan b WHERE b.maBenhNhanFormat = p.code);

    INSERT INTO dbo.BenhNhanCoSo (maBenhNhan, maCoSo, ngayDangKy, createdAt, createdBy)
    SELECT b.id, @facility, '2026-10-01 07:00:00', '2026-10-01 07:00:00', @recId
    FROM @PatientSeed p
    JOIN dbo.BenhNhan b ON b.maBenhNhanFormat = p.code
    WHERE NOT EXISTS (SELECT 1 FROM dbo.BenhNhanCoSo bc WHERE bc.maBenhNhan = b.id AND bc.maCoSo = @facility);

    INSERT INTO dbo.BaoHiem (maBenhNhan, loaiBaoHiem, soBaoHiem, ngayBatDau, ngayHetHan, mucHuong, maNoiDangKyKCB, noiDangKyKCB, diaChiThe, dungTuyen, createdAt, createdBy)
    SELECT b.id, 'BHYT', p.soBHYT, '2026-01-01', '2027-12-31', p.mucHuong, '27-002', N'Bệnh viện Sản Nhi Bắc Ninh', p.diaChi, 1, '2026-10-01 07:05:00', @recId
    FROM @PatientSeed p
    JOIN dbo.BenhNhan b ON b.maBenhNhanFormat = p.code
    WHERE p.hasBHYT = 1
      AND NOT EXISTS (SELECT 1 FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = b.id AND bh.isDeleted = 0);

    INSERT INTO dbo.TienSuBenh (maBenhNhan, loaiTienSu, moTa, maCoSo, maKhoa, createdAt, createdBy)
    SELECT b.id, p.tienSuLoai, p.tienSuMoTa, @facility, @deptExam, '2026-10-01 07:10:00', @doc1Id
    FROM @PatientSeed p
    JOIN dbo.BenhNhan b ON b.maBenhNhanFormat = p.code
    WHERE p.tienSuLoai IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM dbo.TienSuBenh ts WHERE ts.maBenhNhan = b.id AND ts.moTa = p.tienSuMoTa);

    -- Bảng ánh xạ seq -> patientId + BHYT
    DECLARE @Patients TABLE (seq INT PRIMARY KEY, patientId INT, code VARCHAR(30), hasBHYT BIT, mucHuong INT);
    INSERT INTO @Patients
    SELECT p.seq, b.id, p.code, p.hasBHYT, p.mucHuong
    FROM @PatientSeed p
    JOIN dbo.BenhNhan b ON b.maBenhNhanFormat = p.code;

    -- ==========================================================================
    -- 2. NHẬP KHO ĐỊNH KỲ (THÁNG 10, THÁNG 11, ĐẦU THÁNG 12/2026) + THANH TOÁN NCC
    -- ==========================================================================
    DECLARE @ImportBatches TABLE (
        soPhieu VARCHAR(30),
        maNCC INT,
        ngayNhap DATETIME2,
        maItem INT,
        soLo VARCHAR(30),
        hanSD DATE,
        soLuong DECIMAL(18,4),
        giaNhap DECIMAL(18,2),
        giaBan DECIMAL(18,2),
        soPhieuChi VARCHAR(30),
        loaiPhieu NVARCHAR(30)
    );

    INSERT INTO @ImportBatches VALUES
    ('PN-202610-001', 7, '2026-10-02 08:30:00', 3,  'P0824',       '2029-11-16', 1000, 500,   1000,  'PC-202610-001', N'Chuyển khoản'),
    ('PN-202610-002', 8, '2026-10-15 09:00:00', 6,  'LO-THUOC006', '2028-11-18', 400,  6500,  8774,  'PC-202610-002', N'Chuyển khoản'),
    ('PN-202611-001', 7, '2026-11-03 08:45:00', 8,  'LO-THUOC008', '2028-11-18', 500,  3000,  4150,  'PC-202611-001', N'Chuyển khoản'),
    ('PN-202611-002', 8, '2026-11-18 10:15:00', 12, 'LO-THUOC012', '2028-11-18', 600,  1800,  2750,  'PC-202611-002', N'Tiền mặt'),
    ('PN-202612-001', 7, '2026-12-02 08:30:00', 5,  'LO-THUOC005', '2028-11-18', 300,  9000,  11416, 'PC-202612-001', N'Chuyển khoản');

    DECLARE @impSoPhieu VARCHAR(30), @impNCC INT, @impDate DATETIME2, @impItem INT, @impLo VARCHAR(30), @impHSD DATE;
    DECLARE @impQty DECIMAL(18,4), @impGiaNhap DECIMAL(18,2), @impGiaBan DECIMAL(18,2), @impPC VARCHAR(30), @impLoai NVARCHAR(30);
    DECLARE @pnId INT, @tkId INT, @tonTruoc DECIMAL(18,4);

    DECLARE imp_cur CURSOR LOCAL FAST_FORWARD FOR
        SELECT soPhieu, maNCC, ngayNhap, maItem, soLo, hanSD, soLuong, giaNhap, giaBan, soPhieuChi, loaiPhieu FROM @ImportBatches;
    OPEN imp_cur;
    FETCH NEXT FROM imp_cur INTO @impSoPhieu, @impNCC, @impDate, @impItem, @impLo, @impHSD, @impQty, @impGiaNhap, @impGiaBan, @impPC, @impLoai;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM dbo.PhieuNhapKho WHERE soPhieuNhap = @impSoPhieu)
        BEGIN
            INSERT INTO dbo.PhieuNhapKho (soPhieuNhap, maKho, maNhaCungCap, ngayNhap, tongTien, trangThai, ghiChu, createdAt, createdBy)
            VALUES (@impSoPhieu, @warehouse, @impNCC, @impDate, @impQty * @impGiaNhap, 'DA_NHAP', N'Nhập bổ sung định kỳ Q4/2026', @impDate, @pharId);
            SET @pnId = CONVERT(INT, SCOPE_IDENTITY());

            INSERT INTO dbo.ChiTietNhapKho (maPhieuNhap, maItem, soLo, hanSuDung, soLuong, giaNhap, giaBan, createdAt, createdBy)
            VALUES (@pnId, @impItem, @impLo, @impHSD, @impQty, @impGiaNhap, @impGiaBan, @impDate, @pharId);

            SELECT TOP 1 @tkId = id, @tonTruoc = soLuongTon
            FROM dbo.TonKho WHERE maKho = @warehouse AND maItem = @impItem AND soLo = @impLo AND isDeleted = 0;

            IF @tkId IS NOT NULL
            BEGIN
                UPDATE dbo.TonKho SET soLuongTon = soLuongTon + @impQty, updatedAt = @impDate, updatedBy = @pharId WHERE id = @tkId;
                INSERT INTO dbo.InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, tonTruocKhiThayDoi, tonSauKhiThayDoi, thoiGian, maChungTu, createdAt, createdBy)
                VALUES (@warehouse, @impItem, @tkId, 'NHAP_KHO', @impQty, @tonTruoc, @tonTruoc + @impQty, @impDate, @impSoPhieu, @impDate, @pharId);
            END;

            INSERT INTO dbo.ThanhToanPhieuNhap (maPhieuNhap, soPhieuChi, loaiPhieu, ngayThanhToan, soTien, ghiChu, trangThai, createdAt, createdBy)
            VALUES (@pnId, @impPC, @impLoai, DATEADD(HOUR, 2, @impDate), @impQty * @impGiaNhap, N'Thanh toán hóa đơn nhập kho NCC', 'HOAT_DONG', DATEADD(HOUR, 2, @impDate), @cashId);
        END;
        FETCH NEXT FROM imp_cur INTO @impSoPhieu, @impNCC, @impDate, @impItem, @impLo, @impHSD, @impQty, @impGiaNhap, @impGiaBan, @impPC, @impLoai;
    END;
    CLOSE imp_cur;
    DEALLOCATE imp_cur;

    -- ==========================================================================
    -- 3. KỊCH BẢN LỊCH HẸN, LƯỢT KHÁM, CLS, ĐƠN THUỐC, HÓA ĐƠN (01/10 -> 08/12/2026)
    -- ==========================================================================
    DECLARE @startDate DATE = '2026-10-01';
    DECLARE @yesterday DATE = '2026-12-08';
    DECLARE @today     DATE = '2026-12-09';
    DECLARE @day       DATE = @startDate;

    DECLARE @slot INT, @casesPerDay INT, @patSeq INT, @patId INT, @hasBhyt BIT, @mucHuong INT;
    DECLARE @roomId INT, @examSvcId INT, @examSvcName NVARCHAR(255), @examPrice DECIMAL(18,2);
    DECLARE @clsSvcId INT, @clsSvcName NVARCHAR(255), @clsPrice DECIMAL(18,2), @clsRoomId INT, @isLab BIT;
    DECLARE @icdId INT, @icdText NVARCHAR(255), @reason NVARCHAR(255);
    DECLARE @drug1Id INT, @drug1Name NVARCHAR(255), @drug1Price DECIMAL(18,2), @drug1Qty INT, @tk1Id INT;
    DECLARE @drug2Id INT, @drug2Name NVARCHAR(255), @drug2Price DECIMAL(18,2), @drug2Qty INT, @tk2Id INT;
    DECLARE @docId INT, @queueNo INT, @visitId INT, @apptId INT, @cdId INT, @dtId INT, @hdId INT, @pxId INT;
    DECLARE @tCheckIn DATETIME2, @tExam DATETIME2, @tEnd DATETIME2, @tPay DATETIME2;
    DECLARE @scCode VARCHAR(30), @dateStr CHAR(8);
    DECLARE @doiTuong VARCHAR(20), @bhytRatio DECIMAL(5,2);
    DECLARE @examBhyt DECIMAL(18,2), @examBn DECIMAL(18,2);
    DECLARE @clsBhyt DECIMAL(18,2), @clsBn DECIMAL(18,2);
    DECLARE @drugTotal DECIMAL(18,2), @totalBill DECIMAL(18,2), @totalBhyt DECIMAL(18,2), @totalBn DECIMAL(18,2), @paidAmt DECIMAL(18,2);
    DECLARE @isDebt BIT, @isCancelled BIT, @payMethod VARCHAR(20), @curTon DECIMAL(18,4);

    WHILE @day <= @yesterday
    BEGIN
        SET @dateStr = CONVERT(CHAR(8), @day, 112);
        -- Ngày thường 4 ca, Chủ nhật 2 ca
        SET @casesPerDay = CASE WHEN DATEPART(WEEKDAY, @day) = 1 THEN 2 ELSE 4 END;
        SET @slot = 1;

        WHILE @slot <= @casesPerDay
        BEGIN
            SET @scCode = CONCAT('SC26-', @dateStr, '-', @slot);

            IF NOT EXISTS (SELECT 1 FROM dbo.LuotKham WHERE lyDoKham LIKE @scCode + ' %')
            BEGIN
                SET @patSeq = ((DATEDIFF(DAY, @startDate, @day) * 4 + @slot - 1) % 30) + 1;
                SELECT @patId = patientId, @hasBhyt = hasBHYT, @mucHuong = mucHuong FROM @Patients WHERE seq = @patSeq;

                SET @tCheckIn = DATEADD(MINUTE, 450 + (@slot - 1) * 65 + (DAY(@day) % 15), CAST(@day AS DATETIME2));
                SET @tExam    = DATEADD(MINUTE, 12, @tCheckIn);
                SET @tEnd     = DATEADD(MINUTE, 42, @tExam);
                SET @tPay     = DATEADD(MINUTE, 5, @tEnd);
                SET @docId    = CASE WHEN (@slot + DAY(@day)) % 2 = 0 THEN @doc1Id ELSE @doc2Id END;

                -- Phân bổ phòng khám & dịch vụ khám
                IF (@slot % 4) = 1
                BEGIN
                    SET @roomId = 1; SET @examSvcId = 1; -- PK Nhi 1 / DV_KHAM_NHI
                    SET @icdId = CASE WHEN DAY(@day) % 2 = 0 THEN 3 ELSE 4 END;
                    SET @icdText = CASE WHEN DAY(@day) % 2 = 0 THEN N'Viêm mũi họng cấp, theo dõi sốt' ELSE N'Viêm họng cấp không biến chứng' END;
                    SET @reason = N'Ho, sốt nhẹ, sổ mũi 2 ngày';
                END
                ELSE IF (@slot % 4) = 2
                BEGIN
                    SET @roomId = 9; SET @examSvcId = 2; -- PK Nội tổng quát / DV_KHAM_NOI
                    SET @icdId = CASE WHEN DAY(@day) % 3 = 0 THEN 1 WHEN DAY(@day) % 3 = 1 THEN 2 ELSE 6 END;
                    SET @icdText = CASE WHEN DAY(@day) % 3 = 0 THEN N'Tăng huyết áp vô căn tái khám' WHEN DAY(@day) % 3 = 1 THEN N'Đái tháo đường typ 2 kiểm tra định kỳ' ELSE N'Viêm dạ dày cấp' END;
                    SET @reason = N'Đau đầu, mệt mỏi, kiểm tra sức khỏe định kỳ';
                END
                ELSE IF (@slot % 4) = 3
                BEGIN
                    SET @roomId = 14; SET @examSvcId = 11; -- PK Tai Mũi Họng / DV_KHAM_TMH
                    SET @icdId = CASE WHEN DAY(@day) % 2 = 0 THEN 15 ELSE 14 END;
                    SET @icdText = CASE WHEN DAY(@day) % 2 = 0 THEN N'Viêm amiđan cấp' ELSE N'Viêm tai giữa cấp' END;
                    SET @reason = N'Đau rát họng, nuốt vướng, ù tai';
                END
                ELSE
                BEGIN
                    SET @roomId = 5; SET @examSvcId = 10; -- PK Sản-Phụ khoa / DV_KHAM_PHUSAN
                    SET @icdId = 5;
                    SET @icdText = N'Khám theo dõi định kỳ sản phụ khoa / nội khoa';
                    SET @reason = N'Khám định kỳ theo lịch hẹn';
                END;

                SELECT @examSvcName = tenDichVu, @examPrice = donGia FROM dbo.DanhMucDichVu WHERE id = @examSvcId;

                -- Trạng thái đặc biệt: ~7% hủy lượt khám, ~10% thanh toán một phần (có công nợ)
                SET @isCancelled = CASE WHEN @slot = 4 AND DAY(@day) IN (5, 14, 23) THEN 1 ELSE 0 END;
                SET @isDebt      = CASE WHEN @isCancelled = 0 AND @slot = 2 AND DAY(@day) IN (4, 11, 19, 26) THEN 1 ELSE 0 END;

                -- Tạo Lịch hẹn cho ca slot 1 và slot 3
                SET @apptId = NULL;
                IF @slot IN (1, 3)
                BEGIN
                    INSERT INTO dbo.LichHen (maBenhNhan, maBacSi, maCoSo, maKhoa, thoiGianBatDau, thoiGianKetThuc, trangThai, lyDo, nguonDat, createdAt, createdBy)
                    VALUES (@patId, @docId, @facility, @deptExam, @tExam, DATEADD(MINUTE, 30, @tExam),
                            CASE WHEN @isCancelled = 1 THEN 'DA_HUY' ELSE 'HOAN_THANH' END,
                            @reason, CASE WHEN @slot = 1 THEN 'LE_TAN' ELSE 'DIEN_THOAI' END,
                            DATEADD(DAY, -1, @tCheckIn), @recId);
                    SET @apptId = CONVERT(INT, SCOPE_IDENTITY());
                END;

                -- Số thứ tự phòng khám trong ngày
                SELECT @queueNo = ISNULL(MAX(soThuTu), 0) + 1
                FROM dbo.LuotKham WHERE maPhongKham = @roomId AND ngayKham = @day;

                SET @doiTuong = CASE WHEN @hasBhyt = 1 THEN 'BHYT' ELSE 'THU_PHI' END;
                SET @bhytRatio = CASE WHEN @hasBhyt = 1 THEN CAST(@mucHuong AS DECIMAL(5,2)) / 100.0 ELSE 0 END;

                -- Tạo Lượt khám
                INSERT INTO dbo.LuotKham (
                    maBenhNhan, maBacSi, maLichHen, maCoSo, maKhoa, maPhongKham,
                    hinhThucDieuTri, trangThai, soThuTu, soThuTuDisplay, ngayKham,
                    thoiGianTiepNhan, thoiGianBatDauKham, thoiGianKetThucKham,
                    lyDoKham, doiTuongKham, maDichVuKham,
                    quaTrinhBenhLy, khamToanThan, tomTatBenhAn, huongDieuTri, loiDanBacSi,
                    ketQuaDieuTri, huongXuTri, createdAt, createdBy
                )
                VALUES (
                    @patId, CASE WHEN @isCancelled = 1 THEN NULL ELSE @docId END, @apptId, @facility, @deptExam, @roomId,
                    'NGOAI_TRU', CASE WHEN @isCancelled = 1 THEN 'DA_HUY' ELSE 'HOAN_THANH' END,
                    @queueNo, RIGHT('0' + CAST(@queueNo AS VARCHAR(10)), 2), @day,
                    @tCheckIn,
                    CASE WHEN @isCancelled = 1 THEN NULL ELSE @tExam END,
                    CASE WHEN @isCancelled = 1 THEN NULL ELSE @tEnd END,
                    CONCAT(@scCode, N' - ', @reason), @doiTuong, @examSvcId,
                    CASE WHEN @isCancelled = 1 THEN NULL ELSE N'Triệu chứng khởi phát 2-3 ngày trước khi đến khám, tỉnh táo, tiếp xúc tốt.' END,
                    CASE WHEN @isCancelled = 1 THEN NULL ELSE N'Da niêm mạc hồng, không phù, không xuất huyết dưới da, hạch ngoại vi không sờ thấy.' END,
                    CASE WHEN @isCancelled = 1 THEN NULL ELSE @icdText END,
                    CASE WHEN @isCancelled = 1 THEN NULL ELSE N'Điều trị ngoại trú theo đơn thuốc, tái khám khi có dấu hiệu bất thường.' END,
                    CASE WHEN @isCancelled = 1 THEN NULL ELSE N'Uống thuốc đúng giờ, uống đủ nước, nghỉ ngơi hợp lý.' END,
                    CASE WHEN @isCancelled = 1 THEN NULL ELSE N'Ổn định' END,
                    CASE WHEN @isCancelled = 1 THEN NULL ELSE N'Cấp đơn về nhà' END,
                    @tCheckIn, @recId
                );
                SET @visitId = CONVERT(INT, SCOPE_IDENTITY());

                INSERT INTO dbo.DangKyKhamGia (maLuotKham, maDichVu, tenDichVu, soLuong, donGia, createdAt, createdBy)
                VALUES (@visitId, @examSvcId, @examSvcName, 1, @examPrice, @tCheckIn, @recId);

                IF @isCancelled = 0
                BEGIN
                    -- Sinh hiệu
                    INSERT INTO dbo.SinhHieu (maLuotKham, mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao, bmi, spo2, createdAt, createdBy)
                    VALUES (
                        @visitId,
                        72 + ((@slot * 5 + DAY(@day)) % 22),
                        36.5 + ((@slot + DAY(@day)) % 12) * 0.1,
                        110 + ((@slot * 3 + DAY(@day)) % 25),
                        70 + ((@slot * 2 + DAY(@day)) % 15),
                        18 + (@slot % 4),
                        CASE WHEN @roomId = 1 THEN 18.5 + (@slot % 6) ELSE 54.0 + (DAY(@day) % 18) END,
                        CASE WHEN @roomId = 1 THEN 105.0 + (@slot * 3) ELSE 160.0 + (DAY(@day) % 15) END,
                        CASE WHEN @roomId = 1 THEN 16.8 ELSE 21.5 END,
                        98.0 + (@slot % 2),
                        DATEADD(MINUTE, 5, @tCheckIn), @recId
                    );

                    -- Chẩn đoán ICD
                    INSERT INTO dbo.ChanDoan (maLuotKham, maICD, chanDoanText, laChinh, loaiChanDoan, createdAt, createdBy)
                    VALUES (@visitId, @icdId, @icdText, 1, 'CHINH', @tEnd, @docId);

                    -- Chỉ định Cận lâm sàng (ca slot 1, 2, 3)
                    SET @cdId = NULL;
                    SET @clsPrice = 0; SET @clsBhyt = 0; SET @clsBn = 0;
                    IF @slot IN (1, 2, 3)
                    BEGIN
                        IF @slot = 1
                        BEGIN
                            SET @clsSvcId = 3; SET @clsRoomId = 8; SET @isLab = 1; -- XN_CTM
                        END
                        ELSE IF @slot = 2
                        BEGIN
                            SET @clsSvcId = CASE WHEN DAY(@day) % 2 = 0 THEN 4 ELSE 2023 END; -- XN_GLUCOSE / XN_MD_CRP
                            SET @clsRoomId = 8; SET @isLab = 1;
                        END
                        ELSE
                        BEGIN
                            SET @clsSvcId = CASE WHEN DAY(@day) % 2 = 0 THEN 6 ELSE 5 END; -- Siêu âm bụng / X-quang ngực
                            SET @clsRoomId = CASE WHEN DAY(@day) % 2 = 0 THEN 6 ELSE 7 END;
                            SET @isLab = 0;
                        END;

                        SELECT @clsSvcName = tenDichVu, @clsPrice = donGia FROM dbo.DanhMucDichVu WHERE id = @clsSvcId;

                        INSERT INTO dbo.ChiDinhDichVu (
                            maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien,
                            soLuong, donGia, trangThai, ketQua, ketLuan,
                            thoiGianChiDinh, thoiGianThucHien, thoiGianTraKetQua,
                            maPhieuChiDinh, soBarcode, thoiGianBatDauLayMau, thoiGianKetThucLayMau,
                            nguoiLayMau, noiLayMau, createdAt, createdBy
                        )
                        VALUES (
                            @visitId, @clsSvcId, @docId, @clsRoomId, @labId,
                            1, @clsPrice, 'DA_DUYET_KET_QUA',
                            CASE WHEN @isLab = 1 THEN N'Các chỉ số trong giới hạn cho phép' ELSE N'Hình ảnh chưa phát hiện tổn thương bất thường cấp tính' END,
                            CASE WHEN @isLab = 1 THEN N'Kết quả xét nghiệm đã duyệt' ELSE N'Kết luận CĐHA bình thường' END,
                            DATEADD(MINUTE, 5, @tExam), DATEADD(MINUTE, 15, @tExam), DATEADD(MINUTE, 35, @tExam),
                            @scCode, CONCAT('BC', @dateStr, @slot),
                            DATEADD(MINUTE, 10, @tExam), DATEADD(MINUTE, 15, @tExam),
                            @labId, CASE WHEN @isLab = 1 THEN N'Phòng lấy mẫu xét nghiệm' ELSE N'Phòng CĐHA' END,
                            DATEADD(MINUTE, 5, @tExam), @docId
                        );
                        SET @cdId = CONVERT(INT, SCOPE_IDENTITY());

                        IF @isLab = 1
                        BEGIN
                            IF @clsSvcId = 3
                            BEGIN
                                INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdAt, createdBy)
                                VALUES
                                (@cdId, N'WBC (Bạch cầu)',  CAST(CAST(6.2 + (DAY(@day) % 4) * 0.7 AS DECIMAL(4,1)) AS NVARCHAR(20)), N'10^9/L', N'4.0 - 10.0', N'Bình thường', DATEADD(MINUTE, 35, @tExam), @labId),
                                (@cdId, N'RBC (Hồng cầu)',  N'4.65', N'10^12/L', N'4.2 - 5.4', N'Bình thường', DATEADD(MINUTE, 35, @tExam), @labId),
                                (@cdId, N'HGB (Huyết sắc tố)', N'136', N'g/L', N'120 - 160', N'Bình thường', DATEADD(MINUTE, 35, @tExam), @labId),
                                (@cdId, N'PLT (Tiểu cầu)',  N'248', N'10^9/L', N'150 - 400', N'Bình thường', DATEADD(MINUTE, 35, @tExam), @labId);
                            END
                            ELSE IF @clsSvcId = 4
                            BEGIN
                                INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdAt, createdBy)
                                VALUES (@cdId, N'Glucose máu', CAST(CAST(4.9 + (DAY(@day) % 3) * 0.4 AS DECIMAL(4,1)) AS NVARCHAR(20)), N'mmol/L', N'3.9 - 6.4', N'Bình thường', DATEADD(MINUTE, 35, @tExam), @labId);
                            END
                            ELSE
                            BEGIN
                                INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdAt, createdBy)
                                VALUES (@cdId, N'CRP định lượng', N'3.2', N'mg/L', N'< 5.0', N'Bình thường', DATEADD(MINUTE, 35, @tExam), @labId);
                            END;
                        END;
                    END;

                    -- Đơn thuốc & Xuất kho (ca slot 1, 3, 4)
                    SET @dtId = NULL;
                    SET @drugTotal = 0;
                    IF @slot IN (1, 3, 4)
                    BEGIN
                        SET @drug1Id = 3;  SET @drug1Qty = 10; -- Paracetamol 500mg
                        SET @drug2Id = CASE WHEN @slot = 1 THEN 8 WHEN @slot = 3 THEN 6 ELSE 12 END; -- Exomuc / Vigentin / Oresol
                        SET @drug2Qty = CASE WHEN @slot = 3 THEN 10 ELSE 6 END;

                        SELECT @drug1Name = tenItem, @drug1Price = giaBanMacDinh FROM dbo.Item WHERE id = @drug1Id;
                        SELECT @drug2Name = tenItem, @drug2Price = giaBanMacDinh FROM dbo.Item WHERE id = @drug2Id;
                        SET @drugTotal = (@drug1Qty * @drug1Price) + (@drug2Qty * @drug2Price);

                        INSERT INTO dbo.DonThuoc (maLuotKham, maBacSi, maCoSo, maKhoXuat, ngayKe, trangThai, ghiChu, loiDanDonThuoc, ngayCapThuoc, maNguoiCapThuoc, createdAt, createdBy)
                        VALUES (@visitId, @docId, @facility, @warehouse, @tEnd, 'DA_XUAT_HET', @scCode,
                                N'Uống sau ăn 30 phút, tái khám sau 5 ngày nếu không đỡ.', DATEADD(MINUTE, 10, @tPay), @pharId, @tEnd, @docId);
                        SET @dtId = CONVERT(INT, SCOPE_IDENTITY());

                        INSERT INTO dbo.ChiTietDonThuoc (maDonThuoc, maItem, soLuongKe, soLuongDaXuat, lieuDung, tanSuat, soNgay, huongDan, donGiaKe, duongDung, sang, trua, chieu, toi, createdAt, createdBy)
                        VALUES
                        (@dtId, @drug1Id, @drug1Qty, @drug1Qty, N'1 viên/lần', N'2 lần/ngày', 5, N'Uống khi sốt >= 38.5 độ hoặc đau', @drug1Price, N'Uống', 1, 0, 1, 0, @tEnd, @docId),
                        (@dtId, @drug2Id, @drug2Qty, @drug2Qty, N'1 đơn vị/lần', N'2 lần/ngày', 5, N'Uống sau bữa ăn', @drug2Price, N'Uống', 1, 0, 1, 0, @tEnd, @docId);

                        -- Phiếu xuất kho + Chi tiết xuất + InventoryTransaction
                        INSERT INTO dbo.PhieuXuatKho (soPhieuXuat, maKhoXuat, loaiXuat, maDonThuoc, ngayXuat, tongTien, trangThaiNoiBo, ghiChu, createdAt, createdBy)
                        VALUES (CONCAT('PX-', @scCode), @warehouse, 'XUAT_DON_THUOC', @dtId, DATEADD(MINUTE, 10, @tPay), @drugTotal, 'DA_XUAT', N'Xuất cấp phát theo đơn ' + @scCode, DATEADD(MINUTE, 10, @tPay), @pharId);
                        SET @pxId = CONVERT(INT, SCOPE_IDENTITY());

                        SELECT TOP 1 @tk1Id = id, @curTon = soLuongTon FROM dbo.TonKho WHERE maKho = @warehouse AND maItem = @drug1Id AND isDeleted = 0 ORDER BY soLuongTon DESC;
                        IF @tk1Id IS NOT NULL AND @curTon >= @drug1Qty
                        BEGIN
                            INSERT INTO dbo.ChiTietXuatKho (maPhieuXuat, maItem, maTonKho, soLuong, donGia, createdAt, createdBy)
                            VALUES (@pxId, @drug1Id, @tk1Id, @drug1Qty, @drug1Price, DATEADD(MINUTE, 10, @tPay), @pharId);
                            UPDATE dbo.TonKho SET soLuongTon = soLuongTon - @drug1Qty WHERE id = @tk1Id;
                            INSERT INTO dbo.InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, tonTruocKhiThayDoi, tonSauKhiThayDoi, thoiGian, maChungTu, createdAt, createdBy)
                            VALUES (@warehouse, @drug1Id, @tk1Id, 'XUAT_DON_THUOC', -@drug1Qty, @curTon, @curTon - @drug1Qty, DATEADD(MINUTE, 10, @tPay), CONCAT('PX-', @scCode), DATEADD(MINUTE, 10, @tPay), @pharId);
                        END;

                        SELECT TOP 1 @tk2Id = id, @curTon = soLuongTon FROM dbo.TonKho WHERE maKho = @warehouse AND maItem = @drug2Id AND isDeleted = 0 ORDER BY soLuongTon DESC;
                        IF @tk2Id IS NOT NULL AND @curTon >= @drug2Qty
                        BEGIN
                            INSERT INTO dbo.ChiTietXuatKho (maPhieuXuat, maItem, maTonKho, soLuong, donGia, createdAt, createdBy)
                            VALUES (@pxId, @drug2Id, @tk2Id, @drug2Qty, @drug2Price, DATEADD(MINUTE, 10, @tPay), @pharId);
                            UPDATE dbo.TonKho SET soLuongTon = soLuongTon - @drug2Qty WHERE id = @tk2Id;
                            INSERT INTO dbo.InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, tonTruocKhiThayDoi, tonSauKhiThayDoi, thoiGian, maChungTu, createdAt, createdBy)
                            VALUES (@warehouse, @drug2Id, @tk2Id, 'XUAT_DON_THUOC', -@drug2Qty, @curTon, @curTon - @drug2Qty, DATEADD(MINUTE, 10, @tPay), CONCAT('PX-', @scCode), DATEADD(MINUTE, 10, @tPay), @pharId);
                        END;
                    END;

                    -- Hóa đơn & Chi tiết hóa đơn & Phiếu thu & Công nợ
                    SET @examBhyt = ROUND(@examPrice * @bhytRatio, 0);
                    SET @examBn   = @examPrice - @examBhyt;
                    SET @clsBhyt  = ROUND(@clsPrice * @bhytRatio, 0);
                    SET @clsBn    = @clsPrice - @clsBhyt;

                    SET @totalBill = @examPrice + @clsPrice + @drugTotal;
                    SET @totalBhyt = @examBhyt + @clsBhyt;
                    SET @totalBn   = @examBn + @clsBn + @drugTotal;

                    -- Nếu BHYT 100% và không có thuốc thì phần bệnh nhân = 0 -> coi như đã thanh toán đủ
                    IF @isDebt = 1 AND @totalBn > @examBn AND @examBn > 0
                        SET @paidAmt = @examBn;
                    ELSE
                    BEGIN
                        SET @isDebt = 0;
                        SET @paidAmt = @totalBn;
                    END;

                    INSERT INTO dbo.HoaDon (
                        soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap,
                        tongTien, soTienBaoHiemChiTra, soTienBenhNhanChiTra, daThanhToan,
                        soTienTamUng, soTienGiamGia, chietKhauPhanTram, soTienHoanTra,
                        trangThai, ghiChu, createdAt, createdBy
                    )
                    VALUES (
                        CONCAT('HD-', @scCode), @visitId, @patId, @facility, @tPay,
                        @totalBill, @totalBhyt, @totalBn, @paidAmt,
                        0, 0, 0, 0,
                        CASE WHEN @isDebt = 1 THEN 'THANH_TOAN_MOT_PHAN' ELSE 'DA_THANH_TOAN' END,
                        N'Hóa đơn khám chữa bệnh ' + @scCode, @tPay, @cashId
                    );
                    SET @hdId = CONVERT(INT, SCOPE_IDENTITY());

                    INSERT INTO dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdAt, createdBy)
                    VALUES (@hdId, 'DICH_VU_KHAM', @examSvcId, @examSvcName, 1, @examPrice, @doiTuong,
                            CASE WHEN @hasBhyt = 1 THEN @examPrice ELSE 0 END,
                            CASE WHEN @hasBhyt = 1 THEN @mucHuong ELSE 0 END,
                            @examBhyt, 0, @examBn, @tCheckIn, @recId);

                    IF @cdId IS NOT NULL
                    BEGIN
                        INSERT INTO dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdAt, createdBy)
                        VALUES (@hdId, 'DICH_VU_CLS', @cdId, @clsSvcName, 1, @clsPrice, @doiTuong,
                                CASE WHEN @hasBhyt = 1 THEN @clsPrice ELSE 0 END,
                                CASE WHEN @hasBhyt = 1 THEN @mucHuong ELSE 0 END,
                                @clsBhyt, 0, @clsBn, DATEADD(MINUTE, 5, @tExam), @docId);
                    END;

                    IF @dtId IS NOT NULL
                    BEGIN
                        INSERT INTO dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdAt, createdBy)
                        VALUES (@hdId, 'DON_THUOC', @dtId, N'Đơn thuốc ngoại trú (' + @drug1Name + N', ' + @drug2Name + N')', 1, @drugTotal, 'THU_PHI',
                                0, 0, 0, 0, @drugTotal, @tEnd, @docId);
                    END;

                    SET @payMethod = CASE WHEN (@slot + DAY(@day)) % 3 = 0 THEN 'CHUYEN_KHOAN' WHEN (@slot + DAY(@day)) % 3 = 1 THEN 'TIEN_MAT' ELSE 'THE' END;
                    IF @paidAmt > 0
                    BEGIN
                        INSERT INTO dbo.PhieuThu (maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu, createdAt, createdBy)
                        VALUES (@hdId, @paidAmt, @tPay, @payMethod, @cashId, N'Thu viện phí ' + @scCode, @tPay, @cashId);
                    END;

                    IF @isDebt = 1
                    BEGIN
                        INSERT INTO dbo.CongNoBenhNhan (maHoaDon, maBenhNhan, soTienNo, soTienDaTra, hanThanhToan, trangThai, createdAt, createdBy)
                        VALUES (@hdId, @patId, @totalBn - @paidAmt, 0, DATEADD(DAY, 10, @day), 'CON_NO', @tPay, @cashId);
                    END;
                END;
            END;
            SET @slot += 1;
        END;
        SET @day = DATEADD(DAY, 1, @day);
    END;

    -- ==========================================================================
    -- 4. BỔ SUNG 3 PHIẾU HOÀN TRẢ THỰC TẾ (THÁNG 10, 11, 12/2026)
    -- ==========================================================================
    DECLARE @RefundTargets TABLE (soHD VARCHAR(30), refundAmt DECIMAL(18,2), refundDate DATETIME2, reason NVARCHAR(255));
    INSERT INTO @RefundTargets VALUES
    ('HD-SC26-20261015-1', 85000, '2026-10-15 11:30:00', N'Hoàn phí xét nghiệm do bệnh nhân xin hoãn'),
    ('HD-SC26-20261112-3', 120000, '2026-11-12 14:20:00', N'Hoàn phí chụp X-quang do đã có phim tuyến trước'),
    ('HD-SC26-20261204-1', 85000, '2026-12-04 10:45:00', N'Hoàn tiền chênh lệch dịch vụ theo đề nghị bệnh nhân');

    INSERT INTO dbo.PhieuHoanTra (maHoaDon, soTien, ngayHoan, phuongThuc, nguoiHoan, lyDo, createdAt, createdBy)
    SELECT h.id, r.refundAmt, r.refundDate, 'TIEN_MAT', @cashId, r.reason, r.refundDate, @cashId
    FROM @RefundTargets r
    JOIN dbo.HoaDon h ON h.soHoaDon = r.soHD AND h.isDeleted = 0
    WHERE h.daThanhToan >= r.refundAmt
      AND NOT EXISTS (SELECT 1 FROM dbo.PhieuHoanTra p WHERE p.maHoaDon = h.id AND p.isDeleted = 0);

    UPDATE h
    SET h.soTienHoanTra = r.refundAmt, h.updatedAt = r.refundDate, h.updatedBy = @cashId
    FROM dbo.HoaDon h
    JOIN @RefundTargets r ON r.soHD = h.soHoaDon
    WHERE h.daThanhToan >= r.refundAmt AND ISNULL(h.soTienHoanTra, 0) = 0;

    -- ==========================================================================
    -- 5. KỊCH BẢN NGÀY HÔM NAY (09/12/2026) — ĐẦY ĐỦ MỌI TRẠNG THÁI VẬN HÀNH
    --    13 ca hôm nay:
    --    - 3 ca HOAN_THANH (đã khám, CLS đã duyệt, đơn đã phát, đã thu đủ)
    --    - 2 ca CHO_CLS (chờ lấy mẫu / đã lấy mẫu, còn công nợ CLS)
    --    - 2 ca DA_KHAM (đơn thuốc DA_DUYET đã thanh toán, chờ Dược sĩ cấp phát)
    --    - 2 ca DANG_KHAM (đang khám trong phòng, đã có sinh hiệu)
    --    - 3 ca CHO_KHAM (đang chờ tại hàng đợi PK Nhi 1, PK Nội, PK TMH)
    --    - 1 ca DA_HUY (bệnh nhân hủy khám buổi sáng)
    -- ==========================================================================
    DECLARE @TodayCases TABLE (
        idx INT PRIMARY KEY,
        patSeq INT,
        roomId INT,
        examSvcId INT,
        docId INT,
        status VARCHAR(25),
        reason NVARCHAR(255),
        checkInMin INT
    );

    INSERT INTO @TodayCases VALUES
    (1,  1,  1,  1,  @doc1Id, 'HOAN_THANH', N'Sốt nhẹ, ho đờm 2 ngày - đã hoàn tất',        450), -- 07:30
    (2,  2,  9,  2,  @doc2Id, 'HOAN_THANH', N'Tái khám tăng huyết áp định kỳ - đã hoàn tất', 460), -- 07:40
    (3,  3,  5,  10, @doc1Id, 'HOAN_THANH', N'Khám phụ khoa định kỳ - đã hoàn tất',          470), -- 07:50
    (4,  5,  9,  2,  @doc2Id, 'CHO_CLS',    N'Kiểm tra đường huyết & mỡ máu - chờ XN',       485), -- 08:05
    (5,  7,  14, 11, @doc1Id, 'CHO_CLS',    N'Đau họng kéo dài - đã chỉ định nội soi TMH',   495), -- 08:15
    (6,  6,  9,  2,  @doc2Id, 'DA_KHAM',    N'Đau đầu, tăng huyết áp nhẹ - chờ cấp thuốc',   505), -- 08:25
    (7,  4,  1,  1,  @doc1Id, 'DA_KHAM',    N'Viêm mũi họng cấp - chờ cấp thuốc ngoại trú',  515), -- 08:35
    (8,  9,  5,  10, @doc1Id, 'DANG_KHAM',  N'Khám thai định kỳ tuần 28 - đang khám',        530), -- 08:50
    (9,  10, 9,  2,  @doc2Id, 'DANG_KHAM',  N'Đau thượng vị, ợ chua - đang khám',            540), -- 09:00
    (10, 11, 1,  1,  NULL,    'CHO_KHAM',   N'Ho khan, chảy mũi - đang chờ khám PK Nhi 1',   550), -- 09:10
    (11, 12, 9,  2,  NULL,    'CHO_KHAM',   N'Khám sức khỏe tổng quát - đang chờ khám Nội',  555), -- 09:15
    (12, 13, 14, 11, NULL,    'CHO_KHAM',   N'Ù tai, đau rát họng - đang chờ khám TMH',      560), -- 09:20
    (13, 14, 1,  1,  NULL,    'DA_HUY',     N'Gia đình xin hủy lịch khám buổi sáng',         480); -- 08:00

    DECLARE @tIdx INT, @tPatSeq INT, @tRoom INT, @tExamSvc INT, @tDoc INT, @tStatus VARCHAR(25), @tReason NVARCHAR(255), @tMin INT;
    DECLARE today_cur CURSOR LOCAL FAST_FORWARD FOR
        SELECT idx, patSeq, roomId, examSvcId, docId, status, reason, checkInMin FROM @TodayCases ORDER BY idx;
    OPEN today_cur;
    FETCH NEXT FROM today_cur INTO @tIdx, @tPatSeq, @tRoom, @tExamSvc, @tDoc, @tStatus, @tReason, @tMin;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        SET @scCode = CONCAT('SC26-20261209-', RIGHT('0' + CAST(@tIdx AS VARCHAR(5)), 2));
        IF NOT EXISTS (SELECT 1 FROM dbo.LuotKham WHERE lyDoKham LIKE @scCode + ' %')
        BEGIN
            SELECT @patId = patientId, @hasBhyt = hasBHYT, @mucHuong = mucHuong FROM @Patients WHERE seq = @tPatSeq;
            SELECT @examSvcName = tenDichVu, @examPrice = donGia FROM dbo.DanhMucDichVu WHERE id = @tExamSvc;

            SET @tCheckIn = DATEADD(MINUTE, @tMin, CAST(@today AS DATETIME2));
            SET @tExam    = DATEADD(MINUTE, 10, @tCheckIn);
            SET @tEnd     = DATEADD(MINUTE, 35, @tExam);
            SET @tPay     = DATEADD(MINUTE, 5, @tEnd);
            SET @doiTuong = CASE WHEN @hasBhyt = 1 THEN 'BHYT' ELSE 'THU_PHI' END;
            SET @bhytRatio = CASE WHEN @hasBhyt = 1 THEN CAST(@mucHuong AS DECIMAL(5,2)) / 100.0 ELSE 0 END;

            SELECT @queueNo = ISNULL(MAX(soThuTu), 0) + 1 FROM dbo.LuotKham WHERE maPhongKham = @tRoom AND ngayKham = @today;

            INSERT INTO dbo.LuotKham (
                maBenhNhan, maBacSi, maCoSo, maKhoa, maPhongKham, hinhThucDieuTri, trangThai,
                soThuTu, soThuTuDisplay, ngayKham, thoiGianTiepNhan, thoiGianBatDauKham, thoiGianKetThucKham,
                lyDoKham, doiTuongKham, maDichVuKham, createdAt, createdBy
            )
            VALUES (
                @patId, @tDoc, @facility, @deptExam, @tRoom, 'NGOAI_TRU', @tStatus,
                @queueNo, RIGHT('0' + CAST(@queueNo AS VARCHAR(10)), 2), @today,
                @tCheckIn,
                CASE WHEN @tStatus IN ('HOAN_THANH','CHO_CLS','DA_KHAM','DANG_KHAM') THEN @tExam ELSE NULL END,
                CASE WHEN @tStatus IN ('HOAN_THANH','DA_KHAM') THEN @tEnd ELSE NULL END,
                CONCAT(@scCode, N' - ', @tReason), @doiTuong, @tExamSvc, @tCheckIn, @recId
            );
            SET @visitId = CONVERT(INT, SCOPE_IDENTITY());

            INSERT INTO dbo.DangKyKhamGia (maLuotKham, maDichVu, tenDichVu, soLuong, donGia, createdAt, createdBy)
            VALUES (@visitId, @tExamSvc, @examSvcName, 1, @examPrice, @tCheckIn, @recId);

            -- Sinh hiệu cho các ca không hủy
            IF @tStatus <> 'DA_HUY'
            BEGIN
                INSERT INTO dbo.SinhHieu (maLuotKham, mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao, bmi, spo2, createdAt, createdBy)
                VALUES (@visitId, 78 + @tIdx, 36.7, 118, 76, 18, 56.0, 162.0, 21.3, 98.5, DATEADD(MINUTE, 4, @tCheckIn), @recId);
            END;

            -- Chẩn đoán cho HOAN_THANH và DA_KHAM
            IF @tStatus IN ('HOAN_THANH', 'DA_KHAM')
            BEGIN
                INSERT INTO dbo.ChanDoan (maLuotKham, maICD, chanDoanText, laChinh, loaiChanDoan, createdAt, createdBy)
                VALUES (@visitId, CASE WHEN @tRoom = 1 THEN 3 ELSE 1 END, @tReason, 1, 'CHINH', @tEnd, @tDoc);
            END;

            -- CLS cho HOAN_THANH (đã duyệt) và CHO_CLS (chờ thực hiện / đã lấy mẫu)
            SET @cdId = NULL; SET @clsPrice = 0;
            IF @tStatus IN ('HOAN_THANH', 'CHO_CLS')
            BEGIN
                SET @clsSvcId = CASE WHEN @tIdx = 5 THEN 2028 ELSE 3 END; -- Nội soi TMH hoặc XN_CTM
                SET @clsRoomId = CASE WHEN @tIdx = 5 THEN 6 ELSE 8 END;
                SELECT @clsSvcName = tenDichVu, @clsPrice = donGia FROM dbo.DanhMucDichVu WHERE id = @clsSvcId;

                INSERT INTO dbo.ChiDinhDichVu (
                    maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien,
                    soLuong, donGia, trangThai, ketQua, ketLuan,
                    thoiGianChiDinh, thoiGianThucHien, thoiGianTraKetQua,
                    maPhieuChiDinh, soBarcode, createdAt, createdBy
                )
                VALUES (
                    @visitId, @clsSvcId, @tDoc, @clsRoomId, CASE WHEN @tStatus = 'HOAN_THANH' THEN @labId ELSE NULL END,
                    1, @clsPrice,
                    CASE WHEN @tStatus = 'HOAN_THANH' THEN 'DA_DUYET_KET_QUA' WHEN @tIdx = 4 THEN 'DA_LAY_MAU' ELSE 'CHO_THUC_HIEN' END,
                    CASE WHEN @tStatus = 'HOAN_THANH' THEN N'Các chỉ số trong giới hạn bình thường' ELSE NULL END,
                    CASE WHEN @tStatus = 'HOAN_THANH' THEN N'Đã duyệt kết quả' ELSE NULL END,
                    DATEADD(MINUTE, 5, @tExam),
                    CASE WHEN @tStatus = 'HOAN_THANH' THEN DATEADD(MINUTE, 15, @tExam) ELSE NULL END,
                    CASE WHEN @tStatus = 'HOAN_THANH' THEN DATEADD(MINUTE, 30, @tExam) ELSE NULL END,
                    @scCode, CONCAT('BC261209', @tIdx), DATEADD(MINUTE, 5, @tExam), @tDoc
                );
                SET @cdId = CONVERT(INT, SCOPE_IDENTITY());

                IF @tStatus = 'HOAN_THANH'
                BEGIN
                    INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdAt, createdBy)
                    VALUES (@cdId, N'WBC (Bạch cầu)', N'7.1', N'10^9/L', N'4.0 - 10.0', N'Bình thường', DATEADD(MINUTE, 30, @tExam), @labId);
                END;
            END;

            -- Đơn thuốc cho HOAN_THANH (DA_XUAT_HET) và DA_KHAM (DA_DUYET, chờ phát thuốc)
            SET @dtId = NULL; SET @drugTotal = 0;
            IF @tStatus IN ('HOAN_THANH', 'DA_KHAM')
            BEGIN
                SET @drug1Id = 3; SET @drug1Qty = 10;
                SET @drug2Id = 8; SET @drug2Qty = 6;
                SELECT @drug1Name = tenItem, @drug1Price = giaBanMacDinh FROM dbo.Item WHERE id = @drug1Id;
                SELECT @drug2Name = tenItem, @drug2Price = giaBanMacDinh FROM dbo.Item WHERE id = @drug2Id;
                SET @drugTotal = (@drug1Qty * @drug1Price) + (@drug2Qty * @drug2Price);

                INSERT INTO dbo.DonThuoc (maLuotKham, maBacSi, maCoSo, maKhoXuat, ngayKe, trangThai, ghiChu, loiDanDonThuoc, ngayCapThuoc, maNguoiCapThuoc, createdAt, createdBy)
                VALUES (
                    @visitId, @tDoc, @facility, @warehouse, @tEnd,
                    CASE WHEN @tStatus = 'HOAN_THANH' THEN 'DA_XUAT_HET' ELSE 'DA_DUYET' END,
                    @scCode, N'Uống sau ăn, theo dõi tại nhà.',
                    CASE WHEN @tStatus = 'HOAN_THANH' THEN DATEADD(MINUTE, 8, @tPay) ELSE NULL END,
                    CASE WHEN @tStatus = 'HOAN_THANH' THEN @pharId ELSE NULL END,
                    @tEnd, @tDoc
                );
                SET @dtId = CONVERT(INT, SCOPE_IDENTITY());

                INSERT INTO dbo.ChiTietDonThuoc (maDonThuoc, maItem, soLuongKe, soLuongDaXuat, lieuDung, tanSuat, soNgay, huongDan, donGiaKe, duongDung, sang, trua, chieu, toi, createdAt, createdBy)
                VALUES
                (@dtId, @drug1Id, @drug1Qty, CASE WHEN @tStatus = 'HOAN_THANH' THEN @drug1Qty ELSE 0 END, N'1 viên/lần', N'2 lần/ngày', 5, N'Uống khi sốt hoặc đau', @drug1Price, N'Uống', 1, 0, 1, 0, @tEnd, @tDoc),
                (@dtId, @drug2Id, @drug2Qty, CASE WHEN @tStatus = 'HOAN_THANH' THEN @drug2Qty ELSE 0 END, N'1 gói/lần', N'2 lần/ngày', 3, N'Pha nước ấm uống sau ăn', @drug2Price, N'Uống', 1, 0, 1, 0, @tEnd, @tDoc);

                IF @tStatus = 'HOAN_THANH'
                BEGIN
                    INSERT INTO dbo.PhieuXuatKho (soPhieuXuat, maKhoXuat, loaiXuat, maDonThuoc, ngayXuat, tongTien, trangThaiNoiBo, ghiChu, createdAt, createdBy)
                    VALUES (CONCAT('PX-', @scCode), @warehouse, 'XUAT_DON_THUOC', @dtId, DATEADD(MINUTE, 8, @tPay), @drugTotal, 'DA_XUAT', N'Xuất cấp phát ngày 09/12/2026', DATEADD(MINUTE, 8, @tPay), @pharId);
                    SET @pxId = CONVERT(INT, SCOPE_IDENTITY());

                    SELECT TOP 1 @tk1Id = id, @curTon = soLuongTon FROM dbo.TonKho WHERE maKho = @warehouse AND maItem = @drug1Id AND isDeleted = 0 ORDER BY soLuongTon DESC;
                    IF @tk1Id IS NOT NULL AND @curTon >= @drug1Qty
                    BEGIN
                        INSERT INTO dbo.ChiTietXuatKho (maPhieuXuat, maItem, maTonKho, soLuong, donGia, createdAt, createdBy)
                        VALUES (@pxId, @drug1Id, @tk1Id, @drug1Qty, @drug1Price, DATEADD(MINUTE, 8, @tPay), @pharId);
                        UPDATE dbo.TonKho SET soLuongTon = soLuongTon - @drug1Qty WHERE id = @tk1Id;
                        INSERT INTO dbo.InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, tonTruocKhiThayDoi, tonSauKhiThayDoi, thoiGian, maChungTu, createdAt, createdBy)
                        VALUES (@warehouse, @drug1Id, @tk1Id, 'XUAT_DON_THUOC', -@drug1Qty, @curTon, @curTon - @drug1Qty, DATEADD(MINUTE, 8, @tPay), CONCAT('PX-', @scCode), DATEADD(MINUTE, 8, @tPay), @pharId);
                    END;

                    SELECT TOP 1 @tk2Id = id, @curTon = soLuongTon FROM dbo.TonKho WHERE maKho = @warehouse AND maItem = @drug2Id AND isDeleted = 0 ORDER BY soLuongTon DESC;
                    IF @tk2Id IS NOT NULL AND @curTon >= @drug2Qty
                    BEGIN
                        INSERT INTO dbo.ChiTietXuatKho (maPhieuXuat, maItem, maTonKho, soLuong, donGia, createdAt, createdBy)
                        VALUES (@pxId, @drug2Id, @tk2Id, @drug2Qty, @drug2Price, DATEADD(MINUTE, 8, @tPay), @pharId);
                        UPDATE dbo.TonKho SET soLuongTon = soLuongTon - @drug2Qty WHERE id = @tk2Id;
                        INSERT INTO dbo.InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, tonTruocKhiThayDoi, tonSauKhiThayDoi, thoiGian, maChungTu, createdAt, createdBy)
                        VALUES (@warehouse, @drug2Id, @tk2Id, 'XUAT_DON_THUOC', -@drug2Qty, @curTon, @curTon - @drug2Qty, DATEADD(MINUTE, 8, @tPay), CONCAT('PX-', @scCode), DATEADD(MINUTE, 8, @tPay), @pharId);
                    END;
                END;
            END;

            -- Hóa đơn cho HOAN_THANH, CHO_CLS (nợ CLS), DA_KHAM (đã thu đủ chờ phát thuốc)
            IF @tStatus IN ('HOAN_THANH', 'CHO_CLS', 'DA_KHAM')
            BEGIN
                SET @examBhyt = ROUND(@examPrice * @bhytRatio, 0);
                SET @examBn   = @examPrice - @examBhyt;
                SET @clsBhyt  = ROUND(@clsPrice * @bhytRatio, 0);
                SET @clsBn    = @clsPrice - @clsBhyt;
                SET @totalBill = @examPrice + @clsPrice + @drugTotal;
                SET @totalBhyt = @examBhyt + @clsBhyt;
                SET @totalBn   = @examBn + @clsBn + @drugTotal;

                SET @isDebt = CASE WHEN @tStatus = 'CHO_CLS' AND @clsBn > 0 THEN 1 ELSE 0 END;
                SET @paidAmt = CASE WHEN @isDebt = 1 THEN @examBn ELSE @totalBn END;

                INSERT INTO dbo.HoaDon (
                    soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap,
                    tongTien, soTienBaoHiemChiTra, soTienBenhNhanChiTra, daThanhToan,
                    soTienTamUng, soTienGiamGia, chietKhauPhanTram, soTienHoanTra,
                    trangThai, ghiChu, createdAt, createdBy
                )
                VALUES (
                    CONCAT('HD-', @scCode), @visitId, @patId, @facility, @tCheckIn,
                    @totalBill, @totalBhyt, @totalBn, @paidAmt,
                    0, 0, 0, 0,
                    CASE WHEN @isDebt = 1 THEN 'THANH_TOAN_MOT_PHAN' ELSE 'DA_THANH_TOAN' END,
                    N'Hóa đơn ngày 09/12/2026 - ' + @tStatus, @tCheckIn, @cashId
                );
                SET @hdId = CONVERT(INT, SCOPE_IDENTITY());

                INSERT INTO dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdAt, createdBy)
                VALUES (@hdId, 'DICH_VU_KHAM', @tExamSvc, @examSvcName, 1, @examPrice, @doiTuong,
                        CASE WHEN @hasBhyt = 1 THEN @examPrice ELSE 0 END,
                        CASE WHEN @hasBhyt = 1 THEN @mucHuong ELSE 0 END,
                        @examBhyt, 0, @examBn, @tCheckIn, @recId);

                IF @cdId IS NOT NULL
                    INSERT INTO dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdAt, createdBy)
                    VALUES (@hdId, 'DICH_VU_CLS', @cdId, @clsSvcName, 1, @clsPrice, @doiTuong,
                            CASE WHEN @hasBhyt = 1 THEN @clsPrice ELSE 0 END,
                            CASE WHEN @hasBhyt = 1 THEN @mucHuong ELSE 0 END,
                            @clsBhyt, 0, @clsBn, DATEADD(MINUTE, 5, @tExam), @tDoc);

                IF @dtId IS NOT NULL
                    INSERT INTO dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdAt, createdBy)
                    VALUES (@hdId, 'DON_THUOC', @dtId, N'Đơn thuốc ngoại trú', 1, @drugTotal, 'THU_PHI', 0, 0, 0, 0, @drugTotal, @tEnd, @tDoc);

                IF @paidAmt > 0
                    INSERT INTO dbo.PhieuThu (maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu, createdAt, createdBy)
                    VALUES (@hdId, @paidAmt, @tPay, CASE WHEN @tIdx % 2 = 0 THEN 'CHUYEN_KHOAN' ELSE 'TIEN_MAT' END, @cashId, N'Thu viện phí hôm nay ' + @scCode, @tPay, @cashId);

                IF @isDebt = 1
                    INSERT INTO dbo.CongNoBenhNhan (maHoaDon, maBenhNhan, soTienNo, soTienDaTra, hanThanhToan, trangThai, createdAt, createdBy)
                    VALUES (@hdId, @patId, @totalBn - @paidAmt, 0, DATEADD(DAY, 7, @today), 'CON_NO', @tPay, @cashId);
            END;
        END;

        FETCH NEXT FROM today_cur INTO @tIdx, @tPatSeq, @tRoom, @tExamSvc, @tDoc, @tStatus, @tReason, @tMin;
    END;
    CLOSE today_cur;
    DEALLOCATE today_cur;

    -- ==========================================================================
    -- 6. LỊCH HẸN HÔM NAY (CHIỀU 09/12) & SẮP TỚI (10/12 -> 15/12/2026)
    -- ==========================================================================
    DECLARE @FutureAppts TABLE (patSeq INT, docId INT, startAt DATETIME2, status VARCHAR(25), reason NVARCHAR(255));
    INSERT INTO @FutureAppts VALUES
    (15, @doc2Id, '2026-12-09 14:00:00', 'DA_XAC_NHAN',  N'Tái khám hen phế quản định kỳ'),
    (16, @doc1Id, '2026-12-09 14:30:00', 'DA_XAC_NHAN',  N'Khám Nhi kiểm tra sau điều trị'),
    (17, @doc2Id, '2026-12-09 15:00:00', 'CHO_XAC_NHAN', N'Khám sức khỏe tổng quát cuối năm'),
    (18, @doc1Id, '2026-12-10 08:30:00', 'DA_XAC_NHAN',  N'Khám chuyên khoa Tai Mũi Họng'),
    (19, @doc1Id, '2026-12-10 09:30:00', 'CHO_XAC_NHAN', N'Tư vấn dinh dưỡng & tiêm chủng Nhi'),
    (20, @doc2Id, '2026-12-11 08:00:00', 'DA_XAC_NHAN',  N'Tái khám tăng huyết áp & khớp gối'),
    (22, @doc1Id, '2026-12-12 09:00:00', 'CHO_XAC_NHAN', N'Khám dị ứng & da liễu'),
    (25, @doc2Id, '2026-12-14 08:30:00', 'DA_XAC_NHAN',  N'Tái khám viêm xoang mạn tính'),
    (28, @doc1Id, '2026-12-15 10:00:00', 'CHO_XAC_NHAN', N'Khám phụ khoa định kỳ cuối năm');

    INSERT INTO dbo.LichHen (maBenhNhan, maBacSi, maCoSo, maKhoa, thoiGianBatDau, thoiGianKetThuc, trangThai, lyDo, nguonDat, createdAt, createdBy)
    SELECT p.patientId, f.docId, @facility, @deptExam, f.startAt, DATEADD(MINUTE, 30, f.startAt), f.status, f.reason, 'LE_TAN', '2026-12-08 16:00:00', @recId
    FROM @FutureAppts f
    JOIN @Patients p ON p.seq = f.patSeq
    WHERE NOT EXISTS (
        SELECT 1 FROM dbo.LichHen lh
        WHERE lh.maBenhNhan = p.patientId AND lh.thoiGianBatDau = f.startAt AND lh.isDeleted = 0
    );

    -- ==========================================================================
    -- 7. NỐI TIẾP LỊCH LÀM VIỆC & CHẤM CÔNG (24/11/2026 -> 09/12/2026)
    -- ==========================================================================
    DECLARE @hrDay DATE = '2026-11-24';
    DECLARE @shiftId INT = 2; -- Ca hành chính (07:30 - 17:00)
    DECLARE @nvId INT, @nvKhoa INT, @nvPhong INT, @llvId INT, @lateMin INT, @shiftStart DATETIME2;

    DECLARE @ActiveStaff TABLE (nvId INT PRIMARY KEY, maKhoa INT, maPhong INT);
    INSERT INTO @ActiveStaff VALUES
    (1, 1, NULL), (2, 1, 1), (3, 1, NULL), (4, 1, NULL),
    (5, 1, 9),    (6, 1, NULL), (7, 5, NULL), (8, 1, NULL), (9, 4, 8);

    WHILE @hrDay <= @today
    BEGIN
        -- Thứ 2 -> Thứ 7 (bỏ Chủ nhật = 1)
        IF DATEPART(WEEKDAY, @hrDay) <> 1
        BEGIN
            DECLARE st_cur CURSOR LOCAL FAST_FORWARD FOR SELECT nvId, maKhoa, maPhong FROM @ActiveStaff;
            OPEN st_cur;
            FETCH NEXT FROM st_cur INTO @nvId, @nvKhoa, @nvPhong;
            WHILE @@FETCH_STATUS = 0
            BEGIN
                IF NOT EXISTS (SELECT 1 FROM dbo.LichLamViec WHERE maNhanVien = @nvId AND ngayLamViec = @hrDay AND isDeleted = 0)
                BEGIN
                    SET @shiftStart = DATEADD(MINUTE, 450, CAST(@hrDay AS DATETIME2)); -- 07:30
                    SET @lateMin = CASE WHEN (DAY(@hrDay) + @nvId) % 7 = 0 THEN 12 ELSE 0 END;

                    INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, maKhoa, maPhongKham, ngayLamViec, trangThai, nguonLich, ghiChu, createdAt, createdBy)
                    VALUES (@nvId, @shiftId, @facility, @nvKhoa, @nvPhong, @hrDay, 'DA_DIEM_DANH', 'QUAN_LY', N'Lịch làm việc định kỳ', DATEADD(DAY, -1, @shiftStart), @adminId);
                    SET @llvId = CONVERT(INT, SCOPE_IDENTITY());

                    INSERT INTO dbo.ChamCong (maLichLamViec, thoiGianCheckIn, thoiGianCheckOut, trangThai, soGioLam, soGioDiMuon, soGioVeSom, createdAt, createdBy)
                    VALUES (
                        @llvId,
                        DATEADD(MINUTE, @lateMin, @shiftStart),
                        CASE WHEN @hrDay < @today THEN DATEADD(MINUTE, 570, @shiftStart) ELSE NULL END, -- 17:00 nếu ngày trước, hôm nay chưa checkout
                        CASE WHEN @lateMin > 0 THEN 'DI_MUON' ELSE 'DUNG_GIO' END,
                        CASE WHEN @hrDay < @today THEN CAST(8.0 - (@lateMin / 60.0) AS DECIMAL(5,2)) ELSE 0 END,
                        CAST(@lateMin / 60.0 AS DECIMAL(5,2)),
                        0,
                        @shiftStart, @adminId
                    );
                END;
                FETCH NEXT FROM st_cur INTO @nvId, @nvKhoa, @nvPhong;
            END;
            CLOSE st_cur;
            DEALLOCATE st_cur;
        END;
        SET @hrDay = DATEADD(DAY, 1, @hrDay);
    END;

    -- ==========================================================================
    -- 8. CHỐT KỲ LƯƠNG THÁNG 11/2026 & MỞ KỲ LƯƠNG THÁNG 12/2026
    -- ==========================================================================
    UPDATE dbo.KyLuong
    SET daChot = 1, updatedAt = '2026-12-01 09:00:00', updatedBy = @adminId
    WHERE nam = 2026 AND thang = 11 AND isDeleted = 0 AND daChot = 0;

    DECLARE @kl12Id INT = (SELECT TOP 1 id FROM dbo.KyLuong WHERE nam = 2026 AND thang = 12 AND isDeleted = 0);
    IF @kl12Id IS NULL
    BEGIN
        INSERT INTO dbo.KyLuong (tenKy, thang, nam, tuNgay, denNgay, daChot, createdAt, createdBy)
        VALUES (N'Kỳ lương Tháng 12/2026', 12, 2026, '2026-12-01', '2026-12-31', 0, '2026-12-01 08:00:00', @adminId);
        SET @kl12Id = CONVERT(INT, SCOPE_IDENTITY());
    END;

    INSERT INTO dbo.BangLuong (maKyLuong, maNhanVien, luongCoBan, heSoLuong, tongPhuCap, tongThuLaoKham, tongKhauTru, thucLinh, createdAt, createdBy)
    SELECT
        @kl12Id,
        nv.id,
        ISNULL(nv.luongCoBan, 10000000),
        CASE WHEN nv.id IN (2, 5) THEN 1.20 WHEN nv.id IN (1, 3) THEN 1.25 ELSE 1.10 END,
        CASE WHEN nv.id IN (2, 5) THEN 2000000 ELSE 1000000 END,
        CASE WHEN nv.id IN (2, 5) THEN 2200000 ELSE 400000 END,
        150000,
        ROUND(ISNULL(nv.luongCoBan, 10000000) * (CASE WHEN nv.id IN (2, 5) THEN 1.20 WHEN nv.id IN (1, 3) THEN 1.25 ELSE 1.10 END)
              + (CASE WHEN nv.id IN (2, 5) THEN 2000000 ELSE 1000000 END)
              + (CASE WHEN nv.id IN (2, 5) THEN 2200000 ELSE 400000 END) - 150000, 0),
        '2026-12-09 08:00:00', @adminId
    FROM dbo.NhanVien nv
    WHERE nv.isDeleted = 0 AND nv.hoatDong = 1
      AND NOT EXISTS (SELECT 1 FROM dbo.BangLuong bl WHERE bl.maKyLuong = @kl12Id AND bl.maNhanVien = nv.id AND bl.isDeleted = 0);

    COMMIT TRANSACTION;
    PRINT N'Nạp kịch bản toàn bộ tháng 10 - 09/12/2026 thành công!';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
