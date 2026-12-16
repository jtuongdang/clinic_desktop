package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ReopenYTeRecordDesktop.ReopenRecordRequest;

import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.AdminPatientItem;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Cửa sổ Dialog: "JTuongTech - Mở Lại Bệnh Án".
 * Kích hoạt khi người dùng nhấn chuột phải vào bệnh nhân đã hoàn thành khám và chọn "Mở Lại Bệnh Án".
 * Khớp 100% chi tiết trong ảnh chụp thực tế media_1793455095013_78d4d94b.jpg.
 */
public class ReopenYTeRecordHopThoai extends JDialog {

    private final ReopenYTeRecordDesktop panel;

    public ReopenYTeRecordHopThoai(Window owner, AdminPatientItem patient,
                                    Consumer<ReopenRecordRequest> onSaveCallback) {
        super(owner, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);

        panel = new ReopenYTeRecordDesktop(patient, onSaveCallback, this::dispose);
        setContentPane(panel);

        pack();
        setLocationRelativeTo(owner);
    }

    // Lấy khung
    public ReopenYTeRecordDesktop getPanel() {
        return panel;
    }
}
