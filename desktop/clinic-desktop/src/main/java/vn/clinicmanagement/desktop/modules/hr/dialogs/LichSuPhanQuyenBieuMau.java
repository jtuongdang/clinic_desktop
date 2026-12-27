package vn.clinicmanagement.desktop.modules.hr.dialogs;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import vn.clinicmanagement.application.hr.handler.QuyenVaiTroNhanSuHandler;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionHistory;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;

/** Lịch sử chi tiết được ghi từ phiên bản 59. */
final class LichSuPhanQuyenBieuMau extends JPanel {
    private final INhanSuRepository data;
    private final JComboBox<String> kind = new JComboBox<>(new String[]{"Ma trận vai trò", "Phân công nhân viên"});
    private final JButton search = new JButton("Tải lịch sử");
    private final JButton previous = new JButton("Trang trước");
    private final JButton next = new JButton("Trang sau");
    private final JLabel status = new JLabel("Lịch sử chi tiết bắt đầu từ phiên bản 59.");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Thời gian (UTC)", "Người thực hiện", "Mã đối tượng", "Lý do"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JTextArea details = new JTextArea();
    private List<PermissionHistory> rows = List.of();
    private int page;
    private String loadedType;

    LichSuPhanQuyenBieuMau(INhanSuRepository data) {
        super(new BorderLayout(8, 8));
        this.data = data;
        setBorder(BorderFactory.createEmptyBorder(12, 8, 8, 8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Loại thay đổi")); top.add(kind); top.add(search);
        add(top, BorderLayout.NORTH);
        table.setRowHeight(25);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setText("Chọn một dòng để xem trước và sau thay đổi.");
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(table), new JScrollPane(details));
        split.setResizeWeight(0.65);
        add(split, BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(e -> {
            int i = table.getSelectedRow();
            if (i >= 0 && i < rows.size()) {
                var r = rows.get(i);
                details.setText("Trước thay đổi\n" + r.before() + "\n\nSau thay đổi\n" + r.after());
                details.setCaretPosition(0);
            }
        });
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(status, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(previous); buttons.add(next); bottom.add(buttons, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
        previous.setEnabled(false); next.setEnabled(false);
        search.addActionListener(e -> {
            loadedType = kind.getSelectedIndex() == 0 ? "MA_TRAN" : "PHAN_CONG";
            load(0);
        });
        previous.addActionListener(e -> load(Math.max(0, page - 1)));
        next.addActionListener(e -> load(page + 1));
    }

    private void load(int target) {
        if (loadedType == null) return;
        String type = loadedType;
        kind.setEnabled(false); search.setEnabled(false); previous.setEnabled(false); next.setEnabled(false);
        boolean[] success = {false};
        PhanQuyenNhanSuGiaoDien.background(this,
                () -> PhanQuyenDesktop.gan(new QuyenVaiTroNhanSuHandler(data)).getLichSu(type, target),
                result -> {
                    success[0] = true;
                    page = target;
                    rows = result;
                    model.setRowCount(0);
                    details.setText("Chọn một dòng để xem trước và sau thay đổi.");
                    for (var r : rows) model.addRow(new Object[]{r.time(), r.actorName() + " (" + r.actorId() + ")",
                            r.targetId(), r.reason()});
                    status.setText("Trang " + (page + 1) + " · " + rows.size() + " dòng trong cơ sở");
                }, () -> {
                    kind.setEnabled(true); search.setEnabled(true);
                    previous.setEnabled(success[0] && page > 0);
                    next.setEnabled(success[0] && rows.size() == 100);
                });
    }
}
