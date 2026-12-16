package vn.clinicmanagement.desktop.modules.reception;

import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonBangTheoDoiRepository;

import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.examination.components.dialogs.TransferPhongSelectHopThoai;
import vn.clinicmanagement.desktop.modules.print.examination.TransferPhieuPrintPreviewHopThoai;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.domain.facility.PhongKham;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Màn hình Danh Sách Đón Tiếp: tra cứu lượt tiếp đón theo ngày, phòng khám, trạng thái và từ khóa.
 */
public final class TiepDonDanhSachDesktop extends CoSoManHinhDesktop {

    private static final Color TOOLBAR_BG = new Color(235, 241, 247);
    private static final Color HEADER_BG = new Color(234, 239, 245);
    private static final Color GRID = new Color(221, 227, 234);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final JTextField txtFromDate = new JTextField(10);
    private final JTextField txtToDate = new JTextField(10);
    private final JComboBox<String> cboStatus = new JComboBox<>(new String[]{
            "Tất cả", "CHO_KHAM", "DANG_KHAM", "HOAN_THANH", "HUY"
    });
    private final JTextField txtSearch = new JTextField();
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTable table;
    private final List<Integer> rowVisitIds = new ArrayList<>();
    private final JLabel lblStatus = new JLabel("Đang tải danh sách đón tiếp...");

    public TiepDonDanhSachDesktop() {
        super("reception-list", "Danh Sách Đón Tiếp", "📋");
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        LocalDate today = LocalDate.now();
        txtFromDate.setText(today.minusDays(7).format(DATE_FMT));
        txtToDate.setText(today.format(DATE_FMT));

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setBackground(TOOLBAR_BG);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(8, 10, 8, 10)));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Từ ngày:"));
        filters.add(txtFromDate);
        filters.add(new JLabel("Đến ngày:"));
        filters.add(txtToDate);
        filters.add(new JLabel("Trạng thái:"));
        filters.add(cboStatus);

        JButton btnLoad = new JButton("Tải Dữ Liệu");
        btnLoad.setFont(UngDungPhongChu.BODY_BOLD);
        btnLoad.addActionListener(e -> loadDataAsync());
        filters.add(btnLoad);

        JButton btnTransfer = new JButton("Chuyển Phòng");
        btnTransfer.setFont(UngDungPhongChu.BODY);
        btnTransfer.addActionListener(e -> transferSelectedVisit());
        filters.add(btnTransfer);

        JLabel lblTitle = new JLabel("DANH SÁCH ĐÓN TIẾP", SwingConstants.RIGHT);
        lblTitle.setFont(UngDungPhongChu.SECTION);
        lblTitle.setForeground(new Color(139, 20, 20));
        toolbar.add(filters, BorderLayout.WEST);
        toolbar.add(lblTitle, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Color.WHITE);

        JPanel searchBar = new JPanel(new BorderLayout());
        searchBar.setBackground(new Color(255, 255, 204));
        searchBar.setBorder(new MatteBorder(0, 0, 1, 0, GRID));
        searchBar.setPreferredSize(new Dimension(0, 28));
        txtSearch.setFont(UngDungPhongChu.BODY);
        txtSearch.setBackground(new Color(255, 255, 204));
        txtSearch.setBorder(new EmptyBorder(0, 10, 0, 8));
        txtSearch.putClientProperty("JTextField.placeholderText", "Tìm theo Mã BN, Họ tên, SĐT, Phòng khám...");
        searchBar.add(txtSearch, BorderLayout.CENTER);
        center.add(searchBar, BorderLayout.NORTH);

        String[] cols = {"STT", "Thời Gian ĐK", "Mã Lượt", "Mã BN", "Họ Tên Bệnh Nhân", "SĐT", "Phòng Khám", "Trạng Thái", "Ưu Tiên", "Ghi Chú Tiếp Đón"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setFont(UngDungPhongChu.BODY);
        table.setRowHeight(26);
        table.setShowGrid(true);
        table.setGridColor(GRID);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(0, 142, 255));
        table.setSelectionForeground(Color.WHITE);
        JPopupMenu ctxMenu = new JPopupMenu();
        JMenuItem miTransfer = new JMenuItem("Chuyển sang phòng khám khác...");
        miTransfer.addActionListener(e -> transferSelectedVisit());
        ctxMenu.add(miTransfer);
        table.setComponentPopupMenu(ctxMenu);
        table.getTableHeader().setPreferredSize(new Dimension(0, 26));
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setFont(UngDungPhongChu.BODY_BOLD);
                setBackground(HEADER_BG);
                setForeground(new Color(35, 43, 53));
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 1, GRID), new EmptyBorder(0, 8, 0, 4)));
                return this;
            }
        });
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        cboStatus.addActionListener(e -> loadDataAsync());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        center.add(scroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(246, 248, 251));
        footer.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(4, 10, 4, 10)));
        lblStatus.setFont(UngDungPhongChu.SMALL);
        footer.add(lblStatus, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        loadDataAsync();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        loadDataAsync();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void applyFilter() {
        String text = txtSearch.getText();
        if (text == null || text.trim().isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text.trim())));
        }
    }

    // Tải dữ liệu bất đồng bộ
    private void loadDataAsync() {
        LocalDate fromDate;
        LocalDate toDate;
        try {
            fromDate = LocalDate.parse(txtFromDate.getText().trim(), DATE_FMT);
            toDate = LocalDate.parse(txtToDate.getText().trim(), DATE_FMT);
        } catch (Exception ex) {
            lblStatus.setText("Vui lòng nhập ngày đúng định dạng dd/MM/yyyy.");
            return;
        }
        final int facilityId = Math.max(1, NguoiDungPhien.getInstance().getFacilityId());
        final String statusFilter = Objects.toString(cboStatus.getSelectedItem(), "Tất cả");
        final LocalDateTime fromTs = fromDate.atStartOfDay();
        final LocalDateTime toTs = toDate.plusDays(1).atStartOfDay();
        lblStatus.setText("Đang tải dữ liệu...");

        new SwingWorker<List<Object[]>, Void>() {
            private final List<Integer> loadedIds = new ArrayList<>();

            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<Object[]> doInBackground() throws Exception {
                List<Object[]> rows = new ArrayList<>();
                for (var row : TiepDonBangTheoDoiRepository.loadVisits(
                        facilityId, fromTs, toTs, "Tất cả".equals(statusFilter) ? null : statusFilter)) {
                    loadedIds.add(row.id());
                    rows.add(new Object[]{row.queue(), row.receivedAt() == null ? "" : row.receivedAt().format(DT_FMT),
                            row.code(), row.patientCode(), row.patientName(), row.phone(), row.room(), row.status(),
                            row.priority() ? "Ưu tiên" : "", row.note()});
                }
                return rows;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<Object[]> rows = get();
                    model.setRowCount(0);
                    rowVisitIds.clear();
                    rowVisitIds.addAll(loadedIds);
                    for (Object[] r : rows) model.addRow(r);
                    lblStatus.setText("Tổng số lượt đón tiếp: " + rows.size());
                } catch (Exception ex) {
                    lblStatus.setText("Không tải được danh sách đón tiếp: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Chuyển đang chọn lượt khám
    private void transferSelectedVisit() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0 || GraphicsEnvironment.isHeadless()) return;
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= rowVisitIds.size()) return;
        int visitId = rowVisitIds.get(modelRow);
        String patCode = Objects.toString(model.getValueAt(modelRow, 3), "");
        String patName = Objects.toString(model.getValueAt(modelRow, 4), "");

        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.isValid()) {
            JOptionPane.showMessageDialog(this, "Phiên làm việc không hợp lệ.", "Chuyển Phòng Khám", JOptionPane.WARNING_MESSAGE);
            return;
        }
        var services = KhamBenhCompositionRoot.createDefault();
        List<PhongKham> activeRooms = services.examQueue().getActiveClinicRooms(auth.facilityId());
        if (activeRooms.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Không có phòng khám đang hoạt động trong cơ sở hiện tại.", "Chuyển Phòng Khám", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        PhongKham chosenRoom = TransferPhongSelectHopThoai.selectRoom(this, activeRooms);
        if (chosenRoom == null) return;

        Window owner = SwingUtilities.getWindowAncestor(this);
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() {
                var res = services.transferVisit().handle(new TransferLuotKhamCommand(
                        visitId,
                        chosenRoom.getId(),
                        TransferLyDoMa.CLINIC_LOAD_BALANCING,
                        "Chuyển phòng từ Danh Sách Đón Tiếp",
                        auth));
                if (res != null && res.isSuccess()) return null;
                return res == null ? "Không nhận được kết quả chuyển phòng."
                        : res.getError().map(err -> err.message()).orElse("Không thể chuyển phòng khám.");
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    String err = get();
                    if (err != null) {
                        JOptionPane.showMessageDialog(TiepDonDanhSachDesktop.this, err, "Không thể chuyển phòng khám", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    loadDataAsync();
                    new TransferPhieuPrintPreviewHopThoai(owner, patName, patCode, chosenRoom.getTenPhong()).setVisible(true);
                } catch (Exception ignored) {}
            }
        }.execute();
    }
}
