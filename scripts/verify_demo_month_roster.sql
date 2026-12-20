SET NOCOUNT ON;
IF DB_NAME()<>'clinicDb_Demo' THROW 51000,'Demo database required',1;
DECLARE @Now datetime2=CAST(SYSUTCDATETIME() AT TIME ZONE 'UTC' AT TIME ZONE 'SE Asia Standard Time' AS datetime2);
DECLARE @First date=DATEFROMPARTS(YEAR(@Now),MONTH(@Now),1),@Last date=EOMONTH(@Now),@Today date=CAST(@Now AS date);
CREATE TABLE #Bounds(id int,employee int,workDate date,starts datetime2,ends datetime2,night bit);
INSERT #Bounds
SELECT l.id,l.maNhanVien,l.ngayLamViec,
 DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS time),s.gioBatDau),CAST(l.ngayLamViec AS datetime2)),
 DATEADD(DAY,CASE WHEN s.gioKetThuc<=s.gioBatDau THEN 1 ELSE 0 END,
 DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS time),s.gioKetThuc),CAST(l.ngayLamViec AS datetime2))),
 CASE WHEN s.gioKetThuc<s.gioBatDau THEN 1 ELSE 0 END
FROM LichLamViec l JOIN CaTruc s ON s.id=l.maCaTruc
WHERE l.isDeleted=0 AND l.ngayLamViec BETWEEN @First AND @Last AND l.trangThai NOT IN('NGHI','HUY');
CREATE TABLE #Issues(checkName varchar(100),failures bigint);
INSERT #Issues
SELECT 'duplicate_employee_day',COUNT_BIG(*) FROM(SELECT employee,workDate FROM #Bounds GROUP BY employee,workDate HAVING COUNT(*)>1) x
UNION ALL SELECT 'duplicate_attendance',COUNT_BIG(*) FROM(SELECT c.maLichLamViec FROM ChamCong c JOIN #Bounds b ON b.id=c.maLichLamViec WHERE c.isDeleted=0 GROUP BY c.maLichLamViec HAVING COUNT(*)>1) x
UNION ALL SELECT 'schedule_outside_employment',COUNT_BIG(*) FROM #Bounds b JOIN NhanVien n ON n.id=b.employee
 WHERE b.workDate<n.ngayVaoLam OR b.workDate>=n.ngayNghiViec OR n.isDeleted=1 OR n.hoatDong=0
UNION ALL SELECT 'missing_attendance_for_started_shift',COUNT_BIG(*) FROM #Bounds b
 WHERE b.starts<=@Now AND NOT EXISTS(SELECT 1 FROM ChamCong c WHERE c.maLichLamViec=b.id AND c.isDeleted=0)
UNION ALL SELECT 'future_attendance',COUNT_BIG(*) FROM #Bounds b JOIN ChamCong c ON c.maLichLamViec=b.id AND c.isDeleted=0
 WHERE b.starts>@Now OR c.thoiGianCheckIn>@Now OR c.thoiGianCheckOut>@Now
UNION ALL SELECT 'night_without_next_day_rest',COUNT_BIG(*) FROM #Bounds b JOIN #Bounds nextDay
 ON nextDay.employee=b.employee AND nextDay.workDate=DATEADD(DAY,1,b.workDate) WHERE b.night=1
UNION ALL SELECT 'overlapping_shifts',COUNT_BIG(*) FROM #Bounds a JOIN #Bounds b ON a.employee=b.employee AND a.id<b.id
 WHERE a.starts<b.ends AND b.starts<a.ends
UNION ALL SELECT 'invalid_hours',COUNT_BIG(*) FROM #Bounds b JOIN ChamCong c ON c.maLichLamViec=b.id AND c.isDeleted=0
 WHERE c.soGioLam<>CASE WHEN c.thoiGianCheckIn IS NULL OR c.thoiGianCheckOut IS NULL THEN 0 ELSE ROUND(DATEDIFF(MINUTE,c.thoiGianCheckIn,c.thoiGianCheckOut)/60.0,2) END
 OR c.thoiGianCheckOut<c.thoiGianCheckIn OR c.soGioLam<0
UNION ALL SELECT 'invalid_department',COUNT_BIG(*) FROM #Bounds b JOIN LichLamViec l ON l.id=b.id
 WHERE NOT EXISTS(SELECT 1 FROM NhanVienKhoa nk JOIN Khoa k ON k.id=nk.maKhoa
 WHERE nk.maNhanVien=b.employee AND nk.maKhoa=l.maKhoa AND nk.isDeleted=0 AND k.maCoSo=l.maCoSo AND k.isDeleted=0)
UNION ALL SELECT 'invalid_room',COUNT_BIG(*) FROM #Bounds b JOIN LichLamViec l ON l.id=b.id
 WHERE l.maPhongKham IS NOT NULL AND NOT EXISTS(SELECT 1 FROM PhongKham p WHERE p.id=l.maPhongKham AND p.maKhoa=l.maKhoa AND p.isDeleted=0)
UNION ALL SELECT 'current_payroll_closed',COUNT_BIG(*) FROM KyLuong WHERE nam=YEAR(@Now) AND thang=MONTH(@Now) AND isDeleted=0 AND daChot=1
UNION ALL SELECT 'month_end_not_scheduled',CASE WHEN EXISTS(SELECT 1 FROM #Bounds WHERE workDate=@Last) THEN 0 ELSE 1 END;
SELECT checkName,failures FROM #Issues ORDER BY checkName;
IF EXISTS(SELECT 1 FROM #Issues WHERE failures<>0) THROW 51000,'Monthly roster verification failed',1;
SELECT @Now asOfVietnam,@First fromDate,@Last throughDate,COUNT(*) schedules,
 (SELECT COUNT(*) FROM ChamCong c JOIN #Bounds b ON b.id=c.maLichLamViec WHERE c.isDeleted=0) attendance
FROM #Bounds;
SELECT n.username,s.tenCa,b.starts shiftStart,b.ends shiftEnd,c.thoiGianCheckIn,c.thoiGianCheckOut,c.trangThai
FROM #Bounds b JOIN LichLamViec l ON l.id=b.id JOIN NhanVien n ON n.id=b.employee JOIN CaTruc s ON s.id=l.maCaTruc
LEFT JOIN ChamCong c ON c.maLichLamViec=l.id AND c.isDeleted=0 WHERE b.workDate=@Today ORDER BY n.id;
DROP TABLE #Issues;
DROP TABLE #Bounds;
