-- Bổ sung quyền riêng cho các thao tác trước đây dùng vai trò cố định.
-- Giữ nguyên mọi dòng quyền đã được cấu hình, kể cả quyền bị từ chối.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, q.phanHe, q.hanhDong, 'KHOA_PHONG', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES
    ('ADMIN', 'TIEP_DON', 'TIEP_DON_TOAN_CO_SO'),
    ('RECEPTIONIST', 'TIEP_DON', 'TIEP_DON_TOAN_CO_SO'),
    ('ADMIN', 'BAO_CAO', 'XEM_BAO_CAO_TOAN_CO_SO'),
    ('ADMIN', 'BENH_AN_DIEN_TU', 'THAO_TAC_LUOT_TOAN_KHOA'),
    ('ADMIN', 'BENH_AN_DIEN_TU', 'THAO_TAC_TOAN_CO_SO'),
    ('RECEPTIONIST', 'BENH_AN_DIEN_TU', 'THAO_TAC_TOAN_CO_SO'),
    ('ADMIN', 'BENH_AN_DIEN_TU', 'XEM_LUOT_TOAN_KHOA'),
    ('ADMIN', 'NHAN_SU', 'XEM_LUONG'),
    ('ADMIN', 'NHAN_SU', 'QUAN_LY_LUONG'),
    ('ADMIN', 'NHAN_SU', 'CAU_HINH_LUONG'),
    ('ADMIN', 'KHO', 'XEM_TAT_CA_KHOA'),
    ('ADMIN', 'KHO', 'QUAN_LY_TU_TRUC'),
    ('ADMIN', 'HE_THONG', 'XEM'),
    ('ADMIN', 'HE_THONG', 'TAO'),
    ('ADMIN', 'HE_THONG', 'SUA'),
    ('ADMIN', 'HE_THONG', 'QUAN_LY_PHAN_QUYEN'),
    ('ADMIN', 'KIEM_TOAN', 'DOC_NHAT_KY_KIEM_TOAN'),
    ('AUDITOR', 'KIEM_TOAN', 'DOC_NHAT_KY_KIEM_TOAN')
) q(vaiTro, phanHe, hanhDong)
WHERE v.tenVaiTro=q.vaiTro AND v.isDeleted=0
  AND NOT EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro=v.id AND m.phanHe=q.phanHe AND m.hanhDong=q.hanhDong AND m.isDeleted=0);

INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT m.maVaiTro, m.phanHe, q.hanhDong, 'KHOA_PHONG', 1
FROM dbo.MaTranPhanQuyen m
JOIN (VALUES
    ('BENH_AN_DIEN_TU', 'DUYET', 'MO_KHOA_BENH_AN'),
    ('BENH_AN_DIEN_TU', 'XEM', 'IN'),
    ('BAO_CAO', 'XEM', 'IN')
) q(phanHe, hanhDongGoc, hanhDong)
  ON m.phanHe=q.phanHe AND m.hanhDong=q.hanhDongGoc
WHERE m.isDeleted=0 AND m.duocPhep=1 AND m.phamViDuLieu='KHOA_PHONG'
  AND NOT EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen x
      WHERE x.maVaiTro=m.maVaiTro AND x.phanHe=m.phanHe AND x.hanhDong=q.hanhDong AND x.isDeleted=0);

INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, 'KHO', q.hanhDong, 'KHOA_PHONG', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES ('GHI_NHAN_THANH_TOAN'), ('DAO_GIAO_DICH')) q(hanhDong)
WHERE v.tenVaiTro IN ('ADMIN','PHARMACIST','WAREHOUSE_MANAGER') AND v.isDeleted=0
  AND EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen m WHERE m.maVaiTro=v.id AND m.phanHe='KHO'
      AND m.hanhDong IN ('TAO','SUA') AND m.duocPhep=1 AND m.isDeleted=0 AND m.phamViDuLieu='KHOA_PHONG')
  AND NOT EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen x
      WHERE x.maVaiTro=v.id AND x.phanHe='KHO' AND x.hanhDong=q.hanhDong AND x.isDeleted=0);

-- Báo cáo kho và báo cáo doanh thu cũ tổng hợp theo cơ sở.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT m.maVaiTro, q.phanHe, q.hanhDong, 'KHOA_PHONG', 1
FROM dbo.MaTranPhanQuyen m
JOIN dbo.VaiTro v ON v.id=m.maVaiTro AND v.isDeleted=0
JOIN (VALUES
    ('KHO', 'XEM', 'XEM_BAO_CAO_KHO', 'PHARMACIST'),
    ('KHO', 'XEM', 'XEM_BAO_CAO_KHO', 'ADMIN'),
    ('BAO_CAO', 'XEM_BAO_CAO_DOANH_THU', 'XEM_BAO_CAO_TOAN_CO_SO', 'ADMIN'),
    ('BAO_CAO', 'XEM_BAO_CAO_DOANH_THU', 'XEM_BAO_CAO_TOAN_CO_SO', 'DIRECTOR'),
    ('BAO_CAO', 'XEM_BAO_CAO_DOANH_THU', 'XEM_BAO_CAO_TOAN_CO_SO', 'ACCOUNTANT')
) q(phanHe, hanhDongGoc, hanhDong, vaiTro)
 ON q.phanHe=m.phanHe AND q.hanhDongGoc=m.hanhDong AND q.vaiTro=v.tenVaiTro
WHERE m.isDeleted=0 AND m.duocPhep=1 AND m.phamViDuLieu='KHOA_PHONG'
 AND NOT EXISTS (SELECT 1 FROM dbo.MaTranPhanQuyen x WHERE x.maVaiTro=m.maVaiTro
     AND x.phanHe=q.phanHe AND x.hanhDong=q.hanhDong AND x.isDeleted=0);
