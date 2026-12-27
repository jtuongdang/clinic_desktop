-- Dữ liệu demo vận hành tháng 12/2026. Chạy sau khi đã dựng danh mục clinicDb.
SET XACT_ABORT ON;
SET NOCOUNT ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET ARITHABORT ON;
SET NUMERIC_ROUNDABORT OFF;
IF DB_NAME() <> 'clinicDb'
    THROW 51001, N'Kịch bản chỉ chạy trên clinicDb.', 1;

BEGIN TRAN;
DECLARE @seedLock INT;
EXEC @seedLock = sys.sp_getapplock @Resource = 'clinicDb:demo-dec2026-operations',
    @LockMode = 'Exclusive', @LockOwner = 'Transaction', @LockTimeout = 5000;
IF @seedLock < 0
    THROW 51002, N'Không lấy được khóa nạp dữ liệu demo.', 1;
DECLARE @existingInvoices INT = (
    SELECT COUNT(*) FROM dbo.HoaDon WHERE soHoaDon LIKE 'DEMO26-HD-%'
);
IF @existingInvoices > 0
BEGIN
    IF @existingInvoices <> 24
        THROW 51003, N'Dữ liệu demo đang thiếu hóa đơn, cần kiểm tra trước khi nạp tiếp.', 1;
    COMMIT TRAN;
    PRINT 'OPERATIONS_SEED_ALREADY_APPLIED';
    RETURN;
END;

DECLARE @cabCls INT = (SELECT id FROM dbo.Kho WHERE maCoSo = 1 AND loaiKho = 'TU_TRUC_CLS' AND isDeleted = 0);
DECLARE @central INT = (SELECT id FROM dbo.Kho WHERE maCoSo = 1 AND loaiKho = 'KHO_TONG' AND trangThai = 'HOAT_DONG' AND isDeleted = 0);
DECLARE @pxnId INT = (SELECT TOP 1 id FROM dbo.PhongKham WHERE tenPhong = N'Phòng Xét Nghiệm' AND maKhoa = 4 AND isDeleted = 0 ORDER BY id);
DECLARE @psaId INT = (SELECT TOP 1 id FROM dbo.PhongKham WHERE tenPhong = N'Phòng Siêu Âm' AND maKhoa = 4 AND isDeleted = 0 ORDER BY id);
DECLARE @caHanhChinh INT = (SELECT TOP 1 id FROM dbo.CaTruc WHERE tenCa = N'Ca hành chính' AND isDeleted = 0 ORDER BY id);
DECLARE @nccId INT = (SELECT TOP 1 id FROM dbo.NhaCungCap WHERE isDeleted = 0 ORDER BY id);

DECLARE @dvKhamNoi INT = (SELECT id FROM dbo.DanhMucDichVu WHERE maDichVu = 'DV_KHAM_NOI' AND isDeleted = 0);
DECLARE @dvKhamNhi INT = (SELECT id FROM dbo.DanhMucDichVu WHERE maDichVu = 'DV_KHAM_NHI' AND isDeleted = 0);
DECLARE @dvKhamSan INT = (SELECT id FROM dbo.DanhMucDichVu WHERE maDichVu = 'DV_KHAM_PHUSAN' AND isDeleted = 0);
DECLARE @dvXnCtm INT = (SELECT id FROM dbo.DanhMucDichVu WHERE maDichVu = 'XN_CTM' AND isDeleted = 0);
DECLARE @dvXnGlu INT = (SELECT id FROM dbo.DanhMucDichVu WHERE maDichVu = 'XN_GLUCOSE' AND isDeleted = 0);
DECLARE @dvXnAst INT = (SELECT id FROM dbo.DanhMucDichVu WHERE maDichVu = 'XN_HS_AST_GOT' AND isDeleted = 0);
DECLARE @dvCdhaSa INT = (SELECT id FROM dbo.DanhMucDichVu WHERE maDichVu = 'CDHA_SIEUAM_BUNG' AND isDeleted = 0);
DECLARE @dvCdhaThai INT = (SELECT id FROM dbo.DanhMucDichVu WHERE maDichVu = 'CDHA_SA_THAI_2D' AND isDeleted = 0);
DECLARE @med1 INT = (SELECT id FROM dbo.Item WHERE maItem = 'THUOC001' AND isDeleted = 0);
DECLARE @med2 INT = (SELECT id FROM dbo.Item WHERE maItem = 'THUOC002' AND isDeleted = 0);
DECLARE @hc1 INT = (SELECT id FROM dbo.Item WHERE maItem = 'HC001' AND isDeleted = 0);

IF @cabCls IS NULL OR @central IS NULL OR @pxnId IS NULL OR @psaId IS NULL
    OR @caHanhChinh IS NULL OR @nccId IS NULL OR @med1 IS NULL OR @med2 IS NULL OR @hc1 IS NULL
    OR @dvKhamNoi IS NULL OR @dvKhamNhi IS NULL OR @dvKhamSan IS NULL
    OR @dvXnCtm IS NULL OR @dvXnGlu IS NULL OR @dvXnAst IS NULL
    OR @dvCdhaSa IS NULL OR @dvCdhaThai IS NULL
    THROW 51004, N'Thiếu danh mục hoặc kho cho kịch bản demo.', 1;

-- ============================================================================
-- 1. LỊCH LÀM VIỆC ĐẾN 18/12, CHẤM CÔNG ĐẾN 15/12/2026
-- ============================================================================
DECLARE @d DATE = '2026-12-01';
WHILE @d <= '2026-12-18'
BEGIN
    INSERT INTO dbo.LichLamViec(maNhanVien, maCoSo, maKhoa, maCaTruc, ngayLamViec, trangThai, nguonLich, createdBy)
    SELECT nv.id, 1, khoa.maKhoa, @caHanhChinh, @d, 'LAM_VIEC', 'PHAT_SINH_THU_CONG', 1
    FROM dbo.NhanVien nv
    OUTER APPLY (
        SELECT TOP 1 nvk.maKhoa FROM dbo.NhanVienKhoa nvk
        WHERE nvk.maNhanVien = nv.id AND nvk.isDeleted = 0 ORDER BY nvk.id
    ) khoa
    WHERE nv.isDeleted = 0 AND NOT EXISTS (
        SELECT 1 FROM dbo.LichLamViec l
        WHERE l.maNhanVien = nv.id AND l.ngayLamViec = @d AND l.isDeleted = 0
    );

    INSERT INTO dbo.ChamCong(maLichLamViec, thoiGianCheckIn, thoiGianCheckOut, trangThai,
        soGioLam, soGioDiMuon, soGioVeSom, createdBy)
    SELECT l.id,
        DATEADD(SECOND, DATEDIFF(SECOND, CAST('00:00:00' AS TIME), c.gioBatDau), CAST(l.ngayLamViec AS DATETIME2)),
        CASE WHEN l.ngayLamViec < '2026-12-15' THEN
            DATEADD(SECOND, DATEDIFF(SECOND, CAST('00:00:00' AS TIME), c.gioKetThuc)
                + CASE WHEN c.gioKetThuc < c.gioBatDau THEN 86400 ELSE 0 END, CAST(l.ngayLamViec AS DATETIME2)) END,
        CASE WHEN l.ngayLamViec < '2026-12-15' THEN 'DI_DUNG_GIO' ELSE 'THIEU_CHECK_OUT' END,
        CASE WHEN l.ngayLamViec = '2026-12-15' THEN 0 WHEN l.maCaTruc = @caHanhChinh THEN 8
             ELSE (DATEDIFF(MINUTE, c.gioBatDau, c.gioKetThuc)
                   + CASE WHEN c.gioKetThuc < c.gioBatDau THEN 1440 ELSE 0 END) / 60.0 END,
        0, 0, 1
    FROM dbo.LichLamViec l
    JOIN dbo.CaTruc c ON c.id = l.maCaTruc
    WHERE @d <= '2026-12-15' AND l.maCoSo = 1 AND l.ngayLamViec = @d AND l.trangThai = 'LAM_VIEC' AND l.isDeleted = 0
      AND NOT EXISTS (SELECT 1 FROM dbo.ChamCong cc WHERE cc.maLichLamViec = l.id AND cc.isDeleted = 0);
    SET @d = DATEADD(DAY, 1, @d);
END;

-- ============================================================================
-- 2. PHIẾU NHẬP KHO NCC VÀO KHO TỔNG TRUNG TÂM (id=2) & XUẤT ĐIỀU PHỐI
-- ============================================================================
DECLARE @pDates TABLE(so VARCHAR(30), ngay DATETIME, ghiChu NVARCHAR(200));
INSERT INTO @pDates VALUES
('DEMO26-PN-001', '2026-12-02 08:30:00', N'Nhập thuốc và vật tư đầu tháng'),
('DEMO26-PN-002', '2026-12-06 09:00:00', N'Nhập bổ sung đầu tuần'),
('DEMO26-PN-003', '2026-12-10 08:45:00', N'Nhập thuốc và vật tư tuần 2'),
('DEMO26-PN-004', '2026-12-14 14:00:00', N'Nhập bổ sung hóa chất xét nghiệm');

INSERT INTO dbo.PhieuNhapKho(soPhieuNhap, maKho, maNhaCungCap, ngayNhap, tongTien, trangThai, ghiChu, createdAt, createdBy)
SELECT so, @central, @nccId, ngay, 200 * 12000 + 150 * 14000, 'DA_NHAP', ghiChu, ngay, 6
FROM @pDates;

INSERT INTO dbo.ChiTietNhapKho(maPhieuNhap, maItem, soLo, hanSuDung, soLuong, giaNhap, giaBan, createdAt, createdBy)
SELECT p.id, x.maItem, CONCAT(p.soPhieuNhap, '-', x.duoi), x.hanSuDung, x.soLuong, x.giaNhap, x.giaBan, p.ngayNhap, 6
FROM dbo.PhieuNhapKho p JOIN @pDates d ON d.so = p.soPhieuNhap
CROSS JOIN (VALUES
    (@med1, '1', CAST('20280630' AS DATE), 200, 12000, 16000),
    (@hc1, '2', CAST('20271231' AS DATE), 150, 14000, 18000)
) x(maItem, duoi, hanSuDung, soLuong, giaNhap, giaBan);

INSERT INTO dbo.TonKho(maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan, createdAt, createdBy)
SELECT p.maKho, c.maItem, c.soLo, c.hanSuDung, c.soLuong, c.giaNhap, c.giaBan, p.ngayNhap, 6
FROM dbo.PhieuNhapKho p JOIN @pDates d ON d.so = p.soPhieuNhap
JOIN dbo.ChiTietNhapKho c ON c.maPhieuNhap = p.id;

INSERT INTO dbo.InventoryTransaction(maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi,
    tonTruocKhiThayDoi, tonSauKhiThayDoi, thoiGian, maChungTu, createdAt, createdBy)
SELECT t.maKho, t.maItem, t.id, 'NHAP', c.soLuong, 0, c.soLuong, p.ngayNhap, p.soPhieuNhap, p.ngayNhap, 6
FROM dbo.PhieuNhapKho p JOIN @pDates d ON d.so = p.soPhieuNhap
JOIN dbo.ChiTietNhapKho c ON c.maPhieuNhap = p.id
JOIN dbo.TonKho t ON t.maKho = p.maKho AND t.maItem = c.maItem AND t.soLo = c.soLo AND t.isDeleted = 0;

DECLARE @soXuat VARCHAR(50), @dest INT, @sourceLot INT, @receivedLot INT, @transferItem INT,
    @transferAt DATETIME, @transferLot VARCHAR(50), @transferQty DECIMAL(18,4), @before DECIMAL(18,4),
    @cost DECIMAL(18,4), @sale DECIMAL(18,4), @exp DATE, @transferId INT, @transferLine INT,
    @allocation INT, @receiveAction BIGINT;
DECLARE transfers CURSOR LOCAL FAST_FORWARD FOR
SELECT v.soXuat, v.dest, t.id, t.maItem, v.ngay, t.soLo, v.soLuong, t.soLuongTon, t.giaNhap, t.giaBan, t.hanSuDung
FROM (VALUES
    ('DEMO26-PX-001', @cabCls, 'DEMO26-PN-001-2', @hc1, CAST('2026-12-03T08:00:00' AS DATETIME), 100)
) v(soXuat,dest,soLo,maItem,ngay,soLuong)
JOIN dbo.TonKho t ON t.maKho = @central AND t.maItem = v.maItem AND t.soLo = v.soLo AND t.isDeleted = 0
ORDER BY v.ngay;

OPEN transfers;
FETCH NEXT FROM transfers INTO @soXuat,@dest,@sourceLot,@transferItem,@transferAt,@transferLot,@transferQty,@before,@cost,@sale,@exp;
WHILE @@FETCH_STATUS = 0
BEGIN
    UPDATE dbo.TonKho SET soLuongTon = soLuongTon - @transferQty, updatedAt = @transferAt, updatedBy = 6, version = version + 1
    WHERE id = @sourceLot AND soLuongTon = @before AND soLuongTon >= @transferQty;
    IF @@ROWCOUNT <> 1
        THROW 51005, N'Thiếu tồn kho khả dụng để tạo phiếu điều phối.', 1;

    INSERT INTO dbo.TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan,createdAt,createdBy)
    VALUES (@dest,@transferItem,@transferLot,@exp,@transferQty,@cost,@sale,@transferAt,6);
    SET @receivedLot = SCOPE_IDENTITY();

    INSERT INTO dbo.PhieuXuatKho(soPhieuXuat,maKhoXuat,maKhoNhan,ngayXuat,loaiXuat,tongTien,trangThaiNoiBo,ghiChu,createdAt,createdBy)
    VALUES (@soXuat,@central,@dest,@transferAt,'CHUYEN_KHO',@cost * @transferQty,
        'RECEIVED',
        N'Nhập bù tủ trực CLS',
        @transferAt,6);
    SET @transferId = SCOPE_IDENTITY();

    INSERT INTO dbo.ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdAt,createdBy)
    VALUES (@transferId,@transferItem,@sourceLot,@transferQty,@cost,@transferAt,6);

    INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,
        tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt,createdBy)
    VALUES
        (@central,@transferItem,@sourceLot,'TU_TRUC_XUAT',
            -@transferQty,@before,@before - @transferQty,@transferAt,@soXuat,@transferAt,6),
        (@dest,@transferItem,@receivedLot,'TU_TRUC_NHAN',
            @transferQty,0,@transferQty,@transferAt,@soXuat,@transferAt,6);

    IF @dest = @cabCls
    BEGIN
        INSERT INTO dbo.TuTrucChuyenKho(maPhieuXuat,maCoSo,maKhoa,trangThai,lyDo,createdAt,createdBy,
            approvedAt,approvedBy,issuedAt,issuedBy,receivedAt,receivedBy)
        VALUES (@transferId,1,4,'RECEIVED',N'Nhập bù tủ trực CLS',DATEADD(MINUTE,-20,@transferAt),8,
            DATEADD(MINUTE,-15,@transferAt),1,@transferAt,6,DATEADD(MINUTE,5,@transferAt),8);
        INSERT INTO dbo.TuTrucChuyenKhoDong(maPhieuXuat,maItem,soLuongYeuCau,soLuongDuyet,soLuongXuat,soLuongNhan,createdAt)
        VALUES (@transferId,@transferItem,@transferQty,@transferQty,@transferQty,@transferQty,DATEADD(MINUTE,-20,@transferAt));
        SET @transferLine = SCOPE_IDENTITY();
        INSERT INTO dbo.TuTrucChuyenKhoLo(maDong,maTonKhoXuat,maTonKhoNhan,soLuongXuat,soLuongNhan,createdAt)
        VALUES (@transferLine,@sourceLot,@receivedLot,@transferQty,@transferQty,@transferAt);
        SET @allocation = SCOPE_IDENTITY();
        INSERT INTO dbo.TuTrucChuyenKhoThaoTac(maPhieuXuat,operationKey,hanhDong,createdAt,createdBy)
        VALUES (@transferId,NEWID(),'CREATE',DATEADD(MINUTE,-20,@transferAt),8),
            (@transferId,NEWID(),'APPROVE',DATEADD(MINUTE,-15,@transferAt),1),
            (@transferId,NEWID(),'ISSUE',@transferAt,6);
        INSERT INTO dbo.TuTrucChuyenKhoThaoTac(maPhieuXuat,operationKey,hanhDong,createdAt,createdBy)
        VALUES (@transferId,NEWID(),'RECEIVE',DATEADD(MINUTE,5,@transferAt),8);
        SET @receiveAction = SCOPE_IDENTITY();
        INSERT INTO dbo.TuTrucChuyenKhoNhan(maThaoTac,maPhanBo,soLuongNhan,createdAt,createdBy)
        VALUES (@receiveAction,@allocation,@transferQty,DATEADD(MINUTE,5,@transferAt),8);
    END;

    FETCH NEXT FROM transfers INTO @soXuat,@dest,@sourceLot,@transferItem,@transferAt,@transferLot,@transferQty,@before,@cost,@sale,@exp;
END;
CLOSE transfers;
DEALLOCATE transfers;

-- ============================================================================
-- 3. 24 LƯỢT KHÁM HOÀN CHỈNH (2026-12-01 -> 2026-12-15) ĐỦ 3 KHOA & MỌI TRẠNG THÁI
-- ============================================================================
DECLARE @visits TABLE (
    seq INT IDENTITY(1,1),
    ngayKham DATETIME,
    maBnFmt VARCHAR(20),
    maKhoa INT,
    maPK INT,
    maBS INT,
    doiTuong VARCHAR(20),
    lyDo NVARCHAR(200),
    chanDoan NVARCHAR(200),
    ttLuot VARCHAR(30),
    hasCls BIT,
    clsIsImg BIT,
    ttCls VARCHAR(30),
    hasRx BIT,
    payMode VARCHAR(20), -- PAID / PARTIAL / UNPAID
    stt INT
);

INSERT INTO @visits(ngayKham, maBnFmt, maKhoa, maPK, maBS, doiTuong, lyDo, chanDoan, ttLuot, hasCls, clsIsImg, ttCls, hasRx, payMode, stt) VALUES
-- 2026-12-01 -> 2026-12-14 (15 ca hoàn thành đều các ngày & 3 khoa)
('2026-12-01 08:15:00', 'BN26-0001', 1, 9,  2, 'BHYT',    N'Đau đầu, tăng huyết áp',          N'Tăng huyết áp vô căn',            'HOAN_THANH', 1, 0, 'DA_CO_KET_QUA', 1, 'PAID', 1),
('2026-12-02 09:00:00', 'BN26-0005', 2, 1,  4, 'BHYT',    N'Sốt nhẹ, ho có đờm',              N'Viêm đường hô hấp trên cấp',      'HOAN_THANH', 1, 0, 'DA_CO_KET_QUA', 1, 'PAID', 1),
('2026-12-03 08:40:00', 'BN26-0008', 3, 13, 3, 'BHYT',    N'Khám thai định kỳ 20 tuần',       N'Theo dõi thai kỳ bình thường',    'HOAN_THANH', 1, 1, 'DA_CO_KET_QUA', 0, 'PAID', 1),
('2026-12-04 09:30:00', 'BN26-0003', 1, 10, 2, 'THU_PHI', N'Đau khớp gối phải',               N'Thoái hóa khớp gối',              'HOAN_THANH', 1, 1, 'DA_CO_KET_QUA', 1, 'PAID', 1),
('2026-12-05 10:00:00', 'BN26-0009', 1, 9,  2, 'BHYT',    N'Kiểm tra đường huyết định kỳ',    N'Đái tháo đường týp 2',            'HOAN_THANH', 1, 0, 'DA_CO_KET_QUA', 1, 'PAID', 1),
('2026-12-06 08:30:00', 'BN26-0006', 2, 2,  4, 'BHYT',    N'Sổ mũi, biếng ăn',                N'Viêm mũi họng cấp trẻ em',        'HOAN_THANH', 0, 0, NULL,            1, 'PAID', 1),
('2026-12-07 09:10:00', 'BN26-0002', 3, 13, 3, 'BHYT',    N'Đau bụng dưới, kiểm tra phụ khoa',N'Viêm phần phụ nhẹ',               'HOAN_THANH', 1, 1, 'DA_CO_KET_QUA', 1, 'PAID', 1),
('2026-12-08 08:45:00', 'BN26-0007', 1, 9,  2, 'THU_PHI', N'Mệt mỏi, kiểm tra men gan',       N'Rối loạn chức năng gan nhẹ',      'HOAN_THANH', 1, 0, 'DA_CO_KET_QUA', 1, 'PAID', 1),
('2026-12-09 09:20:00', 'BN26-0004', 1, 14, 2, 'BHYT',    N'Đau họng, nuốt vướng',            N'Viêm họng thanh quản cấp',        'HOAN_THANH', 0, 0, NULL,            1, 'PAID', 1),
('2026-12-10 08:50:00', 'BN26-0012', 2, 1,  4, 'BHYT',    N'Ho khan về đêm',                  N'Viêm phế quản cấp trẻ em',        'HOAN_THANH', 1, 0, 'DA_CO_KET_QUA', 1, 'PAID', 1),
('2026-12-11 09:40:00', 'BN26-0010', 3, 5,  3, 'THU_PHI', N'Khám thai theo yêu cầu',          N'Thai 28 tuần phát triển tốt',     'HOAN_THANH', 1, 1, 'DA_CO_KET_QUA', 0, 'PAID', 1),
('2026-12-12 08:25:00', 'BN26-0013', 1, 9,  2, 'BHYT',    N'Tức ngực nhẹ, kiểm tra tổng quát',N'Rối loạn lipid máu',              'HOAN_THANH', 1, 0, 'DA_CO_KET_QUA', 1, 'PAID', 1),
('2026-12-13 09:05:00', 'BN26-0015', 1, 10, 2, 'THU_PHI', N'Đau vai gáy sau vận động',        N'Căng cơ vùng cổ vai gáy',         'HOAN_THANH', 0, 0, NULL,            1, 'PAID', 1),
('2026-12-14 08:35:00', 'BN26-0016', 3, 13, 3, 'BHYT',    N'Tái khám phụ khoa',               N'Ổn định sau điều trị',            'HOAN_THANH', 1, 1, 'DA_CO_KET_QUA', 1, 'PAID', 1),
('2026-12-14 14:15:00', 'BN26-0011', 1, 14, 2, 'THU_PHI', N'Nghẹt mũi, ù tai phải',           N'Viêm mũi xoang cấp',              'HOAN_THANH', 1, 0, 'DA_CO_KET_QUA', 1, 'PAID', 2),

-- HÔM NAY 2026-12-15 (9 ca sống động: 3 HOAN_THANH, 3 CHO_CLS, 1 DANG_KHAM, 2 CHO_KHAM)
('2026-12-15 07:45:00', 'BN26-0001', 1, 9,  2, 'BHYT',    N'Tái khám huyết áp định kỳ',       N'Tăng huyết áp vô căn độ 1',       'HOAN_THANH', 1, 0, 'DA_CO_KET_QUA', 1, 'PAID',    1),
('2026-12-15 08:05:00', 'BN26-0005', 2, 1,  4, 'BHYT',    N'Sốt nhẹ, ho khan',                N'Viêm mũi họng cấp trẻ em',        'HOAN_THANH', 1, 0, 'DA_CO_KET_QUA', 1, 'PAID',    2),
('2026-12-15 08:25:00', 'BN26-0014', 3, 13, 3, 'THU_PHI', N'Khám thai 24 tuần',               N'Thai kỳ phát triển bình thường',  'HOAN_THANH', 1, 1, 'DA_CO_KET_QUA', 0, 'PAID',    3),
('2026-12-15 08:50:00', 'BN26-0011', 1, 14, 2, 'THU_PHI', N'Đau họng, sốt nhẹ 2 ngày',        N'Viêm họng thanh quản cấp',        'CHO_CLS',    1, 0, 'DA_LAY_MAU',    0, 'PAID',    4),
('2026-12-15 09:10:00', 'BN26-0013', 1, 9,  2, 'BHYT',    N'Mệt mỏi, kiểm tra mỡ máu & gan',  N'Theo dõi rối loạn chuyển hóa',    'CHO_CLS',    1, 0, 'DA_CHI_DINH',   0, 'PARTIAL', 5),
('2026-12-15 09:25:00', 'BN26-0012', 2, 2,  4, 'BHYT',    N'Rối loạn tiêu hóa, đau bụng',     N'Rối loạn tiêu hóa ở trẻ em',      'CHO_CLS',    1, 0, 'DA_CHI_DINH',   0, 'UNPAID',  6),
('2026-12-15 09:40:00', 'BN26-0008', 3, 5,  3, 'BHYT',    N'Khám thai định kỳ tháng thứ 6',   N'Theo dõi thai kỳ',                'DANG_KHAM',  0, 0, NULL,            0, 'UNPAID',  7),
('2026-12-15 09:55:00', 'BN26-0015', 1, 10, 2, 'THU_PHI', N'Đau khớp gối phải sau vận động',  N'Đau khớp gối phải',               'CHO_KHAM',   0, 0, NULL,            0, 'UNPAID',  8),
('2026-12-15 10:10:00', 'BN26-0006', 2, 1,  4, 'BHYT',    N'Ho nhẹ, khám định kỳ',            N'Theo dõi viêm mũi họng',          'CHO_KHAM',   0, 0, NULL,            0, 'UNPAID',  9);

DECLARE @seq INT, @ngayKham DATETIME, @maBnFmt VARCHAR(20), @maKhoa INT, @maPK INT, @maBS INT,
        @doiTuong VARCHAR(20), @lyDo NVARCHAR(200), @chanDoan NVARCHAR(200), @ttLuot VARCHAR(30),
        @hasCls BIT, @clsIsImg BIT, @ttCls VARCHAR(30), @hasRx BIT, @payMode VARCHAR(20), @stt INT;

DECLARE curV CURSOR LOCAL FAST_FORWARD FOR SELECT * FROM @visits ORDER BY seq;
OPEN curV;
FETCH NEXT FROM curV INTO @seq,@ngayKham,@maBnFmt,@maKhoa,@maPK,@maBS,@doiTuong,@lyDo,@chanDoan,@ttLuot,@hasCls,@clsIsImg,@ttCls,@hasRx,@payMode,@stt;
WHILE @@FETCH_STATUS = 0
BEGIN
    DECLARE @bnId INT = (SELECT TOP 1 id FROM dbo.BenhNhan WHERE maBenhNhanFormat = @maBnFmt AND isDeleted = 0);
    DECLARE @mucHuong INT = ISNULL((SELECT TOP 1 mucHuong FROM dbo.BaoHiem WHERE maBenhNhan = @bnId AND isDeleted = 0), 0);
    IF @doiTuong <> 'BHYT' SET @mucHuong = 0;
    IF @mucHuong = 0 SET @doiTuong = 'THU_PHI';

    IF @bnId IS NULL OR NOT EXISTS (SELECT 1 FROM dbo.PhongKham WHERE id = @maPK AND maKhoa = @maKhoa AND isDeleted = 0)
        OR NOT EXISTS (SELECT 1 FROM dbo.NhanVienKhoa WHERE maNhanVien = @maBS AND maKhoa = @maKhoa AND isDeleted = 0)
        THROW 51006, N'Sai liên kết bệnh nhân, bác sĩ hoặc phòng khám.', 1;

    DECLARE @dvKham INT = CASE WHEN @maKhoa = 2 THEN @dvKhamNhi WHEN @maKhoa = 3 THEN @dvKhamSan ELSE @dvKhamNoi END;
    DECLARE @giaKham DECIMAL(18,2) = ISNULL((SELECT donGia FROM dbo.DanhMucDichVu WHERE id = @dvKham), 100000);
    DECLARE @bhKham DECIMAL(18,2) = CASE WHEN @doiTuong = 'BHYT' THEN ISNULL((SELECT giaBHYT FROM dbo.DanhMucDichVu WHERE id = @dvKham), 0) ELSE 0 END;

    INSERT INTO dbo.LuotKham(
        maBenhNhan, maCoSo, maKhoa, maPhongKham, maBacSi, maDichVuKham,
        ngayKham, thoiGianTiepNhan, thoiGianBatDauKham, thoiGianKetThucKham,
        soThuTu, soThuTuDisplay, doiTuongKham, hinhThucDieuTri, lyDoKham, trangThai,
        createdAt, updatedAt, createdBy, updatedBy, isDeleted, version)
    VALUES (
        @bnId, 1, @maKhoa, @maPK, @maBS, @dvKham,
        CAST(@ngayKham AS DATE), @ngayKham,
        CASE WHEN @ttLuot <> 'CHO_KHAM' THEN DATEADD(MINUTE, 5, @ngayKham) ELSE NULL END,
        CASE WHEN @ttLuot = 'HOAN_THANH' THEN DATEADD(MINUTE, 35, @ngayKham) ELSE NULL END,
        @stt, RIGHT(CONCAT('000', @stt), 3), @doiTuong, 'NGOAI_TRU', @lyDo, @ttLuot,
        @ngayKham, @ngayKham, 5, @maBS, 0, 1);
    DECLARE @lkId INT = SCOPE_IDENTITY();

    IF @ttLuot <> 'CHO_KHAM'
    BEGIN
        INSERT INTO dbo.SinhHieu(maLuotKham,mach,nhietDo,huyetApTamThu,huyetApTamTruong,nhipTho,spo2,createdAt,createdBy)
        VALUES (@lkId,CASE WHEN @maKhoa = 2 THEN 98 ELSE 76 END,36.8,
            CASE WHEN @maKhoa = 2 THEN 98 ELSE 118 END,CASE WHEN @maKhoa = 2 THEN 62 ELSE 76 END,
            CASE WHEN @maKhoa = 2 THEN 22 ELSE 17 END,98,DATEADD(MINUTE,3,@ngayKham),@maBS);

        DECLARE @icdCode VARCHAR(20) = CASE
            WHEN @seq IN (1,16) THEN 'I10'
            WHEN @seq = 2 THEN 'J06.9'
            WHEN @seq = 5 THEN 'E11'
            WHEN @seq IN (6,17) THEN 'J00'
            WHEN @seq = 10 THEN 'J20'
            WHEN @seq = 21 THEN 'K52.9'
        END;
        DECLARE @icdId INT = (SELECT TOP 1 id FROM dbo.ICD WHERE maICD = @icdCode AND isDeleted = 0 ORDER BY id);
        INSERT INTO dbo.ChanDoan(maLuotKham, maICD, chanDoanText, laChinh, createdAt, createdBy)
        VALUES (@lkId, @icdId, @chanDoan, 1, DATEADD(MINUTE,5,@ngayKham), @maBS);
    END;

    DECLARE @totalAmt DECIMAL(18,2) = @giaKham;
    DECLARE @bhytAmt DECIMAL(18,2) = ROUND(@bhKham * @mucHuong / 100.0, 0);
    DECLARE @clsId INT = NULL, @dvCls INT = NULL, @giaCls DECIMAL(18,2) = 0, @bhCls DECIMAL(18,2) = 0, @tenCls NVARCHAR(250) = N'';

    IF @hasCls = 1
    BEGIN
        SET @dvCls = CASE WHEN @clsIsImg = 1 THEN CASE WHEN @maKhoa = 3 THEN @dvCdhaThai ELSE @dvCdhaSa END
                          ELSE CASE WHEN @seq % 3 = 0 THEN @dvXnAst WHEN @seq % 2 = 0 THEN @dvXnGlu ELSE @dvXnCtm END END;
        SELECT @giaCls = donGia, @bhCls = CASE WHEN @doiTuong = 'BHYT' THEN COALESCE(giaBHYT, 0) ELSE 0 END, @tenCls = tenDichVu
        FROM dbo.DanhMucDichVu WHERE id = @dvCls;

        DECLARE @perfRoom INT = CASE WHEN @clsIsImg = 1 THEN @psaId ELSE @pxnId END;
        INSERT INTO dbo.ChiDinhDichVu(
            maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, maPhieuChiDinh, soBarcode,
            soLuong, donGia, trangThai, thoiGianChiDinh,
            thoiGianBatDauLayMau, thoiGianKetThucLayMau, nguoiLayMau,
            thoiGianThucHien, thoiGianTraKetQua, bacSiThucHien,
            ketQua, ketLuan, noiLayMau, ghiChuChiDinh,
            createdAt, updatedAt, createdBy, updatedBy, isDeleted, version)
        VALUES (
            @lkId, @dvCls, @maBS, @perfRoom,
            CONCAT(CASE WHEN @clsIsImg = 1 THEN 'CDHA' ELSE 'XN' END, FORMAT(@ngayKham,'yyMMdd'), '.', @lkId),
            CONCAT('BC', FORMAT(@ngayKham,'yyMMdd'), RIGHT(CONCAT('000', @seq), 3)),
            1, @giaCls, @ttCls, DATEADD(MINUTE, 8, @ngayKham),
            CASE WHEN @clsIsImg = 0 AND @ttCls IN ('DA_LAY_MAU','DA_CO_KET_QUA') THEN DATEADD(MINUTE, 12, @ngayKham) ELSE NULL END,
            CASE WHEN @clsIsImg = 0 AND @ttCls IN ('DA_LAY_MAU','DA_CO_KET_QUA') THEN DATEADD(MINUTE, 15, @ngayKham) ELSE NULL END,
            CASE WHEN @clsIsImg = 0 AND @ttCls IN ('DA_LAY_MAU','DA_CO_KET_QUA') THEN 8 ELSE NULL END,
            CASE WHEN @ttCls = 'DA_CO_KET_QUA' THEN DATEADD(MINUTE, 20, @ngayKham) ELSE NULL END,
            CASE WHEN @ttCls = 'DA_CO_KET_QUA' THEN DATEADD(MINUTE, 28, @ngayKham) ELSE NULL END,
            CASE WHEN @ttCls = 'DA_CO_KET_QUA' THEN 8 ELSE NULL END,
            CASE WHEN @ttCls = 'DA_CO_KET_QUA' THEN N'Trong giới hạn bình thường' ELSE NULL END,
            CASE WHEN @ttCls = 'DA_CO_KET_QUA' THEN N'Chưa ghi nhận bất thường cấp tính' ELSE NULL END,
            CASE WHEN @clsIsImg = 0 THEN N'Phòng lấy mẫu' END,
            N'Chỉ định thường quy',
            @ngayKham, @ngayKham, @maBS, 8, 0, 1);
        SET @clsId = SCOPE_IDENTITY();
        SET @totalAmt = @totalAmt + @giaCls;
        SET @bhytAmt = @bhytAmt + ROUND(@bhCls * @mucHuong / 100.0, 0);
    END

    IF @ttCls = 'DA_CO_KET_QUA' AND @clsIsImg = 0
        INSERT INTO dbo.ChiTietKetQuaXetNghiem(maChiDinhDichVu,tenChiSo,giaTri,donViDo,createdAt,createdBy)
        SELECT @clsId, v.tenChiSo, v.giaTri, v.donViDo, DATEADD(MINUTE,28,@ngayKham), 8
        FROM (VALUES
            (@dvXnCtm,N'Bạch cầu',N'6.4',N'10^9/L'),
            (@dvXnCtm,N'Hồng cầu',N'4.5',N'10^12/L'),
            (@dvXnCtm,N'Tiểu cầu',N'242',N'10^9/L'),
            (@dvXnGlu,N'Glucose',N'5.2',N'mmol/L'),
            (@dvXnAst,N'AST (GOT)',N'24',N'U/L')
        ) v(maDichVu,tenChiSo,giaTri,donViDo) WHERE v.maDichVu = @dvCls;

    DECLARE @rxId INT = NULL, @giaMed1 DECIMAL(18,2) = 0, @giaMed2 DECIMAL(18,2) = 0;
    IF @hasRx = 1 AND @med1 IS NOT NULL
    BEGIN
        SELECT @giaMed1 = ISNULL(giaBanMacDinh, 5000) FROM dbo.Item WHERE id = @med1;
        SELECT @giaMed2 = ISNULL(giaBanMacDinh, 8000) FROM dbo.Item WHERE id = @med2;
        INSERT INTO dbo.DonThuoc(maLuotKham, maBacSi, maCoSo, maKhoXuat, ngayKe, trangThai, ngayCapThuoc, maNguoiCapThuoc, ghiChu, createdAt, updatedAt, createdBy, updatedBy, isDeleted, version)
        VALUES (@lkId, @maBS, 1, @central, DATEADD(MINUTE, 30, @ngayKham),
                CASE WHEN @payMode = 'PAID' THEN 'DA_XUAT_HET' ELSE 'DA_DUYET' END,
                CASE WHEN @payMode = 'PAID' THEN DATEADD(MINUTE, 36, @ngayKham) END,
                CASE WHEN @payMode = 'PAID' THEN 6 END,
                N'Đơn thuốc demo', @ngayKham, @ngayKham, @maBS, @maBS, 0, 1);
        SET @rxId = SCOPE_IDENTITY();

        INSERT INTO dbo.ChiTietDonThuoc(maDonThuoc, maItem, soLuongKe, soLuongDaXuat, donGiaKe, lieuDung, duongDung, soNgay, createdAt, updatedAt, createdBy, updatedBy, isDeleted, version)
        VALUES
            (@rxId, @med1, 10, CASE WHEN @payMode = 'PAID' THEN 10 ELSE 0 END, @giaMed1, N'Sáng 1, Chiều 1', N'Uống', 5, @ngayKham, @ngayKham, @maBS, @maBS, 0, 1),
            (@rxId, @med2, 10, CASE WHEN @payMode = 'PAID' THEN 10 ELSE 0 END, @giaMed2, NULL, N'Bôi ngoài da', NULL, @ngayKham, @ngayKham, @maBS, @maBS, 0, 1);

        SET @totalAmt = @totalAmt + 10 * @giaMed1 + 10 * @giaMed2;
    END

    -- Hóa đơn & Chi tiết hóa đơn & Phiếu thu
    DECLARE @patAmt DECIMAL(18,2) = CASE WHEN @totalAmt > @bhytAmt THEN @totalAmt - @bhytAmt ELSE 0 END;
    DECLARE @paidAmt DECIMAL(18,2) = CASE WHEN @payMode = 'PAID' THEN @patAmt
                                          WHEN @payMode = 'PARTIAL' THEN ROUND(@patAmt * 0.5, 0)
                                          ELSE 0 END;
    DECLARE @invSt VARCHAR(30) = CASE WHEN @payMode = 'PAID' THEN 'DA_THANH_TOAN'
                                      WHEN @payMode = 'PARTIAL' THEN 'THANH_TOAN_MOT_PHAN'
                                      ELSE 'CHO_THANH_TOAN' END;

    INSERT INTO dbo.HoaDon(
        soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap,
        tongTien, soTienBaoHiemChiTra, soTienBenhNhanChiTra, daThanhToan, trangThai,
        createdAt, updatedAt, createdBy, updatedBy, isDeleted, version)
    VALUES (
        CONCAT('DEMO26-HD-', RIGHT(CONCAT('000', @seq), 3)),
        @lkId, @bnId, 1, @ngayKham,
        @totalAmt, @bhytAmt, @patAmt, @paidAmt, @invSt,
        @ngayKham, @ngayKham, 7, 7, 0, 1);
    DECLARE @hdId INT = SCOPE_IDENTITY();

    DECLARE @khamBhPaid DECIMAL(18,2) = ROUND(@bhKham * @mucHuong / 100.0, 0);
    INSERT INTO dbo.ChiTietHoaDon(maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdAt, updatedAt, createdBy, updatedBy, isDeleted, version)
    VALUES (@hdId, 'DICH_VU_KHAM', @dvKham, (SELECT tenDichVu FROM dbo.DanhMucDichVu WHERE id = @dvKham), 1, @giaKham,
            CASE WHEN @bhKham > 0 THEN 'BHYT' ELSE 'THU_PHI' END, @bhKham, CASE WHEN @bhKham > 0 THEN @mucHuong ELSE 0 END,
            @khamBhPaid, 0, @giaKham - @khamBhPaid, @ngayKham, @ngayKham, 7, 7, 0, 1);

    IF @clsId IS NOT NULL
    BEGIN
        DECLARE @clsBhPaid DECIMAL(18,2) = ROUND(@bhCls * @mucHuong / 100.0, 0);
        INSERT INTO dbo.ChiTietHoaDon(maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdAt, updatedAt, createdBy, updatedBy, isDeleted, version)
        VALUES (@hdId, 'DICH_VU_CLS', @clsId, @tenCls, 1, @giaCls,
                CASE WHEN @bhCls > 0 THEN 'BHYT' ELSE 'THU_PHI' END, @bhCls, CASE WHEN @bhCls > 0 THEN @mucHuong ELSE 0 END,
                @clsBhPaid, 0, @giaCls - @clsBhPaid, @ngayKham, @ngayKham, 7, 7, 0, 1);
    END

    IF @rxId IS NOT NULL
    BEGIN
        INSERT INTO dbo.ChiTietHoaDon(maHoaDon, loaiDoiTuong, maDoiTuong, moTa,
            soLuong, donGia, doiTuongThanhToan, soTienBenhNhan, createdAt, createdBy)
        VALUES (@hdId, 'DON_THUOC', @rxId, N'Đơn thuốc ngoại trú',
            1, 10 * (@giaMed1 + @giaMed2), 'THU_PHI', 10 * (@giaMed1 + @giaMed2), @ngayKham, 7);
    END;

    DECLARE @rxPaid DECIMAL(18,2) = CASE WHEN @hasCls = 1 AND @payMode = 'PAID' AND @rxId IS NOT NULL
        THEN 10 * (@giaMed1 + @giaMed2) ELSE 0 END;
    IF @paidAmt - @rxPaid > 0
        INSERT INTO dbo.PhieuThu(maHoaDon,soTien,phuongThuc,ngayThu,nguoiThu,soThu,ghiChu,createdAt,createdBy)
        SELECT @hdId,@paidAmt - @rxPaid,CASE WHEN @seq % 3 = 0 THEN 'CHUYEN_KHOAN' ELSE 'TIEN_MAT' END,
            t.ngayThu,7,CONCAT('DEMO26-PT-',RIGHT(CONCAT('000',@seq),3)),N'Thu viện phí tại quầy',t.ngayThu,7
        FROM (VALUES (DATEADD(MINUTE,CASE WHEN @hasCls = 1 THEN 10 ELSE 32 END,@ngayKham))) t(ngayThu);
    IF @rxPaid > 0
        INSERT INTO dbo.PhieuThu(maHoaDon,soTien,phuongThuc,ngayThu,nguoiThu,soThu,ghiChu,createdAt,createdBy)
        VALUES (@hdId,@rxPaid,'TIEN_MAT',DATEADD(MINUTE,32,@ngayKham),7,
            CONCAT('DEMO26-PT-',RIGHT(CONCAT('000',@seq),3),'-RX'),N'Thu tiền đơn thuốc tại quầy',
            DATEADD(MINUTE,32,@ngayKham),7);

    IF @payMode = 'PARTIAL' AND @patAmt > @paidAmt
        INSERT INTO dbo.CongNoBenhNhan(maHoaDon, maBenhNhan, soTienNo, soTienDaTra, hanThanhToan, trangThai, createdAt, createdBy)
        VALUES (@hdId, @bnId, @patAmt, @paidAmt, DATEADD(DAY, 10, @ngayKham), 'DANG_NO', @ngayKham, 7);

    FETCH NEXT FROM curV INTO @seq,@ngayKham,@maBnFmt,@maKhoa,@maPK,@maBS,@doiTuong,@lyDo,@chanDoan,@ttLuot,@hasCls,@clsIsImg,@ttCls,@hasRx,@payMode,@stt;
END
CLOSE curV; DEALLOCATE curV;

-- Ghi phiếu xuất và sổ kho cho các đơn demo đã cấp.
INSERT INTO dbo.PhieuXuatKho(soPhieuXuat,maKhoXuat,loaiXuat,maDonThuoc,ngayXuat,tongTien,
    trangThaiNoiBo,ghiChu,createdAt,createdBy)
SELECT CONCAT('DEMO26-RX-',RIGHT(h.soHoaDon,3)),d.maKhoXuat,'XUAT_DON',d.id,d.ngayCapThuoc,
    SUM(c.soLuongDaXuat * c.donGiaKe),'DA_XUAT',N'Xuất theo đơn thuốc ngoại trú',d.ngayCapThuoc,6
FROM dbo.HoaDon h JOIN dbo.DonThuoc d ON d.maLuotKham = h.maLuotKham
JOIN dbo.ChiTietDonThuoc c ON c.maDonThuoc = d.id
WHERE h.soHoaDon LIKE 'DEMO26-HD-%' AND d.trangThai = 'DA_XUAT_HET' AND c.isDeleted = 0
GROUP BY h.soHoaDon,d.id,d.maKhoXuat,d.ngayCapThuoc;

DECLARE @issueId INT, @issueNo VARCHAR(50), @issueAt DATETIME, @issueItem INT, @issueQty DECIMAL(18,4),
    @issuePrice DECIMAL(18,4), @issueLot INT, @issueBefore DECIMAL(18,4);
DECLARE dispensations CURSOR LOCAL FAST_FORWARD FOR
SELECT p.id,p.soPhieuXuat,p.ngayXuat,c.maItem,c.soLuongDaXuat,c.donGiaKe
FROM dbo.PhieuXuatKho p JOIN dbo.ChiTietDonThuoc c ON c.maDonThuoc = p.maDonThuoc
WHERE p.soPhieuXuat LIKE 'DEMO26-RX-%' AND c.isDeleted = 0
ORDER BY p.ngayXuat,c.id;

OPEN dispensations;
FETCH NEXT FROM dispensations INTO @issueId,@issueNo,@issueAt,@issueItem,@issueQty,@issuePrice;
WHILE @@FETCH_STATUS = 0
BEGIN
    SET @issueLot = NULL;
    SELECT TOP 1 @issueLot = id, @issueBefore = soLuongTon
    FROM dbo.TonKho WITH (UPDLOCK,HOLDLOCK)
    WHERE maKho = @central AND maItem = @issueItem AND isDeleted = 0 AND soLuongTon >= @issueQty
      AND hanSuDung >= CAST(@issueAt AS DATE) AND (soLo NOT LIKE 'DEMO26-PN-%' OR createdAt <= @issueAt)
    ORDER BY hanSuDung,id;
    IF @issueLot IS NULL
        THROW 51007, N'Thiếu tồn khả dụng tại Kho Tổng cho đơn đã cấp.', 1;

    UPDATE dbo.TonKho SET soLuongTon = @issueBefore - @issueQty, updatedAt = @issueAt,
        updatedBy = 6, version = version + 1 WHERE id = @issueLot;
    INSERT INTO dbo.ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdAt,createdBy)
    VALUES (@issueId,@issueItem,@issueLot,@issueQty,@issuePrice,@issueAt,6);
    INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,
        tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt,createdBy)
    VALUES (@central,@issueItem,@issueLot,'XUAT_DON_THUOC',-@issueQty,@issueBefore,
        @issueBefore - @issueQty,@issueAt,@issueNo,@issueAt,6);

    FETCH NEXT FROM dispensations INTO @issueId,@issueNo,@issueAt,@issueItem,@issueQty,@issuePrice;
END;
CLOSE dispensations;
DEALLOCATE dispensations;

-- Dùng cùng định mức gel demo cho siêu âm tổng quát nếu danh mục chưa có cấu hình.
IF NOT EXISTS (SELECT 1 FROM dbo.DichVuVatTuHaoPhi
               WHERE maDichVu = @dvCdhaSa AND maCoSo = 1 AND maKhoa = 4 AND maKho = @cabCls AND stage = 'RESULT')
BEGIN
    DECLARE @gelConfig INT;
    INSERT INTO dbo.DichVuVatTuHaoPhi(maDichVu,maCoSo,maKhoa,maKho,stage,rounding,version,updatedAt,updatedBy)
    VALUES (@dvCdhaSa,1,4,@cabCls,'RESULT',0,1,'2026-12-01',1);
    SET @gelConfig = SCOPE_IDENTITY();
    INSERT INTO dbo.DichVuVatTuHaoPhiDong(maCauHinh,maItem,soLuongDinhMuc,donVi,basis)
    SELECT @gelConfig,l.maItem,l.soLuongDinhMuc,l.donVi,l.basis
    FROM dbo.DichVuVatTuHaoPhi h JOIN dbo.DichVuVatTuHaoPhiDong l ON l.maCauHinh = h.id
    JOIN dbo.Item i ON i.id = l.maItem AND i.maItem = 'HC012' AND i.isDeleted = 0
    WHERE h.maDichVu = @dvCdhaThai AND h.maCoSo = 1 AND h.maKhoa = 4 AND h.maKho = @cabCls AND h.stage = 'RESULT';
    IF @@ROWCOUNT = 0
        THROW 51008, N'Thiếu định mức gel demo cho siêu âm.', 1;
END;

-- Mỗi CLS đã trả kết quả phải có chi tiết trừ lô và nhu cầu nhập bù của khoa thực hiện.
INSERT INTO dbo.TuTrucTieuHao(maChiDinhDichVu,operationKey,maDichVu,maCoSo,maKhoa,
    configVersion,triggerStage,trangThai,executedAt,createdBy,reason)
SELECT cd.id,NEWID(),cd.maDichVu,1,4,config.version,'RESULT','POSTED',cd.thoiGianTraKetQua,8,N'Dữ liệu demo tháng 12'
FROM dbo.HoaDon bill JOIN dbo.ChiDinhDichVu cd ON cd.maLuotKham = bill.maLuotKham
CROSS APPLY (
    SELECT MAX(def.version) AS version FROM dbo.DichVuVatTuHaoPhi def
    WHERE def.maDichVu = cd.maDichVu AND def.maCoSo = 1 AND def.maKhoa = 4 AND def.maKho = @cabCls AND def.stage = 'RESULT'
) config
WHERE bill.soHoaDon LIKE 'DEMO26-HD-%' AND cd.trangThai = 'DA_CO_KET_QUA' AND config.version IS NOT NULL;

INSERT INTO dbo.TuTrucTieuHaoDong(maTieuHao,maKho,maItem,soLuongDinhMuc,soLuongThucTe,donVi,basis,trangThai)
SELECT h.id,def.maKho,l.maItem,l.soLuongDinhMuc,l.soLuongDinhMuc,l.donVi,l.basis,'POSTED'
FROM dbo.TuTrucTieuHao h JOIN dbo.DichVuVatTuHaoPhi def ON def.maDichVu = h.maDichVu
    AND def.maCoSo = h.maCoSo AND def.maKhoa = h.maKhoa AND def.maKho = @cabCls
    AND def.stage = h.triggerStage AND def.version = h.configVersion
JOIN dbo.DichVuVatTuHaoPhiDong l ON l.maCauHinh = def.id
WHERE h.reason = N'Dữ liệu demo tháng 12';

DECLARE @usageId BIGINT, @usageLine BIGINT, @usageItem INT, @usageQty DECIMAL(18,4),
    @usageAt DATETIME, @usageLot INT, @usageBefore DECIMAL(18,4), @usageCost DECIMAL(18,4);
DECLARE consumptions CURSOR LOCAL FAST_FORWARD FOR
SELECT h.id,l.id,l.maItem,l.soLuongThucTe,h.executedAt
FROM dbo.TuTrucTieuHao h JOIN dbo.TuTrucTieuHaoDong l ON l.maTieuHao = h.id
WHERE h.reason = N'Dữ liệu demo tháng 12' ORDER BY h.executedAt,l.id;

OPEN consumptions;
FETCH NEXT FROM consumptions INTO @usageId,@usageLine,@usageItem,@usageQty,@usageAt;
WHILE @@FETCH_STATUS = 0
BEGIN
    SET @usageLot = NULL;
    SELECT TOP 1 @usageLot = id,@usageBefore = soLuongTon,@usageCost = giaNhap
    FROM dbo.TonKho WITH (UPDLOCK,HOLDLOCK)
    WHERE maKho = @cabCls AND maItem = @usageItem AND isDeleted = 0 AND soLuongTon >= @usageQty
      AND hanSuDung >= CAST(@usageAt AS DATE) AND (soLo NOT LIKE 'DEMO26-PN-%' OR createdAt <= @usageAt)
    ORDER BY hanSuDung,id;
    IF @usageLot IS NULL
        THROW 51009, N'Tủ trực CLS thiếu tồn khả dụng cho ca đã trả kết quả.', 1;

    UPDATE dbo.TonKho SET soLuongTon = @usageBefore - @usageQty,updatedAt = @usageAt,updatedBy = 8,
        version = version + 1 WHERE id = @usageLot;
    INSERT INTO dbo.TuTrucTieuHaoLo(maDong,maTonKho,soLuong,donGia)
    VALUES (@usageLine,@usageLot,@usageQty,@usageCost);
    INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,
        tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt,createdBy)
    VALUES (@cabCls,@usageItem,@usageLot,'TU_TRUC_TIEU_HAO',-@usageQty,@usageBefore,
        @usageBefore - @usageQty,@usageAt,CONCAT('TH-',@usageId),@usageAt,8);
    INSERT INTO dbo.TuTrucNhuCauBu(maTieuHaoDong,maCoSo,maKhoa,maKho,maItem,soLuongCoTheBu)
    VALUES (@usageLine,1,4,@cabCls,@usageItem,@usageQty);

    FETCH NEXT FROM consumptions INTO @usageId,@usageLine,@usageItem,@usageQty,@usageAt;
END;
CLOSE consumptions;
DEALLOCATE consumptions;

-- ============================================================================
-- 4. LỊCH HẸN KHÁM (2026-12-15 -> 2026-12-18)
-- ============================================================================
INSERT INTO dbo.LichHen(maBenhNhan, maCoSo, maKhoa, maBacSi, thoiGianBatDau, thoiGianKetThuc, lyDo, trangThai, nguonDat, chiPhiGiuCho, daThanhToanGiuCho, createdAt, updatedAt, createdBy, updatedBy, isDeleted, version)
SELECT bn.id, 1, a.maKhoa, a.maBS, a.bd, DATEADD(MINUTE, 30, a.bd), a.lyDo, a.st, 'TRUC_TIEP', 0, 0, SYSDATETIME(), SYSDATETIME(), 5, 5, 0, 1
FROM (VALUES
    ('BN26-0001', 1, 2, '2026-12-15 14:00:00', N'Tái khám huyết áp',          'DA_XAC_NHAN'),
    ('BN26-0004', 1, 2, '2026-12-15 15:00:00', N'Khám tai mũi họng tái khám', 'CHO_XAC_NHAN'),
    ('BN26-0005', 2, 4, '2026-12-16 08:30:00', N'Tái khám Nhi sau dùng thuốc','DA_XAC_NHAN'),
    ('BN26-0008', 3, 3, '2026-12-16 09:30:00', N'Siêu âm thai định kỳ',       'DA_XAC_NHAN'),
    ('BN26-0009', 1, 2, '2026-12-17 08:00:00', N'Kiểm tra đường huyết đói',   'DA_XAC_NHAN'),
    ('BN26-0010', 3, 3, '2026-12-18 09:00:00', N'Khám thai theo yêu cầu',     'CHO_XAC_NHAN')
) AS a(maBn, maKhoa, maBS, bd, lyDo, st)
JOIN dbo.BenhNhan bn ON bn.maBenhNhanFormat = a.maBn AND bn.isDeleted = 0
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.LichHen hen
    WHERE hen.maBenhNhan = bn.id AND hen.maBacSi = a.maBS AND hen.maCoSo = 1
      AND hen.thoiGianBatDau = a.bd AND hen.isDeleted = 0
);

-- Xác minh liên kết nghiệp vụ trước khi commit.
IF (SELECT COUNT(*) FROM dbo.HoaDon WHERE soHoaDon LIKE 'DEMO26-HD-%' AND isDeleted = 0) <> 24
    OR (SELECT COUNT(*) FROM dbo.PhieuNhapKho WHERE soPhieuNhap LIKE 'DEMO26-PN-%' AND isDeleted = 0) <> 4
    OR (SELECT COUNT(*) FROM dbo.PhieuXuatKho WHERE soPhieuXuat = 'DEMO26-PX-001' AND isDeleted = 0) <> 1
    THROW 51010, N'Số chứng từ demo chưa đầy đủ.', 1;

IF EXISTS (
    SELECT 1 FROM dbo.HoaDon h
    OUTER APPLY (
        SELECT SUM(c.donGia * c.soLuong) AS tong, SUM(c.soTienBHYT) AS bhyt, SUM(c.soTienBenhNhan) AS benhNhan
        FROM dbo.ChiTietHoaDon c WHERE c.maHoaDon = h.id AND c.isDeleted = 0
    ) c
    OUTER APPLY (SELECT SUM(p.soTien) AS daThu FROM dbo.PhieuThu p WHERE p.maHoaDon = h.id AND p.isDeleted = 0) pt
    WHERE h.soHoaDon LIKE 'DEMO26-HD-%' AND (c.tong IS NULL OR c.tong <> h.tongTien
        OR c.bhyt <> h.soTienBaoHiemChiTra OR c.benhNhan <> h.soTienBenhNhanChiTra
        OR COALESCE(pt.daThu,0) <> h.daThanhToan)
)
    THROW 51011, N'Hóa đơn, chi tiết, BHYT hoặc phiếu thu bị lệch.', 1;

IF EXISTS (
    SELECT 1 FROM dbo.HoaDon bill JOIN dbo.ChiDinhDichVu cd ON cd.maLuotKham = bill.maLuotKham
    JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu
    LEFT JOIN dbo.PhongKham p ON p.id = cd.maPhongThucHien AND p.isDeleted = 0
    LEFT JOIN dbo.TuTrucTieuHao h ON h.maChiDinhDichVu = cd.id
    WHERE bill.soHoaDon LIKE 'DEMO26-HD-%' AND (
        p.id IS NULL OR p.maKhoa <> 4 OR (cd.trangThai = 'DA_CO_KET_QUA' AND (
            h.id IS NULL OR h.maKhoa <> 4 OR h.trangThai <> 'POSTED'
            OR NOT EXISTS (SELECT 1 FROM dbo.TuTrucTieuHaoDong d WHERE d.maTieuHao = h.id)
            OR (dv.loaiDichVu = 'XET_NGHIEM' AND NOT EXISTS (
                SELECT 1 FROM dbo.ChiTietKetQuaXetNghiem kq WHERE kq.maChiDinhDichVu = cd.id AND kq.isDeleted = 0
            ))
        )) OR (cd.trangThai <> 'DA_CO_KET_QUA' AND h.id IS NOT NULL)
    )
)
    THROW 51012, N'Luồng CLS hoặc dữ liệu tiêu hao tủ trực bị lệch.', 1;

IF EXISTS (
    SELECT 1 FROM dbo.TuTrucTieuHao h JOIN dbo.TuTrucTieuHaoDong d ON d.maTieuHao = h.id
    WHERE h.reason = N'Dữ liệu demo tháng 12' AND (d.maKho <> @cabCls OR NOT EXISTS (
        SELECT 1 FROM dbo.TuTrucTieuHaoLo l JOIN dbo.TonKho t ON t.id = l.maTonKho
        WHERE l.maDong = d.id AND t.maKho = @cabCls AND t.maItem = d.maItem AND l.soLuong = d.soLuongThucTe
    ) OR NOT EXISTS (SELECT 1 FROM dbo.TuTrucNhuCauBu b WHERE b.maTieuHaoDong = d.id AND b.maKho = @cabCls))
)
    THROW 51013, N'Chi tiết lô tiêu hao hoặc nhu cầu nhập bù CLS chưa đúng.', 1;

IF EXISTS (SELECT 1 FROM dbo.TonKho WHERE isDeleted = 0 AND soLuongTon < 0)
    THROW 51014, N'Phát hiện tồn kho âm.', 1;

COMMIT TRAN;
PRINT 'OPERATIONS_SEED_SUCCESS';
