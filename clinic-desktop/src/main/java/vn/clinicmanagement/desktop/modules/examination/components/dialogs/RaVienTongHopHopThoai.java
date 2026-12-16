package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Cửa sổ Dialog: "JTuongTech - Cập Nhật Thông Tin Ra Viện - Phiếu tóm tắt ra viện".
 * Hiển thị khi người dùng chọn hình thức xử trí "Cấp toa cho về" trong tab Xử Trí.
 */
public class RaVienTongHopHopThoai extends JDialog {

    private final RaVienTongHopDesktop panel;

    public RaVienTongHopHopThoai(Window owner, Consumer<RaVienTongHopDesktop.DischargeSummaryData> onSaveCallback) {
        super(owner, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);

        panel = new RaVienTongHopDesktop(onSaveCallback, this::dispose);
        setContentPane(panel);

        pack();
        setLocationRelativeTo(owner);
    }

    // Lấy khung
    public RaVienTongHopDesktop getPanel() {
        return panel;
    }
}
