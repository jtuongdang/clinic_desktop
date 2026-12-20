-- Áp dụng các dòng lịch hẹn và đọc viện phí đã có kiểm tra phạm vi tại handler.
IF EXISTS (SELECT 1 FROM sys.check_constraints
           WHERE parent_object_id = OBJECT_ID(N'dbo.MaTranPhanQuyen')
             AND name = N'CK_MaTranPhanQuyen_ActiveAllowScope')
    ALTER TABLE dbo.MaTranPhanQuyen DROP CONSTRAINT CK_MaTranPhanQuyen_ActiveAllowScope;

ALTER TABLE dbo.MaTranPhanQuyen WITH CHECK ADD CONSTRAINT CK_MaTranPhanQuyen_ActiveAllowScope
CHECK (isDeleted = 1 OR duocPhep = 0 OR (phamViDuLieu IS NOT NULL AND (
    phamViDuLieu = 'KHOA_PHONG'
    OR (phanHe = 'LICH_HEN' AND (
        (phamViDuLieu = 'CO_SO' AND hanhDong IN ('XEM','TAO','SUA','XAC_NHAN','HUY','GHI_NHAN_DEN_KHAM'))
        OR (phamViDuLieu = 'PHAN_CONG' AND hanhDong IN ('XEM','TAO','SUA'))))
    OR (phanHe = 'VIEN_PHI' AND (
        (phamViDuLieu = 'CO_SO' AND hanhDong IN ('XEM_HANG_DOI','XEM_HOA_DON','XEM_CONG_NO','IN_BIEN_NHAN'))
        OR (phamViDuLieu = 'PHAN_CONG' AND hanhDong = 'XEM_HOA_DON')))
)));

DECLARE @Quyen TABLE(
    vaiTro VARCHAR(50), phanHe VARCHAR(50), hanhDong VARCHAR(50), phamVi VARCHAR(50),
    duocPhep BIT, maCu VARCHAR(50) NULL, PRIMARY KEY(vaiTro, phanHe, hanhDong)
);

INSERT INTO @Quyen
SELECT v.vaiTro, 'LICH_HEN', q.hanhDong, 'CO_SO', 1, q.maCu
FROM (VALUES ('ADMIN'), ('RECEPTIONIST')) v(vaiTro)
CROSS JOIN (VALUES
    ('XEM',NULL),('TAO',NULL),('SUA',NULL),
    ('XAC_NHAN','DUYET'),('HUY','XOA'),('GHI_NHAN_DEN_KHAM','SUA')
) q(hanhDong, maCu);

INSERT INTO @Quyen
SELECT 'DOCTOR', 'LICH_HEN', hanhDong, 'PHAN_CONG', 1, NULL
FROM (VALUES ('XEM'),('TAO'),('SUA')) q(hanhDong);

INSERT INTO @Quyen
SELECT v.vaiTro, 'VIEN_PHI', q.hanhDong, 'CO_SO', 1, q.maCu
FROM (VALUES ('ADMIN'), ('CASHIER')) v(vaiTro)
CROSS JOIN (VALUES ('XEM_HANG_DOI','XEM'),('XEM_HOA_DON','XEM'),('XEM_CONG_NO','XEM')) q(hanhDong, maCu);

INSERT INTO @Quyen VALUES
    ('CASHIER','VIEN_PHI','IN_BIEN_NHAN','CO_SO',1,'IN'),
    ('DOCTOR','VIEN_PHI','XEM_HOA_DON','PHAN_CONG',1,'XEM'),
    ('CASHIER','LICH_HEN','XEM','KHOA_PHONG',0,NULL),
    ('ADMIN','VIEN_PHI','DAO_GIAO_DICH','KHOA_PHONG',0,NULL),
    ('CASHIER','VIEN_PHI','DAO_GIAO_DICH','KHOA_PHONG',0,NULL);

-- Khi đổi mã, giữ nguyên quyết định từ chối đã lưu trên mã cũ.
UPDATE q SET q.duocPhep=0
FROM @Quyen q JOIN dbo.VaiTro v ON v.tenVaiTro=q.vaiTro AND v.isDeleted=0
JOIN dbo.MaTranPhanQuyen m ON m.maVaiTro=v.id AND m.phanHe=q.phanHe AND m.hanhDong=q.maCu
WHERE m.isDeleted=0 AND m.duocPhep=0;

UPDATE m
SET m.phamViDuLieu=q.phamVi, m.duocPhep=q.duocPhep,
    m.updatedAt=SYSUTCDATETIME(), m.version=m.version+1
FROM dbo.MaTranPhanQuyen m
JOIN dbo.VaiTro v ON v.id=m.maVaiTro AND v.isDeleted=0
JOIN @Quyen q ON q.vaiTro=v.tenVaiTro AND q.phanHe=m.phanHe AND q.hanhDong=m.hanhDong
WHERE m.isDeleted=0 AND m.duocPhep=1
  AND (m.phamViDuLieu<>q.phamVi OR q.duocPhep=0);

INSERT dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep)
SELECT v.id,q.phanHe,q.hanhDong,q.phamVi,q.duocPhep
FROM @Quyen q JOIN dbo.VaiTro v ON v.tenVaiTro=q.vaiTro AND v.isDeleted=0
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.MaTranPhanQuyen m
    WHERE m.maVaiTro=v.id AND m.phanHe=q.phanHe AND m.hanhDong=q.hanhDong AND m.isDeleted=0
);
