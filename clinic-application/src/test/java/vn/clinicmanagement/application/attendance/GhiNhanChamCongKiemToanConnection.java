package vn.clinicmanagement.application.attendance;

import vn.clinicmanagement.application.attendance.audit.ChamCongKiemToanNhapLieu;
import vn.clinicmanagement.application.attendance.audit.ChamCongKiemToanWriteConnection;

import java.util.ArrayList;
import java.util.List;

/**
 * Audit port ghi nhận phục vụ kiểm thử in-memory.
 */
public class GhiNhanChamCongKiemToanConnection implements ChamCongKiemToanWriteConnection {

    public final List<ChamCongKiemToanNhapLieu> cacBanGhiThanhVien = new ArrayList<>();

    @Override
    public void recordAudit(ChamCongKiemToanNhapLieu entry) {
        cacBanGhiThanhVien.add(entry);
    }
}
