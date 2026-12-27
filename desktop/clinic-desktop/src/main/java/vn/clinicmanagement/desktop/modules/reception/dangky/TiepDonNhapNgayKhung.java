package vn.clinicmanagement.desktop.modules.reception.dangky;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/** Ba ô ngày/tháng/năm đồng bộ hai chiều với trường ngày mà nghiệp vụ đang sử dụng. */
final class TiepDonNhapNgayKhung extends JPanel {
    private final JTextField[] cacTruongThanhVien = {new JTextField(), new JTextField(), new JTextField()};
    private boolean dangDongBo;

    TiepDonNhapNgayKhung(JTextField txtTiepDonNhapNgayGiaTri) {
        setOpaque(false);
        setLayout(new TiepDonBoCucMau(98, 20, new int[]{0, 26}, new int[]{26, 27}, new int[]{53, 45}));
        for (JTextField txtTiepDonNhapNgayTruong : cacTruongThanhVien) {
            txtTiepDonNhapNgayTruong.setHorizontalAlignment(SwingConstants.CENTER);
            txtTiepDonNhapNgayTruong.setBorder(BorderFactory.createLineBorder(new Color(120, 120, 120)));
            add(txtTiepDonNhapNgayTruong);
            txtTiepDonNhapNgayTruong.getDocument().addDocumentListener(listener(() -> {
                boolean rong = java.util.Arrays.stream(cacTruongThanhVien).allMatch(txtTiepDonNhapNgayNoiDung -> txtTiepDonNhapNgayNoiDung.getText().isBlank());
                txtTiepDonNhapNgayGiaTri.setText(rong ? "" : cacTruongThanhVien[0].getText() + "/" + cacTruongThanhVien[1].getText() + "/" + cacTruongThanhVien[2].getText());
            }));
        }
        txtTiepDonNhapNgayGiaTri.getDocument().addDocumentListener(listener(() -> {
            String[] cacPhan = txtTiepDonNhapNgayGiaTri.getText().split("/", -1);
            for (int i = 0; i < cacTruongThanhVien.length; i++) cacTruongThanhVien[i].setText(i < cacPhan.length ? cacPhan[i] : "");
        }));
    }
    // Xử lý bộ lắng nghe sự kiện
    private DocumentListener listener(Runnable action) {
        return new DocumentListener() {
            // Cập nhật
            private void update() {
                if (dangDongBo) return;
                dangDongBo = true;
                try { action.run(); } finally { dangDongBo = false; }
            }
            @Override public void insertUpdate(DocumentEvent e) { update(); }
            @Override public void removeUpdate(DocumentEvent e) { update(); }
            @Override public void changedUpdate(DocumentEvent e) { update(); }
        };
    }
}
