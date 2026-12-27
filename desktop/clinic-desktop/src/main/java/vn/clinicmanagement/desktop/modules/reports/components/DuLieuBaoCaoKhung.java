package vn.clinicmanagement.desktop.modules.reports.components;

import vn.clinicmanagement.application.reports.handler.DuLieuPhieuBaoCaoHandler;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.reports.DanhSachBaoCaoManHinh;
import vn.clinicmanagement.application.reports.print.BaoCaoMau;
import vn.clinicmanagement.application.reports.print.BaoCaoPhieuTaiChinhDichVu;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.modules.print.thungan.thanhtoan.PhieuTaiChinhInHopThoai;

import java.util.function.BooleanSupplier;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.*;
import java.util.function.Supplier;
import static vn.clinicmanagement.desktop.modules.reports.components.PhieuBaoCaoMoHinh.*;

/** Inline data preview with direct link to print slip dialogs on double-click or button click. */
public final class DuLieuBaoCaoKhung extends JPanel {
    private static final DateTimeFormatter NGAY_THANH_VIEN=DateTimeFormatter.ofPattern("dd/MM/uuuu"),THOI_GIAN=DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private final IPhieuBaoCaoRepository nguonThanhVien;
    private final BaoCaoPhieuTaiChinhDichVu taiChinhCacBaoCao;
    private final Supplier<PhanQuyenNguCanh> phanQuyenThanhVien;
    private final JLabel lblBaoCaoDuLieuBaoCaoTieuDe=new JLabel(),lblBaoCaoDuLieuBaoCaoTrangThaiVien2=new JLabel(),lblBaoCaoDuLieuBaoCao0Dong=new JLabel("0 dòng");
    private final JTextField txtBaoCaoDuLieuBaoCaoTuNgay=new JTextField(),txtBaoCaoDuLieuBaoCaoDenNgay=new JTextField(),txtBaoCaoDuLieuBaoCaoTuKhoa=new JTextField();
    private final JButton btnBaoCaoDuLieuBaoCaoXemDuLieu=new JButton("Xem dữ liệu"),btnBaoCaoDuLieuBaoCaoXemPhieuIn=new JButton("Xem Phiếu In"),btnBaoCaoDuLieuBaoCaoXuatCSV=new JButton("Xuất CSV"),btnBaoCaoDuLieuBaoCaoInDanhSach=new JButton("In danh sách"),btnBaoCaoDuLieuBaoCaoThuGonDuLieu=new JButton("Thu gọn dữ liệu");
    private final DataModel moHinhThanhVien=new DataModel();
    private final JTable tblBaoCaoDuLieuBaoCao;
    private final TableRowSorter<DataModel> boSapXepThanhVien=new TableRowSorter<>(moHinhThanhVien);
    private BaoCaoMau baoCaoThanhVien;
    private SwingWorker<List<Phieu>,Void> tacVuNenThanhVien;
    private SwingWorker<Void,Void> dauRaPhanQuyen;
    private SwingWorker<PhieuTaiChinhIn,Void> taiChinhXemTruoc;
    private long theHeThanhVien;
    private boolean daTaiThanhVien;
    private PhanQuyenNguCanh daTaiTheo;
    private TruyVan phamViDaTai;

    public DuLieuBaoCaoKhung(IPhieuBaoCaoRepository source,
                                      BaoCaoPhieuTaiChinhDichVu financialReports,
                                      Supplier<PhanQuyenNguCanh> authorization,Runnable collapse){
        super(new BorderLayout());this.nguonThanhVien=Objects.requireNonNull(source);this.phanQuyenThanhVien=Objects.requireNonNull(authorization);
        this.taiChinhCacBaoCao=Objects.requireNonNull(financialReports);setName("reports.inline-data");setBackground(Color.WHITE);
        LocalDate homNay=LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));txtBaoCaoDuLieuBaoCaoTuNgay.setText(homNay.minusDays(30).format(NGAY_THANH_VIEN));txtBaoCaoDuLieuBaoCaoDenNgay.setText(homNay.format(NGAY_THANH_VIEN));
        JPanel pnlBaoCaoDuLieuBaoCaoTieuDe=new JPanel(new BorderLayout(8,0));pnlBaoCaoDuLieuBaoCaoTieuDe.setBackground(new Color(246,248,252));pnlBaoCaoDuLieuBaoCaoTieuDe.setBorder(new EmptyBorder(4,8,4,8));lblBaoCaoDuLieuBaoCaoTieuDe.setFont(UngDungPhongChu.THAN_DAM);lblBaoCaoDuLieuBaoCaoTieuDe.setForeground(new Color(35,70,110));pnlBaoCaoDuLieuBaoCaoTieuDe.add(lblBaoCaoDuLieuBaoCaoTieuDe);btnBaoCaoDuLieuBaoCaoThuGonDuLieu.setFont(UngDungPhongChu.THAN);btnBaoCaoDuLieuBaoCaoThuGonDuLieu.addActionListener(e->collapse.run());pnlBaoCaoDuLieuBaoCaoTieuDe.add(btnBaoCaoDuLieuBaoCaoThuGonDuLieu,BorderLayout.EAST);
        JPanel pnlBaoCaoDuLieuBaoCaoDieuKhien=new JPanel(new FlowLayout(FlowLayout.LEFT,6,4));pnlBaoCaoDuLieuBaoCaoDieuKhien.setBackground(new Color(246,248,252));
        for(JTextField txtBaoCaoDuLieuBaoCaoTruong:List.of(txtBaoCaoDuLieuBaoCaoTuNgay,txtBaoCaoDuLieuBaoCaoDenNgay)){txtBaoCaoDuLieuBaoCaoTruong.setFont(UngDungPhongChu.THAN);txtBaoCaoDuLieuBaoCaoTruong.setPreferredSize(new Dimension(104,24));txtBaoCaoDuLieuBaoCaoTruong.setBorder(new CompoundBorder(new LineBorder(new Color(165,180,196)),new EmptyBorder(1,4,1,4)));txtBaoCaoDuLieuBaoCaoTruong.addActionListener(e->loadLaiBaoCaoDuLieuTheoKhoangNgay());txtBaoCaoDuLieuBaoCaoTruong.setToolTipText("Ngày theo định dạng dd/MM/yyyy.");}
        JLabel lblBaoCaoDuLieuBaoCaoTuNgay=new JLabel("Từ ngày:"),lblBaoCaoDuLieuBaoCaoDenNgay=new JLabel("Đến ngày:");lblBaoCaoDuLieuBaoCaoTuNgay.setFont(UngDungPhongChu.THAN);lblBaoCaoDuLieuBaoCaoDenNgay.setFont(UngDungPhongChu.THAN);pnlBaoCaoDuLieuBaoCaoDieuKhien.add(lblBaoCaoDuLieuBaoCaoTuNgay);pnlBaoCaoDuLieuBaoCaoDieuKhien.add(txtBaoCaoDuLieuBaoCaoTuNgay);pnlBaoCaoDuLieuBaoCaoDieuKhien.add(lblBaoCaoDuLieuBaoCaoDenNgay);pnlBaoCaoDuLieuBaoCaoDieuKhien.add(txtBaoCaoDuLieuBaoCaoDenNgay);
        btnBaoCaoDuLieuBaoCaoXemPhieuIn.setForeground(new Color(0,95,185));
        btnBaoCaoDuLieuBaoCaoXemPhieuIn.setToolTipText("Mở mẫu phiếu in xem trước của dòng đang chọn (hoặc nhấp đúp dòng).");
        for(JButton btnBaoCaoDuLieuBaoCaoThaoTac:List.of(btnBaoCaoDuLieuBaoCaoXemDuLieu,btnBaoCaoDuLieuBaoCaoXemPhieuIn,btnBaoCaoDuLieuBaoCaoXuatCSV,btnBaoCaoDuLieuBaoCaoInDanhSach)){btnBaoCaoDuLieuBaoCaoThaoTac.setFont(UngDungPhongChu.THAN_DAM);btnBaoCaoDuLieuBaoCaoThaoTac.setMargin(new Insets(2,8,2,8));pnlBaoCaoDuLieuBaoCaoDieuKhien.add(btnBaoCaoDuLieuBaoCaoThaoTac);}
        btnBaoCaoDuLieuBaoCaoXemDuLieu.addActionListener(e->loadLaiBaoCaoDuLieuTheoKhoangNgay());btnBaoCaoDuLieuBaoCaoXemPhieuIn.addActionListener(e->openPhieuBaoCaoDangChon());btnBaoCaoDuLieuBaoCaoXuatCSV.addActionListener(e->issueBaoCaoDuLieuRaCsv());btnBaoCaoDuLieuBaoCaoInDanhSach.addActionListener(e->printDanhSachBaoCaoDuLieu());
        txtBaoCaoDuLieuBaoCaoTuKhoa.setFont(UngDungPhongChu.THAN);txtBaoCaoDuLieuBaoCaoTuKhoa.setBackground(new Color(255,255,204));txtBaoCaoDuLieuBaoCaoTuKhoa.setBorder(new EmptyBorder(0,9,0,5));txtBaoCaoDuLieuBaoCaoTuKhoa.setPreferredSize(new Dimension(0,26));txtBaoCaoDuLieuBaoCaoTuKhoa.putClientProperty("JTextField.placeholderText","Tìm trong dữ liệu (Ctrl+F)");txtBaoCaoDuLieuBaoCaoTuKhoa.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){locBaoCaoDuLieuTheoTuKhoa();}public void removeUpdate(DocumentEvent e){locBaoCaoDuLieuTheoTuKhoa();}public void changedUpdate(DocumentEvent e){locBaoCaoDuLieuTheoTuKhoa();}});
        JPanel pnlBaoCaoDuLieuBaoCaoTren=new JPanel(new BorderLayout());pnlBaoCaoDuLieuBaoCaoTren.add(pnlBaoCaoDuLieuBaoCaoTieuDe,BorderLayout.NORTH);pnlBaoCaoDuLieuBaoCaoTren.add(pnlBaoCaoDuLieuBaoCaoDieuKhien);pnlBaoCaoDuLieuBaoCaoTren.add(txtBaoCaoDuLieuBaoCaoTuKhoa,BorderLayout.SOUTH);add(pnlBaoCaoDuLieuBaoCaoTren,BorderLayout.NORTH);
        tblBaoCaoDuLieuBaoCao=new JTable(moHinhThanhVien){@Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);graphics.setColor(new Color(221,227,234));int batDau=getRowCount()*getRowHeight();for(int y=batDau;y<getHeight();y+=getRowHeight())graphics.drawLine(0,y,getWidth(),y);int x=0;for(int c=0;c<getColumnCount();c++){x+=getColumnModel().getColumn(c).getWidth();graphics.drawLine(x,batDau,x,getHeight());}}};
        tblBaoCaoDuLieuBaoCao.setRowSorter(boSapXepThanhVien);tblBaoCaoDuLieuBaoCao.setFont(UngDungPhongChu.THAN);tblBaoCaoDuLieuBaoCao.setRowHeight(24);tblBaoCaoDuLieuBaoCao.setSelectionBackground(new Color(0,143,250));tblBaoCaoDuLieuBaoCao.setSelectionForeground(Color.WHITE);tblBaoCaoDuLieuBaoCao.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tblBaoCaoDuLieuBaoCao.setGridColor(new Color(221,227,234));tblBaoCaoDuLieuBaoCao.setShowGrid(true);tblBaoCaoDuLieuBaoCao.setFillsViewportHeight(true);tblBaoCaoDuLieuBaoCao.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);tblBaoCaoDuLieuBaoCao.getTableHeader().setReorderingAllowed(false);tblBaoCaoDuLieuBaoCao.getTableHeader().setPreferredSize(new Dimension(0,26));
        tblBaoCaoDuLieuBaoCao.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable tblBaoCaoDuLieuBaoCaoDanhSach,Object value,boolean selected,boolean focus,int r,int c){super.getTableCellRendererComponent(tblBaoCaoDuLieuBaoCaoDanhSach,value,selected,false,r,c);putClientProperty("html.disable",true);setFont(UngDungPhongChu.THAN);setBorder(new EmptyBorder(0,5,0,5));setBackground(selected?tblBaoCaoDuLieuBaoCaoDanhSach.getSelectionBackground():Color.WHITE);setForeground(selected?Color.WHITE:Color.BLACK);setToolTipText(Objects.toString(value,""));return this;}});
        tblBaoCaoDuLieuBaoCao.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable tblBaoCaoDuLieuBaoCaoDanhSach2,Object value,boolean s,boolean f,int r,int c){super.getTableCellRendererComponent(tblBaoCaoDuLieuBaoCaoDanhSach2,value,false,false,r,c);setFont(UngDungPhongChu.THAN_DAM);setHorizontalAlignment(SwingConstants.CENTER);setBackground(new Color(234,239,245));setBorder(new MatteBorder(0,0,1,1,new Color(221,227,234)));return this;}});
        tblBaoCaoDuLieuBaoCao.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())updateTrangThaiNutMoPhieuBaoCao();});
        tblBaoCaoDuLieuBaoCao.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(SwingUtilities.isLeftMouseButton(e)&&e.getClickCount()==2&&tblBaoCaoDuLieuBaoCao.getSelectedRow()>=0)openPhieuBaoCaoDangChon();}});
        JScrollPane scrBaoCaoDuLieuBaoCaoLuoi=new JScrollPane(tblBaoCaoDuLieuBaoCao);scrBaoCaoDuLieuBaoCaoLuoi.setColumnHeaderView(tblBaoCaoDuLieuBaoCao.getTableHeader());scrBaoCaoDuLieuBaoCaoLuoi.setBorder(null);add(scrBaoCaoDuLieuBaoCaoLuoi);
        JPanel pnlBaoCaoDuLieuBaoCaoDuoi=new JPanel(new BorderLayout(8,0));pnlBaoCaoDuLieuBaoCaoDuoi.setBackground(new Color(246,248,251));pnlBaoCaoDuLieuBaoCaoDuoi.setBorder(new EmptyBorder(2,8,2,8));pnlBaoCaoDuLieuBaoCaoDuoi.setPreferredSize(new Dimension(0,25));lblBaoCaoDuLieuBaoCaoTrangThaiVien2.setFont(UngDungPhongChu.NHO);lblBaoCaoDuLieuBaoCao0Dong.setFont(UngDungPhongChu.NHO);pnlBaoCaoDuLieuBaoCaoDuoi.add(lblBaoCaoDuLieuBaoCaoTrangThaiVien2);pnlBaoCaoDuLieuBaoCaoDuoi.add(lblBaoCaoDuLieuBaoCao0Dong,BorderLayout.EAST);add(pnlBaoCaoDuLieuBaoCaoDuoi,BorderLayout.SOUTH);
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"),"findData");getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta F"),"findData");getActionMap().put("findData",new AbstractAction(){public void actionPerformed(ActionEvent e){txtBaoCaoDuLieuBaoCaoTuKhoa.requestFocusInWindow();}});setOutputEnabled(false);
    }
    // Xử lý loại cho
    public static Optional<Loai> typeFor(BaoCaoMau report){String vanBan=normalize(report.ten()+" "+report.nhom());
        if(vanBan.contains("dat lich")||vanBan.contains("lich hen")||vanBan.contains("hen kham")||vanBan.contains("hen tai kham"))return Optional.of(Loai.LICH_HEN);
        if(vanBan.contains("don thuoc"))return Optional.of(Loai.DON_THUOC);
        if(vanBan.contains("chi dinh")||vanBan.contains("xet nghiem")||vanBan.contains("labo"))return Optional.of(Loai.CHI_DINH);
        if(vanBan.contains("hoan tra")||vanBan.contains("hoan tien")||vanBan.contains("hoan ung"))return Optional.of(Loai.PHIEU_HOAN_TRA);
        if(vanBan.contains("phieu thu tien")||vanBan.contains("tam ung")||vanBan.contains("nhat ky thu chi"))return Optional.of(Loai.PHIEU_THU);
        if(vanBan.contains("thanh toan vien phi")||vanBan.contains("hoa don")||vanBan.contains("mien giam"))return Optional.of(Loai.HOA_DON);
        if(vanBan.contains("luot kham")||vanBan.contains("benh an ngoai tru")||vanBan.contains("phieu kham")||vanBan.contains("so kham")||vanBan.contains("benh an kham"))return Optional.of(Loai.KHAM_BENH);
        return Optional.empty();
    }
    // Mở báo cáo
    public void openBaoCaoDuLieuTheoMau(BaoCaoMau report){this.baoCaoThanhVien=Objects.requireNonNull(report);lblBaoCaoDuLieuBaoCaoTieuDe.setText(report.ten()+(report.maBaoCao().isBlank()?"":" (ID: "+report.maBaoCao()+")"));lblBaoCaoDuLieuBaoCaoTieuDe.setToolTipText(lblBaoCaoDuLieuBaoCaoTieuDe.getText());txtBaoCaoDuLieuBaoCaoTuKhoa.setText("");loadLaiBaoCaoDuLieuTheoKhoangNgay();}
    // Tải lại dữ liệu mới nhất lên giao diện
    public void loadLaiBaoCaoDuLieuTheoKhoangNgay(){
        cancelLoading();daTaiThanhVien=false;daTaiTheo=null;phamViDaTai=null;setOutputEnabled(false);moHinhThanhVien.clear();if(baoCaoThanhVien==null)return;
        Optional<Loai> daXacDinh=typeFor(baoCaoThanhVien);if(daXacDinh.isEmpty()){message("Mẫu này chưa được kết nối nguồn dữ liệu.",false);return;}
        moHinhThanhVien.setType(daXacDinh.get());setColumnWidths();
        var nguoiThucHien = phanQuyenThanhVien.get();
        Loai loai = daXacDinh.get();
        boolean taiChinh = BaoCaoPhieuTaiChinhDichVu.hoTro(loai);
        btnBaoCaoDuLieuBaoCaoInDanhSach.setText(taiChinh ? "In danh sách" : "In dữ liệu");
        TruyVan truyVan;
        try {
            truyVan = DanhSachBaoCaoManHinh.parseRange("00:00 " + txtBaoCaoDuLieuBaoCaoTuNgay.getText(), "23:59 " + txtBaoCaoDuLieuBaoCaoDenNgay.getText(), nguoiThucHien, loai);
        } catch (IllegalArgumentException ex) {
            message(ex.getMessage(), true);
            return;
        }
        long yeuCau = ++theHeThanhVien;
        btnBaoCaoDuLieuBaoCaoXemDuLieu.setEnabled(false);
        message("Đang tải dữ liệu...", false);
        tacVuNenThanhVien = DocDuLieuNen.load(() -> taiChinh
                        ? taiChinhCacBaoCao.xem(nguoiThucHien, truyVan.tuNgay(), truyVan.denNgayKhongBaoGom(), loai)
                        : vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DuLieuPhieuBaoCaoHandler(nguonThanhVien)).loadDuLieuBaoCao(truyVan, loai),
                rows -> {
                    if (yeuCau != theHeThanhVien) return;
                    tacVuNenThanhVien = null;
                    btnBaoCaoDuLieuBaoCaoXemDuLieu.setEnabled(true);
                    if (!nguoiThucHien.equals(phanQuyenThanhVien.get())) {
                        message("Phiên làm việc đã thay đổi.", true);
                        return;
                    }
                    moHinhThanhVien.replace(rows);
                    daTaiTheo = nguoiThucHien;
                    phamViDaTai = truyVan;
                    daTaiThanhVien = true;
                    locBaoCaoDuLieuTheoTuKhoa();
                    if (tblBaoCaoDuLieuBaoCao.getRowCount() > 0) tblBaoCaoDuLieuBaoCao.setRowSelectionInterval(0, 0);
                    String vanBanDaTai = "Đã tải " + moHinhThanhVien.getRowCount() + " dòng.";
                    vanBanDaTai += " Chọn Xem Phiếu In để mở mẫu.";
                    message(rows.isEmpty() ? "Không có dữ liệu trong khoảng ngày đã chọn." : vanBanDaTai, false);
                }, error -> {
                    if (yeuCau != theHeThanhVien) return;
                    tacVuNenThanhVien = null;
                    btnBaoCaoDuLieuBaoCaoXemDuLieu.setEnabled(true);
                    setOutputEnabled(false);
                    message(error instanceof SecurityException ? error.getMessage()
                            : "Không tải được dữ liệu. Kiểm tra kết nối và bấm Xem dữ liệu để thử lại.", true);
                });
    }
    // Hủy đang tải
    public void cancelLoading() {
        theHeThanhVien++;
        if (tacVuNenThanhVien != null) tacVuNenThanhVien.cancel(true);
        if (dauRaPhanQuyen != null) dauRaPhanQuyen.cancel(true);
        if (taiChinhXemTruoc != null) taiChinhXemTruoc.cancel(true);
        tacVuNenThanhVien = null;
        dauRaPhanQuyen = null;
        taiChinhXemTruoc = null;
        btnBaoCaoDuLieuBaoCaoXemDuLieu.setEnabled(true);
        setOutputEnabled(canUseLoadedData());
    }
    // Lọc
    private void locBaoCaoDuLieuTheoTuKhoa(){String truyVan=normalize(txtBaoCaoDuLieuBaoCaoTuKhoa.getText());boSapXepThanhVien.setRowFilter(new RowFilter<>(){@Override public boolean include(Entry<? extends DataModel,? extends Integer> entry){for(int c=0;c<entry.getValueCount();c++)if(normalize(entry.getStringValue(c)).contains(truyVan))return true;return truyVan.isEmpty();}});lblBaoCaoDuLieuBaoCao0Dong.setText(tblBaoCaoDuLieuBaoCao.getRowCount()+" dòng");setOutputEnabled(canUseLoadedData()&&tacVuNenThanhVien==null);}
    // Gán output cho phép thao tác
    private void setOutputEnabled(boolean enabled){btnBaoCaoDuLieuBaoCaoXuatCSV.setEnabled(enabled&&dauRaPhanQuyen==null&&tblBaoCaoDuLieuBaoCao!=null&&tblBaoCaoDuLieuBaoCao.getRowCount()>0);btnBaoCaoDuLieuBaoCaoInDanhSach.setEnabled(enabled&&dauRaPhanQuyen==null&&tblBaoCaoDuLieuBaoCao!=null&&tblBaoCaoDuLieuBaoCao.getRowCount()>0);updateTrangThaiNutMoPhieuBaoCao();}
    // Kiểm tra có được phép use loaded dữ liệu
    private boolean canUseLoadedData() {
        return daTaiThanhVien && daTaiTheo != null && daTaiTheo.equals(phanQuyenThanhVien.get());
    }

    // Cập nhật mở phiếu trạng thái
    private void updateTrangThaiNutMoPhieuBaoCao() {
        Phieu phieu2 = selectedTicket();
        btnBaoCaoDuLieuBaoCaoXemPhieuIn.setEnabled(canUseLoadedData() && tacVuNenThanhVien == null && taiChinhXemTruoc == null && phieu2 != null);
        btnBaoCaoDuLieuBaoCaoXemPhieuIn.setToolTipText("Mở mẫu in của dòng đang chọn.");
    }
    // Xử lý đang chọn phiếu
    public Phieu selectedTicket(){int dongHienThi=tblBaoCaoDuLieuBaoCao==null?-1:tblBaoCaoDuLieuBaoCao.getSelectedRow();if(dongHienThi<0||dongHienThi>=tblBaoCaoDuLieuBaoCao.getRowCount())return null;int dongMoHinh=tblBaoCaoDuLieuBaoCao.convertRowIndexToModel(dongHienThi);return moHinhThanhVien.ticketAt(dongMoHinh);}
    // Mở đang chọn phiếu
    public void openPhieuBaoCaoDangChon() {
        Phieu phieu2 = selectedTicket();
        if (!canUseLoadedData() || phieu2 == null || taiChinhXemTruoc != null) return;
        long yeuCau = theHeThanhVien;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        BooleanSupplier vanHienTai = () -> yeuCau == theHeThanhVien && canUseLoadedData()
                && phieu2.equals(selectedTicket());
        if (BaoCaoPhieuTaiChinhDichVu.hoTro(phieu2.loai())) {
            openFinancialSlip(phieu2, chuSoHuu, vanHienTai);
        } else {
            BaoCaoPhieuInLienKet.openForTicket(chuSoHuu, phieu2, phamViDaTai, vanHienTai);
        }
    }

    // Mở financial phiếu
    private void openFinancialSlip(Phieu ticket, Window owner, BooleanSupplier stillCurrent) {
        PhanQuyenNguCanh nguoiThucHien = daTaiTheo;
        long yeuCau = theHeThanhVien;
        taiChinhXemTruoc = DocDuLieuNen.load(() -> taiChinhCacBaoCao.xemPhieu(nguoiThucHien, ticket.loai(), ticket.id()), data -> {
            if (yeuCau != theHeThanhVien) return;
            taiChinhXemTruoc = null;
            updateTrangThaiNutMoPhieuBaoCao();
            if (owner != null && owner.isShowing() && stillCurrent.getAsBoolean()) {
                new PhieuTaiChinhInHopThoai(owner, data,
                        () -> taiChinhCacBaoCao.prepareInPhieu(nguoiThucHien, ticket.loai(), ticket.id()), stillCurrent)
                        .setVisible(true);
            }
        }, error -> {
            if (yeuCau != theHeThanhVien) return;
            taiChinhXemTruoc = null;
            updateTrangThaiNutMoPhieuBaoCao();
            if (stillCurrent.getAsBoolean()) {
                message(error instanceof SecurityException || error instanceof NoSuchElementException
                        ? error.getMessage() : "Không tải được phiếu. Kiểm tra kết nối và thử lại.", true);
            }
        });
        updateTrangThaiNutMoPhieuBaoCao();
    }
    // Hiển thị thông báo
    private void message(String text,boolean error){lblBaoCaoDuLieuBaoCaoTrangThaiVien2.setText(text);lblBaoCaoDuLieuBaoCaoTrangThaiVien2.setToolTipText(text);lblBaoCaoDuLieuBaoCaoTrangThaiVien2.setForeground(error?new Color(175,30,20):new Color(35,70,110));lblBaoCaoDuLieuBaoCao0Dong.setText(tblBaoCaoDuLieuBaoCao.getRowCount()+" dòng");}
    // Gán cột widths
    private void setColumnWidths(){for(int i=0;i<tblBaoCaoDuLieuBaoCao.getColumnCount();i++){String ten=tblBaoCaoDuLieuBaoCao.getColumnName(i);int chieuRong=ten.equals("Họ tên")?180:ten.equals("Mã BN")?160:ten.contains("ngày")||ten.contains("Ngày")||ten.equals("Tiếp nhận")?145:ten.equals("SĐT")?120:ten.equals("Dịch vụ")||ten.equals("Ghi chú")||ten.equals("Lời dặn")||ten.equals("Kết luận")||ten.equals("Lý do")?230:130;tblBaoCaoDuLieuBaoCao.getColumnModel().getColumn(i).setPreferredWidth(chieuRong);}}
    // Ghi hiển thị file CSV
    public void writeVisibleCsv(Path path) throws java.io.IOException {
        if (!canUseLoadedData()) throw new IllegalStateException("Phiên làm việc đã thay đổi. Vui lòng tải lại dữ liệu.");
        if (BaoCaoPhieuTaiChinhDichVu.hoTro(moHinhThanhVien.loaiThanhVien)) taiChinhCacBaoCao.checkXuat(daTaiTheo);
        DanhSachBaoCaoManHinh.captureVisibleCsv(tblBaoCaoDuLieuBaoCao).write(path);
    }
    // Xuất
    private void issueBaoCaoDuLieuRaCsv() {
        if (GraphicsEnvironment.isHeadless()) return;
        withOutputPermission(false, this::exportTable);
    }
    // Xuất bảng
    private void exportTable() {
        JFileChooser fchBaoCaoDuLieuBaoCaoBoChon=new JFileChooser();fchBaoCaoDuLieuBaoCaoBoChon.setDialogTitle("Xuất dữ liệu báo cáo ra CSV");fchBaoCaoDuLieuBaoCaoBoChon.setSelectedFile(new java.io.File("bao-cao-"+safe(baoCaoThanhVien.maBaoCao()).replaceAll("[^A-Za-z0-9_-]","_")+".csv"));if(fchBaoCaoDuLieuBaoCaoBoChon.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;Path daChon=fchBaoCaoDuLieuBaoCaoBoChon.getSelectedFile().toPath();Path duongDan=daChon.toString().toLowerCase(Locale.ROOT).endsWith(".csv")?daChon:Path.of(daChon+".csv");if(Files.exists(duongDan)&&JOptionPane.showConfirmDialog(this,"Thay thế tệp CSV đã tồn tại?","Xuất CSV",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;if (!canUseLoadedData()) return;
        var anhChup = DanhSachBaoCaoManHinh.captureVisibleCsv(tblBaoCaoDuLieuBaoCao);
        var yeuCau = theHeThanhVien;
        DocDuLieuNen.load(() -> {
            anhChup.write(duongDan);
            return duongDan;
        }, file -> {
            if (yeuCau == theHeThanhVien && canUseLoadedData()) message("Đã xuất CSV: " + file, false);
        }, error -> {
            if (yeuCau == theHeThanhVien && canUseLoadedData()) {
                message("Không lưu được CSV. Kiểm tra đường dẫn và thử lại.", true);
            }
        });}
    // Vẽ nội dung trang khi thực hiện in
    private void printDanhSachBaoCaoDuLieu() {
        withOutputPermission(true, this::printTable);
    }

    // Xử lý với output phân quyền
    private void withOutputPermission(boolean printing, Runnable output) {
        if (!canUseLoadedData() || tblBaoCaoDuLieuBaoCao.getRowCount() == 0 || dauRaPhanQuyen != null) return;
        if (!BaoCaoPhieuTaiChinhDichVu.hoTro(moHinhThanhVien.loaiThanhVien)) {
            output.run();
            return;
        }

        long yeuCau = theHeThanhVien;
        PhanQuyenNguCanh nguoiThucHien = daTaiTheo;
        dauRaPhanQuyen = DocDuLieuNen.load(() -> {
            if (printing) taiChinhCacBaoCao.checkIn(nguoiThucHien);
            else taiChinhCacBaoCao.checkXuat(nguoiThucHien);
            return null;
        }, ignored -> {
            if (yeuCau != theHeThanhVien) return;
            dauRaPhanQuyen = null;
            boolean hienTai = canUseLoadedData() && nguoiThucHien.equals(daTaiTheo) && tblBaoCaoDuLieuBaoCao.getRowCount() > 0;
            setOutputEnabled(hienTai);
            if (hienTai) output.run();
        }, error -> {
            if (yeuCau != theHeThanhVien) return;
            dauRaPhanQuyen = null;
            setOutputEnabled(canUseLoadedData());
            if (canUseLoadedData()) message(error instanceof SecurityException ? error.getMessage()
                    : "Không kiểm tra được quyền báo cáo. Kiểm tra kết nối và thử lại.", true);
        });
        setOutputEnabled(false);
    }

    // In bảng
    private void printTable() {
        if (GraphicsEnvironment.isHeadless()) return;
        Phieu daChon2 = selectedTicket();
        if (daChon2 != null && !BaoCaoPhieuTaiChinhDichVu.hoTro(daChon2.loai())) {
            openPhieuBaoCaoDangChon();
            return;
        }
        try {
            tblBaoCaoDuLieuBaoCao.print(JTable.PrintMode.FIT_WIDTH, new java.text.MessageFormat("'" + baoCaoThanhVien.ten().replace("'", "''") + "'"),
                    new java.text.MessageFormat("Trang {0}"));
        } catch (java.awt.print.PrinterException | RuntimeException ex) {
            message("Không in được dữ liệu báo cáo.", true);
        }
    }

    // Lấy bảng
    public JTable getTable(){return tblBaoCaoDuLieuBaoCao;}public JTextField getFromDate(){return txtBaoCaoDuLieuBaoCaoTuNgay;}public JTextField getToDate(){return txtBaoCaoDuLieuBaoCaoDenNgay;}public JTextField getKeyword(){return txtBaoCaoDuLieuBaoCaoTuKhoa;}public JButton getReloadButton(){return btnBaoCaoDuLieuBaoCaoXemDuLieu;}public JButton getOpenSlipButton(){return btnBaoCaoDuLieuBaoCaoXemPhieuIn;}public JButton getExportButton(){return btnBaoCaoDuLieuBaoCaoXuatCSV;}public JButton getPrintButton(){return btnBaoCaoDuLieuBaoCaoInDanhSach;}public JButton getCloseButton(){return btnBaoCaoDuLieuBaoCaoThuGonDuLieu;}public JLabel getStatus(){return lblBaoCaoDuLieuBaoCaoTrangThaiVien2;}public boolean isLoading(){return tacVuNenThanhVien!=null||dauRaPhanQuyen!=null||taiChinhXemTruoc!=null;}public BaoCaoMau getSelectedReport(){return baoCaoThanhVien;}
    private static final class DataModel extends AbstractTableModel {
        private Loai loaiThanhVien=Loai.KHAM_BENH;private List<Phieu> cacDongThanhVien=List.of();
        // Xóa trắng
        void clear(){cacDongThanhVien=List.of();fireTableDataChanged();}void replace(List<Phieu> value){cacDongThanhVien=List.copyOf(value);fireTableDataChanged();}void setType(Loai value){loaiThanhVien=value;cacDongThanhVien=List.of();fireTableStructureChanged();}
        // Xử lý phiếu tại
        Phieu ticketAt(int row){return row>=0&&row<cacDongThanhVien.size()?cacDongThanhVien.get(row):null;}
        // Xử lý các cột
        String[] columns(){return switch(loaiThanhVien){
            case KHAM_BENH->new String[]{"Mã lượt","Mã BN","Họ tên","SĐT","Tiếp nhận","Trạng thái","Xử trí","Khóa bệnh án"};
            case LICH_HEN->new String[]{"Mã hẹn","Mã BN","Họ tên","SĐT","Ngày hẹn","Trạng thái","Lý do hẹn"};
            case HOA_DON->new String[]{"Mã hóa đơn","Mã BN","Họ tên","Ngày lập","Tổng tiền","Đã thu","Trạng thái","Ghi chú"};
            case DON_THUOC->new String[]{"Mã đơn","Mã BN","Họ tên","Ngày kê","Bác sĩ","Trạng thái","Ghi chú","Lời dặn"};
            case CHI_DINH->new String[]{"Mã chỉ định","Mã BN","Họ tên","Dịch vụ","Ngày chỉ định","Trạng thái","Kết luận"};
            case PHIEU_THU->new String[]{"Mã phiếu thu","Số hóa đơn","Mã BN","Họ tên","Ngày thu","Số tiền thu","Hình thức","Người thu","Ghi chú"};
            case PHIEU_HOAN_TRA->new String[]{"Mã phiếu hoàn","Số hóa đơn","Mã BN","Họ tên","Ngày hoàn","Số tiền hoàn","Hình thức","Người hoàn","Lý do"};};}
        @Override public int getRowCount(){return cacDongThanhVien.size();}@Override public int getColumnCount(){return columns().length;}@Override public String getColumnName(int col){return columns()[col];}
        @Override public Object getValueAt(int row,int col){Phieu p=cacDongThanhVien.get(row);String ngay=p.ngay()==null?"":p.ngay().format(THOI_GIAN);String trangThai=status(p.trangThai());Map<String,String> d=p.chiTiet();Object[] cacGiaTri=switch(loaiThanhVien){
            case KHAM_BENH->new Object[]{p.ma(),p.maBenhNhan(),p.tenBenhNhan(),p.soDienThoai(),ngay,trangThai,safe(d.get("Xử trí")).isBlank()?"":status(d.get("Xử trí")),d.getOrDefault("Đã khóa bệnh án","")};
            case LICH_HEN->new Object[]{p.ma(),p.maBenhNhan(),p.tenBenhNhan(),p.soDienThoai(),ngay,trangThai,d.getOrDefault("Lý do hẹn","")};
            case HOA_DON->new Object[]{p.ma(),p.maBenhNhan(),p.tenBenhNhan(),ngay,money(p.soTien()),money(p.daThanhToan()),trangThai,d.getOrDefault("Ghi chú","")};
            case DON_THUOC->new Object[]{p.ma(),p.maBenhNhan(),p.tenBenhNhan(),ngay,p.nguoiTao(),trangThai,d.getOrDefault("Ghi chú",""),d.getOrDefault("Lời dặn","")};
            case CHI_DINH->new Object[]{p.ma(),p.maBenhNhan(),p.tenBenhNhan(),d.getOrDefault("Dịch vụ",""),ngay,trangThai,d.getOrDefault("Kết luận","")};
            case PHIEU_THU->new Object[]{p.ma(),d.getOrDefault("Số hóa đơn",""),p.maBenhNhan(),p.tenBenhNhan(),ngay,money(p.daThanhToan()),trangThai,p.nguoiTao(),d.getOrDefault("Ghi chú","")};
            case PHIEU_HOAN_TRA->new Object[]{p.ma(),d.getOrDefault("Số hóa đơn",""),p.maBenhNhan(),p.tenBenhNhan(),ngay,money(p.daThanhToan()),trangThai,p.nguoiTao(),d.getOrDefault("Lý do","")};};return cacGiaTri[col]==null?"":cacGiaTri[col];}
    }
}
