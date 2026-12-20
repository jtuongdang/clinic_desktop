package vn.clinicmanagement.desktop.modules.paraclinical.dialogs;

import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.util.*;

/** Explicit actual-quantity confirmation before a CLS result can post cabinet consumption. */
public final class HopThoaiXacNhanVatTuTieuHao {
    private HopThoaiXacNhanVatTuTieuHao(){}
    // Hỏi người dùng
    public static List<ITieuHaoDichVuRepository.SoLuongThucTe> ask(Component parent,List<ITieuHaoDichVuRepository.CauHinh> definitions){
        if(definitions==null||definitions.isEmpty())return List.of();
        DefaultTableModel moHinh=new DefaultTableModel(new String[]{"Mã","Vật tư","ĐVT","Định mức (ước tính)","Thực dùng"},0){
            @Override public boolean isCellEditable(int row,int column){return column==4;}
        };
        definitions.forEach(d->moHinh.addRow(new Object[]{d.ma(),d.ten(),d.donVi(),d.soLuongChuan(),d.suggestedQuantity().toPlainString()}));
        JTable tblCanLamSangXacNhanVatTuBang=new JTable(moHinh);tblCanLamSangXacNhanVatTuBang.setRowHeight(24);tblCanLamSangXacNhanVatTuBang.getColumnModel().getColumn(0).setPreferredWidth(85);tblCanLamSangXacNhanVatTuBang.getColumnModel().getColumn(1).setPreferredWidth(250);
        tblCanLamSangXacNhanVatTuBang.getColumnModel().getColumn(2).setPreferredWidth(70);tblCanLamSangXacNhanVatTuBang.getColumnModel().getColumn(3).setPreferredWidth(145);tblCanLamSangXacNhanVatTuBang.getColumnModel().getColumn(4).setPreferredWidth(120);
        JPanel pnlCanLamSangXacNhanVatTuNoiDung=new JPanel(new BorderLayout(0,8));pnlCanLamSangXacNhanVatTuNoiDung.add(new JLabel("Lượng thực dùng được gợi ý từ định mức (làm tròn lên nếu đã cấu hình). Kiểm tra và chỉnh sửa; nhập 0 nếu không dùng."),BorderLayout.NORTH);pnlCanLamSangXacNhanVatTuNoiDung.add(new JScrollPane(tblCanLamSangXacNhanVatTuBang));
        while(true){
            int ketQua=JOptionPane.showConfirmDialog(parent,pnlCanLamSangXacNhanVatTuNoiDung,"Xác nhận vật tư tiêu hao",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
            if(ketQua!=JOptionPane.OK_OPTION)return null;
            if(tblCanLamSangXacNhanVatTuBang.isEditing()&&!tblCanLamSangXacNhanVatTuBang.getCellEditor().stopCellEditing())continue;
            List<ITieuHaoDichVuRepository.SoLuongThucTe> thucTe=new ArrayList<>();String loi=null;
            for(int dong=0;dong<definitions.size();dong++)try{
                String dauVao=Objects.toString(moHinh.getValueAt(dong,4),"").trim().replace(',','.');if(dauVao.isEmpty())throw new NumberFormatException();
                BigDecimal soLuong=new BigDecimal(dauVao);if(soLuong.signum()<0||soLuong.scale()>4||soLuong.precision()>18)throw new NumberFormatException();
                var dinhNghia=definitions.get(dong);thucTe.add(new ITieuHaoDichVuRepository.SoLuongThucTe(dinhNghia.idMatHang(),dinhNghia.idTuTruc(),soLuong));
            }catch(NumberFormatException ex){loi="Nhập số lượng hợp lệ (0 trở lên, tối đa 4 số lẻ) cho tất cả vật tư.";break;}
            if(loi==null)return List.copyOf(thucTe);
            JOptionPane.showMessageDialog(parent,loi,"Kiểm tra số lượng",JOptionPane.WARNING_MESSAGE);
        }
    }
}
