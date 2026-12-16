package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.reports.ILuotKhamThongKeDuLieuNguon;
import vn.clinicmanagement.application.reports.LuotKhamThongKeDuLieu;
import vn.clinicmanagement.application.reports.LuotKhamThongKeMatHangDuLieu;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Xử lý truy vấn thống kê lượt khám bệnh và phân bố khoa/phòng (RPT-01).
 * Thẩm quyền yêu cầu: ADMIN, DIRECTOR, DOCTOR.
 */
public final class GetLuotKhamThongKeHandler implements QueryHandler<GetLuotKhamThongKeQuery, LuotKhamThongKeDuLieu> {

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "DIRECTOR", "DOCTOR");

    private final ILuotKhamThongKeDuLieuNguon dataSource;
    private final KiemToanWriteConnection auditWritePort;

    public GetLuotKhamThongKeHandler(ILuotKhamThongKeDuLieuNguon dataSource, KiemToanWriteConnection auditWritePort) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
        this.auditWritePort = auditWritePort;
    }

    public GetLuotKhamThongKeHandler(ILuotKhamThongKeDuLieuNguon dataSource) {
        this(dataSource, null);
    }

    public GetLuotKhamThongKeHandler(ILuotKhamRepository visitRepository, KiemToanWriteConnection auditWritePort) {
        this(fromRepository(visitRepository), auditWritePort);
    }

    public GetLuotKhamThongKeHandler(ILuotKhamRepository visitRepository) {
        this(fromRepository(visitRepository), null);
    }

    public GetLuotKhamThongKeHandler(ILuotKhamRepository visitRepository, ILuotKhamThongKeDuLieuNguon dataSource) {
        this(dataSource != null ? dataSource : fromRepository(visitRepository), null);
    }

    public GetLuotKhamThongKeHandler(ILuotKhamRepository visitRepository, ILuotKhamThongKeDuLieuNguon dataSource, KiemToanWriteConnection auditWritePort) {
        this(dataSource != null ? dataSource : fromRepository(visitRepository), auditWritePort);
    }

    private static ILuotKhamThongKeDuLieuNguon fromRepository(ILuotKhamRepository visitRepository) {
        Objects.requireNonNull(visitRepository, "visitRepository");
        return (from, to, facId, deptId) -> {
            List<LuotKham> all = visitRepository.getAll();
            if (all == null) return List.of();
            return all.stream()
                    .filter(Objects::nonNull)
                    .filter(v -> !v.isDeleted())
                    .filter(v -> {
                        LocalDate d = resolveVisitDate(v);
                        return d != null && (from == null || !d.isBefore(from)) && (to == null || !d.isAfter(to));
                    })
                    .filter(v -> facId == null || facId == 0 || v.getMaCoSo() == facId)
                    .filter(v -> deptId == null || deptId == 0 || v.getMaKhoa() == deptId)
                    .toList();
        };
    }

    private static LocalDate resolveVisitDate(LuotKham v) {
        if (v.getNgayKham() != null) return v.getNgayKham();
        if (v.getThoiGianTiepNhan() != null) return v.getThoiGianTiepNhan().toLocalDate();
        return v.getCreatedAt() != null ? v.getCreatedAt().toLocalDate() : null;
    }

    @Override
    public KetQua<LuotKhamThongKeDuLieu> handle(GetLuotKhamThongKeQuery query) {
        if (query == null) {
            return KetQua.failure("QUERY_INVALID", "Truy vấn thống kê lượt khám không được để trống.");
        }

        if (!BaoCaoTruyVanHoTro.isRoleAllowed(query.getEffectiveRole(), ALLOWED_ROLES)) {
            BaoCaoTruyVanHoTro.logAudit(auditWritePort, query.getAuditActorContext(),
                    KiemToanTaiNguyenLoai.VISIT, 1, KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHZ_DENIED",
                    "Chỉ Quản trị viên (ADMIN), Giám đốc (DIRECTOR) hoặc Bác sĩ (DOCTOR) mới có quyền xem thống kê lượt khám.");
        }

        LocalDate fromDate = query.getFromDate() != null ? query.getFromDate() : LocalDate.now().withDayOfMonth(1);
        LocalDate toDate = query.getToDate() != null ? query.getToDate() : LocalDate.now();
        if (fromDate.isAfter(toDate)) {
            return KetQua.failure("INVALID_DATE_RANGE", "Từ ngày không được lớn hơn đến ngày.");
        }

        List<LuotKham> visits;
        try {
            visits = dataSource.getVisits(fromDate, toDate, query.getFacilityId(), query.getDepartmentId());
            if (visits == null) visits = List.of();
        } catch (Exception ex) {
            return KetQua.failure("DATA_FETCH_FAILED", "Không thể lấy dữ liệu lượt khám: " + ex.getMessage());
        }

        StatsCounter overall = new StatsCounter();
        Map<String, Long> statusBreakdown = new LinkedHashMap<>();
        Map<String, Long> departmentBreakdown = new TreeMap<>();
        Map<Integer, DeptStats> deptStats = new LinkedHashMap<>();

        for (LuotKham v : visits) {
            if (v == null) continue;
            TrangThaiLuotKham st = v.getTrangThai();
            String stKey = st != null ? st.name() : "KHONG_XAC_DINH";
            statusBreakdown.put(stKey, statusBreakdown.getOrDefault(stKey, 0L) + 1);

            boolean isCompleted = isCompletedStatus(st);
            boolean isWaiting = st == TrangThaiLuotKham.CHO_KHAM;
            boolean isInProgress = st == TrangThaiLuotKham.DANG_KHAM || st == TrangThaiLuotKham.CHO_CLS;
            boolean isCancelled = st == TrangThaiLuotKham.DA_HUY;
            overall.add(isCompleted, isWaiting, isInProgress, isCancelled);

            int deptId = v.getMaKhoa();
            String deptName = (v.getKhoa() != null && v.getKhoa().getTenKhoa() != null && !v.getKhoa().getTenKhoa().isBlank())
                    ? v.getKhoa().getTenKhoa() : "Khoa " + (deptId > 0 ? deptId : "Chung");
            departmentBreakdown.put(deptName, departmentBreakdown.getOrDefault(deptName, 0L) + 1);

            DeptStats acc = deptStats.computeIfAbsent(deptId, k -> new DeptStats(deptId, deptName));
            acc.counter.add(isCompleted, isWaiting, isInProgress, isCancelled);

            Integer roomId = v.getMaPhongKham();
            if (roomId != null && roomId > 0) {
                String roomName = (v.getPhongKham() != null && v.getPhongKham().getTenPhong() != null)
                        ? v.getPhongKham().getTenPhong() : "Phòng " + roomId;
                acc.rooms.computeIfAbsent(roomId, k -> new RoomStats(roomId, roomName))
                        .counter.add(isCompleted, isWaiting, isInProgress, isCancelled);
            }
        }

        long totalVisits = visits.size();
        double completionRate = BaoCaoTruyVanHoTro.calcRate(overall.completed, totalVisits);

        List<LuotKhamThongKeMatHangDuLieu> items = new ArrayList<>();
        int stt = 1;
        items.add(new LuotKhamThongKeMatHangDuLieu(stt++, 0, "Toàn viện / Tổng hợp tất cả khoa",
                totalVisits, overall.completed, overall.waiting, overall.inProgress, overall.cancelled,
                completionRate, "Tỷ lệ hoàn tất toàn viện"));

        for (DeptStats acc : deptStats.values()) {
            items.add(new LuotKhamThongKeMatHangDuLieu(stt++, acc.id, acc.name,
                    acc.counter.total, acc.counter.completed, acc.counter.waiting, acc.counter.inProgress,
                    acc.counter.cancelled, acc.counter.rate(), "Khoa chuyên môn"));
            for (RoomStats roomAcc : acc.rooms.values()) {
                items.add(new LuotKhamThongKeMatHangDuLieu(stt++, acc.id, acc.name, roomAcc.id, roomAcc.name,
                        roomAcc.counter.total, roomAcc.counter.completed, roomAcc.counter.waiting,
                        roomAcc.counter.inProgress, roomAcc.counter.cancelled, roomAcc.counter.rate(),
                        0L, null, "Buồng khám chuyên khoa"));
            }
        }

        LuotKhamThongKeDuLieu dto = new LuotKhamThongKeDuLieu(
                fromDate, toDate, totalVisits, overall.completed, overall.waiting, overall.inProgress,
                overall.cancelled, completionRate, departmentBreakdown, statusBreakdown, items);

        BaoCaoTruyVanHoTro.logAudit(auditWritePort, query.getAuditActorContext(),
                KiemToanTaiNguyenLoai.VISIT, 1, KiemToanKetQua.SUCCESS, null);
        return KetQua.success(dto);
    }

    private static boolean isCompletedStatus(TrangThaiLuotKham st) {
        return st == TrangThaiLuotKham.HOAN_THANH || st == TrangThaiLuotKham.DA_KHAM || st == TrangThaiLuotKham.KET_LUAN;
    }

    private static final class StatsCounter {
        long total, completed, waiting, inProgress, cancelled;

        void add(boolean isCompleted, boolean isWaiting, boolean isInProgress, boolean isCancelled) {
            total++;
            if (isCompleted) completed++;
            else if (isWaiting) waiting++;
            else if (isInProgress) inProgress++;
            else if (isCancelled) cancelled++;
        }

        double rate() { return BaoCaoTruyVanHoTro.calcRate(completed, total); }
    }

    private static final class DeptStats {
        final int id;
        final String name;
        final StatsCounter counter = new StatsCounter();
        final Map<Integer, RoomStats> rooms = new LinkedHashMap<>();

        DeptStats(int id, String name) { this.id = id; this.name = name; }
    }

    private static final class RoomStats {
        final int id;
        final String name;
        final StatsCounter counter = new StatsCounter();

        RoomStats(int id, String name) { this.id = id; this.name = name; }
    }
}
