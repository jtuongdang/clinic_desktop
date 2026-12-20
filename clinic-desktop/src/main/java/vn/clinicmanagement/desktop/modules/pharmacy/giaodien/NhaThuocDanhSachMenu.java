package vn.clinicmanagement.desktop.modules.pharmacy.giaodien;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.function.Consumer;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.DanhSach;
/** Danh sách nhà thuốc theo thứ tự và kích thước tham chiếu trong ảnh. */
public final class NhaThuocDanhSachMenu extends JPopupMenu {
 public NhaThuocDanhSachMenu(Consumer<DanhSach> selected){
  this(selected, null);
 }
 public NhaThuocDanhSachMenu(Consumer<DanhSach> selected, Runnable openSupplyDirectory){
  setBorder(new LineBorder(new Color(145,145,135)));setBackground(Color.WHITE);
  String[] cacTen={"Danh Sách Thuốc Trong Kho","Danh Sách Phiếu Xuất Lẻ","Dự Trù Thuốc"};
  for(int i=0;i<cacTen.length;i++){
   var loai=DanhSach.values()[i];
   add(createMenuItem(cacTen[i], ()->{if(selected!=null)selected.accept(loai);}));
  }
  if(openSupplyDirectory!=null){
   addSeparator();
   add(createMenuItem("Danh Sách Vật Tư", openSupplyDirectory));
  }
  getAccessibleContext().setAccessibleName("Danh sách nhà thuốc");
 }
 // Tạo menu mục
 private static JMenuItem createMenuItem(String label, Runnable action){
  var mniNhaThuocDanhSachPhanTu=new JMenuItem(label);
  mniNhaThuocDanhSachPhanTu.setUI(new javax.swing.plaf.basic.BasicMenuItemUI());mniNhaThuocDanhSachPhanTu.setFont(new Font("Arial",Font.PLAIN,16));
  mniNhaThuocDanhSachPhanTu.setBackground(Color.WHITE);mniNhaThuocDanhSachPhanTu.setForeground(Color.BLACK);mniNhaThuocDanhSachPhanTu.setBorder(new EmptyBorder(2,36,2,8));
  mniNhaThuocDanhSachPhanTu.setPreferredSize(new Dimension(264,28));mniNhaThuocDanhSachPhanTu.addActionListener(e->{if(action!=null)action.run();});
  return mniNhaThuocDanhSachPhanTu;
 }
}
