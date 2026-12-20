package vn.clinicmanagement.application.billing.handler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.ClinicSummaryStats;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.ReceiptReportRow;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.RevenueVisitRow;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.RoomOption;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.RoomVisitDetail;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.Service019RawRow;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.ServiceTypeReportRow;

// Dieu phoi bao cao doanh thu voi nguon du lieu hien tai
public final class BaoCaoDoanhThuHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private void check(Integer facility) {
        var scope = nguCanhHienTai();
        var phamVi = phamViDuLieu(scope, "BAO_CAO",
                vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_DOANH_THU)
                .orElseThrow(() -> new SecurityException("Không có quyền xem doanh thu."));
        if (phamVi != vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO) {
            yeuCauQuyen("BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_TOAN_CO_SO);
        }
        if (facility != null && facility != scope.idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
    }

    private final IBaoCaoDoanhThuVienPhiRepository duLieu;

    public BaoCaoDoanhThuHandler(IBaoCaoDoanhThuVienPhiRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public List<Service019RawRow> getBaoCaoDichVu019(int maCoSo, int tieuChiTimKiem, LocalDateTime tuNgay, LocalDateTime denNgay) {
        check(maCoSo);
        return duLieu.getBaoCaoDichVu019(maCoSo, tieuChiTimKiem, tuNgay, denNgay);
    }

    public List<ServiceTypeReportRow> getBaoCaoDoanhThuTheoLoaiDichVu(int maCoSo,
             LocalDateTime tuNgay,
             LocalDateTime denNgay,
             Integer maPhong,
             String loaiNhom,
             String tenDichVu,
             boolean nhomTheoNgay,
             boolean nhomTheoPhong) {
        check(maCoSo);
        return duLieu.getBaoCaoDoanhThuTheoLoaiDichVu(maCoSo, tuNgay, denNgay, maPhong, loaiNhom, tenDichVu, nhomTheoNgay, nhomTheoPhong);
    }

    public List<RoomVisitDetail> getBaoCaoDoanhThuTheoPhong(int maCoSo,
             LocalDateTime tuNgay,
             LocalDateTime denNgay,
             Integer maPhong,
             boolean nhomTheoNgay,
             boolean kemDichVu,
             boolean chiLayDaThanhToan) {
        check(maCoSo);
        return duLieu.getBaoCaoDoanhThuTheoPhong(maCoSo, tuNgay, denNgay, maPhong, nhomTheoNgay, kemDichVu, chiLayDaThanhToan);
    }

    public List<ReceiptReportRow> getBaoCaoPhieuThu(int maCoSo,
             boolean locTheoNgay,
             int kieuThoiGian,
             LocalDateTime tuNgay,
             LocalDateTime denNgay,
             int kieuSapXep) {
        check(maCoSo);
        return duLieu.getBaoCaoPhieuThu(maCoSo, locTheoNgay, kieuThoiGian, tuNgay, denNgay, kieuSapXep);
    }

    public List<RevenueVisitRow> getDanhSachLuotKhamBaoCao(int maCoSo,
             boolean locTheoNgayRaVien,
             LocalDateTime tuNgay,
             LocalDateTime denNgay) {
        check(maCoSo);
        return duLieu.getDanhSachLuotKhamBaoCao(maCoSo, locTheoNgayRaVien, tuNgay, denNgay);
    }

    public List<RoomOption> getDanhSachPhongKham(int maCoSo) {
        check(maCoSo);
        return duLieu.getDanhSachPhongKham(maCoSo);
    }

    public List<String> getDanhSachTenDichVu() {
        check(null);
        return duLieu.getDanhSachTenDichVu();
    }

    public List<String> getGiaTriLocDichVu019(int maCoSo, String tenTruongLoc) {
        check(maCoSo);
        return duLieu.getGiaTriLocDichVu019(maCoSo, tenTruongLoc);
    }

    public List<String> getGiaTriLocPhieuThu(int maCoSo, String tenTruongLoc) {
        check(maCoSo);
        return duLieu.getGiaTriLocPhieuThu(maCoSo, tenTruongLoc);
    }

    public ClinicSummaryStats getTongHopKhamBenhVien(int maCoSo, LocalDateTime tuNgay, LocalDateTime denNgay) {
        check(maCoSo);
        return duLieu.getTongHopKhamBenhVien(maCoSo, tuNgay, denNgay);
    }
}
