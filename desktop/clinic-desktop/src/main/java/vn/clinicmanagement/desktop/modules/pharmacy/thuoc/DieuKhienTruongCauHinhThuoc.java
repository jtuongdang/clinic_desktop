package vn.clinicmanagement.desktop.modules.pharmacy.thuoc;


import java.awt.Color;
import java.util.Set;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Chỉ mở trường đã lưu được và được danh mục, kho, thu phí hoặc bán lẻ sử dụng. */
final class DieuKhienTruongCauHinhThuoc {
    private static final Set<String> DUOC_HO_TRO=Set.of(
            "maThuoc","maThuocBHYT","tenThuoc","donViTinh","donViSuDung","maHoatChat","tenHoatChat","duongDung",
            "hamLuong","nuocSanXuat","hangSanXuat","soDangKy","quyCach","bietDuoc","loaiDichVu","nhomBHYT",
            "nongDo","theTich","maVach","maATC","maDuocQuocGia","maTuongDuong","maDanhMucYHCT",
            "giaBHYT","giaVienPhi","giaMua","vatMua","giaBan","vatBan","canhBaoHSD","canhBaoTon",
            "huongDan","khangSinh","tanDuoc","keDon","viThuocYHCT","chePhamYHCT","thucPhamChucNang","khoa");
    static boolean supports(String key){return supports(key,false);}
    static boolean supports(String key,boolean materials){return materials
            ?"nhomDichVu".equals(key)||vn.clinicmanagement.application.inventory.config.VatTuHoaChatCauHinh.SUA_DUOC_CAC_TRUONG.contains(key)
            :DUOC_HO_TRO.contains(key);}
    static void apply(JComponent cmpNhaThuocThuocCauHinhThanhPhan,String key,boolean writable){apply(cmpNhaThuocThuocCauHinhThanhPhan,key,writable,false);}
    static void apply(JComponent cmpNhaThuocThuocCauHinhThanhPhan2,String key,boolean writable,boolean materials){
        boolean enabled=writable&&supports(key,materials);cmpNhaThuocThuocCauHinhThanhPhan2.setEnabled(enabled);cmpNhaThuocThuocCauHinhThanhPhan2.setFocusable(enabled);
        if(!supports(key,materials))cmpNhaThuocThuocCauHinhThanhPhan2.setToolTipText(Set.of("soLoNhap","hanSuDung").contains(key)
                ?"Số lô và hạn dùng được quản lý theo từng lô trên phiếu nhập kho."
                :"Chưa có dữ liệu danh mục hoặc chức năng sử dụng thiết lập này.");
        Color nen=enabled?("hamLuong".equals(key)?new Color(255,255,190):Color.WHITE):new Color(225,228,232);
        if(cmpNhaThuocThuocCauHinhThanhPhan2 instanceof JTextComponent txtNhaThuocThuocCauHinhDauVao2){
            txtNhaThuocThuocCauHinhDauVao2.setEditable(enabled);txtNhaThuocThuocCauHinhDauVao2.setBackground(nen);txtNhaThuocThuocCauHinhDauVao2.setDisabledTextColor(new Color(105,110,116));
        }else if(cmpNhaThuocThuocCauHinhThanhPhan2 instanceof JComboBox<?> cboNhaThuocThuocCauHinhLuaChon){
            cboNhaThuocThuocCauHinhLuaChon.setBackground(nen);
            if(cboNhaThuocThuocCauHinhLuaChon.isEditable()&&cboNhaThuocThuocCauHinhLuaChon.getEditor().getEditorComponent() instanceof JTextComponent txtNhaThuocThuocCauHinhDauVao){
                txtNhaThuocThuocCauHinhDauVao.setEnabled(enabled);txtNhaThuocThuocCauHinhDauVao.setEditable(enabled);txtNhaThuocThuocCauHinhDauVao.setBackground(nen);txtNhaThuocThuocCauHinhDauVao.setDisabledTextColor(new Color(105,110,116));
            }
        }
    }
    private DieuKhienTruongCauHinhThuoc(){}
}
