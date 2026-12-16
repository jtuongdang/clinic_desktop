IF OBJECT_ID(N'dbo.TiepNhanDieuTri', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.TiepNhanDieuTri (
        maLuotKhamNguon INT NOT NULL PRIMARY KEY REFERENCES dbo.LuotKham(id),
        maKhoaDich INT NOT NULL REFERENCES dbo.Khoa(id),
        loaiDieuTri VARCHAR(20) NOT NULL CHECK (loaiDieuTri IN ('NGOAI_TRU','NOI_TRU')),
        trangThai VARCHAR(20) NOT NULL CHECK (trangThai IN ('CHO_TIEP_NHAN','DA_TIEP_NHAN','DA_HUY')),
        chiDinhLuc DATETIME2 NOT NULL,
        chiDinhBoi INT NOT NULL REFERENCES dbo.NhanVien(id),
        tiepNhanLuc DATETIME2 NULL,
        tiepNhanBoi INT NULL REFERENCES dbo.NhanVien(id),
        maLuotKhamDich INT NULL REFERENCES dbo.LuotKham(id),
        CONSTRAINT CK_TiepNhanDieuTri_XacNhan CHECK (
            (trangThai='DA_TIEP_NHAN' AND tiepNhanLuc IS NOT NULL AND tiepNhanBoi IS NOT NULL AND maLuotKhamDich IS NOT NULL)
            OR (trangThai<>'DA_TIEP_NHAN' AND tiepNhanLuc IS NULL AND tiepNhanBoi IS NULL AND maLuotKhamDich IS NULL)
        )
    );
    CREATE UNIQUE INDEX UX_TiepNhanDieuTri_LuotDich
        ON dbo.TiepNhanDieuTri(maLuotKhamDich) WHERE maLuotKhamDich IS NOT NULL;
    CREATE INDEX IX_TiepNhanDieuTri_KhoaTrangThai
        ON dbo.TiepNhanDieuTri(maKhoaDich, trangThai, chiDinhLuc);
END;
