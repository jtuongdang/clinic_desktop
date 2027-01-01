-- Chỉ đọc. Đối chiếu với phiếu thu và chứng từ giảm giá trước khi sửa hóa đơn.
-- Trước đây khi điều chỉnh một dòng, hệ thống đã ghi tổng miễn giảm dòng
-- vào cả đầu hóa đơn nhưng vẫn lưu số phải thu bằng tổng tiền bệnh nhân từng dòng.
SELECT h.id, h.soHoaDon, h.ngayLap, h.soTienGiamGia, c.giamDong, h.soTienTamUng,
       h.soTienBenhNhanChiTra, h.daThanhToan
FROM dbo.HoaDon h
JOIN (
    SELECT maHoaDon, SUM(soTienMienGiam) AS giamDong, SUM(soTienBenhNhan) AS benhNhan
    FROM dbo.ChiTietHoaDon
    WHERE isDeleted = 0
    GROUP BY maHoaDon
) c ON c.maHoaDon = h.id
WHERE h.isDeleted = 0 AND h.trangThai <> 'DA_HUY'
  AND h.soTienGiamGia > 0 AND h.soTienGiamGia = c.giamDong
  AND h.soTienBenhNhanChiTra = c.benhNhan
ORDER BY h.ngayLap, h.id;
