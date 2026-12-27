CREATE TABLE #Checks(checkName varchar(100),failures bigint);
INSERT #Checks
SELECT 'unfinished_visits',COUNT_BIG(*) FROM LuotKham WHERE isDeleted=0 AND ngayKham<=@Today AND trangThai NOT IN('HOAN_THANH','DA_HUY')
UNION ALL SELECT 'completed_missing_end',COUNT_BIG(*) FROM LuotKham WHERE isDeleted=0 AND trangThai='HOAN_THANH' AND (thoiGianBatDauKham IS NULL OR thoiGianKetThucKham IS NULL OR thoiGianKetThucKham<thoiGianBatDauKham OR thoiGianKetThucKham>@Now)
UNION ALL SELECT 'completed_without_primary_diagnosis',COUNT_BIG(*) FROM LuotKham l WHERE l.isDeleted=0 AND l.trangThai='HOAN_THANH' AND NOT EXISTS(SELECT 1 FROM ChanDoan c WHERE c.maLuotKham=l.id AND c.isDeleted=0 AND c.laChinh=1)
UNION ALL SELECT 'completed_without_vitals',COUNT_BIG(*) FROM LuotKham l WHERE l.isDeleted=0 AND l.trangThai='HOAN_THANH' AND NOT EXISTS(SELECT 1 FROM SinhHieu s WHERE s.maLuotKham=l.id AND s.isDeleted=0)
UNION ALL SELECT 'completed_with_pending_orders',COUNT_BIG(*) FROM LuotKham l JOIN ChiDinhDichVu c ON c.maLuotKham=l.id AND c.isDeleted=0 WHERE l.isDeleted=0 AND l.trangThai='HOAN_THANH' AND c.trangThai NOT IN('DA_DUYET_KET_QUA','DA_HUY')
UNION ALL SELECT 'empty_invoices',COUNT_BIG(*) FROM HoaDon h WHERE h.isDeleted=0 AND h.trangThai<>'DA_HUY' AND NOT EXISTS(SELECT 1 FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0)
UNION ALL SELECT 'invoice_totals',COUNT_BIG(*) FROM HoaDon h
 CROSS APPLY(SELECT SUM(soLuong*donGia) total,SUM(soTienBHYT) insurance,SUM(soTienBenhNhan) patient FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0) x
 WHERE h.isDeleted=0 AND (h.tongTien<>x.total OR h.soTienBaoHiemChiTra<>x.insurance OR h.soTienBenhNhanChiTra<>x.patient)
UNION ALL SELECT 'receipt_refund_balance',COUNT_BIG(*) FROM HoaDon h
 OUTER APPLY(SELECT ISNULL(SUM(soTien),0) paid FROM PhieuThu p WHERE p.maHoaDon=h.id AND p.isDeleted=0) p
 OUTER APPLY(SELECT ISNULL(SUM(soTien),0) refund FROM PhieuHoanTra r WHERE r.maHoaDon=h.id AND r.isDeleted=0) r
 WHERE h.isDeleted=0 AND (h.daThanhToan<>p.paid-r.refund OR h.soTienHoanTra<>r.refund)
UNION ALL SELECT 'payer_split',COUNT_BIG(*) FROM ChiTietHoaDon WHERE isDeleted=0 AND (soLuong*donGia<>soTienBHYT+soTienMienGiam+soTienBenhNhan OR soTienBHYT<0 OR soTienBenhNhan<0)
UNION ALL SELECT 'debt_balance',COUNT_BIG(*) FROM CongNoBenhNhan d JOIN HoaDon h ON h.id=d.maHoaDon WHERE d.isDeleted=0 AND h.isDeleted=0 AND d.soTienNo-d.soTienDaTra<>h.soTienBenhNhanChiTra-h.daThanhToan
UNION ALL SELECT 'duplicate_invoice',COUNT_BIG(*) FROM(SELECT maLuotKham FROM HoaDon WHERE isDeleted=0 GROUP BY maLuotKham HAVING COUNT(*)>1) x
UNION ALL SELECT 'negative_inventory',COUNT_BIG(*) FROM TonKho WHERE soLuongTon<0
UNION ALL SELECT 'inventory_balance',COUNT_BIG(*) FROM TonKho t OUTER APPLY(SELECT ISNULL(SUM(soLuongThayDoi),0) qty FROM InventoryTransaction i WHERE i.maTonKho=t.id) x WHERE t.soLuongTon<>x.qty
UNION ALL SELECT 'inventory_equation',COUNT_BIG(*) FROM InventoryTransaction WHERE tonTruocKhiThayDoi+soLuongThayDoi<>tonSauKhiThayDoi OR tonTruocKhiThayDoi<0 OR tonSauKhiThayDoi<0
UNION ALL SELECT 'inventory_scope',COUNT_BIG(*) FROM InventoryTransaction i JOIN TonKho t ON t.id=i.maTonKho WHERE t.maKho<>i.maKho OR t.maItem<>i.maItem
UNION ALL SELECT 'inventory_chain',COUNT_BIG(*) FROM(SELECT tonTruocKhiThayDoi,LAG(tonSauKhiThayDoi,1,0) OVER(PARTITION BY maTonKho ORDER BY thoiGian,id) prev FROM InventoryTransaction) x WHERE prev<>tonTruocKhiThayDoi
UNION ALL SELECT 'prescription_dispensed_quantity',COUNT_BIG(*) FROM ChiTietDonThuoc d
 CROSS APPLY(SELECT ISNULL(SUM(x.soLuong),0) qty FROM ChiTietXuatKho x JOIN PhieuXuatKho p ON p.id=x.maPhieuXuat AND p.isDeleted=0 WHERE p.maDonThuoc=d.maDonThuoc AND x.maItem=d.maItem AND x.isDeleted=0) x
 WHERE d.isDeleted=0 AND (d.soLuongDaXuat<>x.qty OR d.soLuongDaXuat>d.soLuongKe)
UNION ALL SELECT 'pending_prescriptions',COUNT_BIG(*) FROM DonThuoc WHERE isDeleted=0 AND trangThai NOT IN('DA_XUAT_HET','DA_HUY')
UNION ALL SELECT 'consumption_lots',COUNT_BIG(*) FROM TuTrucTieuHaoDong d OUTER APPLY(SELECT ISNULL(SUM(soLuong),0) qty FROM TuTrucTieuHaoLo l WHERE l.maDong=d.id) x WHERE d.trangThai='POSTED' AND d.soLuongThucTe<>x.qty
UNION ALL SELECT 'configured_orders_without_consumption',COUNT_BIG(*) FROM ChiDinhDichVu c JOIN LuotKham l ON l.id=c.maLuotKham
 JOIN DichVuVatTuHaoPhi cfg ON cfg.maDichVu=c.maDichVu AND cfg.maCoSo=l.maCoSo
 WHERE c.isDeleted=0 AND c.trangThai='DA_DUYET_KET_QUA' AND NOT EXISTS(SELECT 1 FROM TuTrucTieuHao t WHERE t.maChiDinhDichVu=c.id AND t.trangThai='POSTED')
UNION ALL SELECT 'claimed_demand',COUNT_BIG(*) FROM TuTrucNhuCauBu d OUTER APPLY(SELECT ISNULL(SUM(soLuongClaim),0) qty FROM TuTrucNhuCauBuClaim c WHERE c.maNhuCauBu=d.id) x WHERE d.soLuongDaClaim<>x.qty
UNION ALL SELECT 'test_results_missing',COUNT_BIG(*) FROM ChiDinhDichVu c WHERE c.isDeleted=0 AND c.trangThai='DA_DUYET_KET_QUA' AND (NULLIF(c.ketQua,N'') IS NULL OR NULLIF(c.ketLuan,N'') IS NULL OR c.thoiGianThucHien IS NULL OR c.thoiGianTraKetQua IS NULL)
UNION ALL SELECT 'test_time_order',COUNT_BIG(*) FROM ChiDinhDichVu c WHERE c.isDeleted=0 AND (c.thoiGianThucHien<c.thoiGianChiDinh OR c.thoiGianTraKetQua<c.thoiGianThucHien OR c.thoiGianTraKetQua>@Now)
UNION ALL SELECT 'lab_without_detail',COUNT_BIG(*) FROM ChiDinhDichVu c JOIN DanhMucDichVu d ON d.id=c.maDichVu WHERE c.isDeleted=0 AND c.trangThai='DA_DUYET_KET_QUA' AND d.loaiDichVu='XET_NGHIEM' AND NOT EXISTS(SELECT 1 FROM ChiTietKetQuaXetNghiem k WHERE k.maChiDinhDichVu=c.id AND k.isDeleted=0)
UNION ALL SELECT 'visit_room_scope',COUNT_BIG(*) FROM LuotKham l JOIN PhongKham p ON p.id=l.maPhongKham WHERE l.isDeleted=0 AND l.maKhoa<>p.maKhoa
UNION ALL SELECT 'visit_doctor_scope',COUNT_BIG(*) FROM LuotKham l WHERE l.isDeleted=0 AND NOT EXISTS(SELECT 1 FROM NhanVienKhoa k WHERE k.maNhanVien=l.maBacSi AND k.maKhoa=l.maKhoa AND k.isDeleted=0)
UNION ALL SELECT 'visit_facility_scope',COUNT_BIG(*) FROM LuotKham l WHERE l.isDeleted=0 AND NOT EXISTS(SELECT 1 FROM PhanQuyenCoSo p WHERE p.maNhanVien=l.maBacSi AND p.maCoSo=l.maCoSo AND p.isDeleted=0)
UNION ALL SELECT 'pending_referrals',COUNT_BIG(*) FROM TiepNhanDieuTri WHERE trangThai='CHO_TIEP_NHAN'
UNION ALL SELECT 'inpatient_patient_link',COUNT_BIG(*) FROM TiepNhanDieuTri t JOIN LuotKham src ON src.id=t.maLuotKhamNguon JOIN LuotKham dest ON dest.id=t.maLuotKhamDich WHERE t.trangThai='DA_TIEP_NHAN' AND (src.maBenhNhan<>dest.maBenhNhan OR src.maCoSo<>dest.maCoSo OR t.maKhoaDich<>dest.maKhoa OR dest.hinhThucDieuTri<>t.loaiDieuTri)
UNION ALL SELECT 'completed_beds_occupied',COUNT_BIG(*) FROM PhanGiuongNoiTru p JOIN LuotKham l ON l.id=p.maLuotKham WHERE l.trangThai='HOAN_THANH' AND p.dangSuDung=1
UNION ALL SELECT 'attendance_duplicate',COUNT_BIG(*) FROM(SELECT maLichLamViec FROM ChamCong WHERE isDeleted=0 GROUP BY maLichLamViec HAVING COUNT(*)>1) x
UNION ALL SELECT 'attendance_future',COUNT_BIG(*) FROM ChamCong WHERE isDeleted=0 AND (thoiGianCheckIn>@Now OR thoiGianCheckOut>@Now OR thoiGianCheckOut<thoiGianCheckIn)
UNION ALL SELECT 'attendance_outside_employment',COUNT_BIG(*) FROM ChamCong c JOIN LichLamViec l ON l.id=c.maLichLamViec JOIN NhanVien n ON n.id=l.maNhanVien WHERE c.isDeleted=0 AND l.isDeleted=0 AND l.ngayLamViec>=DATEFROMPARTS(YEAR(@Today),MONTH(@Today),1) AND (l.ngayLamViec<n.ngayVaoLam OR l.ngayLamViec>=n.ngayNghiViec)
UNION ALL SELECT 'current_payroll_closed',COUNT_BIG(*) FROM KyLuong WHERE isDeleted=0 AND nam=YEAR(@Today) AND thang=MONTH(@Today) AND daChot=1
UNION ALL SELECT 'triggers_disabled',COUNT_BIG(*) FROM sys.triggers WHERE is_disabled=1
UNION ALL SELECT 'foreign_keys_disabled_untrusted',COUNT_BIG(*) FROM sys.foreign_keys WHERE is_disabled=1 OR is_not_trusted=1;
CREATE TABLE #ConstraintFailures([Table] nvarchar(500),[Constraint] nvarchar(500),[Where] nvarchar(max));
INSERT #ConstraintFailures EXEC('DBCC CHECKCONSTRAINTS WITH ALL_CONSTRAINTS,NO_INFOMSGS');
INSERT #Checks SELECT 'database_constraints',COUNT_BIG(*) FROM #ConstraintFailures;
IF EXISTS(SELECT 1 FROM #Checks WHERE failures<>0)
BEGIN
 SELECT checkName,failures FROM #Checks WHERE failures<>0;
 THROW 51000,'Demo reconciliation failed; transaction will roll back',1;
END;
