#!/usr/bin/env python3
"""Read-only inventory for incremental maintenance of the isolated demo database."""
import json
from pathlib import Path
from complete_demo_month_roster import execute

ROOT = Path(__file__).resolve().parents[1]


def query(sql):
    output = execute(sql + ' FOR JSON PATH,INCLUDE_NULL_VALUES;').replace('\n', '').strip()
    return json.loads(output) if output else []


def audit(report):
    report.mkdir(parents=True, exist_ok=True)
    queries = {
        'clock': "SELECT DB_NAME() db,CAST(SYSUTCDATETIME() AT TIME ZONE 'UTC' AT TIME ZONE 'SE Asia Standard Time' AS datetime2) vietnamTime",
        'schema': """SELECT t.name tbl,c.name col,ty.name typ,c.max_length,c.precision,c.scale,c.is_nullable,c.is_identity,c.is_computed,dc.definition def
            FROM sys.tables t JOIN sys.columns c ON c.object_id=t.object_id JOIN sys.types ty ON ty.user_type_id=c.user_type_id
            LEFT JOIN sys.default_constraints dc ON dc.object_id=c.default_object_id WHERE t.is_ms_shipped=0 ORDER BY t.name,c.column_id""",
        'constraints': "SELECT OBJECT_NAME(parent_object_id) tbl,name,definition FROM sys.check_constraints ORDER BY tbl,name",
        'triggers': "SELECT OBJECT_NAME(parent_id) tbl,name,OBJECT_DEFINITION(object_id) definition FROM sys.triggers ORDER BY tbl,name",
        'patients': """SELECT CASE WHEN maBenhNhanFormat LIKE 'DEMO26-%' AND diaChi LIKE N'%GIẢ LẬP%' THEN 'original-synthetic' ELSE 'other' END label,COUNT(*) n
            FROM BenhNhan WHERE isDeleted=0 GROUP BY CASE WHEN maBenhNhanFormat LIKE 'DEMO26-%' AND diaChi LIKE N'%GIẢ LẬP%' THEN 'original-synthetic' ELSE 'other' END""",
        'days': """WITH d AS (SELECT CAST('20261201' AS date) day UNION ALL SELECT DATEADD(day,1,day) FROM d WHERE day<CAST(DATEADD(hour,7,SYSUTCDATETIME()) AS date))
            SELECT day,(SELECT COUNT(*) FROM LuotKham x WHERE x.isDeleted=0 AND x.ngayKham=d.day) visits,
            (SELECT COUNT(*) FROM LichHen x WHERE x.isDeleted=0 AND CAST(x.thoiGianBatDau AS date)=d.day) appointments,
            (SELECT COUNT(*) FROM ChiDinhDichVu x WHERE x.isDeleted=0 AND CAST(x.thoiGianChiDinh AS date)=d.day) orders,
            (SELECT COUNT(*) FROM HoaDon x WHERE x.isDeleted=0 AND CAST(x.ngayLap AS date)=d.day) invoices,
            (SELECT COUNT(*) FROM LichLamViec x WHERE x.isDeleted=0 AND x.ngayLamViec=d.day) shifts,
            (SELECT COUNT(*) FROM ChamCong c JOIN LichLamViec x ON x.id=c.maLichLamViec WHERE c.isDeleted=0 AND x.isDeleted=0 AND x.ngayLamViec=d.day) attendance FROM d""",
        'visit_states': "SELECT hinhThucDieuTri,trangThai,COUNT(*) n,MIN(ngayKham) earliest,MAX(ngayKham) latest FROM LuotKham WHERE isDeleted=0 GROUP BY hinhThucDieuTri,trangThai",
        'pending': """SELECT l.*,CASE WHEN b.maBenhNhanFormat LIKE 'DEMO26-%' AND b.diaChi LIKE N'%GIẢ LẬP%' THEN 1 ELSE 0 END syntheticPatient
            FROM LuotKham l JOIN BenhNhan b ON b.id=l.maBenhNhan WHERE l.isDeleted=0 AND l.trangThai NOT IN('HOAN_THANH','DA_HUY') ORDER BY l.id""",
        'orders': "SELECT d.loaiDichVu,c.trangThai,COUNT(*) n FROM ChiDinhDichVu c JOIN DanhMucDichVu d ON d.id=c.maDichVu WHERE c.isDeleted=0 GROUP BY d.loaiDichVu,c.trangThai",
        'pending_orders': "SELECT c.* FROM ChiDinhDichVu c WHERE c.isDeleted=0 AND c.trangThai NOT IN('DA_DUYET_KET_QUA','DA_HUY') ORDER BY c.id",
        'prescriptions': "SELECT trangThai,COUNT(*) n FROM DonThuoc WHERE isDeleted=0 GROUP BY trangThai",
        'pending_rx': "SELECT d.*,c.maItem,c.soLuongKe,c.soLuongDaXuat,c.donGiaKe FROM DonThuoc d LEFT JOIN ChiTietDonThuoc c ON c.maDonThuoc=d.id AND c.isDeleted=0 WHERE d.isDeleted=0 AND d.trangThai NOT IN('DA_XUAT_HET','DA_HUY')",
        'invoices': "SELECT trangThai,COUNT(*) n,SUM(soTienBenhNhanChiTra-daThanhToan) balance FROM HoaDon WHERE isDeleted=0 GROUP BY trangThai",
        'referrals': "SELECT * FROM TiepNhanDieuTri",
        'beds': "SELECT * FROM PhanGiuongNoiTru",
        'employees': "SELECT id,username,hoatDong,ngayVaoLam,ngayNghiViec FROM NhanVien WHERE isDeleted=0",
        'services': "SELECT id,maDichVu,tenDichVu,loaiDichVu,donGia,giaBHYT FROM DanhMucDichVu WHERE isDeleted=0",
        'scope': "SELECT n.id employee,n.username,k.maKhoa,p.id room,p.tenPhong FROM NhanVien n JOIN NhanVienKhoa k ON k.maNhanVien=n.id AND k.isDeleted=0 JOIN PhongKham p ON p.maKhoa=k.maKhoa AND p.isDeleted=0 AND p.hoatDong=1 WHERE n.isDeleted=0 AND n.hoatDong=1",
        'attendance_missing': """SELECT l.id,l.maNhanVien,l.ngayLamViec,ca.gioBatDau,ca.gioKetThuc,c.id attendanceId,c.trangThai,c.thoiGianCheckIn,c.thoiGianCheckOut,c.soGioLam
            FROM LichLamViec l JOIN CaTruc ca ON ca.id=l.maCaTruc LEFT JOIN ChamCong c ON c.maLichLamViec=l.id AND c.isDeleted=0
            WHERE l.isDeleted=0 AND l.ngayLamViec>='20261201' AND l.ngayLamViec<=CAST(DATEADD(hour,7,SYSUTCDATETIME()) AS date)
            AND (c.id IS NULL OR (c.thoiGianCheckIn IS NOT NULL AND c.thoiGianCheckOut IS NULL)) ORDER BY l.ngayLamViec,l.id""",
        'payroll': "SELECT k.id,k.nam,k.thang,k.daChot,COUNT(b.id) employees,SUM(b.thucLinh) total FROM KyLuong k LEFT JOIN BangLuong b ON b.maKyLuong=k.id AND b.isDeleted=0 WHERE k.isDeleted=0 GROUP BY k.id,k.nam,k.thang,k.daChot",
        'issues': """SELECT 'completed_without_diagnosis' checkName,COUNT_BIG(*) failures FROM LuotKham l WHERE l.isDeleted=0 AND l.trangThai='HOAN_THANH' AND NOT EXISTS(SELECT 1 FROM ChanDoan c WHERE c.maLuotKham=l.id AND c.isDeleted=0)
            UNION ALL SELECT 'completed_without_vitals',COUNT_BIG(*) FROM LuotKham l WHERE l.isDeleted=0 AND l.trangThai='HOAN_THANH' AND NOT EXISTS(SELECT 1 FROM SinhHieu s WHERE s.maLuotKham=l.id AND s.isDeleted=0)
            UNION ALL SELECT 'invoice_empty',COUNT_BIG(*) FROM HoaDon h WHERE h.isDeleted=0 AND h.trangThai<>'DA_HUY' AND NOT EXISTS(SELECT 1 FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0)
            UNION ALL SELECT 'invoice_totals',COUNT_BIG(*) FROM HoaDon h CROSS APPLY(SELECT ISNULL(SUM(soLuong*donGia),0) total,ISNULL(SUM(soTienBHYT),0) insurance,ISNULL(SUM(soTienBenhNhan),0) patient FROM ChiTietHoaDon c WHERE c.maHoaDon=h.id AND c.isDeleted=0) x WHERE h.isDeleted=0 AND (h.tongTien<>x.total OR h.soTienBaoHiemChiTra<>x.insurance OR h.soTienBenhNhanChiTra<>x.patient)
            UNION ALL SELECT 'receipt_refund_balance',COUNT_BIG(*) FROM HoaDon h OUTER APPLY(SELECT ISNULL(SUM(soTien),0) paid FROM PhieuThu p WHERE p.maHoaDon=h.id AND p.isDeleted=0) p OUTER APPLY(SELECT ISNULL(SUM(soTien),0) refund FROM PhieuHoanTra r WHERE r.maHoaDon=h.id AND r.isDeleted=0) r WHERE h.isDeleted=0 AND (h.daThanhToan<>p.paid-r.refund OR h.soTienHoanTra<>r.refund)
            UNION ALL SELECT 'negative_inventory',COUNT_BIG(*) FROM TonKho WHERE soLuongTon<0
            UNION ALL SELECT 'inventory_balance',COUNT_BIG(*) FROM TonKho t OUTER APPLY(SELECT ISNULL(SUM(soLuongThayDoi),0) qty FROM InventoryTransaction i WHERE i.maTonKho=t.id) x WHERE t.soLuongTon<>x.qty
            UNION ALL SELECT 'inventory_chain',COUNT_BIG(*) FROM (SELECT tonTruocKhiThayDoi,LAG(tonSauKhiThayDoi,1,0) OVER(PARTITION BY maTonKho ORDER BY thoiGian,id) prev FROM InventoryTransaction) x WHERE prev<>tonTruocKhiThayDoi
            UNION ALL SELECT 'duplicate_active_invoice',COUNT_BIG(*) FROM (SELECT maLuotKham FROM HoaDon WHERE isDeleted=0 GROUP BY maLuotKham HAVING COUNT(*)>1) x
            UNION ALL SELECT 'completed_missing_end',COUNT_BIG(*) FROM LuotKham WHERE isDeleted=0 AND trangThai='HOAN_THANH' AND thoiGianKetThucKham IS NULL
            UNION ALL SELECT 'untrusted_foreign_keys',COUNT_BIG(*) FROM sys.foreign_keys WHERE is_disabled=1 OR is_not_trusted=1"""
    }
    results = {}
    for label, sql in queries.items():
        results[label] = query(sql)
        (report / f'{label}.json').write_text(json.dumps(results[label], ensure_ascii=False, indent=2))
    print(json.dumps({key: results[key] for key in ('clock','patients','days','visit_states','orders','prescriptions','invoices','payroll','issues')}, ensure_ascii=False, indent=2))
    return results


if __name__ == '__main__':
    import argparse
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--report', type=Path, required=True)
    args = parser.parse_args()
    audit(args.report)
