-- ============================================================================
-- V61: Bổ sung đầy đủ dữ liệu chuẩn nghiệp vụ dược, vật tư & hóa chất (dbo.Item)
-- Yêu cầu: Đã chạy V60_extend_item_pharmacy_fields.sql trước đó.
-- An toàn chạy lại nhiều lần (idempotent).
-- ============================================================================

-- 1. CẬP NHẬT CHI TIẾT 25 THUỐC CHUẨN (THUOC001 -> THUOC025)
UPDATE dbo.Item
SET maThuocBHYT    = v.maThuocBHYT,
    donViSuDung    = v.donViSuDung,
    maHoatChat     = v.maHoatChat,
    duongDung      = v.duongDung,
    bietDuoc       = v.bietDuoc,
    maVach         = v.maVach,
    maATC          = v.maATC,
    maDuocQuocGia  = v.maDuocQuocGia,
    maTuongDuong   = COALESCE(NULLIF(i.maTuongDuong, N''), v.maTuongDuong),
    nhomThuoc      = COALESCE(NULLIF(i.nhomThuoc, N''), v.nhomThuoc),
    thuocBHYT      = COALESCE(i.thuocBHYT, v.thuocBHYT),
    nongDo         = COALESCE(NULLIF(i.nongDo, N''), v.nongDo),
    theTich        = COALESCE(NULLIF(i.theTich, N''), v.theTich),
    vatMua         = v.vatMua,
    canhBaoHSD     = v.canhBaoHSD,
    laKhangSinh    = v.laKhangSinh,
    laThuocTanDuoc = v.laThuocTanDuoc,
    laThuocKeDon   = v.laThuocKeDon,
    laViThuocYHCT  = 0,
    laChePhamYHCT  = 0,
    updatedAt      = SYSUTCDATETIME()
FROM dbo.Item i
JOIN (VALUES
    ('THUOC001', N'40.192', N'Gói',      N'HC-A06AD11', N'Uống',         N'Duphalac',            N'8935001000011', N'A06AD11', N'DQG-THUOC001', N'TD-THUOC001', N'Thuốc Tiêu Hóa',            1, N'667mg/ml',  N'15ml',  5.00, 90, 0, 1, 0),
    ('THUOC002', N'40.008', N'Tuýp',     N'HC-D06BB03', N'Bôi ngoài da', N'Aciclovir DHG 5%',    N'8935001000028', N'D06BB03', N'DQG-THUOC002', N'TD-THUOC002', N'Thuốc khác',                1, N'5%',        N'5g',    5.00, 90, 0, 1, 1),
    ('THUOC003', N'40.312', N'Viên',     N'HC-N02BE01', N'Uống',         N'Paracetamol Hasan',   N'8935001000035', N'N02BE01', N'DQG-THUOC003', N'TD-THUOC003', N'Thuốc Hạ Nhiệt - Giảm Đau', 1, N'',          N'',      5.00, 90, 0, 1, 0),
    ('THUOC004', N'40.056', N'Gói',      N'HC-A02AX01', N'Uống',         N'Gastropulgite',       N'8935001000042', N'A02AX01', N'DQG-THUOC004', N'TD-THUOC004', N'Thuốc Tiêu Hóa',            1, N'',          N'',      5.00, 90, 0, 1, 0),
    ('THUOC005', N'40.032', N'Gói',      N'HC-J01CR02', N'Uống',         N'Augmentin 250/31.25', N'8935001000059', N'J01CR02', N'DQG-THUOC005', N'TD-THUOC005', N'Thuốc Kháng Sinh',          1, N'',          N'',      5.00, 90, 1, 1, 1),
    ('THUOC006', N'40.033', N'Viên',     N'HC-J01CR02', N'Uống',         N'Vigentin 500/62.5',   N'8935001000066', N'J01CR02', N'DQG-THUOC006', N'TD-THUOC006', N'Thuốc Kháng Sinh',          1, N'',          N'',      5.00, 90, 1, 1, 1),
    ('THUOC007', N'40.062', N'ml',       N'HC-J01FA10', N'Uống',         N'Zitromax 200mg/5ml',  N'8935001000073', N'J01FA10', N'DQG-THUOC007', N'TD-THUOC007', N'Thuốc Kháng Sinh',          1, N'200mg/5ml', N'15ml',  5.00, 90, 1, 1, 1),
    ('THUOC008', N'40.005', N'Gói',      N'HC-R05CB01', N'Uống',         N'Exomuc 200mg',        N'8935001000080', N'R05CB01', N'DQG-THUOC008', N'TD-THUOC008', N'Thuốc Hô Hấp',              1, N'',          N'',      5.00, 90, 0, 1, 0),
    ('THUOC009', N'40.025', N'ml',       N'HC-R05CB06', N'Uống',         N'Halixol 15mg/5ml',    N'8935001000097', N'R05CB06', N'DQG-THUOC009', N'TD-THUOC009', N'Thuốc Hô Hấp',              1, N'15mg/5ml',  N'100ml', 5.00, 90, 0, 1, 0),
    ('THUOC010', N'40.155', N'Gói',      N'HC-A02BC05', N'Uống',         N'Nexium 10mg',         N'8935001000103', N'A02BC05', N'DQG-THUOC010', N'TD-THUOC010', N'Thuốc Tiêu Hóa',            1, N'',          N'',      5.00, 90, 0, 1, 1),
    ('THUOC011', N'40.141', N'Viên',     N'HC-A03FA03', N'Uống',         N'Motilium-M 10mg',     N'8935001000110', N'A03FA03', N'DQG-THUOC011', N'TD-THUOC011', N'Thuốc Tiêu Hóa',            1, N'',          N'',      5.00, 90, 0, 1, 1),
    ('THUOC012', N'40.289', N'Gói',      N'HC-A07CA01', N'Uống',         N'Oresol 245 DHG',      N'8935001000127', N'A07CA01', N'DQG-THUOC012', N'TD-THUOC012', N'Thuốc Tiêu Hóa',            1, N'245 mOsm/L',N'200ml', 5.00, 90, 0, 1, 0),
    ('THUOC013', N'40.295', N'Nhát xịt', N'HC-R01AX10', N'Xịt / Hít',    N'Sterimar 100ml',      N'8935001000134', N'R01AX10', N'DQG-THUOC013', N'TD-THUOC013', N'Thuốc Nhỏ Mũi',             0, N'0.9%',      N'100ml', 5.00, 90, 0, 1, 0),
    ('THUOC014', N'40.342', N'Ống',      N'HC-B03AB05', N'Uống',         N'Fogyma 50mg/10ml',    N'8935001000141', N'B03AB05', N'DQG-THUOC014', N'TD-THUOC014', N'Thuốc khác',                1, N'50mg/10ml', N'10ml',  5.00, 90, 0, 1, 0),
    ('THUOC015', N'40.015', N'Viên',     N'HC-P02CA03', N'Uống',         N'Zentel 200mg',        N'8935001000158', N'P02CA03', N'DQG-THUOC015', N'TD-THUOC015', N'Thuốc Tiêu Hóa',            1, N'',          N'',      5.00, 90, 0, 1, 1),
    ('THUOC016', N'40.351', N'Nhát xịt', N'HC-R03AC02', N'Xịt / Hít',    N'Ventolin Inhaler',    N'8935001000165', N'R03AC02', N'DQG-THUOC016', N'TD-THUOC016', N'Thuốc Hen',                 1, N'100mcg/liều', N'200 liều', 5.00, 90, 0, 1, 1),
    ('THUOC017', N'40.264', N'Gói',      N'HC-R03DC03', N'Uống',         N'Singulair 4mg',       N'8935001000172', N'R03DC03', N'DQG-THUOC017', N'TD-THUOC017', N'Thuốc Hen',                 1, N'',          N'',      5.00, 90, 0, 1, 1),
    ('THUOC018', N'40.019', N'Viên',     N'HC-B06AA04', N'Uống',         N'Alpha Choay 4.2mg',   N'8935001000189', N'B06AA04', N'DQG-THUOC018', N'TD-THUOC018', N'Thuốc Kháng Viêm',          1, N'',          N'',      5.00, 90, 0, 1, 1),
    ('THUOC019', N'40.251', N'Viên',     N'HC-H02AB04', N'Uống',         N'Medrol 16mg',         N'8935001000196', N'H02AB04', N'DQG-THUOC019', N'TD-THUOC019', N'Thuốc Kháng Viêm',          1, N'',          N'',      5.00, 90, 0, 1, 1),
    ('THUOC020', N'40.098', N'Viên',     N'HC-R06AE07', N'Uống',         N'Cetirizin DHG 10mg',  N'8935001000202', N'R06AE07', N'DQG-THUOC020', N'TD-THUOC020', N'Thuốc Dị Ứng',              1, N'',          N'',      5.00, 90, 0, 1, 0),
    ('THUOC021', N'40.132', N'ml',       N'HC-R06AX27', N'Uống',         N'Aerius 0.5mg/ml',     N'8935001000219', N'R06AX27', N'DQG-THUOC021', N'TD-THUOC021', N'Thuốc Dị Ứng',              0, N'0.5mg/ml',  N'60ml',  5.00, 90, 0, 1, 1),
    ('THUOC022', N'40.281', N'Giọt',     N'HC-S02AA16', N'Nhỏ tai',      N'Ofloxacin 0.3%',      N'8935001000226', N'S02AA16', N'DQG-THUOC022', N'TD-THUOC022', N'Thuốc Nhỏ Tai',             1, N'0.3%',      N'5ml',   5.00, 90, 1, 1, 1),
    ('THUOC023', N'40.412', N'Giọt',     N'HC-R01AA07', N'Nhỏ mũi',      N'Otrivin 0.05%',       N'8935001000233', N'R01AA07', N'DQG-THUOC023', N'TD-THUOC023', N'Thuốc Nhỏ Mũi',             1, N'0.05%',     N'10ml',  5.00, 90, 0, 1, 0),
    ('THUOC024', N'40.181', N'Viên',     N'HC-M01AE01', N'Uống',         N'Brufen 200mg',        N'8935001000240', N'M01AE01', N'DQG-THUOC024', N'TD-THUOC024', N'Thuốc Hạ Nhiệt - Giảm Đau', 1, N'',          N'',      5.00, 90, 0, 1, 0),
    ('THUOC025', N'40.044', N'Viên',     N'HC-A11GA01', N'Uống',         N'Vitamin C 500mg DHG', N'8935001000257', N'A11GA01', N'DQG-THUOC025', N'TD-THUOC025', N'Thuốc viên',                0, N'',          N'',      5.00, 90, 0, 1, 0)
) AS v(maItem, maThuocBHYT, donViSuDung, maHoatChat, duongDung, bietDuoc, maVach, maATC, maDuocQuocGia, maTuongDuong, nhomThuoc, thuocBHYT, nongDo, theTich, vatMua, canhBaoHSD, laKhangSinh, laThuocTanDuoc, laThuocKeDon)
  ON i.maItem = v.maItem
WHERE i.isDeleted = 0;

-- 2. CẬP NHẬT CHI TIẾT 12 VẬT TƯ Y TẾ CHUẨN (VT001 -> VT012)
UPDATE dbo.Item
SET maThuocBHYT  = v.maThuocBHYT,
    maVach       = v.maVach,
    maTuongDuong = COALESCE(NULLIF(i.maTuongDuong, N''), v.maTuongDuong),
    nhomThuoc    = COALESCE(NULLIF(i.nhomThuoc, N''), v.nhomThuoc),
    thuocBHYT    = COALESCE(i.thuocBHYT, v.thuocBHYT),
    theTich      = COALESCE(NULLIF(i.theTich, N''), v.theTich),
    vatMua       = v.vatMua,
    canhBaoHSD   = v.canhBaoHSD,
    updatedAt    = SYSUTCDATETIME()
FROM dbo.Item i
JOIN (VALUES
    ('VT001', N'N01.00.001', N'8936001000011', N'VTYT-BT05',  N'Vật tư tiêu hao', 1, N'5ml',  5.00, 90),
    ('VT002', N'N01.00.002', N'8936001000028', N'VTYT-BT10',  N'Vật tư tiêu hao', 1, N'10ml', 5.00, 90),
    ('VT003', N'N01.00.003', N'8936001000035', N'VTYT-BA50',  N'Vật tư tiêu hao', 1, N'50ml', 5.00, 90),
    ('VT004', N'N01.00.014', N'8936001000042', N'VTYT-KL24G', N'Vật tư tiêu hao', 1, N'',     5.00, 90),
    ('VT005', N'N01.00.021', N'8936001000059', N'VTYT-DTD01', N'Vật tư tiêu hao', 1, N'',     5.00, 90),
    ('VT006', N'N02.00.006', N'8936001000066', N'VTYT-GAC10', N'Vật tư y tế',     1, N'',     5.00, 90),
    ('VT007', N'N02.00.012', N'8936001000073', N'VTYT-BKL25', N'Vật tư y tế',     0, N'',     5.00, 90),
    ('VT008', N'N02.00.030', N'8936001000080', N'VTYT-GTKM',  N'Vật tư tiêu hao', 0, N'',     5.00, 90),
    ('VT009', N'N03.00.009', N'8936001000097', N'VTYT-QTH01', N'Vật tư hóa chất', 1, N'',     5.00, 90),
    ('VT010', N'N03.00.010', N'8936001000103', N'VTYT-EDTA2', N'Vật tư hóa chất', 1, N'2ml',  5.00, 90),
    ('VT011', N'N02.00.018', N'8936001000110', N'VTYT-BCN01', N'Vật tư y tế',     0, N'',     5.00, 90),
    ('VT012', N'N04.00.012', N'8936001000127', N'VTYT-MNKD',  N'Vật tư y tế',     1, N'',     5.00, 90)
) AS v(maItem, maThuocBHYT, maVach, maTuongDuong, nhomThuoc, thuocBHYT, theTich, vatMua, canhBaoHSD)
  ON i.maItem = v.maItem
WHERE i.isDeleted = 0;

-- 3. BỔ SUNG 4 HÓA CHẤT XÉT NGHIỆM / SÁT KHUẨN MẪU (HC001 -> HC004) NẾU CHƯA CÓ
IF NOT EXISTS (SELECT 1 FROM dbo.Item WHERE maItem = 'HC001' AND isDeleted = 0)
BEGIN
    INSERT INTO dbo.Item (maItem, maThuocBHYT, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, maVach, maTuongDuong, nhomThuoc, nongDo, theTich, thuocBHYT, vatMua, canhBaoHSD, hoatDong)
    VALUES
    ('HC001', N'HC.01.001', N'Dung dịch pha loãng huyết học Diluent 20L', 'HOA_CHAT', N'Hóa chất huyết học',  N'20L',   N'Thùng', N'Thùng 20 lít',  1250000, 1500000, 2,  50,   N'Dung dịch', N'Nhật Bản', N'Sysmex',    'TTBYT-HC01', N'8937001000011', N'HC-DIL20',  N'Vật tư hóa chất', N'Đẳng trương', N'20L',   1, 5.00, 90, 1),
    ('HC002', N'HC.01.002', N'Hóa chất định lượng Glucose sinh hóa',      'HOA_CHAT', N'Hóa chất sinh hóa',   N'4x50ml',N'Hộp',   N'Hộp 4 lọ 50ml',  680000,  850000, 3,  100,  N'Dung dịch', N'Đức',      N'Roche',     'TTBYT-HC02', N'8937001000028', N'HC-GLU200', N'Vật tư hóa chất', N'GOD-PAP',     N'200ml', 1, 5.00, 90, 1),
    ('HC003', N'HC.02.001', N'Test nhanh kháng nguyên Cúm A/B',           'HOA_CHAT', N'Sinh phẩm chẩn đoán', N'25 test',N'Hộp',  N'Hộp 25 test',    420000,  550000, 5,  200,  N'Khay test', N'Hàn Quốc', N'SD Biosensor','TTBYT-HC03',N'8937001000035', N'HC-FLUAB',  N'Vật tư hóa chất', N'',            N'',      0, 5.00, 90, 1),
    ('HC004', N'HC.03.001', N'Cồn sát khuẩn y tế Ethanol 70 độ 500ml',    'HOA_CHAT', N'Ethanol 70%',         N'70%',   N'Chai',  N'Chai 500ml',      22000,   32000, 20, 1000, N'Dung dịch', N'Việt Nam', N'OPC Pharma','TTBYT-HC04', N'8937001000042', N'HC-ETH70',  N'Vật tư hóa chất', N'70%',         N'500ml', 0, 8.00, 90, 1);

    IF EXISTS (SELECT 1 FROM dbo.Kho WHERE id = 4 AND isDeleted = 0)
    BEGIN
        INSERT INTO dbo.TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan)
        SELECT 4, i.id, 'LO-' + i.maItem, DATEADD(MONTH, 18, CAST(GETDATE() AS DATE)), 20, i.giaNhapMacDinh, i.giaBanMacDinh
        FROM dbo.Item i
        WHERE i.maItem IN ('HC001','HC002','HC003','HC004')
          AND NOT EXISTS (SELECT 1 FROM dbo.TonKho tk WHERE tk.maItem = i.id AND tk.isDeleted = 0);
    END;
END;

-- 4. BỔ SUNG MẶC ĐỊNH AN TOÀN CHO BẤT KỲ ITEM KHÁC (NẾU CÓ THÊM TRONG DB)
UPDATE dbo.Item
SET maThuocBHYT   = COALESCE(NULLIF(maThuocBHYT, N''), CASE WHEN loaiItem = 'THUOC' THEN N'40.9' + RIGHT('00' + CAST(id AS NVARCHAR(10)), 2) ELSE N'N09.00.' + RIGHT('000' + CAST(id AS NVARCHAR(10)), 3) END),
    donViSuDung   = CASE WHEN loaiItem = 'THUOC' THEN COALESCE(NULLIF(donViSuDung, N''), donViCoBan) ELSE donViSuDung END,
    duongDung     = CASE WHEN loaiItem = 'THUOC' THEN COALESCE(NULLIF(duongDung, N''),
                        CASE
                            WHEN dangBaoChe LIKE N'%tiêm%' THEN N'Tiêm tĩnh mạch'
                            WHEN dangBaoChe LIKE N'%bôi%' OR dangBaoChe LIKE N'%kem%' THEN N'Bôi ngoài da'
                            WHEN dangBaoChe LIKE N'%xịt%' THEN N'Xịt / Hít'
                            WHEN dangBaoChe LIKE N'%nhỏ mũi%' THEN N'Nhỏ mũi'
                            WHEN dangBaoChe LIKE N'%nhỏ tai%' THEN N'Nhỏ tai'
                            WHEN dangBaoChe LIKE N'%nhỏ mắt%' THEN N'Nhỏ mắt'
                            ELSE N'Uống'
                        END) ELSE duongDung END,
    maHoatChat    = CASE WHEN loaiItem = 'THUOC' THEN COALESCE(NULLIF(maHoatChat, N''), N'HC-' + maItem) ELSE maHoatChat END,
    bietDuoc      = CASE WHEN loaiItem = 'THUOC' THEN COALESCE(NULLIF(bietDuoc, N''), tenItem) ELSE bietDuoc END,
    maVach        = COALESCE(NULLIF(maVach, N''), N'893900' + RIGHT('0000000' + CAST(id AS NVARCHAR(10)), 7)),
    maTuongDuong  = COALESCE(NULLIF(maTuongDuong, N''), CASE WHEN loaiItem = 'THUOC' THEN N'TD-' + maItem ELSE N'VTYT-' + maItem END),
    maDuocQuocGia = CASE WHEN loaiItem = 'THUOC' THEN COALESCE(NULLIF(maDuocQuocGia, N''), N'DQG-' + maItem) ELSE maDuocQuocGia END,
    vatMua        = CASE WHEN vatMua = 0 THEN 5.00 ELSE vatMua END,
    canhBaoHSD    = CASE WHEN canhBaoHSD = 0 THEN 90 ELSE canhBaoHSD END,
    laThuocTanDuoc = CASE WHEN loaiItem = 'THUOC' AND laThuocTanDuoc = 0 AND laViThuocYHCT = 0 AND laChePhamYHCT = 0 THEN 1 ELSE laThuocTanDuoc END,
    updatedAt     = SYSUTCDATETIME()
WHERE isDeleted = 0
  AND (maThuocBHYT IS NULL OR maThuocBHYT = N'' OR maVach IS NULL OR maVach = N'' OR maTuongDuong IS NULL OR maTuongDuong = N'' OR canhBaoHSD = 0);
