-- ============================================================================
-- V42: Lưu đơn vị giao dịch và tỷ lệ quy đổi trên chi tiết nhập / xuất kho
-- Tồn kho (TonKho) và sổ kho (InventoryTransaction) tiếp tục hạch toán theo
-- đơn vị cơ bản (Item.donViCoBan) để bảo toàn báo cáo XNT và doanh thu.
-- ============================================================================

IF COL_LENGTH('dbo.ChiTietNhapKho', 'donViGiaoDich') IS NULL
    ALTER TABLE dbo.ChiTietNhapKho ADD donViGiaoDich NVARCHAR(50) NULL;

IF COL_LENGTH('dbo.ChiTietNhapKho', 'tyLeQuyDoi') IS NULL
    ALTER TABLE dbo.ChiTietNhapKho ADD tyLeQuyDoi DECIMAL(18,4) NOT NULL CONSTRAINT DF_ChiTietNhapKho_tyLeQuyDoi DEFAULT 1;

IF COL_LENGTH('dbo.ChiTietNhapKho', 'soLuongGiaoDich') IS NULL
    ALTER TABLE dbo.ChiTietNhapKho ADD soLuongGiaoDich DECIMAL(18,4) NULL;

IF COL_LENGTH('dbo.ChiTietNhapKho', 'donGiaGiaoDich') IS NULL
    ALTER TABLE dbo.ChiTietNhapKho ADD donGiaGiaoDich DECIMAL(18,2) NULL;

IF COL_LENGTH('dbo.ChiTietXuatKho', 'donViGiaoDich') IS NULL
    ALTER TABLE dbo.ChiTietXuatKho ADD donViGiaoDich NVARCHAR(50) NULL;

IF COL_LENGTH('dbo.ChiTietXuatKho', 'tyLeQuyDoi') IS NULL
    ALTER TABLE dbo.ChiTietXuatKho ADD tyLeQuyDoi DECIMAL(18,4) NOT NULL CONSTRAINT DF_ChiTietXuatKho_tyLeQuyDoi DEFAULT 1;

IF COL_LENGTH('dbo.ChiTietXuatKho', 'soLuongGiaoDich') IS NULL
    ALTER TABLE dbo.ChiTietXuatKho ADD soLuongGiaoDich DECIMAL(18,4) NULL;

IF COL_LENGTH('dbo.ChiTietXuatKho', 'donGiaGiaoDich') IS NULL
    ALTER TABLE dbo.ChiTietXuatKho ADD donGiaGiaoDich DECIMAL(18,2) NULL;
