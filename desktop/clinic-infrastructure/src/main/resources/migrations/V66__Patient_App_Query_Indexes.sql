-- Indexes supporting patient-owned appointment, visit, prescription, and released-result reads.
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.LichHen') AND name = N'IX_LichHen_BenhNhan_LichSu')
    CREATE NONCLUSTERED INDEX IX_LichHen_BenhNhan_LichSu
    ON dbo.LichHen(maCoSo, maBenhNhan, thoiGianBatDau DESC)
    INCLUDE(maKhoa, maBacSi, thoiGianKetThuc, trangThai, ghiChuHuy)
    WHERE isDeleted = 0;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.LuotKham') AND name = N'IX_LuotKham_BenhNhan_LichSu')
    CREATE NONCLUSTERED INDEX IX_LuotKham_BenhNhan_LichSu
    ON dbo.LuotKham(maCoSo, maBenhNhan, ngayKham DESC, id DESC)
    INCLUDE(maBacSi, maKhoa, maLichHen, trangThai, loaiDangKyKham, emrLocked)
    WHERE isDeleted = 0;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.DonThuoc') AND name = N'IX_DonThuoc_LuotKham_Patient')
    CREATE NONCLUSTERED INDEX IX_DonThuoc_LuotKham_Patient
    ON dbo.DonThuoc(maLuotKham, trangThai)
    INCLUDE(ngayKe)
    WHERE isDeleted = 0;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.ChiTietDonThuoc') AND name = N'IX_ChiTietDonThuoc_DonThuoc_Patient')
    CREATE NONCLUSTERED INDEX IX_ChiTietDonThuoc_DonThuoc_Patient
    ON dbo.ChiTietDonThuoc(maDonThuoc, id)
    INCLUDE(maItem, lieuDung, tanSuat, soNgay, duongDung)
    WHERE isDeleted = 0;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.ChiDinhDichVu') AND name = N'IX_ChiDinhDichVu_LuotKham_DaTra')
    CREATE NONCLUSTERED INDEX IX_ChiDinhDichVu_LuotKham_DaTra
    ON dbo.ChiDinhDichVu(maLuotKham, thoiGianTraKetQua)
    INCLUDE(maDichVu, trangThai)
    WHERE isDeleted = 0 AND thoiGianTraKetQua IS NOT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.ChiTietKetQuaXetNghiem') AND name = N'IX_ChiTietKetQuaXetNghiem_ChiDinh')
    CREATE NONCLUSTERED INDEX IX_ChiTietKetQuaXetNghiem_ChiDinh
    ON dbo.ChiTietKetQuaXetNghiem(maChiDinhDichVu, id)
    INCLUDE(tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia)
    WHERE isDeleted = 0;
GO
