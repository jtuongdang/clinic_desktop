-- ============================================================================
-- V44: Bổ sung thông tin pháp lý, chuyên môn y tế, hợp đồng lao động và
-- tài khoản thanh toán lương cho hồ sơ nhân viên (dbo.NhanVien).
-- ============================================================================

IF COL_LENGTH('dbo.NhanVien', 'soCccd') IS NULL
    ALTER TABLE dbo.NhanVien ADD soCccd NVARCHAR(20) NULL;

IF COL_LENGTH('dbo.NhanVien', 'ngayCapCccd') IS NULL
    ALTER TABLE dbo.NhanVien ADD ngayCapCccd DATE NULL;

IF COL_LENGTH('dbo.NhanVien', 'noiCapCccd') IS NULL
    ALTER TABLE dbo.NhanVien ADD noiCapCccd NVARCHAR(150) NULL;

IF COL_LENGTH('dbo.NhanVien', 'lienHeKhanCap') IS NULL
    ALTER TABLE dbo.NhanVien ADD lienHeKhanCap NVARCHAR(200) NULL;

IF COL_LENGTH('dbo.NhanVien', 'trinhDoChuyenMon') IS NULL
    ALTER TABLE dbo.NhanVien ADD trinhDoChuyenMon NVARCHAR(100) NULL;

IF COL_LENGTH('dbo.NhanVien', 'chuyenKhoa') IS NULL
    ALTER TABLE dbo.NhanVien ADD chuyenKhoa NVARCHAR(100) NULL;

IF COL_LENGTH('dbo.NhanVien', 'ngayCapCchn') IS NULL
    ALTER TABLE dbo.NhanVien ADD ngayCapCchn DATE NULL;

IF COL_LENGTH('dbo.NhanVien', 'ngayHetHanCchn') IS NULL
    ALTER TABLE dbo.NhanVien ADD ngayHetHanCchn DATE NULL;

IF COL_LENGTH('dbo.NhanVien', 'loaiHopDong') IS NULL
    ALTER TABLE dbo.NhanVien ADD loaiHopDong NVARCHAR(50) NULL;

IF COL_LENGTH('dbo.NhanVien', 'ngayHetHanHopDong') IS NULL
    ALTER TABLE dbo.NhanVien ADD ngayHetHanHopDong DATE NULL;

IF COL_LENGTH('dbo.NhanVien', 'soTaiKhoanNganHang') IS NULL
    ALTER TABLE dbo.NhanVien ADD soTaiKhoanNganHang NVARCHAR(50) NULL;

IF COL_LENGTH('dbo.NhanVien', 'tenNganHang') IS NULL
    ALTER TABLE dbo.NhanVien ADD tenNganHang NVARCHAR(100) NULL;

IF COL_LENGTH('dbo.NhanVien', 'maSoThueCaNhan') IS NULL
    ALTER TABLE dbo.NhanVien ADD maSoThueCaNhan NVARCHAR(30) NULL;

IF COL_LENGTH('dbo.NhanVien', 'soSoBhxh') IS NULL
    ALTER TABLE dbo.NhanVien ADD soSoBhxh NVARCHAR(30) NULL;
