-- Dữ liệu giả thêm cho video bản máy tính. Chỉ chạy trên database demo.
SET NOCOUNT ON; SET XACT_ABORT ON; SET QUOTED_IDENTIFIER ON;
IF DB_NAME() <> N'clinicDb_VideoDemo' BEGIN RAISERROR(N'Không phải database demo.',16,1); SET NOEXEC ON; END
GO
DECLARE @lan INT = (SELECT TOP 1 id FROM dbo.BenhNhan WHERE dienThoai='0900000001');
DECLARE @nay DATETIME2 = SYSDATETIME();
-- Giờ hẹn ở mốc nửa giờ vừa qua: ứng dụng không gọi người đến trước giờ hẹn.
DECLARE @hen DATETIME2 = DATEADD(MINUTE, -(DATEPART(MINUTE,@nay) % 30), DATEADD(SECOND, -DATEPART(SECOND,@nay), @nay));
SET @hen = DATEADD(NANOSECOND, -DATEPART(NANOSECOND,@hen), @hen);
-- Lịch hẹn hôm nay của chị Lan, để cảnh lịch hẹn bấm «Tiếp đón ngay».
INSERT dbo.LichHen(maBenhNhan,maBacSi,maCoSo,maKhoa,thoiGianBatDau,thoiGianKetThuc,trangThai,lyDo,nguonDat,chiPhiGiuCho,daThanhToanGiuCho,createdAt)
VALUES (@lan,2,1,2,@hen,DATEADD(MINUTE,30,@hen),'DA_XAC_NHAN',N'Sốt, đau họng hai ngày','ONLINE',0,0,DATEADD(DAY,-2,@nay));
-- Phòng Nội tổng quát (id 9) để trống cho chị Lan được gọi ngay; người đang chờ ở đó chuyển sang phòng Tai mũi họng.
UPDATE dbo.LuotKham SET maPhongKham=14, maBacSi=5 WHERE maPhongKham=9 AND trangThai='CHO_KHAM' AND ngayKham=CAST(@nay AS DATE) AND maBenhNhan<>@lan;
-- Ba phòng khác đang khám, để màn hình chờ có số.
;WITH c AS (SELECT id, ROW_NUMBER() OVER (PARTITION BY maPhongKham ORDER BY thoiGianTiepNhan) n
  FROM dbo.LuotKham WHERE trangThai='CHO_KHAM' AND ngayKham=CAST(@nay AS DATE) AND maBenhNhan<>@lan AND maPhongKham<>9)
UPDATE dbo.LuotKham SET trangThai='DANG_KHAM', thoiGianBatDauKham=@nay WHERE id IN (SELECT id FROM c WHERE n=1);
GO
-- Một đơn nghỉ đã duyệt trong tuần tới (bác sĩ Yến), để cảnh xếp lịch trực hiện cảnh báo «Có ngày nghỉ phép».
SET QUOTED_IDENTIFIER ON; SET NOCOUNT ON;
DECLARE @tu DATE = DATEADD(DAY, 4, CAST(SYSDATETIME() AS DATE));
INSERT dbo.NghiPhep(maNhanVien,maCoSo,loaiNghiPhep,tuNgay,denNgay,lyDo,trangThai,nguoiDuyet,duyetLuc,createdAt,createdBy)
VALUES (4,1,'PHEP_NAM',@tu,DATEADD(DAY,1,@tu),N'Dự hội thảo chuyên môn.','DA_DUYET',1,SYSDATETIME(),SYSDATETIME(),4);
DELETE dbo.LichLamViec WHERE maNhanVien=4 AND ngayLamViec BETWEEN @tu AND DATEADD(DAY,1,@tu) AND id NOT IN (SELECT maLichLamViec FROM dbo.ChamCong WHERE maLichLamViec IS NOT NULL);
GO
