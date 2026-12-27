-- Retain seven supported data reports and hide duplicated/unsupported built-in placeholders.
-- User-created report entries and linked file paths are preserved.
IF OBJECT_ID('dbo.DanhMucBaoCao', 'U') IS NOT NULL
BEGIN
    DECLARE @CanonicalReports TABLE (
        reportKey NVARCHAR(120) NOT NULL PRIMARY KEY,
        danhMuc NVARCHAR(200) NOT NULL,
        nhomBaoCao NVARCHAR(200) NOT NULL,
        tenBaoCao NVARCHAR(250) NOT NULL,
        maBaoCao NVARCHAR(80) NOT NULL,
        thuTu INT NOT NULL
    );

    INSERT INTO @CanonicalReports (reportKey, danhMuc, nhomBaoCao, tenBaoCao, maBaoCao, thuTu)
    VALUES
        (N'builtin-0', N'Tiếp đón', N'Lượt khám & bệnh án ngoại trú', N'Lượt khám & bệnh án ngoại trú', N'1001', 0),
        (N'builtin-5', N'Tiếp đón', N'Lịch hẹn', N'Lịch hẹn', N'1004', 1),
        (N'builtin-9', N'Phòng khám', N'Đơn thuốc', N'Đơn thuốc', N'101002', 2),
        (N'builtin-11', N'Phòng khám', N'Chỉ định cận lâm sàng', N'Chỉ định cận lâm sàng', N'101005', 3),
        (N'builtin-19', N'Thu ngân', N'Hóa đơn viện phí', N'Hóa đơn viện phí', N'', 4),
        (N'builtin-16', N'Thu ngân', N'Phiếu thu / tạm ứng', N'Phiếu thu / tạm ứng', N'', 5),
        (N'builtin-14', N'Thu ngân', N'Phiếu hoàn trả', N'Phiếu hoàn trả', N'', 6);

    UPDATE target
       SET target.danhMuc = source.danhMuc,
           target.nhomBaoCao = source.nhomBaoCao,
           target.tenBaoCao = source.tenBaoCao,
           target.tenTepTin = CASE
               WHEN NULLIF(LTRIM(RTRIM(target.duongDanMau)), N'') IS NULL THEN N''
               ELSE COALESCE(target.tenTepTin, N'')
           END,
           target.maBaoCao = source.maBaoCao,
           target.thuTu = source.thuTu,
           target.isDeleted = 0,
           target.updatedAt = SYSDATETIME()
      FROM dbo.DanhMucBaoCao target
      JOIN @CanonicalReports source ON source.reportKey = target.reportKey;

    INSERT INTO dbo.DanhMucBaoCao
        (reportKey, danhMuc, nhomBaoCao, tenBaoCao, tenTepTin, maBaoCao, duongDanMau, thuTu)
    SELECT source.reportKey, source.danhMuc, source.nhomBaoCao, source.tenBaoCao, N'',
           source.maBaoCao, N'', source.thuTu
      FROM @CanonicalReports source
     WHERE NOT EXISTS (
         SELECT 1 FROM dbo.DanhMucBaoCao target WHERE target.reportKey = source.reportKey
     );

    UPDATE dbo.DanhMucBaoCao
       SET isDeleted = 1, updatedAt = SYSDATETIME()
     WHERE isDeleted = 0
       AND reportKey LIKE N'builtin-%'
       AND reportKey NOT IN (SELECT reportKey FROM @CanonicalReports);
END;
