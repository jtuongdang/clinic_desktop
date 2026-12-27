package vn.clinicmanagement.desktop.modules.pharmacy.phieu;

import vn.clinicmanagement.application.inventory.handler.XuatLeThuocHandler;
import vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap.ThanhPhanNhapNhaCungCap;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository.*;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.DateTimeException;
import java.time.format.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import static vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap.ThanhPhanNhapNhaCungCap.MauPanel;
import static vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap.ThanhPhanNhapNhaCungCap.button;

public final class XuatLeThuocBieuMau extends JPanel {
    private static final DateTimeFormatter NGAY_THANH_VIEN2 = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Color MAU_DO_RUOU = new Color(145,20,20), LUOI = new Color(218,222,227);
    private static final Font KIEU_CHU = new Font("Arial",Font.PLAIN,13);
    private final IPhieuXuatLeRepository dichVuThanhVien;
    private final PhanQuyenNguCanh xacThucThanhVien = KhamBenhPhienNguCanh.current();
    private final Runnable lamMoiCha;
    private final String tieuDeTieuDe;
    private final UUID khoaThanhVien3 = UUID.randomUUID();
    private final Map<String,JTextField> cacTruongThanhVien = new LinkedHashMap<>();
    private final JComboBox<Warehouse> cmpNhaThuocXuatLeThuocKho2 = new JComboBox<>();
    private final JComboBox<UnitOption> cmpNhaThuocXuatLeThuocDonViHop = new JComboBox<>();
    private final JComboBox<String> cmpNhaThuocXuatLeThuocGioiTinh = new JComboBox<>(new String[]{"","Nam","Nữ","Khác"});
    private final JButton btnNhaThuocXuatLeThuocChon = new JButton("…"), btnNhaThuocXuatLeThuocCapNhat = new JButton("Cập Nhật (Ctrl+A)");
    private final JButton btnNhaThuocXuatLeThuocLuu8 = button("Lưu (F8)","save"), btnNhaThuocXuatLeThuocLuuIn9 = button("Lưu + In (F9)","save");
    private final JLabel lblNhaThuocXuatLeThuoc0D = new JLabel("0đ"), lblNhaThuocXuatLeThuocTrangThaiVien2 = new JLabel(" ");
    private final JPanel pnlNhaThuocXuatLeThuocTieuDeVien3 = new JPanel();
    private final List<Line> cacDongChiTietThanhVien = new ArrayList<>();
    private final DefaultTableModel moHinhThanhVien = new DefaultTableModel(new String[]{"STT","Mã Thuốc","Tên Thuốc","Đơn Vị Tính",
            "Số Lượng","Giá bán","VAT(%)","Thành Tiền","Miễn Giảm(%)","SĐK","Số Lô","Hạn Sử Dụng"},0) {
        @Override public boolean isCellEditable(int row,int col) { return false; }
    };
    private final JTable tblNhaThuocXuatLeThuoc = new JTable(moHinhThanhVien) {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (isPaintingForPrint()) return;
            int tren = getRowCount()*getRowHeight();
            g.setColor(LUOI);
            for(int y=tren+getRowHeight()-1;y<getHeight();y+=getRowHeight()) g.drawLine(0,y,getWidth(),y);
            int x=0;
            for(var col : Collections.list(getColumnModel().getColumns())) {
                x+=col.getWidth(); g.drawLine(x-1,tren,x-1,getHeight());
            }
        }
    };
    private List<Lot> cacLoThanhVien2 = List.of();
    private Lot daChonThanhVien;
    private BigDecimal giamGiaThanhVien = BigDecimal.ZERO;
    private boolean dangLuu, daLuuThanhVien;
    private int theHeThanhVien;

    public XuatLeThuocBieuMau(IPhieuXuatLeRepository service,Integer initialWarehouse,Runnable refreshParent) {
        this(service, initialWarehouse, refreshParent, "XUẤT THUỐC CHO KHÁCH MUA LẺ");
    }

    public XuatLeThuocBieuMau(IPhieuXuatLeRepository service,Integer initialWarehouse,Runnable refreshParent,String headingTitle) {
        super(new BorderLayout());
        this.dichVuThanhVien=service;
        this.lamMoiCha=refreshParent;
        this.tieuDeTieuDe=headingTitle!=null&&!headingTitle.isBlank()?headingTitle.toUpperCase(Locale.ROOT):"XUẤT THUỐC CHO KHÁCH MUA LẺ";
        setPreferredSize(new Dimension(1280,680));
        pnlNhaThuocXuatLeThuocTieuDeVien3.setLayout(new BoxLayout(pnlNhaThuocXuatLeThuocTieuDeVien3,BoxLayout.Y_AXIS));
        pnlNhaThuocXuatLeThuocTieuDeVien3.add(heading());
        pnlNhaThuocXuatLeThuocTieuDeVien3.add(customerFields());
        pnlNhaThuocXuatLeThuocTieuDeVien3.add(drugFields());
        if (!"XUẤT THUỐC CHO KHÁCH MUA LẺ".equals(this.tieuDeTieuDe) && cacTruongThanhVien.get("Ghi chú") != null) {
            cacTruongThanhVien.get("Ghi chú").setText(headingTitle);
        }
        add(pnlNhaThuocXuatLeThuocTieuDeVien3,BorderLayout.NORTH);
        add(grid(),BorderLayout.CENTER);
        add(footer(),BorderLayout.SOUTH);
        bind("F8",()->saveNhaThuocXuatLePhieuXuat(false)); bind("F9",()->saveNhaThuocXuatLePhieuXuat(true)); bind("ctrl A",this::applyNhaThuocXuatLeDongHang);
        for(String k:List.of("Số lượng","%VAT","HDSD","Chẩn đoán")){
            var txtNhaThuocXuatLeThuocDauVao=cacTruongThanhVien.get(k);
            txtNhaThuocXuatLeThuocDauVao.getInputMap().put(KeyStroke.getKeyStroke("ctrl A"),"addRetailLine");
            txtNhaThuocXuatLeThuocDauVao.getActionMap().put("addRetailLine",getActionMap().get("ctrl A"));
        }
        btnNhaThuocXuatLeThuocChon.addActionListener(e->pick(text("Tên thuốc")));
        cacTruongThanhVien.get("Tên thuốc").addActionListener(e->pick(text("Tên thuốc")));
        cacTruongThanhVien.get("Mã vạch").addActionListener(e->pick(text("Mã vạch")));
        btnNhaThuocXuatLeThuocCapNhat.addActionListener(e->applyNhaThuocXuatLeDongHang());
        btnNhaThuocXuatLeThuocLuu8.addActionListener(e->saveNhaThuocXuatLePhieuXuat(false)); btnNhaThuocXuatLeThuocLuuIn9.addActionListener(e->saveNhaThuocXuatLePhieuXuat(true));
        watch(cacTruongThanhVien.get("Số lượng"),this::displayAmount);
        watch(cacTruongThanhVien.get("%VAT"),this::displayAmount);
        cmpNhaThuocXuatLeThuocDonViHop.addActionListener(e->xuLyNhaThuocXuatLeDoiDonVi());
        cmpNhaThuocXuatLeThuocKho2.addActionListener(e->loadNhaThuocXuatLeLoHang());
        controls();
        if(service==null || !vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(xacThucThanhVien, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM)) {
            lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Cần đăng nhập bằng tài khoản có quyền xuất thuốc.");
        } else {
            lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Đang tải kho thuốc…");
            async(()->new XuatLeThuocHandler(service).getDanhSachKho(xacThucThanhVien), values->{
                cmpNhaThuocXuatLeThuocKho2.setModel(new DefaultComboBoxModel<>(values.toArray(Warehouse[]::new)));
                values.stream().filter(w->Objects.equals(initialWarehouse,w.id())).findFirst().ifPresent(cmpNhaThuocXuatLeThuocKho2::setSelectedItem);
                loadNhaThuocXuatLeLoHang();
            });
        }
    }

    // Xử lý heading
    private JPanel heading() {
        JPanel pnlNhaThuocXuatLeThuocNoiDung=new JPanel(new BorderLayout());
        pnlNhaThuocXuatLeThuocNoiDung.setBackground(Color.WHITE); pnlNhaThuocXuatLeThuocNoiDung.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,LUOI),new EmptyBorder(4,12,4,14)));
        pnlNhaThuocXuatLeThuocNoiDung.setMaximumSize(new Dimension(Integer.MAX_VALUE,46)); pnlNhaThuocXuatLeThuocNoiDung.setPreferredSize(new Dimension(1280,46));
        JButton btnNhaThuocXuatLeThuocTrinhDon=button("","menu");btnNhaThuocXuatLeThuocTrinhDon.setToolTipText("Thao tác phiếu");
        var pumNhaThuocXuatLeThuocCuaSoBatLen=new JPopupMenu();
        item(pumNhaThuocXuatLeThuocCuaSoBatLen,"Chọn thuốc trong kho",()->pick(""));
        item(pumNhaThuocXuatLeThuocCuaSoBatLen,"Tải lại lô thuốc",this::loadNhaThuocXuatLeLoHang);
        item(pumNhaThuocXuatLeThuocCuaSoBatLen,"Sửa dòng đã chọn",this::editLine);
        item(pumNhaThuocXuatLeThuocCuaSoBatLen,"Xóa dòng đã chọn",this::removeLine);
        item(pumNhaThuocXuatLeThuocCuaSoBatLen,"Bỏ dòng đang nhập",this::deleteNhaThuocXuatLeDongHang);
        btnNhaThuocXuatLeThuocTrinhDon.addActionListener(e->pumNhaThuocXuatLeThuocCuaSoBatLen.show(btnNhaThuocXuatLeThuocTrinhDon,0,btnNhaThuocXuatLeThuocTrinhDon.getHeight()));pnlNhaThuocXuatLeThuocNoiDung.add(btnNhaThuocXuatLeThuocTrinhDon,BorderLayout.WEST);
        JLabel lblNhaThuocXuatLeThuocTieuDe=new JLabel(tieuDeTieuDe);
        lblNhaThuocXuatLeThuocTieuDe.setForeground(MAU_DO_RUOU);lblNhaThuocXuatLeThuocTieuDe.setFont(KIEU_CHU.deriveFont(Font.BOLD,20f));pnlNhaThuocXuatLeThuocNoiDung.add(lblNhaThuocXuatLeThuocTieuDe,BorderLayout.EAST);
        return pnlNhaThuocXuatLeThuocNoiDung;
    }

    // Xử lý customer các ô nhập
    private MauPanel customerFields() {
        MauPanel cmpNhaThuocXuatLeThuocDieuKhien5=new MauPanel(96);
        control(cmpNhaThuocXuatLeThuocDieuKhien5,"Kho thuốc",cmpNhaThuocXuatLeThuocKho2,9,5,99,334);
        field(cmpNhaThuocXuatLeThuocDieuKhien5,"Ngày lập",345,5,437,554,true).setText(NGAY_THANH_VIEN2.format(LocalDate.now()));
        JButton btnNhaThuocXuatLeThuocNgayBoChon=new JButton("▾");btnNhaThuocXuatLeThuocNgayBoChon.setToolTipText("Chọn ngày lập");
        btnNhaThuocXuatLeThuocNgayBoChon.setMargin(new Insets(0,0,0,0));cmpNhaThuocXuatLeThuocDieuKhien5.place(btnNhaThuocXuatLeThuocNgayBoChon,554,5,24,23);
        btnNhaThuocXuatLeThuocNgayBoChon.addActionListener(e->chooseDate());
        field(cmpNhaThuocXuatLeThuocDieuKhien5,"Người lập",587,5,674,928,false).setText(NguoiDungPhien.getInstance().getFullName());
        field(cmpNhaThuocXuatLeThuocDieuKhien5,"Mã BN",9,34,99,237,true); field(cmpNhaThuocXuatLeThuocDieuKhien5,"Họ và tên",246,34,333,578,true);
        field(cmpNhaThuocXuatLeThuocDieuKhien5,"Tuổi",587,34,674,751,true); control(cmpNhaThuocXuatLeThuocDieuKhien5,"Giới tính",cmpNhaThuocXuatLeThuocGioiTinh,761,34,848,927);
        field(cmpNhaThuocXuatLeThuocDieuKhien5,"Địa chỉ",936,34,1026,1329,true); field(cmpNhaThuocXuatLeThuocDieuKhien5,"Điện thoại",1338,34,1433,1572,true);
        field(cmpNhaThuocXuatLeThuocDieuKhien5,"Email",9,63,99,237,true); field(cmpNhaThuocXuatLeThuocDieuKhien5,"Ghi chú",246,63,333,691,true);
        expandedField(cmpNhaThuocXuatLeThuocDieuKhien5,"Bác sĩ",700,63,793,1105);
        cmpNhaThuocXuatLeThuocDieuKhien5.setBorder(new MatteBorder(0,0,1,0,Color.GRAY)); return cmpNhaThuocXuatLeThuocDieuKhien5;
    }

    // Chọn ngày
    private void chooseDate() {
        LocalDate day;
        try { day=LocalDate.parse(text("Ngày lập"),NGAY_THANH_VIEN2); }
        catch(DateTimeException ex){day=LocalDate.now();}
        var spnNhaThuocXuatLeThuocBoChon=new JSpinner(new SpinnerDateModel(java.sql.Date.valueOf(day),null,null,Calendar.DAY_OF_MONTH));
        spnNhaThuocXuatLeThuocBoChon.setEditor(new JSpinner.DateEditor(spnNhaThuocXuatLeThuocBoChon,"dd/MM/yyyy"));
        if(JOptionPane.showConfirmDialog(this,spnNhaThuocXuatLeThuocBoChon,"Ngày lập phiếu",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){
            try {
                spnNhaThuocXuatLeThuocBoChon.commitEdit();
                Calendar lich=Calendar.getInstance();lich.setTime((java.util.Date)spnNhaThuocXuatLeThuocBoChon.getValue());
                put("Ngày lập",NGAY_THANH_VIEN2.format(LocalDate.of(lich.get(Calendar.YEAR),lich.get(Calendar.MONTH)+1,lich.get(Calendar.DAY_OF_MONTH))));
            }catch(java.text.ParseException ex){lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Ngày lập phải có dạng dd/MM/yyyy.");}
        }
    }

    // Xử lý thuốc các ô nhập
    private MauPanel drugFields() {
        MauPanel cmpNhaThuocXuatLeThuocDieuKhien2=new MauPanel(120);
        field(cmpNhaThuocXuatLeThuocDieuKhien2,"Tên thuốc",9,7,99,672,true).setBackground(new Color(255,253,233));
        btnNhaThuocXuatLeThuocChon.setMargin(new Insets(0,0,0,0));btnNhaThuocXuatLeThuocChon.setToolTipText("Chọn thuốc và lô còn tồn");cmpNhaThuocXuatLeThuocDieuKhien2.place(btnNhaThuocXuatLeThuocChon,672,7,24,23);
        field(cmpNhaThuocXuatLeThuocDieuKhien2,"Mã thuốc",704,7,792,927,false);
        var txtNhaThuocXuatLeThuocTonKho=field(cmpNhaThuocXuatLeThuocDieuKhien2,"Tồn kho",936,7,1025,1165,false);
        txtNhaThuocXuatLeThuocTonKho.setBackground(new Color(255,208,213)); txtNhaThuocXuatLeThuocTonKho.setForeground(Color.BLUE); txtNhaThuocXuatLeThuocTonKho.setHorizontalAlignment(JTextField.CENTER);
        field(cmpNhaThuocXuatLeThuocDieuKhien2,"Mã vạch",1173,7,1258,1401,true).setBackground(new Color(255,249,175));
        field(cmpNhaThuocXuatLeThuocDieuKhien2,"Hàm lượng",9,35,99,237,false); field(cmpNhaThuocXuatLeThuocDieuKhien2,"Giá nhập",246,35,333,465,false);
        control(cmpNhaThuocXuatLeThuocDieuKhien2,"Đơn vị",cmpNhaThuocXuatLeThuocDonViHop,474,35,558,696); field(cmpNhaThuocXuatLeThuocDieuKhien2,"Quy cách",704,35,792,927,false);
        field(cmpNhaThuocXuatLeThuocDieuKhien2,"Nước SX",936,35,1025,1165,false); field(cmpNhaThuocXuatLeThuocDieuKhien2,"Hãng SX",1173,35,1258,1572,false);
        field(cmpNhaThuocXuatLeThuocDieuKhien2,"Số lượng",9,63,99,237,true); field(cmpNhaThuocXuatLeThuocDieuKhien2,"Giá bán",246,63,333,465,false);
        field(cmpNhaThuocXuatLeThuocDieuKhien2,"%VAT",474,63,558,696,true); field(cmpNhaThuocXuatLeThuocDieuKhien2,"Thành tiền",704,63,792,927,false);
        expandedField(cmpNhaThuocXuatLeThuocDieuKhien2,"HDSD",936,63,1025,1572);
        field(cmpNhaThuocXuatLeThuocDieuKhien2,"Số ĐK",9,91,99,237,false); field(cmpNhaThuocXuatLeThuocDieuKhien2,"Số lô",246,91,333,465,false);
        field(cmpNhaThuocXuatLeThuocDieuKhien2,"Hạn SD",474,91,558,696,false); cmpNhaThuocXuatLeThuocDieuKhien2.place(btnNhaThuocXuatLeThuocCapNhat,704,91,223,23);
        expandedField(cmpNhaThuocXuatLeThuocDieuKhien2,"Chẩn đoán",936,91,1025,1572);
        for(String k:List.of("Số lượng","Giá nhập","Giá bán","%VAT","Thành tiền","Tồn kho")){
            cacTruongThanhVien.get(k).setHorizontalAlignment(JTextField.CENTER); cacTruongThanhVien.get(k).setText("0");
        }
        return cmpNhaThuocXuatLeThuocDieuKhien2;
    }

    // Xử lý mở rộng ô nhập
    private void expandedField(MauPanel cmpNhaThuocXuatLeThuocDieuKhien4,String key,int x,int y,int start,int end) {
        var txtNhaThuocXuatLeThuocDauVao2=field(cmpNhaThuocXuatLeThuocDieuKhien4,key,x,y,start,end-24,true);
        JButton btnNhaThuocXuatLeThuocMoRong=new JButton("…");
        btnNhaThuocXuatLeThuocMoRong.setToolTipText(key);btnNhaThuocXuatLeThuocMoRong.setMargin(new Insets(0,0,0,0));
        btnNhaThuocXuatLeThuocMoRong.addActionListener(e->{
            var txaNhaThuocXuatLeThuocBoChinhSua=new JTextArea(txtNhaThuocXuatLeThuocDauVao2.getText(),4,40);
            txaNhaThuocXuatLeThuocBoChinhSua.setLineWrap(true);txaNhaThuocXuatLeThuocBoChinhSua.setWrapStyleWord(true);
            if(JOptionPane.showConfirmDialog(this,new JScrollPane(txaNhaThuocXuatLeThuocBoChinhSua),key,JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION)txtNhaThuocXuatLeThuocDauVao2.setText(txaNhaThuocXuatLeThuocBoChinhSua.getText().trim().replace('\n',' '));
        });
        cmpNhaThuocXuatLeThuocDieuKhien4.place(btnNhaThuocXuatLeThuocMoRong,end-24,y,24,23);
    }
    // Xử lý control
    private static void control(MauPanel cmpNhaThuocXuatLeThuocDieuKhien3,String key,JComponent cmpNhaThuocXuatLeThuocNhapLieu,int x,int y,int start,int end) {
        JLabel lblNhaThuocXuatLeThuocThongTin=new JLabel(key+":");lblNhaThuocXuatLeThuocThongTin.setFont(KIEU_CHU);lblNhaThuocXuatLeThuocThongTin.setLabelFor(cmpNhaThuocXuatLeThuocNhapLieu);
        cmpNhaThuocXuatLeThuocDieuKhien3.place(lblNhaThuocXuatLeThuocThongTin,x,y,start-x-2,23);cmpNhaThuocXuatLeThuocNhapLieu.setFont(KIEU_CHU);cmpNhaThuocXuatLeThuocNhapLieu.setName(key);cmpNhaThuocXuatLeThuocDieuKhien3.place(cmpNhaThuocXuatLeThuocNhapLieu,start,y,end-start,23);
    }
    // Tạo ô nhập
    private JTextField field(MauPanel cmpNhaThuocXuatLeThuocDieuKhien,String key,int x,int y,int start,int end,boolean editable) {
        var txtNhaThuocXuatLeThuocNoiDung=new JTextField();
        txtNhaThuocXuatLeThuocNoiDung.setBorder(new CompoundBorder(new LineBorder(new Color(155,155,155)),new EmptyBorder(0,4,0,3)));
        txtNhaThuocXuatLeThuocNoiDung.setEditable(editable); txtNhaThuocXuatLeThuocNoiDung.setBackground(editable?Color.WHITE:new Color(247,247,247));
        cacTruongThanhVien.put(key,txtNhaThuocXuatLeThuocNoiDung);control(cmpNhaThuocXuatLeThuocDieuKhien,key,txtNhaThuocXuatLeThuocNoiDung,x,y,start,end);return txtNhaThuocXuatLeThuocNoiDung;
    }

    // Xử lý lưới
    private JScrollPane grid(){
        tblNhaThuocXuatLeThuoc.setFont(KIEU_CHU);tblNhaThuocXuatLeThuoc.setRowHeight(22);tblNhaThuocXuatLeThuoc.setFillsViewportHeight(true);
        tblNhaThuocXuatLeThuoc.setBackground(Color.WHITE);tblNhaThuocXuatLeThuoc.setShowGrid(true);tblNhaThuocXuatLeThuoc.setGridColor(LUOI);
        tblNhaThuocXuatLeThuoc.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblNhaThuocXuatLeThuoc.getTableHeader().setFont(KIEU_CHU.deriveFont(12f));tblNhaThuocXuatLeThuoc.getTableHeader().setReorderingAllowed(false);
        int[] cacDoRong={45,95,330,93,88,87,60,90,97,86,88,97};
        for(int i=0;i<cacDoRong.length;i++)tblNhaThuocXuatLeThuoc.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);
        tblNhaThuocXuatLeThuoc.addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)editLine();}
        });
        var pumNhaThuocXuatLeThuocCuaSoBatLen2=new JPopupMenu(); item(pumNhaThuocXuatLeThuocCuaSoBatLen2,"Sửa dòng",this::editLine);
        item(pumNhaThuocXuatLeThuocCuaSoBatLen2,"Miễn giảm (%)",this::doiNhaThuocXuatLeMucGiamGia);item(pumNhaThuocXuatLeThuocCuaSoBatLen2,"Xóa dòng",this::removeLine);
        tblNhaThuocXuatLeThuoc.setComponentPopupMenu(pumNhaThuocXuatLeThuocCuaSoBatLen2);
        tblNhaThuocXuatLeThuoc.addMouseListener(new MouseAdapter(){
            // Chọn dòng
            private void selectNhaThuocXuatLeDongMatHang(MouseEvent e){if(e.isPopupTrigger()){int dong=tblNhaThuocXuatLeThuoc.rowAtPoint(e.getPoint());if(dong>=0)tblNhaThuocXuatLeThuoc.setRowSelectionInterval(dong,dong);else tblNhaThuocXuatLeThuoc.clearSelection();}}
            @Override public void mousePressed(MouseEvent e){selectNhaThuocXuatLeDongMatHang(e);}
            @Override public void mouseReleased(MouseEvent e){selectNhaThuocXuatLeDongMatHang(e);}
        });
        var scrNhaThuocXuatLeThuocCuon=new JScrollPane(tblNhaThuocXuatLeThuoc);scrNhaThuocXuatLeThuocCuon.setColumnHeaderView(tblNhaThuocXuatLeThuoc.getTableHeader());scrNhaThuocXuatLeThuocCuon.setBorder(new LineBorder(LUOI));return scrNhaThuocXuatLeThuocCuon;
    }

    // Tạo chân trang
    private JPanel footer() {
        JPanel pnlNhaThuocXuatLeThuocKhung2=new JPanel(new BorderLayout(12,0));pnlNhaThuocXuatLeThuocKhung2.setBackground(Color.WHITE);
        pnlNhaThuocXuatLeThuocKhung2.setBorder(new CompoundBorder(new MatteBorder(1,0,0,0,Color.GRAY),new EmptyBorder(4,8,4,10)));
        pnlNhaThuocXuatLeThuocKhung2.setPreferredSize(new Dimension(1280,42));
        var pnlNhaThuocXuatLeThuocTong=new JPanel(new FlowLayout(FlowLayout.LEFT,8,4));pnlNhaThuocXuatLeThuocTong.setOpaque(false);
        pnlNhaThuocXuatLeThuocTong.add(new JLabel("Tiền hóa đơn:"));lblNhaThuocXuatLeThuoc0D.setForeground(MAU_DO_RUOU);lblNhaThuocXuatLeThuoc0D.setFont(KIEU_CHU.deriveFont(Font.BOLD,18f));lblNhaThuocXuatLeThuoc0D.setMinimumSize(new Dimension(115,23));lblNhaThuocXuatLeThuoc0D.setPreferredSize(new Dimension(170,23));pnlNhaThuocXuatLeThuocTong.add(lblNhaThuocXuatLeThuoc0D);
        pnlNhaThuocXuatLeThuocKhung2.add(pnlNhaThuocXuatLeThuocTong,BorderLayout.WEST); lblNhaThuocXuatLeThuocTrangThaiVien2.setFont(KIEU_CHU);pnlNhaThuocXuatLeThuocKhung2.add(lblNhaThuocXuatLeThuocTrangThaiVien2,BorderLayout.CENTER);
        var pnlNhaThuocXuatLeThuocHanhDong=new JPanel(new FlowLayout(FlowLayout.RIGHT,12,0));pnlNhaThuocXuatLeThuocHanhDong.setOpaque(false);
        styleActionButton(btnNhaThuocXuatLeThuocLuu8, new Color(16, 85, 165), new Color(235, 244, 255), new Color(140, 180, 225));
        styleActionButton(btnNhaThuocXuatLeThuocLuuIn9, new Color(18, 120, 58), new Color(232, 247, 238), new Color(140, 205, 165));
        pnlNhaThuocXuatLeThuocHanhDong.add(btnNhaThuocXuatLeThuocLuu8);pnlNhaThuocXuatLeThuocHanhDong.add(btnNhaThuocXuatLeThuocLuuIn9);
        pnlNhaThuocXuatLeThuocKhung2.add(pnlNhaThuocXuatLeThuocHanhDong,BorderLayout.EAST);return pnlNhaThuocXuatLeThuocKhung2;
    }

    // Định kiểu giao diện thao tác nút bấm
    private static void styleActionButton(JButton btnNhaThuocXuatLeThuocThaoTac, Color fg, Color bg, Color border) {
        btnNhaThuocXuatLeThuocThaoTac.setOpaque(true);
        btnNhaThuocXuatLeThuocThaoTac.setContentAreaFilled(true);
        btnNhaThuocXuatLeThuocThaoTac.setForeground(fg);
        btnNhaThuocXuatLeThuocThaoTac.setBackground(bg);
        btnNhaThuocXuatLeThuocThaoTac.setFont(KIEU_CHU.deriveFont(Font.BOLD, 12f));
        btnNhaThuocXuatLeThuocThaoTac.setBorder(new CompoundBorder(new LineBorder(border, 1), new EmptyBorder(5, 12, 5, 12)));
        btnNhaThuocXuatLeThuocThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    // Tải lots
    private void loadNhaThuocXuatLeLoHang() {
        if(dangLuu || daLuuThanhVien || dichVuThanhVien==null || !sameSession())return;
        var w=(Warehouse)cmpNhaThuocXuatLeThuocKho2.getSelectedItem(); int yeuCau=++theHeThanhVien;
        cacLoThanhVien2=List.of();deleteNhaThuocXuatLeDongHang();
        if(w==null){lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Cơ sở chưa có kho đang hoạt động.");return;}
        lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Đang tải lô thuốc…");
        async(()->new XuatLeThuocHandler(dichVuThanhVien).getDanhSachLoTon(w.id(),xacThucThanhVien),data->{
            if(yeuCau!=theHeThanhVien)return;
            cacLoThanhVien2=data;lblNhaThuocXuatLeThuocTrangThaiVien2.setText(data.isEmpty()?"Kho chưa có lô thuốc còn tồn và còn hạn.":" ");controls();
        });
    }

    // Chọn
    private void pick(String search) {
        if(daLuuThanhVien || dangLuu || cacLoThanhVien2.isEmpty() || !sameSession())return;
        var tuyChon=cacLoThanhVien2;
        var chinhXac=tuyChon.stream().filter(l->!search.isBlank() && (search.equalsIgnoreCase(l.maVach()) || search.equalsIgnoreCase(l.ma()))).toList();
        if(chinhXac.size()==1){choose(chinhXac.get(0));return;}
        var danhSach=new DefaultTableModel(new String[]{"Mã thuốc","Tên thuốc","Đơn vị","Số lô","Hạn dùng","Tồn","Giá bán","Mã vạch"},0){
            @Override public boolean isCellEditable(int r,int c){return false;}
        };
        for(var l:tuyChon)danhSach.addRow(new Object[]{l.ma(),l.ten(),l.donVi(),l.lo(),NGAY_THANH_VIEN2.format(l.hanSuDung()),number(l.soLuongTon()),number(l.gia()),l.maVach()});
        var tblNhaThuocXuatLeThuocLuaChon=new JTable(danhSach);var boSapXep=new TableRowSorter<>(danhSach);tblNhaThuocXuatLeThuocLuaChon.setRowSorter(boSapXep);
        tblNhaThuocXuatLeThuocLuaChon.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tblNhaThuocXuatLeThuocLuaChon.getColumnModel().getColumn(1).setPreferredWidth(225);
        var txtNhaThuocXuatLeThuocTruyVan=new JTextField(search);Runnable boLoc=()->{
            boSapXep.setRowFilter(RowFilter.regexFilter("(?iu)"+java.util.regex.Pattern.quote(txtNhaThuocXuatLeThuocTruyVan.getText().trim())));
            if(tblNhaThuocXuatLeThuocLuaChon.getRowCount()>0)tblNhaThuocXuatLeThuocLuaChon.setRowSelectionInterval(0,0);
        };
        watch(txtNhaThuocXuatLeThuocTruyVan,boLoc);boLoc.run();
        var pnlNhaThuocXuatLeThuocKhung=new JPanel(new BorderLayout(0,5));pnlNhaThuocXuatLeThuocKhung.add(txtNhaThuocXuatLeThuocTruyVan,BorderLayout.NORTH);pnlNhaThuocXuatLeThuocKhung.add(new JScrollPane(tblNhaThuocXuatLeThuocLuaChon));
        pnlNhaThuocXuatLeThuocKhung.setPreferredSize(new Dimension(Math.min(840,Math.max(520,getWidth()-80)),280));
        if(JOptionPane.showConfirmDialog(this,pnlNhaThuocXuatLeThuocKhung,"Chọn thuốc và lô xuất",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION && tblNhaThuocXuatLeThuocLuaChon.getSelectedRow()>=0)
            choose(tuyChon.get(tblNhaThuocXuatLeThuocLuaChon.convertRowIndexToModel(tblNhaThuocXuatLeThuocLuaChon.getSelectedRow())));
    }

    // Chọn
    private void choose(Lot lot) {
        var existing=cacDongChiTietThanhVien.stream().filter(l->l.lo().id()==lot.id()).findFirst();
        daChonThanhVien=lot;giamGiaThanhVien=existing.map(Line::giamGia).orElse(BigDecimal.ZERO);
        put("Tên thuốc",lot.ten());put("Mã thuốc",lot.ma());put("Mã vạch",lot.maVach());
        populateUnits(lot, existing.map(Line::donViBan).orElse(null));
        put("Số lô",lot.lo());put("Hạn SD",NGAY_THANH_VIEN2.format(lot.hanSuDung()));
        put("Hàm lượng",lot.hamLuong());put("Quy cách",lot.quyCachDongGoi());put("Nước SX",lot.quocGia());put("Hãng SX",lot.nhaSanXuat());
        put("Số ĐK",lot.dangKy());put("Tồn kho",number(lot.soLuongTon()));put("Giá nhập",number(lot.chiPhi()));
        UnitOption hoatDongDonVi = selectedUnit();
        put("Giá bán",number(hoatDongDonVi.giaBan()));
        put("Số lượng",number(existing.map(Line::soLuong).orElse(BigDecimal.ONE)));put("%VAT",number(existing.map(Line::vat).orElse(lot.vat())));
        put("HDSD",existing.map(Line::huongDan).orElse(lot.huongDan()));put("Chẩn đoán",existing.map(Line::chanDoan).orElse(""));
        cacTruongThanhVien.get("Tên thuốc").setEditable(false);cacTruongThanhVien.get("Mã vạch").setEditable(false);
        cacTruongThanhVien.get("Số lượng").requestFocusInWindow();cacTruongThanhVien.get("Số lượng").selectAll();controls();displayAmount();
    }
    // Đổ dữ liệu vào units
    private void populateUnits(Lot lot, String selectUnit) {
        var cacDonVi = lot.getDonViXuatKhaDung();
        cmpNhaThuocXuatLeThuocDonViHop.setModel(new DefaultComboBoxModel<>(cacDonVi.toArray(UnitOption[]::new)));
        if (selectUnit != null && !selectUnit.isBlank()) {
            for (int i = 0; i < cacDonVi.size(); i++) {
                if (cacDonVi.get(i).donVi().equalsIgnoreCase(selectUnit)) {
                    cmpNhaThuocXuatLeThuocDonViHop.setSelectedIndex(i);
                    return;
                }
            }
        }
        if (cmpNhaThuocXuatLeThuocDonViHop.getItemCount() > 0) cmpNhaThuocXuatLeThuocDonViHop.setSelectedIndex(0);
    }
    // Xử lý đang chọn đơn vị tính
    private UnitOption selectedUnit() {
        if (cmpNhaThuocXuatLeThuocDonViHop.getSelectedItem() instanceof UnitOption u) return u;
        return daChonThanhVien != null
                ? new UnitOption(daChonThanhVien.donVi(), BigDecimal.ONE, daChonThanhVien.gia(), true)
                : new UnitOption("", BigDecimal.ONE, BigDecimal.ZERO, true);
    }
    // Xử lý sự kiện đơn vị tính thay đổi
    private void xuLyNhaThuocXuatLeDoiDonVi() {
        if (daChonThanhVien == null) return;
        UnitOption u = selectedUnit();
        put("Giá bán", number(u.giaBan()));
        displayAmount();
    }
    // Xóa trắng dòng
    private void deleteNhaThuocXuatLeDongHang() {
        if(dangLuu || daLuuThanhVien)return;
        daChonThanhVien=null;giamGiaThanhVien=BigDecimal.ZERO;
        cmpNhaThuocXuatLeThuocDonViHop.removeAllItems();
        for(String k:List.of("Tên thuốc","Mã thuốc","Mã vạch","Số lô","Hạn SD","Hàm lượng","Quy cách","Nước SX","Hãng SX","Số ĐK","HDSD","Chẩn đoán"))put(k,"");
        for(String k:List.of("Tồn kho","Giá nhập","Giá bán","Số lượng","%VAT","Thành tiền"))put(k,"0");
        cacTruongThanhVien.get("Tên thuốc").setEditable(true);cacTruongThanhVien.get("Mã vạch").setEditable(true);controls();
    }
    // Lấy thông tin hiện tại dòng
    private Line currentLine(){
        UnitOption u = selectedUnit();
        return new Line(daChonThanhVien,decimal(text("Số lượng")),decimal(text("%VAT")),giamGiaThanhVien,
                text("HDSD"),text("Chẩn đoán"),u.donVi(),u.tyLeQuyDoi(),u.giaBan());
    }
    // Hiển thị số tiền
    private void displayAmount(){
        if(daChonThanhVien==null)return;
        try {put("Thành tiền",number(currentLine().calculateThanhTien()));}catch(NumberFormatException ex){put("Thành tiền","");}
    }
    // Áp dụng dòng
    private void applyNhaThuocXuatLeDongHang(){
        if(daChonThanhVien==null || dangLuu || daLuuThanhVien || !sameSession())return;
        try{
            var dongChiTiet=currentLine();ticket(List.of(dongChiTiet)).checkDuLieuPhieuXuatLe();
            if(dongChiTiet.calculateSoLuongQuyDoiCoSo().compareTo(daChonThanhVien.soLuongTon())>0)
                throw new IllegalArgumentException("Số lượng xuất (" + number(dongChiTiet.calculateSoLuongQuyDoiCoSo()) + " " + daChonThanhVien.donVi()
                        + ") vượt tồn của lô (" + number(daChonThanhVien.soLuongTon()) + " " + daChonThanhVien.donVi() + ").");
            int i=0;while(i<cacDongChiTietThanhVien.size() && cacDongChiTietThanhVien.get(i).lo().id()!=daChonThanhVien.id())i++;
            if(i==cacDongChiTietThanhVien.size())cacDongChiTietThanhVien.add(dongChiTiet);else cacDongChiTietThanhVien.set(i,dongChiTiet);
            deleteNhaThuocXuatLeDongHang();redraw();lblNhaThuocXuatLeThuocTrangThaiVien2.setText(" ");cacTruongThanhVien.get("Tên thuốc").requestFocusInWindow();
        }catch(RuntimeException ex){error(ex);}
    }
    // Sửa dòng
    private void editLine(){
        int dong=tblNhaThuocXuatLeThuoc.getSelectedRow();
        if(dong<0 || dangLuu || daLuuThanhVien)return;
        int id=cacDongChiTietThanhVien.get(dong).lo().id();
        cacLoThanhVien2.stream().filter(l->l.id()==id).findFirst().ifPresentOrElse(this::choose,()->lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Lô đã hết tồn hoặc hết hạn. Hãy xóa dòng và chọn lô khác."));
    }
    // Thay đổi giảm giá
    private void doiNhaThuocXuatLeMucGiamGia(){
        int dong=tblNhaThuocXuatLeThuoc.getSelectedRow();if(dong<0 || dangLuu || daLuuThanhVien)return;
        Line l=cacDongChiTietThanhVien.get(dong);String giaTri=JOptionPane.showInputDialog(this,"Miễn giảm (%)",number(l.giamGia()));
        if(giaTri==null)return;
        try{var edited=new Line(l.lo(),l.soLuong(),l.vat(),decimal(giaTri),l.huongDan(),l.chanDoan(),
                l.donViBan(),l.tyLeQuyDoi(),l.donGia());
            ticket(List.of(edited)).checkDuLieuPhieuXuatLe();cacDongChiTietThanhVien.set(dong,edited);deleteNhaThuocXuatLeDongHang();redraw();
        }catch(RuntimeException ex){error(ex);}
    }
    // Xóa dòng
    private void removeLine(){
        int dong=tblNhaThuocXuatLeThuoc.getSelectedRow();if(dong<0 || dangLuu || daLuuThanhVien)return;
        cacDongChiTietThanhVien.remove(dong);deleteNhaThuocXuatLeDongHang();redraw();
    }
    // Xử lý redraw
    private void redraw(){
        moHinhThanhVien.setRowCount(0);BigDecimal tong=BigDecimal.ZERO;
        for(var l:cacDongChiTietThanhVien){var b=l.lo();moHinhThanhVien.addRow(new Object[]{moHinhThanhVien.getRowCount()+1,b.ma(),b.ten(),l.donViBan(),number(l.soLuong()),
                number(l.donGia()),number(l.vat()),number(l.calculateThanhTien()),number(l.giamGia()),b.dangKy(),b.lo(),NGAY_THANH_VIEN2.format(b.hanSuDung())});
            tong=tong.add(l.calculateThanhTien());}
        lblNhaThuocXuatLeThuoc0D.setText(java.text.NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(tong)+"đ");controls();
    }
    // Xử lý phiếu
    private Ticket ticket(List<Line> rows){
        var w=(Warehouse)cmpNhaThuocXuatLeThuocKho2.getSelectedItem();
        var nguoiMua=new Customer(text("Mã BN"),text("Họ và tên"),text("Tuổi"),Objects.toString(cmpNhaThuocXuatLeThuocGioiTinh.getSelectedItem(),""),
                text("Địa chỉ"),text("Điện thoại"),text("Email"),text("Ghi chú"),text("Bác sĩ"));
        return new Ticket(khoaThanhVien3,w==null?0:w.id(),LocalDate.parse(text("Ngày lập"),NGAY_THANH_VIEN2),nguoiMua,rows);
    }
    // Lưu dữ liệu giao diện
    private void saveNhaThuocXuatLePhieuXuat(boolean withPrint){
        if(dangLuu || !sameSession())return;
        if(daLuuThanhVien){if(withPrint)printNhaThuocXuatLePhieuXuat();return;}
        if(daChonThanhVien!=null || !text("Tên thuốc").isEmpty() || !text("Mã vạch").isEmpty()){
            String msg = "Hãy bấm Cập Nhật (Ctrl+A) để thêm dòng thuốc đang nhập vào phiếu trước khi lưu.";
            lblNhaThuocXuatLeThuocTrangThaiVien2.setText(msg);
            if (!GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(this, msg, "Xuất lẻ", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if(dichVuThanhVien==null)return;
        if(cacDongChiTietThanhVien.isEmpty()){
            String msg = "Phiếu chưa có thuốc nào. Vui lòng chọn thuốc, nhập số lượng và bấm Cập Nhật (Ctrl+A).";
            lblNhaThuocXuatLeThuocTrangThaiVien2.setText(msg);
            if (!GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(this, msg, "Xuất lẻ", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Ticket t;
        try{t=ticket(cacDongChiTietThanhVien);t.checkDuLieuPhieuXuatLe();}catch(RuntimeException ex){error(ex);return;}
        dangLuu=true;enableTree(pnlNhaThuocXuatLeThuocTieuDeVien3,false);controls();lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Đang lưu phiếu…");
        new SwingWorker<KetQua<String>,Void>(){
            @Override protected KetQua<String> doInBackground(){return new XuatLeThuocHandler(dichVuThanhVien).savePhieuXuatLe(t,xacThucThanhVien);}
            @Override protected void done(){
                dangLuu=false;
                if(!sameSession()){controls();return;}
                try{var ketQua=get();
                    if(ketQua.isFailure())lblNhaThuocXuatLeThuocTrangThaiVien2.setText(ketQua.getError().orElseThrow().thongDiep());
                    else{daLuuThanhVien=true;lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Đã lưu "+t.number());btnNhaThuocXuatLeThuocLuuIn9.setText("In lại (F9)");lamMoiCha.run();}
                }catch(Exception ex){lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Không xác nhận được kết quả lưu. Kiểm tra danh sách phiếu xuất lẻ.");}
                enableTree(pnlNhaThuocXuatLeThuocTieuDeVien3,!daLuuThanhVien);controls();
                if(daLuuThanhVien && withPrint)printNhaThuocXuatLePhieuXuat();
            }
        }.execute();
    }
    // In phiếu thu
    private void printNhaThuocXuatLePhieuXuat(){
        if(!daLuuThanhVien || !sameSession())return;
        try{
            String tieuDe2="Phiếu xuất lẻ "+ticket(cacDongChiTietThanhVien).number();
            // Escape free-form text before passing it to MessageFormat.
            String chanTrang=text("Ngày lập")+"   "+text("Họ và tên")+"   Tổng tiền "+lblNhaThuocXuatLeThuoc0D.getText();
            boolean daIn=vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc.InBangKhoNhaThuoc.printBangKhoNhaThuoc(
                    tblNhaThuocXuatLeThuoc, tieuDe2, chanTrang);
            lblNhaThuocXuatLeThuocTrangThaiVien2.setText(daIn?"Đã gửi phiếu đến máy in.":"Đã lưu phiếu. Có thể in lại bằng F9.");
        }catch(PrinterException | RuntimeException ex){lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Đã lưu phiếu. Kiểm tra máy in và nhấn F9 để in lại.");}
    }
    // Kiểm tra có được phép đóng
    public boolean canClose(){
        boolean rong=cacDongChiTietThanhVien.isEmpty() && daChonThanhVien==null && cmpNhaThuocXuatLeThuocGioiTinh.getSelectedIndex()<=0 &&
                List.of("Mã BN","Họ và tên","Điện thoại","Email","Địa chỉ","Ghi chú","Bác sĩ","Tuổi","Tên thuốc","Mã vạch")
                        .stream().allMatch(k->text(k).isEmpty());
        return !dangLuu && (daLuuThanhVien || rong ||
                JOptionPane.showConfirmDialog(this,"Đóng phiếu đang nhập?","Xuất lẻ",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION);
    }
    // Xử lý controls
    private void controls(){
        boolean editing=!dangLuu && !daLuuThanhVien;
        cmpNhaThuocXuatLeThuocKho2.setEnabled(editing && cacDongChiTietThanhVien.isEmpty());btnNhaThuocXuatLeThuocChon.setEnabled(editing && !cacLoThanhVien2.isEmpty());
        cmpNhaThuocXuatLeThuocDonViHop.setEnabled(editing && daChonThanhVien!=null && cmpNhaThuocXuatLeThuocDonViHop.getItemCount()>0);
        btnNhaThuocXuatLeThuocCapNhat.setEnabled(editing && daChonThanhVien!=null); btnNhaThuocXuatLeThuocLuu8.setEnabled(editing);
        btnNhaThuocXuatLeThuocLuuIn9.setEnabled(!dangLuu);
    }
    // Xử lý same phiên làm việc
    private boolean sameSession(){
        if(xacThucThanhVien!=null && xacThucThanhVien.equals(KhamBenhPhienNguCanh.current()))return true;
        lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Phiên làm việc đã thay đổi. Vui lòng mở lại phiếu.");return false;
    }
    // Xử lý bất đồng bộ
    private <T> void async(Callable<T> operation,Consumer<T> apply){
        new SwingWorker<T,Void>(){
            @Override protected T doInBackground() throws Exception{return operation.call();}
            @Override protected void done(){if(!sameSession())return;
                try{apply.accept(get());}catch(Exception ex){lblNhaThuocXuatLeThuocTrangThaiVien2.setText("Không tải được dữ liệu kho. Vui lòng mở lại phiếu.");}}
        }.execute();
    }
    // Hiển thị thông báo lỗi
    private void error(RuntimeException ex){
        lblNhaThuocXuatLeThuocTrangThaiVien2.setText(ex instanceof DateTimeException?"Ngày lập phải có dạng dd/MM/yyyy.":
                ex instanceof NumberFormatException?"Vui lòng nhập số hợp lệ.":ex.getMessage());
    }
    // Xử lý chuỗi hiển thị
    private String text(String key){return cacTruongThanhVien.get(key).getText().trim();}
    // Đưa vào
    private void put(String key,String value){cacTruongThanhVien.get(key).setText(Objects.toString(value,""));}
    // Xử lý số
    private static String number(BigDecimal n){return n.stripTrailingZeros().toPlainString();}
    // Xử lý decimal
    private static BigDecimal decimal(String s){
        if(!s.trim().matches("[0-9]{1,16}([.,][0-9]{1,4})?"))throw new NumberFormatException();
        return new BigDecimal(s.trim().replace(',','.'));
    }
    // Bật cây danh mục
    private static void enableTree(Component c,boolean enabled){
        c.setEnabled(enabled);
        if(c instanceof Container p)for(var con:p.getComponents())enableTree(con,enabled);
    }
    // Gắn kết
    private void bind(String key,Runnable action){
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key),key);
        getActionMap().put(key,new AbstractAction(){public void actionPerformed(ActionEvent e){action.run();}});
    }
    // Xử lý mục
    private static void item(JPopupMenu pumNhaThuocXuatLeThuocTrinhDonBatLen,String name,Runnable r){pumNhaThuocXuatLeThuocTrinhDonBatLen.add(name).addActionListener(e->r.run());}
    // Xử lý watch
    private static void watch(JTextField txtNhaThuocXuatLeThuocNoiDung2,Runnable r){
        txtNhaThuocXuatLeThuocNoiDung2.getDocument().addDocumentListener(new DocumentListener(){
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e){r.run();}
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e){r.run();}
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e){r.run();}
        });
    }
}
