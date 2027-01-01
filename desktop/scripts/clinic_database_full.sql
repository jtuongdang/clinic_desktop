-- Khởi tạo cơ sở dữ liệu quản lý phòng khám trên Microsoft SQL Server.
-- Mở script trong SSMS hoặc Azure Data Studio, chọn một database mới và trống,
-- rồi chạy toàn bộ file cùng một lần. Tài khoản chạy script cần quyền tạo cấu trúc
-- và phải dùng lược đồ mặc định dbo (có thể dùng db_owner cho database thử).
-- Script tạo 83 bảng (gồm __schema_migrations), 1.275 cột và 158 khóa ngoại.
-- Nguồn gồm migration V1–V67 đã đăng ký, DDL danh mục báo cáo của ứng dụng
-- và các script riêng cho bảng Item và giao dịch thanh toán QR.
-- Dữ liệu khởi tạo đến từ migration của dự án. Đổi mật khẩu tài khoản mẫu
-- trước khi đưa hệ thống vào vận hành.
-- Mỗi batch gốc chạy qua sp_executesql trong cùng một giao dịch. Nếu có lỗi,
-- script hoàn tác lần cài và báo lỗi ngay tại bước đang thực hiện.

IF @@TRANCOUNT <> 0
BEGIN
    RAISERROR(N'Hãy chạy file từ một cửa sổ truy vấn mới, bên ngoài giao dịch đang mở.', 16, 1);
    RETURN;
END;

SET NOCOUNT ON;
SET XACT_ABORT ON;
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;

IF DB_NAME() IN (N'master', N'model', N'msdb', N'tempdb')
    THROW 51000, N'Hãy chọn một database ứng dụng mới và trống.', 1;
IF SCHEMA_NAME() <> N'dbo'
    THROW 51001, N'Tài khoản cài đặt phải dùng lược đồ mặc định dbo.', 1;

DECLARE @step nvarchar(255) = N'Kiểm tra database';
DECLARE @lock int;

BEGIN TRY
    BEGIN TRANSACTION;
    EXEC @lock = sys.sp_getapplock @Resource = N'ClinicCompleteSchemaInstall',
        @LockMode = N'Exclusive', @LockOwner = N'Transaction', @LockTimeout = 10000;
    IF @lock < 0
        THROW 51002, N'Không lấy được khóa cài đặt. Hãy thử lại khi lần cài trước đã kết thúc.', 1;
    IF EXISTS (SELECT 1 FROM sys.tables WHERE is_ms_shipped = 0)
        THROW 51003, N'Database đã có bảng. Hãy tạo một database mới, trống để cài đặt.', 1;

    -- V1__Initial_Clinic_Schema.sql
    SET @step = N'V1__Initial_Clinic_Schema.sql';
    EXEC sys.sp_executesql N'
-- ==============================================================================
-- DATABASE MIGRATION SCRIPT: V1__Initial_Clinic_Schema.sql
-- HỆ THỐNG: CLINIC MANAGEMENT (EHC HIS)
-- CƠ SỞ DỮ LIỆU: MICROSOFT SQL SERVER
-- ==============================================================================

SET NOCOUNT ON;

-- 1. BẢNG CƠ SỞ (CoSo)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''CoSo'')
CREATE TABLE CoSo (
    id INT IDENTITY(1,1) PRIMARY KEY,
    tenCoSo NVARCHAR(255) NOT NULL,
    diaChi NVARCHAR(500),
    dienThoai VARCHAR(20),
    email VARCHAR(100),
    loaiCoSo VARCHAR(50) DEFAULT ''PHONG_KHAM'',
    hoatDong BIT NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

-- 2. BẢNG CHUYÊN KHOA (Khoa)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''Khoa'')
CREATE TABLE Khoa (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maCoSo INT NOT NULL,
    tenKhoa NVARCHAR(255) NOT NULL,
    moTa NVARCHAR(500),
    hoatDong BIT NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_Khoa_CoSo FOREIGN KEY (maCoSo) REFERENCES CoSo(id)
);

-- 3. BẢNG PHÒNG KHÁM / BUỒNG KỸ THUẬT (PhongKham)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''PhongKham'')
CREATE TABLE PhongKham (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maKhoa INT NOT NULL,
    tenPhong NVARCHAR(255) NOT NULL,
    viTri NVARCHAR(255),
    hoatDong BIT NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_PhongKham_Khoa FOREIGN KEY (maKhoa) REFERENCES Khoa(id)
);

-- 4. BẢNG CHỨC VỤ (ChucVu)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ChucVu'')
CREATE TABLE ChucVu (
    id INT IDENTITY(1,1) PRIMARY KEY,
    tenChucVu NVARCHAR(100) NOT NULL,
    moTa NVARCHAR(255),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

-- 5. BẢNG VAI TRÒ (VaiTro)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''VaiTro'')
CREATE TABLE VaiTro (
    id INT IDENTITY(1,1) PRIMARY KEY,
    tenVaiTro NVARCHAR(100) NOT NULL,
    moTa NVARCHAR(255),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

-- 6. BẢNG NHÂN VIÊN / BÁC SĨ (NhanVien)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''NhanVien'')
CREATE TABLE NhanVien (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maNhanVien VARCHAR(50) NOT NULL UNIQUE,
    ho NVARCHAR(100) NOT NULL,
    ten NVARCHAR(100) NOT NULL,
    soDienThoai VARCHAR(20),
    email VARCHAR(100),
    diaChi NVARCHAR(500),
    gioiTinh VARCHAR(10) DEFAULT ''M'',
    ngaySinh DATE,
    maChucVu INT NULL,
    username VARCHAR(100) UNIQUE,
    passwordHash VARCHAR(255),
    hoatDong BIT NOT NULL DEFAULT 1,
    dangNhapCuoi DATETIME2 NULL,
    chungChiHanhNghe NVARCHAR(100),
    ngayVaoLam DATE,
    ngayNghiViec DATE NULL,
    lyDoNghiViec NVARCHAR(500),
    luongCoBan DECIMAL(18,2) DEFAULT 0,
    heSoLuong DECIMAL(5,2) DEFAULT 1.0,
    phuCap DECIMAL(18,2) DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_NhanVien_ChucVu FOREIGN KEY (maChucVu) REFERENCES ChucVu(id)
);

-- 7. BẢNG Nối NHÂN VIÊN - VAI TRÒ (NhanVienVaiTro)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''NhanVienVaiTro'')
CREATE TABLE NhanVienVaiTro (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maNhanVien INT NOT NULL,
    maVaiTro INT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_NhanVienVaiTro_NhanVien FOREIGN KEY (maNhanVien) REFERENCES NhanVien(id),
    CONSTRAINT FK_NhanVienVaiTro_VaiTro FOREIGN KEY (maVaiTro) REFERENCES VaiTro(id)
);

-- 8. BẢNG Nối NHÂN VIÊN - KHOA (NhanVienKhoa)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''NhanVienKhoa'')
CREATE TABLE NhanVienKhoa (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maNhanVien INT NOT NULL,
    maKhoa INT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_NhanVienKhoa_NhanVien FOREIGN KEY (maNhanVien) REFERENCES NhanVien(id),
    CONSTRAINT FK_NhanVienKhoa_Khoa FOREIGN KEY (maKhoa) REFERENCES Khoa(id)
);

-- 9. BẢNG Nối PHÂN QUYỀN CƠ SỞ (PhanQuyenCoSo)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''PhanQuyenCoSo'')
CREATE TABLE PhanQuyenCoSo (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maNhanVien INT NOT NULL,
    maCoSo INT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_PhanQuyenCoSo_NhanVien FOREIGN KEY (maNhanVien) REFERENCES NhanVien(id),
    CONSTRAINT FK_PhanQuyenCoSo_CoSo FOREIGN KEY (maCoSo) REFERENCES CoSo(id)
);

-- 10. BẢNG BỆNH NHÂN (BenhNhan)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''BenhNhan'')
CREATE TABLE BenhNhan (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maBenhNhanFormat VARCHAR(50) UNIQUE,
    ho NVARCHAR(100) NOT NULL,
    ten NVARCHAR(100) NOT NULL,
    ngaySinh DATE NOT NULL,
    gioiTinh VARCHAR(10) DEFAULT ''M'',
    dienThoai VARCHAR(20),
    email VARCHAR(100),
    soCCCD VARCHAR(20),
    diaChi NVARCHAR(500),
    soNhaThonPho NVARCHAR(255),
    noiSinh NVARCHAR(255),
    ngayCapCCCD DATE,
    noiCapCCCD NVARCHAR(255),
    noiLamViec NVARCHAR(255),
    ngheNghiep NVARCHAR(100),
    danToc NVARCHAR(50) DEFAULT N''Kinh'',
    quocTich NVARCHAR(50) DEFAULT N''Việt Nam'',
    maTinh VARCHAR(10),
    maHuyen VARCHAR(10),
    maXa VARCHAR(10),
    nguoiLienHeTen NVARCHAR(200),
    nguoiLienHeDienThoai VARCHAR(20),
    username VARCHAR(100),
    passwordHash VARCHAR(255),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

-- 11. BẢNG BỆNH NHÂN - CƠ SỞ (BenhNhanCoSo)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''BenhNhanCoSo'')
CREATE TABLE BenhNhanCoSo (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maBenhNhan INT NOT NULL,
    maCoSo INT NOT NULL,
    ngayDangKy DATETIME2 NOT NULL DEFAULT GETDATE(),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_BenhNhanCoSo_BenhNhan FOREIGN KEY (maBenhNhan) REFERENCES BenhNhan(id),
    CONSTRAINT FK_BenhNhanCoSo_CoSo FOREIGN KEY (maCoSo) REFERENCES CoSo(id)
);

-- 12. BẢNG BẢO HIỂM Y TẾ (BaoHiem)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''BaoHiem'')
CREATE TABLE BaoHiem (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maBenhNhan INT NOT NULL,
    loaiBaoHiem VARCHAR(50) DEFAULT ''BHYT'',
    soBaoHiem VARCHAR(20) NOT NULL,
    ngayBatDau DATE NULL,
    ngayHetHan DATE NOT NULL,
    mucHuong INT NOT NULL DEFAULT 80,
    maNoiSong VARCHAR(10),
    maNoiDangKyKCB VARCHAR(20),
    noiDangKyKCB NVARCHAR(255),
    diaChiThe NVARCHAR(500),
    dungTuyen BIT NOT NULL DEFAULT 1,
    coGiayKhaiSinh BIT NOT NULL DEFAULT 0,
    khongGiuThe BIT NOT NULL DEFAULT 0,
    mienCungChiTra BIT NOT NULL DEFAULT 0,
    ngayMienCungChiTra DATE NULL,
    ngayDu5NamLienTuc DATE NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_BaoHiem_BenhNhan FOREIGN KEY (maBenhNhan) REFERENCES BenhNhan(id)
);

-- 13. BẢNG TIỀN SỬ BỆNH (TienSuBenh)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''TienSuBenh'')
CREATE TABLE TienSuBenh (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maBenhNhan INT NOT NULL,
    loaiTienSu VARCHAR(50) NOT NULL,
    moTa NVARCHAR(1000) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_TienSuBenh_BenhNhan FOREIGN KEY (maBenhNhan) REFERENCES BenhNhan(id)
);

-- 14. BẢNG LỊCH HẸN KHÁM (LichHen)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''LichHen'')
CREATE TABLE LichHen (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maBenhNhan INT NOT NULL,
    maBacSi INT NOT NULL,
    maCoSo INT NOT NULL,
    maKhoa INT NULL,
    thoiGianBatDau DATETIME2 NOT NULL,
    thoiGianKetThuc DATETIME2 NOT NULL,
    trangThai VARCHAR(50) DEFAULT ''CHO_XAC_NHAN'',
    lyDo NVARCHAR(500),
    nguonDat VARCHAR(50) DEFAULT ''LE_TAN'',
    chiPhiGiuCho DECIMAL(18,2) DEFAULT 0,
    daThanhToanGiuCho BIT DEFAULT 0,
    soPhieuThu VARCHAR(50),
    ngayThanhToan DATETIME2 NULL,
    nguoiThuTien INT NULL,
    ghiChuHuy NVARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_LichHen_BenhNhan FOREIGN KEY (maBenhNhan) REFERENCES BenhNhan(id),
    CONSTRAINT FK_LichHen_BacSi FOREIGN KEY (maBacSi) REFERENCES NhanVien(id),
    CONSTRAINT FK_LichHen_CoSo FOREIGN KEY (maCoSo) REFERENCES CoSo(id),
    CONSTRAINT FK_LichHen_Khoa FOREIGN KEY (maKhoa) REFERENCES Khoa(id)
);

-- 15. BẢNG LƯỢT KHÁM BỆNH (LuotKham) - TRÁI TIM HỒ SƠ EMR
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''LuotKham'')
CREATE TABLE LuotKham (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maBenhNhan INT NOT NULL,
    maBacSi INT NULL,
    maLichHen INT NULL,
    maCoSo INT NOT NULL,
    maKhoa INT NOT NULL,
    maPhongKham INT NULL,
    hinhThucDieuTri VARCHAR(50) DEFAULT ''NGOAI_TRU'',
    trangThai VARCHAR(50) DEFAULT ''CHO_KHAM'',
    soThuTu INT,
    soThuTuDisplay VARCHAR(50),
    ngayKham DATE NOT NULL DEFAULT CAST(GETDATE() AS DATE),
    thoiGianTiepNhan DATETIME2 NOT NULL DEFAULT GETDATE(),
    thoiGianBatDauKham DATETIME2 NULL,
    thoiGianKetThucKham DATETIME2 NULL,
    lyDoKham NVARCHAR(500),
    doiTuongKham VARCHAR(50) DEFAULT ''THU_PHI'',
    maDichVuKham INT NULL,
    loaiDangKyKham NVARCHAR(100) DEFAULT N''Khám bệnh'',
    dnVnTien BIT NOT NULL DEFAULT 0,
    quaTrinhBenhLy NVARCHAR(MAX),
    tienSuBanThan NVARCHAR(MAX),
    tienSuGiaDinh NVARCHAR(MAX),
    khamToanThan NVARCHAR(MAX),
    khamBoPhan NVARCHAR(MAX),
    tomTatBenhAn NVARCHAR(MAX),
    huongDieuTri NVARCHAR(MAX),
    loiDanBacSi NVARCHAR(MAX),
    ketQuaDieuTri VARCHAR(50) NULL,
    huongXuTri VARCHAR(50) DEFAULT ''CHO_VE_TOA'',
    ngayHenTaiKham DATE NULL,
    soNgayNghiHuongBHXH INT NULL,
    lyDoChuyenTuyen NVARCHAR(MAX),
    emrLocked BIT NOT NULL DEFAULT 0,
    emrSignature NVARCHAR(MAX),
    emrLockedAt DATETIME2 NULL,
    emrLockedBy INT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_LuotKham_BenhNhan FOREIGN KEY (maBenhNhan) REFERENCES BenhNhan(id),
    CONSTRAINT FK_LuotKham_BacSi FOREIGN KEY (maBacSi) REFERENCES NhanVien(id),
    CONSTRAINT FK_LuotKham_LichHen FOREIGN KEY (maLichHen) REFERENCES LichHen(id),
    CONSTRAINT FK_LuotKham_CoSo FOREIGN KEY (maCoSo) REFERENCES CoSo(id),
    CONSTRAINT FK_LuotKham_Khoa FOREIGN KEY (maKhoa) REFERENCES Khoa(id),
    CONSTRAINT FK_LuotKham_PhongKham FOREIGN KEY (maPhongKham) REFERENCES PhongKham(id)
);

-- 16. BẢNG DANH MỤC MÃ BỆNH QUỐC TẾ ICD-10 (ICD)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ICD'')
CREATE TABLE ICD (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maICD VARCHAR(50) NOT NULL UNIQUE,
    tenBenh NVARCHAR(500) NOT NULL,
    moTa NVARCHAR(1000),
    hoatDong BIT NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

-- 17. BẢNG CHẨN ĐOÁN (ChanDoan)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ChanDoan'')
CREATE TABLE ChanDoan (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maLuotKham INT NOT NULL,
    maICD INT NULL,
    chanDoanText NVARCHAR(1000) NOT NULL,
    laChinh BIT NOT NULL DEFAULT 0,
    loaiChanDoan VARCHAR(50) DEFAULT ''XAC_DINH'',
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_ChanDoan_LuotKham FOREIGN KEY (maLuotKham) REFERENCES LuotKham(id),
    CONSTRAINT FK_ChanDoan_ICD FOREIGN KEY (maICD) REFERENCES ICD(id)
);

-- 18. BẢNG SINH HIỆU / CHỈ SỐ SINH TỒN (SinhHieu)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''SinhHieu'')
CREATE TABLE SinhHieu (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maLuotKham INT NOT NULL,
    mach INT,
    nhietDo DECIMAL(4,1),
    huyetApTamThu INT,
    huyetApTamTruong INT,
    nhipTho INT,
    canNang DECIMAL(5,2),
    chieuCao DECIMAL(5,2),
    bmi DECIMAL(4,1),
    spo2 DECIMAL(4,1),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_SinhHieu_LuotKham FOREIGN KEY (maLuotKham) REFERENCES LuotKham(id)
);

-- 19. BẢNG DANH MỤC DỊCH VỤ KỸ THUẬT (DanhMucDichVu)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''DanhMucDichVu'')
CREATE TABLE DanhMucDichVu (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maDichVu VARCHAR(50) NOT NULL UNIQUE,
    tenDichVu NVARCHAR(255) NOT NULL,
    loaiDichVu VARCHAR(50) NOT NULL,
    nhomDichVu NVARCHAR(100) NULL,
    donGia DECIMAL(18,2) NOT NULL DEFAULT 0,
    giaBHYT DECIMAL(18,2) NOT NULL DEFAULT 0,
    hoatDong BIT NOT NULL DEFAULT 1,
    moTa NVARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

-- 20. BẢNG CHỈ ĐỊNH DỊCH VỤ / CẬN LÂM SÀNG (ChiDinhDichVu)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ChiDinhDichVu'')
CREATE TABLE ChiDinhDichVu (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maLuotKham INT NOT NULL,
    maDichVu INT NOT NULL,
    maBacSiChiDinh INT NOT NULL,
    maPhongThucHien INT NULL,
    bacSiThucHien INT NULL,
    soLuong DECIMAL(18,2) NOT NULL DEFAULT 1,
    donGia DECIMAL(18,2) NOT NULL DEFAULT 0,
    trangThai VARCHAR(50) DEFAULT ''DA_CHI_DINH'',
    ketQua NVARCHAR(MAX),
    ketLuan NVARCHAR(MAX),
    danhSachHinhAnhUrl NVARCHAR(MAX),
    thoiGianChiDinh DATETIME2 NOT NULL DEFAULT GETDATE(),
    thoiGianThucHien DATETIME2 NULL,
    thoiGianTraKetQua DATETIME2 NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_ChiDinhDichVu_LuotKham FOREIGN KEY (maLuotKham) REFERENCES LuotKham(id),
    CONSTRAINT FK_ChiDinhDichVu_DanhMucDichVu FOREIGN KEY (maDichVu) REFERENCES DanhMucDichVu(id),
    CONSTRAINT FK_ChiDinhDichVu_BacSiChiDinh FOREIGN KEY (maBacSiChiDinh) REFERENCES NhanVien(id),
    CONSTRAINT FK_ChiDinhDichVu_PhongThucHien FOREIGN KEY (maPhongThucHien) REFERENCES PhongKham(id),
    CONSTRAINT FK_ChiDinhDichVu_BacSiThucHien FOREIGN KEY (bacSiThucHien) REFERENCES NhanVien(id)
);

-- 21. BẢNG CHI TIẾT KẾT QUẢ XÉT NGHIỆM (ChiTietKetQuaXetNghiem)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ChiTietKetQuaXetNghiem'')
CREATE TABLE ChiTietKetQuaXetNghiem (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maChiDinhDichVu INT NOT NULL,
    tenChiSo NVARCHAR(100) NOT NULL,
    giaTri NVARCHAR(100) NOT NULL,
    donViDo NVARCHAR(50),
    khoangThamChieu NVARCHAR(100),
    danhGia NVARCHAR(50),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_ChiTietKetQuaXetNghiem_ChiDinhDichVu FOREIGN KEY (maChiDinhDichVu) REFERENCES ChiDinhDichVu(id)
);

-- 22. BẢNG DANH MỤC THUỐC & VẬT TƯ Y TẾ (Item)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''Item'')
CREATE TABLE Item (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maItem VARCHAR(50) NOT NULL UNIQUE,
    tenItem NVARCHAR(255) NOT NULL,
    loaiItem VARCHAR(50) DEFAULT ''THUOC'',
    hoatChat NVARCHAR(255),
    hamLuong NVARCHAR(100),
    donViCoBan NVARCHAR(50) NOT NULL,
    quyCachDongGoi NVARCHAR(255),
    giaNhapMacDinh DECIMAL(18,2) DEFAULT 0,
    giaBanMacDinh DECIMAL(18,2) DEFAULT 0,
    tonToiThieu DECIMAL(18,2) DEFAULT 0,
    tonToiDa DECIMAL(18,2) DEFAULT 1000000,
    dangBaoChe NVARCHAR(100),
    nuocSanXuat NVARCHAR(100),
    hangSanXuat NVARCHAR(255),
    soDangKy VARCHAR(50),
    hoatDong BIT NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

-- 23. BẢNG QUY ĐỔI ĐƠN VỊ TÍNH (DonViTinhQuyDoi)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''DonViTinhQuyDoi'')
CREATE TABLE DonViTinhQuyDoi (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maItem INT NOT NULL,
    tenDonVi NVARCHAR(50) NOT NULL,
    tyLeQuyDoi DECIMAL(18,4) NOT NULL DEFAULT 1,
    giaBan DECIMAL(18,2) NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_DonViTinhQuyDoi_Item FOREIGN KEY (maItem) REFERENCES Item(id)
);

-- 24. BẢNG DANH MỤC KHO DƯỢC (Kho)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''Kho'')
CREATE TABLE Kho (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maCoSo INT NOT NULL,
    tenKho NVARCHAR(255) NOT NULL,
    loaiKho VARCHAR(50) DEFAULT ''KHO_LE'',
    trangThai VARCHAR(50) DEFAULT ''HOAT_DONG'',
    maNguoiPhuTrach INT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_Kho_CoSo FOREIGN KEY (maCoSo) REFERENCES CoSo(id),
    CONSTRAINT FK_Kho_NguoiPhuTrach FOREIGN KEY (maNguoiPhuTrach) REFERENCES NhanVien(id)
);

-- 25. BẢNG TỒN KHO THEO LÔ VÀ HẠN DÙNG (TonKho)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''TonKho'')
CREATE TABLE TonKho (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maKho INT NOT NULL,
    maItem INT NOT NULL,
    soLo VARCHAR(50) NOT NULL,
    hanSuDung DATE NOT NULL,
    soLuongTon DECIMAL(18,4) NOT NULL DEFAULT 0,
    giaNhap DECIMAL(18,2) NOT NULL DEFAULT 0,
    giaBan DECIMAL(18,2) NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_TonKho_Kho FOREIGN KEY (maKho) REFERENCES Kho(id),
    CONSTRAINT FK_TonKho_Item FOREIGN KEY (maItem) REFERENCES Item(id)
);

-- 26. BẢNG ĐỊNH MỨC VẬT TƯ TIÊU HAO THEO DỊCH VỤ (DinhMucVatTuDichVu)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''DinhMucVatTuDichVu'')
CREATE TABLE DinhMucVatTuDichVu (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maDichVu INT NOT NULL,
    maItem INT NOT NULL,
    soLuongDinhMuc DECIMAL(18,4) NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_DinhMucVatTu_DichVu FOREIGN KEY (maDichVu) REFERENCES DanhMucDichVu(id),
    CONSTRAINT FK_DinhMucVatTu_Item FOREIGN KEY (maItem) REFERENCES Item(id)
);

-- 27. BẢNG ĐƠN THUỐC (DonThuoc)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''DonThuoc'')
CREATE TABLE DonThuoc (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maLuotKham INT NOT NULL,
    maBacSi INT NOT NULL,
    maCoSo INT NOT NULL,
    maKhoXuat INT NULL,
    ngayKe DATETIME2 NOT NULL DEFAULT GETDATE(),
    trangThai VARCHAR(50) DEFAULT ''TAM'',
    ghiChu NVARCHAR(500),
    loiDanDonThuoc NVARCHAR(MAX),
    ngayCapThuoc DATETIME2 NULL,
    maNguoiCapThuoc INT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_DonThuoc_LuotKham FOREIGN KEY (maLuotKham) REFERENCES LuotKham(id),
    CONSTRAINT FK_DonThuoc_BacSi FOREIGN KEY (maBacSi) REFERENCES NhanVien(id),
    CONSTRAINT FK_DonThuoc_CoSo FOREIGN KEY (maCoSo) REFERENCES CoSo(id),
    CONSTRAINT FK_DonThuoc_KhoXuat FOREIGN KEY (maKhoXuat) REFERENCES Kho(id),
    CONSTRAINT FK_DonThuoc_NguoiCapThuoc FOREIGN KEY (maNguoiCapThuoc) REFERENCES NhanVien(id)
);

-- 28. BẢNG CHI TIẾT ĐƠN THUỐC (ChiTietDonThuoc)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ChiTietDonThuoc'')
CREATE TABLE ChiTietDonThuoc (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maDonThuoc INT NOT NULL,
    maItem INT NOT NULL,
    soLuongKe DECIMAL(18,2) NOT NULL DEFAULT 0,
    soLuongDaXuat DECIMAL(18,2) NOT NULL DEFAULT 0,
    lieuDung NVARCHAR(255),
    tanSuat NVARCHAR(255),
    soNgay INT,
    huongDan NVARCHAR(500),
    donGiaKe DECIMAL(18,2) NOT NULL DEFAULT 0,
    duongDung NVARCHAR(100) DEFAULT N''Uống'',
    sang DECIMAL(18,2) DEFAULT 0,
    trua DECIMAL(18,2) DEFAULT 0,
    chieu DECIMAL(18,2) DEFAULT 0,
    toi DECIMAL(18,2) DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_ChiTietDonThuoc_DonThuoc FOREIGN KEY (maDonThuoc) REFERENCES DonThuoc(id),
    CONSTRAINT FK_ChiTietDonThuoc_Item FOREIGN KEY (maItem) REFERENCES Item(id)
);

-- 29. BẢNG NHÀ CUNG CẤP (NhaCungCap)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''NhaCungCap'')
CREATE TABLE NhaCungCap (
    id INT IDENTITY(1,1) PRIMARY KEY,
    tenNhaCungCap NVARCHAR(255) NOT NULL,
    maSoThue VARCHAR(50),
    soDienThoai VARCHAR(20),
    email VARCHAR(100),
    diaChi NVARCHAR(500),
    trangThai VARCHAR(50) DEFAULT ''DANG_GIAO_DICH'',
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

-- 30. BẢNG PHIẾU NHẬP KHO (PhieuNhapKho)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''PhieuNhapKho'')
CREATE TABLE PhieuNhapKho (
    id INT IDENTITY(1,1) PRIMARY KEY,
    soPhieuNhap VARCHAR(50) NOT NULL UNIQUE,
    maKho INT NOT NULL,
    maNhaCungCap INT NOT NULL,
    ngayNhap DATETIME2 NOT NULL DEFAULT GETDATE(),
    tongTien DECIMAL(18,2) NOT NULL DEFAULT 0,
    trangThai VARCHAR(50) DEFAULT ''HOAN_THANH'',
    ghiChu NVARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_PhieuNhapKho_Kho FOREIGN KEY (maKho) REFERENCES Kho(id),
    CONSTRAINT FK_PhieuNhapKho_NCC FOREIGN KEY (maNhaCungCap) REFERENCES NhaCungCap(id)
);

-- 31. BẢNG CHI TIẾT NHẬP KHO (ChiTietNhapKho)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ChiTietNhapKho'')
CREATE TABLE ChiTietNhapKho (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maPhieuNhap INT NOT NULL,
    maItem INT NOT NULL,
    soLo VARCHAR(50) NOT NULL,
    hanSuDung DATE NOT NULL,
    soLuong DECIMAL(18,4) NOT NULL,
    giaNhap DECIMAL(18,2) NOT NULL,
    giaBan DECIMAL(18,2) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_ChiTietNhapKho_PhieuNhap FOREIGN KEY (maPhieuNhap) REFERENCES PhieuNhapKho(id),
    CONSTRAINT FK_ChiTietNhapKho_Item FOREIGN KEY (maItem) REFERENCES Item(id)
);

-- 32. BẢNG PHIẾU XUẤT KHO (PhieuXuatKho)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''PhieuXuatKho'')
CREATE TABLE PhieuXuatKho (
    id INT IDENTITY(1,1) PRIMARY KEY,
    soPhieuXuat VARCHAR(50) NOT NULL UNIQUE,
    maKhoXuat INT NOT NULL,
    loaiXuat VARCHAR(50) DEFAULT ''XUAT_DON_THUOC'',
    maDonThuoc INT NULL,
    maKhoNhan INT NULL,
    ngayXuat DATETIME2 NOT NULL DEFAULT GETDATE(),
    tongTien DECIMAL(18,2) NOT NULL DEFAULT 0,
    trangThaiNoiBo VARCHAR(50) DEFAULT ''DA_XUAT'',
    ghiChu NVARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_PhieuXuatKho_KhoXuat FOREIGN KEY (maKhoXuat) REFERENCES Kho(id),
    CONSTRAINT FK_PhieuXuatKho_DonThuoc FOREIGN KEY (maDonThuoc) REFERENCES DonThuoc(id),
    CONSTRAINT FK_PhieuXuatKho_KhoNhan FOREIGN KEY (maKhoNhan) REFERENCES Kho(id)
);

-- 33. BẢNG CHI TIẾT XUẤT KHO (ChiTietXuatKho)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ChiTietXuatKho'')
CREATE TABLE ChiTietXuatKho (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maPhieuXuat INT NOT NULL,
    maItem INT NOT NULL,
    maTonKho INT NOT NULL,
    soLuong DECIMAL(18,4) NOT NULL,
    donGia DECIMAL(18,2) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_ChiTietXuatKho_PhieuXuat FOREIGN KEY (maPhieuXuat) REFERENCES PhieuXuatKho(id),
    CONSTRAINT FK_ChiTietXuatKho_Item FOREIGN KEY (maItem) REFERENCES Item(id),
    CONSTRAINT FK_ChiTietXuatKho_TonKho FOREIGN KEY (maTonKho) REFERENCES TonKho(id)
);

-- 34. BẢNG THẺ KHO / BIẾN ĐỘNG TỒN KHO (InventoryTransaction)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''InventoryTransaction'')
CREATE TABLE InventoryTransaction (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maKho INT NOT NULL,
    maItem INT NOT NULL,
    maTonKho INT NOT NULL,
    loaiGiaoDich VARCHAR(50) NOT NULL,
    soLuongThayDoi DECIMAL(18,4) NOT NULL,
    tonTruocKhiThayDoi DECIMAL(18,4) NOT NULL,
    tonSauKhiThayDoi DECIMAL(18,4) NOT NULL,
    thoiGian DATETIME2 NOT NULL DEFAULT GETDATE(),
    maChungTu VARCHAR(50),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_InventoryTx_Kho FOREIGN KEY (maKho) REFERENCES Kho(id),
    CONSTRAINT FK_InventoryTx_Item FOREIGN KEY (maItem) REFERENCES Item(id),
    CONSTRAINT FK_InventoryTx_TonKho FOREIGN KEY (maTonKho) REFERENCES TonKho(id)
);

-- 35. BẢNG HÓA ĐƠN VIỆN PHÍ (HoaDon)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''HoaDon'')
CREATE TABLE HoaDon (
    id INT IDENTITY(1,1) PRIMARY KEY,
    soHoaDon VARCHAR(50) NOT NULL UNIQUE,
    maLuotKham INT NOT NULL,
    maBenhNhan INT NOT NULL,
    maCoSo INT NOT NULL,
    ngayLap DATETIME2 NOT NULL DEFAULT GETDATE(),
    tongTien DECIMAL(18,2) NOT NULL DEFAULT 0,
    soTienBaoHiemChiTra DECIMAL(18,2) NOT NULL DEFAULT 0,
    soTienBenhNhanChiTra DECIMAL(18,2) NOT NULL DEFAULT 0,
    daThanhToan DECIMAL(18,2) NOT NULL DEFAULT 0,
    soTienTamUng DECIMAL(18,2) NOT NULL DEFAULT 0,
    soTienGiamGia DECIMAL(18,2) NOT NULL DEFAULT 0,
    chietKhauPhanTram DECIMAL(5,2) NOT NULL DEFAULT 0,
    lyDoGiamGia NVARCHAR(500),
    soTienHoanTra DECIMAL(18,2) NOT NULL DEFAULT 0,
    soHoaDonDienTu VARCHAR(50),
    maTraCuuHddt VARCHAR(100),
    trangThai VARCHAR(50) DEFAULT ''CHO_THANH_TOAN'',
    ghiChu NVARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_HoaDon_LuotKham FOREIGN KEY (maLuotKham) REFERENCES LuotKham(id),
    CONSTRAINT FK_HoaDon_BenhNhan FOREIGN KEY (maBenhNhan) REFERENCES BenhNhan(id),
    CONSTRAINT FK_HoaDon_CoSo FOREIGN KEY (maCoSo) REFERENCES CoSo(id)
);

-- 36. BẢNG CHI TIẾT HÓA ĐƠN (ChiTietHoaDon)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ChiTietHoaDon'')
CREATE TABLE ChiTietHoaDon (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maHoaDon INT NOT NULL,
    loaiDoiTuong VARCHAR(50) NOT NULL,
    maDoiTuong INT NOT NULL,
    moTa NVARCHAR(255) NOT NULL,
    soLuong DECIMAL(18,2) NOT NULL,
    donGia DECIMAL(18,2) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_ChiTietHoaDon_HoaDon FOREIGN KEY (maHoaDon) REFERENCES HoaDon(id)
);

-- 37. BẢNG PHIẾU THU TIỀN TỪNG LẦN (PhieuThu)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''PhieuThu'')
CREATE TABLE PhieuThu (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maHoaDon INT NOT NULL,
    soTien DECIMAL(18,2) NOT NULL,
    ngayThu DATETIME2 NOT NULL DEFAULT GETDATE(),
    phuongThuc VARCHAR(50) DEFAULT ''TIEN_MAT'',
    nguoiThu INT NOT NULL,
    ghiChu NVARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_PhieuThu_HoaDon FOREIGN KEY (maHoaDon) REFERENCES HoaDon(id),
    CONSTRAINT FK_PhieuThu_NguoiThu FOREIGN KEY (nguoiThu) REFERENCES NhanVien(id)
);

-- 38. BẢNG CÔNG NỢ BỆNH NHÂN (CongNoBenhNhan)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''CongNoBenhNhan'')
CREATE TABLE CongNoBenhNhan (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maHoaDon INT NOT NULL,
    maBenhNhan INT NOT NULL,
    soTienNo DECIMAL(18,2) NOT NULL,
    soTienDaTra DECIMAL(18,2) NOT NULL DEFAULT 0,
    hanThanhToan DATE NOT NULL,
    trangThai VARCHAR(50) DEFAULT ''CON_NO'',
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_CongNoBenhNhan_HoaDon FOREIGN KEY (maHoaDon) REFERENCES HoaDon(id),
    CONSTRAINT FK_CongNoBenhNhan_BenhNhan FOREIGN KEY (maBenhNhan) REFERENCES BenhNhan(id)
);

-- 39. BẢNG CA TRỰC & LỊCH LÀM VIỆC (CaTruc, LichLamViec, ChamCong)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''LoaiCa'')
CREATE TABLE LoaiCa (
    id INT IDENTITY(1,1) PRIMARY KEY,
    tenLoaiCa NVARCHAR(100) NOT NULL,
    moTa NVARCHAR(255),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''CaTruc'')
CREATE TABLE CaTruc (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maLoaiCa INT NOT NULL,
    tenCa NVARCHAR(100) NOT NULL,
    gioBatDau TIME(0) NOT NULL,
    gioKetThuc TIME(0) NOT NULL,
    hoatDong BIT NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_CaTruc_LoaiCa FOREIGN KEY (maLoaiCa) REFERENCES LoaiCa(id)
);

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''LichLamViec'')
CREATE TABLE LichLamViec (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maNhanVien INT NOT NULL,
    maCaTruc INT NOT NULL,
    maCoSo INT NOT NULL,
    maKhoa INT NULL,
    maPhongKham INT NULL,
    ngayLamViec DATE NOT NULL,
    trangThai VARCHAR(50) DEFAULT ''CHUA_DIEM_DANH'',
    nguonLich VARCHAR(50) DEFAULT ''HE_THONG'',
    ghiChu NVARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_LichLamViec_NhanVien FOREIGN KEY (maNhanVien) REFERENCES NhanVien(id),
    CONSTRAINT FK_LichLamViec_CaTruc FOREIGN KEY (maCaTruc) REFERENCES CaTruc(id),
    CONSTRAINT FK_LichLamViec_CoSo FOREIGN KEY (maCoSo) REFERENCES CoSo(id),
    CONSTRAINT FK_LichLamViec_Khoa FOREIGN KEY (maKhoa) REFERENCES Khoa(id),
    CONSTRAINT FK_LichLamViec_PhongKham FOREIGN KEY (maPhongKham) REFERENCES PhongKham(id)
);

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ChamCong'')
CREATE TABLE ChamCong (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maLichLamViec INT NOT NULL,
    thoiGianCheckIn DATETIME2 NULL,
    thoiGianCheckOut DATETIME2 NULL,
    trangThai VARCHAR(50) DEFAULT ''DUNG_GIO'',
    soGioLam DECIMAL(5,2) DEFAULT 0,
    soGioDiMuon DECIMAL(5,2) DEFAULT 0,
    soGioVeSom DECIMAL(5,2) DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_ChamCong_LichLamViec FOREIGN KEY (maLichLamViec) REFERENCES LichLamViec(id)
);

-- 40. BẢNG TÍNH LƯƠNG (KyLuong, BangLuong, ChiTietBangLuong)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''KyLuong'')
CREATE TABLE KyLuong (
    id INT IDENTITY(1,1) PRIMARY KEY,
    tenKy NVARCHAR(100) NOT NULL,
    thang INT NOT NULL,
    nam INT NOT NULL,
    tuNgay DATE NOT NULL,
    denNgay DATE NOT NULL,
    daChot BIT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''BangLuong'')
CREATE TABLE BangLuong (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maKyLuong INT NOT NULL,
    maNhanVien INT NOT NULL,
    luongCoBan DECIMAL(18,2) DEFAULT 0,
    heSoLuong DECIMAL(5,2) DEFAULT 1.0,
    tongPhuCap DECIMAL(18,2) DEFAULT 0,
    tongThuLaoKham DECIMAL(18,2) DEFAULT 0,
    tongKhauTru DECIMAL(18,2) DEFAULT 0,
    thucLinh DECIMAL(18,2) DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_BangLuong_KyLuong FOREIGN KEY (maKyLuong) REFERENCES KyLuong(id),
    CONSTRAINT FK_BangLuong_NhanVien FOREIGN KEY (maNhanVien) REFERENCES NhanVien(id)
);

-- 41. BẢNG MA TRẬN PHÂN QUYỀN (MaTranPhanQuyen)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''MaTranPhanQuyen'')
CREATE TABLE MaTranPhanQuyen (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maVaiTro INT NOT NULL,
    phanHe VARCHAR(50) NOT NULL,
    hanhDong VARCHAR(50) NOT NULL,
    phamViDuLieu VARCHAR(50) DEFAULT ''TOAN_HE_THONG'',
    duocPhep BIT NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_MaTranPhanQuyen_VaiTro FOREIGN KEY (maVaiTro) REFERENCES VaiTro(id)
);

-- 42. BẢNG NHẬT KÝ HỆ THỐNG & TRUY VẾT BỆNH ÁN (NhatKyHeThong, NhatKyHoSoBenhAn)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''NhatKyHeThong'')
CREATE TABLE NhatKyHeThong (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maNhanVien INT NULL,
    hanhDong NVARCHAR(255) NOT NULL,
    chiTiet NVARCHAR(MAX),
    ipAddress VARCHAR(50),
    thoiGian DATETIME2 NOT NULL DEFAULT GETDATE(),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_NhatKyHeThong_NhanVien FOREIGN KEY (maNhanVien) REFERENCES NhanVien(id)
);

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''NhatKyHoSoBenhAn'')
CREATE TABLE NhatKyHoSoBenhAn (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maLuotKham INT NOT NULL,
    maNhanVien INT NOT NULL,
    hanhDong NVARCHAR(255) NOT NULL,
    lyDo NVARCHAR(500),
    thoiGian DATETIME2 NOT NULL DEFAULT GETDATE(),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_NhatKyEMR_LuotKham FOREIGN KEY (maLuotKham) REFERENCES LuotKham(id),
    CONSTRAINT FK_NhatKyEMR_NhanVien FOREIGN KEY (maNhanVien) REFERENCES NhanVien(id)
);

-- 43. BẢNG THAM SỐ HỆ THỐNG (ThamSoHeThong)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''ThamSoHeThong'')
CREATE TABLE ThamSoHeThong (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maThamSo VARCHAR(100) NOT NULL UNIQUE,
    tenThamSo NVARCHAR(255) NOT NULL,
    giaTri NVARCHAR(MAX),
    moTa NVARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL
);

-- ==============================================================================
-- INDEX TỐI ƯU HÓA TRUY VẤN
-- ==============================================================================
CREATE NONCLUSTERED INDEX IX_BenhNhan_CCCD ON BenhNhan(soCCCD) WHERE isDeleted = 0;
CREATE NONCLUSTERED INDEX IX_BenhNhan_Phone ON BenhNhan(dienThoai) WHERE isDeleted = 0;
CREATE NONCLUSTERED INDEX IX_LuotKham_NgayKham ON LuotKham(ngayKham, maPhongKham, trangThai) WHERE isDeleted = 0;
CREATE NONCLUSTERED INDEX IX_TonKho_Fefo ON TonKho(maKho, maItem, hanSuDung ASC) WHERE isDeleted = 0 AND soLuongTon > 0;
CREATE NONCLUSTERED INDEX IX_HoaDon_NgayLap ON HoaDon(ngayLap, trangThai) WHERE isDeleted = 0;
';

    -- V2__Seed_Initial_Data.sql
    SET @step = N'V2__Seed_Initial_Data.sql';
    EXEC sys.sp_executesql N'
-- ==============================================================================
-- DATABASE MIGRATION SCRIPT: V2__Seed_Initial_Data.sql
-- HỆ THỐNG: CLINIC MANAGEMENT (EHC HIS)
-- DỮ LIỆU BAN ĐẦU CHUẨN (SEED DATA)
-- ==============================================================================

SET NOCOUNT ON;

-- 1. CƠ SỞ MẪU (CoSo)
IF NOT EXISTS (SELECT 1 FROM CoSo WHERE id = 1)
BEGIN
    SET IDENTITY_INSERT CoSo ON;
    INSERT INTO CoSo (id, tenCoSo, diaChi, dienThoai, email, loaiCoSo, hoatDong)
    VALUES (1, N''BỆNH VIỆN SẢN NHI BẮC NINH'', N''Đường Huyền Quang, Phường Võ Cường, TP. Bắc Ninh'', ''02223821234'', ''sannhibacninh@gmail.com'', ''BENH_VIEN'', 1);
    SET IDENTITY_INSERT CoSo OFF;
END;

-- 2. CHUYÊN KHOA (Khoa)
IF NOT EXISTS (SELECT 1 FROM Khoa WHERE id = 1)
BEGIN
    SET IDENTITY_INSERT Khoa ON;
    INSERT INTO Khoa (id, maCoSo, tenKhoa, moTa, hoatDong) VALUES 
    (1, 1, N''Khoa Khám Bệnh'', N''Tiếp đón và khám chữa bệnh ngoại trú'', 1),
    (2, 1, N''Khoa Nhi'', N''Khám và điều trị chuyên khoa nhi'', 1),
    (3, 1, N''Khoa Phụ Sản'', N''Khám và chăm sóc sức khỏe sản phụ'', 1),
    (4, 1, N''Khoa Cận Lâm Sàng & CĐHA'', N''Thực hiện xét nghiệm, siêu âm, X-quang'', 1),
    (5, 1, N''Khoa Dược'', N''Quản lý và cấp phát thuốc, vật tư y tế'', 1);
    SET IDENTITY_INSERT Khoa OFF;
END;

-- 3. PHÒNG KHÁM CỤ THỂ (PhongKham)
IF NOT EXISTS (SELECT 1 FROM PhongKham WHERE id = 1)
BEGIN
    SET IDENTITY_INSERT PhongKham ON;
    INSERT INTO PhongKham (id, maKhoa, tenPhong, viTri, hoatDong) VALUES 
    (1, 1, N''PK Nhi 1'', N''Tầng 1 - Khu A'', 1),
    (2, 1, N''PK Nhi 2'', N''Tầng 1 - Khu A'', 1),
    (3, 1, N''Phòng Tiêm Chủng'', N''Tầng 1 - Khu B'', 1),
    (4, 1, N''Cấp cứu nhi'', N''Tầng trệt - Cửa số 1'', 1),
    (5, 1, N''PK theo yêu cầu Sản - Phụ khoa'', N''Tầng 2 - Khu B'', 1),
    (6, 4, N''Phòng Siêu âm 01'', N''Tầng 1 - Khu C'', 1),
    (7, 4, N''Phòng X-Quang Kỹ Thuật Số'', N''Tầng 1 - Khu C'', 1),
    (8, 4, N''Phòng Xét Nghiệm Huyết Học'', N''Tầng 2 - Khu C'', 1),
    (9, 1, N''PK Nội tổng quát'', N''Tầng 1 - Khu A'', 1),
    (10, 1, N''PK Ngoại khoa'', N''Tầng 1 - Khu A'', 1),
    (11, 1, N''PK Chuyên khoa Mắt'', N''Tầng 2 - Khu A'', 1),
    (12, 1, N''PK Răng Hàm Mặt'', N''Tầng 2 - Khu A'', 1),
    (13, 1, N''PK Phụ sản'', N''Tầng 1 - Khu B'', 1),
    (14, 1, N''PK Tai Mũi Họng'', N''Tầng 2 - Khu A'', 1),
    (15, 1, N''PK Dinh dưỡng'', N''Tầng 1 - Khu Nhi'', 1),
    (16, 1, N''PK Hội chẩn chuyên khoa Nhi'', N''Tầng 2 - Khu Nhi'', 1),
    (17, 1, N''PK theo yêu cầu tuyến tỉnh'', N''Tầng 2 - Khu Dịch vụ YC'', 1),
    (18, 1, N''PK theo yêu cầu tuyến TW'', N''Tầng 2 - Khu Dịch vụ YC'', 1),
    (19, 1, N''PK ĐT ngoại trú tâm thần'', N''Tầng 1 - Khu Chuyên khoa'', 1);
    SET IDENTITY_INSERT PhongKham OFF;
END;

-- 4. VAI TRÒ (VaiTro) & CHỨC VỤ (ChucVu)
IF NOT EXISTS (SELECT 1 FROM VaiTro WHERE id = 1)
BEGIN
    SET IDENTITY_INSERT VaiTro ON;
    INSERT INTO VaiTro (id, tenVaiTro, moTa) VALUES 
    (1, N''ADMIN'', N''Quản trị viên toàn hệ thống''),
    (2, N''DOCTOR'', N''Bác sĩ khám và điều trị lâm sàng''),
    (3, N''RECEPTIONIST'', N''Nhân viên tiếp đón và đăng ký khám''),
    (4, N''PHARMACIST'', N''Dược sĩ kho dược và quầy thuốc''),
    (5, N''CASHIER'', N''Thu ngân viện phí''),
    (6, N''LAB_TECH'', N''Kỹ thuật viên cận lâm sàng'');
    SET IDENTITY_INSERT VaiTro OFF;
END;

IF NOT EXISTS (SELECT 1 FROM ChucVu WHERE id = 1)
BEGIN
    SET IDENTITY_INSERT ChucVu ON;
    INSERT INTO ChucVu (id, tenChucVu, moTa) VALUES 
    (1, N''Giám đốc chuyên môn'', N''Lãnh đạo bệnh viện''),
    (2, N''Trưởng khoa'', N''Quản lý chuyên môn khoa phòng''),
    (3, N''Bác sĩ chuyên khoa I'', N''Bác sĩ điều trị''),
    (4, N''Điều dưỡng viên'', N''Chăm sóc và đo sinh hiệu''),
    (5, N''Dược sĩ đại học'', N''Phụ trách kho dược'');
    SET IDENTITY_INSERT ChucVu OFF;
END;

-- 5. TÀI KHOẢN MẪU (NhanVien, NhanVienVaiTro, PhanQuyenCoSo)
IF NOT EXISTS (SELECT 1 FROM NhanVien WHERE id = 1)
BEGIN
    SET IDENTITY_INSERT NhanVien ON;
    -- Tài khoản demo: admin / tiennv; mật khẩu ban đầu Password123!. Đổi mật khẩu trước khi dùng môi trường thật.
    INSERT INTO NhanVien (id, maNhanVien, ho, ten, soDienThoai, email, diaChi, gioiTinh, ngaySinh, maChucVu, username, passwordHash, hoatDong, chungChiHanhNghe, ngayVaoLam, luongCoBan)
    VALUES 
    (1, ''NV0001'', N''Nguyễn Quản'', N''Trị'', ''0912345678'', ''admin@ehc.vn'', N''Hà Nội'', ''M'', ''1985-01-01'', 1, ''admin'', ''pbkdf2_sha256$210000$1CmHHyyKRFqB70+3bqIiAQ==$HccuNSaYa4j7W001EdKDppnLGOPBpdK99ClDkwnkfWA='', 1, N''001234/BYT-CCHN'', ''2015-01-01'', 25000000),
    (2, ''BS0001'', N''Nguyễn Văn'', N''Tiến'', ''0987654321'', ''tiennv@ehc.vn'', N''Bắc Ninh'', ''M'', ''1988-05-15'', 3, ''tiennv'', ''pbkdf2_sha256$210000$pzwZ5lgrTRC3FUL54MMaXw==$msrLCG673s188PHhk9CWmmSzUIpoAJ2yH7Tz1CjotHA='', 1, N''005678/BN-CCHN'', ''2018-06-01'', 18000000);
    SET IDENTITY_INSERT NhanVien OFF;

    INSERT INTO NhanVienVaiTro (maNhanVien, maVaiTro) VALUES (1, 1), (2, 2);
    INSERT INTO PhanQuyenCoSo (maNhanVien, maCoSo) VALUES (1, 1), (2, 1);
    INSERT INTO NhanVienKhoa (maNhanVien, maKhoa) VALUES (1, 1), (2, 2);
END;

-- 6. DANH MỤC ICD-10 MẪU (ICD)
IF NOT EXISTS (SELECT 1 FROM ICD WHERE maICD = ''I10'')
BEGIN
    INSERT INTO ICD (maICD, tenBenh, moTa, hoatDong) VALUES 
    (''I10'', N''Bệnh tăng huyết áp vô căn (nguyên phát)'', N''Tăng huyết áp'', 1),
    (''E11'', N''Bệnh đái tháo đường không phụ thuộc insulin (typ 2)'', N''Tiểu đường typ 2'', 1),
    (''J00'', N''Viêm mũi họng cấp [cảm thường]'', N''Cảm cúm thông thường'', 1),
    (''J02'', N''Viêm họng cấp'', N''Viêm họng cấp tính'', 1),
    (''J20'', N''Viêm phế quản cấp'', N''Viêm phế quản'', 1),
    (''K29'', N''Viêm dạ dày và tá tràng'', N''Đau dạ dày tá tràng'', 1),
    (''A09'', N''Tiêu chảy và viêm dạ dày - ruột do nhiễm khuẩn'', N''Rối loạn tiêu hóa'', 1);
END;

INSERT INTO ICD (maICD, tenBenh, moTa, hoatDong)
SELECT v.maICD, v.tenBenh, v.moTa, 1
FROM (VALUES
    (''A02.0'', N''Viêm ruột do Salmonella'', N''Nhiễm khuẩn đường ruột Salmonella''),
    (''A08'', N''Nhiễm virus và các bệnh nhiễm trùng đường ruột khác'', N''Tiêu chảy do virus''),
    (''B01'', N''Bệnh thủy đậu [Varicella]'', N''Thủy đậu''),
    (''B05'', N''Bệnh sởi [Measles]'', N''Sởi''),
    (''H10'', N''Viêm kết mạc'', N''Đau mắt đỏ''),
    (''H20'', N''Viêm mống mắt thể mi (Viêm màng bồ đào)'', N''Viêm màng bồ đào''),
    (''H66'', N''Viêm tai giữa có mủ và không xác định'', N''Viêm tai giữa''),
    (''J03'', N''Viêm amiđan cấp'', N''Viêm amiđan''),
    (''J06.9'', N''Nhiễm khuẩn đường hô hấp trên cấp, không xác định'', N''Viêm đường hô hấp trên''),
    (''J18'', N''Viêm phổi, tác nhân không xác định'', N''Viêm phổi''),
    (''K52.9'', N''Viêm dạ dày-ruột và viêm đại tràng không nhiễm khuẩn'', N''Rối loạn tiêu hóa''),
    (''L20'', N''Viêm da cơ địa'', N''Chàm / Viêm da cơ địa''),
    (''N39.0'', N''Nhiễm khuẩn đường tiết niệu, vị trí không xác định'', N''Nhiễm trùng tiểu''),
    (''R05'', N''Ho'', N''Triệu chứng ho''),
    (''R50.9'', N''Sốt, không xác định'', N''Sốt chưa rõ nguyên nhân'')
) AS v(maICD, tenBenh, moTa)
WHERE NOT EXISTS (SELECT 1 FROM ICD i WHERE i.maICD = v.maICD AND i.isDeleted = 0);

-- 7. DANH MỤC DỊCH VỤ KỸ THUẬT (DanhMucDichVu)
IF COL_LENGTH(''DanhMucDichVu'', ''nhomDichVu'') IS NULL
    ALTER TABLE DanhMucDichVu ADD nhomDichVu NVARCHAR(100) NULL;

IF NOT EXISTS (SELECT 1 FROM DanhMucDichVu WHERE maDichVu = ''DV_KHAM_NHI'')
BEGIN
    INSERT INTO DanhMucDichVu (maDichVu, tenDichVu, loaiDichVu, nhomDichVu, donGia, giaBHYT, hoatDong, moTa) VALUES 
    (''DV_KHAM_NHI'', N''Khám Nhi chuyên khoa'', ''KHAM_BENH'', N''Khám bệnh'', 120000, 39000, 1, N''Khám chuyên khoa nhi''),
    (''DV_KHAM_NOI'', N''Khám Nội tổng quát'', ''KHAM_BENH'', N''Khám bệnh'', 100000, 39000, 1, N''Khám tổng quát nội khoa''),
    (''DV_KHAM_NGOAI'', N''Khám Ngoại khoa'', ''KHAM_BENH'', N''Khám bệnh'', 100000, 39000, 1, N''Khám ngoại khoa''),
    (''DV_KHAM_MAT'', N''Khám Mắt'', ''KHAM_BENH'', N''Khám bệnh'', 100000, 39000, 1, N''Khám chuyên khoa mắt''),
    (''DV_KHAM_RANG'', N''Khám Răng'', ''KHAM_BENH'', N''Khám bệnh'', 100000, 39000, 1, N''Khám răng''),
    (''DV_KHAM_PHUSAN'', N''Khám Phụ sản'', ''KHAM_BENH'', N''Khám bệnh'', 120000, 39000, 1, N''Khám chuyên khoa phụ sản''),
    (''DV_KHAM_TMH'', N''Khám Tai mũi họng'', ''KHAM_BENH'', N''Khám bệnh'', 100000, 39000, 1, N''Khám chuyên khoa tai mũi họng''),
    (''DV_KHAM_RHM'', N''Khám Răng hàm mặt'', ''KHAM_BENH'', N''Khám bệnh'', 100000, 39000, 1, N''Khám chuyên khoa RHM''),
    (''DV_KHAM_ODONG'', N''Khám Ổ đồng'', ''KHAM_BENH'', N''Khám bệnh'', 100000, 39000, 1, N''Khám ổ đồng''),
    (''DV_HC_NHI'', N''Hội chẩn ca bệnh khó chuyên ngành Nhi'', ''KHAM_BENH'', N''Khám bệnh'', 250000, 39000, 1, N''Hội chẩn nhi''),
    (''DV_KHAM_YC_TINH'', N''Khám bệnh theo yêu cầu mời bác sỹ tuyến tỉnh [YC]'', ''KHAM_BENH'', N''Khám bệnh'', 300000, 39000, 1, N''Khám YC tỉnh''),
    (''DV_KHAM_YC_TW'', N''Khám bệnh theo yêu cầu mời BS tuyến TW [YC]'', ''KHAM_BENH'', N''Khám bệnh'', 500000, 39000, 1, N''Khám YC TW''),
    (''DV_KHAM_TAMTHAN'', N''Khám tâm thần'', ''KHAM_BENH'', N''Khám bệnh'', 100000, 39000, 1, N''Khám chuyên khoa tâm thần''),
    (''XN_CTM'', N''Tổng phân tích tế bào máu ngoại vi (bằng máy đếm tự động 18 thông số)'', ''XET_NGHIEM'', N''Huyết học'', 85000, 42000, 1, N''Xét nghiệm CTM''),
    (''XN_GLUCOSE'', N''Định lượng Glucose máu'', ''XET_NGHIEM'', N''Hóa sinh'', 45000, 25000, 1, N''Đường huyết''),
    (''CDHA_XQ_TIMPHOI'', N''Chụp X-quang ngực thẳng (1 phim)'', ''CDHA'', N''X-Quang'', 120000, 65000, 1, N''Chụp phổi thẳng''),
    (''CDHA_SIEUAM_BUNG'', N''Siêu âm ổ bụng tổng quát (màu)'', ''CDHA'', N''Siêu âm'', 150000, 85000, 1, N''Siêu âm tổng quát''),
    (''XN_HS_URE_CRE'', N''Định lượng Ure máu [Máu]'', ''XET_NGHIEM'', N''Hóa sinh'', 40000, 21500, 1, N''Chức năng thận''),
    (''XN_HS_CREATININ'', N''Định lượng Creatinin máu [Máu]'', ''XET_NGHIEM'', N''Hóa sinh'', 40000, 21500, 1, N''Chức năng thận''),
    (''XN_HS_AST_GOT'', N''Đo hoạt độ AST (GOT) [Máu]'', ''XET_NGHIEM'', N''Hóa sinh'', 45000, 21500, 1, N''Men gan''),
    (''XN_HS_ALT_GPT'', N''Đo hoạt độ ALT (GPT) [Máu]'', ''XET_NGHIEM'', N''Hóa sinh'', 45000, 21500, 1, N''Men gan''),
    (''XN_HS_CHOLESTEROL'', N''Định lượng Cholesterol toàn phần'', ''XET_NGHIEM'', N''Hóa sinh'', 50000, 26000, 1, N''Mỡ máu''),
    (''XN_HS_TRIGLYCERID'', N''Định lượng Triglycerid máu'', ''XET_NGHIEM'', N''Hóa sinh'', 50000, 26000, 1, N''Mỡ máu''),
    (''XN_HS_DIENGIAI'', N''Điện giải đồ (Na, K, Cl) [Máu]'', ''XET_NGHIEM'', N''Hóa sinh'', 65000, 35000, 1, N''Điện giải đồ''),
    (''XN_HH_NHOMMAU'', N''Định nhóm máu hệ ABO, Rh(D)'', ''XET_NGHIEM'', N''Huyết học'', 75000, 40000, 1, N''Nhóm máu''),
    (''XN_HH_MAULANG'', N''Tốc độ máu lắng (VS)'', ''XET_NGHIEM'', N''Huyết học'', 35000, 18000, 1, N''Huyết học''),
    (''XN_DM_PT_APTT'', N''Đông máu cơ bản (PT, APTT, Fibrinogen)'', ''XET_NGHIEM'', N''Đông máu'', 135000, 72000, 1, N''Đông máu''),
    (''XN_DM_DDIMER'', N''Định lượng D-Dimer máu'', ''XET_NGHIEM'', N''Đông máu'', 260000, 150000, 1, N''Đông máu chuyên sâu''),
    (''XN_NT_TONGPHANTICH'', N''Tổng phân tích nước tiểu (10 thông số)'', ''XET_NGHIEM'', N''Nước tiểu'', 45000, 27400, 1, N''Nước tiểu''),
    (''XN_TB_LIQUIPREP'', N''Xét nghiệm tế bào học bằng phương pháp Liqui Prep'', ''XET_NGHIEM'', N''Tế bào'', 450000, 0, 1, N''Tế bào học''),
    (''XN_GP_SINHTHIET'', N''Xét nghiệm mô bệnh học mẫu sinh thiết nhỏ'', ''XET_NGHIEM'', N''Giải phẫu'', 520000, 310000, 1, N''Giải phẫu bệnh''),
    (''XN_VS_SOITUOIPHAN'', N''Soi tươi tìm vi khuẩn / ký sinh trùng'', ''XET_NGHIEM'', N''Vi sinh'', 60000, 32000, 1, N''Vi sinh cơ bản''),
    (''XN_VS_CAYMAU'', N''Nuôi cấy vi khuẩn định danh và kháng sinh đồ'', ''XET_NGHIEM'', N''Vi sinh'', 320000, 195000, 1, N''Vi sinh nuôi cấy''),
    (''XN_MD_CRP'', N''Định lượng CRP (hs-CRP) [Máu]'', ''XET_NGHIEM'', N''Miễn dịch'', 95000, 52000, 1, N''Miễn dịch - Viêm''),
    (''XN_MD_AMH'', N''Định lượng AMH [YC]'', ''XET_NGHIEM'', N''Miễn dịch'', 850000, 0, 1, N''Miễn dịch nội tiết''),
    (''XN_MD_HBSAG'', N''HBsAg test nhanh / miễn dịch'', ''XET_NGHIEM'', N''Miễn dịch'', 90000, 48000, 1, N''Viêm gan B''),
    (''CDHA_SA_TIM'', N''Siêu âm Doppler tim, van tim'', ''CDHA'', N''Siêu âm'', 320000, 222000, 1, N''Siêu âm tim''),
    (''CDHA_DIENTIM'', N''Điện tâm đồ thường (ECG 12 chuyển đạo)'', ''CDHA'', N''Thăm dò chức năng'', 65000, 41200, 1, N''Thăm dò chức năng tim''),
    (''CDHA_NOISOI_TMH'', N''Nội soi Tai - Mũi - Họng ống cứng/mềm'', ''CDHA'', N''Thăm dò chức năng'', 220000, 110000, 1, N''Nội soi TMH'');
END;

-- 8. KHO DƯỢC & THUỐC MẪU (Kho, Item, TonKho)
IF NOT EXISTS (SELECT 1 FROM Kho WHERE id = 1)
BEGIN
    SET IDENTITY_INSERT Kho ON;
    INSERT INTO Kho (id, maCoSo, tenKho, loaiKho, trangThai, maNguoiPhuTrach) VALUES 
    (1, 1, N''Kho Thuốc Ngoại Trú'', ''KHO_LE'', ''HOAT_DONG'', 1),
    (2, 1, N''Kho Tổng Chẵn'', ''KHO_TONG'', ''HOAT_DONG'', 1),
    (3, 1, N''Tủ Trực Cấp Cứu Nhi'', ''TU_TRUC_CAP_CUU'', ''HOAT_DONG'', 2),
    (4, 1, N''Kho Vật Tư Y Tế'', ''VAT_TU'', ''HOAT_DONG'', 1);
    SET IDENTITY_INSERT Kho OFF;
END;

IF NOT EXISTS (SELECT 1 FROM Item WHERE maItem = ''THUOC001'')
BEGIN
    SET IDENTITY_INSERT Item ON;
    INSERT INTO Item (id, maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong)
    VALUES 
    (1, ''THUOC001'', N''Lactulose (Duphalac) 10g/15ml'', ''THUOC'', N''Lactulose'', ''10g/15ml'', N''Gói'', N''Hộp 20 gói'', 5000, 7500, 50, 5000, N''Dung dịch uống'', N''Hà Lan'', N''Abbott'', ''VN-12345-18'', 1),
    (2, ''THUOC002'', N''Aciclovir 5% 5g'', ''THUOC'', N''Aciclovir'', ''5%'', N''Tuýp'', N''Hộp 1 tuýp 5g'', 18000, 25000, 20, 1000, N''Kem bôi da'', N''Việt Nam'', N''Dược Hậu Giang'', ''VD-67890-20'', 1),
    (3, ''THUOC003'', N''Paracetamol 500mg'', ''THUOC'', N''Paracetamol'', ''500mg'', N''Viên'', N''Hộp 10 vỉ x 10 viên'', 500, 1000, 100, 10000, N''Viên nén'', N''Việt Nam'', N''Hasan'', ''VD-11111-19'', 1);
    SET IDENTITY_INSERT Item OFF;

    -- Tồn kho ban đầu
    INSERT INTO TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan) VALUES 
    (1, 1, ''L0124'', DATEADD(MONTH, 24, CAST(GETDATE() AS DATE)), 500, 5000, 7500),
    (1, 2, ''A0524'', DATEADD(MONTH, 18, CAST(GETDATE() AS DATE)), 200, 18000, 25000),
    (1, 3, ''P0824'', DATEADD(MONTH, 36, CAST(GETDATE() AS DATE)), 5000, 500, 1000);
END;

IF NOT EXISTS (SELECT 1 FROM Item WHERE maItem = ''THUOC004'')
BEGIN
    INSERT INTO Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong)
    VALUES
    (''THUOC004'', N''Attapulgite + Aluminium hydroxyd (Gastropulgite) 2,5g + 0,5g'', ''THUOC'', N''Attapulgite'', ''2.5g+0.5g'', N''Gói'', N''Hộp 30 gói'', 2500, 3357, 30, 5000, N''Bột pha hỗn dịch'', N''Pháp'', N''Ipsen'', ''VN-20101-19'', 1),
    (''THUOC005'', N''Amoxicillin + Acid Clavulanic (Augmentin 250/31.25)'', ''THUOC'', N''Amoxicillin + Clavulanic'', ''250mg/31.25mg'', N''Gói'', N''Hộp 12 gói'', 9000, 11416, 20, 3000, N''Bột pha hỗn dịch'', N''Anh'', N''GSK'', ''VN-20202-20'', 1),
    (''THUOC006'', N''Amoxicillin + Acid Clavulanic (Vigentin 500/62.5 DT)'', ''THUOC'', N''Amoxicillin + Clavulanic'', ''500mg/62.5mg'', N''Viên'', N''Hộp 12 gói'', 6500, 8774, 30, 5000, N''Viên phân tán'', N''Việt Nam'', N''Vĩnh Phúc'', ''VD-20303-21'', 1),
    (''THUOC007'', N''Azithromycin (Zitromax) 200mg/5ml'', ''THUOC'', N''Azithromycin'', ''200mg/5ml'', N''Lọ'', N''Hộp 1 lọ 15ml'', 95000, 120000, 10, 1000, N''Bột pha hỗn dịch'', N''Ý'', N''Pfizer'', ''VN-20404-20'', 1),
    (''THUOC008'', N''Acetylcysteine (Exomuc) 200mg'', ''THUOC'', N''Acetylcysteine'', ''200mg'', N''Gói'', N''Hộp 30 gói'', 3000, 4150, 30, 5000, N''Cốm pha uống'', N''Pháp'', N''Bouchara'', ''VN-20505-19'', 1),
    (''THUOC009'', N''Ambroxol (Halixol) 15mg/5ml'', ''THUOC'', N''Ambroxol'', ''15mg/5ml'', N''Lọ'', N''Hộp 1 lọ 100ml'', 55000, 72760, 10, 1000, N''Siro uống'', N''Hungary'', N''Egis'', ''VN-20606-20'', 1),
    (''THUOC010'', N''Esomeprazole (Nexium) 10mg'', ''THUOC'', N''Esomeprazole'', ''10mg'', N''Gói'', N''Hộp 28 gói'', 18000, 23000, 20, 3000, N''Cốm kháng dịch dạ dày'', N''Thụy Điển'', N''AstraZeneca'', ''VN-20707-21'', 1),
    (''THUOC011'', N''Domperidone (Motilium-M) 10mg'', ''THUOC'', N''Domperidone'', ''10mg'', N''Viên'', N''Hộp 10 vỉ x 10 viên'', 1800, 2500, 50, 5000, N''Viên nén bao phim'', N''Thái Lan'', N''Janssen'', ''VN-20808-19'', 1),
    (''THUOC012'', N''Natri clorid + Natri citrat + Kali clorid + Glucose (Oresol 245)'', ''THUOC'', N''ORS'', ''245 mOsm/L'', N''Gói'', N''Hộp 20 gói'', 1800, 2750, 50, 8000, N''Bột pha uống'', N''Việt Nam'', N''Dược Hậu Giang'', ''VD-20909-20'', 1),
    (''THUOC013'', N''Nước biển phun sương đẳng trương (Sterimar) 100ml'', ''THUOC'', N''Nước biển đẳng trương'', ''100ml'', N''Chai'', N''Chai 100ml'', 75000, 95000, 10, 1000, N''Dung dịch xịt mũi'', N''Pháp'', N''Sofibel'', ''VN-21010-21'', 1),
    (''THUOC014'', N''Sắt (III) hydroxyd polymaltose (Fogyma) 50mg/10ml'', ''THUOC'', N''Sắt III'', ''50mg/10ml'', N''Ống'', N''Hộp 20 ống'', 6500, 8500, 20, 3000, N''Dung dịch uống'', N''Việt Nam'', N''CPC1 Hà Nội'', ''VD-21111-22'', 1),
    (''THUOC015'', N''Albendazole (Zentel Tab) 200mg'', ''THUOC'', N''Albendazole'', ''200mg'', N''Viên'', N''Hộp 1 vỉ x 2 viên'', 4200, 5992, 20, 2000, N''Viên nén'', N''Pháp'', N''GSK'', ''VN-21212-20'', 1);

    INSERT INTO TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan)
    SELECT 1, i.id, ''LO-'' + i.maItem, DATEADD(MONTH, 24, CAST(GETDATE() AS DATE)), 1000, i.giaNhapMacDinh, i.giaBanMacDinh
    FROM Item i
    WHERE i.maItem IN (''THUOC004'',''THUOC005'',''THUOC006'',''THUOC007'',''THUOC008'',''THUOC009'',''THUOC010'',''THUOC011'',''THUOC012'',''THUOC013'',''THUOC014'',''THUOC015'')
      AND NOT EXISTS (SELECT 1 FROM TonKho tk WHERE tk.maItem = i.id AND tk.isDeleted = 0);
END;

IF NOT EXISTS (SELECT 1 FROM Kho WHERE id = 4)
BEGIN
    SET IDENTITY_INSERT Kho ON;
    INSERT INTO Kho (id, maCoSo, tenKho, loaiKho, trangThai, maNguoiPhuTrach)
    VALUES (4, 1, N''Kho Vật Tư Y Tế'', ''VAT_TU'', ''HOAT_DONG'', 1);
    SET IDENTITY_INSERT Kho OFF;
END;

IF NOT EXISTS (SELECT 1 FROM Item WHERE maItem = ''VT001'')
BEGIN
    INSERT INTO Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong)
    VALUES
    (''VT001'', N''Bơm tiêm sử dụng một lần 5ml (Vinahankook)'', ''VAT_TU'', N''Vật tư tiêu hao'', ''5ml'', N''Cái'', N''Hộp 100 cái'', 550, 735, 100, 20000, N''Vô trùng'', N''Việt Nam'', N''Vinahankook'', ''TTBYT-001'', 1),
    (''VT002'', N''Bơm tiêm sử dụng một lần 10ml'', ''VAT_TU'', N''Vật tư tiêu hao'', ''10ml'', N''Cái'', N''Hộp 100 cái'', 900, 1200, 100, 20000, N''Vô trùng'', N''Việt Nam'', N''Vinahankook'', ''TTBYT-002'', 1),
    (''VT003'', N''Bơm cho ăn 50ml đầu catheter (Nhi/Sơ sinh)'', ''VAT_TU'', N''Vật tư tiêu hao'', ''50ml'', N''Cái'', N''Hộp 25 cái'', 3200, 4500, 20, 5000, N''Vô trùng'', N''Hàn Quốc'', N''Becton Dickinson'', ''TTBYT-003'', 1),
    (''VT004'', N''Kim luồn tĩnh mạch ngoại biên 24G (Nhi)'', ''VAT_TU'', N''Vật tư tiêu hao'', ''24G'', N''Cái'', N''Hộp 50 cái'', 9000, 12000, 50, 5000, N''Vô trùng'', N''Ấn Độ'', N''Polymed'', ''TTBYT-004'', 1),
    (''VT005'', N''Dây truyền dịch vô trùng (có bầu đếm giọt)'', ''VAT_TU'', N''Vật tư tiêu hao'', ''150cm'', N''Bộ'', N''Túi 1 bộ'', 4500, 6500, 50, 10000, N''Vô trùng'', N''Việt Nam'', N''Mekophar'', ''TTBYT-005'', 1),
    (''VT006'', N''Gạc vô khuẩn 10x10cm (8 lớp)'', ''VAT_TU'', N''Bông băng gạc'', ''10x10cm'', N''Gói'', N''Gói 10 miếng'', 1800, 2500, 100, 10000, N''Vô trùng'', N''Việt Nam'', N''Đông Pha'', ''TTBYT-006'', 1),
    (''VT007'', N''Băng keo lụa y tế Urgopore 2.5cm x 5m'', ''VAT_TU'', N''Bông băng gạc'', ''2.5cm x 5m'', N''Cuộn'', N''Hộp 12 cuộn'', 13000, 18000, 20, 2000, N''Cuộn'', N''Pháp'', N''Urgo'', ''TTBYT-007'', 1),
    (''VT008'', N''Găng tay khám y tế không bột (Size M)'', ''VAT_TU'', N''Bảo hộ y tế'', ''Size M'', N''Đôi'', N''Hộp 50 đôi'', 2400, 3500, 100, 10000, N''Nitrile'', N''Malaysia'', N''Top Glove'', ''TTBYT-008'', 1),
    (''VT009'', N''Que lấy mẫu dịch tỵ hầu vô trùng'', ''VAT_TU'', N''Vật tư xét nghiệm'', ''15cm'', N''Que'', N''Túi 1 que'', 3500, 5000, 50, 5000, N''Vô trùng'', N''Trung Quốc'', N''Improve'', ''TTBYT-009'', 1),
    (''VT010'', N''Ống nghiệm lấy máu EDTA K2 2ml'', ''VAT_TU'', N''Vật tư xét nghiệm'', ''2ml'', N''Ống'', N''Khay 100 ống'', 2000, 3000, 100, 10000, N''Chân không'', N''Việt Nam'', N''Sài Gòn Lab'', ''TTBYT-010'', 1),
    (''VT011'', N''Băng cá nhân vô trùng Urgo Durable'', ''VAT_TU'', N''Bông băng gạc'', ''20x72mm'', N''Miếng'', N''Hộp 100 miếng'', 1000, 1500, 100, 10000, N''Vô trùng'', N''Pháp'', N''Urgo'', ''TTBYT-011'', 1),
    (''VT012'', N''Mặt nạ khí dung trẻ em kèm dây oxy'', ''VAT_TU'', N''Vật tư hô hấp'', ''Trẻ em'', N''Bộ'', N''Túi 1 bộ'', 20000, 28000, 20, 3000, N''Nhựa y tế'', N''Đài Loan'', N''Besmed'', ''TTBYT-012'', 1);

    INSERT INTO TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan)
    SELECT 4, i.id, ''LO-'' + i.maItem, DATEADD(MONTH, 36, CAST(GETDATE() AS DATE)), 1000, i.giaNhapMacDinh, i.giaBanMacDinh
    FROM Item i
    WHERE i.loaiItem = ''VAT_TU''
      AND NOT EXISTS (SELECT 1 FROM TonKho tk WHERE tk.maItem = i.id AND tk.isDeleted = 0);
END;

-- 9. THAM SỐ HỆ THỐNG (ThamSoHeThong)
IF NOT EXISTS (SELECT 1 FROM ThamSoHeThong WHERE maThamSo = ''CLINIC_NAME'')
BEGIN
    INSERT INTO ThamSoHeThong (maThamSo, tenThamSo, giaTri, moTa) VALUES 
    (''CLINIC_NAME'', N''Tên cơ sở y tế'', N''BỆNH VIỆN SẢN NHI BẮC NINH'', N''Hiển thị trên tiêu đề phần mềm và bản in''),
    (''HOTLINE'', N''Đường dây nóng'', ''02223821234'', N''Hotline tiếp nhận cấp cứu và tư vấn''),
    (''PRINT_HEADER_SUB'', N''Tiêu đề phụ bản in'', N''Khoa Khám Bệnh - Bàn Khám Bác Sĩ'', N''In dưới tên bệnh viện''),
    (''AUTO_LOGOUT_MINUTES'', N''Thời gian tự động khóa màn hình'', ''30'', N''Phút'');
END;
';

    -- V3__Repair_Demo_Account_Passwords.sql
    SET @step = N'V3__Repair_Demo_Account_Passwords.sql';
    EXEC sys.sp_executesql N'
-- Sửa hash placeholder đã được phát hành từ V2 trước khi có PBKDF2 verifier.
-- Chỉ cập nhật đúng hai tài khoản seed và đúng hash placeholder cũ.
UPDATE NhanVien
SET passwordHash = CASE username
    WHEN ''admin'' THEN ''pbkdf2_sha256$210000$1CmHHyyKRFqB70+3bqIiAQ==$HccuNSaYa4j7W001EdKDppnLGOPBpdK99ClDkwnkfWA=''
    WHEN ''tiennv'' THEN ''pbkdf2_sha256$210000$pzwZ5lgrTRC3FUL54MMaXw==$msrLCG673s188PHhk9CWmmSzUIpoAJ2yH7Tz1CjotHA=''
END
WHERE username IN (''admin'', ''tiennv'')
  AND passwordHash = ''$2a$10$wWw4eM3lV8hV7p5P1r4PCOn9Q4fC8mH6FfE2wG8i7vC8o7o7o7o7.'';
';

    -- V4__Enforce_Active_Patient_CCCD_Uniqueness.sql
    SET @step = N'V4__Enforce_Active_Patient_CCCD_Uniqueness.sql';
    EXEC sys.sp_executesql N'
-- Dừng trước khi thay đổi schema nếu các hồ sơ đang hoạt động đã có CCCD trùng.
-- Thông báo không chứa CCCD hoặc dữ liệu định danh của hồ sơ.
IF EXISTS (
    SELECT 1
    FROM BenhNhan
    WHERE isDeleted = 0
      AND NULLIF(LTRIM(RTRIM(soCCCD)), '''') IS NOT NULL
    GROUP BY UPPER(LTRIM(RTRIM(soCCCD)))
    HAVING COUNT(*) > 1
)
BEGIN
    ;THROW 51000, ''V4 aborted: duplicate active CCCD records exist; resolve them manually before retrying.'', 1;
END;
';
    EXEC sys.sp_executesql N'
-- Active, nonblank CCCDs share a normalized key. Deleted or blank records get
-- per-row keys so they do not consume the unique key space.
ALTER TABLE BenhNhan
ADD activeCccdUniqueKey AS (
    CASE
        WHEN isDeleted = 0 AND NULLIF(LTRIM(RTRIM(soCCCD)), '''') IS NOT NULL
            THEN ''CCCD:'' + UPPER(LTRIM(RTRIM(soCCCD)))
        ELSE ''ROW:'' + CONVERT(VARCHAR(20), id)
    END
) PERSISTED;
';
    EXEC sys.sp_executesql N'
CREATE UNIQUE NONCLUSTERED INDEX UX_BenhNhan_Active_CCCD
    ON BenhNhan(activeCccdUniqueKey);
';

    -- V5__Seed_Session_Timeout_Parameters.sql
    SET @step = N'V5__Seed_Session_Timeout_Parameters.sql';
    EXEC sys.sp_executesql N'
-- Seed session timeout defaults only when the parameter key does not exist.
IF NOT EXISTS (SELECT 1 FROM ThamSoHeThong WHERE maThamSo = ''SESSION_IDLE_TIMEOUT_MINUTES'')
BEGIN
    INSERT INTO ThamSoHeThong (maThamSo, tenThamSo, giaTri, moTa)
    VALUES (''SESSION_IDLE_TIMEOUT_MINUTES'', N''Thời gian không hoạt động của phiên'', N''15'',
            N''Số phút không thao tác trước khi tự khóa phiên'');
END;

IF NOT EXISTS (SELECT 1 FROM ThamSoHeThong WHERE maThamSo = ''SESSION_ABSOLUTE_TIMEOUT_HOURS'')
BEGIN
    INSERT INTO ThamSoHeThong (maThamSo, tenThamSo, giaTri, moTa)
    VALUES (''SESSION_ABSOLUTE_TIMEOUT_HOURS'', N''Tuổi thọ tối đa của phiên'', N''12'',
            N''Số giờ tối đa cho một phiên đăng nhập'');
END;
';

    -- V6__Enhance_Audit_Tables_Append_Only.sql
    SET @step = N'V6__Enhance_Audit_Tables_Append_Only.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''maVaiTro'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD maVaiTro INT NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''maVaiTroCode'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD maVaiTroCode VARCHAR(50) NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''maCoSo'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD maCoSo INT NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''maKhoa'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD maKhoa INT NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''loaiDoiTuong'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD loaiDoiTuong VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''maDoiTuong'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD maDoiTuong VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''ketQua'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD ketQua VARCHAR(30) NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''maLyDo'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD maLyDo VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''workstationId'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD workstationId VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''correlationId'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD correlationId VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHeThong'', N''occurredAtUtc'') IS NULL
    ALTER TABLE dbo.NhatKyHeThong ADD occurredAtUtc DATETIME2(7) NULL;

IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''maVaiTro'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD maVaiTro INT NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''maVaiTroCode'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD maVaiTroCode VARCHAR(50) NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''maCoSo'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD maCoSo INT NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''maKhoa'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD maKhoa INT NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''loaiDoiTuong'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD loaiDoiTuong VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''maDoiTuong'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD maDoiTuong VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''ketQua'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD ketQua VARCHAR(30) NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''maLyDo'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD maLyDo VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''workstationId'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD workstationId VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''correlationId'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD correlationId VARCHAR(100) NULL;
IF COL_LENGTH(N''dbo.NhatKyHoSoBenhAn'', N''occurredAtUtc'') IS NULL
    ALTER TABLE dbo.NhatKyHoSoBenhAn ADD occurredAtUtc DATETIME2(7) NULL;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N''FK_NhatKyHeThong_VaiTro'')
    ALTER TABLE dbo.NhatKyHeThong WITH NOCHECK
        ADD CONSTRAINT FK_NhatKyHeThong_VaiTro FOREIGN KEY (maVaiTro) REFERENCES dbo.VaiTro(id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N''FK_NhatKyHeThong_CoSo'')
    ALTER TABLE dbo.NhatKyHeThong WITH NOCHECK
        ADD CONSTRAINT FK_NhatKyHeThong_CoSo FOREIGN KEY (maCoSo) REFERENCES dbo.CoSo(id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N''FK_NhatKyHeThong_Khoa'')
    ALTER TABLE dbo.NhatKyHeThong WITH NOCHECK
        ADD CONSTRAINT FK_NhatKyHeThong_Khoa FOREIGN KEY (maKhoa) REFERENCES dbo.Khoa(id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N''FK_NhatKyHoSoBenhAn_VaiTro'')
    ALTER TABLE dbo.NhatKyHoSoBenhAn WITH NOCHECK
        ADD CONSTRAINT FK_NhatKyHoSoBenhAn_VaiTro FOREIGN KEY (maVaiTro) REFERENCES dbo.VaiTro(id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N''FK_NhatKyHoSoBenhAn_CoSo'')
    ALTER TABLE dbo.NhatKyHoSoBenhAn WITH NOCHECK
        ADD CONSTRAINT FK_NhatKyHoSoBenhAn_CoSo FOREIGN KEY (maCoSo) REFERENCES dbo.CoSo(id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N''FK_NhatKyHoSoBenhAn_Khoa'')
    ALTER TABLE dbo.NhatKyHoSoBenhAn WITH NOCHECK
        ADD CONSTRAINT FK_NhatKyHoSoBenhAn_Khoa FOREIGN KEY (maKhoa) REFERENCES dbo.Khoa(id);

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N''CK_NhatKyHeThong_AppendOnlyState'')
    ALTER TABLE dbo.NhatKyHeThong WITH NOCHECK
        ADD CONSTRAINT CK_NhatKyHeThong_AppendOnlyState CHECK (
            isDeleted = 0 AND updatedAt IS NULL AND updatedBy IS NULL
            AND deletedAt IS NULL AND deletedBy IS NULL AND version = 0
        );
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N''CK_NhatKyHoSoBenhAn_AppendOnlyState'')
    ALTER TABLE dbo.NhatKyHoSoBenhAn WITH NOCHECK
        ADD CONSTRAINT CK_NhatKyHoSoBenhAn_AppendOnlyState CHECK (
            isDeleted = 0 AND updatedAt IS NULL AND updatedBy IS NULL
            AND deletedAt IS NULL AND deletedBy IS NULL AND version = 0
        );
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N''CK_NhatKyHeThong_KetQua'')
    ALTER TABLE dbo.NhatKyHeThong WITH NOCHECK
        ADD CONSTRAINT CK_NhatKyHeThong_KetQua
        CHECK (ketQua IS NULL OR ketQua IN (''SUCCESS'', ''FAILURE'', ''DENIED''));
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N''CK_NhatKyHoSoBenhAn_KetQua'')
    ALTER TABLE dbo.NhatKyHoSoBenhAn WITH NOCHECK
        ADD CONSTRAINT CK_NhatKyHoSoBenhAn_KetQua
        CHECK (ketQua IS NULL OR ketQua IN (''SUCCESS'', ''FAILURE'', ''DENIED''));
';
    EXEC sys.sp_executesql N'
CREATE OR ALTER TRIGGER dbo.TR_NhatKyHeThong_AppendOnly
ON dbo.NhatKyHeThong
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    THROW 51000, ''Audit tables are append-only.'', 1;
END;
';
    EXEC sys.sp_executesql N'
CREATE OR ALTER TRIGGER dbo.TR_NhatKyHoSoBenhAn_AppendOnly
ON dbo.NhatKyHoSoBenhAn
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    THROW 51000, ''Audit tables are append-only.'', 1;
END;
';

    -- V7__Harden_Permission_Matrix_Defaults.sql
    SET @step = N'V7__Harden_Permission_Matrix_Defaults.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

-- Validate legacy data before changing schema. Never rewrite or delete permission rows.
IF EXISTS (
    SELECT 1
    FROM dbo.MaTranPhanQuyen
    WHERE isDeleted = 0
      AND duocPhep = 1
      AND (phamViDuLieu IS NULL OR phamViDuLieu <> ''KHOA_PHONG'')
)
BEGIN
    THROW 51070, ''V7 refused: active ALLOW permission rows must use KHOA_PHONG scope.'', 1;
END;

IF EXISTS (
    SELECT 1
    FROM dbo.MaTranPhanQuyen
    WHERE isDeleted = 0
    GROUP BY maVaiTro, phanHe, hanhDong
    HAVING COUNT_BIG(*) > 1
)
BEGIN
    THROW 51071, ''V7 refused: duplicate active role/module/action permission rows exist.'', 1;
END;
';
    EXEC sys.sp_executesql N'
-- Replace the V1 defaults without touching any existing data.
DECLARE @dropPhamViDefault NVARCHAR(MAX);
SELECT @dropPhamViDefault = N''ALTER TABLE dbo.MaTranPhanQuyen DROP CONSTRAINT ''
        + QUOTENAME(dc.name) + N'';''
FROM sys.default_constraints dc
JOIN sys.columns c ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
WHERE dc.parent_object_id = OBJECT_ID(N''dbo.MaTranPhanQuyen'') AND c.name = N''phamViDuLieu'';
IF @dropPhamViDefault IS NOT NULL EXEC sys.sp_executesql @dropPhamViDefault;

DECLARE @dropDuocPhepDefault NVARCHAR(MAX);
SELECT @dropDuocPhepDefault = N''ALTER TABLE dbo.MaTranPhanQuyen DROP CONSTRAINT ''
        + QUOTENAME(dc.name) + N'';''
FROM sys.default_constraints dc
JOIN sys.columns c ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
WHERE dc.parent_object_id = OBJECT_ID(N''dbo.MaTranPhanQuyen'') AND c.name = N''duocPhep'';
IF @dropDuocPhepDefault IS NOT NULL EXEC sys.sp_executesql @dropDuocPhepDefault;

IF NOT EXISTS (SELECT 1 FROM sys.default_constraints WHERE name = N''DF_MaTranPhanQuyen_PhamViDuLieu'')
    ALTER TABLE dbo.MaTranPhanQuyen ADD CONSTRAINT DF_MaTranPhanQuyen_PhamViDuLieu
        DEFAULT ''KHOA_PHONG'' FOR phamViDuLieu;
IF NOT EXISTS (SELECT 1 FROM sys.default_constraints WHERE name = N''DF_MaTranPhanQuyen_DuocPhep'')
    ALTER TABLE dbo.MaTranPhanQuyen ADD CONSTRAINT DF_MaTranPhanQuyen_DuocPhep
        DEFAULT 0 FOR duocPhep;

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N''CK_MaTranPhanQuyen_ActiveAllowScope'')
    ALTER TABLE dbo.MaTranPhanQuyen WITH CHECK ADD CONSTRAINT CK_MaTranPhanQuyen_ActiveAllowScope
        CHECK (isDeleted = 1 OR duocPhep = 0 OR
               (phamViDuLieu IS NOT NULL AND phamViDuLieu = ''KHOA_PHONG''));

IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE object_id = OBJECT_ID(N''dbo.MaTranPhanQuyen'')
                 AND name = N''UX_MaTranPhanQuyen_Active_Role_Module_Action'')
    CREATE UNIQUE INDEX UX_MaTranPhanQuyen_Active_Role_Module_Action
        ON dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong)
        WHERE isDeleted = 0;
';

    -- V8__Seed_Approved_Permission_Grants.sql
    SET @step = N'V8__Seed_Approved_Permission_Grants.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

DECLARE @ApprovedGrants TABLE (
    roleName NVARCHAR(100) NOT NULL,
    phanHe VARCHAR(50) NOT NULL,
    hanhDong VARCHAR(50) NOT NULL,
    PRIMARY KEY (roleName, phanHe, hanhDong)
);

INSERT INTO @ApprovedGrants (roleName, phanHe, hanhDong) VALUES
    (N''ADMIN'', ''HOME'', ''XEM''),
    (N''ADMIN'', ''CATALOG'', ''XEM''),
    (N''ADMIN'', ''CATALOG'', ''TAO''),
    (N''ADMIN'', ''CATALOG'', ''SUA''),
    (N''ADMIN'', ''SYSTEM'', ''XEM''),
    (N''ADMIN'', ''SYSTEM'', ''TAO''),
    (N''ADMIN'', ''SYSTEM'', ''SUA''),

    (N''DOCTOR'', ''HOME'', ''XEM''),
    (N''DOCTOR'', ''PATIENT'', ''XEM''),
    (N''DOCTOR'', ''RECEPTION'', ''XEM''),
    (N''DOCTOR'', ''RECEPTION'', ''SUA''),
    (N''DOCTOR'', ''APPOINTMENT'', ''XEM''),
    (N''DOCTOR'', ''APPOINTMENT'', ''TAO''),
    (N''DOCTOR'', ''APPOINTMENT'', ''SUA''),
    (N''DOCTOR'', ''EMR'', ''XEM''),
    (N''DOCTOR'', ''EMR'', ''TAO''),
    (N''DOCTOR'', ''EMR'', ''SUA''),
    (N''DOCTOR'', ''EMR'', ''DUYET''),
    (N''DOCTOR'', ''CLS'', ''XEM''),
    (N''DOCTOR'', ''CLS'', ''TAO''),
    (N''DOCTOR'', ''PRESCRIPTION'', ''XEM''),
    (N''DOCTOR'', ''PRESCRIPTION'', ''TAO''),
    (N''DOCTOR'', ''PRESCRIPTION'', ''SUA''),
    (N''DOCTOR'', ''INVENTORY'', ''XEM''),
    (N''DOCTOR'', ''BILLING'', ''XEM''),
    (N''DOCTOR'', ''CATALOG'', ''XEM''),

    (N''RECEPTIONIST'', ''HOME'', ''XEM''),
    (N''RECEPTIONIST'', ''PATIENT'', ''XEM''),
    (N''RECEPTIONIST'', ''PATIENT'', ''TAO''),
    (N''RECEPTIONIST'', ''PATIENT'', ''SUA''),
    (N''RECEPTIONIST'', ''RECEPTION'', ''XEM''),
    (N''RECEPTIONIST'', ''RECEPTION'', ''TAO''),
    (N''RECEPTIONIST'', ''RECEPTION'', ''SUA''),
    (N''RECEPTIONIST'', ''APPOINTMENT'', ''XEM''),
    (N''RECEPTIONIST'', ''APPOINTMENT'', ''TAO''),
    (N''RECEPTIONIST'', ''APPOINTMENT'', ''SUA''),
    (N''RECEPTIONIST'', ''CATALOG'', ''XEM''),

    (N''PHARMACIST'', ''HOME'', ''XEM''),
    (N''PHARMACIST'', ''PATIENT'', ''XEM''),
    (N''PHARMACIST'', ''PRESCRIPTION'', ''XEM''),
    (N''PHARMACIST'', ''INVENTORY'', ''XEM''),
    (N''PHARMACIST'', ''INVENTORY'', ''TAO''),
    (N''PHARMACIST'', ''INVENTORY'', ''SUA''),
    (N''PHARMACIST'', ''CATALOG'', ''XEM''),

    (N''CASHIER'', ''HOME'', ''XEM''),
    (N''CASHIER'', ''PATIENT'', ''XEM''),
    (N''CASHIER'', ''APPOINTMENT'', ''XEM''),
    (N''CASHIER'', ''CLS'', ''XEM''),
    (N''CASHIER'', ''BILLING'', ''XEM''),
    (N''CASHIER'', ''BILLING'', ''TAO''),
    (N''CASHIER'', ''BILLING'', ''SUA''),
    (N''CASHIER'', ''CATALOG'', ''XEM''),

    (N''LAB_TECH'', ''HOME'', ''XEM''),
    (N''LAB_TECH'', ''PATIENT'', ''XEM''),
    (N''LAB_TECH'', ''CLS'', ''XEM''),
    (N''LAB_TECH'', ''CLS'', ''SUA''),
    (N''LAB_TECH'', ''CATALOG'', ''XEM'');

DECLARE @ExpectedRoles TABLE (roleName NVARCHAR(100) NOT NULL PRIMARY KEY);
INSERT INTO @ExpectedRoles (roleName)
SELECT DISTINCT roleName FROM @ApprovedGrants;

IF EXISTS (
    SELECT expected.roleName
    FROM @ExpectedRoles expected
    LEFT JOIN dbo.VaiTro vaiTro ON vaiTro.tenVaiTro = expected.roleName
    GROUP BY expected.roleName
    HAVING COUNT(vaiTro.id) <> 1
)
BEGIN
    THROW 51080, ''V8 refused: each approved role name must resolve to exactly one stored role.'', 1;
END;

INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT vaiTro.id, grantRow.phanHe, grantRow.hanhDong, ''KHOA_PHONG'', 1
FROM @ApprovedGrants grantRow
JOIN dbo.VaiTro vaiTro ON vaiTro.tenVaiTro = grantRow.roleName
WHERE NOT EXISTS (
    SELECT 1
    FROM dbo.MaTranPhanQuyen existing
    WHERE existing.maVaiTro = vaiTro.id
      AND existing.phanHe = grantRow.phanHe
      AND existing.hanhDong = grantRow.hanhDong
      AND existing.isDeleted = 0
);
';

    -- V9__Enforce_Active_Patient_Facility_Uniqueness.sql
    SET @step = N'V9__Enforce_Active_Patient_Facility_Uniqueness.sql';
    EXEC sys.sp_executesql N'
-- Stop before changing the schema if legacy active links violate the owner-approved rule.
-- Do not include patient identifiers or facility values in the error message.
IF EXISTS (
    SELECT 1
    FROM BenhNhanCoSo
    WHERE isDeleted = 0
    GROUP BY maBenhNhan, maCoSo
    HAVING COUNT(*) > 1
)
BEGIN
    ;THROW 51090, ''V9 aborted: duplicate active patient-facility links exist; resolve them manually before retrying.'', 1;
END;
';
    EXEC sys.sp_executesql N'
CREATE UNIQUE NONCLUSTERED INDEX UX_BenhNhanCoSo_Active_Patient_Facility
    ON BenhNhanCoSo(maBenhNhan, maCoSo)
    WHERE isDeleted = 0;
';

    -- V10__Add_TienSuBenh_Facility_Department_Scope.sql
    SET @step = N'V10__Add_TienSuBenh_Facility_Department_Scope.sql';
    EXEC sys.sp_executesql N'
-- Legacy history rows remain unscoped. Never infer ownership from patient-facility links or encounters.
IF COL_LENGTH(''dbo.TienSuBenh'', ''maCoSo'') IS NULL
BEGIN
    ALTER TABLE dbo.TienSuBenh ADD maCoSo INT NULL;
END;
';
    EXEC sys.sp_executesql N'
IF COL_LENGTH(''dbo.TienSuBenh'', ''maKhoa'') IS NULL
BEGIN
    ALTER TABLE dbo.TienSuBenh ADD maKhoa INT NULL;
END;
';
    EXEC sys.sp_executesql N'
-- SQL Server requires a declared unique key matching the referenced composite FK columns.
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(''dbo.Khoa'') AND name = ''UX_Khoa_Id_MaCoSo''
)
BEGIN
    CREATE UNIQUE NONCLUSTERED INDEX UX_Khoa_Id_MaCoSo ON dbo.Khoa(id, maCoSo);
END;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(''dbo.TienSuBenh'')
      AND name = ''CK_TienSuBenh_Facility_Department_Pair''
)
BEGIN
    ALTER TABLE dbo.TienSuBenh WITH CHECK
        ADD CONSTRAINT CK_TienSuBenh_Facility_Department_Pair
        CHECK ((maCoSo IS NULL AND maKhoa IS NULL) OR (maCoSo IS NOT NULL AND maKhoa IS NOT NULL));
END;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (
    SELECT 1 FROM sys.foreign_keys
    WHERE parent_object_id = OBJECT_ID(''dbo.TienSuBenh'')
      AND name = ''FK_TienSuBenh_Khoa_Facility''
)
BEGIN
    ALTER TABLE dbo.TienSuBenh WITH CHECK
        ADD CONSTRAINT FK_TienSuBenh_Khoa_Facility
        FOREIGN KEY (maKhoa, maCoSo) REFERENCES dbo.Khoa(id, maCoSo);
END;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(''dbo.TienSuBenh'')
      AND name = ''IX_TienSuBenh_Facility_Department_Patient''
)
BEGIN
    CREATE NONCLUSTERED INDEX IX_TienSuBenh_Facility_Department_Patient
        ON dbo.TienSuBenh(maCoSo, maKhoa, maBenhNhan);
END;
';
    EXEC sys.sp_executesql N'
-- Existing rows remain NULL/NULL, but new rows must provide a verified owner pair.
IF OBJECT_ID(N''dbo.TR_TienSuBenh_Require_Scope_On_Insert'', N''TR'') IS NULL
BEGIN
    EXEC(N''
        CREATE TRIGGER dbo.TR_TienSuBenh_Require_Scope_On_Insert
        ON dbo.TienSuBenh
        AFTER INSERT
        AS
        BEGIN
            SET NOCOUNT ON;
            IF EXISTS (SELECT 1 FROM inserted WHERE maCoSo IS NULL OR maKhoa IS NULL)
                THROW 51010, ''''New TienSuBenh rows require facility and department ownership.'''', 1;
        END
    '');
END;
';

    -- V11__Add_Account_Login_Throttle.sql
    SET @step = N'V11__Add_Account_Login_Throttle.sql';
    EXEC sys.sp_executesql N'
IF COL_LENGTH(''dbo.NhanVien'', ''loginFailureWindowStartedAt'') IS NULL
BEGIN
    ALTER TABLE dbo.NhanVien ADD loginFailureWindowStartedAt DATETIME2(7) NULL;
END;
';
    EXEC sys.sp_executesql N'
IF COL_LENGTH(''dbo.NhanVien'', ''loginFailureCount'') IS NULL
BEGIN
    ALTER TABLE dbo.NhanVien ADD loginFailureCount INT NOT NULL
        CONSTRAINT DF_NhanVien_loginFailureCount DEFAULT (0) WITH VALUES;
END;
';
    EXEC sys.sp_executesql N'
IF COL_LENGTH(''dbo.NhanVien'', ''loginLastFailureAt'') IS NULL
BEGIN
    ALTER TABLE dbo.NhanVien ADD loginLastFailureAt DATETIME2(7) NULL;
END;
';
    EXEC sys.sp_executesql N'
IF COL_LENGTH(''dbo.NhanVien'', ''loginDelaySeconds'') IS NULL
BEGIN
    ALTER TABLE dbo.NhanVien ADD loginDelaySeconds INT NOT NULL
        CONSTRAINT DF_NhanVien_loginDelaySeconds DEFAULT (0) WITH VALUES;
END;
';
    EXEC sys.sp_executesql N'
IF COL_LENGTH(''dbo.NhanVien'', ''loginNextAllowedAt'') IS NULL
BEGIN
    ALTER TABLE dbo.NhanVien ADD loginNextAllowedAt DATETIME2(7) NULL;
END;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(''dbo.NhanVien'')
      AND name = ''CK_NhanVien_LoginThrottle_State''
)
BEGIN
    ALTER TABLE dbo.NhanVien WITH CHECK
        ADD CONSTRAINT CK_NhanVien_LoginThrottle_State
        CHECK (loginFailureCount >= 0
            AND loginDelaySeconds IN (0, 30, 60, 120, 240, 480, 900));
END;
';

    -- V12__Add_Reception_Price_Snapshot.sql
    SET @step = N'V12__Add_Reception_Price_Snapshot.sql';
    EXEC sys.sp_executesql N'
-- Chỉ lưu giá của lượt đăng ký mới; không suy diễn giá lịch sử từ danh mục hiện tại.
IF OBJECT_ID(N''dbo.DangKyKhamGia'', N''U'') IS NULL
BEGIN
    CREATE TABLE dbo.DangKyKhamGia (
        maLuotKham INT NOT NULL PRIMARY KEY,
        maDichVu INT NOT NULL,
        tenDichVu NVARCHAR(255) NOT NULL,
        soLuong DECIMAL(18,2) NOT NULL DEFAULT 1,
        donGia DECIMAL(18,2) NOT NULL,
        createdAt DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        createdBy INT NOT NULL,
        CONSTRAINT FK_DangKyKhamGia_LuotKham FOREIGN KEY (maLuotKham) REFERENCES LuotKham(id),
        CONSTRAINT FK_DangKyKhamGia_DichVu FOREIGN KEY (maDichVu) REFERENCES DanhMucDichVu(id),
        CONSTRAINT CK_DangKyKhamGia_Gia CHECK (donGia >= 0 AND soLuong > 0)
    );
END;

-- Bổ sung quyền cho tính năng mới ở vai trò tiếp đón/quản trị đã có quyền xem tiếp đón.
-- Giữ nguyên mọi cấu hình cho phép/từ chối đã tồn tại, không mở thêm phạm vi dữ liệu.
INSERT INTO MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT DISTINCT viewGrant.maVaiTro, ''RECEPTION'', actions.hanhDong, ''KHOA_PHONG'', 1
FROM MaTranPhanQuyen viewGrant
INNER JOIN VaiTro role ON role.id=viewGrant.maVaiTro AND role.isDeleted=0
CROSS JOIN (VALUES (''IN''), (''XUAT_FILE'')) actions(hanhDong)
WHERE viewGrant.phanHe=''RECEPTION'' AND viewGrant.hanhDong=''XEM''
  AND viewGrant.duocPhep=1 AND viewGrant.isDeleted=0 AND viewGrant.phamViDuLieu=''KHOA_PHONG''
  AND UPPER(role.tenVaiTro) IN (''RECEPTIONIST'',''ADMIN'')
  AND NOT EXISTS (SELECT 1 FROM MaTranPhanQuyen existing
      WHERE existing.maVaiTro=viewGrant.maVaiTro AND existing.phanHe=''RECEPTION''
      AND existing.hanhDong=actions.hanhDong AND existing.isDeleted=0);
';

    -- V13__Repair_Nonpositive_Reception_Ids.sql
    SET @step = N'V13__Repair_Nonpositive_Reception_Ids.sql';
    EXEC sys.sp_executesql N'
-- Sửa các định danh không dương do dữ liệu cũ/reset identity.
-- Sao chép toàn bộ nội dung sang ID mới, chuyển FK rồi mới bỏ bản ghi mang ID lỗi.
-- Không sửa hay tắt kiểm tra của nhật ký kiểm toán bất biến.
DECLARE @table sysname, @object int, @old int, @new int, @seed bigint;
DECLARE @columns nvarchar(max), @sql nvarchar(max), @childSchema sysname, @childTable sysname, @childColumn sysname;
DECLARE reception_tables CURSOR LOCAL FAST_FORWARD FOR SELECT name FROM sys.tables WHERE schema_id=SCHEMA_ID(''dbo'') AND name IN (''BaoHiem'',''LuotKham'');
OPEN reception_tables;
FETCH NEXT FROM reception_tables INTO @table;
WHILE @@FETCH_STATUS=0
BEGIN
    SET @object=OBJECT_ID(QUOTENAME(''dbo'')+''.''+QUOTENAME(@table));
    SET @sql=N''SELECT @seed=CASE WHEN ISNULL(MAX(CONVERT(bigint,id)),0)>ISNULL(IDENT_CURRENT(N''''dbo.''+@table+N''''''),0) THEN ISNULL(MAX(CONVERT(bigint,id)),0) ELSE ISNULL(IDENT_CURRENT(N''''dbo.''+@table+N''''''),0) END FROM dbo.''+QUOTENAME(@table)+N'' WITH (TABLOCKX,HOLDLOCK)'';
    EXEC sp_executesql @sql,N''@seed bigint OUTPUT'',@seed OUTPUT;
    IF @seed<1 SET @seed=1;
    SET @sql=N''DBCC CHECKIDENT (''''dbo.''+@table+N'''''', RESEED, ''+CONVERT(nvarchar(30),@seed)+N'') WITH NO_INFOMSGS'';
    EXEC sp_executesql @sql;
    SELECT @columns=STUFF((SELECT '',''+QUOTENAME(name) FROM sys.columns WHERE object_id=@object
        AND is_identity=0 AND is_computed=0 AND generated_always_type=0 AND system_type_id<>189 ORDER BY column_id FOR XML PATH(''''),TYPE).value(''.'',''nvarchar(max)''),1,1,'''');
    WHILE 1=1
    BEGIN
        SET @old=NULL;
        SET @sql=N''SELECT TOP 1 @old=id FROM dbo.''+QUOTENAME(@table)+N'' WHERE id<=0 ORDER BY id'';
        EXEC sp_executesql @sql,N''@old int OUTPUT'',@old OUTPUT;
        IF @old IS NULL BREAK;
        SET @new=NULL;
        SET @sql=N''DECLARE @ids TABLE(id int); INSERT INTO dbo.''+QUOTENAME(@table)+N'' (''+@columns+N'') OUTPUT INSERTED.id INTO @ids SELECT ''+@columns+N'' FROM dbo.''+QUOTENAME(@table)+N'' WHERE id=@old; SELECT @new=id FROM @ids;'';
        EXEC sp_executesql @sql,N''@old int,@new int OUTPUT'',@old,@new OUTPUT;
        IF @new IS NULL OR @new<=0 THROW 51013,N''Không cấp được ID dương khi sửa dữ liệu tiếp đón.'',1;

        DECLARE children CURSOR LOCAL FAST_FORWARD FOR
            SELECT OBJECT_SCHEMA_NAME(fc.parent_object_id),OBJECT_NAME(fc.parent_object_id),COL_NAME(fc.parent_object_id,fc.parent_column_id)
            FROM sys.foreign_key_columns fc WHERE fc.referenced_object_id=@object AND COL_NAME(fc.referenced_object_id,fc.referenced_column_id)=''id'';
        OPEN children;
        FETCH NEXT FROM children INTO @childSchema,@childTable,@childColumn;
        WHILE @@FETCH_STATUS=0
        BEGIN
            -- Chỉ UPDATE khi có liên kết thực tế, để không chạm trigger bất biến trên bảng rỗng.
            SET @sql=N''IF EXISTS (SELECT 1 FROM ''+QUOTENAME(@childSchema)+''.''+QUOTENAME(@childTable)+N'' WHERE ''+QUOTENAME(@childColumn)+N''=@old) UPDATE ''+QUOTENAME(@childSchema)+''.''+QUOTENAME(@childTable)+N'' SET ''+QUOTENAME(@childColumn)+N''=@new WHERE ''+QUOTENAME(@childColumn)+N''=@old'';
            EXEC sp_executesql @sql,N''@old int,@new int'',@old,@new;
            FETCH NEXT FROM children INTO @childSchema,@childTable,@childColumn;
        END;
        CLOSE children; DEALLOCATE children;
        SET @sql=N''DELETE FROM dbo.''+QUOTENAME(@table)+N'' WHERE id=@old'';
        EXEC sp_executesql @sql,N''@old int'',@old;
    END;
    IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=@object AND name=''CK_''+@table+''_PositiveId'')
    BEGIN
        SET @sql=N''ALTER TABLE dbo.''+QUOTENAME(@table)+N'' WITH CHECK ADD CONSTRAINT ''+QUOTENAME(''CK_''+@table+''_PositiveId'')+N'' CHECK (id>0)'';
        EXEC sp_executesql @sql;
    END;
    FETCH NEXT FROM reception_tables INTO @table;
END;
CLOSE reception_tables;
DEALLOCATE reception_tables;
';

    -- V14__Enforce_Visit_Billing_Ledger.sql
    SET @step = N'V14__Enforce_Visit_Billing_Ledger.sql';
    EXEC sys.sp_executesql N'
-- Không tự gộp/xóa chứng từ cũ: dữ liệu trùng cần được đối soát trước khi nâng cấp.
IF EXISTS (SELECT maLuotKham FROM dbo.HoaDon WHERE isDeleted=0 GROUP BY maLuotKham HAVING COUNT(*)>1)
    THROW 51014, N''Có nhiều hóa đơn cho cùng lượt khám. Cần đối soát trước khi nâng cấp viện phí.'', 1;
IF EXISTS (SELECT maHoaDon FROM dbo.CongNoBenhNhan WHERE isDeleted=0 GROUP BY maHoaDon HAVING COUNT(*)>1)
    THROW 51014, N''Có nhiều bản ghi công nợ cho cùng hóa đơn. Cần đối soát trước khi nâng cấp.'', 1;
IF EXISTS (SELECT maHoaDon,maDoiTuong FROM dbo.ChiTietHoaDon
           WHERE isDeleted=0 AND loaiDoiTuong=''DICH_VU_CLS''
           GROUP BY maHoaDon,maDoiTuong HAVING COUNT(*)>1)
    THROW 51014, N''Có khoản phí CLS bị ghi trùng. Cần đối soát trước khi nâng cấp.'', 1;

CREATE UNIQUE INDEX UX_HoaDon_ActiveVisit ON dbo.HoaDon(maLuotKham) WHERE isDeleted=0;
CREATE UNIQUE INDEX UX_CongNo_ActiveInvoice ON dbo.CongNoBenhNhan(maHoaDon) WHERE isDeleted=0;
CREATE UNIQUE INDEX UX_ChiTietHoaDon_ActiveClsOrder ON dbo.ChiTietHoaDon(maHoaDon,maDoiTuong)
    WHERE isDeleted=0 AND loaiDoiTuong=''DICH_VU_CLS'';
ALTER TABLE dbo.PhieuThu ADD requestId UNIQUEIDENTIFIER NULL;
';
    EXEC sys.sp_executesql N'
CREATE UNIQUE INDEX UX_PhieuThu_Request ON dbo.PhieuThu(requestId) WHERE requestId IS NOT NULL;
';
    EXEC sys.sp_executesql N'
CREATE OR ALTER TRIGGER dbo.TR_PhieuThu_AppendOnly
ON dbo.PhieuThu
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM deleted)
        THROW 51015, N''Phiếu thu là chứng từ bất biến; không được sửa hoặc xóa.'', 1;
END;
';

    -- V15__Add_Drug_Directory_Metadata.sql
    SET @step = N'V15__Add_Drug_Directory_Metadata.sql';
    EXEC sys.sp_executesql N'
-- Thông tin danh mục thuốc; không suy diễn BHYT/nhóm điều trị cho dữ liệu cũ.
ALTER TABLE dbo.Item ADD maTuongDuong NVARCHAR(100) NULL,
    nhomThuoc NVARCHAR(100) NULL,
    nongDo NVARCHAR(100) NULL,
    theTich NVARCHAR(100) NULL,
    thuocBHYT BIT NULL,
    maDanhMucYHCT NVARCHAR(100) NULL;
';

    -- V16__Add_Drug_Full_Form.sql
    SET @step = N'V16__Add_Drug_Full_Form.sql';
    EXEC sys.sp_executesql N'
-- Lưu thông tin bổ sung trên biểu mẫu thuốc; trường lõi vẫn nằm trong các cột Item hiện có.
ALTER TABLE dbo.Item ADD thongTinThuoc NVARCHAR(MAX) NULL;
';

    -- V17__Retail_Stock_Issue.sql
    SET @step = N'V17__Retail_Stock_Issue.sql';
    EXEC sys.sp_executesql N'
ALTER TABLE dbo.PhieuXuatKho ADD
    maKhachLe NVARCHAR(50) NULL, tenKhachLe NVARCHAR(255) NULL, tuoiKhachLe INT NULL,
    gioiTinhKhachLe NVARCHAR(20) NULL, diaChiKhachLe NVARCHAR(500) NULL,
    dienThoaiKhachLe NVARCHAR(50) NULL, emailKhachLe NVARCHAR(255) NULL, bacSiKe NVARCHAR(255) NULL;
ALTER TABLE dbo.ChiTietXuatKho ADD
    vatBanLe DECIMAL(5,2) NULL, mienGiamBanLe DECIMAL(5,2) NULL, thanhTienBanLe DECIMAL(18,2) NULL,
    huongDanBanLe NVARCHAR(1000) NULL, chanDoanBanLe NVARCHAR(1000) NULL;
';

    -- V18__Seed_Drug_Classification_And_Catalog.sql
    SET @step = N'V18__Seed_Drug_Classification_And_Catalog.sql';
    EXEC sys.sp_executesql N'
-- Phân loại nhóm thuốc & BHYT cho danh mục thuốc hiện có, bổ sung thuốc đủ 11 nhóm phân loại,
-- tồn kho lô ban đầu và 2 nhà cung cấp mẫu (idempotent).

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = ''IX_Item_Thuoc_PhanLoai'' AND object_id = OBJECT_ID(''dbo.Item''))
    CREATE NONCLUSTERED INDEX IX_Item_Thuoc_PhanLoai ON dbo.Item (loaiItem, nhomThuoc, thuocBHYT) WHERE isDeleted = 0;

-- 1. Cập nhật phân loại & nhóm BHYT cho 15 thuốc có sẵn (chỉ gán khi đang NULL)
UPDATE dbo.Item SET nhomThuoc = ISNULL(nhomThuoc, N''Thuốc Tiêu Hóa''), thuocBHYT = ISNULL(thuocBHYT, 0) WHERE maItem IN (''THUOC001'', ''THUOC004'');
UPDATE dbo.Item SET nhomThuoc = ISNULL(nhomThuoc, N''Thuốc Tiêu Hóa''), thuocBHYT = ISNULL(thuocBHYT, 1) WHERE maItem IN (''THUOC010'', ''THUOC011'', ''THUOC012'');
UPDATE dbo.Item SET nhomThuoc = ISNULL(nhomThuoc, N''Thuốc Kháng Sinh''), thuocBHYT = ISNULL(thuocBHYT, 1) WHERE maItem IN (''THUOC005'', ''THUOC006'', ''THUOC007'');
UPDATE dbo.Item SET nhomThuoc = ISNULL(nhomThuoc, N''Thuốc Hô Hấp''), thuocBHYT = ISNULL(thuocBHYT, 1) WHERE maItem IN (''THUOC008'', ''THUOC009'');
UPDATE dbo.Item SET nhomThuoc = ISNULL(nhomThuoc, N''Thuốc Hạ Nhiệt - Giảm Đau''), thuocBHYT = ISNULL(thuocBHYT, 1) WHERE maItem = ''THUOC003'';
UPDATE dbo.Item SET nhomThuoc = ISNULL(nhomThuoc, N''Thuốc Nhỏ Mũi''), thuocBHYT = ISNULL(thuocBHYT, 0) WHERE maItem = ''THUOC013'';
UPDATE dbo.Item SET nhomThuoc = ISNULL(nhomThuoc, N''Thuốc khác''), thuocBHYT = ISNULL(thuocBHYT, 1) WHERE maItem IN (''THUOC002'', ''THUOC015'');
UPDATE dbo.Item SET nhomThuoc = ISNULL(nhomThuoc, N''Thuốc khác''), thuocBHYT = ISNULL(thuocBHYT, 0) WHERE maItem = ''THUOC014'';

-- 2. Bổ sung 10 thuốc cho đầy đủ các nhóm phân loại còn trống
IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC016'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC016'', N''Salbutamol (Ventolin) 100mcg'', ''THUOC'', N''Salbutamol'', N''100mcg/liều'', N''Lọ'', N''Bình xịt 200 liều'', 95000, 120000, 10, 500, N''Hỗn dịch xịt'', N''Tây Ban Nha'', N''GSK'', ''VN-19201-15'', 1, N''Thuốc Hen'', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC017'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC017'', N''Montelukast (Singulair) 4mg'', ''THUOC'', N''Montelukast'', N''4mg'', N''Gói'', N''Hộp 28 gói'', 11000, 15000, 30, 1000, N''Cốm pha uống'', N''Anh'', N''MSD'', ''VN-20118-16'', 1, N''Thuốc Hen'', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC018'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC018'', N''Alpha Chymotrypsin (Alpha Choay) 4.2mg'', ''THUOC'', N''Alphachymotrypsin'', N''4.2mg'', N''Viên'', N''Hộp 2 vỉ x 15 viên'', 1600, 2500, 100, 5000, N''Viên nén'', N''Pháp'', N''Sanofi'', ''VN-18442-14'', 1, N''Thuốc Kháng Viêm'', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC019'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC019'', N''Methylprednisolon (Medrol) 16mg'', ''THUOC'', N''Methylprednisolon'', N''16mg'', N''Viên'', N''Hộp 3 vỉ x 10 viên'', 3200, 4800, 60, 3000, N''Viên nén'', N''Ý'', N''Pfizer'', ''VN-17822-14'', 1, N''Thuốc Kháng Viêm'', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC020'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC020'', N''Cetirizin 10mg'', ''THUOC'', N''Cetirizin dihydroclorid'', N''10mg'', N''Viên'', N''Hộp 10 vỉ x 10 viên'', 600, 1200, 100, 5000, N''Viên nén bao phim'', N''Việt Nam'', N''DHG Pharma'', ''VD-25410-16'', 1, N''Thuốc Dị Ứng'', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC021'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC021'', N''Desloratadin (Aerius) 0.5mg/ml 60ml'', ''THUOC'', N''Desloratadin'', N''0.5mg/ml'', N''Chai'', N''Chai 60ml'', 62000, 82000, 15, 500, N''Siro uống'', N''Bỉ'', N''Organon'', ''VN-21045-18'', 1, N''Thuốc Dị Ứng'', 0);

IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC022'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC022'', N''Ofloxacin 0.3% (Nhỏ tai) 5ml'', ''THUOC'', N''Ofloxacin'', N''0.3%'', N''Lọ'', N''Lọ 5ml'', 28000, 42000, 20, 500, N''Dung dịch nhỏ tai'', N''Việt Nam'', N''Traphaco'', ''VD-26812-17'', 1, N''Thuốc Nhỏ Tai'', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC023'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC023'', N''Xylometazolin 0.05% (Otrivin) 10ml'', ''THUOC'', N''Xylometazolin'', N''0.05%'', N''Lọ'', N''Lọ 10ml'', 35000, 52000, 20, 500, N''Dung dịch nhỏ mũi'', N''Thụy Sĩ'', N''GSK'', ''VN-19881-16'', 1, N''Thuốc Nhỏ Mũi'', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC024'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC024'', N''Ibuprofen (Brufen) 200mg'', ''THUOC'', N''Ibuprofen'', N''200mg'', N''Viên'', N''Hộp 10 vỉ x 10 viên'', 1100, 2000, 100, 5000, N''Viên nén bao đường'', N''Việt Nam'', N''Imexpharm'', ''VD-24109-16'', 1, N''Thuốc Hạ Nhiệt - Giảm Đau'', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = ''THUOC025'')
    INSERT INTO dbo.Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, nhomThuoc, thuocBHYT)
    VALUES (''THUOC025'', N''Vitamin C 500mg'', ''THUOC'', N''Acid ascorbic'', N''500mg'', N''Viên'', N''Hộp 10 vỉ x 10 viên'', 500, 1000, 100, 5000, N''Viên nén'', N''Việt Nam'', N''DHG Pharma'', ''VD-23900-15'', 1, N''Thuốc viên'', 0);

-- 3. Tạo lô tồn kho ban đầu tại kho hoạt động đầu tiên cho các thuốc mới nếu chưa có tồn kho
INSERT INTO dbo.TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan)
SELECT k.id, i.id, CONCAT(''LO26-'', i.maItem), DATEADD(MONTH, 18, CAST(GETDATE() AS DATE)),
       CASE WHEN i.donViCoBan IN (N''Viên'', N''Gói'') THEN 300 ELSE 60 END,
       i.giaNhapMacDinh, i.giaBanMacDinh
FROM dbo.Item i
CROSS APPLY (SELECT TOP 1 id FROM dbo.Kho WHERE isDeleted = 0 AND trangThai = ''HOAT_DONG'' ORDER BY id) k
WHERE i.maItem IN (''THUOC016'',''THUOC017'',''THUOC018'',''THUOC019'',''THUOC020'',''THUOC021'',''THUOC022'',''THUOC023'',''THUOC024'',''THUOC025'')
  AND i.isDeleted = 0
  AND NOT EXISTS (SELECT 1 FROM dbo.TonKho t WHERE t.maItem = i.id AND t.maKho = k.id AND t.isDeleted = 0);

-- 4. Bổ sung 2 nhà cung cấp mẫu nếu bảng NhaCungCap đang trống
IF NOT EXISTS (SELECT 1 FROM dbo.NhaCungCap WHERE isDeleted = 0)
BEGIN
    INSERT INTO dbo.NhaCungCap (tenNhaCungCap, maSoThue, soDienThoai, email, diaChi, trangThai)
    VALUES
        (N''Công ty Cổ phần Dược Hậu Giang (DHG Pharma)'', ''1800156801'', ''02923891433'', ''dhgpharma@dhgpharma.com.vn'', N''288 Bis Nguyễn Văn Cừ, Ninh Kiều, Cần Thơ'', ''DANG_GIAO_DICH''),
        (N''Công ty Cổ phần Traphaco'', ''0100108656'', ''18006612'', ''info@traphaco.com.vn'', N''75 Yên Ninh, Ba Đình, Hà Nội'', ''DANG_GIAO_DICH'');
END;
';

    -- V19__Supplier_Receipt_Payments.sql
    SET @step = N'V19__Supplier_Receipt_Payments.sql';
    EXEC sys.sp_executesql N'
-- V19: Bổ sung bảng thanh toán công nợ phiếu nhập nhà cung cấp và chỉ mục tối ưu cộng dồn tồn kho theo lô.
-- Idempotent: có thể chạy lại nhiều lần an toàn.

IF OBJECT_ID(''dbo.ThanhToanPhieuNhap'', ''U'') IS NULL
BEGIN
    CREATE TABLE dbo.ThanhToanPhieuNhap (
        id              INT IDENTITY(1,1) PRIMARY KEY,
        maPhieuNhap     INT             NOT NULL,
        soPhieuChi      VARCHAR(50)     NOT NULL UNIQUE,
        loaiPhieu       NVARCHAR(50)    NOT NULL DEFAULT N''Tiền mặt'',
        ngayThanhToan   DATETIME2       NOT NULL DEFAULT SYSDATETIME(),
        soTien          DECIMAL(18,2)   NOT NULL CHECK (soTien > 0),
        ghiChu          NVARCHAR(500)   NULL,
        trangThai       VARCHAR(20)     NOT NULL DEFAULT ''HOAT_DONG'',
        createdAt       DATETIME2       NOT NULL DEFAULT SYSDATETIME(),
        createdBy       INT             NULL,
        updatedAt       DATETIME2       NULL,
        updatedBy       INT             NULL,
        isDeleted       BIT             NOT NULL DEFAULT 0,
        CONSTRAINT FK_ThanhToanPhieuNhap_PhieuNhap
            FOREIGN KEY (maPhieuNhap) REFERENCES dbo.PhieuNhapKho(id),
        CONSTRAINT CK_ThanhToanPhieuNhap_TrangThai
            CHECK (trangThai IN (''HOAT_DONG'', ''DA_HUY''))
    );
END;

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = ''IX_ThanhToanPhieuNhap_PhieuNhap''
      AND object_id = OBJECT_ID(''dbo.ThanhToanPhieuNhap'')
)
BEGIN
    CREATE INDEX IX_ThanhToanPhieuNhap_PhieuNhap
        ON dbo.ThanhToanPhieuNhap (maPhieuNhap, trangThai)
        WHERE isDeleted = 0;
END;

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = ''IX_TonKho_Kho_Item_Lo''
      AND object_id = OBJECT_ID(''dbo.TonKho'')
)
BEGIN
    CREATE INDEX IX_TonKho_Kho_Item_Lo
        ON dbo.TonKho (maKho, maItem, soLo)
        WHERE isDeleted = 0;
END;
';

    -- V20__Lab_Specimen_Workflow_And_Seed.sql
    SET @step = N'V20__Lab_Specimen_Workflow_And_Seed.sql';
    EXEC sys.sp_executesql N'
-- V20: Bổ sung cột quy trình lấy mẫu bệnh phẩm (Barcode, Mã phiếu, Bắt đầu/Kết thúc lấy mẫu, Người/Nơi lấy mẫu, Loại bệnh phẩm)
-- và nạp dữ liệu mẫu xét nghiệm thực tế cho màn hình Lấy Mẫu Bệnh Phẩm.
-- Idempotent: có thể chạy lại nhiều lần an toàn.

IF COL_LENGTH(''dbo.DanhMucDichVu'', ''loaiBenhPham'') IS NULL
BEGIN
    ALTER TABLE dbo.DanhMucDichVu ADD loaiBenhPham NVARCHAR(150) NULL;
END;
';
    EXEC sys.sp_executesql N'
IF COL_LENGTH(''dbo.ChiDinhDichVu'', ''maPhieuChiDinh'') IS NULL
BEGIN
    ALTER TABLE dbo.ChiDinhDichVu ADD maPhieuChiDinh VARCHAR(40) NULL;
END;

IF COL_LENGTH(''dbo.ChiDinhDichVu'', ''soBarcode'') IS NULL
BEGIN
    ALTER TABLE dbo.ChiDinhDichVu ADD soBarcode VARCHAR(30) NULL;
END;

IF COL_LENGTH(''dbo.ChiDinhDichVu'', ''thoiGianBatDauLayMau'') IS NULL
BEGIN
    ALTER TABLE dbo.ChiDinhDichVu ADD thoiGianBatDauLayMau DATETIME2 NULL;
END;

IF COL_LENGTH(''dbo.ChiDinhDichVu'', ''thoiGianKetThucLayMau'') IS NULL
BEGIN
    ALTER TABLE dbo.ChiDinhDichVu ADD thoiGianKetThucLayMau DATETIME2 NULL;
END;

IF COL_LENGTH(''dbo.ChiDinhDichVu'', ''nguoiLayMau'') IS NULL
BEGIN
    ALTER TABLE dbo.ChiDinhDichVu ADD nguoiLayMau INT NULL;
END;

IF COL_LENGTH(''dbo.ChiDinhDichVu'', ''noiLayMau'') IS NULL
BEGIN
    ALTER TABLE dbo.ChiDinhDichVu ADD noiLayMau NVARCHAR(150) NULL;
END;

IF COL_LENGTH(''dbo.ChiDinhDichVu'', ''ghiChuChiDinh'') IS NULL
BEGIN
    ALTER TABLE dbo.ChiDinhDichVu ADD ghiChuChiDinh NVARCHAR(500) NULL;
END;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = ''IX_ChiDinhDichVu_Barcode_TrangThai''
      AND object_id = OBJECT_ID(''dbo.ChiDinhDichVu'')
)
BEGIN
    CREATE INDEX IX_ChiDinhDichVu_Barcode_TrangThai
        ON dbo.ChiDinhDichVu (soBarcode, trangThai, thoiGianChiDinh)
        WHERE isDeleted = 0;
END;
';
    EXEC sys.sp_executesql N'
-- 1. Cập nhật Loại Bệnh Phẩm chuẩn cho toàn bộ danh mục Xét Nghiệm
UPDATE dbo.DanhMucDichVu
SET loaiBenhPham = CASE
    WHEN nhomDichVu = N''Hóa sinh'' OR maDichVu LIKE ''XN_HS_%'' OR maDichVu = ''XN_GLUCOSE''
        THEN N''Máu hóa sinh, miễn dịch''
    WHEN nhomDichVu = N''Miễn dịch'' OR maDichVu LIKE ''XN_MD_%''
        THEN N''Máu hóa sinh, miễn dịch''
    WHEN nhomDichVu = N''Huyết học'' OR maDichVu LIKE ''XN_HH_%'' OR maDichVu = ''XN_CTM''
        THEN N''Máu toàn phần EDTA''
    WHEN nhomDichVu = N''Đông máu'' OR maDichVu LIKE ''XN_DM_%''
        THEN N''Huyết tương Citrat 3.8%''
    WHEN nhomDichVu = N''Nước tiểu'' OR maDichVu LIKE ''XN_NT_%''
        THEN N''Nước tiểu giữa dòng''
    WHEN nhomDichVu = N''Vi sinh'' OR maDichVu LIKE ''XN_VS_%''
        THEN N''Bệnh phẩm vi sinh / dịch''
    ELSE N''Mẫu tế bào / mô bệnh học''
END
WHERE loaiDichVu = ''XET_NGHIEM'' AND (loaiBenhPham IS NULL OR LTRIM(RTRIM(loaiBenhPham)) = '''');

-- 2. Đồng bộ các phiếu ChiDinhDichVu cũ chưa có soBarcode / maPhieuChiDinh / noiLayMau
UPDATE cd
SET cd.maPhieuChiDinh = ISNULL(cd.maPhieuChiDinh, CONCAT(''XN'', FORMAT(ISNULL(cd.thoiGianChiDinh, SYSDATETIME()), ''yyMMdd''), ''.'', cd.id)),
    cd.soBarcode      = ISNULL(cd.soBarcode, CONCAT(''H'', RIGHT(CONCAT(''00000'', CAST(cd.id AS VARCHAR(10))), 5))),
    cd.noiLayMau      = ISNULL(cd.noiLayMau, CASE
                            WHEN dv.nhomDichVu = N''Huyết học'' THEN N''Lấy mẫu huyết học''
                            WHEN dv.nhomDichVu = N''Nước tiểu'' THEN N''Lấy mẫu nước tiểu''
                            WHEN dv.nhomDichVu = N''Vi sinh''   THEN N''Lấy mẫu vi sinh''
                            ELSE N''Lấy mẫu sinh hóa''
                        END),
    cd.thoiGianBatDauLayMau = COALESCE(cd.thoiGianBatDauLayMau, cd.thoiGianThucHien),
    cd.thoiGianKetThucLayMau = COALESCE(cd.thoiGianKetThucLayMau, cd.thoiGianTraKetQua, cd.thoiGianThucHien),
    cd.nguoiLayMau    = COALESCE(cd.nguoiLayMau, cd.bacSiThucHien)
FROM dbo.ChiDinhDichVu cd
JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu
WHERE cd.isDeleted = 0 AND dv.loaiDichVu = ''XET_NGHIEM'';

-- 3. Nạp bộ phiếu chỉ định xét nghiệm mẫu (gom nhiều xét nghiệm theo Barcode, đủ trạng thái Đang chờ / Đang lấy mẫu / Đã có KQ)
DECLARE @ureId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_HS_URE_CRE'' AND isDeleted = 0);
DECLARE @creId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_HS_CREATININ'' AND isDeleted = 0);
DECLARE @gluId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_GLUCOSE'' AND isDeleted = 0);
DECLARE @ctmId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_CTM'' AND isDeleted = 0);
DECLARE @ntId  INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_NT_TONGPHANTICH'' AND isDeleted = 0);
DECLARE @crpId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_MD_CRP'' AND isDeleted = 0);
DECLARE @astId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_HS_AST_GOT'' AND isDeleted = 0);
DECLARE @altId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_HS_ALT_GPT'' AND isDeleted = 0);

DECLARE @bsId  INT = ISNULL((SELECT TOP 1 id FROM dbo.NhanVien WHERE isDeleted = 0 ORDER BY id), 1);
DECLARE @pkId  INT = ISNULL((SELECT TOP 1 id FROM dbo.PhongKham WHERE isDeleted = 0 ORDER BY id), 1);

DECLARE @lk1 INT = (SELECT TOP 1 id FROM dbo.LuotKham WHERE isDeleted = 0 AND maCoSo = 1 ORDER BY CASE WHEN doiTuongKham = ''BHYT'' THEN 0 ELSE 1 END, id DESC);
DECLARE @lk2 INT = (SELECT TOP 1 id FROM dbo.LuotKham WHERE isDeleted = 0 AND maCoSo = 1 AND id <> ISNULL(@lk1, 0) ORDER BY id DESC);
DECLARE @lk3 INT = (SELECT TOP 1 id FROM dbo.LuotKham WHERE isDeleted = 0 AND maCoSo = 1 AND id NOT IN (ISNULL(@lk1, 0), ISNULL(@lk2, 0)) ORDER BY id DESC);

-- Phiếu 1: Barcode H15256 (Xét nghiệm Hóa sinh - Đang chờ lấy mẫu, gồm 3 chỉ số Ure, Creatinin, Glucose)
IF @lk1 IS NOT NULL AND @ureId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.ChiDinhDichVu WHERE soBarcode = ''H15256'' AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.ChiDinhDichVu (
        maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, soLuong, donGia, trangThai,
        thoiGianChiDinh, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
    )
    VALUES
        (@lk1, @ureId, @bsId, @pkId, 1, 40000, ''CHO_THUC_HIEN'', DATEADD(MINUTE, -35, SYSDATETIME()), ''XN261119.9'', ''H15256'', N''Lấy mẫu sinh hóa'', N''Nhịn ăn sáng trước lấy mẫu'', @bsId);

    IF @creId IS NOT NULL
        INSERT INTO dbo.ChiDinhDichVu (
            maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, soLuong, donGia, trangThai,
            thoiGianChiDinh, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
        )
        VALUES
            (@lk1, @creId, @bsId, @pkId, 1, 40000, ''CHO_THUC_HIEN'', DATEADD(MINUTE, -35, SYSDATETIME()), ''XN261119.9'', ''H15256'', N''Lấy mẫu sinh hóa'', N''Đánh giá chức năng thận'', @bsId);

    IF @gluId IS NOT NULL
        INSERT INTO dbo.ChiDinhDichVu (
            maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, soLuong, donGia, trangThai,
            thoiGianChiDinh, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
        )
        VALUES
            (@lk1, @gluId, @bsId, @pkId, 1, 45000, ''CHO_THUC_HIEN'', DATEADD(MINUTE, -35, SYSDATETIME()), ''XN261119.9'', ''H15256'', N''Lấy mẫu sinh hóa'', N''Đường huyết lúc đói'', @bsId);
END;

-- Phiếu 2: Barcode 15254 (Huyết học - Đang chờ lấy mẫu)
IF @lk2 IS NOT NULL AND @ctmId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.ChiDinhDichVu WHERE soBarcode = ''15254'' AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.ChiDinhDichVu (
        maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, soLuong, donGia, trangThai,
        thoiGianChiDinh, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
    )
    VALUES
        (@lk2, @ctmId, @bsId, @pkId, 1, 85000, ''CHO_THUC_HIEN'', DATEADD(MINUTE, -28, SYSDATETIME()), ''XN261119.10'', ''15254'', N''Lấy mẫu huyết học'', N''Ống EDTA nắp tím 2ml'', @bsId);
END;

-- Phiếu 3: Barcode 15255 (Men gan AST + ALT - Đang lấy mẫu)
IF @lk2 IS NOT NULL AND @astId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.ChiDinhDichVu WHERE soBarcode = ''15255'' AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.ChiDinhDichVu (
        maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien, soLuong, donGia, trangThai,
        thoiGianChiDinh, thoiGianThucHien, thoiGianBatDauLayMau, nguoiLayMau,
        maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
    )
    VALUES
        (@lk2, @astId, @bsId, @pkId, @bsId, 1, 45000, ''DANG_THUC_HIEN'',
         DATEADD(MINUTE, -25, SYSDATETIME()), DATEADD(MINUTE, -10, SYSDATETIME()), DATEADD(MINUTE, -10, SYSDATETIME()), @bsId,
         ''XN261119.11'', ''15255'', N''Lấy mẫu sinh hóa'', N''Kiểm tra men gan'', @bsId);

    IF @altId IS NOT NULL
        INSERT INTO dbo.ChiDinhDichVu (
            maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien, soLuong, donGia, trangThai,
            thoiGianChiDinh, thoiGianThucHien, thoiGianBatDauLayMau, nguoiLayMau,
            maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
        )
        VALUES
            (@lk2, @altId, @bsId, @pkId, @bsId, 1, 45000, ''DANG_THUC_HIEN'',
             DATEADD(MINUTE, -25, SYSDATETIME()), DATEADD(MINUTE, -10, SYSDATETIME()), DATEADD(MINUTE, -10, SYSDATETIME()), @bsId,
             ''XN261119.11'', ''15255'', N''Lấy mẫu sinh hóa'', N''Kiểm tra men gan'', @bsId);
END;

-- Phiếu 4: Barcode U15253 (Nước tiểu - Đang chờ lấy mẫu)
IF @lk3 IS NOT NULL AND @ntId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.ChiDinhDichVu WHERE soBarcode = ''U15253'' AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.ChiDinhDichVu (
        maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, soLuong, donGia, trangThai,
        thoiGianChiDinh, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
    )
    VALUES
        (@lk3, @ntId, @bsId, @pkId, 1, 45000, ''CHO_THUC_HIEN'', DATEADD(MINUTE, -20, SYSDATETIME()), ''XN261119.12'', ''U15253'', N''Lấy mẫu nước tiểu'', N''Lấy nước tiểu giữa dòng'', @bsId);
END;

-- Phiếu 5: Barcode H15252 (Miễn dịch CRP - Đã có kết quả)
IF @lk3 IS NOT NULL AND @crpId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.ChiDinhDichVu WHERE soBarcode = ''H15252'' AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.ChiDinhDichVu (
        maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien, soLuong, donGia, trangThai,
        ketQua, ketLuan, thoiGianChiDinh, thoiGianThucHien, thoiGianBatDauLayMau, thoiGianKetThucLayMau, thoiGianTraKetQua,
        nguoiLayMau, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
    )
    VALUES
        (@lk3, @crpId, @bsId, @pkId, @bsId, 1, 95000, ''DA_CO_KET_QUA'',
         N''hs-CRP: 3.2 mg/L (Bình thường < 5.0 mg/L)'', N''Trong giới hạn bình thường'',
         DATEADD(MINUTE, -50, SYSDATETIME()), DATEADD(MINUTE, -40, SYSDATETIME()), DATEADD(MINUTE, -40, SYSDATETIME()),
         DATEADD(MINUTE, -35, SYSDATETIME()), DATEADD(MINUTE, -15, SYSDATETIME()),
         @bsId, ''XN261119.13'', ''H15252'', N''Lấy mẫu sinh hóa'', N''Theo dõi phản ứng viêm'', @bsId);
END;
';

    -- V21__Lab_Results_Detail_Seed.sql
    SET @step = N'V21__Lab_Results_Detail_Seed.sql';
    EXEC sys.sp_executesql N'
-- V21: Nạp dữ liệu chi tiết kết quả xét nghiệm (ChiTietKetQuaXetNghiem) cho các phiếu đã có kết quả
-- và bổ sung các phiếu xét nghiệm đa chỉ số (Hóa sinh, Huyết học) trong ngày để liên kết đầy đủ màn hình Xét Nghiệm với CSDL.
-- Idempotent: có thể chạy lại nhiều lần an toàn.

DECLARE @bsId INT = ISNULL((SELECT TOP 1 id FROM dbo.NhanVien WHERE isDeleted = 0 ORDER BY id), 1);
DECLARE @pkId INT = ISNULL((SELECT TOP 1 id FROM dbo.PhongKham WHERE isDeleted = 0 ORDER BY id), 1);

DECLARE @ureId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_HS_URE_CRE'' AND isDeleted = 0);
DECLARE @creId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_HS_CREATININ'' AND isDeleted = 0);
DECLARE @gluId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_GLUCOSE'' AND isDeleted = 0);
DECLARE @ctmId INT = (SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE maDichVu = ''XN_CTM'' AND isDeleted = 0);

DECLARE @lk1 INT = (SELECT TOP 1 id FROM dbo.LuotKham WHERE isDeleted = 0 AND maCoSo = 1 ORDER BY CASE WHEN doiTuongKham = ''BHYT'' THEN 0 ELSE 1 END, id DESC);
DECLARE @lk2 INT = (SELECT TOP 1 id FROM dbo.LuotKham WHERE isDeleted = 0 AND maCoSo = 1 AND id <> ISNULL(@lk1, 0) ORDER BY id DESC);

-- 1. Bổ sung chi tiết ChiTietKetQuaXetNghiem cho phiếu H15252 (Định lượng CRP)
DECLARE @cdCrp INT = (SELECT TOP 1 id FROM dbo.ChiDinhDichVu WHERE soBarcode = ''H15252'' AND isDeleted = 0);
IF @cdCrp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.ChiTietKetQuaXetNghiem WHERE maChiDinhDichVu = @cdCrp AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdBy)
    VALUES (@cdCrp, N''Định lượng CRP (hs-CRP) [Máu]'', N''3.2'', N''mg/L'', N''0.0 - 5.0'', N''Bình thường'', @bsId);
END;

-- 2. Bổ sung chi tiết ChiTietKetQuaXetNghiem cho phiếu H01001 (Tổng phân tích tế bào máu 18 thông số)
DECLARE @cdCtmOld INT = (SELECT TOP 1 id FROM dbo.ChiDinhDichVu WHERE soBarcode = ''H01001'' AND isDeleted = 0);
IF @cdCtmOld IS NOT NULL
BEGIN
    UPDATE dbo.ChiDinhDichVu
    SET ketQua = N''WBC: 7.2 G/L; RBC: 4.6 T/L; Hb: 141 g/L; HCT: 42.0 %; PLT: 255 G/L'',
        ketLuan = N''Công thức máu trong giới hạn bình thường'',
        thoiGianBatDauLayMau = COALESCE(thoiGianBatDauLayMau, thoiGianThucHien, thoiGianChiDinh),
        thoiGianKetThucLayMau = COALESCE(thoiGianKetThucLayMau, thoiGianTraKetQua, thoiGianChiDinh),
        nguoiLayMau = COALESCE(nguoiLayMau, bacSiThucHien, @bsId)
    WHERE id = @cdCtmOld AND (ketQua IS NULL OR LTRIM(RTRIM(ketQua)) = '''');

    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietKetQuaXetNghiem WHERE maChiDinhDichVu = @cdCtmOld AND isDeleted = 0)
    BEGIN
        INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdBy)
        VALUES
            (@cdCtmOld, N''Số lượng bạch cầu (WBC)'', N''7.2'', N''G/L'', N''4.0 - 10.0'', N''Bình thường'', @bsId),
            (@cdCtmOld, N''Số lượng hồng cầu (RBC)'', N''4.6'', N''T/L'', N''3.8 - 5.5'', N''Bình thường'', @bsId),
            (@cdCtmOld, N''Huyết sắc tố (Hb)'', N''141'', N''g/L'', N''120 - 160'', N''Bình thường'', @bsId),
            (@cdCtmOld, N''Hematocrit (HCT)'', N''42.0'', N''%'', N''35.0 - 47.0'', N''Bình thường'', @bsId),
            (@cdCtmOld, N''Số lượng tiểu cầu (PLT)'', N''255'', N''G/L'', N''150 - 450'', N''Bình thường'', @bsId);
    END;
END;

-- 3. Bổ sung chi tiết ChiTietKetQuaXetNghiem cho phiếu H00009 (HBsAg)
DECLARE @cdHbs INT = (SELECT TOP 1 id FROM dbo.ChiDinhDichVu WHERE soBarcode = ''H00009'' AND isDeleted = 0);
IF @cdHbs IS NOT NULL
BEGIN
    UPDATE dbo.ChiDinhDichVu
    SET ketQua = N''Âm tính (S/CO = 0.28)'',
        ketLuan = N''HBsAg Âm tính'',
        thoiGianBatDauLayMau = COALESCE(thoiGianBatDauLayMau, thoiGianThucHien, thoiGianChiDinh),
        thoiGianKetThucLayMau = COALESCE(thoiGianKetThucLayMau, thoiGianTraKetQua, thoiGianChiDinh),
        nguoiLayMau = COALESCE(nguoiLayMau, bacSiThucHien, @bsId)
    WHERE id = @cdHbs AND (ketQua IS NULL OR LTRIM(RTRIM(ketQua)) = '''');

    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietKetQuaXetNghiem WHERE maChiDinhDichVu = @cdHbs AND isDeleted = 0)
    BEGIN
        INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdBy)
        VALUES (@cdHbs, N''HBsAg test nhanh / miễn dịch'', N''Âm tính (0.28)'', N''S/CO'', N''< 1.0 (Âm tính)'', N''Bình thường'', @bsId);
    END;
END;

-- 4. Tạo thêm phiếu Barcode 15258 (Huyết học 18 thông số đã có kết quả chi tiết hôm nay)
IF @lk1 IS NOT NULL AND @ctmId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.ChiDinhDichVu WHERE soBarcode = ''15258'' AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.ChiDinhDichVu (
        maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien, soLuong, donGia, trangThai,
        ketQua, ketLuan, thoiGianChiDinh, thoiGianThucHien, thoiGianBatDauLayMau, thoiGianKetThucLayMau, thoiGianTraKetQua,
        nguoiLayMau, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
    )
    VALUES (
        @lk1, @ctmId, @bsId, @pkId, @bsId, 1, 85000, ''DA_CO_KET_QUA'',
        N''WBC: 6.8 G/L; RBC: 4.5 T/L; Hb: 138 g/L; HCT: 41.2 %; PLT: 240 G/L'',
        N''Các chỉ số huyết học trong giới hạn bình thường'',
        DATEADD(MINUTE, -65, SYSDATETIME()), DATEADD(MINUTE, -55, SYSDATETIME()),
        DATEADD(MINUTE, -58, SYSDATETIME()), DATEADD(MINUTE, -55, SYSDATETIME()), DATEADD(MINUTE, -30, SYSDATETIME()),
        @bsId, ''XN261119.14'', ''15258'', N''Lấy mẫu huyết học'', N''Tổng phân tích tế bào máu ngoại vi'', @bsId
    );

    DECLARE @cd15258 INT = SCOPE_IDENTITY();
    IF @cd15258 IS NOT NULL
    BEGIN
        INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdBy)
        VALUES
            (@cd15258, N''Số lượng bạch cầu (WBC)'', N''6.8'', N''G/L'', N''4.0 - 10.0'', N''Bình thường'', @bsId),
            (@cd15258, N''Số lượng hồng cầu (RBC)'', N''4.5'', N''T/L'', N''3.8 - 5.5'', N''Bình thường'', @bsId),
            (@cd15258, N''Huyết sắc tố (Hb)'', N''138'', N''g/L'', N''120 - 160'', N''Bình thường'', @bsId),
            (@cd15258, N''Hematocrit (HCT)'', N''41.2'', N''%'', N''35.0 - 47.0'', N''Bình thường'', @bsId),
            (@cd15258, N''Số lượng tiểu cầu (PLT)'', N''240'', N''G/L'', N''150 - 450'', N''Bình thường'', @bsId);
    END;
END;

-- 5. Tạo thêm phiếu Barcode H15257 (Hóa sinh 3 chỉ số đã có kết quả hôm nay để đối chiếu và vẽ biểu đồ)
IF @lk2 IS NOT NULL AND @ureId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.ChiDinhDichVu WHERE soBarcode = ''H15257'' AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.ChiDinhDichVu (
        maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien, soLuong, donGia, trangThai,
        ketQua, ketLuan, thoiGianChiDinh, thoiGianThucHien, thoiGianBatDauLayMau, thoiGianKetThucLayMau, thoiGianTraKetQua,
        nguoiLayMau, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
    )
    VALUES (
        @lk2, @ureId, @bsId, @pkId, @bsId, 1, 40000, ''DA_CO_KET_QUA'',
        N''5.1 mmol/L'', N''Bình thường'',
        DATEADD(MINUTE, -75, SYSDATETIME()), DATEADD(MINUTE, -65, SYSDATETIME()),
        DATEADD(MINUTE, -68, SYSDATETIME()), DATEADD(MINUTE, -65, SYSDATETIME()), DATEADD(MINUTE, -40, SYSDATETIME()),
        @bsId, ''XN261119.15'', ''H15257'', N''Lấy mẫu sinh hóa'', N''Chức năng thận - đường huyết'', @bsId
    );
    DECLARE @cdUre257 INT = SCOPE_IDENTITY();
    IF @cdUre257 IS NOT NULL
        INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdBy)
        VALUES (@cdUre257, N''Định lượng Ure máu [Máu]'', N''5.1'', N''mmol/L'', N''2.5 - 7.5'', N''Bình thường'', @bsId);

    IF @creId IS NOT NULL
    BEGIN
        INSERT INTO dbo.ChiDinhDichVu (
            maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien, soLuong, donGia, trangThai,
            ketQua, ketLuan, thoiGianChiDinh, thoiGianThucHien, thoiGianBatDauLayMau, thoiGianKetThucLayMau, thoiGianTraKetQua,
            nguoiLayMau, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
        )
        VALUES (
            @lk2, @creId, @bsId, @pkId, @bsId, 1, 40000, ''DA_CO_KET_QUA'',
            N''82 µmol/L'', N''Bình thường'',
            DATEADD(MINUTE, -75, SYSDATETIME()), DATEADD(MINUTE, -65, SYSDATETIME()),
            DATEADD(MINUTE, -68, SYSDATETIME()), DATEADD(MINUTE, -65, SYSDATETIME()), DATEADD(MINUTE, -40, SYSDATETIME()),
            @bsId, ''XN261119.15'', ''H15257'', N''Lấy mẫu sinh hóa'', N''Chức năng thận - đường huyết'', @bsId
        );
        DECLARE @cdCre257 INT = SCOPE_IDENTITY();
        IF @cdCre257 IS NOT NULL
            INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdBy)
            VALUES (@cdCre257, N''Định lượng Creatinin máu [Máu]'', N''82'', N''µmol/L'', N''53 - 106'', N''Bình thường'', @bsId);
    END;

    IF @gluId IS NOT NULL
    BEGIN
        INSERT INTO dbo.ChiDinhDichVu (
            maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien, soLuong, donGia, trangThai,
            ketQua, ketLuan, thoiGianChiDinh, thoiGianThucHien, thoiGianBatDauLayMau, thoiGianKetThucLayMau, thoiGianTraKetQua,
            nguoiLayMau, maPhieuChiDinh, soBarcode, noiLayMau, ghiChuChiDinh, createdBy
        )
        VALUES (
            @lk2, @gluId, @bsId, @pkId, @bsId, 1, 45000, ''DA_CO_KET_QUA'',
            N''5.6 mmol/L'', N''Bình thường'',
            DATEADD(MINUTE, -75, SYSDATETIME()), DATEADD(MINUTE, -65, SYSDATETIME()),
            DATEADD(MINUTE, -68, SYSDATETIME()), DATEADD(MINUTE, -65, SYSDATETIME()), DATEADD(MINUTE, -40, SYSDATETIME()),
            @bsId, ''XN261119.15'', ''H15257'', N''Lấy mẫu sinh hóa'', N''Chức năng thận - đường huyết'', @bsId
        );
        DECLARE @cdGlu257 INT = SCOPE_IDENTITY();
        IF @cdGlu257 IS NOT NULL
            INSERT INTO dbo.ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, createdBy)
            VALUES (@cdGlu257, N''Định lượng Glucose máu'', N''5.6'', N''mmol/L'', N''3.9 - 6.4'', N''Bình thường'', @bsId);
    END;
END;
';

    -- V22__Add_ChiTietHoaDon_Payer_Split_And_PhieuHoanTra.sql
    SET @step = N'V22__Add_ChiTietHoaDon_Payer_Split_And_PhieuHoanTra.sql';
    EXEC sys.sp_executesql N'
-- ============================================================================
-- V22: BỔ SUNG ĐỐI TƯỢNG THANH TOÁN TỪNG DÒNG CHI TIẾT HÓA ĐƠN & SỔ CÁI PHIẾU HOÀN TRẢ
-- ============================================================================

IF COL_LENGTH(''dbo.ChiTietHoaDon'', ''doiTuongThanhToan'') IS NULL
    ALTER TABLE dbo.ChiTietHoaDon ADD doiTuongThanhToan NVARCHAR(30) NULL;
IF COL_LENGTH(''dbo.ChiTietHoaDon'', ''giaBHYT'') IS NULL
    ALTER TABLE dbo.ChiTietHoaDon ADD giaBHYT DECIMAL(18,2) NOT NULL CONSTRAINT DF_ChiTietHoaDon_GiaBHYT DEFAULT 0;
IF COL_LENGTH(''dbo.ChiTietHoaDon'', ''tyLeHuong'') IS NULL
    ALTER TABLE dbo.ChiTietHoaDon ADD tyLeHuong INT NOT NULL CONSTRAINT DF_ChiTietHoaDon_TyLeHuong DEFAULT 0;
IF COL_LENGTH(''dbo.ChiTietHoaDon'', ''soTienBHYT'') IS NULL
    ALTER TABLE dbo.ChiTietHoaDon ADD soTienBHYT DECIMAL(18,2) NOT NULL CONSTRAINT DF_ChiTietHoaDon_SoTienBHYT DEFAULT 0;
IF COL_LENGTH(''dbo.ChiTietHoaDon'', ''soTienMienGiam'') IS NULL
    ALTER TABLE dbo.ChiTietHoaDon ADD soTienMienGiam DECIMAL(18,2) NOT NULL CONSTRAINT DF_ChiTietHoaDon_SoTienMienGiam DEFAULT 0;
IF COL_LENGTH(''dbo.ChiTietHoaDon'', ''soTienBenhNhan'') IS NULL
    ALTER TABLE dbo.ChiTietHoaDon ADD soTienBenhNhan DECIMAL(18,2) NOT NULL CONSTRAINT DF_ChiTietHoaDon_SoTienBenhNhan DEFAULT 0;
';
    EXEC sys.sp_executesql N'
UPDATE ct
SET ct.doiTuongThanhToan = CASE
        WHEN ISNULL(lk.doiTuongKham, ''THU_PHI'') = ''MIEN_PHI'' THEN N''MIEN_PHI''
        WHEN ISNULL(lk.doiTuongKham, ''THU_PHI'') = ''BHYT'' AND h.soTienBaoHiemChiTra > 0 THEN N''BHYT''
        ELSE N''THU_PHI''
    END,
    ct.soTienMienGiam = CASE
        WHEN ISNULL(lk.doiTuongKham, ''THU_PHI'') = ''MIEN_PHI'' THEN ROUND(ct.soLuong * ct.donGia, 2)
        ELSE ct.soTienMienGiam
    END,
    ct.soTienBenhNhan = CASE
        WHEN ISNULL(lk.doiTuongKham, ''THU_PHI'') = ''MIEN_PHI'' THEN 0
        ELSE ROUND(ct.soLuong * ct.donGia, 2) - ct.soTienBHYT - ct.soTienMienGiam
    END
FROM dbo.ChiTietHoaDon ct
JOIN dbo.HoaDon h ON h.id = ct.maHoaDon
LEFT JOIN dbo.LuotKham lk ON lk.id = h.maLuotKham
WHERE ct.doiTuongThanhToan IS NULL;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = ''PhieuHoanTra'')
CREATE TABLE dbo.PhieuHoanTra (
    id INT IDENTITY(1,1) PRIMARY KEY,
    maHoaDon INT NOT NULL,
    soTien DECIMAL(18,2) NOT NULL CONSTRAINT CK_PhieuHoanTra_SoTien CHECK (soTien > 0),
    ngayHoan DATETIME2 NOT NULL DEFAULT GETDATE(),
    phuongThuc VARCHAR(50) NOT NULL DEFAULT ''TIEN_MAT'',
    nguoiHoan INT NOT NULL,
    lyDo NVARCHAR(500) NULL,
    requestId UNIQUEIDENTIFIER NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT GETDATE(),
    createdBy INT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    deletedAt DATETIME2 NULL,
    deletedBy INT NULL,
    CONSTRAINT FK_PhieuHoanTra_HoaDon FOREIGN KEY (maHoaDon) REFERENCES dbo.HoaDon(id),
    CONSTRAINT FK_PhieuHoanTra_NguoiHoan FOREIGN KEY (nguoiHoan) REFERENCES dbo.NhanVien(id)
);
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT * FROM sys.indexes WHERE name = ''UX_PhieuHoanTra_Request'' AND object_id = OBJECT_ID(''dbo.PhieuHoanTra''))
CREATE UNIQUE INDEX UX_PhieuHoanTra_Request ON dbo.PhieuHoanTra(requestId) WHERE requestId IS NOT NULL;
';
    EXEC sys.sp_executesql N'
CREATE OR ALTER TRIGGER dbo.TR_PhieuHoanTra_AppendOnly
ON dbo.PhieuHoanTra
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM deleted)
        THROW 51016, N''Phiếu hoàn trả là chứng từ bất biến; không được sửa hoặc xóa.'', 1;
END;
';

    -- V23__Service_Configuration.sql
    SET @step = N'V23__Service_Configuration.sql';
    EXEC sys.sp_executesql N'
-- Optional screen settings live beside the existing catalog; existing orders and tariffs are preserved.
IF OBJECT_ID(N''dbo.DichVuCauHinh'', N''U'') IS NULL
BEGIN
    CREATE TABLE dbo.DichVuCauHinh (
        maDichVu INT NOT NULL PRIMARY KEY,
        giaTriXml NVARCHAR(MAX) NOT NULL,
        updatedAt DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        updatedBy INT NOT NULL,
        CONSTRAINT FK_DichVuCauHinh_DanhMuc FOREIGN KEY(maDichVu) REFERENCES dbo.DanhMucDichVu(id)
    );
END;
';

    -- V24__Cabinet_Transfer_Lifecycle.sql
    SET @step = N'V24__Cabinet_Transfer_Lifecycle.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

CREATE TABLE dbo.TuTrucChuyenKho (
    maPhieuXuat INT NOT NULL PRIMARY KEY,
    maCoSo INT NOT NULL,
    maKhoa INT NOT NULL,
    trangThai VARCHAR(40) NOT NULL,
    lyDo NVARCHAR(500) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NOT NULL,
    approvedAt DATETIME2 NULL,
    approvedBy INT NULL,
    issuedAt DATETIME2 NULL,
    issuedBy INT NULL,
    receivedAt DATETIME2 NULL,
    receivedBy INT NULL,
    CONSTRAINT FK_TuTrucChuyenKho_Phieu FOREIGN KEY (maPhieuXuat) REFERENCES dbo.PhieuXuatKho(id),
    CONSTRAINT FK_TuTrucChuyenKho_CoSo FOREIGN KEY (maCoSo) REFERENCES dbo.CoSo(id),
    CONSTRAINT FK_TuTrucChuyenKho_Khoa FOREIGN KEY (maKhoa) REFERENCES dbo.Khoa(id),
    CONSTRAINT CK_TuTrucChuyenKho_Status CHECK (trangThai IN
        (''REQUESTED'',''PARTIALLY_APPROVED'',''APPROVED'',''PARTIALLY_ISSUED'',''ISSUED'',''PARTIALLY_RECEIVED'',''RECEIVED'',''CANCELLED'',''REVERSED''))
);

CREATE TABLE dbo.TuTrucChuyenKhoDong (
    id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maPhieuXuat INT NOT NULL,
    maItem INT NOT NULL,
    soLuongYeuCau DECIMAL(18,4) NOT NULL,
    soLuongDuyet DECIMAL(18,4) NOT NULL DEFAULT 0,
    soLuongXuat DECIMAL(18,4) NOT NULL DEFAULT 0,
    soLuongNhan DECIMAL(18,4) NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT FK_TuTrucChuyenKhoDong_Phieu FOREIGN KEY (maPhieuXuat) REFERENCES dbo.TuTrucChuyenKho(maPhieuXuat),
    CONSTRAINT FK_TuTrucChuyenKhoDong_Item FOREIGN KEY (maItem) REFERENCES dbo.Item(id),
    CONSTRAINT CK_TuTrucChuyenKhoDong_Quantity CHECK (
        soLuongYeuCau > 0 AND soLuongDuyet >= 0 AND soLuongDuyet <= soLuongYeuCau
        AND soLuongXuat >= 0 AND soLuongXuat <= soLuongDuyet
        AND soLuongNhan >= 0 AND soLuongNhan <= soLuongXuat)
);
CREATE INDEX IX_TuTrucChuyenKhoDong_Phieu ON dbo.TuTrucChuyenKhoDong(maPhieuXuat, id);

CREATE TABLE dbo.TuTrucChuyenKhoLo (
    id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maDong INT NOT NULL,
    maTonKhoXuat INT NOT NULL,
    maTonKhoNhan INT NULL,
    soLuongXuat DECIMAL(18,4) NOT NULL,
    soLuongNhan DECIMAL(18,4) NOT NULL DEFAULT 0,
    lyDoChenhLech NVARCHAR(500) NULL,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT FK_TuTrucChuyenKhoLo_Dong FOREIGN KEY (maDong) REFERENCES dbo.TuTrucChuyenKhoDong(id),
    CONSTRAINT FK_TuTrucChuyenKhoLo_LoXuat FOREIGN KEY (maTonKhoXuat) REFERENCES dbo.TonKho(id),
    CONSTRAINT FK_TuTrucChuyenKhoLo_LoNhan FOREIGN KEY (maTonKhoNhan) REFERENCES dbo.TonKho(id),
    CONSTRAINT CK_TuTrucChuyenKhoLo_Quantity CHECK (soLuongXuat > 0 AND soLuongNhan >= 0 AND soLuongNhan <= soLuongXuat)
);
CREATE INDEX IX_TuTrucChuyenKhoLo_Dong ON dbo.TuTrucChuyenKhoLo(maDong, id);

CREATE TABLE dbo.TuTrucChuyenKhoThaoTac (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maPhieuXuat INT NOT NULL,
    operationKey UNIQUEIDENTIFIER NOT NULL,
    hanhDong VARCHAR(40) NOT NULL,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NOT NULL,
    CONSTRAINT FK_TuTrucChuyenKhoThaoTac_Phieu FOREIGN KEY (maPhieuXuat) REFERENCES dbo.TuTrucChuyenKho(maPhieuXuat),
    CONSTRAINT UQ_TuTrucChuyenKhoThaoTac_Operation UNIQUE (operationKey),
    CONSTRAINT CK_TuTrucChuyenKhoThaoTac_Action CHECK (hanhDong IN (''CREATE'',''APPROVE'',''ISSUE'',''RECEIVE'',''CANCEL'',''REVERSE''))
);

CREATE TABLE dbo.TuTrucChuyenKhoNhan (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maThaoTac BIGINT NOT NULL,
    maPhanBo INT NOT NULL,
    soLuongNhan DECIMAL(18,4) NOT NULL,
    lyDoChenhLech NVARCHAR(500) NULL,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NOT NULL,
    CONSTRAINT FK_TuTrucChuyenKhoNhan_ThaoTac FOREIGN KEY (maThaoTac) REFERENCES dbo.TuTrucChuyenKhoThaoTac(id),
    CONSTRAINT FK_TuTrucChuyenKhoNhan_PhanBo FOREIGN KEY (maPhanBo) REFERENCES dbo.TuTrucChuyenKhoLo(id),
    CONSTRAINT CK_TuTrucChuyenKhoNhan_Quantity CHECK (soLuongNhan >= 0),
    CONSTRAINT UQ_TuTrucChuyenKhoNhan_Operation_Lot UNIQUE (maThaoTac,maPhanBo)
);

-- Tách quyền theo thao tác. Chưa có grant nghĩa là từ chối mặc định.
INSERT INTO dbo.MaTranPhanQuyen(maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, g.phanHe, g.hanhDong, ''KHOA_PHONG'', 1
FROM (VALUES
    (N''ADMIN'', ''INVENTORY'', ''DUYET''),
    (N''ADMIN'', ''INVENTORY'', ''DAO_GIAO_DICH''),
    (N''ADMIN'', ''INVENTORY'', ''XEM''),
    (N''PHARMACIST'', ''INVENTORY'', ''XUAT_KHO''),
    (N''PHARMACIST'', ''INVENTORY'', ''XEM''),
    (N''DOCTOR'', ''INVENTORY'', ''NHAN_KHO''),
    (N''DOCTOR'', ''INVENTORY'', ''XEM'')
) g(roleName, phanHe, hanhDong)
JOIN dbo.VaiTro v ON v.tenVaiTro = g.roleName
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.MaTranPhanQuyen p
    WHERE p.maVaiTro = v.id AND p.phanHe = g.phanHe AND p.hanhDong = g.hanhDong AND p.isDeleted = 0
);
';

    -- V25__Cabinet_Par_Configuration.sql
    SET @step = N'V25__Cabinet_Par_Configuration.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

CREATE TABLE dbo.TuTrucDinhMuc (
    id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maCoSo INT NOT NULL,
    maKhoa INT NOT NULL,
    maKho INT NOT NULL,
    maItem INT NOT NULL,
    soLuongToiThieu DECIMAL(18,4) NOT NULL,
    soLuongMucTieu DECIMAL(18,4) NOT NULL,
    soLuongToiDa DECIMAL(18,4) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NOT NULL,
    updatedAt DATETIME2 NULL,
    updatedBy INT NULL,
    isDeleted BIT NOT NULL DEFAULT 0,
    CONSTRAINT FK_TuTrucDinhMuc_CoSo FOREIGN KEY (maCoSo) REFERENCES dbo.CoSo(id),
    CONSTRAINT FK_TuTrucDinhMuc_Khoa FOREIGN KEY (maKhoa) REFERENCES dbo.Khoa(id),
    CONSTRAINT FK_TuTrucDinhMuc_Kho FOREIGN KEY (maKho) REFERENCES dbo.Kho(id),
    CONSTRAINT FK_TuTrucDinhMuc_Item FOREIGN KEY (maItem) REFERENCES dbo.Item(id),
    CONSTRAINT CK_TuTrucDinhMuc_Quantity CHECK (
        soLuongToiThieu >= 0 AND soLuongMucTieu >= soLuongToiThieu
        AND soLuongToiDa >= soLuongMucTieu)
);
CREATE UNIQUE INDEX UX_TuTrucDinhMuc_Active ON dbo.TuTrucDinhMuc(maCoSo,maKhoa,maKho,maItem)
    WHERE isDeleted=0;
';

    -- V26__Cabinet_Department_Scope.sql
    SET @step = N'V26__Cabinet_Department_Scope.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

CREATE TABLE dbo.TuTrucKhoKhoa (
    id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maCoSo INT NOT NULL,
    maKhoa INT NOT NULL,
    maKho INT NOT NULL,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NULL,
    CONSTRAINT FK_TuTrucKhoKhoa_CoSo FOREIGN KEY (maCoSo) REFERENCES dbo.CoSo(id),
    CONSTRAINT FK_TuTrucKhoKhoa_Khoa FOREIGN KEY (maKhoa) REFERENCES dbo.Khoa(id),
    CONSTRAINT FK_TuTrucKhoKhoa_Kho FOREIGN KEY (maKho) REFERENCES dbo.Kho(id),
    CONSTRAINT UQ_TuTrucKhoKhoa UNIQUE (maCoSo,maKhoa,maKho)
);
CREATE INDEX IX_TuTrucKhoKhoa_Kho ON dbo.TuTrucKhoKhoa(maKho,maCoSo,maKhoa);

-- Safe bootstrap only where the existing warehouse owner has exactly one active
-- department in the same facility. Ambiguous/unassigned cabinets need admin mapping.
WITH OwnerDepartment AS (
    SELECT k.id maKho,k.maCoSo,nk.maKhoa,
           COUNT(*) OVER(PARTITION BY k.id) departmentCount
    FROM dbo.Kho k
    JOIN dbo.NhanVienKhoa nk ON nk.maNhanVien=k.maNguoiPhuTrach AND nk.isDeleted=0
    JOIN dbo.Khoa d ON d.id=nk.maKhoa AND d.maCoSo=k.maCoSo AND d.hoatDong=1 AND d.isDeleted=0
    WHERE k.isDeleted=0 AND k.trangThai=''HOAT_DONG'' AND k.loaiKho LIKE ''TU[_]TRUC%''
)
INSERT dbo.TuTrucKhoKhoa(maCoSo,maKhoa,maKho)
SELECT maCoSo,maKhoa,maKho FROM OwnerDepartment WHERE departmentCount=1;

INSERT dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep)
SELECT r.id,''INVENTORY'',''SUA'',''KHOA_PHONG'',1
FROM dbo.VaiTro r
WHERE r.tenVaiTro=N''ADMIN'' AND NOT EXISTS(
    SELECT 1 FROM dbo.MaTranPhanQuyen p
    WHERE p.maVaiTro=r.id AND p.phanHe=''INVENTORY'' AND p.hanhDong=''SUA'' AND p.isDeleted=0
);
';

    -- V27__Inventory_Operation_Payload_Fingerprint.sql
    SET @step = N'V27__Inventory_Operation_Payload_Fingerprint.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

ALTER TABLE dbo.TuTrucChuyenKhoThaoTac ADD payloadHash CHAR(64) NULL;
CREATE INDEX IX_TuTrucChuyenKhoThaoTac_KeyAction ON dbo.TuTrucChuyenKhoThaoTac(operationKey,hanhDong)
    INCLUDE(maPhieuXuat,payloadHash);
';

    -- V28__Service_Consumption_And_Demand_Model.sql
    SET @step = N'V28__Service_Consumption_And_Demand_Model.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

CREATE TABLE dbo.DichVuVatTuHaoPhi (
    id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maDichVu INT NOT NULL,
    maCoSo INT NOT NULL,
    maKhoa INT NOT NULL,
    maKho INT NOT NULL,
    stage VARCHAR(32) NOT NULL,
    rounding BIT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    updatedAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    updatedBy INT NOT NULL,
    CONSTRAINT FK_DichVuVatTuHaoPhi_DichVu FOREIGN KEY(maDichVu) REFERENCES dbo.DanhMucDichVu(id),
    CONSTRAINT FK_DichVuVatTuHaoPhi_CoSo FOREIGN KEY(maCoSo) REFERENCES dbo.CoSo(id),
    CONSTRAINT FK_DichVuVatTuHaoPhi_Khoa FOREIGN KEY(maKhoa) REFERENCES dbo.Khoa(id),
    CONSTRAINT FK_DichVuVatTuHaoPhi_Kho FOREIGN KEY(maKho) REFERENCES dbo.Kho(id),
    CONSTRAINT UQ_DichVuVatTuHaoPhi_Scope UNIQUE(maDichVu,maCoSo,maKhoa,maKho),
    CONSTRAINT CK_DichVuVatTuHaoPhi_Stage CHECK(stage IN (''ORDER'',''START'',''RESULT'',''ISSUE'',''EXECUTION_TIME''))
);
CREATE TABLE dbo.DichVuVatTuHaoPhiDong (
    id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maCauHinh INT NOT NULL,
    maItem INT NOT NULL,
    soLuongDinhMuc DECIMAL(18,4) NOT NULL,
    donVi NVARCHAR(50) NOT NULL,
    basis VARCHAR(32) NOT NULL DEFAULT ''PER_EXECUTION'',
    CONSTRAINT FK_DichVuVatTuHaoPhiDong_CauHinh FOREIGN KEY(maCauHinh) REFERENCES dbo.DichVuVatTuHaoPhi(id),
    CONSTRAINT FK_DichVuVatTuHaoPhiDong_Item FOREIGN KEY(maItem) REFERENCES dbo.Item(id),
    CONSTRAINT UQ_DichVuVatTuHaoPhiDong_Item UNIQUE(maCauHinh,maItem),
    CONSTRAINT CK_DichVuVatTuHaoPhiDong_Quantity CHECK(soLuongDinhMuc>0),
    CONSTRAINT CK_DichVuVatTuHaoPhiDong_Basis CHECK(basis IN (''PER_EXECUTION'',''PER_SAMPLE'',''PER_BATCH'',''SHARED_QC''))
);

CREATE TABLE dbo.TuTrucTieuHao (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maChiDinhDichVu INT NOT NULL,
    operationKey UNIQUEIDENTIFIER NOT NULL,
    maDichVu INT NOT NULL,
    maCoSo INT NOT NULL,
    maKhoa INT NOT NULL,
    configVersion BIGINT NULL,
    triggerStage VARCHAR(32) NOT NULL,
    trangThai VARCHAR(24) NOT NULL,
    executedAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NOT NULL,
    reason NVARCHAR(500) NULL,
    CONSTRAINT FK_TuTrucTieuHao_ChiDinh FOREIGN KEY(maChiDinhDichVu) REFERENCES dbo.ChiDinhDichVu(id),
    CONSTRAINT FK_TuTrucTieuHao_DichVu FOREIGN KEY(maDichVu) REFERENCES dbo.DanhMucDichVu(id),
    CONSTRAINT FK_TuTrucTieuHao_CoSo FOREIGN KEY(maCoSo) REFERENCES dbo.CoSo(id),
    CONSTRAINT FK_TuTrucTieuHao_Khoa FOREIGN KEY(maKhoa) REFERENCES dbo.Khoa(id),
    CONSTRAINT UQ_TuTrucTieuHao_Order UNIQUE(maChiDinhDichVu),
    CONSTRAINT UQ_TuTrucTieuHao_Operation UNIQUE(operationKey),
    CONSTRAINT CK_TuTrucTieuHao_Status CHECK(trangThai IN (''PENDING'',''POSTED'',''NO_DEFINITION'',''REVERSED''))
);
CREATE TABLE dbo.TuTrucTieuHaoDong (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maTieuHao BIGINT NOT NULL,
    maKho INT NOT NULL,
    maItem INT NOT NULL,
    soLuongDinhMuc DECIMAL(18,4) NOT NULL,
    soLuongThucTe DECIMAL(18,4) NOT NULL,
    donVi NVARCHAR(50) NOT NULL,
    basis VARCHAR(32) NOT NULL,
    trangThai VARCHAR(24) NOT NULL,
    CONSTRAINT FK_TuTrucTieuHaoDong_Header FOREIGN KEY(maTieuHao) REFERENCES dbo.TuTrucTieuHao(id),
    CONSTRAINT FK_TuTrucTieuHaoDong_Kho FOREIGN KEY(maKho) REFERENCES dbo.Kho(id),
    CONSTRAINT FK_TuTrucTieuHaoDong_Item FOREIGN KEY(maItem) REFERENCES dbo.Item(id),
    CONSTRAINT UQ_TuTrucTieuHaoDong_Item UNIQUE(maTieuHao,maKho,maItem),
    CONSTRAINT CK_TuTrucTieuHaoDong_Quantity CHECK(soLuongDinhMuc>0 AND soLuongThucTe>=0),
    CONSTRAINT CK_TuTrucTieuHaoDong_Basis CHECK(basis IN (''PER_EXECUTION'',''PER_SAMPLE'',''PER_BATCH'',''SHARED_QC'')),
    CONSTRAINT CK_TuTrucTieuHaoDong_Status CHECK(trangThai IN (''PENDING'',''POSTED'',''REVERSED''))
);
CREATE TABLE dbo.TuTrucTieuHaoLo (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maDong BIGINT NOT NULL,
    maTonKho INT NOT NULL,
    soLuong DECIMAL(18,4) NOT NULL,
    donGia DECIMAL(18,2) NOT NULL,
    CONSTRAINT FK_TuTrucTieuHaoLo_Dong FOREIGN KEY(maDong) REFERENCES dbo.TuTrucTieuHaoDong(id),
    CONSTRAINT FK_TuTrucTieuHaoLo_TonKho FOREIGN KEY(maTonKho) REFERENCES dbo.TonKho(id),
    CONSTRAINT CK_TuTrucTieuHaoLo_Quantity CHECK(soLuong>0)
);
CREATE INDEX IX_TuTrucTieuHao_Status ON dbo.TuTrucTieuHao(trangThai,maCoSo,maKhoa,executedAt);
CREATE INDEX IX_TuTrucTieuHaoDong_Item ON dbo.TuTrucTieuHaoDong(maKho,maItem,trangThai);

CREATE TABLE dbo.TuTrucNhuCauBu (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maTieuHaoDong BIGINT NOT NULL,
    maCoSo INT NOT NULL,
    maKhoa INT NOT NULL,
    maKho INT NOT NULL,
    maItem INT NOT NULL,
    soLuongCoTheBu DECIMAL(18,4) NOT NULL,
    soLuongDaClaim DECIMAL(18,4) NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    trangThai VARCHAR(16) NOT NULL DEFAULT ''OPEN'',
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT FK_TuTrucNhuCauBu_TieuHao FOREIGN KEY(maTieuHaoDong) REFERENCES dbo.TuTrucTieuHaoDong(id),
    CONSTRAINT FK_TuTrucNhuCauBu_CoSo FOREIGN KEY(maCoSo) REFERENCES dbo.CoSo(id),
    CONSTRAINT FK_TuTrucNhuCauBu_Khoa FOREIGN KEY(maKhoa) REFERENCES dbo.Khoa(id),
    CONSTRAINT FK_TuTrucNhuCauBu_Kho FOREIGN KEY(maKho) REFERENCES dbo.Kho(id),
    CONSTRAINT FK_TuTrucNhuCauBu_Item FOREIGN KEY(maItem) REFERENCES dbo.Item(id),
    CONSTRAINT UQ_TuTrucNhuCauBu_Source UNIQUE(maTieuHaoDong),
    CONSTRAINT CK_TuTrucNhuCauBu_Quantity CHECK(soLuongCoTheBu>0 AND soLuongDaClaim>=0 AND soLuongDaClaim<=soLuongCoTheBu),
    CONSTRAINT CK_TuTrucNhuCauBu_Status CHECK(trangThai IN (''OPEN'',''PARTIAL'',''CLAIMED'',''CLOSED''))
);
CREATE TABLE dbo.TuTrucNhuCauBuClaim (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    maNhuCauBu BIGINT NOT NULL,
    maDongChuyenKho INT NOT NULL,
    soLuongClaim DECIMAL(18,4) NOT NULL,
    createdAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    createdBy INT NOT NULL,
    CONSTRAINT FK_TuTrucNhuCauBuClaim_Demand FOREIGN KEY(maNhuCauBu) REFERENCES dbo.TuTrucNhuCauBu(id),
    CONSTRAINT FK_TuTrucNhuCauBuClaim_Line FOREIGN KEY(maDongChuyenKho) REFERENCES dbo.TuTrucChuyenKhoDong(id),
    CONSTRAINT UQ_TuTrucNhuCauBuClaim UNIQUE(maNhuCauBu,maDongChuyenKho),
    CONSTRAINT CK_TuTrucNhuCauBuClaim_Quantity CHECK(soLuongClaim>0)
);
CREATE INDEX IX_TuTrucNhuCauBu_Available ON dbo.TuTrucNhuCauBu(maCoSo,maKhoa,maKho,trangThai,id);
';

    -- V29__Service_Consumption_Permissions.sql
    SET @step = N'V29__Service_Consumption_Permissions.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

INSERT dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep)
SELECT r.id,''INVENTORY'',''GHI_NHAN_TIEU_HAO'',''KHOA_PHONG'',1
FROM (VALUES(N''ADMIN''),(N''DOCTOR''),(N''LAB_TECH'')) expected(roleName)
JOIN dbo.VaiTro r ON r.tenVaiTro=expected.roleName
WHERE NOT EXISTS(SELECT 1 FROM dbo.MaTranPhanQuyen p WHERE p.maVaiTro=r.id AND p.phanHe=''INVENTORY'' AND p.hanhDong=''GHI_NHAN_TIEU_HAO'' AND p.isDeleted=0);

-- Kỹ thuật viên CLS cần đọc định mức/hao phí và báo cáo trong khoa được phân quyền.
INSERT dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep)
SELECT r.id,''INVENTORY'',''XEM'',''KHOA_PHONG'',1
FROM dbo.VaiTro r
WHERE r.tenVaiTro=N''LAB_TECH''
  AND NOT EXISTS(SELECT 1 FROM dbo.MaTranPhanQuyen p WHERE p.maVaiTro=r.id AND p.phanHe=''INVENTORY'' AND p.hanhDong=''XEM'' AND p.phamViDuLieu=''KHOA_PHONG'' AND p.isDeleted=0);
';

    -- V30__Add_Service_Hospital_And_Foreign_Prices.sql
    SET @step = N'V30__Add_Service_Hospital_And_Foreign_Prices.sql';
    EXEC sys.sp_executesql N'
-- Dedicated hospital and foreign price columns on DanhMucDichVu alongside giaBHYT and donGia.
IF COL_LENGTH(N''dbo.DanhMucDichVu'', N''giaVienPhi'') IS NULL
BEGIN
    ALTER TABLE dbo.DanhMucDichVu ADD giaVienPhi DECIMAL(18,2) NULL;
END;
IF COL_LENGTH(N''dbo.DanhMucDichVu'', N''giaNuocNgoai'') IS NULL
BEGIN
    ALTER TABLE dbo.DanhMucDichVu ADD giaNuocNgoai DECIMAL(18,2) NULL;
END;
';

    -- V31__Add_PhieuThu_Report_Metadata.sql
    SET @step = N'V31__Add_PhieuThu_Report_Metadata.sql';
    EXEC sys.sp_executesql N'
-- Bo sung thong tin so thu, so truc, loai phieu va trang thai chot so tren dbo.PhieuThu
-- de bao cao doanh thu theo phieu thu loc chinh xac theo nghiep vu.
IF COL_LENGTH(N''dbo.PhieuThu'', N''soThu'') IS NULL
BEGIN
    ALTER TABLE dbo.PhieuThu ADD soThu NVARCHAR(100) NULL;
END;

IF COL_LENGTH(N''dbo.PhieuThu'', N''laSoTruc'') IS NULL
BEGIN
    ALTER TABLE dbo.PhieuThu ADD laSoTruc BIT NOT NULL CONSTRAINT DF_PhieuThu_laSoTruc DEFAULT 0;
END;

IF COL_LENGTH(N''dbo.PhieuThu'', N''loaiPhieu'') IS NULL
BEGIN
    ALTER TABLE dbo.PhieuThu ADD loaiPhieu NVARCHAR(30) NOT NULL CONSTRAINT DF_PhieuThu_loaiPhieu DEFAULT N''THU_TIEN'';
END;

IF COL_LENGTH(N''dbo.PhieuThu'', N''daChotSo'') IS NULL
BEGIN
    ALTER TABLE dbo.PhieuThu ADD daChotSo BIT NOT NULL CONSTRAINT DF_PhieuThu_daChotSo DEFAULT 0;
END;

EXEC(N''
UPDATE pt
SET
    soThu = COALESCE(NULLIF(pt.soThu, N''''''''), N''''Sổ thu chính''''),
    loaiPhieu = CASE
        WHEN ISNULL(h.soTienHoanTra, 0) > 0 THEN N''''HOAN_UNG''''
        WHEN ISNULL(h.soTienTamUng, 0) > 0 THEN N''''TAM_UNG''''
        ELSE N''''THU_TIEN''''
    END,
    daChotSo = CASE
        WHEN UPPER(ISNULL(h.trangThai, N'''''''')) LIKE N''''%DA_CHOT%''''
          OR UPPER(ISNULL(h.trangThai, N'''''''')) LIKE N''''%DA_THANH_TOAN%''''
          OR UPPER(ISNULL(h.trangThai, N'''''''')) LIKE N''''%HOAN_THANH%'''' THEN 1
        ELSE 0
    END
FROM dbo.PhieuThu pt
JOIN dbo.HoaDon h ON h.id = pt.maHoaDon
WHERE pt.isDeleted = 0;
'');
';

    -- V35__Add_Reception_Extra_Fields.sql
    SET @step = N'V35__Add_Reception_Extra_Fields.sql';
    EXEC sys.sp_executesql N'
-- Bổ sung trường ghi chú tiếp đón, ưu tiên tiếp đón và trạng thái xác thực trên dbo.LuotKham
IF COL_LENGTH(N''dbo.LuotKham'', N''ghiChuTiepDon'') IS NULL
BEGIN
    ALTER TABLE dbo.LuotKham ADD ghiChuTiepDon NVARCHAR(500) NULL;
END;

IF COL_LENGTH(N''dbo.LuotKham'', N''uuTienTiepDon'') IS NULL
BEGIN
    ALTER TABLE dbo.LuotKham ADD uuTienTiepDon BIT NOT NULL CONSTRAINT DF_LuotKham_UuTienTiepDon DEFAULT 0;
END;

IF COL_LENGTH(N''dbo.LuotKham'', N''xacThucTrangThai'') IS NULL
BEGIN
    ALTER TABLE dbo.LuotKham ADD xacThucTrangThai NVARCHAR(60) NULL;
END;

IF COL_LENGTH(N''dbo.LuotKham'', N''xacThucGhiChu'') IS NULL
BEGIN
    ALTER TABLE dbo.LuotKham ADD xacThucGhiChu NVARCHAR(255) NULL;
END;
';

    -- V36__Add_Service_Display_Order_And_Doc_Signatures.sql
    SET @step = N'V36__Add_Service_Display_Order_And_Doc_Signatures.sql';
    EXEC sys.sp_executesql N'
-- V36: Bổ sung thứ tự hiển thị danh mục dịch vụ kỹ thuật & bảng lưu ký duyệt tài liệu lâm sàng
IF COL_LENGTH(N''dbo.DanhMucDichVu'', N''thuTuHienThi'') IS NULL
BEGIN
    ALTER TABLE dbo.DanhMucDichVu ADD thuTuHienThi INT NULL;
END;
';
    EXEC sys.sp_executesql N'
IF OBJECT_ID(N''dbo.KyDuyetTaiLieu'', N''U'') IS NULL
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
        trangThai VARCHAR(30) NOT NULL DEFAULT ''DA_KY_DUYET'',
        ghiChu NVARCHAR(500) NULL,
        createdAt DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        createdBy INT NULL,
        isDeleted BIT NOT NULL DEFAULT 0
    );
    CREATE INDEX IX_KyDuyetTaiLieu_Ref ON dbo.KyDuyetTaiLieu(loaiTaiLieu, maThamChieu) WHERE isDeleted = 0;
END;
';

    -- V37__Grant_Admin_Full_Cross_Department_Access.sql
    SET @step = N'V37__Grant_Admin_Full_Cross_Department_Access.sql';
    EXEC sys.sp_executesql N'
-- V37: Bổ sung quyền còn thiếu và phạm vi khoa cho vai trò ADMIN.
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
';
    EXEC sys.sp_executesql N'
DECLARE @adminRoleId INT = (SELECT TOP 1 id FROM dbo.VaiTro WHERE tenVaiTro = ''ADMIN'' AND isDeleted = 0);

IF @adminRoleId IS NOT NULL
BEGIN
    DECLARE @Grants TABLE (phanHe VARCHAR(50), hanhDong VARCHAR(50));
    INSERT INTO @Grants VALUES
        (''INVENTORY'', ''XUAT_KHO''),
        (''INVENTORY'', ''NHAN_KHO''),
        (''INVENTORY'', ''XOA''),
        (''SYSTEM'',    ''AUDIT_READ''),
        (''SYSTEM'',    ''DUYET''),
        (''SYSTEM'',    ''XOA''),
        (''CLS'',       ''DUYET''),
        (''CLS'',       ''XOA''),
        (''BILLING'',   ''DUYET''),
        (''BILLING'',   ''XOA''),
        (''BILLING'',   ''IN''),
        (''BILLING'',   ''XUAT_FILE''),
        (''PRESCRIPTION'', ''DUYET''),
        (''PRESCRIPTION'', ''XOA''),
        (''PRESCRIPTION'', ''XUAT_KHO''),
        (''APPOINTMENT'',  ''DUYET''),
        (''APPOINTMENT'',  ''XOA''),
        (''CATALOG'',      ''DUYET''),
        (''CATALOG'',      ''XOA''),
        (''PATIENT'',      ''XOA''),
        (''RECEPTION'',    ''DUYET''),
        (''RECEPTION'',    ''XOA''),
        (''REPORT'',       ''XEM''),
        (''REPORT'',       ''IN''),
        (''REPORT'',       ''XUAT_FILE'');

    INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdAt, isDeleted)
    SELECT @adminRoleId, g.phanHe, g.hanhDong, ''KHOA_PHONG'', 1, SYSDATETIME(), 0
    FROM @Grants g
    WHERE NOT EXISTS (
        SELECT 1 FROM dbo.MaTranPhanQuyen m
        WHERE m.maVaiTro = @adminRoleId AND m.phanHe = g.phanHe AND m.hanhDong = g.hanhDong AND m.isDeleted = 0
    );
END;
';
    EXEC sys.sp_executesql N'
-- Gán các tài khoản ADMIN vào đầy đủ tất cả khoa đang hoạt động để chuyển khoa hoặc thao tác liên khoa không bị chặn
INSERT INTO dbo.NhanVienKhoa (maNhanVien, maKhoa)
SELECT DISTINCT nv.id, k.id
FROM dbo.NhanVien nv
JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro AND vt.tenVaiTro = ''ADMIN'' AND vt.isDeleted = 0
CROSS JOIN dbo.Khoa k
WHERE nv.isDeleted = 0 AND k.isDeleted = 0 AND k.hoatDong = 1
  AND NOT EXISTS (
      SELECT 1 FROM dbo.NhanVienKhoa nk WHERE nk.maNhanVien = nv.id AND nk.maKhoa = k.id
  );
';

    -- V38__Track_Manual_Payroll_Amounts.sql
    SET @step = N'V38__Track_Manual_Payroll_Amounts.sql';
    EXEC sys.sp_executesql N'
-- NULL trên dòng cũ giữ nguyên giá trị đã lưu vì chưa có lịch sử nguồn của từng khoản.
-- Dòng mới mặc định lấy phụ cấp hồ sơ và thù lao từ lượt khám.
IF COL_LENGTH(''dbo.BangLuong'', ''phuCapThuCong'') IS NULL
    ALTER TABLE dbo.BangLuong ADD phuCapThuCong BIT NULL
        CONSTRAINT DF_BangLuong_PhuCapThuCong DEFAULT (0);
IF COL_LENGTH(''dbo.BangLuong'', ''thuLaoKhamThuCong'') IS NULL
    ALTER TABLE dbo.BangLuong ADD thuLaoKhamThuCong BIT NULL
        CONSTRAINT DF_BangLuong_ThuLaoKhamThuCong DEFAULT (0);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.KyLuong'')
               AND name = N''IX_KyLuong_Active_Year_Month'')
    CREATE INDEX IX_KyLuong_Active_Year_Month
        ON dbo.KyLuong (nam, thang) INCLUDE (daChot) WHERE isDeleted = 0;
';

    -- V39__Grant_Scoped_Doctor_EMR_Print.sql
    SET @step = N'V39__Grant_Scoped_Doctor_EMR_Print.sql';
    EXEC sys.sp_executesql N'
-- Mở quyền in ngoại trú cho vai trò bác sĩ đã được xem bệnh án trong khoa.
-- Giữ nguyên quyền in đã cấu hình, kể cả bản ghi từ chối.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT r.id, ''EMR'', ''IN'', ''KHOA_PHONG'', 1
FROM dbo.VaiTro r
JOIN dbo.MaTranPhanQuyen v
    ON v.maVaiTro = r.id AND v.phanHe = ''EMR'' AND v.hanhDong = ''XEM''
    AND v.duocPhep = 1 AND v.phamViDuLieu = ''KHOA_PHONG'' AND v.isDeleted = 0
WHERE r.tenVaiTro = ''DOCTOR'' AND r.isDeleted = 0
    AND NOT EXISTS (
        SELECT 1 FROM dbo.MaTranPhanQuyen p
        WHERE p.maVaiTro = r.id AND p.phanHe = ''EMR'' AND p.hanhDong = ''IN'' AND p.isDeleted = 0
    );
';

    -- V40__Track_Manual_Payroll_Deduction.sql
    SET @step = N'V40__Track_Manual_Payroll_Deduction.sql';
    EXEC sys.sp_executesql N'
-- NULL trên dòng cũ giữ nguyên khấu trừ đã lưu; dòng mới mặc định tự tính từ ChamCong (26 ngày = 208 giờ/tháng).
IF COL_LENGTH(''dbo.BangLuong'', ''khauTruThuCong'') IS NULL
    ALTER TABLE dbo.BangLuong ADD khauTruThuCong BIT NULL
        CONSTRAINT DF_BangLuong_KhauTruThuCong DEFAULT (0);
';

    -- V41__Create_Payroll_Policy_Config.sql
    SET @step = N'V41__Create_Payroll_Policy_Config.sql';
    EXEC sys.sp_executesql N'
-- Bảng cấu hình tham số lương theo vai trò và/hoặc khoa (đơn giá lượt khám, công chuẩn, OT, ca trực, chuyên cần, BHXH).
IF OBJECT_ID(N''dbo.CauHinhThamSoLuong'', N''U'') IS NULL
BEGIN
    CREATE TABLE dbo.CauHinhThamSoLuong (
        id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        maVaiTro INT NULL,
        maKhoa INT NULL,
        donGiaLuotKham DECIMAL(18,2) NOT NULL CONSTRAINT DF_CauHinhLuong_DonGiaKham DEFAULT (30000),
        soNgayCongChuan DECIMAL(6,2) NOT NULL CONSTRAINT DF_CauHinhLuong_NgayCong DEFAULT (26),
        soGioCongChuan DECIMAL(6,2) NOT NULL CONSTRAINT DF_CauHinhLuong_GioCong DEFAULT (208),
        heSoTangCa DECIMAL(6,2) NOT NULL CONSTRAINT DF_CauHinhLuong_HeSoOT DEFAULT (1.50),
        phuCapCaTruc DECIMAL(18,2) NOT NULL CONSTRAINT DF_CauHinhLuong_PhuCapTruc DEFAULT (0),
        thuongChuyenCan DECIMAL(18,2) NOT NULL CONSTRAINT DF_CauHinhLuong_ChuyenCan DEFAULT (0),
        tyLeBhxh DECIMAL(6,4) NOT NULL CONSTRAINT DF_CauHinhLuong_TyLeBHXH DEFAULT (0.0000),
        hoatDong BIT NOT NULL CONSTRAINT DF_CauHinhLuong_HoatDong DEFAULT (1),
        isDeleted BIT NOT NULL CONSTRAINT DF_CauHinhLuong_IsDeleted DEFAULT (0),
        createdAt DATETIME2 NOT NULL CONSTRAINT DF_CauHinhLuong_CreatedAt DEFAULT (SYSUTCDATETIME()),
        createdBy INT NULL,
        updatedAt DATETIME2 NULL,
        updatedBy INT NULL,
        version INT NOT NULL CONSTRAINT DF_CauHinhLuong_Version DEFAULT (1),
        CONSTRAINT FK_CauHinhThamSoLuong_VaiTro FOREIGN KEY (maVaiTro) REFERENCES dbo.VaiTro(id),
        CONSTRAINT FK_CauHinhThamSoLuong_Khoa FOREIGN KEY (maKhoa) REFERENCES dbo.Khoa(id),
        CONSTRAINT CK_CauHinhThamSoLuong_PositiveWork CHECK (soNgayCongChuan > 0 AND soGioCongChuan > 0),
        CONSTRAINT CK_CauHinhThamSoLuong_NonNegative CHECK (
            donGiaLuotKham >= 0 AND heSoTangCa >= 0 AND phuCapCaTruc >= 0
            AND thuongChuyenCan >= 0 AND tyLeBhxh >= 0 AND tyLeBhxh <= 1
        )
    );
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.CauHinhThamSoLuong'')
               AND name = N''UX_CauHinhThamSoLuong_Role_Dept'')
    CREATE UNIQUE INDEX UX_CauHinhThamSoLuong_Role_Dept
        ON dbo.CauHinhThamSoLuong (maVaiTro, maKhoa) WHERE isDeleted = 0;

IF NOT EXISTS (SELECT 1 FROM dbo.CauHinhThamSoLuong WHERE maVaiTro IS NULL AND maKhoa IS NULL AND isDeleted = 0)
    INSERT INTO dbo.CauHinhThamSoLuong
        (maVaiTro, maKhoa, donGiaLuotKham, soNgayCongChuan, soGioCongChuan, heSoTangCa, phuCapCaTruc, thuongChuyenCan, tyLeBhxh, hoatDong)
    VALUES (NULL, NULL, 30000, 26, 208, 1.50, 0, 0, 0.0000, 1);
';

    -- V42__Add_Unit_Conversion_Columns.sql
    SET @step = N'V42__Add_Unit_Conversion_Columns.sql';
    EXEC sys.sp_executesql N'
-- ============================================================================
-- V42: Lưu đơn vị giao dịch và tỷ lệ quy đổi trên chi tiết nhập / xuất kho
-- Tồn kho (TonKho) và sổ kho (InventoryTransaction) tiếp tục hạch toán theo
-- đơn vị cơ bản (Item.donViCoBan) để bảo toàn báo cáo XNT và doanh thu.
-- ============================================================================

IF COL_LENGTH(''dbo.ChiTietNhapKho'', ''donViGiaoDich'') IS NULL
    ALTER TABLE dbo.ChiTietNhapKho ADD donViGiaoDich NVARCHAR(50) NULL;

IF COL_LENGTH(''dbo.ChiTietNhapKho'', ''tyLeQuyDoi'') IS NULL
    ALTER TABLE dbo.ChiTietNhapKho ADD tyLeQuyDoi DECIMAL(18,4) NOT NULL CONSTRAINT DF_ChiTietNhapKho_tyLeQuyDoi DEFAULT 1;

IF COL_LENGTH(''dbo.ChiTietNhapKho'', ''soLuongGiaoDich'') IS NULL
    ALTER TABLE dbo.ChiTietNhapKho ADD soLuongGiaoDich DECIMAL(18,4) NULL;

IF COL_LENGTH(''dbo.ChiTietNhapKho'', ''donGiaGiaoDich'') IS NULL
    ALTER TABLE dbo.ChiTietNhapKho ADD donGiaGiaoDich DECIMAL(18,2) NULL;

IF COL_LENGTH(''dbo.ChiTietXuatKho'', ''donViGiaoDich'') IS NULL
    ALTER TABLE dbo.ChiTietXuatKho ADD donViGiaoDich NVARCHAR(50) NULL;

IF COL_LENGTH(''dbo.ChiTietXuatKho'', ''tyLeQuyDoi'') IS NULL
    ALTER TABLE dbo.ChiTietXuatKho ADD tyLeQuyDoi DECIMAL(18,4) NOT NULL CONSTRAINT DF_ChiTietXuatKho_tyLeQuyDoi DEFAULT 1;

IF COL_LENGTH(''dbo.ChiTietXuatKho'', ''soLuongGiaoDich'') IS NULL
    ALTER TABLE dbo.ChiTietXuatKho ADD soLuongGiaoDich DECIMAL(18,4) NULL;

IF COL_LENGTH(''dbo.ChiTietXuatKho'', ''donGiaGiaoDich'') IS NULL
    ALTER TABLE dbo.ChiTietXuatKho ADD donGiaGiaoDich DECIMAL(18,2) NULL;
';

    -- V43__Grant_Admin_Full_Operational_Permissions.sql
    SET @step = N'V43__Grant_Admin_Full_Operational_Permissions.sql';
    EXEC sys.sp_executesql N'
-- ============================================================================
-- V43: Cấp đầy đủ quyền nghiệp vụ (XEM/TAO/SUA/DUYET/IN/XUAT_FILE) cho vai trò ADMIN
-- để tài khoản quản trị có thể mở và thao tác xuyên suốt mọi phân hệ.
-- ============================================================================
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
';
    EXEC sys.sp_executesql N'
DECLARE @adminRoleId INT = (SELECT TOP 1 id FROM dbo.VaiTro WHERE tenVaiTro = ''ADMIN'' AND isDeleted = 0);

IF @adminRoleId IS NOT NULL
BEGIN
    DECLARE @Grants TABLE (phanHe VARCHAR(50), hanhDong VARCHAR(50));
    INSERT INTO @Grants VALUES
        (''APPOINTMENT'',  ''XEM''),
        (''APPOINTMENT'',  ''TAO''),
        (''APPOINTMENT'',  ''SUA''),
        (''BILLING'',      ''XEM''),
        (''BILLING'',      ''TAO''),
        (''BILLING'',      ''SUA''),
        (''CLS'',          ''XEM''),
        (''CLS'',          ''TAO''),
        (''CLS'',          ''SUA''),
        (''EMR'',          ''XEM''),
        (''EMR'',          ''TAO''),
        (''EMR'',          ''SUA''),
        (''EMR'',          ''DUYET''),
        (''EMR'',          ''IN''),
        (''INVENTORY'',    ''TAO''),
        (''PATIENT'',      ''XEM''),
        (''PATIENT'',      ''TAO''),
        (''PATIENT'',      ''SUA''),
        (''PRESCRIPTION'', ''XEM''),
        (''PRESCRIPTION'', ''TAO''),
        (''PRESCRIPTION'', ''SUA''),
        (''RECEPTION'',    ''XEM''),
        (''RECEPTION'',    ''TAO''),
        (''RECEPTION'',    ''SUA''),
        (''RECEPTION'',    ''IN''),
        (''RECEPTION'',    ''XUAT_FILE'');

    INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdAt, isDeleted)
    SELECT @adminRoleId, g.phanHe, g.hanhDong, ''KHOA_PHONG'', 1, SYSDATETIME(), 0
    FROM @Grants g
    WHERE NOT EXISTS (
        SELECT 1 FROM dbo.MaTranPhanQuyen m
        WHERE m.maVaiTro = @adminRoleId
          AND m.phanHe = g.phanHe
          AND m.hanhDong = g.hanhDong
          AND m.isDeleted = 0
    );
END;
';

    -- V44__Extend_Employee_Profile_Fields.sql
    SET @step = N'V44__Extend_Employee_Profile_Fields.sql';
    EXEC sys.sp_executesql N'
-- ============================================================================
-- V44: Bổ sung thông tin pháp lý, chuyên môn y tế, hợp đồng lao động và
-- tài khoản thanh toán lương cho hồ sơ nhân viên (dbo.NhanVien).
-- ============================================================================

IF COL_LENGTH(''dbo.NhanVien'', ''soCccd'') IS NULL
    ALTER TABLE dbo.NhanVien ADD soCccd NVARCHAR(20) NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''ngayCapCccd'') IS NULL
    ALTER TABLE dbo.NhanVien ADD ngayCapCccd DATE NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''noiCapCccd'') IS NULL
    ALTER TABLE dbo.NhanVien ADD noiCapCccd NVARCHAR(150) NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''lienHeKhanCap'') IS NULL
    ALTER TABLE dbo.NhanVien ADD lienHeKhanCap NVARCHAR(200) NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''trinhDoChuyenMon'') IS NULL
    ALTER TABLE dbo.NhanVien ADD trinhDoChuyenMon NVARCHAR(100) NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''chuyenKhoa'') IS NULL
    ALTER TABLE dbo.NhanVien ADD chuyenKhoa NVARCHAR(100) NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''ngayCapCchn'') IS NULL
    ALTER TABLE dbo.NhanVien ADD ngayCapCchn DATE NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''ngayHetHanCchn'') IS NULL
    ALTER TABLE dbo.NhanVien ADD ngayHetHanCchn DATE NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''loaiHopDong'') IS NULL
    ALTER TABLE dbo.NhanVien ADD loaiHopDong NVARCHAR(50) NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''ngayHetHanHopDong'') IS NULL
    ALTER TABLE dbo.NhanVien ADD ngayHetHanHopDong DATE NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''soTaiKhoanNganHang'') IS NULL
    ALTER TABLE dbo.NhanVien ADD soTaiKhoanNganHang NVARCHAR(50) NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''tenNganHang'') IS NULL
    ALTER TABLE dbo.NhanVien ADD tenNganHang NVARCHAR(100) NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''maSoThueCaNhan'') IS NULL
    ALTER TABLE dbo.NhanVien ADD maSoThueCaNhan NVARCHAR(30) NULL;

IF COL_LENGTH(''dbo.NhanVien'', ''soSoBhxh'') IS NULL
    ALTER TABLE dbo.NhanVien ADD soSoBhxh NVARCHAR(30) NULL;
';

    -- V45__Consolidate_Pharmacy_Warehouses.sql
    SET @step = N'V45__Consolidate_Pharmacy_Warehouses.sql';
    EXEC sys.sp_executesql N'
-- Consolidate general pharmacy warehouses per facility. Cabinet stock remains separate.
SET XACT_ABORT ON;
SET NOCOUNT ON;

DECLARE @now datetime2 = SYSDATETIME();
DECLARE @central TABLE (facilityId int PRIMARY KEY, warehouseId int UNIQUE);

INSERT INTO @central(facilityId,warehouseId)
SELECT maCoSo,id
FROM (
    SELECT id,maCoSo,ROW_NUMBER() OVER (PARTITION BY maCoSo ORDER BY
        CASE loaiKho WHEN ''KHO_TONG'' THEN 0 WHEN ''TONG_HOP'' THEN 1
                     WHEN ''KHO_LE'' THEN 2 WHEN ''THUOC'' THEN 3 ELSE 4 END,id) AS rank
    FROM dbo.Kho WITH (UPDLOCK,HOLDLOCK)
    WHERE isDeleted=0 AND trangThai=''HOAT_DONG''
      AND loaiKho IN (''KHO_TONG'',''TONG_HOP'',''KHO_LE'',''THUOC'',''VAT_TU'')
) ranked
WHERE rank=1;

UPDATE k SET loaiKho=''KHO_TONG'',
    tenKho=CASE WHEN k.loaiKho IN (''KHO_TONG'',''TONG_HOP'') THEN k.tenKho ELSE N''Kho Tổng Trung Tâm'' END,
    updatedAt=@now,version=version+1
FROM dbo.Kho k JOIN @central c ON c.warehouseId=k.id
WHERE k.loaiKho<>''KHO_TONG'';

DECLARE @retired TABLE (warehouseId int PRIMARY KEY, centralId int NOT NULL);
INSERT INTO @retired
SELECT k.id,c.warehouseId
FROM dbo.Kho k JOIN @central c ON c.facilityId=k.maCoSo AND c.warehouseId<>k.id
WHERE k.isDeleted=0 AND k.loaiKho IN (''KHO_TONG'',''TONG_HOP'',''KHO_LE'',''THUOC'',''VAT_TU'');

IF EXISTS (SELECT 1 FROM dbo.TonKho t WITH (UPDLOCK,HOLDLOCK)
           JOIN @retired r ON r.warehouseId=t.maKho WHERE t.isDeleted=0 AND t.soLuongTon<0)
    THROW 51245,N''Kho cần gom có lô tồn âm. Kiểm tra tồn trước khi chuyển.'',1;

DECLARE @moved TABLE (
    lotId int PRIMARY KEY, sourceId int, targetId int, itemId int, batch varchar(50), expiry date,
    quantity decimal(18,4), cost decimal(18,2), sale decimal(18,2)
);
-- Keep the old lot identifiers for previously posted receipts, issues and ledger rows.
UPDATE t SET soLuongTon=0,updatedAt=@now,version=version+1
OUTPUT deleted.id,deleted.maKho,r.centralId,deleted.maItem,deleted.soLo,deleted.hanSuDung,
       deleted.soLuongTon,deleted.giaNhap,deleted.giaBan INTO @moved
FROM dbo.TonKho t JOIN @retired r ON r.warehouseId=t.maKho
WHERE t.isDeleted=0 AND t.soLuongTon>0;

DECLARE @documents TABLE (id int PRIMARY KEY, sourceId int UNIQUE, code varchar(50));
INSERT dbo.PhieuXuatKho (soPhieuXuat,maKhoXuat,maKhoNhan,loaiXuat,ngayXuat,tongTien,trangThaiNoiBo,ghiChu,createdAt)
OUTPUT inserted.id,inserted.maKhoXuat,inserted.soPhieuXuat INTO @documents
SELECT CONCAT(''GOM-KHO-V45-'',sourceId),sourceId,targetId,''CHUYEN_KHO'',@now,
       SUM(quantity*cost),''DA_NHAN'',N''Gom tồn về Kho Tổng Trung Tâm'',@now
FROM @moved GROUP BY sourceId,targetId;

DECLARE @received TABLE (oldLot int PRIMARY KEY, newLot int NOT NULL);
MERGE dbo.TonKho AS target
USING @moved AS source ON 1=0
WHEN NOT MATCHED THEN
    INSERT (maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan,createdAt)
    VALUES (source.targetId,source.itemId,source.batch,source.expiry,source.quantity,source.cost,source.sale,@now)
OUTPUT source.lotId,inserted.id INTO @received;

INSERT dbo.ChiTietXuatKho (maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdAt)
SELECT d.id,m.itemId,m.lotId,m.quantity,m.cost,@now
FROM @moved m JOIN @documents d ON d.sourceId=m.sourceId;

INSERT dbo.InventoryTransaction (maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,
    tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt)
SELECT m.sourceId,m.itemId,m.lotId,''XUAT_CHUYEN_KHO'',-m.quantity,m.quantity,0,@now,d.code,@now
FROM @moved m JOIN @documents d ON d.sourceId=m.sourceId
UNION ALL
SELECT m.targetId,m.itemId,r.newLot,''NHAP_CHUYEN_KHO'',m.quantity,0,m.quantity,@now,d.code,@now
FROM @moved m JOIN @received r ON r.oldLot=m.lotId JOIN @documents d ON d.sourceId=m.sourceId;

UPDATE d SET maKhoXuat=c.warehouseId,updatedAt=@now,version=version+1
FROM dbo.DonThuoc d JOIN @central c ON c.facilityId=d.maCoSo
LEFT JOIN @retired r ON r.warehouseId=d.maKhoXuat AND r.centralId=c.warehouseId
WHERE d.isDeleted=0 AND d.trangThai IN (''TAM'',''DA_DUYET'')
  AND (d.maKhoXuat IS NULL OR r.warehouseId IS NOT NULL);

UPDATE k SET trangThai=''NGUNG_HOAT_DONG'',updatedAt=@now,version=version+1
FROM dbo.Kho k JOIN @retired r ON r.warehouseId=k.id
WHERE k.trangThai<>''NGUNG_HOAT_DONG'';
';

    -- V46__Grant_Employee_Facilities_From_Departments.sql
    SET @step = N'V46__Grant_Employee_Facilities_From_Departments.sql';
    EXEC sys.sp_executesql N'
-- Ensure each active employee can access the facility containing their assigned department.
INSERT INTO dbo.PhanQuyenCoSo (maNhanVien, maCoSo, createdAt)
SELECT DISTINCT nv.id, k.maCoSo, SYSUTCDATETIME()
FROM dbo.NhanVien nv
JOIN dbo.NhanVienKhoa nk ON nk.maNhanVien = nv.id AND nk.isDeleted = 0
JOIN dbo.Khoa k ON k.id = nk.maKhoa AND k.isDeleted = 0 AND k.hoatDong = 1
JOIN dbo.CoSo cs ON cs.id = k.maCoSo AND cs.isDeleted = 0 AND cs.hoatDong = 1
WHERE nv.isDeleted = 0 AND nv.hoatDong = 1
  AND NOT EXISTS (
      SELECT 1 FROM dbo.PhanQuyenCoSo pq
      WHERE pq.maNhanVien = nv.id AND pq.maCoSo = k.maCoSo AND pq.isDeleted = 0
  );
';

    -- V47__Separate_Inpatient_Bed_Assignments.sql
    SET @step = N'V47__Separate_Inpatient_Bed_Assignments.sql';
    EXEC sys.sp_executesql N'
CREATE TABLE dbo.PhanGiuongNoiTru (
    maLuotKham INT NOT NULL PRIMARY KEY REFERENCES dbo.LuotKham(id),
    tenBuong NVARCHAR(120) NOT NULL,
    maGiuong NVARCHAR(50) NOT NULL,
    ghiChu NVARCHAR(500) NULL,
    dangSuDung BIT NOT NULL DEFAULT 1,
    updatedAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    updatedBy INT NULL REFERENCES dbo.NhanVien(id)
);
CREATE INDEX IX_PhanGiuongNoiTru_Occupancy
    ON dbo.PhanGiuongNoiTru(tenBuong, maGiuong, dangSuDung);
';
    EXEC sys.sp_executesql N'
-- Copy the exact format written by the old bed form and preserve the original summary.
INSERT INTO dbo.PhanGiuongNoiTru(maLuotKham,tenBuong,maGiuong,ghiChu,dangSuDung)
SELECT l.id, parts.ward,
       CASE WHEN notePos.position>0 THEN LEFT(parts.bed,notePos.position-1) ELSE parts.bed END,
       CASE WHEN notePos.position>0 THEN SUBSTRING(parts.bed,notePos.position+2,CASE WHEN LEN(parts.bed)-notePos.position-2>=0 THEN LEN(parts.bed)-notePos.position-2 ELSE 0 END) END,
       CASE WHEN l.isDeleted=1 OR l.trangThai=''DA_HUY'' THEN 0 ELSE 1 END
FROM dbo.LuotKham l
CROSS APPLY (SELECT CHARINDEX(N'' | Giường: '',l.tomTatBenhAn) AS position) separator
CROSS APPLY (SELECT
    SUBSTRING(l.tomTatBenhAn,8,CASE WHEN separator.position>=8 THEN separator.position-8 ELSE 0 END) AS ward,
    LTRIM(RTRIM(SUBSTRING(l.tomTatBenhAn,separator.position+11,1000))) AS bed) parts
CROSS APPLY (SELECT CHARINDEX(N'' ('',parts.bed) AS position) notePos
WHERE l.tomTatBenhAn LIKE N''Buồng: % | Giường: %''
  AND LEN(parts.ward) BETWEEN 1 AND 120
  AND LEN(CASE WHEN notePos.position>0 THEN LEFT(parts.bed,notePos.position-1) ELSE parts.bed END) BETWEEN 1 AND 50
  AND (notePos.position=0 OR (RIGHT(parts.bed,1)=N'')'' AND LEN(parts.bed)-notePos.position-2 BETWEEN 0 AND 500));
';

    -- V48__Add_Department_Treatment_Intake.sql
    SET @step = N'V48__Add_Department_Treatment_Intake.sql';
    EXEC sys.sp_executesql N'
IF OBJECT_ID(N''dbo.TiepNhanDieuTri'', N''U'') IS NULL
BEGIN
    CREATE TABLE dbo.TiepNhanDieuTri (
        maLuotKhamNguon INT NOT NULL PRIMARY KEY REFERENCES dbo.LuotKham(id),
        maKhoaDich INT NOT NULL REFERENCES dbo.Khoa(id),
        loaiDieuTri VARCHAR(20) NOT NULL CHECK (loaiDieuTri IN (''NGOAI_TRU'',''NOI_TRU'')),
        trangThai VARCHAR(20) NOT NULL CHECK (trangThai IN (''CHO_TIEP_NHAN'',''DA_TIEP_NHAN'',''DA_HUY'')),
        chiDinhLuc DATETIME2 NOT NULL,
        chiDinhBoi INT NOT NULL REFERENCES dbo.NhanVien(id),
        tiepNhanLuc DATETIME2 NULL,
        tiepNhanBoi INT NULL REFERENCES dbo.NhanVien(id),
        maLuotKhamDich INT NULL REFERENCES dbo.LuotKham(id),
        CONSTRAINT CK_TiepNhanDieuTri_XacNhan CHECK (
            (trangThai=''DA_TIEP_NHAN'' AND tiepNhanLuc IS NOT NULL AND tiepNhanBoi IS NOT NULL AND maLuotKhamDich IS NOT NULL)
            OR (trangThai<>''DA_TIEP_NHAN'' AND tiepNhanLuc IS NULL AND tiepNhanBoi IS NULL AND maLuotKhamDich IS NULL)
        )
    );
    CREATE UNIQUE INDEX UX_TiepNhanDieuTri_LuotDich
        ON dbo.TiepNhanDieuTri(maLuotKhamDich) WHERE maLuotKhamDich IS NOT NULL;
    CREATE INDEX IX_TiepNhanDieuTri_KhoaTrangThai
        ON dbo.TiepNhanDieuTri(maKhoaDich, trangThai, chiDinhLuc);
END;
';

    -- V49__Grant_Director_Departments_In_Assigned_Facilities.sql
    SET @step = N'V49__Grant_Director_Departments_In_Assigned_Facilities.sql';
    EXEC sys.sp_executesql N'
-- Director access follows the approved position and facility assignment.
-- Department heads keep their existing assignments. No patient/password data is changed.
INSERT INTO dbo.NhanVienKhoa(maNhanVien,maKhoa,createdBy)
SELECT DISTINCT nv.id,k.id,nv.id
FROM dbo.NhanVien nv
JOIN dbo.ChucVu cv ON cv.id=nv.maChucVu AND cv.isDeleted=0
JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id AND nvt.isDeleted=0
JOIN dbo.VaiTro vt ON vt.id=nvt.maVaiTro AND vt.tenVaiTro=''ADMIN'' AND vt.isDeleted=0
JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien=nv.id AND pq.isDeleted=0
JOIN dbo.CoSo cs ON cs.id=pq.maCoSo AND cs.isDeleted=0 AND cs.hoatDong=1
JOIN dbo.Khoa k ON k.maCoSo=cs.id AND k.isDeleted=0 AND k.hoatDong=1
WHERE nv.isDeleted=0 AND nv.hoatDong=1 AND cv.tenChucVu=N''Giám đốc chuyên môn''
  AND NOT EXISTS(SELECT 1 FROM dbo.NhanVienKhoa nk
                 WHERE nk.maNhanVien=nv.id AND nk.maKhoa=k.id AND nk.isDeleted=0);
';

    -- V50__Admin_All_Operational_Functions_And_Departments.sql
    SET @step = N'V50__Admin_All_Operational_Functions_And_Departments.sql';
    EXEC sys.sp_executesql N'
-- ADMIN remains the full operational testing role, independent of job title.
-- Only active facilities already assigned to the employee are included.
INSERT INTO dbo.NhanVienKhoa(maNhanVien,maKhoa,createdBy)
SELECT DISTINCT nv.id,k.id,nv.id
FROM dbo.NhanVien nv
JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id AND nvt.isDeleted=0
JOIN dbo.VaiTro vt ON vt.id=nvt.maVaiTro AND vt.tenVaiTro=''ADMIN'' AND vt.isDeleted=0
JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien=nv.id AND pq.isDeleted=0
JOIN dbo.CoSo cs ON cs.id=pq.maCoSo AND cs.isDeleted=0 AND cs.hoatDong=1
JOIN dbo.Khoa k ON k.maCoSo=cs.id AND k.isDeleted=0 AND k.hoatDong=1
WHERE nv.isDeleted=0 AND nv.hoatDong=1
  AND NOT EXISTS(SELECT 1 FROM dbo.NhanVienKhoa nk
                 WHERE nk.maNhanVien=nv.id AND nk.maKhoa=k.id AND nk.isDeleted=0);

-- Inherit every implemented operational grant, including future grants present at migration time.
INSERT INTO dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep)
SELECT a.id,g.phanHe,g.hanhDong,''KHOA_PHONG'',1
FROM dbo.VaiTro a
CROSS JOIN (
    SELECT DISTINCT phanHe,hanhDong FROM dbo.MaTranPhanQuyen WHERE isDeleted=0 AND duocPhep=1
    UNION SELECT ''EMR'',''MO_KHOA_EMR''
) g
WHERE a.tenVaiTro=''ADMIN'' AND a.isDeleted=0
  AND NOT EXISTS(SELECT 1 FROM dbo.MaTranPhanQuyen m
                 WHERE m.maVaiTro=a.id AND m.phanHe=g.phanHe AND m.hanhDong=g.hanhDong AND m.isDeleted=0);

UPDATE m SET duocPhep=1,phamViDuLieu=''KHOA_PHONG'',updatedAt=SYSUTCDATETIME(),version=m.version+1
FROM dbo.MaTranPhanQuyen m
JOIN dbo.VaiTro a ON a.id=m.maVaiTro AND a.tenVaiTro=''ADMIN'' AND a.isDeleted=0
WHERE m.isDeleted=0 AND (m.duocPhep=0 OR m.phamViDuLieu<>''KHOA_PHONG'');
';

    -- V51__Retire_Unused_Auto_Logout_Parameter.sql
    SET @step = N'V51__Retire_Unused_Auto_Logout_Parameter.sql';
    EXEC sys.sp_executesql N'
-- Session expiry uses SESSION_IDLE_TIMEOUT_MINUTES and SESSION_ABSOLUTE_TIMEOUT_HOURS.
-- Retire the unused setting without changing either active session timeout.
-- Keep its old value for history; configuration readers exclude soft-deleted rows.
UPDATE dbo.ThamSoHeThong
SET isDeleted = 1,
    deletedAt = SYSUTCDATETIME(),
    updatedAt = SYSUTCDATETIME(),
    version = version + 1
WHERE maThamSo = ''AUTO_LOGOUT_MINUTES''
  AND isDeleted = 0;
';

    -- V52__Chuan_Hoa_Ma_Phan_Quyen_Tieng_Viet.sql
    SET @step = N'V52__Chuan_Hoa_Ma_Phan_Quyen_Tieng_Viet.sql';
    EXEC sys.sp_executesql N'
SET NOCOUNT ON;

DECLARE @QuyenDaChuanHoa TABLE (
    maVaiTro INT NOT NULL,
    phanHe VARCHAR(50) NOT NULL,
    hanhDong VARCHAR(50) NOT NULL,
    duocPhep BIT NOT NULL,
    phamViHoTro BIT NOT NULL,
    uuTien TINYINT NOT NULL,
    createdBy INT NULL
);

INSERT INTO @QuyenDaChuanHoa (maVaiTro, phanHe, hanhDong, duocPhep, phamViHoTro, uuTien, createdBy)
SELECT m.maVaiTro,
       CASE UPPER(LTRIM(RTRIM(m.phanHe)))
           WHEN ''HOME'' THEN ''TRANG_CHU''
           WHEN ''CATALOG'' THEN ''DANH_MUC''
           WHEN ''SYSTEM'' THEN ''HE_THONG''
           WHEN ''PATIENT'' THEN ''BENH_NHAN''
           WHEN ''RECEPTION'' THEN ''TIEP_DON''
           WHEN ''APPOINTMENT'' THEN ''LICH_HEN''
           WHEN ''EMR'' THEN ''BENH_AN_DIEN_TU''
           WHEN ''KHAM_BENH'' THEN ''BENH_AN_DIEN_TU''
           WHEN ''EXAMINATION'' THEN ''BENH_AN_DIEN_TU''
           WHEN ''CLS'' THEN ''CAN_LAM_SANG''
           WHEN ''XET_NGHIEM'' THEN ''CAN_LAM_SANG''
           WHEN ''CDHA'' THEN ''CAN_LAM_SANG''
           WHEN ''PARACLINICAL'' THEN ''CAN_LAM_SANG''
           WHEN ''PRESCRIPTION'' THEN ''DON_THUOC''
           WHEN ''INVENTORY'' THEN ''KHO''
           WHEN ''NHA_THUOC'' THEN ''KHO''
           WHEN ''PHARMACY'' THEN ''KHO''
           WHEN ''BILLING'' THEN ''VIEN_PHI''
           WHEN ''THU_NGAN'' THEN ''VIEN_PHI''
           WHEN ''REPORT'' THEN ''BAO_CAO''
           WHEN ''AUDIT'' THEN ''KIEM_TOAN''
           ELSE UPPER(LTRIM(RTRIM(m.phanHe)))
       END,
       h.hanhDong,
       m.duocPhep,
       CASE WHEN UPPER(LTRIM(RTRIM(ISNULL(m.phamViDuLieu, '''')))) IN (''KHOA_PHONG'', ''KHOA'') THEN 1 ELSE 0 END,
       CASE WHEN UPPER(LTRIM(RTRIM(m.phanHe))) IN (
                    ''KHAM_BENH'', ''EXAMINATION'', ''XET_NGHIEM'', ''CDHA'', ''PARACLINICAL'',
                    ''NHA_THUOC'', ''PHARMACY'', ''THU_NGAN''
                ) OR UPPER(LTRIM(RTRIM(m.hanhDong))) IN (''THEM'', ''IN_XUAT'')
                OR UPPER(LTRIM(RTRIM(ISNULL(m.phamViDuLieu, '''')))) <> ''KHOA_PHONG''
            THEN 1 ELSE 0 END,
       m.createdBy
FROM dbo.MaTranPhanQuyen m
CROSS APPLY (
    VALUES
        (CASE UPPER(LTRIM(RTRIM(m.hanhDong)))
             WHEN ''THEM'' THEN ''TAO''
             WHEN ''IN_XUAT'' THEN ''IN''
             WHEN ''XUAT_FILE'' THEN ''XUAT_TEP''
             WHEN ''MO_KHOA_EMR'' THEN ''MO_KHOA_BENH_AN''
             WHEN ''AUDIT_READ'' THEN ''DOC_NHAT_KY_KIEM_TOAN''
             ELSE UPPER(LTRIM(RTRIM(m.hanhDong)))
         END),
        (CASE WHEN UPPER(LTRIM(RTRIM(m.hanhDong))) = ''IN_XUAT'' THEN ''XUAT_TEP'' END)
) h(hanhDong)
WHERE m.isDeleted = 0
  AND h.hanhDong IN (
      ''XEM'', ''TAO'', ''SUA'', ''XOA'', ''DUYET'', ''IN'', ''XUAT_TEP'',
      ''MO_KHOA_BENH_AN'', ''DOC_NHAT_KY_KIEM_TOAN'', ''XUAT_KHO'',
      ''NHAN_KHO'', ''DAO_GIAO_DICH'', ''GHI_NHAN_TIEU_HAO''
  );

UPDATE dbo.MaTranPhanQuyen
SET isDeleted = 1,
    deletedAt = SYSUTCDATETIME(),
    updatedAt = SYSUTCDATETIME(),
    version = version + 1
WHERE isDeleted = 0;

-- Uu tien quyen da dung duoc truoc day khi dong tu man hinh cu bi trung ma.
WITH QuyenTheoUuTien AS (
    SELECT *,
           MIN(uuTien) OVER (PARTITION BY maVaiTro, phanHe, hanhDong) AS uuTienCaoNhat
    FROM @QuyenDaChuanHoa
)
INSERT INTO dbo.MaTranPhanQuyen
    (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdBy, updatedAt, version)
SELECT maVaiTro,
       phanHe,
       hanhDong,
       ''KHOA_PHONG'',
       CONVERT(BIT, MIN(CASE WHEN duocPhep = 1 AND phamViHoTro = 1 THEN 1 ELSE 0 END)),
       MIN(createdBy),
       SYSUTCDATETIME(),
       1
FROM QuyenTheoUuTien
WHERE uuTien = uuTienCaoNhat
GROUP BY maVaiTro, phanHe, hanhDong;

-- Duy tri quyen ghi tien su cho cac vai tro lam sang da co quyen xem benh nhan.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, ''TIEN_SU_BENH'', hanhDong.ma, ''KHOA_PHONG'', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES (''TAO''), (''SUA'')) hanhDong(ma)
WHERE v.tenVaiTro IN (''ADMIN'', ''DOCTOR'')
  AND v.isDeleted = 0
  AND EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id AND m.phanHe = ''BENH_NHAN'' AND m.hanhDong = ''XEM''
        AND m.duocPhep = 1 AND m.isDeleted = 0
  )
  AND NOT EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id
        AND m.phanHe = ''TIEN_SU_BENH''
        AND m.hanhDong = hanhDong.ma
        AND m.isDeleted = 0
  );

-- Ghi ro cac quyen Nhan su truoc day ADMIN su dung mac dinh.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, ''NHAN_SU'', hanhDong.ma, ''KHOA_PHONG'', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES (''TAO''), (''SUA''), (''DUYET''), (''IN''), (''XUAT_TEP'')) hanhDong(ma)
WHERE v.tenVaiTro = ''ADMIN'' AND v.isDeleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id AND m.phanHe = ''NHAN_SU'' AND m.hanhDong = hanhDong.ma AND m.isDeleted = 0
  );
';

    -- V53__Add_Purchase_Order_And_Stocktake.sql
    SET @step = N'V53__Add_Purchase_Order_And_Stocktake.sql';
    EXEC sys.sp_executesql N'
IF OBJECT_ID(N''dbo.DonDatHang'', N''U'') IS NULL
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
';
    EXEC sys.sp_executesql N'
IF OBJECT_ID(N''dbo.ChiTietDonDatHang'', N''U'') IS NULL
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
';
    EXEC sys.sp_executesql N'
IF OBJECT_ID(N''dbo.KiemKe'', N''U'') IS NULL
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
';
    EXEC sys.sp_executesql N'
IF OBJECT_ID(N''dbo.KiemKeDem'', N''U'') IS NULL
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
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.DonDatHang'') AND name=N''UX_DonDatHang_So'')
    CREATE UNIQUE INDEX UX_DonDatHang_So ON dbo.DonDatHang(soDonDatHang) WHERE isDeleted=0;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.ChiTietDonDatHang'') AND name=N''IX_ChiTietDonDatHang_Parent'')
    CREATE INDEX IX_ChiTietDonDatHang_Parent ON dbo.ChiTietDonDatHang(maDonDatHang);
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.KiemKeDem'') AND name=N''UX_KiemKeDem_Lo'')
    CREATE UNIQUE INDEX UX_KiemKeDem_Lo ON dbo.KiemKeDem(maKiemKe,maTonKho) WHERE isDeleted=0;
';

    -- V54__Separate_Operational_Permissions.sql
    SET @step = N'V54__Separate_Operational_Permissions.sql';
    EXEC sys.sp_executesql N'
-- Giữ quyền đang có khi tách các thao tác khỏi quyền chung.
-- Không ghi đè quyền đã được cấu hình hoặc cấp quyền khi quyền gốc bị tắt.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, q.phanHe, q.hanhDong, ''KHOA_PHONG'', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES
    (''ADMIN'', ''VIEN_PHI'', ''TAO'', ''GHI_NHAN_THANH_TOAN''),
    (''CASHIER'', ''VIEN_PHI'', ''TAO'', ''GHI_NHAN_THANH_TOAN''),
    (''ADMIN'', ''VIEN_PHI'', ''SUA'', ''DAO_GIAO_DICH''),
    (''CASHIER'', ''VIEN_PHI'', ''SUA'', ''DAO_GIAO_DICH''),
    (''ADMIN'', ''VIEN_PHI'', ''XEM'', ''DOI_DOI_TUONG_CHI_TRA''),
    (''CASHIER'', ''VIEN_PHI'', ''XEM'', ''DOI_DOI_TUONG_CHI_TRA''),
    (''DOCTOR'', ''VIEN_PHI'', ''XEM'', ''DOI_DOI_TUONG_CHI_TRA''),
    (''RECEPTIONIST'', ''VIEN_PHI'', ''XEM'', ''DOI_DOI_TUONG_CHI_TRA''),
    (''ADMIN'', ''BENH_AN_DIEN_TU'', ''DUYET'', ''KHOA_BENH_AN''),
    (''DOCTOR'', ''BENH_AN_DIEN_TU'', ''DUYET'', ''KHOA_BENH_AN''),
    (''ADMIN'', ''BAO_CAO'', ''XEM'', ''XEM_BAO_CAO_DOANH_THU''),
    (''DIRECTOR'', ''BAO_CAO'', ''XEM'', ''XEM_BAO_CAO_DOANH_THU''),
    (''ACCOUNTANT'', ''BAO_CAO'', ''XEM'', ''XEM_BAO_CAO_DOANH_THU''),
    (''ADMIN'', ''BAO_CAO'', ''XEM'', ''XEM_BAO_CAO_KHO''),
    (''DIRECTOR'', ''BAO_CAO'', ''XEM'', ''XEM_BAO_CAO_KHO''),
    (''PHARMACIST'', ''BAO_CAO'', ''XEM'', ''XEM_BAO_CAO_KHO''),
    (''ADMIN'', ''BAO_CAO'', ''XEM'', ''XEM_BAO_CAO_LUOT_KHAM''),
    (''DIRECTOR'', ''BAO_CAO'', ''XEM'', ''XEM_BAO_CAO_LUOT_KHAM''),
    (''DOCTOR'', ''BAO_CAO'', ''XEM'', ''XEM_BAO_CAO_LUOT_KHAM'')
) q(vaiTro, phanHe, hanhDongGoc, hanhDong)
WHERE v.tenVaiTro = q.vaiTro AND v.isDeleted = 0
  AND EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id AND m.phanHe = q.phanHe
        AND m.hanhDong = q.hanhDongGoc AND m.duocPhep = 1
        AND m.phamViDuLieu = ''KHOA_PHONG'' AND m.isDeleted = 0
  )
  AND NOT EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id AND m.phanHe = q.phanHe
        AND m.hanhDong = q.hanhDong AND m.isDeleted = 0
  );
';

    -- V55__Dong_Bo_Phan_Quyen_Theo_Ma_Tran.sql
    SET @step = N'V55__Dong_Bo_Phan_Quyen_Theo_Ma_Tran.sql';
    EXEC sys.sp_executesql N'
-- Bổ sung quyền riêng cho các thao tác trước đây dùng vai trò cố định.
-- Giữ nguyên mọi dòng quyền đã được cấu hình, kể cả quyền bị từ chối.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, q.phanHe, q.hanhDong, ''KHOA_PHONG'', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES
    (''ADMIN'', ''TIEP_DON'', ''TIEP_DON_TOAN_CO_SO''),
    (''RECEPTIONIST'', ''TIEP_DON'', ''TIEP_DON_TOAN_CO_SO''),
    (''ADMIN'', ''BAO_CAO'', ''XEM_BAO_CAO_TOAN_CO_SO''),
    (''ADMIN'', ''BENH_AN_DIEN_TU'', ''THAO_TAC_LUOT_TOAN_KHOA''),
    (''ADMIN'', ''BENH_AN_DIEN_TU'', ''THAO_TAC_TOAN_CO_SO''),
    (''RECEPTIONIST'', ''BENH_AN_DIEN_TU'', ''THAO_TAC_TOAN_CO_SO''),
    (''ADMIN'', ''BENH_AN_DIEN_TU'', ''XEM_LUOT_TOAN_KHOA''),
    (''ADMIN'', ''NHAN_SU'', ''XEM_LUONG''),
    (''ADMIN'', ''NHAN_SU'', ''QUAN_LY_LUONG''),
    (''ADMIN'', ''NHAN_SU'', ''CAU_HINH_LUONG''),
    (''ADMIN'', ''KHO'', ''XEM_TAT_CA_KHOA''),
    (''ADMIN'', ''KHO'', ''QUAN_LY_TU_TRUC''),
    (''ADMIN'', ''HE_THONG'', ''XEM''),
    (''ADMIN'', ''HE_THONG'', ''TAO''),
    (''ADMIN'', ''HE_THONG'', ''SUA''),
    (''ADMIN'', ''HE_THONG'', ''QUAN_LY_PHAN_QUYEN''),
    (''ADMIN'', ''KIEM_TOAN'', ''DOC_NHAT_KY_KIEM_TOAN''),
    (''AUDITOR'', ''KIEM_TOAN'', ''DOC_NHAT_KY_KIEM_TOAN'')
) q(vaiTro, phanHe, hanhDong)
WHERE v.tenVaiTro=q.vaiTro AND v.isDeleted=0
  AND NOT EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro=v.id AND m.phanHe=q.phanHe AND m.hanhDong=q.hanhDong AND m.isDeleted=0);

INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT m.maVaiTro, m.phanHe, q.hanhDong, ''KHOA_PHONG'', 1
FROM dbo.MaTranPhanQuyen m
JOIN (VALUES
    (''BENH_AN_DIEN_TU'', ''DUYET'', ''MO_KHOA_BENH_AN''),
    (''BENH_AN_DIEN_TU'', ''XEM'', ''IN''),
    (''BAO_CAO'', ''XEM'', ''IN'')
) q(phanHe, hanhDongGoc, hanhDong)
  ON m.phanHe=q.phanHe AND m.hanhDong=q.hanhDongGoc
WHERE m.isDeleted=0 AND m.duocPhep=1 AND m.phamViDuLieu=''KHOA_PHONG''
  AND NOT EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen x
      WHERE x.maVaiTro=m.maVaiTro AND x.phanHe=m.phanHe AND x.hanhDong=q.hanhDong AND x.isDeleted=0);

INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, ''KHO'', q.hanhDong, ''KHOA_PHONG'', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES (''GHI_NHAN_THANH_TOAN''), (''DAO_GIAO_DICH'')) q(hanhDong)
WHERE v.tenVaiTro IN (''ADMIN'',''PHARMACIST'',''WAREHOUSE_MANAGER'') AND v.isDeleted=0
  AND EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen m WHERE m.maVaiTro=v.id AND m.phanHe=''KHO''
      AND m.hanhDong IN (''TAO'',''SUA'') AND m.duocPhep=1 AND m.isDeleted=0 AND m.phamViDuLieu=''KHOA_PHONG'')
  AND NOT EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen x
      WHERE x.maVaiTro=v.id AND x.phanHe=''KHO'' AND x.hanhDong=q.hanhDong AND x.isDeleted=0);

-- Báo cáo kho và báo cáo doanh thu cũ tổng hợp theo cơ sở.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT m.maVaiTro, q.phanHe, q.hanhDong, ''KHOA_PHONG'', 1
FROM dbo.MaTranPhanQuyen m
JOIN dbo.VaiTro v ON v.id=m.maVaiTro AND v.isDeleted=0
JOIN (VALUES
    (''KHO'', ''XEM'', ''XEM_BAO_CAO_KHO'', ''PHARMACIST''),
    (''KHO'', ''XEM'', ''XEM_BAO_CAO_KHO'', ''ADMIN''),
    (''BAO_CAO'', ''XEM_BAO_CAO_DOANH_THU'', ''XEM_BAO_CAO_TOAN_CO_SO'', ''ADMIN''),
    (''BAO_CAO'', ''XEM_BAO_CAO_DOANH_THU'', ''XEM_BAO_CAO_TOAN_CO_SO'', ''DIRECTOR''),
    (''BAO_CAO'', ''XEM_BAO_CAO_DOANH_THU'', ''XEM_BAO_CAO_TOAN_CO_SO'', ''ACCOUNTANT'')
) q(phanHe, hanhDongGoc, hanhDong, vaiTro)
 ON q.phanHe=m.phanHe AND q.hanhDongGoc=m.hanhDong AND q.vaiTro=v.tenVaiTro
WHERE m.isDeleted=0 AND m.duocPhep=1 AND m.phamViDuLieu=''KHOA_PHONG''
 AND NOT EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen x WHERE x.maVaiTro=m.maVaiTro
     AND x.phanHe=q.phanHe AND x.hanhDong=q.hanhDong AND x.isDeleted=0);
';

    -- V56__Grant_Admin_HR_Profile_View.sql
    SET @step = N'V56__Grant_Admin_HR_Profile_View.sql';
    EXEC sys.sp_executesql N'
-- ADMIN cần quyền xem hồ sơ nhân sự để mở chế độ quản lý thay vì chế độ cá nhân.
-- Chỉ thêm quyền khi vai trò chưa có quyết định hiện hành, giữ nguyên mọi từ chối rõ ràng.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, ''NHAN_SU'', ''XEM'', ''KHOA_PHONG'', 1
FROM dbo.VaiTro v
WHERE v.tenVaiTro = ''ADMIN''
  AND v.isDeleted = 0
  AND NOT EXISTS (
      SELECT 1
      FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id
        AND m.phanHe = ''NHAN_SU''
        AND m.hanhDong = ''XEM''
        AND m.isDeleted = 0
  );
';

    -- V57__Phan_Quyen_Lich_Hen_Va_Doc_Vien_Phi.sql
    SET @step = N'V57__Phan_Quyen_Lich_Hen_Va_Doc_Vien_Phi.sql';
    EXEC sys.sp_executesql N'
-- Áp dụng các dòng lịch hẹn và đọc viện phí đã có kiểm tra phạm vi tại handler.
IF EXISTS (SELECT 1 FROM sys.check_constraints
           WHERE parent_object_id = OBJECT_ID(N''dbo.MaTranPhanQuyen'')
             AND name = N''CK_MaTranPhanQuyen_ActiveAllowScope'')
    ALTER TABLE dbo.MaTranPhanQuyen DROP CONSTRAINT CK_MaTranPhanQuyen_ActiveAllowScope;

ALTER TABLE dbo.MaTranPhanQuyen WITH CHECK ADD CONSTRAINT CK_MaTranPhanQuyen_ActiveAllowScope
CHECK (isDeleted = 1 OR duocPhep = 0 OR (phamViDuLieu IS NOT NULL AND (
    phamViDuLieu = ''KHOA_PHONG''
    OR (phanHe = ''LICH_HEN'' AND (
        (phamViDuLieu = ''CO_SO'' AND hanhDong IN (''XEM'',''TAO'',''SUA'',''XAC_NHAN'',''HUY'',''GHI_NHAN_DEN_KHAM''))
        OR (phamViDuLieu = ''PHAN_CONG'' AND hanhDong IN (''XEM'',''TAO'',''SUA''))))
    OR (phanHe = ''VIEN_PHI'' AND (
        (phamViDuLieu = ''CO_SO'' AND hanhDong IN (''XEM_HANG_DOI'',''XEM_HOA_DON'',''XEM_CONG_NO'',''IN_BIEN_NHAN''))
        OR (phamViDuLieu = ''PHAN_CONG'' AND hanhDong = ''XEM_HOA_DON'')))
)));

DECLARE @Quyen TABLE(
    vaiTro VARCHAR(50), phanHe VARCHAR(50), hanhDong VARCHAR(50), phamVi VARCHAR(50),
    duocPhep BIT, maCu VARCHAR(50) NULL, PRIMARY KEY(vaiTro, phanHe, hanhDong)
);

INSERT INTO @Quyen
SELECT v.vaiTro, ''LICH_HEN'', q.hanhDong, ''CO_SO'', 1, q.maCu
FROM (VALUES (''ADMIN''), (''RECEPTIONIST'')) v(vaiTro)
CROSS JOIN (VALUES
    (''XEM'',NULL),(''TAO'',NULL),(''SUA'',NULL),
    (''XAC_NHAN'',''DUYET''),(''HUY'',''XOA''),(''GHI_NHAN_DEN_KHAM'',''SUA'')
) q(hanhDong, maCu);

INSERT INTO @Quyen
SELECT ''DOCTOR'', ''LICH_HEN'', hanhDong, ''PHAN_CONG'', 1, NULL
FROM (VALUES (''XEM''),(''TAO''),(''SUA'')) q(hanhDong);

INSERT INTO @Quyen
SELECT v.vaiTro, ''VIEN_PHI'', q.hanhDong, ''CO_SO'', 1, q.maCu
FROM (VALUES (''ADMIN''), (''CASHIER'')) v(vaiTro)
CROSS JOIN (VALUES (''XEM_HANG_DOI'',''XEM''),(''XEM_HOA_DON'',''XEM''),(''XEM_CONG_NO'',''XEM'')) q(hanhDong, maCu);

INSERT INTO @Quyen VALUES
    (''CASHIER'',''VIEN_PHI'',''IN_BIEN_NHAN'',''CO_SO'',1,''IN''),
    (''DOCTOR'',''VIEN_PHI'',''XEM_HOA_DON'',''PHAN_CONG'',1,''XEM''),
    (''CASHIER'',''LICH_HEN'',''XEM'',''KHOA_PHONG'',0,NULL),
    (''ADMIN'',''VIEN_PHI'',''DAO_GIAO_DICH'',''KHOA_PHONG'',0,NULL),
    (''CASHIER'',''VIEN_PHI'',''DAO_GIAO_DICH'',''KHOA_PHONG'',0,NULL);

-- Khi đổi mã, giữ nguyên quyết định từ chối đã lưu trên mã cũ.
UPDATE q SET q.duocPhep=0
FROM @Quyen q JOIN dbo.VaiTro v ON v.tenVaiTro=q.vaiTro AND v.isDeleted=0
JOIN dbo.MaTranPhanQuyen m ON m.maVaiTro=v.id AND m.phanHe=q.phanHe AND m.hanhDong=q.maCu
WHERE m.isDeleted=0 AND m.duocPhep=0;

UPDATE m
SET m.phamViDuLieu=q.phamVi, m.duocPhep=q.duocPhep,
    m.updatedAt=SYSUTCDATETIME(), m.version=m.version+1
FROM dbo.MaTranPhanQuyen m
JOIN dbo.VaiTro v ON v.id=m.maVaiTro AND v.isDeleted=0
JOIN @Quyen q ON q.vaiTro=v.tenVaiTro AND q.phanHe=m.phanHe AND q.hanhDong=m.hanhDong
WHERE m.isDeleted=0 AND m.duocPhep=1
  AND (m.phamViDuLieu<>q.phamVi OR q.duocPhep=0);

INSERT dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep)
SELECT v.id,q.phanHe,q.hanhDong,q.phamVi,q.duocPhep
FROM @Quyen q JOIN dbo.VaiTro v ON v.tenVaiTro=q.vaiTro AND v.isDeleted=0
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.MaTranPhanQuyen m
    WHERE m.maVaiTro=v.id AND m.phanHe=q.phanHe AND m.hanhDong=q.hanhDong AND m.isDeleted=0
);
';

    -- V58__Dong_Bo_Ma_Tran_52_Dong.sql
    SET @step = N'V58__Dong_Bo_Ma_Tran_52_Dong.sql';
    EXEC sys.sp_executesql N'
-- Đồng bộ 52 dòng ma trận đã duyệt. Ô Cần chốt mặc định chưa cấp.
SET NOCOUNT ON;
IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name=''CK_MaTranPhanQuyen_ActiveAllowScope'' AND parent_object_id=OBJECT_ID(''dbo.MaTranPhanQuyen''))
    ALTER TABLE dbo.MaTranPhanQuyen DROP CONSTRAINT CK_MaTranPhanQuyen_ActiveAllowScope;
DECLARE @Q TABLE (vaiTro varchar(50), phanHe varchar(50), hanhDong varchar(50), phamVi varchar(50), duocPhep bit, PRIMARY KEY(vaiTro,phanHe,hanhDong));
INSERT INTO @Q VALUES
    (''ADMIN'',''TRANG_CHU'',''XEM'',''CO_SO'',1),
    (''RECEPTIONIST'',''TRANG_CHU'',''XEM'',''CO_SO'',1),
    (''DOCTOR'',''TRANG_CHU'',''XEM'',''CO_SO'',1),
    (''LAB_TECH'',''TRANG_CHU'',''XEM'',''CO_SO'',1),
    (''PHARMACIST'',''TRANG_CHU'',''XEM'',''CO_SO'',1),
    (''CASHIER'',''TRANG_CHU'',''XEM'',''CO_SO'',1),
    (''ADMIN'',''DANH_MUC'',''XEM'',''CO_SO'',1),
    (''RECEPTIONIST'',''DANH_MUC'',''XEM'',''CO_SO'',1),
    (''DOCTOR'',''DANH_MUC'',''XEM'',''CO_SO'',1),
    (''LAB_TECH'',''DANH_MUC'',''XEM'',''CO_SO'',1),
    (''PHARMACIST'',''DANH_MUC'',''XEM'',''CO_SO'',1),
    (''CASHIER'',''DANH_MUC'',''XEM'',''CO_SO'',1),
    (''ADMIN'',''DANH_MUC'',''TAO'',''CO_SO'',1),
    (''ADMIN'',''DANH_MUC'',''SUA'',''CO_SO'',1),
    (''RECEPTIONIST'',''DANH_MUC'',''TAO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''DANH_MUC'',''SUA'',''KHOA_PHONG'',0),
    (''DOCTOR'',''DANH_MUC'',''TAO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''DANH_MUC'',''SUA'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''DANH_MUC'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''DANH_MUC'',''SUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''DANH_MUC'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''DANH_MUC'',''SUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''DANH_MUC'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''DANH_MUC'',''SUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''BENH_NHAN'',''XEM_HANH_CHINH'',''CO_SO'',1),
    (''RECEPTIONIST'',''BENH_NHAN'',''XEM_HANH_CHINH'',''CO_SO'',1),
    (''DOCTOR'',''BENH_NHAN'',''XEM_HANH_CHINH'',''PHAN_CONG'',1),
    (''LAB_TECH'',''BENH_NHAN'',''XEM_HANH_CHINH'',''PHAN_CONG'',1),
    (''PHARMACIST'',''BENH_NHAN'',''XEM_HANH_CHINH'',''PHAN_CONG'',1),
    (''CASHIER'',''BENH_NHAN'',''XEM_HANH_CHINH'',''CO_SO'',1),
    (''ADMIN'',''BENH_NHAN'',''TAO'',''CO_SO'',1),
    (''ADMIN'',''BENH_NHAN'',''SUA'',''CO_SO'',1),
    (''RECEPTIONIST'',''BENH_NHAN'',''TAO'',''CO_SO'',1),
    (''RECEPTIONIST'',''BENH_NHAN'',''SUA'',''CO_SO'',1),
    (''DOCTOR'',''BENH_NHAN'',''TAO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BENH_NHAN'',''SUA'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BENH_NHAN'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BENH_NHAN'',''SUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_NHAN'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_NHAN'',''SUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_NHAN'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_NHAN'',''SUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''TIEP_DON'',''XEM'',''CO_SO'',1),
    (''RECEPTIONIST'',''TIEP_DON'',''XEM'',''CO_SO'',1),
    (''DOCTOR'',''TIEP_DON'',''XEM'',''KHOA_PHONG'',1),
    (''LAB_TECH'',''TIEP_DON'',''XEM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''TIEP_DON'',''XEM'',''KHOA_PHONG'',0),
    (''CASHIER'',''TIEP_DON'',''XEM'',''KHOA_PHONG'',0),
    (''ADMIN'',''TIEP_DON'',''TAO'',''CO_SO'',1),
    (''ADMIN'',''TIEP_DON'',''SUA'',''CO_SO'',1),
    (''ADMIN'',''TIEP_DON'',''IN'',''CO_SO'',1),
    (''RECEPTIONIST'',''TIEP_DON'',''TAO'',''CO_SO'',1),
    (''RECEPTIONIST'',''TIEP_DON'',''SUA'',''CO_SO'',1),
    (''RECEPTIONIST'',''TIEP_DON'',''IN'',''CO_SO'',1),
    (''DOCTOR'',''TIEP_DON'',''TAO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''TIEP_DON'',''SUA'',''KHOA_PHONG'',0),
    (''DOCTOR'',''TIEP_DON'',''IN'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''TIEP_DON'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''TIEP_DON'',''SUA'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''TIEP_DON'',''IN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''TIEP_DON'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''TIEP_DON'',''SUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''TIEP_DON'',''IN'',''KHOA_PHONG'',0),
    (''CASHIER'',''TIEP_DON'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''TIEP_DON'',''SUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''TIEP_DON'',''IN'',''KHOA_PHONG'',0),
    (''ADMIN'',''TIEP_DON'',''HUY_LUOT'',''CO_SO'',1),
    (''RECEPTIONIST'',''TIEP_DON'',''HUY_LUOT'',''CO_SO'',1),
    (''DOCTOR'',''TIEP_DON'',''HUY_LUOT'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''TIEP_DON'',''HUY_LUOT'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''TIEP_DON'',''HUY_LUOT'',''KHOA_PHONG'',0),
    (''CASHIER'',''TIEP_DON'',''HUY_LUOT'',''KHOA_PHONG'',0),
    (''ADMIN'',''LICH_HEN'',''XEM'',''CO_SO'',1),
    (''RECEPTIONIST'',''LICH_HEN'',''XEM'',''CO_SO'',1),
    (''DOCTOR'',''LICH_HEN'',''XEM'',''PHAN_CONG'',1),
    (''LAB_TECH'',''LICH_HEN'',''XEM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''LICH_HEN'',''XEM'',''KHOA_PHONG'',0),
    (''CASHIER'',''LICH_HEN'',''XEM'',''KHOA_PHONG'',0),
    (''ADMIN'',''LICH_HEN'',''TAO'',''CO_SO'',1),
    (''ADMIN'',''LICH_HEN'',''SUA'',''CO_SO'',1),
    (''RECEPTIONIST'',''LICH_HEN'',''TAO'',''CO_SO'',1),
    (''RECEPTIONIST'',''LICH_HEN'',''SUA'',''CO_SO'',1),
    (''DOCTOR'',''LICH_HEN'',''TAO'',''PHAN_CONG'',1),
    (''DOCTOR'',''LICH_HEN'',''SUA'',''PHAN_CONG'',1),
    (''LAB_TECH'',''LICH_HEN'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''LICH_HEN'',''SUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''LICH_HEN'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''LICH_HEN'',''SUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''LICH_HEN'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''LICH_HEN'',''SUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''LICH_HEN'',''XAC_NHAN'',''CO_SO'',1),
    (''RECEPTIONIST'',''LICH_HEN'',''XAC_NHAN'',''CO_SO'',1),
    (''DOCTOR'',''LICH_HEN'',''XAC_NHAN'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''LICH_HEN'',''XAC_NHAN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''LICH_HEN'',''XAC_NHAN'',''KHOA_PHONG'',0),
    (''CASHIER'',''LICH_HEN'',''XAC_NHAN'',''KHOA_PHONG'',0),
    (''ADMIN'',''LICH_HEN'',''HUY'',''CO_SO'',1),
    (''RECEPTIONIST'',''LICH_HEN'',''HUY'',''CO_SO'',1),
    (''DOCTOR'',''LICH_HEN'',''HUY'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''LICH_HEN'',''HUY'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''LICH_HEN'',''HUY'',''KHOA_PHONG'',0),
    (''CASHIER'',''LICH_HEN'',''HUY'',''KHOA_PHONG'',0),
    (''ADMIN'',''LICH_HEN'',''GHI_NHAN_DEN_KHAM'',''CO_SO'',1),
    (''RECEPTIONIST'',''LICH_HEN'',''GHI_NHAN_DEN_KHAM'',''CO_SO'',1),
    (''DOCTOR'',''LICH_HEN'',''GHI_NHAN_DEN_KHAM'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''LICH_HEN'',''GHI_NHAN_DEN_KHAM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''LICH_HEN'',''GHI_NHAN_DEN_KHAM'',''KHOA_PHONG'',0),
    (''CASHIER'',''LICH_HEN'',''GHI_NHAN_DEN_KHAM'',''KHOA_PHONG'',0),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''XEM'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''BENH_AN_DIEN_TU'',''XEM'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BENH_AN_DIEN_TU'',''XEM'',''PHAN_CONG'',1),
    (''LAB_TECH'',''BENH_AN_DIEN_TU'',''XEM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_AN_DIEN_TU'',''XEM'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_AN_DIEN_TU'',''XEM'',''KHOA_PHONG'',0),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''TAO'',''KHOA_PHONG'',0),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''SUA'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''BENH_AN_DIEN_TU'',''TAO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''BENH_AN_DIEN_TU'',''SUA'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BENH_AN_DIEN_TU'',''TAO'',''PHAN_CONG'',1),
    (''DOCTOR'',''BENH_AN_DIEN_TU'',''SUA'',''PHAN_CONG'',1),
    (''LAB_TECH'',''BENH_AN_DIEN_TU'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BENH_AN_DIEN_TU'',''SUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_AN_DIEN_TU'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_AN_DIEN_TU'',''SUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_AN_DIEN_TU'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_AN_DIEN_TU'',''SUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''HOAN_TAT_KHAM'',''KHOA_PHONG'',0),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''KY'',''KHOA_PHONG'',0),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''BENH_AN_DIEN_TU'',''HOAN_TAT_KHAM'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''BENH_AN_DIEN_TU'',''KY'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''BENH_AN_DIEN_TU'',''KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BENH_AN_DIEN_TU'',''HOAN_TAT_KHAM'',''PHAN_CONG'',1),
    (''DOCTOR'',''BENH_AN_DIEN_TU'',''KY'',''PHAN_CONG'',1),
    (''DOCTOR'',''BENH_AN_DIEN_TU'',''KHOA_BENH_AN'',''PHAN_CONG'',1),
    (''LAB_TECH'',''BENH_AN_DIEN_TU'',''HOAN_TAT_KHAM'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BENH_AN_DIEN_TU'',''KY'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BENH_AN_DIEN_TU'',''KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_AN_DIEN_TU'',''HOAN_TAT_KHAM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_AN_DIEN_TU'',''KY'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_AN_DIEN_TU'',''KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_AN_DIEN_TU'',''HOAN_TAT_KHAM'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_AN_DIEN_TU'',''KY'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_AN_DIEN_TU'',''KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''MO_KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''BENH_AN_DIEN_TU'',''MO_KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BENH_AN_DIEN_TU'',''MO_KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BENH_AN_DIEN_TU'',''MO_KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_AN_DIEN_TU'',''MO_KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_AN_DIEN_TU'',''MO_KHOA_BENH_AN'',''KHOA_PHONG'',0),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''IN'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''BENH_AN_DIEN_TU'',''IN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BENH_AN_DIEN_TU'',''IN'',''PHAN_CONG'',1),
    (''LAB_TECH'',''BENH_AN_DIEN_TU'',''IN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BENH_AN_DIEN_TU'',''IN'',''KHOA_PHONG'',0),
    (''CASHIER'',''BENH_AN_DIEN_TU'',''IN'',''KHOA_PHONG'',0),
    (''ADMIN'',''TIEN_SU_BENH'',''XEM'',''KHOA_PHONG'',0),
    (''ADMIN'',''TIEN_SU_BENH'',''TAO'',''KHOA_PHONG'',0),
    (''ADMIN'',''TIEN_SU_BENH'',''SUA'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''TIEN_SU_BENH'',''XEM'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''TIEN_SU_BENH'',''TAO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''TIEN_SU_BENH'',''SUA'',''KHOA_PHONG'',0),
    (''DOCTOR'',''TIEN_SU_BENH'',''XEM'',''PHAN_CONG'',1),
    (''DOCTOR'',''TIEN_SU_BENH'',''TAO'',''PHAN_CONG'',1),
    (''DOCTOR'',''TIEN_SU_BENH'',''SUA'',''PHAN_CONG'',1),
    (''LAB_TECH'',''TIEN_SU_BENH'',''XEM'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''TIEN_SU_BENH'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''TIEN_SU_BENH'',''SUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''TIEN_SU_BENH'',''XEM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''TIEN_SU_BENH'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''TIEN_SU_BENH'',''SUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''TIEN_SU_BENH'',''XEM'',''KHOA_PHONG'',0),
    (''CASHIER'',''TIEN_SU_BENH'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''TIEN_SU_BENH'',''SUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''CAN_LAM_SANG'',''TAO'',''KHOA_PHONG'',0),
    (''ADMIN'',''CAN_LAM_SANG'',''HUY_CHI_DINH'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''CAN_LAM_SANG'',''TAO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''CAN_LAM_SANG'',''HUY_CHI_DINH'',''KHOA_PHONG'',0),
    (''DOCTOR'',''CAN_LAM_SANG'',''TAO'',''PHAN_CONG'',1),
    (''DOCTOR'',''CAN_LAM_SANG'',''HUY_CHI_DINH'',''PHAN_CONG'',1),
    (''LAB_TECH'',''CAN_LAM_SANG'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''CAN_LAM_SANG'',''HUY_CHI_DINH'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''CAN_LAM_SANG'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''CAN_LAM_SANG'',''HUY_CHI_DINH'',''KHOA_PHONG'',0),
    (''CASHIER'',''CAN_LAM_SANG'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''CAN_LAM_SANG'',''HUY_CHI_DINH'',''KHOA_PHONG'',0),
    (''ADMIN'',''CAN_LAM_SANG'',''XEM'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''CAN_LAM_SANG'',''XEM'',''KHOA_PHONG'',0),
    (''DOCTOR'',''CAN_LAM_SANG'',''XEM'',''PHAN_CONG'',1),
    (''LAB_TECH'',''CAN_LAM_SANG'',''XEM'',''PHAN_CONG'',1),
    (''PHARMACIST'',''CAN_LAM_SANG'',''XEM'',''KHOA_PHONG'',0),
    (''CASHIER'',''CAN_LAM_SANG'',''XEM'',''KHOA_PHONG'',0),
    (''ADMIN'',''CAN_LAM_SANG'',''TIEP_NHAN'',''KHOA_PHONG'',0),
    (''ADMIN'',''CAN_LAM_SANG'',''LAY_MAU'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''CAN_LAM_SANG'',''TIEP_NHAN'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''CAN_LAM_SANG'',''LAY_MAU'',''KHOA_PHONG'',0),
    (''DOCTOR'',''CAN_LAM_SANG'',''TIEP_NHAN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''CAN_LAM_SANG'',''LAY_MAU'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''CAN_LAM_SANG'',''TIEP_NHAN'',''PHAN_CONG'',1),
    (''LAB_TECH'',''CAN_LAM_SANG'',''LAY_MAU'',''PHAN_CONG'',1),
    (''PHARMACIST'',''CAN_LAM_SANG'',''TIEP_NHAN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''CAN_LAM_SANG'',''LAY_MAU'',''KHOA_PHONG'',0),
    (''CASHIER'',''CAN_LAM_SANG'',''TIEP_NHAN'',''KHOA_PHONG'',0),
    (''CASHIER'',''CAN_LAM_SANG'',''LAY_MAU'',''KHOA_PHONG'',0),
    (''ADMIN'',''CAN_LAM_SANG'',''NHAP_KET_QUA'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''CAN_LAM_SANG'',''NHAP_KET_QUA'',''KHOA_PHONG'',0),
    (''DOCTOR'',''CAN_LAM_SANG'',''NHAP_KET_QUA'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''CAN_LAM_SANG'',''NHAP_KET_QUA'',''PHAN_CONG'',1),
    (''PHARMACIST'',''CAN_LAM_SANG'',''NHAP_KET_QUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''CAN_LAM_SANG'',''NHAP_KET_QUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''CAN_LAM_SANG'',''DUYET_KET_QUA'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''CAN_LAM_SANG'',''DUYET_KET_QUA'',''KHOA_PHONG'',0),
    (''DOCTOR'',''CAN_LAM_SANG'',''DUYET_KET_QUA'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''CAN_LAM_SANG'',''DUYET_KET_QUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''CAN_LAM_SANG'',''DUYET_KET_QUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''CAN_LAM_SANG'',''DUYET_KET_QUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''DON_THUOC'',''XEM'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''DON_THUOC'',''XEM'',''KHOA_PHONG'',0),
    (''DOCTOR'',''DON_THUOC'',''XEM'',''PHAN_CONG'',1),
    (''LAB_TECH'',''DON_THUOC'',''XEM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''DON_THUOC'',''XEM'',''PHAN_CONG'',1),
    (''CASHIER'',''DON_THUOC'',''XEM'',''KHOA_PHONG'',0),
    (''ADMIN'',''DON_THUOC'',''TAO'',''KHOA_PHONG'',0),
    (''ADMIN'',''DON_THUOC'',''SUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''DON_THUOC'',''KY_DON'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''DON_THUOC'',''TAO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''DON_THUOC'',''SUA'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''DON_THUOC'',''KY_DON'',''KHOA_PHONG'',0),
    (''DOCTOR'',''DON_THUOC'',''TAO'',''PHAN_CONG'',1),
    (''DOCTOR'',''DON_THUOC'',''SUA'',''PHAN_CONG'',1),
    (''DOCTOR'',''DON_THUOC'',''KY_DON'',''PHAN_CONG'',1),
    (''LAB_TECH'',''DON_THUOC'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''DON_THUOC'',''SUA'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''DON_THUOC'',''KY_DON'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''DON_THUOC'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''DON_THUOC'',''SUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''DON_THUOC'',''KY_DON'',''KHOA_PHONG'',0),
    (''CASHIER'',''DON_THUOC'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''DON_THUOC'',''SUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''DON_THUOC'',''KY_DON'',''KHOA_PHONG'',0),
    (''ADMIN'',''DON_THUOC'',''CAP_PHAT'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''DON_THUOC'',''CAP_PHAT'',''KHOA_PHONG'',0),
    (''DOCTOR'',''DON_THUOC'',''CAP_PHAT'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''DON_THUOC'',''CAP_PHAT'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''DON_THUOC'',''CAP_PHAT'',''KHO_DUOC_GIAO'',1),
    (''CASHIER'',''DON_THUOC'',''CAP_PHAT'',''KHOA_PHONG'',0),
    (''ADMIN'',''KHO'',''XEM'',''CO_SO'',1),
    (''RECEPTIONIST'',''KHO'',''XEM'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KHO'',''XEM'',''KHO_DUOC_GIAO'',1),
    (''LAB_TECH'',''KHO'',''XEM'',''KHO_DUOC_GIAO'',1),
    (''PHARMACIST'',''KHO'',''XEM'',''KHO_DUOC_GIAO'',1),
    (''CASHIER'',''KHO'',''XEM'',''KHOA_PHONG'',0),
    (''ADMIN'',''KHO'',''TAO_PHIEU_KHO'',''CO_SO'',1),
    (''RECEPTIONIST'',''KHO'',''TAO_PHIEU_KHO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KHO'',''TAO_PHIEU_KHO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''KHO'',''TAO_PHIEU_KHO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''KHO'',''TAO_PHIEU_KHO'',''KHO_DUOC_GIAO'',1),
    (''CASHIER'',''KHO'',''TAO_PHIEU_KHO'',''KHOA_PHONG'',0),
    (''ADMIN'',''KHO'',''NHAN_KHO'',''CO_SO'',1),
    (''ADMIN'',''KHO'',''XUAT_KHO'',''CO_SO'',1),
    (''RECEPTIONIST'',''KHO'',''NHAN_KHO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''KHO'',''XUAT_KHO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KHO'',''NHAN_KHO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KHO'',''XUAT_KHO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''KHO'',''NHAN_KHO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''KHO'',''XUAT_KHO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''KHO'',''NHAN_KHO'',''KHO_DUOC_GIAO'',1),
    (''PHARMACIST'',''KHO'',''XUAT_KHO'',''KHO_DUOC_GIAO'',1),
    (''CASHIER'',''KHO'',''NHAN_KHO'',''KHOA_PHONG'',0),
    (''CASHIER'',''KHO'',''XUAT_KHO'',''KHOA_PHONG'',0),
    (''ADMIN'',''KHO'',''LAP_KIEM_KE'',''CO_SO'',1),
    (''ADMIN'',''KHO'',''YEU_CAU_NHAP_BU'',''CO_SO'',1),
    (''RECEPTIONIST'',''KHO'',''LAP_KIEM_KE'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''KHO'',''YEU_CAU_NHAP_BU'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KHO'',''LAP_KIEM_KE'',''KHO_DUOC_GIAO'',1),
    (''DOCTOR'',''KHO'',''YEU_CAU_NHAP_BU'',''KHO_DUOC_GIAO'',1),
    (''LAB_TECH'',''KHO'',''LAP_KIEM_KE'',''KHO_DUOC_GIAO'',1),
    (''LAB_TECH'',''KHO'',''YEU_CAU_NHAP_BU'',''KHO_DUOC_GIAO'',1),
    (''PHARMACIST'',''KHO'',''LAP_KIEM_KE'',''KHO_DUOC_GIAO'',1),
    (''PHARMACIST'',''KHO'',''YEU_CAU_NHAP_BU'',''KHO_DUOC_GIAO'',1),
    (''CASHIER'',''KHO'',''LAP_KIEM_KE'',''KHOA_PHONG'',0),
    (''CASHIER'',''KHO'',''YEU_CAU_NHAP_BU'',''KHOA_PHONG'',0),
    (''ADMIN'',''KHO'',''DUYET_KIEM_KE'',''KHOA_PHONG'',0),
    (''ADMIN'',''KHO'',''DIEU_CHINH_TON'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''KHO'',''DUYET_KIEM_KE'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''KHO'',''DIEU_CHINH_TON'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KHO'',''DUYET_KIEM_KE'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KHO'',''DIEU_CHINH_TON'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''KHO'',''DUYET_KIEM_KE'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''KHO'',''DIEU_CHINH_TON'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''KHO'',''DUYET_KIEM_KE'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''KHO'',''DIEU_CHINH_TON'',''KHOA_PHONG'',0),
    (''CASHIER'',''KHO'',''DUYET_KIEM_KE'',''KHOA_PHONG'',0),
    (''CASHIER'',''KHO'',''DIEU_CHINH_TON'',''KHOA_PHONG'',0),
    (''ADMIN'',''KHO'',''GHI_NHAN_TIEU_HAO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''KHO'',''GHI_NHAN_TIEU_HAO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KHO'',''GHI_NHAN_TIEU_HAO'',''PHAN_CONG'',1),
    (''LAB_TECH'',''KHO'',''GHI_NHAN_TIEU_HAO'',''PHAN_CONG'',1),
    (''PHARMACIST'',''KHO'',''GHI_NHAN_TIEU_HAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''KHO'',''GHI_NHAN_TIEU_HAO'',''KHOA_PHONG'',0),
    (''ADMIN'',''KHO'',''QUAN_LY_TU_TRUC'',''CO_SO'',1),
    (''RECEPTIONIST'',''KHO'',''QUAN_LY_TU_TRUC'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KHO'',''QUAN_LY_TU_TRUC'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''KHO'',''QUAN_LY_TU_TRUC'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''KHO'',''QUAN_LY_TU_TRUC'',''KHOA_PHONG'',0),
    (''CASHIER'',''KHO'',''QUAN_LY_TU_TRUC'',''KHOA_PHONG'',0),
    (''ADMIN'',''VIEN_PHI'',''XEM_HANG_DOI'',''CO_SO'',1),
    (''RECEPTIONIST'',''VIEN_PHI'',''XEM_HANG_DOI'',''KHOA_PHONG'',0),
    (''DOCTOR'',''VIEN_PHI'',''XEM_HANG_DOI'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''VIEN_PHI'',''XEM_HANG_DOI'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''VIEN_PHI'',''XEM_HANG_DOI'',''KHOA_PHONG'',0),
    (''CASHIER'',''VIEN_PHI'',''XEM_HANG_DOI'',''CO_SO'',1),
    (''ADMIN'',''VIEN_PHI'',''XEM_HOA_DON'',''CO_SO'',1),
    (''RECEPTIONIST'',''VIEN_PHI'',''XEM_HOA_DON'',''KHOA_PHONG'',0),
    (''DOCTOR'',''VIEN_PHI'',''XEM_HOA_DON'',''PHAN_CONG'',1),
    (''LAB_TECH'',''VIEN_PHI'',''XEM_HOA_DON'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''VIEN_PHI'',''XEM_HOA_DON'',''KHOA_PHONG'',0),
    (''CASHIER'',''VIEN_PHI'',''XEM_HOA_DON'',''CO_SO'',1),
    (''ADMIN'',''VIEN_PHI'',''XEM_CONG_NO'',''CO_SO'',1),
    (''RECEPTIONIST'',''VIEN_PHI'',''XEM_CONG_NO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''VIEN_PHI'',''XEM_CONG_NO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''VIEN_PHI'',''XEM_CONG_NO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''VIEN_PHI'',''XEM_CONG_NO'',''KHOA_PHONG'',0),
    (''CASHIER'',''VIEN_PHI'',''XEM_CONG_NO'',''CO_SO'',1),
    (''ADMIN'',''VIEN_PHI'',''TAO'',''KHOA_PHONG'',0),
    (''ADMIN'',''VIEN_PHI'',''DOI_DOI_TUONG_CHI_TRA'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''VIEN_PHI'',''TAO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''VIEN_PHI'',''DOI_DOI_TUONG_CHI_TRA'',''KHOA_PHONG'',0),
    (''DOCTOR'',''VIEN_PHI'',''TAO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''VIEN_PHI'',''DOI_DOI_TUONG_CHI_TRA'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''VIEN_PHI'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''VIEN_PHI'',''DOI_DOI_TUONG_CHI_TRA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''VIEN_PHI'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''VIEN_PHI'',''DOI_DOI_TUONG_CHI_TRA'',''KHOA_PHONG'',0),
    (''CASHIER'',''VIEN_PHI'',''TAO'',''CO_SO'',1),
    (''CASHIER'',''VIEN_PHI'',''DOI_DOI_TUONG_CHI_TRA'',''CO_SO'',1),
    (''ADMIN'',''VIEN_PHI'',''GHI_NHAN_THANH_TOAN'',''KHOA_PHONG'',0),
    (''ADMIN'',''VIEN_PHI'',''IN_BIEN_NHAN'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''VIEN_PHI'',''GHI_NHAN_THANH_TOAN'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''VIEN_PHI'',''IN_BIEN_NHAN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''VIEN_PHI'',''GHI_NHAN_THANH_TOAN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''VIEN_PHI'',''IN_BIEN_NHAN'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''VIEN_PHI'',''GHI_NHAN_THANH_TOAN'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''VIEN_PHI'',''IN_BIEN_NHAN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''VIEN_PHI'',''GHI_NHAN_THANH_TOAN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''VIEN_PHI'',''IN_BIEN_NHAN'',''KHOA_PHONG'',0),
    (''CASHIER'',''VIEN_PHI'',''GHI_NHAN_THANH_TOAN'',''CO_SO'',1),
    (''CASHIER'',''VIEN_PHI'',''IN_BIEN_NHAN'',''CO_SO'',1),
    (''ADMIN'',''VIEN_PHI'',''HOAN_TIEN'',''KHOA_PHONG'',0),
    (''ADMIN'',''VIEN_PHI'',''DAO_GIAO_DICH'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''VIEN_PHI'',''HOAN_TIEN'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''VIEN_PHI'',''DAO_GIAO_DICH'',''KHOA_PHONG'',0),
    (''DOCTOR'',''VIEN_PHI'',''HOAN_TIEN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''VIEN_PHI'',''DAO_GIAO_DICH'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''VIEN_PHI'',''HOAN_TIEN'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''VIEN_PHI'',''DAO_GIAO_DICH'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''VIEN_PHI'',''HOAN_TIEN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''VIEN_PHI'',''DAO_GIAO_DICH'',''KHOA_PHONG'',0),
    (''CASHIER'',''VIEN_PHI'',''HOAN_TIEN'',''KHOA_PHONG'',0),
    (''CASHIER'',''VIEN_PHI'',''DAO_GIAO_DICH'',''KHOA_PHONG'',0),
    (''ADMIN'',''NHAN_SU'',''XEM'',''CO_SO'',1),
    (''ADMIN'',''NHAN_SU'',''TAO'',''CO_SO'',1),
    (''ADMIN'',''NHAN_SU'',''SUA'',''CO_SO'',1),
    (''RECEPTIONIST'',''NHAN_SU'',''XEM'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''NHAN_SU'',''TAO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''NHAN_SU'',''SUA'',''KHOA_PHONG'',0),
    (''DOCTOR'',''NHAN_SU'',''XEM'',''KHOA_PHONG'',0),
    (''DOCTOR'',''NHAN_SU'',''TAO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''NHAN_SU'',''SUA'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''NHAN_SU'',''XEM'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''NHAN_SU'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''NHAN_SU'',''SUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''NHAN_SU'',''XEM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''NHAN_SU'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''NHAN_SU'',''SUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''NHAN_SU'',''XEM'',''KHOA_PHONG'',0),
    (''CASHIER'',''NHAN_SU'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''NHAN_SU'',''SUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''NHAN_SU'',''XEM_DU_LIEU_CA_NHAN'',''CA_NHAN'',1),
    (''RECEPTIONIST'',''NHAN_SU'',''XEM_DU_LIEU_CA_NHAN'',''CA_NHAN'',1),
    (''DOCTOR'',''NHAN_SU'',''XEM_DU_LIEU_CA_NHAN'',''CA_NHAN'',1),
    (''LAB_TECH'',''NHAN_SU'',''XEM_DU_LIEU_CA_NHAN'',''CA_NHAN'',1),
    (''PHARMACIST'',''NHAN_SU'',''XEM_DU_LIEU_CA_NHAN'',''CA_NHAN'',1),
    (''CASHIER'',''NHAN_SU'',''XEM_DU_LIEU_CA_NHAN'',''CA_NHAN'',1),
    (''ADMIN'',''NHAN_SU'',''QUAN_LY_LICH_TRUC'',''CO_SO'',1),
    (''ADMIN'',''NHAN_SU'',''QUAN_LY_CHAM_CONG'',''CO_SO'',1),
    (''RECEPTIONIST'',''NHAN_SU'',''QUAN_LY_LICH_TRUC'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''NHAN_SU'',''QUAN_LY_CHAM_CONG'',''KHOA_PHONG'',0),
    (''DOCTOR'',''NHAN_SU'',''QUAN_LY_LICH_TRUC'',''KHOA_PHONG'',0),
    (''DOCTOR'',''NHAN_SU'',''QUAN_LY_CHAM_CONG'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''NHAN_SU'',''QUAN_LY_LICH_TRUC'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''NHAN_SU'',''QUAN_LY_CHAM_CONG'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''NHAN_SU'',''QUAN_LY_LICH_TRUC'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''NHAN_SU'',''QUAN_LY_CHAM_CONG'',''KHOA_PHONG'',0),
    (''CASHIER'',''NHAN_SU'',''QUAN_LY_LICH_TRUC'',''KHOA_PHONG'',0),
    (''CASHIER'',''NHAN_SU'',''QUAN_LY_CHAM_CONG'',''KHOA_PHONG'',0),
    (''ADMIN'',''NHAN_SU'',''XEM_LUONG'',''KHOA_PHONG'',0),
    (''ADMIN'',''NHAN_SU'',''QUAN_LY_LUONG'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''NHAN_SU'',''XEM_LUONG'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''NHAN_SU'',''QUAN_LY_LUONG'',''KHOA_PHONG'',0),
    (''DOCTOR'',''NHAN_SU'',''XEM_LUONG'',''KHOA_PHONG'',0),
    (''DOCTOR'',''NHAN_SU'',''QUAN_LY_LUONG'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''NHAN_SU'',''XEM_LUONG'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''NHAN_SU'',''QUAN_LY_LUONG'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''NHAN_SU'',''XEM_LUONG'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''NHAN_SU'',''QUAN_LY_LUONG'',''KHOA_PHONG'',0),
    (''CASHIER'',''NHAN_SU'',''XEM_LUONG'',''KHOA_PHONG'',0),
    (''CASHIER'',''NHAN_SU'',''QUAN_LY_LUONG'',''KHOA_PHONG'',0),
    (''ADMIN'',''NHAN_SU'',''CAU_HINH_LUONG'',''KHOA_PHONG'',0),
    (''ADMIN'',''NHAN_SU'',''CHOT_KY_LUONG'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''NHAN_SU'',''CAU_HINH_LUONG'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''NHAN_SU'',''CHOT_KY_LUONG'',''KHOA_PHONG'',0),
    (''DOCTOR'',''NHAN_SU'',''CAU_HINH_LUONG'',''KHOA_PHONG'',0),
    (''DOCTOR'',''NHAN_SU'',''CHOT_KY_LUONG'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''NHAN_SU'',''CAU_HINH_LUONG'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''NHAN_SU'',''CHOT_KY_LUONG'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''NHAN_SU'',''CAU_HINH_LUONG'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''NHAN_SU'',''CHOT_KY_LUONG'',''KHOA_PHONG'',0),
    (''CASHIER'',''NHAN_SU'',''CAU_HINH_LUONG'',''KHOA_PHONG'',0),
    (''CASHIER'',''NHAN_SU'',''CHOT_KY_LUONG'',''KHOA_PHONG'',0),
    (''ADMIN'',''BAO_CAO'',''XEM_BAO_CAO_LUOT_KHAM'',''CO_SO'',1),
    (''RECEPTIONIST'',''BAO_CAO'',''XEM_BAO_CAO_LUOT_KHAM'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BAO_CAO'',''XEM_BAO_CAO_LUOT_KHAM'',''KHOA_PHONG'',1),
    (''LAB_TECH'',''BAO_CAO'',''XEM_BAO_CAO_LUOT_KHAM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BAO_CAO'',''XEM_BAO_CAO_LUOT_KHAM'',''KHOA_PHONG'',0),
    (''CASHIER'',''BAO_CAO'',''XEM_BAO_CAO_LUOT_KHAM'',''KHOA_PHONG'',0),
    (''ADMIN'',''BAO_CAO'',''XEM_BAO_CAO_DOANH_THU'',''CO_SO'',1),
    (''RECEPTIONIST'',''BAO_CAO'',''XEM_BAO_CAO_DOANH_THU'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BAO_CAO'',''XEM_BAO_CAO_DOANH_THU'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BAO_CAO'',''XEM_BAO_CAO_DOANH_THU'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BAO_CAO'',''XEM_BAO_CAO_DOANH_THU'',''KHOA_PHONG'',0),
    (''CASHIER'',''BAO_CAO'',''XEM_BAO_CAO_DOANH_THU'',''KHOA_PHONG'',0),
    (''ADMIN'',''BAO_CAO'',''XEM_BAO_CAO_KHO'',''CO_SO'',1),
    (''RECEPTIONIST'',''BAO_CAO'',''XEM_BAO_CAO_KHO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BAO_CAO'',''XEM_BAO_CAO_KHO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BAO_CAO'',''XEM_BAO_CAO_KHO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BAO_CAO'',''XEM_BAO_CAO_KHO'',''KHO_DUOC_GIAO'',1),
    (''CASHIER'',''BAO_CAO'',''XEM_BAO_CAO_KHO'',''KHOA_PHONG'',0),
    (''ADMIN'',''BAO_CAO'',''IN'',''CO_SO'',1),
    (''ADMIN'',''BAO_CAO'',''XUAT_TEP'',''CO_SO'',1),
    (''RECEPTIONIST'',''BAO_CAO'',''IN'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''BAO_CAO'',''XUAT_TEP'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BAO_CAO'',''IN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''BAO_CAO'',''XUAT_TEP'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BAO_CAO'',''IN'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''BAO_CAO'',''XUAT_TEP'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BAO_CAO'',''IN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''BAO_CAO'',''XUAT_TEP'',''KHOA_PHONG'',0),
    (''CASHIER'',''BAO_CAO'',''IN'',''KHOA_PHONG'',0),
    (''CASHIER'',''BAO_CAO'',''XUAT_TEP'',''KHOA_PHONG'',0),
    (''ADMIN'',''HE_THONG'',''XEM'',''CO_SO'',1),
    (''ADMIN'',''HE_THONG'',''TAO'',''CO_SO'',1),
    (''ADMIN'',''HE_THONG'',''SUA'',''CO_SO'',1),
    (''RECEPTIONIST'',''HE_THONG'',''XEM'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''HE_THONG'',''TAO'',''KHOA_PHONG'',0),
    (''RECEPTIONIST'',''HE_THONG'',''SUA'',''KHOA_PHONG'',0),
    (''DOCTOR'',''HE_THONG'',''XEM'',''KHOA_PHONG'',0),
    (''DOCTOR'',''HE_THONG'',''TAO'',''KHOA_PHONG'',0),
    (''DOCTOR'',''HE_THONG'',''SUA'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''HE_THONG'',''XEM'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''HE_THONG'',''TAO'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''HE_THONG'',''SUA'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''HE_THONG'',''XEM'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''HE_THONG'',''TAO'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''HE_THONG'',''SUA'',''KHOA_PHONG'',0),
    (''CASHIER'',''HE_THONG'',''XEM'',''KHOA_PHONG'',0),
    (''CASHIER'',''HE_THONG'',''TAO'',''KHOA_PHONG'',0),
    (''CASHIER'',''HE_THONG'',''SUA'',''KHOA_PHONG'',0),
    (''ADMIN'',''HE_THONG'',''QUAN_LY_PHAN_QUYEN'',''CO_SO'',1),
    (''RECEPTIONIST'',''HE_THONG'',''QUAN_LY_PHAN_QUYEN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''HE_THONG'',''QUAN_LY_PHAN_QUYEN'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''HE_THONG'',''QUAN_LY_PHAN_QUYEN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''HE_THONG'',''QUAN_LY_PHAN_QUYEN'',''KHOA_PHONG'',0),
    (''CASHIER'',''HE_THONG'',''QUAN_LY_PHAN_QUYEN'',''KHOA_PHONG'',0),
    (''ADMIN'',''KIEM_TOAN'',''DOC_NHAT_KY_KIEM_TOAN'',''CO_SO'',1),
    (''RECEPTIONIST'',''KIEM_TOAN'',''DOC_NHAT_KY_KIEM_TOAN'',''KHOA_PHONG'',0),
    (''DOCTOR'',''KIEM_TOAN'',''DOC_NHAT_KY_KIEM_TOAN'',''KHOA_PHONG'',0),
    (''LAB_TECH'',''KIEM_TOAN'',''DOC_NHAT_KY_KIEM_TOAN'',''KHOA_PHONG'',0),
    (''PHARMACIST'',''KIEM_TOAN'',''DOC_NHAT_KY_KIEM_TOAN'',''KHOA_PHONG'',0),
    (''CASHIER'',''KIEM_TOAN'',''DOC_NHAT_KY_KIEM_TOAN'',''KHOA_PHONG'',0);
IF EXISTS (SELECT 1 FROM @Q q WHERE NOT EXISTS (SELECT 1 FROM dbo.VaiTro v WHERE v.tenVaiTro=q.vaiTro AND v.isDeleted=0))
    THROW 51000, ''Thiếu vai trò trong ma trận.'', 1;
-- Thu hồi quyền cũ trong các phân hệ thuộc ma trận để tránh quyền rộng còn hiệu lực.
UPDATE m SET duocPhep=0, updatedAt=SYSUTCDATETIME(), version=m.version+1
FROM dbo.MaTranPhanQuyen m
WHERE m.isDeleted=0 AND m.duocPhep=1 AND m.phanHe IN (SELECT DISTINCT phanHe FROM @Q)
  AND NOT EXISTS (SELECT 1 FROM @Q q JOIN dbo.VaiTro v ON v.tenVaiTro=q.vaiTro AND v.isDeleted=0
    WHERE v.id=m.maVaiTro AND q.phanHe=m.phanHe AND q.hanhDong=m.hanhDong);
UPDATE m SET phamViDuLieu=q.phamVi,duocPhep=q.duocPhep,updatedAt=SYSUTCDATETIME(),version=m.version+1
FROM dbo.MaTranPhanQuyen m JOIN dbo.VaiTro v ON v.id=m.maVaiTro AND v.isDeleted=0
JOIN @Q q ON q.vaiTro=v.tenVaiTro AND q.phanHe=m.phanHe AND q.hanhDong=m.hanhDong
WHERE m.isDeleted=0 AND (m.phamViDuLieu<>q.phamVi OR m.phamViDuLieu IS NULL OR m.duocPhep<>q.duocPhep);
INSERT dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep)
SELECT v.id,q.phanHe,q.hanhDong,q.phamVi,q.duocPhep FROM @Q q
JOIN dbo.VaiTro v ON v.tenVaiTro=q.vaiTro AND v.isDeleted=0
WHERE NOT EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen m WHERE m.maVaiTro=v.id AND m.phanHe=q.phanHe AND m.hanhDong=q.hanhDong AND m.isDeleted=0);
ALTER TABLE dbo.MaTranPhanQuyen WITH CHECK ADD CONSTRAINT CK_MaTranPhanQuyen_ActiveAllowScope
CHECK (isDeleted=1 OR duocPhep=0 OR (phamViDuLieu IS NOT NULL AND phamViDuLieu IN (''KHOA_PHONG'',''CO_SO'',''PHAN_CONG'',''CA_NHAN'',''KHO_DUOC_GIAO'')));
';

    -- V59__Lich_Su_Quan_Ly_Phan_Quyen.sql
    SET @step = N'V59__Lich_Su_Quan_Ly_Phan_Quyen.sql';
    EXEC sys.sp_executesql N'
-- Lịch sử thay đổi quyền chi tiết, ghi cùng giao dịch cập nhật.
IF OBJECT_ID(N''dbo.LichSuQuanLyPhanQuyen'', N''U'') IS NULL
BEGIN
    CREATE TABLE dbo.LichSuQuanLyPhanQuyen (
        id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        maCoSo INT NOT NULL,
        maNguoiThucHien INT NOT NULL,
        loai VARCHAR(30) NOT NULL,
        maDoiTuong INT NOT NULL,
        lyDo NVARCHAR(500) NOT NULL,
        truocThayDoi NVARCHAR(MAX) NOT NULL,
        sauThayDoi NVARCHAR(MAX) NOT NULL,
        thoiGian DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME()
    );
    CREATE INDEX IX_LichSuQuanLyPhanQuyen_CoSo
        ON dbo.LichSuQuanLyPhanQuyen(maCoSo, id DESC);
END;
';
    EXEC sys.sp_executesql N'
-- Các ô Cần chốt trong ma trận 52 dòng. Quyền vẫn bị từ chối cho đến khi có quyết định.
IF OBJECT_ID(N''dbo.ChoChotPhanQuyen'', N''U'') IS NULL
BEGIN
    CREATE TABLE dbo.ChoChotPhanQuyen (
        maVaiTro INT NOT NULL,
        phanHe VARCHAR(50) NOT NULL,
        hanhDong VARCHAR(50) NOT NULL,
        ghiChu NVARCHAR(500) NOT NULL,
        daChot BIT NOT NULL DEFAULT 0,
        maNguoiChot INT NULL,
        thoiGianChot DATETIME2 NULL,
        CONSTRAINT PK_ChoChotPhanQuyen PRIMARY KEY(maVaiTro, phanHe, hanhDong),
        CONSTRAINT FK_ChoChotPhanQuyen_VaiTro FOREIGN KEY(maVaiTro) REFERENCES dbo.VaiTro(id)
    );
END;
INSERT dbo.ChoChotPhanQuyen(maVaiTro, phanHe, hanhDong, ghiChu)
SELECT v.id, q.phanHe, q.hanhDong, q.ghiChu
FROM (VALUES
    (''ADMIN'',''BENH_AN_DIEN_TU'',''XEM'',N''Quyền chuyên môn của quản trị cần chốt riêng.''),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''MO_KHOA_BENH_AN'',N''Chốt người phụ trách chuyên môn và lưu lý do.''),
    (''ADMIN'',''BENH_AN_DIEN_TU'',''IN'',N''Kiểm tra cùng phạm vi với quyền xem.''),
    (''ADMIN'',''CAN_LAM_SANG'',''XEM'',N''Kỹ thuật viên xem chỉ định nhận thực hiện.''),
    (''DOCTOR'',''CAN_LAM_SANG'',''DUYET_KET_QUA'',N''Chốt người có thẩm quyền duyệt theo từng đơn vị.''),
    (''LAB_TECH'',''CAN_LAM_SANG'',''DUYET_KET_QUA'',N''Chốt người có thẩm quyền duyệt theo từng đơn vị.''),
    (''ADMIN'',''DON_THUOC'',''XEM'',N''Dược sĩ xem đơn thuộc luồng cấp phát.''),
    (''ADMIN'',''KHO'',''DUYET_KIEM_KE'',N''Chốt người duyệt và tách quyền khỏi lập phiếu.''),
    (''ADMIN'',''KHO'',''DIEU_CHINH_TON'',N''Chốt người duyệt và tách quyền khỏi lập phiếu.''),
    (''PHARMACIST'',''KHO'',''DUYET_KIEM_KE'',N''Chốt người duyệt và tách quyền khỏi lập phiếu.''),
    (''PHARMACIST'',''KHO'',''DIEU_CHINH_TON'',N''Chốt người duyệt và tách quyền khỏi lập phiếu.''),
    (''ADMIN'',''VIEN_PHI'',''TAO'',N''Chốt ai được đổi đối tượng và ở trạng thái nào.''),
    (''ADMIN'',''VIEN_PHI'',''DOI_DOI_TUONG_CHI_TRA'',N''Chốt ai được đổi đối tượng và ở trạng thái nào.''),
    (''DOCTOR'',''VIEN_PHI'',''TAO'',N''Chốt ai được đổi đối tượng và ở trạng thái nào.''),
    (''DOCTOR'',''VIEN_PHI'',''DOI_DOI_TUONG_CHI_TRA'',N''Chốt ai được đổi đối tượng và ở trạng thái nào.''),
    (''ADMIN'',''VIEN_PHI'',''HOAN_TIEN'',N''Hai quyền độc lập. Chốt người lập và người duyệt.''),
    (''ADMIN'',''VIEN_PHI'',''DAO_GIAO_DICH'',N''Hai quyền độc lập. Chốt người lập và người duyệt.''),
    (''CASHIER'',''VIEN_PHI'',''HOAN_TIEN'',N''Hai quyền độc lập. Chốt người lập và người duyệt.''),
    (''CASHIER'',''VIEN_PHI'',''DAO_GIAO_DICH'',N''Hai quyền độc lập. Chốt người lập và người duyệt.''),
    (''ADMIN'',''NHAN_SU'',''XEM_LUONG'',N''Chốt người phụ trách nhân sự và tiền lương.''),
    (''ADMIN'',''NHAN_SU'',''QUAN_LY_LUONG'',N''Chốt người phụ trách nhân sự và tiền lương.''),
    (''ADMIN'',''NHAN_SU'',''CAU_HINH_LUONG'',N''Tách quyền cấu hình và duyệt chốt kỳ.''),
    (''ADMIN'',''NHAN_SU'',''CHOT_KY_LUONG'',N''Tách quyền cấu hình và duyệt chốt kỳ.''),
    (''CASHIER'',''BAO_CAO'',''XEM_BAO_CAO_DOANH_THU'',N''Chốt thu ngân xem theo ca hay toàn cơ sở.''),
    (''DOCTOR'',''BAO_CAO'',''IN'',N''Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.''),
    (''DOCTOR'',''BAO_CAO'',''XUAT_TEP'',N''Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.''),
    (''PHARMACIST'',''BAO_CAO'',''IN'',N''Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.''),
    (''PHARMACIST'',''BAO_CAO'',''XUAT_TEP'',N''Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.''),
    (''CASHIER'',''BAO_CAO'',''IN'',N''Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.''),
    (''CASHIER'',''BAO_CAO'',''XUAT_TEP'',N''Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.'')
) q(vaiTro, phanHe, hanhDong, ghiChu)
JOIN dbo.VaiTro v ON v.tenVaiTro=q.vaiTro AND v.isDeleted=0
JOIN dbo.MaTranPhanQuyen m ON m.maVaiTro=v.id AND m.phanHe=q.phanHe
    AND m.hanhDong=q.hanhDong AND m.isDeleted=0 AND m.duocPhep=0
WHERE NOT EXISTS (SELECT 1 FROM dbo.ChoChotPhanQuyen c
    WHERE c.maVaiTro=v.id AND c.phanHe=q.phanHe AND c.hanhDong=q.hanhDong);
';
    EXEC sys.sp_executesql N'
CREATE OR ALTER TRIGGER dbo.TR_LichSuQuanLyPhanQuyen_AppendOnly
ON dbo.LichSuQuanLyPhanQuyen AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    THROW 51000, ''Permission history is append-only.'', 1;
END;
';

    -- V60__Open_All_Admin_Permissions.sql
    SET @step = N'V60__Open_All_Admin_Permissions.sql';
    EXEC sys.sp_executesql N'
-- V60: Cấp toàn bộ quyền đang hoạt động cho vai trò ADMIN.
-- Không thay đổi phanHe, hanhDong hoặc phamViDuLieu; chỉ bỏ chặn duocPhep.
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
';
    EXEC sys.sp_executesql N'
DECLARE @adminRoleId INT = (
    SELECT TOP 1 id
    FROM dbo.VaiTro
    WHERE tenVaiTro = ''ADMIN'' AND isDeleted = 0
);

IF @adminRoleId IS NOT NULL
BEGIN
    UPDATE dbo.MaTranPhanQuyen
    SET duocPhep = 1,
        updatedAt = SYSUTCDATETIME(),
        version = version + 1
    WHERE maVaiTro = @adminRoleId
      AND isDeleted = 0
      AND duocPhep = 0;

    IF OBJECT_ID(N''dbo.ChoChotPhanQuyen'', N''U'') IS NULL
    BEGIN
        THROW 51000, ''Ma trận quyền chưa được khởi tạo. Hãy chạy migration V59 trước V60.'', 1;
    END;

    DECLARE @adminActorId INT = (
        SELECT TOP 1 nv.id
        FROM dbo.NhanVien nv
        JOIN dbo.NhanVienVaiTro nvt
          ON nvt.maNhanVien = nv.id
         AND nvt.isDeleted = 0
        WHERE nvt.maVaiTro = @adminRoleId
          AND nv.hoatDong = 1
          AND nv.isDeleted = 0
        ORDER BY nv.id
    );

    UPDATE dbo.ChoChotPhanQuyen
    SET daChot = 1,
        maNguoiChot = COALESCE(@adminActorId, maNguoiChot),
        thoiGianChot = SYSUTCDATETIME()
    WHERE maVaiTro = @adminRoleId
      AND daChot = 0;

    IF OBJECT_ID(N''dbo.LichSuQuanLyPhanQuyen'', N''U'') IS NOT NULL
    BEGIN
        DECLARE @facilityId INT = COALESCE(
            (SELECT TOP 1 maCoSo FROM dbo.PhanQuyenCoSo
             WHERE maNhanVien = @adminActorId AND isDeleted = 0 ORDER BY maCoSo),
            1
        );

        INSERT dbo.LichSuQuanLyPhanQuyen (
            maCoSo, maNguoiThucHien, loai, maDoiTuong,
            lyDo, truocThayDoi, sauThayDoi
        )
        SELECT
            @facilityId,
            COALESCE(@adminActorId, 1),
            ''ADMIN_FULL_ACCESS'',
            @adminRoleId,
            N''Migration V60: mở toàn bộ quyền đang hoạt động cho vai trò ADMIN.'',
            N''{"duocPhep":false}'',
            N''{"duocPhep":true}'';
    END;
END;
';

    -- V61__Grant_Admin_Print_All_Modules.sql
    SET @step = N'V61__Grant_Admin_Print_All_Modules.sql';
    EXEC sys.sp_executesql N'
-- V61: Cấp quyền in cho ADMIN ở mọi phân hệ hỗ trợ hành động IN.
-- Giữ nguyên phạm vi của các quyền IN đã có; quyền mới giới hạn theo khoa/phòng.
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
';
    EXEC sys.sp_executesql N'
DECLARE @adminRoleId INT = (
    SELECT TOP 1 id
    FROM dbo.VaiTro
    WHERE tenVaiTro = ''ADMIN'' AND isDeleted = 0
);

IF @adminRoleId IS NOT NULL
BEGIN
    DECLARE @printModules TABLE (phanHe VARCHAR(50) PRIMARY KEY);
    INSERT INTO @printModules (phanHe) VALUES
        (''TRANG_CHU''),
        (''DANH_MUC''),
        (''HE_THONG''),
        (''BENH_NHAN''),
        (''TIEP_DON''),
        (''LICH_HEN''),
        (''BENH_AN_DIEN_TU''),
        (''CAN_LAM_SANG''),
        (''DON_THUOC''),
        (''KHO''),
        (''VIEN_PHI''),
        (''NHAN_SU''),
        (''BAO_CAO''),
        (''TIEN_SU_BENH'');

    UPDATE m
    SET duocPhep = 1,
        updatedAt = SYSUTCDATETIME(),
        version = version + 1
    FROM dbo.MaTranPhanQuyen m
    JOIN @printModules p ON p.phanHe = m.phanHe
    WHERE m.maVaiTro = @adminRoleId
      AND m.hanhDong = ''IN''
      AND m.isDeleted = 0
      AND m.duocPhep = 0;

    INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdBy)
    SELECT @adminRoleId, p.phanHe, ''IN'', ''KHOA_PHONG'', 1, actor.id
    FROM @printModules p
    OUTER APPLY (
        SELECT TOP 1 nv.id
        FROM dbo.NhanVien nv
        JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
        WHERE nvt.maVaiTro = @adminRoleId AND nv.hoatDong = 1 AND nv.isDeleted = 0
        ORDER BY nv.id
    ) actor
    WHERE NOT EXISTS (
        SELECT 1
        FROM dbo.MaTranPhanQuyen m
        WHERE m.maVaiTro = @adminRoleId
          AND m.phanHe = p.phanHe
          AND m.hanhDong = ''IN''
          AND m.isDeleted = 0
    );

    IF OBJECT_ID(N''dbo.LichSuQuanLyPhanQuyen'', N''U'') IS NOT NULL
    BEGIN
        DECLARE @adminActorId INT = (
            SELECT TOP 1 nv.id
            FROM dbo.NhanVien nv
            JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
            WHERE nvt.maVaiTro = @adminRoleId AND nv.hoatDong = 1 AND nv.isDeleted = 0
            ORDER BY nv.id
        );
        DECLARE @facilityId INT = COALESCE(
            (SELECT TOP 1 maCoSo FROM dbo.PhanQuyenCoSo
             WHERE maNhanVien = @adminActorId AND isDeleted = 0 ORDER BY maCoSo),
            1
        );

        INSERT dbo.LichSuQuanLyPhanQuyen (
            maCoSo, maNguoiThucHien, loai, maDoiTuong,
            lyDo, truocThayDoi, sauThayDoi
        )
        SELECT
            @facilityId,
            COALESCE(@adminActorId, 1),
            ''ADMIN_PRINT_ALL'',
            @adminRoleId,
            N''Migration V61: cấp quyền in ADMIN cho mọi phân hệ hỗ trợ IN.'',
            N''Các quyền IN chưa được cấp hoặc đang bị từ chối.'',
            N''Quyền IN được cấp; quyền mới dùng phạm vi KHOA_PHONG.'';
    END;
END;
';

    -- V62__Admin_Facility_Wide_Permissions.sql
    SET @step = N'V62__Admin_Facility_Wide_Permissions.sql';
    EXEC sys.sp_executesql N'
-- ADMIN receives every active permission action represented in the role matrix,
-- while application authorization expands those grants to the current facility.
-- Session, employee assignment, target facility, and business rules stay enforced.
SET NOCOUNT ON;

DECLARE @adminRole TABLE (id INT PRIMARY KEY);
INSERT INTO @adminRole (id)
SELECT id FROM dbo.VaiTro WHERE tenVaiTro = ''ADMIN'' AND isDeleted = 0;

IF EXISTS (SELECT 1 FROM @adminRole)
BEGIN
    DECLARE @modules TABLE (ma VARCHAR(50) PRIMARY KEY);
    INSERT INTO @modules (ma) VALUES
        (''TRANG_CHU''), (''DANH_MUC''), (''HE_THONG''), (''BENH_NHAN''), (''TIEP_DON''),
        (''LICH_HEN''), (''BENH_AN_DIEN_TU''), (''CAN_LAM_SANG''), (''DON_THUOC''), (''KHO''),
        (''VIEN_PHI''), (''NHAN_SU''), (''BAO_CAO''), (''TIEN_SU_BENH''), (''KIEM_TOAN'');

    DECLARE @actions TABLE (ma VARCHAR(50) PRIMARY KEY);
    INSERT INTO @actions (ma) VALUES
        (''XEM''), (''TAO''), (''SUA''), (''XOA''), (''DUYET''), (''IN''), (''XUAT_TEP''),
        (''MO_KHOA_BENH_AN''), (''DOC_NHAT_KY_KIEM_TOAN''), (''XUAT_KHO''), (''NHAN_KHO''),
        (''DAO_GIAO_DICH''), (''GHI_NHAN_TIEU_HAO''), (''XEM_BAO_CAO_DOANH_THU''),
        (''XEM_BAO_CAO_KHO''), (''XEM_BAO_CAO_LUOT_KHAM''), (''KHOA_BENH_AN''),
        (''GHI_NHAN_THANH_TOAN''), (''DOI_DOI_TUONG_CHI_TRA''), (''QUAN_LY_PHAN_QUYEN''),
        (''XEM_TAT_CA_KHOA''), (''QUAN_LY_TU_TRUC''), (''XEM_LUONG''), (''QUAN_LY_LUONG''),
        (''CAU_HINH_LUONG''), (''XEM_LUOT_TOAN_KHOA''), (''THAO_TAC_TOAN_CO_SO''),
        (''THAO_TAC_LUOT_TOAN_KHOA''), (''XEM_BAO_CAO_TOAN_CO_SO''), (''TIEP_DON_TOAN_CO_SO''),
        (''XAC_NHAN''), (''HUY''), (''GHI_NHAN_DEN_KHAM''), (''XEM_HANG_DOI''), (''XEM_HOA_DON''),
        (''XEM_CONG_NO''), (''IN_BIEN_NHAN''), (''XEM_DU_LIEU_CA_NHAN''), (''QUAN_LY_LICH_TRUC''),
        (''QUAN_LY_CHAM_CONG''), (''CHOT_KY_LUONG''), (''HOAN_TIEN''), (''HOAN_TAT_KHAM''),
        (''KY''), (''KY_DON''), (''HUY_CHI_DINH''), (''TIEP_NHAN''), (''LAY_MAU''),
        (''NHAP_KET_QUA''), (''DUYET_KET_QUA''), (''CAP_PHAT''), (''XEM_HANH_CHINH''),
        (''HUY_LUOT''), (''TAO_PHIEU_KHO''), (''LAP_KIEM_KE''), (''YEU_CAU_NHAP_BU''),
        (''DUYET_KIEM_KE''), (''DIEU_CHINH_TON'');

    ;WITH NormalizedGrants AS (
        SELECT DISTINCT
            CASE UPPER(LTRIM(RTRIM(m.phanHe)))
                WHEN ''HOME'' THEN ''TRANG_CHU''
                WHEN ''CATALOG'' THEN ''DANH_MUC''
                WHEN ''SYSTEM'' THEN ''HE_THONG''
                WHEN ''PATIENT'' THEN ''BENH_NHAN''
                WHEN ''RECEPTION'' THEN ''TIEP_DON''
                WHEN ''APPOINTMENT'' THEN ''LICH_HEN''
                WHEN ''EMR'' THEN ''BENH_AN_DIEN_TU''
                WHEN ''KHAM_BENH'' THEN ''BENH_AN_DIEN_TU''
                WHEN ''EXAMINATION'' THEN ''BENH_AN_DIEN_TU''
                WHEN ''CLS'' THEN ''CAN_LAM_SANG''
                WHEN ''XET_NGHIEM'' THEN ''CAN_LAM_SANG''
                WHEN ''CDHA'' THEN ''CAN_LAM_SANG''
                WHEN ''PARACLINICAL'' THEN ''CAN_LAM_SANG''
                WHEN ''PRESCRIPTION'' THEN ''DON_THUOC''
                WHEN ''INVENTORY'' THEN ''KHO''
                WHEN ''NHA_THUOC'' THEN ''KHO''
                WHEN ''PHARMACY'' THEN ''KHO''
                WHEN ''BILLING'' THEN ''VIEN_PHI''
                WHEN ''THU_NGAN'' THEN ''VIEN_PHI''
                WHEN ''REPORT'' THEN ''BAO_CAO''
                WHEN ''AUDIT'' THEN ''KIEM_TOAN''
                ELSE UPPER(LTRIM(RTRIM(m.phanHe)))
            END AS phanHe,
            CASE UPPER(LTRIM(RTRIM(m.hanhDong)))
                WHEN ''THEM'' THEN ''TAO''
                WHEN ''IN_XUAT'' THEN ''IN''
                WHEN ''XUAT_FILE'' THEN ''XUAT_TEP''
                WHEN ''MO_KHOA_EMR'' THEN ''MO_KHOA_BENH_AN''
                WHEN ''AUDIT_READ'' THEN ''DOC_NHAT_KY_KIEM_TOAN''
                ELSE UPPER(LTRIM(RTRIM(m.hanhDong)))
            END AS hanhDong
        FROM dbo.MaTranPhanQuyen m
        WHERE m.isDeleted = 0
    )
    INSERT INTO dbo.MaTranPhanQuyen
        (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdBy)
    SELECT adminRole.id, grants.phanHe, grants.hanhDong, ''KHOA_PHONG'', 1, actor.id
    FROM @adminRole adminRole
    CROSS JOIN NormalizedGrants grants
    JOIN @modules modules ON modules.ma = grants.phanHe
    JOIN @actions actions ON actions.ma = grants.hanhDong
    OUTER APPLY (
        SELECT TOP 1 nv.id
        FROM dbo.NhanVien nv
        JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
        WHERE nvt.maVaiTro = adminRole.id AND nv.hoatDong = 1 AND nv.isDeleted = 0
        ORDER BY nv.id
    ) actor
    WHERE NOT EXISTS (
        SELECT 1 FROM dbo.MaTranPhanQuyen existing
        WHERE existing.maVaiTro = adminRole.id
          AND existing.phanHe = grants.phanHe
          AND existing.hanhDong = grants.hanhDong
          AND existing.isDeleted = 0
    );

    UPDATE m
    SET duocPhep = 1,
        updatedAt = SYSUTCDATETIME(),
        version = version + 1
    FROM dbo.MaTranPhanQuyen m
    JOIN @adminRole adminRole ON adminRole.id = m.maVaiTro
    WHERE m.isDeleted = 0
      AND m.duocPhep = 0;

    IF OBJECT_ID(N''dbo.LichSuQuanLyPhanQuyen'', N''U'') IS NOT NULL
    BEGIN
        DECLARE @adminActorId INT = (
            SELECT TOP 1 nv.id
            FROM dbo.NhanVien nv
            JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
            JOIN @adminRole role ON role.id = nvt.maVaiTro
            WHERE nv.hoatDong = 1 AND nv.isDeleted = 0
            ORDER BY nv.id
        );
        DECLARE @facilityId INT = COALESCE(
            (SELECT TOP 1 maCoSo FROM dbo.PhanQuyenCoSo
             WHERE maNhanVien = @adminActorId AND isDeleted = 0 ORDER BY maCoSo),
            1
        );

        INSERT dbo.LichSuQuanLyPhanQuyen (
            maCoSo, maNguoiThucHien, loai, maDoiTuong,
            lyDo, truocThayDoi, sauThayDoi
        )
        SELECT @facilityId, COALESCE(@adminActorId, 1), ''ADMIN_FACILITY_WIDE'',
               role.id,
               N''Migration V62: mở các quyền đang hoạt động của ADMIN; phạm vi cơ sở được áp dụng tại dịch vụ phân quyền.'',
               N''Quyền ADMIN theo khoa/phòng hoặc chưa được cấp.'',
               N''Quyền ADMIN được cấp; chính sách runtime giới hạn dữ liệu trong cơ sở hiện tại.''
        FROM @adminRole role
        WHERE @adminActorId IS NOT NULL
          AND NOT EXISTS (
              SELECT 1
              FROM dbo.LichSuQuanLyPhanQuyen history
              WHERE history.loai = ''ADMIN_FACILITY_WIDE''
                AND history.maDoiTuong = role.id
          );
    END;
END;
';

    -- V63__Appointment_Queue_Priority_Indexes.sql
    SET @step = N'V63__Appointment_Queue_Priority_Indexes.sql';
    EXEC sys.sp_executesql N'
-- Hỗ trợ đọc hàng chờ của một phòng/ngày và kiểm tra lượt đang khám.
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.LuotKham'') AND name=N''IX_LuotKham_HangCho_PhongNgay'')
    CREATE NONCLUSTERED INDEX IX_LuotKham_HangCho_PhongNgay
    ON dbo.LuotKham(maCoSo,maKhoa,maPhongKham,ngayKham,trangThai)
    INCLUDE(maBacSi,maLichHen,maBenhNhan,soThuTu,soThuTuDisplay,thoiGianTiepNhan,version)
    WHERE isDeleted=0;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.LuotKham'') AND name=N''IX_LuotKham_DangKham_BacSi'')
    CREATE NONCLUSTERED INDEX IX_LuotKham_DangKham_BacSi
    ON dbo.LuotKham(maBacSi,maPhongKham)
    WHERE isDeleted=0 AND trangThai=''DANG_KHAM'';
';

    -- V64__Paraclinical_Queue_Indexes.sql
    SET @step = N'V64__Paraclinical_Queue_Indexes.sql';
    EXEC sys.sp_executesql N'
-- Hỗ trợ lọc hàng đợi CLS và tra cứu chẩn đoán, bảo hiểm theo từng lượt.
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.ChiDinhDichVu'') AND name=N''IX_ChiDinhDichVu_NgayChiDinh'')
    CREATE NONCLUSTERED INDEX IX_ChiDinhDichVu_NgayChiDinh
    ON dbo.ChiDinhDichVu(thoiGianChiDinh,maLuotKham)
    INCLUDE(maDichVu,maPhongThucHien,trangThai)
    WHERE isDeleted=0;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.ChiDinhDichVu'') AND name=N''IX_ChiDinhDichVu_NgayTraKetQua'')
    CREATE NONCLUSTERED INDEX IX_ChiDinhDichVu_NgayTraKetQua
    ON dbo.ChiDinhDichVu(thoiGianTraKetQua,maLuotKham)
    INCLUDE(maDichVu,maPhongThucHien,trangThai)
    WHERE isDeleted=0 AND thoiGianTraKetQua IS NOT NULL;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.ChanDoan'') AND name=N''IX_ChanDoan_LuotKham_Chinh'')
    CREATE NONCLUSTERED INDEX IX_ChanDoan_LuotKham_Chinh
    ON dbo.ChanDoan(maLuotKham,laChinh DESC,id DESC)
    INCLUDE(maICD,chanDoanText)
    WHERE isDeleted=0;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.BaoHiem'') AND name=N''IX_BaoHiem_BenhNhan_Han'')
    CREATE NONCLUSTERED INDEX IX_BaoHiem_BenhNhan_Han
    ON dbo.BaoHiem(maBenhNhan,ngayHetHan DESC,id DESC)
    INCLUDE(soBaoHiem,mucHuong)
    WHERE isDeleted=0;
';

    -- Tạo bảng DanhMucBaoCao theo BaoCaoDanhMucRepository.java
    SET @step = N'Tạo bảng DanhMucBaoCao theo BaoCaoDanhMucRepository.java';
    EXEC sys.sp_executesql N'
IF OBJECT_ID(''dbo.DanhMucBaoCao'', ''U'') IS NULL
CREATE TABLE dbo.DanhMucBaoCao (
    id INT IDENTITY(1,1) PRIMARY KEY,
    reportKey NVARCHAR(120) NOT NULL UNIQUE,
    danhMuc NVARCHAR(200) NOT NULL,
    nhomBaoCao NVARCHAR(200) NOT NULL,
    tenBaoCao NVARCHAR(250) NOT NULL,
    tenTepTin NVARCHAR(250) NULL,
    maBaoCao NVARCHAR(80) NULL,
    duongDanMau NVARCHAR(500) NULL,
    thuTu INT NOT NULL DEFAULT 0,
    isDeleted BIT NOT NULL DEFAULT 0,
    createdAt DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    updatedAt DATETIME2 NOT NULL DEFAULT SYSDATETIME()
);
';

    -- V65__Consolidate_Report_Catalog.sql
    SET @step = N'V65__Consolidate_Report_Catalog.sql';
    EXEC sys.sp_executesql N'
-- Retain seven supported data reports and hide duplicated/unsupported built-in placeholders.
-- User-created report entries and linked file paths are preserved.
IF OBJECT_ID(''dbo.DanhMucBaoCao'', ''U'') IS NOT NULL
BEGIN
    DECLARE @CanonicalReports TABLE (
        reportKey NVARCHAR(120) NOT NULL PRIMARY KEY,
        danhMuc NVARCHAR(200) NOT NULL,
        nhomBaoCao NVARCHAR(200) NOT NULL,
        tenBaoCao NVARCHAR(250) NOT NULL,
        maBaoCao NVARCHAR(80) NOT NULL,
        thuTu INT NOT NULL
    );

    INSERT INTO @CanonicalReports (reportKey, danhMuc, nhomBaoCao, tenBaoCao, maBaoCao, thuTu)
    VALUES
        (N''builtin-0'', N''Tiếp đón'', N''Lượt khám & bệnh án ngoại trú'', N''Lượt khám & bệnh án ngoại trú'', N''1001'', 0),
        (N''builtin-5'', N''Tiếp đón'', N''Lịch hẹn'', N''Lịch hẹn'', N''1004'', 1),
        (N''builtin-9'', N''Phòng khám'', N''Đơn thuốc'', N''Đơn thuốc'', N''101002'', 2),
        (N''builtin-11'', N''Phòng khám'', N''Chỉ định cận lâm sàng'', N''Chỉ định cận lâm sàng'', N''101005'', 3),
        (N''builtin-19'', N''Thu ngân'', N''Hóa đơn viện phí'', N''Hóa đơn viện phí'', N'''', 4),
        (N''builtin-16'', N''Thu ngân'', N''Phiếu thu / tạm ứng'', N''Phiếu thu / tạm ứng'', N'''', 5),
        (N''builtin-14'', N''Thu ngân'', N''Phiếu hoàn trả'', N''Phiếu hoàn trả'', N'''', 6);

    UPDATE target
       SET target.danhMuc = source.danhMuc,
           target.nhomBaoCao = source.nhomBaoCao,
           target.tenBaoCao = source.tenBaoCao,
           target.tenTepTin = CASE
               WHEN NULLIF(LTRIM(RTRIM(target.duongDanMau)), N'''') IS NULL THEN N''''
               ELSE COALESCE(target.tenTepTin, N'''')
           END,
           target.maBaoCao = source.maBaoCao,
           target.thuTu = source.thuTu,
           target.isDeleted = 0,
           target.updatedAt = SYSDATETIME()
      FROM dbo.DanhMucBaoCao target
      JOIN @CanonicalReports source ON source.reportKey = target.reportKey;

    INSERT INTO dbo.DanhMucBaoCao
        (reportKey, danhMuc, nhomBaoCao, tenBaoCao, tenTepTin, maBaoCao, duongDanMau, thuTu)
    SELECT source.reportKey, source.danhMuc, source.nhomBaoCao, source.tenBaoCao, N'''',
           source.maBaoCao, N'''', source.thuTu
      FROM @CanonicalReports source
     WHERE NOT EXISTS (
         SELECT 1 FROM dbo.DanhMucBaoCao target WHERE target.reportKey = source.reportKey
     );

    UPDATE dbo.DanhMucBaoCao
       SET isDeleted = 1, updatedAt = SYSDATETIME()
     WHERE isDeleted = 0
       AND reportKey LIKE N''builtin-%''
       AND reportKey NOT IN (SELECT reportKey FROM @CanonicalReports);
END;
';

    -- V66__Patient_App_Query_Indexes.sql
    SET @step = N'V66__Patient_App_Query_Indexes.sql';
    EXEC sys.sp_executesql N'
-- Indexes supporting patient-owned appointment, visit, prescription, and released-result reads.
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.LichHen'') AND name = N''IX_LichHen_BenhNhan_LichSu'')
    CREATE NONCLUSTERED INDEX IX_LichHen_BenhNhan_LichSu
    ON dbo.LichHen(maCoSo, maBenhNhan, thoiGianBatDau DESC)
    INCLUDE(maKhoa, maBacSi, thoiGianKetThuc, trangThai, ghiChuHuy)
    WHERE isDeleted = 0;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.LuotKham'') AND name = N''IX_LuotKham_BenhNhan_LichSu'')
    CREATE NONCLUSTERED INDEX IX_LuotKham_BenhNhan_LichSu
    ON dbo.LuotKham(maCoSo, maBenhNhan, ngayKham DESC, id DESC)
    INCLUDE(maBacSi, maKhoa, maLichHen, trangThai, loaiDangKyKham, emrLocked)
    WHERE isDeleted = 0;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.DonThuoc'') AND name = N''IX_DonThuoc_LuotKham_Patient'')
    CREATE NONCLUSTERED INDEX IX_DonThuoc_LuotKham_Patient
    ON dbo.DonThuoc(maLuotKham, trangThai)
    INCLUDE(ngayKe)
    WHERE isDeleted = 0;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.ChiTietDonThuoc'') AND name = N''IX_ChiTietDonThuoc_DonThuoc_Patient'')
    CREATE NONCLUSTERED INDEX IX_ChiTietDonThuoc_DonThuoc_Patient
    ON dbo.ChiTietDonThuoc(maDonThuoc, id)
    INCLUDE(maItem, lieuDung, tanSuat, soNgay, duongDung)
    WHERE isDeleted = 0;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.ChiDinhDichVu'') AND name = N''IX_ChiDinhDichVu_LuotKham_DaTra'')
    CREATE NONCLUSTERED INDEX IX_ChiDinhDichVu_LuotKham_DaTra
    ON dbo.ChiDinhDichVu(maLuotKham, thoiGianTraKetQua)
    INCLUDE(maDichVu, trangThai)
    WHERE isDeleted = 0 AND thoiGianTraKetQua IS NOT NULL;
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.ChiTietKetQuaXetNghiem'') AND name = N''IX_ChiTietKetQuaXetNghiem_ChiDinh'')
    CREATE NONCLUSTERED INDEX IX_ChiTietKetQuaXetNghiem_ChiDinh
    ON dbo.ChiTietKetQuaXetNghiem(maChiDinhDichVu, id)
    INCLUDE(tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia)
    WHERE isDeleted = 0;
';

    -- V60_extend_item_pharmacy_fields.sql
    SET @step = N'V60_extend_item_pharmacy_fields.sql';
    EXEC sys.sp_executesql N'
-- ============================================================================
-- V60: Mở rộng cột nghiệp vụ dược & vật tư trên bảng dbo.Item
-- An toàn chạy lại nhiều lần (idempotent) trên clinicDb / clinicDb_Demo.
-- ============================================================================

IF COL_LENGTH(''dbo.Item'', ''maThuocBHYT'') IS NULL
    ALTER TABLE dbo.Item ADD maThuocBHYT NVARCHAR(100) NULL;

IF COL_LENGTH(''dbo.Item'', ''donViSuDung'') IS NULL
    ALTER TABLE dbo.Item ADD donViSuDung NVARCHAR(50) NULL;

IF COL_LENGTH(''dbo.Item'', ''maHoatChat'') IS NULL
    ALTER TABLE dbo.Item ADD maHoatChat NVARCHAR(100) NULL;

IF COL_LENGTH(''dbo.Item'', ''duongDung'') IS NULL
    ALTER TABLE dbo.Item ADD duongDung NVARCHAR(100) NULL;

IF COL_LENGTH(''dbo.Item'', ''bietDuoc'') IS NULL
    ALTER TABLE dbo.Item ADD bietDuoc NVARCHAR(255) NULL;

IF COL_LENGTH(''dbo.Item'', ''maVach'') IS NULL
    ALTER TABLE dbo.Item ADD maVach NVARCHAR(100) NULL;

IF COL_LENGTH(''dbo.Item'', ''maATC'') IS NULL
    ALTER TABLE dbo.Item ADD maATC NVARCHAR(50) NULL;

IF COL_LENGTH(''dbo.Item'', ''maDuocQuocGia'') IS NULL
    ALTER TABLE dbo.Item ADD maDuocQuocGia NVARCHAR(100) NULL;

IF COL_LENGTH(''dbo.Item'', ''vatMua'') IS NULL
    ALTER TABLE dbo.Item ADD vatMua DECIMAL(5,2) NOT NULL CONSTRAINT DF_Item_vatMua DEFAULT (0);

IF COL_LENGTH(''dbo.Item'', ''canhBaoHSD'') IS NULL
    ALTER TABLE dbo.Item ADD canhBaoHSD INT NOT NULL CONSTRAINT DF_Item_canhBaoHSD DEFAULT (0);

IF COL_LENGTH(''dbo.Item'', ''laKhangSinh'') IS NULL
    ALTER TABLE dbo.Item ADD laKhangSinh BIT NOT NULL CONSTRAINT DF_Item_laKhangSinh DEFAULT (0);

IF COL_LENGTH(''dbo.Item'', ''laThuocTanDuoc'') IS NULL
    ALTER TABLE dbo.Item ADD laThuocTanDuoc BIT NOT NULL CONSTRAINT DF_Item_laThuocTanDuoc DEFAULT (0);

IF COL_LENGTH(''dbo.Item'', ''laThuocKeDon'') IS NULL
    ALTER TABLE dbo.Item ADD laThuocKeDon BIT NOT NULL CONSTRAINT DF_Item_laThuocKeDon DEFAULT (0);

IF COL_LENGTH(''dbo.Item'', ''laViThuocYHCT'') IS NULL
    ALTER TABLE dbo.Item ADD laViThuocYHCT BIT NOT NULL CONSTRAINT DF_Item_laViThuocYHCT DEFAULT (0);

IF COL_LENGTH(''dbo.Item'', ''laChePhamYHCT'') IS NULL
    ALTER TABLE dbo.Item ADD laChePhamYHCT BIT NOT NULL CONSTRAINT DF_Item_laChePhamYHCT DEFAULT (0);
';

    -- V62_create_payment_gateway_table.sql
    SET @step = N'V62_create_payment_gateway_table.sql';
    EXEC sys.sp_executesql N'
-- ============================================================================
-- V62: Bảng theo dõi giao dịch cổng thanh toán (VNPay-QR mô phỏng / thực tế)
-- An toàn chạy lại nhiều lần (idempotent).
-- ============================================================================

IF OBJECT_ID(''dbo.GiaoDichThanhToan'', ''U'') IS NULL
BEGIN
    CREATE TABLE dbo.GiaoDichThanhToan (
        id INT IDENTITY(1,1) PRIMARY KEY,
        maGiaoDich VARCHAR(64) NOT NULL UNIQUE,
        maHoaDon INT NOT NULL,
        soTien DECIMAL(18,2) NOT NULL,
        congThanhToan VARCHAR(32) NOT NULL DEFAULT ''VNPAY_MOCK'',
        noiDung NVARCHAR(300) NULL,
        trangThai VARCHAR(32) NOT NULL DEFAULT ''CHO_THANH_TOAN'',
        maThamChieuNgoai VARCHAR(64) NULL,
        chuKyHash VARCHAR(128) NOT NULL,
        hetHanLuc DATETIME2 NOT NULL,
        thanhToanLuc DATETIME2 NULL,
        createdAt DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE INDEX IX_GiaoDichThanhToan_MaHoaDon ON dbo.GiaoDichThanhToan(maHoaDon);
END;
';

    -- Ghi nhận các migration đã chạy
    SET @step = N'Ghi nhận các migration đã chạy';
    EXEC sys.sp_executesql N'
CREATE TABLE dbo.__schema_migrations (
    id INT IDENTITY(1,1) PRIMARY KEY,
    script_name NVARCHAR(255) NOT NULL UNIQUE,
    installed_on DATETIME2 NOT NULL DEFAULT GETDATE(),
    execution_time_ms BIGINT NOT NULL,
    success BIT NOT NULL DEFAULT 1
);
';

    -- V67__Nghi_Phep_Va_Chot_Ca_Thu_Ngan.sql
    SET @step = N'V67__Nghi_Phep_Va_Chot_Ca_Thu_Ngan.sql';
    EXEC sys.sp_executesql N'
-- Đơn nghỉ phép: có duyệt, dùng để khóa khung giờ đặt lịch và ghi chấm công.
IF OBJECT_ID(N''dbo.NghiPhep'', N''U'') IS NULL
CREATE TABLE dbo.NghiPhep (
    id INT IDENTITY(1,1) CONSTRAINT PK_NghiPhep PRIMARY KEY,
    maNhanVien INT NOT NULL,
    maCoSo INT NOT NULL,
    loaiNghiPhep VARCHAR(20) NOT NULL,
    tuNgay DATE NOT NULL,
    denNgay DATE NOT NULL,
    lyDo NVARCHAR(500) NOT NULL,
    trangThai VARCHAR(20) NOT NULL CONSTRAINT DF_NghiPhep_TrangThai DEFAULT ''CHO_DUYET'',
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
    CONSTRAINT CK_NghiPhep_Loai CHECK (loaiNghiPhep IN (''PHEP_NAM'', ''PHEP_BENH'', ''PHEP_RIENG'', ''KHONG_LUONG'')),
    CONSTRAINT CK_NghiPhep_TrangThai CHECK (trangThai IN (''CHO_DUYET'', ''DA_DUYET'', ''TU_CHOI'', ''HUY''))
);
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.NghiPhep'') AND name = N''IX_NghiPhep_NhanVien_Ngay'')
    CREATE NONCLUSTERED INDEX IX_NghiPhep_NhanVien_Ngay
    ON dbo.NghiPhep(maNhanVien, tuNgay, denNgay)
    INCLUDE(trangThai, maCoSo)
    WHERE isDeleted = 0;
';
    EXEC sys.sp_executesql N'
-- Biên bản chốt ca. Phiếu thu là chứng từ bất biến nên không bật cờ trên phiếu mà ghi liên kết riêng.
IF OBJECT_ID(N''dbo.ChotCaThuNgan'', N''U'') IS NULL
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
    CONSTRAINT CK_ChotCaThuNgan_LyDoLech CHECK (tienMatThucDem = tienMatThu - tienMatHoan OR LEN(LTRIM(RTRIM(ISNULL(ghiChu, N'''')))) > 0)
);
';
    EXEC sys.sp_executesql N'
-- Khóa chính theo phiếu bảo đảm mỗi phiếu chỉ thuộc một lần chốt, kể cả khi hai máy cùng bấm.
IF OBJECT_ID(N''dbo.ChotCaPhieuThu'', N''U'') IS NULL
CREATE TABLE dbo.ChotCaPhieuThu (
    maPhieuThu INT NOT NULL CONSTRAINT PK_ChotCaPhieuThu PRIMARY KEY,
    maChotCa INT NOT NULL,
    CONSTRAINT FK_ChotCaPhieuThu_PhieuThu FOREIGN KEY (maPhieuThu) REFERENCES dbo.PhieuThu(id),
    CONSTRAINT FK_ChotCaPhieuThu_ChotCa FOREIGN KEY (maChotCa) REFERENCES dbo.ChotCaThuNgan(id)
);
';
    EXEC sys.sp_executesql N'
IF OBJECT_ID(N''dbo.ChotCaPhieuHoan'', N''U'') IS NULL
CREATE TABLE dbo.ChotCaPhieuHoan (
    maPhieuHoan INT NOT NULL CONSTRAINT PK_ChotCaPhieuHoan PRIMARY KEY,
    maChotCa INT NOT NULL,
    CONSTRAINT FK_ChotCaPhieuHoan_PhieuHoan FOREIGN KEY (maPhieuHoan) REFERENCES dbo.PhieuHoanTra(id),
    CONSTRAINT FK_ChotCaPhieuHoan_ChotCa FOREIGN KEY (maChotCa) REFERENCES dbo.ChotCaThuNgan(id)
);
';
    EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N''dbo.ChotCaThuNgan'') AND name = N''IX_ChotCaThuNgan_CoSo_Ngay'')
    CREATE NONCLUSTERED INDEX IX_ChotCaThuNgan_CoSo_Ngay ON dbo.ChotCaThuNgan(maCoSo, ngayThu DESC, maNhanVien);
';
    EXEC sys.sp_executesql N'
CREATE OR ALTER TRIGGER dbo.TR_ChotCaThuNgan_AppendOnly
ON dbo.ChotCaThuNgan
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM deleted)
        THROW 51067, N''Biên bản chốt ca không được sửa hoặc xóa.'', 1;
END;
';

    INSERT INTO dbo.__schema_migrations (script_name, execution_time_ms, success)
    VALUES
        (N'V1__Initial_Clinic_Schema.sql', 0, 1),
        (N'V2__Seed_Initial_Data.sql', 0, 1),
        (N'V3__Repair_Demo_Account_Passwords.sql', 0, 1),
        (N'V4__Enforce_Active_Patient_CCCD_Uniqueness.sql', 0, 1),
        (N'V5__Seed_Session_Timeout_Parameters.sql', 0, 1),
        (N'V6__Enhance_Audit_Tables_Append_Only.sql', 0, 1),
        (N'V7__Harden_Permission_Matrix_Defaults.sql', 0, 1),
        (N'V8__Seed_Approved_Permission_Grants.sql', 0, 1),
        (N'V9__Enforce_Active_Patient_Facility_Uniqueness.sql', 0, 1),
        (N'V10__Add_TienSuBenh_Facility_Department_Scope.sql', 0, 1),
        (N'V11__Add_Account_Login_Throttle.sql', 0, 1),
        (N'V12__Add_Reception_Price_Snapshot.sql', 0, 1),
        (N'V13__Repair_Nonpositive_Reception_Ids.sql', 0, 1),
        (N'V14__Enforce_Visit_Billing_Ledger.sql', 0, 1),
        (N'V15__Add_Drug_Directory_Metadata.sql', 0, 1),
        (N'V16__Add_Drug_Full_Form.sql', 0, 1),
        (N'V17__Retail_Stock_Issue.sql', 0, 1),
        (N'V18__Seed_Drug_Classification_And_Catalog.sql', 0, 1),
        (N'V19__Supplier_Receipt_Payments.sql', 0, 1),
        (N'V20__Lab_Specimen_Workflow_And_Seed.sql', 0, 1),
        (N'V21__Lab_Results_Detail_Seed.sql', 0, 1),
        (N'V22__Add_ChiTietHoaDon_Payer_Split_And_PhieuHoanTra.sql', 0, 1),
        (N'V23__Service_Configuration.sql', 0, 1),
        (N'V24__Cabinet_Transfer_Lifecycle.sql', 0, 1),
        (N'V25__Cabinet_Par_Configuration.sql', 0, 1),
        (N'V26__Cabinet_Department_Scope.sql', 0, 1),
        (N'V27__Inventory_Operation_Payload_Fingerprint.sql', 0, 1),
        (N'V28__Service_Consumption_And_Demand_Model.sql', 0, 1),
        (N'V29__Service_Consumption_Permissions.sql', 0, 1),
        (N'V30__Add_Service_Hospital_And_Foreign_Prices.sql', 0, 1),
        (N'V31__Add_PhieuThu_Report_Metadata.sql', 0, 1),
        (N'V35__Add_Reception_Extra_Fields.sql', 0, 1),
        (N'V36__Add_Service_Display_Order_And_Doc_Signatures.sql', 0, 1),
        (N'V37__Grant_Admin_Full_Cross_Department_Access.sql', 0, 1),
        (N'V38__Track_Manual_Payroll_Amounts.sql', 0, 1),
        (N'V39__Grant_Scoped_Doctor_EMR_Print.sql', 0, 1),
        (N'V40__Track_Manual_Payroll_Deduction.sql', 0, 1),
        (N'V41__Create_Payroll_Policy_Config.sql', 0, 1),
        (N'V42__Add_Unit_Conversion_Columns.sql', 0, 1),
        (N'V43__Grant_Admin_Full_Operational_Permissions.sql', 0, 1),
        (N'V44__Extend_Employee_Profile_Fields.sql', 0, 1),
        (N'V45__Consolidate_Pharmacy_Warehouses.sql', 0, 1),
        (N'V46__Grant_Employee_Facilities_From_Departments.sql', 0, 1),
        (N'V47__Separate_Inpatient_Bed_Assignments.sql', 0, 1),
        (N'V48__Add_Department_Treatment_Intake.sql', 0, 1),
        (N'V49__Grant_Director_Departments_In_Assigned_Facilities.sql', 0, 1),
        (N'V50__Admin_All_Operational_Functions_And_Departments.sql', 0, 1),
        (N'V51__Retire_Unused_Auto_Logout_Parameter.sql', 0, 1),
        (N'V52__Chuan_Hoa_Ma_Phan_Quyen_Tieng_Viet.sql', 0, 1),
        (N'V53__Add_Purchase_Order_And_Stocktake.sql', 0, 1),
        (N'V54__Separate_Operational_Permissions.sql', 0, 1),
        (N'V55__Dong_Bo_Phan_Quyen_Theo_Ma_Tran.sql', 0, 1),
        (N'V56__Grant_Admin_HR_Profile_View.sql', 0, 1),
        (N'V57__Phan_Quyen_Lich_Hen_Va_Doc_Vien_Phi.sql', 0, 1),
        (N'V58__Dong_Bo_Ma_Tran_52_Dong.sql', 0, 1),
        (N'V59__Lich_Su_Quan_Ly_Phan_Quyen.sql', 0, 1),
        (N'V60__Open_All_Admin_Permissions.sql', 0, 1),
        (N'V61__Grant_Admin_Print_All_Modules.sql', 0, 1),
        (N'V62__Admin_Facility_Wide_Permissions.sql', 0, 1),
        (N'V63__Appointment_Queue_Priority_Indexes.sql', 0, 1),
        (N'V64__Paraclinical_Queue_Indexes.sql', 0, 1),
        (N'V65__Consolidate_Report_Catalog.sql', 0, 1),
        (N'V66__Patient_App_Query_Indexes.sql', 0, 1),
        (N'V67__Nghi_Phep_Va_Chot_Ca_Thu_Ngan.sql', 0, 1);

    SET @step = N'Kiểm tra cấu trúc đã tạo';
    IF (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped = 0 AND schema_id = SCHEMA_ID(N'dbo')) <> 83
        THROW 51004, N'Số bảng không khớp với lược đồ dự án.', 1;
    IF (SELECT COUNT(*) FROM sys.columns c JOIN sys.tables t ON t.object_id = c.object_id
        WHERE t.is_ms_shipped = 0 AND t.schema_id = SCHEMA_ID(N'dbo')) <> 1275
        THROW 51005, N'Số cột không khớp với lược đồ dự án.', 1;
    IF (SELECT COUNT(*) FROM sys.key_constraints WHERE type = N'PK' AND schema_id = SCHEMA_ID(N'dbo')) <> 83
        THROW 51006, N'Số khóa chính không khớp với lược đồ dự án.', 1;
    IF (SELECT COUNT(*) FROM sys.foreign_keys WHERE schema_id = SCHEMA_ID(N'dbo')) <> 158
        THROW 51007, N'Số khóa ngoại không khớp với lược đồ dự án.', 1;

    COMMIT TRANSACTION;
    SELECT DB_NAME() AS database_name, 83 AS table_count, 1275 AS column_count,
           83 AS primary_key_count, 158 AS foreign_key_count;
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0
        ROLLBACK TRANSACTION;
    PRINT CONCAT(N'Lỗi ở bước: ', @step);
    THROW;
END CATCH;
