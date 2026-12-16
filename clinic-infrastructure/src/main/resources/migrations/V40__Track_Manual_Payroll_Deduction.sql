-- NULL trên dòng cũ giữ nguyên khấu trừ đã lưu; dòng mới mặc định tự tính từ ChamCong (26 ngày = 208 giờ/tháng).
IF COL_LENGTH('dbo.BangLuong', 'khauTruThuCong') IS NULL
    ALTER TABLE dbo.BangLuong ADD khauTruThuCong BIT NULL
        CONSTRAINT DF_BangLuong_KhauTruThuCong DEFAULT (0);
