package vn.clinicmanagement.desktop.modules.pharmacy;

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
    private final vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection danhSachDoc;
    private final vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort baoCaoDoc;
    private JSplitPane splNhaThuocKhoNhaThuoc;

    public KhoNhaThuocManHinh() {
        this(GraphicsEnvironment.isHeadless()||System.getProperty("surefire.test.class.path")!=null?NhaThuocCompositionRoot.createDefault():NhaThuocCompositionRoot.createProduction());
    }

    public KhoNhaThuocManHinh(NhaThuocCompositionRoot.Services services) {
        this(services,
                GraphicsEnvironment.isHeadless()||System.getProperty("surefire.test.class.path")!=null?null:
                    new vn.clinicmanagement.infrastructure.persistence.inventory.NhaThuocDanhSachRepository(new vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider(new vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy())),
                GraphicsEnvironment.isHeadless()||System.getProperty("surefire.test.class.path")!=null?null:
                    new vn.clinicmanagement.infrastructure.persistence.inventory.NhaThuocBaoCaoRepository(new vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider(new vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy())));
    }

    public KhoNhaThuocManHinh(NhaThuocCompositionRoot.Services services, vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection read) {
        this(services, read, null);
    }

    public KhoNhaThuocManHinh(NhaThuocCompositionRoot.Services services,
                                   vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection read,
                                   vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort reportRead) {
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
                var cheDo="Ngày tạo".equals(sel)?vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.NgayLoc.NGAY_TAO
                        :"Ngày nhập xuất".equals(sel)?vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.NgayLoc.NGAY_NHAP_XUAT
                        :vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.NgayLoc.TONG_HOP;
                cmpNhaThuocKhoNhaThuocBang.datNhaThuocDanhSachPhieuKhoangNgay(khoang[0],khoang[1]);cmpNhaThuocKhoNhaThuocBang.datNhaThuocDanhSachPhieuCheDoLocNgay(cheDo);cmpNhaThuocKhoNhaThuocBang.locNhaThuocDanhSachPhieuTheoMaPhieu(code);cmpNhaThuocKhoNhaThuocBang.taiNhaThuocDanhSachPhieu();}
            catch(IllegalArgumentException ex){if(isShowing())JOptionPane.showMessageDialog(this,ex.getMessage(),"Kiểm tra ngày",JOptionPane.WARNING_MESSAGE);}
        });
        cmpNhaThuocKhoNhaThuocPhuCongCu.setOnListSelected(this::moNhaThuocDanhSachTheoLoai);
        cmpNhaThuocKhoNhaThuocPhuCongCu.setOnSupplyListSelected(this::moNhaThuocDanhMucVatTu);
        cmpNhaThuocKhoNhaThuocPhuCongCu.setOnCreateTicketListener(type -> {
            if (type == null) return;
            switch (type) {
                case NHAP_NCC -> moNhaThuocNhapHangNhaCungCap();
                case XUAT_LE -> moNhaThuocXuatLe();
            }
        });
        cmpNhaThuocKhoNhaThuocPhuCongCu.getBtnList().addActionListener(e -> {
            cmpNhaThuocKhoNhaThuocBang.locNhaThuocDanhSachPhieuTheoMaPhieu("");
            cmpNhaThuocKhoNhaThuocBang.taiNhaThuocDanhSachPhieu();
        });
        cmpNhaThuocKhoNhaThuocPhuCongCu.setOnReportSelected(this::moNhaThuocBaoCao);
        cmpNhaThuocKhoNhaThuocPhuCongCu.getBtnExport().addActionListener(e -> xuatNhaThuocDanhSachPhieu());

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
    public JPanel createListPanel(vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.DanhSach type){
        if(type==vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.DanhSach.THUOC_TRONG_KHO)
            return new vn.clinicmanagement.desktop.modules.pharmacy.thuoc.DanhSachThuocTrongKhoKhung(danhSachDoc,cacDichVuThanhVien,cmpNhaThuocKhoNhaThuocCay.getWarehouseId());
        JPanel pnlNhaThuocKhoNhaThuocNoiDung2=new JPanel(new BorderLayout(0,6));pnlNhaThuocKhoNhaThuocNoiDung2.setPreferredSize(new Dimension(1100,600));
        JLabel lblNhaThuocKhoNhaThuocDeNghiBoSungTheo=new JLabel(type==vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.DanhSach.DU_TRU_THUOC?"Đề nghị bổ sung theo tồn tối thiểu; tồn khả dụng không gồm lô hết hạn. Chưa tạo đơn đặt hàng.":"Đang tải dữ liệu...");pnlNhaThuocKhoNhaThuocNoiDung2.add(lblNhaThuocKhoNhaThuocDeNghiBoSungTheo,BorderLayout.NORTH);
        var moHinh=new javax.swing.table.DefaultTableModel(){public boolean isCellEditable(int row,int column){return false;}};
        JTable tblNhaThuocKhoNhaThuocBang=new JTable(moHinh);tblNhaThuocKhoNhaThuocBang.setAutoCreateRowSorter(true);pnlNhaThuocKhoNhaThuocNoiDung2.add(new JScrollPane(tblNhaThuocKhoNhaThuocBang),BorderLayout.CENTER);
        var auth=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if(danhSachDoc==null||auth==null||!java.util.Set.of("ADMIN","PHARMACIST","WAREHOUSE_MANAGER").contains(auth.maVaiTro())){lblNhaThuocKhoNhaThuocDeNghiBoSungTheo.setText("Cần phiên đăng nhập có quyền kho để tải dữ liệu.");return pnlNhaThuocKhoNhaThuocNoiDung2;}
        var khoang=dateRange();Integer kho2=cmpNhaThuocKhoNhaThuocCay.getWarehouseId();
        new SwingWorker<vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.Bang,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.Bang doInBackground(){return danhSachDoc.layDanhSachGiaoDichThuocVatTu(type,auth.idCoSo(),kho2,khoang[0],khoang[1]);}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){
                var hienTai=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();if(hienTai==null||!hienTai.idPhien().equals(auth.idPhien())){lblNhaThuocKhoNhaThuocDeNghiBoSungTheo.setText("Phiên làm việc đã thay đổi.");return;}
                try{var duLieu=get();moHinh.setColumnIdentifiers(duLieu.cacCot().toArray());for(var dong:duLieu.cacDong())moHinh.addRow(dong.toArray());if(type!=vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.DanhSach.DU_TRU_THUOC)lblNhaThuocKhoNhaThuocDeNghiBoSungTheo.setText("Số dòng: "+duLieu.cacDong().size());}
                catch(Exception ex){lblNhaThuocKhoNhaThuocDeNghiBoSungTheo.setText("Không thể tải dữ liệu từ CSDL. Vui lòng mở lại danh sách.");}
            }
        }.execute();return pnlNhaThuocKhoNhaThuocNoiDung2;
    }
    // Mở danh sách
    private void moNhaThuocDanhSachTheoLoai(vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.DanhSach type){
        JPanel pnlNhaThuocKhoNhaThuocNoiDung4;try{pnlNhaThuocKhoNhaThuocNoiDung4=createListPanel(type);}catch(IllegalArgumentException ex){if(isShowing())JOptionPane.showMessageDialog(this,ex.getMessage());return;}
        if(GraphicsEnvironment.isHeadless())return;
        String tieuDe=switch(type){case THUOC_TRONG_KHO->"Danh Sách Thuốc Trong Kho";case PHIEU_XUAT_LE->"Danh Sách Phiếu Xuất Lẻ";case DU_TRU_THUOC->"Dự Trù Thuốc";};
        JDialog hopThoai=new JDialog(SwingUtilities.getWindowAncestor(this),type==vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.DanhSach.THUOC_TRONG_KHO?"Danh Sách Thuốc Trong Kho":tieuDe,Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);hopThoai.setContentPane(pnlNhaThuocKhoNhaThuocNoiDung4);hopThoai.pack();
        Rectangle vung=getGraphicsConfiguration()==null?GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds():getGraphicsConfiguration().getBounds();
        Insets le=getGraphicsConfiguration()==null?new Insets(0,0,0,0):Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        int maxW=vung.width-le.left-le.right,maxH=vung.height-le.top-le.bottom;
        if(type==vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.DanhSach.THUOC_TRONG_KHO){
            hopThoai.setBounds(vung.x+le.left,vung.y+le.top,maxW,maxH);
        }else{
            hopThoai.setSize(Math.min(hopThoai.getWidth(),maxW),Math.min(hopThoai.getHeight(),maxH));
            hopThoai.setLocationRelativeTo(this);
        }
        hopThoai.setVisible(true);
    }

    // Tạo báo cáo khung
    public vn.clinicmanagement.desktop.modules.pharmacy.baocao.BaoCaoKhoThuocKhung createReportPanel(
            vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.LoaiBaoCao type) {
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

    // Mở báo cáo
    private void moNhaThuocBaoCao(vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.LoaiBaoCao type) {
        if (type == vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.LoaiBaoCao.XUAT_NHAP_TON) {
            moNhaThuocTuyChonBaoCaoXuatNhapTon();
            return;
        }
        JPanel pnlNhaThuocKhoNhaThuocNoiDung;
        try {
            pnlNhaThuocKhoNhaThuocNoiDung = createReportPanel(type);
        } catch (IllegalArgumentException ex) {
            if (isShowing()) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Kiểm tra ngày", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        moNhaThuocHopThoaiBaoCao("Báo cáo — " + type.title(), pnlNhaThuocKhoNhaThuocNoiDung);
    }

    // Mở xuat nhap ton các tùy chọn
    private void moNhaThuocTuyChonBaoCaoXuatNhapTon() {
        vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau cmpNhaThuocKhoNhaThuocTuyChon;
        try {
            cmpNhaThuocKhoNhaThuocTuyChon = createXuatNhapTonOptionsPanel(this::taiVaInNhaThuocBaoCaoXuatNhapTon);
        } catch (IllegalArgumentException ex) {
            if (isShowing()) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Kiểm tra ngày", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        if (GraphicsEnvironment.isHeadless()) return;
        JDialog hopThoai = new JDialog(SwingUtilities.getWindowAncestor(this), "Tùy chọn — Báo cáo xuất nhập tồn thuốc", Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        cmpNhaThuocKhoNhaThuocTuyChon.setCloseAction(hopThoai::dispose);
        hopThoai.setContentPane(cmpNhaThuocKhoNhaThuocTuyChon);
        hopThoai.pack();
        hopThoai.setLocationRelativeTo(this);
        hopThoai.setVisible(true);
    }

    // Tải và hiện xuat nhap ton in
    private void taiVaInNhaThuocBaoCaoXuatNhapTon(
            java.time.LocalDateTime from,
            java.time.LocalDateTime to,
            vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonOptions options) {
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (baoCaoDoc == null || auth == null) {
            if (isShowing()) {
                JOptionPane.showMessageDialog(this, "Cần phiên đăng nhập và kết nối CSDL để in báo cáo.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        Integer whId = cmpNhaThuocKhoNhaThuocCay.getWarehouseId();
        new SwingWorker<vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonPrintData, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonPrintData doInBackground() {
                return baoCaoDoc.layDuLieuInBaoCaoXuatNhapTon(auth.idCoSo(), whId, from, to, options);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    var duLieu = get();
                    if (!GraphicsEnvironment.isHeadless()) {
                        var hopThoaiIn = new vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc.BaoCaoXuatNhapTonThuocInHopThoai(
                                SwingUtilities.getWindowAncestor(KhoNhaThuocManHinh.this), duLieu, from, to);
                        hopThoaiIn.setVisible(true);
                    }
                } catch (Exception ex) {
                    if (isShowing()) {
                        JOptionPane.showMessageDialog(KhoNhaThuocManHinh.this,
                                "Không thể tải dữ liệu báo cáo từ CSDL: " + ex.getMessage(),
                                "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        }.execute();
    }

    // Hiển thị báo cáo hộp thoại
    private void moNhaThuocHopThoaiBaoCao(String title, JPanel pnlNhaThuocKhoNhaThuocNoiDung3) {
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
    private void xuatNhaThuocDanhSachPhieu(){
        if(GraphicsEnvironment.isHeadless())return;
        JFileChooser fchNhaThuocKhoNhaThuocBoChon=new JFileChooser();fchNhaThuocKhoNhaThuocBoChon.setSelectedFile(new java.io.File("phieu-kho.csv"));
        if(fchNhaThuocKhoNhaThuocBoChon.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        try(var boGhi=java.nio.file.Files.newBufferedWriter(fchNhaThuocKhoNhaThuocBoChon.getSelectedFile().toPath(),java.nio.charset.StandardCharsets.UTF_8)){
            boGhi.write('\ufeff');var tblNhaThuocKhoNhaThuocBang2=cmpNhaThuocKhoNhaThuocBang.getTable();
            for(int dong=-1;dong<tblNhaThuocKhoNhaThuocBang2.getRowCount();dong++){for(int col=0;col<tblNhaThuocKhoNhaThuocBang2.getColumnCount();col++){if(col>0)boGhi.write(',');String giaTri=Objects.toString(dong<0?tblNhaThuocKhoNhaThuocBang2.getColumnModel().getColumn(col).getHeaderValue():tblNhaThuocKhoNhaThuocBang2.getValueAt(dong,col),"");if(giaTri.startsWith("=")||giaTri.startsWith("+")||giaTri.startsWith("-")||giaTri.startsWith("@"))giaTri="'"+giaTri;boGhi.write("\""+giaTri.replace("\"","\"\"")+"\"");}boGhi.newLine();}
        }catch(java.io.IOException ex){JOptionPane.showMessageDialog(this,"Không thể xuất dữ liệu phiếu kho.");}
    }

    // Mở xuất lẻ issue
    private void moNhaThuocXuatLe() {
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
    private void moNhaThuocDanhMucVatTu() {
        if (GraphicsEnvironment.isHeadless()) return;
        new vn.clinicmanagement.desktop.modules.system.dialogs.HeThongDanhSachVatTuHopThoai(
                SwingUtilities.getWindowAncestor(this)).setVisible(true);
    }

    /** Mở cửa sổ nhập kho từ menu Tạo Phiếu. */
    private void moNhaThuocNhapHangNhaCungCap() {
        if (GraphicsEnvironment.isHeadless()) return;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        String tieuDeHopThoai = "Nhập Từ Nhà Cung Cấp";
        NhapThuocTuNhaCungCapBieuMau cmpNhaThuocKhoNhaThuocBieuMau2 = new NhapThuocTuNhaCungCapBieuMau(
                cacDichVuThanhVien.supplierReceipt(), cmpNhaThuocKhoNhaThuocCay.getWarehouseId(), this::refreshData, "NHẬP TỪ NHÀ CUNG CẤP");
        cmpNhaThuocKhoNhaThuocBieuMau2.setOnSupplierMenuListener(action -> {
            if ("Danh Sách Thuốc".equals(action)) {
                moNhaThuocDanhSachTheoLoai(vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.DanhSach.THUOC_TRONG_KHO);
            } else if ("Danh Sách Vật Tư".equals(action)) {
                moNhaThuocDanhMucVatTu();
            } else if ("Danh Sách Nhà Cung Cấp".equals(action)) {
                cmpNhaThuocKhoNhaThuocBieuMau2.moNhaThuocNhapHangDanhMucNhaCungCap();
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
            cmpNhaThuocKhoNhaThuocBang.taiNhaThuocDanhSachPhieu();
        }
    }
}
