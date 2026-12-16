package vn.clinicmanagement.desktop.modules.system.services;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Giữ các mục của phiếu CLS; khóa phần chưa có chức năng dùng mẫu hoặc kiểm tra ảnh. */
final class KetQuaClsCauHinhDesktop extends JPanel {
    private final Map<String,JTextComponent> inputs=new LinkedHashMap<>();
    private final Map<String,JCheckBox> options=new LinkedHashMap<>();

    KetQuaClsCauHinhDesktop(Map<String,JComponent> fields){
        super(new BorderLayout());setName("labResultConfiguration");setBackground(DichVuCauHinhGiaoDien.BACKGROUND);
        var template=new JTextField(20);template.setName("resultTemplateMirror");DichVuCauHinhGiaoDien.styleTextField(template);
        template.setDocument(((JTextField)fields.get("resultTemplate")).getDocument());inputs.put("resultTemplate",template);
        var type=new JTextField(20);type.setName("resultTypeMirror");DichVuCauHinhGiaoDien.styleTextField(type);
        type.setDocument(((JTextComponent)((JComboBox<?>)fields.get("resultType")).getEditor().getEditorComponent()).getDocument());inputs.put("resultType",type);
        var noSeparate=new JCheckBox("Không in phiếu kết quả riêng");DichVuCauHinhGiaoDien.styleCheckBox(noSeparate);
        noSeparate.setModel(((JCheckBox)fields.get("noSeparateResult")).getModel());options.put("noSeparateResult",noSeparate);
        var images=new JCheckBox("Yêu cầu hình ảnh khi trả kết quả");DichVuCauHinhGiaoDien.styleCheckBox(images);
        images.setModel(((JCheckBox)fields.get("requireResultImages")).getModel());options.put("requireResultImages",images);
        var content=new DichVuCauHinhGiaoDien.ScrollableColumn();
        var report=new JPanel(new GridLayout(0,2,12,8));report.setOpaque(false);report.setBorder(DichVuCauHinhGiaoDien.sectionBorder("Phiếu trả kết quả"));
        report.add(DichVuCauHinhGiaoDien.labeled("Mẫu phiếu trả kết quả",template,template));report.add(DichVuCauHinhGiaoDien.labeled("Loại mẫu kết quả",type,type));
        report.add(noSeparate);report.add(images);content.addSection(report,0,0);
        var text=new JPanel(new GridLayout(0,2,12,10));text.setOpaque(false);text.setBorder(DichVuCauHinhGiaoDien.sectionBorder("Nội dung mẫu"));
        text.add(textArea(fields,"clsResultFormat","Bố cục nội dung kết quả",6));
        text.add(textArea(fields,"clsConclusionTemplate","Mẫu kết luận",6));
        text.add(textArea(fields,"clsReportInstructions","Hướng dẫn nhập và trả kết quả",5));
        content.addSection(text,1,0);content.addBottomGlue(2);add(DichVuCauHinhGiaoDien.scrollPane(content),BorderLayout.CENTER);
    }
    private JPanel textArea(Map<String,JComponent> fields,String key,String title,int rows){
        var input=new JTextArea(rows,32);input.setName(key);DichVuCauHinhGiaoDien.styleTextArea(input);inputs.put(key,input);fields.put(key,input);
        var scroll=new JScrollPane(input);scroll.setPreferredSize(new Dimension(240,140));return DichVuCauHinhGiaoDien.labeled(title,input,scroll);
    }
    void setEditable(boolean editable){
        inputs.forEach((key,input)->DichVuCauHinhHoTro.setEditable(input,key,editable));
        options.forEach((key,option)->DichVuCauHinhHoTro.setEditable(option,key,editable));
    }
}
