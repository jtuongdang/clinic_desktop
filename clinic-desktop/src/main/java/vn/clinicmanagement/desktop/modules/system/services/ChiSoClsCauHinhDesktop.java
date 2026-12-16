package vn.clinicmanagement.desktop.modules.system.services;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.JTextComponent;
import vn.clinicmanagement.application.catalog.DichVuCauHinh;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

/** Cấu hình chỉ số theo dịch vụ, lưu cùng phiên bản của form cha. */
final class ChiSoClsCauHinhDesktop extends JPanel {
    private final Map<String, JTextComponent> inputs = new LinkedHashMap<>();
    private final Map<String, JCheckBox> options = new LinkedHashMap<>();
    private final Map<String, EditableRows> grids = new LinkedHashMap<>();

    ChiSoClsCauHinhDesktop() {
        super(new BorderLayout());
        setName("labIndexConfiguration");
        setBackground(DichVuCauHinhGiaoDien.BACKGROUND);

        var topScroll = DichVuCauHinhGiaoDien.scrollPane(settings());
        topScroll.setMinimumSize(new Dimension(200, 180));
        topScroll.setPreferredSize(new Dimension(200, 450));

        var tabs = new JTabbedPane();
        tabs.setFont(UngDungPhongChu.BODY_BOLD);
        addGrid(tabs, "labReferenceRanges", "Khoảng tham chiếu", "Thêm khoảng", "Xóa khoảng",
                "Khoảng giá trị", "Tuổi", "Giới", "Mô tả", "Bất thường", "Thấp", "Cao",
                "Quá thấp", "Quá cao", "In", "In thay kết quả", "Ghi chú");
        addGrid(tabs, "labProcedures", "Quy trình xét nghiệm", "Thêm bước", "Xóa bước",
                "Tên bước", "Hướng dẫn", "Ghi chú");
        addGrid(tabs, "labFormulas", "Công thức", "Thêm công thức", "Xóa công thức",
                "Tên công thức", "Biểu thức", "Ghi chú");
        addGrid(tabs, "labReplacements", "Thay thế kết quả", "Thêm quy tắc", "Xóa quy tắc",
                "Kết quả gốc", "Nội dung thay thế", "Ghi chú");

        var bottom = new JPanel(new BorderLayout());
        bottom.setBackground(DichVuCauHinhGiaoDien.BACKGROUND);
        bottom.setBorder(new EmptyBorder(6, 14, 10, 14));
        bottom.setMinimumSize(new Dimension(200, 180));
        bottom.add(tabs, BorderLayout.CENTER);

        var split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topScroll, bottom);
        split.setBorder(null);
        split.setResizeWeight(0.0);
        split.setDividerLocation(450);
        split.setOneTouchExpandable(true);
        split.setContinuousLayout(true);
        add(split, BorderLayout.CENTER);
    }

    // Xử lý cài đặt
    private JPanel settings() {
        var settings = new DichVuCauHinhGiaoDien.ScrollableColumn();
        var metadata = section("Thông số xét nghiệm", 4);
        metadata.add(field("labUnit", "Đơn vị xét nghiệm"));
        metadata.add(field("labSpecimenType", "Loại bệnh phẩm"));
        metadata.add(field("labMethod", "Phương pháp xét nghiệm"));
        metadata.add(field("labAnalyzerGroup", "Nhóm máy xét nghiệm"));
        metadata.add(field("labMolecularGeneType", "Loại gen sinh học phân tử"));
        metadata.add(field("labManualResults", "Kết quả thủ công (phân cách bằng /)"));
        metadata.add(field("labPrintDecimals", "Số chữ số thập phân khi in"));
        metadata.add(field("labPrintIndent", "Số tab lùi phải khi in"));
        metadata.add(field("labBarcodePrefix", "Tiền tố barcode"));
        metadata.add(field("labHenNote", "Ghi chú HEN"));
        metadata.add(field("labTestMethod", "Phương pháp thử"));
        settings.addSection(metadata, 0, 0.0);

        var display = section("Nội dung cấu hình", 3);
        display.add(textArea("labNormalText", "Chỉ số xét nghiệm bình thường"));
        display.add(textArea("labFormulaText", "Công thức tính tự động"));
        display.add(textArea("labPrintResultText", "Nội dung in kết quả"));
        settings.addSection(display, 1, 0.0);

        var flags = section("Tùy chọn kết quả và in", 3);
        flags.add(check("labPrintBold", "In đậm tên xét nghiệm"));
        flags.add(check("labPrintItalic", "In nghiêng tên xét nghiệm"));
        flags.add(check("labIso", "ISO"));
        flags.add(check("labPrintTubeHen", "In ống HEN"));
        flags.add(check("labSkipTubeHen", "Không in ống HEN"));
        flags.add(check("labPrintSeparateHen", "In riêng HEN"));
        flags.add(check("labSkipEmptyPrint", "Bỏ in khi không có kết quả"));
        flags.add(check("labSkipResultStatusCheck", "Bỏ kiểm tra trạng thái có kết quả"));
        flags.add(check("labClearOnCancellation", "Xóa kết quả khi hủy kết quả"));
        settings.addSection(flags, 2, 0.0);
        settings.addBottomGlue(3);
        return settings;
    }

    // Tạo mục
    private static JPanel section(String title, int columns) {
        var panel = new JPanel(new GridLayout(0, columns, 10, 8));
        panel.setBackground(DichVuCauHinhGiaoDien.BACKGROUND);
        panel.setBorder(DichVuCauHinhGiaoDien.sectionBorder(title));
        return panel;
    }

    // Tạo ô nhập
    private JPanel field(String key, String label) {
        var field = new JTextField(10);
        DichVuCauHinhGiaoDien.styleTextField(field);
        return labeled(key, label, field, field);
    }

    // Xử lý chuỗi hiển thị area
    private JPanel textArea(String key, String label) {
        var area = new JTextArea(2, 15);
        DichVuCauHinhGiaoDien.styleTextArea(area);
        var scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(160, 58));
        return labeled(key, label, area, scroll);
    }

    // Xử lý labeled
    private JPanel labeled(String key, String label, JTextComponent input, JComponent editor) {
        input.setName(key);
        inputs.put(key, input);
        return DichVuCauHinhGiaoDien.labeled(label, input, editor);
    }

    // Kiểm tra
    private JCheckBox check(String key, String label) {
        var option = new JCheckBox(label);
        DichVuCauHinhGiaoDien.styleCheckBox(option);
        option.setName(key);
        options.put(key, option);
        return option;
    }

    // Thêm lưới
    private void addGrid(JTabbedPane tabs, String key, String title, String add, String remove, String... columns) {
        var grid = new EditableRows(key, title, add, remove, columns);
        grids.put(key, grid);
        tabs.addTab(title, grid);
    }

    // Tải dữ liệu giao diện
    void load(DichVuCauHinh value) {
        inputs.forEach((key, input) -> input.setText(value.value(key)));
        options.forEach((key, option) -> option.setSelected(Boolean.parseBoolean(value.value(key))));
        grids.forEach((key, grid) -> grid.load(value.value(key)));
    }

    // Sao chép các giá trị đến
    void copyValuesTo(Map<String, String> values) {
        inputs.forEach((key, input) -> {if(DichVuCauHinhHoTro.supports(key))putIfPresent(values, key, input.getText().strip());});
    }

    // Đưa vào nếu present
    private static void putIfPresent(Map<String, String> values, String key, String value) {
        if (value.isEmpty() && !values.containsKey(key)) return;
        values.put(key, value);
    }

    // Gán cho phép sửa
    void setEditable(boolean editable) {
        inputs.forEach((key,input) -> DichVuCauHinhHoTro.setEditable(input,key,editable));
        options.forEach((key,option) -> DichVuCauHinhHoTro.setEditable(option,key,editable));
        grids.values().forEach(grid -> grid.setEditable(false));
    }

    // Hoàn tất editing
    boolean finishEditing() {
        return grids.values().stream().allMatch(EditableRows::finishEditing);
    }

    private static final class EditableRows extends JPanel {
        private final DefaultTableModel model;
        private final JTable table;
        private final JButton add;
        private final JButton remove;

        private EditableRows(String key, String title, String addLabel, String removeLabel, String[] columns) {
            super(new BorderLayout(0, 6));
            setBackground(DichVuCauHinhGiaoDien.BACKGROUND);
            setBorder(new EmptyBorder(6, 0, 0, 0));
            model = new DefaultTableModel(columns, 0);
            table = new JTable(model);
            table.setName(key);
            table.getAccessibleContext().setAccessibleName(title);
            table.setFont(UngDungPhongChu.BODY);
            table.getTableHeader().setFont(UngDungPhongChu.BODY_BOLD);
            table.setRowHeight(28);
            table.setFillsViewportHeight(true);
            table.putClientProperty("terminateEditOnFocusLost", true);
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            if (columns.length > 8) {
                table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
                for (int column = 0; column < columns.length; column++) {
                    table.getColumnModel().getColumn(column).setPreferredWidth(column == 0 || column == 3
                            || column == columns.length - 1 ? 145 : 98);
                }
            }
            var scroll = new JScrollPane(table);
            scroll.setPreferredSize(new Dimension(0, 180));
            add(scroll, BorderLayout.CENTER);

            add = new JButton(addLabel);
            remove = new JButton(removeLabel);
            DichVuCauHinhGiaoDien.styleButton(add);
            DichVuCauHinhGiaoDien.styleButton(remove);
            remove.setEnabled(false);
            var actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
            actions.setOpaque(false);
            actions.add(add);
            actions.add(remove);
            add(actions, BorderLayout.SOUTH);
            add.addActionListener(event -> addRow());
            remove.addActionListener(event -> removeRow());
            table.getSelectionModel().addListSelectionListener(event -> updateRemove());
        }

        // Thêm dòng
        private void addRow() {
            if (!finishEditing()) return;
            model.addRow(new String[model.getColumnCount()]);
            int row = model.getRowCount() - 1;
            table.setRowSelectionInterval(row, row);
            table.scrollRectToVisible(table.getCellRect(row, 0, true));
            if (table.editCellAt(row, 0)) table.getEditorComponent().requestFocusInWindow();
        }

        // Xóa dòng
        private void removeRow() {
            if (!finishEditing()) return;
            int row = table.getSelectedRow();
            if (row >= 0) model.removeRow(table.convertRowIndexToModel(row));
        }

        // Gán cho phép sửa
        private void setEditable(boolean editable) {
            table.setEnabled(editable);
            table.setBackground(editable?java.awt.Color.WHITE:new java.awt.Color(225,228,232));
            add.setEnabled(editable);
            updateRemove();
        }

        // Cập nhật xóa
        private void updateRemove() {
            remove.setEnabled(table.isEnabled() && table.getSelectedRow() >= 0);
        }

        // Hoàn tất editing
        private boolean finishEditing() {
            return !table.isEditing() || table.getCellEditor().stopCellEditing();
        }

        // Encode individual cells so pasted line breaks, tabs and Vietnamese text round trip.
        private String encode() {
            List<String> rows = new ArrayList<>();
            var encoder = Base64.getEncoder();
            for (int row = 0; row < model.getRowCount(); row++) {
                var cells = new String[model.getColumnCount()];
                for (int column = 0; column < cells.length; column++) {
                    Object value = model.getValueAt(row, column);
                    String text = value == null ? "" : value.toString().strip();
                    cells[column] = encoder.encodeToString(text.getBytes(StandardCharsets.UTF_8));
                }
                if (Arrays.stream(cells).anyMatch(cell -> !cell.isEmpty())) rows.add(String.join("|", cells));
            }
            return String.join("\n", rows);
        }

        // Tải dữ liệu giao diện
        private void load(String encoded) {
            model.setRowCount(0);
            if (encoded.isEmpty()) return;
            var decoder = Base64.getDecoder();
            for (String row : encoded.split("\n")) {
                var cells = row.split("\\|", -1);
                if (cells.length != model.getColumnCount()) throw new IllegalArgumentException("Dữ liệu bảng chỉ số CLS không hợp lệ.");
                for (int column = 0; column < cells.length; column++) {
                    cells[column] = new String(decoder.decode(cells[column]), StandardCharsets.UTF_8);
                }
                model.addRow(cells);
            }
        }
    }
}
