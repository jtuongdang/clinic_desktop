package vn.clinicmanagement.infrastructure.persistence.billing;

import vn.clinicmanagement.application.billing.ports.QuanLyDoanhThuReadPort;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.time.LocalDateTime;
import java.util.List;

/** Lop trung gian doc doanh thu tu co so du lieu. */
public final class QuanLyDoanhThuRepository implements QuanLyDoanhThuReadPort {
    // Truy van phieu thu va luot kham.
    private final DoanhThuPhieuThuQuery cacPhieuThuThanhVien;
    // Truy van dich vu, phong kham va tong hop.
    private final DoanhThuDichVuPhongQuery cacDichVuThanhVien;

    // Tao cac doi tuong truy van dung chung ket noi.
    public QuanLyDoanhThuRepository(JdbcConnectionProvider connections) {
        this.cacPhieuThuThanhVien = new DoanhThuPhieuThuQuery(connections);
        this.cacDichVuThanhVien = new DoanhThuDichVuPhongQuery(connections);
    }

    // Lay luot kham theo co so va khoang thoi gian.
    @Override
    public List<RevenueVisitRow> layDanhSachLuotKhamBaoCao(int facilityId, boolean filterByDischarge, LocalDateTime from, LocalDateTime to) {
        return cacPhieuThuThanhVien.listVisits(facilityId, filterByDischarge, from, to);
    }

    // Lay bao cao phieu thu theo bo loc.
    @Override
    public List<ReceiptReportRow> layBaoCaoPhieuThu(int facilityId, boolean filterByDate, int timeModeIndex,
                                                    LocalDateTime from, LocalDateTime to, int sortModeIndex) {
        return cacPhieuThuThanhVien.listReceiptReport(facilityId, filterByDate, timeModeIndex, from, to, sortModeIndex);
    }

    // Lay gia tri loc phieu thu.
    @Override
    public List<String> layGiaTriLocPhieuThu(int facilityId, String filterKey) {
        return cacPhieuThuThanhVien.listReceiptFilterValues(facilityId, filterKey);
    }

    // Lay bao cao doanh thu theo loai dich vu.
    @Override
    public List<ServiceTypeReportRow> layBaoCaoDoanhThuTheoLoaiDichVu(int facilityId, LocalDateTime from, LocalDateTime to,
                                                            Integer roomId, String groupType, String serviceName,
                                                            boolean groupByDate, boolean groupByRoom) {
        return cacDichVuThanhVien.listServiceTypeReport(facilityId, from, to, roomId, groupType, serviceName, groupByDate, groupByRoom);
    }

    // Lay danh sach ten dich vu.
    @Override
    public List<String> layDanhSachTenDichVu() {
        return cacDichVuThanhVien.listServiceNames();
    }

    // Lay danh sach phong kham cua co so.
    @Override
    public List<RoomOption> layDanhSachPhongKham(int facilityId) {
        return cacDichVuThanhVien.listClinicRooms(facilityId);
    }

    // Lay bao cao doanh thu theo phong.
    @Override
    public List<RoomVisitDetail> layBaoCaoDoanhThuTheoPhong(int facilityId, LocalDateTime from, LocalDateTime to,
                                                Integer roomId, boolean groupByDate, boolean withService, boolean paidOnly) {
        return cacDichVuThanhVien.listRoomReport(facilityId, from, to, roomId, groupByDate, withService, paidOnly);
    }

    // Lay gia tri loc cho bao cao mau 019.
    @Override
    public List<String> layGiaTriLocDichVu019(int facilityId, String filterKey) {
        return cacDichVuThanhVien.listService019FilterValues(facilityId, filterKey);
    }

    // Lay du lieu bao cao dich vu mau 019.
    @Override
    public List<Service019RawRow> layBaoCaoDichVu019(int facilityId, int searchByIndex, LocalDateTime from, LocalDateTime to) {
        return cacDichVuThanhVien.listService019Report(facilityId, searchByIndex, from, to);
    }

    // Lay so lieu tong hop doanh thu.
    @Override
    public ClinicSummaryStats layTongHopKhamBenhVien(int facilityId, LocalDateTime from, LocalDateTime to) {
        return cacDichVuThanhVien.getClinicSummary(facilityId, from, to);
    }
}
