-- Incremental maintenance of labelled synthetic/test records. Never reset a database.
SET NOCOUNT ON; SET XACT_ABORT ON;
SET QUOTED_IDENTIFIER ON; SET ANSI_NULLS ON; SET ANSI_WARNINGS ON;
SET ANSI_PADDING ON; SET CONCAT_NULL_YIELDS_NULL ON; SET ARITHABORT ON; SET NUMERIC_ROUNDABORT OFF;
IF DB_NAME()<>'clinicDb_Demo' THROW 51000,'Isolated demo database required',1;
DECLARE @Today date='__AS_OF_DATE__', @Apply bit=__APPLY__,
 @Now datetime2=CAST(SYSUTCDATETIME() AT TIME ZONE 'UTC' AT TIME ZONE 'SE Asia Standard Time' AS datetime2),
 @Admin int=(SELECT id FROM NhanVien WHERE username='admin' AND isDeleted=0),
 @Cash int=(SELECT id FROM NhanVien WHERE username='lanvn' AND isDeleted=0),
 @Pharm int=(SELECT id FROM NhanVien WHERE username='baonq' AND isDeleted=0),
 @Lab int=(SELECT id FROM NhanVien WHERE username='huyhg' AND isDeleted=0),
 @Run varchar(50)=CONCAT('DEMO-COMPLETE-',CONVERT(char(8),CAST(DATEADD(hour,7,SYSUTCDATETIME()) AS date),112));
IF CAST(@Now AS date)<>@Today THROW 51000,'Regenerate the plan for the current Vietnam date',1;
IF @Admin IS NULL OR @Cash IS NULL OR @Pharm IS NULL OR @Lab IS NULL THROW 51000,'Required demo actors missing',1;
CREATE TABLE #Counts(action varchar(80),quantity int);
BEGIN TRY
BEGIN TRAN;
DECLARE @Lock int;
EXEC @Lock=sys.sp_getapplock @Resource='Demo:incremental-completion',@LockMode='Exclusive',@LockOwner='Transaction',@LockTimeout=5000;
IF @Lock<0 THROW 51000,'Cannot lock demo maintenance',1;
CREATE TABLE #Scope(id int PRIMARY KEY);
INSERT #Scope SELECT l.id FROM LuotKham l JOIN BenhNhan b ON b.id=l.maBenhNhan
WHERE l.isDeleted=0 AND b.isDeleted=0 AND l.ngayKham<=@Today
AND ((b.maBenhNhanFormat LIKE 'DEMO26-%' AND b.diaChi LIKE N'%GIẢ LẬP%')
 OR (l.lyDoKham LIKE N'Kiểm thử%' AND (b.ho LIKE N'%Test%' OR b.ten LIKE N'%Test%' OR b.ho LIKE N'%thử%' OR b.ten LIKE N'%thử%')));
IF EXISTS(SELECT 1 FROM LuotKham l WHERE l.isDeleted=0 AND l.ngayKham<=@Today
 AND l.trangThai NOT IN('HOAN_THANH','DA_HUY') AND NOT EXISTS(SELECT 1 FROM #Scope s WHERE s.id=l.id))
 THROW 51000,'Unlabelled unfinished records require factual source data; refusing synthetic completion',1;
SELECT l.id INTO #Pending FROM LuotKham l JOIN #Scope s ON s.id=l.id WHERE l.trangThai IN('CHO_KHAM','DANG_KHAM','CHO_CLS');
INSERT #Counts SELECT 'existing_visits_to_complete',COUNT(*) FROM #Pending;
IF EXISTS(SELECT 1 FROM LuotKham l JOIN #Pending p ON p.id=l.id WHERE l.emrLocked=1)
 THROW 51000,'Cannot edit locked medical records',1;
CREATE TABLE #Affected(id int PRIMARY KEY);
INSERT #Affected SELECT id FROM #Pending;
INSERT #Affected SELECT DISTINCT l.id FROM LuotKham l JOIN #Scope s ON s.id=l.id
WHERE NOT EXISTS(SELECT 1 FROM #Affected a WHERE a.id=l.id) AND
 (EXISTS(SELECT 1 FROM ChiDinhDichVu c WHERE c.maLuotKham=l.id AND c.isDeleted=0 AND c.trangThai NOT IN('DA_DUYET_KET_QUA','DA_HUY'))
 OR EXISTS(SELECT 1 FROM DonThuoc d WHERE d.maLuotKham=l.id AND d.isDeleted=0 AND d.trangThai NOT IN('DA_XUAT_HET','DA_HUY')));

-- Restore the registration price snapshot in billing, using its exact preserved payer amounts.
IF EXISTS(SELECT 1 FROM HoaDon h JOIN #Scope s ON s.id=h.maLuotKham
 WHERE h.isDeleted=0 AND h.trangThai<>'DA_HUY' AND h.tongTien>0
 AND NOT EXISTS(SELECT 1 FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0)
 AND NOT EXISTS(SELECT 1 FROM DangKyKhamGia g WHERE g.maLuotKham=h.maLuotKham
   AND g.soLuong*g.donGia>=h.soTienBaoHiemChiTra+h.soTienGiamGia AND (SELECT COUNT(*) FROM DangKyKhamGia g2 WHERE g2.maLuotKham=h.maLuotKham)=1))
 THROW 51000,'Empty invoice cannot be reconstructed exactly from its registration snapshot',1;
INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,doiTuongThanhToan,giaBHYT,tyLeHuong,soTienBHYT,soTienMienGiam,soTienBenhNhan,createdAt,createdBy)
SELECT h.id,'DICH_VU_KHAM',g.maDichVu,g.tenDichVu,g.soLuong,g.donGia,l.doiTuongKham,
 CASE WHEN h.soTienBaoHiemChiTra>0 THEN d.giaBHYT ELSE 0 END,
 CASE WHEN h.tongTien>0 THEN ROUND(100*h.soTienBaoHiemChiTra/h.tongTien,0) ELSE 0 END,
 h.soTienBaoHiemChiTra,h.soTienGiamGia,g.soLuong*g.donGia-h.soTienBaoHiemChiTra-h.soTienGiamGia,@Now,@Admin
FROM HoaDon h JOIN #Scope s ON s.id=h.maLuotKham JOIN LuotKham l ON l.id=h.maLuotKham
JOIN DangKyKhamGia g ON g.maLuotKham=l.id JOIN DanhMucDichVu d ON d.id=g.maDichVu WHERE h.isDeleted=0 AND h.tongTien>0
AND NOT EXISTS(SELECT 1 FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0);
INSERT #Counts VALUES('empty_invoices_repaired',@@ROWCOUNT);

-- Add 15 complete, explicitly synthetic encounters on dates with no encounters at all.
-- Existing days, patients, catalogues, accounts and schedules are retained.
CREATE TABLE #New(id int PRIMARY KEY);
DECLARE @Date date=(SELECT DATEADD(day,1,MAX(ngayKham)) FROM LuotKham WHERE isDeleted=0 AND ngayKham<=@Today),
 @I int,@Kind int,@Patient int,@Doctor int,@Dept int,@Room int,@Facility int,@Service int,@Drug int,
 @Visit int,@Appointment int,@Order int,@Rx int,@Invoice int,@At datetime2,@End datetime2,
 @Price decimal(18,2),@Qty decimal(18,4),@Insurance bit,@Rate int,@Total decimal(18,2),@Due decimal(18,2),
 @Retail int=(SELECT TOP 1 id FROM Kho WHERE isDeleted=0 AND trangThai='HOAT_DONG' AND loaiKho IN('KHO_LE','KHO_TONG') ORDER BY CASE WHEN loaiKho='KHO_LE' THEN 0 ELSE 1 END,id);
IF @Date IS NULL OR @Date<DATEADD(day,-31,@Today) THROW 51000,'Unexpected demo date gap; review required',1;
WHILE @Date<=@Today
BEGIN
 IF NOT EXISTS(SELECT 1 FROM LuotKham WHERE ngayKham=@Date AND isDeleted=0)
 BEGIN
  SET @I=1;
  WHILE @I<=15
  BEGIN
   SET @Kind=@I%2; SET @Doctor=CASE WHEN @Kind=0 THEN 2 ELSE 4 END;
   SET @Service=CASE WHEN @Kind=0 THEN 2 ELSE 1 END; SET @Drug=CASE WHEN @Kind=0 THEN 3 ELSE 12 END;
   SET @Patient=NULL; SET @Dept=NULL; SET @Room=NULL; SET @Facility=NULL;
   SELECT TOP 1 @Dept=k.maKhoa,@Room=p.id,@Facility=d.maCoSo FROM NhanVienKhoa k
   JOIN Khoa d ON d.id=k.maKhoa AND d.isDeleted=0 AND d.hoatDong=1
   JOIN PhongKham p ON p.maKhoa=d.id AND p.isDeleted=0 AND p.hoatDong=1
   JOIN NhanVien n ON n.id=k.maNhanVien AND n.isDeleted=0 AND n.hoatDong=1
   WHERE k.maNhanVien=@Doctor AND k.isDeleted=0 AND (n.ngayVaoLam IS NULL OR n.ngayVaoLam<=@Date)
   AND (n.ngayNghiViec IS NULL OR n.ngayNghiViec>@Date) ORDER BY p.id;
   ;WITH patients AS(SELECT DISTINCT l.maBenhNhan FROM LuotKham l JOIN BenhNhan b ON b.id=l.maBenhNhan
    WHERE l.isDeleted=0 AND l.trangThai='HOAN_THANH' AND l.maBacSi=@Doctor AND l.ngayKham<'20261220'
    AND b.maBenhNhanFormat LIKE 'DEMO26-%' AND b.diaChi LIKE N'%GIẢ LẬP%' AND b.isDeleted=0),
   numbered AS(SELECT maBenhNhan,ROW_NUMBER() OVER(ORDER BY maBenhNhan) rn FROM patients)
   SELECT @Patient=maBenhNhan FROM numbered WHERE rn=1+((DATEDIFF(day,'20261201',@Date)*15+@I)%150);
   IF @Patient IS NULL OR @Dept IS NULL OR @Room IS NULL OR @Retail IS NULL THROW 51000,'Incomplete current demo mapping',1;
   SET @At=DATEADD(minute,480+(@I-1)*20,CAST(@Date AS datetime2)); SET @End=DATEADD(minute,100,@At);
   IF @End>@Now THROW 51000,'Cannot create future clinical completions; rerun after the planned time',1;
   SET @Insurance=0; SET @Rate=0;
   SELECT TOP 1 @Insurance=1,@Rate=mucHuong FROM BaoHiem WHERE maBenhNhan=@Patient AND isDeleted=0
    AND ngayBatDau<=@Date AND ngayHetHan>=@Date ORDER BY ngayHetHan DESC,id;
   SET @Appointment=NULL;
   IF @I%2=0
   BEGIN
    INSERT LichHen(maBenhNhan,maBacSi,maCoSo,maKhoa,thoiGianBatDau,thoiGianKetThuc,trangThai,lyDo,nguonDat,createdAt,createdBy)
    VALUES(@Patient,@Doctor,@Facility,@Dept,@At,DATEADD(minute,20,@At),'HOAN_THANH',N'GIẢ LẬP — bổ sung ngày thiếu dữ liệu','TRUC_TIEP',DATEADD(day,-1,@At),@Admin);
    SET @Appointment=SCOPE_IDENTITY();
   END;
   INSERT LuotKham(maBenhNhan,maBacSi,maLichHen,maCoSo,maKhoa,maPhongKham,hinhThucDieuTri,trangThai,soThuTu,soThuTuDisplay,ngayKham,
    thoiGianTiepNhan,thoiGianBatDauKham,thoiGianKetThucKham,lyDoKham,doiTuongKham,maDichVuKham,quaTrinhBenhLy,khamToanThan,khamBoPhan,tomTatBenhAn,huongDieuTri,loiDanBacSi,ketQuaDieuTri,huongXuTri,createdAt,createdBy)
   VALUES(@Patient,@Doctor,@Appointment,@Facility,@Dept,@Room,'NGOAI_TRU','HOAN_THANH',@I,CONCAT('BF',CONVERT(char(8),@Date,112),'-',@I),@Date,
    @At,DATEADD(minute,10,@At),@End,N'Khám kiểm thử — DỮ LIỆU GIẢ LẬP',CASE WHEN @Insurance=1 THEN 'BHYT' ELSE 'THU_PHI' END,@Service,
    N'GIẢ LẬP: bổ sung hồ sơ để kiểm thử phần mềm.',N'GIẢ LẬP: tỉnh, tiếp xúc tốt.',N'GIẢ LẬP: nội dung khám mẫu.',
    N'Hoàn tất lượt khám giả lập, không có giá trị điều trị.',N'Theo dõi trong kịch bản giả lập.',N'Dữ liệu kiểm thử; không dùng làm chỉ định điều trị.','DO_GIAM','CHO_VE_TOA',@Now,@Admin);
   SET @Visit=SCOPE_IDENTITY(); INSERT #New VALUES(@Visit); INSERT #Scope VALUES(@Visit); INSERT #Affected VALUES(@Visit);
   INSERT DangKyKhamGia(maLuotKham,maDichVu,tenDichVu,soLuong,donGia,createdAt,createdBy)
   SELECT @Visit,id,tenDichVu,1,donGia,@Now,@Admin FROM DanhMucDichVu WHERE id=@Service AND isDeleted=0;
   INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo,ngayLap,trangThai,ghiChu,createdAt,createdBy)
   VALUES(CONCAT('BF-HD-',CONVERT(char(8),@Date,112),'-',@I),@Visit,@Patient,@Facility,@At,'CHO_THANH_TOAN',N'GIẢ LẬP — bổ sung ngày thiếu dữ liệu',@Now,@Admin);
   SET @Invoice=SCOPE_IDENTITY();
   INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,doiTuongThanhToan,giaBHYT,tyLeHuong,soTienBHYT,soTienBenhNhan,createdAt,createdBy)
   SELECT @Invoice,'DICH_VU_KHAM',id,tenDichVu,1,donGia,CASE WHEN @Insurance=1 THEN N'BHYT' ELSE N'THU_PHI' END,giaBHYT,@Rate,
    ROUND(CASE WHEN giaBHYT<donGia THEN giaBHYT ELSE donGia END*@Rate/100.0,0),
    donGia-ROUND(CASE WHEN giaBHYT<donGia THEN giaBHYT ELSE donGia END*@Rate/100.0,0),@Now,@Admin FROM DanhMucDichVu WHERE id=@Service;
   IF @I%5<3
   BEGIN
    SET @Service=CASE WHEN @I%2=0 THEN 14 ELSE 15 END;
    INSERT ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,maPhongThucHien,soLuong,donGia,trangThai,thoiGianChiDinh,maPhieuChiDinh,soBarcode,ghiChuChiDinh,createdAt,createdBy)
    SELECT @Visit,id,@Doctor,24,1,donGia,'DA_CHI_DINH',DATEADD(minute,20,@At),CONCAT('BF-CD-',@Visit),CONCAT('BF',@Visit),N'GIẢ LẬP — bổ sung ngày thiếu dữ liệu',@Now,@Admin FROM DanhMucDichVu WHERE id=@Service;
    SET @Order=SCOPE_IDENTITY();
    INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,doiTuongThanhToan,giaBHYT,tyLeHuong,soTienBHYT,soTienBenhNhan,createdAt,createdBy)
    SELECT @Invoice,'DICH_VU_CLS',@Order,tenDichVu,1,donGia,CASE WHEN @Insurance=1 THEN N'BHYT' ELSE N'THU_PHI' END,giaBHYT,@Rate,
     ROUND(CASE WHEN giaBHYT<donGia THEN giaBHYT ELSE donGia END*@Rate/100.0,0),donGia-ROUND(CASE WHEN giaBHYT<donGia THEN giaBHYT ELSE donGia END*@Rate/100.0,0),@Now,@Admin FROM DanhMucDichVu WHERE id=@Service;
   END;
   IF @I%4<>0
   BEGIN
    SET @Qty=CASE WHEN @Kind=1 THEN 3 ELSE 10 END; SELECT @Price=giaBanMacDinh FROM Item WHERE id=@Drug AND isDeleted=0;
    INSERT DonThuoc(maLuotKham,maBacSi,maCoSo,maKhoXuat,ngayKe,trangThai,ghiChu,loiDanDonThuoc,createdAt,createdBy)
    VALUES(@Visit,@Doctor,@Facility,@Retail,DATEADD(minute,90,@At),'DA_DUYET',N'GIẢ LẬP — đơn kiểm thử',N'Không sử dụng đơn mẫu để điều trị.',@Now,@Admin);
    SET @Rx=SCOPE_IDENTITY();
    INSERT ChiTietDonThuoc(maDonThuoc,maItem,soLuongKe,soLuongDaXuat,lieuDung,tanSuat,soNgay,huongDan,donGiaKe,duongDung,createdAt,createdBy)
    VALUES(@Rx,@Drug,@Qty,0,N'Liều dùng minh họa',N'Không áp dụng điều trị',3,N'Dữ liệu giả lập',@Price,N'Uống',@Now,@Admin);
    INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,doiTuongThanhToan,soTienBenhNhan,createdAt,createdBy)
    VALUES(@Invoice,'DON_THUOC',@Rx,N'Đơn thuốc GIẢ LẬP',1,@Qty*@Price,N'THU_PHI',@Qty*@Price,@Now,@Admin);
   END;
   SET @I+=1;
  END;
 END;
 SET @Date=DATEADD(day,1,@Date);
END;
INSERT #Counts SELECT 'new_outpatient_visits',COUNT(*) FROM #New;

-- Accept outstanding synthetic inpatient referrals into separate receiving encounters.
DECLARE @Source int,@Target int;
DECLARE referral_cursor CURSOR LOCAL FAST_FORWARD FOR
 SELECT t.maLuotKhamNguon,t.maKhoaDich,l.maBenhNhan,l.maCoSo,l.maBacSi,l.maPhongKham
 FROM TiepNhanDieuTri t JOIN LuotKham l ON l.id=t.maLuotKhamNguon JOIN #Scope s ON s.id=l.id
 WHERE t.trangThai='CHO_TIEP_NHAN' ORDER BY t.maLuotKhamNguon;
OPEN referral_cursor; FETCH NEXT FROM referral_cursor INTO @Source,@Dept,@Patient,@Facility,@Doctor,@Room;
WHILE @@FETCH_STATUS=0
BEGIN
 INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,maPhongKham,hinhThucDieuTri,trangThai,ngayKham,thoiGianTiepNhan,thoiGianBatDauKham,lyDoKham,doiTuongKham,createdAt,createdBy)
 VALUES(@Patient,@Doctor,@Facility,@Dept,@Room,'NOI_TRU','DANG_KHAM',@Today,DATEADD(minute,-8,@Now),DATEADD(minute,-7,@Now),N'GIẢ LẬP — hoàn tất tiếp nhận điều trị còn chờ','THU_PHI',@Now,@Admin);
 SET @Target=SCOPE_IDENTITY(); INSERT #Pending VALUES(@Target); INSERT #Scope VALUES(@Target); INSERT #Affected VALUES(@Target);
 UPDATE TiepNhanDieuTri SET trangThai='DA_TIEP_NHAN',tiepNhanLuc=DATEADD(minute,-8,@Now),tiepNhanBoi=@Admin,maLuotKhamDich=@Target WHERE maLuotKhamNguon=@Source;
 FETCH NEXT FROM referral_cursor INTO @Source,@Dept,@Patient,@Facility,@Doctor,@Room;
END;
CLOSE referral_cursor; DEALLOCATE referral_cursor;
INSERT #Counts SELECT 'new_inpatient_intakes',COUNT(*)-(SELECT quantity FROM #Counts WHERE action='existing_visits_to_complete') FROM #Pending;

-- Fill missing clinical fields only on pending/new encounters, retaining existing findings.
INSERT SinhHieu(maLuotKham,mach,nhietDo,huyetApTamThu,huyetApTamTruong,nhipTho,canNang,chieuCao,spo2,createdAt,createdBy)
SELECT l.id,COALESCE(old.mach,76),COALESCE(old.nhietDo,36.7),COALESCE(old.huyetApTamThu,120),COALESCE(old.huyetApTamTruong,70),
 COALESCE(old.nhipTho,18),COALESCE(old.canNang,58),COALESCE(old.chieuCao,162),COALESCE(old.spo2,98),@Now,@Admin
FROM LuotKham l JOIN #Affected a ON a.id=l.id
OUTER APPLY(SELECT TOP 1 s.* FROM SinhHieu s JOIN LuotKham prev ON prev.id=s.maLuotKham
 WHERE prev.maBenhNhan=l.maBenhNhan AND prev.maKhoa=l.maKhoa AND prev.id<>l.id AND prev.isDeleted=0 AND s.isDeleted=0 ORDER BY prev.ngayKham DESC,s.id DESC) old
WHERE NOT EXISTS(SELECT 1 FROM SinhHieu s WHERE s.maLuotKham=l.id AND s.isDeleted=0);
INSERT #Counts VALUES('vital_records_added',@@ROWCOUNT);
INSERT ChanDoan(maLuotKham,maICD,chanDoanText,laChinh,loaiChanDoan,createdAt,createdBy)
SELECT l.id,NULL,N'GIẢ LẬP — hồ sơ kiểm thử hoàn tất lượt khám; không có giá trị chẩn đoán.',1,'XAC_DINH',@Now,@Admin
FROM LuotKham l JOIN #Affected a ON a.id=l.id WHERE NOT EXISTS(SELECT 1 FROM ChanDoan c WHERE c.maLuotKham=l.id AND c.isDeleted=0 AND c.laChinh=1);
INSERT #Counts VALUES('primary_diagnoses_added',@@ROWCOUNT);

-- Finalize outstanding tests, preserving all supplied results and detail rows.
SELECT c.id INTO #Orders FROM ChiDinhDichVu c JOIN #Scope s ON s.id=c.maLuotKham
WHERE c.isDeleted=0 AND (c.trangThai NOT IN('DA_DUYET_KET_QUA','DA_HUY') OR
 (c.trangThai='DA_DUYET_KET_QUA' AND (NULLIF(c.ketQua,N'') IS NULL OR NULLIF(c.ketLuan,N'') IS NULL OR c.thoiGianThucHien IS NULL OR c.thoiGianTraKetQua IS NULL)));
IF EXISTS(SELECT 1 FROM #Orders o JOIN ChiDinhDichVu c ON c.id=o.id JOIN LuotKham l ON l.id=c.maLuotKham WHERE l.emrLocked=1)
 THROW 51000,'Pending tests belong to locked records',1;
UPDATE c SET trangThai='DA_DUYET_KET_QUA',ketQua=COALESCE(NULLIF(c.ketQua,N''),N'GIẢ LẬP — kết quả kiểm thử phần mềm.'),
 ketLuan=COALESCE(NULLIF(c.ketLuan,N''),N'GIẢ LẬP — không có giá trị chẩn đoán.'),bacSiThucHien=COALESCE(c.bacSiThucHien,@Lab),
 thoiGianThucHien=COALESCE(c.thoiGianThucHien,DATEADD(minute,30,c.thoiGianChiDinh)),
 thoiGianTraKetQua=COALESCE(c.thoiGianTraKetQua,DATEADD(minute,60,c.thoiGianChiDinh)),
 thoiGianBatDauLayMau=CASE WHEN d.loaiDichVu='XET_NGHIEM' THEN COALESCE(c.thoiGianBatDauLayMau,DATEADD(minute,10,c.thoiGianChiDinh)) ELSE c.thoiGianBatDauLayMau END,
 thoiGianKetThucLayMau=CASE WHEN d.loaiDichVu='XET_NGHIEM' THEN COALESCE(c.thoiGianKetThucLayMau,DATEADD(minute,15,c.thoiGianChiDinh)) ELSE c.thoiGianKetThucLayMau END,
 nguoiLayMau=CASE WHEN d.loaiDichVu='XET_NGHIEM' THEN COALESCE(c.nguoiLayMau,@Lab) ELSE c.nguoiLayMau END,
 noiLayMau=CASE WHEN d.loaiDichVu='XET_NGHIEM' THEN COALESCE(NULLIF(c.noiLayMau,N''),N'Phòng lấy mẫu demo') ELSE c.noiLayMau END,
 updatedAt=@Now,updatedBy=@Admin,version=c.version+1
FROM ChiDinhDichVu c JOIN #Orders o ON o.id=c.id JOIN DanhMucDichVu d ON d.id=c.maDichVu;
INSERT #Counts VALUES('orders_completed',@@ROWCOUNT);
INSERT ChiTietKetQuaXetNghiem(maChiDinhDichVu,tenChiSo,giaTri,donViDo,khoangThamChieu,danhGia,createdAt,createdBy)
SELECT c.id,N'Kết quả kiểm thử',N'GIẢ LẬP',NULL,NULL,N'GIẢ LẬP — kiểm thử',@Now,@Admin
FROM ChiDinhDichVu c JOIN #Orders o ON o.id=c.id JOIN DanhMucDichVu d ON d.id=c.maDichVu
WHERE d.loaiDichVu='XET_NGHIEM' AND NOT EXISTS(SELECT 1 FROM ChiTietKetQuaXetNghiem k WHERE k.maChiDinhDichVu=c.id AND k.isDeleted=0);
INSERT #Counts VALUES('lab_detail_sets_added',@@ROWCOUNT);

-- Recompute derived running balances from unchanged quantities and timestamps.
-- This repairs the existing UTC/local ordering problem without changing stock or source documents.
;WITH running AS(SELECT id,soLuongThayDoi,SUM(soLuongThayDoi) OVER(PARTITION BY maTonKho ORDER BY thoiGian,id ROWS UNBOUNDED PRECEDING) balance FROM InventoryTransaction)
UPDATE i SET tonTruocKhiThayDoi=r.balance-r.soLuongThayDoi,tonSauKhiThayDoi=r.balance,updatedAt=@Now,updatedBy=@Admin,version=i.version+1
FROM InventoryTransaction i JOIN running r ON r.id=i.id
WHERE i.tonTruocKhiThayDoi<>r.balance-r.soLuongThayDoi OR i.tonSauKhiThayDoi<>r.balance;
INSERT #Counts VALUES('derived_inventory_balances_repaired',@@ROWCOUNT);

-- Post each missing investigation consumption once, using the preserved bill of materials.
DECLARE @Cfg int,@CfgVersion bigint,@Stage varchar(32),@Wh int,@Stock int,@Item int,@Before decimal(18,4),@Cost decimal(18,2),
 @Consume bigint,@Line bigint,@Unit nvarchar(50),@Basis varchar(32),@Executed datetime2=DATEADD(minute,-3,@Now),@OrderQty decimal(18,4);
DECLARE consumption_cursor CURSOR LOCAL FAST_FORWARD FOR
 SELECT c.id,c.maDichVu,l.maCoSo,c.soLuong FROM ChiDinhDichVu c JOIN LuotKham l ON l.id=c.maLuotKham JOIN #Scope s ON s.id=l.id
 WHERE c.isDeleted=0 AND c.trangThai='DA_DUYET_KET_QUA'
 AND NOT EXISTS(SELECT 1 FROM TuTrucTieuHao t WHERE t.maChiDinhDichVu=c.id) ORDER BY c.id;
OPEN consumption_cursor; FETCH NEXT FROM consumption_cursor INTO @Order,@Service,@Facility,@OrderQty;
WHILE @@FETCH_STATUS=0
BEGIN
 SET @Cfg=NULL;
 SELECT @Cfg=id,@CfgVersion=version,@Stage=stage,@Dept=maKhoa,@Wh=maKho FROM DichVuVatTuHaoPhi WHERE maDichVu=@Service AND maCoSo=@Facility;
 IF @Cfg IS NOT NULL
 BEGIN
  IF @Stage<>'RESULT' OR EXISTS(SELECT 1 FROM DichVuVatTuHaoPhiDong WHERE maCauHinh=@Cfg AND basis<>'PER_EXECUTION') THROW 51000,'Unsupported consumption rule',1;
  INSERT TuTrucTieuHao(maChiDinhDichVu,operationKey,maDichVu,maCoSo,maKhoa,configVersion,triggerStage,trangThai,executedAt,createdBy,reason)
  VALUES(@Order,NEWID(),@Service,@Facility,@Dept,@CfgVersion,@Stage,'POSTED',@Executed,@Admin,N'GIẢ LẬP — bổ sung tiêu hao theo định mức hiện có');
  SET @Consume=SCOPE_IDENTITY();
  DECLARE material_cursor CURSOR LOCAL FAST_FORWARD FOR SELECT maItem,soLuongDinhMuc*@OrderQty,donVi,basis FROM DichVuVatTuHaoPhiDong WHERE maCauHinh=@Cfg ORDER BY id;
  OPEN material_cursor; FETCH NEXT FROM material_cursor INTO @Item,@Qty,@Unit,@Basis;
  WHILE @@FETCH_STATUS=0
  BEGIN
   SET @Stock=NULL;
   SELECT TOP 1 @Stock=id,@Before=soLuongTon,@Cost=giaNhap FROM TonKho WITH(UPDLOCK,HOLDLOCK)
    WHERE maKho=@Wh AND maItem=@Item AND isDeleted=0 AND soLuongTon>=@Qty AND hanSuDung>=@Today AND createdAt<=@Executed ORDER BY hanSuDung,createdAt,id;
   IF @Stock IS NULL THROW 51000,'Insufficient eligible inventory for consumption',1;
   INSERT TuTrucTieuHaoDong(maTieuHao,maKho,maItem,soLuongDinhMuc,soLuongThucTe,donVi,basis,trangThai) VALUES(@Consume,@Wh,@Item,@Qty,@Qty,@Unit,@Basis,'POSTED');
   SET @Line=SCOPE_IDENTITY();
   INSERT TuTrucTieuHaoLo(maDong,maTonKho,soLuong,donGia) VALUES(@Line,@Stock,@Qty,@Cost);
   UPDATE TonKho SET soLuongTon=soLuongTon-@Qty,version=version+1,updatedAt=@Now,updatedBy=@Admin WHERE id=@Stock;
   INSERT InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt,createdBy)
   VALUES(@Wh,@Item,@Stock,'XUAT_THU_THUAT',-@Qty,@Before,@Before-@Qty,@Executed,CONCAT('TH:',@Consume),@Now,@Admin);
   INSERT TuTrucNhuCauBu(maTieuHaoDong,maCoSo,maKhoa,maKho,maItem,soLuongCoTheBu,createdAt) VALUES(@Line,@Facility,@Dept,@Wh,@Item,@Qty,@Now);
   FETCH NEXT FROM material_cursor INTO @Item,@Qty,@Unit,@Basis;
  END;
  CLOSE material_cursor; DEALLOCATE material_cursor;
 END;
 FETCH NEXT FROM consumption_cursor INTO @Order,@Service,@Facility,@OrderQty;
END;
CLOSE consumption_cursor; DEALLOCATE consumption_cursor;

-- Reconcile affected invoices and create immutable receipts for their remaining demo balances.
UPDATE h SET tongTien=x.total,soTienBaoHiemChiTra=x.insurance,soTienBenhNhanChiTra=x.patient,
 updatedAt=@Now,updatedBy=@Admin,version=h.version+1
FROM HoaDon h JOIN #Affected a ON a.id=h.maLuotKham
CROSS APPLY(SELECT SUM(soLuong*donGia) total,SUM(soTienBHYT) insurance,SUM(soTienBenhNhan) patient FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0) x
WHERE h.isDeleted=0 AND x.total IS NOT NULL AND (h.tongTien<>x.total OR h.soTienBaoHiemChiTra<>x.insurance OR h.soTienBenhNhanChiTra<>x.patient);
INSERT PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu,ghiChu,soThu,loaiPhieu,daChotSo,requestId,createdAt,createdBy)
SELECT h.id,h.soTienBenhNhanChiTra-h.daThanhToan,DATEADD(minute,-2,@Now),'TIEN_MAT',@Cash,
 N'GIẢ LẬP — hoàn tất thanh toán lượt khám theo yêu cầu',CONCAT('BF-PT-',h.id),N'Viện phí',0,NEWID(),@Now,@Admin
FROM HoaDon h JOIN #Affected a ON a.id=h.maLuotKham WHERE h.isDeleted=0 AND h.trangThai<>'DA_HUY' AND h.soTienBenhNhanChiTra>h.daThanhToan;
INSERT #Counts VALUES('receipts_added',@@ROWCOUNT);
UPDATE h SET daThanhToan=p.paid-r.refund,soTienHoanTra=r.refund,
 trangThai=CASE WHEN p.paid-r.refund>=h.soTienBenhNhanChiTra THEN 'DA_THANH_TOAN' WHEN p.paid-r.refund>0 THEN 'THANH_TOAN_MOT_PHAN' ELSE 'CHO_THANH_TOAN' END,
 updatedAt=@Now,updatedBy=@Admin,version=h.version+1
FROM HoaDon h JOIN #Affected a ON a.id=h.maLuotKham
OUTER APPLY(SELECT ISNULL(SUM(soTien),0) paid FROM PhieuThu WHERE maHoaDon=h.id AND isDeleted=0) p
OUTER APPLY(SELECT ISNULL(SUM(soTien),0) refund FROM PhieuHoanTra WHERE maHoaDon=h.id AND isDeleted=0) r
WHERE h.isDeleted=0 AND h.trangThai<>'DA_HUY' AND (h.daThanhToan<>p.paid-r.refund OR h.trangThai<>'DA_THANH_TOAN');
UPDATE d SET soTienNo=h.soTienBenhNhanChiTra,soTienDaTra=h.daThanhToan,trangThai='DA_TAT_TOAN',updatedAt=@Now,updatedBy=@Admin,version=d.version+1
FROM CongNoBenhNhan d JOIN HoaDon h ON h.id=d.maHoaDon JOIN #Affected a ON a.id=h.maLuotKham
WHERE d.isDeleted=0 AND h.daThanhToan>=h.soTienBenhNhanChiTra AND (d.soTienDaTra<>h.daThanhToan OR d.trangThai<>'DA_TAT_TOAN');

-- Dispense the remaining quantities with lot-level traceability and a matching stock ledger.
DECLARE @Px int,@RxLine int,@Remaining decimal(18,4),@Take decimal(18,4),@Dispensed int=0;
DECLARE rx_cursor CURSOR LOCAL FAST_FORWARD FOR
 SELECT d.id,d.maKhoXuat FROM DonThuoc d JOIN #Scope s ON s.id=d.maLuotKham WHERE d.isDeleted=0 AND d.trangThai NOT IN('DA_XUAT_HET','DA_HUY') ORDER BY d.id;
OPEN rx_cursor; FETCH NEXT FROM rx_cursor INTO @Rx,@Wh;
WHILE @@FETCH_STATUS=0
BEGIN
 IF NOT EXISTS(SELECT 1 FROM ChiTietDonThuoc WHERE maDonThuoc=@Rx AND isDeleted=0) THROW 51000,'Cannot dispense an empty prescription',1;
 IF NOT EXISTS(SELECT 1 FROM DonThuoc d JOIN HoaDon h ON h.maLuotKham=d.maLuotKham AND h.isDeleted=0 WHERE d.id=@Rx AND h.trangThai='DA_THANH_TOAN') THROW 51000,'Prescription invoice is not settled',1;
 INSERT PhieuXuatKho(soPhieuXuat,maKhoXuat,loaiXuat,maDonThuoc,ngayXuat,tongTien,trangThaiNoiBo,ghiChu,createdAt,createdBy)
 SELECT CONCAT('BF-PX-',@Rx),@Wh,'XUAT_DON',@Rx,DATEADD(minute,-1,@Now),SUM((soLuongKe-soLuongDaXuat)*donGiaKe),'DA_XUAT',N'GIẢ LẬP — hoàn tất cấp phát đơn',@Now,@Admin FROM ChiTietDonThuoc WHERE maDonThuoc=@Rx AND isDeleted=0;
 SET @Px=SCOPE_IDENTITY();
 DECLARE rx_line_cursor CURSOR LOCAL FAST_FORWARD FOR SELECT id,maItem,soLuongKe-soLuongDaXuat,donGiaKe FROM ChiTietDonThuoc WHERE maDonThuoc=@Rx AND isDeleted=0 AND soLuongKe>soLuongDaXuat ORDER BY id;
 OPEN rx_line_cursor; FETCH NEXT FROM rx_line_cursor INTO @RxLine,@Item,@Remaining,@Price;
 WHILE @@FETCH_STATUS=0
 BEGIN
  WHILE @Remaining>0
  BEGIN
   SET @Stock=NULL;
   SELECT TOP 1 @Stock=id,@Before=soLuongTon FROM TonKho WITH(UPDLOCK,HOLDLOCK) WHERE maKho=@Wh AND maItem=@Item AND isDeleted=0 AND soLuongTon>0 AND hanSuDung>=@Today AND createdAt<=@Now ORDER BY hanSuDung,createdAt,id;
   IF @Stock IS NULL THROW 51000,'Insufficient eligible stock for dispensing',1;
   SET @Take=CASE WHEN @Before<@Remaining THEN @Before ELSE @Remaining END;
   INSERT ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdAt,createdBy) VALUES(@Px,@Item,@Stock,@Take,@Price,@Now,@Admin);
   UPDATE TonKho SET soLuongTon=soLuongTon-@Take,version=version+1,updatedAt=@Now,updatedBy=@Admin WHERE id=@Stock;
   INSERT InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt,createdBy)
   VALUES(@Wh,@Item,@Stock,'XUAT_DON',-@Take,@Before,@Before-@Take,DATEADD(minute,-1,@Now),CONCAT('PX:',@Px),@Now,@Admin);
   SET @Remaining-=@Take;
  END;
  UPDATE ChiTietDonThuoc SET soLuongDaXuat=soLuongKe,version=version+1,updatedAt=@Now,updatedBy=@Admin WHERE id=@RxLine;
  FETCH NEXT FROM rx_line_cursor INTO @RxLine,@Item,@Remaining,@Price;
 END;
 CLOSE rx_line_cursor; DEALLOCATE rx_line_cursor;
 UPDATE DonThuoc SET trangThai='DA_XUAT_HET',ngayCapThuoc=DATEADD(minute,-1,@Now),maNguoiCapThuoc=@Pharm,version=version+1,updatedAt=@Now,updatedBy=@Admin WHERE id=@Rx;
 SET @Dispensed+=1;
 FETCH NEXT FROM rx_cursor INTO @Rx,@Wh;
END;
CLOSE rx_cursor; DEALLOCATE rx_cursor;
INSERT #Counts VALUES('prescriptions_dispensed',@Dispensed);

UPDATE l SET trangThai='HOAN_THANH',thoiGianBatDauKham=COALESCE(l.thoiGianBatDauKham,DATEADD(minute,10,l.thoiGianTiepNhan)),
 thoiGianKetThucKham=CASE WHEN EXISTS(SELECT 1 FROM TiepNhanDieuTri t WHERE t.maLuotKhamNguon=l.id AND t.maLuotKhamDich IN(SELECT id FROM #Pending)) THEN DATEADD(minute,-9,@Now) ELSE DATEADD(second,-30,@Now) END,
 quaTrinhBenhLy=COALESCE(NULLIF(l.quaTrinhBenhLy,N''),N'GIẢ LẬP — hoàn thiện hồ sơ kiểm thử.'),
 khamToanThan=COALESCE(NULLIF(l.khamToanThan,N''),N'GIẢ LẬP — nội dung khám mẫu.'),khamBoPhan=COALESCE(NULLIF(l.khamBoPhan,N''),N'GIẢ LẬP — nội dung khám mẫu.'),
 tomTatBenhAn=COALESCE(NULLIF(l.tomTatBenhAn,N''),N'GIẢ LẬP — đã hoàn tất luồng khám và đối chiếu kết quả.'),
 huongDieuTri=COALESCE(NULLIF(l.huongDieuTri,N''),N'Theo dõi trong kịch bản giả lập.'),loiDanBacSi=COALESCE(NULLIF(l.loiDanBacSi,N''),N'Dữ liệu kiểm thử, không dùng làm chỉ định điều trị.'),
 ketQuaDieuTri=COALESCE(NULLIF(l.ketQuaDieuTri,''),'DO_GIAM'),huongXuTri=COALESCE(NULLIF(l.huongXuTri,''),'CHO_VE_TOA'),
 updatedAt=@Now,updatedBy=@Admin,version=l.version+1
FROM LuotKham l JOIN #Pending p ON p.id=l.id;
INSERT #Counts VALUES('visits_completed',@@ROWCOUNT);
UPDATE b SET dangSuDung=0,updatedAt=@Now,updatedBy=@Admin FROM PhanGiuongNoiTru b JOIN #Pending p ON p.id=b.maLuotKham WHERE b.dangSuDung=1;
INSERT #Counts VALUES('beds_released',@@ROWCOUNT);
UPDATE h SET trangThai='HOAN_THANH',updatedAt=@Now,updatedBy=@Admin,version=h.version+1 FROM LichHen h
WHERE h.isDeleted=0 AND h.trangThai NOT IN('HOAN_THANH','DA_HUY') AND EXISTS(SELECT 1 FROM LuotKham l JOIN #Scope s ON s.id=l.id WHERE l.maLichHen=h.id AND l.trangThai='HOAN_THANH');
INSERT #Counts VALUES('linked_appointments_completed',@@ROWCOUNT);
INSERT DangKyKhamGia(maLuotKham,maDichVu,tenDichVu,soLuong,donGia,createdAt,createdBy)
SELECT l.id,c.maDoiTuong,c.moTa,c.soLuong,c.donGia,@Now,@Admin FROM LuotKham l JOIN #Scope s ON s.id=l.id JOIN HoaDon h ON h.maLuotKham=l.id AND h.isDeleted=0
JOIN ChiTietHoaDon c ON c.maHoaDon=h.id AND c.isDeleted=0 AND c.loaiDoiTuong='DICH_VU_KHAM'
WHERE NOT EXISTS(SELECT 1 FROM DangKyKhamGia g WHERE g.maLuotKham=l.id);
INSERT #Counts VALUES('registration_snapshots_added',@@ROWCOUNT);

-- Existing roster only: simulate elapsed attendance, leave unelapsed night shifts open.
SELECT l.id,l.maNhanVien,b.starts,b.ends INTO #Shifts FROM LichLamViec l JOIN CaTruc c ON c.id=l.maCaTruc
JOIN NhanVien n ON n.id=l.maNhanVien
CROSS APPLY(VALUES(DATEADD(second,DATEDIFF(second,CAST('00:00' AS time),c.gioBatDau),CAST(l.ngayLamViec AS datetime2)),
 DATEADD(day,CASE WHEN c.gioKetThuc<=c.gioBatDau THEN 1 ELSE 0 END,DATEADD(second,DATEDIFF(second,CAST('00:00' AS time),c.gioKetThuc),CAST(l.ngayLamViec AS datetime2))))) b(starts,ends)
WHERE l.isDeleted=0 AND l.ngayLamViec>=DATEFROMPARTS(YEAR(@Today),MONTH(@Today),1) AND l.ngayLamViec<=@Today
 AND l.trangThai NOT IN('NGHI','HUY') AND n.isDeleted=0 AND n.hoatDong=1 AND c.isDeleted=0 AND c.hoatDong=1
 AND (n.ngayVaoLam IS NULL OR l.ngayLamViec>=n.ngayVaoLam) AND (n.ngayNghiViec IS NULL OR l.ngayLamViec<n.ngayNghiViec) AND b.starts<=@Now;
INSERT ChamCong(maLichLamViec,thoiGianCheckIn,thoiGianCheckOut,trangThai,soGioLam,soGioDiMuon,soGioVeSom,createdAt,createdBy)
SELECT s.id,s.starts,CASE WHEN s.ends<=@Now THEN s.ends END,'DUNG_GIO',CASE WHEN s.ends<=@Now THEN ROUND(DATEDIFF(minute,s.starts,s.ends)/60.0,2) ELSE 0 END,0,0,@Now,@Admin
FROM #Shifts s WHERE NOT EXISTS(SELECT 1 FROM ChamCong c WHERE c.maLichLamViec=s.id AND c.isDeleted=0);
INSERT #Counts VALUES('attendance_added',@@ROWCOUNT);
UPDATE c SET thoiGianCheckOut=s.ends,soGioLam=ROUND(DATEDIFF(minute,c.thoiGianCheckIn,s.ends)/60.0,2),
 trangThai=CASE WHEN c.soGioDiMuon>0 THEN 'DI_MUON' ELSE 'DUNG_GIO' END,soGioVeSom=0,version=c.version+1,updatedAt=@Now,updatedBy=@Admin
FROM ChamCong c JOIN #Shifts s ON s.id=c.maLichLamViec WHERE c.isDeleted=0 AND c.thoiGianCheckIn IS NOT NULL AND c.thoiGianCheckOut IS NULL AND s.ends<=@Now
 AND c.thoiGianCheckIn<s.ends AND c.trangThai IN('DUNG_GIO','DI_DUNG_GIO','DI_MUON','THIEU_CHECK_OUT');
INSERT #Counts VALUES('elapsed_checkouts_added',@@ROWCOUNT);
UPDATE c SET thoiGianCheckOut=s.ends,soGioLam=ROUND(DATEDIFF(minute,c.thoiGianCheckIn,s.ends)/60.0,2),
 version=c.version+1,updatedAt=@Now,updatedBy=@Admin
FROM ChamCong c JOIN #Shifts s ON s.id=c.maLichLamViec
WHERE c.isDeleted=0 AND c.thoiGianCheckOut<c.thoiGianCheckIn AND s.ends<=@Now
 AND CAST(s.ends AS date)=DATEADD(day,1,CAST(s.starts AS date))
 AND c.thoiGianCheckOut=DATEADD(day,-1,s.ends) AND c.thoiGianCheckIn=s.starts;
INSERT #Counts VALUES('overnight_checkout_dates_repaired',@@ROWCOUNT);

INSERT NhatKyHoSoBenhAn(maLuotKham,maNhanVien,hanhDong,lyDo,thoiGian,maCoSo,maKhoa,loaiDoiTuong,maDoiTuong,ketQua,createdAt,createdBy,correlationId,occurredAtUtc)
SELECT l.id,@Admin,N'DEMO_RECORD_COMPLETED',N'GIẢ LẬP — bổ sung và hoàn tất theo yêu cầu; không ký thay bác sĩ.',@Now,l.maCoSo,l.maKhoa,'VISIT',CONVERT(varchar,l.id),'SUCCESS',@Now,@Admin,@Run,SYSUTCDATETIME()
FROM LuotKham l JOIN #Affected a ON a.id=l.id;
INSERT NhatKyHeThong(maNhanVien,hanhDong,chiTiet,thoiGian,createdAt,createdBy,ketQua,loaiDoiTuong,maDoiTuong,correlationId,occurredAtUtc)
VALUES(@Admin,N'DEMO_INCREMENTAL_COMPLETION',N'GIẢ LẬP — bổ sung ngày thiếu dữ liệu, hoàn tất lượt khám, CLS, cấp phát và chấm công; giữ nguyên danh mục và database gốc.',@Now,@Now,@Admin,'SUCCESS','DATABASE','clinicDb_Demo',@Run,SYSUTCDATETIME());

-- Fail inside the transaction for any broken reconciliation.
__VALIDATION__
SELECT @Apply applied,@Today throughDate,@Now asOfVietnam,(SELECT action,quantity FROM #Counts FOR JSON PATH) counts,
 (SELECT checkName,failures FROM #Checks FOR JSON PATH) validation FOR JSON PATH,WITHOUT_ARRAY_WRAPPER;
IF @Apply=1 COMMIT; ELSE ROLLBACK;
END TRY
BEGIN CATCH
 IF @@TRANCOUNT>0 ROLLBACK;
 THROW;
END CATCH;
