IF OBJECT_ID(N'dbo.DonDatHang', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.DonDatHang (
    id INT IDENTITY(1,1) PRIMARY KEY,
    soDonDatHang NVARCHAR(50) NOT NULL,
    maNhaCungCap INT NOT NULL REFERENCES dbo.NhaCungCap(id),
    ngayDat DATETIME2 NOT NULL,
    tongTien DECIMAL(18,2) NOT NULL CHECK(tongTien >= 0),
    trangThai VARCHAR(30) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
    );
END;
GO

IF OBJECT_ID(N'dbo.ChiTietDonDatHang', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ChiTietDonDatHang (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maDonDatHang INT NOT NULL REFERENCES dbo.DonDatHang(id),
    maItem INT NOT NULL REFERENCES dbo.Item(id),
    soLuongDat DECIMAL(18,4) NOT NULL CHECK(soLuongDat > 0),
    soLuongDaNhan DECIMAL(18,4) NOT NULL,
    CONSTRAINT CK_ChiTietDonDatHang_SoLuongDaNhan CHECK(soLuongDaNhan >= 0 AND soLuongDaNhan <= soLuongDat),
    donGia DECIMAL(18,2) NOT NULL CHECK(donGia >= 0),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
    );
END;
GO

IF OBJECT_ID(N'dbo.KiemKe', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.KiemKe (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maKho INT NOT NULL REFERENCES dbo.Kho(id),
    ngayKiemKe DATETIME2 NOT NULL,
    trangThai VARCHAR(30) NOT NULL,
    ghiChu NVARCHAR(1000) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
    );
END;
GO

IF OBJECT_ID(N'dbo.KiemKeDem', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.KiemKeDem (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maKiemKe INT NOT NULL REFERENCES dbo.KiemKe(id),
    maTonKho INT NOT NULL REFERENCES dbo.TonKho(id),
    soLuongSoSach DECIMAL(18,4) NOT NULL CHECK(soLuongSoSach >= 0),
    soLuongThucTe DECIMAL(18,4) NOT NULL CHECK(soLuongThucTe >= 0),
    chenhLech DECIMAL(18,4) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.DonDatHang') AND name=N'UX_DonDatHang_So')
    CREATE UNIQUE INDEX UX_DonDatHang_So ON dbo.DonDatHang(soDonDatHang) WHERE isDeleted=0;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.ChiTietDonDatHang') AND name=N'IX_ChiTietDonDatHang_Parent')
    CREATE INDEX IX_ChiTietDonDatHang_Parent ON dbo.ChiTietDonDatHang(maDonDatHang);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.KiemKeDem') AND name=N'UX_KiemKeDem_Lo')
    CREATE UNIQUE INDEX UX_KiemKeDem_Lo ON dbo.KiemKeDem(maKiemKe,maTonKho) WHERE isDeleted=0;
GO
