package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoLuotKhamRepository;
import vn.clinicmanagement.application.reports.dto.LuotKhamThongKeDTO;
import vn.clinicmanagement.application.reports.dto.LuotKhamThongKeMatHangDTO;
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
public final class GetLuotKhamThongKeHandler extends BoXuLyCoPhanQuyen implements IQueryHandler<GetLuotKhamThongKeQuery, LuotKhamThongKeDTO> {


    private final IThongKeBaoCaoLuotKhamRepository duLieuNguon;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;

    public GetLuotKhamThongKeHandler(IThongKeBaoCaoLuotKhamRepository dataSource, IKiemToanWriteRepository auditWritePort) {
        this.duLieuNguon = Objects.requireNonNull(dataSource, "dataSource");
        this.congGhiKiemToanThanhVien = auditWritePort;
    }

    public GetLuotKhamThongKeHandler(IThongKeBaoCaoLuotKhamRepository dataSource) {
        this(dataSource, null);
    }

    public GetLuotKhamThongKeHandler(ILuotKhamRepository visitRepository, IKiemToanWriteRepository auditWritePort) {
        this(fromRepository(visitRepository), auditWritePort);
    }

    public GetLuotKhamThongKeHandler(ILuotKhamRepository visitRepository) {
        this(fromRepository(visitRepository), null);
    }

    public GetLuotKhamThongKeHandler(ILuotKhamRepository visitRepository, IThongKeBaoCaoLuotKhamRepository dataSource) {
        this(dataSource != null ? dataSource : fromRepository(visitRepository), null);
    }

    public GetLuotKhamThongKeHandler(ILuotKhamRepository visitRepository, IThongKeBaoCaoLuotKhamRepository dataSource, IKiemToanWriteRepository auditWritePort) {
        this(dataSource != null ? dataSource : fromRepository(visitRepository), auditWritePort);
    }

    private static IThongKeBaoCaoLuotKhamRepository fromRepository(ILuotKhamRepository visitRepository) {
        Objects.requireNonNull(visitRepository, "visitRepository");
        return (from, to, facId, deptId) -> {
            List<LuotKham> tatCa = visitRepository.getTatCa();
            if (tatCa == null) return List.of();
            return tatCa.stream()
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
    public KetQua<LuotKhamThongKeDTO> handle(GetLuotKhamThongKeQuery query) {
        if (query == null) {
            return KetQua.failure("QUERY_INVALID", "Truy vấn thống kê lượt khám không được để trống.");
        }

        var auth = query.getAuthorizationContext();
        var scope = phamViDuLieu(auth, "BAO_CAO", HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM);
        if (scope.isEmpty() || !TinhToanVaKiemToanBaoCao.khopCoSo(query.getFacilityId(), auth)) {
            TinhToanVaKiemToanBaoCao.logAudit(congGhiKiemToanThanhVien, query.getAuditActorContext(),
                    KiemToanTaiNguyenLoai.VISIT, 1, KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHZ_DENIED",
                    "Chỉ Quản trị viên (ADMIN), Giám đốc (DIRECTOR) hoặc Bác sĩ (DOCTOR) mới có quyền xem thống kê lượt khám.");
        }

        LocalDate tuNgay = query.getFromDate() != null ? query.getFromDate() : LocalDate.now().withDayOfMonth(1);
        LocalDate denNgay = query.getToDate() != null ? query.getToDate() : LocalDate.now();
        if (tuNgay.isAfter(denNgay)) {
            return KetQua.failure("INVALID_DATE_RANGE", "Từ ngày không được lớn hơn đến ngày.");
        }

        List<LuotKham> cacLuotKham;
        try {
            Integer khoa = TinhToanVaKiemToanBaoCao.khoaBaoCao(scope.orElseThrow(), auth, query.getDepartmentId());
            var rows = duLieuNguon.getLuotKhamTheoKhoangNgay(tuNgay, denNgay, auth.idCoSo(), khoa);
            cacLuotKham = rows == null ? List.of() : rows.stream().filter(Objects::nonNull)
                    .filter(v -> v.getMaCoSo() == auth.idCoSo() && (khoa == null || v.getMaKhoa() == khoa)).toList();
        } catch (Exception ex) {
            return KetQua.failure("DATA_FETCH_FAILED", "Không thể lấy dữ liệu lượt khám: " + ex.getMessage());
        }

        StatsCounter tongThe = new StatsCounter();
        Map<String, Long> trangThaiBangChiTiet = new LinkedHashMap<>();
        Map<String, Long> khoaBangChiTiet = new TreeMap<>();
        Map<Integer, DeptStats> deptStats = new LinkedHashMap<>();

        for (LuotKham v : cacLuotKham) {
            if (v == null) continue;
            TrangThaiLuotKham st = v.getTrangThai();
            String khoaTrangThai = st != null ? st.name() : "KHONG_XAC_DINH";
            trangThaiBangChiTiet.put(khoaTrangThai, trangThaiBangChiTiet.getOrDefault(khoaTrangThai, 0L) + 1);

            boolean isCompleted = isCompletedStatus(st);
            boolean laDangCho = st == TrangThaiLuotKham.CHO_KHAM;
            boolean laInTienDo = st == TrangThaiLuotKham.DANG_KHAM || st == TrangThaiLuotKham.CHO_CLS;
            boolean isCancelled = st == TrangThaiLuotKham.DA_HUY;
            tongThe.add(isCompleted, laDangCho, laInTienDo, isCancelled);

            int deptId = v.getMaKhoa();
            String tenKhoa = (v.getKhoa() != null && v.getKhoa().getTenKhoa() != null && !v.getKhoa().getTenKhoa().isBlank())
                    ? v.getKhoa().getTenKhoa() : "Khoa " + (deptId > 0 ? deptId : "Chung");
            khoaBangChiTiet.put(tenKhoa, khoaBangChiTiet.getOrDefault(tenKhoa, 0L) + 1);

            DeptStats acc = deptStats.computeIfAbsent(deptId, k -> new DeptStats(deptId, tenKhoa));
            acc.boDemThanhVien.add(isCompleted, laDangCho, laInTienDo, isCancelled);

            Integer maPhong = v.getMaPhongKham();
            if (maPhong != null && maPhong > 0) {
                String tenPhong = (v.getPhongKham() != null && v.getPhongKham().getTenPhong() != null)
                        ? v.getPhongKham().getTenPhong() : "Phòng " + maPhong;
                acc.cacPhongThanhVien.computeIfAbsent(maPhong, k -> new RoomStats(maPhong, tenPhong))
                        .boDemThanhVien.add(isCompleted, laDangCho, laInTienDo, isCancelled);
            }
        }

        long tongCacLuotKham = cacLuotKham.size();
        double tyLeHoanTat = TinhToanVaKiemToanBaoCao.calcRate(tongThe.daHoanTat, tongCacLuotKham);

        List<LuotKhamThongKeMatHangDTO> cacPhanTu = new ArrayList<>();
        int stt = 1;
        cacPhanTu.add(new LuotKhamThongKeMatHangDTO(stt++, 0, "Toàn viện / Tổng hợp tất cả khoa",
                tongCacLuotKham, tongThe.daHoanTat, tongThe.dangChoThanhVien, tongThe.inTienDo, tongThe.daHuyThanhVien,
                tyLeHoanTat, "Tỷ lệ hoàn tất toàn viện"));

        for (DeptStats acc : deptStats.values()) {
            cacPhanTu.add(new LuotKhamThongKeMatHangDTO(stt++, acc.id, acc.tenThanhVien,
                    acc.boDemThanhVien.tongThanhVien, acc.boDemThanhVien.daHoanTat, acc.boDemThanhVien.dangChoThanhVien, acc.boDemThanhVien.inTienDo,
                    acc.boDemThanhVien.daHuyThanhVien, acc.boDemThanhVien.rate(), "Khoa chuyên môn"));
            for (RoomStats tongHopTheoPhong : acc.cacPhongThanhVien.values()) {
                cacPhanTu.add(new LuotKhamThongKeMatHangDTO(stt++, acc.id, acc.tenThanhVien, tongHopTheoPhong.id, tongHopTheoPhong.tenThanhVien,
                        tongHopTheoPhong.boDemThanhVien.tongThanhVien, tongHopTheoPhong.boDemThanhVien.daHoanTat, tongHopTheoPhong.boDemThanhVien.dangChoThanhVien,
                        tongHopTheoPhong.boDemThanhVien.inTienDo, tongHopTheoPhong.boDemThanhVien.daHuyThanhVien, tongHopTheoPhong.boDemThanhVien.rate(),
                        0L, null, "Buồng khám chuyên khoa"));
            }
        }

        LuotKhamThongKeDTO dto = new LuotKhamThongKeDTO(
                tuNgay, denNgay, tongCacLuotKham, tongThe.daHoanTat, tongThe.dangChoThanhVien, tongThe.inTienDo,
                tongThe.daHuyThanhVien, tyLeHoanTat, khoaBangChiTiet, trangThaiBangChiTiet, cacPhanTu);

        TinhToanVaKiemToanBaoCao.logAudit(congGhiKiemToanThanhVien, query.getAuditActorContext(),
                KiemToanTaiNguyenLoai.VISIT, 1, KiemToanKetQua.SUCCESS, null);
        return KetQua.success(dto);
    }

    private static boolean isCompletedStatus(TrangThaiLuotKham st) {
        return st == TrangThaiLuotKham.HOAN_THANH || st == TrangThaiLuotKham.DA_KHAM || st == TrangThaiLuotKham.KET_LUAN;
    }

    private static final class StatsCounter {
        long tongThanhVien, daHoanTat, dangChoThanhVien, inTienDo, daHuyThanhVien;

        void add(boolean isCompleted, boolean isWaiting, boolean isInProgress, boolean isCancelled) {
            tongThanhVien++;
            if (isCompleted) daHoanTat++;
            else if (isWaiting) dangChoThanhVien++;
            else if (isInProgress) inTienDo++;
            else if (isCancelled) daHuyThanhVien++;
        }

        double rate() { return TinhToanVaKiemToanBaoCao.calcRate(daHoanTat, tongThanhVien); }
    }

    private static final class DeptStats {
        final int id;
        final String tenThanhVien;
        final StatsCounter boDemThanhVien = new StatsCounter();
        final Map<Integer, RoomStats> cacPhongThanhVien = new LinkedHashMap<>();

        DeptStats(int id, String name) { this.id = id; this.tenThanhVien = name; }
    }

    private static final class RoomStats {
        final int id;
        final String tenThanhVien;
        final StatsCounter boDemThanhVien = new StatsCounter();

        RoomStats(int id, String name) { this.id = id; this.tenThanhVien = name; }
    }
}
