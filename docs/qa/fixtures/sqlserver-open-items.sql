-- Fixture cho nhóm hồi quy DB-01 trên một database QA đã chạy migration.
SET NOCOUNT ON;
SET XACT_ABORT ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;

IF DB_NAME() NOT LIKE N'clinic[_]qa[_]open[_]%'
    THROW 51000, N'Fixture chỉ chạy trên database kiểm thử clinic_qa_open_*.', 1;

BEGIN TRANSACTION;

DECLARE @Facility int, @Department int, @Room int;
SELECT TOP (1) @Facility = k.maCoSo, @Department = k.id, @Room = r.id
FROM dbo.PhongKham r
JOIN dbo.Khoa k ON k.id = r.maKhoa
WHERE k.maCoSo = 1 AND k.hoatDong = 1 AND k.isDeleted = 0
  AND r.hoatDong = 1 AND r.isDeleted = 0
ORDER BY k.id, r.id;

IF @Room IS NULL
    THROW 51001, N'Cần danh mục phòng khám từ migration để chạy hồi quy QA.', 1;

IF NOT EXISTS (SELECT 1 FROM dbo.CaTruc WHERE tenCa = N'Ca hồi quy QA' AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.LoaiCa (tenLoaiCa) VALUES (N'Loại ca kiểm thử QA');
    DECLARE @ShiftType int = SCOPE_IDENTITY();
    INSERT INTO dbo.CaTruc (maLoaiCa, tenCa, gioBatDau, gioKetThuc)
    VALUES (@ShiftType, N'Ca hồi quy QA', '07:30:00', '17:00:00');
END;

IF NOT EXISTS (SELECT 1 FROM dbo.BenhNhan WHERE maBenhNhanFormat = 'QA-OPEN-BASE')
BEGIN
    INSERT INTO dbo.BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, diaChi)
    VALUES ('QA-OPEN-BASE', N'Hồ sơ', N'Hồi quy QA', '1990-01-01', 'F', N'Địa chỉ tổng hợp QA');
    DECLARE @Patient int = SCOPE_IDENTITY();
    INSERT INTO dbo.BenhNhanCoSo (maBenhNhan, maCoSo) VALUES (@Patient, @Facility);
    INSERT INTO dbo.BaoHiem (maBenhNhan, soBaoHiem, ngayBatDau, ngayHetHan, mucHuong)
    VALUES (@Patient, 'QAOPEN000001', DATEADD(day, -30, CAST(GETDATE() AS date)),
        DATEADD(day, 30, CAST(GETDATE() AS date)), 80);
    INSERT INTO dbo.LuotKham (maBenhNhan, maCoSo, maKhoa, maPhongKham, trangThai, lyDoKham)
    VALUES (@Patient, @Facility, @Department, @Room, 'CHO_KHAM', N'Lượt khám tổng hợp cho DB-01');
END;

COMMIT TRANSACTION;
SELECT DB_NAME() AS qa_database, @Facility AS fixture_facility, @Department AS fixture_department, @Room AS fixture_room;
