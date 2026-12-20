-- Hỗ trợ đọc hàng chờ của một phòng/ngày và kiểm tra lượt đang khám.
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.LuotKham') AND name=N'IX_LuotKham_HangCho_PhongNgay')
    CREATE NONCLUSTERED INDEX IX_LuotKham_HangCho_PhongNgay
    ON dbo.LuotKham(maCoSo,maKhoa,maPhongKham,ngayKham,trangThai)
    INCLUDE(maBacSi,maLichHen,maBenhNhan,soThuTu,soThuTuDisplay,thoiGianTiepNhan,version)
    WHERE isDeleted=0;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.LuotKham') AND name=N'IX_LuotKham_DangKham_BacSi')
    CREATE NONCLUSTERED INDEX IX_LuotKham_DangKham_BacSi
    ON dbo.LuotKham(maBacSi,maPhongKham)
    WHERE isDeleted=0 AND trangThai='DANG_KHAM';
GO
