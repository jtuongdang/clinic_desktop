package vn.clinicmanagement.desktop.core.session;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.get.KiemToanReadConnection;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.get.GetKiemToanNhatKyHandler;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanReadRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

import java.time.Instant;
import java.util.UUID;

/**
 * Tiện ích tập trung để ghi và đọc nhật ký giám sát (NhatKyHeThong) từ tầng Desktop UI.
 */
public final class KiemToanHoTro {

    private static volatile KiemToanWriteConnection boGhiDaLuuDem;
    private static volatile KiemToanReadConnection boDocDaLuuDem;
    private static final java.util.concurrent.ExecutorService KIEM_TOAN_BO_GHI_BO_THUC_THI =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "clinic-ui-audit-writer");
                t.setDaemon(true);
                return t;
            });

    private KiemToanHoTro() {}

    // Tạo read bộ xử lý
    public static GetKiemToanNhatKyHandler createReadHandler() {
        return new GetKiemToanNhatKyHandler(getReader());
    }

    // Lấy reader
    public static KiemToanReadConnection getReader() {
        KiemToanReadConnection boDoc = boDocDaLuuDem;
        if (boDoc == null) {
            boDoc = new JdbcKiemToanReadRepository();
            boDocDaLuuDem = boDoc;
        }
        return boDoc;
    }

    // Lấy writer
    public static KiemToanWriteConnection getWriter() {
        KiemToanWriteConnection boGhi = boGhiDaLuuDem;
        if (boGhi == null) {
            JdbcGiaoDichQuanLy giaoDich = new JdbcGiaoDichQuanLy();
            JdbcConnectionProvider nhaCungCap = new JdbcConnectionProvider(giaoDich);
            boGhi = new JdbcKiemToanRepository(nhaCungCap, SqlConnection::getConnection);
            boGhiDaLuuDem = boGhi;
        }
        return boGhi;
    }

    // Ghi nhật ký thao tác
    public static void logAction(
            KiemToanHanhDongMa actionCode,
            KiemToanTaiNguyenLoai resourceType,
            Integer resourceId) {
        logAction(actionCode, resourceType, resourceId, KiemToanKetQua.SUCCESS);
    }

    // Ghi nhật ký thao tác
    public static void logAction(
            KiemToanHanhDongMa actionCode,
            KiemToanTaiNguyenLoai resourceType,
            Integer resourceId,
            KiemToanKetQua outcome) {
        if (actionCode == null || resourceType == null) return;
        NguoiDungPhien phien = NguoiDungPhien.getInstance();
        if (!phien.isLoggedOn() || phien.getUserId() <= 0 || phien.getRoleId() <= 0
                || phien.getFacilityId() <= 0 || phien.getDepartmentId() <= 0) {
            return;
        }
        String maVaiTro = phien.getRoleCode() != null && !phien.getRoleCode().isBlank()
                ? phien.getRoleCode() : "USER";
        String ws = phien.getWorkstationId() != null && !phien.getWorkstationId().isBlank()
                ? phien.getWorkstationId() : "DESKTOP-CLIENT";
        try {
            HeThongKiemToanNhapLieu banGhi = new HeThongKiemToanNhapLieu(
                    phien.getUserId(),
                    phien.getRoleId(),
                    maVaiTro,
                    phien.getFacilityId(),
                    phien.getDepartmentId(),
                    actionCode,
                    resourceType,
                    resourceId,
                    outcome != null ? outcome : KiemToanKetQua.SUCCESS,
                    null,
                    Instant.now(),
                    ws,
                    UUID.randomUUID()
            );
            KIEM_TOAN_BO_GHI_BO_THUC_THI.execute(() -> {
                try {
                    getWriter().ghiDocLap(banGhi);
                } catch (Throwable ignored) {
                    // Không làm gián đoạn luồng UI nếu DB audit tạm thời không khả dụng
                }
            });
        } catch (Throwable ignored) {
            // Không làm gián đoạn luồng UI nếu DB audit tạm thời không khả dụng
        }
    }
}
