-- KIỂM KÊ DỮ LIỆU DEMO NGÀY 20/12/2026 - SQL Server
-- Chạy trong console kết nối clinicDb. Chỉ đọc các bảng nghiệp vụ.
-- Không INSERT/UPDATE/DELETE dữ liệu thật; các INSERT dưới đây chỉ vào biến bảng.
-- Không xuất tên bệnh nhân, thông tin liên hệ, thông tin bệnh án hoặc mật khẩu.
SET NOCOUNT ON;
DECLARE @HomNay date = '20261219', @Demo date = '20261220', @TuNgay date = '20261201';
DECLARE @SauHomNay date = DATEADD(day, 1, @HomNay);
DECLARE @SauDemo date = DATEADD(day, 1, @Demo);
SELECT DB_NAME() AS databaseName, @TuNgay AS tuNgay, @HomNay AS denNgayKiemKe, @Demo AS ngayDemo;

-- 1. Số bản ghi hiện có trong toàn bộ bảng; phân biệt xóa mềm.
DECLARE @Bang TABLE (tenBang sysname, tong bigint, dangSuDung bigint, daXoa bigint);
DECLARE @Ten sysname, @SQL nvarchar(max), @Tong bigint, @Active bigint, @HasDeleted bit;
DECLARE curBang CURSOR LOCAL FAST_FORWARD FOR
SELECT t.name, CASE WHEN EXISTS
    (SELECT 1 FROM sys.columns c WHERE c.object_id=t.object_id AND c.name='isDeleted')
    THEN 1 ELSE 0 END
FROM sys.tables t JOIN sys.schemas s ON s.schema_id=t.schema_id
WHERE s.name='dbo' AND t.is_ms_shipped=0 ORDER BY t.name;
OPEN curBang;
FETCH NEXT FROM curBang INTO @Ten,@HasDeleted;
WHILE @@FETCH_STATUS=0
BEGIN
    SET @SQL=N'SELECT @Total=COUNT_BIG(*), @A=COUNT_BIG('
        + CASE WHEN @HasDeleted=1 THEN N'CASE WHEN isDeleted=0 THEN 1 END' ELSE N'*' END
        + N') FROM dbo.'+QUOTENAME(@Ten)+N';';
    EXEC sys.sp_executesql @SQL, N'@Total bigint OUTPUT,@A bigint OUTPUT',@Tong OUTPUT,@Active OUTPUT;
    INSERT @Bang VALUES(@Ten,@Tong,@Active,@Tong-@Active);
    FETCH NEXT FROM curBang INTO @Ten,@HasDeleted;
END;
CLOSE curBang;
DEALLOCATE curBang;
SELECT N'01. Kiểm kê toàn bộ bảng' AS nhom, tenBang,tong,dangSuDung,daXoa
FROM @Bang ORDER BY CASE WHEN dangSuDung=0 THEN 0 ELSE 1 END,tenBang;

-- 2. Bảng nghiệp vụ mới cần có theo V53/V59 và phiên bản migration.
SELECT N'02. Bảng mới' AS nhom, v.tenBang,
    CASE WHEN b.tenBang IS NULL THEN N'CHƯA CÓ BẢNG'
         WHEN b.dangSuDung=0 THEN N'CHƯA CÓ DỮ LIỆU'
         ELSE N'CÓ DỮ LIỆU' END AS ketQua,b.dangSuDung
FROM (VALUES ('DonDatHang'),('ChiTietDonDatHang'),('KiemKe'),('KiemKeDem'),
             ('LichSuQuanLyPhanQuyen'),('ChoChotPhanQuyen'),
             ('PhanGiuongNoiTru'),('TiepNhanDieuTri')) v(tenBang)
LEFT JOIN @Bang b ON b.tenBang=v.tenBang;
IF OBJECT_ID(N'dbo.__schema_migrations',N'U') IS NOT NULL
    SELECT TOP (15) script_name, installed_on, success
    FROM dbo.__schema_migrations ORDER BY id DESC;

-- 3. Kiểm tra theo ngày nghiệp vụ (không dùng createdAt thay thế ngày nghiệp vụ).
DECLARE @TheoNgay TABLE (tenBang sysname, cotNgay sysname, cotTrangThai sysname NULL);
INSERT @TheoNgay VALUES
('LichHen','thoiGianBatDau','trangThai'),
('LuotKham','ngayKham','trangThai'),
('ChiDinhDichVu','thoiGianChiDinh','trangThai'),
('DonThuoc','ngayKe','trangThai'),
('HoaDon','ngayLap','trangThai'),
('PhieuThu','ngayThu','phuongThuc'),
('PhieuHoanTra','ngayHoan',NULL),
('PhieuNhapKho','ngayNhap','trangThai'),
('PhieuXuatKho','ngayXuat','loaiXuat'),
('ThanhToanPhieuNhap','ngayThanhToan','trangThai'),
('InventoryTransaction','thoiGian','loaiGiaoDich'),
('LichLamViec','ngayLamViec','trangThai'),
('DonDatHang','ngayDat','trangThai'),
('KiemKe','ngayKiemKe','trangThai'),
('TiepNhanDieuTri','chiDinhLuc','trangThai'),
('TuTrucChuyenKho','createdAt','trangThai'),
('TuTrucTieuHao','executedAt','trangThai'),
('NhatKyHeThong','thoiGian',NULL);

DECLARE @KetQua TABLE (
    tenBang sysname, cotNgay sysname, soTuDauThang bigint, ngay19 bigint,
    ngay20 bigint, sauNgay20 bigint, ngayGanNhatDen19 date);
DECLARE @TheoTrangThai TABLE (
    tenBang sysname, trangThai nvarchar(100), soTuDauThang bigint, ngay19 bigint, ngay20 bigint);
DECLARE @Ngay sysname,@TrangThai sysname,@A bigint,@B bigint,@C bigint,@D bigint,@Max date,@Filter nvarchar(100);
DECLARE curNgay CURSOR LOCAL FAST_FORWARD FOR
SELECT tenBang,cotNgay,cotTrangThai FROM @TheoNgay;
OPEN curNgay;
FETCH NEXT FROM curNgay INTO @Ten,@Ngay,@TrangThai;
WHILE @@FETCH_STATUS=0
BEGIN
    IF COL_LENGTH(N'dbo.'+@Ten,@Ngay) IS NOT NULL
    BEGIN
        SET @Filter=CASE WHEN COL_LENGTH(N'dbo.'+@Ten,N'isDeleted') IS NOT NULL THEN N' WHERE isDeleted=0' ELSE N' WHERE 1=1' END;
        SET @SQL=N'SELECT @a=COUNT_BIG(CASE WHEN '+QUOTENAME(@Ngay)+N'>=@Tu AND '+QUOTENAME(@Ngay)+N'<@SauHomNay THEN 1 END),'
            +N'@b=COUNT_BIG(CASE WHEN '+QUOTENAME(@Ngay)+N'>=@HomNay AND '+QUOTENAME(@Ngay)+N'<@SauHomNay THEN 1 END),'
            +N'@c=COUNT_BIG(CASE WHEN '+QUOTENAME(@Ngay)+N'>=@Demo AND '+QUOTENAME(@Ngay)+N'<@SauDemo THEN 1 END),'
            +N'@d=COUNT_BIG(CASE WHEN '+QUOTENAME(@Ngay)+N'>=@SauDemo THEN 1 END),'
            +N'@mx=MAX(CASE WHEN '+QUOTENAME(@Ngay)+N'<@SauHomNay THEN CAST('+QUOTENAME(@Ngay)+N' AS date) END)'
            +N' FROM dbo.'+QUOTENAME(@Ten)+@Filter;
        EXEC sys.sp_executesql @SQL,
            N'@Tu date,@HomNay date,@SauHomNay date,@Demo date,@SauDemo date,@a bigint OUTPUT,@b bigint OUTPUT,@c bigint OUTPUT,@d bigint OUTPUT,@mx date OUTPUT',
            @TuNgay,@HomNay,@SauHomNay,@Demo,@SauDemo,@A OUTPUT,@B OUTPUT,@C OUTPUT,@D OUTPUT,@Max OUTPUT;
        INSERT @KetQua VALUES(@Ten,@Ngay,@A,@B,@C,@D,@Max);

        IF @TrangThai IS NOT NULL AND COL_LENGTH(N'dbo.'+@Ten,@TrangThai) IS NOT NULL
        BEGIN
            SET @SQL=N'SELECT @TableName,COALESCE(CONVERT(nvarchar(100),'+QUOTENAME(@TrangThai)+N'),N''(NULL)''),'
                +N'COUNT_BIG(CASE WHEN '+QUOTENAME(@Ngay)+N'<@SauHomNay THEN 1 END),'
                +N'COUNT_BIG(CASE WHEN '+QUOTENAME(@Ngay)+N'>=@HomNay AND '+QUOTENAME(@Ngay)+N'<@SauHomNay THEN 1 END),'
                +N'COUNT_BIG(CASE WHEN '+QUOTENAME(@Ngay)+N'>=@Demo THEN 1 END)'
                +N' FROM dbo.'+QUOTENAME(@Ten)+@Filter+N' AND '+QUOTENAME(@Ngay)+N'>=@Tu AND '+QUOTENAME(@Ngay)+N'<@SauDemo'
                +N' GROUP BY '+QUOTENAME(@TrangThai);
            INSERT @TheoTrangThai EXEC sys.sp_executesql @SQL,
                N'@TableName sysname,@Tu date,@HomNay date,@SauHomNay date,@Demo date,@SauDemo date',
                @Ten,@TuNgay,@HomNay,@SauHomNay,@Demo,@SauDemo;
        END;
    END;
    FETCH NEXT FROM curNgay INTO @Ten,@Ngay,@TrangThai;
END;
CLOSE curNgay;
DEALLOCATE curNgay;

SELECT N'03. Dữ liệu theo ngày nghiệp vụ' AS nhom,b.tenBang,b.cotNgay,
    k.soTuDauThang,k.ngay19,k.ngay20,k.sauNgay20,k.ngayGanNhatDen19
FROM @TheoNgay b LEFT JOIN @KetQua k ON k.tenBang=b.tenBang
ORDER BY b.tenBang;
SELECT N'04. Trạng thái theo phân hệ' AS nhom,*
FROM @TheoTrangThai ORDER BY tenBang,trangThai;

-- 4. Các khoa đang hoạt động: đủ phòng, bác sĩ có phạm vi cơ sở và hàng đợi 19/20?
SELECT N'05. Theo cơ sở và khoa' AS nhom,cs.tenCoSo,k.tenKhoa,
    p.soPhong,bs.soBacSi,lk.soLuot19,lk.choKham19,lk.dangKham19,lk.choCLS19,lk.soLuot20,
    lh.soHen20
FROM dbo.Khoa k
JOIN dbo.CoSo cs ON cs.id=k.maCoSo AND cs.isDeleted=0 AND cs.hoatDong=1
OUTER APPLY (SELECT COUNT(*) soPhong FROM dbo.PhongKham p
             WHERE p.maKhoa=k.id AND p.isDeleted=0 AND p.hoatDong=1)p
OUTER APPLY (SELECT COUNT(DISTINCT nv.id) soBacSi FROM dbo.NhanVienKhoa nk
             JOIN dbo.NhanVien nv ON nv.id=nk.maNhanVien AND nv.isDeleted=0 AND nv.hoatDong=1
             JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id AND nvt.isDeleted=0
             JOIN dbo.VaiTro vt ON vt.id=nvt.maVaiTro AND vt.isDeleted=0 AND vt.tenVaiTro='DOCTOR'
             WHERE nk.maKhoa=k.id AND nk.isDeleted=0 AND EXISTS
             (SELECT 1 FROM dbo.PhanQuyenCoSo pq WHERE pq.maNhanVien=nv.id AND pq.maCoSo=k.maCoSo AND pq.isDeleted=0))bs
OUTER APPLY (SELECT COUNT(CASE WHEN ngayKham=@HomNay THEN 1 END) soLuot19,
             COUNT(CASE WHEN ngayKham=@HomNay AND trangThai='CHO_KHAM' THEN 1 END) choKham19,
             COUNT(CASE WHEN ngayKham=@HomNay AND trangThai='DANG_KHAM' THEN 1 END) dangKham19,
             COUNT(CASE WHEN ngayKham=@HomNay AND trangThai='CHO_CLS' THEN 1 END) choCLS19,
             COUNT(CASE WHEN ngayKham=@Demo THEN 1 END) soLuot20
             FROM dbo.LuotKham WHERE maCoSo=k.maCoSo AND maKhoa=k.id AND isDeleted=0
             AND ngayKham IN (@HomNay,@Demo))lk
OUTER APPLY (SELECT COUNT(*) soHen20 FROM dbo.LichHen
             WHERE maCoSo=k.maCoSo AND maKhoa=k.id AND isDeleted=0
               AND thoiGianBatDau>=@Demo AND thoiGianBatDau<@SauDemo
               AND trangThai IN ('CHO_XAC_NHAN','DA_XAC_NHAN'))lh
WHERE k.isDeleted=0 AND k.hoatDong=1 ORDER BY cs.tenCoSo,k.tenKhoa;

-- 5. Chấm công: số ca đang thiếu chấm công KHÔNG tự động có nghĩa là lỗi.
--    Ngày mai không ghi nhận chấm công trước; chỉ kiểm tra lịch làm việc.
SELECT N'06. Lịch làm việc và chấm công' AS nhom,l.ngayLamViec,
    COUNT(DISTINCT l.id) AS soLich,
    COUNT(DISTINCT CASE WHEN cc.id IS NOT NULL THEN l.id END) AS lichCoChamCong,
    COUNT(DISTINCT CASE WHEN cc.id IS NULL AND l.trangThai IN ('LAM_VIEC','CHUA_DIEM_DANH','DA_DIEM_DANH') THEN l.id END) AS lichLamViecChuaCoChamCong,
    COUNT(DISTINCT CASE WHEN cc.thoiGianCheckIn IS NOT NULL AND cc.thoiGianCheckOut IS NULL THEN l.id END) AS coCheckInChuaCheckOut
FROM dbo.LichLamViec l
LEFT JOIN dbo.ChamCong cc ON cc.maLichLamViec=l.id AND cc.isDeleted=0
WHERE l.isDeleted=0 AND l.ngayLamViec BETWEEN @TuNgay AND @Demo
GROUP BY l.ngayLamViec ORDER BY l.ngayLamViec;

SELECT N'07. Kỳ lương tháng 12/2026' AS nhom,k.tenKy,k.tuNgay,k.denNgay,k.daChot,
    COUNT(b.id) AS soBangLuong
FROM dbo.KyLuong k LEFT JOIN dbo.BangLuong b ON b.maKyLuong=k.id AND b.isDeleted=0
WHERE k.isDeleted=0 AND k.thang=12 AND k.nam=2026
GROUP BY k.id,k.tenKy,k.tuNgay,k.denNgay,k.daChot;

-- 6. Kho: số lô còn hàng, còn hạn tại ngày demo và lô hết hạn còn tồn.
SELECT N'08. Tồn kho dùng được' AS nhom,k.tenKho,k.loaiKho,k.trangThai,
    COUNT(DISTINCT CASE WHEN t.soLuongTon>0 AND t.hanSuDung>=@Demo THEN t.maItem END) AS matHangConHangConHan,
    COUNT(CASE WHEN t.soLuongTon>0 AND t.hanSuDung>=@Demo THEN 1 END) AS loConHangConHan,
    COUNT(CASE WHEN t.soLuongTon>0 AND t.hanSuDung<@Demo THEN 1 END) AS loHetHanConTon
FROM dbo.Kho k LEFT JOIN dbo.TonKho t ON t.maKho=k.id AND t.isDeleted=0
WHERE k.isDeleted=0
GROUP BY k.id,k.tenKho,k.loaiKho,k.trangThai ORDER BY k.tenKho;

-- 7. Kiểm tra các liên kết cần thiết của ca mẫu/chứng từ tháng 12.
--    Ca hoàn thành không sinh hiệu/chẩn đoán là dấu hiệu nên rà, không phải mọi ca đều cần thuốc/CLS.
SELECT N'09. Lượt khám hoàn thành chưa có chẩn đoán' AS chiTieu,COUNT_BIG(*) AS soLuong
FROM dbo.LuotKham l WHERE l.isDeleted=0 AND l.trangThai='HOAN_THANH' AND l.ngayKham BETWEEN @TuNgay AND @HomNay
AND NOT EXISTS(SELECT 1 FROM dbo.ChanDoan c WHERE c.maLuotKham=l.id AND c.isDeleted=0)
UNION ALL
SELECT N'09. Lượt khám hoàn thành chưa có sinh hiệu',COUNT_BIG(*)
FROM dbo.LuotKham l WHERE l.isDeleted=0 AND l.trangThai='HOAN_THANH' AND l.ngayKham BETWEEN @TuNgay AND @HomNay
AND NOT EXISTS(SELECT 1 FROM dbo.SinhHieu s WHERE s.maLuotKham=l.id AND s.isDeleted=0)
UNION ALL
SELECT N'09. Hóa đơn chưa có chi tiết (không kể đã hủy)',COUNT_BIG(*)
FROM dbo.HoaDon h WHERE h.isDeleted=0 AND h.trangThai<>'DA_HUY' AND h.ngayLap>=@TuNgay AND h.ngayLap<@SauHomNay
AND NOT EXISTS(SELECT 1 FROM dbo.ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0)
UNION ALL
SELECT N'09. Đơn thuốc đã duyệt chưa có chi tiết',COUNT_BIG(*)
FROM dbo.DonThuoc d WHERE d.isDeleted=0 AND d.trangThai='DA_DUYET' AND d.ngayKe>=@TuNgay AND d.ngayKe<@SauHomNay
AND NOT EXISTS(SELECT 1 FROM dbo.ChiTietDonThuoc c WHERE c.maDonThuoc=d.id AND c.isDeleted=0);

-- 8. Ngày nào không có dữ liệu? Luôn hiện đủ 20 ngày (kể cả ngày không có bản ghi).
;WITH Ngay AS (
    SELECT @TuNgay AS d
    UNION ALL SELECT DATEADD(day,1,d) FROM Ngay WHERE d<@Demo
)
SELECT N'10. Mật độ dữ liệu từng ngày' AS nhom,n.d AS ngay,
    (SELECT COUNT(*) FROM dbo.LichHen x WHERE x.isDeleted=0 AND x.thoiGianBatDau>=n.d AND x.thoiGianBatDau<DATEADD(day,1,n.d)) AS lichHen,
    (SELECT COUNT(*) FROM dbo.LuotKham x WHERE x.isDeleted=0 AND x.ngayKham=n.d) AS luotKham,
    (SELECT COUNT(*) FROM dbo.ChiDinhDichVu x WHERE x.isDeleted=0 AND x.thoiGianChiDinh>=n.d AND x.thoiGianChiDinh<DATEADD(day,1,n.d)) AS chiDinh,
    (SELECT COUNT(*) FROM dbo.DonThuoc x WHERE x.isDeleted=0 AND x.ngayKe>=n.d AND x.ngayKe<DATEADD(day,1,n.d)) AS donThuoc,
    (SELECT COUNT(*) FROM dbo.HoaDon x WHERE x.isDeleted=0 AND x.ngayLap>=n.d AND x.ngayLap<DATEADD(day,1,n.d)) AS hoaDon,
    (SELECT COUNT(*) FROM dbo.PhieuThu x WHERE x.isDeleted=0 AND x.ngayThu>=n.d AND x.ngayThu<DATEADD(day,1,n.d)) AS phieuThu,
    (SELECT COUNT(*) FROM dbo.LichLamViec x WHERE x.isDeleted=0 AND x.ngayLamViec=n.d) AS lichLamViec,
    (SELECT COUNT(*) FROM dbo.LichLamViec x
     JOIN dbo.ChamCong cc ON cc.maLichLamViec=x.id AND cc.isDeleted=0
     WHERE x.isDeleted=0 AND x.ngayLamViec=n.d) AS chamCong
FROM Ngay n ORDER BY n.d OPTION(MAXRECURSION 100);

-- 9. Nhân viên hoạt động: vai trò, cơ sở, khoa, lịch ngày mai. 
--    Người quản trị không nhất thiết cần lịch hoặc khoa, nên đây là số liệu rà soát.
SELECT N'11. Gán phạm vi nhân viên' AS nhom,
    COUNT(*) AS nhanVienHoatDong,
    COUNT(CASE WHEN vt.maNhanVien IS NULL THEN 1 END) AS chuaGanVaiTro,
    COUNT(CASE WHEN cs.maNhanVien IS NULL THEN 1 END) AS chuaGanCoSo,
    COUNT(CASE WHEN k.maNhanVien IS NULL THEN 1 END) AS chuaGanKhoa,
    COUNT(CASE WHEN l.maNhanVien IS NULL THEN 1 END) AS khongCoLichDemo
FROM dbo.NhanVien n
LEFT JOIN (SELECT DISTINCT maNhanVien FROM dbo.NhanVienVaiTro WHERE isDeleted=0) vt ON vt.maNhanVien=n.id
LEFT JOIN (SELECT DISTINCT maNhanVien FROM dbo.PhanQuyenCoSo WHERE isDeleted=0) cs ON cs.maNhanVien=n.id
LEFT JOIN (SELECT DISTINCT maNhanVien FROM dbo.NhanVienKhoa WHERE isDeleted=0) k ON k.maNhanVien=n.id
LEFT JOIN (SELECT DISTINCT maNhanVien FROM dbo.LichLamViec WHERE isDeleted=0 AND ngayLamViec=@Demo) l ON l.maNhanVien=n.id
WHERE n.isDeleted=0 AND n.hoatDong=1;

-- 10. Tách loại cận lâm sàng và trạng thái thay vì chỉ đếm chung.
SELECT N'12. Chỉ định theo loại dịch vụ và trạng thái' AS nhom,d.loaiDichVu,c.trangThai,
    COUNT(CASE WHEN c.thoiGianChiDinh<@SauHomNay THEN 1 END) AS soTuDauThang,
    COUNT(CASE WHEN c.thoiGianChiDinh>=@HomNay AND c.thoiGianChiDinh<@SauHomNay THEN 1 END) AS ngay19,
    COUNT(CASE WHEN c.thoiGianChiDinh>=@Demo THEN 1 END) AS ngay20
FROM dbo.ChiDinhDichVu c
JOIN dbo.DanhMucDichVu d ON d.id=c.maDichVu AND d.isDeleted=0
WHERE c.isDeleted=0 AND c.thoiGianChiDinh>=@TuNgay AND c.thoiGianChiDinh<@SauDemo
GROUP BY d.loaiDichVu,c.trangThai ORDER BY d.loaiDichVu,c.trangThai;
