package vn.clinicmanagement.desktop.modules.print.reception;

import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong;
import vn.clinicmanagement.desktop.modules.reception.giaodien.TiepDonBieuTuong;
import javax.swing.*;
import javax.swing.border.*;
import javax.print.*;
import javax.print.attribute.*;
import javax.print.attribute.standard.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Cửa sổ xem trước theo mauphieudangkykhamIn.png; dữ liệu chỉ đến từ truy vấn lượt khám. */
public final class PhieuDangKyKhamXemTruocKhung extends JPanel {
    public static final String TEN_PHIEU = "Phiếu Đăng Ký Khám";
    private final PhieuDangKyKhamTrangIn taiLieuThanhVien;
    private final BooleanSupplier hoatDongPhien;
    private final java.util.function.Predicate<vn.clinicmanagement.domain.common.enums.HanhDongQuyen> kiemTraQuyen;
    private final JComboBox<PrintService> cmpInTiepDonPhieuDangKyKhamMayIn = new JComboBox<>();
    private final JComboBox<MediaTray> cmpInTiepDonPhieuDangKyKhamKhay = new JComboBox<>();
    private final JSpinner spnInTiepDonPhieuDangKyKhamBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JCheckBox chkInTiepDonPhieuDangKyKhamInTuDong = new JCheckBox("In tự động"), chkInTiepDonPhieuDangKyKhamInTiep = new JCheckBox("In tiếp"), chkInTiepDonPhieuDangKyKhamIn2Mat = new JCheckBox("In 2 mặt"), chkInTiepDonPhieuDangKyKhamIn5VaoKhayGiay = new JCheckBox("In A5 vào khay giấy A4");
    private final JComboBox<String> cmpInTiepDonPhieuDangKyKhamPhamVi = new JComboBox<>(new String[]{"In tất cả các trang", "Trang hiện tại", "Các trang chỉ định"});
    private final JTextField txtInTiepDonPhieuDangKyKhamTuoiBenhNhanKhoang = new JTextField();
    private final JComboBox<String> cmpInTiepDonPhieuDangKyKhamHuongGiay = new JComboBox<>(new String[]{"Chiều dọc", "Chiều ngang"});
    private final JComboBox<String> cmpInTiepDonPhieuDangKyKhamGiay = new JComboBox<>(new String[]{"A5 (148mm x 210mm)", "A4 (210mm x 297mm)"});
    private final JSpinner spnInTiepDonPhieuDangKyKhamTuoiBenhNhan;
    private final JSlider sldInTiepDonPhieuDangKyKhamThuPhong = new JSlider(25, 200, 100);
    private final JLabel lblInTiepDonPhieuDangKyKham100 = new JLabel("100%");
    private final Preview cmpInTiepDonPhieuDangKyKhamXemTruoc = new Preview();
    private final JButton btnInTiepDonPhieuDangKyKhamIn = new JButton("In", new PhieuInBieuTuong(false));
    private final JButton btnInTiepDonPhieuDangKyKhamPDF = new JButton("Pdf", new PhieuInBieuTuong(true));
    private boolean dangBanThanhVien;
    private boolean daDongThanhVien;
    private PageFormat dinhDangDaChon;
    private static final double XEM_TRUOC_TY_LE = 411.0 / (148 / 25.4 * 72);
    private static boolean caiDatTuDong, caiDatGiuMo;

    public PhieuDangKyKhamXemTruocKhung(PhieuDangKyKhamDTO data, BooleanSupplier activeSession, java.util.function.Predicate<vn.clinicmanagement.domain.common.enums.HanhDongQuyen> authorize) {
        this.taiLieuThanhVien = new PhieuDangKyKhamTrangIn(data); this.hoatDongPhien = activeSession; this.kiemTraQuyen = authorize;
        spnInTiepDonPhieuDangKyKhamTuoiBenhNhan = new JSpinner(new SpinnerNumberModel(1, 1, taiLieuThanhVien.pageCount(), 1));
        setLayout(new BorderLayout()); setBackground(new Color(248,248,248));
        add(sidebar(), BorderLayout.WEST);
        JScrollPane scrInTiepDonPhieuDangKyKhamCuon = new JScrollPane(cmpInTiepDonPhieuDangKyKhamXemTruoc); scrInTiepDonPhieuDangKyKhamCuon.setBorder(null); scrInTiepDonPhieuDangKyKhamCuon.getVerticalScrollBar().setUnitIncrement(20);
        add(scrInTiepDonPhieuDangKyKhamCuon, BorderLayout.CENTER); add(bottom(), BorderLayout.SOUTH);
        btnInTiepDonPhieuDangKyKhamIn.addActionListener(e -> printPhieuDangKyKham()); btnInTiepDonPhieuDangKyKhamPDF.addActionListener(e -> issuePdfPhieuDangKyKham());
        spnInTiepDonPhieuDangKyKhamTuoiBenhNhan.addChangeListener(e -> cmpInTiepDonPhieuDangKyKhamXemTruoc.repaint()); sldInTiepDonPhieuDangKyKhamThuPhong.addChangeListener(e -> updateXemTruocPhieuDangKyKham());
        cmpInTiepDonPhieuDangKyKhamGiay.addActionListener(e -> resetPaper()); cmpInTiepDonPhieuDangKyKhamHuongGiay.addActionListener(e -> resetPaper());
        chkInTiepDonPhieuDangKyKhamIn5VaoKhayGiay.addActionListener(e -> resetPaper());
        cmpInTiepDonPhieuDangKyKhamPhamVi.addActionListener(e -> txtInTiepDonPhieuDangKyKhamTuoiBenhNhanKhoang.setEnabled(cmpInTiepDonPhieuDangKyKhamPhamVi.getSelectedIndex() == 2)); txtInTiepDonPhieuDangKyKhamTuoiBenhNhanKhoang.setEnabled(false);
        cmpInTiepDonPhieuDangKyKhamMayIn.addActionListener(e -> updatePrinterOptions());
        chkInTiepDonPhieuDangKyKhamInTuDong.setSelected(caiDatTuDong); chkInTiepDonPhieuDangKyKhamInTiep.setSelected(caiDatGiuMo);
        chkInTiepDonPhieuDangKyKhamInTuDong.setToolTipText("Tự mở hộp thoại in cho những phiếu mở tiếp theo");
        chkInTiepDonPhieuDangKyKhamInTuDong.addActionListener(e -> caiDatTuDong = chkInTiepDonPhieuDangKyKhamInTuDong.isSelected());
        chkInTiepDonPhieuDangKyKhamInTiep.addActionListener(e -> caiDatGiuMo = chkInTiepDonPhieuDangKyKhamInTiep.isSelected());
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control P"), "print");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta P"), "print");
        getActionMap().put("print", new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { printPhieuDangKyKham(); } });
        loadPrinters(); updateXemTruocPhieuDangKyKham();
    }
    // Xử lý thanh bên
    private JPanel sidebar() {
        JPanel pnlInTiepDonPhieuDangKyKhamBen = new JPanel(null); pnlInTiepDonPhieuDangKyKhamBen.setPreferredSize(new Dimension(222,700)); pnlInTiepDonPhieuDangKyKhamBen.setBackground(new Color(248,248,248));
        pnlInTiepDonPhieuDangKyKhamBen.setBorder(new MatteBorder(0,0,0,1,Color.GRAY));
        btnInTiepDonPhieuDangKyKhamIn.setVerticalTextPosition(SwingConstants.BOTTOM); btnInTiepDonPhieuDangKyKhamIn.setHorizontalTextPosition(SwingConstants.CENTER); btnInTiepDonPhieuDangKyKhamIn.setFont(UngDungPhongChu.PHIEU_IN_NUT);
        btnInTiepDonPhieuDangKyKhamIn.setBorder(new LineBorder(new Color(95,85,185))); place(pnlInTiepDonPhieuDangKyKhamBen,btnInTiepDonPhieuDangKyKhamIn,6,7,116,90);
        place(pnlInTiepDonPhieuDangKyKhamBen,new JLabel("Bản in"),128,9,43,22); place(pnlInTiepDonPhieuDangKyKhamBen,spnInTiepDonPhieuDangKyKhamBanSao,172,7,42,24);
        place(pnlInTiepDonPhieuDangKyKhamBen,chkInTiepDonPhieuDangKyKhamInTuDong,128,48,91,25); place(pnlInTiepDonPhieuDangKyKhamBen,chkInTiepDonPhieuDangKyKhamInTiep,128,77,91,25);
        label(pnlInTiepDonPhieuDangKyKhamBen,"Máy In",6,110,true); place(pnlInTiepDonPhieuDangKyKhamBen,cmpInTiepDonPhieuDangKyKhamMayIn,6,137,207,24); place(pnlInTiepDonPhieuDangKyKhamBen,cmpInTiepDonPhieuDangKyKhamKhay,6,163,207,23);
        JButton btnInTiepDonPhieuDangKyKhamCauHinhMayIn = new JButton("<html><u>Cấu hình máy in</u></html>"); btnInTiepDonPhieuDangKyKhamCauHinhMayIn.setForeground(new Color(55,50,180)); btnInTiepDonPhieuDangKyKhamCauHinhMayIn.setBorderPainted(false); btnInTiepDonPhieuDangKyKhamCauHinhMayIn.setContentAreaFilled(false); btnInTiepDonPhieuDangKyKhamCauHinhMayIn.setMargin(new Insets(0,0,0,0)); btnInTiepDonPhieuDangKyKhamCauHinhMayIn.setFont(UngDungPhongChu.NHO);
        place(pnlInTiepDonPhieuDangKyKhamBen,btnInTiepDonPhieuDangKyKhamCauHinhMayIn,100,190,114,23); btnInTiepDonPhieuDangKyKhamCauHinhMayIn.addActionListener(e -> printerSettings());
        label(pnlInTiepDonPhieuDangKyKhamBen,"Tùy Chọn",6,228,true); place(pnlInTiepDonPhieuDangKyKhamBen,cmpInTiepDonPhieuDangKyKhamPhamVi,6,255,207,24);
        label(pnlInTiepDonPhieuDangKyKhamBen,"Trang in :",6,285,false); place(pnlInTiepDonPhieuDangKyKhamBen,txtInTiepDonPhieuDangKyKhamTuoiBenhNhanKhoang,80,280,133,24); place(pnlInTiepDonPhieuDangKyKhamBen,chkInTiepDonPhieuDangKyKhamIn2Mat,80,313,132,24);
        label(pnlInTiepDonPhieuDangKyKhamBen,"Chiều giấy",6,340,false); place(pnlInTiepDonPhieuDangKyKhamBen,cmpInTiepDonPhieuDangKyKhamHuongGiay,6,364,207,24);
        label(pnlInTiepDonPhieuDangKyKhamBen,"Khổ giấy",6,397,false); place(pnlInTiepDonPhieuDangKyKhamBen,cmpInTiepDonPhieuDangKyKhamGiay,6,422,207,24); place(pnlInTiepDonPhieuDangKyKhamBen,chkInTiepDonPhieuDangKyKhamIn5VaoKhayGiay,6,452,209,24);
        label(pnlInTiepDonPhieuDangKyKhamBen,"Xuất File…",6,485,true); btnInTiepDonPhieuDangKyKhamPDF.setVerticalTextPosition(SwingConstants.BOTTOM); btnInTiepDonPhieuDangKyKhamPDF.setHorizontalTextPosition(SwingConstants.CENTER); btnInTiepDonPhieuDangKyKhamPDF.setFont(UngDungPhongChu.PHIEU_IN_NUT);
        btnInTiepDonPhieuDangKyKhamPDF.setBorder(new LineBorder(new Color(95,85,185))); place(pnlInTiepDonPhieuDangKyKhamBen,btnInTiepDonPhieuDangKyKhamPDF,6,515,100,68);
        if (!taiLieuThanhVien.data().hasConfirmedPrice()) {
            JLabel lblInTiepDonPhieuDangKyKhamNoiDungCoGiaChotPhieu = new JLabel("<html>Chưa có giá chốt.<br>Phiếu chưa đủ thông tin phí.</html>"); lblInTiepDonPhieuDangKyKhamNoiDungCoGiaChotPhieu.setForeground(new Color(160,65,0));
            place(pnlInTiepDonPhieuDangKyKhamBen,lblInTiepDonPhieuDangKyKhamNoiDungCoGiaChotPhieu,6,600,205,45);
        }
        for (Component thanhPhan : pnlInTiepDonPhieuDangKyKhamBen.getComponents()) {
            if (thanhPhan != btnInTiepDonPhieuDangKyKhamIn && thanhPhan != btnInTiepDonPhieuDangKyKhamPDF) thanhPhan.setFont(thanhPhan instanceof JLabel && thanhPhan.getFont().isBold() ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
            if (thanhPhan instanceof JComponent cmpInTiepDonPhieuDangKyKhamThanhPhan) cmpInTiepDonPhieuDangKyKhamThanhPhan.setOpaque(!(thanhPhan instanceof JCheckBox) && cmpInTiepDonPhieuDangKyKhamThanhPhan.isOpaque());
        }
        btnInTiepDonPhieuDangKyKhamCauHinhMayIn.setFont(UngDungPhongChu.NHO);
        return pnlInTiepDonPhieuDangKyKhamBen;
    }
    // Đặt vị trí
    private static void place(JPanel pnlInTiepDonPhieuDangKyKhamKhung3, Component c, int x, int y, int w, int h) { c.setBounds(x,y,w,h); pnlInTiepDonPhieuDangKyKhamKhung3.add(c); }
    // Tạo nhãn
    private static void label(JPanel pnlInTiepDonPhieuDangKyKhamKhung2, String text, int x, int y, boolean bold) { JLabel lblInTiepDonPhieuDangKyKhamThongTin = new JLabel(text); lblInTiepDonPhieuDangKyKhamThongTin.setFont(bold ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN); place(pnlInTiepDonPhieuDangKyKhamKhung2,lblInTiepDonPhieuDangKyKhamThongTin,x,y,200,23); }
    // Xử lý phía dưới
    private JPanel bottom() {
        JPanel pnlInTiepDonPhieuDangKyKhamKhung = new JPanel(new BorderLayout()); pnlInTiepDonPhieuDangKyKhamKhung.setPreferredSize(new Dimension(1000,42)); pnlInTiepDonPhieuDangKyKhamKhung.setBorder(new MatteBorder(1,0,0,0,Color.GRAY));
        JPanel pnlInTiepDonPhieuDangKyKhamTrinhDon = new JPanel(new FlowLayout(FlowLayout.LEFT)); pnlInTiepDonPhieuDangKyKhamTrinhDon.setPreferredSize(new Dimension(222,42));
        JButton btnInTiepDonPhieuDangKyKhamTuyChon = new JButton(TiepDonBieuTuong.createMenuIcon()); btnInTiepDonPhieuDangKyKhamTuyChon.setToolTipText("Đóng cửa sổ xem trước"); btnInTiepDonPhieuDangKyKhamTuyChon.addActionListener(e -> close()); pnlInTiepDonPhieuDangKyKhamTrinhDon.add(btnInTiepDonPhieuDangKyKhamTuyChon); pnlInTiepDonPhieuDangKyKhamKhung.add(pnlInTiepDonPhieuDangKyKhamTrinhDon,BorderLayout.WEST);
        JPanel pnlInTiepDonPhieuDangKyKhamTrang = new JPanel(new FlowLayout(FlowLayout.LEFT,8,5)); JButton btnInTiepDonPhieuDangKyKhamTruoc = new JButton("◀"), btnInTiepDonPhieuDangKyKhamKeTiep = new JButton("▶");
        btnInTiepDonPhieuDangKyKhamTruoc.addActionListener(e -> spnInTiepDonPhieuDangKyKhamTuoiBenhNhan.setValue(Math.max(1,(int)spnInTiepDonPhieuDangKyKhamTuoiBenhNhan.getValue()-1))); btnInTiepDonPhieuDangKyKhamKeTiep.addActionListener(e -> spnInTiepDonPhieuDangKyKhamTuoiBenhNhan.setValue(Math.min(taiLieuThanhVien.pageCount(),(int)spnInTiepDonPhieuDangKyKhamTuoiBenhNhan.getValue()+1)));
        btnInTiepDonPhieuDangKyKhamTruoc.setEnabled(taiLieuThanhVien.pageCount()>1); btnInTiepDonPhieuDangKyKhamKeTiep.setEnabled(taiLieuThanhVien.pageCount()>1); pnlInTiepDonPhieuDangKyKhamTrang.add(btnInTiepDonPhieuDangKyKhamTruoc); pnlInTiepDonPhieuDangKyKhamTrang.add(spnInTiepDonPhieuDangKyKhamTuoiBenhNhan); pnlInTiepDonPhieuDangKyKhamTrang.add(new JLabel("/"+taiLieuThanhVien.pageCount())); pnlInTiepDonPhieuDangKyKhamTrang.add(btnInTiepDonPhieuDangKyKhamKeTiep); pnlInTiepDonPhieuDangKyKhamKhung.add(pnlInTiepDonPhieuDangKyKhamTrang,BorderLayout.CENTER);
        JPanel pnlInTiepDonPhieuDangKyKhamTyLe = new JPanel(new FlowLayout(FlowLayout.RIGHT)); JButton btnInTiepDonPhieuDangKyKhamTru=new JButton("−"), btnInTiepDonPhieuDangKyKhamCong=new JButton("+");
        btnInTiepDonPhieuDangKyKhamTru.addActionListener(e -> sldInTiepDonPhieuDangKyKhamThuPhong.setValue(sldInTiepDonPhieuDangKyKhamThuPhong.getValue()-10)); btnInTiepDonPhieuDangKyKhamCong.addActionListener(e -> sldInTiepDonPhieuDangKyKhamThuPhong.setValue(sldInTiepDonPhieuDangKyKhamThuPhong.getValue()+10));
        sldInTiepDonPhieuDangKyKhamThuPhong.setPreferredSize(new Dimension(265,25)); pnlInTiepDonPhieuDangKyKhamTyLe.add(lblInTiepDonPhieuDangKyKham100);pnlInTiepDonPhieuDangKyKhamTyLe.add(btnInTiepDonPhieuDangKyKhamTru);pnlInTiepDonPhieuDangKyKhamTyLe.add(sldInTiepDonPhieuDangKyKhamThuPhong);pnlInTiepDonPhieuDangKyKhamTyLe.add(btnInTiepDonPhieuDangKyKhamCong);pnlInTiepDonPhieuDangKyKhamKhung.add(pnlInTiepDonPhieuDangKyKhamTyLe,BorderLayout.EAST); return pnlInTiepDonPhieuDangKyKhamKhung;
    }
    // Tải danh sách máy in
    private void loadPrinters() {
        btnInTiepDonPhieuDangKyKhamIn.setEnabled(false);
        new SwingWorker<PrintService[],Void>() {
            @Override protected PrintService[] doInBackground() { return PrintServiceLookup.lookupPrintServices(null,null); }
            @Override protected void done() {
                try {
                    for (PrintService dichVu : get()) cmpInTiepDonPhieuDangKyKhamMayIn.addItem(dichVu);
                    cmpInTiepDonPhieuDangKyKhamMayIn.setRenderer(new DefaultListCellRenderer() { @Override public Component getListCellRendererComponent(JList<?> lstInTiepDonPhieuDangKyKhamDanhSach,Object value,int index,boolean selected,boolean focus) { return super.getListCellRendererComponent(lstInTiepDonPhieuDangKyKhamDanhSach,value instanceof PrintService s ? s.getName() : "Không có máy in",index,selected,focus); } });
                    PrintService uuTien=PrintServiceLookup.lookupDefaultPrintService(); if(uuTien!=null) cmpInTiepDonPhieuDangKyKhamMayIn.setSelectedItem(uuTien);
                    btnInTiepDonPhieuDangKyKhamIn.setEnabled(cmpInTiepDonPhieuDangKyKhamMayIn.getItemCount()>0); updatePrinterOptions();
                    if (chkInTiepDonPhieuDangKyKhamInTuDong.isSelected() && isShowing() && !daDongThanhVien && cmpInTiepDonPhieuDangKyKhamMayIn.getItemCount() > 0) printPhieuDangKyKham();
                } catch (Exception error) { btnInTiepDonPhieuDangKyKhamIn.setEnabled(false); }
            }
        }.execute();
    }
    // Cập nhật bộ in các tùy chọn
    private void updatePrinterOptions() {
        PrintService dichVu=(PrintService)cmpInTiepDonPhieuDangKyKhamMayIn.getSelectedItem(); cmpInTiepDonPhieuDangKyKhamKhay.removeAllItems(); cmpInTiepDonPhieuDangKyKhamKhay.addItem(null);
        if(dichVu!=null) {
            Object cacGiaTri=dichVu.getSupportedAttributeValues(Media.class,null,null);
            if(cacGiaTri instanceof Media[] phuongTien) for(Media giaTri:phuongTien) if(giaTri instanceof MediaTray khay2) cmpInTiepDonPhieuDangKyKhamKhay.addItem(khay2);
        }
        cmpInTiepDonPhieuDangKyKhamKhay.setEnabled(cmpInTiepDonPhieuDangKyKhamKhay.getItemCount()>1);
        chkInTiepDonPhieuDangKyKhamIn2Mat.setEnabled(dichVu!=null && dichVu.isAttributeValueSupported(Sides.DUPLEX,null,null));
        if(!chkInTiepDonPhieuDangKyKhamIn2Mat.isEnabled()) chkInTiepDonPhieuDangKyKhamIn2Mat.setSelected(false);
    }
    // Đặt lại paper
    private void resetPaper() { dinhDangDaChon = null; updateXemTruocPhieuDangKyKham(); }
    // Xử lý dimensions
    private double[] dimensions() {
        if (dinhDangDaChon != null) return new double[]{dinhDangDaChon.getWidth(), dinhDangDaChon.getHeight()};
        boolean a4=cmpInTiepDonPhieuDangKyKhamGiay.getSelectedIndex()==1 || chkInTiepDonPhieuDangKyKhamIn5VaoKhayGiay.isSelected();
        double w=(a4?210:148)/25.4*72,h=(a4?297:210)/25.4*72;
        return cmpInTiepDonPhieuDangKyKhamHuongGiay.getSelectedIndex()==0 ? new double[]{w,h} : new double[]{h,w};
    }
    // Xử lý trang format
    private PageFormat pageFormat() {
        if (dinhDangDaChon != null) return (PageFormat)dinhDangDaChon.clone();
        double[] kichThuoc=dimensions(); Paper trangTinh=new Paper(); trangTinh.setSize(kichThuoc[0],kichThuoc[1]); trangTinh.setImageableArea(0,0,kichThuoc[0],kichThuoc[1]); PageFormat dinhDang=new PageFormat();dinhDang.setPaper(trangTinh); return dinhDang;
    }
    // Phân tích các trang
    public static int[] parsePages(String value,int count) {
        TreeSet<Integer> ketQua=new TreeSet<>();
        for(String phan:value.trim().split(",")) {
            String[] cap=phan.trim().split("-",-1);
            if(cap.length>2) throw new IllegalArgumentException("Trang in không hợp lệ. Ví dụ: 1,3-5.");
            try { int dauTien=Integer.parseInt(cap[0].trim()),cuoi=cap.length==1?dauTien:Integer.parseInt(cap[1].trim());
                if(dauTien<1||cuoi<dauTien||cuoi>count) throw new NumberFormatException();
                for(int i=dauTien;i<=cuoi;i++) ketQua.add(i-1);
            } catch(NumberFormatException error) { throw new IllegalArgumentException("Trang in phải nằm trong khoảng 1 đến "+count+"."); }
        }
        return ketQua.stream().mapToInt(Integer::intValue).toArray();
    }
    // Xử lý đang chọn các trang
    private int[] selectedPages() {
        if(cmpInTiepDonPhieuDangKyKhamPhamVi.getSelectedIndex()==1) return new int[]{(int)spnInTiepDonPhieuDangKyKhamTuoiBenhNhan.getValue()-1};
        if(cmpInTiepDonPhieuDangKyKhamPhamVi.getSelectedIndex()==2) return parsePages(txtInTiepDonPhieuDangKyKhamTuoiBenhNhanKhoang.getText(),taiLieuThanhVien.pageCount());
        return java.util.stream.IntStream.range(0,taiLieuThanhVien.pageCount()).toArray();
    }
    // Xử lý allowed
    private boolean allowed() { if (daDongThanhVien) return false; if(hoatDongPhien.getAsBoolean()) return true; message("Phiên làm việc đã hết hạn. Vui lòng xác thực lại."); return false; }
    // Xử lý bộ in cài đặt
    private void printerSettings() {
        if(dangBanThanhVien || !allowed()) return;
        try { PrinterJob congViec=PrinterJob.getPrinterJob(); if(cmpInTiepDonPhieuDangKyKhamMayIn.getSelectedItem()!=null) congViec.setPrintService((PrintService)cmpInTiepDonPhieuDangKyKhamMayIn.getSelectedItem()); PageFormat daChon = congViec.pageDialog(pageFormat());
            boolean namNgang = daChon.getWidth() > daChon.getHeight();
            cmpInTiepDonPhieuDangKyKhamHuongGiay.setSelectedIndex(namNgang ? 1 : 0);
            cmpInTiepDonPhieuDangKyKhamGiay.setSelectedIndex(Math.max(daChon.getWidth(), daChon.getHeight()) > 700 ? 1 : 0);
            dinhDangDaChon = daChon; updateXemTruocPhieuDangKyKham(); }
        catch(PrinterException error) { message("Không thể mở cấu hình máy in."); }
    }
    // In document
    private void printPhieuDangKyKham() { requestAction(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.IN, this::preparePrint); }
    // Xuất file PDF
    private void issuePdfPhieuDangKyKham() { requestAction(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XUAT_FILE, this::prepareExport); }
    // Xử lý request thao tác
    private void requestAction(vn.clinicmanagement.domain.common.enums.HanhDongQuyen action, Runnable continuation) {
        if (dangBanThanhVien || !allowed()) return;
        dangBanThanhVien = true; btnInTiepDonPhieuDangKyKhamIn.setEnabled(false); btnInTiepDonPhieuDangKyKhamPDF.setEnabled(false);
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() { return kiemTraQuyen.test(action); }
            @Override protected void done() {
                dangBanThanhVien = false; btnInTiepDonPhieuDangKyKhamIn.setEnabled(cmpInTiepDonPhieuDangKyKhamMayIn.getItemCount() > 0); btnInTiepDonPhieuDangKyKhamPDF.setEnabled(true);
                try { if (!allowed()) return; if (!get()) { message("Không được phép in/xuất phiếu trong phạm vi hiện tại. Kiểm tra quyền In hoặc Xuất file của phân hệ tiếp đón."); return; } continuation.run(); }
                catch (Exception error) { message("Không thể kiểm tra quyền thao tác phiếu."); }
            }
        }.execute();
    }
    // Xử lý prepare in
    private void preparePrint() {
        if(dangBanThanhVien || !allowed()) return;
        if(cmpInTiepDonPhieuDangKyKhamMayIn.getSelectedItem()==null) { message("Chưa có máy in. Bạn có thể xuất PDF.");return; }
        try {
            int[] cacTrang=selectedPages(); PrinterJob congViec=PrinterJob.getPrinterJob(); congViec.setPrintService((PrintService)cmpInTiepDonPhieuDangKyKhamMayIn.getSelectedItem());
            congViec.setJobName("Phiếu khám - "+taiLieuThanhVien.data().maBenhNhan());
            PrintRequestAttributeSet cacThuocTinh=new HashPrintRequestAttributeSet(); cacThuocTinh.add(new Copies((int)spnInTiepDonPhieuDangKyKhamBanSao.getValue()));
            cacThuocTinh.add(chkInTiepDonPhieuDangKyKhamIn2Mat.isSelected()?Sides.DUPLEX:Sides.ONE_SIDED);
            cacThuocTinh.add(cmpInTiepDonPhieuDangKyKhamGiay.getSelectedIndex()==1 || chkInTiepDonPhieuDangKyKhamIn5VaoKhayGiay.isSelected()?MediaSizeName.ISO_A4:MediaSizeName.ISO_A5);
            cacThuocTinh.add(cmpInTiepDonPhieuDangKyKhamHuongGiay.getSelectedIndex()==0?OrientationRequested.PORTRAIT:OrientationRequested.LANDSCAPE);
            // Khay giấy chỉ áp dụng nếu người dùng chọn; khổ trang vẫn được xác định bởi PageFormat.
            if(cmpInTiepDonPhieuDangKyKhamKhay.getSelectedItem()!=null) cacThuocTinh.add((MediaTray)cmpInTiepDonPhieuDangKyKhamKhay.getSelectedItem());
            congViec.setPrintable((g,f,index) -> index>=cacTrang.length?Printable.NO_SUCH_PAGE:taiLieuThanhVien.print(g,f,cacTrang[index]),congViec.validatePage(pageFormat()));
            if(!congViec.printDialog(cacThuocTinh) || !allowed()) return;
            runTask(() -> { if (!daDongThanhVien && hoatDongPhien.getAsBoolean()) congViec.print(cacThuocTinh); else throw new IllegalStateException("Phiên không còn hiệu lực."); return null; },true,"Đã gửi phiếu tới máy in.");
        } catch(Exception error) { message(error instanceof IllegalArgumentException?error.getMessage():"Không thể chuẩn bị bản in."); }
    }
    // Xử lý prepare xuất
    private void prepareExport() {
        if(dangBanThanhVien || !allowed()) return;
        final int[] cacTrang; try { cacTrang=selectedPages(); } catch(IllegalArgumentException error) { message(error.getMessage()); return; }
        JFileChooser fchInTiepDonPhieuDangKyKhamBoChon=new JFileChooser(); fchInTiepDonPhieuDangKyKhamBoChon.setSelectedFile(new java.io.File("PhieuKham-"+taiLieuThanhVien.data().idLuotKham()+".pdf"));
        fchInTiepDonPhieuDangKyKhamBoChon.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Tài liệu PDF","pdf"));
        if(fchInTiepDonPhieuDangKyKhamBoChon.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION) return;
        Path tep=fchInTiepDonPhieuDangKyKhamBoChon.getSelectedFile().toPath(); if(!tep.toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) tep=Path.of(tep+".pdf");
        if(Files.exists(tep) && JOptionPane.showConfirmDialog(this,"Thay thế file PDF đã tồn tại?","Xuất PDF",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        if(!allowed()) return;
        final Path dauRa=tep; PageFormat dinhDang=pageFormat();
        runTask(() -> { PhieuDangKyKhamPdf.write(taiLieuThanhVien,dauRa,cacTrang,dinhDang); return null; },false,"Đã xuất PDF: "+dauRa);
    }
    // Chạy tác vụ
    private void runTask(java.util.concurrent.Callable<Void> task,boolean printing,String success) {
        dangBanThanhVien=true; btnInTiepDonPhieuDangKyKhamIn.setEnabled(false);btnInTiepDonPhieuDangKyKhamPDF.setEnabled(false);
        new SwingWorker<Void,Void>() {
            @Override protected Void doInBackground() throws Exception { return task.call(); }
            @Override protected void done() {
                dangBanThanhVien=false;btnInTiepDonPhieuDangKyKhamIn.setEnabled(cmpInTiepDonPhieuDangKyKhamMayIn.getItemCount()>0);btnInTiepDonPhieuDangKyKhamPDF.setEnabled(true);
                try {get(); if(printing && !chkInTiepDonPhieuDangKyKhamInTiep.isSelected()) close(); else message(success);}
                catch(Exception error) {message("Không thể hoàn tất "+(printing?"in phiếu. Kiểm tra máy in.":"xuất PDF. Kiểm tra đường dẫn và quyền ghi file."));}
            }
        }.execute();
    }
    // Cập nhật xem trước
    private void updateXemTruocPhieuDangKyKham() { lblInTiepDonPhieuDangKyKham100.setText(sldInTiepDonPhieuDangKyKhamThuPhong.getValue()+"%");double[] kichThuoc=dimensions();cmpInTiepDonPhieuDangKyKhamXemTruoc.setPreferredSize(new Dimension((int)(kichThuoc[0]*sldInTiepDonPhieuDangKyKhamThuPhong.getValue()/100.0*XEM_TRUOC_TY_LE)+120,(int)(kichThuoc[1]*sldInTiepDonPhieuDangKyKhamThuPhong.getValue()/100.0*XEM_TRUOC_TY_LE)+118));cmpInTiepDonPhieuDangKyKhamXemTruoc.revalidate();cmpInTiepDonPhieuDangKyKhamXemTruoc.repaint(); }
    // Hiển thị thông báo
    private void message(String text) { JOptionPane.showMessageDialog(this,text,"Phiếu đăng ký khám",JOptionPane.INFORMATION_MESSAGE); }
    // Đóng dữ liệu giao diện
    private void close() { daDongThanhVien = true; Window cuaSo=SwingUtilities.getWindowAncestor(this);if(cuaSo!=null) cuaSo.dispose(); }
    private final class Preview extends JPanel {
        Preview() {setBackground(new Color(248,248,248));}
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics); Graphics2D g=(Graphics2D)graphics.create();double[] kichThuoc=dimensions();double tyLe=sldInTiepDonPhieuDangKyKhamThuPhong.getValue()/100.0*XEM_TRUOC_TY_LE;
            int w=(int)(kichThuoc[0]*tyLe),h=(int)(kichThuoc[1]*tyLe),x=Math.max(12,(getWidth()-w)/2),y=60;
            g.setColor(Color.WHITE);g.fillRect(x,y,w,h);g.setColor(Color.BLACK);g.drawRect(x,y,w,h);
            Graphics2D noiDung = (Graphics2D) g.create();
            noiDung.translate(x,y); noiDung.scale(tyLe,tyLe);
            taiLieuThanhVien.print(noiDung,pageFormat(),(int)spnInTiepDonPhieuDangKyKhamTuoiBenhNhan.getValue()-1); noiDung.dispose();
            g.setColor(Color.BLACK); g.setStroke(new BasicStroke(1)); g.drawRect(x,y,w,h); g.dispose();
        }
    }
    // Mở dữ liệu giao diện
    public static JDialog openXemTruocPhieuDangKyKham(Window owner,PhieuDangKyKhamDTO data,BooleanSupplier active,java.util.function.Predicate<vn.clinicmanagement.domain.common.enums.HanhDongQuyen> authorize) {
        JDialog hopThoai=new JDialog(owner,"In — " + TEN_PHIEU + " — " + data.maBenhNhan(),Dialog.ModalityType.MODELESS);
        PhieuDangKyKhamXemTruocKhung cmpInTiepDonPhieuDangKyKhamDieuKhien=new PhieuDangKyKhamXemTruocKhung(data,active,authorize);hopThoai.setContentPane(cmpInTiepDonPhieuDangKyKhamDieuKhien);hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        Rectangle manHinh=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();hopThoai.setSize(Math.min(1440,manHinh.width),Math.min(770,manHinh.height));hopThoai.setLocationRelativeTo(owner);
        hopThoai.addWindowListener(new WindowAdapter(){@Override public void windowOpened(WindowEvent e){if(cmpInTiepDonPhieuDangKyKhamDieuKhien.chkInTiepDonPhieuDangKyKhamInTuDong.isSelected() && cmpInTiepDonPhieuDangKyKhamDieuKhien.cmpInTiepDonPhieuDangKyKhamMayIn.getItemCount()>0) cmpInTiepDonPhieuDangKyKhamDieuKhien.printPhieuDangKyKham();} @Override public void windowClosed(WindowEvent e) { cmpInTiepDonPhieuDangKyKhamDieuKhien.daDongThanhVien = true; }});
        hopThoai.setVisible(true); return hopThoai;
    }
}
