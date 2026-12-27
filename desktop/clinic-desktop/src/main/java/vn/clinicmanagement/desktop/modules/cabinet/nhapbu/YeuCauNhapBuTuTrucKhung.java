package vn.clinicmanagement.desktop.modules.cabinet.nhapbu;

import vn.clinicmanagement.application.cabinet.handler.TuTrucVatTuHandler;
import vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuManHinh;

import vn.clinicmanagement.application.cabinet.DeXuatNhapBuTuTruc;

import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.*;
import java.util.List;

/** Nội dung cửa sổ lập yêu cầu nhập bù tủ trực. */
final class YeuCauNhapBuTuTrucKhung extends JPanel {
    static final String TIEU_DE = "Lập yêu cầu nhập bù tủ trực";
    private final ITuTrucRepository duLieuThanhVien;
    private final Kho tuTrucThanhVien;
    private final Runnable daLuuThanhVien;
    final JComboBox<Kho> cmpTuTrucYeuCauNhapBuNguon=new JComboBox<>();
    final JTextField txtTuTrucYeuCauNhapBuGhiChu=new JTextField();
    final JLabel lblTuTrucYeuCauNhapBuDangTaiKhoCap=new JLabel("Đang tải kho cấp…");
    final JToggleButton tgbTuTrucYeuCauNhapBuPhanTuTatCa = new JToggleButton("Tất cả", true);
    final JToggleButton tgbTuTrucYeuCauNhapBuHoaChat = new JToggleButton("Hóa chất");
    final JToggleButton tgbTuTrucYeuCauNhapBuVatTu2 = new JToggleButton("Vật tư");
    final JButton btnTuTrucYeuCauNhapBuLuuYeuCau=new JButton("Lưu yêu cầu");
    private final JButton btnTuTrucYeuCauNhapBuDong = new JButton("Đóng");
    final JButton btnTuTrucYeuCauNhapBuGoiYCoSo=new JButton("Gợi ý cơ số");
    final JButton btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat=new JButton("Cấu hình min / target / max");
    final DefaultTableModel moHinhThanhVien=new DefaultTableModel(new String[]{"Mã vật tư","Tên vật tư","Đơn vị","Số lô","Hạn dùng","Tồn kho cấp","Nhu cầu hao phí còn bù","Số lượng yêu cầu"},0){
        @Override public boolean isCellEditable(int row,int column){return column==7;}
    };
    final JTable tblTuTrucYeuCauNhapBu=TuTrucVatTuManHinh.grid(moHinhThanhVien);
    private final TableRowSorter<DefaultTableModel> boSapXepThanhVien = new TableRowSorter<>(moHinhThanhVien);
    private List<Lo> cacLoThanhVien=List.of();
    private Map<Integer,DinhMucTuTruc> dinhMucTheoMatHang=Map.of();
    private Map<Integer,BigDecimal> tuTrucTonKhoTheoPhanTu=Map.of();
    private Map<Integer,List<NhuCauBu>> nhuCauTheoPhanTu=Map.of();
    private int theHeThanhVien;
    private boolean daGiaiPhong, dangLuu;
    private final UUID khoaThaoTac=UUID.randomUUID();
    private final String phienThanhVien;

    static void openTuTrucVatTuKhungYeuCauNhapBu(Window owner, ITuTrucRepository data, Kho cabinet, Runnable saved) {
        if (GraphicsEnvironment.isHeadless()) return;
        JDialog hopThoai = new JDialog(owner, TIEU_DE + " — " + cabinet.ten(), Dialog.ModalityType.DOCUMENT_MODAL);
        var cmpTuTrucYeuCauNhapBuBieuMau = new YeuCauNhapBuTuTrucKhung(data, cabinet, () -> {
            hopThoai.dispose();
            saved.run();
        });
        hopThoai.setContentPane(cmpTuTrucYeuCauNhapBuBieuMau);
        hopThoai.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        hopThoai.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { if (!cmpTuTrucYeuCauNhapBuBieuMau.dangLuu) hopThoai.dispose(); }
            @Override public void windowClosed(WindowEvent event) { cmpTuTrucYeuCauNhapBuBieuMau.dispose(); }
        });
        Rectangle manHinh = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        hopThoai.setSize(Math.min(1180, manHinh.width), Math.min(650, manHinh.height));
        hopThoai.setLocationRelativeTo(owner);
        hopThoai.setVisible(true);
    }

    YeuCauNhapBuTuTrucKhung(ITuTrucRepository data,Kho cabinet,Runnable saved){
        super(new BorderLayout(0,3));this.duLieuThanhVien=data;this.tuTrucThanhVien=cabinet;this.daLuuThanhVien=saved;
        var nguCanh=KhamBenhPhienNguCanh.current();phienThanhVien=nguCanh==null?"":nguCanh.idPhien().toString();
        JPanel pnlTuTrucYeuCauNhapBuTruong=new JPanel(new BorderLayout(8,0));pnlTuTrucYeuCauNhapBuTruong.setBorder(BorderFactory.createEmptyBorder(4,6,4,6));
        JPanel pnlTuTrucYeuCauNhapBuKho2=new JPanel(new BorderLayout(6,0));
        var lblTuTrucYeuCauNhapBuKhoCap=new JLabel("Kho cấp:");lblTuTrucYeuCauNhapBuKhoCap.setFont(UngDungPhongChu.THAN_DAM);pnlTuTrucYeuCauNhapBuKho2.add(lblTuTrucYeuCauNhapBuKhoCap,BorderLayout.WEST);
        cmpTuTrucYeuCauNhapBuNguon.setName("tuTrucKhoCap");cmpTuTrucYeuCauNhapBuNguon.setFont(UngDungPhongChu.THAN);cmpTuTrucYeuCauNhapBuNguon.setPreferredSize(new Dimension(220,26));pnlTuTrucYeuCauNhapBuKho2.add(cmpTuTrucYeuCauNhapBuNguon);
        pnlTuTrucYeuCauNhapBuTruong.add(pnlTuTrucYeuCauNhapBuKho2,BorderLayout.WEST);
        JPanel pnlTuTrucYeuCauNhapBuMoTa=new JPanel(new BorderLayout(6,0));
        var lblTuTrucYeuCauNhapBuGhiChu=new JLabel("Ghi chú:");lblTuTrucYeuCauNhapBuGhiChu.setFont(UngDungPhongChu.THAN_DAM);pnlTuTrucYeuCauNhapBuMoTa.add(lblTuTrucYeuCauNhapBuGhiChu,BorderLayout.WEST);
        txtTuTrucYeuCauNhapBuGhiChu.setFont(UngDungPhongChu.THAN);txtTuTrucYeuCauNhapBuGhiChu.setPreferredSize(new Dimension(txtTuTrucYeuCauNhapBuGhiChu.getPreferredSize().width,26));pnlTuTrucYeuCauNhapBuMoTa.add(txtTuTrucYeuCauNhapBuGhiChu);pnlTuTrucYeuCauNhapBuTruong.add(pnlTuTrucYeuCauNhapBuMoTa);
        JPanel pnlTuTrucYeuCauNhapBuBoLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        ButtonGroup nhomBoLoc = new ButtonGroup();
        for (var tgbTuTrucYeuCauNhapBuNut : List.of(tgbTuTrucYeuCauNhapBuPhanTuTatCa, tgbTuTrucYeuCauNhapBuHoaChat, tgbTuTrucYeuCauNhapBuVatTu2)) {
            tgbTuTrucYeuCauNhapBuNut.setFont(UngDungPhongChu.THAN);
            nhomBoLoc.add(tgbTuTrucYeuCauNhapBuNut);
            pnlTuTrucYeuCauNhapBuBoLoc.add(tgbTuTrucYeuCauNhapBuNut);
        }
        tgbTuTrucYeuCauNhapBuPhanTuTatCa.addActionListener(e -> locTuTrucVatTuYeuCauNhapBu(null));
        tgbTuTrucYeuCauNhapBuHoaChat.addActionListener(e -> locTuTrucVatTuYeuCauNhapBu(LoaiVatTuNhapBu.HOA_CHAT));
        tgbTuTrucYeuCauNhapBuVatTu2.addActionListener(e -> locTuTrucVatTuYeuCauNhapBu(LoaiVatTuNhapBu.VAT_TU));
        JPanel pnlTuTrucYeuCauNhapBuTieuDe = new JPanel(new BorderLayout());
        pnlTuTrucYeuCauNhapBuTieuDe.add(pnlTuTrucYeuCauNhapBuTruong, BorderLayout.NORTH);
        pnlTuTrucYeuCauNhapBuTieuDe.add(pnlTuTrucYeuCauNhapBuBoLoc, BorderLayout.SOUTH);
        add(pnlTuTrucYeuCauNhapBuTieuDe, BorderLayout.NORTH);

        tblTuTrucYeuCauNhapBu.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tblTuTrucYeuCauNhapBu.setRowSorter(boSapXepThanhVien);
        int[] cacDoRong={95,270,72,114,100,105,175,135};
        for(int i=0;i<cacDoRong.length&&i<tblTuTrucYeuCauNhapBu.getColumnCount();i++){
            boSapXepThanhVien.setSortable(i, false);
            tblTuTrucYeuCauNhapBu.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);
            tblTuTrucYeuCauNhapBu.getColumnModel().getColumn(i).setWidth(cacDoRong[i]);
        }
        var rdrTuTrucYeuCauNhapBuGiua=new javax.swing.table.DefaultTableCellRenderer();rdrTuTrucYeuCauNhapBuGiua.setHorizontalAlignment(SwingConstants.CENTER);
        var rdrTuTrucYeuCauNhapBuPhai=new javax.swing.table.DefaultTableCellRenderer();rdrTuTrucYeuCauNhapBuPhai.setHorizontalAlignment(SwingConstants.RIGHT);
        tblTuTrucYeuCauNhapBu.getColumnModel().getColumn(0).setCellRenderer(rdrTuTrucYeuCauNhapBuGiua);
        tblTuTrucYeuCauNhapBu.getColumnModel().getColumn(2).setCellRenderer(rdrTuTrucYeuCauNhapBuGiua);
        tblTuTrucYeuCauNhapBu.getColumnModel().getColumn(3).setCellRenderer(rdrTuTrucYeuCauNhapBuGiua);
        tblTuTrucYeuCauNhapBu.getColumnModel().getColumn(4).setCellRenderer(rdrTuTrucYeuCauNhapBuGiua);
        tblTuTrucYeuCauNhapBu.getColumnModel().getColumn(5).setCellRenderer(rdrTuTrucYeuCauNhapBuPhai);
        tblTuTrucYeuCauNhapBu.getColumnModel().getColumn(6).setCellRenderer(rdrTuTrucYeuCauNhapBuPhai);
        tblTuTrucYeuCauNhapBu.getColumnModel().getColumn(7).setCellRenderer(rdrTuTrucYeuCauNhapBuPhai);

        add(TuTrucVatTuManHinh.scrollFor(tblTuTrucYeuCauNhapBu));
        JPanel pnlTuTrucYeuCauNhapBuChanTrang=new JPanel(new BorderLayout(8,0));pnlTuTrucYeuCauNhapBuChanTrang.setBorder(BorderFactory.createEmptyBorder(3,6,4,6));
        lblTuTrucYeuCauNhapBuDangTaiKhoCap.setFont(UngDungPhongChu.NHO);pnlTuTrucYeuCauNhapBuChanTrang.add(lblTuTrucYeuCauNhapBuDangTaiKhoCap);
        btnTuTrucYeuCauNhapBuLuuYeuCau.setFont(UngDungPhongChu.THAN_DAM);btnTuTrucYeuCauNhapBuLuuYeuCau.setPreferredSize(new Dimension(145,26));
        JPanel pnlTuTrucYeuCauNhapBuHanhDong=new JPanel(new FlowLayout(FlowLayout.RIGHT,5,0));pnlTuTrucYeuCauNhapBuHanhDong.setOpaque(false);
        btnTuTrucYeuCauNhapBuGoiYCoSo.setFont(UngDungPhongChu.NHO);btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setFont(UngDungPhongChu.NHO);
        btnTuTrucYeuCauNhapBuDong.setFont(UngDungPhongChu.NHO);
        btnTuTrucYeuCauNhapBuDong.addActionListener(e -> {
            Window hopThoai = SwingUtilities.getWindowAncestor(this);
            if (!dangLuu && hopThoai instanceof JDialog) hopThoai.dispose();
        });
        pnlTuTrucYeuCauNhapBuHanhDong.add(btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat);pnlTuTrucYeuCauNhapBuHanhDong.add(btnTuTrucYeuCauNhapBuGoiYCoSo);pnlTuTrucYeuCauNhapBuHanhDong.add(btnTuTrucYeuCauNhapBuLuuYeuCau);pnlTuTrucYeuCauNhapBuHanhDong.add(btnTuTrucYeuCauNhapBuDong);pnlTuTrucYeuCauNhapBuChanTrang.add(pnlTuTrucYeuCauNhapBuHanhDong,BorderLayout.EAST);add(pnlTuTrucYeuCauNhapBuChanTrang,BorderLayout.SOUTH);
        moHinhThanhVien.addTableModelListener(e -> {
            if (e.getColumn() == 7) updateRequestCount();
        });
        btnTuTrucYeuCauNhapBuLuuYeuCau.setEnabled(false);btnTuTrucYeuCauNhapBuGoiYCoSo.setEnabled(false);btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(false);
        btnTuTrucYeuCauNhapBuLuuYeuCau.addActionListener(e->sendTuTrucVatTuYeuCauNhapBu());btnTuTrucYeuCauNhapBuGoiYCoSo.addActionListener(e->applyTuTrucVatTuGoiYNhapBu());btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.addActionListener(e->editPar());
        cmpTuTrucYeuCauNhapBuNguon.addActionListener(e->{if (cmpTuTrucYeuCauNhapBuNguon.isEnabled()) loadTuTrucVatTuLoHangNhapBu();});
        if(nguCanh==null){lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Vui lòng đăng nhập lại.");return;}
        btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(true);
        TuTrucVatTuManHinh.async(()->new TuTrucVatTuHandler(data).getDanhSachKhoCapVatTu(nguCanh),warehouses->{if(!active())return;
            cmpTuTrucYeuCauNhapBuNguon.setEnabled(false);
            cmpTuTrucYeuCauNhapBuNguon.setModel(new DefaultComboBoxModel<>(warehouses.toArray(Kho[]::new)));
            warehouses.stream().filter(w -> "KHO_TONG".equals(w.loai())).findFirst().ifPresent(cmpTuTrucYeuCauNhapBuNguon::setSelectedItem);
            cmpTuTrucYeuCauNhapBuNguon.setEnabled(true);
            if(warehouses.isEmpty())lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Chưa có kho cấp đang hoạt động trong cơ sở.");
            else loadTuTrucVatTuLoHangNhapBu();
        },error->{if(active())lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Không tải được danh sách kho cấp. Đóng và mở lại Nhập bù để thử lại.");});
    }
    // Xử lý đang hoạt động
    private boolean active(){return !daGiaiPhong&&TuTrucVatTuManHinh.current(phienThanhVien);}
    // Đóng cửa sổ và giải phóng tài nguyên
    void dispose(){daGiaiPhong=true;++theHeThanhVien;}
    // Tải batches
    private void loadTuTrucVatTuLoHangNhapBu(){
        if(!active()||dangLuu)return;var kho2=(Kho)cmpTuTrucYeuCauNhapBuNguon.getSelectedItem();if(kho2==null)return;
        int maXacThuc=++theHeThanhVien;var nguCanh=KhamBenhPhienNguCanh.current();cacLoThanhVien=List.of();moHinhThanhVien.setRowCount(0);btnTuTrucYeuCauNhapBuLuuYeuCau.setEnabled(false);
        updateRequestCount();
        dinhMucTheoMatHang = Map.of(); tuTrucTonKhoTheoPhanTu = Map.of(); nhuCauTheoPhanTu = Map.of();
        btnTuTrucYeuCauNhapBuGoiYCoSo.setEnabled(false);
        lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Đang tải tồn kho cấp…");
        TuTrucVatTuManHinh.async(()->new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachLoTonKho(nguCanh,kho2.id()),stock->{if(!active()||maXacThuc!=theHeThanhVien)return;
            LocalDate homNay = LocalDate.now();
            cacLoThanhVien=stock.stream().filter(b -> b.phanLoaiNhapBu() != null
                    && b.hanSuDung() != null && !b.hanSuDung().isBefore(homNay)).toList();
            for(var b:cacLoThanhVien)moHinhThanhVien.addRow(new Object[]{b.ma(),b.ten(),b.donVi(),b.lo(),b.hanSuDung(),b.soLuong(),BigDecimal.ZERO,BigDecimal.ZERO});
            btnTuTrucYeuCauNhapBuLuuYeuCau.setEnabled(!cacLoThanhVien.isEmpty());btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(true);
            lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText(cacLoThanhVien.isEmpty()?"Kho cấp chưa có hóa chất hoặc vật tư còn hạn.":"Nhập số lượng yêu cầu cho vật tư cần bù.");
            loadTuTrucVatTuDuLieuParNhapBu(maXacThuc,nguCanh);
        },error->{if(active()&&maXacThuc==theHeThanhVien)lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Không tải được tồn kho cấp. Chọn lại kho để thử lại.");});
    }

    private void locTuTrucVatTuYeuCauNhapBu(LoaiVatTuNhapBu category) {
        if (tblTuTrucYeuCauNhapBu.isEditing()) tblTuTrucYeuCauNhapBu.getCellEditor().stopCellEditing();
        boSapXepThanhVien.setRowFilter(category == null ? null : new RowFilter<DefaultTableModel, Integer>() {
            @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> row) {
                return cacLoThanhVien.get(row.getIdentifier()).phanLoaiNhapBu() == category;
            }
        });
        btnTuTrucYeuCauNhapBuGoiYCoSo.setEnabled(!dangLuu && !dinhMucTheoMatHang.isEmpty() && tblTuTrucYeuCauNhapBu.getRowCount() > 0);
    }

    private void updateRequestCount() {
        int soLuong = 0;
        for (int dong = 0; dong < moHinhThanhVien.getRowCount(); dong++) {
            try {
                if (decimal(moHinhThanhVien.getValueAt(dong, 7)).signum() > 0) soLuong++;
            } catch (NumberFormatException ignored) {
                // Invalid quantities are reported when the request is submitted.
            }
        }
        btnTuTrucYeuCauNhapBuLuuYeuCau.setText(soLuong == 0 ? "Lưu yêu cầu" : "Lưu yêu cầu (" + soLuong + ")");
    }
    // Gửi
    private void sendTuTrucVatTuYeuCauNhapBu(){
        if(!active()||dangLuu)return;
        if(tblTuTrucYeuCauNhapBu.isEditing()&&!tblTuTrucYeuCauNhapBu.getCellEditor().stopCellEditing())return;
        Map<Integer,BigDecimal> daYeuCauTheoPhanTu=new LinkedHashMap<>();
        Map<Integer,BigDecimal> khaDungTheoPhanTu=new LinkedHashMap<>();
        try{for(int r=0;r<moHinhThanhVien.getRowCount();r++){
            BigDecimal soLuong2=new BigDecimal(String.valueOf(moHinhThanhVien.getValueAt(r,7)).trim().replace(',','.'));
            if(soLuong2.signum()<0||soLuong2.scale()>4||soLuong2.compareTo(cacLoThanhVien.get(r).soLuong())>0)throw new IllegalArgumentException();
            int maMatHang=cacLoThanhVien.get(r).idMatHang();
            if(soLuong2.signum()>0)daYeuCauTheoPhanTu.merge(maMatHang,soLuong2,BigDecimal::add);
            khaDungTheoPhanTu.merge(maMatHang,cacLoThanhVien.get(r).soLuong(),BigDecimal::add);
        }}catch(IllegalArgumentException ex){lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Số lượng phải từ 0 đến tồn kho cấp, tối đa 4 số lẻ.");return;}
        if(daYeuCauTheoPhanTu.isEmpty()){lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Nhập số lượng cần bù cho ít nhất một vật tư.");return;}
        if(daYeuCauTheoPhanTu.entrySet().stream().anyMatch(e->e.getValue().compareTo(khaDungTheoPhanTu.getOrDefault(e.getKey(),BigDecimal.ZERO))>0)){
            lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Tổng số lượng một vật tư không được vượt tồn khả dụng kho cấp.");return;
        }
        List<DongYeuCau> cacDongChiTiet = DeXuatNhapBuTuTruc.allocate(daYeuCauTheoPhanTu, nhuCauTheoPhanTu);
        if(txtTuTrucYeuCauNhapBuGhiChu.getText().length()>400){lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Ghi chú tối đa 400 ký tự.");return;}
        var kho2=(Kho)cmpTuTrucYeuCauNhapBuNguon.getSelectedItem();if(kho2==null)return;
        var yeuCau=new YeuCau(tuTrucThanhVien.id(),kho2.id(),txtTuTrucYeuCauNhapBuGhiChu.getText().trim(),cacDongChiTiet,KhamBenhPhienNguCanh.current(),khoaThaoTac);
        dangLuu=true;btnTuTrucYeuCauNhapBuLuuYeuCau.setEnabled(false);cmpTuTrucYeuCauNhapBuNguon.setEnabled(false);txtTuTrucYeuCauNhapBuGhiChu.setEnabled(false);tblTuTrucYeuCauNhapBu.setEnabled(false);
        btnTuTrucYeuCauNhapBuDong.setEnabled(false); btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(false); btnTuTrucYeuCauNhapBuGoiYCoSo.setEnabled(false);
        lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Đang lưu yêu cầu…");
        TuTrucVatTuManHinh.async(()->new TuTrucVatTuHandler(duLieuThanhVien).createYeuCauNhapBuTuTruc(yeuCau),result->{if(!active())return;
            if(result.isSuccess()){daLuuThanhVien.run();return;}
            openKhoaTuTrucVatTuYeuCauNhapBu();lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText(result.getError().map(e->e.thongDiep()).orElse("Không lưu được yêu cầu."));
        },error->{if(active()){openKhoaTuTrucVatTuYeuCauNhapBu();lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Chưa xác nhận được kết quả lưu. Kiểm tra lại danh sách phiếu trước khi lập tiếp.");}});
    }
    private record ParData(List<DinhMucTuTruc> par,List<Lo> stock,List<NhuCauBu> demands){}
    // Tải định mức tủ trực dữ liệu
    private void loadTuTrucVatTuDuLieuParNhapBu(int token,vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh context){
        TuTrucVatTuManHinh.async(()->new ParData(new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachDinhMucTuTruc(context,tuTrucThanhVien.id()),new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachLoTonKho(context,tuTrucThanhVien.id()),new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachNhuCauNhapBuKhaDung(context,tuTrucThanhVien.id())),result->{
            if(!active()||token!=theHeThanhVien)return;
            Map<Integer,DinhMucTuTruc> dinhMucTheoVatTu=new HashMap<>();result.par().forEach(p->dinhMucTheoVatTu.put(p.idMatHang(),p));dinhMucTheoMatHang=Map.copyOf(dinhMucTheoVatTu);
            Map<Integer,List<NhuCauBu>> cacNhuCau=new HashMap<>();result.demands().forEach(d->cacNhuCau.computeIfAbsent(d.idMatHang(),ignored->new ArrayList<>()).add(d));nhuCauTheoPhanTu=Map.copyOf(cacNhuCau);
            for(int dong=0;dong<cacLoThanhVien.size();dong++){BigDecimal khaDung=nhuCauTheoPhanTu.getOrDefault(cacLoThanhVien.get(dong).idMatHang(),List.of()).stream().map(NhuCauBu::soLuongKhaDung).reduce(BigDecimal.ZERO,BigDecimal::add);moHinhThanhVien.setValueAt(khaDung,dong,6);}
            Map<Integer,BigDecimal> cacTong=new HashMap<>();for(var lo:result.stock())if(lo.hanSuDung()!=null&&!lo.hanSuDung().isBefore(LocalDate.now()))cacTong.merge(lo.idMatHang(),lo.soLuong(),BigDecimal::add);
            tuTrucTonKhoTheoPhanTu=Map.copyOf(cacTong);btnTuTrucYeuCauNhapBuGoiYCoSo.setEnabled(!dangLuu && !dinhMucTheoMatHang.isEmpty() && tblTuTrucYeuCauNhapBu.getRowCount() > 0);
        },error->{if(active()&&token==theHeThanhVien){dinhMucTheoMatHang=Map.of();tuTrucTonKhoTheoPhanTu=Map.of();btnTuTrucYeuCauNhapBuGoiYCoSo.setEnabled(false);}});
    }
    // Áp dụng suggestions
    private void applyTuTrucVatTuGoiYNhapBu(){
        if(!active()||dangLuu||tblTuTrucYeuCauNhapBu.getRowCount()==0)return;
        var cacSoLuong = DeXuatNhapBuTuTruc.suggest(dinhMucTheoMatHang, tuTrucTonKhoTheoPhanTu, cacLoThanhVien);
        for (int dong = 0; dong < tblTuTrucYeuCauNhapBu.getRowCount(); dong++) {
            int dongMoHinh = tblTuTrucYeuCauNhapBu.convertRowIndexToModel(dong);
            moHinhThanhVien.setValueAt(cacSoLuong.get(dongMoHinh), dongMoHinh, 7);
        }
        lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Đã điền lượng gợi ý theo target và tồn tủ khả dụng; kiểm tra lại trước khi lưu.");
    }
    // Sửa định mức tủ trực
    private void editPar(){
        if(!active())return;var nguCanh=KhamBenhPhienNguCanh.current();if(nguCanh==null)return;
        btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(false);lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Đang tải danh mục vật tư…");
        TuTrucVatTuManHinh.async(()->new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachVatTuDangHoatDong(nguCanh),items->{
            if(!active())return;btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(!dangLuu);
            if (!dangLuu) {
                lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Cấu hình cơ số tủ trực.");
                openTuTrucVatTuChinhSuaMucPar(items.stream().filter(i -> i.phanLoaiNhapBu() != null).toList(),nguCanh);
            }
        },error->{if(active()){btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(true);lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Không tải được danh mục vật tư.");}});
    }
    // Hiển thị định mức tủ trực bộ sửa ô
    private void openTuTrucVatTuChinhSuaMucPar(List<Lo> items,vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh context){
        if(items.isEmpty()){lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Chưa có vật tư hoạt động trong danh mục.");return;}
        DefaultTableModel moHinhBangDinhMuc=new DefaultTableModel(new String[]{"Mã vật tư","Tên vật tư","Đơn vị","Min","Target","Max"},0){
            @Override public boolean isCellEditable(int row,int column){return column>=3;}
        };
        for(var phanTu:items){var p=dinhMucTheoMatHang.get(phanTu.idMatHang());moHinhBangDinhMuc.addRow(new Object[]{phanTu.ma(),phanTu.ten(),phanTu.donVi(),p==null?BigDecimal.ZERO:p.toiThieu(),p==null?BigDecimal.ZERO:p.mucTieu(),p==null?BigDecimal.ZERO:p.toiDa()});}
        JTable tblTuTrucYeuCauNhapBuDinhMuc=new JTable(moHinhBangDinhMuc);tblTuTrucYeuCauNhapBuDinhMuc.setRowHeight(23);tblTuTrucYeuCauNhapBuDinhMuc.setAutoCreateRowSorter(false);
        JPanel pnlTuTrucYeuCauNhapBuChua=new JPanel(new BorderLayout(0,6));pnlTuTrucYeuCauNhapBuChua.add(new JLabel("Cấu hình cơ số cho tủ trực đang chọn. Min ≤ target ≤ max."),BorderLayout.NORTH);pnlTuTrucYeuCauNhapBuChua.add(new JScrollPane(tblTuTrucYeuCauNhapBuDinhMuc));
        int ketQua=JOptionPane.showConfirmDialog(this,pnlTuTrucYeuCauNhapBuChua,"Cơ số tủ trực",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
        if(ketQua!=JOptionPane.OK_OPTION)return;if(tblTuTrucYeuCauNhapBuDinhMuc.isEditing()&&!tblTuTrucYeuCauNhapBuDinhMuc.getCellEditor().stopCellEditing())return;
        List<LuuDinhMuc> cacLenh=new ArrayList<>();
        try{for(int dong=0;dong<items.size();dong++){
            int maMatHang=items.get(dong).idMatHang();DinhMucTuTruc existing=dinhMucTheoMatHang.get(maMatHang);
            BigDecimal min=decimal(moHinhBangDinhMuc.getValueAt(dong,3)),dich=decimal(moHinhBangDinhMuc.getValueAt(dong,4)),max=decimal(moHinhBangDinhMuc.getValueAt(dong,5));
            cacLenh.add(new LuuDinhMuc(context,tuTrucThanhVien.id(),maMatHang,min,dich,max,existing==null?0:existing.phienBan()));
        }}catch(NumberFormatException ex){lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Cơ số phải là số hợp lệ, tối đa 4 số lẻ.");return;}
        btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(false);btnTuTrucYeuCauNhapBuGoiYCoSo.setEnabled(false);lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Đang lưu cơ số…");
        TuTrucVatTuManHinh.async(()->{List<vn.clinicmanagement.application.common.KetQua<DinhMucTuTruc>> daLuu=new ArrayList<>();for(var lenh:cacLenh)daLuu.add(new TuTrucVatTuHandler(duLieuThanhVien).saveDinhMucTuTruc(lenh));return daLuu;},saved->{
            if(!active())return;btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(true);boolean ok=saved.stream().allMatch(v->v!=null&&v.isSuccess());
            if(ok){lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Đã lưu cơ số.");loadTuTrucVatTuDuLieuParNhapBu(theHeThanhVien,context);}else{lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Một số cơ số chưa lưu được. Kiểm tra quyền và tải lại trước khi sửa tiếp.");loadTuTrucVatTuDuLieuParNhapBu(theHeThanhVien,context);}
        },error->{if(active()){btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(true);lblTuTrucYeuCauNhapBuDangTaiKhoCap.setText("Không xác nhận được kết quả lưu cơ số. Tải lại trước khi thử lại.");}});
    }
    // Xử lý decimal
    private static BigDecimal decimal(Object value){BigDecimal d=new BigDecimal(Objects.toString(value,"").trim().replace(',','.'));if(d.signum()<0||d.scale()>4||d.precision()>18)throw new NumberFormatException();return d;}
    // Mở khóa
    private void openKhoaTuTrucVatTuYeuCauNhapBu(){
        dangLuu=false;btnTuTrucYeuCauNhapBuLuuYeuCau.setEnabled(true);cmpTuTrucYeuCauNhapBuNguon.setEnabled(true);txtTuTrucYeuCauNhapBuGhiChu.setEnabled(true);tblTuTrucYeuCauNhapBu.setEnabled(true);
        btnTuTrucYeuCauNhapBuDong.setEnabled(true);btnTuTrucYeuCauNhapBuCauHinhNhoNhatDichLonNhat.setEnabled(true);
        btnTuTrucYeuCauNhapBuGoiYCoSo.setEnabled(!dinhMucTheoMatHang.isEmpty() && tblTuTrucYeuCauNhapBu.getRowCount() > 0);
    }
}
