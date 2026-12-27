package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.domain.examination.ICD;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Hộp thoại chẩn đoán bệnh kèm theo.
 * Mở khi bấm vào nút "Bệnh kèm Theo" bên phải danh sách ICD-10 trong tab Xử Trí.
 */
public class ChanDoanBenhKemTheoHopThoai extends JDialog {

    private final ChanDoanBenhKemTheoBieuMau cmpKhamBenhChanDoanBenhKemDieuKhien;

    public ChanDoanBenhKemTheoHopThoai(Window owner, List<String> initialDiagnoses, Consumer<List<String>> onSaveCallback) {
        this(owner, initialDiagnoses, List.of(), onSaveCallback);
    }

    public ChanDoanBenhKemTheoHopThoai(Window owner, List<String> initialDiagnoses, List<ICD> icdCatalog,
                                 Consumer<List<String>> onSaveCallback) {
        super(owner, ChanDoanBenhKemTheoBieuMau.TIEU_DE, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);

        cmpKhamBenhChanDoanBenhKemDieuKhien = new ChanDoanBenhKemTheoBieuMau(initialDiagnoses, icdCatalog, onSaveCallback, this::dispose);
        setContentPane(cmpKhamBenhChanDoanBenhKemDieuKhien);

        pack();
        setLocationRelativeTo(owner);
    }

    // Lấy khung
    public ChanDoanBenhKemTheoBieuMau getPanel() {
        return cmpKhamBenhChanDoanBenhKemDieuKhien;
    }
}
