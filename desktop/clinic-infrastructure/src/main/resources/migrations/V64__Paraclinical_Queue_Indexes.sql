-- Hỗ trợ lọc hàng đợi CLS và tra cứu chẩn đoán, bảo hiểm theo từng lượt.
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.ChiDinhDichVu') AND name=N'IX_ChiDinhDichVu_NgayChiDinh')
    CREATE NONCLUSTERED INDEX IX_ChiDinhDichVu_NgayChiDinh
    ON dbo.ChiDinhDichVu(thoiGianChiDinh,maLuotKham)
    INCLUDE(maDichVu,maPhongThucHien,trangThai)
    WHERE isDeleted=0;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.ChiDinhDichVu') AND name=N'IX_ChiDinhDichVu_NgayTraKetQua')
    CREATE NONCLUSTERED INDEX IX_ChiDinhDichVu_NgayTraKetQua
    ON dbo.ChiDinhDichVu(thoiGianTraKetQua,maLuotKham)
    INCLUDE(maDichVu,maPhongThucHien,trangThai)
    WHERE isDeleted=0 AND thoiGianTraKetQua IS NOT NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.ChanDoan') AND name=N'IX_ChanDoan_LuotKham_Chinh')
    CREATE NONCLUSTERED INDEX IX_ChanDoan_LuotKham_Chinh
    ON dbo.ChanDoan(maLuotKham,laChinh DESC,id DESC)
    INCLUDE(maICD,chanDoanText)
    WHERE isDeleted=0;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.BaoHiem') AND name=N'IX_BaoHiem_BenhNhan_Han')
    CREATE NONCLUSTERED INDEX IX_BaoHiem_BenhNhan_Han
    ON dbo.BaoHiem(maBenhNhan,ngayHetHan DESC,id DESC)
    INCLUDE(soBaoHiem,mucHuong)
    WHERE isDeleted=0;
GO
