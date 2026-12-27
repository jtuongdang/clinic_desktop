-- Dữ liệu THỬ hàng đợi Khám Bệnh. SQL Server.
-- Chạy trên bản sao UAT/TEST. Mặc định chỉ xem trước, không ghi bảng nghiệp vụ.
-- Đổi @ChoPhepGhi = 1 để ghi sau khi kiểm tra kết quả xem trước.
-- Nếu chủ động dùng clinicDb, sao lưu trước và bật thêm @ChoPhepClinicDb.
-- Không tạo hồ sơ bệnh án, đơn thuốc, hóa đơn hoặc giao dịch kho.
SET NOCOUNT ON;
SET XACT_ABORT ON;
DECLARE @ChoPhepGhi bit = 0;
DECLARE @ChoPhepClinicDb bit = 0;
DECLARE @TuNgay date = '20261201';
DECLARE @BayGioVN datetime2 = CAST(SYSUTCDATETIME() AT TIME ZONE 'UTC'
    AT TIME ZONE 'SE Asia Standard Time' AS datetime2);
DECLARE @HomNay date = CAST(@BayGioVN AS date);
IF @TuNgay > @HomNay OR DATEDIFF(day, @TuNgay, @HomNay) > 31
    THROW 51100, N'Khoảng ngày phải nằm trong 32 ngày gần nhất.', 1;
IF @ChoPhepGhi = 1 AND DB_NAME() NOT IN (N'clinicDb_UAT', N'clinicDb_Test')
    AND NOT (DB_NAME() = N'clinicDb' AND @ChoPhepClinicDb = 1)
    THROW 51101, N'Chọn clinicDb_UAT hoặc clinicDb_Test. Với clinicDb, cần bật riêng @ChoPhepClinicDb.', 1;

BEGIN TRY
    BEGIN TRAN;
    DECLARE @LockResult int;
    EXEC @LockResult = sys.sp_getapplock @Resource = N'UAT:exam-queue-gaps',
        @LockMode = 'Exclusive', @LockOwner = 'Transaction', @LockTimeout = 5000;
    IF @LockResult < 0 THROW 51102, N'Không lấy được khóa nạp dữ liệu thử.', 1;

    -- Chỉ chọn khoa, phòng và bác sĩ đang hoạt động, cùng cơ sở.
    DECLARE @Khoa TABLE (
        maCoSo int NOT NULL, maKhoa int PRIMARY KEY, tenKhoa nvarchar(255),
        maPhong int NOT NULL, maBacSi int NOT NULL
    );
    INSERT @Khoa
    SELECT k.maCoSo, k.id, k.tenKhoa, p.id, bs.id
    FROM dbo.Khoa k
    JOIN dbo.CoSo cs ON cs.id = k.maCoSo AND cs.isDeleted = 0 AND cs.hoatDong = 1
    CROSS APPLY (
        SELECT TOP (1) p1.id FROM dbo.PhongKham p1
        WHERE p1.maKhoa = k.id AND p1.isDeleted = 0 AND p1.hoatDong = 1 ORDER BY p1.id
    ) p
    CROSS APPLY (
        SELECT TOP (1) nv.id FROM dbo.NhanVienKhoa nk
        JOIN dbo.NhanVien nv ON nv.id = nk.maNhanVien AND nv.isDeleted = 0 AND nv.hoatDong = 1
        JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
        JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro AND vt.isDeleted = 0 AND vt.tenVaiTro = 'DOCTOR'
        WHERE nk.maKhoa = k.id AND nk.isDeleted = 0 AND EXISTS (
            SELECT 1 FROM dbo.PhanQuyenCoSo pq WHERE pq.maNhanVien = nv.id
                AND pq.maCoSo = k.maCoSo AND pq.isDeleted = 0)
        ORDER BY nv.id
    ) bs
    WHERE k.isDeleted = 0 AND k.hoatDong = 1;

    DECLARE @Plan TABLE (
        maCoSo int NOT NULL, maKhoa int NOT NULL, maPhong int NOT NULL, maBacSi int NOT NULL,
        ngay date NOT NULL, slot int NOT NULL, trangThai varchar(50) NOT NULL,
        maMau varchar(50) NOT NULL PRIMARY KEY, tiepNhan datetime2 NOT NULL
    );
    ;WITH Ngay AS (
        SELECT @TuNgay AS d
        UNION ALL SELECT DATEADD(day, 1, d) FROM Ngay WHERE d < @HomNay
    ), TrangThai AS (
        SELECT 1 AS slot, 'CHO_KHAM' AS tt
        UNION ALL SELECT 2, 'DANG_KHAM'
        UNION ALL SELECT 3, 'HOAN_THANH'
    )
    INSERT @Plan
    SELECT k.maCoSo, k.maKhoa, k.maPhong, k.maBacSi, n.d, t.slot, t.tt,
        CONCAT('TEST19-', CONVERT(char(8), n.d, 112), '-', k.maKhoa, '-', t.slot),
        CASE WHEN n.d = @HomNay THEN
            DATEADD(second, (DATEDIFF(second, CAST(n.d AS datetime2), @BayGioVN) / 4) * t.slot, CAST(n.d AS datetime2))
        ELSE DATEADD(minute, 30 * t.slot, DATEADD(hour, 8, CAST(n.d AS datetime2))) END
    FROM Ngay n CROSS JOIN @Khoa k CROSS JOIN TrangThai t
    WHERE (n.d = @HomNay OR t.slot = 3)
      AND NOT EXISTS (
        SELECT 1 FROM dbo.LuotKham lk
        WHERE lk.maCoSo = k.maCoSo AND lk.maKhoa = k.maKhoa AND lk.ngayKham = n.d
          AND lk.isDeleted = 0 AND lk.trangThai = t.tt
      )
      AND (n.d = @HomNay OR NOT EXISTS (
        SELECT 1 FROM dbo.LuotKham lk WHERE lk.maCoSo = k.maCoSo
            AND lk.maKhoa = k.maKhoa AND lk.ngayKham = n.d AND lk.isDeleted = 0
      ))
    OPTION (MAXRECURSION 32);

    SELECT DB_NAME() AS databaseName, @TuNgay AS tuNgay, @HomNay AS denNgay, @ChoPhepGhi AS ghiDuLieu;
    SELECT p.maCoSo, p.maKhoa, k.tenKhoa, p.ngay, p.trangThai, COUNT(*) AS soLuotCanThem
    FROM @Plan p JOIN @Khoa k ON k.maKhoa = p.maKhoa
    GROUP BY p.maCoSo, p.maKhoa, k.tenKhoa, p.ngay, p.trangThai
    ORDER BY p.ngay, p.maCoSo, p.maKhoa, p.trangThai;
    SELECT k.maCoSo, k.id AS maKhoa, k.tenKhoa AS khoaChuaCoPhongHoacBacSi
    FROM dbo.Khoa k JOIN dbo.CoSo cs ON cs.id = k.maCoSo AND cs.isDeleted = 0 AND cs.hoatDong = 1
    WHERE k.isDeleted = 0 AND k.hoatDong = 1 AND NOT EXISTS (SELECT 1 FROM @Khoa x WHERE x.maKhoa = k.id);

    IF @ChoPhepGhi = 0
    BEGIN
        ROLLBACK;
        RETURN;
    END;
    IF EXISTS (SELECT 1 FROM @Plan p JOIN dbo.BenhNhan bn ON bn.maBenhNhanFormat = p.maMau)
        THROW 51103, N'Mã bệnh nhân thử đã tồn tại. Kiểm tra dữ liệu trước khi nạp.', 1;

    INSERT dbo.BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, diaChi, createdAt)
    SELECT maMau, N'DỮ LIỆU THỬ', CONCAT(N'Mẫu ', maKhoa, N' ', slot),
        DATEFROMPARTS(1990 + slot, 1, 15), CASE WHEN slot = 2 THEN 'M' ELSE 'F' END,
        N'Kiểm thử UAT', tiepNhan FROM @Plan;
    INSERT dbo.BenhNhanCoSo (maBenhNhan, maCoSo, ngayDangKy, createdAt)
    SELECT bn.id, p.maCoSo, p.tiepNhan, p.tiepNhan FROM @Plan p
    JOIN dbo.BenhNhan bn ON bn.maBenhNhanFormat = p.maMau;
    INSERT dbo.BaoHiem (maBenhNhan, loaiBaoHiem, soBaoHiem, ngayBatDau, ngayHetHan, mucHuong, createdAt)
    SELECT bn.id, 'BHYT', CONCAT('TEST', LEFT(CONVERT(varchar(64), HASHBYTES('SHA2_256', p.maMau), 2), 16)),
        @TuNgay, DATEADD(year, 1, @HomNay), 80, p.tiepNhan
    FROM @Plan p JOIN dbo.BenhNhan bn ON bn.maBenhNhanFormat = p.maMau WHERE p.slot <> 2;

    ;WITH QueueNumbers AS (
        SELECT p.*, ROW_NUMBER() OVER (PARTITION BY p.maPhong, p.ngay ORDER BY p.slot) AS rn
        FROM @Plan p
    )
    INSERT dbo.LuotKham (maBenhNhan, maBacSi, maCoSo, maKhoa, maPhongKham, hinhThucDieuTri,
        trangThai, soThuTu, soThuTuDisplay, ngayKham, thoiGianTiepNhan,
        thoiGianBatDauKham, thoiGianKetThucKham, lyDoKham, doiTuongKham, createdAt)
    SELECT bn.id, CASE WHEN p.slot = 1 THEN NULL ELSE p.maBacSi END,
        p.maCoSo, p.maKhoa, p.maPhong, 'NGOAI_TRU', p.trangThai,
        q.soHienTai + p.rn, CASE WHEN q.soHienTai + p.rn < 1000
            THEN RIGHT('000' + CONVERT(varchar(20), q.soHienTai + p.rn), 3)
            ELSE CONVERT(varchar(20), q.soHienTai + p.rn) END,
        p.ngay, p.tiepNhan, CASE WHEN p.slot > 1 THEN p.tiepNhan END,
        CASE WHEN p.slot = 3 THEN p.tiepNhan END,
        N'Dữ liệu kiểm thử bộ lọc khoa', CASE WHEN p.slot = 2 THEN 'THU_PHI' ELSE 'BHYT' END, p.tiepNhan
    FROM QueueNumbers p JOIN dbo.BenhNhan bn ON bn.maBenhNhanFormat = p.maMau
    CROSS APPLY (
        SELECT ISNULL(MAX(lk.soThuTu), 0) AS soHienTai FROM dbo.LuotKham lk WITH (UPDLOCK, HOLDLOCK)
        WHERE lk.maPhongKham = p.maPhong AND lk.ngayKham = p.ngay
    ) q;

    SELECT COUNT(*) AS soLuotDaThem FROM @Plan;
    COMMIT;
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK;
    THROW;
END CATCH;
