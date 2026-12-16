package vn.clinicmanagement.infrastructure.persistence.billing;

import vn.clinicmanagement.application.billing.QuanLyDoanhThuReadPort;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.time.LocalDateTime;
import java.util.List;

/** Facade đọc dữ liệu Quản Lý Doanh Thu và 5 báo cáo doanh thu từ clinicDb. */
public final class QuanLyDoanhThuRepository implements QuanLyDoanhThuReadPort {
    private final DoanhThuPhieuThuQuery receipts;
    private final DoanhThuDichVuPhongQuery services;

    public QuanLyDoanhThuRepository(JdbcConnectionProvider connections) {
        this.receipts = new DoanhThuPhieuThuQuery(connections);
        this.services = new DoanhThuDichVuPhongQuery(connections);
    }

    @Override
    public List<RevenueVisitRow> listVisits(int facilityId, boolean filterByDischarge, LocalDateTime from, LocalDateTime to) {
        return receipts.listVisits(facilityId, filterByDischarge, from, to);
    }

    @Override
    public List<ReceiptReportRow> listReceiptReport(int facilityId, boolean filterByDate, int timeModeIndex,
                                                    LocalDateTime from, LocalDateTime to, int sortModeIndex) {
        return receipts.listReceiptReport(facilityId, filterByDate, timeModeIndex, from, to, sortModeIndex);
    }

    @Override
    public List<String> listReceiptFilterValues(int facilityId, String filterKey) {
        return receipts.listReceiptFilterValues(facilityId, filterKey);
    }

    @Override
    public List<ServiceTypeReportRow> listServiceTypeReport(int facilityId, LocalDateTime from, LocalDateTime to,
                                                            Integer roomId, String groupType, String serviceName,
                                                            boolean groupByDate, boolean groupByRoom) {
        return services.listServiceTypeReport(facilityId, from, to, roomId, groupType, serviceName, groupByDate, groupByRoom);
    }

    @Override
    public List<String> listServiceNames() {
        return services.listServiceNames();
    }

    @Override
    public List<RoomOption> listClinicRooms(int facilityId) {
        return services.listClinicRooms(facilityId);
    }

    @Override
    public List<RoomVisitDetail> listRoomReport(int facilityId, LocalDateTime from, LocalDateTime to,
                                                Integer roomId, boolean groupByDate, boolean withService, boolean paidOnly) {
        return services.listRoomReport(facilityId, from, to, roomId, groupByDate, withService, paidOnly);
    }

    @Override
    public List<String> listService019FilterValues(int facilityId, String filterKey) {
        return services.listService019FilterValues(facilityId, filterKey);
    }

    @Override
    public List<Service019RawRow> listService019Report(int facilityId, int searchByIndex, LocalDateTime from, LocalDateTime to) {
        return services.listService019Report(facilityId, searchByIndex, from, to);
    }

    @Override
    public ClinicSummaryStats getClinicSummary(int facilityId, LocalDateTime from, LocalDateTime to) {
        return services.getClinicSummary(facilityId, from, to);
    }
}
