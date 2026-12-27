-- Director access follows the approved position and facility assignment.
-- Department heads keep their existing assignments. No patient/password data is changed.
INSERT INTO dbo.NhanVienKhoa(maNhanVien,maKhoa,createdBy)
SELECT DISTINCT nv.id,k.id,nv.id
FROM dbo.NhanVien nv
JOIN dbo.ChucVu cv ON cv.id=nv.maChucVu AND cv.isDeleted=0
JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id AND nvt.isDeleted=0
JOIN dbo.VaiTro vt ON vt.id=nvt.maVaiTro AND vt.tenVaiTro='ADMIN' AND vt.isDeleted=0
JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien=nv.id AND pq.isDeleted=0
JOIN dbo.CoSo cs ON cs.id=pq.maCoSo AND cs.isDeleted=0 AND cs.hoatDong=1
JOIN dbo.Khoa k ON k.maCoSo=cs.id AND k.isDeleted=0 AND k.hoatDong=1
WHERE nv.isDeleted=0 AND nv.hoatDong=1 AND cv.tenChucVu=N'Giám đốc chuyên môn'
  AND NOT EXISTS(SELECT 1 FROM dbo.NhanVienKhoa nk
                 WHERE nk.maNhanVien=nv.id AND nk.maKhoa=k.id AND nk.isDeleted=0);
