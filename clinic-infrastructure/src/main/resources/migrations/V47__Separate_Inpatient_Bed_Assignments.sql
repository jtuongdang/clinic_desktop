CREATE TABLE dbo.PhanGiuongNoiTru (
    maLuotKham INT NOT NULL PRIMARY KEY REFERENCES dbo.LuotKham(id),
    tenBuong NVARCHAR(120) NOT NULL,
    maGiuong NVARCHAR(50) NOT NULL,
    ghiChu NVARCHAR(500) NULL,
    dangSuDung BIT NOT NULL DEFAULT 1,
    updatedAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    updatedBy INT NULL REFERENCES dbo.NhanVien(id)
);
CREATE INDEX IX_PhanGiuongNoiTru_Occupancy
    ON dbo.PhanGiuongNoiTru(tenBuong, maGiuong, dangSuDung);
GO

-- Copy the exact format written by the old bed form and preserve the original summary.
INSERT INTO dbo.PhanGiuongNoiTru(maLuotKham,tenBuong,maGiuong,ghiChu,dangSuDung)
SELECT l.id, parts.ward,
       CASE WHEN notePos.position>0 THEN LEFT(parts.bed,notePos.position-1) ELSE parts.bed END,
       CASE WHEN notePos.position>0 THEN SUBSTRING(parts.bed,notePos.position+2,CASE WHEN LEN(parts.bed)-notePos.position-2>=0 THEN LEN(parts.bed)-notePos.position-2 ELSE 0 END) END,
       CASE WHEN l.isDeleted=1 OR l.trangThai='DA_HUY' THEN 0 ELSE 1 END
FROM dbo.LuotKham l
CROSS APPLY (SELECT CHARINDEX(N' | Giường: ',l.tomTatBenhAn) AS position) separator
CROSS APPLY (SELECT
    SUBSTRING(l.tomTatBenhAn,8,CASE WHEN separator.position>=8 THEN separator.position-8 ELSE 0 END) AS ward,
    LTRIM(RTRIM(SUBSTRING(l.tomTatBenhAn,separator.position+11,1000))) AS bed) parts
CROSS APPLY (SELECT CHARINDEX(N' (',parts.bed) AS position) notePos
WHERE l.tomTatBenhAn LIKE N'Buồng: % | Giường: %'
  AND LEN(parts.ward) BETWEEN 1 AND 120
  AND LEN(CASE WHEN notePos.position>0 THEN LEFT(parts.bed,notePos.position-1) ELSE parts.bed END) BETWEEN 1 AND 50
  AND (notePos.position=0 OR (RIGHT(parts.bed,1)=N')' AND LEN(parts.bed)-notePos.position-2 BETWEEN 0 AND 500));
