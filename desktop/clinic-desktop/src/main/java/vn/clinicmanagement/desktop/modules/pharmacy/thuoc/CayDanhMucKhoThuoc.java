package vn.clinicmanagement.desktop.modules.pharmacy.thuoc;


import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/** Cột phân loại phiếu kho: ba nhóm độc lập theo ảnh tham chiếu. */
public class CayDanhMucKhoThuoc extends JPanel {
    public static final String TIEU_DE_MAC_DINH_KHO = "Kho Nhà Thuốc";
    private static final Color DA_CHON = new Color(0, 142, 255);
    private static final Color DONG_CHI_TIET = new Color(119, 133, 187);
    private static final Font VAN_BAN = UngDungPhongChu.THAN;
    public record CategoryFilter(Integer warehouseId, String ticketType) {
        public static final String TAT_CA_THANH_VIEN="ALL", NHAP_KHO="NHAP_KHO", XUAT_KHO="XUAT_KHO", DON_THUOC="DON_THUOC";
        public static final String XUAT_LE="XUAT_LE", XUAT_BENH_NHAN="XUAT_BENH_NHAN";
    }
    private Integer maKhoThanhVien;
    private int chiSoDangChonThanhVien;
    private String khoaDaChon="ALL";
    private int soLuongTatCaThanhVien, soLuongNhapThanhVien, soLuongXuatThanhVien, soLuongDonThuocThanhVien;
    private Consumer<CategoryFilter> batDanhMucDaChon;
    private Consumer<String> trangThaiBoLangNghe;
    private final JLabel lblNhaThuocCayDanhMucKhoTieuDe = new JLabel(TIEU_DE_MAC_DINH_KHO);
    private final JLabel lblNhaThuocCayDanhMucKhoTatCa = new JLabel(), lblNhaThuocCayDanhMucKhoNhap = new JLabel(), lblNhaThuocCayDanhMucKhoXuat = new JLabel(), lblNhaThuocCayDanhMucKhoPrescription = new JLabel();
    private final List<BranchRow> cacDongThanhVien = new ArrayList<>();
    private final Map<String, TreeGroup> cacNhomThanhVien = new LinkedHashMap<>();
    private final Map<String, JLabel> trangThaiCacNhanThanhVien = new LinkedHashMap<>();
    private final JLabel[] cacTongThanhVien = {new JLabel("0đ"),new JLabel("0đ"),new JLabel("0đ"),new JLabel("—")};
    private final BranchRow cmpNhaThuocCayDanhMucKhoDongTatCaPhieu, cmpNhaThuocCayDanhMucKhoDongNhap, cmpNhaThuocCayDanhMucKhoDongXuat, cmpNhaThuocCayDanhMucKhoDongDonThuoc;

    public CayDanhMucKhoThuoc() {
        super(new BorderLayout());
        setPreferredSize(new Dimension(318, 693));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(1,1,0,1,new Color(192,192,192)));
        lblNhaThuocCayDanhMucKhoTieuDe.setFont(UngDungPhongChu.MUC);lblNhaThuocCayDanhMucKhoTieuDe.setForeground(Color.RED);
        lblNhaThuocCayDanhMucKhoTieuDe.setBorder(new EmptyBorder(0,7,0,2));lblNhaThuocCayDanhMucKhoTieuDe.setPreferredSize(new Dimension(318,43));
        add(lblNhaThuocCayDanhMucKhoTieuDe,BorderLayout.NORTH);
        JPanel pnlNhaThuocCayDanhMucKhoCay = new JPanel();pnlNhaThuocCayDanhMucKhoCay.setLayout(new BoxLayout(pnlNhaThuocCayDanhMucKhoCay,BoxLayout.Y_AXIS));pnlNhaThuocCayDanhMucKhoCay.setBackground(Color.WHITE);
        cmpNhaThuocCayDanhMucKhoDongTatCaPhieu = new BranchRow("ALL",lblNhaThuocCayDanhMucKhoTatCa,false,true,()->selectRow(0));
        pnlNhaThuocCayDanhMucKhoCay.add(cmpNhaThuocCayDanhMucKhoDongTatCaPhieu);
        TreeGroup cmpNhaThuocCayDanhMucKhoLoai = group(pnlNhaThuocCayDanhMucKhoCay,"Loại Phiếu");
        cmpNhaThuocCayDanhMucKhoDongNhap = new BranchRow("NHAP_KHO",lblNhaThuocCayDanhMucKhoNhap,false,false,()->selectRow(1));
        cmpNhaThuocCayDanhMucKhoDongXuat = new BranchRow("XUAT_LE",lblNhaThuocCayDanhMucKhoXuat,false,false,()->selectRow(2));
        cmpNhaThuocCayDanhMucKhoDongDonThuoc = new BranchRow("XUAT_BENH_NHAN",lblNhaThuocCayDanhMucKhoPrescription,true,false,()->selectRow(3));
        cmpNhaThuocCayDanhMucKhoLoai.pnlNhaThuocCayDanhMucKhoPhanTuCon.add(cmpNhaThuocCayDanhMucKhoDongNhap);cmpNhaThuocCayDanhMucKhoLoai.pnlNhaThuocCayDanhMucKhoPhanTuCon.add(cmpNhaThuocCayDanhMucKhoDongXuat);cmpNhaThuocCayDanhMucKhoLoai.pnlNhaThuocCayDanhMucKhoPhanTuCon.add(cmpNhaThuocCayDanhMucKhoDongDonThuoc);
        TreeGroup cmpNhaThuocCayDanhMucKhoTrangThai = group(pnlNhaThuocCayDanhMucKhoCay,"Trạng thái");
        addStatus(cmpNhaThuocCayDanhMucKhoTrangThai,"ACTIVE","Đang sử dụng",false);
        addStatus(cmpNhaThuocCayDanhMucKhoTrangThai,"CANCELLED","Đã hủy",true);
        TreeGroup cmpNhaThuocCayDanhMucKhoTrangThai2 = group(pnlNhaThuocCayDanhMucKhoCay,"Trạng thái phiếu");
        addStatus(cmpNhaThuocCayDanhMucKhoTrangThai2,"EXPORTED","Đã xuất",false);addStatus(cmpNhaThuocCayDanhMucKhoTrangThai2,"PENDING","Chờ duyệt",true);
        JPanel pnlNhaThuocCayDanhMucKhoTren = new JPanel(new BorderLayout());pnlNhaThuocCayDanhMucKhoTren.setBackground(Color.WHITE);pnlNhaThuocCayDanhMucKhoTren.add(pnlNhaThuocCayDanhMucKhoCay,BorderLayout.NORTH);
        JScrollPane scrNhaThuocCayDanhMucKhoCuon = new JScrollPane(pnlNhaThuocCayDanhMucKhoTren);scrNhaThuocCayDanhMucKhoCuon.setBorder(null);scrNhaThuocCayDanhMucKhoCuon.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrNhaThuocCayDanhMucKhoCuon.getVerticalScrollBar().setUnitIncrement(32);add(scrNhaThuocCayDanhMucKhoCuon,BorderLayout.CENTER);
        JPanel pnlNhaThuocCayDanhMucKhoTongHop = new JPanel(new GridLayout(4,1));pnlNhaThuocCayDanhMucKhoTongHop.setBackground(Color.WHITE);pnlNhaThuocCayDanhMucKhoTongHop.setPreferredSize(new Dimension(318,134));
        String[] cacTen={"Tổng tiền nhập NCC:","Tổng tiền trả NCC:","Tổng tiền xuất lẻ:","Tổng tiền nhập lẻ:"};
        for(int i=0;i<cacTen.length;i++){
            JPanel pnlNhaThuocCayDanhMucKhoDongChiTiet = new JPanel(new BorderLayout());pnlNhaThuocCayDanhMucKhoDongChiTiet.setBackground(Color.WHITE);pnlNhaThuocCayDanhMucKhoDongChiTiet.setBorder(new EmptyBorder(3,8,3,8));
            pnlNhaThuocCayDanhMucKhoDongChiTiet.add(new JLabel(cacTen[i]),BorderLayout.WEST);cacTongThanhVien[i].setForeground(i==0||i==3?Color.RED:Color.BLUE);pnlNhaThuocCayDanhMucKhoDongChiTiet.add(cacTongThanhVien[i],BorderLayout.EAST);pnlNhaThuocCayDanhMucKhoTongHop.add(pnlNhaThuocCayDanhMucKhoDongChiTiet);
        }
        add(pnlNhaThuocCayDanhMucKhoTongHop,BorderLayout.SOUTH);
        updateTicketCounts(0,0,0,0);updateStatusCounts(0,0,0,0);selectAppearance("ALL");
    }
    // Nhóm
    private TreeGroup group(JPanel pnlNhaThuocCayDanhMucKhoKhung,String name){TreeGroup cmpNhaThuocCayDanhMucKhoNhom=new TreeGroup(name);cacNhomThanhVien.put(name,cmpNhaThuocCayDanhMucKhoNhom);pnlNhaThuocCayDanhMucKhoKhung.add(cmpNhaThuocCayDanhMucKhoNhom);return cmpNhaThuocCayDanhMucKhoNhom;}
    // Thêm trạng thái
    private void addStatus(TreeGroup cmpNhaThuocCayDanhMucKhoNhom2,String key,String title,boolean last){
        JLabel lblNhaThuocCayDanhMucKho0=new JLabel(title+" (0)");trangThaiCacNhanThanhVien.put(key,lblNhaThuocCayDanhMucKho0);
        BranchRow cmpNhaThuocCayDanhMucKhoDong=new BranchRow(key,lblNhaThuocCayDanhMucKho0,last,false,()->{
            chiSoDangChonThanhVien=-1;selectAppearance(key);
            if(batDanhMucDaChon!=null)batDanhMucDaChon.accept(new CategoryFilter(maKhoThanhVien,CategoryFilter.TAT_CA_THANH_VIEN));
            if(trangThaiBoLangNghe!=null)trangThaiBoLangNghe.accept(key);
        });
        cmpNhaThuocCayDanhMucKhoNhom2.pnlNhaThuocCayDanhMucKhoPhanTuCon.add(cmpNhaThuocCayDanhMucKhoDong);
    }
    // Chọn appearance
    private void selectAppearance(String key){
        khoaDaChon=key;
        for(BranchRow cmpNhaThuocCayDanhMucKhoDong2:cacDongThanhVien){cmpNhaThuocCayDanhMucKhoDong2.lblNhaThuocCayDanhMucKho.setForeground(cmpNhaThuocCayDanhMucKhoDong2.khoaThanhVien3.equals(key)?Color.WHITE:Color.BLACK);cmpNhaThuocCayDanhMucKhoDong2.repaint();}
    }
    private final class BranchRow extends JPanel {
        final String khoaThanhVien3;final JLabel lblNhaThuocCayDanhMucKho;final boolean cuoiThanhVien,gocThanhVien;
        BranchRow(String key,JLabel lblNhaThuocCayDanhMucKhoThongTin2,boolean last,boolean root,Runnable clicked){
            super(new BorderLayout());this.khoaThanhVien3=key;this.lblNhaThuocCayDanhMucKho=lblNhaThuocCayDanhMucKhoThongTin2;this.cuoiThanhVien=last;this.gocThanhVien=root;cacDongThanhVien.add(this);
            setOpaque(false);setAlignmentX(LEFT_ALIGNMENT);
            int chieuCao=root?34:32;setPreferredSize(new Dimension(318,chieuCao));setMinimumSize(new Dimension(0,chieuCao));setMaximumSize(new Dimension(Integer.MAX_VALUE,chieuCao));
            lblNhaThuocCayDanhMucKhoThongTin2.setFont(root?VAN_BAN.deriveFont(Font.BOLD):VAN_BAN);lblNhaThuocCayDanhMucKhoThongTin2.setBorder(new EmptyBorder(0,root?32:64,0,2));add(lblNhaThuocCayDanhMucKhoThongTin2,BorderLayout.CENTER);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter chuot=new MouseAdapter(){@Override public void mousePressed(MouseEvent e){if(isEnabled())clicked.run();}};
            addMouseListener(chuot);lblNhaThuocCayDanhMucKhoThongTin2.addMouseListener(chuot);
            getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ENTER"),"select");
            getActionMap().put("select",new AbstractAction(){public void actionPerformed(ActionEvent e){if(isEnabled())clicked.run();}});
        }
        @Override protected void paintComponent(Graphics g){
            g.setColor(khoaThanhVien3.equals(khoaDaChon)?DA_CHON:Color.WHITE);g.fillRect(0,0,getWidth(),getHeight());
            g.setColor(DONG_CHI_TIET);
            if(gocThanhVien){g.drawLine(18,getHeight()/2,28,getHeight()/2);g.drawLine(18,getHeight()/2,18,getHeight());}
            else{g.drawLine(18,0,18,getHeight());g.drawLine(44,0,44,cuoiThanhVien?getHeight()/2:getHeight());g.drawLine(44,getHeight()/2,58,getHeight()/2);}
        }
    }
    private final class TreeGroup extends JPanel {
        final JPanel pnlNhaThuocCayDanhMucKhoPhanTuCon=new JPanel();final JButton btnNhaThuocCayDanhMucKhoTieuDeVien2;
        boolean daMoRong=true;
        TreeGroup(String name){
            setLayout(new BoxLayout(this,BoxLayout.Y_AXIS));setOpaque(false);setAlignmentX(LEFT_ALIGNMENT);
            pnlNhaThuocCayDanhMucKhoPhanTuCon.setLayout(new BoxLayout(pnlNhaThuocCayDanhMucKhoPhanTuCon,BoxLayout.Y_AXIS));pnlNhaThuocCayDanhMucKhoPhanTuCon.setOpaque(false);pnlNhaThuocCayDanhMucKhoPhanTuCon.setAlignmentX(LEFT_ALIGNMENT);
            btnNhaThuocCayDanhMucKhoTieuDeVien2=new JButton(name){
                @Override protected void paintComponent(Graphics g){
                    g.setColor(Color.WHITE);g.fillRect(0,0,getWidth(),getHeight());g.setColor(DONG_CHI_TIET);g.drawLine(18,0,18,getHeight());
                    super.paintComponent(g);
                    g.setColor(new Color(145,145,145));g.setColor(Color.WHITE);g.fillRect(11,9,14,14);g.setColor(Color.GRAY);g.drawRect(11,9,13,13);
                    g.setColor(new Color(70,70,70));g.drawLine(14,15,21,15);if(!daMoRong)g.drawLine(18,12,18,19);
                }
            };
            btnNhaThuocCayDanhMucKhoTieuDeVien2.setFont(VAN_BAN.deriveFont(Font.BOLD));btnNhaThuocCayDanhMucKhoTieuDeVien2.setForeground(Color.BLACK);btnNhaThuocCayDanhMucKhoTieuDeVien2.setHorizontalAlignment(SwingConstants.LEFT);
            btnNhaThuocCayDanhMucKhoTieuDeVien2.setBorder(new EmptyBorder(0,36,0,0));btnNhaThuocCayDanhMucKhoTieuDeVien2.setFocusPainted(false);btnNhaThuocCayDanhMucKhoTieuDeVien2.setContentAreaFilled(false);
            btnNhaThuocCayDanhMucKhoTieuDeVien2.setAlignmentX(LEFT_ALIGNMENT);btnNhaThuocCayDanhMucKhoTieuDeVien2.setPreferredSize(new Dimension(318,32));btnNhaThuocCayDanhMucKhoTieuDeVien2.setMinimumSize(new Dimension(0,32));btnNhaThuocCayDanhMucKhoTieuDeVien2.setMaximumSize(new Dimension(Integer.MAX_VALUE,32));
            btnNhaThuocCayDanhMucKhoTieuDeVien2.addActionListener(e->{daMoRong=!daMoRong;pnlNhaThuocCayDanhMucKhoPhanTuCon.setVisible(daMoRong);btnNhaThuocCayDanhMucKhoTieuDeVien2.repaint();revalidate();repaint();});
            add(btnNhaThuocCayDanhMucKhoTieuDeVien2);add(pnlNhaThuocCayDanhMucKhoPhanTuCon);
        }
        @Override public Dimension getMaximumSize(){return new Dimension(Integer.MAX_VALUE,getPreferredSize().height);}
    }
    // Lấy nhóm bật tắt
    public JButton getGroupToggle(String name){return cacNhomThanhVien.containsKey(name)?cacNhomThanhVien.get(name).btnNhaThuocCayDanhMucKhoTieuDeVien2:null;}
    // Kiểm tra xem có phải nhóm mở rộng
    public boolean isGroupExpanded(String name){return cacNhomThanhVien.containsKey(name)&&cacNhomThanhVien.get(name).daMoRong;}
    // Gán khi trạng thái đang chọn
    public void setOnStatusSelected(Consumer<String> listener){trangThaiBoLangNghe=listener;}
    // Cập nhật trạng thái counts
    public void updateStatusCounts(int active,int cancelled,int exported,int pending){updateStatusCounts(active,cancelled,null,exported,pending);}
    // Cập nhật trạng thái counts
    public void updateStatusCounts(int active,int cancelled,Integer unsent,int exported,int pending){
        String[] cacKhoa={"ACTIVE","CANCELLED","EXPORTED","PENDING"};
        Integer[] cacSoLuong={active,cancelled,exported,pending};String[] cacTen={"Đang sử dụng","Đã hủy","Đã xuất","Chờ duyệt"};
        for(int i=0;i<cacKhoa.length;i++){
            JLabel lblNhaThuocCayDanhMucKhoThongTin = trangThaiCacNhanThanhVien.get(cacKhoa[i]);
            if (lblNhaThuocCayDanhMucKhoThongTin != null) lblNhaThuocCayDanhMucKhoThongTin.setText(cacTen[i]+" ("+(cacSoLuong[i]==null?"—":cacSoLuong[i])+")");
        }
    }
    // Cập nhật phiếu counts
    public void updateTicketCounts(int all,int imports,int retail,int patient){
        soLuongTatCaThanhVien=all;soLuongNhapThanhVien=imports;soLuongXuatThanhVien=retail;soLuongDonThuocThanhVien=patient;
        lblNhaThuocCayDanhMucKhoTatCa.setText("Tất Cả Phiếu ("+all+")");lblNhaThuocCayDanhMucKhoNhap.setText("Nhập nhà cung cấp ("+imports+")");
        lblNhaThuocCayDanhMucKhoXuat.setText("Xuất lẻ ("+retail+")");lblNhaThuocCayDanhMucKhoPrescription.setText("Xuất bệnh nhân ("+patient+")");
    }
    // Cập nhật tiền
    public void updateMoney(BigDecimal imports,BigDecimal returns,BigDecimal retail,BigDecimal retailReturns){
        BigDecimal[] cacGiaTri={imports,returns,retail,retailReturns};
        for(int i=0;i<4;i++)cacTongThanhVien[i].setText(i==3?"—":new java.text.DecimalFormat("#,##0.##'đ'").format(cacGiaTri[i]));
    }
    // Chọn dòng
    public void selectRow(int index){
        if(index<0||index>3)return;chiSoDangChonThanhVien=index;
        selectAppearance(getTicketTypeByIndex(index));
        if(batDanhMucDaChon!=null)batDanhMucDaChon.accept(getSelectedFilter());
    }
    // Chọn nhóm danh mục
    public void selectCategory(String type){
        if(type==null)return;
        switch(type.toUpperCase(Locale.ROOT)){
            case "ALL","TAT_CA"->selectRow(0);case "NHAP_KHO"->selectRow(1);
            case "XUAT_KHO","XUAT_LE"->selectRow(2);case "DON_THUOC","XUAT_BENH_NHAN"->selectRow(3);default->{}
        }
    }
    // Lấy phiếu loại theo vị trí
    public String getTicketTypeByIndex(int index){return switch(index){case 1->CategoryFilter.NHAP_KHO;case 2->CategoryFilter.XUAT_LE;case 3->CategoryFilter.XUAT_BENH_NHAN;default->CategoryFilter.TAT_CA_THANH_VIEN;};}
    // Lấy đang chọn bộ lọc
    public CategoryFilter getSelectedFilter(){return new CategoryFilter(maKhoThanhVien,getTicketTypeByIndex(chiSoDangChonThanhVien));}
    // Lấy đang chọn vị trí
    public int getSelectedIndex(){return chiSoDangChonThanhVien;}
    // Gán kho tiêu đề
    public void setWarehouseTitle(String title){lblNhaThuocCayDanhMucKhoTieuDe.setText(title==null||title.isBlank()?TIEU_DE_MAC_DINH_KHO:title);lblNhaThuocCayDanhMucKhoTieuDe.setToolTipText(lblNhaThuocCayDanhMucKhoTieuDe.getText());}
    // Lấy kho tiêu đề
    public String getWarehouseTitle(){return lblNhaThuocCayDanhMucKhoTieuDe.getText();}
    // Gán kho mã định danh
    public void setWarehouseId(Integer id){maKhoThanhVien=id;}
    // Lấy kho mã định danh
    public Integer getWarehouseId(){return maKhoThanhVien;}
    // Gán kho
    public void setWarehouse(Integer id,String title){setWarehouseId(id);setWarehouseTitle(title);}
    // Gán khi nhóm danh mục đang chọn
    public void setOnCategorySelected(Consumer<CategoryFilter> listener){batDanhMucDaChon=listener;}
    // Lấy khi nhóm danh mục đang chọn
    public Consumer<CategoryFilter> getOnCategorySelected(){return batDanhMucDaChon;}
    // Lấy lbl tiêu đề
    public JLabel getLblTitle(){return lblNhaThuocCayDanhMucKhoTieuDe;}public JLabel getLblAll(){return lblNhaThuocCayDanhMucKhoTatCa;}public JLabel getLblImport(){return lblNhaThuocCayDanhMucKhoNhap;}
    // Lấy lbl xuất
    public JLabel getLblExport(){return lblNhaThuocCayDanhMucKhoXuat;}public JLabel getLblPrescription(){return lblNhaThuocCayDanhMucKhoPrescription;}
    // Lấy dòng tất cả các phiếu
    public JPanel getRowAllTickets(){return cmpNhaThuocCayDanhMucKhoDongTatCaPhieu;}public JPanel getRowImport(){return cmpNhaThuocCayDanhMucKhoDongNhap;}public JPanel getRowImportReplenish(){return cmpNhaThuocCayDanhMucKhoDongNhap;}
    // Lấy dòng xuất
    public JPanel getRowExport(){return cmpNhaThuocCayDanhMucKhoDongXuat;}public JPanel getRowPrescription(){return cmpNhaThuocCayDanhMucKhoDongDonThuoc;}
    // Lấy tất cả số lượng
    public int getAllCount(){return soLuongTatCaThanhVien;}public int getImportCount(){return soLuongNhapThanhVien;}public int getExportCount(){return soLuongXuatThanhVien;}public int getPrescriptionCount(){return soLuongDonThuocThanhVien;}
}
