-- Chạy thủ công trên cơ sở dữ liệu UAT để tạo tồn kho mẫu cho tủ trực.
-- Đảm bảo Tủ Trực Cận Lâm Sàng & CĐHA (id=1010) và các tủ trực khoa có đủ tồn kho vật tư tiêu hao hạn dài
DECLARE @CabinetItems TABLE (maKho INT, maItemCode VARCHAR(30), soLo VARCHAR(30), soLuong DECIMAL(18,4));
INSERT INTO @CabinetItems VALUES
    (1010, 'VT010', 'LO-CLS-VT010', 300),
    (1010, 'VT001', 'LO-CLS-VT001', 300),
    (1010, 'VT008', 'LO-CLS-VT008', 300),
    (1010, 'VT006', 'LO-CLS-VT006', 300),
    (1008, 'VT008', 'LO-KB-VT008',  200),
    (1009, 'VT008', 'LO-PS-VT008',  200),
    (1009, 'VT006', 'LO-PS-VT006',  200),
    (3,    'VT008', 'LO-NHI-VT008', 200),
    (3,    'VT009', 'LO-NHI-VT009', 200);

INSERT INTO dbo.TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan, createdAt, isDeleted)
SELECT ci.maKho, i.id, ci.soLo, '2029-12-31', ci.soLuong, ISNULL(i.giaNhapMacDinh, 1000), ISNULL(i.giaBanMacDinh, 1500), SYSDATETIME(), 0
FROM @CabinetItems ci
JOIN dbo.Kho k ON k.id = ci.maKho AND k.isDeleted = 0
JOIN dbo.Item i ON i.maItem = ci.maItemCode AND i.isDeleted = 0
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.TonKho t
    WHERE t.maKho = ci.maKho AND t.maItem = i.id AND t.isDeleted = 0
      AND (t.soLo = ci.soLo OR (t.soLuongTon >= 50 AND t.hanSuDung >= '2027-01-01'))
);
GO
