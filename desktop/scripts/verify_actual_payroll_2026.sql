SET NOCOUNT ON;
IF DB_NAME()<>'clinicDb_Demo' THROW 51000,'Demo database required',1;
CREATE TABLE #HrIssues(checkName VARCHAR(100),failures BIGINT);
INSERT #HrIssues
SELECT 'four_shift_types_used',ABS(COUNT(DISTINCT maCaTruc)-4) FROM LichLamViec WHERE isDeleted=0
UNION ALL SELECT 'multiple_shifts_same_day',COUNT_BIG(*) FROM(SELECT maNhanVien,ngayLamViec FROM LichLamViec WHERE isDeleted=0 GROUP BY maNhanVien,ngayLamViec HAVING COUNT(*)>1) x
UNION ALL SELECT 'schedule_before_hire_or_after_exit',COUNT_BIG(*) FROM LichLamViec l JOIN NhanVien n ON n.id=l.maNhanVien WHERE l.isDeleted=0 AND ((n.ngayVaoLam IS NOT NULL AND l.ngayLamViec<n.ngayVaoLam) OR(n.ngayNghiViec IS NOT NULL AND l.ngayLamViec>=n.ngayNghiViec))
UNION ALL SELECT 'schedule_outside_range',COUNT_BIG(*) FROM LichLamViec WHERE isDeleted=0 AND (ngayLamViec<'20260801' OR ngayLamViec>'20261220')
UNION ALL SELECT 'schedule_invalid_department',COUNT_BIG(*) FROM LichLamViec l WHERE l.isDeleted=0 AND NOT EXISTS(SELECT 1 FROM NhanVienKhoa n WHERE n.maNhanVien=l.maNhanVien AND n.maKhoa=l.maKhoa AND n.isDeleted=0)
UNION ALL SELECT 'schedule_invalid_room',COUNT_BIG(*) FROM LichLamViec l JOIN PhongKham p ON p.id=l.maPhongKham WHERE l.isDeleted=0 AND p.maKhoa<>l.maKhoa
UNION ALL SELECT 'schedule_inactive_shift',COUNT_BIG(*) FROM LichLamViec l JOIN CaTruc c ON c.id=l.maCaTruc WHERE l.isDeleted=0 AND (c.isDeleted=1 OR c.hoatDong=0)
UNION ALL SELECT 'night_next_day_not_off',COUNT_BIG(*) FROM LichLamViec l JOIN CaTruc c ON c.id=l.maCaTruc JOIN LichLamViec n ON n.maNhanVien=l.maNhanVien AND n.ngayLamViec=DATEADD(DAY,1,l.ngayLamViec) AND n.isDeleted=0 WHERE l.isDeleted=0 AND c.gioKetThuc<c.gioBatDau
UNION ALL SELECT 'missing_historical_attendance',COUNT_BIG(*) FROM LichLamViec l WHERE l.isDeleted=0 AND l.ngayLamViec<'20261220' AND NOT EXISTS(SELECT 1 FROM ChamCong c WHERE c.maLichLamViec=l.id AND c.isDeleted=0)
UNION ALL SELECT 'duplicate_attendance',COUNT_BIG(*) FROM(SELECT maLichLamViec FROM ChamCong WHERE isDeleted=0 GROUP BY maLichLamViec HAVING COUNT(*)>1) x
UNION ALL SELECT 'attendance_on_report_day_or_later',COUNT_BIG(*) FROM ChamCong c JOIN LichLamViec l ON l.id=c.maLichLamViec WHERE c.isDeleted=0 AND l.ngayLamViec>='20261220'
UNION ALL SELECT 'attendance_checkin_date',COUNT_BIG(*) FROM ChamCong c JOIN LichLamViec l ON l.id=c.maLichLamViec WHERE c.isDeleted=0 AND c.thoiGianCheckIn IS NOT NULL AND CAST(c.thoiGianCheckIn AS DATE)<>l.ngayLamViec
UNION ALL SELECT 'attendance_checkout_date',COUNT_BIG(*) FROM ChamCong c JOIN LichLamViec l ON l.id=c.maLichLamViec JOIN CaTruc s ON s.id=l.maCaTruc WHERE c.isDeleted=0 AND c.thoiGianCheckOut IS NOT NULL AND CAST(c.thoiGianCheckOut AS DATE)<>DATEADD(DAY,CASE WHEN s.gioKetThuc<s.gioBatDau THEN 1 ELSE 0 END,l.ngayLamViec)
UNION ALL SELECT 'attendance_hours',COUNT_BIG(*) FROM ChamCong c WHERE c.isDeleted=0 AND c.soGioLam<>CASE WHEN c.thoiGianCheckIn IS NULL OR c.thoiGianCheckOut IS NULL THEN 0 ELSE ROUND(DATEDIFF(MINUTE,c.thoiGianCheckIn,c.thoiGianCheckOut)/60.0,2) END
UNION ALL SELECT 'attendance_negative_or_backwards',COUNT_BIG(*) FROM ChamCong WHERE isDeleted=0 AND (soGioLam<0 OR thoiGianCheckOut<thoiGianCheckIn OR (thoiGianCheckOut IS NOT NULL AND thoiGianCheckIn IS NULL))
UNION ALL SELECT 'leave_absent_hours_or_timestamps',COUNT_BIG(*) FROM ChamCong WHERE isDeleted=0 AND trangThai IN('NGHI_PHEP','VANG_MAT') AND (thoiGianCheckIn IS NOT NULL OR thoiGianCheckOut IS NOT NULL OR soGioLam<>0 OR soGioDiMuon<>0 OR soGioVeSom<>0)
UNION ALL SELECT 'missing_checkout_invalid',COUNT_BIG(*) FROM ChamCong WHERE isDeleted=0 AND trangThai='THIEU_CHECK_OUT' AND (thoiGianCheckIn IS NULL OR thoiGianCheckOut IS NOT NULL OR soGioLam<>0)
UNION ALL SELECT 'late_early_hours',COUNT_BIG(*) FROM ChamCong c JOIN LichLamViec l ON l.id=c.maLichLamViec JOIN CaTruc s ON s.id=l.maCaTruc
CROSS APPLY(VALUES(DATEDIFF(MINUTE,DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS TIME),s.gioBatDau),CAST(l.ngayLamViec AS DATETIME2)),c.thoiGianCheckIn),
 DATEDIFF(MINUTE,c.thoiGianCheckOut,DATEADD(DAY,CASE WHEN s.gioKetThuc<s.gioBatDau THEN 1 ELSE 0 END,DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS TIME),s.gioKetThuc),CAST(l.ngayLamViec AS DATETIME2)))))) d(late,early)
WHERE c.isDeleted=0 AND (c.soGioDiMuon<>CASE WHEN d.late>5 THEN ROUND(d.late/60.0,2) ELSE 0 END OR c.soGioVeSom<>CASE WHEN d.early>5 THEN ROUND(d.early/60.0,2) ELSE 0 END)
UNION ALL SELECT 'historical_payroll_closed',ABS(COUNT_BIG(*)-4) FROM KyLuong WHERE nam=2026 AND thang BETWEEN 8 AND 11 AND daChot=1 AND isDeleted=0
UNION ALL SELECT 'december_payroll_open',ABS(COUNT_BIG(*)-1) FROM KyLuong WHERE nam=2026 AND thang=12 AND daChot=0 AND isDeleted=0
UNION ALL SELECT 'salary_before_hire_or_after_exit',COUNT_BIG(*) FROM BangLuong b JOIN KyLuong k ON k.id=b.maKyLuong JOIN NhanVien n ON n.id=b.maNhanVien WHERE b.isDeleted=0 AND ((n.ngayVaoLam IS NOT NULL AND n.ngayVaoLam>k.denNgay) OR(n.ngayNghiViec IS NOT NULL AND n.ngayNghiViec<=k.tuNgay))
UNION ALL SELECT 'eligible_salary_missing',COUNT_BIG(*) FROM KyLuong k CROSS JOIN NhanVien n WHERE k.nam=2026 AND k.thang BETWEEN 8 AND 12 AND k.isDeleted=0 AND n.isDeleted=0 AND n.hoatDong=1 AND (n.ngayVaoLam IS NULL OR n.ngayVaoLam<=k.denNgay) AND (n.ngayNghiViec IS NULL OR n.ngayNghiViec>k.tuNgay) AND NOT EXISTS(SELECT 1 FROM BangLuong b WHERE b.maKyLuong=k.id AND b.maNhanVien=n.id AND b.isDeleted=0)
UNION ALL SELECT 'salary_earned_base_bounds',COUNT_BIG(*) FROM BangLuong WHERE isDeleted=0 AND (thucLinh<0 OR thucLinh-tongPhuCap-tongThuLaoKham+tongKhauTru<0 OR thucLinh-tongPhuCap-tongThuLaoKham+tongKhauTru>luongCoBan*heSoLuong)
UNION ALL SELECT 'salary_master_values',COUNT_BIG(*) FROM BangLuong b JOIN NhanVien n ON n.id=b.maNhanVien WHERE b.isDeleted=0 AND (b.luongCoBan<>n.luongCoBan OR b.heSoLuong<>n.heSoLuong)
UNION ALL SELECT 'report_day_all_staff',ABS(COUNT_BIG(*)-8) FROM LichLamViec WHERE ngayLamViec='20261220' AND isDeleted=0;
;WITH bounds AS(SELECT l.id,l.maNhanVien,DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS TIME),s.gioBatDau),CAST(l.ngayLamViec AS DATETIME2)) starts,
 DATEADD(DAY,CASE WHEN s.gioKetThuc<s.gioBatDau THEN 1 ELSE 0 END,DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS TIME),s.gioKetThuc),CAST(l.ngayLamViec AS DATETIME2))) ends
 FROM LichLamViec l JOIN CaTruc s ON s.id=l.maCaTruc WHERE l.isDeleted=0),
rows AS(SELECT *,LAG(ends) OVER(PARTITION BY maNhanVien ORDER BY starts) previousEnd FROM bounds)
INSERT #HrIssues SELECT 'overlapping_shifts',COUNT_BIG(*) FROM rows WHERE starts<previousEnd;
SELECT checkName,failures FROM #HrIssues ORDER BY checkName;
IF EXISTS(SELECT 1 FROM #HrIssues WHERE failures<>0) THROW 51000,'HR four-shift validation failed',1;
SELECT s.tenCa,COUNT(*) schedules,SUM(ISNULL(c.soGioLam,0)) workedHours FROM LichLamViec l JOIN CaTruc s ON s.id=l.maCaTruc LEFT JOIN ChamCong c ON c.maLichLamViec=l.id AND c.isDeleted=0 WHERE l.isDeleted=0 GROUP BY s.tenCa ORDER BY s.tenCa;
SELECT k.nam,k.thang,k.daChot,COUNT(b.id) employees,SUM(b.thucLinh) totalSalary FROM KyLuong k JOIN BangLuong b ON b.maKyLuong=k.id AND b.isDeleted=0 WHERE k.nam=2026 AND k.thang BETWEEN 8 AND 12 GROUP BY k.nam,k.thang,k.daChot ORDER BY k.thang;
DROP TABLE #HrIssues;

SELECT 'PAYROLL_LINE',n.username,k.thang,k.nam,b.luongCoBan,b.heSoLuong,
 b.thucLinh-b.tongPhuCap-b.tongThuLaoKham+b.tongKhauTru AS earned,
 b.tongPhuCap,b.tongThuLaoKham,b.tongKhauTru,b.thucLinh
FROM BangLuong b JOIN KyLuong k ON k.id=b.maKyLuong JOIN NhanVien n ON n.id=b.maNhanVien
WHERE b.isDeleted=0 AND k.nam=2026 AND k.thang BETWEEN 8 AND 12 ORDER BY k.thang,n.id;
