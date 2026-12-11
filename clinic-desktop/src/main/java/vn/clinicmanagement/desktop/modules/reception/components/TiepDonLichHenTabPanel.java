package vn.clinicmanagement.desktop.modules.reception.components;

import vn.clinicmanagement.infrastructure.persistence.reception.LichHenTiepDonRepository;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDuLieu.LichHen;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Tab "Lịch Hẹn" tích hợp trong màn hình Đón Tiếp:
 * - Click chọn 1 dòng -> tự động điền thông tin bệnh nhân & lịch hẹn lên form phía trên.
 * - Chuột phải vào dòng -> mở menu thao tác (Sửa, Xác nhận, Tiếp đón ngay, Hủy lịch, Tạo mới F1).
 * - Khi đang ở tab này, bấm F2 Lưu sẽ tạo mới hoặc cập nhật trực tiếp vào dbo.LichHen.
 */
public final class TiepDonLichHenTabPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    public record AppointmentDetail(
            int id, int patientId, String patientCode, String fullName, LocalDate dob,
            String gender, String phone, String cccd, String address,
            int doctorId, int facilityId, int deptId, LocalDateTime startAt,
            String source, String status, String reason
    ) {}

    private final JTextField txtFrom = new JTextField(8);
    private final JTextField txtTo = new JTextField(8);
    private final JComboBox<String> cboStatus = new JComboBox<>(new String[]{
            "Tất cả", "CHO_XAC_NHAN", "DA_XAC_NHAN", "HOAN_THANH", "DA_HUY"
    });
    private final JTextField txtSearch = new JTextField(20);
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTable table;
    private final JPopupMenu contextMenu = new JPopupMenu();
    private final JLabel lblInfo = new JLabel("Click dòng để nạp lên form · Chuột phải để thao tác");
    private final List<AppointmentDetail> rowsData = new ArrayList<>();

    private Consumer<AppointmentDetail> onSelectListener;
    private Runnable onCheckedInCallback;
    private Runnable onNewRequestedCallback;

    public TiepDonLichHenTabPanel() {
        super(new BorderLayout());
        setBackground(Color.WHITE);

        LocalDate today = LocalDate.now();
        txtFrom.setText(today.minusDays(7).format(DATE_FMT));
        txtTo.setText(today.plusDays(14).format(DATE_FMT));

        JPanel bar = new JPanel(new BorderLayout(6, 0));
        bar.setBackground(new Color(242, 246, 251));
        bar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(210, 220, 232)),
                new EmptyBorder(3, 6, 3, 6)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        left.setOpaque(false);
        for (JComponent c : new JComponent[]{txtFrom, txtTo, cboStatus, txtSearch}) c.setFont(UngDungPhongChu.TIEP_DON);
        txtSearch.setBackground(new Color(255, 255, 204));
        txtSearch.putClientProperty("JTextField.placeholderText", "Tìm Mã BN, Tên, SĐT, Bác sĩ...");

        left.add(label("Từ:")); left.add(txtFrom);
        left.add(label("Đến:")); left.add(txtTo);
        left.add(label("Trạng thái:")); left.add(cboStatus);
        left.add(txtSearch);

        txtFrom.addActionListener(e -> loadAppointmentsAsync());
        txtTo.addActionListener(e -> loadAppointmentsAsync());
        cboStatus.addActionListener(e -> loadAppointmentsAsync());

        lblInfo.setFont(UngDungPhongChu.TIEP_DON);
        lblInfo.setForeground(new Color(45, 75, 115));
        bar.add(left, BorderLayout.WEST);
        bar.add(lblInfo, BorderLayout.EAST);
        add(bar, BorderLayout.NORTH);

        String[] cols = {"STT", "Thời Gian Hẹn", "Mã BN", "Họ Và Tên", "SĐT", "Bác Sĩ Hẹn", "Nguồn", "Trạng Thái", "Lý Do / Ghi Chú"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(21);
        table.setFont(UngDungPhongChu.TIEP_DON);
        table.setShowGrid(true);
        table.setGridColor(new Color(230, 230, 230));
        table.setSelectionBackground(new Color(210, 232, 252));
        table.setSelectionForeground(Color.BLACK);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(100, 22));
        header.setFont(UngDungPhongChu.TIEP_DON);
        header.setBackground(Color.WHITE);
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setFont(UngDungPhongChu.TIEP_DON);
                setBackground(new Color(244, 248, 252));
                setHorizontalAlignment(c == 0 || c == 7 ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(new MatteBorder(0, 0, 1, 1, new Color(220, 226, 234)));
                return this;
            }
        });
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, false, r, c);
                setFont(UngDungPhongChu.TIEP_DON);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                setHorizontalAlignment(c == 0 || c == 7 ? SwingConstants.CENTER : SwingConstants.LEFT);
                if (!s) {
                    setBackground(r % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    String val = Objects.toString(v, "");
                    if (c == 7 && "DA_HUY".equals(val)) setForeground(new Color(180, 35, 25));
                    else if (c == 7 && "HOAN_THANH".equals(val)) setForeground(new Color(18, 115, 58));
                    else if (c == 7 && "DA_XAC_NHAN".equals(val)) setForeground(new Color(20, 90, 180));
                    else setForeground(new Color(25, 30, 40));
                }
                return this;
            }
        });

        int[] widths = {38, 115, 95, 155, 92, 135, 78, 100, 290};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applySearch(); }
            @Override public void removeUpdate(DocumentEvent e) { applySearch(); }
            @Override public void changedUpdate(DocumentEvent e) { applySearch(); }
        });

        // Click chọn dòng -> tự động nạp dữ liệu lên form phía trên
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            AppointmentDetail detail = selectedRow();
            if (detail != null && onSelectListener != null) {
                onSelectListener.accept(detail);
            }
        });

        // Menu chuột phải trực tiếp trên từng dòng lịch hẹn
        buildContextMenu();
        table.addMouseListener(new MouseAdapter() {
            private void maybeShowPopup(MouseEvent e) {
                if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
                    int row = table.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        table.setRowSelectionInterval(row, row);
                        contextMenu.show(table, e.getX(), e.getY());
                    }
                }
            }
            @Override public void mousePressed(MouseEvent e) { maybeShowPopup(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShowPopup(e); }
        });

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder());
        add(sp, BorderLayout.CENTER);
    }

    private void buildContextMenu() {
        JMenuItem miEdit = menuItem("Sửa lịch hẹn (Nạp lên form)", e -> {
            AppointmentDetail d = selectedRow();
            if (d != null && onSelectListener != null) onSelectListener.accept(d);
        });
        JMenuItem miConfirm = menuItem("Xác nhận lịch hẹn", e -> confirmSelected());
        JMenuItem miCheckIn = menuItem("Tiếp đón ngay (Tạo lượt khám)", e -> checkInSelected());
        JMenuItem miCancel = menuItem("Hủy lịch hẹn...", e -> cancelSelected());
        miCancel.setForeground(new Color(180, 35, 25));
        JMenuItem miNew = menuItem("Tạo lịch hẹn mới (F1)", e -> {
            table.clearSelection();
            if (onNewRequestedCallback != null) onNewRequestedCallback.run();
        });

        contextMenu.add(miEdit);
        contextMenu.add(miConfirm);
        contextMenu.add(miCheckIn);
        contextMenu.add(miCancel);
        contextMenu.addSeparator();
        contextMenu.add(miNew);
    }

    private static JMenuItem menuItem(String text, java.awt.event.ActionListener listener) {
        JMenuItem item = new JMenuItem(text);
        item.setFont(UngDungPhongChu.TIEP_DON);
        item.addActionListener(listener);
        return item;
    }

    public void setOnSelectListener(Consumer<AppointmentDetail> listener) { this.onSelectListener = listener; }
    public void setOnCheckedInCallback(Runnable callback) { this.onCheckedInCallback = callback; }
    public void setOnNewRequestedCallback(Runnable callback) { this.onNewRequestedCallback = callback; }
    public DefaultTableModel getTableModel() { return model; }
    public JTable getTable() { return table; }
    public JPopupMenu getContextMenu() { return contextMenu; }
    public void setInfoText(String text) { lblInfo.setText(text); }
    public void addRowDataForPreview(AppointmentDetail detail, Object[] tableRow) {
        rowsData.add(detail);
        model.addRow(tableRow);
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UngDungPhongChu.TIEP_DON);
        return l;
    }

    private void applySearch() {
        String kw = txtSearch.getText() == null ? "" : txtSearch.getText().trim();
        sorter.setRowFilter(kw.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(kw)));
    }

    private AppointmentDetail selectedRow() {
        int vr = table.getSelectedRow();
        if (vr < 0) return null;
        int mr = table.convertRowIndexToModel(vr);
        return mr >= 0 && mr < rowsData.size() ? rowsData.get(mr) : null;
    }

    public void loadAppointmentsAsync() {
        LocalDate from, to;
        try {
            from = LocalDate.parse(txtFrom.getText().trim(), DATE_FMT);
            to = LocalDate.parse(txtTo.getText().trim(), DATE_FMT);
        } catch (Exception ex) {
            return;
        }
        String statusFilter = Objects.toString(cboStatus.getSelectedItem(), "Tất cả");
        lblInfo.setText("Đang tải...");

        new SwingWorker<List<Object[]>, Void>() {
            final List<AppointmentDetail> loaded = new ArrayList<>();
            @Override protected List<Object[]> doInBackground() throws Exception {
                List<Object[]> result = new ArrayList<>();
                int stt = 1;
                for (LichHen row : LichHenTiepDonRepository.load(from, to, "Tất cả".equals(statusFilter) ? null : statusFilter)) {
                    String noteDisplay = row.cancellationNote().isBlank()
                            ? row.reason() : row.reason() + " [Hủy: " + row.cancellationNote() + "]";
                    loaded.add(new AppointmentDetail(
                            row.id(), row.patientId(), row.patientCode(), row.fullName(), row.dob(), row.genderCode(),
                            row.phone(), row.cccd(), row.address(), row.doctorId(), row.facilityId(), row.deptId(),
                            row.startAt(), row.source(), row.status(), row.reason()));
                    result.add(new Object[]{stt++, row.startAt() != null ? row.startAt().format(DT_FMT) : "",
                            row.patientCode(), row.fullName(), row.phone(), row.doctorName(), row.source(),
                            row.status(), noteDisplay});
                }
                return result;
            }
            @Override protected void done() {
                try {
                    List<Object[]> rows = get();
                    rowsData.clear();
                    rowsData.addAll(loaded);
                    model.setRowCount(0);
                    for (Object[] r : rows) model.addRow(r);
                    lblInfo.setText(rows.size() + " lịch hẹn · Click chọn: nạp lên form · Chuột phải: thao tác");
                } catch (Exception ex) {
                    lblInfo.setText("Chưa kết nối CSDL lịch hẹn");
                }
            }
        }.execute();
    }

    private void confirmSelected() {
        AppointmentDetail row = selectedRow();
        if (row == null) return;
        if (!"CHO_XAC_NHAN".equals(row.status())) {
            JOptionPane.showMessageDialog(this, "Chỉ xác nhận được lịch hẹn đang ở trạng thái CHO_XAC_NHAN.");
            return;
        }
        try {
            LichHenTiepDonRepository.confirm(row.id());
            loadAppointmentsAsync();
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }

    private void cancelSelected() {
        AppointmentDetail row = selectedRow();
        if (row == null) return;
        if ("HOAN_THANH".equals(row.status()) || "DA_HUY".equals(row.status())) {
            JOptionPane.showMessageDialog(this, "Lịch hẹn đã hoàn thành hoặc đã hủy trước đó.");
            return;
        }
        String note = JOptionPane.showInputDialog(this, "Nhập lý do hủy lịch hẹn #" + row.id() + ":", "Hủy Lịch Hẹn", JOptionPane.QUESTION_MESSAGE);
        if (note == null) return;
        try {
            LichHenTiepDonRepository.cancel(row.id(), note.trim());
            loadAppointmentsAsync();
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }

    private void checkInSelected() {
        AppointmentDetail row = selectedRow();
        if (row == null) return;
        if ("HOAN_THANH".equals(row.status()) || "DA_HUY".equals(row.status())) {
            JOptionPane.showMessageDialog(this, "Lịch hẹn này không thể tiếp đón (trạng thái: " + row.status() + ").");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Tiếp đón ngay bệnh nhân \"" + row.fullName() + "\" từ lịch hẹn #" + row.id() + "?", "Tiếp Đón Từ Lịch Hẹn", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
            return;

        var auth = KhamBenhPhienNguCanh.current();
        int empId = auth != null ? auth.employeeId() : 1;
        LocalDate today = LocalDate.now();
        try {
            var result = LichHenTiepDonRepository.checkIn(row.id(), row.patientId(), row.doctorId(),
                    row.facilityId(), row.deptId(), row.reason(), empId, today);
            int visitId = result.visitId();
            int nextQueue = result.queueNumber();
            JOptionPane.showMessageDialog(this, "Đã tiếp đón thành công vào hàng đợi (Lượt khám #" + visitId + ", STT " + nextQueue + ").", "Tiếp Đón Thành Công", JOptionPane.INFORMATION_MESSAGE);
            loadAppointmentsAsync();
            if (onCheckedInCallback != null) onCheckedInCallback.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không tiếp đón được từ lịch hẹn: " + ex.getMessage(), "Lỗi tiếp đón", JOptionPane.ERROR_MESSAGE);
        }
    }
}
