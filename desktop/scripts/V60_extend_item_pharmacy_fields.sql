-- ============================================================================
-- V60: Mở rộng cột nghiệp vụ dược & vật tư trên bảng dbo.Item
-- An toàn chạy lại nhiều lần (idempotent) trên clinicDb / clinicDb_Demo.
-- ============================================================================

IF COL_LENGTH('dbo.Item', 'maThuocBHYT') IS NULL
    ALTER TABLE dbo.Item ADD maThuocBHYT NVARCHAR(100) NULL;

IF COL_LENGTH('dbo.Item', 'donViSuDung') IS NULL
    ALTER TABLE dbo.Item ADD donViSuDung NVARCHAR(50) NULL;

IF COL_LENGTH('dbo.Item', 'maHoatChat') IS NULL
    ALTER TABLE dbo.Item ADD maHoatChat NVARCHAR(100) NULL;

IF COL_LENGTH('dbo.Item', 'duongDung') IS NULL
    ALTER TABLE dbo.Item ADD duongDung NVARCHAR(100) NULL;

IF COL_LENGTH('dbo.Item', 'bietDuoc') IS NULL
    ALTER TABLE dbo.Item ADD bietDuoc NVARCHAR(255) NULL;

IF COL_LENGTH('dbo.Item', 'maVach') IS NULL
    ALTER TABLE dbo.Item ADD maVach NVARCHAR(100) NULL;

IF COL_LENGTH('dbo.Item', 'maATC') IS NULL
    ALTER TABLE dbo.Item ADD maATC NVARCHAR(50) NULL;

IF COL_LENGTH('dbo.Item', 'maDuocQuocGia') IS NULL
    ALTER TABLE dbo.Item ADD maDuocQuocGia NVARCHAR(100) NULL;

IF COL_LENGTH('dbo.Item', 'vatMua') IS NULL
    ALTER TABLE dbo.Item ADD vatMua DECIMAL(5,2) NOT NULL CONSTRAINT DF_Item_vatMua DEFAULT (0);

IF COL_LENGTH('dbo.Item', 'canhBaoHSD') IS NULL
    ALTER TABLE dbo.Item ADD canhBaoHSD INT NOT NULL CONSTRAINT DF_Item_canhBaoHSD DEFAULT (0);

IF COL_LENGTH('dbo.Item', 'laKhangSinh') IS NULL
    ALTER TABLE dbo.Item ADD laKhangSinh BIT NOT NULL CONSTRAINT DF_Item_laKhangSinh DEFAULT (0);

IF COL_LENGTH('dbo.Item', 'laThuocTanDuoc') IS NULL
    ALTER TABLE dbo.Item ADD laThuocTanDuoc BIT NOT NULL CONSTRAINT DF_Item_laThuocTanDuoc DEFAULT (0);

IF COL_LENGTH('dbo.Item', 'laThuocKeDon') IS NULL
    ALTER TABLE dbo.Item ADD laThuocKeDon BIT NOT NULL CONSTRAINT DF_Item_laThuocKeDon DEFAULT (0);

IF COL_LENGTH('dbo.Item', 'laViThuocYHCT') IS NULL
    ALTER TABLE dbo.Item ADD laViThuocYHCT BIT NOT NULL CONSTRAINT DF_Item_laViThuocYHCT DEFAULT (0);

IF COL_LENGTH('dbo.Item', 'laChePhamYHCT') IS NULL
    ALTER TABLE dbo.Item ADD laChePhamYHCT BIT NOT NULL CONSTRAINT DF_Item_laChePhamYHCT DEFAULT (0);
