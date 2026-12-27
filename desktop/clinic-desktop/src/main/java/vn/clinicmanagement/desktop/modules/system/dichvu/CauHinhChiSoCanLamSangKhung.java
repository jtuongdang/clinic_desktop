package vn.clinicmanagement.desktop.modules.system.dichvu;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;
import vn.clinicmanagement.desktop.modules.system.dichvu.DieuKhienTruongCauHinhDichVu;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;
import vn.clinicmanagement.desktop.modules.system.dichvu.DieuKhienTruongCauHinhDichVu;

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
import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

/** Cấu hình chỉ số theo dịch vụ, lưu cùng phiên bản của form cha. */
final class CauHinhChiSoCanLamSangKhung extends JPanel {
    private final Map<String, JTextComponent> cacDauVaoThanhVien = new LinkedHashMap<>();
    private final Map<String, JCheckBox> tuyChonThanhVien = new LinkedHashMap<>();
    private final Map<String, EditableRows> cacLuoi = new LinkedHashMap<>();

    CauHinhChiSoCanLamSangKhung() {
        super(new BorderLayout());
        setName("labIndexConfiguration");
        setBackground(DichVuCauHinhGiaoDien.NEN);

        var scrHeThongCauHinhChiSoTrenKhungCuon = DichVuCauHinhGiaoDien.scrollPane(settings());
        scrHeThongCauHinhChiSoTrenKhungCuon.setMinimumSize(new Dimension(200, 180));
        scrHeThongCauHinhChiSoTrenKhungCuon.setPreferredSize(new Dimension(200, 450));

        var tabHeThongCauHinhChiSoThe = new JTabbedPane();
        tabHeThongCauHinhChiSoThe.setFont(UngDungPhongChu.THAN_DAM);
        addGrid(tabHeThongCauHinhChiSoThe, "labReferenceRanges", "Khoảng tham chiếu", "Thêm khoảng", "Xóa khoảng",
                "Khoảng giá trị", "Tuổi", "Giới", "Mô tả", "Bất thường", "Thấp", "Cao",
                "Quá thấp", "Quá cao", "In", "In thay kết quả", "Ghi chú");
        addGrid(tabHeThongCauHinhChiSoThe, "labProcedures", "Quy trình xét nghiệm", "Thêm bước", "Xóa bước",
                "Tên bước", "Hướng dẫn", "Ghi chú");
        addGrid(tabHeThongCauHinhChiSoThe, "labFormulas", "Công thức", "Thêm công thức", "Xóa công thức",
                "Tên công thức", "Biểu thức", "Ghi chú");
        addGrid(tabHeThongCauHinhChiSoThe, "labReplacements", "Thay thế kết quả", "Thêm quy tắc", "Xóa quy tắc",
                "Kết quả gốc", "Nội dung thay thế", "Ghi chú");

        var pnlHeThongCauHinhChiSoDuoi = new JPanel(new BorderLayout());
        pnlHeThongCauHinhChiSoDuoi.setBackground(DichVuCauHinhGiaoDien.NEN);
        pnlHeThongCauHinhChiSoDuoi.setBorder(new EmptyBorder(6, 14, 10, 14));
        pnlHeThongCauHinhChiSoDuoi.setMinimumSize(new Dimension(200, 180));
        pnlHeThongCauHinhChiSoDuoi.add(tabHeThongCauHinhChiSoThe, BorderLayout.CENTER);

        var splHeThongCauHinhChiSoTach = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scrHeThongCauHinhChiSoTrenKhungCuon, pnlHeThongCauHinhChiSoDuoi);
        splHeThongCauHinhChiSoTach.setBorder(null);
        splHeThongCauHinhChiSoTach.setResizeWeight(0.0);
        splHeThongCauHinhChiSoTach.setDividerLocation(450);
        splHeThongCauHinhChiSoTach.setOneTouchExpandable(true);
        splHeThongCauHinhChiSoTach.setContinuousLayout(true);
        add(splHeThongCauHinhChiSoTach, BorderLayout.CENTER);
    }

    // Xử lý cài đặt
    private JPanel settings() {
        var cmpHeThongCauHinhChiSoCaiDat = new DichVuCauHinhGiaoDien.ScrollableColumn();
        var pnlHeThongCauHinhChiSoSieuDuLieu = section("Thông số xét nghiệm", 4);
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labUnit", "Đơn vị xét nghiệm"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labSpecimenType", "Loại bệnh phẩm"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labMethod", "Phương pháp xét nghiệm"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labAnalyzerGroup", "Nhóm máy xét nghiệm"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labMolecularGeneType", "Loại gen sinh học phân tử"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labManualResults", "Kết quả thủ công (phân cách bằng /)"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labPrintDecimals", "Số chữ số thập phân khi in"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labPrintIndent", "Số tab lùi phải khi in"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labBarcodePrefix", "Tiền tố barcode"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labHenNote", "Ghi chú HEN"));
        pnlHeThongCauHinhChiSoSieuDuLieu.add(field("labTestMethod", "Phương pháp thử"));
        cmpHeThongCauHinhChiSoCaiDat.addSection(pnlHeThongCauHinhChiSoSieuDuLieu, 0, 0.0);

        var pnlHeThongCauHinhChiSoHienThi = section("Nội dung cấu hình", 3);
        pnlHeThongCauHinhChiSoHienThi.add(textArea("labNormalText", "Chỉ số xét nghiệm bình thường"));
        pnlHeThongCauHinhChiSoHienThi.add(textArea("labFormulaText", "Công thức tính tự động"));
        pnlHeThongCauHinhChiSoHienThi.add(textArea("labPrintResultText", "Nội dung in kết quả"));
        cmpHeThongCauHinhChiSoCaiDat.addSection(pnlHeThongCauHinhChiSoHienThi, 1, 0.0);

        var pnlHeThongCauHinhChiSoCo = section("Tùy chọn kết quả và in", 3);
        pnlHeThongCauHinhChiSoCo.add(check("labPrintBold", "In đậm tên xét nghiệm"));
        pnlHeThongCauHinhChiSoCo.add(check("labPrintItalic", "In nghiêng tên xét nghiệm"));
        pnlHeThongCauHinhChiSoCo.add(check("labIso", "ISO"));
        pnlHeThongCauHinhChiSoCo.add(check("labPrintTubeHen", "In ống HEN"));
        pnlHeThongCauHinhChiSoCo.add(check("labSkipTubeHen", "Không in ống HEN"));
        pnlHeThongCauHinhChiSoCo.add(check("labPrintSeparateHen", "In riêng HEN"));
        pnlHeThongCauHinhChiSoCo.add(check("labSkipEmptyPrint", "Bỏ in khi không có kết quả"));
        pnlHeThongCauHinhChiSoCo.add(check("labSkipResultStatusCheck", "Bỏ kiểm tra trạng thái có kết quả"));
        pnlHeThongCauHinhChiSoCo.add(check("labClearOnCancellation", "Xóa kết quả khi hủy kết quả"));
        cmpHeThongCauHinhChiSoCaiDat.addSection(pnlHeThongCauHinhChiSoCo, 2, 0.0);
        cmpHeThongCauHinhChiSoCaiDat.addBottomGlue(3);
        return cmpHeThongCauHinhChiSoCaiDat;
    }

    // Tạo mục
    private static JPanel section(String title, int columns) {
        var pnlHeThongCauHinhChiSoNoiDung = new JPanel(new GridLayout(0, columns, 10, 8));
        pnlHeThongCauHinhChiSoNoiDung.setBackground(DichVuCauHinhGiaoDien.NEN);
        pnlHeThongCauHinhChiSoNoiDung.setBorder(DichVuCauHinhGiaoDien.sectionBorder(title));
        return pnlHeThongCauHinhChiSoNoiDung;
    }

    // Tạo ô nhập
    private JPanel field(String key, String label) {
        var txtHeThongCauHinhChiSoTruong = new JTextField(10);
        DichVuCauHinhGiaoDien.styleTextField(txtHeThongCauHinhChiSoTruong);
        return labeled(key, label, txtHeThongCauHinhChiSoTruong, txtHeThongCauHinhChiSoTruong);
    }

    // Xử lý chuỗi hiển thị area
    private JPanel textArea(String key, String label) {
        var txaHeThongCauHinhChiSoVung = new JTextArea(2, 15);
        DichVuCauHinhGiaoDien.styleTextArea(txaHeThongCauHinhChiSoVung);
        var scrHeThongCauHinhChiSoCuon2 = new JScrollPane(txaHeThongCauHinhChiSoVung);
        scrHeThongCauHinhChiSoCuon2.setPreferredSize(new Dimension(160, 58));
        return labeled(key, label, txaHeThongCauHinhChiSoVung, scrHeThongCauHinhChiSoCuon2);
    }

    // Xử lý labeled
    private JPanel labeled(String key, String label, JTextComponent txtHeThongCauHinhChiSoNhapLieu4, JComponent cmpHeThongCauHinhChiSoEditor) {
        txtHeThongCauHinhChiSoNhapLieu4.setName(key);
        cacDauVaoThanhVien.put(key, txtHeThongCauHinhChiSoNhapLieu4);
        return DichVuCauHinhGiaoDien.labeled(label, txtHeThongCauHinhChiSoNhapLieu4, cmpHeThongCauHinhChiSoEditor);
    }

    // Kiểm tra
    private JCheckBox check(String key, String label) {
        var chkHeThongCauHinhChiSoTuyChon2 = new JCheckBox(label);
        DichVuCauHinhGiaoDien.styleCheckBox(chkHeThongCauHinhChiSoTuyChon2);
        chkHeThongCauHinhChiSoTuyChon2.setName(key);
        tuyChonThanhVien.put(key, chkHeThongCauHinhChiSoTuyChon2);
        return chkHeThongCauHinhChiSoTuyChon2;
    }

    // Thêm lưới
    private void addGrid(JTabbedPane tabHeThongCauHinhChiSoCacThe, String key, String title, String add, String remove, String... columns) {
        var cmpHeThongCauHinhChiSoLuoi2 = new EditableRows(key, title, add, remove, columns);
        cacLuoi.put(key, cmpHeThongCauHinhChiSoLuoi2);
        tabHeThongCauHinhChiSoCacThe.addTab(title, cmpHeThongCauHinhChiSoLuoi2);
    }

    // Tải dữ liệu giao diện
    void load(DichVuCauHinh value) {
        cacDauVaoThanhVien.forEach((key, txtHeThongCauHinhChiSoNhapLieu2) -> txtHeThongCauHinhChiSoNhapLieu2.setText(value.value(key)));
        tuyChonThanhVien.forEach((key, chkHeThongCauHinhChiSoTuyChon) -> chkHeThongCauHinhChiSoTuyChon.setSelected(Boolean.parseBoolean(value.value(key))));
        cacLuoi.forEach((key, cmpHeThongCauHinhChiSoLuoi3) -> cmpHeThongCauHinhChiSoLuoi3.load(value.value(key)));
    }

    // Sao chép các giá trị đến
    void copyValuesTo(Map<String, String> values) {
        cacDauVaoThanhVien.forEach((key, txtHeThongCauHinhChiSoNhapLieu) -> {if(DieuKhienTruongCauHinhDichVu.supports(key))putIfPresent(values, key, txtHeThongCauHinhChiSoNhapLieu.getText().strip());});
    }

    // Đưa vào nếu present
    private static void putIfPresent(Map<String, String> values, String key, String value) {
        if (value.isEmpty() && !values.containsKey(key)) return;
        values.put(key, value);
    }

    // Gán cho phép sửa
    void setEditable(boolean editable) {
        cacDauVaoThanhVien.forEach((key,txtHeThongCauHinhChiSoNhapLieu3) -> DieuKhienTruongCauHinhDichVu.setEditable(txtHeThongCauHinhChiSoNhapLieu3,key,editable));
        tuyChonThanhVien.forEach((key,chkHeThongCauHinhChiSoTuyChon3) -> DieuKhienTruongCauHinhDichVu.setEditable(chkHeThongCauHinhChiSoTuyChon3,key,editable));
        cacLuoi.values().forEach(cmpHeThongCauHinhChiSoLuoi -> cmpHeThongCauHinhChiSoLuoi.setEditable(false));
    }

    // Hoàn tất editing
    boolean finishEditing() {
        return cacLuoi.values().stream().allMatch(EditableRows::finishEditing);
    }

    private static final class EditableRows extends JPanel {
        private final DefaultTableModel moHinhThanhVien;
        private final JTable tblHeThongCauHinhChiSo;
        private final JButton btnHeThongCauHinhChiSoThem;
        private final JButton btnHeThongCauHinhChiSoGoBo;

        private EditableRows(String key, String title, String addLabel, String removeLabel, String[] columns) {
            super(new BorderLayout(0, 6));
            setBackground(DichVuCauHinhGiaoDien.NEN);
            setBorder(new EmptyBorder(6, 0, 0, 0));
            moHinhThanhVien = new DefaultTableModel(columns, 0);
            tblHeThongCauHinhChiSo = new JTable(moHinhThanhVien);
            tblHeThongCauHinhChiSo.setName(key);
            tblHeThongCauHinhChiSo.getAccessibleContext().setAccessibleName(title);
            tblHeThongCauHinhChiSo.setFont(UngDungPhongChu.THAN);
            tblHeThongCauHinhChiSo.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
            tblHeThongCauHinhChiSo.setRowHeight(28);
            tblHeThongCauHinhChiSo.setFillsViewportHeight(true);
            tblHeThongCauHinhChiSo.putClientProperty("terminateEditOnFocusLost", true);
            tblHeThongCauHinhChiSo.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            if (columns.length > 8) {
                tblHeThongCauHinhChiSo.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
                for (int cot = 0; cot < columns.length; cot++) {
                    tblHeThongCauHinhChiSo.getColumnModel().getColumn(cot).setPreferredWidth(cot == 0 || cot == 3
                            || cot == columns.length - 1 ? 145 : 98);
                }
            }
            var scrHeThongCauHinhChiSoCuon = new JScrollPane(tblHeThongCauHinhChiSo);
            scrHeThongCauHinhChiSoCuon.setPreferredSize(new Dimension(0, 180));
            add(scrHeThongCauHinhChiSoCuon, BorderLayout.CENTER);

            btnHeThongCauHinhChiSoThem = new JButton(addLabel);
            btnHeThongCauHinhChiSoGoBo = new JButton(removeLabel);
            DichVuCauHinhGiaoDien.styleButton(btnHeThongCauHinhChiSoThem);
            DichVuCauHinhGiaoDien.styleButton(btnHeThongCauHinhChiSoGoBo);
            btnHeThongCauHinhChiSoGoBo.setEnabled(false);
            var pnlHeThongCauHinhChiSoHanhDong = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
            pnlHeThongCauHinhChiSoHanhDong.setOpaque(false);
            pnlHeThongCauHinhChiSoHanhDong.add(btnHeThongCauHinhChiSoThem);
            pnlHeThongCauHinhChiSoHanhDong.add(btnHeThongCauHinhChiSoGoBo);
            add(pnlHeThongCauHinhChiSoHanhDong, BorderLayout.SOUTH);
            btnHeThongCauHinhChiSoThem.addActionListener(event -> addRow());
            btnHeThongCauHinhChiSoGoBo.addActionListener(event -> removeRow());
            tblHeThongCauHinhChiSo.getSelectionModel().addListSelectionListener(event -> updateRemove());
        }

        // Thêm dòng
        private void addRow() {
            if (!finishEditing()) return;
            moHinhThanhVien.addRow(new String[moHinhThanhVien.getColumnCount()]);
            int dong = moHinhThanhVien.getRowCount() - 1;
            tblHeThongCauHinhChiSo.setRowSelectionInterval(dong, dong);
            tblHeThongCauHinhChiSo.scrollRectToVisible(tblHeThongCauHinhChiSo.getCellRect(dong, 0, true));
            if (tblHeThongCauHinhChiSo.editCellAt(dong, 0)) tblHeThongCauHinhChiSo.getEditorComponent().requestFocusInWindow();
        }

        // Xóa dòng
        private void removeRow() {
            if (!finishEditing()) return;
            int dong = tblHeThongCauHinhChiSo.getSelectedRow();
            if (dong >= 0) moHinhThanhVien.removeRow(tblHeThongCauHinhChiSo.convertRowIndexToModel(dong));
        }

        // Gán cho phép sửa
        private void setEditable(boolean editable) {
            tblHeThongCauHinhChiSo.setEnabled(editable);
            tblHeThongCauHinhChiSo.setBackground(editable?java.awt.Color.WHITE:new java.awt.Color(225,228,232));
            btnHeThongCauHinhChiSoThem.setEnabled(editable);
            updateRemove();
        }

        // Cập nhật xóa
        private void updateRemove() {
            btnHeThongCauHinhChiSoGoBo.setEnabled(tblHeThongCauHinhChiSo.isEnabled() && tblHeThongCauHinhChiSo.getSelectedRow() >= 0);
        }

        // Hoàn tất editing
        private boolean finishEditing() {
            return !tblHeThongCauHinhChiSo.isEditing() || tblHeThongCauHinhChiSo.getCellEditor().stopCellEditing();
        }

        // Encode individual cells so pasted line breaks, tabs and Vietnamese text round trip.
        private String encode() {
            List<String> cacDong = new ArrayList<>();
            var encoder = Base64.getEncoder();
            for (int dong = 0; dong < moHinhThanhVien.getRowCount(); dong++) {
                var cacO = new String[moHinhThanhVien.getColumnCount()];
                for (int cot = 0; cot < cacO.length; cot++) {
                    Object giaTri = moHinhThanhVien.getValueAt(dong, cot);
                    String vanBan = giaTri == null ? "" : giaTri.toString().strip();
                    cacO[cot] = encoder.encodeToString(vanBan.getBytes(StandardCharsets.UTF_8));
                }
                if (Arrays.stream(cacO).anyMatch(cell -> !cell.isEmpty())) cacDong.add(String.join("|", cacO));
            }
            return String.join("\n", cacDong);
        }

        // Tải dữ liệu giao diện
        private void load(String encoded) {
            moHinhThanhVien.setRowCount(0);
            if (encoded.isEmpty()) return;
            var decoder = Base64.getDecoder();
            for (String dong : encoded.split("\n")) {
                var cacO = dong.split("\\|", -1);
                if (cacO.length != moHinhThanhVien.getColumnCount()) throw new IllegalArgumentException("Dữ liệu bảng chỉ số CLS không hợp lệ.");
                for (int cot = 0; cot < cacO.length; cot++) {
                    cacO[cot] = new String(decoder.decode(cacO[cot]), StandardCharsets.UTF_8);
                }
                moHinhThanhVien.addRow(cacO);
            }
        }
    }
}
