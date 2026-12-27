package vn.clinicmanagement.desktop.modules.system.dichvu;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;
import vn.clinicmanagement.desktop.modules.system.dichvu.DieuKhienTruongCauHinhDichVu;


import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Các tab dùng chung trường dữ liệu với cửa sổ Cập nhật dịch vụ. */
final class CapNhatDichVuTheBieuMau extends JPanel {
    private final DichVuCauHinhGiaoDien.ScrollableColumn cmpHeThongCapNhatDichVuNoiDung = new DichVuCauHinhGiaoDien.ScrollableColumn();
    private final List<JTextComponent> vanBanCacDauVao = new ArrayList<>();
    private final List<JCheckBox> tuyChonThanhVien = new ArrayList<>();
    private int dongMuc;

    private CapNhatDichVuTheBieuMau(String name) {
        super(new BorderLayout());
        setName(name);
        setBackground(DichVuCauHinhGiaoDien.NEN);
        add(DichVuCauHinhGiaoDien.scrollPane(cmpHeThongCapNhatDichVuNoiDung), BorderLayout.CENTER);
    }

    // Xử lý prices
    static CapNhatDichVuTheBieuMau prices(Map<String, JComponent> fields) {
        var cmpHeThongCapNhatDichVuThe2 = new CapNhatDichVuTheBieuMau("serviceRequestPriceConfiguration");
        var pnlHeThongCapNhatDichVuMucGia = cmpHeThongCapNhatDichVuThe2.section("Đơn giá (đồng)", 4);
        cmpHeThongCapNhatDichVuThe2.addNumber(pnlHeThongCapNhatDichVuMucGia, fields, "insurancePrice", "Giá BHYT");
        cmpHeThongCapNhatDichVuThe2.addNumber(pnlHeThongCapNhatDichVuMucGia, fields, "hospitalPrice", "Giá viện phí");
        cmpHeThongCapNhatDichVuThe2.addNumber(pnlHeThongCapNhatDichVuMucGia, fields, "servicePrice", "Giá dịch vụ");
        cmpHeThongCapNhatDichVuThe2.addNumber(pnlHeThongCapNhatDichVuMucGia, fields, "foreignPrice", "Giá nước ngoài");

        var pnlHeThongCapNhatDichVuMucHuong = cmpHeThongCapNhatDichVuThe2.section("Thanh toán và định mức", 3);
        cmpHeThongCapNhatDichVuThe2.addNumber(pnlHeThongCapNhatDichVuMucHuong, fields, "inNetworkPercent", "Tỷ lệ thanh toán đúng tuyến (%)");
        cmpHeThongCapNhatDichVuThe2.addNumber(pnlHeThongCapNhatDichVuMucHuong, fields, "outNetworkPercent", "Tỷ lệ thanh toán trái tuyến (%)");
        cmpHeThongCapNhatDichVuThe2.addNumber(pnlHeThongCapNhatDichVuMucHuong, fields, "insuranceLimit", "Định mức BHYT trả");
        cmpHeThongCapNhatDichVuThe2.addNumber(pnlHeThongCapNhatDichVuMucHuong, fields, "materialLimit", "Định mức vật tư");
        cmpHeThongCapNhatDichVuThe2.addNumber(pnlHeThongCapNhatDichVuMucHuong, fields, "drugLimit", "Định mức thuốc");

        var pnlHeThongCapNhatDichVuChinhSach = cmpHeThongCapNhatDichVuThe2.section("Thông tin áp giá", 3);
        cmpHeThongCapNhatDichVuThe2.addText(pnlHeThongCapNhatDichVuChinhSach, fields, "effectiveDate", "Ngày áp giá");
        cmpHeThongCapNhatDichVuThe2.addText(pnlHeThongCapNhatDichVuChinhSach, fields, "priceBasis", "Hình thức áp giá");
        cmpHeThongCapNhatDichVuThe2.addText(pnlHeThongCapNhatDichVuChinhSach, fields, "insuranceCostGroup", "Nhóm chi phí BHYT");
        cmpHeThongCapNhatDichVuThe2.addText(pnlHeThongCapNhatDichVuChinhSach, fields, "accountGroup", "Nhóm tài khoản thu tiền");
        cmpHeThongCapNhatDichVuThe2.addText(pnlHeThongCapNhatDichVuChinhSach, fields, "insuredPatientTypes", "Đối tượng được BHYT thanh toán");
        cmpHeThongCapNhatDichVuThe2.addText(pnlHeThongCapNhatDichVuChinhSach, fields, "paymentExemptServices", "Dịch vụ chỉ định được miễn thanh toán");

        var pnlHeThongCapNhatDichVuQuyen = cmpHeThongCapNhatDichVuThe2.section("Tùy chọn thu phí", 2);
        cmpHeThongCapNhatDichVuThe2.addOption(pnlHeThongCapNhatDichVuQuyen, fields, "editPriceAtOrder", "Cho sửa giá khi chỉ định");
        cmpHeThongCapNhatDichVuThe2.addOption(pnlHeThongCapNhatDichVuQuyen, fields, "editPriceAtExecution", "Cho sửa giá khi thực hiện");
        cmpHeThongCapNhatDichVuThe2.addOption(pnlHeThongCapNhatDichVuQuyen, fields, "allowDiscount", "Cho phép miễn giảm");
        cmpHeThongCapNhatDichVuThe2.addOption(pnlHeThongCapNhatDichVuQuyen, fields, "multiplePayments", "Thu tiền nhiều lần");

        cmpHeThongCapNhatDichVuThe2.cmpHeThongCapNhatDichVuNoiDung.addBottomGlue(cmpHeThongCapNhatDichVuThe2.dongMuc);
        return cmpHeThongCapNhatDichVuThe2;
    }

    // Xử lý khác information
    static CapNhatDichVuTheBieuMau otherInformation(Map<String, JComponent> fields) {
        var cmpHeThongCapNhatDichVuThe = new CapNhatDichVuTheBieuMau("serviceOtherInformation");
        var pnlHeThongCapNhatDichVuDanhMuc = cmpHeThongCapNhatDichVuThe.section("Phân loại và báo cáo", 3);
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuDanhMuc, fields, "ministryType", "Loại dịch vụ (Bộ Y tế)");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuDanhMuc, fields, "reportGroup", "Nhóm báo cáo");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuDanhMuc, fields, "icd9", "Mã ICD-9");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuDanhMuc, fields, "specialtyCode", "Mã khám chuyên khoa");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuDanhMuc, fields, "imagingName", "Tên chẩn đoán hình ảnh");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuDanhMuc, fields, "labAbbreviation", "Viết tắt xét nghiệm");

        var pnlHeThongCapNhatDichVuThucHien = cmpHeThongCapNhatDichVuThe.section("Chỉ định và thực hiện", 3);
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuThucHien, fields, "orderRooms", "Phòng chỉ định");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuThucHien, fields, "executionRooms", "Phòng thực hiện");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuThucHien, fields, "receptionRooms", "Phòng đón tiếp hoặc lấy mẫu");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuThucHien, fields, "executionArea", "Khu thực hiện");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuThucHien, fields, "orderTemplate", "Mẫu phiếu chỉ định");
        cmpHeThongCapNhatDichVuThe.addText(pnlHeThongCapNhatDichVuThucHien, fields, "serviceStages", "Công đoạn");

        var pnlHeThongCapNhatDichVuTuyChon = cmpHeThongCapNhatDichVuThe.section("Tùy chọn thực hiện", 3);
        cmpHeThongCapNhatDichVuThe.addOption(pnlHeThongCapNhatDichVuTuyChon, fields, "editExecutionQuantity", "Cho sửa số lượng khi thực hiện");
        cmpHeThongCapNhatDichVuThe.addOption(pnlHeThongCapNhatDichVuTuyChon, fields, "consultation", "Cần hội chẩn");
        cmpHeThongCapNhatDichVuThe.addOption(pnlHeThongCapNhatDichVuTuyChon, fields, "consultationRecord", "Yêu cầu biên bản hội chẩn");
        cmpHeThongCapNhatDichVuThe.addOption(pnlHeThongCapNhatDichVuTuyChon, fields, "blockCancellation", "Chặn hủy sau khi chỉ định");
        cmpHeThongCapNhatDichVuThe.addOption(pnlHeThongCapNhatDichVuTuyChon, fields, "allowReplacement", "Cho thay thế dịch vụ");
        cmpHeThongCapNhatDichVuThe.addOption(pnlHeThongCapNhatDichVuTuyChon, fields, "locked", "Khóa dịch vụ");

        var pnlHeThongCapNhatDichVuGhiChu = cmpHeThongCapNhatDichVuThe.section("Hướng dẫn và ghi chú", 3);
        cmpHeThongCapNhatDichVuThe.addNotes(pnlHeThongCapNhatDichVuGhiChu, fields, "note", "Ghi chú dịch vụ", true);
        cmpHeThongCapNhatDichVuThe.addNotes(pnlHeThongCapNhatDichVuGhiChu, fields, "preServiceInstructions", "Hướng dẫn chuẩn bị", false);
        cmpHeThongCapNhatDichVuThe.addNotes(pnlHeThongCapNhatDichVuGhiChu, fields, "postServiceInstructions", "Hướng dẫn sau thực hiện", false);

        cmpHeThongCapNhatDichVuThe.cmpHeThongCapNhatDichVuNoiDung.addBottomGlue(cmpHeThongCapNhatDichVuThe.dongMuc);
        return cmpHeThongCapNhatDichVuThe;
    }

    // Gán cho phép sửa
    void setEditable(boolean editable) {
        vanBanCacDauVao.forEach(txtHeThongCapNhatDichVuNhapLieu -> DieuKhienTruongCauHinhDichVu.setEditable(txtHeThongCapNhatDichVuNhapLieu,txtHeThongCapNhatDichVuNhapLieu.getName().substring(txtHeThongCapNhatDichVuNhapLieu.getName().lastIndexOf('.')+1),editable));
        tuyChonThanhVien.forEach(chkHeThongCapNhatDichVuTuyChon -> DieuKhienTruongCauHinhDichVu.setEditable(chkHeThongCapNhatDichVuTuyChon,chkHeThongCapNhatDichVuTuyChon.getName().substring(chkHeThongCapNhatDichVuTuyChon.getName().lastIndexOf('.')+1),editable));
    }

    // Tạo mục
    private JPanel section(String title, int columns) {
        var pnlHeThongCapNhatDichVuNoiDung = new JPanel(new GridLayout(0, columns, 12, 8));
        pnlHeThongCapNhatDichVuNoiDung.setBackground(DichVuCauHinhGiaoDien.NEN);
        pnlHeThongCapNhatDichVuNoiDung.setBorder(DichVuCauHinhGiaoDien.sectionBorder(title));
        cmpHeThongCapNhatDichVuNoiDung.addSection(pnlHeThongCapNhatDichVuNoiDung, dongMuc++, 0.0);
        return pnlHeThongCapNhatDichVuNoiDung;
    }

    // Thêm số
    private void addNumber(JPanel pnlHeThongCapNhatDichVuMuc2, Map<String, JComponent> fields, String key, String label) {
        addText(pnlHeThongCapNhatDichVuMuc2, fields, key, label).setHorizontalAlignment(SwingConstants.RIGHT);
    }

    // Thêm nội dung chữ
    private JTextField addText(JPanel pnlHeThongCapNhatDichVuMuc5, Map<String, JComponent> fields, String key, String label) {
        var txtHeThongCapNhatDichVuDauVao = new JTextField(14);
        DichVuCauHinhGiaoDien.styleTextField(txtHeThongCapNhatDichVuDauVao);
        txtHeThongCapNhatDichVuDauVao.setDocument(textSource(fields.get(key)).getDocument());
        addLabeled(pnlHeThongCapNhatDichVuMuc5, txtHeThongCapNhatDichVuDauVao, txtHeThongCapNhatDichVuDauVao, key, label);
        return txtHeThongCapNhatDichVuDauVao;
    }

    // Thêm ghi chú
    private void addNotes(JPanel pnlHeThongCapNhatDichVuMuc4, Map<String, JComponent> fields, String key, String label, boolean shared) {
        var txaHeThongCapNhatDichVuDauVao = new JTextArea(4, 18);
        DichVuCauHinhGiaoDien.styleTextArea(txaHeThongCapNhatDichVuDauVao);
        if (shared) txaHeThongCapNhatDichVuDauVao.setDocument(textSource(fields.get(key)).getDocument());
        else fields.put(key, txaHeThongCapNhatDichVuDauVao);
        var scrHeThongCapNhatDichVuCuon = new JScrollPane(txaHeThongCapNhatDichVuDauVao);
        scrHeThongCapNhatDichVuCuon.setPreferredSize(new Dimension(180, 96));
        addLabeled(pnlHeThongCapNhatDichVuMuc4, txaHeThongCapNhatDichVuDauVao, scrHeThongCapNhatDichVuCuon, key, label);
    }

    // Thêm labeled
    private void addLabeled(JPanel pnlHeThongCapNhatDichVuMuc3, JTextComponent txtHeThongCapNhatDichVuNhapLieu2, JComponent cmpHeThongCapNhatDichVuEditor, String key, String label) {
        txtHeThongCapNhatDichVuNhapLieu2.setName(getName() + "." + key);
        vanBanCacDauVao.add(txtHeThongCapNhatDichVuNhapLieu2);
        pnlHeThongCapNhatDichVuMuc3.add(DichVuCauHinhGiaoDien.labeled(label, txtHeThongCapNhatDichVuNhapLieu2, cmpHeThongCapNhatDichVuEditor));
    }

    // Thêm tùy chọn
    private void addOption(JPanel pnlHeThongCapNhatDichVuMuc, Map<String, JComponent> fields, String key, String label) {
        var chkHeThongCapNhatDichVuDauVao = new JCheckBox(label);
        DichVuCauHinhGiaoDien.styleCheckBox(chkHeThongCapNhatDichVuDauVao);
        chkHeThongCapNhatDichVuDauVao.setName(getName() + "." + key);
        chkHeThongCapNhatDichVuDauVao.setModel(((JCheckBox) fields.get(key)).getModel());
        tuyChonThanhVien.add(chkHeThongCapNhatDichVuDauVao);
        pnlHeThongCapNhatDichVuMuc.add(chkHeThongCapNhatDichVuDauVao);
    }

    // Xử lý chuỗi hiển thị mã nguồn
    private static JTextComponent textSource(JComponent cmpHeThongCapNhatDichVuThanhPhan) {
        if (cmpHeThongCapNhatDichVuThanhPhan instanceof JTextComponent txtHeThongCapNhatDichVuDauVao2) return txtHeThongCapNhatDichVuDauVao2;
        var cboHeThongCapNhatDichVuLuaChon = (JComboBox<?>) cmpHeThongCapNhatDichVuThanhPhan;
        return (JTextComponent) cboHeThongCapNhatDichVuLuaChon.getEditor().getEditorComponent();
    }
}
