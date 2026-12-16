package vn.clinicmanagement.desktop.modules.cabinet;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucVatTuTrongKhoHopThoai;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucBaoCaoSoTonHopThoai;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucBaoCaoHaoPhiKhoaPhongHopThoai;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucTuyChonBaoCaoHopThoai;
import vn.clinicmanagement.desktop.modules.cabinet.dialogs.TuTrucBaoCaoTuyChon;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucBaoCaoMenu;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucThanhCongCu;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.desktop.modules.print.cabinet.TuTrucPhieuNhapBuCoSoHopThoai;
import vn.clinicmanagement.application.cabinet.TuTrucConnection;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.*;
import vn.clinicmanagement.application.inventory.NhaThuocDanhSachReadConnection.Bang;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.*;
import vn.clinicmanagement.infrastructure.persistence.cabinet.TuTrucRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.*;

/** Danh sách phiếu tủ trực theo ảnh mẫu; các chi tiết mở trong chính tab hiện tại. */
public final class TuTrucVatTuDesktop extends CoSoManHinhDesktop {
    public static final Color GRID = new Color(207,210,215), SELECTED = new Color(0,145,255);
    public static final String[] COLUMNS={"", "Trạng Thái Phiếu", "Ngày Tạo", "Ngày Y Lệnh", "Mã Phiếu", "Mã Phiếu TH",
            "Loại Phiếu", "Đối Tượng BN", "Khoa Lập Phiếu", "Nơi Lập Phiếu"};
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy"), TIME=DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private final TuTrucConnection data;
    final TuTrucThanhCongCu toolbar=new TuTrucThanhCongCu();
    final JComboBox<KhoaTuTruc> departments=new JComboBox<>();
    final JComboBox<Kho> cabinets=new JComboBox<>();
    final JButton all=new JButton("− Tất Cả Phiếu (0)");
    final JTree categories=new JTree(new DefaultMutableTreeNode("root"));
    final JTextField search=new JTextField(){
        @Override protected void paintComponent(Graphics g){super.paintComponent(g);if(getText().isEmpty()){
            g.setFont(getFont());g.setColor(new Color(102,102,81));
            g.drawString("Tìm kiếm (Ctrl+F)",6,(getHeight()-g.getFontMetrics().getHeight())/2+g.getFontMetrics().getAscent());
        }}
    };
    final DefaultTableModel model=readonly(COLUMNS);
    final JTable table=grid(model);
    final JSplitPane columns;
    final JSplitPane rows;
    final JPanel lower=new JPanel(new BorderLayout());
    private final JLabel feedback=new JLabel();
    final JLabel labConsumptionNotice = new JLabel();
    private final javax.swing.Timer labConsumptionTimer;
    private Set<Long> observedLabConsumption;
    private LocalDateTime[] activeTicketRange;
    private boolean loadingTickets;
    private boolean labPollRunning;
    private int labPollGeneration;
    private List<Phieu> tickets=List.of(), displayed=List.of();
    private String selectedType="";
    private int departmentGeneration, cabinetGeneration, ticketGeneration, detailGeneration;
    private boolean changingDepartments, changingCabinets, changingTree;
    private boolean adjustingStock;
    private boolean reportOptionsOpen;
    private int adjustmentViewGeneration;

    public TuTrucVatTuDesktop() { this(production(null)); }
    public TuTrucVatTuDesktop(PhienVongDoiDichVu lifecycle) { this(production(lifecycle)); }
    public TuTrucVatTuDesktop(TuTrucConnection data) { this(data, 5000); }

    TuTrucVatTuDesktop(TuTrucConnection data, int labPollIntervalMs) {
        super("cabinet","Tủ Trực Vật Tư","🗄");
        this.data=Objects.requireNonNull(data);
        labConsumptionTimer = new javax.swing.Timer(labPollIntervalMs, e -> pollLabConsumption());
        setBackground(Color.WHITE); add(toolbar,BorderLayout.NORTH);
        JPanel left=new JPanel(new BorderLayout()); left.setBackground(Color.WHITE);
        left.setMinimumSize(new Dimension(190,0));
        departments.setName("tuTrucChonKhoa"); departments.setFont(UngDungPhongChu.TU_TRUC_BOLD);
        departments.setForeground(new Color(15, 76, 129)); departments.setBackground(Color.WHITE);
        departments.setPreferredSize(new Dimension(250, 28));
        departments.setVisible(false);
        departments.setRenderer(new DefaultListCellRenderer(){
            @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){
                super.getListCellRendererComponent(list,value,index,selected,focus);
                if(value==null)setText("(Chọn khoa có tủ trực)");return this;
            }
        });
        cabinets.setName("tuTrucChonTu"); cabinets.setFont(UngDungPhongChu.TU_TRUC_TEN_TU);
        cabinets.setForeground(Color.RED); cabinets.setBackground(Color.WHITE);
        cabinets.setPreferredSize(new Dimension(250,28));
        cabinets.setRenderer(new DefaultListCellRenderer(){
            @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){
                super.getListCellRendererComponent(list,value,index,selected,focus);
                if(value==null)setText("(Chọn tủ trực)");setForeground(selected?Color.WHITE:Color.RED);return this;
            }
        });
        JPanel treeArea=new JPanel(new BorderLayout());treeArea.setBackground(Color.WHITE);
        all.setFont(UngDungPhongChu.TU_TRUC_BOLD);all.setHorizontalAlignment(SwingConstants.LEFT);
        all.setBorder(new EmptyBorder(2,10,2,0));all.setPreferredSize(new Dimension(250,26));
        all.setFocusPainted(false);all.addActionListener(e->{selectedType="";categories.clearSelection();applyFilter();});
        treeArea.add(all,BorderLayout.NORTH);
        categories.setRootVisible(false);categories.setShowsRootHandles(true);categories.setRowHeight(24);
        categories.setFont(UngDungPhongChu.TU_TRUC);categories.setBackground(Color.WHITE);
        categories.putClientProperty("JTree.lineStyle","Angled");
        if(categories.getUI() instanceof javax.swing.plaf.basic.BasicTreeUI ui){
            ui.setExpandedIcon(vn.clinicmanagement.desktop.modules.pharmacy.components.NhaThuocBieuTuong.createMinusBoxIcon());
            ui.setLeftChildIndent(10);ui.setRightChildIndent(19);
        }
        categories.setCellRenderer(new DefaultTreeCellRenderer(){
            @Override public Component getTreeCellRendererComponent(JTree t,Object value,boolean selected,boolean expanded,boolean leaf,int row,boolean focus){
                super.getTreeCellRendererComponent(t,value,selected,expanded,leaf,row,focus);
                setLeafIcon(null);setClosedIcon(null);setOpenIcon(null);
                setFont(row==0?UngDungPhongChu.TU_TRUC_BOLD:UngDungPhongChu.TU_TRUC);
                setTextSelectionColor(Color.WHITE);setBackgroundSelectionColor(SELECTED);return this;
            }
        });
        categories.addTreeSelectionListener(e->{if(changingTree)return;
            var node=(DefaultMutableTreeNode)categories.getLastSelectedPathComponent();
            selectedType=node!=null && node.getUserObject() instanceof Category c?c.type():"";applyFilter();});
        JScrollPane treeScroll=new JScrollPane(categories);treeScroll.setBorder(null);treeArea.add(treeScroll);
        JPanel leftTop=new JPanel();leftTop.setLayout(new BoxLayout(leftTop,BoxLayout.Y_AXIS));leftTop.setBackground(Color.WHITE);
        leftTop.add(departments);leftTop.add(cabinets);
        left.add(leftTop,BorderLayout.NORTH);left.add(treeArea,BorderLayout.CENTER);
        JPanel right=new JPanel(new BorderLayout());right.setBackground(Color.WHITE);
        JPanel searchBar=new JPanel(new BorderLayout());searchBar.setPreferredSize(new Dimension(100,28));
        search.setName("tuTrucTimNhanh");search.setFont(UngDungPhongChu.TU_TRUC);
        search.setBackground(new Color(255,255,193));
        search.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(172,172,151)),new EmptyBorder(0,6,0,4)));
        JButton find=new JButton(TuTrucThanhCongCu.scaled(vn.clinicmanagement.desktop.modules.pharmacy.components.NhaThuocBieuTuong.createSearchIcon(),18));
        find.setPreferredSize(new Dimension(28,26));find.addActionListener(e->applyFilter());searchBar.add(search);searchBar.add(find,BorderLayout.EAST);
        JPanel listHeader = new JPanel(new BorderLayout());
        listHeader.add(searchBar, BorderLayout.NORTH);
        labConsumptionNotice.setName("tuTrucThongBaoHaoPhiXetNghiem");
        labConsumptionNotice.setFont(UngDungPhongChu.BODY_BOLD);
        labConsumptionNotice.setForeground(new Color(22, 86, 63));
        labConsumptionNotice.setBackground(new Color(230, 246, 237));
        labConsumptionNotice.setOpaque(true);
        labConsumptionNotice.setBorder(new EmptyBorder(5, 8, 5, 8));
        labConsumptionNotice.setVisible(false);
        listHeader.add(labConsumptionNotice, BorderLayout.SOUTH);
        right.add(listHeader,BorderLayout.NORTH);
        configureTable();
        JScrollPane scroll=new JScrollPane(table,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.setBorder(BorderFactory.createLineBorder(GRID));scroll.getViewport().setBackground(Color.WHITE);
        lower.setMinimumSize(new Dimension(0,160));lower.setVisible(false);
        rows=new JSplitPane(JSplitPane.VERTICAL_SPLIT,scroll,lower);rows.setBorder(null);rows.setDividerSize(0);rows.setResizeWeight(.56);
        right.add(rows,BorderLayout.CENTER);
        feedback.setFont(UngDungPhongChu.SMALL);feedback.setForeground(new Color(176,44,20));feedback.setBorder(new EmptyBorder(2,6,2,6));feedback.setVisible(false);
        right.add(feedback,BorderLayout.SOUTH);
        columns=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,right);columns.setBorder(null);
        columns.setDividerSize(3);columns.setContinuousLayout(true);columns.setResizeWeight(.18);columns.setDividerLocation(250);
        add(columns,BorderLayout.CENTER);
        departments.addActionListener(e->{if(!changingDepartments){selectedType="";clearDetails();loadCabinetsForDepartment();}});
        cabinets.addActionListener(e->{if(!changingCabinets){selectedType="";clearDetails();resetLabConsumption();loadTickets();}});
        toolbar.search.addActionListener(e->loadTickets());toolbar.code.addActionListener(e->loadTickets());
        toolbar.code.getDocument().addDocumentListener(listener(this::applyFilter));
        search.getDocument().addDocumentListener(listener(this::applyFilter));
        wireMenus();updateTree();
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"),"find");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta F"),"find");
        getActionMap().put("find",new AbstractAction(){public void actionPerformed(ActionEvent e){search.requestFocusInWindow();search.selectAll();}});
    }

    // Xử lý production
    private static TuTrucConnection production(PhienVongDoiDichVu lifecycle){
        var tx=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(tx);
        var employees=new vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository(provider);
        var system=new vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository(provider);
        var active=lifecycle!=null?lifecycle:(vn.clinicmanagement.application.authorization.HoatDongPhienConnection)(id->java.util.Optional.empty());
        var authorization=new vn.clinicmanagement.application.authorization.PhanQuyenDichVu(active,employees,system);
        return new TuTrucRepository(provider,tx,new JdbcKiemToanRepository(provider,SqlConnection::getConnection),authorization);
    }
    /** Tải lại danh sách khoa có tủ trực nếu có quyền, sau đó tải tủ trực và phiếu tương ứng. */
    @Override public void refreshData(){
        var context=KhamBenhPhienNguCanh.current();
        if(context==null){clearData();message("Vui lòng đăng nhập để xem tủ trực.");return;}
        int deptGen=++departmentGeneration; int oldDept=selectedDepartmentId()>0?selectedDepartmentId():context.departmentId(); int oldCab=selectedCabinetId();
        clearData();
        String session=context.sessionId().toString();
        async(()->data.getDepartmentsWithCabinets(context),deptItems->{
            if(deptGen!=departmentGeneration||!current(session))return;
            changingDepartments=true;
            departments.removeAllItems();
            if(deptItems!=null&&!deptItems.isEmpty()){
                deptItems.forEach(departments::addItem);
                deptItems.stream().filter(d->d.id()==oldDept).findFirst().ifPresent(departments::setSelectedItem);
                departments.setVisible(true);
            }else{
                departments.setVisible(false);
            }
            changingDepartments=false;
            loadCabinets(context,selectedDepartmentId(),oldCab);
        },error->{
            if(deptGen==departmentGeneration&&current(session)){
                changingDepartments=true;departments.removeAllItems();departments.setVisible(false);changingDepartments=false;
                loadCabinets(context,0,oldCab);
            }
        });
    }
    /** Tải lại danh sách tủ trực khi người dùng chuyển khoa trên thanh chọn khoa. */
    private void loadCabinetsForDepartment(){
        var context=KhamBenhPhienNguCanh.current();
        if(context==null){clearData();return;}
        clearData();
        loadCabinets(context,selectedDepartmentId(),0);
    }
    /** Tải danh sách tủ trực theo khoa được chọn hoặc theo khoa mặc định của phiên đăng nhập. */
    private void loadCabinets(vn.clinicmanagement.application.authorization.PhanQuyenNguCanh context,int deptId,int oldCab){
        int generation=++cabinetGeneration;
        String session=context.sessionId().toString();
        async(()->deptId>0?data.getCabinets(context,deptId):data.getCabinets(context),items->{
            if(generation!=cabinetGeneration||!current(session))return;
            changingCabinets=true; cabinets.removeAllItems();items.forEach(cabinets::addItem);
            items.stream().filter(k->k.id()==oldCab).findFirst().ifPresent(cabinets::setSelectedItem);changingCabinets=false;
            if(items.isEmpty()){clearData();message("Cơ sở hiện tại chưa có tủ trực đang hoạt động.");}
            else loadTickets();
        },error->{if(generation==cabinetGeneration&&current(session)){changingCabinets=true;cabinets.removeAllItems();changingCabinets=false;clearData();message("Không tải được danh sách tủ trực. Chọn Menu → Làm mới để thử lại.");}});
    }
    /** Tải danh sách phiếu tủ trực theo khoảng thời gian và tủ trực đang chọn. */
    private void loadTickets(){loadTickets("");}
    // Tải các phiếu
    private void loadTickets(String successMessage){
        int generation=++ticketGeneration;var context=KhamBenhPhienNguCanh.current();int cabinet=selectedCabinetId();int deptId=selectedDepartmentId();
        loadingTickets = false;
        if(context==null||cabinet<=0){tickets=List.of();applyFilter();return;}
        LocalDateTime[] range;
        try{range=toolbar.range();}catch(IllegalArgumentException ex){message(ex.getMessage());return;}
        activeTicketRange = range;
        loadingTickets = true;
        tickets=List.of();applyFilter();message("Đang tải phiếu…");String session=context.sessionId().toString();
        async(()->fetchTickets(context,deptId,cabinet,range),items->{
            if(generation!=ticketGeneration||cabinet!=selectedCabinetId()||!current(session))return;
            loadingTickets = false;
            tickets=List.copyOf(items);message(successMessage);applyFilter();
            if (labConsumptionTimer.isRunning() && observedLabConsumption == null) pollLabConsumption();
        },error->{if(generation==ticketGeneration&&current(session)){
            loadingTickets = false;
            message((successMessage.isEmpty()?"":successMessage+" ")+"Không tải được danh sách phiếu. Vui lòng tìm kiếm lại.");
        }});
    }
    private List<Phieu> fetchTickets(PhanQuyenNguCanh context, int department, int cabinet, LocalDateTime[] range) {
        return department > 0 ? data.getTickets(context, department, cabinet, range[0], range[1])
                : data.getTickets(context, cabinet, range[0], range[1]);
    }

    private record LabConsumptionUpdate(Set<Long> observed, List<HaoPhiXetNghiem> added, List<Phieu> refreshedTickets) {}

    private void pollLabConsumption() {
        var context = KhamBenhPhienNguCanh.current();
        int cabinet = selectedCabinetId();
        if (context == null || cabinet <= 0 || activeTicketRange == null || loadingTickets || labPollRunning) return;

        int department = selectedDepartmentId();
        int generation = labPollGeneration;
        int listGeneration = ticketGeneration;
        String session = context.sessionId().toString();
        var previouslyObserved = observedLabConsumption;
        var range = activeTicketRange;
        labPollRunning = true;
        async(() -> {
            var recent = data.getRecentPostedLabConsumption(context, department, cabinet);
            Set<Long> observed = new HashSet<>();
            for (var notice : recent) observed.add(notice.id());
            var added = previouslyObserved == null ? List.<HaoPhiXetNghiem>of()
                    : recent.stream().filter(notice -> !previouslyObserved.contains(notice.id())).toList();
            // Read the baseline before the list so posts between the two reads aren't missed.
            var refreshed = previouslyObserved == null || !added.isEmpty()
                    ? fetchTickets(context, department, cabinet, range) : null;
            return new LabConsumptionUpdate(observed, added, refreshed);
        }, update -> {
            if (generation != labPollGeneration) return;
            labPollRunning = false;
            if (listGeneration != ticketGeneration || cabinet != selectedCabinetId() || !current(session)) return;
            observedLabConsumption = update.observed();
            if (update.refreshedTickets() != null && !tickets.equals(update.refreshedTickets())) {
                int selected = table.getSelectedRow();
                Phieu previous = selected < 0 ? null : displayed.get(table.convertRowIndexToModel(selected));
                tickets = List.copyOf(update.refreshedTickets());
                applyFilter(previous);
            }
            if (!update.added().isEmpty()) {
                var notice = update.added().get(0);
                labConsumptionNotice.setText(update.added().size() == 1
                        ? "Đã trừ hao phí xét nghiệm " + notice.orderCode() + " • " + notice.serviceName()
                        : "Đã trừ hao phí cho " + update.added().size() + " ca xét nghiệm.");
                labConsumptionNotice.setVisible(true);
            }
        }, error -> {
            if (generation == labPollGeneration) labPollRunning = false;
        });
    }

    private void resetLabConsumption() {
        ++labPollGeneration;
        activeTicketRange = null;
        loadingTickets = false;
        observedLabConsumption = null;
        labPollRunning = false;
        labConsumptionNotice.setVisible(false);
        labConsumptionNotice.setText("");
    }
    /** Xóa danh sách phiếu và chi tiết đang hiển thị trên màn hình. */
    private void clearData(){++ticketGeneration;resetLabConsumption();clearDetails();tickets=List.of();applyFilter();}

    /** Lọc danh sách phiếu theo loại phiếu, mã phiếu và từ khóa tìm kiếm nhanh. */
    private void applyFilter(){applyFilter(null);}

    private void applyFilter(Phieu previous){
        String code=normalize(toolbar.code.getText()),query=normalize(search.getText());
        displayed=tickets.stream().filter(p->selectedType.isEmpty()||selectedType.equals(p.type()))
                .filter(p->normalize(p.code()).contains(code))
                .filter(p->normalize(p.code()+" "+status(p)+" "+p.type()+" "+p.department()+" "+p.location()+" "+p.executionCode()+" "+patient(p.patientType())).contains(query)).toList();
        model.setRowCount(0);
        for(var p:displayed)model.addRow(new Object[]{p,status(p),p.createdAt()==null?"":TIME.format(p.createdAt()),
                p.orderDate()==null?"":DATE.format(p.orderDate()),p.code(),p.executionCode(),p.type(),patient(p.patientType()),p.department(),p.location()});
        updateTree();
        if (displayed.isEmpty()) return;
        int selectedIndex = 0;
        if (previous != null) {
            for (int row = 0; row < displayed.size(); row++) {
                Phieu ticket = displayed.get(row);
                if (ticket.id() == previous.id() && Objects.equals(ticket.sourceType(), previous.sourceType())) {
                    selectedIndex = row;
                    break;
                }
            }
        }
        int viewIndex = table.convertRowIndexToView(selectedIndex);
        table.setRowSelectionInterval(viewIndex, viewIndex);
    }
    private record Category(String type,int count){@Override public String toString(){return type+" ("+count+")";}}
    // Cập nhật cây danh mục
    private void updateTree(){
        all.setText("− Tất Cả Phiếu ("+tickets.size()+")");all.setBackground(selectedType.isEmpty()?SELECTED:Color.WHITE);
        all.setForeground(selectedType.isEmpty()?Color.WHITE:Color.BLACK);
        changingTree=true;
        var root=new DefaultMutableTreeNode("root");var group=new DefaultMutableTreeNode("Loại Phiếu");root.add(group);
        Set<String> types=new LinkedHashSet<>();types.add("Nhập bù");tickets.forEach(p->types.add(p.type()));TreePath selected=null;
        for(String type:types){var node=new DefaultMutableTreeNode(new Category(type,(int)tickets.stream().filter(p->type.equals(p.type())).count()));group.add(node);
            if(type.equals(selectedType))selected=new TreePath(node.getPath());}
        categories.setModel(new DefaultTreeModel(root));categories.expandRow(0);if(selected!=null)categories.setSelectionPath(selected);changingTree=false;
    }
    // Cấu hình bảng
    private void configureTable(){
        table.setName("tuTrucPhieu");table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] widths={28,150,150,115,100,115,150,135,148,210};
        for(int i=0;i<widths.length;i++){var c=table.getColumnModel().getColumn(i);c.setPreferredWidth(widths[i]);c.setWidth(widths[i]);}
        table.getTableHeader().setFont(UngDungPhongChu.TU_TRUC);table.getTableHeader().setPreferredSize(new Dimension(100,34));
        table.getTableHeader().setReorderingAllowed(false);table.getTableHeader().setBackground(new Color(250,250,250));
        table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int column){
                super.getTableCellRendererComponent(t,value,false,false,row,column);setFont(UngDungPhongChu.TU_TRUC_DU_LIEU);
                setBorder(new EmptyBorder(0,4,0,3));setHorizontalAlignment(column>=2&&column<=5?CENTER:LEFT);setIcon(null);
                var p=displayed.get(t.convertRowIndexToModel(row));setForeground("DA_HUY".equals(p.status())?Color.RED:Color.BLACK);
                setBackground(selected&&column==1?new Color(182,250,252):Color.WHITE);
                if(column==0){setText("");setHorizontalAlignment(CENTER);setIcon(dot(p.status()));}
                return this;
            }
        });
        table.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&SwingUtilities.isLeftMouseButton(e))openDetails();}});
        table.getInputMap().put(KeyStroke.getKeyStroke("ENTER"),"details");
        table.getActionMap().put("details",new AbstractAction(){public void actionPerformed(ActionEvent e){openDetails();}});
    }
    // Kết nối menus
    private void wireMenus(){
        JPopupMenu menu=new JPopupMenu();item(menu,"Làm mới",this::refreshData);item(menu,"Phân khoa/phòng quản lý tủ",this::manageCabinetDepartments);item(menu,"Xử lý tiêu hao đang chờ",this::processPendingConsumption);item(menu,"Xuất danh sách CSV",this::export);item(menu,"Đóng chi tiết",this::clearDetails);popup(toolbar.menu,menu);
        JPopupMenu report=new TuTrucBaoCaoMenu(title->{
            if(GraphicsEnvironment.isHeadless() || reportOptionsOpen)return;
            reportOptionsOpen = true;
            SwingUtilities.invokeLater(() -> {
                Window owner=SwingUtilities.getWindowAncestor(this);
                try {
                    LocalDateTime[] range = toolbar.range();
                    boolean consumptionReport = title.contains("Hao Phí") || title.endsWith("Theo Pk");
                    TuTrucBaoCaoTuyChon options;
                    if (consumptionReport) {
                        var dialog = new TuTrucBaoCaoHaoPhiKhoaPhongHopThoai(owner, () -> {});
                        dialog.setInitialRange(range[0], range[1]);
                        dialog.setVisible(true);
                        options = dialog.selectedOptions();
                    } else {
                        var dialog = new TuTrucTuyChonBaoCaoHopThoai(owner, () -> {});
                        dialog.setInitialRange(range[0], range[1]);
                        dialog.setVisible(true);
                        options = dialog.selectedOptions();
                    }
                    if (options == null) return;
                    new TuTrucBaoCaoSoTonHopThoai(owner, data, title, selectedCabinetId(),
                            options, consumptionReport ? 2 : 0).setVisible(true);
                } catch (IllegalArgumentException ex) {
                    message(ex.getMessage());
                } finally {
                    reportOptionsOpen = false;
                }
            });
        });
        popup(toolbar.report,report);
        JPopupMenu list=new JPopupMenu();
        item(list,"Danh sách vật tư trong kho",this::openWarehouseInventoryDialog);
        popup(toolbar.list,list);
        toolbar.setOnCreateTicketListener(this::createTicketSelected);
        toolbar.getCreateTicketMenu().addPopupMenuListener(new PopupMenuListener(){
            // Hiển thị menu bật lên menu will become hiển thị
            public void popupMenuWillBecomeVisible(PopupMenuEvent e){
                var c=KhamBenhPhienNguCanh.current();
                toolbar.getCreateTicketMenu().setActionsEnabled(selectedCabinetId()>0&&c!=null);
            }
            // Hiển thị menu bật lên menu will become invisible
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e){}
            // Hiển thị menu bật lên menu canceled
            public void popupMenuCanceled(PopupMenuEvent e){}
        });
    }
    /** Mở hộp thoại phân công khoa phòng được phép quản lý tủ trực đang chọn. */
    private void manageCabinetDepartments(){
        var context=KhamBenhPhienNguCanh.current();int cabinet=selectedCabinetId();
        if(context==null||cabinet<=0){message("Chọn tủ trực trước khi cấu hình phạm vi khoa/phòng.");return;}
        String session=context.sessionId().toString();message("Đang tải phạm vi khoa/phòng…");
        async(()->data.getCabinetDepartments(context,cabinet),departments->{
            if(cabinet!=selectedCabinetId()||!current(session))return;
            if(departments.isEmpty()){message("Cơ sở chưa có khoa/phòng hoạt động.");return;}
            JList<KhoaTuTruc> list=new JList<>(departments.toArray(KhoaTuTruc[]::new));list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
            list.setCellRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean selected,boolean focus){
                super.getListCellRendererComponent(l,v,i,selected,focus);if(v instanceof KhoaTuTruc d)setText((d.assigned()?"✓  ":"   ")+d.name());return this;}});
            int[] selected=java.util.stream.IntStream.range(0,departments.size()).filter(i->departments.get(i).assigned()).toArray();list.setSelectedIndices(selected);
            int answer=JOptionPane.showConfirmDialog(this,new JScrollPane(list),"Phân khoa/phòng quản lý tủ — "+cabinets.getSelectedItem(),JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
            if(answer!=JOptionPane.OK_OPTION||cabinet!=selectedCabinetId()||!current(session))return;
            List<Integer> ids=list.getSelectedValuesList().stream().map(KhoaTuTruc::id).toList();message("Đang lưu phạm vi tủ…");
            async(()->data.saveCabinetDepartments(context,cabinet,ids),result->{
                if(cabinet!=selectedCabinetId()||!current(session))return;
                if(result!=null&&result.isSuccess()){message("Đã cập nhật phạm vi khoa/phòng. Đang tải lại danh sách tủ…");refreshData();}
                else message(result==null?"Không lưu được phạm vi tủ.":result.getError().map(e->e.message()).orElse("Không lưu được phạm vi tủ."));
            },error->{if(cabinet==selectedCabinetId()&&current(session))message("Không xác nhận được phạm vi đã lưu. Tải lại trước khi thử lại.");});
        },error->{if(cabinet==selectedCabinetId()&&current(session))message("Không tải được phạm vi khoa/phòng của tủ.");});
    }
    /** Mở danh sách tiêu hao dịch vụ đang chờ để thử ghi sổ lại vào tồn kho. */
    private void processPendingConsumption(){
        var context=KhamBenhPhienNguCanh.current();if(context==null){message("Phiên làm việc không hợp lệ.");return;}String session=context.sessionId().toString();message("Đang tải tiêu hao đang chờ…");
        async(()->data.getPendingConsumption(context),pending->{if(!current(session))return;
            if(pending.isEmpty()){message("Không có tiêu hao đang chờ trong khoa/phòng hiện tại.");return;}
            Object selected=JOptionPane.showInputDialog(this,"Chọn tiêu hao để thử ghi sổ lại sau khi đã bổ sung tồn:","Tiêu hao đang chờ",JOptionPane.QUESTION_MESSAGE,null,pending.toArray(),pending.get(0));
            if(!(selected instanceof vn.clinicmanagement.application.inventory.TieuHaoDichVuConnection.ChoXuLy event))return;
            async(()->data.retryPendingConsumption(context,event.id()),result->{if(!current(session))return;
                if(result!=null&&result.isSuccess()&&"POSTED".equals(result.getValue().map(v->v.status()).orElse("")))message("Đã ghi sổ tiêu hao. Tồn và ledger đã cập nhật.");
                else if(result!=null&&result.isSuccess())message("Vẫn thiếu tồn khả dụng; tiêu hao tiếp tục ở trạng thái PENDING.");
                else message(result==null?"Không xử lý được tiêu hao.":result.getError().map(e->e.message()).orElse("Không xử lý được tiêu hao."));
            },error->{if(current(session))message("Không xác nhận được kết quả xử lý tiêu hao đang chờ.");});
        },error->{if(current(session))message("Không tải được tiêu hao đang chờ.");});
    }
    /** Xử lý khi người dùng chọn tạo mới một loại phiếu tủ trực từ menu. */
    private void createTicketSelected(String type){
        var context=KhamBenhPhienNguCanh.current();
        if(context==null){
            message("Phiên hiện tại không có quyền lập phiếu tủ trực.");return;
        }
        if(selectedCabinetId()<=0){message("Vui lòng chọn tủ trực trước khi tạo phiếu.");return;}
        if("Nhập Bù Cơ Số Tủ Trực".equals(type)){
            message("");
            Kho cabinet = (Kho) cabinets.getSelectedItem();
            int departmentId = selectedDepartmentId();
            TuTrucChonNhapBuHopThoai.openFlow(SwingUtilities.getWindowAncestor(this), data, cabinet,
                    departmentId > 0 ? departmentId : context.departmentId(), () -> {
                selectedType = "Nhập bù";
                loadTickets("Đã lưu yêu cầu nhập bù.");
            });
        } else if("Trả Vật Tư Về Kho Tổng".equals(type) || "Xuất Hủy / Hỏng Tủ Trực".equals(type)){
            openCabinetAdjustDialog(type, (Kho)cabinets.getSelectedItem(), context);
        } else message(type+": hiện chưa hỗ trợ lập và lưu loại phiếu này.");
    }
    private record AdjustmentChoices(List<Lo> lots, List<Kho> destinations) {}

    // Mở tủ trực vật tư adjust hộp thoại
    private void openCabinetAdjustDialog(String title, Kho cabinet, PhanQuyenNguCanh context) {
        if (cabinet == null || adjustingStock || GraphicsEnvironment.isHeadless()) return;
        boolean returning = "Trả Vật Tư Về Kho Tổng".equals(title);
        int generation = adjustmentViewGeneration;
        adjustingStock = true;
        message("Đang tải lô vật tư và kho nhận…");
        async(() -> new AdjustmentChoices(data.getStock(context, cabinet.id()),
                returning ? data.getReturnWarehouses(context) : List.of()), choices -> {
            if (!adjustmentStillCurrent(context, cabinet.id(), generation)) {
                adjustingStock = false;
                return;
            }
            if (choices.lots().isEmpty() || (returning && choices.destinations().isEmpty())) {
                adjustingStock = false;
                message(choices.lots().isEmpty() ? "Tủ trực không có lô tồn khả dụng."
                        : "Không có kho nhận hoạt động trong cơ sở hoặc phiên không có quyền xuất kho.");
                return;
            }
            message("");
            DieuChinhTon command = chooseAdjustment(title, cabinet, context, returning, choices, generation);
            if (command == null) {
                adjustingStock = false;
                return;
            }
            submitAdjustment(command, generation);
        }, error -> {
            adjustingStock = false;
            if (adjustmentStillCurrent(context, cabinet.id(), generation)) {
                message("Không tải được lô vật tư và kho nhận. Vui lòng thử lại.");
            }
        });
    }

    // Chọn adjustment
    private DieuChinhTon chooseAdjustment(String title, Kho cabinet, PhanQuyenNguCanh context,
                                         boolean returning, AdjustmentChoices choices, int generation) {
        JComboBox<Lo> lots = new JComboBox<>(choices.lots().toArray(Lo[]::new));
        lots.setRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Lo lot) {
                    setText(lot.code() + " - " + lot.name() + " | Lô " + lot.batch()
                            + " | Tồn " + lot.quantity().stripTrailingZeros().toPlainString());
                }
                return this;
            }
        });
        JComboBox<Kho> destinations = returnWarehousePicker(choices.destinations());
        JTextField quantity = new JTextField("1");
        JTextField reason = new JTextField(returning ? "Hoàn trả vật tư dư về kho tổng" : "Xuất hủy vật tư hỏng / hết hạn");
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.add(new JLabel("Tủ trực"));
        form.add(new JLabel(cabinet.name()));
        if (returning) {
            form.add(new JLabel("Kho nhận (*)"));
            form.add(destinations);
        }
        form.add(new JLabel("Vật tư / Lô (*)"));
        form.add(lots);
        form.add(new JLabel("Số lượng (*)"));
        form.add(quantity);
        form.add(new JLabel("Lý do / Ghi chú"));
        form.add(reason);

        while (adjustmentStillCurrent(context, cabinet.id(), generation)
                && JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (!adjustmentStillCurrent(context, cabinet.id(), generation)) return null;
            Lo lot = (Lo) lots.getSelectedItem();
            Kho destination = (Kho) destinations.getSelectedItem();
            BigDecimal requested;
            try {
                requested = parseAdjustmentQuantity(quantity.getText());
            } catch (NumberFormatException invalid) {
                JOptionPane.showMessageDialog(this, "Nhập số lượng dương, tối đa 4 chữ số thập phân.",
                        title, JOptionPane.WARNING_MESSAGE);
                continue;
            }
            if (lot == null || (returning && destination == null)) {
                JOptionPane.showMessageDialog(this, "Chọn lô vật tư và kho nhận trong cơ sở hiện tại.",
                        title, JOptionPane.WARNING_MESSAGE);
                continue;
            }
            return new DieuChinhTon(context, returning ? LoaiDieuChinh.TRA_KHO_TONG : LoaiDieuChinh.XUAT_HUY,
                    cabinet.id(), lot.id(), destination == null ? null : destination.id(),
                    requested, reason.getText().strip());
        }
        return null;
    }

    // Xử lý return kho picker
    public static JComboBox<Kho> returnWarehousePicker(List<Kho> warehouses) {
        JComboBox<Kho> combo = new JComboBox<>(warehouses.toArray(Kho[]::new));
        if (warehouses.size() != 1) combo.setSelectedIndex(-1);
        return combo;
    }

    // Phân tích adjustment số lượng
    public static BigDecimal parseAdjustmentQuantity(String value) {
        BigDecimal quantity = new BigDecimal(value.strip().replace(',', '.'));
        if (quantity.signum() <= 0 || quantity.stripTrailingZeros().scale() > 4) {
            throw new NumberFormatException("Số lượng điều chỉnh không hợp lệ.");
        }
        return quantity;
    }

    // Gửi adjustment
    private void submitAdjustment(DieuChinhTon command, int generation) {
        message("Đang ghi phiếu điều chỉnh tủ trực…");
        async(() -> data.adjustStock(command), result -> {
            adjustingStock = false;
            if (!adjustmentStillCurrent(command.context(), command.cabinetId(), generation)) return;
            if (result.isSuccess()) {
                loadTickets("Đã lập phiếu " + result.valueOrThrow() + ".");
            } else {
                var failure = result.getError().orElseThrow();
                message("TRANSACTION_FAILED".equals(failure.code())
                        ? "Không xác nhận được kết quả lưu. Kiểm tra lại phiếu và tồn kho trước khi lập lại."
                        : failure.message());
            }
        }, error -> {
            adjustingStock = false;
            if (adjustmentStillCurrent(command.context(), command.cabinetId(), generation)) {
                message("Không xác nhận được kết quả lưu. Kiểm tra lại phiếu và tồn kho trước khi lập lại.");
            }
        });
    }

    // Xử lý adjustment still hiện tại
    private boolean adjustmentStillCurrent(PhanQuyenNguCanh context, int cabinet, int generation) {
        return generation == adjustmentViewGeneration && selectedCabinetId() == cabinet
                && context.equals(KhamBenhPhienNguCanh.current());
    }

    /** Mở hộp thoại xem danh sách vật tư hiện có trong kho và tủ trực. */
    private void openWarehouseInventoryDialog(){
        Window owner=SwingUtilities.getWindowAncestor(this);
        var dialog=new TuTrucVatTuTrongKhoHopThoai(owner,data,selectedCabinetId());
        dialog.setVisible(true);
    }
    /** Mở chi tiết phiếu tủ trực đang được chọn trên bảng. */
    private void openDetails(){
        int row=table.getSelectedRow();var context=KhamBenhPhienNguCanh.current();int cabinet=selectedCabinetId();
        if(row<0||context==null||cabinet<=0)return;Phieu ticket=displayed.get(table.convertRowIndexToModel(row));
        int generation=++detailGeneration;String session=context.sessionId().toString();int deptId=selectedDepartmentId();
        async(()->deptId>0?data.getDetails(context,deptId,cabinet,ticket):data.getDetails(context,cabinet,ticket),detail->{if(generation==detailGeneration&&cabinet==selectedCabinetId()&&current(session)){
            if(GraphicsEnvironment.isHeadless())showDetails("Chi tiết phiếu "+ticket.code(),scrollFor(grid(bang(detail))));
            else new TuTrucPhieuNhapBuCoSoHopThoai(SwingUtilities.getWindowAncestor(this),data,(Kho)cabinets.getSelectedItem(),ticket,detail,this::loadTickets).setVisible(true);
        }},error->{if(generation==detailGeneration&&current(session))message("Không tải được chi tiết phiếu.");});
    }
    // Hiển thị chi tiết
    private void showDetails(String title,JComponent content){
        lower.removeAll();JPanel heading=new JPanel(new BorderLayout());heading.setBackground(new Color(235,241,247));
        JLabel text=new JLabel(title);text.setFont(UngDungPhongChu.BODY_BOLD);text.setBorder(new EmptyBorder(5,8,5,8));heading.add(text);
        JButton close=new JButton("Đóng ×");close.setFont(UngDungPhongChu.BODY);close.setPreferredSize(new Dimension(80,24));close.addActionListener(e->clearDetails());heading.add(close,BorderLayout.EAST);
        lower.add(heading,BorderLayout.NORTH);lower.add(content);lower.setVisible(true);rows.setDividerSize(4);rows.setDividerLocation(.55);lower.revalidate();lower.repaint();
    }
    // Xóa trắng chi tiết
    private void clearDetails(){++detailGeneration;lower.removeAll();lower.setVisible(false);rows.setDividerSize(0);rows.setDividerLocation(1.0);}
    // Xử lý đang chọn khoa phòng mã định danh
    @Override
    public void onShow() {
        refreshData();
        labConsumptionTimer.start();
    }

    @Override public void onHide(){
        labConsumptionTimer.stop();
        resetLabConsumption();
        ++departmentGeneration;++cabinetGeneration;++ticketGeneration;++adjustmentViewGeneration;clearDetails();
    }
    public int selectedDepartmentId(){return departments.isVisible()&&departments.getSelectedItem() instanceof KhoaTuTruc d?d.id():0;}
    // Xử lý đang chọn tủ trực vật tư mã định danh
    public int selectedCabinetId(){var k=(Kho)cabinets.getSelectedItem();return k==null?0:k.id();}
    // Hiển thị thông báo
    public void message(String text){feedback.setText(text);feedback.setVisible(text!=null&&!text.isBlank());}
    // Xuất
    private void export(){
        JFileChooser picker=new JFileChooser();picker.setSelectedFile(new File("phieu-tu-truc.csv"));
        if(picker.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        File file=picker.getSelectedFile();if(file.exists()&&JOptionPane.showConfirmDialog(this,"Ghi đè tệp đã có?","Xuất CSV",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try(var writer=new OutputStreamWriter(new FileOutputStream(file),StandardCharsets.UTF_8)){
            writer.write('\ufeff');for(int r=-1;r<model.getRowCount();r++){
                for(int c=1;c<model.getColumnCount();c++){if(c>1)writer.write(',');String cell=String.valueOf(r<0?model.getColumnName(c):model.getValueAt(r,c));
                    if(cell.matches("^[=+@\\-].*"))cell="'"+cell;writer.write('"'+cell.replace("\"","\"\"")+'"');}
                writer.write("\r\n");}
            message("Đã xuất "+model.getRowCount()+" phiếu.");
        }catch(IOException ex){message("Không ghi được tệp CSV.");}
    }
    // Xử lý bất đồng bộ
    public static <T> void async(Supplier<T> work,Consumer<T> success,Consumer<Exception> failure){new SwingWorker<T,Void>(){
        // Chạy tác vụ tải dữ liệu ở luồng nền
        protected T doInBackground(){return work.get();}protected void done(){try{success.accept(get());}catch(InterruptedException ex){Thread.currentThread().interrupt();failure.accept(ex);}catch(Exception ex){failure.accept(ex);}}
    }.execute();}
    // Lấy thông tin hiện tại
    public static boolean current(String session){var c=KhamBenhPhienNguCanh.current();return c!=null&&c.sessionId().toString().equals(session);}
    // Chuẩn hóa
    public static String normalize(String s){return java.text.Normalizer.normalize(s==null?"":s,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT).trim();}
    // Xử lý bộ lắng nghe sự kiện
    public static DocumentListener listener(Runnable action){return new DocumentListener(){public void insertUpdate(DocumentEvent e){action.run();}public void removeUpdate(DocumentEvent e){action.run();}public void changedUpdate(DocumentEvent e){action.run();}};}
    // Xử lý chỉ đọc
    public static DefaultTableModel readonly(String[] columns){return new DefaultTableModel(columns,0){@Override public boolean isCellEditable(int row,int column){return false;}};}
    // Xử lý bang
    public static DefaultTableModel bang(Bang b){var m=readonly(b.columns().toArray(String[]::new));b.rows().forEach(r->m.addRow(r.toArray()));return m;}
    // Cuộn tới cho
    public static JScrollPane scrollFor(JTable table){var scroll=new JScrollPane(table);scroll.setColumnHeaderView(table.getTableHeader());return scroll;}
    // Xử lý lưới
    public static JTable grid(DefaultTableModel model){JTable t=new JTable(model){
        @Override protected void paintComponent(Graphics g){super.paintComponent(g);int y=getRowCount()*getRowHeight();g.setColor(GRID);
            for(int line=y;line<getHeight();line+=getRowHeight())g.drawLine(0,line,getWidth(),line);
            int x=0;for(int c=0;c<getColumnCount();c++){x+=getColumnModel().getColumn(c).getWidth();g.drawLine(x-1,y,x-1,getHeight());}}
    };t.setRowHeight(24);t.setFont(UngDungPhongChu.TU_TRUC_DU_LIEU);t.setGridColor(GRID);t.setShowGrid(true);t.setIntercellSpacing(new Dimension(1,1));
        t.setFillsViewportHeight(true);t.setBackground(Color.WHITE);t.setSelectionBackground(SELECTED);t.getTableHeader().setFont(UngDungPhongChu.BODY_BOLD);return t;}
    // Xử lý trạng thái
    public static String status(Phieu p){return switch(p.status()==null?"":p.status()){
        case "CHO_DUYET","TAM","REQUESTED"->"Chờ duyệt";case "PARTIALLY_APPROVED"->"Duyệt một phần";case "DA_DUYET","APPROVED"->"Đã duyệt";
        case "PARTIALLY_ISSUED"->"Xuất một phần";case "ISSUED","DA_XUAT"->"Nhập bù".equals(p.type())?"Đang chuyển":"Tiêu hao CLS".equals(p.type())?"Đã xuất tiêu hao":"Đã xuất kho";
        case "PENDING"->"Chờ xử lý (thiếu tồn)";
        case "PARTIALLY_RECEIVED"->"Nhận một phần";case "RECEIVED","DA_NHAN_HANG","HOAN_THANH"->"Đã nhập tủ";
        case "DA_HUY","CANCELLED"->"Đã hủy";case "REVERSED"->"Đã đảo";case "TU_CHOI"->"Từ chối";default->p.status();};}
    // Xử lý bệnh nhân
    private static String patient(String s){return switch(s==null?"":s){case "BHYT"->"BHYT";case "THU_PHI","VIEN_PHI"->"Viện phí";default->s;};}
    // Xử lý dot
    private static Icon dot(String status){return new Icon(){public int getIconWidth(){return 14;}public int getIconHeight(){return 14;}
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c,Graphics g,int x,int y){Graphics2D copy=(Graphics2D)g.create();copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setColor(switch(status==null?"":status){case "CHO_DUYET","TAM"->new Color(244,170,20);case "DA_HUY","TU_CHOI"->Color.GRAY;default->Color.RED;});copy.fillOval(x,y,14,14);copy.dispose();}};}
    // Xử lý mục
    private static JMenuItem item(JPopupMenu menu,String text,Runnable action){var item=new JMenuItem(text);item.setFont(UngDungPhongChu.BODY);item.addActionListener(e->action.run());menu.add(item);return item;}
    // Hiển thị menu bật lên
    private static void popup(JButton button,JPopupMenu menu){button.addActionListener(e->{if(button.isShowing())menu.show(button,0,button.getHeight());});}
}
