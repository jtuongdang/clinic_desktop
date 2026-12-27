package vn.clinicmanagement.desktop.modules.pharmacy;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;

import vn.clinicmanagement.application.inventory.handler.BaoCaoNhaThuocHandler;
import vn.clinicmanagement.application.inventory.handler.DanhSachNhaThuocHandler;
import vn.clinicmanagement.desktop.modules.pharmacy.baocao.BaoCaoKhoThuocKhung;
import vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau;
import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.DanhSachThuocTrongKhoKhung;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocTaoPhieuMenu;

import vn.clinicmanagement.desktop.modules.pharmacy.phieu.DanhSachPhieuKhoThuocKhung;

import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocPhuThanhCongCu;

import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.CayDanhMucKhoThuoc;
import vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap.NhapThuocTuNhaCungCapBieuMau;
import vn.clinicmanagement.desktop.modules.pharmacy.phieu.XuatLeThuocBieuMau;
import static vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocTaoPhieuMenu.*;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;

import javax.swing.*;
import java.awt.*;
import java.util.Objects;

/**
 * Phân hệ Quản lý Nhà Thuốc / Tủ Trực Vật Tư (Khớp 100% ảnh thiết kế EHC HIS).
 * Kế thừa BaseViewPanel để tích hợp vòng đời MDI Tab chuẩn hệ thống.
 * Đấu nối Clean Architecture qua PharmacyCompositionRoot.Services.
 */
public class KhoNhaThuocManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Kho Nhà Thuốc";

    private final NhaThuocCompositionRoot.Services cacDichVuThanhVien;
    private final NhaThuocPhuThanhCongCu cmpNhaThuocKhoNhaThuocPhuCongCu;
    private final CayDanhMucKhoThuoc cmpNhaThuocKhoNhaThuocCay;
    private final DanhSachPhieuKhoThuocKhung cmpNhaThuocKhoNhaThuocBang;
    private final INhaThuocDanhSachRepository danhSachDoc;
    private final INhaThuocBaoCaoRepository baoCaoDoc;
    private JSplitPane splNhaThuocKhoNhaThuoc;

    public KhoNhaThuocManHinh() {
        this(GraphicsEnvironment.isHeadless()||System.getProperty("surefire.test.class.path")!=null?NhaThuocCompositionRoot.createDefault():NhaThuocCompositionRoot.createProduction());
    }

    public KhoNhaThuocManHinh(NhaThuocCompositionRoot.Services services) {
        this(services,
                GraphicsEnvironment.isHeadless()||System.getProperty("surefire.test.class.path")!=null?null:
                    new vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhSachRepository(new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider(new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy())),
                GraphicsEnvironment.isHeadless()||System.getProperty("surefire.test.class.path")!=null?null:
                    new vn.clinicmanagement.infrastructure.persistence.kho.baocao.NhaThuocBaoCaoRepository(new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider(new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy())));
    }

    public KhoNhaThuocManHinh(NhaThuocCompositionRoot.Services services, INhaThuocDanhSachRepository read) {
        this(services, read, null);
    }

    public KhoNhaThuocManHinh(NhaThuocCompositionRoot.Services services,
                                   INhaThuocDanhSachRepository read,
                                   INhaThuocBaoCaoRepository reportRead) {
        super("pharmacy", TIEU_DE, "💊");
        danhSachDoc=read;
        this.baoCaoDoc = reportRead;
        this.cacDichVuThanhVien = Objects.requireNonNull(services, "services");
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. Thanh công cụ phụ (Sub-Toolbar) trên đầu
        cmpNhaThuocKhoNhaThuocPhuCongCu = new NhaThuocPhuThanhCongCu();
        add(cmpNhaThuocKhoNhaThuocPhuCongCu, BorderLayout.NORTH);

        // 2. Khu vực chính: Chia 2 cột (Cây phân loại bên trái + Bảng dữ liệu phiếu bên phải)
        cmpNhaThuocKhoNhaThuocCay = new CayDanhMucKhoThuoc();
        cmpNhaThuocKhoNhaThuocBang = new DanhSachPhieuKhoThuocKhung(services,danhSachDoc);
        cmpNhaThuocKhoNhaThuocBang.setCategoryTreePanel(cmpNhaThuocKhoNhaThuocCay);
        if(danhSachDoc!=null){cmpNhaThuocKhoNhaThuocBang.setLiveRead(danhSachDoc);cmpNhaThuocKhoNhaThuocCay.setWarehouseTitle("Kho Tổng");}

        // Đấu nối callback bộ lọc từ cây danh mục sang bảng phiếu
        cmpNhaThuocKhoNhaThuocCay.setOnCategorySelected(cmpNhaThuocKhoNhaThuocBang::locNhaThuocDanhSachPhieuTheoBoLoc);
        cmpNhaThuocKhoNhaThuocCay.setOnStatusSelected(cmpNhaThuocKhoNhaThuocBang::locNhaThuocDanhSachPhieuTheoTrangThai);

        // Đấu nối thanh công cụ phụ sang bảng dữ liệu
        cmpNhaThuocKhoNhaThuocPhuCongCu.setOnSearchListener(code->{
            try{var khoang=dateRange();
                Object sel=cmpNhaThuocKhoNhaThuocPhuCongCu.getCboSearchMode().getSelectedItem();
                var cheDo="Ngày tạo".equals(sel)?INhaThuocDanhSachRepository.NgayLoc.NGAY_TAO
                        :"Ngày nhập xuất".equals(sel)?INhaThuocDanhSachRepository.NgayLoc.NGAY_NHAP_XUAT
                        :INhaThuocDanhSachRepository.NgayLoc.TONG_HOP;
                cmpNhaThuocKhoNhaThuocBang.datNhaThuocDanhSachPhieuKhoangNgay(khoang[0],khoang[1]);cmpNhaThuocKhoNhaThuocBang.datNhaThuocDanhSachPhieuCheDoLocNgay(cheDo);cmpNhaThuocKhoNhaThuocBang.locNhaThuocDanhSachPhieuTheoMaPhieu(code);cmpNhaThuocKhoNhaThuocBang.loadNhaThuocDanhSachPhieu();}
            catch(IllegalArgumentException ex){if(isShowing())JOptionPane.showMessageDialog(this,ex.getMessage(),"Kiểm tra ngày",JOptionPane.WARNING_MESSAGE);}
        });
        cmpNhaThuocKhoNhaThuocPhuCongCu.setOnListSelected(this::openNhaThuocDanhSachTheoLoai);
        cmpNhaThuocKhoNhaThuocPhuCongCu.setOnSupplyListSelected(this::openNhaThuocDanhMucVatTu);
        cmpNhaThuocKhoNhaThuocPhuCongCu.setOnCreateTicketListener(type -> {
            if (type == null) return;
            switch (type) {
                case NHAP_NCC -> openNhaThuocNhapHangNhaCungCap();
                case XUAT_LE -> openNhaThuocXuatLe();
            }
        });
        cmpNhaThuocKhoNhaThuocPhuCongCu.getBtnList().addActionListener(e -> {
            cmpNhaThuocKhoNhaThuocBang.locNhaThuocDanhSachPhieuTheoMaPhieu("");
            cmpNhaThuocKhoNhaThuocBang.loadNhaThuocDanhSachPhieu();
        });
        cmpNhaThuocKhoNhaThuocPhuCongCu.setOnReportSelected(this::openNhaThuocBaoCao);
        cmpNhaThuocKhoNhaThuocPhuCongCu.getBtnExport().addActionListener(e -> issueNhaThuocDanhSachPhieu());

        splNhaThuocKhoNhaThuoc = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, cmpNhaThuocKhoNhaThuocCay, cmpNhaThuocKhoNhaThuocBang);
        splNhaThuocKhoNhaThuoc.setDividerLocation(215);
        splNhaThuocKhoNhaThuoc.setDividerSize(2);
        splNhaThuocKhoNhaThuoc.setContinuousLayout(true);
        splNhaThuocKhoNhaThuoc.setBorder(BorderFactory.createEmptyBorder());

        add(splNhaThuocKhoNhaThuoc, BorderLayout.CENTER);
    }

    // Xử lý ngày khoảng thời gian
    @Override public void doLayout(){super.doLayout();if(splNhaThuocKhoNhaThuoc!=null)splNhaThuocKhoNhaThuoc.setDividerLocation(Math.max(220,Math.min(270,(int)Math.round(getWidth()*.21))));}
    private java.time.LocalDateTime[] dateRange(){
        try{var dinhDang=java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);
            var tu=java.time.LocalDateTime.parse(cmpNhaThuocKhoNhaThuocPhuCongCu.getTxtFromDate().getText().trim(),dinhDang);
            var to=java.time.LocalDateTime.parse(cmpNhaThuocKhoNhaThuocPhuCongCu.getTxtToDate().getText().trim(),dinhDang).plusMinutes(1);
            if(!tu.isBefore(to))throw new IllegalArgumentException();return new java.time.LocalDateTime[]{tu,to};
        }catch(java.time.DateTimeException|IllegalArgumentException ex){throw new IllegalArgumentException("Ngày phải có dạng HH:mm dd/MM/yyyy và từ ngày không được sau đến ngày.");}
    }
    // Tạo danh sách khung
    public JPanel createListPanel(INhaThuocDanhSachRepository.DanhSach type){
        if(type==INhaThuocDanhSachRepository.DanhSach.THUOC_TRONG_KHO)
            return new vn.clinicmanagement.desktop.modules.pharmacy.thuoc.DanhSachThuocTrongKhoKhung(danhSachDoc,cacDichVuThanhVien,cmpNhaThuocKhoNhaThuocCay.getWarehouseId());
        JPanel pnlNhaThuocKhoNhaThuocNoiDung2=new JPanel(new BorderLayout(0,6));pnlNhaThuocKhoNhaThuocNoiDung2.setPreferredSize(new Dimension(1100,600));
        JLabel lblNhaThuocKhoNhaThuocDeNghiBoSungTheo=new JLabel(type==INhaThuocDanhSachRepository.DanhSach.DU_TRU_THUOC?"Đề nghị bổ sung theo tồn tối thiểu; tồn khả dụng không gồm lô hết hạn. Chưa tạo đơn đặt hàng.":"Đang tải dữ liệu...");pnlNhaThuocKhoNhaThuocNoiDung2.add(lblNhaThuocKhoNhaThuocDeNghiBoSungTheo,BorderLayout.NORTH);
        var moHinh=new javax.swing.table.DefaultTableModel(){public boolean isCellEditable(int row,int column){return false;}};
        JTable tblNhaThuocKhoNhaThuocBang=new JTable(moHinh);tblNhaThuocKhoNhaThuocBang.setAutoCreateRowSorter(true);pnlNhaThuocKhoNhaThuocNoiDung2.add(new JScrollPane(tblNhaThuocKhoNhaThuocBang),BorderLayout.CENTER);
        var auth=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if(danhSachDoc==null||auth==null||!java.util.Set.of("ADMIN","PHARMACIST","WAREHOUSE_MANAGER").contains(auth.maVaiTro())){lblNhaThuocKhoNhaThuocDeNghiBoSungTheo.setText("Cần phiên đăng nhập có quyền kho để tải dữ liệu.");return pnlNhaThuocKhoNhaThuocNoiDung2;}
        var khoang=dateRange();Integer kho2=cmpNhaThuocKhoNhaThuocCay.getWarehouseId();
        new SwingWorker<INhaThuocDanhSachRepository.Bang,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected INhaThuocDanhSachRepository.Bang doInBackground(){return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhSachNhaThuocHandler(danhSachDoc)).getDanhSachGiaoDichThuocVatTu(type,auth.idCoSo(),kho2,khoang[0],khoang[1]);}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){
                var hienTai=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();if(hienTai==null||!hienTai.idPhien().equals(auth.idPhien())){lblNhaThuocKhoNhaThuocDeNghiBoSungTheo.setText("Phiên làm việc đã thay đổi.");return;}
                try{var duLieu=get();moHinh.setColumnIdentifiers(duLieu.cacCot().toArray());for(var dong:duLieu.cacDong())moHinh.addRow(dong.toArray());if(type!=INhaThuocDanhSachRepository.DanhSach.DU_TRU_THUOC)lblNhaThuocKhoNhaThuocDeNghiBoSungTheo.setText("Số dòng: "+duLieu.cacDong().size());}
                catch(Exception ex){lblNhaThuocKhoNhaThuocDeNghiBoSungTheo.setText("Không thể tải dữ liệu từ CSDL. Vui lòng mở lại danh sách.");}
            }
        }.execute();return pnlNhaThuocKhoNhaThuocNoiDung2;
    }
    // Mở danh sách
    private void openNhaThuocDanhSachTheoLoai(INhaThuocDanhSachRepository.DanhSach type){
        JPanel pnlNhaThuocKhoNhaThuocNoiDung4;try{pnlNhaThuocKhoNhaThuocNoiDung4=createListPanel(type);}catch(IllegalArgumentException ex){if(isShowing())JOptionPane.showMessageDialog(this,ex.getMessage());return;}
        if(GraphicsEnvironment.isHeadless())return;
        String tieuDe=switch(type){case THUOC_TRONG_KHO->"Danh Sách Thuốc Trong Kho";case PHIEU_XUAT_LE->"Danh Sách Phiếu Xuất Lẻ";case DU_TRU_THUOC->"Dự Trù Thuốc";};
        JDialog hopThoai=new JDialog(SwingUtilities.getWindowAncestor(this),type==INhaThuocDanhSachRepository.DanhSach.THUOC_TRONG_KHO?"Danh Sách Thuốc Trong Kho":tieuDe,Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);hopThoai.setContentPane(pnlNhaThuocKhoNhaThuocNoiDung4);hopThoai.pack();
        Rectangle vung=getGraphicsConfiguration()==null?GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds():getGraphicsConfiguration().getBounds();
        Insets le=getGraphicsConfiguration()==null?new Insets(0,0,0,0):Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        int maxW=vung.width-le.left-le.right,maxH=vung.height-le.top-le.bottom;
        if(type==INhaThuocDanhSachRepository.DanhSach.THUOC_TRONG_KHO){
            hopThoai.setBounds(vung.x+le.left,vung.y+le.top,maxW,maxH);
        }else{
            hopThoai.setSize(Math.min(hopThoai.getWidth(),maxW),Math.min(hopThoai.getHeight(),maxH));
            hopThoai.setLocationRelativeTo(this);
        }
        hopThoai.setVisible(true);
    }

    // Tạo báo cáo khung
    public vn.clinicmanagement.desktop.modules.pharmacy.baocao.BaoCaoKhoThuocKhung createReportPanel(
            INhaThuocBaoCaoRepository.LoaiBaoCao type) {
        var khoang = dateRange();
        return new vn.clinicmanagement.desktop.modules.pharmacy.baocao.BaoCaoKhoThuocKhung(
                baoCaoDoc, type, cmpNhaThuocKhoNhaThuocCay.getWarehouseId(), khoang[0], khoang[1]);
    }

    // Tạo xuat nhap ton các tùy chọn khung
    public vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau createXuatNhapTonOptionsPanel(
            vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau.ConfirmListener onConfirm) {
        var khoang = dateRange();
        return new vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau(
                baoCaoDoc, khoang[0], khoang[1].minusMinutes(1), onConfirm);
    }

    public vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau createReportOptionsPanel(
            INhaThuocBaoCaoRepository.LoaiBaoCao loai,
            vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau.ConfirmListener onConfirm) {
        var khoang = dateRange();
        return new vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau(
                baoCaoDoc, khoang[0], khoang[1].minusMinutes(1), loai.nhomChinh(), onConfirm);
    }

    // Các nhóm báo cáo cùng dùng một biểu mẫu tùy chọn và khung xem trước bản in.
    private void openNhaThuocBaoCao(INhaThuocBaoCaoRepository.LoaiBaoCao type) {
        var loai = type.nhomChinh();
        vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau bieuMau;
        try {
            bieuMau = createReportOptionsPanel(loai,(from,to,options) -> loadVaInNhaThuocBaoCao(loai,from,to,options));
        } catch (IllegalArgumentException ex) {
            if (isShowing()) JOptionPane.showMessageDialog(this,ex.getMessage(),"Kiểm tra ngày",JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (GraphicsEnvironment.isHeadless()) return;
        var hopThoai = new JDialog(SwingUtilities.getWindowAncestor(this),"Tùy chọn — "+loai.title(),Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        bieuMau.setCloseAction(hopThoai::dispose);
        hopThoai.setContentPane(bieuMau);
        hopThoai.pack();hopThoai.setLocationRelativeTo(this);hopThoai.setVisible(true);
    }

    private void loadVaInNhaThuocBaoCao(INhaThuocBaoCaoRepository.LoaiBaoCao loai,
            java.time.LocalDateTime from, java.time.LocalDateTime to, INhaThuocBaoCaoRepository.XuatNhapTonOptions options) {
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (baoCaoDoc == null || auth == null) return;
        Integer kho = cmpNhaThuocKhoNhaThuocCay.getWarehouseId();
        new SwingWorker<Object,Void>() {
            @Override protected Object doInBackground() {
                var handler = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoNhaThuocHandler(baoCaoDoc));
                return loai == INhaThuocBaoCaoRepository.LoaiBaoCao.XUAT_NHAP_TON
                        ? handler.getDuLieuInBaoCaoXuatNhapTon(auth.idCoSo(),kho,from,to,options)
                        : handler.getDuLieuInBaoCaoNhaThuoc(loai,auth.idCoSo(),kho,from,to,options);
            }
            @Override protected void done() {
                var hienTai = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
                if (hienTai == null || !hienTai.idPhien().equals(auth.idPhien())) return;
                try {
                    Object data = get();
                    if (GraphicsEnvironment.isHeadless()) return;
                    var owner=SwingUtilities.getWindowAncestor(KhoNhaThuocManHinh.this);
                    var in = data instanceof INhaThuocBaoCaoRepository.XuatNhapTonPrintData xnt
                            ? new vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc.BaoCaoXuatNhapTonThuocInHopThoai(owner,xnt,from,to)
                            : new vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc.BaoCaoXuatNhapTonThuocInHopThoai(owner,
                                    (INhaThuocBaoCaoRepository.BaoCaoKetQua)data,from,to);
                    in.setVisible(true);
                } catch (Exception ex) {
                    if (isShowing()) JOptionPane.showMessageDialog(KhoNhaThuocManHinh.this,
                            "Không thể tải báo cáo. "+(ex.getCause()==null?ex.getMessage():ex.getCause().getMessage()),
                            "Báo cáo kho thuốc",JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Hiển thị báo cáo hộp thoại
    private void openNhaThuocHopThoaiBaoCao(String title, JPanel pnlNhaThuocKhoNhaThuocNoiDung3) {
        if (GraphicsEnvironment.isHeadless()) return;
        JDialog hopThoai = new JDialog(SwingUtilities.getWindowAncestor(this), title, Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        hopThoai.setContentPane(pnlNhaThuocKhoNhaThuocNoiDung3);
        hopThoai.pack();
        Rectangle vung = getGraphicsConfiguration() == null
                ? GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds()
                : getGraphicsConfiguration().getBounds();
        Insets le = getGraphicsConfiguration() == null
                ? new Insets(0, 0, 0, 0)
                : Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        hopThoai.setSize(
                Math.min(hopThoai.getWidth(), vung.width - le.left - le.right),
                Math.min(hopThoai.getHeight(), vung.height - le.top - le.bottom));
        hopThoai.setLocationRelativeTo(this);
        hopThoai.setVisible(true);
    }

    // Xuất các phiếu
    private void issueNhaThuocDanhSachPhieu(){
        if(GraphicsEnvironment.isHeadless())return;
        JFileChooser fchNhaThuocKhoNhaThuocBoChon=new JFileChooser();fchNhaThuocKhoNhaThuocBoChon.setSelectedFile(new java.io.File("phieu-kho.csv"));
        if(fchNhaThuocKhoNhaThuocBoChon.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        try(var boGhi=java.nio.file.Files.newBufferedWriter(fchNhaThuocKhoNhaThuocBoChon.getSelectedFile().toPath(),java.nio.charset.StandardCharsets.UTF_8)){
            boGhi.write('\ufeff');var tblNhaThuocKhoNhaThuocBang2=cmpNhaThuocKhoNhaThuocBang.getTable();
            for(int dong=-1;dong<tblNhaThuocKhoNhaThuocBang2.getRowCount();dong++){for(int col=0;col<tblNhaThuocKhoNhaThuocBang2.getColumnCount();col++){if(col>0)boGhi.write(',');String giaTri=Objects.toString(dong<0?tblNhaThuocKhoNhaThuocBang2.getColumnModel().getColumn(col).getHeaderValue():tblNhaThuocKhoNhaThuocBang2.getValueAt(dong,col),"");if(giaTri.startsWith("=")||giaTri.startsWith("+")||giaTri.startsWith("-")||giaTri.startsWith("@"))giaTri="'"+giaTri;boGhi.write("\""+giaTri.replace("\"","\"\"")+"\"");}boGhi.newLine();}
        }catch(java.io.IOException ex){JOptionPane.showMessageDialog(this,"Không thể xuất dữ liệu phiếu kho.");}
    }

    // Mở xuất lẻ issue
    private void openNhaThuocXuatLe() {
        if (GraphicsEnvironment.isHeadless()) return;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        String tieuDe = "JTuongTech - Xuất Thuốc Cho Khách Mua Lẻ   —   " + NguoiDungPhien.getInstance().getFullName();
        var cmpNhaThuocKhoNhaThuocBieuMau = new XuatLeThuocBieuMau(cacDichVuThanhVien.retail(), cmpNhaThuocKhoNhaThuocCay.getWarehouseId(), this::refreshData, "XUẤT THUỐC CHO KHÁCH MUA LẺ");
        var hopThoai = new JDialog(chuSoHuu, tieuDe, Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        hopThoai.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) {
                if (cmpNhaThuocKhoNhaThuocBieuMau.canClose()) hopThoai.dispose();
            }
        });
        hopThoai.setContentPane(cmpNhaThuocKhoNhaThuocBieuMau);
        hopThoai.pack();
        var config = hopThoai.getGraphicsConfiguration();
        var vung = config.getBounds();
        var cacCanh = Toolkit.getDefaultToolkit().getScreenInsets(config);
        hopThoai.setSize(Math.min(hopThoai.getWidth(), vung.width-cacCanh.left-cacCanh.right),
                Math.min(hopThoai.getHeight(), vung.height-cacCanh.top-cacCanh.bottom));
        hopThoai.setLocationRelativeTo(chuSoHuu);
        hopThoai.setVisible(true);
    }

    // Mở vật tư directory
    private void openNhaThuocDanhMucVatTu() {
        if (GraphicsEnvironment.isHeadless()) return;
        new vn.clinicmanagement.desktop.modules.system.dialogs.HeThongDanhSachVatTuHopThoai(
                SwingUtilities.getWindowAncestor(this)).setVisible(true);
    }

    /** Mở cửa sổ nhập kho từ menu Tạo Phiếu. */
    private void openNhaThuocNhapHangNhaCungCap() {
        if (GraphicsEnvironment.isHeadless()) return;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        String tieuDeHopThoai = "Nhập Từ Nhà Cung Cấp";
        NhapThuocTuNhaCungCapBieuMau cmpNhaThuocKhoNhaThuocBieuMau2 = new NhapThuocTuNhaCungCapBieuMau(
                cacDichVuThanhVien.supplierReceipt(), cmpNhaThuocKhoNhaThuocCay.getWarehouseId(), this::refreshData, "NHẬP TỪ NHÀ CUNG CẤP");
        cmpNhaThuocKhoNhaThuocBieuMau2.setOnSupplierMenuListener(action -> {
            if ("Danh Sách Thuốc".equals(action)) {
                openNhaThuocDanhSachTheoLoai(INhaThuocDanhSachRepository.DanhSach.THUOC_TRONG_KHO);
            } else if ("Danh Sách Vật Tư".equals(action)) {
                openNhaThuocDanhMucVatTu();
            } else if ("Danh Sách Nhà Cung Cấp".equals(action)) {
                cmpNhaThuocKhoNhaThuocBieuMau2.openNhaThuocNhapHangDanhMucNhaCungCap();
            }
        });
        JDialog hopThoai = new JDialog(chuSoHuu, tieuDeHopThoai, Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        hopThoai.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowActivated(java.awt.event.WindowEvent e) {
                cmpNhaThuocKhoNhaThuocBieuMau2.refreshCatalogsPreservingSelection();
            }
        });
        hopThoai.setContentPane(cmpNhaThuocKhoNhaThuocBieuMau2);
        hopThoai.pack();
        GraphicsConfiguration config = getGraphicsConfiguration();
        Rectangle vung = config == null
                ? GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds()
                : config.getBounds();
        Insets cacLe = config == null
                ? new Insets(0, 0, 0, 0)
                : Toolkit.getDefaultToolkit().getScreenInsets(config);
        hopThoai.setMinimumSize(new Dimension(960, 600));
        hopThoai.setBounds(
                vung.x + cacLe.left,
                vung.y + cacLe.top,
                vung.width - cacLe.left - cacLe.right,
                vung.height - cacLe.top - cacLe.bottom);
        hopThoai.setVisible(true);
    }

    // Lấy các dịch vụ
    public NhaThuocCompositionRoot.Services getServices() {
        return cacDichVuThanhVien;
    }

    // Lấy phụ thanh công cụ
    public NhaThuocPhuThanhCongCu getSubToolbar() {
        return cmpNhaThuocKhoNhaThuocPhuCongCu;
    }

    // Lấy cây danh mục khung
    public CayDanhMucKhoThuoc getTreePanel() {
        return cmpNhaThuocKhoNhaThuocCay;
    }

    // Lấy bảng khung
    public DanhSachPhieuKhoThuocKhung getTablePanel() {
        return cmpNhaThuocKhoNhaThuocBang;
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        refreshData();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        if (cmpNhaThuocKhoNhaThuocBang != null) {
            cmpNhaThuocKhoNhaThuocBang.loadNhaThuocDanhSachPhieu();
        }
    }
}
