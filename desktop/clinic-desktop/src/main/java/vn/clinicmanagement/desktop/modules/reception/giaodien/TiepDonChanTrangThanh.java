package vn.clinicmanagement.desktop.modules.reception.giaodien;


import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Thanh phím tắt chân trang phân hệ Đăng Ký Khám Bệnh:
 * - Bệnh Nhân Mới (F1)
 * - Lưu Lại (F2)
 * - In Phiếu Khám (F3)
 * - Thẻ KCB (F4)
 */
public class TiepDonChanTrangThanh extends JPanel {

    private JButton btnTiepDonChanTrangThanhNew;
    private JButton btnTiepDonChanTrangThanhIn;
    private Runnable batIn;
    private boolean dangLuu;
    private JButton btnTiepDonChanTrangThanhLuu;
    private Runnable batLuu;
    private Runnable batMoi;

    public TiepDonChanTrangThanh() {
        setLayout(new FlowLayout(FlowLayout.RIGHT, 6, 3));
        setBackground(new Color(250, 250, 250));
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(205, 215, 226)));
        setPreferredSize(new Dimension(1000, 36));

        btnTiepDonChanTrangThanhNew = createFooterButton("Bệnh Nhân Mới\n(F1)", TiepDonBieuTuong.createNewPatientIcon());
        btnTiepDonChanTrangThanhLuu = createFooterButton("Lưu Lại\n(F2)", TiepDonBieuTuong.createSaveDiskIcon());
        btnTiepDonChanTrangThanhIn = createFooterButton("In Phiếu Khám\n(F3)", TiepDonBieuTuong.createPrintIcon());
        JButton btnTiepDonChanTrangThanhTheN4 = createFooterButton("Thẻ KCB\n(F4)", TiepDonBieuTuong.createPrintIcon());
        btnTiepDonChanTrangThanhNew.setPreferredSize(new Dimension(120, 28));
        btnTiepDonChanTrangThanhLuu.setPreferredSize(new Dimension(102, 28));
        btnTiepDonChanTrangThanhIn.setPreferredSize(new Dimension(122, 28));
        btnTiepDonChanTrangThanhTheN4.setPreferredSize(new Dimension(98, 28));

        add(btnTiepDonChanTrangThanhNew);
        add(btnTiepDonChanTrangThanhLuu);
        add(btnTiepDonChanTrangThanhIn);
        add(btnTiepDonChanTrangThanhTheN4);

        btnTiepDonChanTrangThanhLuu.addActionListener(e -> {
            if (batLuu != null) batLuu.run();
        });
        btnTiepDonChanTrangThanhNew.addActionListener(e -> {
            if (batMoi != null) batMoi.run();
        });

        btnTiepDonChanTrangThanhIn.addActionListener(e -> { if (!dangLuu && batIn != null) batIn.run(); });

        InputMap anhXaDauVao = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap bangHanhDong = getActionMap();

        anhXaDauVao.put(KeyStroke.getKeyStroke("F3"), "receptionPrint");
        bangHanhDong.put("receptionPrint", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { if (btnTiepDonChanTrangThanhIn.isEnabled()) btnTiepDonChanTrangThanhIn.doClick(); }
        });
        anhXaDauVao.put(KeyStroke.getKeyStroke("F1"), "receptionNew");
        bangHanhDong.put("receptionNew", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(ActionEvent e) {
                if (btnTiepDonChanTrangThanhNew.isEnabled()) {
                    btnTiepDonChanTrangThanhNew.doClick();
                }
            }
        });

        anhXaDauVao.put(KeyStroke.getKeyStroke("F2"), "receptionSave");
        bangHanhDong.put("receptionSave", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(ActionEvent e) {
                if (btnTiepDonChanTrangThanhLuu.isEnabled()) {
                    btnTiepDonChanTrangThanhLuu.doClick();
                }
            }
        });
    }

    // Gán khi lưu
    public void setOnSave(Runnable listener) {
        this.batLuu = listener;
    }

    // Gán khi mới
    public void setOnNew(Runnable listener) {
        this.batMoi = listener;
    }

    /** Gắn cùng thao tác cho nút in và F3. */
    public void setOnPrint(Runnable listener) { this.batIn = listener; }

    // Gán saving
    public void setSaving(boolean saving) {
        this.dangLuu = saving;
        btnTiepDonChanTrangThanhLuu.setEnabled(!saving);
        btnTiepDonChanTrangThanhIn.setEnabled(!saving);
    }

    // Tạo phần chân nút bấm
    private JButton createFooterButton(String text, Icon icon) {
        String[] cacPhan = text.split("\n");
        String dongChiTiet1 = cacPhan.length > 0 ? cacPhan[0] : text;
        String dongChiTiet2 = cacPhan.length > 1 ? cacPhan[1] : "";
        String html = "<html><center><nobr>" + dongChiTiet1 + "</nobr><br><nobr>" + dongChiTiet2 + "</nobr></center></html>";
        JButton btnTiepDonChanTrangThanhThaoTac = new JButton(html, TiepDonKieuMau.icon(icon, 26, 25));
        btnTiepDonChanTrangThanhThaoTac.setFont(UngDungPhongChu.NHO);
        btnTiepDonChanTrangThanhThaoTac.setForeground(new Color(25, 35, 45));
        btnTiepDonChanTrangThanhThaoTac.setFocusPainted(false);
        btnTiepDonChanTrangThanhThaoTac.setContentAreaFilled(false);
        btnTiepDonChanTrangThanhThaoTac.setBorderPainted(false);
        btnTiepDonChanTrangThanhThaoTac.setOpaque(false);
        btnTiepDonChanTrangThanhThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnTiepDonChanTrangThanhThaoTac.setIconTextGap(6);
        btnTiepDonChanTrangThanhThaoTac.setPreferredSize(new Dimension(112, 28));
        btnTiepDonChanTrangThanhThaoTac.setMargin(new Insets(1, 0, 1, 0));

        TiepDonKieuMau.apply(btnTiepDonChanTrangThanhThaoTac);
        return btnTiepDonChanTrangThanhThaoTac;
    }
}
