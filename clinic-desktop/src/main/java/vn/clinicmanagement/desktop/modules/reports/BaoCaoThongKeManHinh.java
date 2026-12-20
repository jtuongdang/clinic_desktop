package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.application.reports.handler.ThongKeMoRongHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.get.*;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.reports.components.*;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** Full-tab statistics viewer, consistent with the pharmacy and report ticket registers. */
public class BaoCaoThongKeManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Báo Cáo Thống Kê";
    public static final String[] CAC_COT={"STT","Chỉ Tiêu / Hạng Mục","Đơn Vị Tính","Kỳ Trước","Kỳ Này","Tăng/Giảm (%)","Ghi Chú"};
    private static final DateTimeFormatter NGAY_BO_DINH_DANG=DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private final BaoCaoCompositionRoot.Services cacDichVuThanhVien;
    private final Supplier<PhanQuyenNguCanh> phanQuyenThanhVien;
    private final boolean daKetNoiNguon;
    private final BaoCaoThongKeBoCuc giaoDien;
    private final DefaultTableModel moHinhBang=new DefaultTableModel(CAC_COT,0){@Override public boolean isCellEditable(int row,int col){return false;}};
    private final TableRowSorter<DefaultTableModel> boSapXepThanhVien=new TableRowSorter<>(moHinhBang);
    private SwingWorker<List<Object[]>,Void> tacVuNenThanhVien;
    private long theHeThanhVien;
    private PhanQuyenNguCanh daTaiTheo;
    private Runnable dangKyBoMo;
    private boolean dangCapNhat;
    public BaoCaoThongKeManHinh(){this(BaoCaoCompositionRoot.createDefault(),KhamBenhPhienNguCanh::current,false);}
    // Tạo live
    public static BaoCaoThongKeManHinh createLive(){return new BaoCaoThongKeManHinh(BaoCaoCompositionRoot.createLive(),KhamBenhPhienNguCanh::current,true);}
    public BaoCaoThongKeManHinh(BaoCaoCompositionRoot.Services services){this(services,KhamBenhPhienNguCanh::current,true);}
    public BaoCaoThongKeManHinh(BaoCaoCompositionRoot.Services services,Supplier<PhanQuyenNguCanh> authorization){this(services,authorization,true);}
    private BaoCaoThongKeManHinh(BaoCaoCompositionRoot.Services services,Supplier<PhanQuyenNguCanh> authorization,boolean connected){
        super("report-mgmt", TIEU_DE,"📊");this.cacDichVuThanhVien=Objects.requireNonNull(services);this.phanQuyenThanhVien=Objects.requireNonNull(authorization);this.daKetNoiNguon=connected;giaoDien=new BaoCaoThongKeBoCuc(this,moHinhBang);giaoDien.setExtendedReportsEnabled(connected&&services.getExtendedStatisticsSource()!=null);giaoDien.tblBaoCaoThongKe.setRowSorter(boSapXepThanhVien);bindActions();if(!connected)showMessage("Chưa kết nối nguồn thống kê tổng hợp. Chọn Danh Sách để xem phiếu.",false);
    }
    public BaoCaoThongKeManHinh(PhienVongDoiDichVu session){this(BaoCaoCompositionRoot.create(session),()->session.currentAuthorizationContext().orElse(null),false);}
    // Gắn kết các thao tác
    @Override public void doLayout(){if(giaoDien!=null)giaoDien.resize(this);super.doLayout();}
    private void bindActions(){
        giaoDien.cmpBaoCaoThongKeLoai.addActionListener(e->{giaoDien.select(giaoDien.cmpBaoCaoThongKeLoai.getSelectedIndex());loadBaoCaoThongKeTheoDieuKien();});giaoDien.setOnSelected(index->{if(giaoDien.cmpBaoCaoThongKeLoai.getSelectedIndex()==index)loadBaoCaoThongKeTheoDieuKien();else giaoDien.cmpBaoCaoThongKeLoai.setSelectedIndex(index);});
        giaoDien.btnBaoCaoThongKeXemBaoCao.addActionListener(e->loadBaoCaoThongKeTheoDieuKien());giaoDien.btnBaoCaoThongKeLamMoi.addActionListener(e->loadBaoCaoThongKeTheoDieuKien());giaoDien.btnBaoCaoThongKeXuatDuLieu.addActionListener(e->issueBaoCaoThongKeRaTep());giaoDien.btnBaoCaoThongKeInBaoCao.addActionListener(e->printBaoCaoThongKe());giaoDien.btnBaoCaoThongKeDanhSach.setEnabled(false);giaoDien.btnBaoCaoThongKeDanhSach.addActionListener(e->{if(dangKyBoMo!=null)dangKyBoMo.run();});
        for(JTextField txtBaoCaoThongKeTruong:List.of(giaoDien.txtBaoCaoThongKeTuNgay,giaoDien.txtBaoCaoThongKeDenNgay))txtBaoCaoThongKeTruong.addActionListener(e->loadBaoCaoThongKeTheoDieuKien());
        giaoDien.cmpBaoCaoThongKeKy.addActionListener(e->{if(dangCapNhat||giaoDien.cmpBaoCaoThongKeKy.getSelectedIndex()==3)return;LocalDate homNay=LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));LocalDate tu=switch(giaoDien.cmpBaoCaoThongKeKy.getSelectedIndex()){case 0->homNay.withDayOfMonth(1);case 1->homNay.minusDays(6);default->homNay.minusDays(29);};dangCapNhat=true;giaoDien.txtBaoCaoThongKeTuNgay.setText(tu.format(NGAY_BO_DINH_DANG));giaoDien.txtBaoCaoThongKeDenNgay.setText(homNay.format(NGAY_BO_DINH_DANG));dangCapNhat=false;loadBaoCaoThongKeTheoDieuKien();});
        DocumentListener cacNgay=new DocumentListener(){public void insertUpdate(DocumentEvent e){changed();}public void removeUpdate(DocumentEvent e){changed();}public void changedUpdate(DocumentEvent e){changed();}private void changed(){if(!dangCapNhat)giaoDien.cmpBaoCaoThongKeKy.setSelectedIndex(3);}};
        giaoDien.txtBaoCaoThongKeTuNgay.getDocument().addDocumentListener(cacNgay);giaoDien.txtBaoCaoThongKeDenNgay.getDocument().addDocumentListener(cacNgay);
        giaoDien.txtBaoCaoThongKeTuKhoa.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){locBaoCaoThongKeTheoTuKhoa();}public void removeUpdate(DocumentEvent e){locBaoCaoThongKeTheoTuKhoa();}public void changedUpdate(DocumentEvent e){locBaoCaoThongKeTheoTuKhoa();}});
        JPopupMenu pumBaoCaoThongKeTrinhDon=new JPopupMenu();JMenuItem mniBaoCaoThongKeQuanLyPhieuBaoCao=new JMenuItem("Quản lý phiếu báo cáo");mniBaoCaoThongKeQuanLyPhieuBaoCao.addActionListener(e->{if(dangKyBoMo!=null)dangKyBoMo.run();});pumBaoCaoThongKeTrinhDon.add(mniBaoCaoThongKeQuanLyPhieuBaoCao);JMenuItem mniBaoCaoThongKeLamMoiSoLieu=new JMenuItem("Làm mới số liệu");mniBaoCaoThongKeLamMoiSoLieu.addActionListener(e->loadBaoCaoThongKeTheoDieuKien());pumBaoCaoThongKeTrinhDon.add(mniBaoCaoThongKeLamMoiSoLieu);giaoDien.btnBaoCaoThongKeTrinhDon.addActionListener(e->{mniBaoCaoThongKeQuanLyPhieuBaoCao.setEnabled(dangKyBoMo!=null);pumBaoCaoThongKeTrinhDon.show(giaoDien.btnBaoCaoThongKeTrinhDon,0,giaoDien.btnBaoCaoThongKeTrinhDon.getHeight());});
        boolean moRongSanSang=daKetNoiNguon&&cacDichVuThanhVien.getExtendedStatisticsSource()!=null;
        JPopupMenu pumBaoCaoThongKeBaoCao=new JPopupMenu();for(int i=0;i<BaoCaoThongKeBoCuc.CAC_BAO_CAO.length;i++){int chiSo=i;JMenuItem mniBaoCaoThongKePhanTu=new JMenuItem(BaoCaoThongKeBoCuc.CAC_BAO_CAO[i]);boolean enabled=i<3||moRongSanSang;mniBaoCaoThongKePhanTu.setEnabled(enabled);if(!enabled)mniBaoCaoThongKePhanTu.setToolTipText("Chưa kết nối nguồn dữ liệu cho loại báo cáo này.");mniBaoCaoThongKePhanTu.addActionListener(e->giaoDien.cmpBaoCaoThongKeLoai.setSelectedIndex(chiSo));pumBaoCaoThongKeBaoCao.add(mniBaoCaoThongKePhanTu);}giaoDien.btnBaoCaoThongKeBaoCao.addActionListener(e->pumBaoCaoThongKeBaoCao.show(giaoDien.btnBaoCaoThongKeBaoCao,0,giaoDien.btnBaoCaoThongKeBaoCao.getHeight()));
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"),"searchReport");getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta F"),"searchReport");getActionMap().put("searchReport",new AbstractAction(){public void actionPerformed(ActionEvent e){giaoDien.txtBaoCaoThongKeTuKhoa.requestFocusInWindow();}});getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("F5"),"reloadReport");getActionMap().put("reloadReport",new AbstractAction(){public void actionPerformed(ActionEvent e){loadBaoCaoThongKeTheoDieuKien();}});setOutputEnabled(false);
    }
    // Lọc
    private void locBaoCaoThongKeTheoTuKhoa(){String vanBan=PhieuBaoCaoMoHinh.normalize(giaoDien.txtBaoCaoThongKeTuKhoa.getText());boSapXepThanhVien.setRowFilter(new RowFilter<>(){@Override public boolean include(Entry<? extends DefaultTableModel,? extends Integer> entry){for(int col=0;col<entry.getValueCount();col++)if(PhieuBaoCaoMoHinh.normalize(entry.getStringValue(col)).contains(vanBan))return true;return vanBan.isEmpty();}});giaoDien.updateSummary();setOutputEnabled(tacVuNenThanhVien==null&&moHinhBang.getRowCount()>0);}
    // Gán đăng ký khám opener
    public void setRegisterOpener(Runnable action){dangKyBoMo=action;giaoDien.btnBaoCaoThongKeDanhSach.setEnabled(action!=null);}
    // Thực thi báo cáo truy vấn
    public void loadBaoCaoThongKeTheoDieuKien(){
        cancelInFlightWorkers();daTaiTheo=null;moHinhBang.setRowCount(0);setOutputEnabled(false);giaoDien.updateSummary();int chiSo=giaoDien.cmpBaoCaoThongKeLoai.getSelectedIndex();
        if(chiSo>=3&&cacDichVuThanhVien.getExtendedStatisticsSource()==null){showMessage("Chưa kết nối nguồn dữ liệu cho báo cáo này. Chọn nhóm khác bên trái.",false);return;}
        if(!daKetNoiNguon){showMessage("Chưa kết nối nguồn thống kê tổng hợp. Chọn Danh Sách để xem phiếu.",false);return;}
        LocalDate tu,to;try{tu=LocalDate.parse(giaoDien.txtBaoCaoThongKeTuNgay.getText().strip(),NGAY_BO_DINH_DANG);to=LocalDate.parse(giaoDien.txtBaoCaoThongKeDenNgay.getText().strip(),NGAY_BO_DINH_DANG);if(to.isBefore(tu))throw new IllegalArgumentException();}catch(Exception ex){showMessage("Nhập ngày dd/MM/yyyy; đến ngày không được trước từ ngày.",true);return;}
        PhanQuyenNguCanh auth=phanQuyenThanhVien.get();if(auth==null||!auth.isValid()){showMessage("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.",true);return;}
        long yeuCau=++theHeThanhVien;giaoDien.btnBaoCaoThongKeXemBaoCao.setEnabled(false);giaoDien.btnBaoCaoThongKeLamMoi.setEnabled(false);showMessage("Đang tải báo cáo...",false);
        tacVuNenThanhVien=new SwingWorker<>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected List<Object[]> doInBackground(){List<Object[]> cacDong=new ArrayList<>();switch(chiSo){
                case 0->{var ketQua=cacDichVuThanhVien.getVisitStatisticsHandler().handle(new GetLuotKhamThongKeQuery(auth,tu,to));var dto=require(ketQua);int n=1;if(dto!=null)for(var phanTu:dto.getItems())cacDong.add(phanTu.toTableRow(n++));}
                case 1->{var ketQua=cacDichVuThanhVien.getRevenueReportHandler().handle(new GetDoanhThuBaoCaoQuery(auth,tu,to));var dto=require(ketQua);int n=1;if(dto!=null)for(var phanTu:dto.getItems())cacDong.add(phanTu.toTableRow(n++));}
                case 2->{var truyVan=new GetKhoBaoCaoQuery(auth.maVaiTro(),tu,to,null,GetKhoBaoCaoQuery.SO_NGAY_MAC_DINH_HAN_DUNG_CANH_BAO,auth,null);var dto=require(cacDichVuThanhVien.getInventoryReportHandler().handle(truyVan));int n=1;if(dto!=null)for(var phanTu:dto.getItems())cacDong.add(phanTu.toTableRow(n++));}
                case 3->cacDong.addAll(vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThongKeMoRongHandler(cacDichVuThanhVien.getExtendedStatisticsSource())).getThongKeChanDoanIcd10(tu,to,auth.idCoSo(),auth.idKhoa()));
                case 4->cacDong.addAll(vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThongKeMoRongHandler(cacDichVuThanhVien.getExtendedStatisticsSource())).getThongKeNangSuatBacSi(tu,to,auth.idCoSo(),auth.idKhoa()));
                default->throw new IllegalArgumentException("Loại báo cáo không hợp lệ.");}return cacDong;}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){if(isCancelled()||yeuCau!=theHeThanhVien)return;tacVuNenThanhVien=null;giaoDien.btnBaoCaoThongKeXemBaoCao.setEnabled(true);giaoDien.btnBaoCaoThongKeLamMoi.setEnabled(true);if(!auth.equals(phanQuyenThanhVien.get())){showMessage("Phiên làm việc đã thay đổi.",true);return;}try{List<Object[]> cacDong=get();daTaiTheo=auth;for(Object[] dong:cacDong)moHinhBang.addRow(dong);locBaoCaoThongKeTheoTuKhoa();showMessage(cacDong.isEmpty()?"Không có số liệu trong kỳ đã chọn.":"Đã tải "+cacDong.size()+" chỉ tiêu. Có thể lọc, in hoặc xuất dữ liệu.",false);}catch(Exception ex){moHinhBang.setRowCount(0);giaoDien.updateSummary();Throwable nguyenNhan=ex instanceof java.util.concurrent.ExecutionException?ex.getCause():ex;showMessage(nguyenNhan instanceof IllegalStateException?nguyenNhan.getMessage():"Không tải được báo cáo. Bấm Làm Mới để thử lại.",true);setOutputEnabled(false);}}
        };tacVuNenThanhVien.execute();
    }
    private static <T>T require(KetQua<T> result){if(result==null)throw new IllegalStateException("Không nhận được dữ liệu báo cáo.");if(result.isFailure())throw new IllegalStateException(result.getError().map(e->e.thongDiep()).orElse("Không tải được báo cáo."));return result.getValue().orElse(null);}
    // Hiển thị thông báo
    private void showMessage(String text,boolean error){giaoDien.lblBaoCaoThongKeChonNhomBaoCaoKhoang.setText(text);giaoDien.lblBaoCaoThongKeChonNhomBaoCaoKhoang.setForeground(error?new Color(175,30,20):new Color(35,70,110));}
    // Kiểm tra có được phép use báo cáo dữ liệu
    private boolean canUseReportData() {
        return daTaiTheo != null && daTaiTheo.equals(phanQuyenThanhVien.get()) && giaoDien.tblBaoCaoThongKe.getRowCount() > 0;
    }

    // Gán output cho phép thao tác
    private void setOutputEnabled(boolean value) {
        boolean enabled = value && canUseReportData();
        giaoDien.btnBaoCaoThongKeXuatDuLieu.setEnabled(enabled);
        giaoDien.btnBaoCaoThongKeInBaoCao.setEnabled(enabled);
    }
    // Xuất báo cáo
    public void issueBaoCaoThongKeRaTep(){
        if(!isShowing()||GraphicsEnvironment.isHeadless()||!canUseReportData())return;JFileChooser fchBaoCaoThongKeBoChon=new JFileChooser();fchBaoCaoThongKeBoChon.setDialogTitle("Xuất báo cáo ra CSV");fchBaoCaoThongKeBoChon.setSelectedFile(new java.io.File("BaoCao_"+LocalDate.now()+".csv"));if(fchBaoCaoThongKeBoChon.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;java.io.File daChon=fchBaoCaoThongKeBoChon.getSelectedFile();java.io.File dich=daChon.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".csv")?daChon:new java.io.File(daChon+".csv");if(dich.exists()&&JOptionPane.showConfirmDialog(this,"Thay thế tệp CSV đã tồn tại?","Xuất dữ liệu",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        if (!canUseReportData()) return;
        var anhChup = DanhSachBaoCaoManHinh.captureVisibleCsv(giaoDien.tblBaoCaoThongKe);
        vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen.load(() -> {
            anhChup.write(dich.toPath());
            return anhChup.rows().size();
        }, count -> showMessage("Đã xuất " + count + " chỉ tiêu: " + dich, false),
                error -> showMessage("Không lưu được CSV. Kiểm tra đường dẫn và thử lại.", true));
    }

    // Xuất báo cáo đến file CSV
    public void exportReportToCsv(java.io.File destination) throws java.io.IOException {
        if (destination == null) throw new IllegalArgumentException("Cần chọn tệp xuất báo cáo.");
        DanhSachBaoCaoManHinh.captureVisibleCsv(giaoDien.tblBaoCaoThongKe).write(destination.toPath());
    }

    /** Reuses the report controls and table inside the catalog; no second sidebar or app tab. */
    public JPanel createInlinePreview(Runnable close){
        JPanel pnlBaoCaoThongKeInline=new JPanel(new BorderLayout());pnlBaoCaoThongKeInline.setBackground(Color.WHITE);
        JPanel pnlBaoCaoThongKeTren=new JPanel(new BorderLayout());pnlBaoCaoThongKeTren.setBackground(new Color(246,248,252));
        JPanel pnlBaoCaoThongKeTruong=new JPanel(new FlowLayout(FlowLayout.LEFT,6,4));pnlBaoCaoThongKeTruong.setOpaque(false);
        for(JComponent cmpBaoCaoThongKeThanhPhan:new JComponent[]{giaoDien.cmpBaoCaoThongKeLoai,giaoDien.txtBaoCaoThongKeTuNgay,giaoDien.txtBaoCaoThongKeDenNgay,giaoDien.btnBaoCaoThongKeXemBaoCao,giaoDien.btnBaoCaoThongKeXuatDuLieu,giaoDien.btnBaoCaoThongKeInBaoCao}){
            if(cmpBaoCaoThongKeThanhPhan.getParent()!=null)cmpBaoCaoThongKeThanhPhan.getParent().remove(cmpBaoCaoThongKeThanhPhan);
            if(cmpBaoCaoThongKeThanhPhan instanceof JButton btnBaoCaoThongKeThaoTac){btnBaoCaoThongKeThaoTac.setHorizontalTextPosition(SwingConstants.RIGHT);btnBaoCaoThongKeThaoTac.setVerticalTextPosition(SwingConstants.CENTER);btnBaoCaoThongKeThaoTac.setIcon(null);btnBaoCaoThongKeThaoTac.setPreferredSize(new Dimension(btnBaoCaoThongKeThaoTac==giaoDien.btnBaoCaoThongKeXemBaoCao?116:104,26));}
        }
        giaoDien.cmpBaoCaoThongKeLoai.setPreferredSize(new Dimension(185,26));giaoDien.txtBaoCaoThongKeTuNgay.setPreferredSize(new Dimension(96,26));giaoDien.txtBaoCaoThongKeDenNgay.setPreferredSize(new Dimension(96,26));
        pnlBaoCaoThongKeTruong.add(giaoDien.cmpBaoCaoThongKeLoai);pnlBaoCaoThongKeTruong.add(new JLabel("Từ:"));pnlBaoCaoThongKeTruong.add(giaoDien.txtBaoCaoThongKeTuNgay);pnlBaoCaoThongKeTruong.add(new JLabel("Đến:"));pnlBaoCaoThongKeTruong.add(giaoDien.txtBaoCaoThongKeDenNgay);pnlBaoCaoThongKeTruong.add(giaoDien.btnBaoCaoThongKeXemBaoCao);pnlBaoCaoThongKeTruong.add(giaoDien.btnBaoCaoThongKeXuatDuLieu);pnlBaoCaoThongKeTruong.add(giaoDien.btnBaoCaoThongKeInBaoCao);
        JButton btnBaoCaoThongKeThuGonDuLieu=new JButton("Thu gọn dữ liệu");btnBaoCaoThongKeThuGonDuLieu.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.THAN);btnBaoCaoThongKeThuGonDuLieu.addActionListener(e->close.run());
        JPanel pnlBaoCaoThongKeTieuDe=new JPanel(new BorderLayout());pnlBaoCaoThongKeTieuDe.setOpaque(false);JLabel lblBaoCaoThongKeBaoCaoThongKe=new JLabel("Báo cáo thống kê");lblBaoCaoThongKeBaoCaoThongKe.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.THAN_DAM);pnlBaoCaoThongKeTieuDe.add(lblBaoCaoThongKeBaoCaoThongKe);pnlBaoCaoThongKeTieuDe.add(btnBaoCaoThongKeThuGonDuLieu,BorderLayout.EAST);pnlBaoCaoThongKeTren.add(pnlBaoCaoThongKeTieuDe,BorderLayout.NORTH);pnlBaoCaoThongKeTren.add(pnlBaoCaoThongKeTruong);pnlBaoCaoThongKeInline.add(pnlBaoCaoThongKeTren,BorderLayout.NORTH);pnlBaoCaoThongKeInline.add(giaoDien.pnlBaoCaoThongKeNoiDung);
        JPanel pnlBaoCaoThongKeChanTrang=new JPanel(new BorderLayout());pnlBaoCaoThongKeChanTrang.add(giaoDien.lblBaoCaoThongKeChonNhomBaoCaoKhoang);pnlBaoCaoThongKeChanTrang.add(giaoDien.lblBaoCaoThongKe0ChiTieu,BorderLayout.EAST);pnlBaoCaoThongKeChanTrang.setPreferredSize(new Dimension(0,24));pnlBaoCaoThongKeInline.add(pnlBaoCaoThongKeChanTrang,BorderLayout.SOUTH);return pnlBaoCaoThongKeInline;
    }
    // In báo cáo
    public void printBaoCaoThongKe(){if(!isShowing()||GraphicsEnvironment.isHeadless()||!canUseReportData())return;try{giaoDien.tblBaoCaoThongKe.print(JTable.PrintMode.FIT_WIDTH,new java.text.MessageFormat(Objects.toString(giaoDien.cmpBaoCaoThongKeLoai.getSelectedItem(),"Báo cáo thống kê")),new java.text.MessageFormat("Trang {0}"));}catch(Exception ex){showMessage("Không in được báo cáo.",true);}}
    // Hủy trong flight workers
    private void cancelInFlightWorkers(){theHeThanhVien++;if(tacVuNenThanhVien!=null){tacVuNenThanhVien.cancel(true);tacVuNenThanhVien=null;}if(giaoDien!=null){giaoDien.btnBaoCaoThongKeXemBaoCao.setEnabled(true);giaoDien.btnBaoCaoThongKeLamMoi.setEnabled(true);}}
    // Lấy cbo báo cáo loại
    public JComboBox<String> getCboReportType(){return giaoDien.cmpBaoCaoThongKeLoai;}public JTextField getTxtFromDate(){return giaoDien.txtBaoCaoThongKeTuNgay;}public JTextField getTxtToDate(){return giaoDien.txtBaoCaoThongKeDenNgay;}public JButton getBtnView(){return giaoDien.btnBaoCaoThongKeXemBaoCao;}public JButton getBtnExport(){return giaoDien.btnBaoCaoThongKeXuatDuLieu;}public JButton getBtnPrint(){return giaoDien.btnBaoCaoThongKeInBaoCao;}public JTable getReportTable(){return giaoDien.tblBaoCaoThongKe;}public DefaultTableModel getTableModel(){return moHinhBang;}public BaoCaoCompositionRoot.Services getServices(){return cacDichVuThanhVien;}public BaoCaoThongKeBoCuc getReportUi(){return giaoDien;}public boolean isLoading(){return tacVuNenThanhVien!=null;}
    @Override public void onShow(){refreshData();}@Override public void onHide(){cancelInFlightWorkers();}public void onClose(){cancelInFlightWorkers();}@Override public void refreshData(){loadBaoCaoThongKeTheoDieuKien();}
}
