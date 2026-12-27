-- Synthetic operational data, 01/08/2026–20/12/2026. Run only after reset_demo_aug_dec_2026.sql.
-- System/master tables and original clinicDb are never updated.
USE [clinicDb_Demo];
SET NOCOUNT ON; SET XACT_ABORT ON; SET ANSI_NULLS ON; SET QUOTED_IDENTIFIER ON;
SET ANSI_PADDING ON; SET ANSI_WARNINGS ON; SET CONCAT_NULL_YIELDS_NULL ON;
SET ARITHABORT ON; SET NUMERIC_ROUNDABORT OFF;
IF DB_NAME()<>'clinicDb_Demo' THROW 51000,'Demo database required',1;
IF EXISTS(SELECT 1 FROM dbo.BenhNhan) THROW 51000,'Demo must be empty; refusing duplicate seed',1;
BEGIN TRY
BEGIN TRAN;
DECLARE @admin INT=(SELECT id FROM NhanVien WHERE username='admin' AND isDeleted=0),
 @rec INT=(SELECT id FROM NhanVien WHERE username='hapt' AND isDeleted=0),
 @pharm INT=(SELECT id FROM NhanVien WHERE username='baonq' AND isDeleted=0),
 @cash INT=(SELECT id FROM NhanVien WHERE username='lanvn' AND isDeleted=0),
 @lab INT=(SELECT id FROM NhanVien WHERE username='huyhg' AND isDeleted=0),
 @facility INT=(SELECT TOP 1 id FROM CoSo WHERE isDeleted=0 AND hoatDong=1 ORDER BY id),
 @retail INT=(SELECT TOP 1 id FROM Kho WHERE isDeleted=0 AND trangThai='HOAT_DONG' AND loaiKho IN('KHO_LE','KHO_TONG') ORDER BY CASE WHEN loaiKho='KHO_LE' THEN 0 ELSE 1 END,id),
 @main INT=(SELECT TOP 1 id FROM Kho WHERE isDeleted=0 AND loaiKho='KHO_TONG' ORDER BY id);
IF @admin IS NULL OR @rec IS NULL OR @pharm IS NULL OR @cash IS NULL OR @lab IS NULL OR @facility IS NULL OR @retail IS NULL OR @main IS NULL
 THROW 51000,'Required active staff/facility/warehouses not found',1;
CREATE TABLE #Clinic(kind INT PRIMARY KEY,doctor INT,dept INT,room INT,service INT,icd INT,drug INT);
INSERT #Clinic
SELECT 0,n.id,nk.maKhoa,(SELECT TOP 1 id FROM PhongKham WHERE maKhoa=nk.maKhoa AND tenPhong LIKE N'%Nội tổng%' AND isDeleted=0),
 (SELECT id FROM DanhMucDichVu WHERE maDichVu='DV_KHAM_NOI'),(SELECT TOP 1 id FROM ICD WHERE maICD LIKE 'J06%' ORDER BY id),3
FROM NhanVien n JOIN NhanVienKhoa nk ON nk.maNhanVien=n.id AND nk.isDeleted=0 WHERE n.username='tiennv' AND n.isDeleted=0;
INSERT #Clinic
SELECT 1,n.id,nk.maKhoa,(SELECT TOP 1 id FROM PhongKham WHERE maKhoa=nk.maKhoa AND isDeleted=0 ORDER BY id),
 (SELECT id FROM DanhMucDichVu WHERE maDichVu='DV_KHAM_NHI'),(SELECT TOP 1 id FROM ICD WHERE maICD LIKE 'J06%' ORDER BY id),12
FROM NhanVien n JOIN NhanVienKhoa nk ON nk.maNhanVien=n.id AND nk.isDeleted=0 WHERE n.username='ductm' AND n.isDeleted=0;
INSERT #Clinic
SELECT 2,n.id,nk.maKhoa,(SELECT TOP 1 id FROM PhongKham WHERE maKhoa=nk.maKhoa AND tenPhong=N'PK Phụ sản' AND isDeleted=0),
 (SELECT id FROM DanhMucDichVu WHERE maDichVu='DV_KHAM_PHUSAN'),(SELECT TOP 1 id FROM ICD WHERE maICD LIKE 'Z34%' ORDER BY id),14
FROM NhanVien n JOIN NhanVienKhoa nk ON nk.maNhanVien=n.id AND nk.isDeleted=0 WHERE n.username='mailt' AND n.isDeleted=0;
IF (SELECT COUNT(*) FROM #Clinic)<>3 OR EXISTS(SELECT 1 FROM #Clinic WHERE doctor IS NULL OR dept IS NULL OR room IS NULL OR service IS NULL)
 THROW 51000,'Clinical scope mapping incomplete',1;
CREATE TABLE #P(seq INT PRIMARY KEY,id INT,kind INT);
DECLARE @i INT=1,@pid INT,@kind INT,@date DATE,@at DATETIME2,@doc INT,@dept INT,@room INT,@svc INT,@icd INT,@drug INT,
 @visit INT,@appointment INT,@order INT,@rx INT,@invoice INT,@px INT,@pn INT,@stock INT,@qty DECIMAL(18,4),@before DECIMAL(18,4),
 @price DECIMAL(18,2),@cost DECIMAL(18,2),@total DECIMAL(18,2),@patientDue DECIMAL(18,2),@paid DECIMAL(18,2),
 @state VARCHAR(30),@labstate VARCHAR(30),@n INT,@month INT,@wh INT,@supplier INT,@lot VARCHAR(30),@ins BIT,@rate INT;
WHILE @i<=600
BEGIN
 SET @kind=@i%3;
 INSERT BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh,gioiTinh,dienThoai,soCCCD,diaChi,nguoiLienHeTen,nguoiLienHeDienThoai,createdAt,createdBy)
 VALUES(CONCAT('DEMO26-',RIGHT(CONCAT('0000',@i),4)),
  CASE @i%6 WHEN 0 THEN N'Nguyễn Minh' WHEN 1 THEN N'Trần Gia' WHEN 2 THEN N'Lê Thị' WHEN 3 THEN N'Phạm Quốc' WHEN 4 THEN N'Hoàng Bảo' ELSE N'Vũ Thanh' END,
  CASE @i%7 WHEN 0 THEN N'An' WHEN 1 THEN N'Bình' WHEN 2 THEN N'Châu' WHEN 3 THEN N'Dương' WHEN 4 THEN N'Hà' WHEN 5 THEN N'Linh' ELSE N'Ngọc' END,
  DATEFROMPARTS(CASE @kind WHEN 1 THEN 2015+@i%10 WHEN 2 THEN 1988+@i%12 ELSE 1965+@i%35 END,1+@i%12,1+@i%27),
  CASE WHEN @kind=2 OR @i%2=0 THEN 'F' ELSE 'M' END,CONCAT('099',RIGHT(CONCAT('0000000',@i),7)),NULL,
  CONCAT(N'DỮ LIỆU GIẢ LẬP — Bắc Ninh, hồ sơ ',@i),CASE WHEN @kind=1 THEN N'Phụ huynh giả lập' ELSE NULL END,
  CASE WHEN @kind=1 THEN CONCAT('099',RIGHT(CONCAT('0000000',@i),7)) ELSE NULL END,'20260801',@rec);
 SET @pid=SCOPE_IDENTITY(); INSERT #P VALUES(@i,@pid,@kind);
 INSERT BenhNhanCoSo(maBenhNhan,maCoSo,ngayDangKy,createdAt,createdBy) VALUES(@pid,@facility,'20260801','20260801',@rec);
 IF @i<=420
 INSERT BaoHiem(maBenhNhan,soBaoHiem,ngayBatDau,ngayHetHan,mucHuong,maNoiDangKyKCB,noiDangKyKCB,dungTuyen,createdAt,createdBy)
 VALUES(@pid,CONCAT('DEMO',RIGHT(CONCAT('00000000000',@i),11)),'20260101','20271231',CASE WHEN @kind=1 THEN 100 ELSE 80 END,'27-002',N'Cơ sở demo',1,'20260801',@rec);
 IF @i%5=0
 INSERT TienSuBenh(maBenhNhan,loaiTienSu,moTa,maCoSo,maKhoa,createdAt,createdBy)
 SELECT @pid,'THOI_QUEN_SINH_HOAT',N'Hồ sơ giả lập; chưa ghi nhận dị ứng thuốc.',@facility,dept,'20260801',doctor FROM #Clinic WHERE kind=@kind;
 SET @i+=1;
END;
-- Monthly receipts at each existing warehouse, using unchanged catalog prices.
SET @month=8;
WHILE @month<=12
BEGIN
 DECLARE whcur CURSOR LOCAL FAST_FORWARD FOR SELECT id FROM Kho WHERE isDeleted=0 AND trangThai='HOAT_DONG' ORDER BY id;
 OPEN whcur; FETCH NEXT FROM whcur INTO @wh;
 WHILE @@FETCH_STATUS=0
 BEGIN
  SET @date=DATEFROMPARTS(2026,@month,1); SET @at=DATEADD(HOUR,6,CAST(@date AS DATETIME2));
  SELECT TOP 1 @supplier=id FROM NhaCungCap WHERE isDeleted=0 ORDER BY CASE WHEN id%2=@month%2 THEN 0 ELSE 1 END,id;
  SET @lot=CONCAT('DEMO-',@month);
  SELECT @total=SUM(ISNULL(giaNhapMacDinh,0)*CASE WHEN id=73 THEN 5000 ELSE 2000 END) FROM Item WHERE isDeleted=0 AND hoatDong=1;
  INSERT PhieuNhapKho(soPhieuNhap,maKho,maNhaCungCap,ngayNhap,tongTien,trangThai,ghiChu,createdAt,createdBy)
  VALUES(CONCAT('DEMO-PN-',@month,'-',@wh),@wh,@supplier,@at,@total,'DA_NHAP',N'Nhập kho dữ liệu giả lập',@at,@pharm);
  SET @pn=SCOPE_IDENTITY();
  INSERT ChiTietNhapKho(maPhieuNhap,maItem,soLo,hanSuDung,soLuong,giaNhap,giaBan,createdAt,createdBy)
  SELECT @pn,id,@lot,'20281231',CASE WHEN id=73 THEN 5000 ELSE 2000 END,ISNULL(giaNhapMacDinh,0),ISNULL(giaBanMacDinh,0),@at,@pharm FROM Item WHERE isDeleted=0 AND hoatDong=1;
  INSERT TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan,createdAt,createdBy)
  SELECT @wh,id,@lot,'20281231',CASE WHEN id=73 THEN 5000 ELSE 2000 END,ISNULL(giaNhapMacDinh,0),ISNULL(giaBanMacDinh,0),@at,@pharm FROM Item WHERE isDeleted=0 AND hoatDong=1;
  INSERT InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt,createdBy)
  SELECT @wh,maItem,id,'NHAP',soLuongTon,0,soLuongTon,@at,CONCAT('PN:',@pn),@at,@pharm FROM TonKho WHERE maKho=@wh AND soLo=@lot;
  INSERT ThanhToanPhieuNhap(maPhieuNhap,soPhieuChi,loaiPhieu,ngayThanhToan,soTien,trangThai,createdAt,createdBy)
  VALUES(@pn,CONCAT('DEMO-PC-',@pn),N'Chuyển khoản',DATEADD(HOUR,1,@at),CASE WHEN @month=12 THEN @total/2 ELSE @total END,'HOAT_DONG',@at,@cash);
  FETCH NEXT FROM whcur INTO @wh;
 END;
 CLOSE whcur; DEALLOCATE whcur; SET @month+=1;
END;
-- 1,950 historical visits + 50 live demo visits, respecting the existing physician scopes.
CREATE TABLE #V(seq INT PRIMARY KEY,id INT,patient INT,kind INT,day DATE);
SET @i=1;
WHILE @i<=2000
BEGIN
 SET @n=CASE WHEN @i<=1950 THEN 1+(@i-1)%570 ELSE 520+(@i-1950) END;
 SELECT @pid=id,@kind=kind FROM #P WHERE seq=@n;
 SELECT @doc=doctor,@dept=dept,@room=room,@svc=service,@icd=icd,@drug=drug FROM #Clinic WHERE kind=@kind;
 SET @date=CASE WHEN @i<=1950 THEN DATEADD(DAY,(@i-1)/14,CAST('20260801' AS DATE)) ELSE '20261220' END;
 -- Stretch the historical dates to include 19/12.
 IF @i<=1950 SET @date=DATEADD(DAY,((@i-1)*140)/1949,CAST('20260801' AS DATE));
 SET @at=DATEADD(MINUTE,450+(SELECT COUNT(*) FROM #V WHERE day=@date)*CASE WHEN @i<=1950 THEN 25 ELSE 5 END,CAST(@date AS DATETIME2));
 SET @state=CASE WHEN @i<=1950 THEN 'HOAN_THANH' WHEN @i<=1965 THEN 'CHO_KHAM' WHEN @i<=1974 THEN 'DANG_KHAM' WHEN @i<=1983 THEN 'CHO_CLS' ELSE 'HOAN_THANH' END;
 SET @appointment=NULL;
 IF (@i<=1950 AND @i%5<2)
 BEGIN
  INSERT LichHen(maBenhNhan,maBacSi,maCoSo,maKhoa,thoiGianBatDau,thoiGianKetThuc,trangThai,lyDo,nguonDat,createdAt,createdBy)
  VALUES(@pid,@doc,@facility,@dept,@at,DATEADD(MINUTE,20,@at),'HOAN_THANH',N'Khám theo lịch hẹn giả lập','TRUC_TIEP',DATEADD(DAY,-1,@at),@rec);
  SET @appointment=SCOPE_IDENTITY();
 END;
 INSERT LuotKham(maBenhNhan,maBacSi,maLichHen,maCoSo,maKhoa,maPhongKham,hinhThucDieuTri,trangThai,soThuTu,soThuTuDisplay,ngayKham,
 thoiGianTiepNhan,thoiGianBatDauKham,thoiGianKetThucKham,lyDoKham,doiTuongKham,maDichVuKham,quaTrinhBenhLy,khamToanThan,khamBoPhan,tomTatBenhAn,huongDieuTri,loiDanBacSi,ketQuaDieuTri,huongXuTri,createdAt,createdBy)
 VALUES(@pid,@doc,@appointment,@facility,@dept,@room,'NGOAI_TRU',@state,1+(@i-1)%50,CONCAT('DEMO-',@i),@date,@at,
 CASE WHEN @state<>'CHO_KHAM' THEN DATEADD(MINUTE,10,@at) END,CASE WHEN @state='HOAN_THANH' THEN DATEADD(MINUTE,120,@at) END,
 CASE @kind WHEN 1 THEN N'Khám Nhi — dữ liệu giả lập' WHEN 2 THEN N'Khám thai định kỳ — dữ liệu giả lập' ELSE N'Khám tổng quát — dữ liệu giả lập' END,
 CASE WHEN @n<=420 THEN 'BHYT' ELSE 'THU_PHI' END,@svc,
 CASE WHEN @state<>'CHO_KHAM' THEN N'Hồ sơ giả lập phục vụ kiểm thử luồng khám bệnh.' END,
 CASE WHEN @state<>'CHO_KHAM' THEN N'Tỉnh, tiếp xúc tốt.' END,CASE WHEN @state<>'CHO_KHAM' THEN N'Không ghi nhận bất thường trong dữ liệu mẫu.' END,
 CASE WHEN @state='HOAN_THANH' THEN N'Hoàn thành thăm khám giả lập.' END,
 CASE WHEN @state='HOAN_THANH' THEN N'Theo dõi, tái khám theo hẹn.' END,
 CASE WHEN @state='HOAN_THANH' THEN N'Nội dung minh họa phần mềm, không dùng làm chỉ định điều trị.' END,
 CASE WHEN @state='HOAN_THANH' THEN 'DO_GIAM' END,CASE WHEN @state='HOAN_THANH' THEN 'HEN_TAI_KHAM' END,@at,@rec);
 SET @visit=SCOPE_IDENTITY(); INSERT #V VALUES(@i,@visit,@pid,@kind,@date);
 INSERT DangKyKhamGia(maLuotKham,maDichVu,tenDichVu,soLuong,donGia,createdAt,createdBy)
 SELECT @visit,id,tenDichVu,1,donGia,@at,@rec FROM DanhMucDichVu WHERE id=@svc;
 INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo,ngayLap,trangThai,ghiChu,createdAt,createdBy)
 VALUES(CONCAT('DEMO-HD-',@i),@visit,@pid,@facility,@at,'CHO_THANH_TOAN',N'Dữ liệu giả lập báo cáo',@at,@cash);
 SET @invoice=SCOPE_IDENTITY();
 INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,doiTuongThanhToan,giaBHYT,tyLeHuong,soTienBHYT,soTienMienGiam,soTienBenhNhan,createdAt,createdBy)
 SELECT @invoice,'DICH_VU_KHAM',id,tenDichVu,1,donGia,CASE WHEN @n<=420 THEN N'BHYT' ELSE N'THU_PHI' END,giaBHYT,
 CASE WHEN @n<=420 THEN CASE WHEN @kind=1 THEN 100 ELSE 80 END ELSE 0 END,0,0,donGia,@at,@cash FROM DanhMucDichVu WHERE id=@svc;
 IF @state<>'CHO_KHAM'
 BEGIN
  INSERT SinhHieu(maLuotKham,mach,nhietDo,huyetApTamThu,huyetApTamTruong,nhipTho,canNang,chieuCao,spo2,createdAt,createdBy)
  VALUES(@visit,CASE WHEN @kind=1 THEN 100 ELSE 76 END,36.7,CASE WHEN @kind=1 THEN 100 ELSE 120 END,70,18,CASE WHEN @kind=1 THEN 25 ELSE 58 END,CASE WHEN @kind=1 THEN 125 ELSE 162 END,98,@at,@doc);
  INSERT ChanDoan(maLuotKham,maICD,chanDoanText,laChinh,loaiChanDoan,createdAt,createdBy)
  VALUES(@visit,@icd,CASE WHEN @kind=2 THEN N'Theo dõi thai kỳ bình thường (giả lập)' ELSE N'Viêm đường hô hấp trên (giả lập)' END,1,'XAC_DINH',@at,@doc);
 END;
 IF (@i<=1950 AND @i%5<3) OR (@i>1965)
 BEGIN
  SET @svc=CASE WHEN @kind=2 THEN (SELECT id FROM DanhMucDichVu WHERE maDichVu='CDHA_SA_THAI_2D') WHEN @i%2=0 THEN 14 ELSE 15 END;
  SET @labstate=CASE WHEN @i<=1950 OR @i>1983 THEN 'DA_DUYET_KET_QUA' ELSE CASE @i%5 WHEN 0 THEN 'CHO_THUC_HIEN' WHEN 1 THEN 'DA_LAY_MAU' WHEN 2 THEN 'DANG_THUC_HIEN' WHEN 3 THEN 'DA_CO_KET_QUA' ELSE 'CHO_KET_QUA' END END;
  INSERT ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,maPhongThucHien,bacSiThucHien,soLuong,donGia,trangThai,ketQua,ketLuan,thoiGianChiDinh,thoiGianThucHien,thoiGianTraKetQua,maPhieuChiDinh,soBarcode,thoiGianBatDauLayMau,thoiGianKetThucLayMau,nguoiLayMau,noiLayMau,createdAt,createdBy)
  SELECT @visit,id,@doc,CASE WHEN @kind=2 THEN 25 ELSE 24 END,CASE WHEN @labstate<>'CHO_THUC_HIEN' THEN @lab END,1,donGia,@labstate,
  CASE WHEN @labstate IN('DA_CO_KET_QUA','DA_DUYET_KET_QUA') THEN N'Kết quả giả lập trong giới hạn tham chiếu.' END,
  CASE WHEN @labstate IN('DA_CO_KET_QUA','DA_DUYET_KET_QUA') THEN N'Dữ liệu minh họa, không có giá trị chẩn đoán.' END,
  DATEADD(MINUTE,20,@at),CASE WHEN @labstate IN('DANG_THUC_HIEN','DA_CO_KET_QUA','DA_DUYET_KET_QUA') THEN DATEADD(MINUTE,50,@at) END,
  CASE WHEN @labstate IN('DA_CO_KET_QUA','DA_DUYET_KET_QUA') THEN DATEADD(MINUTE,80,@at) END,CONCAT('DEMO-CD-',@i),CONCAT('DEMO',@i),
  CASE WHEN @kind<>2 AND @labstate<>'CHO_THUC_HIEN' THEN DATEADD(MINUTE,30,@at) END,
  CASE WHEN @kind<>2 AND @labstate<>'CHO_THUC_HIEN' THEN DATEADD(MINUTE,35,@at) END,
  CASE WHEN @kind<>2 AND @labstate<>'CHO_THUC_HIEN' THEN @lab END,N'Phòng lấy mẫu demo',@at,@doc FROM DanhMucDichVu WHERE id=@svc;
  SET @order=SCOPE_IDENTITY();
  IF @kind<>2 AND @labstate IN('DA_CO_KET_QUA','DA_DUYET_KET_QUA')
  INSERT ChiTietKetQuaXetNghiem(maChiDinhDichVu,tenChiSo,giaTri,donViDo,khoangThamChieu,danhGia,createdAt,createdBy)
  VALUES(@order,CASE WHEN @svc=14 THEN N'WBC' ELSE N'Glucose' END,CASE WHEN @svc=14 THEN N'6.5' ELSE N'5.1' END,CASE WHEN @svc=14 THEN N'10^9/L' ELSE N'mmol/L' END,CASE WHEN @svc=14 THEN N'4.0–10.0' ELSE N'3.9–6.4' END,N'Bình thường',DATEADD(MINUTE,80,@at),@lab);
  INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,doiTuongThanhToan,giaBHYT,tyLeHuong,soTienBHYT,soTienMienGiam,soTienBenhNhan,createdAt,createdBy)
  SELECT @invoice,'DICH_VU_CLS',@order,tenDichVu,1,donGia,CASE WHEN @n<=420 THEN N'BHYT' ELSE N'THU_PHI' END,giaBHYT,
  CASE WHEN @n<=420 THEN CASE WHEN @kind=1 THEN 100 ELSE 80 END ELSE 0 END,0,0,donGia,@at,@cash FROM DanhMucDichVu WHERE id=@svc;
 END;
 IF (@i<=1950 AND @i%4<>0) OR @i>1983
 BEGIN
  SET @qty=CASE WHEN @kind=1 THEN 3 ELSE 10 END;
  SELECT @price=giaBanMacDinh FROM Item WHERE id=@drug;
  INSERT DonThuoc(maLuotKham,maBacSi,maCoSo,maKhoXuat,ngayKe,trangThai,ghiChu,loiDanDonThuoc,ngayCapThuoc,maNguoiCapThuoc,createdAt,createdBy)
  VALUES(@visit,@doc,@facility,@retail,DATEADD(MINUTE,90,@at),CASE WHEN @i<=1950 THEN 'DA_XUAT_HET' ELSE 'DA_DUYET' END,
  N'Đơn giả lập kiểm thử phần mềm',N'Không sử dụng đơn mẫu để điều trị.',CASE WHEN @i<=1950 THEN DATEADD(MINUTE,130,@at) END,CASE WHEN @i<=1950 THEN @pharm END,@at,@doc);
  SET @rx=SCOPE_IDENTITY();
  INSERT ChiTietDonThuoc(maDonThuoc,maItem,soLuongKe,soLuongDaXuat,lieuDung,tanSuat,soNgay,huongDan,donGiaKe,duongDung,createdAt,createdBy)
  VALUES(@rx,@drug,@qty,CASE WHEN @i<=1950 THEN @qty ELSE 0 END,N'Liều dùng minh họa',N'Không áp dụng điều trị',3,N'Dữ liệu giả lập',@price,N'Uống',@at,@doc);
  INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,doiTuongThanhToan,giaBHYT,tyLeHuong,soTienBHYT,soTienMienGiam,soTienBenhNhan,createdAt,createdBy)
  VALUES(@invoice,'DON_THUOC',@rx,N'Đơn thuốc giả lập',1,@qty*@price,N'THU_PHI',0,0,0,0,@qty*@price,@at,@cash);
  IF @i<=1950
  BEGIN
   SET @stock=NULL;
   SELECT TOP 1 @stock=id,@before=soLuongTon,@cost=giaNhap FROM TonKho WHERE maKho=@retail AND maItem=@drug AND soLuongTon>=@qty AND createdAt<=@at AND isDeleted=0 ORDER BY hanSuDung,createdAt,id;
   IF @stock IS NULL THROW 51000,'Insufficient dated stock for prescription',1;
   INSERT PhieuXuatKho(soPhieuXuat,maKhoXuat,loaiXuat,maDonThuoc,ngayXuat,tongTien,trangThaiNoiBo,ghiChu,createdAt,createdBy)
   VALUES(CONCAT('DEMO-PX-',@i),@retail,'XUAT_DON',@rx,DATEADD(MINUTE,130,@at),@qty*@price,'DA_XUAT',N'Cấp phát đơn giả lập',@at,@pharm);
   SET @px=SCOPE_IDENTITY();
   INSERT ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdAt,createdBy) VALUES(@px,@drug,@stock,@qty,@price,@at,@pharm);
   UPDATE TonKho SET soLuongTon=soLuongTon-@qty WHERE id=@stock;
   INSERT InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt,createdBy)
   VALUES(@retail,@drug,@stock,'XUAT_DON',-@qty,@before,@before-@qty,DATEADD(MINUTE,130,@at),CONCAT('PX:',@px),@at,@pharm);
  END;
 END;
 -- Payer split calculated from the unchanged service reimbursement prices.
 UPDATE ChiTietHoaDon SET soTienBHYT=ROUND(CASE WHEN giaBHYT<donGia THEN giaBHYT ELSE donGia END*soLuong*tyLeHuong/100.0,0)
 WHERE maHoaDon=@invoice;
 UPDATE ChiTietHoaDon SET soTienBenhNhan=soLuong*donGia-soTienBHYT-soTienMienGiam WHERE maHoaDon=@invoice;
 SELECT @total=SUM(soLuong*donGia),@patientDue=SUM(soTienBenhNhan) FROM ChiTietHoaDon WHERE maHoaDon=@invoice;
 SET @paid=CASE WHEN @i<=1950 AND @i%20<>0 THEN @patientDue WHEN @i<=1950 THEN ROUND(@patientDue/2,0) WHEN @i>1983 AND @i%3=0 THEN @patientDue WHEN @i>1983 AND @i%3=1 THEN ROUND(@patientDue/2,0) ELSE 0 END;
 UPDATE HoaDon SET tongTien=@total,soTienBaoHiemChiTra=@total-@patientDue,soTienBenhNhanChiTra=@patientDue,daThanhToan=@paid,
 trangThai=CASE WHEN @paid>=@patientDue THEN 'DA_THANH_TOAN' WHEN @paid>0 THEN 'THANH_TOAN_MOT_PHAN' ELSE 'CHO_THANH_TOAN' END WHERE id=@invoice;
 IF @paid>0
 INSERT PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu,ghiChu,soThu,loaiPhieu,daChotSo,createdAt,createdBy)
 VALUES(@invoice,@paid,DATEADD(MINUTE,125,@at),CASE WHEN @i%2=0 THEN 'TIEN_MAT' ELSE 'CHUYEN_KHOAN' END,@cash,N'Thu viện phí giả lập',CONCAT('DEMO-PT-',@i),N'Viện phí',0,@at,@cash);
 IF @paid<@patientDue
 INSERT CongNoBenhNhan(maHoaDon,maBenhNhan,soTienNo,soTienDaTra,hanThanhToan,trangThai,createdAt,createdBy)
 VALUES(@invoice,@pid,@patientDue,@paid,DATEADD(DAY,30,@date),'DANG_NO',@at,@cash);
 SET @i+=1;
END;
-- 20 unconsumed appointments on report day, for patients with no existing visit.
SET @i=1;
WHILE @i<=20
BEGIN
 SELECT @pid=id,@kind=kind FROM #P WHERE seq=570+@i;
 SELECT @doc=doctor,@dept=dept FROM #Clinic WHERE kind=@kind;
 SET @at=DATEADD(MINUTE,480+@i*15,CAST('20261220' AS DATETIME2));
 INSERT LichHen(maBenhNhan,maBacSi,maCoSo,maKhoa,thoiGianBatDau,thoiGianKetThuc,trangThai,lyDo,nguonDat,createdAt,createdBy)
 VALUES(@pid,@doc,@facility,@dept,@at,DATEADD(MINUTE,15,@at),CASE WHEN @i%4=0 THEN 'CHO_XAC_NHAN' ELSE 'DA_XAC_NHAN' END,N'Lịch hẹn demo ngày báo cáo','TRUC_TIEP','20261219',@rec);
 SET @i+=1;
END;
-- Work rosters through report day, including Sunday 20/12. Attendance only through 19/12.
SET @date='20260801';
WHILE @date<='20261220'
BEGIN
 INSERT LichLamViec(maNhanVien,maCaTruc,maCoSo,maKhoa,maPhongKham,ngayLamViec,trangThai,nguonLich,ghiChu,createdAt,createdBy)
 SELECT n.id,s.id,@facility,k.maKhoa,c.room,@date,'LAM_VIEC','PHAT_SINH_THU_CONG',N'Lịch làm việc giả lập phục vụ demo',CAST(@date AS DATETIME2),@admin
 FROM NhanVien n
 CROSS JOIN (SELECT id FROM CaTruc WHERE isDeleted=0 AND tenCa IN(N'Ca sáng',N'Ca chiều') AND hoatDong=1) s
 OUTER APPLY(SELECT TOP 1 maKhoa FROM NhanVienKhoa WHERE maNhanVien=n.id AND isDeleted=0 ORDER BY maKhoa) k
 LEFT JOIN #Clinic c ON c.doctor=n.id WHERE n.isDeleted=0 AND n.hoatDong=1;
 IF @date<'20261220'
 INSERT ChamCong(maLichLamViec,thoiGianCheckIn,thoiGianCheckOut,trangThai,soGioLam,soGioDiMuon,soGioVeSom,createdAt,createdBy)
 SELECT l.id,
 CASE WHEN v.r IN(0,1) THEN NULL ELSE DATEADD(MINUTE,CASE WHEN v.r=2 THEN 15 ELSE 0 END,DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS TIME),c.gioBatDau),CAST(@date AS DATETIME2))) END,
 CASE WHEN v.r IN(0,1) OR (@date>='20261215' AND v.r=4) THEN NULL ELSE DATEADD(MINUTE,CASE WHEN v.r=3 THEN -20 ELSE 0 END,DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS TIME),c.gioKetThuc),CAST(@date AS DATETIME2))) END,
 CASE WHEN v.r=0 THEN 'NGHI_PHEP' WHEN v.r=1 THEN 'VANG_MAT' WHEN v.r=2 THEN 'DI_MUON' WHEN v.r=3 THEN 'VE_SOM' WHEN @date>='20261215' AND v.r=4 THEN 'THIEU_CHECK_OUT' ELSE 'DI_DUNG_GIO' END,
 CASE WHEN v.r IN(0,1) OR (@date>='20261215' AND v.r=4) THEN 0 WHEN v.r=2 THEN 3.75 WHEN v.r=3 THEN 3.6667 ELSE 4 END,
 CASE WHEN v.r=2 THEN 0.25 ELSE 0 END,CASE WHEN v.r=3 THEN 0.3333 ELSE 0 END,CAST(@date AS DATETIME2),@admin
 FROM LichLamViec l JOIN CaTruc c ON c.id=l.maCaTruc
 CROSS APPLY(VALUES((DATEDIFF(DAY,'20260801',@date)+l.maNhanVien*7)%53)) v(r)
 WHERE l.ngayLamViec=@date;
 SET @date=DATEADD(DAY,1,@date);
END;
PRINT N'Clinical and roster seed complete. Payroll periods and warehouse scenarios follow.';
-- Record supplies consumed by completed investigations from the preserved definitions.
DECLARE @cons BIGINT,@line BIGINT,@cfg INT,@cfgversion BIGINT,@stage VARCHAR(32),@unit NVARCHAR(50),@basis VARCHAR(32),@item INT;
DECLARE consumecur CURSOR LOCAL FAST_FORWARD FOR
SELECT cd.id,cd.maDichVu,c.id,c.maKhoa,c.maKho,c.version,c.stage,cd.thoiGianTraKetQua
FROM ChiDinhDichVu cd JOIN DichVuVatTuHaoPhi c ON c.maDichVu=cd.maDichVu AND c.maCoSo=@facility
WHERE cd.trangThai IN('DA_CO_KET_QUA','DA_DUYET_KET_QUA') ORDER BY cd.thoiGianTraKetQua,cd.id;
OPEN consumecur; FETCH NEXT FROM consumecur INTO @order,@svc,@cfg,@dept,@wh,@cfgversion,@stage,@at;
WHILE @@FETCH_STATUS=0
BEGIN
 INSERT TuTrucTieuHao(maChiDinhDichVu,operationKey,maDichVu,maCoSo,maKhoa,configVersion,triggerStage,trangThai,executedAt,createdBy,reason)
 VALUES(@order,NEWID(),@svc,@facility,@dept,@cfgversion,@stage,'POSTED',@at,@lab,N'Tiêu hao giả lập theo cấu hình được bảo toàn');
 SET @cons=SCOPE_IDENTITY();
 DECLARE linecur CURSOR LOCAL FAST_FORWARD FOR SELECT maItem,soLuongDinhMuc,donVi,basis FROM DichVuVatTuHaoPhiDong WHERE maCauHinh=@cfg ORDER BY id;
 OPEN linecur; FETCH NEXT FROM linecur INTO @item,@qty,@unit,@basis;
 WHILE @@FETCH_STATUS=0
 BEGIN
  SET @stock=NULL;
  SELECT TOP 1 @stock=id,@before=soLuongTon,@cost=giaNhap FROM TonKho WHERE maKho=@wh AND maItem=@item AND soLuongTon>=@qty AND createdAt<=@at ORDER BY hanSuDung,createdAt,id;
  IF @stock IS NULL THROW 51000,'Insufficient dated stock for investigation consumption',1;
  INSERT TuTrucTieuHaoDong(maTieuHao,maKho,maItem,soLuongDinhMuc,soLuongThucTe,donVi,basis,trangThai) VALUES(@cons,@wh,@item,@qty,@qty,@unit,@basis,'POSTED');
  SET @line=SCOPE_IDENTITY();
  INSERT TuTrucTieuHaoLo(maDong,maTonKho,soLuong,donGia) VALUES(@line,@stock,@qty,@cost);
  UPDATE TonKho SET soLuongTon=soLuongTon-@qty WHERE id=@stock;
  INSERT InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt,createdBy)
  VALUES(@wh,@item,@stock,'XUAT_THU_THUAT',-@qty,@before,@before-@qty,@at,CONCAT('TH:',@cons),@at,@lab);
  INSERT TuTrucNhuCauBu(maTieuHaoDong,maCoSo,maKhoa,maKho,maItem,soLuongCoTheBu,createdAt) VALUES(@line,@facility,@dept,@wh,@item,@qty,@at);
  FETCH NEXT FROM linecur INTO @item,@qty,@unit,@basis;
 END;
 CLOSE linecur; DEALLOCATE linecur;
 FETCH NEXT FROM consumecur INTO @order,@svc,@cfg,@dept,@wh,@cfgversion,@stage,@at;
END;
CLOSE consumecur; DEALLOCATE consumecur;
-- Pending and completed stock transfers to each mapped cabinet.
DECLARE @deststock INT,@destbefore DECIMAL(18,4),@transferline INT,@allocation INT,@action BIGINT,@receiver INT,@demand BIGINT;
DECLARE cabinetcur CURSOR LOCAL FAST_FORWARD FOR SELECT maKhoa,maKho FROM TuTrucKhoKhoa WHERE maCoSo=@facility ORDER BY id;
OPEN cabinetcur; FETCH NEXT FROM cabinetcur INTO @dept,@wh;
WHILE @@FETCH_STATUS=0
BEGIN
 SELECT TOP 1 @receiver=n.id FROM NhanVien n JOIN NhanVienKhoa nk ON nk.maNhanVien=n.id AND nk.isDeleted=0 WHERE nk.maKhoa=@dept AND n.isDeleted=0 AND n.username<>'admin' ORDER BY n.id;
 SET @i=1;
 WHILE @i<=3
 BEGIN
  SET @at=CASE WHEN @i=3 THEN CAST('20261220 18:00' AS DATETIME2) ELSE CAST('20261220 08:00' AS DATETIME2) END;
  SET @qty=20; SET @item=16;
  INSERT PhieuXuatKho(soPhieuXuat,maKhoXuat,loaiXuat,maKhoNhan,ngayXuat,tongTien,trangThaiNoiBo,ghiChu,createdAt,createdBy)
  VALUES(CONCAT('DEMO-CK-',@wh,'-',@i),@main,'XUAT_NOI_BO_KHOA_PHONG',@wh,@at,11000,
   CASE WHEN @i=1 THEN 'CHO_DUYET' WHEN @i=2 THEN 'DA_DUYET' ELSE 'DA_NHAN_HANG' END,N'Chuyển tủ trực giả lập',@at,@pharm);
  SET @px=SCOPE_IDENTITY();
  INSERT TuTrucChuyenKho(maPhieuXuat,maCoSo,maKhoa,trangThai,lyDo,createdAt,createdBy,approvedAt,approvedBy,issuedAt,issuedBy,receivedAt,receivedBy)
  VALUES(@px,@facility,@dept,CASE WHEN @i=1 THEN 'REQUESTED' WHEN @i=2 THEN 'APPROVED' ELSE 'RECEIVED' END,N'Nhập bù tủ trực demo',@at,@receiver,
  CASE WHEN @i>=2 THEN @at END,CASE WHEN @i>=2 THEN @admin END,CASE WHEN @i=3 THEN DATEADD(MINUTE,5,@at) END,CASE WHEN @i=3 THEN @pharm END,
  CASE WHEN @i=3 THEN DATEADD(MINUTE,10,@at) END,CASE WHEN @i=3 THEN @receiver END);
  INSERT TuTrucChuyenKhoDong(maPhieuXuat,maItem,soLuongYeuCau,soLuongDuyet,soLuongXuat,soLuongNhan,createdAt)
  VALUES(@px,@item,@qty,CASE WHEN @i>=2 THEN @qty ELSE 0 END,CASE WHEN @i=3 THEN @qty ELSE 0 END,CASE WHEN @i=3 THEN @qty ELSE 0 END,@at);
  SET @transferline=SCOPE_IDENTITY();
  INSERT TuTrucChuyenKhoThaoTac(maPhieuXuat,operationKey,hanhDong,createdAt,createdBy) VALUES(@px,NEWID(),'CREATE',@at,@receiver);
  IF @i>=2 INSERT TuTrucChuyenKhoThaoTac(maPhieuXuat,operationKey,hanhDong,createdAt,createdBy) VALUES(@px,NEWID(),'APPROVE',@at,@admin);
  IF @i=3
  BEGIN
   SELECT TOP 1 @stock=id,@before=soLuongTon,@cost=giaNhap FROM TonKho WHERE maKho=@main AND maItem=@item AND soLuongTon>=@qty ORDER BY createdAt,id;
   SELECT TOP 1 @deststock=id,@destbefore=soLuongTon FROM TonKho WHERE maKho=@wh AND maItem=@item AND soLo=(SELECT soLo FROM TonKho WHERE id=@stock) ORDER BY id;
   UPDATE TonKho SET soLuongTon=soLuongTon-@qty WHERE id=@stock;
   UPDATE TonKho SET soLuongTon=soLuongTon+@qty WHERE id=@deststock;
   INSERT ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdAt,createdBy) VALUES(@px,@item,@stock,@qty,@cost,@at,@pharm);
   INSERT TuTrucChuyenKhoLo(maDong,maTonKhoXuat,maTonKhoNhan,soLuongXuat,soLuongNhan,createdAt) VALUES(@transferline,@stock,@deststock,@qty,@qty,@at);
   SET @allocation=SCOPE_IDENTITY();
   INSERT TuTrucChuyenKhoThaoTac(maPhieuXuat,operationKey,hanhDong,createdAt,createdBy) VALUES(@px,NEWID(),'ISSUE',DATEADD(MINUTE,5,@at),@pharm);
   INSERT TuTrucChuyenKhoThaoTac(maPhieuXuat,operationKey,hanhDong,createdAt,createdBy) VALUES(@px,NEWID(),'RECEIVE',DATEADD(MINUTE,10,@at),@receiver);
   SET @action=SCOPE_IDENTITY();
   INSERT TuTrucChuyenKhoNhan(maThaoTac,maPhanBo,soLuongNhan,createdAt,createdBy) VALUES(@action,@allocation,@qty,DATEADD(MINUTE,10,@at),@receiver);
   INSERT InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt,createdBy)
   VALUES(@main,@item,@stock,'XUAT_CAP_PHAT_KHOA_PHONG',-@qty,@before,@before-@qty,DATEADD(MINUTE,5,@at),CONCAT('PX:',@px),@at,@pharm),
   (@wh,@item,@deststock,'NHAP',@qty,@destbefore,@destbefore+@qty,DATEADD(MINUTE,10,@at),CONCAT('PX:',@px),@at,@receiver);
  END;
  SET @i+=1;
 END;
 FETCH NEXT FROM cabinetcur INTO @dept,@wh;
END;
CLOSE cabinetcur; DEALLOCATE cabinetcur;
-- Claims reserve existing open replenishment demand without changing warehouse configuration.
SELECT TOP 1 @demand=id,@qty=soLuongCoTheBu FROM TuTrucNhuCauBu WHERE maKho=13 AND maItem=16 ORDER BY id;
SELECT TOP 1 @transferline=d.id FROM TuTrucChuyenKhoDong d JOIN TuTrucChuyenKho c ON c.maPhieuXuat=d.maPhieuXuat WHERE c.trangThai='APPROVED' AND c.maKhoa=4 AND d.maItem=16 ORDER BY d.id;
IF @demand IS NOT NULL AND @transferline IS NOT NULL
BEGIN
 INSERT TuTrucNhuCauBuClaim(maNhuCauBu,maDongChuyenKho,soLuongClaim,createdAt,createdBy) VALUES(@demand,@transferline,@qty,'20261220',@pharm);
 UPDATE TuTrucNhuCauBu SET soLuongDaClaim=@qty,trangThai='CLAIMED' WHERE id=@demand;
END;
-- Purchase orders, pending stocktakes (no approved adjustment without a corresponding ledger entry).
SET @i=1;
WHILE @i<=10
BEGIN
 SET @date=CASE WHEN @i<=7 THEN DATEFROMPARTS(2026,8+(@i-1)%5,5+@i) ELSE CAST('20261220' AS DATE) END;
 SELECT @cost=giaNhapMacDinh FROM Item WHERE id=3;
 INSERT DonDatHang(soDonDatHang,maNhaCungCap,ngayDat,tongTien,trangThai,createdAt,createdBy)
 VALUES(CONCAT('DEMO-DDH-',@i),@supplier,@date,100*@cost,CASE WHEN @i%3=0 THEN 'DA_DAT' ELSE 'CHO_DUYET' END,@date,@pharm);
 SET @pn=SCOPE_IDENTITY();
 INSERT ChiTietDonDatHang(maDonDatHang,maItem,soLuongDat,soLuongDaNhan,donGia,createdAt,createdBy) VALUES(@pn,3,100,0,@cost,@date,@pharm);
 INSERT KiemKe(maKho,ngayKiemKe,trangThai,ghiChu,createdAt,createdBy)
 VALUES(@main,'20261220 08:00',CASE WHEN @i%2=0 THEN 'DA_NOP' ELSE 'MOI_TAO' END,N'Kiểm kê demo; chờ duyệt điều chỉnh','20261220',@pharm);
 SET @pn=SCOPE_IDENTITY();
 INSERT KiemKeDem(maKiemKe,maTonKho,soLuongSoSach,soLuongThucTe,chenhLech,createdAt,createdBy)
 SELECT TOP 3 @pn,id,soLuongTon,soLuongTon-CASE WHEN @i%2=0 THEN 1 ELSE 0 END,-CASE WHEN @i%2=0 THEN 1 ELSE 0 END,'20261220',@pharm
 FROM TonKho WHERE maKho=@main AND soLuongTon>=1 ORDER BY id;
 SET @i+=1;
END;
-- Inpatient intake: distinct receiving visits avoid reusing the source visit.
DECLARE @source INT,@target INT;
SET @i=1;
WHILE @i<=9
BEGIN
 SELECT @source=id,@pid=patient,@kind=kind FROM #V WHERE seq=1983+@i;
 SELECT @doc=doctor,@dept=dept,@room=room,@svc=service FROM #Clinic WHERE kind=@kind;
 UPDATE LuotKham SET huongXuTri='NHAP_VIEN_NOI_TRU' WHERE id=@source;
 IF @i<=6
 BEGIN
  INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,maPhongKham,hinhThucDieuTri,trangThai,ngayKham,thoiGianTiepNhan,thoiGianBatDauKham,lyDoKham,doiTuongKham,createdAt,createdBy)
  VALUES(@pid,@doc,@facility,@dept,@room,'NOI_TRU','DANG_KHAM','20261220','20261220 14:00','20261220 14:10',N'Theo dõi nội trú giả lập','THU_PHI','20261220 14:00',@doc);
  SET @target=SCOPE_IDENTITY();
  INSERT PhanGiuongNoiTru(maLuotKham,tenBuong,maGiuong,ghiChu,dangSuDung,updatedAt,updatedBy)
  VALUES(@target,CONCAT(N'Buồng demo khoa ',@dept),CONCAT('DEMO-G',@i),N'Phân giường giả lập',1,'20261220 14:00',@doc);
  INSERT TiepNhanDieuTri(maLuotKhamNguon,maKhoaDich,loaiDieuTri,trangThai,chiDinhLuc,chiDinhBoi,tiepNhanLuc,tiepNhanBoi,maLuotKhamDich)
  VALUES(@source,@dept,'NOI_TRU','DA_TIEP_NHAN','20261220 13:00',@doc,'20261220 14:00',@doc,@target);
 END
 ELSE INSERT TiepNhanDieuTri(maLuotKhamNguon,maKhoaDich,loaiDieuTri,trangThai,chiDinhLuc,chiDinhBoi)
 VALUES(@source,@dept,'NOI_TRU','CHO_TIEP_NHAN','20261220 13:00',@doc);
 SET @i+=1;
END;
-- Refund ledger examples: receipt for overpayment, then a separate immutable refund.
INSERT PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu,ghiChu,soThu,createdAt,createdBy)
SELECT h.id,20000,DATEADD(MINUTE,126,h.ngayLap),'TIEN_MAT',@cash,N'Thu dư giả lập để minh họa hoàn tiền',CONCAT('DEMO-DU-',v.seq),h.ngayLap,@cash
FROM #V v JOIN HoaDon h ON h.maLuotKham=v.id WHERE v.seq IN(8,12,16);
INSERT PhieuHoanTra(maHoaDon,soTien,ngayHoan,phuongThuc,nguoiHoan,lyDo,requestId,createdAt,createdBy)
SELECT h.id,20000,DATEADD(MINUTE,140,h.ngayLap),'TIEN_MAT',@cash,N'Hoàn phần thu dư giả lập',NEWID(),h.ngayLap,@cash
FROM #V v JOIN HoaDon h ON h.maLuotKham=v.id WHERE v.seq IN(8,12,16);
UPDATE h SET soTienHoanTra=20000 FROM HoaDon h JOIN #V v ON h.maLuotKham=v.id WHERE v.seq IN(8,12,16);
INSERT NhatKyHoSoBenhAn(maLuotKham,maNhanVien,hanhDong,lyDo,thoiGian,maCoSo,maKhoa,loaiDoiTuong,maDoiTuong,ketQua,createdAt,createdBy)
SELECT l.id,l.maBacSi,N'DEMO_RECORD_CREATED',N'Tạo hồ sơ nghiệp vụ giả lập phục vụ báo cáo',l.thoiGianTiepNhan,l.maCoSo,l.maKhoa,'VISIT',CONVERT(VARCHAR,l.id),'SUCCESS',l.createdAt,@admin FROM LuotKham l;
-- Calculate five payroll periods with the same policy and aggregation used by the application.
SET @month=8;
WHILE @month<=12
BEGIN
 SET @date=DATEFROMPARTS(2026,@month,1);
 INSERT KyLuong(tenKy,thang,nam,tuNgay,denNgay,daChot,createdAt,createdBy)
 VALUES(CONCAT(N'Kỳ lương tháng ',@month,'/2026'),@month,2026,@date,EOMONTH(@date),0,@date,@admin);
 SET @pn=SCOPE_IDENTITY();
 INSERT BangLuong(maKyLuong,maNhanVien,luongCoBan,heSoLuong,tongPhuCap,tongThuLaoKham,tongKhauTru,thucLinh,createdAt,createdBy)
 SELECT @pn,n.id,n.luongCoBan,n.heSoLuong,a.allowance,a.fee,a.deduction,n.luongCoBan*n.heSoLuong+a.allowance+a.fee-a.deduction,@date,@admin
 FROM NhanVien n
 OUTER APPLY(SELECT COUNT_BIG(*) visits FROM LuotKham v WHERE v.maBacSi=n.id AND v.isDeleted=0 AND v.thoiGianTiepNhan>=@date AND v.thoiGianTiepNhan<DATEADD(MONTH,1,@date)) comm
 OUTER APPLY(SELECT COUNT_BIG(*) totalRecords,
 ISNULL(SUM(CASE WHEN c.trangThai IN('VANG_MAT','NGHI_KHONG_PHEP') THEN 1 ELSE 0 END),0) absentDays,
 ISNULL(SUM(CASE WHEN c.trangThai NOT IN('VANG_MAT','NGHI_KHONG_PHEP','NGHI_PHEP') THEN c.soGioDiMuon+c.soGioVeSom ELSE 0 END),0) lateEarlyHours,
 ISNULL(SUM(CASE WHEN c.trangThai NOT IN('VANG_MAT','NGHI_KHONG_PHEP','NGHI_PHEP') THEN c.soGioLam ELSE 0 END),0) workedHours
 FROM ChamCong c JOIN LichLamViec l ON l.id=c.maLichLamViec AND l.isDeleted=0 WHERE l.maNhanVien=n.id AND c.isDeleted=0 AND l.ngayLamViec>=@date AND l.ngayLamViec<DATEADD(MONTH,1,@date)) att
 OUTER APPLY(SELECT TOP 1 cfg.* FROM CauHinhThamSoLuong cfg WHERE cfg.isDeleted=0 AND cfg.hoatDong=1
 AND (cfg.maVaiTro IS NULL OR EXISTS(SELECT 1 FROM NhanVienVaiTro r WHERE r.maNhanVien=n.id AND r.maVaiTro=cfg.maVaiTro AND r.isDeleted=0))
 AND (cfg.maKhoa IS NULL OR EXISTS(SELECT 1 FROM NhanVienKhoa k WHERE k.maNhanVien=n.id AND k.maKhoa=cfg.maKhoa AND k.isDeleted=0))
 ORDER BY CASE WHEN cfg.maVaiTro IS NOT NULL AND cfg.maKhoa IS NOT NULL THEN 0 WHEN cfg.maVaiTro IS NOT NULL THEN 1 WHEN cfg.maKhoa IS NOT NULL THEN 2 ELSE 3 END,cfg.id) pol
 CROSS APPLY(VALUES(
 ISNULL(n.phuCap,0)+ROUND(CASE WHEN att.workedHours>COALESCE(pol.soGioCongChuan,208) THEN (att.workedHours-COALESCE(pol.soGioCongChuan,208))*(n.luongCoBan/COALESCE(pol.soGioCongChuan,208))*COALESCE(pol.heSoTangCa,1.5) ELSE 0 END,0)
 +CASE WHEN att.totalRecords>0 AND att.absentDays=0 AND att.lateEarlyHours=0 THEN COALESCE(pol.thuongChuyenCan,0) ELSE 0 END,
 comm.visits*COALESCE(pol.donGiaLuotKham,30000),
 ROUND(n.luongCoBan/COALESCE(pol.soGioCongChuan,208)*att.lateEarlyHours+n.luongCoBan/COALESCE(pol.soNgayCongChuan,26)*att.absentDays+n.luongCoBan*COALESCE(pol.tyLeBhxh,0),0)
 )) a(allowance,fee,deduction)
 WHERE n.isDeleted=0 AND n.hoatDong=1;
 -- December is intentionally kept open, even though preliminary salary rows exist.
 IF @month<12 UPDATE KyLuong SET daChot=1 WHERE id=@pn;
 SET @month+=1;
END;
IF EXISTS(SELECT 1 FROM KyLuong WHERE nam=2026 AND thang=12 AND daChot<>0) THROW 51000,'December payroll must stay open',1;
IF EXISTS(SELECT 1 FROM TonKho WHERE soLuongTon<0) THROW 51000,'Negative inventory',1;

COMMIT;
END TRY BEGIN CATCH
IF @@TRANCOUNT>0 ROLLBACK;
THROW;
END CATCH;
