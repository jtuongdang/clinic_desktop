package vn.clinicmanagement.desktop.modules.billing.khambenh;

import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhInHopThoai;
import vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhXemTruocKhung;


import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.dto.HoaDonDongDTO;

import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonDieuChinhRepository;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongBienNhan;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.text.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.*;
import java.util.function.*;
import static vn.clinicmanagement.desktop.modules.billing.khambenh.ThanhToanKhamBenhDuLieu.*;
import static vn.clinicmanagement.desktop.modules.billing.khambenh.ThanhToanBieuTuong.Kind.*;

//
public final class ThanhToanVienPhiBieuMau extends JPanel {
    @FunctionalInterface
    public interface PayerChangeHandler {
        KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> changePayer(
                int invoiceId, int lineId, String targetPayerType,
                BigDecimal fallbackServicePrice, BigDecimal fallbackInsurancePrice, Integer overrideCoverageRate);
    }

    private static final Color XANH_DUONG=new Color(0,113,232), DO_DAM=new Color(140,0,0);
    private static final DateTimeFormatter THOI_GIAN=DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"), NGAY_THANH_VIEN=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JTextField txtThuNganThanhToanVienPhiTimKiem=new JTextField();
    private final JTree treThuNganThanhToanVienPhi=new JTree();
    private final DefaultTableModel moHinhThanhVien=new DefaultTableModel(new String[]{"Ngày Y Lệnh","","Mã Tương Đương","Tên Dịch Vụ, Thuốc, Vật Tư","Loại Dịch Vụ","Đối Tượng","Nguồn Chi Trả","Giá BHYT","Đơn Vị"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    private final JTable tblThuNganThanhToanVienPhi=new JTable(moHinhThanhVien);
    private final TableRowSorter<DefaultTableModel> boSapXepThanhVien=new TableRowSorter<>(moHinhThanhVien);
    private final JPanel pnlThuNganThanhToanVienPhiCongCu=new JPanel(new BorderLayout(12,0)), pnlThuNganThanhToanVienPhiBen=new JPanel(new BorderLayout()),pnlThuNganThanhToanVienPhiKhongGianLamViec=new JPanel(new BorderLayout()),pnlThuNganThanhToanVienPhiChanTrang=new JPanel(new BorderLayout());
    private final JPanel pnlThuNganThanhToanVienPhiCongCuTrai=new JPanel(new FlowLayout(FlowLayout.LEFT,4,2));
    private final JPanel pnlThuNganThanhToanVienPhiTimKiemCatBo=new JPanel(new BorderLayout(4,0)),pnlThuNganThanhToanVienPhiCanhBao=new JPanel(new BorderLayout(8,0)),pnlThuNganThanhToanVienPhiTongHop=new JPanel(new GridLayout(2,5,18,6));
    private final JLabel lblThuNganThanhToanVienPhiTatCa=new JLabel(),lblThuNganThanhToanVienPhiVanBanCanhBao=new JLabel(),lblThuNganThanhToanVienPhiBenhNhan=new JLabel(),lblThuNganThanhToanVienPhiBaoHiem=new JLabel(),lblThuNganThanhToanVienPhiDiaChi=new JLabel(),lblThuNganThanhToanVienPhiBenChiTra=new JLabel();
    private final List<JButton> congCuCacNut=new ArrayList<>();
    private final Map<String,JLabel> cacTongThanhVien=new LinkedHashMap<>();
    private final JPopupMenu pumThuNganThanhToanVienPhiCuaSoBatLen=new JPopupMenu();
    private final List<JMenuItem> cacPhanTuBenChiTraHanhDong=new ArrayList<>();
    private ThanhToanKhamBenhDuLieu duLieuThanhVien;
    private Predicate<Dong> cayBoLoc=row->true;
    private boolean cacLoiDuyNhat, dangDungLai;
    private Runnable lamMoiHanhDong=()->{};
    private PayerChangeHandler boXuLyBenChiTraTienThua;
    private final JButton btnThuNganThanhToanVienPhiLamMoi,btnThuNganThanhToanVienPhiLoi;
    private final JMenuItem mniThuNganThanhToanVienPhiThongTin;
    private record Group(String text,Predicate<Dong> filter,boolean heading){@Override public String toString(){return text;}}

    public ThanhToanVienPhiBieuMau(ThanhToanKhamBenhDuLieu data){
        setLayout(new BorderLayout());setBackground(Color.WHITE);setPreferredSize(new Dimension(1220,720));
        pnlThuNganThanhToanVienPhiCongCu.setName("payment.toolbar");pnlThuNganThanhToanVienPhiCongCu.setBackground(new Color(248,250,252));pnlThuNganThanhToanVienPhiCongCu.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,new Color(205,213,225)),new EmptyBorder(4,8,4,8)));
        pnlThuNganThanhToanVienPhiCongCu.setPreferredSize(new Dimension(0,62));
        pnlThuNganThanhToanVienPhiCongCuTrai.setOpaque(false);
        JButton btnThuNganThanhToanVienPhiTrinhDon=tool("",MENU,40);btnThuNganThanhToanVienPhiTrinhDon.setToolTipText("Menu");
        JButton btnThuNganThanhToanVienPhiTrong=tool("In",PRINT,56);btnThuNganThanhToanVienPhiTrong.addActionListener(e->printThuNganThanhToanDanhSachDichVu());
        btnThuNganThanhToanVienPhiLamMoi=tool("Làm Mới",REFRESH,72);btnThuNganThanhToanVienPhiLamMoi.addActionListener(e->lamMoiHanhDong.run());
        JButton btnThuNganThanhToanVienPhiDotThanhToan=tool("Đợt Thanh Toán",DOCUMENT,112);btnThuNganThanhToanVienPhiDotThanhToan.addActionListener(e->openThuNganThanhToanLichSuPhieuThu());
        JButton btnThuNganThanhToanVienPhi4210=tool("XML 4210",XML,76);btnThuNganThanhToanVienPhi4210.addActionListener(e->issueThuNganThanhToanXml4210());
        JButton btnThuNganThanhToanVienPhiKiemTraTheBh=tool("Kiểm Tra Thẻ BH",INSURANCE,116);btnThuNganThanhToanVienPhiKiemTraTheBh.addActionListener(e->checkInsuranceCard());
        pnlThuNganThanhToanVienPhiCongCu.add(pnlThuNganThanhToanVienPhiCongCuTrai,BorderLayout.WEST);

        JPanel pnlThuNganThanhToanVienPhiBenhNhanThongTin=new JPanel(new GridLayout(3,1,0,1));pnlThuNganThanhToanVienPhiBenhNhanThongTin.setOpaque(false);
        for(JLabel lblThuNganThanhToanVienPhiThongTin:List.of(lblThuNganThanhToanVienPhiBenhNhan,lblThuNganThanhToanVienPhiBaoHiem,lblThuNganThanhToanVienPhiDiaChi)){lblThuNganThanhToanVienPhiThongTin.setHorizontalAlignment(SwingConstants.RIGHT);lblThuNganThanhToanVienPhiThongTin.setForeground(DO_DAM);pnlThuNganThanhToanVienPhiBenhNhanThongTin.add(lblThuNganThanhToanVienPhiThongTin);}
        lblThuNganThanhToanVienPhiBenhNhan.setFont(UngDungPhongChu.THAN_DAM);lblThuNganThanhToanVienPhiBaoHiem.setFont(UngDungPhongChu.NHO);lblThuNganThanhToanVienPhiDiaChi.setFont(UngDungPhongChu.NHO);
        lblThuNganThanhToanVienPhiBenChiTra.setHorizontalAlignment(SwingConstants.CENTER);lblThuNganThanhToanVienPhiBenChiTra.setFont(UngDungPhongChu.THAN_DAM);lblThuNganThanhToanVienPhiBenChiTra.setForeground(new Color(200,0,0));
        lblThuNganThanhToanVienPhiBenChiTra.setPreferredSize(new Dimension(84,50));lblThuNganThanhToanVienPhiBenChiTra.setBorder(new CompoundBorder(new MatteBorder(0,1,0,0,new Color(210,218,228)),new EmptyBorder(0,8,0,4)));
        JPanel pnlThuNganThanhToanVienPhiCongCuPhai=new JPanel(new BorderLayout(8,0));pnlThuNganThanhToanVienPhiCongCuPhai.setOpaque(false);
        pnlThuNganThanhToanVienPhiCongCuPhai.add(pnlThuNganThanhToanVienPhiBenhNhanThongTin,BorderLayout.CENTER);pnlThuNganThanhToanVienPhiCongCuPhai.add(lblThuNganThanhToanVienPhiBenChiTra,BorderLayout.EAST);
        pnlThuNganThanhToanVienPhiCongCu.add(pnlThuNganThanhToanVienPhiCongCuPhai,BorderLayout.EAST);
        add(pnlThuNganThanhToanVienPhiCongCu,BorderLayout.NORTH);

        JPopupMenu pumThuNganThanhToanVienPhiChinh=new JPopupMenu();JMenuItem mniThuNganThanhToanVienPhiTrongDanhSachDichVu=new JMenuItem("In danh sách dịch vụ");mniThuNganThanhToanVienPhiTrongDanhSachDichVu.addActionListener(e->printThuNganThanhToanDanhSachDichVu());pumThuNganThanhToanVienPhiChinh.add(mniThuNganThanhToanVienPhiTrongDanhSachDichVu);
        JMenuItem mniThuNganThanhToanVienPhiLamMoi=new JMenuItem("Làm mới");mniThuNganThanhToanVienPhiLamMoi.addActionListener(e->lamMoiHanhDong.run());pumThuNganThanhToanVienPhiChinh.add(mniThuNganThanhToanVienPhiLamMoi);
        JMenuItem mniThuNganThanhToanVienPhiDong=new JMenuItem("Đóng");mniThuNganThanhToanVienPhiDong.addActionListener(e->{Window w=SwingUtilities.getWindowAncestor(this);if(w instanceof ThanhToanVienPhiHopThoai)w.dispose();});pumThuNganThanhToanVienPhiChinh.add(mniThuNganThanhToanVienPhiDong);btnThuNganThanhToanVienPhiTrinhDon.addActionListener(e->pumThuNganThanhToanVienPhiChinh.show(btnThuNganThanhToanVienPhiTrinhDon,0,btnThuNganThanhToanVienPhiTrinhDon.getHeight()));

        pnlThuNganThanhToanVienPhiBen.setName("payment.sidebar");pnlThuNganThanhToanVienPhiBen.setBackground(Color.WHITE);pnlThuNganThanhToanVienPhiBen.setPreferredSize(new Dimension(238,0));pnlThuNganThanhToanVienPhiBen.setBorder(new MatteBorder(0,0,0,1,new Color(205,213,225)));
        lblThuNganThanhToanVienPhiTatCa.setOpaque(true);lblThuNganThanhToanVienPhiTatCa.setBackground(XANH_DUONG);lblThuNganThanhToanVienPhiTatCa.setForeground(Color.WHITE);lblThuNganThanhToanVienPhiTatCa.setFont(UngDungPhongChu.NHO_DAM);lblThuNganThanhToanVienPhiTatCa.setPreferredSize(new Dimension(0,28));lblThuNganThanhToanVienPhiTatCa.setBorder(new EmptyBorder(0,10,0,8));lblThuNganThanhToanVienPhiTatCa.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblThuNganThanhToanVienPhiTatCa.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){treThuNganThanhToanVienPhi.clearSelection();cayBoLoc=row->true;locThuNganThanhToanDichVuTheoTuKhoa();}});pnlThuNganThanhToanVienPhiBen.add(lblThuNganThanhToanVienPhiTatCa,BorderLayout.NORTH);
        treThuNganThanhToanVienPhi.setName("payment.tree");treThuNganThanhToanVienPhi.setRootVisible(false);treThuNganThanhToanVienPhi.setShowsRootHandles(true);treThuNganThanhToanVienPhi.setRowHeight(24);treThuNganThanhToanVienPhi.setFont(UngDungPhongChu.NHO);treThuNganThanhToanVienPhi.setBorder(new EmptyBorder(4,4,4,4));
        treThuNganThanhToanVienPhi.setCellRenderer(new DefaultTreeCellRenderer(){@Override public Component getTreeCellRendererComponent(JTree treThuNganThanhToanVienPhiDanhMuc,Object value,boolean selected,boolean expanded,boolean leaf,int row,boolean focus){
            super.getTreeCellRendererComponent(treThuNganThanhToanVienPhiDanhMuc,value,selected,expanded,leaf,row,false);setIcon(null);setOpenIcon(null);setClosedIcon(null);Object doiTuong=((DefaultMutableTreeNode)value).getUserObject();
            setFont(doiTuong instanceof Group nhom&&nhom.heading()?UngDungPhongChu.NHO_DAM:UngDungPhongChu.NHO);
            setBorder(new EmptyBorder(1,4,1,4));
            return this;
        }});
        treThuNganThanhToanVienPhi.addTreeSelectionListener(e->{if(dangDungLai)return;var nutCay=(DefaultMutableTreeNode)treThuNganThanhToanVienPhi.getLastSelectedPathComponent();cayBoLoc=nutCay!=null&&nutCay.getUserObject() instanceof Group nhom?nhom.filter():row->true;locThuNganThanhToanDichVuTheoTuKhoa();});
        JScrollPane scrThuNganThanhToanVienPhiCay=new JScrollPane(treThuNganThanhToanVienPhi);scrThuNganThanhToanVienPhiCay.setBorder(null);pnlThuNganThanhToanVienPhiBen.add(scrThuNganThanhToanVienPhiCay,BorderLayout.CENTER);add(pnlThuNganThanhToanVienPhiBen,BorderLayout.WEST);

        pnlThuNganThanhToanVienPhiTimKiemCatBo.setName("payment.search");pnlThuNganThanhToanVienPhiTimKiemCatBo.setBackground(new Color(255,253,220));pnlThuNganThanhToanVienPhiTimKiemCatBo.setPreferredSize(new Dimension(0,30));pnlThuNganThanhToanVienPhiTimKiemCatBo.setBorder(new MatteBorder(0,0,1,0,new Color(205,213,225)));
        txtThuNganThanhToanVienPhiTimKiem.setFont(UngDungPhongChu.THAN);txtThuNganThanhToanVienPhiTimKiem.setBackground(new Color(255,253,220));txtThuNganThanhToanVienPhiTimKiem.setBorder(new EmptyBorder(2,8,2,6));
        txtThuNganThanhToanVienPhiTimKiem.putClientProperty("JTextField.placeholderText","Tìm kiếm (Ctrl+F)");pnlThuNganThanhToanVienPhiTimKiemCatBo.add(txtThuNganThanhToanVienPhiTimKiem,BorderLayout.CENTER);
        JButton btnThuNganThanhToanVienPhiTimKiem=new JButton(new ThanhToanBieuTuong(SEARCH,18));btnThuNganThanhToanVienPhiTimKiem.setPreferredSize(new Dimension(32,28));btnThuNganThanhToanVienPhiTimKiem.setBorder(new MatteBorder(0,1,0,0,new Color(205,213,225)));btnThuNganThanhToanVienPhiTimKiem.setContentAreaFilled(false);btnThuNganThanhToanVienPhiTimKiem.setFocusPainted(false);btnThuNganThanhToanVienPhiTimKiem.addActionListener(e->locThuNganThanhToanDichVuTheoTuKhoa());pnlThuNganThanhToanVienPhiTimKiemCatBo.add(btnThuNganThanhToanVienPhiTimKiem,BorderLayout.EAST);
        txtThuNganThanhToanVienPhiTimKiem.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){locThuNganThanhToanDichVuTheoTuKhoa();}public void removeUpdate(DocumentEvent e){locThuNganThanhToanDichVuTheoTuKhoa();}public void changedUpdate(DocumentEvent e){locThuNganThanhToanDichVuTheoTuKhoa();}});

        tblThuNganThanhToanVienPhi.setName("payment.table");tblThuNganThanhToanVienPhi.setRowSorter(boSapXepThanhVien);tblThuNganThanhToanVienPhi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tblThuNganThanhToanVienPhi.setFont(UngDungPhongChu.THAN);tblThuNganThanhToanVienPhi.setRowHeight(26);tblThuNganThanhToanVienPhi.setShowGrid(false);tblThuNganThanhToanVienPhi.setIntercellSpacing(new Dimension(0,0));tblThuNganThanhToanVienPhi.setFillsViewportHeight(true);
        tblThuNganThanhToanVienPhi.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        tblThuNganThanhToanVienPhi.setSelectionBackground(XANH_DUONG);tblThuNganThanhToanVienPhi.setSelectionForeground(Color.WHITE);tblThuNganThanhToanVienPhi.getTableHeader().setReorderingAllowed(false);tblThuNganThanhToanVienPhi.getTableHeader().setFont(UngDungPhongChu.NHO_DAM);tblThuNganThanhToanVienPhi.getTableHeader().setPreferredSize(new Dimension(0,28));
        DefaultTableCellRenderer rdrThuNganThanhToanVienPhiTieuDe=new DefaultTableCellRenderer();rdrThuNganThanhToanVienPhiTieuDe.setHorizontalAlignment(SwingConstants.LEFT);rdrThuNganThanhToanVienPhiTieuDe.setBackground(new Color(241,245,249));rdrThuNganThanhToanVienPhiTieuDe.setBorder(new CompoundBorder(new MatteBorder(0,0,1,1,new Color(220,226,234)),new EmptyBorder(0,6,0,4)));tblThuNganThanhToanVienPhi.getTableHeader().setDefaultRenderer(rdrThuNganThanhToanVienPhiTieuDe);tblThuNganThanhToanVienPhi.getTableHeader().setBackground(new Color(241,245,249));
        DefaultTableCellRenderer rdrThuNganThanhToanVienPhiBoVe=new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable tblThuNganThanhToanVienPhiDanhSach2,Object value,boolean selected,boolean focus,int r,int col){
            super.getTableCellRendererComponent(tblThuNganThanhToanVienPhiDanhSach2,value,selected,false,r,col);setBorder(new EmptyBorder(0,6,0,6));setIcon(null);setHorizontalAlignment(col==7?SwingConstants.RIGHT:SwingConstants.LEFT);
            Dong dong2=rowAt(r);if(!selected){setBackground(r%2==0?Color.WHITE:new Color(246,248,251));setForeground(dong2!=null&&safe(dong2.subject()).equals("Hao phí khác")?Color.RED:Color.BLACK);}
            if(col==1&&dong2!=null&&dong2.confirmed())setIcon(new ThanhToanBieuTuong(CHECK,16));
            setToolTipText(col==7?"Giá BHYT từ danh mục hiện tại; số tiền BHYT đã chốt hiển thị ở tổng hóa đơn.":value==null?null:value.toString());return this;
        }};
        tblThuNganThanhToanVienPhi.setDefaultRenderer(Object.class,rdrThuNganThanhToanVienPhiBoVe);tblThuNganThanhToanVienPhi.setComponentPopupMenu(pumThuNganThanhToanVienPhiCuaSoBatLen);
        tblThuNganThanhToanVienPhi.addMouseListener(new MouseAdapter(){private void select(MouseEvent e){if(e.isPopupTrigger()||SwingUtilities.isRightMouseButton(e)){int dong2=tblThuNganThanhToanVienPhi.rowAtPoint(e.getPoint());if(dong2>=0)tblThuNganThanhToanVienPhi.setRowSelectionInterval(dong2,dong2);else tblThuNganThanhToanVienPhi.clearSelection();boolean coDong=tblThuNganThanhToanVienPhi.getSelectedRow()>=0;mniThuNganThanhToanVienPhiThongTin.setEnabled(coDong);for(JMenuItem mniThuNganThanhToanVienPhiPhanTu:cacPhanTuBenChiTraHanhDong)mniThuNganThanhToanVienPhiPhanTu.setEnabled(coDong);}}
            @Override public void mousePressed(MouseEvent e){select(e);}@Override public void mouseReleased(MouseEvent e){select(e);}});
        JScrollPane scrThuNganThanhToanVienPhiBang=new JScrollPane(tblThuNganThanhToanVienPhi);scrThuNganThanhToanVienPhiBang.setColumnHeaderView(tblThuNganThanhToanVienPhi.getTableHeader());scrThuNganThanhToanVienPhiBang.setBorder(null);
        pnlThuNganThanhToanVienPhiKhongGianLamViec.add(pnlThuNganThanhToanVienPhiTimKiemCatBo,BorderLayout.NORTH);pnlThuNganThanhToanVienPhiKhongGianLamViec.add(scrThuNganThanhToanVienPhiBang,BorderLayout.CENTER);pnlThuNganThanhToanVienPhiKhongGianLamViec.add(pnlThuNganThanhToanVienPhiChanTrang,BorderLayout.SOUTH);add(pnlThuNganThanhToanVienPhiKhongGianLamViec,BorderLayout.CENTER);

        pnlThuNganThanhToanVienPhiCanhBao.setBorder(new CompoundBorder(new MatteBorder(1,0,1,0,new Color(205,213,225)),new EmptyBorder(3,8,3,8)));pnlThuNganThanhToanVienPhiCanhBao.setBackground(new Color(248,250,252));pnlThuNganThanhToanVienPhiCanhBao.setPreferredSize(new Dimension(0,34));
        lblThuNganThanhToanVienPhiVanBanCanhBao.setForeground(new Color(190,20,20));lblThuNganThanhToanVienPhiVanBanCanhBao.setFont(UngDungPhongChu.NHO_DAM);
        pnlThuNganThanhToanVienPhiCanhBao.add(lblThuNganThanhToanVienPhiVanBanCanhBao,BorderLayout.CENTER);
        JPanel pnlThuNganThanhToanVienPhiCanhBaoHanhDong=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));pnlThuNganThanhToanVienPhiCanhBaoHanhDong.setOpaque(false);btnThuNganThanhToanVienPhiLoi=new JButton("✓ Danh Sách Dịch Vụ Lỗi");btnThuNganThanhToanVienPhiLoi.setFont(UngDungPhongChu.NHO);btnThuNganThanhToanVienPhiLoi.setBackground(new Color(255,222,94));btnThuNganThanhToanVienPhiLoi.addActionListener(e->{cacLoiDuyNhat=!cacLoiDuyNhat;btnThuNganThanhToanVienPhiLoi.setText(cacLoiDuyNhat?"Tất Cả Dịch Vụ":"✓ Danh Sách Dịch Vụ Lỗi");locThuNganThanhToanDichVuTheoTuKhoa();});pnlThuNganThanhToanVienPhiCanhBaoHanhDong.add(btnThuNganThanhToanVienPhiLoi);pnlThuNganThanhToanVienPhiCanhBao.add(pnlThuNganThanhToanVienPhiCanhBaoHanhDong,BorderLayout.EAST);
        pnlThuNganThanhToanVienPhiChanTrang.add(pnlThuNganThanhToanVienPhiCanhBao,BorderLayout.NORTH);

        pnlThuNganThanhToanVienPhiTongHop.setBackground(Color.WHITE);pnlThuNganThanhToanVienPhiTongHop.setBorder(new EmptyBorder(8,12,10,12));pnlThuNganThanhToanVienPhiTongHop.setPreferredSize(new Dimension(0,66));
        pnlThuNganThanhToanVienPhiChanTrang.add(pnlThuNganThanhToanVienPhiTongHop,BorderLayout.CENTER);
        // Sắp xếp 2 hàng x 5 cột thẳng hàng cho phần tổng hợp chi phí
        String[] cacKhoa={"Tổng chi phí:","BHYT:","Miễn giảm dịch vụ:","Nguồn khác:","Bệnh nhân:","Tạm ứng:","Đã thu:","Miễn giảm hóa đơn:","Còn nợ:"};
        for(String khoa2:cacKhoa){
            JPanel pnlThuNganThanhToanVienPhiKhung=new JPanel(new BorderLayout(6,0));pnlThuNganThanhToanVienPhiKhung.setOpaque(false);
            JLabel lblThuNganThanhToanVienPhiThongTin2=new JLabel(khoa2);lblThuNganThanhToanVienPhiThongTin2.setFont(UngDungPhongChu.NHO_DAM);lblThuNganThanhToanVienPhiThongTin2.setForeground(new Color(51,65,85));
            JLabel lblThuNganThanhToanVienPhi0=new JLabel("0",SwingConstants.RIGHT);lblThuNganThanhToanVienPhi0.setFont(UngDungPhongChu.THAN_DAM);
            lblThuNganThanhToanVienPhi0.setForeground(khoa2.equals("Tạm ứng:")||khoa2.equals("Đã thu:")?new Color(29,78,216):new Color(190,20,20));
            cacTongThanhVien.put(khoa2,lblThuNganThanhToanVienPhi0);pnlThuNganThanhToanVienPhiKhung.add(lblThuNganThanhToanVienPhiThongTin2,BorderLayout.WEST);pnlThuNganThanhToanVienPhiKhung.add(lblThuNganThanhToanVienPhi0,BorderLayout.CENTER);pnlThuNganThanhToanVienPhiTongHop.add(pnlThuNganThanhToanVienPhiKhung);
        }
        pnlThuNganThanhToanVienPhiTongHop.add(new JLabel()); // Ô trống thứ 10 để giữ thẳng 2 hàng 5 cột
        payerSubmenu("Bảo Hiểm Y Tế (BHYT)",SHIELD,
                new PayerOption("Áp dụng đối tượng BHYT","BHYT"));
        payerSubmenu("Viện Phí (Thu Phí)",COINS,
                new PayerOption("Áp dụng đối tượng Viện phí","THU_PHI"));
        actionItem("Hủy Dịch Vụ",CANCEL,this::cancelThuNganThanhToanDongDichVuDaChon);
        pumThuNganThanhToanVienPhiCuaSoBatLen.addSeparator();
        discountSubmenu();
        actionItem("Thay Đổi Giá",TAG,this::doiThuNganThanhToanDonGiaDongDaChon);
        actionItem("Cập Nhật Lại Chi Phí",CALCULATOR,this::recalculateSelectedInvoice);
        pumThuNganThanhToanVienPhiCuaSoBatLen.addSeparator();
        historySubmenu();
        mniThuNganThanhToanVienPhiThongTin=new JMenuItem("Thông Tin Dịch Vụ",new ThanhToanBieuTuong(INFO,18));mniThuNganThanhToanVienPhiThongTin.addActionListener(e->openThuNganThanhToanThongTinDichVu());pumThuNganThanhToanVienPhiCuaSoBatLen.add(mniThuNganThanhToanVienPhiThongTin);
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_F,InputEvent.CTRL_DOWN_MASK),"find");getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_F,InputEvent.META_DOWN_MASK),"find");getActionMap().put("find",new AbstractAction(){public void actionPerformed(ActionEvent e){txtThuNganThanhToanVienPhiTimKiem.requestFocusInWindow();txtThuNganThanhToanVienPhiTimKiem.selectAll();}});
        for(Component c:pumThuNganThanhToanVienPhiCuaSoBatLen.getComponents())if(c instanceof JMenuItem mniThuNganThanhToanVienPhiPhanTu3){mniThuNganThanhToanVienPhiPhanTu3.setFont(UngDungPhongChu.THAN);mniThuNganThanhToanVienPhiPhanTu3.setDisabledIcon(mniThuNganThanhToanVienPhiPhanTu3.getIcon());}
        applyDefaultColumnWidths();
        bindData(data);
    }
    private record PayerOption(String label,String targetPayer){}
    // Tạo nút trên thanh công cụ với kích thước chuẩn đồng bộ hệ thống
    private JButton tool(String title,ThanhToanBieuTuong.Kind icon,int width){
        JButton btnThuNganThanhToanVienPhiThaoTac=new JButton(title,new ThanhToanBieuTuong(icon,24));
        btnThuNganThanhToanVienPhiThaoTac.setPreferredSize(new Dimension(width,50));
        btnThuNganThanhToanVienPhiThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);btnThuNganThanhToanVienPhiThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnThuNganThanhToanVienPhiThaoTac.setFont(UngDungPhongChu.NHO);btnThuNganThanhToanVienPhiThaoTac.setIconTextGap(2);btnThuNganThanhToanVienPhiThaoTac.setMargin(new Insets(2,2,2,2));
        btnThuNganThanhToanVienPhiThaoTac.setBorderPainted(false);btnThuNganThanhToanVienPhiThaoTac.setContentAreaFilled(false);btnThuNganThanhToanVienPhiThaoTac.setFocusPainted(false);
        btnThuNganThanhToanVienPhiThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        congCuCacNut.add(btnThuNganThanhToanVienPhiThaoTac);pnlThuNganThanhToanVienPhiCongCuTrai.add(btnThuNganThanhToanVienPhiThaoTac);return btnThuNganThanhToanVienPhiThaoTac;
    }
    // Căn chiều rộng cột bảng hợp lý để không bị cắt tiêu đề
    private void applyDefaultColumnWidths(){
        int[] cacDoRong={120,26,120,290,115,115,130,90,68};
        for(int c=0;c<cacDoRong.length;c++){
            TableColumn col=tblThuNganThanhToanVienPhi.getColumnModel().getColumn(c);
            col.setPreferredWidth(cacDoRong[c]);
            col.setMinWidth(c==1?24:55);
        }
    }
    // Xử lý thao tác mục
    private void actionItem(String title,ThanhToanBieuTuong.Kind icon,Runnable action){JMenuItem mniThuNganThanhToanVienPhiPhanTu2=new JMenuItem(title,new ThanhToanBieuTuong(icon,20));mniThuNganThanhToanVienPhiPhanTu2.addActionListener(e->action.run());pumThuNganThanhToanVienPhiCuaSoBatLen.add(mniThuNganThanhToanVienPhiPhanTu2);}
    // Xử lý giảm giá submenu
    private void discountSubmenu(){
        JMenu mnuThuNganThanhToanVienPhiGiamGia=new JMenu("Giảm Giá");mnuThuNganThanhToanVienPhiGiamGia.setIcon(new ThanhToanBieuTuong(PERCENT,20));
        JMenuItem mniThuNganThanhToanVienPhiGiamTheoPhanTram=new JMenuItem("Giảm theo phần trăm");mniThuNganThanhToanVienPhiGiamTheoPhanTram.addActionListener(e->discountSelectedLine(true));mnuThuNganThanhToanVienPhiGiamGia.add(mniThuNganThanhToanVienPhiGiamTheoPhanTram);
        JMenuItem mniThuNganThanhToanVienPhiGiamTheoSoTien=new JMenuItem("Giảm theo số tiền");mniThuNganThanhToanVienPhiGiamTheoSoTien.addActionListener(e->discountSelectedLine(false));mnuThuNganThanhToanVienPhiGiamGia.add(mniThuNganThanhToanVienPhiGiamTheoSoTien);
        pumThuNganThanhToanVienPhiCuaSoBatLen.add(mnuThuNganThanhToanVienPhiGiamGia);
    }
    // Xử lý lịch sử submenu
    private void historySubmenu(){
        JMenu mnuThuNganThanhToanVienPhiLichSuDichVu=new JMenu("Lịch Sử Dịch Vụ");mnuThuNganThanhToanVienPhiLichSuDichVu.setIcon(new ThanhToanBieuTuong(HISTORY,20));
        JMenuItem mniThuNganThanhToanVienPhiXemNhatKyThayDoi=new JMenuItem("Xem nhật ký thay đổi");mniThuNganThanhToanVienPhiXemNhatKyThayDoi.addActionListener(e->openThuNganThanhToanLichSuHoaDon());mnuThuNganThanhToanVienPhiLichSuDichVu.add(mniThuNganThanhToanVienPhiXemNhatKyThayDoi);
        pumThuNganThanhToanVienPhiCuaSoBatLen.add(mnuThuNganThanhToanVienPhiLichSuDichVu);
    }
    // Xử lý payer submenu
    private void payerSubmenu(String title,ThanhToanBieuTuong.Kind icon,PayerOption... options){
        JMenu mnuThuNganThanhToanVienPhiTrinhDon=new JMenu(title);mnuThuNganThanhToanVienPhiTrinhDon.setIcon(new ThanhToanBieuTuong(icon,20));
        for(PayerOption opt:options){
            JMenuItem mniThuNganThanhToanVienPhiBanGhi=new JMenuItem(opt.label());
            mniThuNganThanhToanVienPhiBanGhi.setName("payer."+opt.targetPayer()+"."+opt.label());
            mniThuNganThanhToanVienPhiBanGhi.addActionListener(e->doiThuNganThanhToanDoiTuongDongDaChon(opt.targetPayer(),opt.label()));
            cacPhanTuBenChiTraHanhDong.add(mniThuNganThanhToanVienPhiBanGhi);
            mnuThuNganThanhToanVienPhiTrinhDon.add(mniThuNganThanhToanVienPhiBanGhi);
        }
        pumThuNganThanhToanVienPhiCuaSoBatLen.add(mnuThuNganThanhToanVienPhiTrinhDon);
    }
    // Gán làm mới thao tác
    public void setRefreshAction(Runnable action){lamMoiHanhDong=Objects.requireNonNull(action);}
    // Gán payer change bộ xử lý
    public void setPayerChangeHandler(PayerChangeHandler handler){this.boXuLyBenChiTraTienThua=handler;}
    // Gán đang tải
    public void setLoading(boolean loading){btnThuNganThanhToanVienPhiLamMoi.setEnabled(!loading);lblThuNganThanhToanVienPhiVanBanCanhBao.setText(loading?"Đang tải dữ liệu thanh toán...":lblThuNganThanhToanVienPhiVanBanCanhBao.getText());}
    // Hiển thị lỗi
    public void showError(String message){btnThuNganThanhToanVienPhiLamMoi.setEnabled(true);lblThuNganThanhToanVienPhiVanBanCanhBao.setText(message);}

    // Thay đổi đang chọn dòng payer
    public void doiThuNganThanhToanDoiTuongDongDaChon(String targetPayerType,String optionLabel){
        Dong dong2=rowAt(tblThuNganThanhToanVienPhi.getSelectedRow());
        if(dong2==null||duLieuThanhVien==null||duLieuThanhVien.invoice()==null){
            if(!GraphicsEnvironment.isHeadless())JOptionPane.showMessageDialog(this,"Vui lòng chọn một dòng dịch vụ cần chuyển đối tượng.","Thông báo",JOptionPane.WARNING_MESSAGE);
            return;
        }
        int maHoaDon=duLieuThanhVien.invoice().id();
        int maDongChiTiet=dong2.id();
        BigDecimal giaDichVu=dong2.catalogServicePrice()!=null&&dong2.catalogServicePrice().signum()>0?dong2.catalogServicePrice():dong2.unitPrice();
        BigDecimal giaBaoHiem=dong2.insurancePrice();
        Integer tyLe=duLieuThanhVien.insuranceRate()>0?duLieuThanhVien.insuranceRate():(!safe(duLieuThanhVien.insuranceNumber()).isEmpty()?80:null);

        if(boXuLyBenChiTraTienThua!=null){
            if(GraphicsEnvironment.isHeadless()){
                var ketQua=boXuLyBenChiTraTienThua.changePayer(maHoaDon,maDongChiTiet,targetPayerType,giaDichVu,giaBaoHiem,tyLe);
                handlePayerChangeResult(dong2,optionLabel,ketQua);
                return;
            }
            setLoading(true);
            new SwingWorker<KetQua<ChangeChiTietHoaDonDoiTuongBienNhan>,Void>(){
                @Override protected KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> doInBackground(){
                    return boXuLyBenChiTraTienThua.changePayer(maHoaDon,maDongChiTiet,targetPayerType,giaDichVu,giaBaoHiem,tyLe);
                }
                @Override protected void done(){
                    setLoading(false);
                    try{
                        handlePayerChangeResult(dong2,optionLabel,get());
                    }catch(Exception ex){
                        showError("Không thể chuyển đối tượng dịch vụ: "+ex.getMessage());
                    }
                }
            }.execute();
            return;
        }
        applyLocalPayerChange(dong2,targetPayerType,giaDichVu,giaBaoHiem,tyLe!=null?tyLe:0);
    }

    // Xử lý payer change kết quả
    private void handlePayerChangeResult(Dong row,String optionLabel,KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> result){
        if(result==null||result.isFailure()){
            String msg=result!=null&&result.getError().isPresent()?result.getError().get().thongDiep():"Chuyển đối tượng dịch vụ thất bại.";
            showError(msg);
            if(!GraphicsEnvironment.isHeadless())JOptionPane.showMessageDialog(this,msg,"Không thể chuyển đối tượng",JOptionPane.ERROR_MESSAGE);
            return;
        }
        var phieuThu=result.valueOrThrow();
        lamMoiHanhDong.run();
        if(!GraphicsEnvironment.isHeadless()){
            StringBuilder sb=new StringBuilder();
            sb.append("Đã thực hiện \"").append(optionLabel).append("\" cho dịch vụ:\n")
              .append("• ").append(safe(row.description())).append("\n")
              .append("• Tổng chi phí mới: ").append(money(phieuThu.tongSoTien())).append(" VNĐ\n")
              .append("• Quỹ BHYT chi trả: ").append(money(phieuThu.soTienBaoHiemDaTra())).append(" VNĐ\n")
              .append("• Miễn giảm dịch vụ: ").append(money(phieuThu.soTienGiamGiaDichVu())).append(" VNĐ\n")
              .append("• Bệnh nhân phải trả: ").append(money(phieuThu.soTienBenhNhanDaTra())).append(" VNĐ\n")
              .append("• Đã thu (ròng): ").append(money(phieuThu.soTienDaThanhToan())).append(" VNĐ");
            if(phieuThu.soTienChoHoan()!=null&&phieuThu.soTienChoHoan().signum()>0){
                sb.append("\n\n→ Phát sinh tiền dư CẦN HOÀN TRẢ cho bệnh nhân: ").append(money(phieuThu.soTienChoHoan())).append(" VNĐ (chi hoàn tại quầy Thu ngân).");
            }else if(phieuThu.soTienConLai()!=null&&phieuThu.soTienConLai().signum()>0){
                sb.append("\n\n→ Phát sinh CÒN NỢ cần thu bổ sung: ").append(money(phieuThu.soTienConLai())).append(" VNĐ.");
            }
            JOptionPane.showMessageDialog(this,sb.toString(),"Chuyển đối tượng thành công",JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // Áp dụng cục bộ payer change
    private void applyLocalPayerChange(Dong targetRow,String targetPayerType,BigDecimal svcPrice,BigDecimal insPrice,int coverageRate){
        if("BHYT".equalsIgnoreCase(targetPayerType)||"BHYT_DICH_VU".equalsIgnoreCase(targetPayerType)){
            if(insPrice==null||insPrice.signum()<=0){
                showError("Dịch vụ/thuốc \""+safe(targetRow.description())+"\" không có đơn giá BHYT trong danh mục.");
                return;
            }
            if(coverageRate<=0){
                showError("Bệnh nhân chưa có thông tin thẻ BHYT hợp lệ để chuyển sang đối tượng Bảo hiểm.");
                return;
            }
        }
        HoaDon nghiepVuHoaDon=new HoaDon();
        HoaDonDTO cuHoaDon=duLieuThanhVien.invoice();
        nghiepVuHoaDon.setId(cuHoaDon.id());
        nghiepVuHoaDon.setSoHoaDon(cuHoaDon.soHoaDon());
        nghiepVuHoaDon.setMaLuotKham(cuHoaDon.idLuotKham());
        nghiepVuHoaDon.setMaBenhNhan(cuHoaDon.idBenhNhan());
        nghiepVuHoaDon.setMaCoSo(cuHoaDon.idCoSo());
        nghiepVuHoaDon.setNgayLap(cuHoaDon.ngayHoaDon());
        nghiepVuHoaDon.setSoTienTamUng(zero(cuHoaDon.soTienTamUng()));
        nghiepVuHoaDon.setSoTienGiamGia(zero(cuHoaDon.soTienGiamGia()));
        nghiepVuHoaDon.setChietKhauPhanTram(zero(cuHoaDon.phanTramGiamGia()));
        nghiepVuHoaDon.setLyDoGiamGia(safe(cuHoaDon.lyDoGiamGia()));
        nghiepVuHoaDon.setDaThanhToan(zero(cuHoaDon.soTienDaThanhToan()));
        nghiepVuHoaDon.setSoTienHoanTra(zero(cuHoaDon.soTienHoanTien()));
        nghiepVuHoaDon.setTrangThai(cuHoaDon.trangThai());
        nghiepVuHoaDon.setGhiChu(cuHoaDon.ghiChu());

        List<Dong> cacDongDaCapNhat=new ArrayList<>();
        List<HoaDonDongDTO> cacDongChiTietDaCapNhat=new ArrayList<>();
        for(Dong r:duLieuThanhVien.rows()){
            ChiTietHoaDon ct=new ChiTietHoaDon();
            ct.setId(r.id());
            ct.setMoTa(r.description());
            ct.setSoLuong(r.quantity()!=null?r.quantity():BigDecimal.ONE);
            ct.setDonGia(r.unitPrice()!=null?r.unitPrice():BigDecimal.ZERO);
            ct.setDoiTuongThanhToan(r.payerCode());
            ct.setGiaBHYT(r.insurancePrice()!=null?r.insurancePrice():BigDecimal.ZERO);
            ct.setSoTienBHYT(r.insuranceAmount());
            ct.setSoTienMienGiam(r.discountAmount());
            ct.setSoTienBenhNhan(r.patientAmount());
            if(r.id()==targetRow.id()){
                ct.applyPayerRule(targetPayerType,svcPrice,insPrice,coverageRate);
            }
            nghiepVuHoaDon.addChiTiet(ct);
        }
        nghiepVuHoaDon.recalculateAfterPayerChange();
        boolean paid=nghiepVuHoaDon.getTrangThai()==vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon.DA_THANH_TOAN;
        for(int i=0;i<duLieuThanhVien.rows().size();i++){
            Dong r=duLieuThanhVien.rows().get(i);
            ChiTietHoaDon ct=nghiepVuHoaDon.getChiTietHoaDons().get(i);
            String thoBenChiTra=ct.getDoiTuongThanhToan();
            String subj=switch(thoBenChiTra){
                case "BHYT"->"BHYT";
                case "BHYT_DICH_VU"->"BHYT + Dịch vụ";
                case "MIEN_PHI"->"Miễn phí";
                default->"Thu phí";
            };
            String src=switch(thoBenChiTra){
                case "BHYT"->ct.getTyLeHuong()>0?"Quỹ BHYT ("+ct.getTyLeHuong()+"%)":"Quỹ BHYT / Đồng chi trả";
                case "BHYT_DICH_VU"->ct.getTyLeHuong()>0?"Quỹ BHYT ("+ct.getTyLeHuong()+"%) + BN tự trả":"Quỹ BHYT + BN tự trả chênh lệch";
                case "MIEN_PHI"->"Miễn giảm dịch vụ";
                default->"Bệnh nhân tự trả";
            };
            cacDongDaCapNhat.add(new Dong(r.id(),r.orderedAt(),r.equivalentCode(),r.description(),r.serviceType(),
                    subj,src,r.insurancePrice(),r.unit(),ct.getSoLuong(),ct.getDonGia(),ct.getThanhTien(),
                    r.category(),r.department(),r.doctor(),paid,
                    thoBenChiTra,r.catalogServicePrice(),ct.getSoTienBHYT(),ct.getSoTienMienGiam(),ct.getSoTienBenhNhan()));
            cacDongChiTietDaCapNhat.add(new HoaDonDongDTO(ct.getId(),"",0,ct.getMoTa(),ct.getSoLuong(),ct.getDonGia(),ct.getThanhTien(),
                    thoBenChiTra,ct.getGiaBHYT(),ct.getTyLeHuong(),ct.getSoTienBHYT(),ct.getSoTienMienGiam(),ct.getSoTienBenhNhan()));
        }
        HoaDonDTO moiHoaDon=new HoaDonDTO(
                cuHoaDon.id(),cuHoaDon.soHoaDon(),cuHoaDon.idLuotKham(),cuHoaDon.idBenhNhan(),cuHoaDon.idCoSo(),cuHoaDon.ngayHoaDon(),
                nghiepVuHoaDon.getTongTien(),nghiepVuHoaDon.getSoTienBaoHiemChiTra(),nghiepVuHoaDon.getSoTienTamUng(),nghiepVuHoaDon.getSoTienGiamGia(),
                nghiepVuHoaDon.getChietKhauPhanTram(),nghiepVuHoaDon.getLyDoGiamGia(),nghiepVuHoaDon.getSoTienBenhNhanChiTra(),nghiepVuHoaDon.getDaThanhToan(),
                nghiepVuHoaDon.getRemainingAmount(),nghiepVuHoaDon.getTrangThai(),nghiepVuHoaDon.getGhiChu(),cacDongChiTietDaCapNhat,cuHoaDon.cacPhieuThu(),
                nghiepVuHoaDon.getTotalServiceDiscountAmount(),nghiepVuHoaDon.getSoTienHoanTra(),nghiepVuHoaDon.getPendingRefundAmount(),cuHoaDon.cacKhoanHoanTien());
        bindData(new ThanhToanKhamBenhDuLieu(
                duLieuThanhVien.patientName(),duLieuThanhVien.patientCode(),duLieuThanhVien.birthYear(),duLieuThanhVien.age(),duLieuThanhVien.gender(),duLieuThanhVien.address(),
                duLieuThanhVien.insuranceNumber(),duLieuThanhVien.insuranceRate(),duLieuThanhVien.insuranceRemaining(),duLieuThanhVien.visitCode(),
                moiHoaDon,cacDongDaCapNhat,duLieuThanhVien.collectors(),"",duLieuThanhVien.subject()));
    }

    // Gắn kết dữ liệu
    public void bindData(ThanhToanKhamBenhDuLieu value){
        duLieuThanhVien=value;moHinhThanhVien.setRowCount(0);cayBoLoc=row->true;cacLoiDuyNhat=false;btnThuNganThanhToanVienPhiLoi.setText("✓ Danh Sách Dịch Vụ Lỗi");
        if(value!=null)for(Dong dong2:value.rows())moHinhThanhVien.addRow(new Object[]{dong2.orderedAt()==null?"":dong2.orderedAt().format(THOI_GIAN),"",safe(dong2.equivalentCode()),safe(dong2.description()),safe(dong2.serviceType()),safe(dong2.subject()),safe(dong2.paymentSource()),money(dong2.insurancePrice()),safe(dong2.unit())});
        lblThuNganThanhToanVienPhiBenhNhan.setText(value==null?"":safe(value.patientName())+" | "+safe(value.patientCode())+" | "+safe(value.birthYear())+" ("+safe(value.age())+" tuổi) | "+safe(value.gender()));
        lblThuNganThanhToanVienPhiBaoHiem.setText(value==null?"":"Mã VP : "+safe(value.visitCode())+(safe(value.insuranceNumber()).isEmpty()?" | "+safe(value.subject()):" | "+safe(value.insuranceNumber()))+(safe(value.insuranceRemaining()).isEmpty()?"":" | "+safe(value.insuranceRemaining())));lblThuNganThanhToanVienPhiDiaChi.setText(value==null?"":safe(value.address()));
        boolean duocChiTra=value!=null&&"BHYT".equalsIgnoreCase(safe(value.subject()));lblThuNganThanhToanVienPhiBenChiTra.setText(value==null?"":duocChiTra?"<html><center>BHYT<br><font color='blue'>"+(value.insuranceRate()>0?value.insuranceRate()+"%":"")+"</font></center></html>":safe(value.subject()));
        rebuildTree();refreshTotals();locThuNganThanhToanDichVuTheoTuKhoa();if(tblThuNganThanhToanVienPhi.getRowCount()>0)tblThuNganThanhToanVienPhi.setRowSelectionInterval(0,0);btnThuNganThanhToanVienPhiLamMoi.setEnabled(true);revalidate();repaint();
    }
    // Dựng lại cây danh mục
    private void rebuildTree(){
        dangDungLai=true;DefaultMutableTreeNode goc=new DefaultMutableTreeNode("root");
        DefaultMutableTreeNode doiTuong2=heading(goc,"Đối Tượng Dịch Vụ"),danhMuc=heading(goc,"Loại Chi Phí"),ngay=heading(goc,"Ngày Y Lệnh"),khoa3=heading(goc,"Khoa Chỉ Định"),bacSi=heading(goc,"Người Chỉ Định"),cacPhieuThu=heading(goc,"Phiếu Thu");
        if(duLieuThanhVien!=null){
            group(doiTuong2,row->orDefault(row.subject(),"Chưa xác định đối tượng"));
            group(danhMuc,row->orDefault(row.category(),"Khác"));
            group(ngay,row->row.orderedAt()==null?"Chưa có ngày y lệnh":row.orderedAt().format(NGAY_THANH_VIEN));
            group(khoa3,row->orDefault(row.department(),"Chưa xác định khoa"));
            group(bacSi,row->orDefault(row.doctor(),"Chưa gán bác sĩ"));
            if(duLieuThanhVien.invoice()!=null){
                if(duLieuThanhVien.invoice().cacPhieuThu()!=null)for(var phieuThu:duLieuThanhVien.invoice().cacPhieuThu()){String nguoi=safe(duLieuThanhVien.collectors().get(phieuThu.idThuNgan()));if(nguoi.isEmpty())nguoi="Phiếu thu #"+phieuThu.id();cacPhieuThu.add(new DefaultMutableTreeNode(new Group(nguoi+" ("+money(phieuThu.soTien())+")",row->true,false)));}
                if(duLieuThanhVien.invoice().cacKhoanHoanTien()!=null)for(var hoanTra:duLieuThanhVien.invoice().cacKhoanHoanTien()){String nguoi=safe(duLieuThanhVien.collectors().get(hoanTra.idThuNgan()));if(nguoi.isEmpty())nguoi="Hoàn trả #"+hoanTra.id();else nguoi="Hoàn trả - "+nguoi;cacPhieuThu.add(new DefaultMutableTreeNode(new Group(nguoi+" (-"+money(hoanTra.soTien())+")",row->true,false)));}
            }
        }
        treThuNganThanhToanVienPhi.setModel(new DefaultTreeModel(goc));for(int i=0;i<treThuNganThanhToanVienPhi.getRowCount();i++)treThuNganThanhToanVienPhi.expandRow(i);dangDungLai=false;
    }
    // Xử lý heading
    private DefaultMutableTreeNode heading(DefaultMutableTreeNode root,String name){var nutCay=new DefaultMutableTreeNode(new Group(name,row->true,true));root.add(nutCay);return nutCay;}
    // Xử lý hoặc mặc định
    private static String orDefault(String value,String fallback){String cleaned=safe(value);return cleaned.isEmpty()?fallback:cleaned;}
    // Nhóm
    private void group(DefaultMutableTreeNode parent,Function<Dong,String> key){Map<String,BigDecimal> daNhom=new LinkedHashMap<>();for(Dong dong2:duLieuThanhVien.rows()){String giaTri=safe(key.apply(dong2));daNhom.merge(giaTri,zero(dong2.amount()),BigDecimal::add);}daNhom.forEach((name,amount)->parent.add(new DefaultMutableTreeNode(new Group(name+" ("+money(amount)+")",row->safe(key.apply(row)).equals(name),false))));}
    // Làm mới totals
    private void refreshTotals(){
        HoaDonDTO hoaDon=duLieuThanhVien==null?null:duLieuThanhVien.invoice();for(JLabel lblThuNganThanhToanVienPhiThongTin3:cacTongThanhVien.values())lblThuNganThanhToanVienPhiThongTin3.setText("0");
        if(hoaDon!=null){
            setTotal("Tổng chi phí:",hoaDon.tongSoTien());
            setTotal("Tạm ứng:",hoaDon.soTienTamUng());
            setTotal("BHYT:",hoaDon.soTienBaoHiemDaTra());
            setTotal("Đã thu:",hoaDon.soTienDaThanhToan());
            if(hoaDon.soTienGiamGiaDichVu()!=null&&hoaDon.soTienGiamGiaDichVu().signum()>0){
                setTotal("Miễn giảm dịch vụ:",hoaDon.soTienGiamGiaDichVu());
            }
            setTotal("Miễn giảm hóa đơn:",hoaDon.soTienGiamGia());
            if(hoaDon.soTienChoHoan()!=null&&hoaDon.soTienChoHoan().signum()>0){
                setTotal("Nguồn khác:",hoaDon.soTienChoHoan());
                cacTongThanhVien.get("Nguồn khác:").setToolTipText("Số tiền dư cần hoàn trả bệnh nhân tại Thu ngân.");
            }else if(hoaDon.soTienHoanTien()!=null&&hoaDon.soTienHoanTien().signum()>0){
                setTotal("Nguồn khác:",hoaDon.soTienHoanTien());
                cacTongThanhVien.get("Nguồn khác:").setToolTipText("Tổng số tiền Thu ngân đã chi hoàn trả cho bệnh nhân.");
            }else{
                cacTongThanhVien.get("Nguồn khác:").setToolTipText("Chưa có số liệu nguồn chi trả khác.");
            }
            setTotal("Còn nợ:",hoaDon.soTienConLai());
            setTotal("Bệnh nhân:",hoaDon.soTienBenhNhanDaTra());
        }
        cacTongThanhVien.get("Miễn giảm dịch vụ:").setToolTipText("Tổng số tiền miễn giảm từ các dịch vụ đối tượng Miễn phí.");
        lblThuNganThanhToanVienPhiTatCa.setText("Tất Cả Dịch Vụ ("+(hoaDon==null?"0":money(hoaDon.tongSoTien()))+")");
    }
    // Gán tổng
    private void setTotal(String key,BigDecimal n){cacTongThanhVien.get(key).setText(money(n));}
    // Lọc danh sách theo điều kiện đang chọn
    private void locThuNganThanhToanDichVuTheoTuKhoa(){
        String truyVan=normalize(txtThuNganThanhToanVienPhiTimKiem.getText());boSapXepThanhVien.setRowFilter(new RowFilter<>(){@Override public boolean include(Entry<? extends DefaultTableModel,? extends Integer> entry){if(duLieuThanhVien==null||entry.getIdentifier()>=duLieuThanhVien.rows().size())return false;Dong dong2=duLieuThanhVien.rows().get(entry.getIdentifier());if(!cayBoLoc.test(dong2)||cacLoiDuyNhat&&!missingPrice(dong2))return false;return truyVan.isEmpty()||normalize(safe(dong2.description())+" "+safe(dong2.equivalentCode())+" "+safe(dong2.subject())+" "+safe(dong2.category())).contains(truyVan);}});
        long conThieu=duLieuThanhVien==null?0:duLieuThanhVien.rows().stream().filter(this::missingPrice).count();
        HoaDonDTO inv=duLieuThanhVien==null?null:duLieuThanhVien.invoice();
        BigDecimal dangChoHoanTra=inv!=null&&inv.soTienChoHoan()!=null?inv.soTienChoHoan():BigDecimal.ZERO;
        String thongBao=duLieuThanhVien==null?"Chưa tải thông tin thanh toán."
                :!safe(duLieuThanhVien.message()).isEmpty()?duLieuThanhVien.message()
                :conThieu>0?"[1/"+conThieu+"] Cảnh báo : Có "+conThieu+" dịch vụ không có đơn giá !"
                :dangChoHoanTra.signum()>0?"Thông báo : Hóa đơn có khoản tiền dư cần hoàn trả bệnh nhân tại Thu ngân: "+money(dangChoHoanTra)+" VNĐ"
                :"";
        lblThuNganThanhToanVienPhiVanBanCanhBao.setText(thongBao);btnThuNganThanhToanVienPhiLoi.setEnabled(conThieu>0);
    }
    // Xử lý missing đơn giá
    private boolean missingPrice(Dong row){return row.unitPrice()==null||row.unitPrice().signum()<=0;}
    // Xử lý dòng tại
    private Dong rowAt(int viewRow){return duLieuThanhVien==null||viewRow<0?null:duLieuThanhVien.rows().get(tblThuNganThanhToanVienPhi.convertRowIndexToModel(viewRow));}
    // Hiển thị dịch vụ thông tin
    private void openThuNganThanhToanThongTinDichVu(){Dong dong2=rowAt(tblThuNganThanhToanVienPhi.getSelectedRow());if(dong2==null)return;JTextArea txaThuNganThanhToanVienPhiVanBan=new JTextArea("Dịch vụ: "+safe(dong2.description())+"\nNhóm: "+safe(dong2.category())+"\nĐối tượng: "+safe(dong2.subject())+"\nNguồn chi trả: "+safe(dong2.paymentSource())+"\nSố lượng: "+(dong2.quantity()==null?"":dong2.quantity().stripTrailingZeros().toPlainString())+"\nĐơn giá hóa đơn: "+money(dong2.unitPrice())+"\nGiá BHYT danh mục: "+money(dong2.insurancePrice())+"\nThành tiền: "+money(dong2.amount())+"\nQuỹ BHYT trả: "+money(dong2.insuranceAmount())+"\nMiễn giảm: "+money(dong2.discountAmount())+"\nBệnh nhân trả: "+money(dong2.patientAmount())+"\nKhoa chỉ định: "+safe(dong2.department())+"\nNgười chỉ định: "+safe(dong2.doctor()));txaThuNganThanhToanVienPhiVanBan.setEditable(false);txaThuNganThanhToanVienPhiVanBan.setFont(UngDungPhongChu.THAN);JOptionPane.showMessageDialog(this,txaThuNganThanhToanVienPhiVanBan,"Thông tin dịch vụ",JOptionPane.INFORMATION_MESSAGE);}
    // Hiển thị danh sách phiếu thu
    private void openThuNganThanhToanLichSuPhieuThu(){
        DefaultTableModel cacPhieuThu=new DefaultTableModel(new String[]{"Chứng từ","Loại","Ngày giờ","Người thực hiện","Số tiền","Ghi chú / Lý do"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
        if(duLieuThanhVien!=null&&duLieuThanhVien.invoice()!=null){
            if(duLieuThanhVien.invoice().cacPhieuThu()!=null)for(var phieuThu:duLieuThanhVien.invoice().cacPhieuThu())cacPhieuThu.addRow(new Object[]{"PT-"+phieuThu.id(),"Phiếu thu (+)",phieuThu.thoiDiemThanhToan()==null?"":phieuThu.thoiDiemThanhToan().format(THOI_GIAN),duLieuThanhVien.collectors().getOrDefault(phieuThu.idThuNgan(),""),"+"+money(phieuThu.soTien()),phieuThu.ghiChu()});
            if(duLieuThanhVien.invoice().cacKhoanHoanTien()!=null)for(var hoanTra:duLieuThanhVien.invoice().cacKhoanHoanTien())cacPhieuThu.addRow(new Object[]{"HT-"+hoanTra.id(),"Phiếu hoàn (-)",hoanTra.thoiDiemHoanTien()==null?"":hoanTra.thoiDiemHoanTien().format(THOI_GIAN),duLieuThanhVien.collectors().getOrDefault(hoanTra.idThuNgan(),""),"-"+money(hoanTra.soTien()),hoanTra.lyDo()});
        }
        JTable tblThuNganThanhToanVienPhiHienThi=new JTable(cacPhieuThu);tblThuNganThanhToanVienPhiHienThi.setFont(UngDungPhongChu.THAN);JScrollPane scrThuNganThanhToanVienPhiCuon=new JScrollPane(tblThuNganThanhToanVienPhiHienThi);scrThuNganThanhToanVienPhiCuon.setPreferredSize(new Dimension(850,320));JOptionPane.showMessageDialog(this,cacPhieuThu.getRowCount()==0?"Chưa có phiếu thu/hoàn trả cho hóa đơn này.":scrThuNganThanhToanVienPhiCuon,"Chứng từ thanh toán & hoàn trả",JOptionPane.PLAIN_MESSAGE);
    }
    // In các dịch vụ
    private void printThuNganThanhToanDanhSachDichVu(){
        if(duLieuThanhVien==null||duLieuThanhVien.rows().isEmpty()||GraphicsEnvironment.isHeadless())return;
        if(duLieuThanhVien.invoice()!=null && duLieuThanhVien.invoice().idLuotKham()>0){
            Window chuSoHuu=SwingUtilities.getWindowAncestor(this);
            int vid=duLieuThanhVien.invoice().idLuotKham();
            new SwingWorker<BillingSlipData,Void>(){
                @Override protected BillingSlipData doInBackground(){
                    return vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhXemTruocKhung.loadFromDatabase(vid);
                }
                @Override protected void done(){
                    try{
                        var phieu=get();
                        if(phieu==null && duLieuThanhVien!=null && duLieuThanhVien.invoice()!=null){
                            phieu=vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhXemTruocKhung.fromInvoice(duLieuThanhVien.invoice(),null);
                        }
                        if(phieu!=null){
                            new vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhInHopThoai(chuSoHuu,phieu).setVisible(true);
                            return;
                        }
                    }catch(Exception ignored){}
                    if(duLieuThanhVien!=null && duLieuThanhVien.invoice()!=null){
                        var duPhongPhieu=vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhXemTruocKhung.fromInvoice(duLieuThanhVien.invoice(),null);
                        if(duPhongPhieu!=null){
                            new vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhInHopThoai(chuSoHuu,duPhongPhieu).setVisible(true);
                            return;
                        }
                    }
                    JOptionPane.showMessageDialog(ThanhToanVienPhiBieuMau.this,"Không tải được mẫu Bảng kê chi phí khám bệnh.","Lỗi xem phiếu in",JOptionPane.ERROR_MESSAGE);
                }
            }.execute();
            return;
        }
        try{tblThuNganThanhToanVienPhi.print(JTable.PrintMode.FIT_WIDTH,new MessageFormat("Dịch vụ - "+safe(duLieuThanhVien.patientName())+" - "+safe(duLieuThanhVien.visitCode())),new MessageFormat("Trang {0}"));}
        catch(PrinterException ex){JOptionPane.showMessageDialog(this,"Không thể in danh sách dịch vụ.","Lỗi in",JOptionPane.ERROR_MESSAGE);}
    }
    // Định dạng số tiền hiển thị trên giao diện
    private static String money(BigDecimal value){return value==null?"0":new DecimalFormat("#,##0",DecimalFormatSymbols.getInstance(Locale.US)).format(value);}
    // Chuẩn hóa
    private static String normalize(String text){return Normalizer.normalize(safe(text),Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT);}
    // Xuất dữ liệu XML 4210
    private void issueThuNganThanhToanXml4210(){
        if(duLieuThanhVien==null){JOptionPane.showMessageDialog(this,"Chưa có dữ liệu lượt khám để xuất XML 4210.");return;}
        JFileChooser fchThuNganThanhToanVienPhiFc=new JFileChooser();
        fchThuNganThanhToanVienPhiFc.setDialogTitle("Xuất hồ sơ XML 4210");
        fchThuNganThanhToanVienPhiFc.setSelectedFile(new java.io.File("XML4210_"+safe(duLieuThanhVien.patientCode())+"_"+safe(duLieuThanhVien.visitCode())+".xml"));
        if(fchThuNganThanhToanVienPhiFc.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        try{
            java.nio.file.Files.writeString(fchThuNganThanhToanVienPhiFc.getSelectedFile().toPath(),ThanhToanKhamBenhNguonDuLieu.buildXml4210(duLieuThanhVien),java.nio.charset.StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this,"Đã xuất thành công file XML 4210:\n"+fchThuNganThanhToanVienPhiFc.getSelectedFile().getAbsolutePath(),"XML 4210",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){
            JOptionPane.showMessageDialog(this,"Không ghi được file XML 4210: "+ex.getMessage(),"Lỗi XML 4210",JOptionPane.ERROR_MESSAGE);
        }
    }
    // Kiểm tra bảo hiểm thẻ
    private void checkInsuranceCard(){
        if(duLieuThanhVien==null||duLieuThanhVien.invoice()==null){JOptionPane.showMessageDialog(this,"Chưa có thông tin bệnh nhân để kiểm tra thẻ BHYT.");return;}
        try{
            String msg=UngDungHandlerFactory.getHoaDonDieuChinhHandler().checkTheBaoHiem(duLieuThanhVien.invoice().idBenhNhan());
            JOptionPane.showMessageDialog(this,msg,"Kiểm Tra Thẻ BHYT",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){
            JOptionPane.showMessageDialog(this,ex.getMessage(),"Lỗi kiểm tra thẻ",JOptionPane.ERROR_MESSAGE);
        }
    }
    // Lấy thông tin hiện tại nhân viên mã định danh
    private int currentEmployeeId(){
        var auth=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        return auth!=null?auth.idNhanVien():1;
    }
    // Hủy đang chọn dòng
    private void cancelThuNganThanhToanDongDichVuDaChon(){
        Dong dong2=rowAt(tblThuNganThanhToanVienPhi.getSelectedRow());
        if(dong2==null||duLieuThanhVien==null||duLieuThanhVien.invoice()==null){JOptionPane.showMessageDialog(this,"Chọn một dòng dịch vụ cần hủy.");return;}
        int ok=JOptionPane.showConfirmDialog(this,"Xác nhận hủy dòng dịch vụ \""+dong2.description()+"\" khỏi hóa đơn?","Hủy Dịch Vụ",JOptionPane.YES_NO_OPTION);
        if(ok!=JOptionPane.YES_OPTION)return;
        try{
            UngDungHandlerFactory.getHoaDonDieuChinhHandler().cancelDongHoaDon(duLieuThanhVien.invoice().id(),dong2.id(),currentEmployeeId());
            lamMoiHanhDong.run();
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Lỗi hủy dịch vụ",JOptionPane.ERROR_MESSAGE);}
    }
    // Xử lý giảm giá đang chọn dòng
    private void discountSelectedLine(boolean byPercent){
        Dong dong2=rowAt(tblThuNganThanhToanVienPhi.getSelectedRow());
        if(dong2==null||duLieuThanhVien==null||duLieuThanhVien.invoice()==null){JOptionPane.showMessageDialog(this,"Chọn một dòng dịch vụ cần giảm giá.");return;}
        String dauVao=JOptionPane.showInputDialog(this,byPercent?"Nhập % giảm giá (0 - 100):":"Nhập số tiền giảm (VNĐ):",byPercent?"Giảm Giá Theo %":"Giảm Giá Theo Số Tiền",JOptionPane.QUESTION_MESSAGE);
        if(dauVao==null||dauVao.isBlank())return;
        try{
            BigDecimal val=new BigDecimal(dauVao.trim().replace(",",""));
            BigDecimal coSo=dong2.amount()!=null?dong2.amount():BigDecimal.ZERO;
            BigDecimal giamGia=byPercent?coSo.multiply(val).divide(BigDecimal.valueOf(100),0,java.math.RoundingMode.HALF_UP):val;
            UngDungHandlerFactory.getHoaDonDieuChinhHandler().applyGiamGiaDongHoaDon(duLieuThanhVien.invoice().id(),dong2.id(),giamGia,currentEmployeeId());
            lamMoiHanhDong.run();
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"Giá trị giảm giá không hợp lệ: "+ex.getMessage(),"Lỗi giảm giá",JOptionPane.ERROR_MESSAGE);}
    }
    // Thay đổi đang chọn dòng đơn giá
    private void doiThuNganThanhToanDonGiaDongDaChon(){
        Dong dong2=rowAt(tblThuNganThanhToanVienPhi.getSelectedRow());
        if(dong2==null||duLieuThanhVien==null||duLieuThanhVien.invoice()==null){JOptionPane.showMessageDialog(this,"Chọn một dòng dịch vụ cần đổi giá.");return;}
        String dauVao=JOptionPane.showInputDialog(this,"Nhập đơn giá mới (VNĐ) cho \""+dong2.description()+"\":",dong2.unitPrice()!=null?dong2.unitPrice().stripTrailingZeros().toPlainString():"0");
        if(dauVao==null||dauVao.isBlank())return;
        try{
            BigDecimal giaMoi=new BigDecimal(dauVao.trim().replace(",",""));
            UngDungHandlerFactory.getHoaDonDieuChinhHandler().updateGiaDongHoaDon(duLieuThanhVien.invoice().id(),dong2.id(),giaMoi,currentEmployeeId());
            lamMoiHanhDong.run();
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"Đơn giá không hợp lệ: "+ex.getMessage(),"Lỗi đổi giá",JOptionPane.ERROR_MESSAGE);}
    }
    // Tính lại đang chọn hóa đơn
    private void recalculateSelectedInvoice(){
        if(duLieuThanhVien==null||duLieuThanhVien.invoice()==null){JOptionPane.showMessageDialog(this,"Chưa có hóa đơn để tính lại chi phí.");return;}
        try{
            UngDungHandlerFactory.getHoaDonDieuChinhHandler().recalculateHoaDon(duLieuThanhVien.invoice().id(),currentEmployeeId());
            lamMoiHanhDong.run();
            JOptionPane.showMessageDialog(this,"Đã đồng bộ và tính lại toàn bộ chi phí hóa đơn từ CSDL.","Cập Nhật Chi Phí",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Lỗi cập nhật chi phí",JOptionPane.ERROR_MESSAGE);}
    }
    // Hiển thị hóa đơn lịch sử
    private void openThuNganThanhToanLichSuHoaDon(){
        if(duLieuThanhVien==null||duLieuThanhVien.invoice()==null){JOptionPane.showMessageDialog(this,"Chưa có hóa đơn để xem lịch sử.");return;}
        try{
            var cacDong=UngDungHandlerFactory.getHoaDonDieuChinhHandler().getLichSuHoaDon(duLieuThanhVien.invoice().id());
            DefaultTableModel m=new DefaultTableModel(new String[]{"Thời Gian","Hành Động","Nội Dung","Kết Quả"},0){
                @Override public boolean isCellEditable(int r,int c){return false;}
            };
            for(Object[] r:cacDong)m.addRow(r);
            JTable tblThuNganThanhToanVienPhiDanhSach=new JTable(m);tblThuNganThanhToanVienPhiDanhSach.setFont(UngDungPhongChu.THAN);tblThuNganThanhToanVienPhiDanhSach.setRowHeight(24);
            tblThuNganThanhToanVienPhiDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
            JScrollPane scrThuNganThanhToanVienPhiVungCuon=new JScrollPane(tblThuNganThanhToanVienPhiDanhSach);scrThuNganThanhToanVienPhiVungCuon.setPreferredSize(new Dimension(760,340));
            JOptionPane.showMessageDialog(this,cacDong.isEmpty()?"Chưa có nhật ký thay đổi cho hóa đơn này.":scrThuNganThanhToanVienPhiVungCuon,"Lịch Sử Thay Đổi Hóa Đơn #"+duLieuThanhVien.invoice().soHoaDon(),JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Lỗi tải lịch sử",JOptionPane.ERROR_MESSAGE);}
    }
    // Lấy dịch vụ bảng
    public JTable getServiceTable(){return tblThuNganThanhToanVienPhi;}public JTree getCostTree(){return treThuNganThanhToanVienPhi;}public JTextField getSearchField(){return txtThuNganThanhToanVienPhiTimKiem;}public JPopupMenu getServicePopup(){return pumThuNganThanhToanVienPhiCuaSoBatLen;}public ThanhToanKhamBenhDuLieu getData(){return duLieuThanhVien;}
}
