SET NOCOUNT ON;

DECLARE @QuyenDaChuanHoa TABLE (
    maVaiTro INT NOT NULL,
    phanHe VARCHAR(50) NOT NULL,
    hanhDong VARCHAR(50) NOT NULL,
    duocPhep BIT NOT NULL,
    phamViHoTro BIT NOT NULL,
    uuTien TINYINT NOT NULL,
    createdBy INT NULL
);

INSERT INTO @QuyenDaChuanHoa (maVaiTro, phanHe, hanhDong, duocPhep, phamViHoTro, uuTien, createdBy)
SELECT m.maVaiTro,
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
       END,
       h.hanhDong,
       m.duocPhep,
       CASE WHEN UPPER(LTRIM(RTRIM(ISNULL(m.phamViDuLieu, '')))) IN ('KHOA_PHONG', 'KHOA') THEN 1 ELSE 0 END,
       CASE WHEN UPPER(LTRIM(RTRIM(m.phanHe))) IN (
                    'KHAM_BENH', 'EXAMINATION', 'XET_NGHIEM', 'CDHA', 'PARACLINICAL',
                    'NHA_THUOC', 'PHARMACY', 'THU_NGAN'
                ) OR UPPER(LTRIM(RTRIM(m.hanhDong))) IN ('THEM', 'IN_XUAT')
                OR UPPER(LTRIM(RTRIM(ISNULL(m.phamViDuLieu, '')))) <> 'KHOA_PHONG'
            THEN 1 ELSE 0 END,
       m.createdBy
FROM dbo.MaTranPhanQuyen m
CROSS APPLY (
    VALUES
        (CASE UPPER(LTRIM(RTRIM(m.hanhDong)))
             WHEN 'THEM' THEN 'TAO'
             WHEN 'IN_XUAT' THEN 'IN'
             WHEN 'XUAT_FILE' THEN 'XUAT_TEP'
             WHEN 'MO_KHOA_EMR' THEN 'MO_KHOA_BENH_AN'
             WHEN 'AUDIT_READ' THEN 'DOC_NHAT_KY_KIEM_TOAN'
             ELSE UPPER(LTRIM(RTRIM(m.hanhDong)))
         END),
        (CASE WHEN UPPER(LTRIM(RTRIM(m.hanhDong))) = 'IN_XUAT' THEN 'XUAT_TEP' END)
) h(hanhDong)
WHERE m.isDeleted = 0
  AND h.hanhDong IN (
      'XEM', 'TAO', 'SUA', 'XOA', 'DUYET', 'IN', 'XUAT_TEP',
      'MO_KHOA_BENH_AN', 'DOC_NHAT_KY_KIEM_TOAN', 'XUAT_KHO',
      'NHAN_KHO', 'DAO_GIAO_DICH', 'GHI_NHAN_TIEU_HAO'
  );

UPDATE dbo.MaTranPhanQuyen
SET isDeleted = 1,
    deletedAt = SYSUTCDATETIME(),
    updatedAt = SYSUTCDATETIME(),
    version = version + 1
WHERE isDeleted = 0;

-- Uu tien quyen da dung duoc truoc day khi dong tu man hinh cu bi trung ma.
WITH QuyenTheoUuTien AS (
    SELECT *,
           MIN(uuTien) OVER (PARTITION BY maVaiTro, phanHe, hanhDong) AS uuTienCaoNhat
    FROM @QuyenDaChuanHoa
)
INSERT INTO dbo.MaTranPhanQuyen
    (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdBy, updatedAt, version)
SELECT maVaiTro,
       phanHe,
       hanhDong,
       'KHOA_PHONG',
       CONVERT(BIT, MIN(CASE WHEN duocPhep = 1 AND phamViHoTro = 1 THEN 1 ELSE 0 END)),
       MIN(createdBy),
       SYSUTCDATETIME(),
       1
FROM QuyenTheoUuTien
WHERE uuTien = uuTienCaoNhat
GROUP BY maVaiTro, phanHe, hanhDong;

-- Duy tri quyen ghi tien su cho cac vai tro lam sang da co quyen xem benh nhan.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, 'TIEN_SU_BENH', hanhDong.ma, 'KHOA_PHONG', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES ('TAO'), ('SUA')) hanhDong(ma)
WHERE v.tenVaiTro IN ('ADMIN', 'DOCTOR')
  AND v.isDeleted = 0
  AND EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id AND m.phanHe = 'BENH_NHAN' AND m.hanhDong = 'XEM'
        AND m.duocPhep = 1 AND m.isDeleted = 0
  )
  AND NOT EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id
        AND m.phanHe = 'TIEN_SU_BENH'
        AND m.hanhDong = hanhDong.ma
        AND m.isDeleted = 0
  );

-- Ghi ro cac quyen Nhan su truoc day ADMIN su dung mac dinh.
INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
SELECT v.id, 'NHAN_SU', hanhDong.ma, 'KHOA_PHONG', 1
FROM dbo.VaiTro v
CROSS JOIN (VALUES ('TAO'), ('SUA'), ('DUYET'), ('IN'), ('XUAT_TEP')) hanhDong(ma)
WHERE v.tenVaiTro = 'ADMIN' AND v.isDeleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM dbo.MaTranPhanQuyen m
      WHERE m.maVaiTro = v.id AND m.phanHe = 'NHAN_SU' AND m.hanhDong = hanhDong.ma AND m.isDeleted = 0
  );
