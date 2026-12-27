-- Read-only business reconciliation for the isolated demo database.
USE [clinicDb_Demo];
SET NOCOUNT ON;
IF DB_NAME()<>'clinicDb_Demo' THROW 51000,'Demo database required',1;
CREATE TABLE #issues(checkName NVARCHAR(100), failures BIGINT);
INSERT #issues
SELECT 'patients_600',ABS(COUNT_BIG(*)-600) FROM BenhNhan
UNION ALL SELECT 'insurance_420',ABS(COUNT_BIG(*)-420) FROM BaoHiem
UNION ALL SELECT 'visits_2006',ABS(COUNT_BIG(*)-2006) FROM LuotKham
UNION ALL SELECT 'appointments_800',ABS(COUNT_BIG(*)-800) FROM LichHen
UNION ALL SELECT 'periods_5',ABS(COUNT_BIG(*)-5) FROM KyLuong WHERE nam=2026 AND thang BETWEEN 8 AND 12
UNION ALL SELECT 'december_open',ABS(COUNT_BIG(*)-1) FROM KyLuong WHERE nam=2026 AND thang=12 AND daChot=0
UNION ALL SELECT 'aug_nov_closed',ABS(COUNT_BIG(*)-4) FROM KyLuong WHERE nam=2026 AND thang BETWEEN 8 AND 11 AND daChot=1
UNION ALL SELECT 'negative_inventory',COUNT_BIG(*) FROM TonKho WHERE soLuongTon<0
UNION ALL SELECT 'visit_date_bounds',COUNT_BIG(*) FROM LuotKham WHERE ngayKham<'20260801' OR ngayKham>'20261220'
UNION ALL SELECT 'attendance_future',COUNT_BIG(*) FROM ChamCong c JOIN LichLamViec l ON l.id=c.maLichLamViec WHERE l.ngayLamViec>='20261220'
UNION ALL SELECT 'visit_staff_department',COUNT_BIG(*) FROM LuotKham l WHERE NOT EXISTS(SELECT 1 FROM NhanVienKhoa n WHERE n.maNhanVien=l.maBacSi AND n.maKhoa=l.maKhoa AND n.isDeleted=0)
UNION ALL SELECT 'visit_room_department',COUNT_BIG(*) FROM LuotKham l JOIN PhongKham p ON p.id=l.maPhongKham WHERE l.maKhoa<>p.maKhoa
UNION ALL SELECT 'visit_facility_access',COUNT_BIG(*) FROM LuotKham l WHERE NOT EXISTS(SELECT 1 FROM PhanQuyenCoSo p WHERE p.maNhanVien=l.maBacSi AND p.maCoSo=l.maCoSo AND p.isDeleted=0)
UNION ALL SELECT 'appointment_scope',COUNT_BIG(*) FROM LichHen l WHERE NOT EXISTS(SELECT 1 FROM NhanVienKhoa n WHERE n.maNhanVien=l.maBacSi AND n.maKhoa=l.maKhoa AND n.isDeleted=0)
UNION ALL SELECT 'invoice_total',COUNT_BIG(*) FROM HoaDon h CROSS APPLY(SELECT SUM(soLuong*donGia) total,SUM(soTienBHYT) insurance,SUM(soTienBenhNhan) patient FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id) x
 WHERE h.tongTien<>x.total OR h.soTienBaoHiemChiTra<>x.insurance OR h.soTienBenhNhanChiTra<>x.patient
UNION ALL SELECT 'invoice_receipt_refund',COUNT_BIG(*) FROM HoaDon h
 OUTER APPLY(SELECT SUM(soTien) paid FROM PhieuThu p WHERE p.maHoaDon=h.id) p
 OUTER APPLY(SELECT SUM(soTien) refund FROM PhieuHoanTra r WHERE r.maHoaDon=h.id) r
 WHERE h.daThanhToan<>ISNULL(p.paid,0)-ISNULL(r.refund,0) OR h.soTienHoanTra<>ISNULL(r.refund,0)
UNION ALL SELECT 'payer_split',COUNT_BIG(*) FROM ChiTietHoaDon WHERE soLuong*donGia<>soTienBHYT+soTienMienGiam+soTienBenhNhan OR soTienBHYT<0 OR soTienBenhNhan<0
UNION ALL SELECT 'debt_balance',COUNT_BIG(*) FROM CongNoBenhNhan d JOIN HoaDon h ON h.id=d.maHoaDon WHERE d.soTienNo-d.soTienDaTra<>h.soTienBenhNhanChiTra-h.daThanhToan
UNION ALL SELECT 'missing_debt',COUNT_BIG(*) FROM HoaDon h WHERE h.daThanhToan<h.soTienBenhNhanChiTra AND NOT EXISTS(SELECT 1 FROM CongNoBenhNhan c WHERE c.maHoaDon=h.id)
UNION ALL SELECT 'invoice_status',COUNT_BIG(*) FROM HoaDon h WHERE h.trangThai<>CASE WHEN h.daThanhToan>=h.soTienBenhNhanChiTra THEN 'DA_THANH_TOAN' WHEN h.daThanhToan>0 THEN 'THANH_TOAN_MOT_PHAN' ELSE 'CHO_THANH_TOAN' END
UNION ALL SELECT 'drug_invoice_source',COUNT_BIG(*) FROM ChiTietHoaDon c LEFT JOIN DonThuoc d ON d.id=c.maDoiTuong LEFT JOIN HoaDon h ON h.id=c.maHoaDon WHERE c.loaiDoiTuong='DON_THUOC' AND (d.id IS NULL OR d.maLuotKham<>h.maLuotKham)
UNION ALL SELECT 'cls_invoice_source',COUNT_BIG(*) FROM ChiTietHoaDon c LEFT JOIN ChiDinhDichVu d ON d.id=c.maDoiTuong LEFT JOIN HoaDon h ON h.id=c.maHoaDon WHERE c.loaiDoiTuong='DICH_VU_CLS' AND (d.id IS NULL OR d.maLuotKham<>h.maLuotKham)
UNION ALL SELECT 'duplicate_invoice',COUNT_BIG(*) FROM (SELECT maLuotKham FROM HoaDon GROUP BY maLuotKham HAVING COUNT(*)>1) x
UNION ALL SELECT 'inventory_ledger_total',COUNT_BIG(*) FROM TonKho t CROSS APPLY(SELECT SUM(soLuongThayDoi) qty FROM InventoryTransaction i WHERE i.maTonKho=t.id) x WHERE t.soLuongTon<>ISNULL(x.qty,0)
UNION ALL SELECT 'inventory_entry_equation',COUNT_BIG(*) FROM InventoryTransaction WHERE tonTruocKhiThayDoi+soLuongThayDoi<>tonSauKhiThayDoi
UNION ALL SELECT 'inventory_scope',COUNT_BIG(*) FROM InventoryTransaction i JOIN TonKho t ON t.id=i.maTonKho WHERE t.maKho<>i.maKho OR t.maItem<>i.maItem
UNION ALL SELECT 'dispensed_quantity',COUNT_BIG(*) FROM ChiTietDonThuoc d CROSS APPLY(SELECT ISNULL(SUM(x.soLuong),0) qty FROM ChiTietXuatKho x JOIN PhieuXuatKho p ON p.id=x.maPhieuXuat WHERE p.maDonThuoc=d.maDonThuoc AND x.maItem=d.maItem) x WHERE d.soLuongDaXuat<>x.qty OR d.soLuongDaXuat>d.soLuongKe
UNION ALL SELECT 'dispensed_unpaid',COUNT_BIG(*) FROM DonThuoc d JOIN HoaDon h ON h.maLuotKham=d.maLuotKham WHERE d.trangThai='DA_XUAT_HET' AND h.daThanhToan<h.soTienBenhNhanChiTra
UNION ALL SELECT 'consumption_lots',COUNT_BIG(*) FROM TuTrucTieuHaoDong d CROSS APPLY(SELECT SUM(soLuong) qty FROM TuTrucTieuHaoLo l WHERE l.maDong=d.id) x WHERE d.soLuongThucTe<>ISNULL(x.qty,0)
UNION ALL SELECT 'claimed_demand',COUNT_BIG(*) FROM TuTrucNhuCauBu d CROSS APPLY(SELECT ISNULL(SUM(soLuongClaim),0) qty FROM TuTrucNhuCauBuClaim c WHERE c.maNhuCauBu=d.id) x WHERE d.soLuongDaClaim<>x.qty
UNION ALL SELECT 'payroll_earned_base_bounds',COUNT_BIG(*) FROM BangLuong WHERE isDeleted=0 AND (thucLinh<0 OR thucLinh-tongPhuCap-tongThuLaoKham+tongKhauTru<0 OR thucLinh-tongPhuCap-tongThuLaoKham+tongKhauTru>luongCoBan*heSoLuong)
UNION ALL SELECT 'payroll_commission',COUNT_BIG(*) FROM BangLuong b JOIN KyLuong k ON k.id=b.maKyLuong
 JOIN NhanVien n ON n.id=b.maNhanVien
 CROSS APPLY(SELECT COUNT_BIG(*) visits FROM LuotKham l WHERE l.maBacSi=b.maNhanVien AND l.isDeleted=0
 AND l.trangThai IN('HOAN_THANH','DA_KHAM','KET_LUAN')
 AND l.thoiGianKetThucKham>=k.tuNgay AND l.thoiGianKetThucKham<DATEADD(DAY,1,k.denNgay)
 AND l.thoiGianKetThucKham<DATEADD(HOUR,7,SYSUTCDATETIME())
 AND (n.ngayVaoLam IS NULL OR l.thoiGianKetThucKham>=n.ngayVaoLam)
 AND (n.ngayNghiViec IS NULL OR l.thoiGianKetThucKham<n.ngayNghiViec)) x
 WHERE b.isDeleted=0 AND b.thuLaoKhamThuCong=0 AND b.tongThuLaoKham<>x.visits*(SELECT TOP 1 donGiaLuotKham FROM CauHinhThamSoLuong WHERE maVaiTro IS NULL AND maKhoa IS NULL AND hoatDong=1 AND isDeleted=0 ORDER BY id)
UNION ALL SELECT 'payroll_staff_coverage',COUNT_BIG(*) FROM KyLuong k CROSS JOIN NhanVien n WHERE n.hoatDong=1 AND n.isDeleted=0 AND (n.ngayVaoLam IS NULL OR n.ngayVaoLam<=k.denNgay) AND (n.ngayNghiViec IS NULL OR n.ngayNghiViec>k.tuNgay) AND NOT EXISTS(SELECT 1 FROM BangLuong b WHERE b.maKyLuong=k.id AND b.maNhanVien=n.id AND b.isDeleted=0)
UNION ALL SELECT 'payroll_master_values',COUNT_BIG(*) FROM BangLuong b JOIN NhanVien n ON n.id=b.maNhanVien WHERE b.luongCoBan<>n.luongCoBan OR b.heSoLuong<>n.heSoLuong
UNION ALL SELECT 'purchase_order_totals',COUNT_BIG(*) FROM DonDatHang d CROSS APPLY(SELECT SUM(soLuongDat*donGia) total FROM ChiTietDonDatHang c WHERE c.maDonDatHang=d.id) x WHERE d.tongTien<>x.total
UNION ALL SELECT 'receipt_totals',COUNT_BIG(*) FROM PhieuNhapKho p CROSS APPLY(SELECT SUM(soLuong*giaNhap) total FROM ChiTietNhapKho c WHERE c.maPhieuNhap=p.id) x WHERE p.tongTien<>x.total
UNION ALL SELECT 'stocktake_difference',COUNT_BIG(*) FROM KiemKeDem WHERE soLuongThucTe-soLuongSoSach<>chenhLech
UNION ALL SELECT 'triggers_enabled',COUNT_BIG(*) FROM sys.triggers WHERE is_disabled=1
UNION ALL SELECT 'constraints_enabled_trusted',COUNT_BIG(*) FROM sys.foreign_keys WHERE is_disabled=1 OR is_not_trusted=1;
;WITH ledger AS(SELECT *,LAG(tonSauKhiThayDoi,1,0) OVER(PARTITION BY maTonKho ORDER BY thoiGian,id) previousBalance FROM InventoryTransaction)
INSERT #issues SELECT 'inventory_chronological_chain',COUNT_BIG(*) FROM ledger WHERE previousBalance<>tonTruocKhiThayDoi;
CREATE TABLE #fk([Table] NVARCHAR(500),[Constraint] NVARCHAR(500),[Where] NVARCHAR(MAX));
INSERT #fk EXEC('DBCC CHECKCONSTRAINTS WITH ALL_CONSTRAINTS,NO_INFOMSGS');
INSERT #issues SELECT 'database_constraints',COUNT_BIG(*) FROM #fk;
SELECT checkName,failures FROM #issues ORDER BY checkName;
IF EXISTS(SELECT 1 FROM #issues WHERE failures<>0) THROW 51000,'Demo reconciliation failed; do not switch application',1;
PRINT 'ALL DEMO CHECKS PASSED';
SELECT nam,thang,daChot,(SELECT COUNT(*) FROM BangLuong b WHERE b.maKyLuong=k.id) employees FROM KyLuong k ORDER BY nam,thang;
SELECT MONTH(ngayKham) month,COUNT(*) visits FROM LuotKham GROUP BY MONTH(ngayKham) ORDER BY month;
SELECT trangThai,COUNT(*) quantity FROM LuotKham WHERE ngayKham='20261220' GROUP BY trangThai;
