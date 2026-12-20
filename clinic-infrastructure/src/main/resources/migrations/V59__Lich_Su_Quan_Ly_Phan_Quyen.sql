-- Lịch sử thay đổi quyền chi tiết, ghi cùng giao dịch cập nhật.
IF OBJECT_ID(N'dbo.LichSuQuanLyPhanQuyen', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.LichSuQuanLyPhanQuyen (
        id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        maCoSo INT NOT NULL,
        maNguoiThucHien INT NOT NULL,
        loai VARCHAR(30) NOT NULL,
        maDoiTuong INT NOT NULL,
        lyDo NVARCHAR(500) NOT NULL,
        truocThayDoi NVARCHAR(MAX) NOT NULL,
        sauThayDoi NVARCHAR(MAX) NOT NULL,
        thoiGian DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME()
    );
    CREATE INDEX IX_LichSuQuanLyPhanQuyen_CoSo
        ON dbo.LichSuQuanLyPhanQuyen(maCoSo, id DESC);
END;
GO
-- Các ô Cần chốt trong ma trận 52 dòng. Quyền vẫn bị từ chối cho đến khi có quyết định.
IF OBJECT_ID(N'dbo.ChoChotPhanQuyen', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ChoChotPhanQuyen (
        maVaiTro INT NOT NULL,
        phanHe VARCHAR(50) NOT NULL,
        hanhDong VARCHAR(50) NOT NULL,
        ghiChu NVARCHAR(500) NOT NULL,
        daChot BIT NOT NULL DEFAULT 0,
        maNguoiChot INT NULL,
        thoiGianChot DATETIME2 NULL,
        CONSTRAINT PK_ChoChotPhanQuyen PRIMARY KEY(maVaiTro, phanHe, hanhDong),
        CONSTRAINT FK_ChoChotPhanQuyen_VaiTro FOREIGN KEY(maVaiTro) REFERENCES dbo.VaiTro(id)
    );
END;
INSERT dbo.ChoChotPhanQuyen(maVaiTro, phanHe, hanhDong, ghiChu)
SELECT v.id, q.phanHe, q.hanhDong, q.ghiChu
FROM (VALUES
    ('ADMIN','BENH_AN_DIEN_TU','XEM',N'Quyền chuyên môn của quản trị cần chốt riêng.'),
    ('ADMIN','BENH_AN_DIEN_TU','MO_KHOA_BENH_AN',N'Chốt người phụ trách chuyên môn và lưu lý do.'),
    ('ADMIN','BENH_AN_DIEN_TU','IN',N'Kiểm tra cùng phạm vi với quyền xem.'),
    ('ADMIN','CAN_LAM_SANG','XEM',N'Kỹ thuật viên xem chỉ định nhận thực hiện.'),
    ('DOCTOR','CAN_LAM_SANG','DUYET_KET_QUA',N'Chốt người có thẩm quyền duyệt theo từng đơn vị.'),
    ('LAB_TECH','CAN_LAM_SANG','DUYET_KET_QUA',N'Chốt người có thẩm quyền duyệt theo từng đơn vị.'),
    ('ADMIN','DON_THUOC','XEM',N'Dược sĩ xem đơn thuộc luồng cấp phát.'),
    ('ADMIN','KHO','DUYET_KIEM_KE',N'Chốt người duyệt và tách quyền khỏi lập phiếu.'),
    ('ADMIN','KHO','DIEU_CHINH_TON',N'Chốt người duyệt và tách quyền khỏi lập phiếu.'),
    ('PHARMACIST','KHO','DUYET_KIEM_KE',N'Chốt người duyệt và tách quyền khỏi lập phiếu.'),
    ('PHARMACIST','KHO','DIEU_CHINH_TON',N'Chốt người duyệt và tách quyền khỏi lập phiếu.'),
    ('ADMIN','VIEN_PHI','TAO',N'Chốt ai được đổi đối tượng và ở trạng thái nào.'),
    ('ADMIN','VIEN_PHI','DOI_DOI_TUONG_CHI_TRA',N'Chốt ai được đổi đối tượng và ở trạng thái nào.'),
    ('DOCTOR','VIEN_PHI','TAO',N'Chốt ai được đổi đối tượng và ở trạng thái nào.'),
    ('DOCTOR','VIEN_PHI','DOI_DOI_TUONG_CHI_TRA',N'Chốt ai được đổi đối tượng và ở trạng thái nào.'),
    ('ADMIN','VIEN_PHI','HOAN_TIEN',N'Hai quyền độc lập. Chốt người lập và người duyệt.'),
    ('ADMIN','VIEN_PHI','DAO_GIAO_DICH',N'Hai quyền độc lập. Chốt người lập và người duyệt.'),
    ('CASHIER','VIEN_PHI','HOAN_TIEN',N'Hai quyền độc lập. Chốt người lập và người duyệt.'),
    ('CASHIER','VIEN_PHI','DAO_GIAO_DICH',N'Hai quyền độc lập. Chốt người lập và người duyệt.'),
    ('ADMIN','NHAN_SU','XEM_LUONG',N'Chốt người phụ trách nhân sự và tiền lương.'),
    ('ADMIN','NHAN_SU','QUAN_LY_LUONG',N'Chốt người phụ trách nhân sự và tiền lương.'),
    ('ADMIN','NHAN_SU','CAU_HINH_LUONG',N'Tách quyền cấu hình và duyệt chốt kỳ.'),
    ('ADMIN','NHAN_SU','CHOT_KY_LUONG',N'Tách quyền cấu hình và duyệt chốt kỳ.'),
    ('CASHIER','BAO_CAO','XEM_BAO_CAO_DOANH_THU',N'Chốt thu ngân xem theo ca hay toàn cơ sở.'),
    ('DOCTOR','BAO_CAO','IN',N'Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.'),
    ('DOCTOR','BAO_CAO','XUAT_TEP',N'Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.'),
    ('PHARMACIST','BAO_CAO','IN',N'Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.'),
    ('PHARMACIST','BAO_CAO','XUAT_TEP',N'Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.'),
    ('CASHIER','BAO_CAO','IN',N'Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.'),
    ('CASHIER','BAO_CAO','XUAT_TEP',N'Kiểm tra quyền xuất cùng quyền xem báo cáo tương ứng.')
) q(vaiTro, phanHe, hanhDong, ghiChu)
JOIN dbo.VaiTro v ON v.tenVaiTro=q.vaiTro AND v.isDeleted=0
JOIN dbo.MaTranPhanQuyen m ON m.maVaiTro=v.id AND m.phanHe=q.phanHe
    AND m.hanhDong=q.hanhDong AND m.isDeleted=0 AND m.duocPhep=0
WHERE NOT EXISTS (SELECT 1 FROM dbo.ChoChotPhanQuyen c
    WHERE c.maVaiTro=v.id AND c.phanHe=q.phanHe AND c.hanhDong=q.hanhDong);
GO
CREATE OR ALTER TRIGGER dbo.TR_LichSuQuanLyPhanQuyen_AppendOnly
ON dbo.LichSuQuanLyPhanQuyen AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    THROW 51000, 'Permission history is append-only.', 1;
END;
GO
