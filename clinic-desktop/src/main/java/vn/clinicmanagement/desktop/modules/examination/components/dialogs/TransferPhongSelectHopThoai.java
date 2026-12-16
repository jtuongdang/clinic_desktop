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
 * "JTuongTech - Chuyển Phòng Khám  --- Người đăng nhập: hienvv --  --- Version: 2022.3.11.1"
 * Khớp 100% media_1793381550077_6c743cbd.jpg
 */
public class TransferPhongSelectHopThoai extends JDialog {

    public static final String[] ROOM_LIST = {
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

    private String selectedRoom = null;
    private final JComboBox<String> cboRoom;

    public TransferPhongSelectHopThoai(Window owner) {
        super(owner, "JTuongTech - Chuyển Phòng Khám  --- Người đăng nhập: hienvv --  --- Version: 2022.3.11.1", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setPreferredSize(new Dimension(460, 130));
        panel.setBackground(new Color(245, 246, 248));
        panel.setBorder(new EmptyBorder(16, 16, 14, 16));

        JLabel lblTitle = new JLabel("Chuyển bệnh nhân sang phòng khám");
        lblTitle.setFont(UngDungPhongChu.SMALL);
        lblTitle.setForeground(new Color(30, 35, 45));
        panel.add(lblTitle, BorderLayout.NORTH);

        cboRoom = new JComboBox<>(ROOM_LIST);
        cboRoom.setFont(UngDungPhongChu.SMALL);
        cboRoom.setBackground(Color.WHITE);
        cboRoom.setSelectedItem(ROOM_LIST[0]);
        cboRoom.setPreferredSize(new Dimension(420, 28));
        panel.add(cboRoom, BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottomBar.setOpaque(false);

        JButton btnAccept = new JButton("Lưu", new TransferPhongConfirmHopThoai.GreenCheckIcon());
        btnAccept.setFont(UngDungPhongChu.SMALL);
        btnAccept.setPreferredSize(new Dimension(84, 26));
        btnAccept.setBackground(Color.WHITE);
        btnAccept.addActionListener(e -> {
            selectedRoom = (String) cboRoom.getSelectedItem();
            dispose();
        });

        JButton btnCancel = new JButton("Đóng (Esc)", new TransferPhongConfirmHopThoai.RedCrossMiniIcon());
        btnCancel.setFont(UngDungPhongChu.SMALL);
        btnCancel.setPreferredSize(new Dimension(96, 26));
        btnCancel.setBackground(Color.WHITE);
        btnCancel.addActionListener(e -> {
            selectedRoom = null;
            dispose();
        });

        bottomBar.add(btnAccept);
        bottomBar.add(btnCancel);
        panel.add(bottomBar, BorderLayout.SOUTH);

        setContentPane(panel);
        pack();
        setLocationRelativeTo(owner);
    }

    // Chọn phòng khám
    public static PhongKham selectRoom(Component parent, List<PhongKham> activeRooms) {
        if (activeRooms == null || activeRooms.isEmpty()) return null;
        List<PhongKham> options = activeRooms.stream()
                .filter(room -> room != null && room.getId() != null && room.getId() > 0 && room.isHoatDong())
                .toList();
        if (options.isEmpty()) return null;
        Window win = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        TransferPhongSelectHopThoai dlg = new TransferPhongSelectHopThoai(win);
        dlg.cboRoom.setModel(transferRoomModel(options));
        dlg.cboRoom.setSelectedIndex(0);
        dlg.setVisible(true);
        return dlg.getSelectedRoom() == null ? null : roomAt(options, dlg.cboRoom.getSelectedIndex());
    }

    // Chuyển phòng khám mô hình dữ liệu
    static DefaultComboBoxModel<String> transferRoomModel(List<PhongKham> rooms) {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        for (PhongKham room : rooms) {
            String department = room.getKhoa() != null ? room.getKhoa().getTenKhoa() : "";
            model.addElement(department == null || department.isBlank() ? room.getTenPhong() : department + " > " + room.getTenPhong());
        }
        return model;
    }
    // Xử lý phòng khám tại
    static PhongKham roomAt(List<PhongKham> rooms, int index) {
        return index >= 0 && index < rooms.size() ? rooms.get(index) : null;
    }

    // Chọn phòng khám
    public static String selectRoom(Component parent) {
        Window win = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        TransferPhongSelectHopThoai dlg = new TransferPhongSelectHopThoai(win);
        dlg.setVisible(true);
        return dlg.getSelectedRoom();
    }

    // Lấy đang chọn phòng khám
    public String getSelectedRoom() {
        return selectedRoom;
    }
}
