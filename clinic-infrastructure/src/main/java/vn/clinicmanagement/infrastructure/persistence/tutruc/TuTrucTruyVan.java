package vn.clinicmanagement.infrastructure.persistence.tutruc;

import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Lo;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Phieu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static vn.clinicmanagement.infrastructure.persistence.tutruc.TuTrucRepository.TU_TRUC_THANH_VIEN;

final class TuTrucTruyVan {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    TuTrucTruyVan(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    List<Phieu> getPhieu(int facilityId,Integer departmentId,int cabinetId,LocalDateTime from,LocalDateTime until){
        if (facilityId <= 0 || cabinetId <= 0) return List.of();
        String sql = """
                SELECT p.id,'XUAT_KHO' sourceType,CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThaiNoiBo END status,
                  p.createdAt,p.ngayXuat orderDate,p.soPhieuXuat code,N'' executionCode,
                  CASE WHEN p.maKhoNhan=k.id THEN N'Nhập bù' ELSE N'Xuất sử dụng' END ticketType,
                  ISNULL(lk.doiTuongKham,'') patientType,ISNULL(kh.tenKhoa,N'') department,k.tenKho location
                FROM PhieuXuatKho p JOIN Kho k ON (k.id=p.maKhoNhan OR k.id=p.maKhoXuat)
                JOIN Kho source ON source.id=p.maKhoXuat AND source.maCoSo=k.maCoSo
                LEFT JOIN DonThuoc d ON d.id=p.maDonThuoc
                LEFT JOIN LuotKham lk ON lk.id=d.maLuotKham AND lk.maCoSo=k.maCoSo
                OUTER APPLY (SELECT TOP 1 h.maKhoa FROM NhatKyHeThong h
                  WHERE h.hanhDong='INV_ISSUE_CREATED' AND h.loaiDoiTuong='INVENTORY_ISSUE'
                    AND h.maDoiTuong=CAST(p.id AS VARCHAR(50)) AND h.maCoSo=k.maCoSo
                    AND h.ketQua='SUCCESS' AND h.isDeleted=0 ORDER BY h.id) actor
                LEFT JOIN Khoa kh ON kh.id=COALESCE(actor.maKhoa,lk.maKhoa) AND kh.maCoSo=k.maCoSo
                WHERE k.maCoSo=? AND k.id=? AND k.isDeleted=0 AND %s
                  AND p.ngayXuat>=? AND p.ngayXuat<?
                  AND (? IS NULL OR NOT EXISTS(SELECT 1 FROM dbo.TuTrucChuyenKho tc WHERE tc.maPhieuXuat=p.id)
                       OR EXISTS(SELECT 1 FROM dbo.TuTrucChuyenKho tc WHERE tc.maPhieuXuat=p.id AND tc.maKhoa=?))
                UNION ALL
                SELECT p.id,'NHAP_KHO',CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThai END,
                  p.createdAt,p.ngayNhap,p.soPhieuNhap,N'',N'Nhập kho',N'',N'',k.tenKho
                FROM PhieuNhapKho p JOIN Kho k ON k.id=p.maKho
                WHERE k.maCoSo=? AND k.id=? AND k.isDeleted=0 AND %s
                  AND p.ngayNhap>=? AND p.ngayNhap<?
                UNION ALL
                SELECT th.id,'TIEU_HAO_CLS',
                  CASE WHEN th.trangThai='POSTED' THEN 'DA_XUAT' WHEN th.trangThai='REVERSED' THEN 'DA_HUY' ELSE th.trangThai END,
                  th.executedAt,COALESCE(cd.thoiGianChiDinh,th.executedAt),
                  CONCAT('TH-',RIGHT('0000'+CAST(th.id AS VARCHAR(10)),4)),
                  ISNULL(NULLIF(cd.maPhieuChiDinh,''),CONCAT('CD-',th.maChiDinhDichVu)),
                  N'Tiêu hao CLS',
                  ISNULL(lk.doiTuongKham,''),
                  ISNULL(kh.tenKhoa,N''),
                  CONCAT(k.tenKho,CASE WHEN dv.tenDichVu IS NOT NULL THEN N' — '+dv.tenDichVu ELSE N'' END)
                FROM dbo.TuTrucTieuHao th
                JOIN dbo.Kho k ON k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND %s
                LEFT JOIN dbo.ChiDinhDichVu cd ON cd.id=th.maChiDinhDichVu
                LEFT JOIN dbo.DanhMucDichVu dv ON dv.id=th.maDichVu
                LEFT JOIN dbo.LuotKham lk ON lk.id=cd.maLuotKham
                LEFT JOIN dbo.Khoa kh ON kh.id=th.maKhoa
                WHERE th.maCoSo=?
                  AND th.trangThai<>'NO_DEFINITION'
                  AND EXISTS(SELECT 1 FROM dbo.TuTrucTieuHaoDong d WHERE d.maTieuHao=th.id AND d.maKho=k.id)
                  AND th.executedAt>=? AND th.executedAt<?
                  AND (? IS NULL OR th.maKhoa=?)
                ORDER BY orderDate DESC,id DESC
                """.formatted(TU_TRUC_THANH_VIEN, TU_TRUC_THANH_VIEN, TU_TRUC_THANH_VIEN);
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1,facilityId);lenhTruyVan.setInt(2,cabinetId);lenhTruyVan.setTimestamp(3,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(4,Timestamp.valueOf(until));
            if(departmentId==null){lenhTruyVan.setNull(5,Types.INTEGER);lenhTruyVan.setNull(6,Types.INTEGER);}else{lenhTruyVan.setInt(5,departmentId);lenhTruyVan.setInt(6,departmentId);}
            lenhTruyVan.setInt(7,facilityId);lenhTruyVan.setInt(8,cabinetId);lenhTruyVan.setTimestamp(9,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(10,Timestamp.valueOf(until));
            lenhTruyVan.setInt(11,cabinetId);lenhTruyVan.setInt(12,facilityId);lenhTruyVan.setInt(13,facilityId);
            lenhTruyVan.setTimestamp(14,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(15,Timestamp.valueOf(until));
            if(departmentId==null){lenhTruyVan.setNull(16,Types.INTEGER);lenhTruyVan.setNull(17,Types.INTEGER);}else{lenhTruyVan.setInt(16,departmentId);lenhTruyVan.setInt(17,departmentId);}
            List<Phieu> ketQua2 = new ArrayList<>();
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { while (ketQuaTruyVan.next()) ketQua2.add(new Phieu(
                    ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getString("sourceType"), ketQuaTruyVan.getString("status"), time(ketQuaTruyVan,"createdAt"),
                    time(ketQuaTruyVan,"orderDate"), ketQuaTruyVan.getString("code"), Objects.requireNonNullElse(ketQuaTruyVan.getString("executionCode"), ""), ketQuaTruyVan.getString("ticketType"),
                    ketQuaTruyVan.getString("patientType"), ketQuaTruyVan.getString("department"), ketQuaTruyVan.getString("location"))); }
            return List.copyOf(ketQua2);
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được phiếu tủ trực.", ex); }
    }

    List<Lo> getLoTonKho(int facilityId, int warehouseId, boolean includeDepleted) {
        if (facilityId <= 0 || warehouseId <= 0) return List.of();
        String sql = """
                SELECT t.id,i.id,i.maItem,i.tenItem,i.donViCoBan,t.soLo,t.hanSuDung,t.soLuongTon,i.loaiItem,
                       t.giaNhap,i.soDangKy
                FROM TonKho t JOIN Kho k ON k.id=t.maKho JOIN Item i ON i.id=t.maItem
                WHERE k.maCoSo=? AND k.id=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'
                  AND t.isDeleted=0 AND i.isDeleted=0
                """ + (includeDepleted ? "" : " AND t.soLuongTon>0") + " ORDER BY t.hanSuDung,i.tenItem,t.id";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId); lenhTruyVan.setInt(2, warehouseId);
            List<Lo> ketQua2 = new ArrayList<>();
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { while (ketQuaTruyVan.next()) ketQua2.add(new Lo(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getInt(2), ketQuaTruyVan.getString(3),
                    ketQuaTruyVan.getString(4), ketQuaTruyVan.getString(5), ketQuaTruyVan.getString(6), ketQuaTruyVan.getDate(7).toLocalDate(), ketQuaTruyVan.getBigDecimal(8),
                    ketQuaTruyVan.getString(9), ketQuaTruyVan.getBigDecimal(10), ketQuaTruyVan.getString(11))); }
            return List.copyOf(ketQua2);
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được tồn vật tư theo lô.", ex); }
    }

    private static LocalDateTime time(ResultSet rs,String column) throws SQLException {
        var giaTri=rs.getTimestamp(column); return giaTri==null?null:giaTri.toLocalDateTime();
    }
}
