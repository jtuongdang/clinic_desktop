package vn.clinicmanagement.desktop.core.audit;

import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import vn.clinicmanagement.application.audit.handler.GhiNhatKyKiemToanHandler;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanReadRepository;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.get.GetKiemToanNhatKyHandler;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanReadRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

import java.time.Instant;
import java.util.UUID;

/**
 * Tiện ích tập trung để ghi và đọc nhật ký giám sát (NhatKyHeThong) từ tầng Desktop UI.
 */
public final class NhatKyKiemToanDesktop {

    private static volatile IKiemToanWriteRepository boGhiDaLuuDem;
    private static volatile IKiemToanReadRepository boDocDaLuuDem;
    private static final java.util.concurrent.ExecutorService KIEM_TOAN_BO_GHI_BO_THUC_THI =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "clinic-ui-audit-writer");
                t.setDaemon(true);
                return t;
            });

    private NhatKyKiemToanDesktop() {}

    // Tạo read bộ xử lý
    public static GetKiemToanNhatKyHandler createReadHandler() {
        return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new GetKiemToanNhatKyHandler(getReader()));
    }

    // Lấy reader
    public static IKiemToanReadRepository getReader() {
        IKiemToanReadRepository boDoc = boDocDaLuuDem;
        if (boDoc == null) {
            boDoc = new KiemToanReadRepository();
            boDocDaLuuDem = boDoc;
        }
        return boDoc;
    }

    // Lấy writer
    public static IKiemToanWriteRepository getWriter() {
        IKiemToanWriteRepository boGhi = boGhiDaLuuDem;
        if (boGhi == null) {
            JdbcGiaoDichQuanLy giaoDich = new JdbcGiaoDichQuanLy();
            JdbcConnectionProvider nhaCungCap = new JdbcConnectionProvider(giaoDich);
            boGhi = new KiemToanWriteRepository(nhaCungCap, SqlConnection::getConnection);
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
                    new GhiNhatKyKiemToanHandler(getWriter()).recordDocLap(banGhi);
                } catch (Throwable ignored) {
                    // Không làm gián đoạn luồng UI nếu DB audit tạm thời không khả dụng
                }
            });
        } catch (Throwable ignored) {
            // Không làm gián đoạn luồng UI nếu DB audit tạm thời không khả dụng
        }
    }
}
