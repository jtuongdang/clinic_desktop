-- V37: Bổ sung quyền còn thiếu và phạm vi khoa cho vai trò ADMIN.
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
GO

DECLARE @adminRoleId INT = (SELECT TOP 1 id FROM dbo.VaiTro WHERE tenVaiTro = 'ADMIN' AND isDeleted = 0);

IF @adminRoleId IS NOT NULL
BEGIN
    DECLARE @Grants TABLE (phanHe VARCHAR(50), hanhDong VARCHAR(50));
    INSERT INTO @Grants VALUES
        ('INVENTORY', 'XUAT_KHO'),
        ('INVENTORY', 'NHAN_KHO'),
        ('INVENTORY', 'XOA'),
        ('SYSTEM',    'AUDIT_READ'),
        ('SYSTEM',    'DUYET'),
        ('SYSTEM',    'XOA'),
        ('CLS',       'DUYET'),
        ('CLS',       'XOA'),
        ('BILLING',   'DUYET'),
        ('BILLING',   'XOA'),
        ('BILLING',   'IN'),
        ('BILLING',   'XUAT_FILE'),
        ('PRESCRIPTION', 'DUYET'),
        ('PRESCRIPTION', 'XOA'),
        ('PRESCRIPTION', 'XUAT_KHO'),
        ('APPOINTMENT',  'DUYET'),
        ('APPOINTMENT',  'XOA'),
        ('CATALOG',      'DUYET'),
        ('CATALOG',      'XOA'),
        ('PATIENT',      'XOA'),
        ('RECEPTION',    'DUYET'),
        ('RECEPTION',    'XOA'),
        ('REPORT',       'XEM'),
        ('REPORT',       'IN'),
        ('REPORT',       'XUAT_FILE');

    INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdAt, isDeleted)
    SELECT @adminRoleId, g.phanHe, g.hanhDong, 'KHOA_PHONG', 1, SYSDATETIME(), 0
    FROM @Grants g
    WHERE NOT EXISTS (
        SELECT 1 FROM dbo.MaTranPhanQuyen m
        WHERE m.maVaiTro = @adminRoleId AND m.phanHe = g.phanHe AND m.hanhDong = g.hanhDong AND m.isDeleted = 0
    );
END;
GO

-- Gán các tài khoản ADMIN vào đầy đủ tất cả khoa đang hoạt động để chuyển khoa hoặc thao tác liên khoa không bị chặn
INSERT INTO dbo.NhanVienKhoa (maNhanVien, maKhoa)
SELECT DISTINCT nv.id, k.id
FROM dbo.NhanVien nv
JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro AND vt.tenVaiTro = 'ADMIN' AND vt.isDeleted = 0
CROSS JOIN dbo.Khoa k
WHERE nv.isDeleted = 0 AND k.isDeleted = 0 AND k.hoatDong = 1
  AND NOT EXISTS (
      SELECT 1 FROM dbo.NhanVienKhoa nk WHERE nk.maNhanVien = nv.id AND nk.maKhoa = k.id
  );
GO
