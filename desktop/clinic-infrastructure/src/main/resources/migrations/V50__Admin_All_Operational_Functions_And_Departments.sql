-- ADMIN remains the full operational testing role, independent of job title.
-- Only active facilities already assigned to the employee are included.
INSERT INTO dbo.NhanVienKhoa(maNhanVien,maKhoa,createdBy)
SELECT DISTINCT nv.id,k.id,nv.id
FROM dbo.NhanVien nv
JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id AND nvt.isDeleted=0
JOIN dbo.VaiTro vt ON vt.id=nvt.maVaiTro AND vt.tenVaiTro='ADMIN' AND vt.isDeleted=0
JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien=nv.id AND pq.isDeleted=0
JOIN dbo.CoSo cs ON cs.id=pq.maCoSo AND cs.isDeleted=0 AND cs.hoatDong=1
JOIN dbo.Khoa k ON k.maCoSo=cs.id AND k.isDeleted=0 AND k.hoatDong=1
WHERE nv.isDeleted=0 AND nv.hoatDong=1
  AND NOT EXISTS(SELECT 1 FROM dbo.NhanVienKhoa nk
                 WHERE nk.maNhanVien=nv.id AND nk.maKhoa=k.id AND nk.isDeleted=0);

-- Inherit every implemented operational grant, including future grants present at migration time.
INSERT INTO dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep)
SELECT a.id,g.phanHe,g.hanhDong,'KHOA_PHONG',1
FROM dbo.VaiTro a
CROSS JOIN (
    SELECT DISTINCT phanHe,hanhDong FROM dbo.MaTranPhanQuyen WHERE isDeleted=0 AND duocPhep=1
    UNION SELECT 'EMR','MO_KHOA_EMR'
) g
WHERE a.tenVaiTro='ADMIN' AND a.isDeleted=0
  AND NOT EXISTS(SELECT 1 FROM dbo.MaTranPhanQuyen m
                 WHERE m.maVaiTro=a.id AND m.phanHe=g.phanHe AND m.hanhDong=g.hanhDong AND m.isDeleted=0);

UPDATE m SET duocPhep=1,phamViDuLieu='KHOA_PHONG',updatedAt=SYSUTCDATETIME(),version=m.version+1
FROM dbo.MaTranPhanQuyen m
JOIN dbo.VaiTro a ON a.id=m.maVaiTro AND a.tenVaiTro='ADMIN' AND a.isDeleted=0
WHERE m.isDeleted=0 AND (m.duocPhep=0 OR m.phamViDuLieu<>'KHOA_PHONG');
