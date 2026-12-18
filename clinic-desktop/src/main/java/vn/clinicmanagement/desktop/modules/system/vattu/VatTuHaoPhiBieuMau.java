package vn.clinicmanagement.desktop.modules.system.vattu;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;

import vn.clinicmanagement.desktop.modules.system.dichvu.CapNhatDichVuBieuMau;
import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;
import vn.clinicmanagement.desktop.modules.system.dichvu.DichVuDanhMucNguon;

import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh;
import vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi;

import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/** Cửa sổ chọn hóa chất và vật tư hao phí, đồng bộ chuẩn giao diện Cập Nhật Dịch Vụ. */
public final class VatTuHaoPhiBieuMau extends JPanel {
    private static final Icon DAU_SAO=new Icon(){public int getIconWidth(){return 16;}public int getIconHeight(){return 16;}
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            Polygon hinhDang=new Polygon();for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;double r=i%2==0?7.5:3;hinhDang.addPoint(x+8+(int)Math.round(Math.cos(a)*r),y+8+(int)Math.round(Math.sin(a)*r));}
            g.setColor(new Color(0,91,174));g.fill(hinhDang);g.dispose();}};
    private record Group(String name,int count,String itemType,String itemGroup){@Override public String toString(){return name+" ("+count+")";}}
    private final DichVuDanhMucNguon nguonThanhVien;
    private final Consumer<VatTuHaoPhiCauHinh> daTiepNhanThanhVien;
    private final boolean duLieuCuChuaPhanTich;
    private final Map<String,Line> luaChonThanhVien=new LinkedHashMap<>();
    private final Map<Stage,JRadioButton> cacGiaiDoan=new EnumMap<>(Stage.class);
    final JButton btnHeThongVatTuHaoPhiTatCaHoaChatVat=new JButton("− Tất Cả Hóa Chất & Vật Tư (0)");
    final JTree treHeThongVatTuHaoPhi=new JTree(new DefaultMutableTreeNode("root"));
    final JTextField txtHeThongVatTuHaoPhiTen=new JTextField(),txtHeThongVatTuHaoPhiQuyCachDongGoi=new JTextField(),txtHeThongVatTuHaoPhiDonVi=new JTextField(),txtHeThongVatTuHaoPhiSoLuongVien2=new JTextField("1");
    final JButton btnHeThongVatTuHaoPhiThem=new JButton("✓ OK (Ctrl+A)"),btnHeThongVatTuHaoPhiLuu=new JButton("Lưu",CapNhatDichVuBieuMau.saveIcon(24));
    final JCheckBox chkHeThongVatTuHaoPhiLamTronLenDinhMuc=new JCheckBox("Làm tròn lên định mức gợi ý");
    final JLabel lblHeThongVatTuHaoPhiDangTaiDanhMucHoa=new JLabel("Đang tải danh mục hóa chất và vật tư…");
    final DefaultTableModel moHinhThanhVien=new DefaultTableModel(new String[]{"Mã HC/VT","Tên hóa chất / vật tư","Loại","Đơn Vị","Quy Cách","Giá BHYT","Giá Viện Phí","Giá Dịch Vụ"},0){public boolean isCellEditable(int r,int c){return false;}};
    final JTable tblHeThongVatTuHaoPhi=new JTable(moHinhThanhVien){
        @Override protected void paintComponent(Graphics g){super.paintComponent(g);g.setColor(new Color(199,207,214));int batDau=getRowCount()*getRowHeight();
            for(int y=batDau;y<getHeight();y+=getRowHeight())g.drawLine(0,y,getWidth(),y);int x=0;for(int i=0;i<getColumnCount();i++){x+=getColumnModel().getColumn(i).getWidth();g.drawLine(x-1,batDau,x-1,getHeight());}}
    };
    final DefaultListModel<Line> moHinhDaChonThanhVien=new DefaultListModel<>();
    final JList<Line> cmpHeThongVatTuHaoPhiDaChon2=new JList<>(moHinhDaChonThanhVien);
    final JSplitPane splHeThongVatTuHaoPhiCot;
    private final JPanel pnlHeThongVatTuHaoPhiBoChinhSua=new JPanel(new GridBagLayout());
    private List<VatTuHaoPhi> danhMucThanhVien2=List.of(),daHienThi=List.of();
    private String loaiDanhMuc="",nhomDanhMuc="",truyVanTimKiem="",duongCoSo;
    private boolean dangThayDoi,daGiaiPhong,dangTaiThanhVien=true,docDuoc=true;
    private VatTuHaoPhi daChonThanhVien;

    public VatTuHaoPhiBieuMau(DichVuDanhMucNguon source,String definition,String legacy,Consumer<VatTuHaoPhiCauHinh> accepted){
        super(new BorderLayout());this.nguonThanhVien=source;this.daTiepNhanThanhVien=accepted;
        duLieuCuChuaPhanTich=(definition==null||definition.isBlank())&&legacy!=null&&!legacy.isBlank();setBackground(Color.WHITE);
        JLabel lblHeThongVatTuHaoPhiDanhSachHoaChatVat=new JLabel("Danh Sách Hóa Chất & Vật Tư"){
            @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();
                var hinhDang=new Polygon(new int[]{0,22,getWidth()-1,getWidth()-1},new int[]{getHeight()-1,0,0,getHeight()-1},4);
                g.setPaint(new GradientPaint(0,0,Color.WHITE,0,getHeight(),new Color(219,235,247)));g.fill(hinhDang);g.setColor(new Color(99,140,172));g.draw(hinhDang);g.dispose();super.paintComponent(graphics);}
        };lblHeThongVatTuHaoPhiDanhSachHoaChatVat.setFont(UngDungPhongChu.THAN_DAM);lblHeThongVatTuHaoPhiDanhSachHoaChatVat.setBorder(new EmptyBorder(4,28,4,14));lblHeThongVatTuHaoPhiDanhSachHoaChatVat.setPreferredSize(new Dimension(175,32));
        JPanel pnlHeThongVatTuHaoPhiThe=new JPanel(new FlowLayout(FlowLayout.LEFT,0,0));pnlHeThongVatTuHaoPhiThe.setPreferredSize(new Dimension(100,34));pnlHeThongVatTuHaoPhiThe.setBackground(DichVuCauHinhGiaoDien.NEN);pnlHeThongVatTuHaoPhiThe.setBorder(BorderFactory.createMatteBorder(0,0,1,0,new Color(68,112,157)));pnlHeThongVatTuHaoPhiThe.add(lblHeThongVatTuHaoPhiDanhSachHoaChatVat);add(pnlHeThongVatTuHaoPhiThe,BorderLayout.NORTH);

        JPanel pnlHeThongVatTuHaoPhiTrai=new JPanel(new BorderLayout());pnlHeThongVatTuHaoPhiTrai.setMinimumSize(new Dimension(190,0));pnlHeThongVatTuHaoPhiTrai.setBackground(Color.WHITE);
        JLabel lblHeThongVatTuHaoPhiDanhMucToanHeThong=new JLabel("Danh mục toàn hệ thống");lblHeThongVatTuHaoPhiDanhMucToanHeThong.setFont(UngDungPhongChu.THAN_DAM);lblHeThongVatTuHaoPhiDanhMucToanHeThong.setBorder(new EmptyBorder(6,10,6,6));pnlHeThongVatTuHaoPhiTrai.add(lblHeThongVatTuHaoPhiDanhMucToanHeThong,BorderLayout.NORTH);
        JPanel pnlHeThongVatTuHaoPhiDanhMuc=new JPanel(new BorderLayout());btnHeThongVatTuHaoPhiTatCaHoaChatVat.setFont(UngDungPhongChu.THAN_DAM);btnHeThongVatTuHaoPhiTatCaHoaChatVat.setBackground(new Color(0,145,255));btnHeThongVatTuHaoPhiTatCaHoaChatVat.setForeground(Color.WHITE);
        btnHeThongVatTuHaoPhiTatCaHoaChatVat.setHorizontalAlignment(SwingConstants.LEFT);btnHeThongVatTuHaoPhiTatCaHoaChatVat.setBorder(new EmptyBorder(2,10,2,6));btnHeThongVatTuHaoPhiTatCaHoaChatVat.setPreferredSize(new Dimension(320,28));btnHeThongVatTuHaoPhiTatCaHoaChatVat.addActionListener(e->{dangThayDoi=true;treHeThongVatTuHaoPhi.clearSelection();dangThayDoi=false;changeCategory("","");});pnlHeThongVatTuHaoPhiDanhMuc.add(btnHeThongVatTuHaoPhiTatCaHoaChatVat,BorderLayout.NORTH);
        treHeThongVatTuHaoPhi.setRootVisible(false);treHeThongVatTuHaoPhi.setShowsRootHandles(true);treHeThongVatTuHaoPhi.setRowHeight(26);treHeThongVatTuHaoPhi.setFont(UngDungPhongChu.THAN);treHeThongVatTuHaoPhi.setBackground(Color.WHITE);
        treHeThongVatTuHaoPhi.setCellRenderer(new DefaultTreeCellRenderer(){public Component getTreeCellRendererComponent(JTree treHeThongVatTuHaoPhiDanhMuc,Object value,boolean selected,boolean expanded,boolean leaf,int row,boolean focus){
            super.getTreeCellRendererComponent(treHeThongVatTuHaoPhiDanhMuc,value,selected,expanded,leaf,row,focus);setLeafIcon(null);setOpenIcon(null);setClosedIcon(null);setFont(row==0?UngDungPhongChu.THAN_DAM:UngDungPhongChu.THAN);return this;}});
        treHeThongVatTuHaoPhi.addTreeSelectionListener(e->{if(dangThayDoi)return;var nutCay=(DefaultMutableTreeNode)treHeThongVatTuHaoPhi.getLastSelectedPathComponent();
            if(nutCay!=null&&nutCay.getUserObject() instanceof Group nhom)changeCategory(nhom.itemType(),nhom.itemGroup());
            else changeCategory("","");});
        JScrollPane scrHeThongVatTuHaoPhiCay=new JScrollPane(treHeThongVatTuHaoPhi);scrHeThongVatTuHaoPhiCay.setBorder(null);pnlHeThongVatTuHaoPhiDanhMuc.add(scrHeThongVatTuHaoPhiCay);pnlHeThongVatTuHaoPhiTrai.add(pnlHeThongVatTuHaoPhiDanhMuc);

        buildEditor();JPanel pnlHeThongVatTuHaoPhiPhai=new JPanel(new BorderLayout());pnlHeThongVatTuHaoPhiPhai.setBackground(DichVuCauHinhGiaoDien.NEN);pnlHeThongVatTuHaoPhiPhai.add(pnlHeThongVatTuHaoPhiBoChinhSua,BorderLayout.NORTH);configureTable();
        JScrollPane scrHeThongVatTuHaoPhiBang=new JScrollPane(tblHeThongVatTuHaoPhi);scrHeThongVatTuHaoPhiBang.setColumnHeaderView(tblHeThongVatTuHaoPhi.getTableHeader());scrHeThongVatTuHaoPhiBang.setBorder(BorderFactory.createMatteBorder(1,0,0,0,DichVuCauHinhGiaoDien.MAU_MUC_VIEN));
        cmpHeThongVatTuHaoPhiDaChon2.setFont(UngDungPhongChu.THAN);cmpHeThongVatTuHaoPhiDaChon2.setFixedCellHeight(26);cmpHeThongVatTuHaoPhiDaChon2.setCellRenderer(new DefaultListCellRenderer(){
            // Hiển thị từng dòng trong danh sách
            public Component getListCellRendererComponent(JList<?> lstHeThongVatTuHaoPhiDanhSach,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(lstHeThongVatTuHaoPhiDanhSach,value,index,selected,focus);
                setBorder(new EmptyBorder(2,8,2,8));
                if(value instanceof Line l){setIcon(DAU_SAO);setText("["+l.typeLabel()+"] "+l.ten()+" ("+l.soLuong().stripTrailingZeros().toPlainString()+")");setToolTipText(l.tenKho());}return this;}});
        var scrHeThongVatTuHaoPhiDaChonKhungCuon=new JScrollPane(cmpHeThongVatTuHaoPhiDaChon2);scrHeThongVatTuHaoPhiDaChonKhungCuon.setPreferredSize(new Dimension(100,130));scrHeThongVatTuHaoPhiDaChonKhungCuon.setBorder(BorderFactory.createMatteBorder(1,0,0,0,DichVuCauHinhGiaoDien.MAU_MUC_VIEN));
        JPanel pnlHeThongVatTuHaoPhiLuoi=new JPanel(new BorderLayout());pnlHeThongVatTuHaoPhiLuoi.add(scrHeThongVatTuHaoPhiBang,BorderLayout.CENTER);pnlHeThongVatTuHaoPhiLuoi.add(scrHeThongVatTuHaoPhiDaChonKhungCuon,BorderLayout.SOUTH);pnlHeThongVatTuHaoPhiPhai.add(pnlHeThongVatTuHaoPhiLuoi,BorderLayout.CENTER);
        splHeThongVatTuHaoPhiCot=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,pnlHeThongVatTuHaoPhiTrai,pnlHeThongVatTuHaoPhiPhai);splHeThongVatTuHaoPhiCot.setBorder(null);splHeThongVatTuHaoPhiCot.setDividerSize(3);splHeThongVatTuHaoPhiCot.setDividerLocation(320);splHeThongVatTuHaoPhiCot.setResizeWeight(.202);add(splHeThongVatTuHaoPhiCot,BorderLayout.CENTER);

        JPanel pnlHeThongVatTuHaoPhiChanTrang=new JPanel(new BorderLayout());
        pnlHeThongVatTuHaoPhiChanTrang.setPreferredSize(new Dimension(100,48));
        pnlHeThongVatTuHaoPhiChanTrang.setBackground(DichVuCauHinhGiaoDien.NEN);pnlHeThongVatTuHaoPhiChanTrang.setBorder(BorderFactory.createMatteBorder(1,0,0,0,new Color(180,185,190)));
        JPanel pnlHeThongVatTuHaoPhiTuyChon=new JPanel(new FlowLayout(FlowLayout.LEFT,16,12));pnlHeThongVatTuHaoPhiTuyChon.setOpaque(false);ButtonGroup canhThoiGian=new ButtonGroup();
        for(Stage giaiDoan:List.of(Stage.RESULT)){var rdoHeThongVatTuHaoPhiNut=new JRadioButton(giaiDoan.title());rdoHeThongVatTuHaoPhiNut.setOpaque(false);rdoHeThongVatTuHaoPhiNut.setFont(UngDungPhongChu.THAN);canhThoiGian.add(rdoHeThongVatTuHaoPhiNut);cacGiaiDoan.put(giaiDoan,rdoHeThongVatTuHaoPhiNut);pnlHeThongVatTuHaoPhiTuyChon.add(rdoHeThongVatTuHaoPhiNut);}
        chkHeThongVatTuHaoPhiLamTronLenDinhMuc.setToolTipText("Làm tròn lên đơn vị nguyên cho lượng gợi ý; vẫn được sửa lượng thực dùng trước khi xác nhận.");DichVuCauHinhGiaoDien.styleCheckBox(chkHeThongVatTuHaoPhiLamTronLenDinhMuc);pnlHeThongVatTuHaoPhiTuyChon.add(chkHeThongVatTuHaoPhiLamTronLenDinhMuc);pnlHeThongVatTuHaoPhiChanTrang.add(pnlHeThongVatTuHaoPhiTuyChon,BorderLayout.CENTER);
        btnHeThongVatTuHaoPhiLuu.setFont(UngDungPhongChu.THAN_DAM);btnHeThongVatTuHaoPhiLuu.setContentAreaFilled(false);btnHeThongVatTuHaoPhiLuu.setBorder(new EmptyBorder(4,12,4,20));btnHeThongVatTuHaoPhiLuu.setIconTextGap(8);btnHeThongVatTuHaoPhiLuu.setPreferredSize(new Dimension(112,46));btnHeThongVatTuHaoPhiLuu.setFocusPainted(false);btnHeThongVatTuHaoPhiLuu.setEnabled(false);btnHeThongVatTuHaoPhiLuu.addActionListener(e->accept());pnlHeThongVatTuHaoPhiChanTrang.add(btnHeThongVatTuHaoPhiLuu,BorderLayout.EAST);add(pnlHeThongVatTuHaoPhiChanTrang,BorderLayout.SOUTH);

        lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setFont(UngDungPhongChu.THAN);lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setForeground(new Color(170,45,25));lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setBorder(new EmptyBorder(4,10,4,10));pnlHeThongVatTuHaoPhiPhai.add(lblHeThongVatTuHaoPhiDangTaiDanhMucHoa,BorderLayout.SOUTH);
        lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.addPropertyChangeListener("text",e->lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setVisible(lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.getText()!=null&&!lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.getText().isBlank()));
        txtHeThongVatTuHaoPhiTen.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){search();}public void removeUpdate(javax.swing.event.DocumentEvent e){search();}public void changedUpdate(javax.swing.event.DocumentEvent e){search();}private void search(){if(!dangThayDoi){truyVanTimKiem=normalize(txtHeThongVatTuHaoPhiTen.getText());filter();}}});
        btnHeThongVatTuHaoPhiThem.addActionListener(e->addSelected());
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control A"),"addMaterial");getActionMap().put("addMaterial",new AbstractAction(){public void actionPerformed(ActionEvent e){addSelected();}});
        for(JTextField txtHeThongVatTuHaoPhiTruong2:List.of(txtHeThongVatTuHaoPhiTen,txtHeThongVatTuHaoPhiSoLuongVien2)){txtHeThongVatTuHaoPhiTruong2.getInputMap().put(KeyStroke.getKeyStroke("control A"),"addMaterial");txtHeThongVatTuHaoPhiTruong2.getActionMap().put("addMaterial",getActionMap().get("addMaterial"));}
        cmpHeThongVatTuHaoPhiDaChon2.getInputMap().put(KeyStroke.getKeyStroke("DELETE"),"remove");cmpHeThongVatTuHaoPhiDaChon2.getInputMap().put(KeyStroke.getKeyStroke("BACK_SPACE"),"remove");
        cmpHeThongVatTuHaoPhiDaChon2.getActionMap().put("remove",new AbstractAction(){public void actionPerformed(ActionEvent e){var dongChiTiet=cmpHeThongVatTuHaoPhiDaChon2.getSelectedValue();if(dongChiTiet!=null){luaChonThanhVien.remove(key(dongChiTiet.idMatHang(),dongChiTiet.idKho()));rebuildChosen();}}});
        JPopupMenu pumHeThongVatTuHaoPhiGoBo=new JPopupMenu();JMenuItem mniHeThongVatTuHaoPhiXoaHoaChatVatTu=new JMenuItem("Xóa hóa chất / vật tư khỏi danh sách");mniHeThongVatTuHaoPhiXoaHoaChatVatTu.addActionListener(e->cmpHeThongVatTuHaoPhiDaChon2.getActionMap().get("remove").actionPerformed(e));pumHeThongVatTuHaoPhiGoBo.add(mniHeThongVatTuHaoPhiXoaHoaChatVatTu);cmpHeThongVatTuHaoPhiDaChon2.setComponentPopupMenu(pumHeThongVatTuHaoPhiGoBo);
        try{var banDau=VatTuHaoPhiCauHinh.docCauHinhVatTuHaoPhi(definition);banDau.cacDong().forEach(l->{var toanCuc=new Line(l.idMatHang(),0,l.ma(),l.ten(),l.donVi(),l.quyCachDongGoi(),"",l.soLuong(),l.loaiMatHang());luaChonThanhVien.merge(key(toanCuc.idMatHang(),0),toanCuc,(prior,incoming)->new Line(prior.idMatHang(),0,prior.ma(),prior.ten(),prior.donVi(),prior.quyCachDongGoi(),"",prior.soLuong().add(incoming.soLuong()),prior.loaiMatHang()));});chkHeThongVatTuHaoPhiLamTronLenDinhMuc.setSelected(banDau.lamTron());if(cacGiaiDoan.containsKey(banDau.giaiDoan()))cacGiaiDoan.get(banDau.giaiDoan()).setSelected(true);
            else if(!banDau.cacDong().isEmpty())lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText("Thời điểm cũ chưa được hỗ trợ. Chọn kê khi trả kết quả để lưu cấu hình mới.");
            rebuildChosen();duongCoSo=current().chuyenCauHinhSangChuoi();}
        catch(IllegalArgumentException ex){docDuoc=false;lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText(ex.getMessage());duongCoSo="";}
        if((definition==null||definition.isBlank())&&legacy!=null&&!legacy.isBlank())lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText("Cấu hình cũ được giữ nguyên ở dịch vụ. Chọn hóa chất / vật tư để lập lại danh sách hao phí.");
        load();
    }

    private int chieuRongBoCuc;
    @Override public void doLayout(){if(splHeThongVatTuHaoPhiCot!=null&&chieuRongBoCuc!=getWidth()){chieuRongBoCuc=getWidth();splHeThongVatTuHaoPhiCot.setDividerLocation(Math.max(200,(int)Math.round(getWidth()*.202)));}super.doLayout();}

    // Dựng bộ sửa ô
    private void buildEditor(){
        pnlHeThongVatTuHaoPhiBoChinhSua.setBackground(DichVuCauHinhGiaoDien.NEN);
        pnlHeThongVatTuHaoPhiBoChinhSua.setBorder(new EmptyBorder(8,10,8,10));
        for(var txtHeThongVatTuHaoPhiTruong4:List.of(txtHeThongVatTuHaoPhiTen,txtHeThongVatTuHaoPhiQuyCachDongGoi,txtHeThongVatTuHaoPhiDonVi,txtHeThongVatTuHaoPhiSoLuongVien2))DichVuCauHinhGiaoDien.styleTextField(txtHeThongVatTuHaoPhiTruong4);
        txtHeThongVatTuHaoPhiSoLuongVien2.setHorizontalAlignment(SwingConstants.CENTER);
        for(var txtHeThongVatTuHaoPhiTruong:List.of(txtHeThongVatTuHaoPhiQuyCachDongGoi,txtHeThongVatTuHaoPhiDonVi)){txtHeThongVatTuHaoPhiTruong.setEditable(false);txtHeThongVatTuHaoPhiTruong.setBackground(Color.WHITE);}

        JButton btnHeThongVatTuHaoPhiChon=pickerButton();
        btnHeThongVatTuHaoPhiChon.addActionListener(e->{if(daHienThi.isEmpty())return;JComboBox<VatTuHaoPhi> cmpHeThongVatTuHaoPhiTuyChon=new JComboBox<>(daHienThi.toArray(VatTuHaoPhi[]::new));
            if(JOptionPane.showConfirmDialog(this,cmpHeThongVatTuHaoPhiTuyChon,"Chọn hóa chất / vật tư",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION)select((VatTuHaoPhi)cmpHeThongVatTuHaoPhiTuyChon.getSelectedItem());});

        btnHeThongVatTuHaoPhiThem.setFont(UngDungPhongChu.THAN_DAM);
        btnHeThongVatTuHaoPhiThem.setBackground(new Color(255,221,105));btnHeThongVatTuHaoPhiThem.setForeground(new Color(0,70,35));btnHeThongVatTuHaoPhiThem.setFocusPainted(false);
        btnHeThongVatTuHaoPhiThem.setPreferredSize(new Dimension(145,DichVuCauHinhGiaoDien.CHIEU_CAO_DAU_VAO));
        btnHeThongVatTuHaoPhiThem.setMinimumSize(new Dimension(130,DichVuCauHinhGiaoDien.CHIEU_CAO_DAU_VAO));

        var pnlHeThongVatTuHaoPhiTen=withPicker(txtHeThongVatTuHaoPhiTen,btnHeThongVatTuHaoPhiChon);

        // Row 0: Tên hóa chất / vật tư | Đóng gói | Đơn vị tính
        addCell(DichVuCauHinhGiaoDien.caption("Tên HC / VT:"),0,0,1,0,GridBagConstraints.NONE,new Insets(0,0,6,6));
        addCell(pnlHeThongVatTuHaoPhiTen,1,0,3,3.2,GridBagConstraints.HORIZONTAL,new Insets(0,0,6,12));
        addCell(DichVuCauHinhGiaoDien.caption("Đóng gói:"),4,0,1,0,GridBagConstraints.NONE,new Insets(0,0,6,6));
        addCell(txtHeThongVatTuHaoPhiQuyCachDongGoi,5,0,1,1.4,GridBagConstraints.HORIZONTAL,new Insets(0,0,6,12));
        addCell(DichVuCauHinhGiaoDien.caption("Đơn vị tính:"),6,0,1,0,GridBagConstraints.NONE,new Insets(0,0,6,6));
        addCell(txtHeThongVatTuHaoPhiDonVi,7,0,1,1.0,GridBagConstraints.HORIZONTAL,new Insets(0,0,6,0));

        // Row 1: Số lượng | phạm vi cài đặt | ✓ OK (Ctrl+A)
        addCell(DichVuCauHinhGiaoDien.caption("Số lượng:"),0,1,1,0,GridBagConstraints.NONE,new Insets(0,0,0,6));
        addCell(txtHeThongVatTuHaoPhiSoLuongVien2,1,1,1,0.9,GridBagConstraints.HORIZONTAL,new Insets(0,0,0,12));
        addCell(DichVuCauHinhGiaoDien.caption("Định mức dịch vụ áp dụng toàn hệ thống"),2,1,5,4.5,GridBagConstraints.HORIZONTAL,new Insets(0,0,0,12));
        addCell(btnHeThongVatTuHaoPhiThem,7,1,1,0,GridBagConstraints.HORIZONTAL,new Insets(0,0,0,0));
    }
    // Xử lý picker nút bấm
    private static JButton pickerButton(){
        JButton btnHeThongVatTuHaoPhiThaoTac=new JButton("…");btnHeThongVatTuHaoPhiThaoTac.setFont(UngDungPhongChu.THAN_DAM);btnHeThongVatTuHaoPhiThaoTac.setMargin(new Insets(0,0,0,0));btnHeThongVatTuHaoPhiThaoTac.setFocusable(false);
        btnHeThongVatTuHaoPhiThaoTac.setPreferredSize(new Dimension(DichVuCauHinhGiaoDien.CHIEU_RONG_BO_CHON,DichVuCauHinhGiaoDien.CHIEU_CAO_DAU_VAO));
        btnHeThongVatTuHaoPhiThaoTac.setMinimumSize(new Dimension(DichVuCauHinhGiaoDien.CHIEU_RONG_BO_CHON,DichVuCauHinhGiaoDien.CHIEU_CAO_DAU_VAO));
        return btnHeThongVatTuHaoPhiThaoTac;
    }
    // Xử lý với picker
    private static JPanel withPicker(JTextField txtHeThongVatTuHaoPhiTruong3,JButton btnHeThongVatTuHaoPhiThaoTac2){
        var pnlHeThongVatTuHaoPhiBoNoiDung=new JPanel(new BorderLayout(2,0));pnlHeThongVatTuHaoPhiBoNoiDung.setOpaque(false);
        pnlHeThongVatTuHaoPhiBoNoiDung.add(txtHeThongVatTuHaoPhiTruong3,BorderLayout.CENTER);pnlHeThongVatTuHaoPhiBoNoiDung.add(btnHeThongVatTuHaoPhiThaoTac2,BorderLayout.EAST);return pnlHeThongVatTuHaoPhiBoNoiDung;
    }
    // Thêm ô
    private void addCell(JComponent cmpHeThongVatTuHaoPhiThanhPhan,int x,int y,int w,double wx,int fill,Insets insets){
        var gbc=new GridBagConstraints();
        gbc.gridx=x;gbc.gridy=y;gbc.gridwidth=w;gbc.weightx=wx;gbc.fill=fill;gbc.anchor=GridBagConstraints.WEST;gbc.insets=insets;
        pnlHeThongVatTuHaoPhiBoChinhSua.add(cmpHeThongVatTuHaoPhiThanhPhan,gbc);
    }

    // Cấu hình bảng
    private void configureTable(){
        tblHeThongVatTuHaoPhi.setRowHeight(28);tblHeThongVatTuHaoPhi.setFont(UngDungPhongChu.THAN);tblHeThongVatTuHaoPhi.setFillsViewportHeight(true);tblHeThongVatTuHaoPhi.setBackground(Color.WHITE);tblHeThongVatTuHaoPhi.setGridColor(new Color(199,207,214));
        tblHeThongVatTuHaoPhi.setCellSelectionEnabled(true);tblHeThongVatTuHaoPhi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tblHeThongVatTuHaoPhi.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        tblHeThongVatTuHaoPhi.getTableHeader().setReorderingAllowed(false);tblHeThongVatTuHaoPhi.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);tblHeThongVatTuHaoPhi.getTableHeader().setPreferredSize(new Dimension(100,30));
        int[] cacDoRong={105,300,100,75,150,105,105,110};
        for(int i=0;i<cacDoRong.length;i++){
            var col=tblHeThongVatTuHaoPhi.getColumnModel().getColumn(i);col.setPreferredWidth(cacDoRong[i]);
        }
        tblHeThongVatTuHaoPhi.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable tblHeThongVatTuHaoPhiDanhSach,Object value,boolean selected,boolean focus,int row,int column){
            super.getTableCellRendererComponent(tblHeThongVatTuHaoPhiDanhSach,value,selected,focus,row,column);setBorder(new EmptyBorder(1,6,1,6));setBackground(selected?new Color(215,239,251):row%2==0?new Color(247,247,247):Color.WHITE);setForeground(Color.BLACK);setHorizontalAlignment(column>=5?RIGHT:column==2||column==3?CENTER:LEFT);return this;}});
        tblHeThongVatTuHaoPhi.getSelectionModel().addListSelectionListener(e->{int dong=tblHeThongVatTuHaoPhi.getSelectedRow();if(!e.getValueIsAdjusting()&&!dangThayDoi&&dong>=0&&dong<daHienThi.size())select(daHienThi.get(dong));});
        tblHeThongVatTuHaoPhi.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&SwingUtilities.isLeftMouseButton(e))addSelected();}});
    }
    // Tải dữ liệu giao diện
    private void load(){
        btnHeThongVatTuHaoPhiThem.setEnabled(false);new SwingWorker<List<VatTuHaoPhi>,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected List<VatTuHaoPhi> doInBackground(){return nguonThanhVien.loadMaterials();}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){if(daGiaiPhong)return;try{
                // Mỗi item chỉ xuất hiện một lần, không phụ thuộc kho có tồn hay khoa đăng nhập.
                Map<Integer,VatTuHaoPhi> cacPhanTu=new LinkedHashMap<>();
                for(var m:get())cacPhanTu.putIfAbsent(m.id(),new VatTuHaoPhi(m.id(),m.ma(),m.ten(),m.donVi(),m.quyCachDongGoi(),m.nhom(),0,"",m.giaBaoHiem(),m.giaBenhVien(),m.giaDichVu(),m.loaiMatHang()));
                danhMucThanhVien2=List.copyOf(cacPhanTu.values());dangTaiThanhVien=false;buildCategories();filter();
                if(!luaChonThanhVien.isEmpty()){
                    var dauTien=luaChonThanhVien.values().iterator().next();
                    daHienThi.stream().filter(m->m.id()==dauTien.idMatHang()).findFirst().ifPresent(m->{
                        dangThayDoi=true;tblHeThongVatTuHaoPhi.changeSelection(daHienThi.indexOf(m),1,false,false);dangThayDoi=false;daChonThanhVien=m;
                    });
                }
                if(daChonThanhVien!=null)select(daChonThanhVien);btnHeThongVatTuHaoPhiLuu.setEnabled(docDuoc);if(danhMucThanhVien2.isEmpty())lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText("Hệ thống chưa có danh mục hóa chất / vật tư.");else if(lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.getText().startsWith("Đang tải"))lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText(" ");
            }catch(Exception ex){dangTaiThanhVien=false;lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText("Không tải được danh mục hóa chất / vật tư. Đóng và mở lại để thử lại.");}}
        }.execute();
    }
    private void changeCategory(String type,String group){
        loaiDanhMuc=type;nhomDanhMuc=group;truyVanTimKiem="";
        dangThayDoi=true;txtHeThongVatTuHaoPhiTen.setText("");dangThayDoi=false;
        filter();if(daChonThanhVien!=null)select(daChonThanhVien);
    }
    // Chỉ dựng cây khi nạp danh mục để giữ nguyên nhóm đang được chọn khi lọc.
    private void buildCategories(){
        dangThayDoi=true;
        var goc=new DefaultMutableTreeNode("root");
        for(String loai:List.of("HOA_CHAT","VAT_TU")){
            List<VatTuHaoPhi> typed=danhMucThanhVien2.stream().filter(m->loai.equals(catalogType(m))).toList();if(typed.isEmpty())continue;
            String nhan="HOA_CHAT".equals(loai)?"Hóa chất":"Vật tư";
            var loaiNutCay=new DefaultMutableTreeNode(new Group(nhan,typed.size(),loai,""));goc.add(loaiNutCay);
            Map<String,Integer> cacNhom=new LinkedHashMap<>();typed.forEach(m->cacNhom.merge(m.nhom(),1,Integer::sum));
            cacNhom.forEach((groupName,count)->{if(!groupName.isBlank()&&!groupName.equalsIgnoreCase("Hóa chất")&&!groupName.equalsIgnoreCase("Vật tư"))loaiNutCay.add(new DefaultMutableTreeNode(new Group(groupName,count,loai,groupName)));});
        }
        treHeThongVatTuHaoPhi.setModel(new DefaultTreeModel(goc));for(int i=0;i<treHeThongVatTuHaoPhi.getRowCount();i++)treHeThongVatTuHaoPhi.expandRow(i);
        btnHeThongVatTuHaoPhiTatCaHoaChatVat.setText("− Tất Cả Hóa Chất & Vật Tư ("+danhMucThanhVien2.size()+")");dangThayDoi=false;
    }
    // Lọc loại / nhóm và từ khóa trong toàn bộ danh mục hệ thống.
    private void filter(){
        daHienThi=danhMucThanhVien2.stream().filter(m->loaiDanhMuc.isBlank()||loaiDanhMuc.equals(catalogType(m)))
                .filter(m->nhomDanhMuc.isBlank()||nhomDanhMuc.equals(m.nhom()))
                .filter(m->normalize(m.ma()+" "+m.ten()+" "+m.nhom()).contains(truyVanTimKiem)).toList();
        dangThayDoi=true;moHinhThanhVien.setRowCount(0);for(var m:daHienThi)moHinhThanhVien.addRow(new Object[]{m.ma(),m.ten(),m.typeLabel(),m.donVi(),m.quyCachDongGoi(),price(m.giaBaoHiem()),price(m.giaBenhVien()),price(m.giaDichVu())});
        daChonThanhVien=daHienThi.isEmpty()?null:daHienThi.get(0);btnHeThongVatTuHaoPhiThem.setEnabled(!dangTaiThanhVien&&docDuoc&&daChonThanhVien!=null);if(!daHienThi.isEmpty())tblHeThongVatTuHaoPhi.changeSelection(0,1,false,false);
        txtHeThongVatTuHaoPhiQuyCachDongGoi.setText(daChonThanhVien==null?"":daChonThanhVien.quyCachDongGoi());txtHeThongVatTuHaoPhiDonVi.setText(daChonThanhVien==null?"":daChonThanhVien.donVi());dangThayDoi=false;
    }
    // Chọn
    private void select(VatTuHaoPhi material){if(material==null)return;daChonThanhVien=material;dangThayDoi=true;var existing=luaChonThanhVien.get(key(material.id(),material.idKho()));txtHeThongVatTuHaoPhiSoLuongVien2.setText(existing==null?"1":existing.soLuong().stripTrailingZeros().toPlainString());txtHeThongVatTuHaoPhiTen.setText(material.ten());txtHeThongVatTuHaoPhiQuyCachDongGoi.setText(material.quyCachDongGoi());txtHeThongVatTuHaoPhiDonVi.setText(material.donVi());dangThayDoi=false;btnHeThongVatTuHaoPhiThem.setEnabled(docDuoc&&!dangTaiThanhVien);}
    // Thêm đang chọn
    void addSelected(){
        if(dangTaiThanhVien||!docDuoc||daChonThanhVien==null)return;
        try{var n=DichVuCauHinh.number(txtHeThongVatTuHaoPhiSoLuongVien2.getText());if(n==null||n.signum()<=0)throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
            var vatTu=daChonThanhVien;Line dongChiTiet=new Line(vatTu.id(),vatTu.idKho(),vatTu.ma(),vatTu.ten(),vatTu.donVi(),vatTu.quyCachDongGoi(),vatTu.tenKho(),n,vatTu.loaiMatHang());
            if(luaChonThanhVien.size()>=100&&!luaChonThanhVien.containsKey(key(dongChiTiet.idMatHang(),dongChiTiet.idKho())))throw new IllegalArgumentException("Tối đa 100 dòng hao phí.");
            luaChonThanhVien.put(key(dongChiTiet.idMatHang(),dongChiTiet.idKho()),dongChiTiet);rebuildChosen();lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText("Đã chọn "+luaChonThanhVien.size()+" hóa chất / vật tư. Chọn thời điểm kê và nhấn Lưu.");
        }catch(IllegalArgumentException ex){lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText(ex.getMessage());}
    }
    // Dựng lại chosen
    private void rebuildChosen(){moHinhDaChonThanhVien.clear();luaChonThanhVien.values().forEach(moHinhDaChonThanhVien::addElement);}
    // Lấy thông tin hiện tại
    VatTuHaoPhiCauHinh current(){return new VatTuHaoPhiCauHinh(cacGiaiDoan.entrySet().stream().filter(e->e.getValue().isSelected()).map(Map.Entry::getKey).findFirst().orElse(Stage.NONE),chkHeThongVatTuHaoPhiLamTronLenDinhMuc.isSelected(),List.copyOf(luaChonThanhVien.values()));}
    // Xử lý accept
    void accept(){if(dangTaiThanhVien||!docDuoc)return;try{var giaTri=current();
        if(duLieuCuChuaPhanTich&&giaTri.cacDong().isEmpty()){lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText("Cấu hình cũ được giữ nguyên. Chọn hóa chất / vật tư và thời điểm kê để thay đổi.");return;}
        giaTri.kiemTraCauHinhVatTuHaoPhi();duongCoSo=giaTri.chuyenCauHinhSangChuoi();daTiepNhanThanhVien.accept(giaTri);}catch(IllegalArgumentException ex){lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.setText(ex.getMessage());}}
    // Kiểm tra có được phép đóng
    public boolean canClose(){return !docDuoc||duongCoSo==null||duongCoSo.equals(current().chuyenCauHinhSangChuoi())||(!GraphicsEnvironment.isHeadless()&&JOptionPane.showConfirmDialog(this,"Đóng và bỏ lựa chọn vật tư chưa lưu?","Vật Tư Hao Phí",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION);}
    // Đóng cửa sổ và giải phóng tài nguyên
    public void dispose(){daGiaiPhong=true;}
    // Xử lý khóa
    private static String key(int item,int warehouse){return item+":"+warehouse;}
    private static String catalogType(VatTuHaoPhi item){return item.isChemical()?"HOA_CHAT":"VAT_TU";}
    // Chuẩn hóa
    private static String normalize(String value){return java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT).trim();}
    // Xử lý đơn giá
    private static String price(BigDecimal value){return value==null?"":java.text.NumberFormat.getNumberInstance(Locale.US).format(value);}
}
