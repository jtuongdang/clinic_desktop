package vn.clinicmanagement.application.audit.handler;

import java.util.Objects;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

// Dieu phoi ghi nhat ky kiem toan voi nguon du lieu hien tai
public final class GhiNhatKyKiemToanHandler {
    private final IKiemToanWriteRepository duLieu;

    public GhiNhatKyKiemToanHandler(IKiemToanWriteRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public void recordDocLap(HeThongKiemToanNhapLieu banGhi) {
        duLieu.recordDocLap(banGhi);
    }
}
