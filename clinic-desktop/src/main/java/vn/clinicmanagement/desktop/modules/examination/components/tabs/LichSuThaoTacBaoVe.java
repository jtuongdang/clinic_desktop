package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import javax.swing.AbstractButton;
import java.util.IdentityHashMap;
import java.util.Map;

/** Giữ các nút ghi ở chế độ chỉ xem kể cả khi tác vụ tải nền cập nhật lại trạng thái nút. */
final class LichSuThaoTacBaoVe {
    private final Map<AbstractButton, Boolean> requestedEnabled = new IdentityHashMap<>();
    private boolean readOnly;
    private boolean applying;

    void protect(AbstractButton button) {
        requestedEnabled.put(button, button.isEnabled());
        button.addPropertyChangeListener("enabled", event -> {
            if (applying) return;
            requestedEnabled.put(button, (Boolean) event.getNewValue());
            if (readOnly) javax.swing.SwingUtilities.invokeLater(() -> {
                if (readOnly) apply(button, false);
            });
        });
        if (readOnly) apply(button, false);
    }

    void setReadOnly(boolean value) {
        readOnly = value;
        requestedEnabled.forEach((button, enabled) -> apply(button, !value && enabled));
    }

    boolean isReadOnly() { return readOnly; }

    private void apply(AbstractButton button, boolean enabled) {
        applying = true;
        try { button.setEnabled(enabled); }
        finally { applying = false; }
    }
}
