package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.domain.facility.PhongKham;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.List;

/**
 * Hộp thoại Chọn Phòng Khám Chuyển Đến:
 * "Chuyển phòng khám"
 * Khớp 100% media_1793381550077_6c743cbd.jpg
 */
public class ChonPhongKhamChuyenDenHopThoai extends JDialog {

    public static final String[] DANH_SACH_PHONG = {
            "Cấp cứu nội",
            "Cấp cứu sản",
            "Phòng khám hỗ trợ sinh sản - nam học",
            "Phòng Q quản lý HS",
            "Phòng Tiêm Chủng",
            "PK cách ly",
            "PK ĐT ngoại trú tâm thần",
            "PK Hẹn",
            "PK Hỗ trợ Sinh sản - Nam học",
            "PK Mắt",
            "PK Ngoại nhi",
            "PK Nhi 2",
            "PK Nhi 3",
            "PK Nhi 3 [T2,T3]",
            "PK Nhi 3 [T3,T4]",
            "PK Nhi 3 [T4]"
    };

    private String daChonPhongThanhVien = null;
    private final JComboBox<String> cmpKhamBenhChonPhongKhamChuyenPhong;

    public ChonPhongKhamChuyenDenHopThoai(Window owner) {
        super(owner, "Chuyển phòng khám", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel pnlKhamBenhChonPhongKhamChuyenNoiDung = new JPanel(new BorderLayout(0, 10));
        pnlKhamBenhChonPhongKhamChuyenNoiDung.setPreferredSize(new Dimension(460, 130));
        pnlKhamBenhChonPhongKhamChuyenNoiDung.setBackground(new Color(245, 246, 248));
        pnlKhamBenhChonPhongKhamChuyenNoiDung.setBorder(new EmptyBorder(16, 16, 14, 16));

        JLabel lblKhamBenhChonPhongKhamChuyenChuyenBenhNhanSangPhong = new JLabel("Chuyển bệnh nhân sang phòng khám");
        lblKhamBenhChonPhongKhamChuyenChuyenBenhNhanSangPhong.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChonPhongKhamChuyenChuyenBenhNhanSangPhong.setForeground(new Color(30, 35, 45));
        pnlKhamBenhChonPhongKhamChuyenNoiDung.add(lblKhamBenhChonPhongKhamChuyenChuyenBenhNhanSangPhong, BorderLayout.NORTH);

        cmpKhamBenhChonPhongKhamChuyenPhong = new JComboBox<>(DANH_SACH_PHONG);
        cmpKhamBenhChonPhongKhamChuyenPhong.setFont(UngDungPhongChu.NHO);
        cmpKhamBenhChonPhongKhamChuyenPhong.setBackground(Color.WHITE);
        cmpKhamBenhChonPhongKhamChuyenPhong.setSelectedItem(DANH_SACH_PHONG[0]);
        cmpKhamBenhChonPhongKhamChuyenPhong.setPreferredSize(new Dimension(420, 28));
        pnlKhamBenhChonPhongKhamChuyenNoiDung.add(cmpKhamBenhChonPhongKhamChuyenPhong, BorderLayout.CENTER);

        JPanel pnlKhamBenhChonPhongKhamChuyenDuoi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlKhamBenhChonPhongKhamChuyenDuoi.setOpaque(false);

        JButton btnKhamBenhChonPhongKhamChuyenLuu = new JButton("Lưu", new XacNhanChuyenPhongKhamHopThoai.GreenCheckIcon());
        btnKhamBenhChonPhongKhamChuyenLuu.setFont(UngDungPhongChu.NHO);
        btnKhamBenhChonPhongKhamChuyenLuu.setPreferredSize(new Dimension(84, 26));
        btnKhamBenhChonPhongKhamChuyenLuu.setBackground(Color.WHITE);
        btnKhamBenhChonPhongKhamChuyenLuu.addActionListener(e -> {
            daChonPhongThanhVien = (String) cmpKhamBenhChonPhongKhamChuyenPhong.getSelectedItem();
            dispose();
        });

        JButton btnKhamBenhChonPhongKhamChuyenDongEsc = new JButton("Đóng (Esc)", new XacNhanChuyenPhongKhamHopThoai.RedCrossMiniIcon());
        btnKhamBenhChonPhongKhamChuyenDongEsc.setFont(UngDungPhongChu.NHO);
        btnKhamBenhChonPhongKhamChuyenDongEsc.setPreferredSize(new Dimension(96, 26));
        btnKhamBenhChonPhongKhamChuyenDongEsc.setBackground(Color.WHITE);
        btnKhamBenhChonPhongKhamChuyenDongEsc.addActionListener(e -> {
            daChonPhongThanhVien = null;
            dispose();
        });

        pnlKhamBenhChonPhongKhamChuyenDuoi.add(btnKhamBenhChonPhongKhamChuyenLuu);
        pnlKhamBenhChonPhongKhamChuyenDuoi.add(btnKhamBenhChonPhongKhamChuyenDongEsc);
        pnlKhamBenhChonPhongKhamChuyenNoiDung.add(pnlKhamBenhChonPhongKhamChuyenDuoi, BorderLayout.SOUTH);

        setContentPane(pnlKhamBenhChonPhongKhamChuyenNoiDung);
        pack();
        setLocationRelativeTo(owner);
    }

    // Chọn phòng khám
    public static PhongKham selectRoom(Component parent, List<PhongKham> activeRooms) {
        if (activeRooms == null || activeRooms.isEmpty()) return null;
        List<PhongKham> tuyChon = activeRooms.stream()
                .filter(room -> room != null && room.getId() != null && room.getId() > 0 && room.isHoatDong())
                .toList();
        if (tuyChon.isEmpty()) return null;
        Window cuaSo = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        ChonPhongKhamChuyenDenHopThoai dlg = new ChonPhongKhamChuyenDenHopThoai(cuaSo);
        dlg.cmpKhamBenhChonPhongKhamChuyenPhong.setModel(transferRoomModel(tuyChon));
        dlg.cmpKhamBenhChonPhongKhamChuyenPhong.setSelectedIndex(0);
        dlg.setVisible(true);
        return dlg.getSelectedRoom() == null ? null : roomAt(tuyChon, dlg.cmpKhamBenhChonPhongKhamChuyenPhong.getSelectedIndex());
    }

    // Chuyển phòng khám mô hình dữ liệu
    static DefaultComboBoxModel<String> transferRoomModel(List<PhongKham> rooms) {
        DefaultComboBoxModel<String> moHinh = new DefaultComboBoxModel<>();
        for (PhongKham phong : rooms) {
            String khoa = phong.getKhoa() != null ? phong.getKhoa().getTenKhoa() : "";
            moHinh.addElement(khoa == null || khoa.isBlank() ? phong.getTenPhong() : khoa + " > " + phong.getTenPhong());
        }
        return moHinh;
    }
    // Xử lý phòng khám tại
    static PhongKham roomAt(List<PhongKham> rooms, int index) {
        return index >= 0 && index < rooms.size() ? rooms.get(index) : null;
    }

    // Chọn phòng khám
    public static String selectRoom(Component parent) {
        Window cuaSo = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        ChonPhongKhamChuyenDenHopThoai dlg = new ChonPhongKhamChuyenDenHopThoai(cuaSo);
        dlg.setVisible(true);
        return dlg.getSelectedRoom();
    }

    // Lấy đang chọn phòng khám
    public String getSelectedRoom() {
        return daChonPhongThanhVien;
    }
}
