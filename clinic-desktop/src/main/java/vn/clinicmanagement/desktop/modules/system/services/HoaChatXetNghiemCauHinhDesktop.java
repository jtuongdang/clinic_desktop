package vn.clinicmanagement.desktop.modules.system.services;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import vn.clinicmanagement.application.catalog.VatTuHaoPhiCauHinh;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

/** Hiển thị định mức hóa chất và vật tư hao phí của dịch vụ. */
final class HoaChatXetNghiemCauHinhDesktop extends JPanel {
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Mã", "Loại", "Hóa chất / vật tư", "Đơn vị", "Quy cách", "Lượng định mức"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel status = new JLabel("Đang tải định mức…");
    private final JButton configure = new JButton("Chọn hóa chất và vật tư");

    HoaChatXetNghiemCauHinhDesktop(Runnable openEditor) {
        super(new BorderLayout(0, 8));
        setName("labReagentConfiguration");
        setBackground(DichVuCauHinhGiaoDien.BACKGROUND);
        setBorder(new EmptyBorder(DichVuCauHinhGiaoDien.TAB_PADDING));
        status.setFont(UngDungPhongChu.BODY);
        DichVuCauHinhGiaoDien.styleButton(configure);
        var actions = new JPanel(new BorderLayout(8, 0));
        actions.setOpaque(false);
        var controls = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        controls.setOpaque(false);
        controls.add(configure);
        actions.add(status, BorderLayout.CENTER);
        actions.add(controls, BorderLayout.EAST);
        configure.addActionListener(event -> openEditor.run());
        add(actions, BorderLayout.NORTH);

        var table = new JTable(model);
        table.setName("labReagentRows");
        table.getAccessibleContext().setAccessibleName("Định mức hóa chất và vật tư xét nghiệm");
        table.setFont(UngDungPhongChu.BODY);
        table.getTableHeader().setFont(UngDungPhongChu.BODY_BOLD);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.getColumnModel().getColumn(1).setPreferredWidth(100);
        table.getColumnModel().getColumn(2).setPreferredWidth(250);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    // Hiển thị definition
    void showDefinition(String definition, String legacy) {
        model.setRowCount(0);
        try {
            var value = VatTuHaoPhiCauHinh.decode(definition);
            for (var line : value.lines()) {
                model.addRow(new Object[]{line.code(), line.typeLabel(), line.name(), line.unit(),
                        line.packing(), line.quantity().stripTrailingZeros()});
            }
            if (!value.lines().isEmpty()) {
                long chemicals=value.lines().stream().filter(line->"HOA_CHAT".equals(line.itemType())).count();
                long supplies=value.lines().size()-chemicals;
                status.setText(value.lines().size() + " dòng định mức · " + chemicals + " hóa chất · " + supplies + " vật tư · " + value.stage().title()
                        + (value.rounding() ? " · Làm tròn số lượng" : "")
                        + (value.stage() == VatTuHaoPhiCauHinh.Stage.RESULT ? "" : " · Chưa tự động ghi tiêu hao ở bước đã chọn"));
            } else {
                status.setText(definition.isBlank() && !legacy.isBlank()
                        ? "Có cấu hình cũ. Mở bộ chọn để cập nhật định mức."
                        : "Dịch vụ chưa có định mức hóa chất hoặc vật tư.");
            }
        } catch (IllegalArgumentException ex) {
            status.setText(ex.getMessage());
        }
    }

    // Gán cho phép sửa
    void setEditable(boolean editable) {
        configure.setEnabled(editable);
    }
}
