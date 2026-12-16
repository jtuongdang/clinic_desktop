package vn.clinicmanagement.desktop.modules.billing.examination;

import vn.clinicmanagement.infrastructure.persistence.billing.HoaDonDieuChinhRepository;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.application.billing.*;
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
import static vn.clinicmanagement.desktop.modules.billing.examination.ThanhToanKhamBenhDuLieu.*;
import static vn.clinicmanagement.desktop.modules.billing.examination.ThanhToanBieuTuong.Kind.*;

/** Selected-visit billing window, based on the 1586 x 962 reference content area. */
public final class ThanhToanKhamBenhDesktop extends JPanel {
    @FunctionalInterface
    public interface PayerChangeHandler {
        KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> changePayer(
                int invoiceId, int lineId, String targetPayerType,
                BigDecimal fallbackServicePrice, BigDecimal fallbackInsurancePrice, Integer overrideCoverageRate);
    }

    private static final Color BLUE=new Color(0,113,232), DARK_RED=new Color(140,0,0);
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"), DAY=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JTextField search=new JTextField();
    private final JTree tree=new JTree();
    private final DefaultTableModel model=new DefaultTableModel(new String[]{"Ngày Y Lệnh","","Mã Tương Đương","Tên Dịch Vụ, Thuốc, Vật Tư","Loại Dịch Vụ","Đối Tượng","Nguồn Chi Trả","Giá BHYT","Đơn Vị"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    private final JTable table=new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter=new TableRowSorter<>(model);
    private final JPanel toolbar=new JPanel(new BorderLayout(12,0)), sidebar=new JPanel(new BorderLayout()),workspace=new JPanel(new BorderLayout()),footer=new JPanel(new BorderLayout());
    private final JPanel toolbarLeft=new JPanel(new FlowLayout(FlowLayout.LEFT,4,2));
    private final JPanel searchStrip=new JPanel(new BorderLayout(4,0)),warning=new JPanel(new BorderLayout(8,0)),summary=new JPanel(new GridLayout(2,5,18,6));
    private final JLabel all=new JLabel(),warningText=new JLabel(),patient=new JLabel(),insurance=new JLabel(),address=new JLabel(),payer=new JLabel();
    private final List<JButton> toolButtons=new ArrayList<>();
    private final Map<String,JLabel> totals=new LinkedHashMap<>();
    private final JPopupMenu popup=new JPopupMenu();
    private final List<JMenuItem> payerActionItems=new ArrayList<>();
    private ThanhToanKhamBenhDuLieu data;
    private Predicate<Dong> treeFilter=row->true;
    private boolean errorsOnly, rebuilding;
    private Runnable refreshAction=()->{};
    private PayerChangeHandler payerChangeHandler;
    private final JButton refresh,errors;
    private final JMenuItem information;
    private record Group(String text,Predicate<Dong> filter,boolean heading){@Override public String toString(){return text;}}

    public ThanhToanKhamBenhDesktop(ThanhToanKhamBenhDuLieu data){
        setLayout(new BorderLayout());setBackground(Color.WHITE);setPreferredSize(new Dimension(1220,720));
        toolbar.setName("payment.toolbar");toolbar.setBackground(new Color(248,250,252));toolbar.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,new Color(205,213,225)),new EmptyBorder(4,8,4,8)));
        toolbar.setPreferredSize(new Dimension(0,62));
        toolbarLeft.setOpaque(false);
        JButton menu=tool("",MENU,40);menu.setToolTipText("Menu");
        JButton print=tool("In",PRINT,56);print.addActionListener(e->printServices());
        refresh=tool("Làm Mới",REFRESH,72);refresh.addActionListener(e->refreshAction.run());
        JButton receipts=tool("Đợt Thanh Toán",DOCUMENT,112);receipts.addActionListener(e->showReceipts());
        JButton xmlBtn=tool("XML 4210",XML,76);xmlBtn.addActionListener(e->exportXml4210());
        JButton bhBtn=tool("Kiểm Tra Thẻ BH",INSURANCE,116);bhBtn.addActionListener(e->checkInsuranceCard());
        toolbar.add(toolbarLeft,BorderLayout.WEST);

        JPanel patientInfo=new JPanel(new GridLayout(3,1,0,1));patientInfo.setOpaque(false);
        for(JLabel l:List.of(patient,insurance,address)){l.setHorizontalAlignment(SwingConstants.RIGHT);l.setForeground(DARK_RED);patientInfo.add(l);}
        patient.setFont(UngDungPhongChu.BODY_BOLD);insurance.setFont(UngDungPhongChu.SMALL);address.setFont(UngDungPhongChu.SMALL);
        payer.setHorizontalAlignment(SwingConstants.CENTER);payer.setFont(UngDungPhongChu.BODY_BOLD);payer.setForeground(new Color(200,0,0));
        payer.setPreferredSize(new Dimension(84,50));payer.setBorder(new CompoundBorder(new MatteBorder(0,1,0,0,new Color(210,218,228)),new EmptyBorder(0,8,0,4)));
        JPanel toolbarRight=new JPanel(new BorderLayout(8,0));toolbarRight.setOpaque(false);
        toolbarRight.add(patientInfo,BorderLayout.CENTER);toolbarRight.add(payer,BorderLayout.EAST);
        toolbar.add(toolbarRight,BorderLayout.EAST);
        add(toolbar,BorderLayout.NORTH);

        JPopupMenu mainMenu=new JPopupMenu();JMenuItem printItem=new JMenuItem("In danh sách dịch vụ");printItem.addActionListener(e->printServices());mainMenu.add(printItem);
        JMenuItem reload=new JMenuItem("Làm mới");reload.addActionListener(e->refreshAction.run());mainMenu.add(reload);
        JMenuItem close=new JMenuItem("Đóng");close.addActionListener(e->{Window w=SwingUtilities.getWindowAncestor(this);if(w instanceof ThanhToanKhamBenhHopThoai)w.dispose();});mainMenu.add(close);menu.addActionListener(e->mainMenu.show(menu,0,menu.getHeight()));

        sidebar.setName("payment.sidebar");sidebar.setBackground(Color.WHITE);sidebar.setPreferredSize(new Dimension(238,0));sidebar.setBorder(new MatteBorder(0,0,0,1,new Color(205,213,225)));
        all.setOpaque(true);all.setBackground(BLUE);all.setForeground(Color.WHITE);all.setFont(UngDungPhongChu.SMALL_BOLD);all.setPreferredSize(new Dimension(0,28));all.setBorder(new EmptyBorder(0,10,0,8));all.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        all.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){tree.clearSelection();treeFilter=row->true;applyFilter();}});sidebar.add(all,BorderLayout.NORTH);
        tree.setName("payment.tree");tree.setRootVisible(false);tree.setShowsRootHandles(true);tree.setRowHeight(24);tree.setFont(UngDungPhongChu.SMALL);tree.setBorder(new EmptyBorder(4,4,4,4));
        tree.setCellRenderer(new DefaultTreeCellRenderer(){@Override public Component getTreeCellRendererComponent(JTree t,Object value,boolean selected,boolean expanded,boolean leaf,int row,boolean focus){
            super.getTreeCellRendererComponent(t,value,selected,expanded,leaf,row,false);setIcon(null);setOpenIcon(null);setClosedIcon(null);Object object=((DefaultMutableTreeNode)value).getUserObject();
            setFont(object instanceof Group group&&group.heading()?UngDungPhongChu.SMALL_BOLD:UngDungPhongChu.SMALL);
            setBorder(new EmptyBorder(1,4,1,4));
            return this;
        }});
        tree.addTreeSelectionListener(e->{if(rebuilding)return;var node=(DefaultMutableTreeNode)tree.getLastSelectedPathComponent();treeFilter=node!=null&&node.getUserObject() instanceof Group group?group.filter():row->true;applyFilter();});
        JScrollPane treeScroll=new JScrollPane(tree);treeScroll.setBorder(null);sidebar.add(treeScroll,BorderLayout.CENTER);add(sidebar,BorderLayout.WEST);

        searchStrip.setName("payment.search");searchStrip.setBackground(new Color(255,253,220));searchStrip.setPreferredSize(new Dimension(0,30));searchStrip.setBorder(new MatteBorder(0,0,1,0,new Color(205,213,225)));
        search.setFont(UngDungPhongChu.BODY);search.setBackground(new Color(255,253,220));search.setBorder(new EmptyBorder(2,8,2,6));
        search.putClientProperty("JTextField.placeholderText","Tìm kiếm (Ctrl+F)");searchStrip.add(search,BorderLayout.CENTER);
        JButton searchButton=new JButton(new ThanhToanBieuTuong(SEARCH,18));searchButton.setPreferredSize(new Dimension(32,28));searchButton.setBorder(new MatteBorder(0,1,0,0,new Color(205,213,225)));searchButton.setContentAreaFilled(false);searchButton.setFocusPainted(false);searchButton.addActionListener(e->applyFilter());searchStrip.add(searchButton,BorderLayout.EAST);
        search.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){applyFilter();}public void removeUpdate(DocumentEvent e){applyFilter();}public void changedUpdate(DocumentEvent e){applyFilter();}});

        table.setName("payment.table");table.setRowSorter(sorter);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);table.setFont(UngDungPhongChu.BODY);table.setRowHeight(26);table.setShowGrid(false);table.setIntercellSpacing(new Dimension(0,0));table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.setSelectionBackground(BLUE);table.setSelectionForeground(Color.WHITE);table.getTableHeader().setReorderingAllowed(false);table.getTableHeader().setFont(UngDungPhongChu.SMALL_BOLD);table.getTableHeader().setPreferredSize(new Dimension(0,28));
        DefaultTableCellRenderer header=new DefaultTableCellRenderer();header.setHorizontalAlignment(SwingConstants.LEFT);header.setBackground(new Color(241,245,249));header.setBorder(new CompoundBorder(new MatteBorder(0,0,1,1,new Color(220,226,234)),new EmptyBorder(0,6,0,4)));table.getTableHeader().setDefaultRenderer(header);table.getTableHeader().setBackground(new Color(241,245,249));
        DefaultTableCellRenderer renderer=new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int r,int col){
            super.getTableCellRendererComponent(t,value,selected,false,r,col);setBorder(new EmptyBorder(0,6,0,6));setIcon(null);setHorizontalAlignment(col==7?SwingConstants.RIGHT:SwingConstants.LEFT);
            Dong row=rowAt(r);if(!selected){setBackground(r%2==0?Color.WHITE:new Color(246,248,251));setForeground(row!=null&&safe(row.subject()).equals("Hao phí khác")?Color.RED:Color.BLACK);}
            if(col==1&&row!=null&&row.confirmed())setIcon(new ThanhToanBieuTuong(CHECK,16));
            setToolTipText(col==7?"Giá BHYT từ danh mục hiện tại; số tiền BHYT đã chốt hiển thị ở tổng hóa đơn.":value==null?null:value.toString());return this;
        }};
        table.setDefaultRenderer(Object.class,renderer);table.setComponentPopupMenu(popup);
        table.addMouseListener(new MouseAdapter(){private void select(MouseEvent e){if(e.isPopupTrigger()||SwingUtilities.isRightMouseButton(e)){int row=table.rowAtPoint(e.getPoint());if(row>=0)table.setRowSelectionInterval(row,row);else table.clearSelection();boolean hasRow=table.getSelectedRow()>=0;information.setEnabled(hasRow);for(JMenuItem item:payerActionItems)item.setEnabled(hasRow);}}
            @Override public void mousePressed(MouseEvent e){select(e);}@Override public void mouseReleased(MouseEvent e){select(e);}});
        JScrollPane tableScroll=new JScrollPane(table);tableScroll.setColumnHeaderView(table.getTableHeader());tableScroll.setBorder(null);
        workspace.add(searchStrip,BorderLayout.NORTH);workspace.add(tableScroll,BorderLayout.CENTER);workspace.add(footer,BorderLayout.SOUTH);add(workspace,BorderLayout.CENTER);

        warning.setBorder(new CompoundBorder(new MatteBorder(1,0,1,0,new Color(205,213,225)),new EmptyBorder(3,8,3,8)));warning.setBackground(new Color(248,250,252));warning.setPreferredSize(new Dimension(0,34));
        warningText.setForeground(new Color(190,20,20));warningText.setFont(UngDungPhongChu.SMALL_BOLD);
        warning.add(warningText,BorderLayout.CENTER);
        JPanel warningActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));warningActions.setOpaque(false);errors=new JButton("✓ Danh Sách Dịch Vụ Lỗi");errors.setFont(UngDungPhongChu.SMALL);errors.setBackground(new Color(255,222,94));errors.addActionListener(e->{errorsOnly=!errorsOnly;errors.setText(errorsOnly?"Tất Cả Dịch Vụ":"✓ Danh Sách Dịch Vụ Lỗi");applyFilter();});warningActions.add(errors);warning.add(warningActions,BorderLayout.EAST);
        footer.add(warning,BorderLayout.NORTH);

        summary.setBackground(Color.WHITE);summary.setBorder(new EmptyBorder(8,12,10,12));summary.setPreferredSize(new Dimension(0,66));
        footer.add(summary,BorderLayout.CENTER);
        // Sắp xếp 2 hàng x 5 cột thẳng hàng cho phần tổng hợp chi phí
        String[] keys={"Tổng chi phí:","BHYT:","Miễn giảm dịch vụ:","Nguồn khác:","Bệnh nhân:","Tạm ứng:","Đã thu:","Miễn giảm hóa đơn:","Còn nợ:"};
        for(String key:keys){
            JPanel cell=new JPanel(new BorderLayout(6,0));cell.setOpaque(false);
            JLabel label=new JLabel(key);label.setFont(UngDungPhongChu.SMALL_BOLD);label.setForeground(new Color(51,65,85));
            JLabel value=new JLabel("0",SwingConstants.RIGHT);value.setFont(UngDungPhongChu.BODY_BOLD);
            value.setForeground(key.equals("Tạm ứng:")||key.equals("Đã thu:")?new Color(29,78,216):new Color(190,20,20));
            totals.put(key,value);cell.add(label,BorderLayout.WEST);cell.add(value,BorderLayout.CENTER);summary.add(cell);
        }
        summary.add(new JLabel()); // Ô trống thứ 10 để giữ thẳng 2 hàng 5 cột
        payerSubmenu("Bảo Hiểm Y Tế (BHYT)",SHIELD,
                new PayerOption("Áp dụng đối tượng BHYT","BHYT"));
        payerSubmenu("Viện Phí (Thu Phí)",COINS,
                new PayerOption("Áp dụng đối tượng Viện phí","THU_PHI"));
        actionItem("Hủy Dịch Vụ",CANCEL,this::cancelSelectedLine);
        popup.addSeparator();
        discountSubmenu();
        actionItem("Thay Đổi Giá",TAG,this::changeSelectedLinePrice);
        actionItem("Cập Nhật Lại Chi Phí",CALCULATOR,this::recalculateSelectedInvoice);
        popup.addSeparator();
        historySubmenu();
        information=new JMenuItem("Thông Tin Dịch Vụ",new ThanhToanBieuTuong(INFO,18));information.addActionListener(e->showServiceInfo());popup.add(information);
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_F,InputEvent.CTRL_DOWN_MASK),"find");getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_F,InputEvent.META_DOWN_MASK),"find");getActionMap().put("find",new AbstractAction(){public void actionPerformed(ActionEvent e){search.requestFocusInWindow();search.selectAll();}});
        for(Component c:popup.getComponents())if(c instanceof JMenuItem item){item.setFont(UngDungPhongChu.BODY);item.setDisabledIcon(item.getIcon());}
        applyDefaultColumnWidths();
        bindData(data);
    }
    private record PayerOption(String label,String targetPayer){}
    // Tạo nút trên thanh công cụ với kích thước chuẩn đồng bộ hệ thống
    private JButton tool(String title,ThanhToanBieuTuong.Kind icon,int width){
        JButton b=new JButton(title,new ThanhToanBieuTuong(icon,24));
        b.setPreferredSize(new Dimension(width,50));
        b.setVerticalTextPosition(SwingConstants.BOTTOM);b.setHorizontalTextPosition(SwingConstants.CENTER);
        b.setFont(UngDungPhongChu.SMALL);b.setIconTextGap(2);b.setMargin(new Insets(2,2,2,2));
        b.setBorderPainted(false);b.setContentAreaFilled(false);b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toolButtons.add(b);toolbarLeft.add(b);return b;
    }
    // Căn chiều rộng cột bảng hợp lý để không bị cắt tiêu đề
    private void applyDefaultColumnWidths(){
        int[] widths={120,26,120,290,115,115,130,90,68};
        for(int c=0;c<widths.length;c++){
            TableColumn col=table.getColumnModel().getColumn(c);
            col.setPreferredWidth(widths[c]);
            col.setMinWidth(c==1?24:55);
        }
    }
    // Xử lý thao tác mục
    private void actionItem(String title,ThanhToanBieuTuong.Kind icon,Runnable action){JMenuItem item=new JMenuItem(title,new ThanhToanBieuTuong(icon,20));item.addActionListener(e->action.run());popup.add(item);}
    // Xử lý giảm giá submenu
    private void discountSubmenu(){
        JMenu menu=new JMenu("Giảm Giá");menu.setIcon(new ThanhToanBieuTuong(PERCENT,20));
        JMenuItem byPct=new JMenuItem("Giảm theo phần trăm");byPct.addActionListener(e->discountSelectedLine(true));menu.add(byPct);
        JMenuItem byAmt=new JMenuItem("Giảm theo số tiền");byAmt.addActionListener(e->discountSelectedLine(false));menu.add(byAmt);
        popup.add(menu);
    }
    // Xử lý lịch sử submenu
    private void historySubmenu(){
        JMenu menu=new JMenu("Lịch Sử Dịch Vụ");menu.setIcon(new ThanhToanBieuTuong(HISTORY,20));
        JMenuItem view=new JMenuItem("Xem nhật ký thay đổi");view.addActionListener(e->showInvoiceHistory());menu.add(view);
        popup.add(menu);
    }
    // Xử lý payer submenu
    private void payerSubmenu(String title,ThanhToanBieuTuong.Kind icon,PayerOption... options){
        JMenu menu=new JMenu(title);menu.setIcon(new ThanhToanBieuTuong(icon,20));
        for(PayerOption opt:options){
            JMenuItem entry=new JMenuItem(opt.label());
            entry.setName("payer."+opt.targetPayer()+"."+opt.label());
            entry.addActionListener(e->changeSelectedLinePayer(opt.targetPayer(),opt.label()));
            payerActionItems.add(entry);
            menu.add(entry);
        }
        popup.add(menu);
    }
    // Gán làm mới thao tác
    public void setRefreshAction(Runnable action){refreshAction=Objects.requireNonNull(action);}
    // Gán payer change bộ xử lý
    public void setPayerChangeHandler(PayerChangeHandler handler){this.payerChangeHandler=handler;}
    // Gán đang tải
    public void setLoading(boolean loading){refresh.setEnabled(!loading);warningText.setText(loading?"Đang tải dữ liệu thanh toán...":warningText.getText());}
    // Hiển thị lỗi
    public void showError(String message){refresh.setEnabled(true);warningText.setText(message);}

    // Thay đổi đang chọn dòng payer
    public void changeSelectedLinePayer(String targetPayerType,String optionLabel){
        Dong row=rowAt(table.getSelectedRow());
        if(row==null||data==null||data.invoice()==null){
            if(!GraphicsEnvironment.isHeadless())JOptionPane.showMessageDialog(this,"Vui lòng chọn một dòng dịch vụ cần chuyển đối tượng.","Thông báo",JOptionPane.WARNING_MESSAGE);
            return;
        }
        int invoiceId=data.invoice().id();
        int lineId=row.id();
        BigDecimal svcPrice=row.catalogServicePrice()!=null&&row.catalogServicePrice().signum()>0?row.catalogServicePrice():row.unitPrice();
        BigDecimal insPrice=row.insurancePrice();
        Integer rate=data.insuranceRate()>0?data.insuranceRate():(!safe(data.insuranceNumber()).isEmpty()?80:null);

        if(payerChangeHandler!=null){
            if(GraphicsEnvironment.isHeadless()){
                var result=payerChangeHandler.changePayer(invoiceId,lineId,targetPayerType,svcPrice,insPrice,rate);
                handlePayerChangeResult(row,optionLabel,result);
                return;
            }
            setLoading(true);
            new SwingWorker<KetQua<ChangeChiTietHoaDonDoiTuongBienNhan>,Void>(){
                @Override protected KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> doInBackground(){
                    return payerChangeHandler.changePayer(invoiceId,lineId,targetPayerType,svcPrice,insPrice,rate);
                }
                @Override protected void done(){
                    setLoading(false);
                    try{
                        handlePayerChangeResult(row,optionLabel,get());
                    }catch(Exception ex){
                        showError("Không thể chuyển đối tượng dịch vụ: "+ex.getMessage());
                    }
                }
            }.execute();
            return;
        }
        applyLocalPayerChange(row,targetPayerType,svcPrice,insPrice,rate!=null?rate:0);
    }

    // Xử lý payer change kết quả
    private void handlePayerChangeResult(Dong row,String optionLabel,KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> result){
        if(result==null||result.isFailure()){
            String msg=result!=null&&result.getError().isPresent()?result.getError().get().message():"Chuyển đối tượng dịch vụ thất bại.";
            showError(msg);
            if(!GraphicsEnvironment.isHeadless())JOptionPane.showMessageDialog(this,msg,"Không thể chuyển đối tượng",JOptionPane.ERROR_MESSAGE);
            return;
        }
        var receipt=result.valueOrThrow();
        refreshAction.run();
        if(!GraphicsEnvironment.isHeadless()){
            StringBuilder sb=new StringBuilder();
            sb.append("Đã thực hiện \"").append(optionLabel).append("\" cho dịch vụ:\n")
              .append("• ").append(safe(row.description())).append("\n")
              .append("• Tổng chi phí mới: ").append(money(receipt.totalAmount())).append(" VNĐ\n")
              .append("• Quỹ BHYT chi trả: ").append(money(receipt.insurancePaidAmount())).append(" VNĐ\n")
              .append("• Miễn giảm dịch vụ: ").append(money(receipt.serviceDiscountAmount())).append(" VNĐ\n")
              .append("• Bệnh nhân phải trả: ").append(money(receipt.patientPaidAmount())).append(" VNĐ\n")
              .append("• Đã thu (ròng): ").append(money(receipt.amountPaid())).append(" VNĐ");
            if(receipt.pendingRefundAmount()!=null&&receipt.pendingRefundAmount().signum()>0){
                sb.append("\n\n→ Phát sinh tiền dư CẦN HOÀN TRẢ cho bệnh nhân: ").append(money(receipt.pendingRefundAmount())).append(" VNĐ (chi hoàn tại quầy Thu ngân).");
            }else if(receipt.remainingAmount()!=null&&receipt.remainingAmount().signum()>0){
                sb.append("\n\n→ Phát sinh CÒN NỢ cần thu bổ sung: ").append(money(receipt.remainingAmount())).append(" VNĐ.");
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
        HoaDon domainInv=new HoaDon();
        HoaDonDuLieu oldInv=data.invoice();
        domainInv.setId(oldInv.id());
        domainInv.setSoHoaDon(oldInv.invoiceNumber());
        domainInv.setMaLuotKham(oldInv.visitId());
        domainInv.setMaBenhNhan(oldInv.patientId());
        domainInv.setMaCoSo(oldInv.facilityId());
        domainInv.setNgayLap(oldInv.invoiceDate());
        domainInv.setSoTienTamUng(zero(oldInv.advanceAmount()));
        domainInv.setSoTienGiamGia(zero(oldInv.discountAmount()));
        domainInv.setChietKhauPhanTram(zero(oldInv.discountPercentage()));
        domainInv.setLyDoGiamGia(safe(oldInv.discountReason()));
        domainInv.setDaThanhToan(zero(oldInv.amountPaid()));
        domainInv.setSoTienHoanTra(zero(oldInv.refundAmount()));
        domainInv.setTrangThai(oldInv.status());
        domainInv.setGhiChu(oldInv.notes());

        List<Dong> updatedRows=new ArrayList<>();
        List<HoaDonDongDuLieu> updatedLines=new ArrayList<>();
        for(Dong r:data.rows()){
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
            domainInv.addChiTiet(ct);
        }
        domainInv.recalculateAfterPayerChange();
        boolean paid=domainInv.getTrangThai()==vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon.DA_THANH_TOAN;
        for(int i=0;i<data.rows().size();i++){
            Dong r=data.rows().get(i);
            ChiTietHoaDon ct=domainInv.getChiTietHoaDons().get(i);
            String rawPayer=ct.getDoiTuongThanhToan();
            String subj=switch(rawPayer){
                case "BHYT"->"BHYT";
                case "BHYT_DICH_VU"->"BHYT + Dịch vụ";
                case "MIEN_PHI"->"Miễn phí";
                default->"Thu phí";
            };
            String src=switch(rawPayer){
                case "BHYT"->ct.getTyLeHuong()>0?"Quỹ BHYT ("+ct.getTyLeHuong()+"%)":"Quỹ BHYT / Đồng chi trả";
                case "BHYT_DICH_VU"->ct.getTyLeHuong()>0?"Quỹ BHYT ("+ct.getTyLeHuong()+"%) + BN tự trả":"Quỹ BHYT + BN tự trả chênh lệch";
                case "MIEN_PHI"->"Miễn giảm dịch vụ";
                default->"Bệnh nhân tự trả";
            };
            updatedRows.add(new Dong(r.id(),r.orderedAt(),r.equivalentCode(),r.description(),r.serviceType(),
                    subj,src,r.insurancePrice(),r.unit(),ct.getSoLuong(),ct.getDonGia(),ct.getThanhTien(),
                    r.category(),r.department(),r.doctor(),paid,
                    rawPayer,r.catalogServicePrice(),ct.getSoTienBHYT(),ct.getSoTienMienGiam(),ct.getSoTienBenhNhan()));
            updatedLines.add(new HoaDonDongDuLieu(ct.getId(),"",0,ct.getMoTa(),ct.getSoLuong(),ct.getDonGia(),ct.getThanhTien(),
                    rawPayer,ct.getGiaBHYT(),ct.getTyLeHuong(),ct.getSoTienBHYT(),ct.getSoTienMienGiam(),ct.getSoTienBenhNhan()));
        }
        HoaDonDuLieu newInv=new HoaDonDuLieu(
                oldInv.id(),oldInv.invoiceNumber(),oldInv.visitId(),oldInv.patientId(),oldInv.facilityId(),oldInv.invoiceDate(),
                domainInv.getTongTien(),domainInv.getSoTienBaoHiemChiTra(),domainInv.getSoTienTamUng(),domainInv.getSoTienGiamGia(),
                domainInv.getChietKhauPhanTram(),domainInv.getLyDoGiamGia(),domainInv.getSoTienBenhNhanChiTra(),domainInv.getDaThanhToan(),
                domainInv.getRemainingAmount(),domainInv.getTrangThai(),domainInv.getGhiChu(),updatedLines,oldInv.receipts(),
                domainInv.getTotalServiceDiscountAmount(),domainInv.getSoTienHoanTra(),domainInv.getPendingRefundAmount(),oldInv.refunds());
        bindData(new ThanhToanKhamBenhDuLieu(
                data.patientName(),data.patientCode(),data.birthYear(),data.age(),data.gender(),data.address(),
                data.insuranceNumber(),data.insuranceRate(),data.insuranceRemaining(),data.visitCode(),
                newInv,updatedRows,data.collectors(),"",data.subject()));
    }

    // Gắn kết dữ liệu
    public void bindData(ThanhToanKhamBenhDuLieu value){
        data=value;model.setRowCount(0);treeFilter=row->true;errorsOnly=false;errors.setText("✓ Danh Sách Dịch Vụ Lỗi");
        if(value!=null)for(Dong row:value.rows())model.addRow(new Object[]{row.orderedAt()==null?"":row.orderedAt().format(TIME),"",safe(row.equivalentCode()),safe(row.description()),safe(row.serviceType()),safe(row.subject()),safe(row.paymentSource()),money(row.insurancePrice()),safe(row.unit())});
        patient.setText(value==null?"":safe(value.patientName())+" | "+safe(value.patientCode())+" | "+safe(value.birthYear())+" ("+safe(value.age())+" tuổi) | "+safe(value.gender()));
        insurance.setText(value==null?"":"Mã VP : "+safe(value.visitCode())+(safe(value.insuranceNumber()).isEmpty()?" | "+safe(value.subject()):" | "+safe(value.insuranceNumber()))+(safe(value.insuranceRemaining()).isEmpty()?"":" | "+safe(value.insuranceRemaining())));address.setText(value==null?"":safe(value.address()));
        boolean covered=value!=null&&"BHYT".equalsIgnoreCase(safe(value.subject()));payer.setText(value==null?"":covered?"<html><center>BHYT<br><font color='blue'>"+(value.insuranceRate()>0?value.insuranceRate()+"%":"")+"</font></center></html>":safe(value.subject()));
        rebuildTree();refreshTotals();applyFilter();if(table.getRowCount()>0)table.setRowSelectionInterval(0,0);refresh.setEnabled(true);revalidate();repaint();
    }
    // Dựng lại cây danh mục
    private void rebuildTree(){
        rebuilding=true;DefaultMutableTreeNode root=new DefaultMutableTreeNode("root");
        DefaultMutableTreeNode subject=heading(root,"Đối Tượng Dịch Vụ"),category=heading(root,"Loại Chi Phí"),date=heading(root,"Ngày Y Lệnh"),department=heading(root,"Khoa Chỉ Định"),doctor=heading(root,"Người Chỉ Định"),receipts=heading(root,"Phiếu Thu");
        if(data!=null){
            group(subject,row->orDefault(row.subject(),"Chưa xác định đối tượng"));
            group(category,row->orDefault(row.category(),"Khác"));
            group(date,row->row.orderedAt()==null?"Chưa có ngày y lệnh":row.orderedAt().format(DAY));
            group(department,row->orDefault(row.department(),"Chưa xác định khoa"));
            group(doctor,row->orDefault(row.doctor(),"Chưa gán bác sĩ"));
            if(data.invoice()!=null){
                if(data.invoice().receipts()!=null)for(var receipt:data.invoice().receipts()){String who=safe(data.collectors().get(receipt.cashierId()));if(who.isEmpty())who="Phiếu thu #"+receipt.id();receipts.add(new DefaultMutableTreeNode(new Group(who+" ("+money(receipt.amount())+")",row->true,false)));}
                if(data.invoice().refunds()!=null)for(var refund:data.invoice().refunds()){String who=safe(data.collectors().get(refund.cashierId()));if(who.isEmpty())who="Hoàn trả #"+refund.id();else who="Hoàn trả - "+who;receipts.add(new DefaultMutableTreeNode(new Group(who+" (-"+money(refund.amount())+")",row->true,false)));}
            }
        }
        tree.setModel(new DefaultTreeModel(root));for(int i=0;i<tree.getRowCount();i++)tree.expandRow(i);rebuilding=false;
    }
    // Xử lý heading
    private DefaultMutableTreeNode heading(DefaultMutableTreeNode root,String name){var node=new DefaultMutableTreeNode(new Group(name,row->true,true));root.add(node);return node;}
    // Xử lý hoặc mặc định
    private static String orDefault(String value,String fallback){String cleaned=safe(value);return cleaned.isEmpty()?fallback:cleaned;}
    // Nhóm
    private void group(DefaultMutableTreeNode parent,Function<Dong,String> key){Map<String,BigDecimal> grouped=new LinkedHashMap<>();for(Dong row:data.rows()){String value=safe(key.apply(row));grouped.merge(value,zero(row.amount()),BigDecimal::add);}grouped.forEach((name,amount)->parent.add(new DefaultMutableTreeNode(new Group(name+" ("+money(amount)+")",row->safe(key.apply(row)).equals(name),false))));}
    // Làm mới totals
    private void refreshTotals(){
        HoaDonDuLieu invoice=data==null?null:data.invoice();for(JLabel label:totals.values())label.setText("0");
        if(invoice!=null){
            setTotal("Tổng chi phí:",invoice.totalAmount());
            setTotal("Tạm ứng:",invoice.advanceAmount());
            setTotal("BHYT:",invoice.insurancePaidAmount());
            setTotal("Đã thu:",invoice.amountPaid());
            if(invoice.serviceDiscountAmount()!=null&&invoice.serviceDiscountAmount().signum()>0){
                setTotal("Miễn giảm dịch vụ:",invoice.serviceDiscountAmount());
            }
            setTotal("Miễn giảm hóa đơn:",invoice.discountAmount());
            if(invoice.pendingRefundAmount()!=null&&invoice.pendingRefundAmount().signum()>0){
                setTotal("Nguồn khác:",invoice.pendingRefundAmount());
                totals.get("Nguồn khác:").setToolTipText("Số tiền dư cần hoàn trả bệnh nhân tại Thu ngân.");
            }else if(invoice.refundAmount()!=null&&invoice.refundAmount().signum()>0){
                setTotal("Nguồn khác:",invoice.refundAmount());
                totals.get("Nguồn khác:").setToolTipText("Tổng số tiền Thu ngân đã chi hoàn trả cho bệnh nhân.");
            }else{
                totals.get("Nguồn khác:").setToolTipText("Chưa có số liệu nguồn chi trả khác.");
            }
            setTotal("Còn nợ:",invoice.remainingAmount());
            setTotal("Bệnh nhân:",invoice.patientPaidAmount());
        }
        totals.get("Miễn giảm dịch vụ:").setToolTipText("Tổng số tiền miễn giảm từ các dịch vụ đối tượng Miễn phí.");
        all.setText("Tất Cả Dịch Vụ ("+(invoice==null?"0":money(invoice.totalAmount()))+")");
    }
    // Gán tổng
    private void setTotal(String key,BigDecimal n){totals.get(key).setText(money(n));}
    // Lọc danh sách theo điều kiện đang chọn
    private void applyFilter(){
        String query=normalize(search.getText());sorter.setRowFilter(new RowFilter<>(){@Override public boolean include(Entry<? extends DefaultTableModel,? extends Integer> entry){if(data==null||entry.getIdentifier()>=data.rows().size())return false;Dong row=data.rows().get(entry.getIdentifier());if(!treeFilter.test(row)||errorsOnly&&!missingPrice(row))return false;return query.isEmpty()||normalize(safe(row.description())+" "+safe(row.equivalentCode())+" "+safe(row.subject())+" "+safe(row.category())).contains(query);}});
        long missing=data==null?0:data.rows().stream().filter(this::missingPrice).count();
        HoaDonDuLieu inv=data==null?null:data.invoice();
        BigDecimal pendingRefund=inv!=null&&inv.pendingRefundAmount()!=null?inv.pendingRefundAmount():BigDecimal.ZERO;
        String message=data==null?"Chưa tải thông tin thanh toán."
                :!safe(data.message()).isEmpty()?data.message()
                :missing>0?"[1/"+missing+"] Cảnh báo : Có "+missing+" dịch vụ không có đơn giá !"
                :pendingRefund.signum()>0?"Thông báo : Hóa đơn có khoản tiền dư cần hoàn trả bệnh nhân tại Thu ngân: "+money(pendingRefund)+" VNĐ"
                :"";
        warningText.setText(message);errors.setEnabled(missing>0);
    }
    // Xử lý missing đơn giá
    private boolean missingPrice(Dong row){return row.unitPrice()==null||row.unitPrice().signum()<=0;}
    // Xử lý dòng tại
    private Dong rowAt(int viewRow){return data==null||viewRow<0?null:data.rows().get(table.convertRowIndexToModel(viewRow));}
    // Hiển thị dịch vụ thông tin
    private void showServiceInfo(){Dong row=rowAt(table.getSelectedRow());if(row==null)return;JTextArea text=new JTextArea("Dịch vụ: "+safe(row.description())+"\nNhóm: "+safe(row.category())+"\nĐối tượng: "+safe(row.subject())+"\nNguồn chi trả: "+safe(row.paymentSource())+"\nSố lượng: "+(row.quantity()==null?"":row.quantity().stripTrailingZeros().toPlainString())+"\nĐơn giá hóa đơn: "+money(row.unitPrice())+"\nGiá BHYT danh mục: "+money(row.insurancePrice())+"\nThành tiền: "+money(row.amount())+"\nQuỹ BHYT trả: "+money(row.insuranceAmount())+"\nMiễn giảm: "+money(row.discountAmount())+"\nBệnh nhân trả: "+money(row.patientAmount())+"\nKhoa chỉ định: "+safe(row.department())+"\nNgười chỉ định: "+safe(row.doctor()));text.setEditable(false);text.setFont(UngDungPhongChu.BODY);JOptionPane.showMessageDialog(this,text,"Thông tin dịch vụ",JOptionPane.INFORMATION_MESSAGE);}
    // Hiển thị danh sách phiếu thu
    private void showReceipts(){
        DefaultTableModel receipts=new DefaultTableModel(new String[]{"Chứng từ","Loại","Ngày giờ","Người thực hiện","Số tiền","Ghi chú / Lý do"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
        if(data!=null&&data.invoice()!=null){
            if(data.invoice().receipts()!=null)for(var receipt:data.invoice().receipts())receipts.addRow(new Object[]{"PT-"+receipt.id(),"Phiếu thu (+)",receipt.paymentTime()==null?"":receipt.paymentTime().format(TIME),data.collectors().getOrDefault(receipt.cashierId(),""),"+"+money(receipt.amount()),receipt.notes()});
            if(data.invoice().refunds()!=null)for(var refund:data.invoice().refunds())receipts.addRow(new Object[]{"HT-"+refund.id(),"Phiếu hoàn (-)",refund.refundTime()==null?"":refund.refundTime().format(TIME),data.collectors().getOrDefault(refund.cashierId(),""),"-"+money(refund.amount()),refund.reason()});
        }
        JTable view=new JTable(receipts);view.setFont(UngDungPhongChu.BODY);JScrollPane scroll=new JScrollPane(view);scroll.setPreferredSize(new Dimension(850,320));JOptionPane.showMessageDialog(this,receipts.getRowCount()==0?"Chưa có phiếu thu/hoàn trả cho hóa đơn này.":scroll,"Chứng từ thanh toán & hoàn trả",JOptionPane.PLAIN_MESSAGE);
    }
    // In các dịch vụ
    private void printServices(){
        if(data==null||data.rows().isEmpty()||GraphicsEnvironment.isHeadless())return;
        if(data.invoice()!=null && data.invoice().visitId()>0){
            Window owner=SwingUtilities.getWindowAncestor(this);
            int vid=data.invoice().visitId();
            new SwingWorker<vn.clinicmanagement.application.reports.PhieuInVienPhiDuLieu.BillingSlipData,Void>(){
                @Override protected vn.clinicmanagement.application.reports.PhieuInVienPhiDuLieu.BillingSlipData doInBackground(){
                    return vn.clinicmanagement.desktop.modules.print.billing.YTeVienPhiPhieuDesktop.loadFromDatabase(vid);
                }
                @Override protected void done(){
                    try{
                        var slip=get();
                        if(slip==null && data!=null && data.invoice()!=null){
                            slip=vn.clinicmanagement.desktop.modules.print.billing.YTeVienPhiPhieuDesktop.fromInvoice(data.invoice(),null);
                        }
                        if(slip!=null){
                            new vn.clinicmanagement.desktop.modules.print.billing.YTeVienPhiPhieuHopThoai(owner,slip).setVisible(true);
                            return;
                        }
                    }catch(Exception ignored){}
                    if(data!=null && data.invoice()!=null){
                        var fallbackSlip=vn.clinicmanagement.desktop.modules.print.billing.YTeVienPhiPhieuDesktop.fromInvoice(data.invoice(),null);
                        if(fallbackSlip!=null){
                            new vn.clinicmanagement.desktop.modules.print.billing.YTeVienPhiPhieuHopThoai(owner,fallbackSlip).setVisible(true);
                            return;
                        }
                    }
                    JOptionPane.showMessageDialog(ThanhToanKhamBenhDesktop.this,"Không tải được mẫu Bảng kê chi phí khám bệnh.","Lỗi xem phiếu in",JOptionPane.ERROR_MESSAGE);
                }
            }.execute();
            return;
        }
        try{table.print(JTable.PrintMode.FIT_WIDTH,new MessageFormat("Dịch vụ - "+safe(data.patientName())+" - "+safe(data.visitCode())),new MessageFormat("Trang {0}"));}
        catch(PrinterException ex){JOptionPane.showMessageDialog(this,"Không thể in danh sách dịch vụ.","Lỗi in",JOptionPane.ERROR_MESSAGE);}
    }
    // Định dạng số tiền hiển thị trên giao diện
    private static String money(BigDecimal value){return value==null?"0":new DecimalFormat("#,##0",DecimalFormatSymbols.getInstance(Locale.US)).format(value);}
    // Chuẩn hóa
    private static String normalize(String text){return Normalizer.normalize(safe(text),Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT);}
    // Xuất dữ liệu XML 4210
    private void exportXml4210(){
        if(data==null){JOptionPane.showMessageDialog(this,"Chưa có dữ liệu lượt khám để xuất XML 4210.");return;}
        JFileChooser fc=new JFileChooser();
        fc.setDialogTitle("Xuất hồ sơ XML 4210");
        fc.setSelectedFile(new java.io.File("XML4210_"+safe(data.patientCode())+"_"+safe(data.visitCode())+".xml"));
        if(fc.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        try{
            java.nio.file.Files.writeString(fc.getSelectedFile().toPath(),ThanhToanKhamBenhNguonDuLieu.buildXml4210(data),java.nio.charset.StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this,"Đã xuất thành công file XML 4210:\n"+fc.getSelectedFile().getAbsolutePath(),"XML 4210",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){
            JOptionPane.showMessageDialog(this,"Không ghi được file XML 4210: "+ex.getMessage(),"Lỗi XML 4210",JOptionPane.ERROR_MESSAGE);
        }
    }
    // Kiểm tra bảo hiểm thẻ
    private void checkInsuranceCard(){
        if(data==null||data.invoice()==null){JOptionPane.showMessageDialog(this,"Chưa có thông tin bệnh nhân để kiểm tra thẻ BHYT.");return;}
        try{
            String msg=HoaDonDieuChinhRepository.checkInsuranceCard(data.invoice().patientId());
            JOptionPane.showMessageDialog(this,msg,"Kiểm Tra Thẻ BHYT",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){
            JOptionPane.showMessageDialog(this,ex.getMessage(),"Lỗi kiểm tra thẻ",JOptionPane.ERROR_MESSAGE);
        }
    }
    // Lấy thông tin hiện tại nhân viên mã định danh
    private int currentEmployeeId(){
        var auth=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        return auth!=null?auth.employeeId():1;
    }
    // Hủy đang chọn dòng
    private void cancelSelectedLine(){
        Dong row=rowAt(table.getSelectedRow());
        if(row==null||data==null||data.invoice()==null){JOptionPane.showMessageDialog(this,"Chọn một dòng dịch vụ cần hủy.");return;}
        int ok=JOptionPane.showConfirmDialog(this,"Xác nhận hủy dòng dịch vụ \""+row.description()+"\" khỏi hóa đơn?","Hủy Dịch Vụ",JOptionPane.YES_NO_OPTION);
        if(ok!=JOptionPane.YES_OPTION)return;
        try{
            HoaDonDieuChinhRepository.cancelInvoiceLine(data.invoice().id(),row.id(),currentEmployeeId());
            refreshAction.run();
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Lỗi hủy dịch vụ",JOptionPane.ERROR_MESSAGE);}
    }
    // Xử lý giảm giá đang chọn dòng
    private void discountSelectedLine(boolean byPercent){
        Dong row=rowAt(table.getSelectedRow());
        if(row==null||data==null||data.invoice()==null){JOptionPane.showMessageDialog(this,"Chọn một dòng dịch vụ cần giảm giá.");return;}
        String input=JOptionPane.showInputDialog(this,byPercent?"Nhập % giảm giá (0 - 100):":"Nhập số tiền giảm (VNĐ):",byPercent?"Giảm Giá Theo %":"Giảm Giá Theo Số Tiền",JOptionPane.QUESTION_MESSAGE);
        if(input==null||input.isBlank())return;
        try{
            BigDecimal val=new BigDecimal(input.trim().replace(",",""));
            BigDecimal base=row.amount()!=null?row.amount():BigDecimal.ZERO;
            BigDecimal discount=byPercent?base.multiply(val).divide(BigDecimal.valueOf(100),0,java.math.RoundingMode.HALF_UP):val;
            HoaDonDieuChinhRepository.applyLineDiscount(data.invoice().id(),row.id(),discount,currentEmployeeId());
            refreshAction.run();
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"Giá trị giảm giá không hợp lệ: "+ex.getMessage(),"Lỗi giảm giá",JOptionPane.ERROR_MESSAGE);}
    }
    // Thay đổi đang chọn dòng đơn giá
    private void changeSelectedLinePrice(){
        Dong row=rowAt(table.getSelectedRow());
        if(row==null||data==null||data.invoice()==null){JOptionPane.showMessageDialog(this,"Chọn một dòng dịch vụ cần đổi giá.");return;}
        String input=JOptionPane.showInputDialog(this,"Nhập đơn giá mới (VNĐ) cho \""+row.description()+"\":",row.unitPrice()!=null?row.unitPrice().stripTrailingZeros().toPlainString():"0");
        if(input==null||input.isBlank())return;
        try{
            BigDecimal newPrice=new BigDecimal(input.trim().replace(",",""));
            HoaDonDieuChinhRepository.updateLinePrice(data.invoice().id(),row.id(),newPrice,currentEmployeeId());
            refreshAction.run();
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"Đơn giá không hợp lệ: "+ex.getMessage(),"Lỗi đổi giá",JOptionPane.ERROR_MESSAGE);}
    }
    // Tính lại đang chọn hóa đơn
    private void recalculateSelectedInvoice(){
        if(data==null||data.invoice()==null){JOptionPane.showMessageDialog(this,"Chưa có hóa đơn để tính lại chi phí.");return;}
        try{
            HoaDonDieuChinhRepository.recalculateInvoice(data.invoice().id(),currentEmployeeId());
            refreshAction.run();
            JOptionPane.showMessageDialog(this,"Đã đồng bộ và tính lại toàn bộ chi phí hóa đơn từ CSDL.","Cập Nhật Chi Phí",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Lỗi cập nhật chi phí",JOptionPane.ERROR_MESSAGE);}
    }
    // Hiển thị hóa đơn lịch sử
    private void showInvoiceHistory(){
        if(data==null||data.invoice()==null){JOptionPane.showMessageDialog(this,"Chưa có hóa đơn để xem lịch sử.");return;}
        try{
            var rows=HoaDonDieuChinhRepository.loadInvoiceHistory(data.invoice().id());
            DefaultTableModel m=new DefaultTableModel(new String[]{"Thời Gian","Hành Động","Nội Dung","Kết Quả"},0){
                @Override public boolean isCellEditable(int r,int c){return false;}
            };
            for(Object[] r:rows)m.addRow(r);
            JTable t=new JTable(m);t.setFont(UngDungPhongChu.BODY);t.setRowHeight(24);
            t.getTableHeader().setFont(UngDungPhongChu.BODY_BOLD);
            JScrollPane sp=new JScrollPane(t);sp.setPreferredSize(new Dimension(760,340));
            JOptionPane.showMessageDialog(this,rows.isEmpty()?"Chưa có nhật ký thay đổi cho hóa đơn này.":sp,"Lịch Sử Thay Đổi Hóa Đơn #"+data.invoice().invoiceNumber(),JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Lỗi tải lịch sử",JOptionPane.ERROR_MESSAGE);}
    }
    // Lấy dịch vụ bảng
    public JTable getServiceTable(){return table;}public JTree getCostTree(){return tree;}public JTextField getSearchField(){return search;}public JPopupMenu getServicePopup(){return popup;}public ThanhToanKhamBenhDuLieu getData(){return data;}
}
