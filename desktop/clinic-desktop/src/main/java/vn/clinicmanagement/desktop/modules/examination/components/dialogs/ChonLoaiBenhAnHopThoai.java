package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Cửa sổ Dialog chuyển loại bệnh án (EHC Medical Record Type Dialog).
 * Kích hoạt khi bấm vào mục "Chuyển Loại Bệnh Án" từ menu Khám Bệnh.
 */
public class ChonLoaiBenhAnHopThoai extends JDialog {

    private final ChonLoaiBenhAnBieuMau cmpKhamBenhChonLoaiBenhAnDieuKhien;

    public ChonLoaiBenhAnHopThoai(Window owner, Consumer<String> onSelectCallback) {
        super(owner, ChonLoaiBenhAnBieuMau.TIEU_DE, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);

        cmpKhamBenhChonLoaiBenhAnDieuKhien = new ChonLoaiBenhAnBieuMau(onSelectCallback, this::dispose);
        setContentPane(cmpKhamBenhChonLoaiBenhAnDieuKhien);

        pack();
        setLocationRelativeTo(owner);
    }

    // Lấy đang chọn loại
    public String getSelectedType() {
        return cmpKhamBenhChonLoaiBenhAnDieuKhien.getSelectedType();
    }
}
