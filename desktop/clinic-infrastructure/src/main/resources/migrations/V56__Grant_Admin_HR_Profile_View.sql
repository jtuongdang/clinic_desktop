-- ADMIN cần quyền xem hồ sơ nhân sự để mở chế độ quản lý thay vì chế độ cá nhân.
-- Chỉ thêm quyền khi vai trò chưa có quyết định hiện hành, giữ nguyên mọi từ chối rõ ràng.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, 'NHAN_SU', 'XEM', 'KHOA_PHONG', 1
FROM dbo.VaiTro v
WHERE v.tenVaiTro = 'ADMIN'
  AND v.isDeleted = 0
  AND NOT EXISTS (
      SELECT 1
      FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id
        AND m.phanHe = 'NHAN_SU'
        AND m.hanhDong = 'XEM'
        AND m.isDeleted = 0
  );
