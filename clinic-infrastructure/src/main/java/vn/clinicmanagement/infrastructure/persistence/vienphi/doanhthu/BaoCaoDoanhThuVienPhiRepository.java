package vn.clinicmanagement.infrastructure.persistence.vienphi.doanhthu;

import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.time.LocalDateTime;
import java.util.List;

/** Lop trung gian doc doanh thu tu co so du lieu. */
public final class BaoCaoDoanhThuVienPhiRepository implements IBaoCaoDoanhThuVienPhiRepository {
    // Truy van phieu thu va luot kham.
    private final DoanhThuPhieuThuQuery cacPhieuThuThanhVien;
    // Truy van dich vu, phong kham va tong hop.
    private final DoanhThuDichVuPhongQuery cacDichVuThanhVien;

    // Tao cac doi tuong truy van dung chung ket noi.
    public BaoCaoDoanhThuVienPhiRepository(JdbcConnectionProvider connections) {
        this.cacPhieuThuThanhVien = new DoanhThuPhieuThuQuery(connections);
        this.cacDichVuThanhVien = new DoanhThuDichVuPhongQuery(connections);
    }

    // Lay luot kham theo co so va khoang thoi gian.
    @Override
    public List<RevenueVisitRow> getDanhSachLuotKhamBaoCao(int facilityId, boolean filterByDischarge, LocalDateTime from, LocalDateTime to) {
        return cacPhieuThuThanhVien.getDanhSachLuotKham(facilityId, filterByDischarge, from, to);
    }

    // Lay bao cao phieu thu theo bo loc.
    @Override
    public List<ReceiptReportRow> getBaoCaoPhieuThu(int facilityId, boolean filterByDate, int timeModeIndex,
                                                    LocalDateTime from, LocalDateTime to, int sortModeIndex) {
        return cacPhieuThuThanhVien.getDuLieuBaoCaoPhieuThu(facilityId, filterByDate, timeModeIndex, from, to, sortModeIndex);
    }

    // Lay gia tri loc phieu thu.
    @Override
    public List<String> getGiaTriLocPhieuThu(int facilityId, String filterKey) {
        return cacPhieuThuThanhVien.getGiaTriLocBaoCaoPhieuThu(facilityId, filterKey);
    }

    // Lay bao cao doanh thu theo loai dich vu.
    @Override
    public List<ServiceTypeReportRow> getBaoCaoDoanhThuTheoLoaiDichVu(int facilityId, LocalDateTime from, LocalDateTime to,
                                                            Integer roomId, String groupType, String serviceName,
                                                            boolean groupByDate, boolean groupByRoom) {
        return cacDichVuThanhVien.getDuLieuBaoCaoTheoLoaiDichVu(facilityId, from, to, roomId, groupType, serviceName, groupByDate, groupByRoom);
    }

    // Lay danh sach ten dich vu.
    @Override
    public List<String> getDanhSachTenDichVu() {
        return cacDichVuThanhVien.getDanhSachTenDichVu();
    }

    // Lay danh sach phong kham cua co so.
    @Override
    public List<RoomOption> getDanhSachPhongKham(int facilityId) {
        return cacDichVuThanhVien.getDanhSachPhongKham(facilityId);
    }

    // Lay bao cao doanh thu theo phong.
    @Override
    public List<RoomVisitDetail> getBaoCaoDoanhThuTheoPhong(int facilityId, LocalDateTime from, LocalDateTime to,
                                                Integer roomId, boolean groupByDate, boolean withService, boolean paidOnly) {
        return cacDichVuThanhVien.getDuLieuBaoCaoTheoPhong(facilityId, from, to, roomId, groupByDate, withService, paidOnly);
    }

    // Lay gia tri loc cho bao cao mau 019.
    @Override
    public List<String> getGiaTriLocDichVu019(int facilityId, String filterKey) {
        return cacDichVuThanhVien.getGiaTriLocBaoCaoDichVu019(facilityId, filterKey);
    }

    // Lay du lieu bao cao dich vu mau 019.
    @Override
    public List<Service019RawRow> getBaoCaoDichVu019(int facilityId, int searchByIndex, LocalDateTime from, LocalDateTime to) {
        return cacDichVuThanhVien.getDuLieuBaoCaoDichVu019(facilityId, searchByIndex, from, to);
    }

    // Lay so lieu tong hop doanh thu.
    @Override
    public ClinicSummaryStats getTongHopKhamBenhVien(int facilityId, LocalDateTime from, LocalDateTime to) {
        return cacDichVuThanhVien.getTongHopPhongKham(facilityId, from, to);
    }
}
