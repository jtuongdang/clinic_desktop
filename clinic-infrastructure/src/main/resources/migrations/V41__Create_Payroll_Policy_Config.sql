-- Bảng cấu hình tham số lương theo vai trò và/hoặc khoa (đơn giá lượt khám, công chuẩn, OT, ca trực, chuyên cần, BHXH).
IF OBJECT_ID(N'dbo.CauHinhThamSoLuong', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.CauHinhThamSoLuong (
        id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        maVaiTro INT NULL,
        maKhoa INT NULL,
        donGiaLuotKham DECIMAL(18,2) NOT NULL CONSTRAINT DF_CauHinhLuong_DonGiaKham DEFAULT (30000),
        soNgayCongChuan DECIMAL(6,2) NOT NULL CONSTRAINT DF_CauHinhLuong_NgayCong DEFAULT (26),
        soGioCongChuan DECIMAL(6,2) NOT NULL CONSTRAINT DF_CauHinhLuong_GioCong DEFAULT (208),
        heSoTangCa DECIMAL(6,2) NOT NULL CONSTRAINT DF_CauHinhLuong_HeSoOT DEFAULT (1.50),
        phuCapCaTruc DECIMAL(18,2) NOT NULL CONSTRAINT DF_CauHinhLuong_PhuCapTruc DEFAULT (0),
        thuongChuyenCan DECIMAL(18,2) NOT NULL CONSTRAINT DF_CauHinhLuong_ChuyenCan DEFAULT (0),
        tyLeBhxh DECIMAL(6,4) NOT NULL CONSTRAINT DF_CauHinhLuong_TyLeBHXH DEFAULT (0.0000),
        hoatDong BIT NOT NULL CONSTRAINT DF_CauHinhLuong_HoatDong DEFAULT (1),
        isDeleted BIT NOT NULL CONSTRAINT DF_CauHinhLuong_IsDeleted DEFAULT (0),
        createdAt DATETIME2 NOT NULL CONSTRAINT DF_CauHinhLuong_CreatedAt DEFAULT (SYSUTCDATETIME()),
        createdBy INT NULL,
        updatedAt DATETIME2 NULL,
        updatedBy INT NULL,
        version INT NOT NULL CONSTRAINT DF_CauHinhLuong_Version DEFAULT (1),
        CONSTRAINT FK_CauHinhThamSoLuong_VaiTro FOREIGN KEY (maVaiTro) REFERENCES dbo.VaiTro(id),
        CONSTRAINT FK_CauHinhThamSoLuong_Khoa FOREIGN KEY (maKhoa) REFERENCES dbo.Khoa(id),
        CONSTRAINT CK_CauHinhThamSoLuong_PositiveWork CHECK (soNgayCongChuan > 0 AND soGioCongChuan > 0),
        CONSTRAINT CK_CauHinhThamSoLuong_NonNegative CHECK (
            donGiaLuotKham >= 0 AND heSoTangCa >= 0 AND phuCapCaTruc >= 0
            AND thuongChuyenCan >= 0 AND tyLeBhxh >= 0 AND tyLeBhxh <= 1
        )
    );
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.CauHinhThamSoLuong')
               AND name = N'UX_CauHinhThamSoLuong_Role_Dept')
    CREATE UNIQUE INDEX UX_CauHinhThamSoLuong_Role_Dept
        ON dbo.CauHinhThamSoLuong (maVaiTro, maKhoa) WHERE isDeleted = 0;

IF NOT EXISTS (SELECT 1 FROM dbo.CauHinhThamSoLuong WHERE maVaiTro IS NULL AND maKhoa IS NULL AND isDeleted = 0)
    INSERT INTO dbo.CauHinhThamSoLuong
        (maVaiTro, maKhoa, donGiaLuotKham, soNgayCongChuan, soGioCongChuan, heSoTangCa, phuCapCaTruc, thuongChuyenCan, tyLeBhxh, hoatDong)
    VALUES (NULL, NULL, 30000, 26, 208, 1.50, 0, 0, 0.0000, 1);
