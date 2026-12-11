package vn.clinicmanagement.desktop.core.session;

import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanReadCongKetNoi;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteCongKetNoi;
import vn.clinicmanagement.application.audit.get.GetKiemToanNhatKyHandler;
import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcKetNoiNhaCungCap;
import vn.clinicmanagement.infrastructure.persistence.JdbcUnitOfWork;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanReadRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

import java.time.Instant;
import java.util.UUID;

/**
 * Tiện ích tập trung để ghi và đọc nhật ký giám sát (NhatKyHeThong) từ tầng Desktop UI.
 */
public final class KiemToanHoTro {

    private static volatile KiemToanWriteCongKetNoi cachedWriter;
    private static volatile KiemToanReadCongKetNoi cachedReader;
    private static final java.util.concurrent.ExecutorService AUDIT_WRITER_EXECUTOR =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "clinic-ui-audit-writer");
                t.setDaemon(true);
                return t;
            });

    private KiemToanHoTro() {}

    public static GetKiemToanNhatKyHandler createReadHandler() {
        return new GetKiemToanNhatKyHandler(getReader());
    }

    public static KiemToanReadCongKetNoi getReader() {
        KiemToanReadCongKetNoi reader = cachedReader;
        if (reader == null) {
            reader = new JdbcKiemToanReadRepository();
            cachedReader = reader;
        }
        return reader;
    }

    public static KiemToanWriteCongKetNoi getWriter() {
        KiemToanWriteCongKetNoi writer = cachedWriter;
        if (writer == null) {
            JdbcUnitOfWork uow = new JdbcUnitOfWork();
            JdbcGiaoDichQuanLy tx = new JdbcGiaoDichQuanLy(uow);
            JdbcKetNoiNhaCungCap provider = new JdbcKetNoiNhaCungCap(tx);
            writer = new JdbcKiemToanRepository(provider, uow, CoSoDuLieuKetNoi::getConnection);
            cachedWriter = writer;
        }
        return writer;
    }

    public static void logAction(
            KiemToanHanhDongMa actionCode,
            KiemToanTaiNguyenLoai resourceType,
            Integer resourceId) {
        logAction(actionCode, resourceType, resourceId, KiemToanKetQua.SUCCESS);
    }

    public static void logAction(
            KiemToanHanhDongMa actionCode,
            KiemToanTaiNguyenLoai resourceType,
            Integer resourceId,
            KiemToanKetQua outcome) {
        if (actionCode == null || resourceType == null) return;
        NguoiDungPhien session = NguoiDungPhien.getInstance();
        if (!session.isLoggedOn() || session.getUserId() <= 0 || session.getRoleId() <= 0
                || session.getFacilityId() <= 0 || session.getDepartmentId() <= 0) {
            return;
        }
        String roleCode = session.getRoleCode() != null && !session.getRoleCode().isBlank()
                ? session.getRoleCode() : "USER";
        String ws = session.getWorkstationId() != null && !session.getWorkstationId().isBlank()
                ? session.getWorkstationId() : "DESKTOP-CLIENT";
        try {
            HeThongKiemToanNhapLieu entry = new HeThongKiemToanNhapLieu(
                    session.getUserId(),
                    session.getRoleId(),
                    roleCode,
                    session.getFacilityId(),
                    session.getDepartmentId(),
                    actionCode,
                    resourceType,
                    resourceId,
                    outcome != null ? outcome : KiemToanKetQua.SUCCESS,
                    null,
                    Instant.now(),
                    ws,
                    UUID.randomUUID()
            );
            AUDIT_WRITER_EXECUTOR.execute(() -> {
                try {
                    getWriter().appendIndependently(entry);
                } catch (Throwable ignored) {
                    // Không làm gián đoạn luồng UI nếu DB audit tạm thời không khả dụng
                }
            });
        } catch (Throwable ignored) {
            // Không làm gián đoạn luồng UI nếu DB audit tạm thời không khả dụng
        }
    }
}
