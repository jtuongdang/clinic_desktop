package vn.clinicmanagement.desktop.modules.reception.components;

import vn.clinicmanagement.infrastructure.persistence.reception.LichHenTiepDonRepository;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDuLieu.LichHen;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Tab "Lịch Hẹn" tích hợp trong màn hình Đón Tiếp:
 * - Click chọn 1 dòng -> tự động điền thông tin bệnh nhân & lịch hẹn lên form phía trên.
 * - Chuột phải vào dòng -> mở menu thao tác (Sửa, Xác nhận, Tiếp đón ngay, Hủy lịch, Tạo mới F1).
 * - Khi đang ở tab này, bấm F2 Lưu sẽ tạo mới hoặc cập nhật trực tiếp vào dbo.LichHen.
 */
public final class TiepDonLichHenTabPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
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
    private long loadGeneration;
    private boolean actionPending;
    private Supplier<List<PhongKham>> checkInRooms = List::of;
    private Supplier<List<DanhMucDichVu>> checkInServices = List::of;

    private record RoomChoice(int id, int departmentId, String label) {
        @Override public String toString() { return label; }
    }

    private record ServiceChoice(int id, String label) {
        @Override public String toString() { return label; }
    }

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
            // Thực hiện nếu đủ điều kiện hiện bật lên
            private void maybeShowPopup(MouseEvent e) {
                if (e.isPopupTrigger()) {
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

    // Dựng ngữ cảnh menu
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

    // Tạo menu mục
    private static JMenuItem menuItem(String text, java.awt.event.ActionListener listener) {
        JMenuItem item = new JMenuItem(text);
        item.setFont(UngDungPhongChu.TIEP_DON);
        item.addActionListener(listener);
        return item;
    }

    // Gán khi chọn bộ lắng nghe sự kiện
    public void setOnSelectListener(Consumer<AppointmentDetail> listener) { this.onSelectListener = listener; }
    // Gán kiểm tra trong danh mục
    public void setCheckInCatalog(Supplier<List<PhongKham>> rooms, Supplier<List<DanhMucDichVu>> services) {
        checkInRooms = Objects.requireNonNull(rooms);
        checkInServices = Objects.requireNonNull(services);
    }

    // Gán khi checked trong hàm gọi lại
    public void setOnCheckedInCallback(Runnable callback) { this.onCheckedInCallback = callback; }
    // Gán khi mới requested hàm gọi lại
    public void setOnNewRequestedCallback(Runnable callback) { this.onNewRequestedCallback = callback; }
    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() { return model; }
    // Lấy bảng
    public JTable getTable() { return table; }
    // Lấy ngữ cảnh menu
    public JPopupMenu getContextMenu() { return contextMenu; }
    // Gán thông tin nội dung chữ
    public void setInfoText(String text) { lblInfo.setText(text); }
    // Thêm dòng dữ liệu cho xem trước
    public void addRowDataForPreview(AppointmentDetail detail, Object[] tableRow) {
        rowsData.add(detail);
        model.addRow(tableRow);
    }

    // Tạo nhãn
    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UngDungPhongChu.TIEP_DON);
        return l;
    }

    // Áp dụng tìm kiếm
    private void applySearch() {
        String kw = txtSearch.getText() == null ? "" : txtSearch.getText().trim();
        sorter.setRowFilter(kw.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(kw)));
    }

    // Xử lý đang chọn dòng
    private AppointmentDetail selectedRow() {
        int vr = table.getSelectedRow();
        if (vr < 0) return null;
        int mr = table.convertRowIndexToModel(vr);
        return mr >= 0 && mr < rowsData.size() ? rowsData.get(mr) : null;
    }

    // Tải lịch hẹn bất đồng bộ
    public void loadAppointmentsAsync() {
        long generation = ++loadGeneration;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) {
            rowsData.clear();
            model.setRowCount(0);
            lblInfo.setText("Phiên làm việc không hợp lệ.");
            return;
        }
        LocalDate from;
        LocalDate to;
        try {
            from = LocalDate.parse(txtFrom.getText().trim(), DATE_FMT);
            to = LocalDate.parse(txtTo.getText().trim(), DATE_FMT);
        } catch (DateTimeParseException ex) {
            lblInfo.setText("Nhập ngày hợp lệ theo dạng dd/MM/yyyy.");
            return;
        }
        if (to.isBefore(from)) {
            lblInfo.setText("Đến ngày không được trước từ ngày.");
            return;
        }
        String statusFilter = Objects.toString(cboStatus.getSelectedItem(), "Tất cả");
        lblInfo.setText("Đang tải...");

        new SwingWorker<List<Object[]>, Void>() {
            final List<AppointmentDetail> loaded = new ArrayList<>();
            @Override protected List<Object[]> doInBackground() throws Exception {
                List<Object[]> result = new ArrayList<>();
                int stt = 1;
                for (LichHen row : LichHenTiepDonRepository.load(from, to,
                        "Tất cả".equals(statusFilter) ? null : statusFilter, auth.facilityId())) {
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
                if (generation != loadGeneration || !auth.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    List<Object[]> rows = get();
                    rowsData.clear();
                    rowsData.addAll(loaded);
                    model.setRowCount(0);
                    for (Object[] r : rows) model.addRow(r);
                    lblInfo.setText(rows.size() + " lịch hẹn · Click chọn: nạp lên form · Chuột phải: thao tác");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    rowsData.clear();
                    model.setRowCount(0);
                    lblInfo.setText("Không tải được lịch hẹn. Hãy thử lại.");
                }
            }
        }.execute();
    }

    // Xác nhận đang chọn
    private void confirmSelected() {
        AppointmentDetail row = selectedRow();
        var auth = appointmentActor(row);
        if (auth == null) return;
        if (!"CHO_XAC_NHAN".equals(row.status())) {
            JOptionPane.showMessageDialog(this, "Chỉ xác nhận được lịch hẹn đang chờ xác nhận.");
            return;
        }
        runAppointmentAction(auth, "Không xác nhận được lịch hẹn", () -> {
            LichHenTiepDonRepository.confirm(row.id(), auth.facilityId(), auth.employeeId());
            return null;
        }, ignored -> {});
    }

    // Hủy đang chọn
    private void cancelSelected() {
        AppointmentDetail row = selectedRow();
        var auth = appointmentActor(row);
        if (auth == null || !canChange(row)) return;
        String note = JOptionPane.showInputDialog(this, "Nhập lý do hủy lịch hẹn #" + row.id() + ":",
                "Hủy Lịch Hẹn", JOptionPane.QUESTION_MESSAGE);
        if (note == null) return;
        if (note.isBlank()) {
            JOptionPane.showMessageDialog(this, "Lý do hủy lịch hẹn không được để trống.");
            return;
        }
        runAppointmentAction(auth, "Không hủy được lịch hẹn", () -> {
            LichHenTiepDonRepository.cancel(row.id(), auth.facilityId(), auth.employeeId(), note);
            return null;
        }, ignored -> {});
    }

    // Kiểm tra trong đang chọn
    private void checkInSelected() {
        AppointmentDetail row = selectedRow();
        var auth = appointmentActor(row);
        if (auth == null || !canChange(row)) return;
        RoomChoice[] rooms = checkInRooms.get().stream()
                .filter(room -> room.isHoatDong() && room.getId() != null && room.getId() > 0
                        && (row.deptId() == 0 || room.getMaKhoa() == row.deptId()))
                .map(room -> new RoomChoice(room.getId(), room.getMaKhoa(),
                        room.getTenPhong() + " (#" + room.getId() + ")"))
                .toArray(RoomChoice[]::new);
        ServiceChoice[] services = checkInServices.get().stream()
                .filter(service -> service.isHoatDong() && service.getId() != null && service.getId() > 0)
                .map(service -> new ServiceChoice(service.getId(),
                        service.getMaDichVu() + " - " + service.getTenDichVu()))
                .toArray(ServiceChoice[]::new);
        if (rooms.length == 0 || services.length == 0) {
            lblInfo.setText("Chưa có phòng hoặc dịch vụ khám phù hợp. Kiểm tra danh mục và làm mới.");
            return;
        }
        JComboBox<RoomChoice> roomInput = new JComboBox<>(rooms);
        JComboBox<ServiceChoice> serviceInput = new JComboBox<>(services);
        roomInput.setSelectedIndex(-1);
        serviceInput.setSelectedIndex(-1);
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel(row.fullName() + " · Lịch hẹn #" + row.id()));
        form.add(new JLabel("Phòng khám"));
        form.add(roomInput);
        form.add(new JLabel("Dịch vụ khám thu phí"));
        form.add(serviceInput);
        int answer = JOptionPane.showConfirmDialog(this, form, "Tiếp Đón Từ Lịch Hẹn", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) return;
        RoomChoice room = (RoomChoice) roomInput.getSelectedItem();
        ServiceChoice service = (ServiceChoice) serviceInput.getSelectedItem();
        if (room == null || service == null) {
            lblInfo.setText("Vui lòng chọn phòng khám và dịch vụ trước khi tiếp đón.");
            return;
        }

        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        runAppointmentAction(auth, "Không tiếp đón được từ lịch hẹn",
                () -> LichHenTiepDonRepository.checkIn(row.id(), row.patientId(), row.doctorId(),
                        auth.facilityId(), room.departmentId(), room.id(), service.id(), row.reason(), auth.employeeId(), today),
                receipt -> {
                    JOptionPane.showMessageDialog(this, "Đã tiếp đón vào hàng đợi (Lượt khám #"
                            + receipt.visitId() + ", STT " + receipt.queueNumber() + ").",
                            "Tiếp Đón Thành Công", JOptionPane.INFORMATION_MESSAGE);
                    if (onCheckedInCallback != null) onCheckedInCallback.run();
                });
    }

    // Xử lý lịch hẹn actor
    private PhanQuyenNguCanh appointmentActor(AppointmentDetail row) {
        if (row == null || actionPending) return null;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || row.facilityId() != auth.facilityId()
                || (!"RECEPTIONIST".equals(auth.roleCode()) && !"ADMIN".equals(auth.roleCode()))) {
            lblInfo.setText("Phiên hiện tại không có quyền thao tác lịch hẹn này.");
            return null;
        }
        return auth;
    }

    // Kiểm tra có được phép change
    private boolean canChange(AppointmentDetail row) {
        if ("CHO_XAC_NHAN".equals(row.status()) || "DA_XAC_NHAN".equals(row.status())) {
            return true;
        }
        JOptionPane.showMessageDialog(this, "Lịch hẹn không còn ở trạng thái chờ tiếp đón.");
        return false;
    }

    // Chạy lịch hẹn thao tác
    private <T> void runAppointmentAction(PhanQuyenNguCanh auth, String failureMessage,
                                          Callable<T> action, Consumer<T> onSuccess) {
        if (actionPending || !auth.equals(KhamBenhPhienNguCanh.current())) return;
        actionPending = true;
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return action.call();
            }

            @Override protected void done() {
                try {
                    if (!auth.equals(KhamBenhPhienNguCanh.current())) return;
                    onSuccess.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    String detail = ex.getCause() instanceof IllegalStateException ? ex.getCause().getMessage()
                            : "Kiểm tra kết nối rồi thử lại.";
                    JOptionPane.showMessageDialog(TiepDonLichHenTabPanel.this, detail, failureMessage,
                            JOptionPane.ERROR_MESSAGE);
                } finally {
                    actionPending = false;
                    if (auth.equals(KhamBenhPhienNguCanh.current())) loadAppointmentsAsync();
                }
            }
        }.execute();
    }
}
