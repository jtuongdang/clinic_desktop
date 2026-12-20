-- Dữ liệu THỬ Nhân sự / Chấm công cho SQL Server.
-- Mặc định xem trước. Chỉ bật ghi trên dữ liệu kiểm thử.
-- clinicDb cần bật riêng @ChoPhepClinicDb sau khi sao lưu.
SET NOCOUNT ON;
SET XACT_ABORT ON;
DECLARE @ChoPhepGhi bit = 0;
DECLARE @ChoPhepClinicDb bit = 0;
-- Bật thêm nếu muốn tạo chấm công giả cho lịch CÓ SẴN nhưng chưa có chấm công.
DECLARE @BoSungChamCongChoLichCoSan bit = 0;
DECLARE @TuNgay date = '20261201';
DECLARE @BayGioVN datetime2 = CAST(SYSUTCDATETIME() AT TIME ZONE 'UTC'
    AT TIME ZONE 'SE Asia Standard Time' AS datetime2);
DECLARE @HomNay date = CAST(@BayGioVN AS date);
IF @TuNgay > @HomNay OR DATEDIFF(day, @TuNgay, @HomNay) > 31
    THROW 51110, N'Khoảng ngày phải nằm trong 32 ngày gần nhất.', 1;
IF @ChoPhepGhi = 1 AND DB_NAME() NOT IN (N'clinicDb_UAT', N'clinicDb_Test')
    AND NOT (DB_NAME() = N'clinicDb' AND @ChoPhepClinicDb = 1)
    THROW 51111, N'Chọn database kiểm thử trước khi ghi.', 1;

BEGIN TRY
    BEGIN TRAN;
    DECLARE @LockResult int;
    EXEC @LockResult = sys.sp_getapplock @Resource = N'UAT:hr-attendance-gaps',
        @LockMode = 'Exclusive', @LockOwner = 'Transaction', @LockTimeout = 5000;
    IF @LockResult < 0 THROW 51112, N'Không lấy được khóa nạp dữ liệu thử.', 1;

    -- Dùng một phân công đang hoạt động cho mỗi nhân viên.
    -- Chọn ca ban ngày để không tạo ca qua đêm giả.
    DECLARE @Ca int, @GioBatDau time(0), @GioKetThuc time(0);
    SELECT TOP (1) @Ca = id, @GioBatDau = gioBatDau, @GioKetThuc = gioKetThuc
    FROM dbo.CaTruc WHERE isDeleted = 0 AND hoatDong = 1 AND gioKetThuc > gioBatDau
    ORDER BY CASE WHEN tenCa = N'Ca hành chính' THEN 0 ELSE 1 END, id;
    IF @Ca IS NULL THROW 51113, N'Không có ca ban ngày đang hoạt động.', 1;
    DECLARE @Staff TABLE (maNhanVien int PRIMARY KEY, maCoSo int, maKhoa int);
    ;WITH Assignments AS (
        SELECT nv.id AS maNhanVien, k.maCoSo, k.id AS maKhoa,
            ROW_NUMBER() OVER (PARTITION BY nv.id ORDER BY k.maCoSo, k.id) AS rn
        FROM dbo.NhanVien nv
        JOIN dbo.NhanVienKhoa nk ON nk.maNhanVien = nv.id AND nk.isDeleted = 0
        JOIN dbo.Khoa k ON k.id = nk.maKhoa AND k.isDeleted = 0 AND k.hoatDong = 1
        JOIN dbo.CoSo cs ON cs.id = k.maCoSo AND cs.isDeleted = 0 AND cs.hoatDong = 1
        WHERE nv.isDeleted = 0 AND nv.hoatDong = 1 AND EXISTS (
            SELECT 1 FROM dbo.PhanQuyenCoSo pq WHERE pq.maNhanVien = nv.id
                AND pq.maCoSo = k.maCoSo AND pq.isDeleted = 0)
    )
    INSERT @Staff SELECT maNhanVien, maCoSo, maKhoa FROM Assignments WHERE rn = 1;

    DECLARE @Plan TABLE (
        maNhanVien int, maCoSo int, maKhoa int, ngay date,
        batDau datetime2, ketThuc datetime2, mau int,
        PRIMARY KEY (maNhanVien, ngay)
    );
    ;WITH Days AS (
        SELECT @TuNgay AS d
        UNION ALL SELECT DATEADD(day, 1, d) FROM Days WHERE d < @HomNay
    )
    INSERT @Plan
    SELECT s.maNhanVien, s.maCoSo, s.maKhoa, d.d,
        DATEADD(second, DATEDIFF(second, CAST('00:00:00' AS time), @GioBatDau), CAST(d.d AS datetime2)),
        DATEADD(second, DATEDIFF(second, CAST('00:00:00' AS time), @GioKetThuc), CAST(d.d AS datetime2)),
        (s.maNhanVien + DATEDIFF(day, '20000101', d.d)) % 7
    FROM @Staff s CROSS JOIN Days d
    WHERE DATEDIFF(day, '19000101', d.d) % 7 <> 6 -- bỏ Chủ nhật
      AND NOT EXISTS (SELECT 1 FROM dbo.LichLamViec l WITH (UPDLOCK, HOLDLOCK)
          WHERE l.maNhanVien = s.maNhanVien AND l.ngayLamViec = d.d AND l.isDeleted = 0)
      -- Giữ nguyên kỳ đã chốt hoặc đã có bảng lương của nhân viên.
      AND NOT EXISTS (SELECT 1 FROM dbo.KyLuong ky
          WHERE ky.isDeleted = 0 AND d.d BETWEEN ky.tuNgay AND ky.denNgay
            AND (ky.daChot = 1 OR EXISTS (SELECT 1 FROM dbo.BangLuong bl
                WHERE bl.maKyLuong = ky.id AND bl.maNhanVien = s.maNhanVien AND bl.isDeleted = 0)))
    OPTION (MAXRECURSION 32);

    DECLARE @LichCoSan TABLE (
        id int PRIMARY KEY, batDau datetime2, ketThuc datetime2, mau int
    );
    IF @BoSungChamCongChoLichCoSan = 1
    BEGIN
        INSERT @LichCoSan
        SELECT l.id,
            DATEADD(second, DATEDIFF(second, CAST('00:00:00' AS time), ca.gioBatDau), CAST(l.ngayLamViec AS datetime2)),
            DATEADD(second, DATEDIFF(second, CAST('00:00:00' AS time), ca.gioKetThuc), CAST(l.ngayLamViec AS datetime2)),
            (l.maNhanVien + DATEDIFF(day, '20000101', l.ngayLamViec)) % 7
        FROM dbo.LichLamViec l
        JOIN dbo.CaTruc ca ON ca.id = l.maCaTruc AND ca.isDeleted = 0 AND ca.gioKetThuc > ca.gioBatDau
        WHERE l.isDeleted = 0 AND l.ngayLamViec >= @TuNgay AND l.ngayLamViec < @HomNay
          AND l.trangThai IN ('CHUA_DIEM_DANH', 'DA_DIEM_DANH', 'LAM_VIEC')
          AND NOT EXISTS (SELECT 1 FROM dbo.ChamCong cc WITH (UPDLOCK, HOLDLOCK) WHERE cc.maLichLamViec = l.id AND cc.isDeleted = 0)
          AND NOT EXISTS (SELECT 1 FROM dbo.KyLuong ky
              WHERE ky.isDeleted = 0 AND l.ngayLamViec BETWEEN ky.tuNgay AND ky.denNgay
                AND (ky.daChot = 1 OR EXISTS (SELECT 1 FROM dbo.BangLuong bl
                    WHERE bl.maKyLuong = ky.id AND bl.maNhanVien = l.maNhanVien AND bl.isDeleted = 0)));
    END;

    SELECT DB_NAME() AS databaseName, @TuNgay AS tuNgay, @HomNay AS denNgay, @ChoPhepGhi AS ghiDuLieu;
    SELECT maCoSo, maKhoa, ngay, COUNT(*) AS soLichCanThem
    FROM @Plan GROUP BY maCoSo, maKhoa, ngay ORDER BY ngay, maCoSo, maKhoa;

    SELECT COUNT(*) AS soChamCongThieuChoLichCoSan FROM @LichCoSan;

    IF @ChoPhepGhi = 0
    BEGIN
        ROLLBACK;
        RETURN;
    END;

    DECLARE @Moi TABLE (id int PRIMARY KEY, maNhanVien int, ngay date);
    INSERT dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, maKhoa, ngayLamViec,
        trangThai, nguonLich, ghiChu)
    OUTPUT inserted.id, inserted.maNhanVien, inserted.ngayLamViec INTO @Moi
    SELECT p.maNhanVien, @Ca, p.maCoSo, p.maKhoa, p.ngay,
        CASE WHEN p.ngay < @HomNay OR (p.mau <> 0 AND DATEADD(minute, CASE WHEN p.mau IN (1, 3) THEN 15 ELSE 0 END, p.batDau) <= @BayGioVN)
            THEN 'DA_DIEM_DANH' ELSE 'CHUA_DIEM_DANH' END,
        'PHAT_SINH_THU_CONG', N'UAT_ATTENDANCE_GAP'
    FROM @Plan p;

    ;WITH Times AS (
        SELECT m.id, p.*,
            DATEADD(minute, CASE WHEN p.mau IN (1, 3) THEN 15 ELSE 0 END, p.batDau) AS gioVao,
            DATEADD(minute, CASE WHEN p.mau IN (2, 3) THEN -20 ELSE 0 END, p.ketThuc) AS gioRa
        FROM @Moi m JOIN @Plan p ON p.maNhanVien = m.maNhanVien AND p.ngay = m.ngay
    ), Ready AS (
        SELECT *, CASE WHEN ngay < @HomNay AND mau <> 4 THEN 1
                       WHEN ngay = @HomNay AND gioRa <= @BayGioVN AND mau <> 4 THEN 1 ELSE 0 END AS daRa
        FROM Times
        WHERE (ngay < @HomNay OR (mau <> 0 AND gioVao <= @BayGioVN))
    )
    INSERT dbo.ChamCong (maLichLamViec, thoiGianCheckIn, thoiGianCheckOut, trangThai,
        soGioLam, soGioDiMuon, soGioVeSom)
    SELECT id, gioVao, CASE WHEN daRa = 1 THEN gioRa END,
        CASE WHEN daRa = 0 AND ketThuc > @BayGioVN THEN
                 CASE WHEN mau IN (1, 3) THEN 'DI_MUON' ELSE 'DUNG_GIO' END
             WHEN daRa = 0 THEN 'THIEU_CHECK_OUT'
             WHEN mau = 3 THEN 'DI_MUON_VE_SOM' WHEN mau = 1 THEN 'DI_MUON'
             WHEN mau = 2 THEN 'VE_SOM' ELSE 'DUNG_GIO' END,
        CASE WHEN daRa = 1 THEN CAST(DATEDIFF(second, gioVao, gioRa) / 3600.0 AS decimal(5,2)) ELSE 0 END,
        CAST(DATEDIFF(second, batDau, gioVao) / 3600.0 AS decimal(5,2)),
        CASE WHEN daRa = 1 THEN CAST(DATEDIFF(second, gioRa, ketThuc) / 3600.0 AS decimal(5,2)) ELSE 0 END
    FROM Ready WHERE gioVao < ketThuc AND gioRa >= gioVao;

    ;WITH Times AS (
        SELECT id, batDau, ketThuc, mau,
            DATEADD(minute, CASE WHEN mau IN (1, 3) THEN 15 ELSE 0 END, batDau) AS gioVao,
            DATEADD(minute, CASE WHEN mau IN (2, 3) THEN -20 ELSE 0 END, ketThuc) AS gioRa
        FROM @LichCoSan
    )
    INSERT dbo.ChamCong (maLichLamViec, thoiGianCheckIn, thoiGianCheckOut, trangThai,
        soGioLam, soGioDiMuon, soGioVeSom)
    SELECT id, gioVao, CASE WHEN mau <> 4 THEN gioRa END,
        CASE WHEN mau = 4 THEN 'THIEU_CHECK_OUT' WHEN mau = 3 THEN 'DI_MUON_VE_SOM'
             WHEN mau = 1 THEN 'DI_MUON' WHEN mau = 2 THEN 'VE_SOM' ELSE 'DUNG_GIO' END,
        CASE WHEN mau <> 4 THEN CAST(DATEDIFF(second, gioVao, gioRa) / 3600.0 AS decimal(5,2)) ELSE 0 END,
        CAST(DATEDIFF(second, batDau, gioVao) / 3600.0 AS decimal(5,2)),
        CASE WHEN mau IN (2, 3) THEN CAST(DATEDIFF(second, gioRa, ketThuc) / 3600.0 AS decimal(5,2)) ELSE 0 END
    FROM Times WHERE gioVao < ketThuc AND gioRa >= gioVao;

    SELECT (SELECT COUNT(*) FROM @Moi) AS soLichDaThem,
        (SELECT COUNT(*) FROM dbo.ChamCong cc WHERE cc.isDeleted = 0 AND
            (EXISTS (SELECT 1 FROM @Moi m WHERE m.id = cc.maLichLamViec)
             OR EXISTS (SELECT 1 FROM @LichCoSan l WHERE l.id = cc.maLichLamViec))) AS soChamCongDaThem;
    COMMIT;
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK;
    THROW;
END CATCH;
