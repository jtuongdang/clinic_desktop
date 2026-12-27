package vn.clinicmanagement.desktop.modules.cabinet;

import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository;

import vn.clinicmanagement.application.cabinet.handler.TuTrucVatTuHandler;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucVatTuTrongKhoHopThoai;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucBaoCaoSoTonHopThoai;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucBaoCaoHaoPhiKhoaPhongHopThoai;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucTuyChonBaoCaoHopThoai;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucBaoCaoTuyChon;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucBaoCaoMenu;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucThanhCongCu;
import vn.clinicmanagement.desktop.modules.cabinet.nhapbu.ChonKhoNhapBuTuTrucHopThoai;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.desktop.modules.print.inventory.tutruc.PhieuNhapBuCoSoTuTrucInHopThoai;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Bang;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.*;

/** Danh sách phiếu tủ trực theo ảnh mẫu; các chi tiết mở trong chính tab hiện tại. */
public final class TuTrucVatTuManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Tủ Trực Vật Tư";
    public static final Color LUOI = new Color(207,210,215), DA_CHON = new Color(0,145,255);
    public static final String[] CAC_COT={"", "Trạng Thái Phiếu", "Ngày Tạo", "Ngày Y Lệnh", "Mã Phiếu", "Mã Phiếu TH",
            "Loại Phiếu", "Đối Tượng BN", "Khoa Lập Phiếu", "Nơi Lập Phiếu"};
    private static final DateTimeFormatter NGAY_THANH_VIEN2=DateTimeFormatter.ofPattern("dd/MM/yyyy"), THOI_GIAN=DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private final ITuTrucRepository duLieuThanhVien;
    final TuTrucThanhCongCu cmpTuTrucVatTuCongCu=new TuTrucThanhCongCu();
    final JComboBox<KhoaTuTruc> cmpTuTrucVatTuKhoa=new JComboBox<>();
    final JComboBox<Kho> cmpTuTrucVatTuTuTruc=new JComboBox<>();
    final JButton btnTuTrucVatTuTatCaPhieu0=new JButton("− Tất Cả Phiếu (0)");
    final JTree treTuTrucVatTuDanhMuc2=new JTree(new DefaultMutableTreeNode("root"));
    final JTextField txtTuTrucVatTuTimKiem=new JTextField(){
        @Override protected void paintComponent(Graphics g){super.paintComponent(g);if(getText().isEmpty()){
            g.setFont(getFont());g.setColor(new Color(102,102,81));
            g.drawString("Tìm kiếm (Ctrl+F)",6,(getHeight()-g.getFontMetrics().getHeight())/2+g.getFontMetrics().getAscent());
        }}
    };
    final DefaultTableModel moHinhThanhVien=readonly(CAC_COT);
    final JTable tblTuTrucVatTuNgay=grid(moHinhThanhVien);
    final JSplitPane splTuTrucVatTuCot;
    final JSplitPane splTuTrucVatTuDong;
    final JPanel pnlTuTrucVatTuDuoi=new JPanel(new BorderLayout());
    private final JLabel lblTuTrucVatTuPhanHoi=new JLabel();
    final JLabel lblTuTrucVatTuXetNghiemTieuHaoThongBao = new JLabel();
    private final javax.swing.Timer xetNghiemTieuHaoBoDemGio;
    private Set<Long> tieuHaoXetNghiemDaGhiNhan;
    private LocalDateTime[] hoatDongPhieuKhoang;
    private boolean dangTaiCacPhieu;
    private boolean dangThamDoXetNghiem;
    private int theHeThamDoXetNghiem;
    private List<Phieu> cacPhieuThanhVien=List.of(), daHienThi=List.of();
    private String loaiDaChon="";
    private int khoaTheHeThanhVien, tuTrucTheHe, phieuTheHeThanhVien, chiTietTheHe;
    private boolean dangDoiCacKhoa, dangDoiCacTuTruc, dangDoiCay;
    private boolean dangDieuChinhTonKho;
    private boolean baoCaoTuyChonMo;
    private int dieuChinhKhungHienThiTheHe;

    /** Tạo màn hình quản lý tủ trực với kết nối dữ liệu mặc định. */
    public TuTrucVatTuManHinh() { this(TuTrucCompositionRoot.createProduction()); }
    public TuTrucVatTuManHinh(PhienVongDoiDichVu lifecycle) {
        this(TuTrucCompositionRoot.createProduction(lifecycle));
    }
    public TuTrucVatTuManHinh(ITuTrucRepository data) { this(data, 5000); }

    TuTrucVatTuManHinh(ITuTrucRepository data, int labPollIntervalMs) {
        super("cabinet", TIEU_DE,"🗄");
        this.duLieuThanhVien=Objects.requireNonNull(data);
        xetNghiemTieuHaoBoDemGio = new javax.swing.Timer(labPollIntervalMs, e -> pollLabConsumption());
        setBackground(Color.WHITE); add(cmpTuTrucVatTuCongCu,BorderLayout.NORTH);
        JPanel pnlTuTrucVatTuTrai=new JPanel(new BorderLayout()); pnlTuTrucVatTuTrai.setBackground(Color.WHITE);
        pnlTuTrucVatTuTrai.setMinimumSize(new Dimension(190,0));
        cmpTuTrucVatTuKhoa.setName("tuTrucChonKhoa"); cmpTuTrucVatTuKhoa.setFont(UngDungPhongChu.TU_TRUC_DAM);
        cmpTuTrucVatTuKhoa.setForeground(new Color(15, 76, 129)); cmpTuTrucVatTuKhoa.setBackground(Color.WHITE);
        cmpTuTrucVatTuKhoa.setPreferredSize(new Dimension(250, 28));
        cmpTuTrucVatTuKhoa.setVisible(false);
        cmpTuTrucVatTuKhoa.setRenderer(new DefaultListCellRenderer(){
            @Override public Component getListCellRendererComponent(JList<?> lstTuTrucVatTuDanhSach4,Object value,int index,boolean selected,boolean focus){
                super.getListCellRendererComponent(lstTuTrucVatTuDanhSach4,value,index,selected,focus);
                if(value==null)setText("(Chọn khoa có tủ trực)");return this;
            }
        });
        cmpTuTrucVatTuTuTruc.setName("tuTrucChonTu"); cmpTuTrucVatTuTuTruc.setFont(UngDungPhongChu.TU_TRUC_TEN_TU);
        cmpTuTrucVatTuTuTruc.setForeground(Color.RED); cmpTuTrucVatTuTuTruc.setBackground(Color.WHITE);
        cmpTuTrucVatTuTuTruc.setPreferredSize(new Dimension(250,28));
        cmpTuTrucVatTuTuTruc.setRenderer(new DefaultListCellRenderer(){
            @Override public Component getListCellRendererComponent(JList<?> lstTuTrucVatTuDanhSach3,Object value,int index,boolean selected,boolean focus){
                super.getListCellRendererComponent(lstTuTrucVatTuDanhSach3,value,index,selected,focus);
                if(value==null)setText("(Chọn tủ trực)");setForeground(selected?Color.WHITE:Color.RED);return this;
            }
        });
        JPanel pnlTuTrucVatTuVung=new JPanel(new BorderLayout());pnlTuTrucVatTuVung.setBackground(Color.WHITE);
        btnTuTrucVatTuTatCaPhieu0.setFont(UngDungPhongChu.TU_TRUC_DAM);btnTuTrucVatTuTatCaPhieu0.setHorizontalAlignment(SwingConstants.LEFT);
        btnTuTrucVatTuTatCaPhieu0.setBorder(new EmptyBorder(2,10,2,0));btnTuTrucVatTuTatCaPhieu0.setPreferredSize(new Dimension(250,26));
        btnTuTrucVatTuTatCaPhieu0.setFocusPainted(false);btnTuTrucVatTuTatCaPhieu0.addActionListener(e->{loaiDaChon="";treTuTrucVatTuDanhMuc2.clearSelection();locTuTrucVatTuTheoBoLoc();});
        pnlTuTrucVatTuVung.add(btnTuTrucVatTuTatCaPhieu0,BorderLayout.NORTH);
        treTuTrucVatTuDanhMuc2.setRootVisible(false);treTuTrucVatTuDanhMuc2.setShowsRootHandles(true);treTuTrucVatTuDanhMuc2.setRowHeight(24);
        treTuTrucVatTuDanhMuc2.setFont(UngDungPhongChu.TU_TRUC);treTuTrucVatTuDanhMuc2.setBackground(Color.WHITE);
        treTuTrucVatTuDanhMuc2.putClientProperty("JTree.lineStyle","Angled");
        if(treTuTrucVatTuDanhMuc2.getUI() instanceof javax.swing.plaf.basic.BasicTreeUI ui){
            ui.setExpandedIcon(vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong.createMinusBoxIcon());
            ui.setLeftChildIndent(10);ui.setRightChildIndent(19);
        }
        treTuTrucVatTuDanhMuc2.setCellRenderer(new DefaultTreeCellRenderer(){
            @Override public Component getTreeCellRendererComponent(JTree treTuTrucVatTuDanhMuc,Object value,boolean selected,boolean expanded,boolean leaf,int row,boolean focus){
                super.getTreeCellRendererComponent(treTuTrucVatTuDanhMuc,value,selected,expanded,leaf,row,focus);
                setLeafIcon(null);setClosedIcon(null);setOpenIcon(null);
                setFont(row==0?UngDungPhongChu.TU_TRUC_DAM:UngDungPhongChu.TU_TRUC);
                setTextSelectionColor(Color.WHITE);setBackgroundSelectionColor(DA_CHON);return this;
            }
        });
        treTuTrucVatTuDanhMuc2.addTreeSelectionListener(e->{if(dangDoiCay)return;
            var nutCay=(DefaultMutableTreeNode)treTuTrucVatTuDanhMuc2.getLastSelectedPathComponent();
            loaiDaChon=nutCay!=null && nutCay.getUserObject() instanceof Category c?c.type():"";locTuTrucVatTuTheoBoLoc();});
        JScrollPane scrTuTrucVatTuCay=new JScrollPane(treTuTrucVatTuDanhMuc2);scrTuTrucVatTuCay.setBorder(null);pnlTuTrucVatTuVung.add(scrTuTrucVatTuCay);
        JPanel pnlTuTrucVatTuTraiTren=new JPanel();pnlTuTrucVatTuTraiTren.setLayout(new BoxLayout(pnlTuTrucVatTuTraiTren,BoxLayout.Y_AXIS));pnlTuTrucVatTuTraiTren.setBackground(Color.WHITE);
        pnlTuTrucVatTuTraiTren.add(cmpTuTrucVatTuKhoa);pnlTuTrucVatTuTraiTren.add(cmpTuTrucVatTuTuTruc);
        pnlTuTrucVatTuTrai.add(pnlTuTrucVatTuTraiTren,BorderLayout.NORTH);pnlTuTrucVatTuTrai.add(pnlTuTrucVatTuVung,BorderLayout.CENTER);
        JPanel pnlTuTrucVatTuPhai=new JPanel(new BorderLayout());pnlTuTrucVatTuPhai.setBackground(Color.WHITE);
        JPanel pnlTuTrucVatTuTimKiem=new JPanel(new BorderLayout());pnlTuTrucVatTuTimKiem.setPreferredSize(new Dimension(100,28));
        txtTuTrucVatTuTimKiem.setName("tuTrucTimNhanh");txtTuTrucVatTuTimKiem.setFont(UngDungPhongChu.TU_TRUC);
        txtTuTrucVatTuTimKiem.setBackground(new Color(255,255,193));
        txtTuTrucVatTuTimKiem.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(172,172,151)),new EmptyBorder(0,6,0,4)));
        JButton btnTuTrucVatTuTim=new JButton(TuTrucThanhCongCu.scaled(vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong.createSearchIcon(),18));
        btnTuTrucVatTuTim.setPreferredSize(new Dimension(28,26));btnTuTrucVatTuTim.addActionListener(e->locTuTrucVatTuTheoBoLoc());pnlTuTrucVatTuTimKiem.add(txtTuTrucVatTuTimKiem);pnlTuTrucVatTuTimKiem.add(btnTuTrucVatTuTim,BorderLayout.EAST);
        JPanel pnlTuTrucVatTuTieuDeDanhSach = new JPanel(new BorderLayout());
        pnlTuTrucVatTuTieuDeDanhSach.add(pnlTuTrucVatTuTimKiem, BorderLayout.NORTH);
        lblTuTrucVatTuXetNghiemTieuHaoThongBao.setName("tuTrucThongBaoHaoPhiXetNghiem");
        lblTuTrucVatTuXetNghiemTieuHaoThongBao.setFont(UngDungPhongChu.THAN_DAM);
        lblTuTrucVatTuXetNghiemTieuHaoThongBao.setForeground(new Color(22, 86, 63));
        lblTuTrucVatTuXetNghiemTieuHaoThongBao.setBackground(new Color(230, 246, 237));
        lblTuTrucVatTuXetNghiemTieuHaoThongBao.setOpaque(true);
        lblTuTrucVatTuXetNghiemTieuHaoThongBao.setBorder(new EmptyBorder(5, 8, 5, 8));
        lblTuTrucVatTuXetNghiemTieuHaoThongBao.setVisible(false);
        pnlTuTrucVatTuTieuDeDanhSach.add(lblTuTrucVatTuXetNghiemTieuHaoThongBao, BorderLayout.SOUTH);
        pnlTuTrucVatTuPhai.add(pnlTuTrucVatTuTieuDeDanhSach,BorderLayout.NORTH);
        configureTable();
        JScrollPane scrTuTrucVatTuCuon2=new JScrollPane(tblTuTrucVatTuNgay,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
        scrTuTrucVatTuCuon2.setColumnHeaderView(tblTuTrucVatTuNgay.getTableHeader());
        scrTuTrucVatTuCuon2.setBorder(BorderFactory.createLineBorder(LUOI));scrTuTrucVatTuCuon2.getViewport().setBackground(Color.WHITE);
        pnlTuTrucVatTuDuoi.setMinimumSize(new Dimension(0,160));pnlTuTrucVatTuDuoi.setVisible(false);
        splTuTrucVatTuDong=new JSplitPane(JSplitPane.VERTICAL_SPLIT,scrTuTrucVatTuCuon2,pnlTuTrucVatTuDuoi);splTuTrucVatTuDong.setBorder(null);splTuTrucVatTuDong.setDividerSize(0);splTuTrucVatTuDong.setResizeWeight(.56);
        pnlTuTrucVatTuPhai.add(splTuTrucVatTuDong,BorderLayout.CENTER);
        lblTuTrucVatTuPhanHoi.setFont(UngDungPhongChu.NHO);lblTuTrucVatTuPhanHoi.setForeground(new Color(176,44,20));lblTuTrucVatTuPhanHoi.setBorder(new EmptyBorder(2,6,2,6));lblTuTrucVatTuPhanHoi.setVisible(false);
        pnlTuTrucVatTuPhai.add(lblTuTrucVatTuPhanHoi,BorderLayout.SOUTH);
        splTuTrucVatTuCot=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,pnlTuTrucVatTuTrai,pnlTuTrucVatTuPhai);splTuTrucVatTuCot.setBorder(null);
        splTuTrucVatTuCot.setDividerSize(3);splTuTrucVatTuCot.setContinuousLayout(true);splTuTrucVatTuCot.setResizeWeight(.18);splTuTrucVatTuCot.setDividerLocation(250);
        add(splTuTrucVatTuCot,BorderLayout.CENTER);
        cmpTuTrucVatTuKhoa.addActionListener(e->{if(!dangDoiCacKhoa){loaiDaChon="";deleteTuTrucVatTuChiTietPhieu();loadTuTrucVatTuDanhSachTuTrucTheoKhoa();}});
        cmpTuTrucVatTuTuTruc.addActionListener(e->{if(!dangDoiCacTuTruc){loaiDaChon="";deleteTuTrucVatTuChiTietPhieu();resetLabConsumption();loadTuTrucVatTuDanhSachPhieu();}});
        cmpTuTrucVatTuCongCu.btnTuTrucChinhTimKiem.addActionListener(e->loadTuTrucVatTuDanhSachPhieu());cmpTuTrucVatTuCongCu.txtTuTrucChinhMa.addActionListener(e->loadTuTrucVatTuDanhSachPhieu());
        cmpTuTrucVatTuCongCu.txtTuTrucChinhMa.getDocument().addDocumentListener(listener(this::locTuTrucVatTuTheoBoLoc));
        txtTuTrucVatTuTimKiem.getDocument().addDocumentListener(listener(this::locTuTrucVatTuTheoBoLoc));
        wireMenus();updateTree();
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"),"find");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta F"),"find");
        getActionMap().put("find",new AbstractAction(){public void actionPerformed(ActionEvent e){txtTuTrucVatTuTimKiem.requestFocusInWindow();txtTuTrucVatTuTimKiem.selectAll();}});
    }

    /** Tải lại danh sách khoa có tủ trực nếu có quyền, sau đó tải tủ trực và phiếu tương ứng. */
    @Override public void refreshData(){
        var nguCanh=KhamBenhPhienNguCanh.current();
        if(nguCanh==null){deleteTuTrucVatTuDuLieuDangHienThi();message("Vui lòng đăng nhập để xem tủ trực.");return;}
        int khoaTheHe=++khoaTheHeThanhVien;
        int khoaDangChon = selectedDepartmentId();
        int cuTuTruc=selectedCabinetId();
        deleteTuTrucVatTuDuLieuDangHienThi();
        String phien=nguCanh.idPhien().toString();
        record DanhSachKhoa(boolean xemToanCoSo, List<KhoaTuTruc> cacKhoa) {}
        async(() -> new DanhSachKhoa(
                PhanQuyenDesktop.coQuyenToanCoSo(nguCanh, "KHO", HanhDongQuyen.XEM),
                new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachKhoaCoTuTruc(nguCanh)), result -> {
            if(khoaTheHe!=khoaTheHeThanhVien||!current(phien))return;
            boolean xemToanCoSo = result.xemToanCoSo();
            int cuKhoa = khoaDangChon > 0 ? khoaDangChon : (xemToanCoSo ? 0 : nguCanh.idKhoa());
            var deptItems = result.cacKhoa();
            dangDoiCacKhoa=true;
            cmpTuTrucVatTuKhoa.removeAllItems();
            if(deptItems!=null&&!deptItems.isEmpty()){
                if(xemToanCoSo) cmpTuTrucVatTuKhoa.addItem(new KhoaTuTruc(0,"Tất cả khoa",true));
                deptItems.forEach(cmpTuTrucVatTuKhoa::addItem);
                if(cuKhoa>0) deptItems.stream().filter(d->d.id()==cuKhoa).findFirst().ifPresent(cmpTuTrucVatTuKhoa::setSelectedItem);
                else if(xemToanCoSo) cmpTuTrucVatTuKhoa.setSelectedIndex(0);
                cmpTuTrucVatTuKhoa.setVisible(true);
            }else{
                cmpTuTrucVatTuKhoa.setVisible(false);
            }
            dangDoiCacKhoa=false;
            loadTuTrucVatTuDanhSachTuTruc(nguCanh,selectedDepartmentId(),cuTuTruc);
        },error->{
            if(khoaTheHe==khoaTheHeThanhVien&&current(phien)){
                dangDoiCacKhoa=true;cmpTuTrucVatTuKhoa.removeAllItems();cmpTuTrucVatTuKhoa.setVisible(false);dangDoiCacKhoa=false;
                loadTuTrucVatTuDanhSachTuTruc(nguCanh,0,cuTuTruc);
            }
        });
    }
    /** Tải lại danh sách tủ trực khi người dùng chuyển khoa trên thanh chọn khoa. */
    private void loadTuTrucVatTuDanhSachTuTrucTheoKhoa(){
        var nguCanh=KhamBenhPhienNguCanh.current();
        if(nguCanh==null){deleteTuTrucVatTuDuLieuDangHienThi();return;}
        deleteTuTrucVatTuDuLieuDangHienThi();
        loadTuTrucVatTuDanhSachTuTruc(nguCanh,selectedDepartmentId(),0);
    }
    /** Tải danh sách tủ trực theo khoa được chọn hoặc theo khoa mặc định của phiên đăng nhập. */
    private void loadTuTrucVatTuDanhSachTuTruc(vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh context,int deptId,int oldCab){
        int theHe=++tuTrucTheHe;
        String phien=context.idPhien().toString();
        async(()->deptId>=0?new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachTuTruc(context,deptId):new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachTuTruc(context),items->{
            if(theHe!=tuTrucTheHe||!current(phien))return;
            dangDoiCacTuTruc=true;
            cmpTuTrucVatTuTuTruc.removeAllItems();
            items.forEach(cmpTuTrucVatTuTuTruc::addItem);
            items.stream().filter(k->k.id()==oldCab).findFirst().ifPresent(cmpTuTrucVatTuTuTruc::setSelectedItem);
            dangDoiCacTuTruc=false;
            if(items.isEmpty()){deleteTuTrucVatTuDuLieuDangHienThi();message("Cơ sở hiện tại chưa có tủ trực đang hoạt động.");}
            else loadTuTrucVatTuDanhSachPhieu();
        },error->{if(theHe==tuTrucTheHe&&current(phien)){dangDoiCacTuTruc=true;cmpTuTrucVatTuTuTruc.removeAllItems();dangDoiCacTuTruc=false;deleteTuTrucVatTuDuLieuDangHienThi();message("Không tải được danh sách tủ trực. Chọn Menu → Làm mới để thử lại.");}});
    }
    /** Tải danh sách phiếu tủ trực theo khoảng thời gian và tủ trực đang chọn. */
    private void loadTuTrucVatTuDanhSachPhieu(){loadTuTrucVatTuDanhSachPhieu("");}
    // Tải các phiếu
    private void loadTuTrucVatTuDanhSachPhieu(String successMessage){
        int theHe=++phieuTheHeThanhVien;var nguCanh=KhamBenhPhienNguCanh.current();int tuTruc=selectedCabinetId();int deptId=selectedDepartmentId();
        dangTaiCacPhieu = false;
        if(nguCanh==null||tuTruc<=0){cacPhieuThanhVien=List.of();locTuTrucVatTuTheoBoLoc();return;}
        LocalDateTime[] khoang;
        try{khoang=cmpTuTrucVatTuCongCu.range();}catch(IllegalArgumentException ex){message(ex.getMessage());return;}
        hoatDongPhieuKhoang = khoang;
        dangTaiCacPhieu = true;
        cacPhieuThanhVien=List.of();locTuTrucVatTuTheoBoLoc();message("Đang tải phiếu…");String phien=nguCanh.idPhien().toString();
        async(()->fetchTickets(nguCanh,deptId,tuTruc,khoang),items->{
            if(theHe!=phieuTheHeThanhVien||tuTruc!=selectedCabinetId()||!current(phien))return;
            dangTaiCacPhieu = false;
            cacPhieuThanhVien=List.copyOf(items);message(successMessage);locTuTrucVatTuTheoBoLoc();
            if (xetNghiemTieuHaoBoDemGio.isRunning() && tieuHaoXetNghiemDaGhiNhan == null) pollLabConsumption();
        },error->{if(theHe==phieuTheHeThanhVien&&current(phien)){
            dangTaiCacPhieu = false;
            message((successMessage.isEmpty()?"":successMessage+" ")+"Không tải được danh sách phiếu. Vui lòng tìm kiếm lại.");
        }});
    }
    private List<Phieu> fetchTickets(PhanQuyenNguCanh context, int department, int cabinet, LocalDateTime[] range) {
        return department > 0 ? new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachPhieuTuTruc(context, department, cabinet, range[0], range[1])
                : new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachPhieuTuTruc(context, cabinet, range[0], range[1]);
    }

    private record LabConsumptionUpdate(Set<Long> observed, List<HaoPhiXetNghiem> added, List<Phieu> refreshedTickets) {}

    private void pollLabConsumption() {
        var nguCanh = KhamBenhPhienNguCanh.current();
        int tuTruc = selectedCabinetId();
        if (nguCanh == null || tuTruc <= 0 || hoatDongPhieuKhoang == null || dangTaiCacPhieu || dangThamDoXetNghiem) return;

        int khoa2 = selectedDepartmentId();
        int theHe = theHeThamDoXetNghiem;
        int danhSachTheHe = phieuTheHeThanhVien;
        String phien = nguCanh.idPhien().toString();
        var daQuanSatTruoc = tieuHaoXetNghiemDaGhiNhan;
        var khoang = hoatDongPhieuKhoang;
        dangThamDoXetNghiem = true;
        async(() -> {
            var ganDay = new TuTrucVatTuHandler(duLieuThanhVien).getTieuHaoXetNghiemDaGhiSoGanDay(nguCanh, khoa2, tuTruc);
            Set<Long> observed = new HashSet<>();
            for (var thongBao : ganDay) observed.add(thongBao.id());
            var daThem = daQuanSatTruoc == null ? List.<HaoPhiXetNghiem>of()
                    : ganDay.stream().filter(notice -> !daQuanSatTruoc.contains(notice.id())).toList();
            // Read the baseline before the list so posts between the two reads aren't missed.
            var refreshed = daQuanSatTruoc == null || !daThem.isEmpty()
                    ? fetchTickets(nguCanh, khoa2, tuTruc, khoang) : null;
            return new LabConsumptionUpdate(observed, daThem, refreshed);
        }, update -> {
            if (theHe != theHeThamDoXetNghiem) return;
            dangThamDoXetNghiem = false;
            if (danhSachTheHe != phieuTheHeThanhVien || tuTruc != selectedCabinetId() || !current(phien)) return;
            tieuHaoXetNghiemDaGhiNhan = update.observed();
            if (update.refreshedTickets() != null && !cacPhieuThanhVien.equals(update.refreshedTickets())) {
                int daChon = tblTuTrucVatTuNgay.getSelectedRow();
                Phieu truoc = daChon < 0 ? null : daHienThi.get(tblTuTrucVatTuNgay.convertRowIndexToModel(daChon));
                cacPhieuThanhVien = List.copyOf(update.refreshedTickets());
                locTuTrucVatTuTheoBoLoc(truoc);
            }
            if (!update.added().isEmpty()) {
                var thongBao = update.added().get(0);
                lblTuTrucVatTuXetNghiemTieuHaoThongBao.setText(update.added().size() == 1
                        ? "Đã trừ hao phí xét nghiệm " + thongBao.maChiDinh() + " • " + thongBao.tenDichVu()
                        : "Đã trừ hao phí cho " + update.added().size() + " ca xét nghiệm.");
                lblTuTrucVatTuXetNghiemTieuHaoThongBao.setVisible(true);
            }
        }, error -> {
            if (theHe == theHeThamDoXetNghiem) dangThamDoXetNghiem = false;
        });
    }

    private void resetLabConsumption() {
        ++theHeThamDoXetNghiem;
        hoatDongPhieuKhoang = null;
        dangTaiCacPhieu = false;
        tieuHaoXetNghiemDaGhiNhan = null;
        dangThamDoXetNghiem = false;
        lblTuTrucVatTuXetNghiemTieuHaoThongBao.setVisible(false);
        lblTuTrucVatTuXetNghiemTieuHaoThongBao.setText("");
    }
    /** Xóa danh sách phiếu và chi tiết đang hiển thị trên màn hình. */
    private void deleteTuTrucVatTuDuLieuDangHienThi(){++phieuTheHeThanhVien;resetLabConsumption();deleteTuTrucVatTuChiTietPhieu();cacPhieuThanhVien=List.of();locTuTrucVatTuTheoBoLoc();}

    /** Lọc danh sách phiếu theo loại phiếu, mã phiếu và từ khóa tìm kiếm nhanh. */
    private void locTuTrucVatTuTheoBoLoc(){locTuTrucVatTuTheoBoLoc(null);}

    private void locTuTrucVatTuTheoBoLoc(Phieu previous){
        String ma=normalize(cmpTuTrucVatTuCongCu.txtTuTrucChinhMa.getText()),truyVan=normalize(txtTuTrucVatTuTimKiem.getText());
        daHienThi=cacPhieuThanhVien.stream().filter(p->loaiDaChon.isEmpty()||loaiDaChon.equals(p.loai()))
                .filter(p->normalize(p.ma()).contains(ma))
                .filter(p->normalize(p.ma()+" "+status(p)+" "+p.loai()+" "+p.khoa()+" "+p.viTri()+" "+p.maThucHien()+" "+patient(p.loaiBenhNhan())).contains(truyVan)).toList();
        moHinhThanhVien.setRowCount(0);
        for(var p:daHienThi)moHinhThanhVien.addRow(new Object[]{p,status(p),p.thoiDiemTao()==null?"":THOI_GIAN.format(p.thoiDiemTao()),
                p.ngayChiDinh()==null?"":NGAY_THANH_VIEN2.format(p.ngayChiDinh()),p.ma(),p.maThucHien(),p.loai(),patient(p.loaiBenhNhan()),p.khoa(),p.viTri()});
        updateTree();
        if (daHienThi.isEmpty()) return;
        int chiSoDangChon = 0;
        if (previous != null) {
            for (int dong = 0; dong < daHienThi.size(); dong++) {
                Phieu phieu2 = daHienThi.get(dong);
                if (phieu2.id() == previous.id() && Objects.equals(phieu2.loaiNguon(), previous.loaiNguon())) {
                    chiSoDangChon = dong;
                    break;
                }
            }
        }
        int chiSoKhungHienThi = tblTuTrucVatTuNgay.convertRowIndexToView(chiSoDangChon);
        tblTuTrucVatTuNgay.setRowSelectionInterval(chiSoKhungHienThi, chiSoKhungHienThi);
    }
    private record Category(String type,int count){@Override public String toString(){return type+" ("+count+")";}}
    // Cập nhật cây danh mục
    private void updateTree(){
        btnTuTrucVatTuTatCaPhieu0.setText("− Tất Cả Phiếu ("+cacPhieuThanhVien.size()+")");btnTuTrucVatTuTatCaPhieu0.setBackground(loaiDaChon.isEmpty()?DA_CHON:Color.WHITE);
        btnTuTrucVatTuTatCaPhieu0.setForeground(loaiDaChon.isEmpty()?Color.WHITE:Color.BLACK);
        dangDoiCay=true;
        var goc=new DefaultMutableTreeNode("root");var nhom=new DefaultMutableTreeNode("Loại Phiếu");goc.add(nhom);
        Set<String> cacLoai=new LinkedHashSet<>();cacLoai.add("Nhập bù");cacPhieuThanhVien.forEach(p->cacLoai.add(p.loai()));TreePath daChon=null;
        for(String loai:cacLoai){var nutCay=new DefaultMutableTreeNode(new Category(loai,(int)cacPhieuThanhVien.stream().filter(p->loai.equals(p.loai())).count()));nhom.add(nutCay);
            if(loai.equals(loaiDaChon))daChon=new TreePath(nutCay.getPath());}
        treTuTrucVatTuDanhMuc2.setModel(new DefaultTreeModel(goc));treTuTrucVatTuDanhMuc2.expandRow(0);if(daChon!=null)treTuTrucVatTuDanhMuc2.setSelectionPath(daChon);dangDoiCay=false;
    }
    // Cấu hình bảng
    private void configureTable(){
        tblTuTrucVatTuNgay.setName("tuTrucPhieu");tblTuTrucVatTuNgay.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);tblTuTrucVatTuNgay.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] cacDoRong={28,150,150,115,100,115,150,135,148,210};
        for(int i=0;i<cacDoRong.length;i++){var c=tblTuTrucVatTuNgay.getColumnModel().getColumn(i);c.setPreferredWidth(cacDoRong[i]);c.setWidth(cacDoRong[i]);}
        tblTuTrucVatTuNgay.getTableHeader().setFont(UngDungPhongChu.TU_TRUC);tblTuTrucVatTuNgay.getTableHeader().setPreferredSize(new Dimension(100,34));
        tblTuTrucVatTuNgay.getTableHeader().setReorderingAllowed(false);tblTuTrucVatTuNgay.getTableHeader().setBackground(new Color(250,250,250));
        tblTuTrucVatTuNgay.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable tblTuTrucVatTuDanhSach2,Object value,boolean selected,boolean focus,int row,int column){
                super.getTableCellRendererComponent(tblTuTrucVatTuDanhSach2,value,false,false,row,column);setFont(UngDungPhongChu.TU_TRUC_DU_LIEU);
                setBorder(new EmptyBorder(0,4,0,3));setHorizontalAlignment(column>=2&&column<=5?CENTER:LEFT);setIcon(null);
                var p=daHienThi.get(tblTuTrucVatTuDanhSach2.convertRowIndexToModel(row));setForeground("DA_HUY".equals(p.trangThai())?Color.RED:Color.BLACK);
                setBackground(selected&&column==1?new Color(182,250,252):Color.WHITE);
                if(column==0){setText("");setHorizontalAlignment(CENTER);setIcon(dot(p.trangThai()));}
                return this;
            }
        });
        tblTuTrucVatTuNgay.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&SwingUtilities.isLeftMouseButton(e))openTuTrucVatTuChiTietPhieu();}});
        tblTuTrucVatTuNgay.getInputMap().put(KeyStroke.getKeyStroke("ENTER"),"details");
        tblTuTrucVatTuNgay.getActionMap().put("details",new AbstractAction(){public void actionPerformed(ActionEvent e){openTuTrucVatTuChiTietPhieu();}});
    }
    // Kết nối menus
    private void wireMenus(){
        JPopupMenu pumTuTrucVatTuTrinhDon3=new JPopupMenu();item(pumTuTrucVatTuTrinhDon3,"Làm mới",this::refreshData);item(pumTuTrucVatTuTrinhDon3,"Phân khoa/phòng quản lý tủ",this::manageCabinetDepartments);item(pumTuTrucVatTuTrinhDon3,"Xử lý tiêu hao đang chờ",this::processPendingConsumption);item(pumTuTrucVatTuTrinhDon3,"Xuất danh sách CSV",this::issueTuTrucVatTuDanhSachPhieu);item(pumTuTrucVatTuTrinhDon3,"Đóng chi tiết",this::deleteTuTrucVatTuChiTietPhieu);popup(cmpTuTrucVatTuCongCu.btnTuTrucChinhTrinhDon,pumTuTrucVatTuTrinhDon3);
        JPopupMenu pumTuTrucVatTuBaoCao=new TuTrucBaoCaoMenu(title->{
            if(GraphicsEnvironment.isHeadless() || baoCaoTuyChonMo)return;
            baoCaoTuyChonMo = true;
            SwingUtilities.invokeLater(() -> {
                Window chuSoHuu=SwingUtilities.getWindowAncestor(this);
                try {
                    LocalDateTime[] khoang = cmpTuTrucVatTuCongCu.range();
                    boolean tieuHaoBaoCao = title.contains("Hao Phí") || title.endsWith("Theo Pk");
                    TuTrucBaoCaoTuyChon tuyChon;
                    if (tieuHaoBaoCao) {
                        var hopThoai = new TuTrucBaoCaoHaoPhiKhoaPhongHopThoai(chuSoHuu, () -> {});
                        hopThoai.setInitialRange(khoang[0], khoang[1]);
                        hopThoai.setVisible(true);
                        tuyChon = hopThoai.selectedOptions();
                    } else {
                        var hopThoai = new TuTrucTuyChonBaoCaoHopThoai(chuSoHuu, () -> {});
                        hopThoai.setInitialRange(khoang[0], khoang[1]);
                        hopThoai.setVisible(true);
                        tuyChon = hopThoai.selectedOptions();
                    }
                    if (tuyChon == null) return;
                    new TuTrucBaoCaoSoTonHopThoai(chuSoHuu, duLieuThanhVien, title, selectedCabinetId(),
                            tuyChon, tieuHaoBaoCao ? 2 : 0).setVisible(true);
                } catch (IllegalArgumentException ex) {
                    message(ex.getMessage());
                } finally {
                    baoCaoTuyChonMo = false;
                }
            });
        });
        popup(cmpTuTrucVatTuCongCu.btnTuTrucChinhBaoCao,pumTuTrucVatTuBaoCao);
        JPopupMenu pumTuTrucVatTuDanhSach=new JPopupMenu();
        item(pumTuTrucVatTuDanhSach,"Danh sách vật tư trong kho",this::openTuTrucVatTuHopThoaiTonKho);
        popup(cmpTuTrucVatTuCongCu.btnTuTrucChinhDanhSach,pumTuTrucVatTuDanhSach);
        cmpTuTrucVatTuCongCu.setOnCreateTicketListener(this::createTuTrucVatTuPhieuTheoDanhSachDaChon);
        cmpTuTrucVatTuCongCu.getCreateTicketMenu().addPopupMenuListener(new PopupMenuListener(){
            // Hiển thị menu bật lên menu will become hiển thị
            public void popupMenuWillBecomeVisible(PopupMenuEvent e){
                var c=KhamBenhPhienNguCanh.current();
                cmpTuTrucVatTuCongCu.getCreateTicketMenu().setActionsEnabled(selectedCabinetId()>0&&c!=null);
            }
            // Hiển thị menu bật lên menu will become invisible
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e){}
            // Hiển thị menu bật lên menu canceled
            public void popupMenuCanceled(PopupMenuEvent e){}
        });
    }
    /** Mở hộp thoại phân công khoa phòng được phép quản lý tủ trực đang chọn. */
    private void manageCabinetDepartments(){
        var nguCanh=KhamBenhPhienNguCanh.current();int tuTruc=selectedCabinetId();
        if(nguCanh==null||tuTruc<=0){message("Chọn tủ trực trước khi cấu hình phạm vi khoa/phòng.");return;}
        String phien=nguCanh.idPhien().toString();message("Đang tải phạm vi khoa/phòng…");
        async(()->new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachKhoaPhongGanTuTruc(nguCanh,tuTruc),departments->{
            if(tuTruc!=selectedCabinetId()||!current(phien))return;
            if(departments.isEmpty()){message("Cơ sở chưa có khoa/phòng hoạt động.");return;}
            JList<KhoaTuTruc> cmpTuTrucVatTuDanhSach=new JList<>(departments.toArray(KhoaTuTruc[]::new));cmpTuTrucVatTuDanhSach.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
            cmpTuTrucVatTuDanhSach.setCellRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> lstTuTrucVatTuDanhSach2,Object v,int i,boolean selected,boolean focus){
                super.getListCellRendererComponent(lstTuTrucVatTuDanhSach2,v,i,selected,focus);if(v instanceof KhoaTuTruc d)setText((d.duocPhanCong()?"✓  ":"   ")+d.ten());return this;}});
            int[] daChon=java.util.stream.IntStream.range(0,departments.size()).filter(i->departments.get(i).duocPhanCong()).toArray();cmpTuTrucVatTuDanhSach.setSelectedIndices(daChon);
            int cauTraLoi=JOptionPane.showConfirmDialog(this,new JScrollPane(cmpTuTrucVatTuDanhSach),"Phân khoa/phòng quản lý tủ — "+cmpTuTrucVatTuTuTruc.getSelectedItem(),JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
            if(cauTraLoi!=JOptionPane.OK_OPTION||tuTruc!=selectedCabinetId()||!current(phien))return;
            List<Integer> ids=cmpTuTrucVatTuDanhSach.getSelectedValuesList().stream().map(KhoaTuTruc::id).toList();message("Đang lưu phạm vi tủ…");
            async(()->new TuTrucVatTuHandler(duLieuThanhVien).saveDanhSachKhoaPhongGanTuTruc(nguCanh,tuTruc,ids),result->{
                if(tuTruc!=selectedCabinetId()||!current(phien))return;
                if(result!=null&&result.isSuccess()){message("Đã cập nhật phạm vi khoa/phòng. Đang tải lại danh sách tủ…");refreshData();}
                else message(result==null?"Không lưu được phạm vi tủ.":result.getError().map(e->e.thongDiep()).orElse("Không lưu được phạm vi tủ."));
            },error->{if(tuTruc==selectedCabinetId()&&current(phien))message("Không xác nhận được phạm vi đã lưu. Tải lại trước khi thử lại.");});
        },error->{if(tuTruc==selectedCabinetId()&&current(phien))message("Không tải được phạm vi khoa/phòng của tủ.");});
    }
    /** Mở danh sách tiêu hao dịch vụ đang chờ để thử ghi sổ lại vào tồn kho. */
    private void processPendingConsumption(){
        var nguCanh=KhamBenhPhienNguCanh.current();if(nguCanh==null){message("Phiên làm việc không hợp lệ.");return;}String phien=nguCanh.idPhien().toString();message("Đang tải tiêu hao đang chờ…");
        async(()->new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachTieuHaoChoXuLy(nguCanh),pending->{if(!current(phien))return;
            if(pending.isEmpty()){message("Không có tiêu hao đang chờ trong khoa/phòng hiện tại.");return;}
            Object daChon=JOptionPane.showInputDialog(this,"Chọn tiêu hao để thử ghi sổ lại sau khi đã bổ sung tồn:","Tiêu hao đang chờ",JOptionPane.QUESTION_MESSAGE,null,pending.toArray(),pending.get(0));
            if(!(daChon instanceof ITieuHaoDichVuRepository.ChoXuLy suKien))return;
            async(()->new TuTrucVatTuHandler(duLieuThanhVien).retryTieuHaoDangCho(nguCanh,suKien.id()),result->{if(!current(phien))return;
                if(result!=null&&result.isSuccess()&&"POSTED".equals(result.getValue().map(v->v.trangThai()).orElse("")))message("Đã ghi sổ tiêu hao. Tồn và ledger đã cập nhật.");
                else if(result!=null&&result.isSuccess())message("Vẫn thiếu tồn khả dụng; tiêu hao tiếp tục ở trạng thái PENDING.");
                else message(result==null?"Không xử lý được tiêu hao.":result.getError().map(e->e.thongDiep()).orElse("Không xử lý được tiêu hao."));
            },error->{if(current(phien))message("Không xác nhận được kết quả xử lý tiêu hao đang chờ.");});
        },error->{if(current(phien))message("Không tải được tiêu hao đang chờ.");});
    }
    /** Xử lý khi người dùng chọn tạo mới một loại phiếu tủ trực từ menu. */
    private void createTuTrucVatTuPhieuTheoDanhSachDaChon(String type){
        var nguCanh=KhamBenhPhienNguCanh.current();
        if(nguCanh==null){
            message("Phiên hiện tại không có quyền lập phiếu tủ trực.");return;
        }
        if(selectedCabinetId()<=0){message("Vui lòng chọn tủ trực trước khi tạo phiếu.");return;}
        if("Nhập Bù Cơ Số Tủ Trực".equals(type)){
            message("");
            Kho tuTruc = (Kho) cmpTuTrucVatTuTuTruc.getSelectedItem();
            int maKhoa = selectedDepartmentId();
            ChonKhoNhapBuTuTrucHopThoai.openTuTrucVatTuLuonChonKhoNhapBu(SwingUtilities.getWindowAncestor(this), duLieuThanhVien, tuTruc,
                    maKhoa > 0 ? maKhoa : nguCanh.idKhoa(), () -> {
                loaiDaChon = "Nhập bù";
                loadTuTrucVatTuDanhSachPhieu("Đã lưu yêu cầu nhập bù.");
            });
        } else if("Trả Vật Tư Về Kho Tổng".equals(type) || "Xuất Hủy / Hỏng Tủ Trực".equals(type)){
            openTuTrucVatTuHopThoaiDieuChinhTuTruc(type, (Kho)cmpTuTrucVatTuTuTruc.getSelectedItem(), nguCanh);
        } else message(type+": hiện chưa hỗ trợ lập và lưu loại phiếu này.");
    }
    private record AdjustmentChoices(List<Lo> lots, List<Kho> destinations) {}

    // Mở tủ trực vật tư adjust hộp thoại
    private void openTuTrucVatTuHopThoaiDieuChinhTuTruc(String title, Kho cabinet, PhanQuyenNguCanh context) {
        if (cabinet == null || dangDieuChinhTonKho || GraphicsEnvironment.isHeadless()) return;
        boolean returning = "Trả Vật Tư Về Kho Tổng".equals(title);
        int theHe = dieuChinhKhungHienThiTheHe;
        dangDieuChinhTonKho = true;
        message("Đang tải lô vật tư và kho nhận…");
        async(() -> new AdjustmentChoices(new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachLoTonKho(context, cabinet.id()),
                returning ? new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachKhoNhanVatTuTraVe(context) : List.of()), choices -> {
            if (!adjustmentStillCurrent(context, cabinet.id(), theHe)) {
                dangDieuChinhTonKho = false;
                return;
            }
            if (choices.lots().isEmpty() || (returning && choices.destinations().isEmpty())) {
                dangDieuChinhTonKho = false;
                message(choices.lots().isEmpty() ? "Tủ trực không có lô tồn khả dụng."
                        : "Không có kho nhận hoạt động trong cơ sở hoặc phiên không có quyền xuất kho.");
                return;
            }
            message("");
            List<DieuChinhTon> cacLenh = DieuChinhTuTrucHopThoai.open(
                    SwingUtilities.getWindowAncestor(this),
                    title, cabinet, context, returning, choices.lots(), choices.destinations());
            if (cacLenh == null || cacLenh.isEmpty()) {
                dangDieuChinhTonKho = false;
                return;
            }
            sendTuTrucVatTuNhieuPhieuDieuChinh(cacLenh, cabinet.id(), context, theHe);
        }, error -> {
            dangDieuChinhTonKho = false;
            if (adjustmentStillCurrent(context, cabinet.id(), theHe)) {
                message("Không tải được lô vật tư và kho nhận. Vui lòng thử lại.");
            }
        });
    }

    // Hộp thoại điều chỉnh tủ trực (Trả về kho tổng / Xuất hủy) đồng bộ giao diện Desktop
    private DieuChinhTon chooseAdjustment(String title, Kho cabinet, PhanQuyenNguCanh context,
                                         boolean returning, AdjustmentChoices choices, int generation) {
        JComboBox<Lo> cmpTuTrucVatTuLo = new JComboBox<>(choices.lots().toArray(Lo[]::new));
        cmpTuTrucVatTuLo.setFont(UngDungPhongChu.THAN);
        cmpTuTrucVatTuLo.setPreferredSize(new Dimension(380, 32));
        cmpTuTrucVatTuLo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lstTuTrucVatTuDanhSach, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(lstTuTrucVatTuDanhSach, value, index, selected, focus);
                if (value instanceof Lo lo) {
                    setText(lo.ma() + " - " + lo.ten() + " | Lô " + lo.lo()
                            + " | Tồn " + lo.soLuong().stripTrailingZeros().toPlainString());
                }
                return this;
            }
        });

        JComboBox<Kho> cmpTuTrucVatTuDich = returnWarehousePicker(choices.destinations());
        cmpTuTrucVatTuDich.setFont(UngDungPhongChu.THAN);
        cmpTuTrucVatTuDich.setPreferredSize(new Dimension(380, 32));

        JTextField txtTuTrucVatTuSoLuong = new JTextField("1");
        txtTuTrucVatTuSoLuong.setFont(UngDungPhongChu.THAN);
        txtTuTrucVatTuSoLuong.setPreferredSize(new Dimension(160, 32));

        JLabel lblTonHienTai = new JLabel(" ");
        lblTonHienTai.setFont(UngDungPhongChu.NHO);
        lblTonHienTai.setForeground(new Color(30, 64, 175));
        Runnable syncLotInfo = () -> {
            Lo selectedLot = (Lo) cmpTuTrucVatTuLo.getSelectedItem();
            if (selectedLot == null) {
                lblTonHienTai.setText(" ");
            } else {
                lblTonHienTai.setText("Tồn khả dụng: " + selectedLot.soLuong().stripTrailingZeros().toPlainString()
                        + "  •  Số lô: " + (selectedLot.lo() == null || selectedLot.lo().isBlank() ? "—" : selectedLot.lo()));
            }
        };
        cmpTuTrucVatTuLo.addActionListener(e -> syncLotInfo.run());
        syncLotInfo.run();

        JTextArea txtTuTrucVatTuLyDo = new JTextArea(
                returning ? "Hoàn trả vật tư dư về kho tổng" : "Xuất hủy vật tư hỏng / hết hạn", 3, 28);
        txtTuTrucVatTuLyDo.setFont(UngDungPhongChu.THAN);
        txtTuTrucVatTuLyDo.setLineWrap(true);
        txtTuTrucVatTuLyDo.setWrapStyleWord(true);
        txtTuTrucVatTuLyDo.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane scrLyDo = new JScrollPane(txtTuTrucVatTuLyDo);
        scrLyDo.setPreferredSize(new Dimension(380, 72));
        scrLyDo.setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225)));

        JLabel lblLoi = new JLabel(" ");
        lblLoi.setFont(UngDungPhongChu.NHO_DAM);
        lblLoi.setForeground(new Color(185, 28, 28));

        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dlg.setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        // Header
        JPanel header = new JPanel(new BorderLayout(12, 2));
        header.setBackground(new Color(244, 247, 251));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(214, 223, 234)),
                new EmptyBorder(14, 18, 12, 18)));
        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(UngDungPhongChu.MUC);
        lblTitle.setForeground(new Color(15, 23, 42));
        JLabel lblSub = new JLabel("Tủ trực: " + cabinet.ten());
        lblSub.setFont(UngDungPhongChu.NHO);
        lblSub.setForeground(new Color(71, 85, 105));
        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);
        header.add(titleBox, BorderLayout.CENTER);

        JLabel badge = new JLabel(returning ? "Trả kho tổng" : "Xuất hủy");
        badge.setFont(UngDungPhongChu.NHO_DAM);
        badge.setOpaque(true);
        badge.setBackground(returning ? new Color(219, 234, 254) : new Color(254, 226, 226));
        badge.setForeground(returning ? new Color(29, 78, 216) : new Color(185, 28, 28));
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));
        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
        badgeWrap.setOpaque(false);
        badgeWrap.add(badge);
        header.add(badgeWrap, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Form body
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(16, 18, 10, 18));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 0, 6, 12);
        gc.anchor = GridBagConstraints.WEST;
        int row = 0;

        if (returning) {
            gc.gridx = 0; gc.gridy = row; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
            form.add(formFieldLabel("Kho nhận", true), gc);
            gc.gridx = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; gc.insets = new Insets(6, 0, 6, 0);
            form.add(cmpTuTrucVatTuDich, gc);
            gc.insets = new Insets(6, 0, 6, 12);
            row++;
        }

        gc.gridx = 0; gc.gridy = row; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        form.add(formFieldLabel("Vật tư / Lô", true), gc);
        gc.gridx = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; gc.insets = new Insets(6, 0, 2, 0);
        form.add(cmpTuTrucVatTuLo, gc);
        row++;

        gc.gridx = 1; gc.gridy = row; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; gc.insets = new Insets(0, 2, 8, 0);
        form.add(lblTonHienTai, gc);
        gc.insets = new Insets(6, 0, 6, 12);
        row++;

        gc.gridx = 0; gc.gridy = row; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        form.add(formFieldLabel("Số lượng", true), gc);
        gc.gridx = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; gc.insets = new Insets(6, 0, 6, 0);
        form.add(txtTuTrucVatTuSoLuong, gc);
        gc.insets = new Insets(6, 0, 6, 12);
        row++;

        gc.gridx = 0; gc.gridy = row; gc.weightx = 0; gc.fill = GridBagConstraints.NONE; gc.anchor = GridBagConstraints.NORTHWEST;
        form.add(formFieldLabel("Lý do / Ghi chú", false), gc);
        gc.gridx = 1; gc.weightx = 1; gc.fill = GridBagConstraints.BOTH; gc.insets = new Insets(6, 0, 4, 0);
        form.add(scrLyDo, gc);
        row++;

        gc.gridx = 0; gc.gridy = row; gc.gridwidth = 2; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; gc.insets = new Insets(6, 0, 0, 0);
        form.add(lblLoi, gc);
        root.add(form, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(new Color(248, 250, 252));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)),
                new EmptyBorder(0, 14, 0, 14)));

        JButton btnHuy = new JButton("Hủy (Esc)");
        btnHuy.setFont(UngDungPhongChu.THAN);
        btnHuy.setPreferredSize(new Dimension(104, 34));
        btnHuy.setFocusPainted(false);

        JButton btnXacNhan = new JButton(returning ? "Xác nhận trả kho (F2)" : "Xác nhận xuất hủy (F2)");
        btnXacNhan.setFont(UngDungPhongChu.THAN_DAM);
        btnXacNhan.setPreferredSize(new Dimension(186, 34));
        btnXacNhan.setFocusPainted(false);
        btnXacNhan.setOpaque(true);
        btnXacNhan.setBorderPainted(false);
        btnXacNhan.setBackground(returning ? new Color(29, 78, 216) : new Color(185, 28, 28));
        btnXacNhan.setForeground(Color.WHITE);
        btnXacNhan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        footer.add(btnHuy);
        footer.add(btnXacNhan);
        root.add(footer, BorderLayout.SOUTH);

        final DieuChinhTon[] resultHolder = new DieuChinhTon[1];
        Runnable submit = () -> {
            if (!adjustmentStillCurrent(context, cabinet.id(), generation)) {
                dlg.dispose();
                return;
            }
            Lo lo = (Lo) cmpTuTrucVatTuLo.getSelectedItem();
            Kho dich = (Kho) cmpTuTrucVatTuDich.getSelectedItem();
            if (lo == null || (returning && dich == null)) {
                lblLoi.setText("Vui lòng chọn đầy đủ vật tư/lô và kho nhận.");
                return;
            }
            BigDecimal requested;
            try {
                requested = parseAdjustmentQuantity(txtTuTrucVatTuSoLuong.getText());
            } catch (NumberFormatException invalid) {
                lblLoi.setText("Nhập số lượng dương, tối đa 4 chữ số thập phân.");
                txtTuTrucVatTuSoLuong.requestFocusInWindow();
                txtTuTrucVatTuSoLuong.selectAll();
                return;
            }
            if (lo.soLuong() != null && requested.compareTo(lo.soLuong()) > 0) {
                lblLoi.setText("Số lượng vượt quá tồn khả dụng (" + lo.soLuong().stripTrailingZeros().toPlainString() + ").");
                txtTuTrucVatTuSoLuong.requestFocusInWindow();
                txtTuTrucVatTuSoLuong.selectAll();
                return;
            }
            resultHolder[0] = new DieuChinhTon(context, returning ? LoaiDieuChinh.TRA_KHO_TONG : LoaiDieuChinh.XUAT_HUY,
                    cabinet.id(), lo.id(), dich == null ? null : dich.id(),
                    requested, txtTuTrucVatTuLyDo.getText().strip());
            dlg.dispose();
        };

        btnHuy.addActionListener(e -> dlg.dispose());
        btnXacNhan.addActionListener(e -> submit.run());
        dlg.getRootPane().setDefaultButton(btnXacNhan);
        dlg.getRootPane().registerKeyboardAction(e -> dlg.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dlg.getRootPane().registerKeyboardAction(e -> submit.run(),
                KeyStroke.getKeyStroke("F2"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        dlg.setContentPane(root);
        dlg.pack();
        dlg.setSize(new Dimension(Math.max(580, dlg.getWidth()), dlg.getHeight()));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
        return resultHolder[0];
    }

    private static JLabel formFieldLabel(String text, boolean required) {
        JLabel lbl = new JLabel(required
                ? "<html>" + text + " <font color='#DC2626'>*</font></html>"
                : text);
        lbl.setFont(UngDungPhongChu.THAN_DAM);
        lbl.setForeground(new Color(51, 65, 85));
        lbl.setPreferredSize(new Dimension(126, 24));
        return lbl;
    }

    // Xử lý return kho
    public static JComboBox<Kho> returnWarehousePicker(List<Kho> warehouses) {
        JComboBox<Kho> cmpTuTrucVatTuDieuKhien = new JComboBox<>(warehouses.toArray(Kho[]::new));
        if (warehouses.size() != 1) cmpTuTrucVatTuDieuKhien.setSelectedIndex(-1);
        return cmpTuTrucVatTuDieuKhien;
    }

    // Phân tích adjustment số lượng
    public static BigDecimal parseAdjustmentQuantity(String value) {
        BigDecimal soLuong = new BigDecimal(value.strip().replace(',', '.'));
        if (soLuong.signum() <= 0 || soLuong.stripTrailingZeros().scale() > 4) {
            throw new NumberFormatException("Số lượng điều chỉnh không hợp lệ.");
        }
        return soLuong;
    }

    // Gửi nhiều dòng điều chỉnh tủ trực từ phiếu
    private void sendTuTrucVatTuNhieuPhieuDieuChinh(List<DieuChinhTon> commands, int cabinetId, PhanQuyenNguCanh context, int generation) {
        message("Đang ghi " + commands.size() + " dòng điều chỉnh tủ trực…");
        async(() -> {
            TuTrucVatTuHandler handler = new TuTrucVatTuHandler(duLieuThanhVien);
            List<String> codes = new ArrayList<>();
            for (DieuChinhTon cmd : commands) {
                var res = handler.adjustTonKhoTuTruc(cmd);
                if (!res.isSuccess()) {
                    var err = res.getError().orElseThrow();
                    throw new IllegalStateException("TRANSACTION_FAILED".equals(err.ma())
                            ? "Không xác nhận được kết quả lưu. Kiểm tra lại phiếu và tồn kho trước khi lập lại."
                            : err.thongDiep());
                }
                codes.add(res.valueOrThrow());
            }
            return codes;
        }, codes -> {
            dangDieuChinhTonKho = false;
            if (!adjustmentStillCurrent(context, cabinetId, generation)) return;
            String summary = codes.size() == 1
                    ? "Đã lập phiếu " + codes.get(0) + "."
                    : "Đã lập " + codes.size() + " phiếu điều chỉnh (" + String.join(", ", codes) + ").";
            loadTuTrucVatTuDanhSachPhieu(summary);
        }, error -> {
            dangDieuChinhTonKho = false;
            if (adjustmentStillCurrent(context, cabinetId, generation)) {
                message(error.getMessage() != null && !error.getMessage().isBlank()
                        ? error.getMessage()
                        : "Không thể ghi phiếu điều chỉnh tủ trực. Vui lòng thử lại.");
            }
        });
    }

    // Gửi adjustment
    private void sendTuTrucVatTuPhieuDieuChinh(DieuChinhTon command, int generation) {
        message("Đang ghi phiếu điều chỉnh tủ trực…");
        async(() -> new TuTrucVatTuHandler(duLieuThanhVien).adjustTonKhoTuTruc(command), result -> {
            dangDieuChinhTonKho = false;
            if (!adjustmentStillCurrent(command.nguCanh(), command.idTuTruc(), generation)) return;
            if (result.isSuccess()) {
                loadTuTrucVatTuDanhSachPhieu("Đã lập phiếu " + result.valueOrThrow() + ".");
            } else {
                var thatBai = result.getError().orElseThrow();
                message("TRANSACTION_FAILED".equals(thatBai.ma())
                        ? "Không xác nhận được kết quả lưu. Kiểm tra lại phiếu và tồn kho trước khi lập lại."
                        : thatBai.thongDiep());
            }
        }, error -> {
            dangDieuChinhTonKho = false;
            if (adjustmentStillCurrent(command.nguCanh(), command.idTuTruc(), generation)) {
                message("Không xác nhận được kết quả lưu. Kiểm tra lại phiếu và tồn kho trước khi lập lại.");
            }
        });
    }

    // Xử lý adjustment still hiện tại
    private boolean adjustmentStillCurrent(PhanQuyenNguCanh context, int cabinet, int generation) {
        return generation == dieuChinhKhungHienThiTheHe && selectedCabinetId() == cabinet
                && context.equals(KhamBenhPhienNguCanh.current());
    }

    /** Mở hộp thoại xem danh sách vật tư hiện có trong kho và tủ trực. */
    private void openTuTrucVatTuHopThoaiTonKho(){
        Window chuSoHuu=SwingUtilities.getWindowAncestor(this);
        var hopThoai=new TuTrucVatTuTrongKhoHopThoai(chuSoHuu,duLieuThanhVien,selectedCabinetId());
        hopThoai.setVisible(true);
    }
    /** Mở chi tiết phiếu tủ trực đang được chọn trên bảng. */
    private void openTuTrucVatTuChiTietPhieu(){
        int dong=tblTuTrucVatTuNgay.getSelectedRow();var nguCanh=KhamBenhPhienNguCanh.current();int tuTruc=selectedCabinetId();
        if(dong<0||nguCanh==null||tuTruc<=0)return;Phieu phieu2=daHienThi.get(tblTuTrucVatTuNgay.convertRowIndexToModel(dong));
        int theHe=++chiTietTheHe;String phien=nguCanh.idPhien().toString();int deptId=selectedDepartmentId();
        async(()->deptId>0?new TuTrucVatTuHandler(duLieuThanhVien).getChiTietPhieuTuTruc(nguCanh,deptId,tuTruc,phieu2):new TuTrucVatTuHandler(duLieuThanhVien).getChiTietPhieuTuTruc(nguCanh,tuTruc,phieu2),detail->{if(theHe==chiTietTheHe&&tuTruc==selectedCabinetId()&&current(phien)){
            if(GraphicsEnvironment.isHeadless())hienThiTuTrucVatTuChiTietPhieu("Chi tiết phiếu "+phieu2.ma(),scrollFor(grid(bang(detail))));
            else new PhieuNhapBuCoSoTuTrucInHopThoai(SwingUtilities.getWindowAncestor(this),duLieuThanhVien,(Kho)cmpTuTrucVatTuTuTruc.getSelectedItem(),phieu2,detail,this::loadTuTrucVatTuDanhSachPhieu).setVisible(true);
        }},error->{if(theHe==chiTietTheHe&&current(phien))message("Không tải được chi tiết phiếu.");});
    }
    // Hiển thị chi tiết
    private void hienThiTuTrucVatTuChiTietPhieu(String title,JComponent cmpTuTrucVatTuNoiDung){
        pnlTuTrucVatTuDuoi.removeAll();JPanel pnlTuTrucVatTuTieuDe=new JPanel(new BorderLayout());pnlTuTrucVatTuTieuDe.setBackground(new Color(235,241,247));
        JLabel lblTuTrucVatTuVanBan=new JLabel(title);lblTuTrucVatTuVanBan.setFont(UngDungPhongChu.THAN_DAM);lblTuTrucVatTuVanBan.setBorder(new EmptyBorder(5,8,5,8));pnlTuTrucVatTuTieuDe.add(lblTuTrucVatTuVanBan);
        JButton btnTuTrucVatTuDong=new JButton("Đóng ×");btnTuTrucVatTuDong.setFont(UngDungPhongChu.THAN);btnTuTrucVatTuDong.setPreferredSize(new Dimension(80,24));btnTuTrucVatTuDong.addActionListener(e->deleteTuTrucVatTuChiTietPhieu());pnlTuTrucVatTuTieuDe.add(btnTuTrucVatTuDong,BorderLayout.EAST);
        pnlTuTrucVatTuDuoi.add(pnlTuTrucVatTuTieuDe,BorderLayout.NORTH);pnlTuTrucVatTuDuoi.add(cmpTuTrucVatTuNoiDung);pnlTuTrucVatTuDuoi.setVisible(true);splTuTrucVatTuDong.setDividerSize(4);splTuTrucVatTuDong.setDividerLocation(.55);pnlTuTrucVatTuDuoi.revalidate();pnlTuTrucVatTuDuoi.repaint();
    }
    // Xóa trắng chi tiết
    private void deleteTuTrucVatTuChiTietPhieu(){++chiTietTheHe;pnlTuTrucVatTuDuoi.removeAll();pnlTuTrucVatTuDuoi.setVisible(false);splTuTrucVatTuDong.setDividerSize(0);splTuTrucVatTuDong.setDividerLocation(1.0);}
    // Xử lý đang chọn khoa phòng mã định danh
    @Override
    public void onShow() {
        refreshData();
        xetNghiemTieuHaoBoDemGio.start();
    }

    @Override public void onHide(){
        xetNghiemTieuHaoBoDemGio.stop();
        resetLabConsumption();
        ++khoaTheHeThanhVien;++tuTrucTheHe;++phieuTheHeThanhVien;++dieuChinhKhungHienThiTheHe;deleteTuTrucVatTuChiTietPhieu();
    }
    public int selectedDepartmentId(){return cmpTuTrucVatTuKhoa.isVisible()&&cmpTuTrucVatTuKhoa.getSelectedItem() instanceof KhoaTuTruc d?d.id():0;}
    // Xử lý đang chọn tủ trực vật tư mã định danh
    public int selectedCabinetId(){var k=(Kho)cmpTuTrucVatTuTuTruc.getSelectedItem();return k==null?0:k.id();}
    // Hiển thị thông báo
    public void message(String text){lblTuTrucVatTuPhanHoi.setText(text);lblTuTrucVatTuPhanHoi.setVisible(text!=null&&!text.isBlank());}
    // Xuất
    private void issueTuTrucVatTuDanhSachPhieu(){
        JFileChooser fchTuTrucVatTuBoChon=new JFileChooser();fchTuTrucVatTuBoChon.setSelectedFile(new File("phieu-tu-truc.csv"));
        if(fchTuTrucVatTuBoChon.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        File tep=fchTuTrucVatTuBoChon.getSelectedFile();if(tep.exists()&&JOptionPane.showConfirmDialog(this,"Ghi đè tệp đã có?","Xuất CSV",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try(var boGhi=new OutputStreamWriter(new FileOutputStream(tep),StandardCharsets.UTF_8)){
            boGhi.write('\ufeff');for(int r=-1;r<moHinhThanhVien.getRowCount();r++){
                for(int c=1;c<moHinhThanhVien.getColumnCount();c++){if(c>1)boGhi.write(',');String o2=String.valueOf(r<0?moHinhThanhVien.getColumnName(c):moHinhThanhVien.getValueAt(r,c));
                    if(o2.matches("^[=+@\\-].*"))o2="'"+o2;boGhi.write('"'+o2.replace("\"","\"\"")+'"');}
                boGhi.write("\r\n");}
            message("Đã xuất "+moHinhThanhVien.getRowCount()+" phiếu.");
        }catch(IOException ex){message("Không ghi được tệp CSV.");}
    }
    // Xử lý bất đồng bộ
    public static <T> void async(Supplier<T> work,Consumer<T> success,Consumer<Exception> failure){new SwingWorker<T,Void>(){
        // Chạy tác vụ tải dữ liệu ở luồng nền
        protected T doInBackground(){return work.get();}protected void done(){try{success.accept(get());}catch(InterruptedException ex){Thread.currentThread().interrupt();failure.accept(ex);}catch(Exception ex){failure.accept(ex);}}
    }.execute();}
    // Lấy thông tin hiện tại
    public static boolean current(String session){var c=KhamBenhPhienNguCanh.current();return c!=null&&c.idPhien().toString().equals(session);}
    // Chuẩn hóa
    public static String normalize(String s){return java.text.Normalizer.normalize(s==null?"":s,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT).trim();}
    // Xử lý bộ lắng nghe sự kiện
    public static DocumentListener listener(Runnable action){return new DocumentListener(){public void insertUpdate(DocumentEvent e){action.run();}public void removeUpdate(DocumentEvent e){action.run();}public void changedUpdate(DocumentEvent e){action.run();}};}
    // Xử lý chỉ đọc
    public static DefaultTableModel readonly(String[] columns){return new DefaultTableModel(columns,0){@Override public boolean isCellEditable(int row,int column){return false;}};}
    // Xử lý bang
    public static DefaultTableModel bang(Bang b){var m=readonly(b.cacCot().toArray(String[]::new));b.cacDong().forEach(r->m.addRow(r.toArray()));return m;}
    // Cuộn tới cho
    public static JScrollPane scrollFor(JTable tblTuTrucVatTuLe){var scrTuTrucVatTuCuon=new JScrollPane(tblTuTrucVatTuLe);scrTuTrucVatTuCuon.setColumnHeaderView(tblTuTrucVatTuLe.getTableHeader());return scrTuTrucVatTuCuon;}
    // Xử lý lưới
    public static JTable grid(DefaultTableModel model){JTable tblTuTrucVatTuDanhSach=new JTable(model){
        @Override protected void paintComponent(Graphics g){super.paintComponent(g);int y=getRowCount()*getRowHeight();g.setColor(LUOI);
            for(int dongChiTiet=y;dongChiTiet<getHeight();dongChiTiet+=getRowHeight())g.drawLine(0,dongChiTiet,getWidth(),dongChiTiet);
            int x=0;for(int c=0;c<getColumnCount();c++){x+=getColumnModel().getColumn(c).getWidth();g.drawLine(x-1,y,x-1,getHeight());}}
    };tblTuTrucVatTuDanhSach.setRowHeight(24);tblTuTrucVatTuDanhSach.setFont(UngDungPhongChu.TU_TRUC_DU_LIEU);tblTuTrucVatTuDanhSach.setGridColor(LUOI);tblTuTrucVatTuDanhSach.setShowGrid(true);tblTuTrucVatTuDanhSach.setIntercellSpacing(new Dimension(1,1));
        tblTuTrucVatTuDanhSach.setFillsViewportHeight(true);tblTuTrucVatTuDanhSach.setBackground(Color.WHITE);tblTuTrucVatTuDanhSach.setSelectionBackground(DA_CHON);tblTuTrucVatTuDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);return tblTuTrucVatTuDanhSach;}
    // Xử lý trạng thái
    public static String status(Phieu p){return switch(p.trangThai()==null?"":p.trangThai()){
        case "CHO_DUYET","TAM","REQUESTED"->"Chờ duyệt";case "PARTIALLY_APPROVED"->"Duyệt một phần";case "DA_DUYET","APPROVED"->"Đã duyệt";
        case "PARTIALLY_ISSUED"->"Xuất một phần";case "ISSUED","DA_XUAT"->"Nhập bù".equals(p.loai())?"Đang chuyển":"Tiêu hao CLS".equals(p.loai())?"Đã xuất tiêu hao":"Đã xuất kho";
        case "PENDING"->"Chờ xử lý (thiếu tồn)";
        case "PARTIALLY_RECEIVED"->"Nhận một phần";case "RECEIVED","DA_NHAN_HANG","HOAN_THANH"->"Đã nhập tủ";
        case "DA_HUY","CANCELLED"->"Đã hủy";case "REVERSED"->"Đã đảo";case "TU_CHOI"->"Từ chối";default->p.trangThai();};}
    // Xử lý bệnh nhân
    private static String patient(String s){return switch(s==null?"":s){case "BHYT"->"BHYT";case "THU_PHI","VIEN_PHI"->"Viện phí";default->s;};}
    // Xử lý dot
    private static Icon dot(String status){return new Icon(){public int getIconWidth(){return 14;}public int getIconHeight(){return 14;}
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c,Graphics g,int x,int y){Graphics2D banSao=(Graphics2D)g.create();banSao.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            banSao.setColor(switch(status==null?"":status){case "CHO_DUYET","TAM"->new Color(244,170,20);case "DA_HUY","TU_CHOI"->Color.GRAY;default->Color.RED;});banSao.fillOval(x,y,14,14);banSao.dispose();}};}
    // Xử lý mục
    private static JMenuItem item(JPopupMenu pumTuTrucVatTuTrinhDon,String text,Runnable action){var mniTuTrucVatTuPhanTu=new JMenuItem(text);mniTuTrucVatTuPhanTu.setFont(UngDungPhongChu.THAN);mniTuTrucVatTuPhanTu.addActionListener(e->action.run());pumTuTrucVatTuTrinhDon.add(mniTuTrucVatTuPhanTu);return mniTuTrucVatTuPhanTu;}
    // Hiển thị menu bật lên
    private static void popup(JButton btnTuTrucVatTuThaoTac,JPopupMenu pumTuTrucVatTuTrinhDon2){btnTuTrucVatTuThaoTac.addActionListener(e->{if(btnTuTrucVatTuThaoTac.isShowing())pumTuTrucVatTuTrinhDon2.show(btnTuTrucVatTuThaoTac,0,btnTuTrucVatTuThaoTac.getHeight());});}
}
