package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.modules.reports.catalog.*;
import vn.clinicmanagement.desktop.modules.reports.components.BaoCaoDanhMucBoCuc;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.tree.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Report-template catalog. Numerical statistics remain available through the existing report view. */
public final class DanhMucMauBaoCaoManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Danh Mục Mẫu Báo Cáo";
    private record TreeItem(String title,String category,String group){@Override public String toString(){return title;}}
    private static final Set<String> CAC_PHAN_MO_RONG=Set.of("doc","docx","xls","xlsx","pdf","csv");
    private final BaoCaoDanhMucLuuTru khoThanhVien;
    private final BaoCaoDanhMucMoHinh moHinhThanhVien=new BaoCaoDanhMucMoHinh();
    private final BaoCaoDanhMucBoCuc giaoDien;
    private final Runnable thongKeBoMo;
    private Consumer<BaoCaoMau> baoCaoBoMo;
    // Gán báo cáo opener
    public void setReportOpener(Consumer<BaoCaoMau> opener){this.baoCaoBoMo=opener;}
    private String danhMucThanhVien="",nhomThanhVien="";
    private boolean dangDungCay,daSua,dangBanThanhVien;
    private long lanSua;
    private final List<SwingWorker<?,?>> cacTacVuNenThanhVien=new ArrayList<>();

    public DanhMucMauBaoCaoManHinh(){this(new BaoCaoDanhMucLuuTru(),null);}
    public DanhMucMauBaoCaoManHinh(Runnable statisticsOpener){this(new BaoCaoDanhMucLuuTru(),statisticsOpener);}
    public DanhMucMauBaoCaoManHinh(BaoCaoDanhMucLuuTru store,Runnable statisticsOpener){
        super("report-templates", TIEU_DE,"");this.khoThanhVien=Objects.requireNonNull(store);this.thongKeBoMo=statisticsOpener;
        giaoDien=new BaoCaoDanhMucBoCuc(this,moHinhThanhVien);
        bindActions();
        try{moHinhThanhVien.replace(store.load());rebuildTree();}catch(Exception ex){giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText("Không đọc được danh mục báo cáo trên máy này.");}
    }
    // Gắn kết các thao tác
    @Override public void doLayout(){if(giaoDien!=null)giaoDien.resize(this);super.doLayout();}
    private void bindActions(){
        giaoDien.txtBaoCaoDanhMucTuKhoa.getDocument().addDocumentListener(new DocumentListener(){
            @Override public void insertUpdate(DocumentEvent e){locBaoCaoDanhMucMauTheoDieuKien();}
            @Override public void removeUpdate(DocumentEvent e){locBaoCaoDanhMucMauTheoDieuKien();}
            @Override public void changedUpdate(DocumentEvent e){locBaoCaoDanhMucMauTheoDieuKien();}
        });
        giaoDien.btnBaoCaoDanhMucTimKiem.addActionListener(e->locBaoCaoDanhMucMauTheoDieuKien());giaoDien.txtBaoCaoDanhMucTuKhoa.addActionListener(e->locBaoCaoDanhMucMauTheoDieuKien());
        giaoDien.treBaoCaoDanhMuc.addTreeSelectionListener(e->{
            if(dangDungCay)return;
            var nutCay=(DefaultMutableTreeNode)giaoDien.treBaoCaoDanhMuc.getLastSelectedPathComponent();
            if(nutCay!=null&&nutCay.getUserObject() instanceof TreeItem phanTu){danhMucThanhVien=phanTu.category();nhomThanhVien=phanTu.group();locBaoCaoDanhMucMauTheoDieuKien();
                if(!nhomThanhVien.isBlank()&&nutCay.isLeaf()){
                    var matches=moHinhThanhVien.entries().stream().filter(r->r.phanLoai().equals(danhMucThanhVien)&&r.nhom().equals(nhomThanhVien)).toList();
                    if(matches.size()==1&&baoCaoBoMo!=null){var baoCao=matches.get(0);int dong=moHinhThanhVien.indexOf(baoCao.maDinhDanh());if(dong>=0)giaoDien.tblBaoCaoDanhMuc.setRowSelectionInterval(dong,dong);baoCaoBoMo.accept(baoCao);}
                }}
        });
        giaoDien.tblBaoCaoDanhMuc.addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent e){
                if(!SwingUtilities.isLeftMouseButton(e))return;
                int chiSo=giaoDien.tblBaoCaoDanhMuc.rowAtPoint(e.getPoint());if(chiSo<0)return;
                var dong=moHinhThanhVien.row(chiSo);
                if(dong.kind()!=BaoCaoDanhMucMoHinh.Kind.REPORT&&(e.getClickCount()==2||e.getX()<Math.round((23+dong.depth()*22)*giaoDien.scale())))moHinhThanhVien.toggle(chiSo);
                else if(dong.kind()==BaoCaoDanhMucMoHinh.Kind.REPORT&&e.getClickCount()==1)openBaoCaoDanhMucMauDaChon();
            }
        });
        giaoDien.tblBaoCaoDanhMuc.getInputMap().put(KeyStroke.getKeyStroke("ENTER"),"openReport");
        giaoDien.tblBaoCaoDanhMuc.getActionMap().put("openReport",new AbstractAction(){@Override public void actionPerformed(ActionEvent e){openBaoCaoDanhMucMauDaChon();}});
        giaoDien.btnBaoCaoDanhMucLamMoi.addActionListener(e->refreshData());giaoDien.btnBaoCaoDanhMucLen.addActionListener(e->doiViTriBaoCaoDanhMucMauDaChon(-1));giaoDien.btnBaoCaoDanhMucXuong.addActionListener(e->doiViTriBaoCaoDanhMucMauDaChon(1));
        giaoDien.btnBaoCaoDanhMucLuuThuTuSapXep.addActionListener(e->saveBaoCaoDanhMucMau());giaoDien.btnBaoCaoDanhMucLayDanhSachBaoCao.addActionListener(e->selectThuMucBaoCaoDanhMucMau());giaoDien.btnBaoCaoDanhMucThem.addActionListener(e->addMauBaoCaoDanhMuc());
        JPopupMenu pumBaoCaoDanhMucMauBaoMoRong=new JPopupMenu();
        JMenuItem mniBaoCaoDanhMucMauBaoBaoCaoThongKeLuot=new JMenuItem("Báo cáo thống kê lượt khám, doanh thu và kho");mniBaoCaoDanhMucMauBaoBaoCaoThongKeLuot.setEnabled(thongKeBoMo!=null);
        mniBaoCaoDanhMucMauBaoBaoCaoThongKeLuot.addActionListener(e->{if(thongKeBoMo!=null)thongKeBoMo.run();});pumBaoCaoDanhMucMauBaoMoRong.add(mniBaoCaoDanhMucMauBaoBaoCaoThongKeLuot);
        JMenuItem mniBaoCaoDanhMucMauBaoMoRongToanBoDanh=new JMenuItem("Mở rộng toàn bộ danh mục");mniBaoCaoDanhMucMauBaoMoRongToanBoDanh.addActionListener(e->{moHinhThanhVien.expandAll();openRongCayBaoCaoDanhMucMau();});pumBaoCaoDanhMucMauBaoMoRong.add(mniBaoCaoDanhMucMauBaoMoRongToanBoDanh);
        giaoDien.btnBaoCaoDanhMucBaoCaoMo.addActionListener(e->pumBaoCaoDanhMucMauBaoMoRong.show(giaoDien.btnBaoCaoDanhMucBaoCaoMo,0,giaoDien.btnBaoCaoDanhMucBaoCaoMo.getHeight()));
        JPopupMenu pumBaoCaoDanhMucMauBaoTrinhDon=new JPopupMenu();
        JMenuItem mniBaoCaoDanhMucMauBaoMoTepMauDaChon=new JMenuItem("Mở tệp mẫu đã chọn");mniBaoCaoDanhMucMauBaoMoTepMauDaChon.addActionListener(e->openTepMauBaoCaoDanhMucDaLienKet());pumBaoCaoDanhMucMauBaoTrinhDon.add(mniBaoCaoDanhMucMauBaoMoTepMauDaChon);
        JMenuItem mniBaoCaoDanhMucMauBaoLienKetTepMau=new JMenuItem("Liên kết tệp mẫu...");mniBaoCaoDanhMucMauBaoLienKetTepMau.addActionListener(e->lienKetTepBaoCaoDanhMucDaChon());pumBaoCaoDanhMucMauBaoTrinhDon.add(mniBaoCaoDanhMucMauBaoLienKetTepMau);
        JMenuItem mniBaoCaoDanhMucMauBaoTatCaBaoCao=new JMenuItem("Tất cả báo cáo");mniBaoCaoDanhMucMauBaoTatCaBaoCao.addActionListener(e->{giaoDien.treBaoCaoDanhMuc.setSelectionRow(0);giaoDien.txtBaoCaoDanhMucTuKhoa.setText("");});pumBaoCaoDanhMucMauBaoTrinhDon.add(mniBaoCaoDanhMucMauBaoTatCaBaoCao);
        giaoDien.btnBaoCaoDanhMucTrinhDon.addActionListener(e->pumBaoCaoDanhMucMauBaoTrinhDon.show(giaoDien.btnBaoCaoDanhMucTrinhDon,0,giaoDien.btnBaoCaoDanhMucTrinhDon.getHeight()));
        shortcut("F5","refresh",this::refreshData);shortcut("control F","search",()->giaoDien.txtBaoCaoDanhMucTuKhoa.requestFocusInWindow());shortcut("control S","save",this::saveBaoCaoDanhMucMau);
    }
    // Xử lý phím tắt
    private void shortcut(String key,String name,Runnable task){
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key),name);
        getActionMap().put(name,new AbstractAction(){@Override public void actionPerformed(ActionEvent e){task.run();}});
    }
    // Lọc danh sách theo điều kiện đang chọn
    private void locBaoCaoDanhMucMauTheoDieuKien(){moHinhThanhVien.filter(giaoDien.txtBaoCaoDanhMucTuKhoa.getText(),danhMucThanhVien,nhomThanhVien);}
    // Dựng lại cây danh mục
    private void rebuildTree(){
        dangDungCay=true;
        var goc=new DefaultMutableTreeNode(new TreeItem("Tất Cả Báo Cáo ("+moHinhThanhVien.entries().size()+")","",""));
        Map<String,Map<String,Long>> cacNhom=new LinkedHashMap<>();
        for(var e:moHinhThanhVien.entries())cacNhom.computeIfAbsent(e.phanLoai(),ignored->new LinkedHashMap<>()).merge(e.nhom(),1L,Long::sum);
        cacNhom.forEach((cat,items)->{
            long soLuong=items.values().stream().mapToLong(Long::longValue).sum();
            var cha=new DefaultMutableTreeNode(new TreeItem(cat+" ("+soLuong+")",cat,""));goc.add(cha);
            items.forEach((name,total)->cha.add(new DefaultMutableTreeNode(new TreeItem(name+" ("+total+")",cat,name))));
        });
        giaoDien.treBaoCaoDanhMuc.setModel(new DefaultTreeModel(goc));openRongCayBaoCaoDanhMucMau();giaoDien.treBaoCaoDanhMuc.setSelectionRow(0);
        danhMucThanhVien="";nhomThanhVien="";dangDungCay=false;locBaoCaoDanhMucMauTheoDieuKien();
    }
    // Xử lý mở rộng cây danh mục
    private void openRongCayBaoCaoDanhMucMau(){for(int dong=0;dong<giaoDien.treBaoCaoDanhMuc.getRowCount();dong++)giaoDien.treBaoCaoDanhMuc.expandRow(dong);}
    // Xử lý thay đổi
    private void changed(){daSua=true;lanSua++;giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText("Có thay đổi chưa lưu.");}
    // Xử lý đang chọn
    private BaoCaoDanhMucMoHinh.Row selected(){int dong=giaoDien.tblBaoCaoDanhMuc.getSelectedRow();return dong>=0&&dong<moHinhThanhVien.getRowCount()?moHinhThanhVien.row(dong):null;}
    // Xử lý move đang chọn
    public void doiViTriBaoCaoDanhMucMauDaChon(int direction){
        if(dangBanThanhVien)return;var phanTu=selected();if(phanTu==null)return;
        if(moHinhThanhVien.move(phanTu.key(),direction)){
            changed();rebuildTree();int dong=moHinhThanhVien.indexOf(phanTu.key());if(dong>=0)giaoDien.tblBaoCaoDanhMuc.setRowSelectionInterval(dong,dong);
        }
    }
    // Lưu chỉ định
    public void saveBaoCaoDanhMucMau(){
        if(dangBanThanhVien)return;var anhChup=moHinhThanhVien.entries();long phienBan=lanSua;
        runBackground(()->{khoThanhVien.save(anhChup);return Boolean.TRUE;},ignored->{
            if(lanSua==phienBan)daSua=false;giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText(daSua?"Đã lưu phiên bản trước; còn thay đổi mới chưa lưu.":"Đã lưu danh mục và thứ tự sắp xếp trên máy này.");
        },"Không lưu được danh mục. Các thay đổi vẫn được giữ trên màn hình.");
    }
    @Override public void refreshData(){
        if(dangBanThanhVien)return;
        if(daSua&&(GraphicsEnvironment.isHeadless()||JOptionPane.showConfirmDialog(this,"Tải lại sẽ bỏ các thay đổi chưa lưu. Tiếp tục?","Làm mới danh mục",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION))return;
        runBackground(khoThanhVien::load,entries->{moHinhThanhVien.replace(entries);daSua=false;lanSua++;rebuildTree();giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText(" ");},"Không tải lại được danh mục báo cáo.");
    }
    // Chọn directory
    private void selectThuMucBaoCaoDanhMucMau(){
        if(dangBanThanhVien||GraphicsEnvironment.isHeadless())return;
        JFileChooser fchBaoCaoDanhMucMauBaoBoChon2=new JFileChooser();fchBaoCaoDanhMucMauBaoBoChon2.setDialogTitle("Chọn thư mục chứa mẫu báo cáo");fchBaoCaoDanhMucMauBaoBoChon2.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if(fchBaoCaoDanhMucMauBaoBoChon2.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        Path thuMuc=fchBaoCaoDanhMucMauBaoBoChon2.getSelectedFile().toPath();
        runBackground(()->{
            try(Stream<Path> cacTep=Files.list(thuMuc)){return cacTep.filter(Files::isRegularFile).filter(DanhMucMauBaoCaoManHinh::supported).sorted().toList();}
        },files->{
            int soLuong=0;
            for(Path duongDan:files){
                String tep=duongDan.getFileName().toString();var existing=moHinhThanhVien.entries().stream().filter(e->e.tenTep().equalsIgnoreCase(tep)).toList();
                if(!existing.isEmpty())for(var ketQuaKhop:existing)moHinhThanhVien.attach(ketQuaKhop.maDinhDanh(),duongDan.toAbsolutePath().toString(),tep);
                else{String ten=tep.replaceFirst("\\.[^.]+$","");moHinhThanhVien.add(new BaoCaoMau(UUID.randomUUID().toString(),"Mẫu báo cáo đã liên kết",ten,ten,tep,"",duongDan.toAbsolutePath().toString()));}
                soLuong++;
            }
            if(soLuong>0){changed();rebuildTree();}giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText("Đã đọc "+soLuong+" tệp mẫu. Nhấn Lưu Thứ Tự Sắp Xếp để lưu danh mục.");
        },"Không đọc được thư mục mẫu báo cáo.");
    }
    // Thêm mẫu kết quả
    private void addMauBaoCaoDanhMuc(){
        if(dangBanThanhVien||GraphicsEnvironment.isHeadless())return;
        JTextField txtBaoCaoDanhMucMauBaoDanhMuc=new JTextField(danhMucThanhVien.isBlank()?"Điện tiếp (phòng khám)":danhMucThanhVien),txtBaoCaoDanhMucMauBaoNhom=new JTextField(nhomThanhVien),txtBaoCaoDanhMucMauBaoTen=new JTextField(),txtBaoCaoDanhMucMauBaoMa=new JTextField(),txtBaoCaoDanhMucMauBaoTep=new JTextField();
        JPanel pnlBaoCaoDanhMucMauBaoTruong=new JPanel(new GridLayout(5,2,8,8));
        for(Object[] truong:new Object[][]{{"Danh mục",txtBaoCaoDanhMucMauBaoDanhMuc},{"Nhóm báo cáo",txtBaoCaoDanhMucMauBaoNhom},{"Tên báo cáo",txtBaoCaoDanhMucMauBaoTen},{"ID",txtBaoCaoDanhMucMauBaoMa},{"Đường dẫn tệp mẫu",txtBaoCaoDanhMucMauBaoTep}}){pnlBaoCaoDanhMucMauBaoTruong.add(new JLabel((String)truong[0]));pnlBaoCaoDanhMucMauBaoTruong.add((Component)truong[1]);}
        if(JOptionPane.showConfirmDialog(this,pnlBaoCaoDanhMucMauBaoTruong,"Thêm mẫu báo cáo",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        try{
            String duongDan=txtBaoCaoDanhMucMauBaoTep.getText().strip();String filename="";
            if(!duongDan.isBlank()){Path tep=Path.of(duongDan).toAbsolutePath();if(!Files.isRegularFile(tep)||!supported(tep))throw new IllegalArgumentException("Chọn tệp Word, Excel, PDF hoặc CSV đang có trên máy.");filename=tep.getFileName().toString();duongDan=tep.toString();}
            moHinhThanhVien.add(new BaoCaoMau(UUID.randomUUID().toString(),txtBaoCaoDanhMucMauBaoDanhMuc.getText().strip(),txtBaoCaoDanhMucMauBaoNhom.getText().strip(),txtBaoCaoDanhMucMauBaoTen.getText().strip(),filename,txtBaoCaoDanhMucMauBaoMa.getText().strip(),duongDan));
            changed();rebuildTree();
        }catch(IllegalArgumentException ex){giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText(ex.getMessage());}
    }
    // Xử lý link đang chọn
    private void lienKetTepBaoCaoDanhMucDaChon(){var dong=selected();if(dong!=null&&dong.report()!=null)chooseFile(dong.report(),false);}
    // Mở đang chọn mẫu kết quả
    private void openBaoCaoDanhMucMauDaChon(){
        var dong=selected();if(dong==null)return;
        if(dong.report()==null){int chiSo=giaoDien.tblBaoCaoDanhMuc.getSelectedRow();moHinhThanhVien.toggle(chiSo);return;}
        var baoCao=dong.report();
        if(baoCaoBoMo!=null){baoCaoBoMo.accept(baoCao);return;}
        if(!baoCao.duongDanCucBo().isBlank()&&Files.isRegularFile(Path.of(baoCao.duongDanCucBo()))){openFile(Path.of(baoCao.duongDanCucBo()));return;}
        giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText("Chọn loại phiếu trong màn Quản lý phiếu để xem dữ liệu.");
    }
    // Mở linked mẫu kết quả tệp tin
    private void openTepMauBaoCaoDanhMucDaLienKet(){
        var dong=selected();if(dong==null||dong.report()==null)return;
        String duongDan=dong.report().duongDanCucBo();
        if(duongDan.isBlank()||!Files.isRegularFile(Path.of(duongDan))){giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText("Chưa có tệp mẫu trên máy. Chọn Menu → Liên kết tệp mẫu để bổ sung.");return;}
        openFile(Path.of(duongDan));
    }
    // Chọn tệp tin
    private void chooseFile(BaoCaoMau report,boolean open){
        if(GraphicsEnvironment.isHeadless())return;
        JFileChooser fchBaoCaoDanhMucMauBaoBoChon=new JFileChooser();fchBaoCaoDanhMucMauBaoBoChon.setDialogTitle("Liên kết tệp mẫu: "+report.ten());
        fchBaoCaoDanhMucMauBaoBoChon.setFileFilter(new FileNameExtensionFilter("Mẫu báo cáo Word, Excel, PDF, CSV","doc","docx","xls","xlsx","pdf","csv"));
        if(fchBaoCaoDanhMucMauBaoBoChon.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        Path duongDan=fchBaoCaoDanhMucMauBaoBoChon.getSelectedFile().toPath().toAbsolutePath();if(!Files.isRegularFile(duongDan)||!supported(duongDan)){giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText("Tệp mẫu không được hỗ trợ.");return;}
        moHinhThanhVien.attach(report.maDinhDanh(),duongDan.toString(),duongDan.getFileName().toString());changed();if(open)openFile(duongDan);
    }
    // Mở tệp tin
    private void openFile(Path file){
        if(!supported(file)||!Desktop.isDesktopSupported()){giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText("Không mở được tệp mẫu trên hệ thống này.");return;}
        runBackground(()->{Desktop.getDesktop().open(file.toFile());return Boolean.TRUE;},ignored->{},"Không mở được tệp mẫu bằng ứng dụng mặc định.");
    }
    // Xử lý supported
    private static boolean supported(Path file){String ten=file.getFileName().toString();int dauCham=ten.lastIndexOf('.');return dauCham>=0&&CAC_PHAN_MO_RONG.contains(ten.substring(dauCham+1).toLowerCase(Locale.ROOT));}
    // Chạy nền
    @FunctionalInterface private interface Task<T>{T run()throws Exception;}
    private <T> void runBackground(Task<T> task,Consumer<T> done,String error){
        if(dangBanThanhVien)return;dangBanThanhVien=true;for(JButton btnBaoCaoDanhMucMauBaoThaoTac:List.of(giaoDien.btnBaoCaoDanhMucLamMoi,giaoDien.btnBaoCaoDanhMucLayDanhSachBaoCao,giaoDien.btnBaoCaoDanhMucThem,giaoDien.btnBaoCaoDanhMucLuuThuTuSapXep))btnBaoCaoDanhMucMauBaoThaoTac.setEnabled(false);
        SwingWorker<T,Void> tacVuNen=new SwingWorker<>(){
            @Override protected T doInBackground()throws Exception{return task.run();}
            @Override protected void done(){
                cacTacVuNenThanhVien.remove(this);dangBanThanhVien=false;for(JButton btnBaoCaoDanhMucMauBaoThaoTac2:List.of(giaoDien.btnBaoCaoDanhMucLamMoi,giaoDien.btnBaoCaoDanhMucLayDanhSachBaoCao,giaoDien.btnBaoCaoDanhMucThem,giaoDien.btnBaoCaoDanhMucLuuThuTuSapXep))btnBaoCaoDanhMucMauBaoThaoTac2.setEnabled(true);
                if(isCancelled())return;
                try{done.accept(get());}catch(Exception ex){giaoDien.lblBaoCaoDanhMucTrangThaiVien2.setText(error);}
            }
        };cacTacVuNenThanhVien.add(tacVuNen);tacVuNen.execute();
    }
    // Lấy danh mục giao diện
    @Override public boolean canClose(){return !daSua||(!GraphicsEnvironment.isHeadless()&&JOptionPane.showConfirmDialog(this,"Danh mục có thay đổi chưa lưu. Đóng cửa sổ?","Danh mục báo cáo",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION);}
    public BaoCaoDanhMucBoCuc getCatalogUi(){return giaoDien;}
    // Lấy danh mục mô hình dữ liệu
    public BaoCaoDanhMucMoHinh getCatalogModel(){return moHinhThanhVien;}
}
