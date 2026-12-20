-- ADMIN receives every active permission action represented in the role matrix,
-- while application authorization expands those grants to the current facility.
-- Session, employee assignment, target facility, and business rules stay enforced.
SET NOCOUNT ON;

DECLARE @adminRole TABLE (id INT PRIMARY KEY);
INSERT INTO @adminRole (id)
SELECT id FROM dbo.VaiTro WHERE tenVaiTro = 'ADMIN' AND isDeleted = 0;

IF EXISTS (SELECT 1 FROM @adminRole)
BEGIN
    DECLARE @modules TABLE (ma VARCHAR(50) PRIMARY KEY);
    INSERT INTO @modules (ma) VALUES
        ('TRANG_CHU'), ('DANH_MUC'), ('HE_THONG'), ('BENH_NHAN'), ('TIEP_DON'),
        ('LICH_HEN'), ('BENH_AN_DIEN_TU'), ('CAN_LAM_SANG'), ('DON_THUOC'), ('KHO'),
        ('VIEN_PHI'), ('NHAN_SU'), ('BAO_CAO'), ('TIEN_SU_BENH'), ('KIEM_TOAN');

    DECLARE @actions TABLE (ma VARCHAR(50) PRIMARY KEY);
    INSERT INTO @actions (ma) VALUES
        ('XEM'), ('TAO'), ('SUA'), ('XOA'), ('DUYET'), ('IN'), ('XUAT_TEP'),
        ('MO_KHOA_BENH_AN'), ('DOC_NHAT_KY_KIEM_TOAN'), ('XUAT_KHO'), ('NHAN_KHO'),
        ('DAO_GIAO_DICH'), ('GHI_NHAN_TIEU_HAO'), ('XEM_BAO_CAO_DOANH_THU'),
        ('XEM_BAO_CAO_KHO'), ('XEM_BAO_CAO_LUOT_KHAM'), ('KHOA_BENH_AN'),
        ('GHI_NHAN_THANH_TOAN'), ('DOI_DOI_TUONG_CHI_TRA'), ('QUAN_LY_PHAN_QUYEN'),
        ('XEM_TAT_CA_KHOA'), ('QUAN_LY_TU_TRUC'), ('XEM_LUONG'), ('QUAN_LY_LUONG'),
        ('CAU_HINH_LUONG'), ('XEM_LUOT_TOAN_KHOA'), ('THAO_TAC_TOAN_CO_SO'),
        ('THAO_TAC_LUOT_TOAN_KHOA'), ('XEM_BAO_CAO_TOAN_CO_SO'), ('TIEP_DON_TOAN_CO_SO'),
        ('XAC_NHAN'), ('HUY'), ('GHI_NHAN_DEN_KHAM'), ('XEM_HANG_DOI'), ('XEM_HOA_DON'),
        ('XEM_CONG_NO'), ('IN_BIEN_NHAN'), ('XEM_DU_LIEU_CA_NHAN'), ('QUAN_LY_LICH_TRUC'),
        ('QUAN_LY_CHAM_CONG'), ('CHOT_KY_LUONG'), ('HOAN_TIEN'), ('HOAN_TAT_KHAM'),
        ('KY'), ('KY_DON'), ('HUY_CHI_DINH'), ('TIEP_NHAN'), ('LAY_MAU'),
        ('NHAP_KET_QUA'), ('DUYET_KET_QUA'), ('CAP_PHAT'), ('XEM_HANH_CHINH'),
        ('HUY_LUOT'), ('TAO_PHIEU_KHO'), ('LAP_KIEM_KE'), ('YEU_CAU_NHAP_BU'),
        ('DUYET_KIEM_KE'), ('DIEU_CHINH_TON');

    ;WITH NormalizedGrants AS (
        SELECT DISTINCT
            CASE UPPER(LTRIM(RTRIM(m.phanHe)))
                WHEN 'HOME' THEN 'TRANG_CHU'
                WHEN 'CATALOG' THEN 'DANH_MUC'
                WHEN 'SYSTEM' THEN 'HE_THONG'
                WHEN 'PATIENT' THEN 'BENH_NHAN'
                WHEN 'RECEPTION' THEN 'TIEP_DON'
                WHEN 'APPOINTMENT' THEN 'LICH_HEN'
                WHEN 'EMR' THEN 'BENH_AN_DIEN_TU'
                WHEN 'KHAM_BENH' THEN 'BENH_AN_DIEN_TU'
                WHEN 'EXAMINATION' THEN 'BENH_AN_DIEN_TU'
                WHEN 'CLS' THEN 'CAN_LAM_SANG'
                WHEN 'XET_NGHIEM' THEN 'CAN_LAM_SANG'
                WHEN 'CDHA' THEN 'CAN_LAM_SANG'
                WHEN 'PARACLINICAL' THEN 'CAN_LAM_SANG'
                WHEN 'PRESCRIPTION' THEN 'DON_THUOC'
                WHEN 'INVENTORY' THEN 'KHO'
                WHEN 'NHA_THUOC' THEN 'KHO'
                WHEN 'PHARMACY' THEN 'KHO'
                WHEN 'BILLING' THEN 'VIEN_PHI'
                WHEN 'THU_NGAN' THEN 'VIEN_PHI'
                WHEN 'REPORT' THEN 'BAO_CAO'
                WHEN 'AUDIT' THEN 'KIEM_TOAN'
                ELSE UPPER(LTRIM(RTRIM(m.phanHe)))
            END AS phanHe,
            CASE UPPER(LTRIM(RTRIM(m.hanhDong)))
                WHEN 'THEM' THEN 'TAO'
                WHEN 'IN_XUAT' THEN 'IN'
                WHEN 'XUAT_FILE' THEN 'XUAT_TEP'
                WHEN 'MO_KHOA_EMR' THEN 'MO_KHOA_BENH_AN'
                WHEN 'AUDIT_READ' THEN 'DOC_NHAT_KY_KIEM_TOAN'
                ELSE UPPER(LTRIM(RTRIM(m.hanhDong)))
            END AS hanhDong
        FROM dbo.MaTranPhanQuyen m
        WHERE m.isDeleted = 0
    )
    INSERT INTO dbo.MaTranPhanQuyen
        (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdBy)
    SELECT adminRole.id, grants.phanHe, grants.hanhDong, 'KHOA_PHONG', 1, actor.id
    FROM @adminRole adminRole
    CROSS JOIN NormalizedGrants grants
    JOIN @modules modules ON modules.ma = grants.phanHe
    JOIN @actions actions ON actions.ma = grants.hanhDong
    OUTER APPLY (
        SELECT TOP 1 nv.id
        FROM dbo.NhanVien nv
        JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
        WHERE nvt.maVaiTro = adminRole.id AND nv.hoatDong = 1 AND nv.isDeleted = 0
        ORDER BY nv.id
    ) actor
    WHERE NOT EXISTS (
        SELECT 1 FROM dbo.MaTranPhanQuyen existing
        WHERE existing.maVaiTro = adminRole.id
          AND existing.phanHe = grants.phanHe
          AND existing.hanhDong = grants.hanhDong
          AND existing.isDeleted = 0
    );

    UPDATE m
    SET duocPhep = 1,
        updatedAt = SYSUTCDATETIME(),
        version = version + 1
    FROM dbo.MaTranPhanQuyen m
    JOIN @adminRole adminRole ON adminRole.id = m.maVaiTro
    WHERE m.isDeleted = 0
      AND m.duocPhep = 0;

    IF OBJECT_ID(N'dbo.LichSuQuanLyPhanQuyen', N'U') IS NOT NULL
    BEGIN
        DECLARE @adminActorId INT = (
            SELECT TOP 1 nv.id
            FROM dbo.NhanVien nv
            JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
            JOIN @adminRole role ON role.id = nvt.maVaiTro
            WHERE nv.hoatDong = 1 AND nv.isDeleted = 0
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
        SELECT @facilityId, COALESCE(@adminActorId, 1), 'ADMIN_FACILITY_WIDE',
               role.id,
               N'Migration V62: mở các quyền đang hoạt động của ADMIN; phạm vi cơ sở được áp dụng tại dịch vụ phân quyền.',
               N'Quyền ADMIN theo khoa/phòng hoặc chưa được cấp.',
               N'Quyền ADMIN được cấp; chính sách runtime giới hạn dữ liệu trong cơ sở hiện tại.'
        FROM @adminRole role
        WHERE @adminActorId IS NOT NULL
          AND NOT EXISTS (
              SELECT 1
              FROM dbo.LichSuQuanLyPhanQuyen history
              WHERE history.loai = 'ADMIN_FACILITY_WIDE'
                AND history.maDoiTuong = role.id
          );
    END;
END;
