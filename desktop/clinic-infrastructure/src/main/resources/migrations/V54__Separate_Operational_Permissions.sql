-- Giữ quyền đang có khi tách các thao tác khỏi quyền chung.
-- Không ghi đè quyền đã được cấu hình hoặc cấp quyền khi quyền gốc bị tắt.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, q.phanHe, q.hanhDong, 'KHOA_PHONG', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES
    ('ADMIN', 'VIEN_PHI', 'TAO', 'GHI_NHAN_THANH_TOAN'),
    ('CASHIER', 'VIEN_PHI', 'TAO', 'GHI_NHAN_THANH_TOAN'),
    ('ADMIN', 'VIEN_PHI', 'SUA', 'DAO_GIAO_DICH'),
    ('CASHIER', 'VIEN_PHI', 'SUA', 'DAO_GIAO_DICH'),
    ('ADMIN', 'VIEN_PHI', 'XEM', 'DOI_DOI_TUONG_CHI_TRA'),
    ('CASHIER', 'VIEN_PHI', 'XEM', 'DOI_DOI_TUONG_CHI_TRA'),
    ('DOCTOR', 'VIEN_PHI', 'XEM', 'DOI_DOI_TUONG_CHI_TRA'),
    ('RECEPTIONIST', 'VIEN_PHI', 'XEM', 'DOI_DOI_TUONG_CHI_TRA'),
    ('ADMIN', 'BENH_AN_DIEN_TU', 'DUYET', 'KHOA_BENH_AN'),
    ('DOCTOR', 'BENH_AN_DIEN_TU', 'DUYET', 'KHOA_BENH_AN'),
    ('ADMIN', 'BAO_CAO', 'XEM', 'XEM_BAO_CAO_DOANH_THU'),
    ('DIRECTOR', 'BAO_CAO', 'XEM', 'XEM_BAO_CAO_DOANH_THU'),
    ('ACCOUNTANT', 'BAO_CAO', 'XEM', 'XEM_BAO_CAO_DOANH_THU'),
    ('ADMIN', 'BAO_CAO', 'XEM', 'XEM_BAO_CAO_KHO'),
    ('DIRECTOR', 'BAO_CAO', 'XEM', 'XEM_BAO_CAO_KHO'),
    ('PHARMACIST', 'BAO_CAO', 'XEM', 'XEM_BAO_CAO_KHO'),
    ('ADMIN', 'BAO_CAO', 'XEM', 'XEM_BAO_CAO_LUOT_KHAM'),
    ('DIRECTOR', 'BAO_CAO', 'XEM', 'XEM_BAO_CAO_LUOT_KHAM'),
    ('DOCTOR', 'BAO_CAO', 'XEM', 'XEM_BAO_CAO_LUOT_KHAM')
) q(vaiTro, phanHe, hanhDongGoc, hanhDong)
WHERE v.tenVaiTro = q.vaiTro AND v.isDeleted = 0
  AND EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id AND m.phanHe = q.phanHe
        AND m.hanhDong = q.hanhDongGoc AND m.duocPhep = 1
        AND m.phamViDuLieu = 'KHOA_PHONG' AND m.isDeleted = 0
  )
  AND NOT EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id AND m.phanHe = q.phanHe
        AND m.hanhDong = q.hanhDong AND m.isDeleted = 0
  );
