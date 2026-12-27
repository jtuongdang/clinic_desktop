-- ============================================================================
-- V43: Cấp đầy đủ quyền nghiệp vụ (XEM/TAO/SUA/DUYET/IN/XUAT_FILE) cho vai trò ADMIN
-- để tài khoản quản trị có thể mở và thao tác xuyên suốt mọi phân hệ.
-- ============================================================================
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
GO

DECLARE @adminRoleId INT = (SELECT TOP 1 id FROM dbo.VaiTro WHERE tenVaiTro = 'ADMIN' AND isDeleted = 0);

IF @adminRoleId IS NOT NULL
BEGIN
    DECLARE @Grants TABLE (phanHe VARCHAR(50), hanhDong VARCHAR(50));
    INSERT INTO @Grants VALUES
        ('APPOINTMENT',  'XEM'),
        ('APPOINTMENT',  'TAO'),
        ('APPOINTMENT',  'SUA'),
        ('BILLING',      'XEM'),
        ('BILLING',      'TAO'),
        ('BILLING',      'SUA'),
        ('CLS',          'XEM'),
        ('CLS',          'TAO'),
        ('CLS',          'SUA'),
        ('EMR',          'XEM'),
        ('EMR',          'TAO'),
        ('EMR',          'SUA'),
        ('EMR',          'DUYET'),
        ('EMR',          'IN'),
        ('INVENTORY',    'TAO'),
        ('PATIENT',      'XEM'),
        ('PATIENT',      'TAO'),
        ('PATIENT',      'SUA'),
        ('PRESCRIPTION', 'XEM'),
        ('PRESCRIPTION', 'TAO'),
        ('PRESCRIPTION', 'SUA'),
        ('RECEPTION',    'XEM'),
        ('RECEPTION',    'TAO'),
        ('RECEPTION',    'SUA'),
        ('RECEPTION',    'IN'),
        ('RECEPTION',    'XUAT_FILE');

    INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdAt, isDeleted)
    SELECT @adminRoleId, g.phanHe, g.hanhDong, 'KHOA_PHONG', 1, SYSDATETIME(), 0
    FROM @Grants g
    WHERE NOT EXISTS (
        SELECT 1 FROM dbo.MaTranPhanQuyen m
        WHERE m.maVaiTro = @adminRoleId
          AND m.phanHe = g.phanHe
          AND m.hanhDong = g.hanhDong
          AND m.isDeleted = 0
    );
END;
GO
