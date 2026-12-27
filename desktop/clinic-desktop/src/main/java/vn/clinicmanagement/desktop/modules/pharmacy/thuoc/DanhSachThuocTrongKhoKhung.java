package vn.clinicmanagement.desktop.modules.pharmacy.thuoc;

import vn.clinicmanagement.application.inventory.handler.DanhSachNhaThuocHandler;

import vn.clinicmanagement.application.inventory.config.CapNhatDanhMucThuocDichVu;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Thuoc;
import vn.clinicmanagement.desktop.modules.pharmacy.NhaThuocCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Danh mục thuốc mở từ Kho Nhà Thuốc; bố cục gọn, tự phân bổ cột theo chiều rộng màn hình. */
public final class DanhSachThuocTrongKhoKhung extends JPanel {
    private static final Font VAN_BAN = new Font("Arial",Font.PLAIN,14);
    private static final int[] CAC_CHIEU_RONG_COT_TOI_THIEU={68,92,140,110,72,64,54,64,80,64,78,60,72};
    private static final int CHIEU_RONG_BANG_TOI_THIEU=Arrays.stream(CAC_CHIEU_RONG_COT_TOI_THIEU).sum();
    private int chieuRongVuaKhungThanhVien=-1;
    private static final Color LUOI = new Color(207,212,220), XANH_DUONG = new Color(0,143,255);
    private static final List<String> CAC_NHOM = List.of("Thuốc viên","Thuốc khác","Thuốc Hen","Thuốc Hô Hấp","Thuốc Kháng Viêm",
            "Thuốc Hạ Nhiệt - Giảm Đau","Thuốc Nhỏ Mũi","Thuốc Nhỏ Tai","Thuốc Dị Ứng","Thuốc Tiêu Hóa","Thuốc Kháng Sinh");
    private final INhaThuocDanhSachRepository docThanhVien;
    private final NhaThuocCompositionRoot.Services cacDichVuThanhVien;
    private final Integer maKhoThanhVien;
    private final JPanel pnlNhaThuocDanhSachThuocTrongBen = new JPanel();
    private final JTextField txtNhaThuocDanhSachThuocTrongTimKiem = new JTextField();
    private final JCheckBox chkNhaThuocDanhSachThuocTrongHienThiTongHop = new JCheckBox("Hiển thị tổng hợp");
    private final JComboBox<String> cmpNhaThuocDanhSachThuocTrongKhoBoLoc = new JComboBox<>(new String[]{"Tất cả kho"});
    private final JComboBox<String> cmpNhaThuocDanhSachThuocTrongHanDungBoLoc = new JComboBox<>(new String[]{"Tất cả HSD","Sắp hết hạn (≤ 90 ngày)","Đã hết hạn","Hết tồn (= 0)"});
    private final JLabel lblNhaThuocDanhSachThuocTrongThongBaoVien2 = new JLabel();
    private final JButton btnNhaThuocDanhSachThuocTrongLamMoi, btnNhaThuocDanhSachThuocTrongThem, btnNhaThuocDanhSachThuocTrongChinhSua, btnNhaThuocDanhSachThuocTrongTonKhoThe, btnNhaThuocDanhSachThuocTrongXuat, btnNhaThuocDanhSachThuocTrongAnhXaYHocHienDai, btnNhaThuocDanhSachThuocTrongAnhXaYHocCoTruyen;
    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblNhaThuocDanhSachThuocTrongKho;
    private final List<Thuoc> daHienThi = new ArrayList<>();
    private List<Thuoc> tatCaThanhVien = List.of();
    private final List<Thuoc> tatCaDaLoc=new ArrayList<>();
    private final vn.clinicmanagement.desktop.core.components.ThanhPhanTrang thanhPhanTrangThuoc=
            new vn.clinicmanagement.desktop.core.components.ThanhPhanTrang(50,false);
    private String nhomDaChon;
    private String baoHiemBoLoc;
    private boolean cacNhomDaMoRong=true,baoHiemDaMoRong=true;
    private long theHeThanhVien;
    private SwingWorker<List<Thuoc>,Void> taiTacVuNen;

    public DanhSachThuocTrongKhoKhung(INhaThuocDanhSachRepository read,NhaThuocCompositionRoot.Services services,Integer warehouseId){
        super(new BorderLayout());this.docThanhVien=read;this.cacDichVuThanhVien=services;this.maKhoThanhVien=warehouseId;
        setPreferredSize(new Dimension(1240,680));setBackground(Color.WHITE);
        JPanel pnlNhaThuocDanhSachThuocTrongCongCu = new JPanel(new FlowLayout(FlowLayout.LEFT,0,0));
        pnlNhaThuocDanhSachThuocTrongCongCu.setBackground(new Color(248,248,248));pnlNhaThuocDanhSachThuocTrongCongCu.setPreferredSize(new Dimension(100,56));
        JButton btnNhaThuocDanhSachThuocTrongTrinhDon=tool("Menu","menu",48);btnNhaThuocDanhSachThuocTrongLamMoi=tool("Làm Mới","refresh",70);btnNhaThuocDanhSachThuocTrongThem=tool("Thêm","add",56);
        btnNhaThuocDanhSachThuocTrongChinhSua=tool("Sửa","edit",52);btnNhaThuocDanhSachThuocTrongTonKhoThe=tool("Thẻ Kho","card",66);btnNhaThuocDanhSachThuocTrongXuat=tool("Xuất CSV","export",72);
        btnNhaThuocDanhSachThuocTrongAnhXaYHocHienDai=tool("<html><center>Ánh Xạ Danh Mục<br>Thuốc Tân Dược</center></html>","map",150);
        btnNhaThuocDanhSachThuocTrongAnhXaYHocCoTruyen=tool("<html><center>Ánh Xạ Danh Mục<br>Học Cổ Truyền</center></html>","map",154);
        pnlNhaThuocDanhSachThuocTrongCongCu.add(btnNhaThuocDanhSachThuocTrongTrinhDon);pnlNhaThuocDanhSachThuocTrongCongCu.add(btnNhaThuocDanhSachThuocTrongLamMoi);pnlNhaThuocDanhSachThuocTrongCongCu.add(btnNhaThuocDanhSachThuocTrongThem);pnlNhaThuocDanhSachThuocTrongCongCu.add(btnNhaThuocDanhSachThuocTrongChinhSua);pnlNhaThuocDanhSachThuocTrongCongCu.add(btnNhaThuocDanhSachThuocTrongTonKhoThe);pnlNhaThuocDanhSachThuocTrongCongCu.add(btnNhaThuocDanhSachThuocTrongXuat);pnlNhaThuocDanhSachThuocTrongCongCu.add(btnNhaThuocDanhSachThuocTrongAnhXaYHocHienDai);pnlNhaThuocDanhSachThuocTrongCongCu.add(btnNhaThuocDanhSachThuocTrongAnhXaYHocCoTruyen);
        chkNhaThuocDanhSachThuocTrongHienThiTongHop.setFont(VAN_BAN);chkNhaThuocDanhSachThuocTrongHienThiTongHop.setOpaque(false);chkNhaThuocDanhSachThuocTrongHienThiTongHop.setBorder(new CompoundBorder(new LineBorder(Color.GRAY),new EmptyBorder(7,4,7,4)));
        chkNhaThuocDanhSachThuocTrongHienThiTongHop.setPreferredSize(new Dimension(145,44));chkNhaThuocDanhSachThuocTrongHienThiTongHop.setBorderPainted(true);pnlNhaThuocDanhSachThuocTrongCongCu.add(chkNhaThuocDanhSachThuocTrongHienThiTongHop);lblNhaThuocDanhSachThuocTrongThongBaoVien2.setFont(VAN_BAN.deriveFont(12f));pnlNhaThuocDanhSachThuocTrongCongCu.add(lblNhaThuocDanhSachThuocTrongThongBaoVien2);
        JPopupMenu pumNhaThuocDanhSachThuocTrongHanhDong=new JPopupMenu();
        JMenuItem mniNhaThuocDanhSachThuocTrongSuaThongTinThuocDayDu=new JMenuItem("Sửa thông tin thuốc đầy đủ");mniNhaThuocDanhSachThuocTrongSuaThongTinThuocDayDu.addActionListener(e->editFullDrug());pumNhaThuocDanhSachThuocTrongHanhDong.add(mniNhaThuocDanhSachThuocTrongSuaThongTinThuocDayDu);
        JMenuItem mniNhaThuocDanhSachThuocTrongThongTinPhanLoaiBHYT=new JMenuItem("Thông tin phân loại / BHYT");mniNhaThuocDanhSachThuocTrongThongTinPhanLoaiBHYT.addActionListener(e->editMetadata(false));pumNhaThuocDanhSachThuocTrongHanhDong.add(mniNhaThuocDanhSachThuocTrongThongTinPhanLoaiBHYT);
        JMenuItem mniNhaThuocDanhSachThuocTrongXemTheKhoLichSu2=new JMenuItem("Xem thẻ kho (Lịch sử nhập/xuất)");mniNhaThuocDanhSachThuocTrongXemTheKhoLichSu2.addActionListener(e->openNhaThuocTheKhoThuocDaChon());pumNhaThuocDanhSachThuocTrongHanhDong.add(mniNhaThuocDanhSachThuocTrongXemTheKhoLichSu2);
        JMenuItem mniNhaThuocDanhSachThuocTrongKhoaThuocNgungSuDung2=new JMenuItem("Khóa thuốc (Ngừng sử dụng)");mniNhaThuocDanhSachThuocTrongKhoaThuocNgungSuDung2.addActionListener(e->toggleDrugActive(false));pumNhaThuocDanhSachThuocTrongHanhDong.add(mniNhaThuocDanhSachThuocTrongKhoaThuocNgungSuDung2);
        JMenuItem mniNhaThuocDanhSachThuocTrongMoKhoaThuoc2=new JMenuItem("Mở khóa thuốc");mniNhaThuocDanhSachThuocTrongMoKhoaThuoc2.addActionListener(e->toggleDrugActive(true));pumNhaThuocDanhSachThuocTrongHanhDong.add(mniNhaThuocDanhSachThuocTrongMoKhoaThuoc2);
        JMenuItem mniNhaThuocDanhSachThuocTrongXuatDanhSachDangLoc=new JMenuItem("Xuất CSV danh sách đang lọc");mniNhaThuocDanhSachThuocTrongXuatDanhSachDangLoc.addActionListener(e->issueNhaThuocDanhSachThuocCsv());pumNhaThuocDanhSachThuocTrongHanhDong.add(mniNhaThuocDanhSachThuocTrongXuatDanhSachDangLoc);
        pumNhaThuocDanhSachThuocTrongHanhDong.addSeparator();
        JMenuItem mniNhaThuocDanhSachThuocTrongDong=new JMenuItem("Đóng");mniNhaThuocDanhSachThuocTrongDong.addActionListener(e->{Window cuaSo=SwingUtilities.getWindowAncestor(this);if(cuaSo!=null)cuaSo.dispose();});pumNhaThuocDanhSachThuocTrongHanhDong.add(mniNhaThuocDanhSachThuocTrongDong);
        btnNhaThuocDanhSachThuocTrongTrinhDon.addActionListener(e->{if(btnNhaThuocDanhSachThuocTrongTrinhDon.isShowing())pumNhaThuocDanhSachThuocTrongHanhDong.show(btnNhaThuocDanhSachThuocTrongTrinhDon,0,btnNhaThuocDanhSachThuocTrongTrinhDon.getHeight());});
        btnNhaThuocDanhSachThuocTrongLamMoi.addActionListener(e->refreshData());btnNhaThuocDanhSachThuocTrongThem.addActionListener(e->createNhaThuocDanhSachThuocMoi());btnNhaThuocDanhSachThuocTrongChinhSua.addActionListener(e->editFullDrug());btnNhaThuocDanhSachThuocTrongTonKhoThe.addActionListener(e->openNhaThuocTheKhoThuocDaChon());btnNhaThuocDanhSachThuocTrongXuat.addActionListener(e->issueNhaThuocDanhSachThuocCsv());btnNhaThuocDanhSachThuocTrongAnhXaYHocHienDai.addActionListener(e->editMetadata(false));btnNhaThuocDanhSachThuocTrongAnhXaYHocCoTruyen.addActionListener(e->editMetadata(true));
        chkNhaThuocDanhSachThuocTrongHienThiTongHop.addActionListener(e->{locNhaThuocDanhSachThuocTheoBoLoc();});add(pnlNhaThuocDanhSachThuocTrongCongCu,BorderLayout.NORTH);
        pnlNhaThuocDanhSachThuocTrongBen.setLayout(new BoxLayout(pnlNhaThuocDanhSachThuocTrongBen,BoxLayout.Y_AXIS));pnlNhaThuocDanhSachThuocTrongBen.setBackground(Color.WHITE);
        JPanel pnlNhaThuocDanhSachThuocTrongBoNoiDung=new JPanel(new BorderLayout());pnlNhaThuocDanhSachThuocTrongBoNoiDung.setBackground(Color.WHITE);pnlNhaThuocDanhSachThuocTrongBoNoiDung.add(pnlNhaThuocDanhSachThuocTrongBen,BorderLayout.NORTH);
        JScrollPane scrNhaThuocDanhSachThuocTrongCay=new JScrollPane(pnlNhaThuocDanhSachThuocTrongBoNoiDung);scrNhaThuocDanhSachThuocTrongCay.setBorder(new MatteBorder(0,0,0,1,LUOI));scrNhaThuocDanhSachThuocTrongCay.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JPanel pnlNhaThuocDanhSachThuocTrongNoiDung2=new JPanel(new BorderLayout());pnlNhaThuocDanhSachThuocTrongNoiDung2.setBackground(Color.WHITE);
        JPanel pnlNhaThuocDanhSachThuocTrongTimKiemCatBo=new JPanel(new BorderLayout());pnlNhaThuocDanhSachThuocTrongTimKiemCatBo.setPreferredSize(new Dimension(100,28));pnlNhaThuocDanhSachThuocTrongTimKiemCatBo.setBackground(new Color(255,255,206));
        txtNhaThuocDanhSachThuocTrongTimKiem.setFont(VAN_BAN.deriveFont(15f));txtNhaThuocDanhSachThuocTrongTimKiem.setOpaque(false);txtNhaThuocDanhSachThuocTrongTimKiem.setBorder(new EmptyBorder(0,5,0,0));
        txtNhaThuocDanhSachThuocTrongTimKiem.putClientProperty("JTextField.placeholderText","Tìm kiếm (Ctrl+F)");
        txtNhaThuocDanhSachThuocTrongTimKiem.setUI(new javax.swing.plaf.basic.BasicTextFieldUI(){@Override protected void paintSafely(Graphics g){super.paintSafely(g);if(txtNhaThuocDanhSachThuocTrongTimKiem.getText().isEmpty()&&!txtNhaThuocDanhSachThuocTrongTimKiem.isFocusOwner()){g.setColor(new Color(65,65,40));g.setFont(VAN_BAN.deriveFont(15f));g.drawString("Tìm kiếm (Ctrl+F)",5,20);}}});
        JButton btnNhaThuocDanhSachThuocTrongTim=new JButton(new Icon(){public int getIconWidth(){return 24;}public int getIconHeight(){return 24;}
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c,Graphics graphics,int x,int y){var g=(Graphics2D)graphics.create();g.translate(x,y);g.setColor(new Color(0,95,220));g.setStroke(new BasicStroke(3));g.drawOval(8,2,12,12);g.drawLine(9,14,2,22);g.dispose();}});btnNhaThuocDanhSachThuocTrongTim.setMargin(new Insets(0,0,0,0));btnNhaThuocDanhSachThuocTrongTim.setBorder(new LineBorder(Color.GRAY));btnNhaThuocDanhSachThuocTrongTim.setForeground(new Color(0,90,220));btnNhaThuocDanhSachThuocTrongTim.setPreferredSize(new Dimension(30,26));btnNhaThuocDanhSachThuocTrongTim.addActionListener(e->locNhaThuocDanhSachThuocTheoBoLoc());
        cmpNhaThuocDanhSachThuocTrongKhoBoLoc.setFont(VAN_BAN.deriveFont(12f));cmpNhaThuocDanhSachThuocTrongKhoBoLoc.setPreferredSize(new Dimension(170,26));cmpNhaThuocDanhSachThuocTrongKhoBoLoc.addActionListener(e->locNhaThuocDanhSachThuocTheoBoLoc());
        cmpNhaThuocDanhSachThuocTrongHanDungBoLoc.setFont(VAN_BAN.deriveFont(12f));cmpNhaThuocDanhSachThuocTrongHanDungBoLoc.setPreferredSize(new Dimension(175,26));cmpNhaThuocDanhSachThuocTrongHanDungBoLoc.addActionListener(e->locNhaThuocDanhSachThuocTheoBoLoc());
        JPanel pnlNhaThuocDanhSachThuocTrongBoLocPhai=new JPanel(new FlowLayout(FlowLayout.RIGHT,4,1));pnlNhaThuocDanhSachThuocTrongBoLocPhai.setOpaque(false);
        pnlNhaThuocDanhSachThuocTrongBoLocPhai.add(cmpNhaThuocDanhSachThuocTrongKhoBoLoc);pnlNhaThuocDanhSachThuocTrongBoLocPhai.add(cmpNhaThuocDanhSachThuocTrongHanDungBoLoc);pnlNhaThuocDanhSachThuocTrongBoLocPhai.add(btnNhaThuocDanhSachThuocTrongTim);
        pnlNhaThuocDanhSachThuocTrongTimKiemCatBo.add(txtNhaThuocDanhSachThuocTrongTimKiem,BorderLayout.CENTER);pnlNhaThuocDanhSachThuocTrongTimKiemCatBo.add(pnlNhaThuocDanhSachThuocTrongBoLocPhai,BorderLayout.EAST);pnlNhaThuocDanhSachThuocTrongNoiDung2.add(pnlNhaThuocDanhSachThuocTrongTimKiemCatBo,BorderLayout.NORTH);
        moHinhThanhVien=new DefaultTableModel(new String[]{"Mã Thuốc","Mã Tương Đương","Tên Thuốc","Hoạt Chất","Hàm Lượng","Nồng Độ","Thể tích","Đơn Vị Tính","Kho thuốc","Số lô","Hạn dùng","Tồn kho","Mã YHCT"},0){@Override public boolean isCellEditable(int row,int column){return false;}};
        tblNhaThuocDanhSachThuocTrongKho=new JTable(moHinhThanhVien){
            @Override public boolean getScrollableTracksViewportWidth(){return getParent() instanceof JViewport vptNhaThuocDanhSachThuocTrongNhin && vptNhaThuocDanhSachThuocTrongNhin.getWidth()>=CHIEU_RONG_BANG_TOI_THIEU;}
            @Override public void doLayout(){
                if(getWidth()!=chieuRongVuaKhungThanhVien && getColumnCount()==CAC_CHIEU_RONG_COT_TOI_THIEU.length){
                    chieuRongVuaKhungThanhVien=getWidth();int khaDung=Math.max(CHIEU_RONG_BANG_TOI_THIEU,getWidth());int boSung=khaDung-CHIEU_RONG_BANG_TOI_THIEU;int daDung=0;
                    for(int i=0;i<CAC_CHIEU_RONG_COT_TOI_THIEU.length;i++){
                        int chieuRong=i==CAC_CHIEU_RONG_COT_TOI_THIEU.length-1?khaDung-daDung:CAC_CHIEU_RONG_COT_TOI_THIEU[i]+boSung*CAC_CHIEU_RONG_COT_TOI_THIEU[i]/CHIEU_RONG_BANG_TOI_THIEU;
                        var cot=getColumnModel().getColumn(i);cot.setPreferredWidth(chieuRong);cot.setWidth(chieuRong);daDung+=chieuRong;
                    }
                }
                super.doLayout();
            }
            @Override protected void paintComponent(Graphics graphics){
                super.paintComponent(graphics);int batDau=getRowCount()*getRowHeight();
                Graphics g=graphics.create();for(int y=batDau;y<getHeight();y+=getRowHeight()){
                    g.setColor(((y/getRowHeight())%2)==0?Color.WHITE:new Color(244,245,246));g.fillRect(0,y,getWidth(),getRowHeight());g.setColor(LUOI);g.drawLine(0,y,getWidth(),y);
                }
                int x=0;g.setColor(LUOI);for(int i=0;i<getColumnCount();i++){x+=getColumnModel().getColumn(i).getWidth();g.drawLine(x-1,batDau,x-1,getHeight());}g.dispose();
            }
            @Override public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer,int row,int column){
            Component o=super.prepareRenderer(renderer,row,column);
            if(o instanceof JComponent cmpNhaThuocDanhSachThuocTrongPhan)cmpNhaThuocDanhSachThuocTrongPhan.setToolTipText(Objects.toString(getValueAt(row,column),""));
            if(!isRowSelected(row)){
                Thuoc d=row>=0&&row<daHienThi.size()?daHienThi.get(row):null;
                java.time.LocalDate homNay=java.time.LocalDate.now();
                if(d!=null&&d.hanSuDung()!=null&&d.hanSuDung().isBefore(homNay)){
                    o.setBackground(new Color(255,228,228));o.setForeground(new Color(165,0,0));
                }else if(d!=null&&d.hanSuDung()!=null&&!d.hanSuDung().isAfter(homNay.plusDays(90))){
                    o.setBackground(new Color(255,245,214));o.setForeground(new Color(130,70,0));
                }else{
                    o.setBackground(row%2==0?Color.WHITE:new Color(244,245,246));o.setForeground(Color.BLACK);
                }
            }return o;
        }};
        tblNhaThuocDanhSachThuocTrongKho.setFont(VAN_BAN);tblNhaThuocDanhSachThuocTrongKho.setRowHeight(22);tblNhaThuocDanhSachThuocTrongKho.setGridColor(LUOI);tblNhaThuocDanhSachThuocTrongKho.setIntercellSpacing(new Dimension(1,1));tblNhaThuocDanhSachThuocTrongKho.setFillsViewportHeight(true);
        tblNhaThuocDanhSachThuocTrongKho.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);tblNhaThuocDanhSachThuocTrongKho.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblNhaThuocDanhSachThuocTrongKho.setSelectionBackground(XANH_DUONG);tblNhaThuocDanhSachThuocTrongKho.setSelectionForeground(Color.WHITE);tblNhaThuocDanhSachThuocTrongKho.getTableHeader().setFont(VAN_BAN);tblNhaThuocDanhSachThuocTrongKho.getTableHeader().setPreferredSize(new Dimension(100,32));tblNhaThuocDanhSachThuocTrongKho.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer rdrNhaThuocDanhSachThuocTrongTieuDe=new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable tblNhaThuocDanhSachThuocTrongNguoiPhuTrach,Object value,boolean selected,boolean focus,int row,int column){
                super.getTableCellRendererComponent(tblNhaThuocDanhSachThuocTrongNguoiPhuTrach,value,selected,focus,row,column);setFont(VAN_BAN.deriveFont(12f));setBackground(Color.WHITE);setForeground(Color.BLACK);
                String vanBan=Objects.toString(value,"");int chieuRong=tblNhaThuocDanhSachThuocTrongNguoiPhuTrach.getColumnModel().getColumn(column).getWidth()-10;
                if(getFontMetrics(getFont()).stringWidth(vanBan)>chieuRong)setText("<html>"+vanBan.replaceFirst(" ","<br>")+"</html>");
                setToolTipText(vanBan);return this;
            }
        };rdrNhaThuocDanhSachThuocTrongTieuDe.setFont(VAN_BAN.deriveFont(12f));rdrNhaThuocDanhSachThuocTrongTieuDe.setBackground(Color.WHITE);rdrNhaThuocDanhSachThuocTrongTieuDe.setForeground(Color.BLACK);rdrNhaThuocDanhSachThuocTrongTieuDe.setHorizontalAlignment(SwingConstants.LEFT);rdrNhaThuocDanhSachThuocTrongTieuDe.setBorder(new CompoundBorder(new MatteBorder(0,0,1,1,LUOI),new EmptyBorder(0,4,0,0)));tblNhaThuocDanhSachThuocTrongKho.getTableHeader().setDefaultRenderer(rdrNhaThuocDanhSachThuocTrongTieuDe);
        for(int i=0;i<CAC_CHIEU_RONG_COT_TOI_THIEU.length;i++){
            tblNhaThuocDanhSachThuocTrongKho.getColumnModel().getColumn(i).setMinWidth(CAC_CHIEU_RONG_COT_TOI_THIEU[i]);
            tblNhaThuocDanhSachThuocTrongKho.getColumnModel().getColumn(i).setPreferredWidth(CAC_CHIEU_RONG_COT_TOI_THIEU[i]);
        }
        tblNhaThuocDanhSachThuocTrongKho.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable tblNhaThuocDanhSachThuocTrongBang,Object value,boolean selected,boolean focus,int row,int column){super.getTableCellRendererComponent(tblNhaThuocDanhSachThuocTrongBang,value,selected,focus,row,column);setBorder(new EmptyBorder(0,15,0,2));return this;}
            @Override protected void paintComponent(Graphics g){super.paintComponent(g);g.setColor(new Color(100,119,218));g.drawLine(5,0,5,getHeight());g.drawLine(5,getHeight()/2,13,getHeight()/2);}
        });
        tblNhaThuocDanhSachThuocTrongKho.addMouseListener(new MouseAdapter(){
            // Hiển thị dòng menu
            @Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)editFullDrug();}
            @Override public void mousePressed(MouseEvent e){openNhaThuocDanhSachThuocMenuDong(e);}
            @Override public void mouseReleased(MouseEvent e){openNhaThuocDanhSachThuocMenuDong(e);}
            private void openNhaThuocDanhSachThuocMenuDong(MouseEvent e){
                if(!e.isPopupTrigger())return;
                int r=tblNhaThuocDanhSachThuocTrongKho.rowAtPoint(e.getPoint());
                if(r>=0&&r<daHienThi.size())tblNhaThuocDanhSachThuocTrongKho.setRowSelectionInterval(r,r);
                JPopupMenu pumNhaThuocDanhSachThuocTrongBatLen=new JPopupMenu();
                JMenuItem mniNhaThuocDanhSachThuocTrongSuaThongTinThuocDayDu2=new JMenuItem("Sửa thông tin thuốc đầy đủ");mniNhaThuocDanhSachThuocTrongSuaThongTinThuocDayDu2.addActionListener(ev->editFullDrug());pumNhaThuocDanhSachThuocTrongBatLen.add(mniNhaThuocDanhSachThuocTrongSuaThongTinThuocDayDu2);
                JMenuItem mniNhaThuocDanhSachThuocTrongAnhXaDanhMucBHYT=new JMenuItem("Ánh xạ danh mục / BHYT");mniNhaThuocDanhSachThuocTrongAnhXaDanhMucBHYT.addActionListener(ev->editMetadata(false));pumNhaThuocDanhSachThuocTrongBatLen.add(mniNhaThuocDanhSachThuocTrongAnhXaDanhMucBHYT);
                JMenuItem mniNhaThuocDanhSachThuocTrongXemTheKhoLichSu=new JMenuItem("Xem Thẻ Kho (Lịch sử nhập/xuất)");mniNhaThuocDanhSachThuocTrongXemTheKhoLichSu.addActionListener(ev->openNhaThuocTheKhoThuocDaChon());pumNhaThuocDanhSachThuocTrongBatLen.add(mniNhaThuocDanhSachThuocTrongXemTheKhoLichSu);
                pumNhaThuocDanhSachThuocTrongBatLen.addSeparator();
                JMenuItem mniNhaThuocDanhSachThuocTrongKhoaThuocNgungSuDung=new JMenuItem("Khóa thuốc (Ngừng sử dụng)");mniNhaThuocDanhSachThuocTrongKhoaThuocNgungSuDung.addActionListener(ev->toggleDrugActive(false));pumNhaThuocDanhSachThuocTrongBatLen.add(mniNhaThuocDanhSachThuocTrongKhoaThuocNgungSuDung);
                JMenuItem mniNhaThuocDanhSachThuocTrongMoKhoaThuoc=new JMenuItem("Mở khóa thuốc");mniNhaThuocDanhSachThuocTrongMoKhoaThuoc.addActionListener(ev->toggleDrugActive(true));pumNhaThuocDanhSachThuocTrongBatLen.add(mniNhaThuocDanhSachThuocTrongMoKhoaThuoc);
                pumNhaThuocDanhSachThuocTrongBatLen.show(tblNhaThuocDanhSachThuocTrongKho,e.getX(),e.getY());
            }
        });
        JScrollPane scrNhaThuocDanhSachThuocTrongLuoi=new JScrollPane(tblNhaThuocDanhSachThuocTrongKho);scrNhaThuocDanhSachThuocTrongLuoi.setColumnHeaderView(tblNhaThuocDanhSachThuocTrongKho.getTableHeader());scrNhaThuocDanhSachThuocTrongLuoi.setBorder(null);scrNhaThuocDanhSachThuocTrongLuoi.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);scrNhaThuocDanhSachThuocTrongLuoi.getViewport().setBackground(Color.WHITE);pnlNhaThuocDanhSachThuocTrongNoiDung2.add(scrNhaThuocDanhSachThuocTrongLuoi,BorderLayout.CENTER);
        thanhPhanTrangThuoc.setOnPageChange((p,s)->renderThuocCurrentPage(selectedDrug()==null?-1:selectedDrug().id()));
        pnlNhaThuocDanhSachThuocTrongNoiDung2.add(thanhPhanTrangThuoc,BorderLayout.SOUTH);
        JSplitPane splNhaThuocDanhSachThuocTrongTach=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,scrNhaThuocDanhSachThuocTrongCay,pnlNhaThuocDanhSachThuocTrongNoiDung2){@Override public void doLayout(){setDividerLocation(Math.max(205,Math.min(245,(int)Math.round(getWidth()*.17))));super.doLayout();}};
        splNhaThuocDanhSachThuocTrongTach.setDividerSize(2);splNhaThuocDanhSachThuocTrongTach.setResizeWeight(.17);splNhaThuocDanhSachThuocTrongTach.setBorder(null);add(splNhaThuocDanhSachThuocTrongTach,BorderLayout.CENTER);
        txtNhaThuocDanhSachThuocTrongTimKiem.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){locNhaThuocDanhSachThuocTheoBoLoc();}public void removeUpdate(javax.swing.event.DocumentEvent e){locNhaThuocDanhSachThuocTheoBoLoc();}public void changedUpdate(javax.swing.event.DocumentEvent e){locNhaThuocDanhSachThuocTheoBoLoc();}});
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"),"find");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta F"),"find");
        getActionMap().put("find",new AbstractAction(){public void actionPerformed(ActionEvent e){txtNhaThuocDanhSachThuocTrongTimKiem.requestFocusInWindow();txtNhaThuocDanhSachThuocTrongTimKiem.selectAll();}});
        rebuildTree();refreshData();
    }
    // Xử lý tool
    private JButton tool(String text,String type,int width){
        Icon bieuTuong=new Icon(){public int getIconWidth(){return 26;}public int getIconHeight(){return 26;}
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);g.scale(26d/36d,26d/36d);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(new Color(0,90,220));g.setStroke(new BasicStroke(3));
                switch(type){
                    case "menu"->{for(int yy:new int[]{8,17,26})g.fillRect(2,yy,32,4);}
                    case "add"->{g.fillRect(16,2,4,32);g.fillRect(2,16,32,4);}
                    case "edit"->{g.drawLine(7,29,27,9);g.drawLine(22,4,31,13);g.drawLine(4,32,12,29);}
                    case "card"->{g.drawRect(4,5,28,26);g.drawLine(4,13,32,13);g.drawLine(10,20,26,20);g.drawLine(10,26,22,26);}
                    case "export"->{g.drawRect(6,16,24,15);g.drawLine(18,4,18,22);g.drawPolyline(new int[]{11,18,25},new int[]{11,4,11},3);}
                    case "refresh"->{g.drawArc(4,4,27,27,35,285);g.fillPolygon(new int[]{25,33,33},new int[]{7,1,14},3);}
                    default->{g.setStroke(new BasicStroke(1.5f));g.drawRect(1,23,10,10);g.drawRect(24,2,10,10);g.setColor(Color.GRAY);g.drawPolyline(new int[]{7,7,28,28},new int[]{23,17,17,12},4);}
                }g.dispose();}
        };
        JButton btnNhaThuocDanhSachThuocTrongThaoTac=new JButton(text,bieuTuong);btnNhaThuocDanhSachThuocTrongThaoTac.setFont(VAN_BAN);btnNhaThuocDanhSachThuocTrongThaoTac.setPreferredSize(new Dimension(width,54));btnNhaThuocDanhSachThuocTrongThaoTac.setBorder(new EmptyBorder(2,4,2,4));btnNhaThuocDanhSachThuocTrongThaoTac.setContentAreaFilled(false);btnNhaThuocDanhSachThuocTrongThaoTac.setFocusPainted(false);
        if(!"map".equals(type)){btnNhaThuocDanhSachThuocTrongThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);btnNhaThuocDanhSachThuocTrongThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);}return btnNhaThuocDanhSachThuocTrongThaoTac;
    }
    // Chuẩn hóa
    private static String normalize(String text){return Normalizer.normalize(Objects.toString(text,""),Normalizer.Form.NFD).replaceAll("\\p{M}+","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT);}
    // Nhóm
    private String group(Thuoc drug){return drug.nhom().isBlank()?"Chưa phân loại":drug.nhom();}
    // Xử lý unique
    private List<Thuoc> unique(){Map<Integer,Thuoc> duyNhat=new LinkedHashMap<>();for(var dong2:tatCaThanhVien)duyNhat.putIfAbsent(dong2.id(),dong2);return List.copyOf(duyNhat.values());}
    // Dựng lại cây danh mục
    private void rebuildTree(){
        pnlNhaThuocDanhSachThuocTrongBen.removeAll();var duyNhat=unique();
        pnlNhaThuocDanhSachThuocTrongBen.add(treeRow("Tất Cả Thuốc ("+duyNhat.size()+")",0,true,nhomDaChon==null&&baoHiemBoLoc==null,()->{nhomDaChon=null;baoHiemBoLoc=null;rebuildTree();locNhaThuocDanhSachThuocTheoBoLoc();}));
        pnlNhaThuocDanhSachThuocTrongBen.add(treeRow((cacNhomDaMoRong?"⊟ ":"⊞ ")+"Loại Thuốc",0,true,false,()->{cacNhomDaMoRong=!cacNhomDaMoRong;rebuildTree();}));
        Set<String> cacTen=new LinkedHashSet<>(CAC_NHOM);for(var thuoc2:duyNhat)cacTen.add(group(thuoc2));
        if(cacNhomDaMoRong)for(var ten:cacTen){long soLuong=duyNhat.stream().filter(d->ten.equals(group(d))).count();pnlNhaThuocDanhSachThuocTrongBen.add(treeRow(ten+" ("+soLuong+")",1,false,ten.equals(nhomDaChon),()->{nhomDaChon=ten;baoHiemBoLoc=null;rebuildTree();locNhaThuocDanhSachThuocTheoBoLoc();}));}
        pnlNhaThuocDanhSachThuocTrongBen.add(treeRow((baoHiemDaMoRong?"⊟ ":"⊞ ")+"Nhóm BHYT",0,true,false,()->{baoHiemDaMoRong=!baoHiemDaMoRong;rebuildTree();}));
        if(baoHiemDaMoRong){
            insuredRow("Trong danh mục BHYT","YES",duyNhat.stream().filter(d->Boolean.TRUE.equals(d.duocBaoHiem())).count());
            if(duyNhat.stream().anyMatch(d->Boolean.FALSE.equals(d.duocBaoHiem())))insuredRow("Ngoài danh mục BHYT","NO",duyNhat.stream().filter(d->Boolean.FALSE.equals(d.duocBaoHiem())).count());
            if(duyNhat.stream().anyMatch(d->d.duocBaoHiem()==null))insuredRow("Chưa xác định BHYT","UNKNOWN",duyNhat.stream().filter(d->d.duocBaoHiem()==null).count());
        }
        pnlNhaThuocDanhSachThuocTrongBen.revalidate();pnlNhaThuocDanhSachThuocTrongBen.repaint();
    }
    // Xử lý insured dòng
    private void insuredRow(String text,String key,long count){pnlNhaThuocDanhSachThuocTrongBen.add(treeRow(text+" ("+count+")",1,false,key.equals(baoHiemBoLoc),()->{baoHiemBoLoc=key;nhomDaChon=null;rebuildTree();locNhaThuocDanhSachThuocTheoBoLoc();}));}
    // Xử lý cây danh mục dòng
    private JPanel treeRow(String title,int level,boolean bold,boolean selected,Runnable clicked){
        JPanel pnlNhaThuocDanhSachThuocTrongDong2=new JPanel(new BorderLayout()){@Override protected void paintComponent(Graphics g){super.paintComponent(g);g.setColor(new Color(110,128,209));g.drawLine(12,0,12,getHeight());if(level>0){g.drawLine(22,0,22,getHeight()/2);g.drawLine(22,getHeight()/2,30,getHeight()/2);}}};
        pnlNhaThuocDanhSachThuocTrongDong2.setBackground(selected?XANH_DUONG:Color.WHITE);pnlNhaThuocDanhSachThuocTrongDong2.setAlignmentX(LEFT_ALIGNMENT);pnlNhaThuocDanhSachThuocTrongDong2.setPreferredSize(new Dimension(220,23));pnlNhaThuocDanhSachThuocTrongDong2.setMinimumSize(new Dimension(0,23));pnlNhaThuocDanhSachThuocTrongDong2.setMaximumSize(new Dimension(Integer.MAX_VALUE,23));
        JLabel lblNhaThuocDanhSachThuocTrongThongTin=new JLabel(title);lblNhaThuocDanhSachThuocTrongThongTin.setFont(bold?VAN_BAN.deriveFont(Font.BOLD):VAN_BAN.deriveFont(13f));lblNhaThuocDanhSachThuocTrongThongTin.setForeground(selected?Color.WHITE:Color.BLACK);lblNhaThuocDanhSachThuocTrongThongTin.setBorder(new EmptyBorder(0,level==0?20:32,0,0));pnlNhaThuocDanhSachThuocTrongDong2.add(lblNhaThuocDanhSachThuocTrongThongTin,BorderLayout.CENTER);pnlNhaThuocDanhSachThuocTrongDong2.setToolTipText(title);
        MouseAdapter boLangNghe=new MouseAdapter(){@Override public void mousePressed(MouseEvent e){clicked.run();}};pnlNhaThuocDanhSachThuocTrongDong2.addMouseListener(boLangNghe);lblNhaThuocDanhSachThuocTrongThongTin.addMouseListener(boLangNghe);return pnlNhaThuocDanhSachThuocTrongDong2;
    }
    // Lọc danh sách theo điều kiện đang chọn
    private void locNhaThuocDanhSachThuocTheoBoLoc(){
        int maDangChon=selectedDrug()==null?-1:selectedDrug().id();tatCaDaLoc.clear();String keyword=normalize(txtNhaThuocDanhSachThuocTrongTimKiem.getText().trim());
        String khoDangChon=Objects.toString(cmpNhaThuocDanhSachThuocTrongKhoBoLoc.getSelectedItem(),"Tất cả kho");
        String hetHanCheDo=Objects.toString(cmpNhaThuocDanhSachThuocTrongHanDungBoLoc.getSelectedItem(),"Tất cả HSD");
        java.time.LocalDate homNay=java.time.LocalDate.now();
        Map<Integer,Thuoc> daGop=new LinkedHashMap<>();
        for(var dong2:tatCaThanhVien){
            if(nhomDaChon!=null&&!nhomDaChon.equals(group(dong2)))continue;
            if(baoHiemBoLoc!=null&&!switch(baoHiemBoLoc){case "YES"->Boolean.TRUE.equals(dong2.duocBaoHiem());case "NO"->Boolean.FALSE.equals(dong2.duocBaoHiem());default->dong2.duocBaoHiem()==null;})continue;
            if(!"Tất cả kho".equals(khoDangChon)&&!khoDangChon.equals(dong2.kho()))continue;
            if("Đã hết hạn".equals(hetHanCheDo)&&(dong2.hanSuDung()==null||!dong2.hanSuDung().isBefore(homNay)))continue;
            if("Sắp hết hạn (≤ 90 ngày)".equals(hetHanCheDo)&&(dong2.hanSuDung()==null||dong2.hanSuDung().isBefore(homNay)||dong2.hanSuDung().isAfter(homNay.plusDays(90))))continue;
            if("Hết tồn (= 0)".equals(hetHanCheDo)&&(dong2.soLuongTon()!=null&&dong2.soLuongTon().signum()>0))continue;
            if(!keyword.isEmpty()&&!normalize(dong2.ma()+" "+dong2.maTuongDuong()+" "+dong2.ten()+" "+dong2.hoatChat()+" "+dong2.hamLuong()+" "+dong2.lo()).contains(keyword))continue;
            if(chkNhaThuocDanhSachThuocTrongHienThiTongHop.isSelected()){
                Thuoc truoc=daGop.get(dong2.id());
                if(truoc==null)daGop.put(dong2.id(),dong2);else daGop.put(dong2.id(),new Thuoc(dong2.id(),dong2.phienBan(),dong2.ma(),dong2.maTuongDuong(),dong2.ten(),dong2.hoatChat(),dong2.hamLuong(),dong2.nongDo(),dong2.theTich(),dong2.donVi(),dong2.nhom(),dong2.duocBaoHiem(),dong2.maTruyenThong(),Objects.equals(truoc.kho(),dong2.kho())?dong2.kho():"Nhiều kho","",null,truoc.soLuongTon().add(dong2.soLuongTon())));
            }else tatCaDaLoc.add(dong2);
        }
        if(chkNhaThuocDanhSachThuocTrongHienThiTongHop.isSelected())tatCaDaLoc.addAll(daGop.values());
        thanhPhanTrangThuoc.update(thanhPhanTrangThuoc.getPageIndex(),thanhPhanTrangThuoc.getPageSize(),tatCaDaLoc.size());
        renderThuocCurrentPage(maDangChon);
    }
    private void renderThuocCurrentPage(int maDangChon){
        moHinhThanhVien.setRowCount(0);daHienThi.clear();
        daHienThi.addAll(vn.clinicmanagement.desktop.core.components.ThanhPhanTrang.slice(tatCaDaLoc,thanhPhanTrangThuoc.getPageIndex(),thanhPhanTrangThuoc.getPageSize()));
        int dongDangChon=0;for(int i=0;i<daHienThi.size();i++){var dong2=daHienThi.get(i);moHinhThanhVien.addRow(new Object[]{dong2.ma(),dong2.maTuongDuong(),dong2.ten(),dong2.hoatChat(),dong2.hamLuong(),dong2.nongDo(),dong2.theTich(),dong2.donVi(),dong2.kho(),chkNhaThuocDanhSachThuocTrongHienThiTongHop.isSelected()?"":dong2.lo(),chkNhaThuocDanhSachThuocTrongHienThiTongHop.isSelected()?"":dong2.hanSuDung(),dong2.soLuongTon(),dong2.maTruyenThong()});if(dong2.id()==maDangChon)dongDangChon=i;}
        if(!daHienThi.isEmpty())tblNhaThuocDanhSachThuocTrongKho.setRowSelectionInterval(dongDangChon,dongDangChon);
    }
    // Làm mới dữ liệu hiển thị trên giao diện
    public void refreshData(){
        if(taiTacVuNen!=null)taiTacVuNen.cancel(true);long yeuCau=++theHeThanhVien;
        var auth=KhamBenhPhienNguCanh.current();boolean canDoc=auth!=null&&Set.of("ADMIN","PHARMACIST","WAREHOUSE_MANAGER").contains(auth.maVaiTro());
        boolean canGhi=canDoc&&Set.of("ADMIN","PHARMACIST").contains(auth.maVaiTro());
        btnNhaThuocDanhSachThuocTrongThem.setEnabled(canGhi&&cacDichVuThanhVien!=null&&cacDichVuThanhVien.saveDrug()!=null);btnNhaThuocDanhSachThuocTrongChinhSua.setEnabled(canGhi&&cacDichVuThanhVien!=null&&cacDichVuThanhVien.saveDrug()!=null);btnNhaThuocDanhSachThuocTrongAnhXaYHocHienDai.setEnabled(canGhi);btnNhaThuocDanhSachThuocTrongAnhXaYHocCoTruyen.setEnabled(canGhi);
        if(!canDoc||docThanhVien==null){deleteNhaThuocDanhSachThuocBoLoc();lblNhaThuocDanhSachThuocTrongThongBaoVien2.setText("Cần phiên đăng nhập có quyền nhà thuốc.");return;}
        lblNhaThuocDanhSachThuocTrongThongBaoVien2.setText("Đang tải...");btnNhaThuocDanhSachThuocTrongLamMoi.setEnabled(false);
        taiTacVuNen=new SwingWorker<>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected List<Thuoc> doInBackground(){return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhSachNhaThuocHandler(docThanhVien)).getDanhMucThuoc(auth.idCoSo(),maKhoThanhVien);}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){
                if(yeuCau!=theHeThanhVien||isCancelled())return;
                btnNhaThuocDanhSachThuocTrongLamMoi.setEnabled(true);var hienTai=KhamBenhPhienNguCanh.current();
                if(hienTai==null||!hienTai.idPhien().equals(auth.idPhien())){deleteNhaThuocDanhSachThuocBoLoc();lblNhaThuocDanhSachThuocTrongThongBaoVien2.setText("Phiên làm việc đã thay đổi.");return;}
                try{tatCaThanhVien=List.copyOf(get());rebuildWarehouseFilter();rebuildTree();locNhaThuocDanhSachThuocTheoBoLoc();lblNhaThuocDanhSachThuocTrongThongBaoVien2.setText(tatCaThanhVien.isEmpty()?"Không có thuốc.":"");}
                catch(InterruptedException ex){Thread.currentThread().interrupt();deleteNhaThuocDanhSachThuocBoLoc();lblNhaThuocDanhSachThuocTrongThongBaoVien2.setText("Tải dữ liệu bị gián đoạn.");}
                catch(ExecutionException ex){deleteNhaThuocDanhSachThuocBoLoc();lblNhaThuocDanhSachThuocTrongThongBaoVien2.setText("Không thể tải danh mục từ CSDL. Hãy Làm Mới.");}
            }
        };taiTacVuNen.execute();
    }
    // Dựng lại kho bộ lọc
    private void rebuildWarehouseFilter(){
        String prev=Objects.toString(cmpNhaThuocDanhSachThuocTrongKhoBoLoc.getSelectedItem(),"Tất cả kho");
        Set<String> cacTen=new LinkedHashSet<>();cacTen.add("Tất cả kho");
        for(var d:tatCaThanhVien)if(d.kho()!=null&&!d.kho().isBlank())cacTen.add(d.kho());
        cmpNhaThuocDanhSachThuocTrongKhoBoLoc.setModel(new DefaultComboBoxModel<>(cacTen.toArray(String[]::new)));
        if(cacTen.contains(prev))cmpNhaThuocDanhSachThuocTrongKhoBoLoc.setSelectedItem(prev);
    }
    // Xóa trắng
    private void deleteNhaThuocDanhSachThuocBoLoc(){tatCaThanhVien=List.of();daHienThi.clear();moHinhThanhVien.setRowCount(0);rebuildTree();btnNhaThuocDanhSachThuocTrongLamMoi.setEnabled(true);}
    // Xử lý đang chọn thuốc
    private Thuoc selectedDrug(){int dong2=tblNhaThuocDanhSachThuocTrongKho.getSelectedRow();return dong2>=0&&dong2<daHienThi.size()?daHienThi.get(dong2):null;}
    // Sửa metadata
    private void editMetadata(boolean traditional){
        var thuoc2=selectedDrug();if(thuoc2==null){message("Vui lòng chọn một thuốc.");return;}
        if(GraphicsEnvironment.isHeadless())return;
        JTextField txtNhaThuocDanhSachThuocTrongTuongDuong=new JTextField(thuoc2.maTuongDuong()),txtNhaThuocDanhSachThuocTrongThaoDuoc=new JTextField(thuoc2.maTruyenThong()),txtNhaThuocDanhSachThuocTrongNongDo=new JTextField(thuoc2.nongDo()),txtNhaThuocDanhSachThuocTrongTheTich=new JTextField(thuoc2.theTich());
        JComboBox<String> cmpNhaThuocDanhSachThuocTrongNhom=new JComboBox<>(CAC_NHOM.toArray(String[]::new));cmpNhaThuocDanhSachThuocTrongNhom.setEditable(true);cmpNhaThuocDanhSachThuocTrongNhom.setSelectedItem(thuoc2.nhom());
        JComboBox<String> cmpNhaThuocDanhSachThuocTrongCoBaoHiem=new JComboBox<>(new String[]{"Chưa xác định","Trong danh mục BHYT","Ngoài danh mục BHYT"});cmpNhaThuocDanhSachThuocTrongCoBaoHiem.setSelectedIndex(thuoc2.duocBaoHiem()==null?0:thuoc2.duocBaoHiem()?1:2);
        JPanel pnlNhaThuocDanhSachThuocTrongBieuMau=new JPanel(new GridLayout(0,2,8,8));pnlNhaThuocDanhSachThuocTrongBieuMau.add(new JLabel("Mã tương đương (tân dược):"));pnlNhaThuocDanhSachThuocTrongBieuMau.add(txtNhaThuocDanhSachThuocTrongTuongDuong);pnlNhaThuocDanhSachThuocTrongBieuMau.add(new JLabel("Mã danh mục YHCT:"));pnlNhaThuocDanhSachThuocTrongBieuMau.add(txtNhaThuocDanhSachThuocTrongThaoDuoc);pnlNhaThuocDanhSachThuocTrongBieuMau.add(new JLabel("Loại thuốc:"));pnlNhaThuocDanhSachThuocTrongBieuMau.add(cmpNhaThuocDanhSachThuocTrongNhom);pnlNhaThuocDanhSachThuocTrongBieuMau.add(new JLabel("Nồng độ:"));pnlNhaThuocDanhSachThuocTrongBieuMau.add(txtNhaThuocDanhSachThuocTrongNongDo);pnlNhaThuocDanhSachThuocTrongBieuMau.add(new JLabel("Thể tích:"));pnlNhaThuocDanhSachThuocTrongBieuMau.add(txtNhaThuocDanhSachThuocTrongTheTich);pnlNhaThuocDanhSachThuocTrongBieuMau.add(new JLabel("Nhóm BHYT:"));pnlNhaThuocDanhSachThuocTrongBieuMau.add(cmpNhaThuocDanhSachThuocTrongCoBaoHiem);
        JTextArea txaNhaThuocDanhSachThuocTrongGhiChu=new JTextArea("Nhập mã ánh xạ đã được đơn vị xác nhận. Trạng thái danh mục BHYT không thay thế quy tắc tính quyền lợi thanh toán.");txaNhaThuocDanhSachThuocTrongGhiChu.setLineWrap(true);txaNhaThuocDanhSachThuocTrongGhiChu.setWrapStyleWord(true);txaNhaThuocDanhSachThuocTrongGhiChu.setEditable(false);txaNhaThuocDanhSachThuocTrongGhiChu.setOpaque(false);
        JPanel pnlNhaThuocDanhSachThuocTrongNoiDung=new JPanel(new BorderLayout(0,10));pnlNhaThuocDanhSachThuocTrongNoiDung.add(new JLabel(thuoc2.ma()+" - "+thuoc2.ten()),BorderLayout.NORTH);pnlNhaThuocDanhSachThuocTrongNoiDung.add(pnlNhaThuocDanhSachThuocTrongBieuMau,BorderLayout.CENTER);pnlNhaThuocDanhSachThuocTrongNoiDung.add(txaNhaThuocDanhSachThuocTrongGhiChu,BorderLayout.SOUTH);pnlNhaThuocDanhSachThuocTrongNoiDung.setPreferredSize(new Dimension(640,290));
        if(JOptionPane.showConfirmDialog(this,pnlNhaThuocDanhSachThuocTrongNoiDung,traditional?"Ánh xạ danh mục học cổ truyền":"Thông tin danh mục / Ánh xạ tân dược",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        var updated=new Thuoc(thuoc2.id(),thuoc2.phienBan(),thuoc2.ma(),txtNhaThuocDanhSachThuocTrongTuongDuong.getText().trim(),thuoc2.ten(),thuoc2.hoatChat(),thuoc2.hamLuong(),txtNhaThuocDanhSachThuocTrongNongDo.getText().trim(),txtNhaThuocDanhSachThuocTrongTheTich.getText().trim(),thuoc2.donVi(),Objects.toString(cmpNhaThuocDanhSachThuocTrongNhom.getSelectedItem(),"").trim(),cmpNhaThuocDanhSachThuocTrongCoBaoHiem.getSelectedIndex()==0?null:cmpNhaThuocDanhSachThuocTrongCoBaoHiem.getSelectedIndex()==1,txtNhaThuocDanhSachThuocTrongThaoDuoc.getText().trim(),thuoc2.kho(),thuoc2.lo(),thuoc2.hanSuDung(),thuoc2.soLuongTon());
        var auth=KhamBenhPhienNguCanh.current();btnNhaThuocDanhSachThuocTrongAnhXaYHocHienDai.setEnabled(false);btnNhaThuocDanhSachThuocTrongAnhXaYHocCoTruyen.setEnabled(false);
        new SwingWorker<vn.clinicmanagement.application.common.KetQua<Void>,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected vn.clinicmanagement.application.common.KetQua<Void> doInBackground(){return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new CapNhatDanhMucThuocDichVu(docThanhVien)).updateDanhMucThuocDichVu(updated,maKhoThanhVien,auth);}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){try{var ketQua=get();if(ketQua.isFailure())message(ketQua.getError().orElseThrow().thongDiep());}catch(Exception ex){message("Không thể lưu thông tin thuốc.");}finally{refreshData();}}
        }.execute();
    }
    // Tạo thuốc
    private void createNhaThuocDanhSachThuocMoi(){
        if(GraphicsEnvironment.isHeadless()||cacDichVuThanhVien==null||cacDichVuThanhVien.saveDrug()==null)return;
        JDialog hopThoai=new JDialog(SwingUtilities.getWindowAncestor(this),"JTuongTech - Thêm Thuốc Mới",Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);hopThoai.setContentPane(new ThongTinThuocBieuMau(cacDichVuThanhVien.saveDrug(),this::refreshData));hopThoai.pack();
        Rectangle gioiHan=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        hopThoai.setSize(Math.min(hopThoai.getWidth(),gioiHan.width),Math.min(hopThoai.getHeight(),gioiHan.height));hopThoai.setLocationRelativeTo(this);hopThoai.setVisible(true);
    }
    // Sửa đầy đủ thuốc
    private void editFullDrug(){
        var thuoc2=selectedDrug();if(thuoc2==null){message("Vui lòng chọn một thuốc để sửa.");return;}
        if(GraphicsEnvironment.isHeadless()||docThanhVien==null)return;
        var auth=KhamBenhPhienNguCanh.current();if(auth==null||!auth.isValid())return;
        boolean canGhi=Set.of("ADMIN","PHARMACIST").contains(auth.maVaiTro())&&cacDichVuThanhVien!=null&&cacDichVuThanhVien.saveDrug()!=null;
        var boXuLyLuu=canGhi?cacDichVuThanhVien.saveDrug():null;
        String tieuDe2=(canGhi?"JTuongTech - Sửa Thuốc: ":"JTuongTech - Thông Tin Thuốc: ")+thuoc2.ma();
        new SwingWorker<Map<String,String>,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected Map<String,String> doInBackground(){return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhSachNhaThuocHandler(docThanhVien)).getDuLieuThuocDayDu(thuoc2.id(),auth.idCoSo());}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){
                try{
                    Map<String,String> vals=get();
                    JDialog hopThoai=new JDialog(SwingUtilities.getWindowAncestor(DanhSachThuocTrongKhoKhung.this),tieuDe2,Dialog.ModalityType.MODELESS);
                    hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                    hopThoai.setContentPane(new ThongTinThuocBieuMau(boXuLyLuu,thuoc2.id(),vals,DanhSachThuocTrongKhoKhung.this::refreshData));
                    hopThoai.pack();
                    Rectangle gioiHan=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                    hopThoai.setSize(Math.min(hopThoai.getWidth(),gioiHan.width),Math.min(hopThoai.getHeight(),gioiHan.height));
                    hopThoai.setLocationRelativeTo(DanhSachThuocTrongKhoKhung.this);hopThoai.setVisible(true);
                }catch(Exception ex){message("Không thể tải chi tiết thuốc.");}
            }
        }.execute();
    }
    // Bật tắt thuốc đang hoạt động
    private void toggleDrugActive(boolean active){
        var thuoc2=selectedDrug();if(thuoc2==null){message("Vui lòng chọn một thuốc.");return;}
        var auth=KhamBenhPhienNguCanh.current();
        if(docThanhVien==null||auth==null||!Set.of("ADMIN","PHARMACIST").contains(auth.maVaiTro())){message("Không có quyền thay đổi trạng thái thuốc.");return;}
        if(!GraphicsEnvironment.isHeadless()){
            int ok=JOptionPane.showConfirmDialog(this,(active?"Mở khóa sử dụng thuốc ":"Khóa (ngừng sử dụng) thuốc ")+thuoc2.ma()+" - "+thuoc2.ten()+"?","Xác nhận",JOptionPane.YES_NO_OPTION);
            if(ok!=JOptionPane.YES_OPTION)return;
        }
        new SwingWorker<Void,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected Void doInBackground(){vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhSachNhaThuocHandler(docThanhVien)).updateTrangThaiThuoc(thuoc2.id(),active,auth.idCoSo(),auth.idNhanVien());return null;}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){
                try{get();message(active?"Đã mở khóa thuốc "+thuoc2.ma():"Đã khóa thuốc "+thuoc2.ma());refreshData();}
                catch(Exception ex){message("Không thể cập nhật trạng thái thuốc.");}
            }
        }.execute();
    }
    // Hiển thị thẻ kho có phân trang SQL (OFFSET / FETCH NEXT)
    private void openNhaThuocTheKhoThuocDaChon(){
        var thuoc2=selectedDrug();if(thuoc2==null){message("Vui lòng chọn một thuốc để xem thẻ kho.");return;}
        var auth=KhamBenhPhienNguCanh.current();if(docThanhVien==null||auth==null||!auth.isValid()||GraphicsEnvironment.isHeadless())return;
        DefaultTableModel dm=new DefaultTableModel(new String[]{"Thời gian","Kho","Số lô","Loại GD","Tồn trước","Thay đổi","Tồn sau","Chứng từ","Người thực hiện"},0){
            @Override public boolean isCellEditable(int r,int c){return false;}
        };
        JTable tbl=new JTable(dm);tbl.setRowHeight(24);
        JLabel lblHeader=new JLabel("<html><b>Thẻ Kho: "+thuoc2.ma()+" — "+thuoc2.ten()+"</b> (đang tải...)</html>");
        var pager=new vn.clinicmanagement.desktop.core.components.ThanhPhanTrang(50,false);
        var fmt=java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
        Runnable loadPage=()->{
            int page=pager.getPageIndex(),size=pager.getPageSize();
            lblHeader.setText("<html><b>Thẻ Kho: "+thuoc2.ma()+" — "+thuoc2.ten()+"</b> (đang tải trang "+page+"...)</html>");
            new SwingWorker<INhaThuocDanhSachRepository.TheKhoPhanTrang,Void>(){
                @Override protected INhaThuocDanhSachRepository.TheKhoPhanTrang doInBackground(){
                    return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop
                            .gan(new DanhSachNhaThuocHandler(docThanhVien))
                            .getTheKhoPhanTrang(thuoc2.id(),auth.idCoSo(),maKhoThanhVien,page,size);
                }
                @Override protected void done(){
                    try{
                        var kq=get();
                        dm.setRowCount(0);
                        for(var r:kq.rows()){
                            dm.addRow(new Object[]{r.thoiGian()!=null?r.thoiGian().format(fmt):"",r.kho(),r.lo(),r.loai(),
                                    r.truoc().stripTrailingZeros().toPlainString(),r.thayDoi().stripTrailingZeros().toPlainString(),
                                    r.sau().stripTrailingZeros().toPlainString(),r.maChungTu(),r.tacNhan()});
                        }
                        pager.update(page,size,kq.total());
                        lblHeader.setText("<html><b>Thẻ Kho: "+thuoc2.ma()+" — "+thuoc2.ten()+"</b> ("+kq.total()+" giao dịch)</html>");
                    }catch(Exception ex){
                        lblHeader.setText("<html><b>Thẻ Kho: "+thuoc2.ma()+"</b> — lỗi tải dữ liệu: "+ex.getMessage()+"</html>");
                    }
                }
            }.execute();
        };
        pager.setOnPageChange((p,s)->loadPage.run());
        JPanel root=new JPanel(new BorderLayout(0,8));root.setBorder(new EmptyBorder(10,10,10,10));
        root.add(lblHeader,BorderLayout.NORTH);
        root.add(new JScrollPane(tbl),BorderLayout.CENTER);
        root.add(pager,BorderLayout.SOUTH);
        root.setPreferredSize(new Dimension(960,480));
        JDialog dlg=new JDialog(SwingUtilities.getWindowAncestor(this),"Thẻ Kho - "+thuoc2.ma(),Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dlg.setContentPane(root);
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        loadPage.run();
        dlg.setVisible(true);
    }
    // Xuất file CSV
    private void issueNhaThuocDanhSachThuocCsv(){
        if(GraphicsEnvironment.isHeadless())return;
        JFileChooser fchNhaThuocDanhSachThuocTrongBoChon=new JFileChooser();fchNhaThuocDanhSachThuocTrongBoChon.setSelectedFile(new java.io.File("danh-sach-thuoc-trong-kho.csv"));
        if(fchNhaThuocDanhSachThuocTrongBoChon.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        try(var boGhi=java.nio.file.Files.newBufferedWriter(fchNhaThuocDanhSachThuocTrongBoChon.getSelectedFile().toPath(),java.nio.charset.StandardCharsets.UTF_8)){
            boGhi.write('\ufeff');
            for(int dong2=-1;dong2<tblNhaThuocDanhSachThuocTrongKho.getRowCount();dong2++){
                for(int col=0;col<tblNhaThuocDanhSachThuocTrongKho.getColumnCount();col++){
                    if(col>0)boGhi.write(',');
                    String val=Objects.toString(dong2<0?tblNhaThuocDanhSachThuocTrongKho.getColumnModel().getColumn(col).getHeaderValue():tblNhaThuocDanhSachThuocTrongKho.getValueAt(dong2,col),"");
                    if(val.startsWith("=")||val.startsWith("+")||val.startsWith("-")||val.startsWith("@"))val="'"+val;
                    boGhi.write("\""+val.replace("\"","\"\"")+"\"");
                }
                boGhi.newLine();
            }
            message("Đã xuất "+tblNhaThuocDanhSachThuocTrongKho.getRowCount()+" dòng ra tệp CSV.");
        }catch(java.io.IOException ex){message("Không thể xuất CSV: "+ex.getMessage());}
    }
    // Hiển thị thông báo
    private void message(String text){if(!GraphicsEnvironment.isHeadless())JOptionPane.showMessageDialog(this,text,"Danh sách thuốc",JOptionPane.INFORMATION_MESSAGE);}
    // Lấy bảng
    public JTable getTable(){return tblNhaThuocDanhSachThuocTrongKho;}
    // Lấy tìm kiếm ô nhập
    public JTextField getSearchField(){return txtNhaThuocDanhSachThuocTrongTimKiem;}
    // Lấy tóm tắt kiểm tra hộp
    public JCheckBox getSummaryCheckBox(){return chkNhaThuocDanhSachThuocTrongHienThiTongHop;}
    // Lấy thanh bên
    public JPanel getSidebar(){return pnlNhaThuocDanhSachThuocTrongBen;}
    // Kiểm tra xem có phải đang tải
    public boolean isLoading(){return taiTacVuNen!=null&&!taiTacVuNen.isDone();}
    @Override public void removeNotify(){if(taiTacVuNen!=null)taiTacVuNen.cancel(true);theHeThanhVien++;super.removeNotify();}
}
