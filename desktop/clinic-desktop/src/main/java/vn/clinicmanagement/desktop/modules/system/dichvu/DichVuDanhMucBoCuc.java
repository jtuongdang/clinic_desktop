package vn.clinicmanagement.desktop.modules.system.dichvu;


import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.*;
import javax.swing.table.*;
import javax.swing.tree.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import static vn.clinicmanagement.desktop.modules.system.dichvu.DichVuBieuTuong.Kind.*;

/** Service-list reference content: 1586 x 960, toolbar 80, tree 312, separator 3. */
public final class DichVuDanhMucBoCuc {
    public final JButton btnHeThongDichVuDanhMuc=tool("",MENU),btnHeThongDichVuDanhMucCapNhatGia=tool("Cập nhật Giá",PRICE),btnHeThongDichVuDanhMucLamMoi=tool("Làm Mới",REFRESH),btnHeThongDichVuDanhMucThem=tool("Thêm",ADD),
            btnHeThongDichVuDanhMucAnhXaDvkt=tool("Ánh Xạ DVKT",MAP),btnHeThongDichVuDanhMucAnhXaCongKham=tool("Ánh Xạ Công Khám",MAP),btnHeThongDichVuDanhMucAnhXaNgayGiuong=tool("Ánh Xạ Ngày Giường",MAP),
            btnHeThongDichVuDanhMucLen=tool("Lên",UP),btnHeThongDichVuDanhMucXuong=tool("Xuống",DOWN),btnHeThongDichVuDanhMucLuuThuTu=tool("Lưu Thứ Tự",SAVE),btnHeThongDichVuDanhMucTimKiem=inline("",SEARCH);
    public final JTextField txtHeThongDichVuDanhMucTuKhoa=new JTextField();
    public final JTree treHeThongDichVuDanhMuc=new JTree(new DefaultMutableTreeNode("Tất Cả Dịch Vụ (0)")) {
        @Override protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();
            g.setColor(new Color(135,135,135));g.setStroke(new BasicStroke(1,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER,1,new float[]{1,2},0));
            Rectangle hienThi=getVisibleRect();
            for(int dong=1;dong<getRowCount();dong++){
                Rectangle r=getRowBounds(dong);if(!r.intersects(hienThi))continue;
                TreePath duongDan=getPathForRow(dong);
                if(duongDan.getPathCount()==3){
                    int x=r.x-px(12),giua=r.y+r.height/2;
                    var nutCay=(DefaultMutableTreeNode)duongDan.getLastPathComponent();
                    g.drawLine(x,r.y,x,nutCay.getNextSibling()==null?giua:r.y+r.height);g.drawLine(x,giua,r.x-px(3),giua);
                }
            }
            if(isRowSelected(0)&&getRowCount()>0){
                Rectangle r=getRowBounds(0);g.setColor(new Color(0,143,250));g.fillRect(0,r.y,getWidth(),r.height);
                g.setFont(UngDungPhongChu.DICH_VU_DANH_MUC_DAM.deriveFont((float)(13*tyLeThanhVien)));g.setColor(Color.WHITE);
                g.drawString(getModel().getRoot().toString(),px(26),r.y+(r.height-g.getFontMetrics().getHeight())/2+g.getFontMetrics().getAscent());
                g.setStroke(new BasicStroke(1));g.drawLine(px(10),r.y+r.height/2,px(20),r.y+r.height/2);
            }g.dispose();
        }
    };
    public final JTable tblHeThongDichVuDanhMuc;
    public final JSplitPane splHeThongDichVuDanhMucTach;
    public final JLabel lblHeThongDichVuDanhMucTrangThaiVien2=new JLabel(" ");
    public final JPanel pnlHeThongDichVuDanhMucChanTrang=new JPanel(new BorderLayout());
    public final JPanel pnlHeThongDichVuDanhMucCongCu;
    public final JPanel pnlHeThongDichVuDanhMucTimKiem=new JPanel(new BorderLayout());
    private final JScrollPane scrHeThongDichVuDanhMucCay,scrHeThongDichVuDanhMucBang;
    private final DichVuDanhMucMoHinh moHinhThanhVien;
    private double tyLeThanhVien=1;
    public DichVuDanhMucBoCuc(JPanel pnlHeThongDichVuDanhMucKhungChua2,DichVuDanhMucMoHinh model){
        this.moHinhThanhVien=model;pnlHeThongDichVuDanhMucKhungChua2.setLayout(new BorderLayout());pnlHeThongDichVuDanhMucKhungChua2.setBackground(Color.WHITE);pnlHeThongDichVuDanhMucKhungChua2.setPreferredSize(new Dimension(1586,960));
        pnlHeThongDichVuDanhMucCongCu=new JPanel(null){
            @Override public void doLayout(){
                place(btnHeThongDichVuDanhMuc,3,6,65,68);place(btnHeThongDichVuDanhMucCapNhatGia,75,4,105,72);place(btnHeThongDichVuDanhMucLamMoi,194,4,82,72);place(btnHeThongDichVuDanhMucThem,292,4,70,72);
                place(btnHeThongDichVuDanhMucAnhXaDvkt,383,4,112,72);place(btnHeThongDichVuDanhMucAnhXaCongKham,502,4,153,72);place(btnHeThongDichVuDanhMucAnhXaNgayGiuong,662,4,170,72);
                place(btnHeThongDichVuDanhMucLen,1251,4,90,72);place(btnHeThongDichVuDanhMucXuong,1347,4,90,72);place(btnHeThongDichVuDanhMucLuuThuTu,1452,4,129,72);
            }
            // Đặt vị trí
            private void place(Component c,int x,int y,int w,int h){c.setBounds(px(x),px(y),px(w),px(h));}
        };
        pnlHeThongDichVuDanhMucCongCu.setBackground(new Color(250,250,250));pnlHeThongDichVuDanhMucCongCu.setBorder(new MatteBorder(0,0,1,0,new Color(170,170,170)));
        for(JButton btnHeThongDichVuDanhMucThaoTac5:List.of(btnHeThongDichVuDanhMuc,btnHeThongDichVuDanhMucCapNhatGia,btnHeThongDichVuDanhMucLamMoi,btnHeThongDichVuDanhMucThem,btnHeThongDichVuDanhMucAnhXaDvkt,btnHeThongDichVuDanhMucAnhXaCongKham,btnHeThongDichVuDanhMucAnhXaNgayGiuong,btnHeThongDichVuDanhMucLen,btnHeThongDichVuDanhMucXuong,btnHeThongDichVuDanhMucLuuThuTu))pnlHeThongDichVuDanhMucCongCu.add(btnHeThongDichVuDanhMucThaoTac5);
        pnlHeThongDichVuDanhMucKhungChua2.add(pnlHeThongDichVuDanhMucCongCu,BorderLayout.NORTH);
        for(JButton btnHeThongDichVuDanhMucThaoTac4:List.of(btnHeThongDichVuDanhMucAnhXaDvkt,btnHeThongDichVuDanhMucAnhXaCongKham,btnHeThongDichVuDanhMucAnhXaNgayGiuong)) {
            btnHeThongDichVuDanhMucThaoTac4.setEnabled(false);
            btnHeThongDichVuDanhMucThaoTac4.setVisible(false);
        }
        btnHeThongDichVuDanhMucCapNhatGia.setToolTipText("Cập nhật bảng giá dịch vụ đang chọn trong CSDL");
        btnHeThongDichVuDanhMucThem.setToolTipText("Thêm mới dịch vụ kỹ thuật vào CSDL");
        treHeThongDichVuDanhMuc.setRootVisible(true);treHeThongDichVuDanhMuc.setShowsRootHandles(true);treHeThongDichVuDanhMuc.setBorder(new EmptyBorder(0,1,0,0));
        treHeThongDichVuDanhMuc.putClientProperty("JTree.lineStyle","Angled");
        treHeThongDichVuDanhMuc.setUI(new BasicTreeUI(){
            @Override protected int getRowX(int row,int depth){return px(depth*24);}
            @Override protected void paintExpandControl(Graphics g,Rectangle clip,Insets insets,Rectangle bounds,TreePath path,int row,boolean expanded,boolean visited,boolean leaf){
                if(leaf)return;
                int kichThuoc=Math.max(8,px(10)),x=bounds.x-px(15),y=bounds.y+(bounds.height-kichThuoc)/2;
                g.setColor(Color.WHITE);g.fillRect(x,y,kichThuoc,kichThuoc);g.setColor(new Color(100,100,100));g.drawRect(x,y,kichThuoc,kichThuoc);
                g.drawLine(x+2,y+kichThuoc/2,x+kichThuoc-2,y+kichThuoc/2);if(!expanded)g.drawLine(x+kichThuoc/2,y+2,x+kichThuoc/2,y+kichThuoc-2);
            }
        });
        treHeThongDichVuDanhMuc.setCellRenderer(new DefaultTreeCellRenderer(){
            @Override public Component getTreeCellRendererComponent(JTree treHeThongDichVuDanhMucDanhMuc,Object value,boolean selected,boolean expanded,boolean leaf,int row,boolean focus){
                super.getTreeCellRendererComponent(treHeThongDichVuDanhMucDanhMuc,value,selected,expanded,leaf,row,false);
                setLeafIcon(null);setOpenIcon(null);setClosedIcon(null);setIcon(null);
                setFont(UngDungPhongChu.DICH_VU_DANH_MUC_DAM.deriveFont((float)(13*tyLeThanhVien)));
                setBackgroundSelectionColor(new Color(0,143,250));setTextSelectionColor(Color.WHITE);setBorderSelectionColor(new Color(0,143,250));return this;
            }
        });
        scrHeThongDichVuDanhMucCay=scroll(treHeThongDichVuDanhMuc);scrHeThongDichVuDanhMucCay.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        tblHeThongDichVuDanhMuc=new JTable(model){
            @Override protected void paintComponent(Graphics graphics){
                super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();
                Rectangle cat=g.getClipBounds();
                for(int dong=0;dong<model.getRowCount();dong++){
                    var phanTu=model.row(dong);if(phanTu.kind()==DichVuDanhMucMoHinh.Kind.ITEM)continue;
                    Rectangle r=getCellRect(dong,0,true);if(cat!=null&&!r.intersects(cat))continue;
                    g.setColor(isRowSelected(dong)?getSelectionBackground():dong%2==0?Color.WHITE:new Color(246,246,247));g.fillRect(0,r.y,getWidth(),r.height);
                    g.setColor(isRowSelected(dong)?Color.WHITE:Color.BLACK);g.setFont(UngDungPhongChu.DICH_VU_DANH_MUC_DAM.deriveFont((float)(13*tyLeThanhVien)));
                    g.drawString(phanTu.title(),px(28+phanTu.depth()*24),r.y+(r.height-g.getFontMetrics().getHeight())/2+g.getFontMetrics().getAscent());
                    int x=px(9+phanTu.depth()*24),giua=r.y+r.height/2,kichThuoc=px(10);
                    g.setStroke(new BasicStroke(1));g.setColor(Color.WHITE);g.fillRect(x,giua-kichThuoc/2,kichThuoc,kichThuoc);
                    g.setColor(new Color(100,110,125));g.drawRect(x,giua-kichThuoc/2,kichThuoc,kichThuoc);g.drawLine(x+2,giua,x+kichThuoc-2,giua);
                    if(!model.expanded(phanTu))g.drawLine(x+kichThuoc/2,giua-kichThuoc/2+2,x+kichThuoc/2,giua+kichThuoc/2-2);
                    g.setColor(new Color(185,187,193));g.drawLine(0,r.y+r.height-1,getWidth(),r.y+r.height-1);
                }g.dispose();
            }
        };tblHeThongDichVuDanhMuc.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);tblHeThongDichVuDanhMuc.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblHeThongDichVuDanhMuc.setShowGrid(true);tblHeThongDichVuDanhMuc.setGridColor(new Color(185,187,193));tblHeThongDichVuDanhMuc.setIntercellSpacing(new Dimension(1,1));
        tblHeThongDichVuDanhMuc.setSelectionBackground(new Color(0,143,250));tblHeThongDichVuDanhMuc.setSelectionForeground(Color.WHITE);
        tblHeThongDichVuDanhMuc.setDefaultRenderer(Object.class,new RowRenderer());
        tblHeThongDichVuDanhMuc.getTableHeader().setReorderingAllowed(false);
        tblHeThongDichVuDanhMuc.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable tblHeThongDichVuDanhMucDanhSach,Object v,boolean s,boolean f,int r,int c){
                super.getTableCellRendererComponent(tblHeThongDichVuDanhMucDanhSach,v,false,false,r,c);setFont(UngDungPhongChu.DICH_VU_TIEU_DE.deriveFont((float)(13*tyLeThanhVien)));setBackground(Color.WHITE);setForeground(Color.BLACK);
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0,0,1,1,new Color(218,218,218)),new EmptyBorder(0,px(8),0,0)));return this;
            }
        });
        scrHeThongDichVuDanhMucBang=scroll(tblHeThongDichVuDanhMuc);scrHeThongDichVuDanhMucBang.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrHeThongDichVuDanhMucBang.setColumnHeaderView(tblHeThongDichVuDanhMuc.getTableHeader());
        txtHeThongDichVuDanhMucTuKhoa.setBackground(new Color(255,255,204));txtHeThongDichVuDanhMucTuKhoa.setBorder(BorderFactory.createLineBorder(new Color(150,150,135)));
        txtHeThongDichVuDanhMucTuKhoa.setMargin(new Insets(0,7,0,7));
        txtHeThongDichVuDanhMucTuKhoa.setUI(new BasicTextFieldUI(){
            @Override protected void paintSafely(Graphics g){super.paintSafely(g);
                if(txtHeThongDichVuDanhMucTuKhoa.getText().isEmpty()&&!txtHeThongDichVuDanhMucTuKhoa.isFocusOwner()){g.setColor(Color.BLACK);g.setFont(txtHeThongDichVuDanhMucTuKhoa.getFont());g.drawString("Tìm kiếm (Ctrl+F)",7,(txtHeThongDichVuDanhMucTuKhoa.getHeight()-g.getFontMetrics().getHeight())/2+g.getFontMetrics().getAscent());}
            }
        });btnHeThongDichVuDanhMucTimKiem.setBorder(new LineBorder(new Color(170,170,170)));
        pnlHeThongDichVuDanhMucTimKiem.setBackground(Color.WHITE);pnlHeThongDichVuDanhMucTimKiem.setBorder(new EmptyBorder(1,0,2,0));pnlHeThongDichVuDanhMucTimKiem.add(txtHeThongDichVuDanhMucTuKhoa);pnlHeThongDichVuDanhMucTimKiem.add(btnHeThongDichVuDanhMucTimKiem,BorderLayout.EAST);
        JPanel pnlHeThongDichVuDanhMucPhai=new JPanel(new BorderLayout());pnlHeThongDichVuDanhMucPhai.setMinimumSize(new Dimension());pnlHeThongDichVuDanhMucPhai.add(pnlHeThongDichVuDanhMucTimKiem,BorderLayout.NORTH);pnlHeThongDichVuDanhMucPhai.add(scrHeThongDichVuDanhMucBang);
        scrHeThongDichVuDanhMucCay.setMinimumSize(new Dimension());splHeThongDichVuDanhMucTach=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,scrHeThongDichVuDanhMucCay,pnlHeThongDichVuDanhMucPhai);
        splHeThongDichVuDanhMucTach.setDividerSize(3);splHeThongDichVuDanhMucTach.setBorder(new MatteBorder(0,1,1,1,new Color(120,160,165)));splHeThongDichVuDanhMucTach.setResizeWeight(312.0/1586);pnlHeThongDichVuDanhMucKhungChua2.add(splHeThongDichVuDanhMucTach);
        pnlHeThongDichVuDanhMucChanTrang.setBackground(Color.WHITE);pnlHeThongDichVuDanhMucChanTrang.setBorder(new EmptyBorder(3,9,2,9));lblHeThongDichVuDanhMucTrangThaiVien2.setVerticalAlignment(SwingConstants.CENTER);pnlHeThongDichVuDanhMucChanTrang.add(lblHeThongDichVuDanhMucTrangThaiVien2);pnlHeThongDichVuDanhMucKhungChua2.add(pnlHeThongDichVuDanhMucChanTrang,BorderLayout.SOUTH);
        btnHeThongDichVuDanhMucLuuThuTu.setToolTipText("Lưu thứ tự hiển thị trên máy này");
    }
    // Xử lý scale
    public double scale(){return tyLeThanhVien;}
    // Đổi kích thước
    public void resize(JPanel pnlHeThongDichVuDanhMucKhungChua){
        tyLeThanhVien=Math.max(.5,pnlHeThongDichVuDanhMucKhungChua.getWidth()/1586.0);
        Font thuong=UngDungPhongChu.DICH_VU_DANH_MUC.deriveFont((float)(13*tyLeThanhVien));
        pnlHeThongDichVuDanhMucCongCu.setPreferredSize(new Dimension(0,px(80)));pnlHeThongDichVuDanhMucChanTrang.setPreferredSize(new Dimension(0,lblHeThongDichVuDanhMucTrangThaiVien2.getText().isBlank()?0:px(26)));
        pnlHeThongDichVuDanhMucTimKiem.setPreferredSize(new Dimension(0,px(30)));btnHeThongDichVuDanhMucTimKiem.setPreferredSize(new Dimension(px(26),0));
        txtHeThongDichVuDanhMucTuKhoa.setFont(thuong);lblHeThongDichVuDanhMucTrangThaiVien2.setFont(thuong);treHeThongDichVuDanhMuc.setFont(thuong);treHeThongDichVuDanhMuc.setRowHeight(px(23));tblHeThongDichVuDanhMuc.setFont(thuong);tblHeThongDichVuDanhMuc.setRowHeight(px(23));
        tblHeThongDichVuDanhMuc.getTableHeader().setPreferredSize(new Dimension(0,px(28)));
        for(JButton btnHeThongDichVuDanhMucThaoTac2:List.of(btnHeThongDichVuDanhMuc,btnHeThongDichVuDanhMucCapNhatGia,btnHeThongDichVuDanhMucLamMoi,btnHeThongDichVuDanhMucThem,btnHeThongDichVuDanhMucAnhXaDvkt,btnHeThongDichVuDanhMucAnhXaCongKham,btnHeThongDichVuDanhMucAnhXaNgayGiuong,btnHeThongDichVuDanhMucLen,btnHeThongDichVuDanhMucXuong,btnHeThongDichVuDanhMucLuuThuTu,btnHeThongDichVuDanhMucTimKiem)){
            btnHeThongDichVuDanhMucThaoTac2.setFont(UngDungPhongChu.DICH_VU_CONG_CU.deriveFont((float)(12*tyLeThanhVien)));var bieuTuong=(DichVuBieuTuong)btnHeThongDichVuDanhMucThaoTac2.getIcon();btnHeThongDichVuDanhMucThaoTac2.setIcon(new DichVuBieuTuong(bieuTuong.kind(),px(btnHeThongDichVuDanhMucThaoTac2==btnHeThongDichVuDanhMucTimKiem?19:btnHeThongDichVuDanhMucThaoTac2==btnHeThongDichVuDanhMucLuuThuTu?30:btnHeThongDichVuDanhMucThaoTac2==btnHeThongDichVuDanhMucLen||btnHeThongDichVuDanhMucThaoTac2==btnHeThongDichVuDanhMucXuong?28:28)));btnHeThongDichVuDanhMucThaoTac2.setDisabledIcon(btnHeThongDichVuDanhMucThaoTac2.getIcon());
        }
        int[] cacDoRong={213,195,396,76,118,116,114};for(int i=0;i<cacDoRong.length;i++){var c=tblHeThongDichVuDanhMuc.getColumnModel().getColumn(i);c.setMinWidth(0);c.setPreferredWidth(px(cacDoRong[i]));c.setWidth(px(cacDoRong[i]));}
        for(JScrollPane scrHeThongDichVuDanhMucCuon:List.of(scrHeThongDichVuDanhMucCay,scrHeThongDichVuDanhMucBang))scrHeThongDichVuDanhMucCuon.getVerticalScrollBar().setPreferredSize(new Dimension(px(18),0));
        splHeThongDichVuDanhMucTach.setDividerLocation(px(312));
    }
    // Xử lý px
    private int px(int n){return Math.max(1,(int)Math.round(n*tyLeThanhVien));}
    private final class RowRenderer extends DefaultTableCellRenderer {
        private DichVuDanhMucMoHinh.Row dongThanhVien;
        private int cotThanhVien, chiSoDong;
        @Override public Component getTableCellRendererComponent(JTable tblHeThongDichVuDanhMucDanhSach2,Object value,boolean selected,boolean focus,int r,int c){
            super.getTableCellRendererComponent(tblHeThongDichVuDanhMucDanhSach2,value,selected,false,r,c);dongThanhVien=moHinhThanhVien.row(r);cotThanhVien=c;chiSoDong=r;
            setFont(dongThanhVien.kind()==DichVuDanhMucMoHinh.Kind.ITEM?tblHeThongDichVuDanhMucDanhSach2.getFont():UngDungPhongChu.DICH_VU_DANH_MUC_DAM.deriveFont((float)(13*tyLeThanhVien)));
            setBackground(selected?tblHeThongDichVuDanhMucDanhSach2.getSelectionBackground():r%2==0?Color.WHITE:new Color(246,246,247));setForeground(selected?Color.WHITE:Color.BLACK);
            setHorizontalAlignment(SwingConstants.LEFT);
            setHorizontalAlignment(c>=4?SwingConstants.RIGHT:c==3?SwingConstants.CENTER:SwingConstants.LEFT);
            if(value instanceof java.math.BigDecimal so){var dinhDang=java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("vi-VN"));dinhDang.setMaximumFractionDigits(2);setText(dinhDang.format(so));}
            setBorder(new EmptyBorder(0,c==0?px(28+dongThanhVien.depth()*24):px(8),0,px(6)));setToolTipText(value==null?null:value.toString());return this;
        }
        @Override protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);if(cotThanhVien!=0||dongThanhVien==null)return;
            Graphics2D g=(Graphics2D)graphics.create();int giua=getHeight()/2,x=px(9+dongThanhVien.depth()*24);
            g.setColor(new Color(130,145,173));g.setStroke(new BasicStroke(1,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER,1,new float[]{1,2},0));
            if(dongThanhVien.depth()>0){
                boolean nutLa=dongThanhVien.kind()==DichVuDanhMucMoHinh.Kind.ITEM;
                int cha=nutLa?x+px(1):x-px(16);
                boolean nutCungCapKeTiep=nutLa&&chiSoDong+1<moHinhThanhVien.getRowCount()&&moHinhThanhVien.row(chiSoDong+1).kind()==DichVuDanhMucMoHinh.Kind.ITEM
                        &&moHinhThanhVien.row(chiSoDong+1).group().equals(dongThanhVien.group())&&moHinhThanhVien.row(chiSoDong+1).category().equals(dongThanhVien.category());
                g.drawLine(cha,0,cha,nutCungCapKeTiep?getHeight():giua);g.drawLine(cha,giua,x+px(nutLa?14:5),giua);
            }
            if(dongThanhVien.kind()!=DichVuDanhMucMoHinh.Kind.ITEM){
                int kichThuoc=px(10);g.setStroke(new BasicStroke(1));g.setColor(Color.WHITE);g.fillRect(x,giua-kichThuoc/2,kichThuoc,kichThuoc);
                g.setColor(dongThanhVien.kind()==DichVuDanhMucMoHinh.Kind.CATEGORY?new Color(50,90,235):new Color(90,90,90));g.drawRect(x,giua-kichThuoc/2,kichThuoc,kichThuoc);
                g.drawLine(x+2,giua,x+kichThuoc-2,giua);if(!moHinhThanhVien.expanded(dongThanhVien))g.drawLine(x+kichThuoc/2,giua-kichThuoc/2+2,x+kichThuoc/2,giua+kichThuoc/2-2);
            }g.dispose();
        }
    }
    // Xử lý tool
    private static JButton tool(String text,DichVuBieuTuong.Kind kind){
        JButton btnHeThongDichVuDanhMucThaoTac=inline(text,kind);btnHeThongDichVuDanhMucThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);btnHeThongDichVuDanhMucThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);btnHeThongDichVuDanhMucThaoTac.setIconTextGap(4);return btnHeThongDichVuDanhMucThaoTac;
    }
    // Xử lý nội tuyến
    private static JButton inline(String text,DichVuBieuTuong.Kind kind){
        JButton btnHeThongDichVuDanhMucThaoTac3=new JButton(text,new DichVuBieuTuong(kind,34));btnHeThongDichVuDanhMucThaoTac3.setFont(UngDungPhongChu.DICH_VU_DANH_MUC);
        btnHeThongDichVuDanhMucThaoTac3.setContentAreaFilled(false);btnHeThongDichVuDanhMucThaoTac3.setFocusPainted(false);btnHeThongDichVuDanhMucThaoTac3.setBorder(new EmptyBorder(0,0,0,0));return btnHeThongDichVuDanhMucThaoTac3;
    }
    // Cuộn tới
    private static JScrollPane scroll(Component view){
        JScrollPane scrHeThongDichVuDanhMucKhung=new JScrollPane(view);scrHeThongDichVuDanhMucKhung.setBorder(null);scrHeThongDichVuDanhMucKhung.getViewport().setBackground(Color.WHITE);
        scrHeThongDichVuDanhMucKhung.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scrHeThongDichVuDanhMucKhung.getVerticalScrollBar().setUI(new BasicScrollBarUI(){
            @Override protected void configureScrollBarColors(){trackColor=new Color(244,244,244);thumbColor=new Color(194,194,194);}
            @Override protected JButton createDecreaseButton(int direction){return new BasicArrowButton(direction);}
            @Override protected JButton createIncreaseButton(int direction){return new BasicArrowButton(direction);}
            @Override protected void paintThumb(Graphics g,JComponent cmpHeThongDichVuDanhMucThanhPhan,Rectangle r){g.setColor(thumbColor);g.fillRect(r.x,r.y,r.width,r.height);}
        });return scrHeThongDichVuDanhMucKhung;
    }
}
