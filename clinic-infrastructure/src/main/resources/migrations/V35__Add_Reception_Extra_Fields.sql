-- Bổ sung trường ghi chú tiếp đón, ưu tiên tiếp đón và trạng thái xác thực trên dbo.LuotKham
IF COL_LENGTH(N'dbo.LuotKham', N'ghiChuTiepDon') IS NULL
BEGIN
    ALTER TABLE dbo.LuotKham ADD ghiChuTiepDon NVARCHAR(500) NULL;
END;

IF COL_LENGTH(N'dbo.LuotKham', N'uuTienTiepDon') IS NULL
BEGIN
    ALTER TABLE dbo.LuotKham ADD uuTienTiepDon BIT NOT NULL CONSTRAINT DF_LuotKham_UuTienTiepDon DEFAULT 0;
END;

IF COL_LENGTH(N'dbo.LuotKham', N'xacThucTrangThai') IS NULL
BEGIN
    ALTER TABLE dbo.LuotKham ADD xacThucTrangThai NVARCHAR(60) NULL;
END;

IF COL_LENGTH(N'dbo.LuotKham', N'xacThucGhiChu') IS NULL
BEGIN
    ALTER TABLE dbo.LuotKham ADD xacThucGhiChu NVARCHAR(255) NULL;
END;
