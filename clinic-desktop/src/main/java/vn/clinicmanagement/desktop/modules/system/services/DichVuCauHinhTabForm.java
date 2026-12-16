package vn.clinicmanagement.desktop.modules.system.services;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Các tab dùng chung trường dữ liệu với cửa sổ Cập nhật dịch vụ. */
final class DichVuCauHinhTabForm extends JPanel {
    private final DichVuCauHinhGiaoDien.ScrollableColumn content = new DichVuCauHinhGiaoDien.ScrollableColumn();
    private final List<JTextComponent> textInputs = new ArrayList<>();
    private final List<JCheckBox> options = new ArrayList<>();
    private int sectionRow;

    private DichVuCauHinhTabForm(String name) {
        super(new BorderLayout());
        setName(name);
        setBackground(DichVuCauHinhGiaoDien.BACKGROUND);
        add(DichVuCauHinhGiaoDien.scrollPane(content), BorderLayout.CENTER);
    }

    // Xử lý prices
    static DichVuCauHinhTabForm prices(Map<String, JComponent> fields) {
        var tab = new DichVuCauHinhTabForm("serviceRequestPriceConfiguration");
        var prices = tab.section("Đơn giá (đồng)", 4);
        tab.addNumber(prices, fields, "insurancePrice", "Giá BHYT");
        tab.addNumber(prices, fields, "hospitalPrice", "Giá viện phí");
        tab.addNumber(prices, fields, "servicePrice", "Giá dịch vụ");
        tab.addNumber(prices, fields, "foreignPrice", "Giá nước ngoài");

        var coverage = tab.section("Thanh toán và định mức", 3);
        tab.addNumber(coverage, fields, "inNetworkPercent", "Tỷ lệ thanh toán đúng tuyến (%)");
        tab.addNumber(coverage, fields, "outNetworkPercent", "Tỷ lệ thanh toán trái tuyến (%)");
        tab.addNumber(coverage, fields, "insuranceLimit", "Định mức BHYT trả");
        tab.addNumber(coverage, fields, "materialLimit", "Định mức vật tư");
        tab.addNumber(coverage, fields, "drugLimit", "Định mức thuốc");

        var policy = tab.section("Thông tin áp giá", 3);
        tab.addText(policy, fields, "effectiveDate", "Ngày áp giá");
        tab.addText(policy, fields, "priceBasis", "Hình thức áp giá");
        tab.addText(policy, fields, "insuranceCostGroup", "Nhóm chi phí BHYT");
        tab.addText(policy, fields, "accountGroup", "Nhóm tài khoản thu tiền");
        tab.addText(policy, fields, "insuredPatientTypes", "Đối tượng được BHYT thanh toán");
        tab.addText(policy, fields, "paymentExemptServices", "Dịch vụ chỉ định được miễn thanh toán");

        var permissions = tab.section("Tùy chọn thu phí", 2);
        tab.addOption(permissions, fields, "editPriceAtOrder", "Cho sửa giá khi chỉ định");
        tab.addOption(permissions, fields, "editPriceAtExecution", "Cho sửa giá khi thực hiện");
        tab.addOption(permissions, fields, "allowDiscount", "Cho phép miễn giảm");
        tab.addOption(permissions, fields, "multiplePayments", "Thu tiền nhiều lần");

        tab.content.addBottomGlue(tab.sectionRow);
        return tab;
    }

    // Xử lý khác information
    static DichVuCauHinhTabForm otherInformation(Map<String, JComponent> fields) {
        var tab = new DichVuCauHinhTabForm("serviceOtherInformation");
        var catalog = tab.section("Phân loại và báo cáo", 3);
        tab.addText(catalog, fields, "ministryType", "Loại dịch vụ (Bộ Y tế)");
        tab.addText(catalog, fields, "reportGroup", "Nhóm báo cáo");
        tab.addText(catalog, fields, "icd9", "Mã ICD-9");
        tab.addText(catalog, fields, "specialtyCode", "Mã khám chuyên khoa");
        tab.addText(catalog, fields, "imagingName", "Tên chẩn đoán hình ảnh");
        tab.addText(catalog, fields, "labAbbreviation", "Viết tắt xét nghiệm");

        var execution = tab.section("Chỉ định và thực hiện", 3);
        tab.addText(execution, fields, "orderRooms", "Phòng chỉ định");
        tab.addText(execution, fields, "executionRooms", "Phòng thực hiện");
        tab.addText(execution, fields, "receptionRooms", "Phòng đón tiếp hoặc lấy mẫu");
        tab.addText(execution, fields, "executionArea", "Khu thực hiện");
        tab.addText(execution, fields, "orderTemplate", "Mẫu phiếu chỉ định");
        tab.addText(execution, fields, "serviceStages", "Công đoạn");

        var options = tab.section("Tùy chọn thực hiện", 3);
        tab.addOption(options, fields, "editExecutionQuantity", "Cho sửa số lượng khi thực hiện");
        tab.addOption(options, fields, "consultation", "Cần hội chẩn");
        tab.addOption(options, fields, "consultationRecord", "Yêu cầu biên bản hội chẩn");
        tab.addOption(options, fields, "blockCancellation", "Chặn hủy sau khi chỉ định");
        tab.addOption(options, fields, "allowReplacement", "Cho thay thế dịch vụ");
        tab.addOption(options, fields, "locked", "Khóa dịch vụ");

        var notes = tab.section("Hướng dẫn và ghi chú", 3);
        tab.addNotes(notes, fields, "note", "Ghi chú dịch vụ", true);
        tab.addNotes(notes, fields, "preServiceInstructions", "Hướng dẫn chuẩn bị", false);
        tab.addNotes(notes, fields, "postServiceInstructions", "Hướng dẫn sau thực hiện", false);

        tab.content.addBottomGlue(tab.sectionRow);
        return tab;
    }

    // Gán cho phép sửa
    void setEditable(boolean editable) {
        textInputs.forEach(input -> DichVuCauHinhHoTro.setEditable(input,input.getName().substring(input.getName().lastIndexOf('.')+1),editable));
        options.forEach(option -> DichVuCauHinhHoTro.setEditable(option,option.getName().substring(option.getName().lastIndexOf('.')+1),editable));
    }

    // Tạo mục
    private JPanel section(String title, int columns) {
        var panel = new JPanel(new GridLayout(0, columns, 12, 8));
        panel.setBackground(DichVuCauHinhGiaoDien.BACKGROUND);
        panel.setBorder(DichVuCauHinhGiaoDien.sectionBorder(title));
        content.addSection(panel, sectionRow++, 0.0);
        return panel;
    }

    // Thêm số
    private void addNumber(JPanel section, Map<String, JComponent> fields, String key, String label) {
        addText(section, fields, key, label).setHorizontalAlignment(SwingConstants.RIGHT);
    }

    // Thêm nội dung chữ
    private JTextField addText(JPanel section, Map<String, JComponent> fields, String key, String label) {
        var input = new JTextField(14);
        DichVuCauHinhGiaoDien.styleTextField(input);
        input.setDocument(textSource(fields.get(key)).getDocument());
        addLabeled(section, input, input, key, label);
        return input;
    }

    // Thêm ghi chú
    private void addNotes(JPanel section, Map<String, JComponent> fields, String key, String label, boolean shared) {
        var input = new JTextArea(4, 18);
        DichVuCauHinhGiaoDien.styleTextArea(input);
        if (shared) input.setDocument(textSource(fields.get(key)).getDocument());
        else fields.put(key, input);
        var scroll = new JScrollPane(input);
        scroll.setPreferredSize(new Dimension(180, 96));
        addLabeled(section, input, scroll, key, label);
    }

    // Thêm labeled
    private void addLabeled(JPanel section, JTextComponent input, JComponent editor, String key, String label) {
        input.setName(getName() + "." + key);
        textInputs.add(input);
        section.add(DichVuCauHinhGiaoDien.labeled(label, input, editor));
    }

    // Thêm tùy chọn
    private void addOption(JPanel section, Map<String, JComponent> fields, String key, String label) {
        var input = new JCheckBox(label);
        DichVuCauHinhGiaoDien.styleCheckBox(input);
        input.setName(getName() + "." + key);
        input.setModel(((JCheckBox) fields.get(key)).getModel());
        options.add(input);
        section.add(input);
    }

    // Xử lý chuỗi hiển thị mã nguồn
    private static JTextComponent textSource(JComponent component) {
        if (component instanceof JTextComponent input) return input;
        var combo = (JComboBox<?>) component;
        return (JTextComponent) combo.getEditor().getEditorComponent();
    }
}
