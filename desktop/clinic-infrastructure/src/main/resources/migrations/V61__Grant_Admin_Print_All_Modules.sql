-- V61: Cấp quyền in cho ADMIN ở mọi phân hệ hỗ trợ hành động IN.
-- Giữ nguyên phạm vi của các quyền IN đã có; quyền mới giới hạn theo khoa/phòng.
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
GO

DECLARE @adminRoleId INT = (
    SELECT TOP 1 id
    FROM dbo.VaiTro
    WHERE tenVaiTro = 'ADMIN' AND isDeleted = 0
);

IF @adminRoleId IS NOT NULL
BEGIN
    DECLARE @printModules TABLE (phanHe VARCHAR(50) PRIMARY KEY);
    INSERT INTO @printModules (phanHe) VALUES
        ('TRANG_CHU'),
        ('DANH_MUC'),
        ('HE_THONG'),
        ('BENH_NHAN'),
        ('TIEP_DON'),
        ('LICH_HEN'),
        ('BENH_AN_DIEN_TU'),
        ('CAN_LAM_SANG'),
        ('DON_THUOC'),
        ('KHO'),
        ('VIEN_PHI'),
        ('NHAN_SU'),
        ('BAO_CAO'),
        ('TIEN_SU_BENH');

    UPDATE m
    SET duocPhep = 1,
        updatedAt = SYSUTCDATETIME(),
        version = version + 1
    FROM dbo.MaTranPhanQuyen m
    JOIN @printModules p ON p.phanHe = m.phanHe
    WHERE m.maVaiTro = @adminRoleId
      AND m.hanhDong = 'IN'
      AND m.isDeleted = 0
      AND m.duocPhep = 0;

    INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdBy)
    SELECT @adminRoleId, p.phanHe, 'IN', 'KHOA_PHONG', 1, actor.id
    FROM @printModules p
    OUTER APPLY (
        SELECT TOP 1 nv.id
        FROM dbo.NhanVien nv
        JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
        WHERE nvt.maVaiTro = @adminRoleId AND nv.hoatDong = 1 AND nv.isDeleted = 0
        ORDER BY nv.id
    ) actor
    WHERE NOT EXISTS (
        SELECT 1
        FROM dbo.MaTranPhanQuyen m
        WHERE m.maVaiTro = @adminRoleId
          AND m.phanHe = p.phanHe
          AND m.hanhDong = 'IN'
          AND m.isDeleted = 0
    );

    IF OBJECT_ID(N'dbo.LichSuQuanLyPhanQuyen', N'U') IS NOT NULL
    BEGIN
        DECLARE @adminActorId INT = (
            SELECT TOP 1 nv.id
            FROM dbo.NhanVien nv
            JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
            WHERE nvt.maVaiTro = @adminRoleId AND nv.hoatDong = 1 AND nv.isDeleted = 0
            ORDER BY nv.id
        );
        DECLARE @facilityId INT = COALESCE(
            (SELECT TOP 1 maCoSo FROM dbo.PhanQuyenCoSo
             WHERE maNhanVien = @adminActorId AND isDeleted = 0 ORDER BY maCoSo),
            1
        );

        INSERT dbo.LichSuQuanLyPhanQuyen (
            maCoSo, maNguoiThucHien, loai, maDoiTuong,
            lyDo, truocThayDoi, sauThayDoi
        )
        SELECT
            @facilityId,
            COALESCE(@adminActorId, 1),
            'ADMIN_PRINT_ALL',
            @adminRoleId,
            N'Migration V61: cấp quyền in ADMIN cho mọi phân hệ hỗ trợ IN.',
            N'Các quyền IN chưa được cấp hoặc đang bị từ chối.',
            N'Quyền IN được cấp; quyền mới dùng phạm vi KHOA_PHONG.';
    END;
END;
GO
