package vn.clinicmanagement.desktop.modules.doctor.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.doctor.model.BenhNhanKhamDuLieu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Thanh công cụ nghiệp vụ Bác sĩ và Banner tóm tắt bệnh nhân
 */
public class BacSiHanhDongThanh extends JPanel {

    private final JLabel lblBacSiHanhDongThanhThongTinDong1;
    private final JLabel lblBacSiHanhDongThanhThongTinDong2;
    private final JLabel lblBacSiHanhDongThanhThongTinDong3;
    private final JLabel lblBacSiHanhDongThanhThongTinBHYTTyLe;

    private final JButton btnBacSiHanhDongThanhTrinhDon;
    private final JButton btnBacSiHanhDongThanhIn;
    private final JButton btnBacSiHanhDongThanhLamMoi;
    private final JButton btnBacSiHanhDongThanhTimKiem;
    private final JButton btnBacSiHanhDongThanhMedicalBanGhi;
    private final JButton btnBacSiHanhDongThanhDichVu;
    private final JButton btnBacSiHanhDongThanhThuoc;
    private final JButton btnBacSiHanhDongThanhRegimen;
    private final JButton btnBacSiHanhDongThanhThanhToan;
    private java.util.function.Consumer<String> batHanhDongNhapChuotBoLangNghe;

    public BacSiHanhDongThanh() {
        setLayout(new BorderLayout());
        setBackground(new Color(245, 247, 250));
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 212, 222)));

        // Nút chức năng bác sĩ bên trái
        JPanel pnlBacSiHanhDongThanhBacSiHanhDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 2));
        pnlBacSiHanhDongThanhBacSiHanhDong.setOpaque(false);

        btnBacSiHanhDongThanhTrinhDon = createActionButton("Menu", "☰", false, null);
        btnBacSiHanhDongThanhIn = createActionButton("In", "🖨️", true, new Color(254, 237, 208)); // Nút "In" viền vàng đặc trưng
        btnBacSiHanhDongThanhLamMoi = createActionButton("Làm mới", "🔄", false, null);
        btnBacSiHanhDongThanhTimKiem = createActionButton("Tìm Kiếm", "🔍", false, null);
        btnBacSiHanhDongThanhMedicalBanGhi = createActionButton("Bệnh Án", "📋", false, null);
        btnBacSiHanhDongThanhDichVu = createActionButton("Dịch Vụ", "🧪", false, null);
        btnBacSiHanhDongThanhDichVu.setEnabled(false);
        btnBacSiHanhDongThanhDichVu.setToolTipText("Chức năng này chưa được kết nối ở Bàn bác sĩ.");
        btnBacSiHanhDongThanhThuoc = createActionButton("Thuốc/VT", "💊", false, null);
        btnBacSiHanhDongThanhRegimen = createActionButton("Phác Đồ ĐT", "📝", false, null);
        btnBacSiHanhDongThanhRegimen.setEnabled(false);
        btnBacSiHanhDongThanhRegimen.setToolTipText("Chức năng này chưa được kết nối ở Bàn bác sĩ.");
        btnBacSiHanhDongThanhThanhToan = createActionButton("Thanh Toán", "💳", false, null);
        btnBacSiHanhDongThanhThanhToan.setEnabled(false);
        btnBacSiHanhDongThanhThanhToan.setToolTipText("Chức năng này chưa được kết nối ở Bàn bác sĩ.");

        btnBacSiHanhDongThanhTrinhDon.addActionListener(e -> sendBacSiThaoTacDaChon("Menu"));
        btnBacSiHanhDongThanhIn.addActionListener(e -> sendBacSiThaoTacDaChon("In"));
        btnBacSiHanhDongThanhLamMoi.addActionListener(e -> sendBacSiThaoTacDaChon("Làm mới"));
        btnBacSiHanhDongThanhTimKiem.addActionListener(e -> sendBacSiThaoTacDaChon("Tìm Kiếm"));
        btnBacSiHanhDongThanhMedicalBanGhi.addActionListener(e -> sendBacSiThaoTacDaChon("Bệnh Án"));
        btnBacSiHanhDongThanhDichVu.addActionListener(e -> sendBacSiThaoTacDaChon("Dịch Vụ"));
        btnBacSiHanhDongThanhThuoc.addActionListener(e -> sendBacSiThaoTacDaChon("Thuốc/VT"));
        btnBacSiHanhDongThanhRegimen.addActionListener(e -> sendBacSiThaoTacDaChon("Phác Đồ ĐT"));
        btnBacSiHanhDongThanhThanhToan.addActionListener(e -> sendBacSiThaoTacDaChon("Thanh Toán"));

        pnlBacSiHanhDongThanhBacSiHanhDong.add(btnBacSiHanhDongThanhTrinhDon);
        pnlBacSiHanhDongThanhBacSiHanhDong.add(btnBacSiHanhDongThanhIn);
        pnlBacSiHanhDongThanhBacSiHanhDong.add(btnBacSiHanhDongThanhLamMoi);
        pnlBacSiHanhDongThanhBacSiHanhDong.add(btnBacSiHanhDongThanhTimKiem);
        pnlBacSiHanhDongThanhBacSiHanhDong.add(btnBacSiHanhDongThanhMedicalBanGhi);
        pnlBacSiHanhDongThanhBacSiHanhDong.add(btnBacSiHanhDongThanhDichVu);
        pnlBacSiHanhDongThanhBacSiHanhDong.add(btnBacSiHanhDongThanhThuoc);
        pnlBacSiHanhDongThanhBacSiHanhDong.add(btnBacSiHanhDongThanhRegimen);
        pnlBacSiHanhDongThanhBacSiHanhDong.add(btnBacSiHanhDongThanhThanhToan);

        add(pnlBacSiHanhDongThanhBacSiHanhDong, BorderLayout.WEST);

        // Banner thông tin tóm tắt bệnh nhân bên phải
        JPanel pnlBacSiHanhDongThanhBangThongBao = new JPanel(new BorderLayout(8, 0));
        pnlBacSiHanhDongThanhBangThongBao.setOpaque(false);
        pnlBacSiHanhDongThanhBangThongBao.setBorder(new EmptyBorder(3, 10, 3, 20));

        JPanel pnlBacSiHanhDongThanhVanBanBangThongBao = new JPanel(new GridLayout(3, 1, 0, 2));
        pnlBacSiHanhDongThanhVanBanBangThongBao.setOpaque(false);

        lblBacSiHanhDongThanhThongTinDong1 = new JLabel("Chưa chọn bệnh nhân", SwingConstants.RIGHT);
        lblBacSiHanhDongThanhThongTinDong1.setFont(UngDungPhongChu.MUC);
        lblBacSiHanhDongThanhThongTinDong1.setForeground(new Color(139, 20, 20)); // Red bold

        lblBacSiHanhDongThanhThongTinDong2 = new JLabel("-", SwingConstants.RIGHT);
        lblBacSiHanhDongThanhThongTinDong2.setFont(UngDungPhongChu.THAN);
        lblBacSiHanhDongThanhThongTinDong2.setForeground(new Color(139, 20, 20));

        lblBacSiHanhDongThanhThongTinDong3 = new JLabel("", SwingConstants.RIGHT);
        lblBacSiHanhDongThanhThongTinDong3.setFont(UngDungPhongChu.THAN);
        lblBacSiHanhDongThanhThongTinDong3.setForeground(new Color(139, 20, 20));

        pnlBacSiHanhDongThanhVanBanBangThongBao.add(lblBacSiHanhDongThanhThongTinDong1);
        pnlBacSiHanhDongThanhVanBanBangThongBao.add(lblBacSiHanhDongThanhThongTinDong2);
        pnlBacSiHanhDongThanhVanBanBangThongBao.add(lblBacSiHanhDongThanhThongTinDong3);

        // Khối BHYT to rõ ràng
        JPanel pnlBacSiHanhDongThanhBHYTBox = new JPanel(new GridLayout(2, 1));
        pnlBacSiHanhDongThanhBHYTBox.setOpaque(false);
        JLabel lblBacSiHanhDongThanhBHYT = new JLabel("BHYT", SwingConstants.CENTER);
        lblBacSiHanhDongThanhBHYT.setFont(UngDungPhongChu.THAN_DAM);
        lblBacSiHanhDongThanhBHYT.setForeground(new Color(139, 20, 20));

        lblBacSiHanhDongThanhThongTinBHYTTyLe = new JLabel("-", SwingConstants.CENTER);
        lblBacSiHanhDongThanhThongTinBHYTTyLe.setFont(UngDungPhongChu.TIEU_DE_THANH_VIEN);
        lblBacSiHanhDongThanhThongTinBHYTTyLe.setForeground(new Color(20, 40, 160)); // Navy bold

        pnlBacSiHanhDongThanhBHYTBox.add(lblBacSiHanhDongThanhBHYT);
        pnlBacSiHanhDongThanhBHYTBox.add(lblBacSiHanhDongThanhThongTinBHYTTyLe);

        pnlBacSiHanhDongThanhBangThongBao.add(pnlBacSiHanhDongThanhVanBanBangThongBao, BorderLayout.CENTER);
        pnlBacSiHanhDongThanhBangThongBao.add(pnlBacSiHanhDongThanhBHYTBox, BorderLayout.EAST);

        add(pnlBacSiHanhDongThanhBangThongBao, BorderLayout.EAST);
    }

    // Cập nhật bệnh nhân
    public void updateBacSiThanhThaoTacTheoBenhNhan(BenhNhanKhamDuLieu p) {
        if (p == null) {
            lblBacSiHanhDongThanhThongTinDong1.setText("Chưa chọn bệnh nhân");
            lblBacSiHanhDongThanhThongTinDong2.setText("-");
            lblBacSiHanhDongThanhThongTinDong3.setText("");
            lblBacSiHanhDongThanhThongTinBHYTTyLe.setText("-");
            return;
        }
        String ten = p.getName() != null && !p.getName().isBlank() ? p.getName() : "-";
        String ma = p.getShortCode() != null && !p.getShortCode().isBlank() ? p.getShortCode() : "-";
        String tuoi = p.getAge() != null && !p.getAge().isBlank() ? " (" + p.getAge() + ")" : "";
        String namSinh = p.getBirthYear() != null && !p.getBirthYear().isBlank() ? p.getBirthYear() + tuoi : "-";
        String gioiTinh = p.getGender() != null && !p.getGender().isBlank() ? p.getGender() : "-";
        lblBacSiHanhDongThanhThongTinDong1.setText(ten + " | " + ma + " | " + namSinh + " | " + gioiTinh);
        lblBacSiHanhDongThanhThongTinDong2.setText(p.getBhytCode() != null && !p.getBhytCode().isBlank() ? p.getBhytCode() : "-");
        lblBacSiHanhDongThanhThongTinDong3.setText(p.getAddress() != null ? p.getAddress() : "");
        lblBacSiHanhDongThanhThongTinBHYTTyLe.setText(p.getBhytRate() != null && !p.getBhytRate().isBlank() ? p.getBhytRate() : "-");
    }

    // Tạo thao tác nút bấm
    private JButton createActionButton(String text, String icon, boolean highlighted, Color bg) {
        JButton btnBacSiHanhDongThanhThaoTac = new JButton("<html><center>" + icon + "<br><span style='font-size:13px'>" + text + "</span></center></html>");
        btnBacSiHanhDongThanhThaoTac.setFont(UngDungPhongChu.NHO);
        btnBacSiHanhDongThanhThaoTac.setFocusPainted(false);
        btnBacSiHanhDongThanhThaoTac.setMargin(new Insets(2, 6, 2, 6));
        btnBacSiHanhDongThanhThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));

        if (highlighted && bg != null) {
            btnBacSiHanhDongThanhThaoTac.setBackground(bg);
            btnBacSiHanhDongThanhThaoTac.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(225, 175, 90), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
            btnBacSiHanhDongThanhThaoTac.setOpaque(true);
        } else {
            btnBacSiHanhDongThanhThaoTac.setBackground(new Color(245, 247, 250));
            btnBacSiHanhDongThanhThaoTac.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
            btnBacSiHanhDongThanhThaoTac.setOpaque(false);
        }

        btnBacSiHanhDongThanhThaoTac.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!highlighted) {
                    btnBacSiHanhDongThanhThaoTac.setBackground(new Color(228, 235, 245));
                    btnBacSiHanhDongThanhThaoTac.setOpaque(true);
                }
            }
            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                if (!highlighted) {
                    btnBacSiHanhDongThanhThaoTac.setOpaque(false);
                }
            }
        });

        return btnBacSiHanhDongThanhThaoTac;
    }

    // Kích hoạt thao tác
    private void sendBacSiThaoTacDaChon(String action) {
        if (batHanhDongNhapChuotBoLangNghe != null) {
            batHanhDongNhapChuotBoLangNghe.accept(action);
        }
    }

    // Gán khi thao tác bấm chuột bộ lắng nghe sự kiện
    public void setOnActionClickListener(java.util.function.Consumer<String> listener) {
        this.batHanhDongNhapChuotBoLangNghe = listener;
    }

    // Lấy nút menu
    public JButton getBtnMenu() { return btnBacSiHanhDongThanhTrinhDon; }
    // Lấy nút in
    public JButton getBtnPrint() { return btnBacSiHanhDongThanhIn; }
    // Lấy nút làm mới
    public JButton getBtnRefresh() { return btnBacSiHanhDongThanhLamMoi; }
    // Lấy nút tìm kiếm
    public JButton getBtnSearch() { return btnBacSiHanhDongThanhTimKiem; }
    // Lấy nút y tế hồ sơ
    public JButton getBtnMedicalRecord() { return btnBacSiHanhDongThanhMedicalBanGhi; }
    // Lấy nút dịch vụ
    public JButton getBtnService() { return btnBacSiHanhDongThanhDichVu; }
    // Lấy nút thuốc
    public JButton getBtnMedicine() { return btnBacSiHanhDongThanhThuoc; }
    // Lấy nút regimen
    public JButton getBtnRegimen() { return btnBacSiHanhDongThanhRegimen; }
    // Lấy nút thanh toán
    public JButton getBtnPayment() { return btnBacSiHanhDongThanhThanhToan; }
}
