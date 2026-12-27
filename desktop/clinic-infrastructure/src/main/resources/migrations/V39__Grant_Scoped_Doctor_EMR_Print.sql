-- Mở quyền in ngoại trú cho vai trò bác sĩ đã được xem bệnh án trong khoa.
-- Giữ nguyên quyền in đã cấu hình, kể cả bản ghi từ chối.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT r.id, 'EMR', 'IN', 'KHOA_PHONG', 1
FROM dbo.VaiTro r
JOIN dbo.MaTranPhanQuyen v
    ON v.maVaiTro = r.id AND v.phanHe = 'EMR' AND v.hanhDong = 'XEM'
    AND v.duocPhep = 1 AND v.phamViDuLieu = 'KHOA_PHONG' AND v.isDeleted = 0
WHERE r.tenVaiTro = 'DOCTOR' AND r.isDeleted = 0
    AND NOT EXISTS (
        SELECT 1 FROM dbo.MaTranPhanQuyen p
        WHERE p.maVaiTro = r.id AND p.phanHe = 'EMR' AND p.hanhDong = 'IN' AND p.isDeleted = 0
    );
