package vn.clinicmanagement.desktop.modules.cabinet.dialogs;
import vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuManHinh;

import vn.clinicmanagement.application.cabinet.handler.TuTrucVatTuHandler;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.List;

/** Period balance and movement ledger from the same persisted InventoryTransaction snapshot. */
public final class TuTrucBaoCaoSoTonHopThoai extends JDialog {
    private static final ZoneId NGHIEP_VU_MUI_GIO=ZoneId.of("Asia/Ho_Chi_Minh");
    private final ITuTrucRepository duLieuThanhVien;
    private final String phienThanhVien;
    private final JComboBox<Kho> cmpTuTrucBaoCaoSoTonKho2=new JComboBox<>();
    private final JSpinner spnTuTrucBaoCaoSoTonTuNgay=new JSpinner(new SpinnerDateModel()),spnTuTrucBaoCaoSoTonDenVien2=new JSpinner(new SpinnerDateModel());
    private final JLabel lblTuTrucBaoCaoSoTonTrangThaiVien2=new JLabel(" ");
    private final DefaultTableModel moHinhSoDu=model(new String[]{"Mã","Vật tư","ĐVT","Lô","Hạn dùng","Đầu kỳ","Nhập","Xuất","Cuối kỳ"});
    private final DefaultTableModel moHinhGiaoDich=model(new String[]{"Thời điểm","Mã","Vật tư","ĐVT","Lô","Loại giao dịch","Chứng từ","Thay đổi","Trước","Sau"});
    private final DefaultTableModel moHinhTieuHao=model(new String[]{"Thời điểm","Mã chỉ định","Mã DV","Dịch vụ","Mã vật tư","Vật tư","ĐVT","Tủ","Thực dùng","Đã ghi sổ","Trạng thái"});
    private final JTable tblTuTrucBaoCaoSoTonSoDu=new JTable(moHinhSoDu),tblTuTrucBaoCaoSoTonQuanLyGiaoDich=new JTable(moHinhGiaoDich),tblTuTrucBaoCaoSoTonTieuHao=new JTable(moHinhTieuHao);
    private int theHeThanhVien;
    private boolean dangDoiKho;
    private final int banDauMaKho;
    private final TuTrucBaoCaoTuyChon tuyChonThanhVien;
    public TuTrucBaoCaoSoTonHopThoai(Window owner,ITuTrucRepository data){
        this(owner, data, "Sổ tồn và biến động kho", 0,
                LocalDate.now(NGHIEP_VU_MUI_GIO).atStartOfDay(),
                LocalDate.now(NGHIEP_VU_MUI_GIO).plusDays(1).atStartOfDay(), 0);
    }

    public TuTrucBaoCaoSoTonHopThoai(Window owner, ITuTrucRepository data, String title,
                                     int warehouseId, LocalDateTime start, LocalDateTime end, int initialTab){
        this(owner, data, title, warehouseId, new TuTrucBaoCaoTuyChon(start, end, false, 0, false), initialTab);
    }

    public TuTrucBaoCaoSoTonHopThoai(Window owner, ITuTrucRepository data, String title,
                                     int warehouseId, TuTrucBaoCaoTuyChon options, int initialTab){
        super(owner,title,ModalityType.MODELESS);this.duLieuThanhVien=Objects.requireNonNull(data);var nguCanh=KhamBenhPhienNguCanh.current();phienThanhVien=nguCanh==null?"":nguCanh.idPhien().toString();
        this.tuyChonThanhVien = Objects.requireNonNull(options);
        LocalDateTime batDau = options.from(), ketThuc = options.until();
        moHinhTieuHao.addColumn(options.issuedQuantity() ? "Số lượng phát" : "Số lượng yêu cầu");
        banDauMaKho = warehouseId;
        spnTuTrucBaoCaoSoTonTuNgay.setValue(Date.from(batDau.atZone(NGHIEP_VU_MUI_GIO).toInstant()));spnTuTrucBaoCaoSoTonDenVien2.setValue(Date.from(ketThuc.atZone(NGHIEP_VU_MUI_GIO).toInstant()));
        JSpinner.DateEditor spnTuTrucBaoCaoSoTonBoChinhSua=new JSpinner.DateEditor(spnTuTrucBaoCaoSoTonTuNgay,"dd/MM/yyyy HH:mm");spnTuTrucBaoCaoSoTonTuNgay.setEditor(spnTuTrucBaoCaoSoTonBoChinhSua);spnTuTrucBaoCaoSoTonDenVien2.setEditor(new JSpinner.DateEditor(spnTuTrucBaoCaoSoTonDenVien2,"dd/MM/yyyy HH:mm"));
        JPanel pnlTuTrucBaoCaoSoTonBoLoc=new JPanel(new FlowLayout(FlowLayout.LEFT,8,6));pnlTuTrucBaoCaoSoTonBoLoc.add(new JLabel("Kho/tủ:"));cmpTuTrucBaoCaoSoTonKho2.setPreferredSize(new Dimension(240,26));pnlTuTrucBaoCaoSoTonBoLoc.add(cmpTuTrucBaoCaoSoTonKho2);pnlTuTrucBaoCaoSoTonBoLoc.add(new JLabel("Từ:"));pnlTuTrucBaoCaoSoTonBoLoc.add(spnTuTrucBaoCaoSoTonTuNgay);pnlTuTrucBaoCaoSoTonBoLoc.add(new JLabel("Đến (chưa gồm):"));pnlTuTrucBaoCaoSoTonBoLoc.add(spnTuTrucBaoCaoSoTonDenVien2);
        JButton btnTuTrucBaoCaoSoTonLamMoi=new JButton("Làm mới");btnTuTrucBaoCaoSoTonLamMoi.addActionListener(e->loadTuTrucVatTuBaoCaoSoTon());pnlTuTrucBaoCaoSoTonBoLoc.add(btnTuTrucBaoCaoSoTonLamMoi);JButton btnTuTrucBaoCaoSoTonXuatCSV=new JButton("Xuất XNT CSV");btnTuTrucBaoCaoSoTonXuatCSV.addActionListener(e->issueTuTrucVatTuBaoCaoSoTon(moHinhSoDu,"xnt-tu-truc.csv"));pnlTuTrucBaoCaoSoTonBoLoc.add(btnTuTrucBaoCaoSoTonXuatCSV);JButton btnTuTrucBaoCaoSoTonXuatSoCSV=new JButton("Xuất sổ CSV");btnTuTrucBaoCaoSoTonXuatSoCSV.addActionListener(e->issueTuTrucVatTuBaoCaoSoTon(moHinhGiaoDich,"so-ton-tu-truc.csv"));pnlTuTrucBaoCaoSoTonBoLoc.add(btnTuTrucBaoCaoSoTonXuatSoCSV);
        JButton btnTuTrucBaoCaoSoTonXuatHaoPhiCSV=new JButton("Xuất hao phí CSV");btnTuTrucBaoCaoSoTonXuatHaoPhiCSV.addActionListener(e->issueTuTrucVatTuBaoCaoSoTon(moHinhTieuHao,"hao-phi-tu-truc.csv"));pnlTuTrucBaoCaoSoTonBoLoc.add(btnTuTrucBaoCaoSoTonXuatHaoPhiCSV);
        lblTuTrucBaoCaoSoTonTrangThaiVien2.setBorder(BorderFactory.createEmptyBorder(4,8,4,8));JTabbedPane tabTuTrucBaoCaoSoTonThe=new JTabbedPane();tabTuTrucBaoCaoSoTonThe.addTab("Xuất nhập tồn theo lô",new JScrollPane(tblTuTrucBaoCaoSoTonSoDu));tabTuTrucBaoCaoSoTonThe.addTab("Sổ giao dịch",new JScrollPane(tblTuTrucBaoCaoSoTonQuanLyGiaoDich));tabTuTrucBaoCaoSoTonThe.addTab("Hao phí dịch vụ theo phạm vi tài khoản",new JScrollPane(tblTuTrucBaoCaoSoTonTieuHao));
        tabTuTrucBaoCaoSoTonThe.setSelectedIndex(initialTab);
        JButton btnTuTrucBaoCaoSoTonTrongBang=new JButton("In Bảng");btnTuTrucBaoCaoSoTonTrongBang.addActionListener(e->printTuTrucVatTuBaoCaoSoTonTabDangMo(tabTuTrucBaoCaoSoTonThe));pnlTuTrucBaoCaoSoTonBoLoc.add(btnTuTrucBaoCaoSoTonTrongBang);
        setLayout(new BorderLayout());add(pnlTuTrucBaoCaoSoTonBoLoc,BorderLayout.NORTH);add(tabTuTrucBaoCaoSoTonThe,BorderLayout.CENTER);add(lblTuTrucBaoCaoSoTonTrangThaiVien2,BorderLayout.SOUTH);setSize(1180,720);setLocationRelativeTo(owner);
        cmpTuTrucBaoCaoSoTonKho2.addActionListener(e->{if(!dangDoiKho)loadTuTrucVatTuBaoCaoSoTon();});if(nguCanh==null){lblTuTrucBaoCaoSoTonTrangThaiVien2.setText("Vui lòng đăng nhập lại.");return;}loadTuTrucVatTuBaoCaoSoTonDanhSachKho();
    }
    // In đang hoạt động thẻ
    private void printTuTrucVatTuBaoCaoSoTonTabDangMo(JTabbedPane tabTuTrucBaoCaoSoTonS){
        if(GraphicsEnvironment.isHeadless())return;
        int idx=tabTuTrucBaoCaoSoTonS.getSelectedIndex();
        JTable tblTuTrucBaoCaoSoTonDich=idx==1?tblTuTrucBaoCaoSoTonQuanLyGiaoDich:(idx==2?tblTuTrucBaoCaoSoTonTieuHao:tblTuTrucBaoCaoSoTonSoDu);
        String tieuDe=idx>=0?tabTuTrucBaoCaoSoTonS.getTitleAt(idx):"Sổ tồn và biến động kho";
        try{vn.clinicmanagement.desktop.modules.print.inventory.tutruc.InBangTuTruc.printBangTuTruc(tblTuTrucBaoCaoSoTonDich,tieuDe,"Trang {0}");}
        catch(Exception ex){lblTuTrucBaoCaoSoTonTrangThaiVien2.setText("Không in được bảng: "+ex.getMessage());}
    }
    // Xử lý mô hình dữ liệu
    private static DefaultTableModel model(String[] columns){return new DefaultTableModel(columns,0){@Override public boolean isCellEditable(int r,int c){return false;}};}
    // Tải warehouses
    private void loadTuTrucVatTuBaoCaoSoTonDanhSachKho(){
        var nguCanh=KhamBenhPhienNguCanh.current();if(nguCanh==null)return;String maXacThuc=nguCanh.idPhien().toString();int cu=cmpTuTrucBaoCaoSoTonKho2.getSelectedItem() instanceof Kho k?k.id():banDauMaKho;theHeThanhVien++;
        TuTrucVatTuManHinh.async(()->{
            List<Kho> tatCa=new ArrayList<>(new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachKhoCapVatTu(nguCanh));
            tatCa.addAll(new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachTuTruc(nguCanh));
            for (var khoa2 : new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachKhoaCoTuTruc(nguCanh)) {
                tatCa.addAll(new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachTuTruc(nguCanh, khoa2.id()));
            }
            return tatCa.stream().distinct().toList();
        },items->{
            if(!TuTrucVatTuManHinh.current(maXacThuc))return;dangDoiKho=true;cmpTuTrucBaoCaoSoTonKho2.removeAllItems();items.forEach(cmpTuTrucBaoCaoSoTonKho2::addItem);items.stream().filter(k->k.id()==cu).findFirst().ifPresent(cmpTuTrucBaoCaoSoTonKho2::setSelectedItem);dangDoiKho=false;if(!items.isEmpty())loadTuTrucVatTuBaoCaoSoTon();else lblTuTrucBaoCaoSoTonTrangThaiVien2.setText("Không có kho/tủ được phép xem trong khoa/phòng hiện tại.");
        },error->{if(TuTrucVatTuManHinh.current(maXacThuc))lblTuTrucBaoCaoSoTonTrangThaiVien2.setText("Không tải được danh sách kho.");});
    }
    // Tải dữ liệu giao diện
    private void loadTuTrucVatTuBaoCaoSoTon(){
        var nguCanh=KhamBenhPhienNguCanh.current();var daChon=(Kho)cmpTuTrucBaoCaoSoTonKho2.getSelectedItem();if(nguCanh==null||daChon==null)return;
        try { spnTuTrucBaoCaoSoTonTuNgay.commitEdit(); spnTuTrucBaoCaoSoTonDenVien2.commitEdit(); }
        catch (java.text.ParseException ex) { lblTuTrucBaoCaoSoTonTrangThaiVien2.setText("Kiểm tra khoảng thời gian báo cáo."); return; }
        LocalDateTime batDau=((Date)spnTuTrucBaoCaoSoTonTuNgay.getValue()).toInstant().atZone(NGHIEP_VU_MUI_GIO).toLocalDateTime();LocalDateTime ketThuc=((Date)spnTuTrucBaoCaoSoTonDenVien2.getValue()).toInstant().atZone(NGHIEP_VU_MUI_GIO).toLocalDateTime();if(!batDau.isBefore(ketThuc)){lblTuTrucBaoCaoSoTonTrangThaiVien2.setText("Thời gian bắt đầu phải trước thời gian kết thúc.");return;}
        String maXacThuc=nguCanh.idPhien().toString();int yeuCau=++theHeThanhVien;
        moHinhSoDu.setRowCount(0);moHinhGiaoDich.setRowCount(0);moHinhTieuHao.setRowCount(0);
        lblTuTrucBaoCaoSoTonTrangThaiVien2.setText("Đang tải tồn kho, giao dịch và hao phí dịch vụ…");
        TuTrucVatTuManHinh.async(()->{
            var tonKho = new TuTrucVatTuHandler(duLieuThanhVien).getBaoCaoXuatNhapTonTheoKy(nguCanh,daChon.id(),batDau,ketThuc);
            return new ReportData(new BaoCaoTon(tuyChonThanhVien.balances(tonKho.soDu()), tonKho.giaoDich()),
                    new TuTrucVatTuHandler(duLieuThanhVien).getBaoCaoTieuHaoVatTu(nguCanh,batDau,ketThuc));
        },report->{if(yeuCau!=theHeThanhVien||!TuTrucVatTuManHinh.current(maXacThuc)||!Objects.equals(daChon,cmpTuTrucBaoCaoSoTonKho2.getSelectedItem()))return;
            moHinhSoDu.setRowCount(0);moHinhGiaoDich.setRowCount(0);moHinhTieuHao.setRowCount(0);
            for(var dong:report.stock().soDu())moHinhSoDu.addRow(new Object[]{dong.ma(),dong.ten(),dong.donVi(),dong.lo(),dong.hanSuDung(),dong.tonDauKy(),dong.daNhan(),dong.daXuat(),dong.ketThuc()});
            for(var dong:report.stock().giaoDich())moHinhGiaoDich.addRow(new Object[]{dong.thoiDiemPhatSinh(),dong.ma(),dong.ten(),dong.donVi(),dong.lo(),dong.loaiGiaoDich(),dong.maChungTu(),dong.chenhLech(),dong.truoc(),dong.sau()});
            for(var dong:report.consumption())moHinhTieuHao.addRow(new Object[]{dong.thoiDiemPhatSinh(),dong.idChiDinhDichVu(),dong.maDichVu(),dong.tenDichVu(),dong.maMatHang(),dong.tenMatHang(),dong.donVi(),dong.tenTuTruc(),dong.thucTe(),dong.daGhiNhan(),dong.trangThai(),tuyChonThanhVien.issuedQuantity() ? dong.daGhiNhan() : dong.batBuoc()});
            lblTuTrucBaoCaoSoTonTrangThaiVien2.setText("Đã tải "+report.stock().soDu().size()+" dòng tồn, "+report.stock().giaoDich().size()+" giao dịch và "+report.consumption().size()+" dòng hao phí. Hao phí lấy theo phạm vi tài khoản; 0 dòng là chưa có phát sinh trong kỳ.");
        },error->{if(yeuCau==theHeThanhVien&&TuTrucVatTuManHinh.current(maXacThuc))lblTuTrucBaoCaoSoTonTrangThaiVien2.setText("Không tải được báo cáo. Kiểm tra quyền truy cập và kết nối cơ sở dữ liệu.");});
    }
    private record ReportData(BaoCaoTon stock,List<ITieuHaoDichVuRepository.BaoCaoDong> consumption){}
    // Xuất
    private void issueTuTrucVatTuBaoCaoSoTon(DefaultTableModel model,String defaultName){
        JFileChooser fchTuTrucBaoCaoSoTonBoChon=new JFileChooser();fchTuTrucBaoCaoSoTonBoChon.setSelectedFile(new File(defaultName));if(fchTuTrucBaoCaoSoTonBoChon.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;File tep=fchTuTrucBaoCaoSoTonBoChon.getSelectedFile();
        try(var boGhi=new OutputStreamWriter(new FileOutputStream(tep),StandardCharsets.UTF_8)){boGhi.write('\ufeff');for(int r=-1;r<model.getRowCount();r++){for(int c=0;c<model.getColumnCount();c++){if(c>0)boGhi.write(',');String o=Objects.toString(r<0?model.getColumnName(c):model.getValueAt(r,c),"");if(o.matches("^[=+@\\-].*"))o="'"+o;boGhi.write('"'+o.replace("\"","\"\"")+'"');}boGhi.write("\r\n");}}
        catch(IOException ex){JOptionPane.showMessageDialog(this,"Không ghi được CSV.","Xuất báo cáo",JOptionPane.ERROR_MESSAGE);}
    }
}
