package vn.clinicmanagement.desktop.modules.system.dichvu;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;
import vn.clinicmanagement.desktop.modules.system.dichvu.DieuKhienTruongCauHinhDichVu;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;
import vn.clinicmanagement.desktop.modules.system.dichvu.DieuKhienTruongCauHinhDichVu;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Giữ các mục của phiếu CLS; khóa phần chưa có chức năng dùng mẫu hoặc kiểm tra ảnh. */
final class CauHinhKetQuaCanLamSangKhung extends JPanel {
    private final Map<String,JTextComponent> cacDauVaoThanhVien=new LinkedHashMap<>();
    private final Map<String,JCheckBox> tuyChonThanhVien=new LinkedHashMap<>();

    CauHinhKetQuaCanLamSangKhung(Map<String,JComponent> fields){
        super(new BorderLayout());setName("labResultConfiguration");setBackground(DichVuCauHinhGiaoDien.NEN);
        var txtHeThongCauHinhKetQuaMau=new JTextField(20);txtHeThongCauHinhKetQuaMau.setName("resultTemplateMirror");DichVuCauHinhGiaoDien.styleTextField(txtHeThongCauHinhKetQuaMau);
        txtHeThongCauHinhKetQuaMau.setDocument(((JTextField)fields.get("resultTemplate")).getDocument());cacDauVaoThanhVien.put("resultTemplate",txtHeThongCauHinhKetQuaMau);
        var txtHeThongCauHinhKetQuaLoai=new JTextField(20);txtHeThongCauHinhKetQuaLoai.setName("resultTypeMirror");DichVuCauHinhGiaoDien.styleTextField(txtHeThongCauHinhKetQuaLoai);
        txtHeThongCauHinhKetQuaLoai.setDocument(((JTextComponent)((JComboBox<?>)fields.get("resultType")).getEditor().getEditorComponent()).getDocument());cacDauVaoThanhVien.put("resultType",txtHeThongCauHinhKetQuaLoai);
        var chkHeThongCauHinhKetQuaKhongInPhieuKetQua=new JCheckBox("Không in phiếu kết quả riêng");DichVuCauHinhGiaoDien.styleCheckBox(chkHeThongCauHinhKetQuaKhongInPhieuKetQua);
        chkHeThongCauHinhKetQuaKhongInPhieuKetQua.setModel(((JCheckBox)fields.get("noSeparateResult")).getModel());tuyChonThanhVien.put("noSeparateResult",chkHeThongCauHinhKetQuaKhongInPhieuKetQua);
        var chkHeThongCauHinhKetQuaYeuCauHinhAnhKhi=new JCheckBox("Yêu cầu hình ảnh khi trả kết quả");DichVuCauHinhGiaoDien.styleCheckBox(chkHeThongCauHinhKetQuaYeuCauHinhAnhKhi);
        chkHeThongCauHinhKetQuaYeuCauHinhAnhKhi.setModel(((JCheckBox)fields.get("requireResultImages")).getModel());tuyChonThanhVien.put("requireResultImages",chkHeThongCauHinhKetQuaYeuCauHinhAnhKhi);
        var cmpHeThongCauHinhKetQuaNoiDung=new DichVuCauHinhGiaoDien.ScrollableColumn();
        var pnlHeThongCauHinhKetQuaBaoCao=new JPanel(new GridLayout(0,2,12,8));pnlHeThongCauHinhKetQuaBaoCao.setOpaque(false);pnlHeThongCauHinhKetQuaBaoCao.setBorder(DichVuCauHinhGiaoDien.sectionBorder("Phiếu trả kết quả"));
        pnlHeThongCauHinhKetQuaBaoCao.add(DichVuCauHinhGiaoDien.labeled("Mẫu phiếu trả kết quả",txtHeThongCauHinhKetQuaMau,txtHeThongCauHinhKetQuaMau));pnlHeThongCauHinhKetQuaBaoCao.add(DichVuCauHinhGiaoDien.labeled("Loại mẫu kết quả",txtHeThongCauHinhKetQuaLoai,txtHeThongCauHinhKetQuaLoai));
        pnlHeThongCauHinhKetQuaBaoCao.add(chkHeThongCauHinhKetQuaKhongInPhieuKetQua);pnlHeThongCauHinhKetQuaBaoCao.add(chkHeThongCauHinhKetQuaYeuCauHinhAnhKhi);cmpHeThongCauHinhKetQuaNoiDung.addSection(pnlHeThongCauHinhKetQuaBaoCao,0,0);
        var pnlHeThongCauHinhKetQuaVanBan=new JPanel(new GridLayout(0,2,12,10));pnlHeThongCauHinhKetQuaVanBan.setOpaque(false);pnlHeThongCauHinhKetQuaVanBan.setBorder(DichVuCauHinhGiaoDien.sectionBorder("Nội dung mẫu"));
        pnlHeThongCauHinhKetQuaVanBan.add(textArea(fields,"clsResultFormat","Bố cục nội dung kết quả",6));
        pnlHeThongCauHinhKetQuaVanBan.add(textArea(fields,"clsConclusionTemplate","Mẫu kết luận",6));
        pnlHeThongCauHinhKetQuaVanBan.add(textArea(fields,"clsReportInstructions","Hướng dẫn nhập và trả kết quả",5));
        cmpHeThongCauHinhKetQuaNoiDung.addSection(pnlHeThongCauHinhKetQuaVanBan,1,0);cmpHeThongCauHinhKetQuaNoiDung.addBottomGlue(2);add(DichVuCauHinhGiaoDien.scrollPane(cmpHeThongCauHinhKetQuaNoiDung),BorderLayout.CENTER);
    }
    private JPanel textArea(Map<String,JComponent> fields,String key,String title,int rows){
        var txaHeThongCauHinhKetQuaDauVao=new JTextArea(rows,32);txaHeThongCauHinhKetQuaDauVao.setName(key);DichVuCauHinhGiaoDien.styleTextArea(txaHeThongCauHinhKetQuaDauVao);cacDauVaoThanhVien.put(key,txaHeThongCauHinhKetQuaDauVao);fields.put(key,txaHeThongCauHinhKetQuaDauVao);
        var scrHeThongCauHinhKetQuaCuon=new JScrollPane(txaHeThongCauHinhKetQuaDauVao);scrHeThongCauHinhKetQuaCuon.setPreferredSize(new Dimension(240,140));return DichVuCauHinhGiaoDien.labeled(title,txaHeThongCauHinhKetQuaDauVao,scrHeThongCauHinhKetQuaCuon);
    }
    void setEditable(boolean editable){
        cacDauVaoThanhVien.forEach((key,txtHeThongCauHinhKetQuaNhapLieu)->DieuKhienTruongCauHinhDichVu.setEditable(txtHeThongCauHinhKetQuaNhapLieu,key,editable));
        tuyChonThanhVien.forEach((key,chkHeThongCauHinhKetQuaTuyChon)->DieuKhienTruongCauHinhDichVu.setEditable(chkHeThongCauHinhKetQuaTuyChon,key,editable));
    }
}
