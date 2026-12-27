package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.MoLaiBenhAnBieuMau.ReopenRecordRequest;

import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Hộp thoại mở lại bệnh án.
 * Kích hoạt khi người dùng nhấn chuột phải vào bệnh nhân đã hoàn thành khám và chọn "Mở Lại Bệnh Án".
 * Khớp 100% chi tiết trong ảnh chụp thực tế media_1793455095013_78d4d94b.jpg.
 */
public class MoLaiBenhAnHopThoai extends JDialog {

    private final MoLaiBenhAnBieuMau cmpKhamBenhMoLaiBenhAnDieuKhien;

    public MoLaiBenhAnHopThoai(Window owner, AdminPatientItem patient,
                                    Consumer<ReopenRecordRequest> onSaveCallback) {
        super(owner, MoLaiBenhAnBieuMau.TIEU_DE, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);

        cmpKhamBenhMoLaiBenhAnDieuKhien = new MoLaiBenhAnBieuMau(patient, onSaveCallback, this::dispose);
        setContentPane(cmpKhamBenhMoLaiBenhAnDieuKhien);

        pack();
        setLocationRelativeTo(owner);
    }

    // Lấy khung
    public MoLaiBenhAnBieuMau getPanel() {
        return cmpKhamBenhMoLaiBenhAnDieuKhien;
    }
}
