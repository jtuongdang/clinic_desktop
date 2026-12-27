-- Ensure each active employee can access the facility containing their assigned department.
INSERT INTO dbo.PhanQuyenCoSo (maNhanVien, maCoSo, createdAt)
SELECT DISTINCT nv.id, k.maCoSo, SYSUTCDATETIME()
FROM dbo.NhanVien nv
JOIN dbo.NhanVienKhoa nk ON nk.maNhanVien = nv.id AND nk.isDeleted = 0
JOIN dbo.Khoa k ON k.id = nk.maKhoa AND k.isDeleted = 0 AND k.hoatDong = 1
JOIN dbo.CoSo cs ON cs.id = k.maCoSo AND cs.isDeleted = 0 AND cs.hoatDong = 1
WHERE nv.isDeleted = 0 AND nv.hoatDong = 1
  AND NOT EXISTS (
      SELECT 1 FROM dbo.PhanQuyenCoSo pq
      WHERE pq.maNhanVien = nv.id AND pq.maCoSo = k.maCoSo AND pq.isDeleted = 0
  );
