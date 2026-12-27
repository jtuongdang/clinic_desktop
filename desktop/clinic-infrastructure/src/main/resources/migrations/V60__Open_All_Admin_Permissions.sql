-- V60: Cấp toàn bộ quyền đang hoạt động cho vai trò ADMIN.
-- Không thay đổi phanHe, hanhDong hoặc phamViDuLieu; chỉ bỏ chặn duocPhep.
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
    UPDATE dbo.MaTranPhanQuyen
    SET duocPhep = 1,
        updatedAt = SYSUTCDATETIME(),
        version = version + 1
    WHERE maVaiTro = @adminRoleId
      AND isDeleted = 0
      AND duocPhep = 0;

    IF OBJECT_ID(N'dbo.ChoChotPhanQuyen', N'U') IS NULL
    BEGIN
        THROW 51000, 'Ma trận quyền chưa được khởi tạo. Hãy chạy migration V59 trước V60.', 1;
    END;

    DECLARE @adminActorId INT = (
        SELECT TOP 1 nv.id
        FROM dbo.NhanVien nv
        JOIN dbo.NhanVienVaiTro nvt
          ON nvt.maNhanVien = nv.id
         AND nvt.isDeleted = 0
        WHERE nvt.maVaiTro = @adminRoleId
          AND nv.hoatDong = 1
          AND nv.isDeleted = 0
        ORDER BY nv.id
    );

    UPDATE dbo.ChoChotPhanQuyen
    SET daChot = 1,
        maNguoiChot = COALESCE(@adminActorId, maNguoiChot),
        thoiGianChot = SYSUTCDATETIME()
    WHERE maVaiTro = @adminRoleId
      AND daChot = 0;

    IF OBJECT_ID(N'dbo.LichSuQuanLyPhanQuyen', N'U') IS NOT NULL
    BEGIN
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
            'ADMIN_FULL_ACCESS',
            @adminRoleId,
            N'Migration V60: mở toàn bộ quyền đang hoạt động cho vai trò ADMIN.',
            N'{"duocPhep":false}',
            N'{"duocPhep":true}';
    END;
END;
GO
