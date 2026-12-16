package vn.clinicmanagement.desktop.modules.pharmacy.components;

import java.awt.Color;
import java.util.Set;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Chỉ mở trường đã lưu được và được danh mục, kho, thu phí hoặc bán lẻ sử dụng. */
final class ThuocCauHinhHoTro {
    private static final Set<String> SUPPORTED=Set.of(
            "maThuoc","tenThuoc","donViTinh","tenHoatChat","hamLuong","nuocSanXuat","hangSanXuat",
            "soDangKy","quyCach","loaiDichVu","nhomBHYT","nongDo","theTich","maTuongDuong","maDanhMucYHCT",
            "giaBHYT","giaVienPhi","giaMua","giaBan","vatBan","canhBaoTon","maVach","huongDan","khoa","thucPhamChucNang");
    static boolean supports(String key){return supports(key,false);}
    static boolean supports(String key,boolean materials){return materials
            ?"nhomDichVu".equals(key)||vn.clinicmanagement.application.inventory.VatTuHoaChatCauHinh.EDITABLE_FIELDS.contains(key)
            :SUPPORTED.contains(key);}
    static void apply(JComponent component,String key,boolean writable){apply(component,key,writable,false);}
    static void apply(JComponent component,String key,boolean writable,boolean materials){
        boolean enabled=writable&&supports(key,materials);component.setEnabled(enabled);component.setFocusable(enabled);
        if(!supports(key,materials))component.setToolTipText(Set.of("soLoNhap","hanSuDung").contains(key)
                ?"Số lô và hạn dùng được quản lý theo từng lô trên phiếu nhập kho."
                :"Chưa có dữ liệu danh mục hoặc chức năng sử dụng thiết lập này.");
        Color background=enabled?("hamLuong".equals(key)?new Color(255,255,190):Color.WHITE):new Color(225,228,232);
        if(component instanceof JTextComponent input){
            input.setEditable(enabled);input.setBackground(background);input.setDisabledTextColor(new Color(105,110,116));
        }else if(component instanceof JComboBox<?> combo){
            combo.setBackground(background);
            if(combo.isEditable()&&combo.getEditor().getEditorComponent() instanceof JTextComponent input){
                input.setEnabled(enabled);input.setEditable(enabled);input.setBackground(background);input.setDisabledTextColor(new Color(105,110,116));
            }
        }
    }
    private ThuocCauHinhHoTro(){}
}
