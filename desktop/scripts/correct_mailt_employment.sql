-- Maintenance for a user-confirmed correction in the isolated synthetic database.
-- The caller owns one JDBC transaction, including payroll recalculation and validation.
SET NOCOUNT ON; SET XACT_ABORT ON;
SET QUOTED_IDENTIFIER ON; SET ANSI_NULLS ON; SET ANSI_WARNINGS ON;
SET ANSI_PADDING ON; SET CONCAT_NULL_YIELDS_NULL ON; SET ARITHABORT ON; SET NUMERIC_ROUNDABORT OFF;
IF DB_NAME()<>'clinicDb_Demo' THROW 51000,'Isolated demo database required',1;
DECLARE @Employee int,@OldExit date,@Version bigint,@Admin int,
 @Now datetime2=CAST(SYSUTCDATETIME() AT TIME ZONE 'UTC' AT TIME ZONE 'SE Asia Standard Time' AS datetime2);
SELECT @Employee=id,@OldExit=ngayNghiViec,@Version=version FROM NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE username='mailt' AND isDeleted=0;
SELECT @Admin=id FROM NhanVien WHERE username='admin' AND isDeleted=0;
IF @Employee IS NULL OR @OldExit IS NULL OR @Employee<>3 OR @OldExit<>'20261031' OR @Version<>__EXPECTED_VERSION__ OR @Admin IS NULL
 THROW 51000,'Employee source facts changed; regenerate the correction plan',1;
IF CAST(@Now AS date)<>'__TODAY__' THROW 51000,'Vietnam calendar date changed; regenerate the plan',1;
DECLARE @Lock int;
EXEC @Lock=sys.sp_getapplock @Resource='Demo:correct-mailt-employment',@LockMode='Exclusive',@LockOwner='Transaction',@LockTimeout=5000;
IF @Lock<0 THROW 51000,'Cannot lock employment correction',1;
CREATE TABLE #Context(employee int,actor int,asOfVietnam datetime2,previousExit date);
INSERT #Context VALUES(@Employee,@Admin,@Now,@OldExit);
CREATE TABLE #Changes(action varchar(100),quantity bigint);
SELECT * INTO #OldOtherEmployees FROM NhanVien WITH(HOLDLOCK) WHERE id<>@Employee;
SELECT * INTO #OldPeriods FROM KyLuong WITH(UPDLOCK,HOLDLOCK);
SELECT * INTO #AffectedPeriods FROM KyLuong WHERE isDeleted=0 AND denNgay>=@OldExit AND tuNgay<=CAST(@Now AS date);
SELECT * INTO #OldProtectedPayroll FROM BangLuong WITH(UPDLOCK,HOLDLOCK)
 WHERE maNhanVien<>@Employee OR maKyLuong NOT IN(SELECT id FROM #AffectedPeriods);
SELECT id,phuCapThuCong,thuLaoKhamThuCong,khauTruThuCong,
 CASE WHEN phuCapThuCong=1 THEN tongPhuCap END allowance,
 CASE WHEN thuLaoKhamThuCong=1 THEN tongThuLaoKham END fee,
 CASE WHEN khauTruThuCong=1 THEN tongKhauTru END deduction
INTO #OldManualAmounts FROM BangLuong WHERE maNhanVien=@Employee AND isDeleted=0;
SELECT * INTO #OldSchedules FROM LichLamViec WITH(UPDLOCK,HOLDLOCK);
SELECT * INTO #OldAttendance FROM ChamCong WITH(UPDLOCK,HOLDLOCK);

UPDATE NhanVien SET ngayNghiViec=NULL,lyDoNghiViec=NULL,updatedAt=SYSUTCDATETIME(),updatedBy=@Admin,version=version+1 WHERE id=@Employee;
INSERT #Changes VALUES('employee_exit_cleared',@@ROWCOUNT);
CREATE TABLE #Plan(workDate date PRIMARY KEY,shiftId int,facility int,department int,room int NULL);
__PLAN__
IF EXISTS(SELECT 1 FROM #Plan p WHERE p.workDate<@OldExit OR p.workDate>EOMONTH(@Now)
 OR NOT EXISTS(SELECT 1 FROM NhanVienKhoa nk JOIN Khoa k ON k.id=nk.maKhoa WHERE nk.maNhanVien=@Employee AND nk.maKhoa=p.department AND nk.isDeleted=0 AND k.maCoSo=p.facility AND k.isDeleted=0)
 OR NOT EXISTS(SELECT 1 FROM PhanQuyenCoSo pc WHERE pc.maNhanVien=@Employee AND pc.maCoSo=p.facility AND pc.isDeleted=0)
 OR NOT EXISTS(SELECT 1 FROM CaTruc c WHERE c.id=p.shiftId AND c.isDeleted=0 AND c.hoatDong=1)
 OR (p.room IS NOT NULL AND NOT EXISTS(SELECT 1 FROM PhongKham r WHERE r.id=p.room AND r.maKhoa=p.department AND r.isDeleted=0)))
 THROW 51000,'Invalid scope or shift in the generated plan',1;
INSERT LichLamViec(maNhanVien,maCaTruc,maCoSo,maKhoa,maPhongKham,ngayLamViec,trangThai,nguonLich,ghiChu,createdAt,createdBy)
SELECT @Employee,p.shiftId,p.facility,p.department,p.room,p.workDate,'LAM_VIEC','PHAT_SINH_THU_CONG',
 N'GIẢ LẬP — khôi phục vòng ca hiện có sau khi bỏ ngày nghỉ việc thử theo yêu cầu người dùng.',SYSUTCDATETIME(),@Admin
FROM #Plan p WHERE NOT EXISTS(SELECT 1 FROM LichLamViec l WHERE l.maNhanVien=@Employee AND l.ngayLamViec=p.workDate AND l.isDeleted=0);
INSERT #Changes VALUES('demo_schedules_added',@@ROWCOUNT);
INSERT ChamCong(maLichLamViec,thoiGianCheckIn,thoiGianCheckOut,trangThai,soGioLam,soGioDiMuon,soGioVeSom,createdAt,createdBy)
SELECT l.id,b.starts,CASE WHEN b.ends<=@Now THEN b.ends END,'DI_DUNG_GIO',
 CASE WHEN b.ends<=@Now THEN ROUND(DATEDIFF(minute,b.starts,b.ends)/60.0,2) ELSE 0 END,0,0,SYSUTCDATETIME(),@Admin
FROM LichLamViec l JOIN #Plan p ON p.workDate=l.ngayLamViec AND l.maNhanVien=@Employee
JOIN CaTruc c ON c.id=l.maCaTruc
CROSS APPLY(VALUES(DATEADD(second,DATEDIFF(second,CAST('00:00' AS time),c.gioBatDau),CAST(l.ngayLamViec AS datetime2)),
 DATEADD(day,CASE WHEN c.gioKetThuc<=c.gioBatDau THEN 1 ELSE 0 END,
 DATEADD(second,DATEDIFF(second,CAST('00:00' AS time),c.gioKetThuc),CAST(l.ngayLamViec AS datetime2))))) b(starts,ends)
WHERE l.isDeleted=0 AND b.starts<=@Now AND NOT EXISTS(SELECT 1 FROM ChamCong a WHERE a.maLichLamViec=l.id AND a.isDeleted=0);
INSERT #Changes VALUES('elapsed_demo_attendance_added',@@ROWCOUNT);
INSERT BangLuong(maKyLuong,maNhanVien,createdBy)
SELECT k.id,@Employee,@Admin FROM #AffectedPeriods k
WHERE NOT EXISTS(SELECT 1 FROM BangLuong b WHERE b.maKyLuong=k.id AND b.maNhanVien=@Employee AND b.isDeleted=0);
INSERT #Changes VALUES('missing_employee_payroll_lines_added',@@ROWCOUNT);
INSERT NhatKyHeThong(maNhanVien,hanhDong,chiTiet,thoiGian,createdAt,createdBy,ketQua,loaiDoiTuong,maDoiTuong,correlationId,occurredAtUtc)
VALUES(@Admin,N'DEMO_EMPLOYMENT_CORRECTED',
 N'Theo xác nhận của người dùng: bỏ ngày nghỉ việc 31/10/2026 và lý do nghỉ của mailt; khôi phục vòng ca giả lập, chấm công ca đã qua và tính lại riêng lương mailt ở kỳ bị ảnh hưởng. Giữ nguyên trạng thái chốt kỳ.',
 @Now,SYSUTCDATETIME(),@Admin,'SUCCESS','EMPLOYEE',CONVERT(varchar,@Employee),'MAILT-EMPLOYMENT-20261226',SYSUTCDATETIME());
