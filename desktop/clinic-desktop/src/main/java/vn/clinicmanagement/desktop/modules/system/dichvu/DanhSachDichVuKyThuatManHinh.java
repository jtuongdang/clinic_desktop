package vn.clinicmanagement.desktop.modules.system.dichvu;

import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;

import vn.clinicmanagement.desktop.modules.system.HeThongTieuDe;

import vn.clinicmanagement.infrastructure.persistence.dichvu.DichVuCauHinhRepository;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/** Technical-service catalog with independent hierarchy, search and display-order state. */
public final class DanhSachDichVuKyThuatManHinh extends CoSoManHinhDesktop {
    private record TreeItem(String title,String category,String group){@Override public String toString(){return title;}}
    private final DichVuDanhMucNguon nguonThanhVien;
    private final DichVuThuTuLuuTru chiDinhKho;
    private final DichVuDanhMucMoHinh moHinhThanhVien=new DichVuDanhMucMoHinh();
    private final DichVuDanhMucBoCuc giaoDien;
    @FunctionalInterface public interface Editor { void openHopThoaiSuaCauHinhDichVuKyThuat(DichVuHang item,java.util.function.Consumer<DichVuCauHinh> saved); }
    private final Editor boChinhSuaThanhVien;
    private String danhMucThanhVien="",nhomThanhVien="";
    private boolean dangDungLai,daSua,dangTaiThanhVien,dangLuu;
    private SwingWorker<List<DichVuHang>,Void> boTai;
    private long lanSua;

    public DanhSachDichVuKyThuatManHinh(){this(DichVuDanhMucNguon.production(),new DichVuThuTuLuuTru());}
    public DanhSachDichVuKyThuatManHinh(DichVuDanhMucNguon source,DichVuThuTuLuuTru store){
        this(source,store,null);
    }
    public DanhSachDichVuKyThuatManHinh(DichVuDanhMucNguon source,DichVuThuTuLuuTru store,Editor editor){
        super("system-service-list",HeThongTieuDe.DICH_VU_KY_THUAT,"");this.nguonThanhVien=Objects.requireNonNull(source);chiDinhKho=Objects.requireNonNull(store);
        this.boChinhSuaThanhVien=editor!=null?editor:(item,saved)->{
            if(!GraphicsEnvironment.isHeadless())new CapNhatDichVuHopThoai(SwingUtilities.getWindowAncestor(this),item,source,saved).setVisible(true);
        };
        giaoDien=new DichVuDanhMucBoCuc(this,moHinhThanhVien);bind();rebuildTree();
    }
    // Gắn kết
    @Override public void doLayout(){if(giaoDien!=null)giaoDien.resize(this);super.doLayout();}
    private void bind(){
        giaoDien.txtHeThongDichVuDanhMucTuKhoa.getDocument().addDocumentListener(new DocumentListener(){
            @Override public void insertUpdate(DocumentEvent e){locDanhSachDichVuKyThuat();}
            @Override public void removeUpdate(DocumentEvent e){locDanhSachDichVuKyThuat();}
            @Override public void changedUpdate(DocumentEvent e){locDanhSachDichVuKyThuat();}
        });
        giaoDien.btnHeThongDichVuDanhMucTimKiem.addActionListener(e->locDanhSachDichVuKyThuat());giaoDien.txtHeThongDichVuDanhMucTuKhoa.addActionListener(e->locDanhSachDichVuKyThuat());giaoDien.btnHeThongDichVuDanhMucLamMoi.addActionListener(e->refreshData());
        giaoDien.treHeThongDichVuDanhMuc.addTreeSelectionListener(e->{
            if(dangDungLai)return;var nutCay=(DefaultMutableTreeNode)giaoDien.treHeThongDichVuDanhMuc.getLastSelectedPathComponent();
            if(nutCay!=null&&nutCay.getUserObject() instanceof TreeItem phanTu){danhMucThanhVien=phanTu.category();nhomThanhVien=phanTu.group();locDanhSachDichVuKyThuat();}
        });
        giaoDien.tblHeThongDichVuDanhMuc.addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent e){
                if(!SwingUtilities.isLeftMouseButton(e))return;
                int chiSo=giaoDien.tblHeThongDichVuDanhMuc.rowAtPoint(e.getPoint());if(chiSo<0)return;
                giaoDien.tblHeThongDichVuDanhMuc.setRowSelectionInterval(chiSo,chiSo);
                var dong=moHinhThanhVien.row(chiSo);
                if(dong.kind()!=DichVuDanhMucMoHinh.Kind.ITEM&&(e.getClickCount()==2||e.getX()<Math.round((29+dong.depth()*24)*giaoDien.scale())))moHinhThanhVien.toggle(chiSo);
                else if(e.getClickCount()==2)openChiTietDichVuKyThuat();
            }
        });
        giaoDien.tblHeThongDichVuDanhMuc.getInputMap().put(KeyStroke.getKeyStroke("ENTER"),"editService");
        giaoDien.tblHeThongDichVuDanhMuc.getActionMap().put("editService",new AbstractAction(){public void actionPerformed(ActionEvent e){openChiTietDichVuKyThuat();}});
        giaoDien.btnHeThongDichVuDanhMucLen.addActionListener(e->move(-1));giaoDien.btnHeThongDichVuDanhMucXuong.addActionListener(e->move(1));giaoDien.btnHeThongDichVuDanhMucLuuThuTu.addActionListener(e->saveThuTuDanhSachDichVuKyThuat());
        giaoDien.btnHeThongDichVuDanhMucThem.addActionListener(e->openHopThoaiThemDichVuKyThuat());giaoDien.btnHeThongDichVuDanhMucCapNhatGia.addActionListener(e->openHopThoaiCapNhatGiaDichVuKyThuat());
        JPopupMenu pumHeThongDanhSachDichVuTrinhDon=new JPopupMenu();
        JMenuItem mniHeThongDanhSachDichVuThongTinDichVu=new JMenuItem("Thông tin dịch vụ");mniHeThongDanhSachDichVuThongTinDichVu.addActionListener(e->openChiTietDichVuKyThuat());pumHeThongDanhSachDichVuTrinhDon.add(mniHeThongDanhSachDichVuThongTinDichVu);
        JMenuItem mniHeThongDanhSachDichVuMoRongTatCaNhom=new JMenuItem("Mở rộng tất cả nhóm");mniHeThongDanhSachDichVuMoRongTatCaNhom.addActionListener(e->{moHinhThanhVien.expandAll();expandTree();});pumHeThongDanhSachDichVuTrinhDon.add(mniHeThongDanhSachDichVuMoRongTatCaNhom);
        JMenuItem mniHeThongDanhSachDichVuTatCaDichVu=new JMenuItem("Tất cả dịch vụ");mniHeThongDanhSachDichVuTatCaDichVu.addActionListener(e->{giaoDien.treHeThongDichVuDanhMuc.setSelectionRow(0);giaoDien.txtHeThongDichVuDanhMucTuKhoa.setText("");});pumHeThongDanhSachDichVuTrinhDon.add(mniHeThongDanhSachDichVuTatCaDichVu);
        JMenuItem mniHeThongDanhSachDichVuDong=new JMenuItem("Đóng");mniHeThongDanhSachDichVuDong.addActionListener(e->{var cuaSo=SwingUtilities.getWindowAncestor(this);if(cuaSo instanceof DanhSachDichVuKyThuatHopThoai)cuaSo.dispose();});pumHeThongDanhSachDichVuTrinhDon.add(mniHeThongDanhSachDichVuDong);
        giaoDien.btnHeThongDichVuDanhMuc.addActionListener(e->pumHeThongDanhSachDichVuTrinhDon.show(giaoDien.btnHeThongDichVuDanhMuc,0,giaoDien.btnHeThongDichVuDanhMuc.getHeight()));
        shortcut("control F","find",()->giaoDien.txtHeThongDichVuDanhMucTuKhoa.requestFocusInWindow());shortcut("meta F","findMac",()->giaoDien.txtHeThongDichVuDanhMucTuKhoa.requestFocusInWindow());
        shortcut("F5","refresh",this::refreshData);shortcut("control S","save",this::saveThuTuDanhSachDichVuKyThuat);
    }
    // Xử lý phím tắt
    private void shortcut(String key,String name,Runnable task){getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key),name);getActionMap().put(name,new AbstractAction(){@Override public void actionPerformed(ActionEvent e){task.run();}});}
    // Lọc
    private void locDanhSachDichVuKyThuat(){moHinhThanhVien.filter(giaoDien.txtHeThongDichVuDanhMucTuKhoa.getText(),danhMucThanhVien,nhomThanhVien);}
    // Dựng lại cây danh mục
    private void rebuildTree(){
        dangDungLai=true;var goc=new DefaultMutableTreeNode(new TreeItem("Tất Cả Dịch Vụ ("+moHinhThanhVien.entries().size()+")","",""));
        Map<String,Map<String,Long>> cacNhom=new LinkedHashMap<>();
        for(var banGhi:moHinhThanhVien.entries())cacNhom.computeIfAbsent(banGhi.category(),ignored->new LinkedHashMap<>()).merge(banGhi.group(),1L,Long::sum);
        cacNhom.forEach((category,names)->{
            long tong=names.values().stream().mapToLong(Long::longValue).sum();
            var cha=new DefaultMutableTreeNode(new TreeItem(category+" ("+tong+")",category,""));goc.add(cha);
            names.forEach((group,count)->cha.add(new DefaultMutableTreeNode(new TreeItem(group+" ("+count+")",category,group))));
        });
        giaoDien.treHeThongDichVuDanhMuc.setModel(new DefaultTreeModel(goc));expandTree();giaoDien.treHeThongDichVuDanhMuc.setSelectionRow(0);danhMucThanhVien="";nhomThanhVien="";dangDungLai=false;locDanhSachDichVuKyThuat();
    }
    // Xử lý mở rộng cây danh mục
    private void expandTree(){for(int i=0;i<giaoDien.treHeThongDichVuDanhMuc.getRowCount();i++)giaoDien.treHeThongDichVuDanhMuc.expandRow(i);}
    // Xử lý move
    public void move(int direction){
        if(dangTaiThanhVien)return;int chiSo=giaoDien.tblHeThongDichVuDanhMuc.getSelectedRow();if(chiSo<0)return;String khoa=moHinhThanhVien.row(chiSo).key();
        if(moHinhThanhVien.move(khoa,direction)){daSua=true;lanSua++;rebuildTree();int dong=moHinhThanhVien.indexOf(khoa);if(dong>=0)giaoDien.tblHeThongDichVuDanhMuc.setRowSelectionInterval(dong,dong);message("Có thay đổi thứ tự chưa lưu.");}
    }
    @Override public void refreshData(){
        if(dangTaiThanhVien)return;
        if(daSua&&(GraphicsEnvironment.isHeadless()||JOptionPane.showConfirmDialog(this,"Làm mới sẽ bỏ thứ tự chưa lưu. Tiếp tục?","Làm mới",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION))return;
        dangTaiThanhVien=true;giaoDien.btnHeThongDichVuDanhMucLamMoi.setEnabled(false);message("Đang tải danh mục dịch vụ...");
        boTai=new SwingWorker<>(){
            @Override protected List<DichVuHang> doInBackground()throws Exception{return chiDinhKho.apply(nguonThanhVien.load());}
            @Override protected void done(){
                dangTaiThanhVien=false;giaoDien.btnHeThongDichVuDanhMucLamMoi.setEnabled(true);if(isCancelled())return;
                try{moHinhThanhVien.replace(get());daSua=false;lanSua++;rebuildTree();message(" ");}
                catch(Exception ex){moHinhThanhVien.replace(List.of());rebuildTree();message("Không tải được danh mục dịch vụ. Kiểm tra phiên làm việc và kết nối rồi nhấn F5.");}
            }
        };boTai.execute();
    }
    // Lưu chỉ định
    public void saveThuTuDanhSachDichVuKyThuat(){
        if(dangTaiThanhVien||dangLuu)return;var anhChup=moHinhThanhVien.entries();long phienBan=lanSua;dangLuu=true;
        giaoDien.btnHeThongDichVuDanhMucLuuThuTu.setEnabled(false);
        new SwingWorker<Boolean,Void>(){
            @Override protected Boolean doInBackground()throws Exception{chiDinhKho.save(anhChup);return true;}
            @Override protected void done(){
                dangLuu=false;giaoDien.btnHeThongDichVuDanhMucLuuThuTu.setEnabled(true);
                try{get();if(phienBan==lanSua)daSua=false;message(daSua?"Đã lưu phiên bản trước; còn thay đổi mới chưa lưu.":"Đã lưu thứ tự hiển thị trên máy này.");}
                catch(Exception ex){message("Không lưu được thứ tự. Các thay đổi vẫn được giữ trên màn hình.");}
            }
        }.execute();
    }
    // Thêm dịch vụ hộp thoại
    private void openHopThoaiThemDichVuKyThuat(){
        if(GraphicsEnvironment.isHeadless())return;
        JTextField txtHeThongDanhSachDichVuMa=new JTextField(),txtHeThongDanhSachDichVuTen=new JTextField(),txtHeThongDanhSachDichVuGia2=new JTextField("100000"),txtHeThongDanhSachDichVuBHYT2=new JTextField("0");
        JComboBox<String> cmpHeThongDanhSachDichVuLoai=new JComboBox<>(new String[]{"KHAM_BENH","XET_NGHIEM","CDHA","THU_THUAT","DICH_VU_KY_THUAT"});
        JPanel pnlHeThongDanhSachDichVuBieuMau2=new JPanel(new GridLayout(0,2,8,6));
        pnlHeThongDanhSachDichVuBieuMau2.add(new JLabel("Mã dịch vụ (*):"));pnlHeThongDanhSachDichVuBieuMau2.add(txtHeThongDanhSachDichVuMa);
        pnlHeThongDanhSachDichVuBieuMau2.add(new JLabel("Tên dịch vụ (*):"));pnlHeThongDanhSachDichVuBieuMau2.add(txtHeThongDanhSachDichVuTen);
        pnlHeThongDanhSachDichVuBieuMau2.add(new JLabel("Loại dịch vụ:"));pnlHeThongDanhSachDichVuBieuMau2.add(cmpHeThongDanhSachDichVuLoai);
        pnlHeThongDanhSachDichVuBieuMau2.add(new JLabel("Đơn giá dịch vụ (VNĐ):"));pnlHeThongDanhSachDichVuBieuMau2.add(txtHeThongDanhSachDichVuGia2);
        pnlHeThongDanhSachDichVuBieuMau2.add(new JLabel("Giá BHYT (VNĐ):"));pnlHeThongDanhSachDichVuBieuMau2.add(txtHeThongDanhSachDichVuBHYT2);
        if(JOptionPane.showConfirmDialog(this,pnlHeThongDanhSachDichVuBieuMau2,"Thêm Mới Dịch Vụ Kỹ Thuật",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        String ma=txtHeThongDanhSachDichVuMa.getText().trim(),ten=txtHeThongDanhSachDichVuTen.getText().trim();
        if(ma.isEmpty()||ten.isEmpty()){JOptionPane.showMessageDialog(this,"Vui lòng nhập đầy đủ mã và tên dịch vụ.","Thiếu thông tin",JOptionPane.WARNING_MESSAGE);return;}
        try {
            UngDungHandlerFactory.getDanhMucDichVuKyThuatHandler().addDichVu(ma, ten, String.valueOf(cmpHeThongDanhSachDichVuLoai.getSelectedItem()),
                    new java.math.BigDecimal(txtHeThongDanhSachDichVuGia2.getText().trim().replace(",", "")),
                    new java.math.BigDecimal(txtHeThongDanhSachDichVuBHYT2.getText().trim().replace(",", "")));
            daSua=false;refreshData();message("Đã thêm mới dịch vụ "+ma+" vào CSDL.");
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"Không thêm được dịch vụ: "+ex.getMessage(),"Lỗi CSDL",JOptionPane.ERROR_MESSAGE);}
    }
    // Cập nhật dịch vụ đơn giá hộp thoại
    private void openHopThoaiCapNhatGiaDichVuKyThuat(){
        if(GraphicsEnvironment.isHeadless())return;
        int chiSo=giaoDien.tblHeThongDichVuDanhMuc.getSelectedRow();if(chiSo<0){JOptionPane.showMessageDialog(this,"Chọn một dịch vụ kỹ thuật để cập nhật giá.");return;}
        var dong=moHinhThanhVien.row(chiSo);if(dong.item()==null){JOptionPane.showMessageDialog(this,"Vui lòng chọn dòng dịch vụ cụ thể (không chọn dòng nhóm).");return;}
        JTextField txtHeThongDanhSachDichVuGia=new JTextField(dong.item().servicePrice()!=null?dong.item().servicePrice().stripTrailingZeros().toPlainString():"0");
        JTextField txtHeThongDanhSachDichVuBHYT=new JTextField(dong.item().insurancePrice()!=null?dong.item().insurancePrice().stripTrailingZeros().toPlainString():"0");
        JPanel pnlHeThongDanhSachDichVuBieuMau=new JPanel(new GridLayout(0,2,8,6));
        pnlHeThongDanhSachDichVuBieuMau.add(new JLabel("Dịch vụ:"));pnlHeThongDanhSachDichVuBieuMau.add(new JLabel(dong.item().code()+" - "+dong.item().name()));
        pnlHeThongDanhSachDichVuBieuMau.add(new JLabel("Đơn giá dịch vụ (VNĐ):"));pnlHeThongDanhSachDichVuBieuMau.add(txtHeThongDanhSachDichVuGia);
        pnlHeThongDanhSachDichVuBieuMau.add(new JLabel("Đơn giá BHYT (VNĐ):"));pnlHeThongDanhSachDichVuBieuMau.add(txtHeThongDanhSachDichVuBHYT);
        if(JOptionPane.showConfirmDialog(this,pnlHeThongDanhSachDichVuBieuMau,"Cập Nhật Giá Dịch Vụ",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        try {
            UngDungHandlerFactory.getDanhMucDichVuKyThuatHandler().updateGiaDichVu(dong.item().id(),
                    new java.math.BigDecimal(txtHeThongDanhSachDichVuGia.getText().trim().replace(",", "")),
                    new java.math.BigDecimal(txtHeThongDanhSachDichVuBHYT.getText().trim().replace(",", "")));
            daSua=false;refreshData();message("Đã cập nhật bảng giá dịch vụ "+dong.item().code()+".");
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"Không cập nhật được giá dịch vụ: "+ex.getMessage(),"Lỗi CSDL",JOptionPane.ERROR_MESSAGE);}
    }
    // Hiển thị chi tiết
    private void openChiTietDichVuKyThuat(){
        int chiSo=giaoDien.tblHeThongDichVuDanhMuc.getSelectedRow();if(chiSo<0)return;var dong=moHinhThanhVien.row(chiSo);
        if(dong.item()==null){moHinhThanhVien.toggle(chiSo);return;}
        boChinhSuaThanhVien.openHopThoaiSuaCauHinhDichVuKyThuat(dong.item(),updated->{
            moHinhThanhVien.replace(moHinhThanhVien.entries().stream().map(item->item.id()==updated.id()?DichVuHang.from(updated):item).toList());lanSua++;
            rebuildTree();int daChon=moHinhThanhVien.indexOf(String.valueOf(updated.id()));if(daChon>=0)giaoDien.tblHeThongDichVuDanhMuc.setRowSelectionInterval(daChon,daChon);
            message("Đã cập nhật dịch vụ "+updated.value("code")+".");
        });
    }
    // Hiển thị thông báo
    private void message(String value){giaoDien.lblHeThongDichVuDanhMucTrangThaiVien2.setText(value);revalidate();}
    // Lấy danh mục giao diện
    @Override public void onHide(){if(boTai!=null)boTai.cancel(true);dangTaiThanhVien=false;}
    @Override public boolean canClose(){return !daSua||(!GraphicsEnvironment.isHeadless()&&JOptionPane.showConfirmDialog(this,"Đóng mà chưa lưu thứ tự mới?","Danh sách dịch vụ",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION);}
    public DichVuDanhMucBoCuc getCatalogUi(){return giaoDien;}
    // Lấy danh mục mô hình dữ liệu
    public DichVuDanhMucMoHinh getCatalogModel(){return moHinhThanhVien;}
}
