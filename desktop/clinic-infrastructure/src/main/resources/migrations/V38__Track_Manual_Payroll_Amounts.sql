-- NULL trên dòng cũ giữ nguyên giá trị đã lưu vì chưa có lịch sử nguồn của từng khoản.
-- Dòng mới mặc định lấy phụ cấp hồ sơ và thù lao từ lượt khám.
IF COL_LENGTH('dbo.BangLuong', 'phuCapThuCong') IS NULL
    ALTER TABLE dbo.BangLuong ADD phuCapThuCong BIT NULL
        CONSTRAINT DF_BangLuong_PhuCapThuCong DEFAULT (0);
IF COL_LENGTH('dbo.BangLuong', 'thuLaoKhamThuCong') IS NULL
    ALTER TABLE dbo.BangLuong ADD thuLaoKhamThuCong BIT NULL
        CONSTRAINT DF_BangLuong_ThuLaoKhamThuCong DEFAULT (0);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.KyLuong')
               AND name = N'IX_KyLuong_Active_Year_Month')
    CREATE INDEX IX_KyLuong_Active_Year_Month
        ON dbo.KyLuong (nam, thang) INCLUDE (daChot) WHERE isDeleted = 0;
