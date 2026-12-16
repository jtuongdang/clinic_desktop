-- Run on a freshly seeded UAT fixture before changing scenarios in Swing.
SET NOCOUNT ON;

IF LEFT(DB_NAME(), 16) <> N'clinic_test_uat_'
    THROW 51060, N'Chỉ kiểm tra trên database UAT riêng.', 1;

SELECT b.id AS patientId, b.maBenhNhanFormat AS code, l.id AS visitId, l.ngayKham, l.trangThai
INTO #Visits
FROM dbo.BenhNhan b LEFT JOIN dbo.LuotKham l ON l.maBenhNhan = b.id AND l.isDeleted = 0
WHERE b.maBenhNhanFormat LIKE 'UAT26-2026____-[A-F]' AND b.isDeleted = 0;

IF (SELECT COUNT(*) FROM #Visits) <> 362 OR (SELECT COUNT(visitId) FROM #Visits) <> 361
   OR (SELECT COUNT(DISTINCT ngayKham) FROM #Visits) <> 90
   OR (SELECT MIN(ngayKham) FROM #Visits) <> '20260901'
   OR (SELECT MAX(ngayKham) FROM #Visits) <> '20261129'
    THROW 51061, N'Sai số lượng hồ sơ/lượt khám hoặc khoảng ngày UAT.', 1;

IF EXISTS (
    SELECT 1 FROM #Visits v
    WHERE NOT EXISTS (SELECT 1 FROM dbo.BenhNhanCoSo p WHERE p.maBenhNhan = v.patientId AND p.isDeleted = 0)
       OR (RIGHT(v.code, 1) IN ('A', 'B', 'C', 'D', 'E') AND ISNULL(v.trangThai, '') <>
           CASE RIGHT(v.code, 1)
               WHEN 'A' THEN 'HOAN_THANH' WHEN 'B' THEN 'CHO_CLS' WHEN 'C' THEN 'DA_KHAM'
               WHEN 'D' THEN 'DA_HUY' WHEN 'E' THEN 'CHO_KHAM'
           END)
       OR (RIGHT(v.code, 1) = 'F' AND v.visitId IS NOT NULL)
)
    THROW 51062, N'Sai trạng thái lượt khám hoặc phạm vi hồ sơ UAT.', 1;

IF (SELECT COUNT(*) FROM #Visits v JOIN dbo.LuotKham l ON l.id = v.visitId
    JOIN dbo.LichHen h ON h.id = l.maLichHen AND h.maBenhNhan = v.patientId AND h.trangThai = 'HOAN_THANH'
    WHERE RIGHT(v.code, 1) = 'A') <> 90
   OR (SELECT COUNT(*) FROM #Visits v JOIN dbo.ChiDinhDichVu cd ON cd.maLuotKham = v.visitId
       WHERE (RIGHT(v.code, 1) = 'A' AND cd.trangThai = 'DA_DUYET_KET_QUA' AND EXISTS
              (SELECT 1 FROM dbo.ChiTietKetQuaXetNghiem kq WHERE kq.maChiDinhDichVu = cd.id AND kq.isDeleted = 0))
          OR (RIGHT(v.code, 1) = 'B' AND cd.trangThai = 'CHO_THUC_HIEN')) <> 180
   OR (SELECT COUNT(*) FROM #Visits v JOIN dbo.DonThuoc d ON d.maLuotKham = v.visitId
       JOIN dbo.ChiTietDonThuoc ct ON ct.maDonThuoc = d.id
       WHERE RIGHT(v.code, 1) = 'C' AND d.trangThai = 'DA_DUYET' AND ct.soLuongDaXuat = 0
         AND EXISTS (SELECT 1 FROM dbo.TonKho t WHERE t.maKho = d.maKhoXuat AND t.maItem = ct.maItem
                      AND t.soLuongTon >= ct.soLuongKe AND t.hanSuDung >= '20261129' AND t.isDeleted = 0)) <> 90
    THROW 51063, N'Thiếu lịch hẹn, xét nghiệm, đơn chờ cấp hoặc tồn kho UAT.', 1;

IF EXISTS (
    SELECT 1 FROM #Visits v LEFT JOIN dbo.HoaDon h ON h.maLuotKham = v.visitId AND h.isDeleted = 0
    OUTER APPLY (
        SELECT SUM(c.soLuong * c.donGia) AS total, SUM(c.soTienBenhNhan) AS patientTotal
        FROM dbo.ChiTietHoaDon c WHERE c.maHoaDon = h.id AND c.isDeleted = 0
    ) lines
    OUTER APPLY (
        SELECT SUM(p.soTien) AS paid FROM dbo.PhieuThu p WHERE p.maHoaDon = h.id AND p.isDeleted = 0
    ) receipts
    WHERE RIGHT(v.code, 1) IN ('A', 'B', 'C') AND
        (h.id IS NULL OR h.tongTien <> ISNULL(lines.total, -1)
         OR h.soTienBenhNhanChiTra <> ISNULL(lines.patientTotal, -1)
         OR h.daThanhToan <> ISNULL(receipts.paid, -1)
         OR (RIGHT(v.code, 1) = 'B' AND NOT EXISTS (
             SELECT 1 FROM dbo.CongNoBenhNhan cn WHERE cn.maHoaDon = h.id AND cn.isDeleted = 0
             AND cn.soTienNo - cn.soTienDaTra = h.soTienBenhNhanChiTra - h.daThanhToan))
         OR (RIGHT(v.code, 1) = 'C' AND NOT EXISTS (
             SELECT 1 FROM dbo.ChiTietHoaDon c JOIN dbo.DonThuoc d ON d.id = c.maDoiTuong
             WHERE c.maHoaDon = h.id AND c.loaiDoiTuong = 'DON_THUOC' AND d.maLuotKham = v.visitId)))
)
    THROW 51064, N'Hóa đơn, dòng phí, phiếu thu hoặc công nợ UAT không khớp.', 1;

IF (SELECT COUNT(*) FROM dbo.LichLamViec l JOIN dbo.NhanVien e ON e.id = l.maNhanVien
    JOIN dbo.ChamCong cc ON cc.maLichLamViec = l.id AND cc.isDeleted = 0
    WHERE e.maNhanVien = 'UAT26-DOC' AND l.ngayLamViec BETWEEN '20260901' AND '20261129'
      AND l.isDeleted = 0) <> 90
    THROW 51065, N'Thiếu lịch làm việc hoặc dữ liệu chấm công UAT.', 1;

IF (SELECT COUNT(*) FROM dbo.KyLuong k JOIN dbo.BangLuong b ON b.maKyLuong = k.id
    JOIN dbo.NhanVien e ON e.id = b.maNhanVien AND e.maNhanVien = 'UAT26-DOC'
    WHERE k.nam = 2026 AND k.thang IN (9, 10, 11) AND k.isDeleted = 0 AND b.isDeleted = 0
      AND k.daChot = CASE WHEN k.thang < 11 THEN 1 ELSE 0 END) <> 3
    THROW 51066, N'Thiếu dữ liệu kỳ lương UAT.', 1;

SELECT CONVERT(char(7), v.ngayKham, 126) AS month, COUNT(*) AS visits,
       SUM(CASE WHEN h.id IS NOT NULL THEN 1 ELSE 0 END) AS invoices,
       SUM(ISNULL(h.tongTien, 0)) AS billed, SUM(ISNULL(h.daThanhToan, 0)) AS collected
FROM #Visits v LEFT JOIN dbo.HoaDon h ON h.maLuotKham = v.visitId AND h.isDeleted = 0
WHERE v.visitId IS NOT NULL
GROUP BY CONVERT(char(7), v.ngayKham, 126)
ORDER BY month;

SELECT code, visitId, trangThai FROM #Visits WHERE code LIKE 'UAT26-20261129-%' ORDER BY code;
