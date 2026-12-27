-- ============================================================================
-- V62: Bảng theo dõi giao dịch cổng thanh toán (VNPay-QR mô phỏng / thực tế)
-- An toàn chạy lại nhiều lần (idempotent).
-- ============================================================================

IF OBJECT_ID('dbo.GiaoDichThanhToan', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.GiaoDichThanhToan (
        id INT IDENTITY(1,1) PRIMARY KEY,
        maGiaoDich VARCHAR(64) NOT NULL UNIQUE,
        maHoaDon INT NOT NULL,
        soTien DECIMAL(18,2) NOT NULL,
        congThanhToan VARCHAR(32) NOT NULL DEFAULT 'VNPAY_MOCK',
        noiDung NVARCHAR(300) NULL,
        trangThai VARCHAR(32) NOT NULL DEFAULT 'CHO_THANH_TOAN',
        maThamChieuNgoai VARCHAR(64) NULL,
        chuKyHash VARCHAR(128) NOT NULL,
        hetHanLuc DATETIME2 NOT NULL,
        thanhToanLuc DATETIME2 NULL,
        createdAt DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE INDEX IX_GiaoDichThanhToan_MaHoaDon ON dbo.GiaoDichThanhToan(maHoaDon);
END;
