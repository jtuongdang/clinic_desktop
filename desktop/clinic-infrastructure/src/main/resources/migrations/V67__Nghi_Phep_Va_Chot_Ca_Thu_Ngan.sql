-- Đơn nghỉ phép: có duyệt, dùng để khóa khung giờ đặt lịch và ghi chấm công.
IF OBJECT_ID(N'dbo.NghiPhep', N'U') IS NULL
CREATE TABLE dbo.NghiPhep (
    id INT IDENTITY(1,1) CONSTRAINT PK_NghiPhep PRIMARY KEY,
    maNhanVien INT NOT NULL,
    maCoSo INT NOT NULL,
    loaiNghiPhep VARCHAR(20) NOT NULL,
    tuNgay DATE NOT NULL,
    denNgay DATE NOT NULL,
    lyDo NVARCHAR(500) NOT NULL,
    trangThai VARCHAR(20) NOT NULL CONSTRAINT DF_NghiPhep_TrangThai DEFAULT 'CHO_DUYET',
    nguoiDuyet INT NULL,
    duyetLuc DATETIME2 NULL,
    ghiChuDuyet NVARCHAR(500) NULL,
    createdAt DATETIME2 NOT NULL CONSTRAINT DF_NghiPhep_CreatedAt DEFAULT SYSDATETIME(),
    createdBy INT NOT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL CONSTRAINT DF_NghiPhep_IsDeleted DEFAULT 0,
    CONSTRAINT FK_NghiPhep_NhanVien FOREIGN KEY (maNhanVien) REFERENCES dbo.NhanVien(id),
    CONSTRAINT FK_NghiPhep_CoSo FOREIGN KEY (maCoSo) REFERENCES dbo.CoSo(id),
    CONSTRAINT FK_NghiPhep_NguoiDuyet FOREIGN KEY (nguoiDuyet) REFERENCES dbo.NhanVien(id),
    CONSTRAINT CK_NghiPhep_Ngay CHECK (denNgay >= tuNgay),
    CONSTRAINT CK_NghiPhep_Loai CHECK (loaiNghiPhep IN ('PHEP_NAM', 'PHEP_BENH', 'PHEP_RIENG', 'KHONG_LUONG')),
    CONSTRAINT CK_NghiPhep_TrangThai CHECK (trangThai IN ('CHO_DUYET', 'DA_DUYET', 'TU_CHOI', 'HUY'))
);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.NghiPhep') AND name = N'IX_NghiPhep_NhanVien_Ngay')
    CREATE NONCLUSTERED INDEX IX_NghiPhep_NhanVien_Ngay
    ON dbo.NghiPhep(maNhanVien, tuNgay, denNgay)
    INCLUDE(trangThai, maCoSo)
    WHERE isDeleted = 0;
GO

-- Biên bản chốt ca. Phiếu thu là chứng từ bất biến nên không bật cờ trên phiếu mà ghi liên kết riêng.
IF OBJECT_ID(N'dbo.ChotCaThuNgan', N'U') IS NULL
CREATE TABLE dbo.ChotCaThuNgan (
    id INT IDENTITY(1,1) CONSTRAINT PK_ChotCaThuNgan PRIMARY KEY,
    maCoSo INT NOT NULL,
    maNhanVien INT NOT NULL,
    ngayThu DATE NOT NULL,
    soPhieuThu INT NOT NULL,
    soPhieuHoan INT NOT NULL,
    tienMatThu DECIMAL(18,2) NOT NULL,
    khongTienMatThu DECIMAL(18,2) NOT NULL,
    tienMatHoan DECIMAL(18,2) NOT NULL,
    khongTienMatHoan DECIMAL(18,2) NOT NULL,
    tienMatThucDem DECIMAL(18,2) NOT NULL,
    chenhLech AS (tienMatThucDem - (tienMatThu - tienMatHoan)),
    ghiChu NVARCHAR(500) NULL,
    createdAt DATETIME2 NOT NULL CONSTRAINT DF_ChotCaThuNgan_CreatedAt DEFAULT SYSDATETIME(),
    CONSTRAINT FK_ChotCaThuNgan_CoSo FOREIGN KEY (maCoSo) REFERENCES dbo.CoSo(id),
    CONSTRAINT FK_ChotCaThuNgan_NhanVien FOREIGN KEY (maNhanVien) REFERENCES dbo.NhanVien(id),
    CONSTRAINT CK_ChotCaThuNgan_ThucDem CHECK (tienMatThucDem >= 0),
    CONSTRAINT CK_ChotCaThuNgan_LyDoLech CHECK (tienMatThucDem = tienMatThu - tienMatHoan OR LEN(LTRIM(RTRIM(ISNULL(ghiChu, N'')))) > 0)
);
GO

-- Khóa chính theo phiếu bảo đảm mỗi phiếu chỉ thuộc một lần chốt, kể cả khi hai máy cùng bấm.
IF OBJECT_ID(N'dbo.ChotCaPhieuThu', N'U') IS NULL
CREATE TABLE dbo.ChotCaPhieuThu (
    maPhieuThu INT NOT NULL CONSTRAINT PK_ChotCaPhieuThu PRIMARY KEY,
    maChotCa INT NOT NULL,
    CONSTRAINT FK_ChotCaPhieuThu_PhieuThu FOREIGN KEY (maPhieuThu) REFERENCES dbo.PhieuThu(id),
    CONSTRAINT FK_ChotCaPhieuThu_ChotCa FOREIGN KEY (maChotCa) REFERENCES dbo.ChotCaThuNgan(id)
);
GO

IF OBJECT_ID(N'dbo.ChotCaPhieuHoan', N'U') IS NULL
CREATE TABLE dbo.ChotCaPhieuHoan (
    maPhieuHoan INT NOT NULL CONSTRAINT PK_ChotCaPhieuHoan PRIMARY KEY,
    maChotCa INT NOT NULL,
    CONSTRAINT FK_ChotCaPhieuHoan_PhieuHoan FOREIGN KEY (maPhieuHoan) REFERENCES dbo.PhieuHoanTra(id),
    CONSTRAINT FK_ChotCaPhieuHoan_ChotCa FOREIGN KEY (maChotCa) REFERENCES dbo.ChotCaThuNgan(id)
);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.ChotCaThuNgan') AND name = N'IX_ChotCaThuNgan_CoSo_Ngay')
    CREATE NONCLUSTERED INDEX IX_ChotCaThuNgan_CoSo_Ngay ON dbo.ChotCaThuNgan(maCoSo, ngayThu DESC, maNhanVien);
GO

CREATE OR ALTER TRIGGER dbo.TR_ChotCaThuNgan_AppendOnly
ON dbo.ChotCaThuNgan
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM deleted)
        THROW 51067, N'Biên bản chốt ca không được sửa hoặc xóa.', 1;
END;
GO
