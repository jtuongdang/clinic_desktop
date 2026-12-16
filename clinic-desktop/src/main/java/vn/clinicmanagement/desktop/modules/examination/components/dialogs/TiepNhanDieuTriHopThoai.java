package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.KhamBenhHangDoiConnection;
import vn.clinicmanagement.application.examination.TiepNhanDieuTriConnection.ChiDinh;
import vn.clinicmanagement.application.examination.TiepNhanDieuTriConnection.DaTiepNhan;
import vn.clinicmanagement.application.examination.TiepNhanDieuTriDichVu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class TiepNhanDieuTriHopThoai extends JDialog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private final TiepNhanDieuTriDichVu intake;
    private final KhamBenhHangDoiConnection queue;
    private final PhanQuyenNguCanh scope;
    private final Consumer<DaTiepNhan> openVisit;
    private final IntakeModel model = new IntakeModel();
    private final JTable table = new JTable(model);
    private final JComboBox<RoomChoice> rooms = new JComboBox<>();
    private final JButton refresh = new JButton("Làm mới");
    private final JButton receive = new JButton("Tiếp nhận");
    private final JLabel status = new JLabel(" ");
    private boolean busy;

    record RoomChoice(Integer id, String name) {
        @Override public String toString() { return name; }
    }

    private record Data(KetQua<List<ChiDinh>> result, List<RoomChoice> rooms) {}

    public TiepNhanDieuTriHopThoai(Window owner, TiepNhanDieuTriDichVu intake, KhamBenhHangDoiConnection queue,
            PhanQuyenNguCanh scope, Consumer<DaTiepNhan> openVisit) {
        super(owner, "Tiếp nhận điều trị", ModalityType.APPLICATION_MODAL);
        this.intake = intake;
        this.queue = queue;
        this.scope = scope;
        this.openVisit = openVisit;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1000, 500);
        setLocationRelativeTo(owner);
        var body = new JPanel(new BorderLayout(0, 8));
        body.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        var header = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        header.add(new JLabel("Phòng tiếp nhận"));
        rooms.setPrototypeDisplayValue(new RoomChoice(null, "Chưa phân phòng khám"));
        header.add(rooms);
        header.add(refresh);
        body.add(header, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(26);
        table.getColumnModel().getColumn(2).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(200);
        body.add(new JScrollPane(table), BorderLayout.CENTER);

        var footer = new JPanel(new BorderLayout(8, 0));
        footer.add(status, BorderLayout.CENTER);
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        var close = new JButton("Đóng");
        actions.add(receive);
        actions.add(close);
        footer.add(actions, BorderLayout.EAST);
        body.add(footer, BorderLayout.SOUTH);
        setContentPane(body);
        close.addActionListener(e -> dispose());
        refresh.addActionListener(e -> reload());
        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        receive.addActionListener(e -> receiveSelected());
        reload();
    }

    private void reload() {
        setBusy(true);
        status.setText("Đang tải chỉ định của khoa…");
        new SwingWorker<Data, Void>() {
            @Override protected Data doInBackground() {
                var result = intake.list(scope);
                var activeRooms = result.isSuccess() ? queue.getActiveClinicRooms(scope.facilityId(), scope.departmentId())
                        .stream().map(room -> new RoomChoice(room.getId(), room.getTenPhong())).toList() : List.<RoomChoice>of();
                return new Data(result, activeRooms);
            }

            @Override protected void done() {
                try {
                    if (!isCurrent()) return;
                    var data = get();
                    if (data.result().isFailure()) {
                        status.setText(message(data.result(), "Không thể tải chỉ định."));
                        model.replace(List.of());
                        return;
                    }
                    rooms.removeAllItems();
                    rooms.addItem(new RoomChoice(null, "Chưa phân phòng"));
                    data.rooms().forEach(rooms::addItem);
                    var rows = data.result().valueOrThrow();
                    model.replace(rows);
                    status.setText(rows.isEmpty() ? "Khoa hiện chưa có chỉ định tiếp nhận." : rows.size() + " chỉ định");
                } catch (Exception ex) {
                    status.setText("Không thể tải chỉ định. Vui lòng thử lại.");
                    model.replace(List.of());
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void receiveSelected() {
        var selected = selected();
        if (selected == null || busy || !isCurrent()) return;
        if (selected.destinationVisitId() != null) {
            if (selected.destinationVisitDate() != null)
                open(new DaTiepNhan(selected.destinationVisitId(), selected.destinationVisitDate()));
            return;
        }
        var room = (RoomChoice) rooms.getSelectedItem();
        String roomName = room == null ? "Chưa phân phòng" : room.name();
        String kind = treatmentLabel(selected.treatmentType());
        if (JOptionPane.showConfirmDialog(this, "Tiếp nhận " + kind.toLowerCase(java.util.Locale.ROOT)
                + " cho " + selected.patientName() + " (" + Objects.toString(selected.patientCode(), "") + ")?\n" + roomName,
                "Xác nhận tiếp nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION || !isCurrent()) return;
        setBusy(true);
        status.setText("Đang tiếp nhận…");
        new SwingWorker<KetQua<DaTiepNhan>, Void>() {
            @Override protected KetQua<DaTiepNhan> doInBackground() {
                return intake.accept(selected.sourceVisitId(), room != null ? room.id() : null, scope);
            }

            @Override protected void done() {
                try {
                    if (!isCurrent()) return;
                    var result = get();
                    if (result.isSuccess()) {
                        open(result.valueOrThrow());
                    } else {
                        status.setText(message(result, "Không thể tiếp nhận."));
                    }
                } catch (Exception ex) {
                    status.setText("Không thể xác nhận kết quả. Hãy làm mới danh sách.");
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void open(DaTiepNhan visit) {
        dispose();
        openVisit.accept(visit);
    }

    private boolean isCurrent() {
        if (scope.equals(KhamBenhPhienNguCanh.current())) return isDisplayable();
        dispose();
        return false;
    }

    private ChiDinh selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.rows.get(table.convertRowIndexToModel(row));
    }

    private void setBusy(boolean value) {
        busy = value;
        refresh.setEnabled(!value);
        updateActions();
    }

    private void updateActions() {
        var row = selected();
        boolean pending = row != null && row.destinationVisitId() == null;
        receive.setText(pending || row == null ? "Tiếp nhận" : "Mở lượt điều trị");
        receive.setEnabled(!busy && row != null && (pending || row.destinationVisitDate() != null));
        rooms.setEnabled(!busy && pending);
    }

    private static String message(KetQua<?> result, String fallback) {
        return result.getError().map(error -> error.message()).orElse(fallback);
    }

    private static String treatmentLabel(HinhThucDieuTri type) {
        return type == HinhThucDieuTri.NOI_TRU ? "Nội trú" : "Ngoại trú";
    }

    private static final class IntakeModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Giờ chỉ định", "Mã BN", "Người bệnh", "Khoa gửi",
                "Loại điều trị", "Chẩn đoán", "Lượt gửi", "Trạng thái"};
        private List<ChiDinh> rows = List.of();

        void replace(List<ChiDinh> newRows) {
            rows = newRows;
            fireTableDataChanged();
        }
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int col) { return COLUMNS[col]; }
        @Override public Object getValueAt(int row, int col) {
            var item = rows.get(row);
            return switch (col) {
                case 0 -> TIME.format(item.orderedAt());
                case 1 -> item.patientCode();
                case 2 -> item.patientName();
                case 3 -> item.sourceDepartment();
                case 4 -> treatmentLabel(item.treatmentType());
                case 5 -> item.diagnosis();
                case 6 -> "#" + item.sourceVisitId();
                case 7 -> item.destinationVisitId() == null ? "Chờ tiếp nhận" : "Đã nhận #" + item.destinationVisitId();
                default -> null;
            };
        }
    }
}
