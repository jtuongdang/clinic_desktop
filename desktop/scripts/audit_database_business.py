#!/usr/bin/env python3
"""Whole-database structural and cross-module checks; no persistent writes."""
import argparse
import json
import re
from pathlib import Path
from complete_demo_month_roster import ROOT, execute


def query(sql):
    raw=execute(sql+' FOR JSON PATH,INCLUDE_NULL_VALUES;',timeout=120).replace('\n','').strip()
    return json.loads(raw) if raw else []


def checks():
    return {
      'patient_birthdate':"SELECT id FROM BenhNhan WHERE isDeleted=0 AND (ngaySinh>CAST(DATEADD(hour,7,SYSUTCDATETIME()) AS date) OR ngaySinh<'19000101')",
      'patient_required_fields':"SELECT id FROM BenhNhan WHERE isDeleted=0 AND (NULLIF(LTRIM(RTRIM(CONCAT(ho,N' ',ten))),N'') IS NULL OR NULLIF(maBenhNhanFormat,'') IS NULL OR ngaySinh IS NULL OR gioiTinh NOT IN('M','F','O'))",
      'insurance_dates_rate':"SELECT id FROM BaoHiem WHERE isDeleted=0 AND (ngayHetHan<ngayBatDau OR mucHuong<0 OR mucHuong>100 OR NULLIF(soBaoHiem,'') IS NULL)",
      'visit_patient_facility_registration':"SELECT l.id FROM LuotKham l WHERE l.isDeleted=0 AND NOT EXISTS(SELECT 1 FROM BenhNhanCoSo b WHERE b.maBenhNhan=l.maBenhNhan AND b.maCoSo=l.maCoSo AND b.isDeleted=0)",
      'appointment_patient_facility_registration':"SELECT l.id FROM LichHen l WHERE l.isDeleted=0 AND NOT EXISTS(SELECT 1 FROM BenhNhanCoSo b WHERE b.maBenhNhan=l.maBenhNhan AND b.maCoSo=l.maCoSo AND b.isDeleted=0)",
      'appointment_time_bounds':"SELECT id FROM LichHen WHERE isDeleted=0 AND thoiGianKetThuc<=thoiGianBatDau",
      'appointment_visit_link':"SELECT l.id FROM LuotKham l JOIN LichHen a ON a.id=l.maLichHen WHERE l.isDeleted=0 AND (l.maBenhNhan<>a.maBenhNhan OR l.maCoSo<>a.maCoSo)",
      'appointment_completed_without_visit':"SELECT a.id FROM LichHen a WHERE a.isDeleted=0 AND a.trangThai='HOAN_THANH' AND NOT EXISTS(SELECT 1 FROM LuotKham l WHERE l.maLichHen=a.id AND l.isDeleted=0)",
      'appointment_doctor_employment':"SELECT l.id FROM LichHen l JOIN NhanVien n ON n.id=l.maBacSi WHERE l.isDeleted=0 AND l.trangThai<>'DA_HUY' AND (CAST(l.thoiGianBatDau AS date)<n.ngayVaoLam OR CAST(l.thoiGianBatDau AS date)>=n.ngayNghiViec)",
      'appointment_doctor_department':"SELECT l.id FROM LichHen l WHERE l.isDeleted=0 AND l.trangThai<>'DA_HUY' AND NOT EXISTS(SELECT 1 FROM NhanVienKhoa k WHERE k.maNhanVien=l.maBacSi AND k.maKhoa=l.maKhoa AND k.isDeleted=0)",
      'visit_start_before_reception':"SELECT id FROM LuotKham WHERE isDeleted=0 AND thoiGianBatDauKham<thoiGianTiepNhan",
      'visit_reception_day':"SELECT id FROM LuotKham WHERE isDeleted=0 AND CAST(thoiGianTiepNhan AS date)<>ngayKham",
      'visit_doctor_employment':"SELECT l.id FROM LuotKham l JOIN NhanVien n ON n.id=l.maBacSi WHERE l.isDeleted=0 AND l.trangThai<>'DA_HUY' AND (l.ngayKham<n.ngayVaoLam OR l.ngayKham>=n.ngayNghiViec)",
      'visit_multiple_primary_diagnoses':"SELECT maLuotKham id FROM ChanDoan WHERE isDeleted=0 AND laChinh=1 GROUP BY maLuotKham HAVING COUNT(*)>1",
      'visit_locked_metadata':"SELECT id FROM LuotKham WHERE isDeleted=0 AND emrLocked=1 AND (NULLIF(emrSignature,N'') IS NULL OR emrLockedAt IS NULL OR emrLockedBy IS NULL OR trangThai<>'HOAN_THANH')",
      'vitals_invalid_values':"SELECT id FROM SinhHieu WHERE isDeleted=0 AND (mach<=0 OR nhietDo<=0 OR huyetApTamThu<=0 OR huyetApTamTruong<=0 OR huyetApTamTruong>huyetApTamThu OR nhipTho<=0 OR canNang<=0 OR chieuCao<=0 OR spo2<0 OR spo2>100)",
      'vitals_bmi_derived':"SELECT id FROM SinhHieu WHERE isDeleted=0 AND canNang>0 AND chieuCao>0 AND (bmi IS NULL OR ABS(bmi-ROUND(canNang/POWER(chieuCao/100.0,2),2))>0.1)",
      'order_before_exam':"SELECT c.id FROM ChiDinhDichVu c JOIN LuotKham l ON l.id=c.maLuotKham WHERE c.isDeleted=0 AND c.thoiGianChiDinh<l.thoiGianBatDauKham",
      'order_result_after_visit_end':"SELECT c.id FROM ChiDinhDichVu c JOIN LuotKham l ON l.id=c.maLuotKham WHERE c.isDeleted=0 AND l.isDeleted=0 AND l.trangThai='HOAN_THANH' AND c.thoiGianTraKetQua>l.thoiGianKetThucKham",
      'order_sample_time_bounds':"SELECT c.id FROM ChiDinhDichVu c JOIN DanhMucDichVu d ON d.id=c.maDichVu WHERE c.isDeleted=0 AND d.loaiDichVu='XET_NGHIEM' AND (c.thoiGianBatDauLayMau<c.thoiGianChiDinh OR c.thoiGianKetThucLayMau<c.thoiGianBatDauLayMau OR c.thoiGianThucHien<c.thoiGianKetThucLayMau)",
      'lab_approved_without_sample':"SELECT c.id FROM ChiDinhDichVu c JOIN DanhMucDichVu d ON d.id=c.maDichVu WHERE c.isDeleted=0 AND c.trangThai='DA_DUYET_KET_QUA' AND d.loaiDichVu='XET_NGHIEM' AND (c.thoiGianBatDauLayMau IS NULL OR c.thoiGianKetThucLayMau IS NULL OR c.nguoiLayMau IS NULL)",
      'order_missing_consumption_event':"SELECT c.id FROM ChiDinhDichVu c WHERE c.isDeleted=0 AND c.trangThai='DA_DUYET_KET_QUA' AND NOT EXISTS(SELECT 1 FROM TuTrucTieuHao t WHERE t.maChiDinhDichVu=c.id)",
      'order_duplicate_consumption_event':"SELECT maChiDinhDichVu id FROM TuTrucTieuHao GROUP BY maChiDinhDichVu HAVING COUNT(*)>1",
      'order_missing_charge':"SELECT c.id FROM ChiDinhDichVu c JOIN HoaDon h ON h.maLuotKham=c.maLuotKham AND h.isDeleted=0 WHERE c.isDeleted=0 AND c.trangThai<>'DA_HUY' AND c.donGia*c.soLuong>0 AND NOT EXISTS(SELECT 1 FROM ChiTietHoaDon d WHERE d.maHoaDon=h.id AND d.isDeleted=0 AND d.loaiDoiTuong='DICH_VU_CLS' AND d.maDoiTuong=c.id)",
      'prescription_missing_charge':"SELECT d.id FROM DonThuoc d JOIN HoaDon h ON h.maLuotKham=d.maLuotKham AND h.isDeleted=0 WHERE d.isDeleted=0 AND d.trangThai<>'DA_HUY' AND NOT EXISTS(SELECT 1 FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0 AND c.loaiDoiTuong='DON_THUOC' AND c.maDoiTuong=d.id)",
      'prescription_charge_amount':"SELECT d.id FROM DonThuoc d JOIN HoaDon h ON h.maLuotKham=d.maLuotKham AND h.isDeleted=0 CROSS APPLY(SELECT SUM(c.soLuongKe*c.donGiaKe) total FROM ChiTietDonThuoc c WHERE c.maDonThuoc=d.id AND c.isDeleted=0) rx CROSS APPLY(SELECT SUM(c.soLuong*c.donGia) total FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0 AND c.loaiDoiTuong='DON_THUOC' AND c.maDoiTuong=d.id) bill WHERE d.isDeleted=0 AND d.trangThai<>'DA_HUY' AND rx.total<>bill.total",
      'prescription_empty':"SELECT d.id FROM DonThuoc d WHERE d.isDeleted=0 AND d.trangThai<>'DA_HUY' AND NOT EXISTS(SELECT 1 FROM ChiTietDonThuoc c WHERE c.maDonThuoc=d.id AND c.isDeleted=0)",
      'prescription_quantities':"SELECT id FROM ChiTietDonThuoc WHERE isDeleted=0 AND (soLuongKe<=0 OR soLuongDaXuat<0 OR soLuongDaXuat>soLuongKe OR donGiaKe<0)",
      'prescription_before_exam':"SELECT d.id FROM DonThuoc d JOIN LuotKham l ON l.id=d.maLuotKham WHERE d.isDeleted=0 AND d.ngayKe<l.thoiGianBatDauKham",
      'prescription_dispensed_unpaid':"SELECT d.id FROM DonThuoc d JOIN HoaDon h ON h.maLuotKham=d.maLuotKham AND h.isDeleted=0 WHERE d.isDeleted=0 AND d.trangThai='DA_XUAT_HET' AND h.daThanhToan<h.soTienBenhNhanChiTra",
      'prescription_dispense_metadata':"SELECT id FROM DonThuoc WHERE isDeleted=0 AND trangThai='DA_XUAT_HET' AND (ngayCapThuoc IS NULL OR maNguoiCapThuoc IS NULL OR ngayCapThuoc<ngayKe)",
      'invoice_patient_facility':"SELECT h.id FROM HoaDon h JOIN LuotKham l ON l.id=h.maLuotKham WHERE h.isDeleted=0 AND (h.maBenhNhan<>l.maBenhNhan OR h.maCoSo<>l.maCoSo)",
      'invoice_status_balance':"SELECT id FROM HoaDon WHERE isDeleted=0 AND trangThai<>'DA_HUY' AND trangThai<>CASE WHEN daThanhToan>=soTienBenhNhanChiTra THEN 'DA_THANH_TOAN' WHEN daThanhToan>0 THEN 'THANH_TOAN_MOT_PHAN' ELSE 'CHO_THANH_TOAN' END",
      'invoice_missing_debt':"SELECT h.id FROM HoaDon h WHERE h.isDeleted=0 AND h.trangThai<>'DA_HUY' AND h.soTienBenhNhanChiTra>h.daThanhToan AND NOT EXISTS(SELECT 1 FROM CongNoBenhNhan d WHERE d.maHoaDon=h.id AND d.isDeleted=0)",
      'invoice_overpayment_unrefunded':"SELECT id FROM HoaDon WHERE isDeleted=0 AND daThanhToan>soTienBenhNhanChiTra",
      'invoice_discount_total':"SELECT h.id FROM HoaDon h CROSS APPLY(SELECT ISNULL(SUM(soTienMienGiam),0) discount FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0) d WHERE h.isDeleted=0 AND h.soTienGiamGia<>d.discount",
      'invoice_line_cls_reference':"SELECT c.id FROM ChiTietHoaDon c JOIN HoaDon h ON h.id=c.maHoaDon LEFT JOIN ChiDinhDichVu d ON d.id=c.maDoiTuong WHERE c.isDeleted=0 AND c.loaiDoiTuong='DICH_VU_CLS' AND (d.id IS NULL OR d.isDeleted=1 OR d.maLuotKham<>h.maLuotKham)",
      'invoice_line_rx_reference':"SELECT c.id FROM ChiTietHoaDon c JOIN HoaDon h ON h.id=c.maHoaDon LEFT JOIN DonThuoc d ON d.id=c.maDoiTuong WHERE c.isDeleted=0 AND c.loaiDoiTuong='DON_THUOC' AND (d.id IS NULL OR d.isDeleted=1 OR d.maLuotKham<>h.maLuotKham)",
      'invoice_cls_price_quantity':"SELECT c.id FROM ChiTietHoaDon c JOIN ChiDinhDichVu d ON d.id=c.maDoiTuong WHERE c.isDeleted=0 AND d.isDeleted=0 AND c.loaiDoiTuong='DICH_VU_CLS' AND (c.soLuong<>d.soLuong OR c.donGia<>d.donGia)",
      'invoice_exam_snapshot':"SELECT c.id FROM ChiTietHoaDon c JOIN HoaDon h ON h.id=c.maHoaDon JOIN DangKyKhamGia g ON g.maLuotKham=h.maLuotKham AND g.maDichVu=c.maDoiTuong WHERE c.isDeleted=0 AND c.loaiDoiTuong='DICH_VU_KHAM' AND (c.soLuong<>g.soLuong OR c.donGia<>g.donGia)",
      'invoice_payer_formula':"SELECT id FROM ChiTietHoaDon WHERE isDeleted=0 AND (tyLeHuong<0 OR tyLeHuong>100 OR soTienBHYT<>ROUND(CASE WHEN giaBHYT<donGia THEN giaBHYT ELSE donGia END*soLuong*tyLeHuong/100.0,0))",
      'invoice_duplicate_cls_charge':"SELECT maHoaDon id FROM ChiTietHoaDon WHERE isDeleted=0 AND loaiDoiTuong='DICH_VU_CLS' GROUP BY maHoaDon,maDoiTuong HAVING COUNT(*)>1",
      'debt_patient':"SELECT d.id FROM CongNoBenhNhan d JOIN HoaDon h ON h.id=d.maHoaDon WHERE d.isDeleted=0 AND d.maBenhNhan<>h.maBenhNhan",
      'debt_status':"SELECT id FROM CongNoBenhNhan WHERE isDeleted=0 AND ((soTienNo<=soTienDaTra AND trangThai<>'DA_TAT_TOAN') OR (soTienNo>soTienDaTra AND trangThai NOT IN('DANG_NO','QUA_HAN')))",
      'stock_duplicate_lots':"SELECT maKho id FROM TonKho WHERE isDeleted=0 GROUP BY maKho,maItem,soLo,hanSuDung HAVING COUNT(*)>1",
      'stock_nonpositive_transaction':"SELECT id FROM InventoryTransaction WHERE soLuongThayDoi=0",
      'stock_expired_dispense':"SELECT x.id FROM ChiTietXuatKho x JOIN PhieuXuatKho p ON p.id=x.maPhieuXuat JOIN TonKho t ON t.id=x.maTonKho WHERE x.isDeleted=0 AND p.isDeleted=0 AND CAST(p.ngayXuat AS date)>t.hanSuDung",
      'stock_issue_lot_scope':"SELECT x.id FROM ChiTietXuatKho x JOIN PhieuXuatKho p ON p.id=x.maPhieuXuat JOIN TonKho t ON t.id=x.maTonKho WHERE x.isDeleted=0 AND (p.maKhoXuat<>t.maKho OR x.maItem<>t.maItem)",
      'stock_issue_total':"SELECT p.id FROM PhieuXuatKho p CROSS APPLY(SELECT ISNULL(SUM(x.soLuong*x.donGia),0) total FROM ChiTietXuatKho x WHERE x.maPhieuXuat=p.id AND x.isDeleted=0) x WHERE p.isDeleted=0 AND p.trangThaiNoiBo IN('DA_XUAT','DA_NHAN_HANG','RECEIVED') AND p.tongTien<>x.total",
      'receipt_stock_total':"SELECT p.id FROM PhieuNhapKho p CROSS APPLY(SELECT ISNULL(SUM(c.soLuong*c.giaNhap),0) total FROM ChiTietNhapKho c WHERE c.maPhieuNhap=p.id AND c.isDeleted=0) x WHERE p.isDeleted=0 AND p.tongTien<>x.total",
      'supplier_overpayment':"SELECT p.id FROM PhieuNhapKho p CROSS APPLY(SELECT ISNULL(SUM(soTien),0) paid FROM ThanhToanPhieuNhap t WHERE t.maPhieuNhap=p.id AND t.isDeleted=0 AND t.trangThai='HOAT_DONG') x WHERE p.isDeleted=0 AND x.paid>p.tongTien",
      'purchase_order_total':"SELECT p.id FROM DonDatHang p CROSS APPLY(SELECT ISNULL(SUM(c.soLuongDat*c.donGia),0) total FROM ChiTietDonDatHang c WHERE c.maDonDatHang=p.id AND c.isDeleted=0) x WHERE p.isDeleted=0 AND p.tongTien<>x.total",
      'stocktake_difference':"SELECT id FROM KiemKeDem WHERE isDeleted=0 AND soLuongThucTe-soLuongSoSach<>chenhLech",
      'transfer_header_state':"SELECT c.maPhieuXuat id FROM TuTrucChuyenKho c JOIN PhieuXuatKho p ON p.id=c.maPhieuXuat WHERE (c.trangThai='RECEIVED' AND p.trangThaiNoiBo NOT IN('DA_NHAN_HANG','RECEIVED')) OR (c.trangThai='APPROVED' AND p.trangThaiNoiBo<>'DA_DUYET') OR (c.trangThai='REQUESTED' AND p.trangThaiNoiBo<>'CHO_DUYET')",
      'transfer_line_allocations':"SELECT d.id FROM TuTrucChuyenKhoDong d CROSS APPLY(SELECT ISNULL(SUM(l.soLuongXuat),0) issued,ISNULL(SUM(l.soLuongNhan),0) received FROM TuTrucChuyenKhoLo l WHERE l.maDong=d.id) x WHERE d.soLuongXuat<>x.issued OR d.soLuongNhan<>x.received",
      'transfer_receive_allocations':"SELECT l.id FROM TuTrucChuyenKhoLo l CROSS APPLY(SELECT ISNULL(SUM(n.soLuongNhan),0) received FROM TuTrucChuyenKhoNhan n WHERE n.maPhanBo=l.id) x WHERE l.soLuongNhan<>x.received",
      'transfer_lot_item':"SELECT a.id FROM TuTrucChuyenKhoLo a JOIN TuTrucChuyenKhoDong d ON d.id=a.maDong JOIN TonKho s ON s.id=a.maTonKhoXuat JOIN TonKho t ON t.id=a.maTonKhoNhan WHERE s.maItem<>d.maItem OR t.maItem<>d.maItem OR s.soLo<>t.soLo OR s.hanSuDung<>t.hanSuDung",
      'consumption_scope':"SELECT t.id FROM TuTrucTieuHao t JOIN ChiDinhDichVu c ON c.id=t.maChiDinhDichVu JOIN LuotKham l ON l.id=c.maLuotKham WHERE t.maDichVu<>c.maDichVu OR t.maCoSo<>l.maCoSo",
      'consumption_lot_item':"SELECT l.id FROM TuTrucTieuHaoLo l JOIN TuTrucTieuHaoDong d ON d.id=l.maDong JOIN TonKho t ON t.id=l.maTonKho WHERE d.maKho<>t.maKho OR d.maItem<>t.maItem",
      'consumption_line_header_state':"SELECT d.id FROM TuTrucTieuHaoDong d JOIN TuTrucTieuHao t ON t.id=d.maTieuHao WHERE t.trangThai='POSTED' AND d.trangThai<>'POSTED'",
      'consumption_missing_replenishment':"SELECT d.id FROM TuTrucTieuHaoDong d WHERE d.trangThai='POSTED' AND d.soLuongThucTe>0 AND NOT EXISTS(SELECT 1 FROM TuTrucNhuCauBu n WHERE n.maTieuHaoDong=d.id)",
      'replenishment_quantity_scope':"SELECT n.id FROM TuTrucNhuCauBu n JOIN TuTrucTieuHaoDong d ON d.id=n.maTieuHaoDong WHERE n.soLuongCoTheBu<>d.soLuongThucTe OR n.maKho<>d.maKho OR n.maItem<>d.maItem",
      'replenishment_status':"SELECT id FROM TuTrucNhuCauBu WHERE (soLuongDaClaim=0 AND trangThai NOT IN('OPEN','CLOSED')) OR (soLuongDaClaim=soLuongCoTheBu AND trangThai NOT IN('CLAIMED','CLOSED')) OR (soLuongDaClaim>0 AND soLuongDaClaim<soLuongCoTheBu AND trangThai NOT IN('PARTIAL','CLOSED'))",
      'roster_employment':"SELECT l.id FROM LichLamViec l JOIN NhanVien n ON n.id=l.maNhanVien WHERE l.isDeleted=0 AND (l.ngayLamViec<n.ngayVaoLam OR l.ngayLamViec>=n.ngayNghiViec)",
      'roster_department':"SELECT l.id FROM LichLamViec l WHERE l.isDeleted=0 AND NOT EXISTS(SELECT 1 FROM NhanVienKhoa k WHERE k.maNhanVien=l.maNhanVien AND k.maKhoa=l.maKhoa AND k.isDeleted=0)",
      'roster_room':"SELECT l.id FROM LichLamViec l JOIN PhongKham p ON p.id=l.maPhongKham WHERE l.isDeleted=0 AND (l.maKhoa<>p.maKhoa OR p.isDeleted=1)",
      'roster_shift_inactive':"SELECT l.id FROM LichLamViec l JOIN CaTruc c ON c.id=l.maCaTruc WHERE l.isDeleted=0 AND (c.isDeleted=1 OR c.hoatDong=0)",
      'roster_overlaps':"SELECT a.id FROM LichLamViec a JOIN CaTruc ca ON ca.id=a.maCaTruc JOIN LichLamViec b ON b.maNhanVien=a.maNhanVien AND b.id>a.id JOIN CaTruc cb ON cb.id=b.maCaTruc WHERE a.isDeleted=0 AND b.isDeleted=0 AND DATEADD(second,DATEDIFF(second,CAST('00:00' AS time),ca.gioBatDau),CAST(a.ngayLamViec AS datetime2))<DATEADD(day,CASE WHEN cb.gioKetThuc<=cb.gioBatDau THEN 1 ELSE 0 END,DATEADD(second,DATEDIFF(second,CAST('00:00' AS time),cb.gioKetThuc),CAST(b.ngayLamViec AS datetime2))) AND DATEADD(second,DATEDIFF(second,CAST('00:00' AS time),cb.gioBatDau),CAST(b.ngayLamViec AS datetime2))<DATEADD(day,CASE WHEN ca.gioKetThuc<=ca.gioBatDau THEN 1 ELSE 0 END,DATEADD(second,DATEDIFF(second,CAST('00:00' AS time),ca.gioKetThuc),CAST(a.ngayLamViec AS datetime2)))",
      'attendance_reported_hours':"SELECT id FROM ChamCong WHERE isDeleted=0 AND ABS(ISNULL(soGioLam,0)-CASE WHEN thoiGianCheckIn IS NULL OR thoiGianCheckOut IS NULL THEN 0 ELSE ROUND(DATEDIFF(minute,thoiGianCheckIn,thoiGianCheckOut)/60.0,2) END)>0.01",
      'attendance_absence_hours':"SELECT id FROM ChamCong WHERE isDeleted=0 AND trangThai IN('NGHI_PHEP','VANG_MAT') AND (thoiGianCheckIn IS NOT NULL OR thoiGianCheckOut IS NOT NULL OR soGioLam<>0)",
      'payroll_period_dates':"SELECT id FROM KyLuong WHERE isDeleted=0 AND (thang<>MONTH(tuNgay) OR nam<>YEAR(tuNgay) OR denNgay<tuNgay OR denNgay<>EOMONTH(tuNgay))",
      'payroll_employee_employment':"SELECT b.id FROM BangLuong b JOIN KyLuong k ON k.id=b.maKyLuong JOIN NhanVien n ON n.id=b.maNhanVien WHERE b.isDeleted=0 AND (n.ngayVaoLam>k.denNgay OR n.ngayNghiViec<=k.tuNgay)",
      'payroll_missing_eligible_employee':"SELECT k.id FROM KyLuong k CROSS JOIN NhanVien n WHERE k.isDeleted=0 AND n.isDeleted=0 AND n.hoatDong=1 AND (n.ngayVaoLam IS NULL OR n.ngayVaoLam<=k.denNgay) AND (n.ngayNghiViec IS NULL OR n.ngayNghiViec>k.tuNgay) AND NOT EXISTS(SELECT 1 FROM BangLuong b WHERE b.maKyLuong=k.id AND b.maNhanVien=n.id AND b.isDeleted=0)",
      'payroll_duplicate_employee':"SELECT maKyLuong id FROM BangLuong WHERE isDeleted=0 GROUP BY maKyLuong,maNhanVien HAVING COUNT(*)>1",
      'catalog_department_facility':"SELECT p.id FROM PhongKham p JOIN Khoa k ON k.id=p.maKhoa WHERE p.isDeleted=0 AND k.isDeleted=1",
      'service_missing_price':"SELECT id FROM DanhMucDichVu WHERE isDeleted=0 AND hoatDong=1 AND (donGia<0 OR giaBHYT<0)",
      'item_price_thresholds':"SELECT id FROM Item WHERE isDeleted=0 AND (giaNhapMacDinh<0 OR giaBanMacDinh<0 OR tonToiThieu<0 OR tonToiDa<tonToiThieu OR vatMua<0 OR vatMua>100 OR canhBaoHSD<0)",
      'report_catalog_missing_resource':"SELECT id FROM DanhMucBaoCao WHERE isDeleted=0 AND (NULLIF(reportKey,'') IS NULL OR NULLIF(tenBaoCao,N'') IS NULL)",
      'employee_role_missing':"SELECT n.id FROM NhanVien n WHERE n.isDeleted=0 AND n.hoatDong=1 AND NOT EXISTS(SELECT 1 FROM NhanVienVaiTro r JOIN VaiTro v ON v.id=r.maVaiTro AND v.isDeleted=0 WHERE r.maNhanVien=n.id AND r.isDeleted=0)",
      'employee_facility_missing':"SELECT n.id FROM NhanVien n WHERE n.isDeleted=0 AND n.hoatDong=1 AND NOT EXISTS(SELECT 1 FROM PhanQuyenCoSo p JOIN CoSo c ON c.id=p.maCoSo AND c.isDeleted=0 WHERE p.maNhanVien=n.id AND p.isDeleted=0)",
      'employee_department_facility':"SELECT k.id FROM NhanVienKhoa k JOIN Khoa d ON d.id=k.maKhoa WHERE k.isDeleted=0 AND NOT EXISTS(SELECT 1 FROM PhanQuyenCoSo p WHERE p.maNhanVien=k.maNhanVien AND p.maCoSo=d.maCoSo AND p.isDeleted=0)",
      'employee_employment_dates':"SELECT id FROM NhanVien WHERE isDeleted=0 AND ngayNghiViec<ngayVaoLam",
      'conversion_ratio':"SELECT id FROM DonViTinhQuyDoi WHERE isDeleted=0 AND (tyLeQuyDoi<=0 OR giaBan<0 OR NULLIF(tenDonVi,N'') IS NULL)",
      'cabinet_par_thresholds':"SELECT id FROM TuTrucDinhMuc WHERE isDeleted=0 AND (soLuongToiThieu<0 OR soLuongMucTieu<soLuongToiThieu OR soLuongToiDa<soLuongMucTieu)",
      'cabinet_department_facility':"SELECT m.id FROM TuTrucKhoKhoa m JOIN Kho k ON k.id=m.maKho JOIN Khoa d ON d.id=m.maKhoa WHERE m.maCoSo<>k.maCoSo OR m.maCoSo<>d.maCoSo",
      'cabinet_definition_scope':"SELECT c.id FROM DichVuVatTuHaoPhi c JOIN Kho k ON k.id=c.maKho JOIN Khoa d ON d.id=c.maKhoa WHERE c.maCoSo<>k.maCoSo OR c.maCoSo<>d.maCoSo",
      'signature_required_metadata':"SELECT id FROM KyDuyetTaiLieu WHERE isDeleted=0 AND (NULLIF(maBamNoiDung,'') IS NULL OR NULLIF(tenNguoiKy,N'') IS NULL OR ngayKy IS NULL)",
      'audit_medical_scope':"SELECT a.id FROM NhatKyHoSoBenhAn a JOIN LuotKham l ON l.id=a.maLuotKham WHERE a.maCoSo IS NOT NULL AND a.maCoSo<>l.maCoSo",
      'inpatient_referral_time':"SELECT maLuotKhamNguon id FROM TiepNhanDieuTri WHERE trangThai='DA_TIEP_NHAN' AND tiepNhanLuc<chiDinhLuc",
      'inpatient_bed_duplicate_occupancy':"SELECT MIN(maLuotKham) id FROM PhanGiuongNoiTru WHERE dangSuDung=1 GROUP BY tenBuong,maGiuong HAVING COUNT(*)>1",
      'permissions_allowed_without_scope':"SELECT maVaiTro id FROM MaTranPhanQuyen WHERE isDeleted=0 AND duocPhep=1 AND NULLIF(phamViDuLieu,'') IS NULL",
    }


def audit(report):
    report.mkdir(parents=True,exist_ok=True)
    metadata=query("SELECT t.name tbl,c.name col,ty.name typ,c.is_nullable,c.is_identity FROM sys.tables t JOIN sys.columns c ON c.object_id=t.object_id JOIN sys.types ty ON ty.user_type_id=c.user_type_id WHERE t.is_ms_shipped=0 ORDER BY t.name,c.column_id")
    save=lambda name,data:(report/name).write_text(json.dumps(data,ensure_ascii=False,indent=2))
    save('schema.json',metadata)
    tables={name:{r['col'] for r in metadata if r['tbl']==name} for name in {r['tbl'] for r in metadata}}
    inventory=query("SELECT t.name tbl,SUM(p.rows) rows FROM sys.tables t JOIN sys.partitions p ON p.object_id=t.object_id AND p.index_id IN(0,1) WHERE t.is_ms_shipped=0 GROUP BY t.name ORDER BY t.name")
    save('inventory.json',inventory)
    rules=checks()
    enum_fields={
       ('LichHen','trangThai'):('TrangThaiLichHen',[]),('LuotKham','trangThai'):('TrangThaiLuotKham',[]),
       ('DonThuoc','trangThai'):('TrangThaiDonThuoc',[]),('HoaDon','trangThai'):('TrangThaiHoaDon',[]),
       ('CongNoBenhNhan','trangThai'):('TrangThaiCongNo',[]),('ChiDinhDichVu','trangThai'):('TrangThaiChiDinhDichVu',[]),
       ('ChamCong','trangThai'):('TrangThaiChamCong',['DUNG_GIO']),('LichLamViec','trangThai'):('TrangThaiLichLamViec',[]),
       ('LichLamViec','nguonLich'):('NguonLich',[]),('PhieuNhapKho','trangThai'):('TrangThaiPhieuNhap',[]),
       ('DonDatHang','trangThai'):('TrangThaiDonDatHang',[]),('KiemKe','trangThai'):('TrangThaiKiemKe',[]),
       ('Kho','trangThai'):('TrangThaiKho',['NGUNG_HOAT_DONG']),('Item','loaiItem'):('LoaiMatHang',['THUC_PHAM_CHUC_NANG']),
       ('DanhMucDichVu','loaiDichVu'):('LoaiDichVu',['KHAM_BENH','CDHA','DVKHAC']),
       ('LuotKham','hinhThucDieuTri'):('HinhThucDieuTri',[]),('LuotKham','huongXuTri'):('HuongXuTri',[]),
       ('LuotKham','ketQuaDieuTri'):('KetQuaDieuTri',[]),('LuotKham','doiTuongKham'):('DoiTuongKham',[]),
       ('PhieuXuatKho','loaiXuat'):('LoaiXuatKho',[]),
    }
    for (table,col),(enum,aliases) in enum_fields.items():
        src=(ROOT/'clinic-domain/src/main/java/vn/clinicmanagement/domain/common/enums'/f'{enum}.java').read_text()
        values=re.findall(r'^\s+([A-Z][A-Z_0-9]+)\(',src,re.MULTILINE)+aliases
        allowed=','.join("'"+v+"'" for v in values)
        active='isDeleted=0 AND ' if 'isDeleted' in tables[table] else ''
        rules[f'enum.{table}.{col}']=f'SELECT id FROM [{table}] WHERE {active}[{col}] IS NOT NULL AND [{col}] NOT IN({allowed})'
    # Check all declared foreign keys for active children of soft-deleted parents.
    keys=query("SELECT f.name,OBJECT_NAME(f.parent_object_id) child,cc.name childCol,OBJECT_NAME(f.referenced_object_id) parent,pc.name parentCol FROM sys.foreign_keys f JOIN sys.foreign_key_columns fc ON fc.constraint_object_id=f.object_id JOIN sys.columns cc ON cc.object_id=fc.parent_object_id AND cc.column_id=fc.parent_column_id JOIN sys.columns pc ON pc.object_id=fc.referenced_object_id AND pc.column_id=fc.referenced_column_id")
    save('foreign-keys.json',keys)
    for fk in keys:
        if 'isDeleted' in tables[fk['child']] and 'isDeleted' in tables[fk['parent']]:
            rules['soft_delete.'+fk['name']]=f"SELECT 1 id FROM [{fk['child']}] c JOIN [{fk['parent']}] p ON p.[{fk['parentCol']}]=c.[{fk['childCol']}] WHERE c.isDeleted=0 AND p.isDeleted=1"
    # Generic checks cover every table that has the relevant lifecycle columns.
    for table,cols in sorted(tables.items()):
        if not re.fullmatch(r'[A-Za-z_][A-Za-z_0-9]*',table):raise RuntimeError('Unexpected identifier')
        active='isDeleted=0 AND ' if 'isDeleted' in cols else ''
        if 'version' in cols:rules[f'generic.{table}.negative_version']=f'SELECT 1 id FROM dbo.[{table}] WHERE version<0'
        if 'createdAt' in cols:rules[f'generic.{table}.future_creation']=f"SELECT 1 id FROM dbo.[{table}] WHERE createdAt>DATEADD(hour,7,SYSUTCDATETIME())"
        if 'id' in cols:rules[f'generic.{table}.nonpositive_id']=f'SELECT id FROM dbo.[{table}] WHERE id<=0'
    save('rules.json',rules)
    results=[]
    names=list(rules)
    for start in range(0,len(names),12):
        batch=names[start:start+12]
        sql=' UNION ALL '.join(f"SELECT '{name}' checkName,(SELECT COUNT_BIG(*) FROM ({rules[name]}) candidates) failures" for name in batch)
        try: results.extend(query(sql))
        except RuntimeError:
            # Isolate bad checks rather than dropping coverage for the whole batch.
            for name in batch:
                try:results.extend(query(f"SELECT '{name}' checkName,(SELECT COUNT_BIG(*) FROM ({rules[name]}) candidates) failures"))
                except RuntimeError as error:results.append({'checkName':name,'error':str(error)})
    base=(ROOT/'scripts/sql-phu/verify_demo_current.sql').read_text().split('IF EXISTS(SELECT 1 FROM #Checks WHERE failures<>0)')[0]
    raw=execute("DECLARE @Today date=CAST(DATEADD(hour,7,SYSUTCDATETIME()) AS date),@Now datetime2=DATEADD(hour,7,SYSUTCDATETIME());"+base+'SELECT checkName,failures FROM #Checks FOR JSON PATH;',timeout=120)
    results.extend(json.loads(raw.replace('\n','')))
    details={}
    for result in results:
        name=result['checkName']
        if result.get('failures',0)>0 and name in rules:details[name]=query('SELECT TOP (200) * FROM ('+rules[name]+') candidates')
    save('checks.json',results);save('findings.json',details)
    save('coverage.json',{'tables':sorted(tables),'tablesCount':len(tables),'checks':len(results),'errors':[x for x in results if 'error' in x]})
    print(json.dumps({'tables':len(tables),'checks':len(results),'findings':[r for r in results if r.get('failures',0)>0 or 'error' in r]},ensure_ascii=False,indent=2))
    return results


if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--report',type=Path,required=True)
    audit(p.parse_args().report)
