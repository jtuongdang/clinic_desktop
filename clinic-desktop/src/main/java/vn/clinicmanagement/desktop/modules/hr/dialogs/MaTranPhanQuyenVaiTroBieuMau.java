package vn.clinicmanagement.desktop.modules.hr.dialogs;

import vn.clinicmanagement.application.hr.ports.NhanSuReadPort;
import vn.clinicmanagement.application.hr.ports.NhanSuPhanQuyenPort.PermissionRow;
import vn.clinicmanagement.application.hr.ports.NhanSuHoSoPort.RoleOption;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hộp thoại cấu hình ma trận phân quyền chi tiết theo vai trò (dbo.MaTranPhanQuyen).
 */
public class MaTranPhanQuyenVaiTroBieuMau extends JPanel {
    public static final String TIEU_DE = "Ma Trận Phân Quyền Vai Trò";
    private static final String[] CAC_PHAN_HE = {
            "TIEP_DON", "KHAM_BENH", "THU_NGAN", "NHA_THUOC",
            "XET_NGHIEM", "CDHA", "NHAN_SU", "BAO_CAO", "HE_THONG"
    };
    private static final String[] CAC_HANH_DONG = {"XEM", "THEM", "SUA", "XOA", "DUYET", "IN_XUAT"};
    private static final String[] CAC_PHAM_VI = {"TOAN_HE_THONG", "CO_SO", "KHOA", "CA_NHAN"};

    private final NhanSuReadPort congDoc;
    private final int maNguoiThucHienThanhVien;
    private final JComboBox<RoleOption> cmpNhanSuMaTranPhanQuyenVaiTro = new JComboBox<>();
    private final DefaultTableModel moHinhThanhVien = new DefaultTableModel(
            new String[]{"Phân Hệ", "Hành Động", "Phạm Vi Dữ Liệu", "Được Phép"}, 0) {
        // Trả về kiểu dữ liệu của cột trong bảng
        @Override
        public Class<?> getColumnClass(int col) {
            return col == 3 ? Boolean.class : String.class;
        }

        // Kiểm tra ô trong bảng có cho phép sửa không
        @Override
        public boolean isCellEditable(int row, int col) {
            return col == 2 || col == 3;
        }
    };
    private final JTable tblNhanSuMaTranPhanQuyen = new JTable(moHinhThanhVien);
    private final JLabel lblNhanSuMaTranPhanQuyenChonVaiTroDeXem = new JLabel("Chọn vai trò để xem hoặc cập nhật quyền.");
    private final JButton btnNhanSuMaTranPhanQuyenLuuPhanQuyen = new JButton("Lưu Phân Quyền");

    public MaTranPhanQuyenVaiTroBieuMau(NhanSuReadPort readPort, int actorId) {
        this.congDoc = readPort;
        this.maNguoiThucHienThanhVien = actorId;
        setLayout(new BorderLayout(0, 8));
        setBackground(new Color(249, 249, 249));
        setBorder(new EmptyBorder(10, 12, 10, 12));

        JPanel pnlNhanSuMaTranPhanQuyenTren = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pnlNhanSuMaTranPhanQuyenTren.setOpaque(false);
        JLabel lblNhanSuMaTranPhanQuyenVaiTro = new JLabel("Vai trò:");
        lblNhanSuMaTranPhanQuyenVaiTro.setFont(UngDungPhongChu.THAN_DAM);
        cmpNhanSuMaTranPhanQuyenVaiTro.setPreferredSize(new Dimension(240, 26));
        cmpNhanSuMaTranPhanQuyenVaiTro.addActionListener(e -> taiNhanSuMaTranPhanQuyenVaiTroDaChon());

        JButton btnNhanSuMaTranPhanQuyenChonTatCa = new JButton("Chọn tất cả");
        btnNhanSuMaTranPhanQuyenChonTatCa.addActionListener(e -> chonNhanSuMaTranPhanQuyenToanBo(true));
        JButton btnNhanSuMaTranPhanQuyenBoChonTatCa = new JButton("Bỏ chọn tất cả");
        btnNhanSuMaTranPhanQuyenBoChonTatCa.addActionListener(e -> chonNhanSuMaTranPhanQuyenToanBo(false));

        pnlNhanSuMaTranPhanQuyenTren.add(lblNhanSuMaTranPhanQuyenVaiTro);
        pnlNhanSuMaTranPhanQuyenTren.add(cmpNhanSuMaTranPhanQuyenVaiTro);
        pnlNhanSuMaTranPhanQuyenTren.add(btnNhanSuMaTranPhanQuyenChonTatCa);
        pnlNhanSuMaTranPhanQuyenTren.add(btnNhanSuMaTranPhanQuyenBoChonTatCa);
        add(pnlNhanSuMaTranPhanQuyenTren, BorderLayout.NORTH);

        tblNhanSuMaTranPhanQuyen.setRowHeight(24);
        tblNhanSuMaTranPhanQuyen.setFont(UngDungPhongChu.THAN);
        tblNhanSuMaTranPhanQuyen.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblNhanSuMaTranPhanQuyen.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(new JComboBox<>(CAC_PHAM_VI)));
        add(new JScrollPane(tblNhanSuMaTranPhanQuyen), BorderLayout.CENTER);

        JPanel pnlNhanSuMaTranPhanQuyenChanTrang = new JPanel(new BorderLayout());
        pnlNhanSuMaTranPhanQuyenChanTrang.setOpaque(false);
        lblNhanSuMaTranPhanQuyenChonVaiTroDeXem.setFont(UngDungPhongChu.THAN);
        btnNhanSuMaTranPhanQuyenLuuPhanQuyen.setFont(UngDungPhongChu.THAN_DAM);
        btnNhanSuMaTranPhanQuyenLuuPhanQuyen.setForeground(new Color(18, 92, 166));
        btnNhanSuMaTranPhanQuyenLuuPhanQuyen.addActionListener(e -> luuNhanSuMaTranPhanQuyen());
        pnlNhanSuMaTranPhanQuyenChanTrang.add(lblNhanSuMaTranPhanQuyenChonVaiTroDeXem, BorderLayout.WEST);
        pnlNhanSuMaTranPhanQuyenChanTrang.add(btnNhanSuMaTranPhanQuyenLuuPhanQuyen, BorderLayout.EAST);
        add(pnlNhanSuMaTranPhanQuyenChanTrang, BorderLayout.SOUTH);

        taiNhanSuMaTranPhanQuyenDanhSachVaiTro();
    }

    // Tải roles
    private void taiNhanSuMaTranPhanQuyenDanhSachVaiTro() {
        new SwingWorker<List<RoleOption>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<RoleOption> doInBackground() {
                return congDoc.layDanhSachVaiTro();
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    cmpNhanSuMaTranPhanQuyenVaiTro.removeAllItems();
                    for (RoleOption r : get()) {
                        cmpNhanSuMaTranPhanQuyenVaiTro.addItem(r);
                    }
                    if (cmpNhanSuMaTranPhanQuyenVaiTro.getItemCount() > 0) {
                        cmpNhanSuMaTranPhanQuyenVaiTro.setSelectedIndex(0);
                    }
                } catch (Exception ex) {
                    lblNhanSuMaTranPhanQuyenChonVaiTroDeXem.setText("Lỗi tải vai trò: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Tải đang chọn vai trò
    private void taiNhanSuMaTranPhanQuyenVaiTroDaChon() {
        if (!(cmpNhanSuMaTranPhanQuyenVaiTro.getSelectedItem() instanceof RoleOption vaiTro)) return;
        new SwingWorker<List<PermissionRow>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<PermissionRow> doInBackground() {
                return congDoc.layDanhSachQuyenVaiTro(vaiTro.id());
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    Map<String, PermissionRow> existing = new HashMap<>();
                    for (PermissionRow p : get()) {
                        existing.put(p.phanHe() + "::" + p.hanhDong(), p);
                    }
                    moHinhThanhVien.setRowCount(0);
                    boolean laQuanTriVien = "ADMIN".equalsIgnoreCase(vaiTro.ma()) || "ADMIN".equalsIgnoreCase(vaiTro.ten());
                    for (String phanHe2 : CAC_PHAN_HE) {
                        for (String hanhDong2 : CAC_HANH_DONG) {
                            PermissionRow p = existing.get(phanHe2 + "::" + hanhDong2);
                            String phamVi = p != null ? p.phamViDuLieu() : "TOAN_HE_THONG";
                            boolean allowed = p != null ? p.duocPhep() : laQuanTriVien;
                            moHinhThanhVien.addRow(new Object[]{phanHe2, hanhDong2, phamVi, allowed});
                        }
                    }
                    lblNhanSuMaTranPhanQuyenChonVaiTroDeXem.setText("Đang hiển thị " + moHinhThanhVien.getRowCount() + " quyền của vai trò " + vaiTro.ten());
                } catch (Exception ex) {
                    lblNhanSuMaTranPhanQuyenChonVaiTroDeXem.setText("Lỗi tải ma trận quyền: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Gán tất cả checked
    private void chonNhanSuMaTranPhanQuyenToanBo(boolean checked) {
        for (int r = 0; r < moHinhThanhVien.getRowCount(); r++) {
            moHinhThanhVien.setValueAt(checked, r, 3);
        }
    }

    // Lưu permissions
    private void luuNhanSuMaTranPhanQuyen() {
        if (!(cmpNhanSuMaTranPhanQuyenVaiTro.getSelectedItem() instanceof RoleOption vaiTro)) return;
        if (tblNhanSuMaTranPhanQuyen.isEditing()) {
            tblNhanSuMaTranPhanQuyen.getCellEditor().stopCellEditing();
        }
        List<PermissionRow> cacDong = new ArrayList<>();
        for (int r = 0; r < moHinhThanhVien.getRowCount(); r++) {
            cacDong.add(new PermissionRow(
                    0,
                    vaiTro.id(),
                    String.valueOf(moHinhThanhVien.getValueAt(r, 0)),
                    String.valueOf(moHinhThanhVien.getValueAt(r, 1)),
                    String.valueOf(moHinhThanhVien.getValueAt(r, 2)),
                    Boolean.TRUE.equals(moHinhThanhVien.getValueAt(r, 3))
            ));
        }
        btnNhanSuMaTranPhanQuyenLuuPhanQuyen.setEnabled(false);
        lblNhanSuMaTranPhanQuyenChonVaiTroDeXem.setText("Đang lưu ma trận phân quyền...");
        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() {
                congDoc.luuDanhSachQuyenVaiTro(vaiTro.id(), cacDong, maNguoiThucHienThanhVien);
                vn.clinicmanagement.desktop.core.session.KiemToanHoTro.logAction(
                        vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.PERMISSION_MATRIX_UPDATED,
                        vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai.PERMISSION_MATRIX,
                        vaiTro.id());
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                btnNhanSuMaTranPhanQuyenLuuPhanQuyen.setEnabled(true);
                try {
                    get();
                    lblNhanSuMaTranPhanQuyenChonVaiTroDeXem.setText("Đã lưu phân quyền cho vai trò " + vaiTro.ten() + ".");
                } catch (Exception ex) {
                    lblNhanSuMaTranPhanQuyenChonVaiTroDeXem.setText("Lỗi lưu phân quyền: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Hiển thị hộp thoại
    public static void moNhanSuMaTranPhanQuyenHopThoai(Component parent, NhanSuReadPort readPort, int actorId) {
        Window chuSoHuu = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog hopThoai = new JDialog(chuSoHuu, TIEU_DE, Dialog.ModalityType.APPLICATION_MODAL);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        hopThoai.setContentPane(new MaTranPhanQuyenVaiTroBieuMau(readPort, actorId));
        hopThoai.setSize(760, 540);
        hopThoai.setLocationRelativeTo(chuSoHuu);
        hopThoai.setVisible(true);
    }
}
