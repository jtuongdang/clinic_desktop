package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.domain.examination.ICD;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Cửa sổ Dialog tra cứu danh mục bệnh ICD-10 (Bệnh lý / Bệnh truyền nhiễm).
 */
public class ChonDanhMucIcdHopThoai extends JDialog {

    private final ChonDanhMucIcdBieuMau cmpKhamBenhChonDanhMucICDDieuKhien;

    public ChonDanhMucIcdHopThoai(Window owner, String initialSearch, BiConsumer<String, String> onSelectedCallback) {
        this(owner, initialSearch, null, onSelectedCallback);
    }

    public ChonDanhMucIcdHopThoai(
            Window owner,
            String initialSearch,
            List<ICD> icdCatalog,
            BiConsumer<String, String> onSelectedCallback) {
        super(owner, ChonDanhMucIcdBieuMau.TIEU_DE, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);

        cmpKhamBenhChonDanhMucICDDieuKhien = new ChonDanhMucIcdBieuMau(initialSearch, icdCatalog, onSelectedCallback, this::dispose);
        setContentPane(cmpKhamBenhChonDanhMucICDDieuKhien);

        pack();
        setLocationRelativeTo(owner);
    }

    // Lấy khung
    public ChonDanhMucIcdBieuMau getPanel() {
        return cmpKhamBenhChonDanhMucICDDieuKhien;
    }
}
