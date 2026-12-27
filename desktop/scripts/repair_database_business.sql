SET NOCOUNT ON; SET XACT_ABORT ON;
SET QUOTED_IDENTIFIER ON; SET ANSI_NULLS ON; SET ANSI_WARNINGS ON;
SET ANSI_PADDING ON; SET CONCAT_NULL_YIELDS_NULL ON; SET ARITHABORT ON; SET NUMERIC_ROUNDABORT OFF;
IF DB_NAME()<>'clinicDb_Demo' THROW 51000,'Isolated demo database required',1;
DECLARE @Apply bit=__APPLY__,@Now datetime2=DATEADD(hour,7,SYSUTCDATETIME()),
 @Admin int=(SELECT id FROM NhanVien WHERE username='admin' AND isDeleted=0),
 @Run varchar(50)='DEMO-BUSINESS-REPAIR-20261226';
CREATE TABLE #Changes(action varchar(100),quantity bigint);
CREATE TABLE #Clinical(id int PRIMARY KEY);
BEGIN TRY
BEGIN TRAN;
DECLARE @Lock int;
EXEC @Lock=sys.sp_getapplock @Resource='Demo:business-reconciliation',@LockMode='Exclusive',@LockOwner='Transaction',@LockTimeout=5000;
IF @Lock<0 THROW 51000,'Cannot lock demo reconciliation',1;
IF EXISTS(SELECT 1 FROM SinhHieu s JOIN LuotKham l ON l.id=s.maLuotKham WHERE s.isDeleted=0 AND l.emrLocked=1
 AND s.canNang>0 AND s.chieuCao>0 AND (s.bmi IS NULL OR ABS(s.bmi-ROUND(s.canNang/POWER(s.chieuCao/100.0,2),2))>0.1))
 THROW 51000,'A BMI correction requires reopening a signed record',1;
INSERT #Clinical SELECT DISTINCT maLuotKham FROM SinhHieu WHERE isDeleted=0 AND canNang>0 AND chieuCao>0
 AND (bmi IS NULL OR ABS(bmi-ROUND(canNang/POWER(chieuCao/100.0,2),2))>0.1);
UPDATE SinhHieu SET bmi=ROUND(canNang/POWER(chieuCao/100.0,2),2),updatedAt=@Now,updatedBy=@Admin,version=version+1
WHERE isDeleted=0 AND canNang>0 AND chieuCao>0 AND (bmi IS NULL OR ABS(bmi-ROUND(canNang/POWER(chieuCao/100.0,2),2))>0.1);
INSERT #Changes VALUES('bmi_derived_from_existing_measurements',@@ROWCOUNT);

-- Correct execution ordering while retaining sample times and result values.
IF EXISTS(SELECT 1 FROM ChiDinhDichVu c JOIN DanhMucDichVu d ON d.id=c.maDichVu JOIN LuotKham l ON l.id=c.maLuotKham
 WHERE c.isDeleted=0 AND d.loaiDichVu='XET_NGHIEM' AND c.thoiGianThucHien<c.thoiGianKetThucLayMau
 AND (l.emrLocked=1 OR c.thoiGianKetThucLayMau>c.thoiGianTraKetQua))
 THROW 51000,'Cannot reconcile laboratory timing without changing a signed record or result time',1;
INSERT #Clinical SELECT DISTINCT c.maLuotKham FROM ChiDinhDichVu c JOIN DanhMucDichVu d ON d.id=c.maDichVu
 WHERE c.isDeleted=0 AND d.loaiDichVu='XET_NGHIEM' AND c.thoiGianThucHien<c.thoiGianKetThucLayMau
 AND NOT EXISTS(SELECT 1 FROM #Clinical a WHERE a.id=c.maLuotKham);
UPDATE c SET thoiGianThucHien=c.thoiGianKetThucLayMau,updatedAt=@Now,updatedBy=@Admin,version=c.version+1
FROM ChiDinhDichVu c JOIN DanhMucDichVu d ON d.id=c.maDichVu
WHERE c.isDeleted=0 AND d.loaiDichVu='XET_NGHIEM' AND c.thoiGianThucHien<c.thoiGianKetThucLayMau;
INSERT #Changes VALUES('laboratory_execution_time_reconciled',@@ROWCOUNT);

INSERT TuTrucTieuHao(maChiDinhDichVu,operationKey,maDichVu,maCoSo,maKhoa,configVersion,triggerStage,trangThai,executedAt,createdBy,reason)
SELECT c.id,NEWID(),c.maDichVu,l.maCoSo,l.maKhoa,NULL,'RESULT','NO_DEFINITION',@Now,@Admin,
 N'Đối soát dữ liệu demo: dịch vụ chưa có định mức; không phát sinh xuất vật tư.'
FROM ChiDinhDichVu c JOIN LuotKham l ON l.id=c.maLuotKham
WHERE c.isDeleted=0 AND c.trangThai='DA_DUYET_KET_QUA'
 AND NOT EXISTS(SELECT 1 FROM TuTrucTieuHao t WHERE t.maChiDinhDichVu=c.id)
 AND NOT EXISTS(SELECT 1 FROM DichVuVatTuHaoPhi cfg WHERE cfg.maDichVu=c.maDichVu AND cfg.maCoSo=l.maCoSo);
INSERT #Changes VALUES('consumption_no_definition_events_added',@@ROWCOUNT);

UPDATE ChamCong SET soGioLam=CASE WHEN thoiGianCheckIn IS NULL OR thoiGianCheckOut IS NULL THEN 0 ELSE ROUND(DATEDIFF(minute,thoiGianCheckIn,thoiGianCheckOut)/60.0,2) END,
 updatedAt=@Now,updatedBy=@Admin,version=version+1
WHERE isDeleted=0 AND ABS(ISNULL(soGioLam,0)-CASE WHEN thoiGianCheckIn IS NULL OR thoiGianCheckOut IS NULL THEN 0 ELSE ROUND(DATEDIFF(minute,thoiGianCheckIn,thoiGianCheckOut)/60.0,2) END)>0.01;
INSERT #Changes VALUES('attendance_derived_hours_reconciled',@@ROWCOUNT);
UPDATE LichLamViec SET trangThai=CASE WHEN trangThai='CHUA_DIEM_DANH' THEN 'LAM_VIEC' ELSE trangThai END,
 nguonLich=CASE WHEN nguonLich='QUAN_LY' THEN 'PHAT_SINH_THU_CONG' ELSE nguonLich END,updatedAt=@Now,updatedBy=@Admin,version=version+1
WHERE isDeleted=0 AND (trangThai='CHUA_DIEM_DANH' OR nguonLich='QUAN_LY');
INSERT #Changes VALUES('roster_codes_normalized',@@ROWCOUNT);
IF EXISTS(SELECT 1 FROM LuotKham WHERE isDeleted=0 AND emrLocked=1 AND huongXuTri IN('CHO_VE','NHAP_VIEN','CHUYEN_TUYEN'))
 THROW 51000,'Legacy disposition belongs to a signed record',1;
INSERT #Clinical SELECT id FROM LuotKham l WHERE isDeleted=0 AND huongXuTri IN('CHO_VE','NHAP_VIEN','CHUYEN_TUYEN') AND NOT EXISTS(SELECT 1 FROM #Clinical a WHERE a.id=l.id);
UPDATE LuotKham SET huongXuTri=CASE huongXuTri WHEN 'CHO_VE' THEN 'CHO_VE_TOA' WHEN 'NHAP_VIEN' THEN 'NHAP_VIEN_NOI_TRU' WHEN 'CHUYEN_TUYEN' THEN 'CHUYEN_TUYEN_TREN' END,
 updatedAt=@Now,updatedBy=@Admin,version=version+1
WHERE isDeleted=0 AND huongXuTri IN('CHO_VE','NHAP_VIEN','CHUYEN_TUYEN');
INSERT #Changes VALUES('visit_disposition_codes_normalized',@@ROWCOUNT);

-- DA_DEN means arrived; it does not assert that an examination has taken place.
UPDATE LichHen SET trangThai='DA_DEN',updatedAt=@Now,updatedBy=@Admin,version=version+1 WHERE isDeleted=0 AND trangThai='DA_DEN_KHAM';
INSERT #Changes VALUES('appointment_arrival_codes_normalized',@@ROWCOUNT);
-- Recover only one-to-one links with matching patient, doctor, facility, department and date.
SELECT a.id appointmentId,l.id visitId INTO #Candidates FROM LichHen a
JOIN LuotKham l ON l.maBenhNhan=a.maBenhNhan AND l.maBacSi=a.maBacSi AND l.maCoSo=a.maCoSo AND l.maKhoa=a.maKhoa
 AND l.ngayKham=CAST(a.thoiGianBatDau AS date) AND l.isDeleted=0 AND l.maLichHen IS NULL AND l.emrLocked=0
WHERE a.isDeleted=0 AND a.trangThai='DA_DEN' AND NOT EXISTS(SELECT 1 FROM LuotKham v WHERE v.maLichHen=a.id AND v.isDeleted=0);
SELECT c.* INTO #Links FROM #Candidates c WHERE (SELECT COUNT(*) FROM #Candidates p WHERE p.appointmentId=c.appointmentId)=1 AND (SELECT COUNT(*) FROM #Candidates p WHERE p.visitId=c.visitId)=1;
INSERT #Clinical SELECT visitId FROM #Links x WHERE NOT EXISTS(SELECT 1 FROM #Clinical a WHERE a.id=x.visitId);
UPDATE l SET maLichHen=x.appointmentId,updatedAt=@Now,updatedBy=@Admin,version=l.version+1 FROM LuotKham l JOIN #Links x ON x.visitId=l.id;
INSERT #Changes VALUES('unambiguous_appointment_visit_links_restored',@@ROWCOUNT);
UPDATE a SET trangThai='HOAN_THANH',updatedAt=@Now,updatedBy=@Admin,version=a.version+1 FROM LichHen a JOIN #Links x ON x.appointmentId=a.id JOIN LuotKham l ON l.id=x.visitId WHERE l.trangThai='HOAN_THANH';

INSERT NhatKyHoSoBenhAn(maLuotKham,maNhanVien,hanhDong,lyDo,thoiGian,maCoSo,maKhoa,loaiDoiTuong,maDoiTuong,ketQua,createdAt,createdBy,correlationId,occurredAtUtc)
SELECT l.id,@Admin,N'DEMO_DATA_RECONCILED',N'Đối soát dữ liệu dẫn xuất, mã nghiệp vụ và liên kết; không ký thay bác sĩ.',@Now,l.maCoSo,l.maKhoa,'VISIT',CONVERT(varchar,l.id),'SUCCESS',@Now,@Admin,@Run,SYSUTCDATETIME()
FROM LuotKham l JOIN #Clinical a ON a.id=l.id;
INSERT NhatKyHeThong(maNhanVien,hanhDong,chiTiet,thoiGian,createdAt,createdBy,ketQua,loaiDoiTuong,maDoiTuong,correlationId,occurredAtUtc)
VALUES(@Admin,N'DEMO_BUSINESS_DATA_REPAIRED',N'Đối soát toàn bộ database demo: BMI, trình tự lấy mẫu, sự kiện tiêu hao, giờ công, trạng thái và liên kết lịch hẹn.',@Now,@Now,@Admin,'SUCCESS','DATABASE','clinicDb_Demo',@Run,SYSUTCDATETIME());

__VALIDATION__
SELECT @Apply applied,@Now asOfVietnam,(SELECT action,quantity FROM #Changes FOR JSON PATH) changes,
 (SELECT checkName,failures FROM #Checks WHERE failures>0 FOR JSON PATH) unresolved,
 (SELECT COUNT(*) FROM #Checks) checksRun FOR JSON PATH,WITHOUT_ARRAY_WRAPPER;
IF @Apply=1 COMMIT; ELSE ROLLBACK;
END TRY
BEGIN CATCH
 IF @@TRANCOUNT>0 ROLLBACK;
 THROW;
END CATCH;
