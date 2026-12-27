package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import javax.swing.AbstractButton;
import java.util.IdentityHashMap;
import java.util.Map;

/** Giữ các nút ghi ở chế độ chỉ xem kể cả khi tác vụ tải nền cập nhật lại trạng thái nút. */
final class LichSuThaoTacBaoVe {
    private final Map<AbstractButton, Boolean> kichHoatTheoYeuCau = new IdentityHashMap<>();
    private boolean docDuyNhat;
    private boolean dangApDung;

    void protect(AbstractButton btnKhamBenhLichSuThaoTacDieuKhien3) {
        kichHoatTheoYeuCau.put(btnKhamBenhLichSuThaoTacDieuKhien3, btnKhamBenhLichSuThaoTacDieuKhien3.isEnabled());
        btnKhamBenhLichSuThaoTacDieuKhien3.addPropertyChangeListener("enabled", event -> {
            if (dangApDung) return;
            kichHoatTheoYeuCau.put(btnKhamBenhLichSuThaoTacDieuKhien3, (Boolean) event.getNewValue());
            if (docDuyNhat) javax.swing.SwingUtilities.invokeLater(() -> {
                if (docDuyNhat) apply(btnKhamBenhLichSuThaoTacDieuKhien3, false);
            });
        });
        if (docDuyNhat) apply(btnKhamBenhLichSuThaoTacDieuKhien3, false);
    }

    void setReadOnly(boolean value) {
        docDuyNhat = value;
        kichHoatTheoYeuCau.forEach((btnKhamBenhLichSuThaoTacDieuKhien2, enabled) -> apply(btnKhamBenhLichSuThaoTacDieuKhien2, !value && enabled));
    }

    boolean isReadOnly() { return docDuyNhat; }

    private void apply(AbstractButton btnKhamBenhLichSuThaoTacDieuKhien, boolean enabled) {
        dangApDung = true;
        try { btnKhamBenhLichSuThaoTacDieuKhien.setEnabled(enabled); }
        finally { dangApDung = false; }
    }
}
