package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import javax.swing.*;
import java.awt.*;

/**
 * Cửa sổ Dialog: "ĐHC - Chỉ Định Dịch Vụ"
 */
public class ChiDinhDichVuHopThoai extends JDialog {

    private final ChiDinhDichVuBieuMau cmpKhamBenhChiDinhDichVuDichVuChiDinh;

    public ChiDinhDichVuHopThoai(Window owner) {
        super(owner, "Chỉ định dịch vụ", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1200, 720);
        setLocationRelativeTo(owner);

        cmpKhamBenhChiDinhDichVuDichVuChiDinh = new ChiDinhDichVuBieuMau(this);
        setContentPane(cmpKhamBenhChiDinhDichVuDichVuChiDinh);
    }

    // Lấy dịch vụ chỉ định khung
    public ChiDinhDichVuBieuMau getServiceOrderPanel() {
        return cmpKhamBenhChiDinhDichVuDichVuChiDinh;
    }
}
