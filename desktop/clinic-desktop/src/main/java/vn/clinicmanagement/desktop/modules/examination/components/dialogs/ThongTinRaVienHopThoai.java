package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Hộp thoại cập nhật thông tin ra viện.
 * Hiển thị khi người dùng chọn hình thức xử trí "Cấp toa cho về" trong tab Xử Trí.
 */
public class ThongTinRaVienHopThoai extends JDialog {

    private final ThongTinRaVienBieuMau cmpKhamBenhThongTinRaVienDieuKhien;

    public ThongTinRaVienHopThoai(Window owner, Consumer<ThongTinRaVienBieuMau.DischargeSummaryData> onSaveCallback) {
        super(owner, ThongTinRaVienBieuMau.TIEU_DE, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);

        cmpKhamBenhThongTinRaVienDieuKhien = new ThongTinRaVienBieuMau(onSaveCallback, this::dispose);
        setContentPane(cmpKhamBenhThongTinRaVienDieuKhien);

        pack();
        setLocationRelativeTo(owner);
    }

    // Lấy khung
    public ThongTinRaVienBieuMau getPanel() {
        return cmpKhamBenhThongTinRaVienDieuKhien;
    }
}
