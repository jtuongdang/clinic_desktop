package vn.clinicmanagement.desktop.modules.reception.giaodien;


import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Thanh công cụ đỉnh phân hệ Tiếp Đón & Đăng Ký Khám Bệnh.
 * Bố trí theo ảnh thiết kế tk.png:
 * - 6 nút hành động dọc (Icon phía trên, tên chức năng bên dưới)
 * - Ô vàng hiển thị "Cửa đón tiếp" [ 2 ]
 * - Nút loa phát thanh "Gọi Số Tiếp Theo"
 */
public class TiepDonThanhCongCu extends JPanel {

    private JButton btnTiepDonChinhLamMoi;
    private Runnable batIn;
    private JButton btnTiepDonChinhNew;
    private Runnable batLamMoi;
    private Runnable batMoi;

    public TiepDonThanhCongCu() {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(1000, 50));
        setBackground(new Color(250, 250, 250));
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 208, 222)));

        // --- CỤM NÚT TRÁI (Icon trên, chữ dưới) ---
        JPanel pnlTiepDonChinhNhomTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 1, 3));
        pnlTiepDonChinhNhomTrai.setOpaque(false);

        pnlTiepDonChinhNhomTrai.add(createActionButton("Menu", TiepDonBieuTuong.createMenuIcon()));
        JButton btnTiepDonChinhIn = createActionButton("In ▾", TiepDonBieuTuong.createPrintIcon());
        btnTiepDonChinhIn.addActionListener(e -> { if (batIn != null) batIn.run(); });
        pnlTiepDonChinhNhomTrai.add(btnTiepDonChinhIn);
        btnTiepDonChinhLamMoi = createActionButton("Làm Mới", TiepDonBieuTuong.createRefreshIcon());
        btnTiepDonChinhNew = createActionButton("Bệnh Nhân Mới", TiepDonBieuTuong.createNewPatientIcon());
        btnTiepDonChinhLamMoi.addActionListener(e -> {
            if (batLamMoi != null) batLamMoi.run();
        });
        btnTiepDonChinhNew.addActionListener(e -> {
            if (batMoi != null) batMoi.run();
        });
        pnlTiepDonChinhNhomTrai.add(btnTiepDonChinhLamMoi);
        pnlTiepDonChinhNhomTrai.add(btnTiepDonChinhNew);
        pnlTiepDonChinhNhomTrai.add(createActionButton("Nhập Thẻ BH", TiepDonBieuTuong.createAddInsuranceIcon()));
        pnlTiepDonChinhNhomTrai.add(createActionButton("Kiểm Tra Thẻ BH", TiepDonBieuTuong.createVerifyCardIcon()));

        // --- CỤM CỬA ĐÓN TIẾP & GỌI SỐ BÊN PHẢI ---
        JPanel pnlTiepDonChinhNhomPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
        pnlTiepDonChinhNhomPhai.setOpaque(false);

        // Hộp Cửa đón tiếp [ 2 ]
        JPanel pnlTiepDonChinhBoDemHop = new JPanel();
        pnlTiepDonChinhBoDemHop.setLayout(new BoxLayout(pnlTiepDonChinhBoDemHop, BoxLayout.Y_AXIS));
        pnlTiepDonChinhBoDemHop.setOpaque(false);

        JLabel lblTiepDonChinhDonTiep = new JLabel("Cửa đón tiếp", SwingConstants.CENTER);
        lblTiepDonChinhDonTiep.setFont(UngDungPhongChu.NHO);
        lblTiepDonChinhDonTiep.setForeground(new Color(30, 30, 30));
        lblTiepDonChinhDonTiep.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblTiepDonChinhBoDemSo = new JLabel("2", SwingConstants.CENTER);
        lblTiepDonChinhBoDemSo.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 15));
        lblTiepDonChinhBoDemSo.setOpaque(true);
        lblTiepDonChinhBoDemSo.setBackground(new Color(255, 255, 212)); // Nền vàng rực đặc trưng
        lblTiepDonChinhBoDemSo.setForeground(Color.BLACK);
        lblTiepDonChinhBoDemSo.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
        lblTiepDonChinhBoDemSo.setPreferredSize(new Dimension(76, 21));
        lblTiepDonChinhBoDemSo.setMaximumSize(new Dimension(76, 21));
        lblTiepDonChinhBoDemSo.setAlignmentX(Component.CENTER_ALIGNMENT);

        pnlTiepDonChinhBoDemHop.add(lblTiepDonChinhDonTiep);
        pnlTiepDonChinhBoDemHop.add(Box.createVerticalStrut(2));
        pnlTiepDonChinhBoDemHop.add(lblTiepDonChinhBoDemSo);

        // Nút Gọi Số Tiếp Theo (kèm Loa phát thanh)
        JPanel pnlTiepDonChinhLanGoiHop = new JPanel();
        pnlTiepDonChinhLanGoiHop.setLayout(new BoxLayout(pnlTiepDonChinhLanGoiHop, BoxLayout.Y_AXIS));
        pnlTiepDonChinhLanGoiHop.setOpaque(false);
        pnlTiepDonChinhLanGoiHop.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel lblTiepDonChinhLoa = new JLabel(TiepDonBieuTuong.createMegaphoneIcon(), SwingConstants.CENTER);
        lblTiepDonChinhLoa.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblTiepDonChinhGoiSoTiepTheo = new JLabel("Gọi Số Tiếp Theo", SwingConstants.CENTER);
        lblTiepDonChinhGoiSoTiepTheo.setFont(UngDungPhongChu.NHO);
        lblTiepDonChinhGoiSoTiepTheo.setForeground(new Color(90, 100, 110));
        lblTiepDonChinhGoiSoTiepTheo.setAlignmentX(Component.CENTER_ALIGNMENT);

        pnlTiepDonChinhLanGoiHop.add(lblTiepDonChinhLoa);
        pnlTiepDonChinhLanGoiHop.add(Box.createVerticalStrut(2));
        pnlTiepDonChinhLanGoiHop.add(lblTiepDonChinhGoiSoTiepTheo);

        pnlTiepDonChinhLanGoiHop.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                JOptionPane.showMessageDialog(TiepDonThanhCongCu.this,
                        "Hệ thống tự động phát loa gọi số thứ tự tiếp theo tại Cửa số 2:\n" +
                        "\"Xin mời số thứ tự 22000326 vào cửa số 2 tiếp đón!\"",
                        "Gọi Số Đón Tiếp Tự Động", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        pnlTiepDonChinhNhomPhai.add(pnlTiepDonChinhBoDemHop);
        pnlTiepDonChinhNhomPhai.add(pnlTiepDonChinhLanGoiHop);

        add(pnlTiepDonChinhNhomTrai, BorderLayout.WEST);
        add(pnlTiepDonChinhNhomPhai, BorderLayout.EAST);
        TiepDonKieuMau.apply(this);
    }

    /** Mở cùng màn hình in với nút F3 ở chân trang. */
    public void setOnPrint(Runnable listener) { this.batIn = listener; }

    // Gán khi làm mới
    public void setOnRefresh(Runnable listener) {
        this.batLamMoi = listener;
    }

    // Gán khi mới
    public void setOnNew(Runnable listener) {
        this.batMoi = listener;
    }

    // Tạo thao tác nút bấm
    private JButton createActionButton(String title, Icon icon) {
        JButton btnTiepDonChinhThaoTac = new JButton(title, TiepDonKieuMau.icon(icon, 26, 25));
        btnTiepDonChinhThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnTiepDonChinhThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnTiepDonChinhThaoTac.setFont(UngDungPhongChu.NHO);
        btnTiepDonChinhThaoTac.setForeground(new Color(20, 30, 40));
        btnTiepDonChinhThaoTac.setFocusPainted(false);
        btnTiepDonChinhThaoTac.setContentAreaFilled(false);
        btnTiepDonChinhThaoTac.setBorderPainted(false);
        btnTiepDonChinhThaoTac.setOpaque(false);
        btnTiepDonChinhThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnTiepDonChinhThaoTac.setMargin(new Insets(0, 6, 0, 6));

        btnTiepDonChinhThaoTac.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                btnTiepDonChinhThaoTac.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(175, 195, 215), 1),
                        new EmptyBorder(1, 5, 1, 5)
                ));
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                btnTiepDonChinhThaoTac.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            }
        });

        return btnTiepDonChinhThaoTac;
    }
}
