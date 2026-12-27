package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.examination.handler.ThaoTacHangDoiKhamBenhHandler;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository.InpatientAdmissionRow;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class PhanGiuongNoiTruHopThoai extends JDialog {
    private static final DateTimeFormatter THOI_GIAN = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final IKhamBenhThaoTacHangDoiRepository congThaoTac;
    private final PhanQuyenNguCanh phamVi;
    private final boolean duocSua;
    private Integer maLuotChonMacDinh;

    private final InpatientBedTableModel moHinhBang = new InpatientBedTableModel();
    private final JTable tblDanhSach = new JTable(moHinhBang);
    private final JTextField txtTimKiem = new JTextField(24);
    private final JCheckBox chkChuaPhanGiuong = new JCheckBox("Chỉ hiện chưa phân giường");
    private final JButton btnLamMoi = new JButton("Làm mới");

    private final JLabel lblBenhNhanDangChon = new JLabel("Chưa chọn lượt nhập viện");
    private final JTextField txtBuong = new JTextField(18);
    private final JTextField txtGiuong = new JTextField(10);
    private final JTextField txtGhiChu = new JTextField(24);
    private final JButton btnLuuGiuong = new JButton("Phân / Cập nhật giường");
    private final JButton btnTraGiuong = new JButton("Trả giường");
    private final JLabel lblTrangThai = new JLabel(" ");

    private List<InpatientAdmissionRow> tatCaLuot = List.of();
    private boolean dangBan;

    public PhanGiuongNoiTruHopThoai(
            Window owner,
            IKhamBenhThaoTacHangDoiRepository queueActionsPort,
            PhanQuyenNguCanh scope,
            Integer initialVisitId) {
        super(owner, "Phân giường nội trú", ModalityType.APPLICATION_MODAL);
        this.congThaoTac = Objects.requireNonNull(queueActionsPort);
        this.phamVi = Objects.requireNonNull(scope);
        this.duocSua = PhanQuyenDesktop.duocPhep(scope, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA);
        this.maLuotChonMacDinh = initialVisitId;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1080, 560);
        setLocationRelativeTo(owner);

        var pnlChinh = new JPanel(new BorderLayout(0, 8));
        pnlChinh.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Thanh lọc & tìm kiếm phía trên
        var pnlTren = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlTren.add(new JLabel("Tìm kiếm:"));
        txtTimKiem.setToolTipText("Mã BN, họ tên, khoa, buồng/giường");
        pnlTren.add(txtTimKiem);
        pnlTren.add(chkChuaPhanGiuong);
        pnlTren.add(btnLamMoi);
        pnlChinh.add(pnlTren, BorderLayout.NORTH);

        // Bảng danh sách bệnh nhân nhập viện
        tblDanhSach.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblDanhSach.setAutoCreateRowSorter(true);
        tblDanhSach.setRowHeight(26);
        tblDanhSach.getColumnModel().getColumn(0).setPreferredWidth(65);
        tblDanhSach.getColumnModel().getColumn(1).setPreferredWidth(95);
        tblDanhSach.getColumnModel().getColumn(2).setPreferredWidth(160);
        tblDanhSach.getColumnModel().getColumn(3).setPreferredWidth(65);
        tblDanhSach.getColumnModel().getColumn(4).setPreferredWidth(130);
        tblDanhSach.getColumnModel().getColumn(5).setPreferredWidth(160);
        tblDanhSach.getColumnModel().getColumn(6).setPreferredWidth(230);
        tblDanhSach.getColumnModel().getColumn(7).setPreferredWidth(120);
        pnlChinh.add(new JScrollPane(tblDanhSach), BorderLayout.CENTER);

        // Khu vực nhập buồng / giường phía dưới
        var pnlDuoi = new JPanel(new BorderLayout(0, 8));
        var pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setBorder(BorderFactory.createTitledBorder("Thông tin phân giường"));
        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 6; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        lblBenhNhanDangChon.setFont(lblBenhNhanDangChon.getFont().deriveFont(Font.BOLD));
        pnlForm.add(lblBenhNhanDangChon, gbc);

        gbc.gridy = 1; gbc.gridwidth = 1; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        gbc.gridx = 0; pnlForm.add(new JLabel("Buồng bệnh (*):"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 0.35; pnlForm.add(txtBuong, gbc);

        gbc.gridx = 2; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; pnlForm.add(new JLabel("Mã giường (*):"), gbc);
        gbc.gridx = 3; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 0.2; pnlForm.add(txtGiuong, gbc);

        gbc.gridx = 4; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; pnlForm.add(new JLabel("Ghi chú:"), gbc);
        gbc.gridx = 5; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 0.45; pnlForm.add(txtGhiChu, gbc);

        pnlDuoi.add(pnlForm, BorderLayout.CENTER);

        var pnlChanTrang = new JPanel(new BorderLayout(8, 0));
        pnlChanTrang.add(lblTrangThai, BorderLayout.CENTER);
        var pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        var btnDong = new JButton("Đóng");
        pnlNut.add(btnTraGiuong);
        pnlNut.add(btnLuuGiuong);
        pnlNut.add(btnDong);
        pnlChanTrang.add(pnlNut, BorderLayout.EAST);
        pnlDuoi.add(pnlChanTrang, BorderLayout.SOUTH);

        pnlChinh.add(pnlDuoi, BorderLayout.SOUTH);
        setContentPane(pnlChinh);

        btnDong.addActionListener(e -> dispose());
        btnLamMoi.addActionListener(e -> taiDanhSach(layMaLuotDangChon()));
        btnLuuGiuong.addActionListener(e -> luuPhanGiuong());
        btnTraGiuong.addActionListener(e -> traGiuong());
        chkChuaPhanGiuong.addActionListener(e -> apDungBoLoc(layMaLuotDangChon()));
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { apDungBoLoc(layMaLuotDangChon()); }
            @Override public void removeUpdate(DocumentEvent e) { apDungBoLoc(layMaLuotDangChon()); }
            @Override public void changedUpdate(DocumentEvent e) { apDungBoLoc(layMaLuotDangChon()); }
        });
        tblDanhSach.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                dongBoFormTheoDongDangChon();
                capNhatTrangThaiNut();
            }
        });

        txtBuong.setEnabled(duocSua);
        txtGiuong.setEnabled(duocSua);
        txtGhiChu.setEnabled(duocSua);
        capNhatTrangThaiNut();
        taiDanhSach(maLuotChonMacDinh);
    }

    private void taiDanhSach(Integer visitIdCanChon) {
        setBusy(true);
        lblTrangThai.setText("Đang tải danh sách bệnh nhân nhập viện...");
        new SwingWorker<List<InpatientAdmissionRow>, Void>() {
            @Override
            protected List<InpatientAdmissionRow> doInBackground() {
                return PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(congThaoTac))
                        .getDanhSachLuotNhapVien(phamVi.idCoSo());
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    tatCaLuot = get();
                    apDungBoLoc(visitIdCanChon);
                    long daPhan = tatCaLuot.stream().filter(r -> !safe(r.phanCongGiuong()).isBlank()).count();
                    lblTrangThai.setText("Tổng " + tatCaLuot.size() + " lượt nội trú (" + daPhan + " đã phân giường).");
                } catch (Exception ex) {
                    tatCaLuot = List.of();
                    moHinhBang.setRows(List.of());
                    lblTrangThai.setText(rootMessage(ex, "Không thể tải danh sách nhập viện."));
                }
                capNhatTrangThaiNut();
            }
        }.execute();
    }

    private void apDungBoLoc(Integer visitIdCanChon) {
        String tuKhoa = txtTimKiem.getText().trim().toLowerCase(Locale.ROOT);
        boolean chiChuaPhan = chkChuaPhanGiuong.isSelected();
        List<InpatientAdmissionRow> ketQua = new ArrayList<>();
        for (InpatientAdmissionRow row : tatCaLuot) {
            if (chiChuaPhan && !safe(row.phanCongGiuong()).isBlank()) continue;
            if (!tuKhoa.isEmpty()) {
                String ghep = (safe(row.maLuotKham()) + " " + safe(row.maBenhNhan()) + " "
                        + safe(row.tenBenhNhan()) + " " + safe(row.tenKhoa()) + " "
                        + safe(row.phanCongGiuong())).toLowerCase(Locale.ROOT);
                if (!ghep.contains(tuKhoa)) continue;
            }
            ketQua.add(row);
        }
        moHinhBang.setRows(ketQua);
        if (visitIdCanChon != null) {
            for (int i = 0; i < ketQua.size(); i++) {
                if (ketQua.get(i).idLuotKham() == visitIdCanChon) {
                    int viewRow = tblDanhSach.convertRowIndexToView(i);
                    if (viewRow >= 0) {
                        tblDanhSach.setRowSelectionInterval(viewRow, viewRow);
                        tblDanhSach.scrollRectToVisible(tblDanhSach.getCellRect(viewRow, 0, true));
                    }
                    break;
                }
            }
        }
        dongBoFormTheoDongDangChon();
        capNhatTrangThaiNut();
    }

    private void luuPhanGiuong() {
        InpatientAdmissionRow row = layDongDangChon();
        if (row == null || !duocSua || dangBan) return;
        String buong = txtBuong.getText().trim();
        String giuong = txtGiuong.getText().trim();
        String ghiChu = txtGhiChu.getText().trim();
        if (buong.isEmpty() || giuong.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ Buồng bệnh và Mã giường.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true);
        lblTrangThai.setText("Đang lưu phân giường...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(congThaoTac))
                        .setGiuongNoiTru(row.idLuotKham(), phamVi.idCoSo(), buong, giuong, ghiChu, phamVi.idNhanVien());
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    lblTrangThai.setText("Đã phân giường cho " + safe(row.tenBenhNhan()) + ".");
                    taiDanhSach(row.idLuotKham());
                } catch (Exception ex) {
                    String msg = rootMessage(ex, "Không thể lưu phân giường.");
                    lblTrangThai.setText(msg);
                    JOptionPane.showMessageDialog(PhanGiuongNoiTruHopThoai.this, msg, "Lỗi phân giường", JOptionPane.ERROR_MESSAGE);
                    capNhatTrangThaiNut();
                }
            }
        }.execute();
    }

    private void traGiuong() {
        InpatientAdmissionRow row = layDongDangChon();
        if (row == null || !duocSua || dangBan || safe(row.phanCongGiuong()).isBlank()) return;
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Xác nhận trả giường hiện tại của bệnh nhân " + safe(row.tenBenhNhan()) + "?",
                "Xác nhận trả giường",
                JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        setBusy(true);
        lblTrangThai.setText("Đang thực hiện trả giường...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(congThaoTac))
                        .releaseGiuongNoiTru(row.idLuotKham(), phamVi.idCoSo(), phamVi.idNhanVien());
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    lblTrangThai.setText("Đã trả giường cho " + safe(row.tenBenhNhan()) + ".");
                    taiDanhSach(row.idLuotKham());
                } catch (Exception ex) {
                    String msg = rootMessage(ex, "Không thể trả giường.");
                    lblTrangThai.setText(msg);
                    JOptionPane.showMessageDialog(PhanGiuongNoiTruHopThoai.this, msg, "Lỗi trả giường", JOptionPane.ERROR_MESSAGE);
                    capNhatTrangThaiNut();
                }
            }
        }.execute();
    }

    private void dongBoFormTheoDongDangChon() {
        InpatientAdmissionRow row = layDongDangChon();
        if (row == null) {
            lblBenhNhanDangChon.setText("Chưa chọn lượt nhập viện");
            txtBuong.setText("");
            txtGiuong.setText("");
            txtGhiChu.setText("");
            return;
        }
        lblBenhNhanDangChon.setText("Lượt #" + safe(row.maLuotKham()) + " — " + safe(row.tenBenhNhan())
                + " (" + safe(row.maBenhNhan()) + ") · " + safe(row.tenKhoa()));
        String[] parts = parseBedAssignment(row.phanCongGiuong());
        txtBuong.setText(parts[0]);
        txtGiuong.setText(parts[1]);
        txtGhiChu.setText(parts[2]);
    }

    public static String[] parseBedAssignment(String raw) {
        if (raw == null || raw.isBlank()) return new String[]{"", "", ""};
        String text = raw.trim();
        String sep = " | Giường: ";
        int idx = text.indexOf(sep);
        if (!text.startsWith("Buồng: ") || idx < 7) {
            return new String[]{"", "", text};
        }
        String ward = text.substring(7, idx).trim();
        String rest = text.substring(idx + sep.length()).trim();
        String bed = rest;
        String note = "";
        int noteStart = rest.indexOf(" (");
        if (noteStart > 0 && rest.endsWith(")")) {
            bed = rest.substring(0, noteStart).trim();
            note = rest.substring(noteStart + 2, rest.length() - 1).trim();
        }
        return new String[]{ward, bed, note};
    }

    private InpatientAdmissionRow layDongDangChon() {
        int viewRow = tblDanhSach.getSelectedRow();
        if (viewRow < 0) return null;
        return moHinhBang.getRowAt(tblDanhSach.convertRowIndexToModel(viewRow));
    }

    private Integer layMaLuotDangChon() {
        InpatientAdmissionRow row = layDongDangChon();
        return row != null ? row.idLuotKham() : null;
    }

    private void setBusy(boolean busy) {
        dangBan = busy;
        setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        capNhatTrangThaiNut();
    }

    private void capNhatTrangThaiNut() {
        InpatientAdmissionRow row = layDongDangChon();
        boolean hasRow = row != null;
        boolean hasBed = hasRow && !safe(row.phanCongGiuong()).isBlank();
        btnLamMoi.setEnabled(!dangBan);
        btnLuuGiuong.setEnabled(!dangBan && duocSua && hasRow);
        btnTraGiuong.setEnabled(!dangBan && duocSua && hasBed);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String rootMessage(Throwable ex, String fallback) {
        Throwable cur = ex;
        while (cur.getCause() != null) cur = cur.getCause();
        return cur.getMessage() != null && !cur.getMessage().isBlank() ? cur.getMessage() : fallback;
    }

    private static final class InpatientBedTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "Mã lượt", "Mã BN", "Bệnh nhân", "Giới tính", "Khoa", "Hướng điều trị", "Buồng / Giường", "Ngày nhập viện"
        };
        private List<InpatientAdmissionRow> rows = List.of();

        void setRows(List<InpatientAdmissionRow> rows) {
            this.rows = rows == null ? List.of() : List.copyOf(rows);
            fireTableDataChanged();
        }

        InpatientAdmissionRow getRowAt(int index) {
            return index >= 0 && index < rows.size() ? rows.get(index) : null;
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int column) { return COLUMNS[column]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            InpatientAdmissionRow r = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> safe(r.maLuotKham());
                case 1 -> safe(r.maBenhNhan());
                case 2 -> safe(r.tenBenhNhan());
                case 3 -> "M".equalsIgnoreCase(r.gioiTinh()) ? "Nam" : "F".equalsIgnoreCase(r.gioiTinh()) ? "Nữ" : safe(r.gioiTinh());
                case 4 -> safe(r.tenKhoa());
                case 5 -> safe(r.huongDieuTri());
                case 6 -> safe(r.phanCongGiuong()).isBlank() ? "(Chưa phân giường)" : r.phanCongGiuong();
                case 7 -> r.thoiDiemNhapVien() != null ? r.thoiDiemNhapVien().format(THOI_GIAN) : "";
                default -> "";
            };
        }
    }
}
