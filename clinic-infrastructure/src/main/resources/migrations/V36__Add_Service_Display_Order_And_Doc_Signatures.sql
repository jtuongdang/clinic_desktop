-- V36: Bổ sung thứ tự hiển thị danh mục dịch vụ kỹ thuật & bảng lưu ký duyệt tài liệu lâm sàng
IF COL_LENGTH(N'dbo.DanhMucDichVu', N'thuTuHienThi') IS NULL
BEGIN
    ALTER TABLE dbo.DanhMucDichVu ADD thuTuHienThi INT NULL;
END;
GO

IF OBJECT_ID(N'dbo.KyDuyetTaiLieu', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.KyDuyetTaiLieu (
        id INT IDENTITY(1,1) PRIMARY KEY,
        loaiTaiLieu VARCHAR(40) NOT NULL,
        maThamChieu VARCHAR(80) NOT NULL,
        maBenhNhan INT NULL,
        tieuDe NVARCHAR(255) NOT NULL,
        nguoiKyId INT NOT NULL,
        tenNguoiKy NVARCHAR(150) NOT NULL,
        ngayKy DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        maBamNoiDung VARCHAR(128) NOT NULL,
        trangThai VARCHAR(30) NOT NULL DEFAULT 'DA_KY_DUYET',
        ghiChu NVARCHAR(500) NULL,
        createdAt DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        createdBy INT NULL,
        isDeleted BIT NOT NULL DEFAULT 0
    );
    CREATE INDEX IX_KyDuyetTaiLieu_Ref ON dbo.KyDuyetTaiLieu(loaiTaiLieu, maThamChieu) WHERE isDeleted = 0;
END;
GO
