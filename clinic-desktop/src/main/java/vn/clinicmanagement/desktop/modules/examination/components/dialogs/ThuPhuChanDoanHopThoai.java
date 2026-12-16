package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.domain.examination.ICD;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Cửa sổ Dialog: "ĐH1 - Chẩn Đoán Bệnh" (Bệnh kèm theo).
 * Mở khi bấm vào nút "Bệnh kèm Theo" bên phải danh sách ICD-10 trong tab Xử Trí.
 */
public class ThuPhuChanDoanHopThoai extends JDialog {

    private final ThuPhuChanDoanDesktop panel;

    public ThuPhuChanDoanHopThoai(Window owner, List<String> initialDiagnoses, Consumer<List<String>> onSaveCallback) {
        this(owner, initialDiagnoses, List.of(), onSaveCallback);
    }

    public ThuPhuChanDoanHopThoai(Window owner, List<String> initialDiagnoses, List<ICD> icdCatalog,
                                 Consumer<List<String>> onSaveCallback) {
        super(owner, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);

        panel = new ThuPhuChanDoanDesktop(initialDiagnoses, icdCatalog, onSaveCallback, this::dispose);
        setContentPane(panel);

        pack();
        setLocationRelativeTo(owner);
    }

    // Lấy khung
    public ThuPhuChanDoanDesktop getPanel() {
        return panel;
    }
}
