package vn.clinicmanagement.desktop.modules.system.services;

import vn.clinicmanagement.application.catalog.*;
import vn.clinicmanagement.application.catalog.VatTuHaoPhiCauHinh.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/** Cửa sổ chọn hóa chất và vật tư hao phí, đồng bộ chuẩn giao diện Cập Nhật Dịch Vụ. */
public final class VatTuHaoPhiDesktop extends JPanel {
    private static final Icon STAR=new Icon(){public int getIconWidth(){return 16;}public int getIconHeight(){return 16;}
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            Polygon shape=new Polygon();for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;double r=i%2==0?7.5:3;shape.addPoint(x+8+(int)Math.round(Math.cos(a)*r),y+8+(int)Math.round(Math.sin(a)*r));}
            g.setColor(new Color(0,91,174));g.fill(shape);g.dispose();}};
    private record Group(String name,int count,String itemType,String itemGroup){@Override public String toString(){return name+" ("+count+")";}}
    private final DichVuDanhMucNguon source;
    private final Consumer<VatTuHaoPhiCauHinh> accepted;
    private final boolean legacyUnparsed;
    private final Map<String,Line> selection=new LinkedHashMap<>();
    private final Map<Stage,JRadioButton> stages=new EnumMap<>(Stage.class);
    final JButton all=new JButton("− Tất Cả Hóa Chất & Vật Tư (0)");
    final JTree tree=new JTree(new DefaultMutableTreeNode("root"));
    final JTextField name=new JTextField(),packing=new JTextField(),unit=new JTextField(),quantity=new JTextField("1");
    final JButton add=new JButton("✓ OK (Ctrl+A)"),save=new JButton("Lưu",DichVuCauHinhDesktop.saveIcon(24));
    final JCheckBox rounding=new JCheckBox("Làm tròn lên định mức gợi ý");
    final JLabel status=new JLabel("Đang tải danh mục hóa chất và vật tư…");
    final DefaultTableModel model=new DefaultTableModel(new String[]{"Mã HC/VT","Tên hóa chất / vật tư","Loại","Đơn Vị","Quy Cách","Giá BHYT","Giá Viện Phí","Giá Dịch Vụ"},0){public boolean isCellEditable(int r,int c){return false;}};
    final JTable table=new JTable(model){
        @Override protected void paintComponent(Graphics g){super.paintComponent(g);g.setColor(new Color(199,207,214));int start=getRowCount()*getRowHeight();
            for(int y=start;y<getHeight();y+=getRowHeight())g.drawLine(0,y,getWidth(),y);int x=0;for(int i=0;i<getColumnCount();i++){x+=getColumnModel().getColumn(i).getWidth();g.drawLine(x-1,start,x-1,getHeight());}}
    };
    final DefaultListModel<Line> chosenModel=new DefaultListModel<>();
    final JList<Line> chosen=new JList<>(chosenModel);
    final JSplitPane columns;
    private final JPanel editor=new JPanel(new GridBagLayout());
    private List<VatTuHaoPhi> catalog=List.of(),displayed=List.of();
    private String categoryType="",categoryGroup="",searchQuery="",baseline;
    private boolean changing,disposed,loading=true,readable=true;
    private VatTuHaoPhi selected;

    public VatTuHaoPhiDesktop(DichVuDanhMucNguon source,String definition,String legacy,Consumer<VatTuHaoPhiCauHinh> accepted){
        super(new BorderLayout());this.source=source;this.accepted=accepted;
        legacyUnparsed=(definition==null||definition.isBlank())&&legacy!=null&&!legacy.isBlank();setBackground(Color.WHITE);
        JLabel tab=new JLabel("Danh Sách Hóa Chất & Vật Tư"){
            @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();
                var shape=new Polygon(new int[]{0,22,getWidth()-1,getWidth()-1},new int[]{getHeight()-1,0,0,getHeight()-1},4);
                g.setPaint(new GradientPaint(0,0,Color.WHITE,0,getHeight(),new Color(219,235,247)));g.fill(shape);g.setColor(new Color(99,140,172));g.draw(shape);g.dispose();super.paintComponent(graphics);}
        };tab.setFont(UngDungPhongChu.BODY_BOLD);tab.setBorder(new EmptyBorder(4,28,4,14));tab.setPreferredSize(new Dimension(175,32));
        JPanel tabBar=new JPanel(new FlowLayout(FlowLayout.LEFT,0,0));tabBar.setPreferredSize(new Dimension(100,34));tabBar.setBackground(DichVuCauHinhGiaoDien.BACKGROUND);tabBar.setBorder(BorderFactory.createMatteBorder(0,0,1,0,new Color(68,112,157)));tabBar.add(tab);add(tabBar,BorderLayout.NORTH);

        JPanel left=new JPanel(new BorderLayout());left.setMinimumSize(new Dimension(190,0));left.setBackground(Color.WHITE);
        JLabel scope=new JLabel("Danh mục toàn hệ thống");scope.setFont(UngDungPhongChu.BODY_BOLD);scope.setBorder(new EmptyBorder(6,10,6,6));left.add(scope,BorderLayout.NORTH);
        JPanel categories=new JPanel(new BorderLayout());all.setFont(UngDungPhongChu.BODY_BOLD);all.setBackground(new Color(0,145,255));all.setForeground(Color.WHITE);
        all.setHorizontalAlignment(SwingConstants.LEFT);all.setBorder(new EmptyBorder(2,10,2,6));all.setPreferredSize(new Dimension(320,28));all.addActionListener(e->{changing=true;tree.clearSelection();changing=false;changeCategory("","");});categories.add(all,BorderLayout.NORTH);
        tree.setRootVisible(false);tree.setShowsRootHandles(true);tree.setRowHeight(26);tree.setFont(UngDungPhongChu.BODY);tree.setBackground(Color.WHITE);
        tree.setCellRenderer(new DefaultTreeCellRenderer(){public Component getTreeCellRendererComponent(JTree t,Object value,boolean selected,boolean expanded,boolean leaf,int row,boolean focus){
            super.getTreeCellRendererComponent(t,value,selected,expanded,leaf,row,focus);setLeafIcon(null);setOpenIcon(null);setClosedIcon(null);setFont(row==0?UngDungPhongChu.BODY_BOLD:UngDungPhongChu.BODY);return this;}});
        tree.addTreeSelectionListener(e->{if(changing)return;var node=(DefaultMutableTreeNode)tree.getLastSelectedPathComponent();
            if(node!=null&&node.getUserObject() instanceof Group group)changeCategory(group.itemType(),group.itemGroup());
            else changeCategory("","");});
        JScrollPane treeScroll=new JScrollPane(tree);treeScroll.setBorder(null);categories.add(treeScroll);left.add(categories);

        buildEditor();JPanel right=new JPanel(new BorderLayout());right.setBackground(DichVuCauHinhGiaoDien.BACKGROUND);right.add(editor,BorderLayout.NORTH);configureTable();
        JScrollPane tableScroll=new JScrollPane(table);tableScroll.setColumnHeaderView(table.getTableHeader());tableScroll.setBorder(BorderFactory.createMatteBorder(1,0,0,0,DichVuCauHinhGiaoDien.SECTION_BORDER_COLOR));
        chosen.setFont(UngDungPhongChu.BODY);chosen.setFixedCellHeight(26);chosen.setCellRenderer(new DefaultListCellRenderer(){
            // Hiển thị từng dòng trong danh sách
            public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);
                setBorder(new EmptyBorder(2,8,2,8));
                if(value instanceof Line l){setIcon(STAR);setText("["+l.typeLabel()+"] "+l.name()+" ("+l.quantity().stripTrailingZeros().toPlainString()+")");setToolTipText(l.warehouseName());}return this;}});
        var selectedScroll=new JScrollPane(chosen);selectedScroll.setPreferredSize(new Dimension(100,130));selectedScroll.setBorder(BorderFactory.createMatteBorder(1,0,0,0,DichVuCauHinhGiaoDien.SECTION_BORDER_COLOR));
        JPanel grid=new JPanel(new BorderLayout());grid.add(tableScroll,BorderLayout.CENTER);grid.add(selectedScroll,BorderLayout.SOUTH);right.add(grid,BorderLayout.CENTER);
        columns=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,right);columns.setBorder(null);columns.setDividerSize(3);columns.setDividerLocation(320);columns.setResizeWeight(.202);add(columns,BorderLayout.CENTER);

        JPanel footer=new JPanel(new BorderLayout());
        footer.setPreferredSize(new Dimension(100,48));
        footer.setBackground(DichVuCauHinhGiaoDien.BACKGROUND);footer.setBorder(BorderFactory.createMatteBorder(1,0,0,0,new Color(180,185,190)));
        JPanel options=new JPanel(new FlowLayout(FlowLayout.LEFT,16,12));options.setOpaque(false);ButtonGroup timing=new ButtonGroup();
        for(Stage stage:List.of(Stage.RESULT)){var button=new JRadioButton(stage.title());button.setOpaque(false);button.setFont(UngDungPhongChu.BODY);timing.add(button);stages.put(stage,button);options.add(button);}
        rounding.setToolTipText("Làm tròn lên đơn vị nguyên cho lượng gợi ý; vẫn được sửa lượng thực dùng trước khi xác nhận.");DichVuCauHinhGiaoDien.styleCheckBox(rounding);options.add(rounding);footer.add(options,BorderLayout.CENTER);
        save.setFont(UngDungPhongChu.BODY_BOLD);save.setContentAreaFilled(false);save.setBorder(new EmptyBorder(4,12,4,20));save.setIconTextGap(8);save.setPreferredSize(new Dimension(112,46));save.setFocusPainted(false);save.setEnabled(false);save.addActionListener(e->accept());footer.add(save,BorderLayout.EAST);add(footer,BorderLayout.SOUTH);

        status.setFont(UngDungPhongChu.BODY);status.setForeground(new Color(170,45,25));status.setBorder(new EmptyBorder(4,10,4,10));right.add(status,BorderLayout.SOUTH);
        status.addPropertyChangeListener("text",e->status.setVisible(status.getText()!=null&&!status.getText().isBlank()));
        name.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){search();}public void removeUpdate(javax.swing.event.DocumentEvent e){search();}public void changedUpdate(javax.swing.event.DocumentEvent e){search();}private void search(){if(!changing){searchQuery=normalize(name.getText());filter();}}});
        add.addActionListener(e->addSelected());
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control A"),"addMaterial");getActionMap().put("addMaterial",new AbstractAction(){public void actionPerformed(ActionEvent e){addSelected();}});
        for(JTextField field:List.of(name,quantity)){field.getInputMap().put(KeyStroke.getKeyStroke("control A"),"addMaterial");field.getActionMap().put("addMaterial",getActionMap().get("addMaterial"));}
        chosen.getInputMap().put(KeyStroke.getKeyStroke("DELETE"),"remove");chosen.getInputMap().put(KeyStroke.getKeyStroke("BACK_SPACE"),"remove");
        chosen.getActionMap().put("remove",new AbstractAction(){public void actionPerformed(ActionEvent e){var line=chosen.getSelectedValue();if(line!=null){selection.remove(key(line.itemId(),line.warehouseId()));rebuildChosen();}}});
        JPopupMenu remove=new JPopupMenu();JMenuItem delete=new JMenuItem("Xóa hóa chất / vật tư khỏi danh sách");delete.addActionListener(e->chosen.getActionMap().get("remove").actionPerformed(e));remove.add(delete);chosen.setComponentPopupMenu(remove);
        try{var initial=VatTuHaoPhiCauHinh.decode(definition);initial.lines().forEach(l->{var global=new Line(l.itemId(),0,l.code(),l.name(),l.unit(),l.packing(),"",l.quantity(),l.itemType());selection.merge(key(global.itemId(),0),global,(prior,incoming)->new Line(prior.itemId(),0,prior.code(),prior.name(),prior.unit(),prior.packing(),"",prior.quantity().add(incoming.quantity()),prior.itemType()));});rounding.setSelected(initial.rounding());if(stages.containsKey(initial.stage()))stages.get(initial.stage()).setSelected(true);
            else if(!initial.lines().isEmpty())status.setText("Thời điểm cũ chưa được hỗ trợ. Chọn kê khi trả kết quả để lưu cấu hình mới.");
            rebuildChosen();baseline=current().encode();}
        catch(IllegalArgumentException ex){readable=false;status.setText(ex.getMessage());baseline="";}
        if((definition==null||definition.isBlank())&&legacy!=null&&!legacy.isBlank())status.setText("Cấu hình cũ được giữ nguyên ở dịch vụ. Chọn hóa chất / vật tư để lập lại danh sách hao phí.");
        load();
    }

    private int layoutWidth;
    @Override public void doLayout(){if(columns!=null&&layoutWidth!=getWidth()){layoutWidth=getWidth();columns.setDividerLocation(Math.max(200,(int)Math.round(getWidth()*.202)));}super.doLayout();}

    // Dựng bộ sửa ô
    private void buildEditor(){
        editor.setBackground(DichVuCauHinhGiaoDien.BACKGROUND);
        editor.setBorder(new EmptyBorder(8,10,8,10));
        for(var field:List.of(name,packing,unit,quantity))DichVuCauHinhGiaoDien.styleTextField(field);
        quantity.setHorizontalAlignment(SwingConstants.CENTER);
        for(var field:List.of(packing,unit)){field.setEditable(false);field.setBackground(Color.WHITE);}

        JButton choose=pickerButton();
        choose.addActionListener(e->{if(displayed.isEmpty())return;JComboBox<VatTuHaoPhi> options=new JComboBox<>(displayed.toArray(VatTuHaoPhi[]::new));
            if(JOptionPane.showConfirmDialog(this,options,"Chọn hóa chất / vật tư",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION)select((VatTuHaoPhi)options.getSelectedItem());});

        add.setFont(UngDungPhongChu.BODY_BOLD);
        add.setBackground(new Color(255,221,105));add.setForeground(new Color(0,70,35));add.setFocusPainted(false);
        add.setPreferredSize(new Dimension(145,DichVuCauHinhGiaoDien.INPUT_HEIGHT));
        add.setMinimumSize(new Dimension(130,DichVuCauHinhGiaoDien.INPUT_HEIGHT));

        var nameField=withPicker(name,choose);

        // Row 0: Tên hóa chất / vật tư | Đóng gói | Đơn vị tính
        addCell(DichVuCauHinhGiaoDien.caption("Tên HC / VT:"),0,0,1,0,GridBagConstraints.NONE,new Insets(0,0,6,6));
        addCell(nameField,1,0,3,3.2,GridBagConstraints.HORIZONTAL,new Insets(0,0,6,12));
        addCell(DichVuCauHinhGiaoDien.caption("Đóng gói:"),4,0,1,0,GridBagConstraints.NONE,new Insets(0,0,6,6));
        addCell(packing,5,0,1,1.4,GridBagConstraints.HORIZONTAL,new Insets(0,0,6,12));
        addCell(DichVuCauHinhGiaoDien.caption("Đơn vị tính:"),6,0,1,0,GridBagConstraints.NONE,new Insets(0,0,6,6));
        addCell(unit,7,0,1,1.0,GridBagConstraints.HORIZONTAL,new Insets(0,0,6,0));

        // Row 1: Số lượng | phạm vi cài đặt | ✓ OK (Ctrl+A)
        addCell(DichVuCauHinhGiaoDien.caption("Số lượng:"),0,1,1,0,GridBagConstraints.NONE,new Insets(0,0,0,6));
        addCell(quantity,1,1,1,0.9,GridBagConstraints.HORIZONTAL,new Insets(0,0,0,12));
        addCell(DichVuCauHinhGiaoDien.caption("Định mức dịch vụ áp dụng toàn hệ thống"),2,1,5,4.5,GridBagConstraints.HORIZONTAL,new Insets(0,0,0,12));
        addCell(add,7,1,1,0,GridBagConstraints.HORIZONTAL,new Insets(0,0,0,0));
    }
    // Xử lý picker nút bấm
    private static JButton pickerButton(){
        JButton button=new JButton("…");button.setFont(UngDungPhongChu.BODY_BOLD);button.setMargin(new Insets(0,0,0,0));button.setFocusable(false);
        button.setPreferredSize(new Dimension(DichVuCauHinhGiaoDien.PICKER_WIDTH,DichVuCauHinhGiaoDien.INPUT_HEIGHT));
        button.setMinimumSize(new Dimension(DichVuCauHinhGiaoDien.PICKER_WIDTH,DichVuCauHinhGiaoDien.INPUT_HEIGHT));
        return button;
    }
    // Xử lý với picker
    private static JPanel withPicker(JTextField field,JButton button){
        var holder=new JPanel(new BorderLayout(2,0));holder.setOpaque(false);
        holder.add(field,BorderLayout.CENTER);holder.add(button,BorderLayout.EAST);return holder;
    }
    // Thêm ô
    private void addCell(JComponent c,int x,int y,int w,double wx,int fill,Insets insets){
        var gbc=new GridBagConstraints();
        gbc.gridx=x;gbc.gridy=y;gbc.gridwidth=w;gbc.weightx=wx;gbc.fill=fill;gbc.anchor=GridBagConstraints.WEST;gbc.insets=insets;
        editor.add(c,gbc);
    }

    // Cấu hình bảng
    private void configureTable(){
        table.setRowHeight(28);table.setFont(UngDungPhongChu.BODY);table.setFillsViewportHeight(true);table.setBackground(Color.WHITE);table.setGridColor(new Color(199,207,214));
        table.setCellSelectionEnabled(true);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.getTableHeader().setReorderingAllowed(false);table.getTableHeader().setFont(UngDungPhongChu.BODY_BOLD);table.getTableHeader().setPreferredSize(new Dimension(100,30));
        int[] widths={105,300,100,75,150,105,105,110};
        for(int i=0;i<widths.length;i++){
            var col=table.getColumnModel().getColumn(i);col.setPreferredWidth(widths[i]);
        }
        table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int column){
            super.getTableCellRendererComponent(t,value,selected,focus,row,column);setBorder(new EmptyBorder(1,6,1,6));setBackground(selected?new Color(215,239,251):row%2==0?new Color(247,247,247):Color.WHITE);setForeground(Color.BLACK);setHorizontalAlignment(column>=5?RIGHT:column==2||column==3?CENTER:LEFT);return this;}});
        table.getSelectionModel().addListSelectionListener(e->{int row=table.getSelectedRow();if(!e.getValueIsAdjusting()&&!changing&&row>=0&&row<displayed.size())select(displayed.get(row));});
        table.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&SwingUtilities.isLeftMouseButton(e))addSelected();}});
    }
    // Tải dữ liệu giao diện
    private void load(){
        add.setEnabled(false);new SwingWorker<List<VatTuHaoPhi>,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected List<VatTuHaoPhi> doInBackground(){return source.loadMaterials();}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){if(disposed)return;try{
                // Mỗi item chỉ xuất hiện một lần, không phụ thuộc kho có tồn hay khoa đăng nhập.
                Map<Integer,VatTuHaoPhi> items=new LinkedHashMap<>();
                for(var m:get())items.putIfAbsent(m.id(),new VatTuHaoPhi(m.id(),m.code(),m.name(),m.unit(),m.packing(),m.group(),0,"",m.insurancePrice(),m.hospitalPrice(),m.servicePrice(),m.itemType()));
                catalog=List.copyOf(items.values());loading=false;buildCategories();filter();
                if(!selection.isEmpty()){
                    var first=selection.values().iterator().next();
                    displayed.stream().filter(m->m.id()==first.itemId()).findFirst().ifPresent(m->{
                        changing=true;table.changeSelection(displayed.indexOf(m),1,false,false);changing=false;selected=m;
                    });
                }
                if(selected!=null)select(selected);save.setEnabled(readable);if(catalog.isEmpty())status.setText("Hệ thống chưa có danh mục hóa chất / vật tư.");else if(status.getText().startsWith("Đang tải"))status.setText(" ");
            }catch(Exception ex){loading=false;status.setText("Không tải được danh mục hóa chất / vật tư. Đóng và mở lại để thử lại.");}}
        }.execute();
    }
    private void changeCategory(String type,String group){
        categoryType=type;categoryGroup=group;searchQuery="";
        changing=true;name.setText("");changing=false;
        filter();if(selected!=null)select(selected);
    }
    // Chỉ dựng cây khi nạp danh mục để giữ nguyên nhóm đang được chọn khi lọc.
    private void buildCategories(){
        changing=true;
        var root=new DefaultMutableTreeNode("root");
        for(String type:List.of("HOA_CHAT","VAT_TU")){
            List<VatTuHaoPhi> typed=catalog.stream().filter(m->type.equals(catalogType(m))).toList();if(typed.isEmpty())continue;
            String label="HOA_CHAT".equals(type)?"Hóa chất":"Vật tư";
            var typeNode=new DefaultMutableTreeNode(new Group(label,typed.size(),type,""));root.add(typeNode);
            Map<String,Integer> groups=new LinkedHashMap<>();typed.forEach(m->groups.merge(m.group(),1,Integer::sum));
            groups.forEach((groupName,count)->{if(!groupName.isBlank()&&!groupName.equalsIgnoreCase("Hóa chất")&&!groupName.equalsIgnoreCase("Vật tư"))typeNode.add(new DefaultMutableTreeNode(new Group(groupName,count,type,groupName)));});
        }
        tree.setModel(new DefaultTreeModel(root));for(int i=0;i<tree.getRowCount();i++)tree.expandRow(i);
        all.setText("− Tất Cả Hóa Chất & Vật Tư ("+catalog.size()+")");changing=false;
    }
    // Lọc loại / nhóm và từ khóa trong toàn bộ danh mục hệ thống.
    private void filter(){
        displayed=catalog.stream().filter(m->categoryType.isBlank()||categoryType.equals(catalogType(m)))
                .filter(m->categoryGroup.isBlank()||categoryGroup.equals(m.group()))
                .filter(m->normalize(m.code()+" "+m.name()+" "+m.group()).contains(searchQuery)).toList();
        changing=true;model.setRowCount(0);for(var m:displayed)model.addRow(new Object[]{m.code(),m.name(),m.typeLabel(),m.unit(),m.packing(),price(m.insurancePrice()),price(m.hospitalPrice()),price(m.servicePrice())});
        selected=displayed.isEmpty()?null:displayed.get(0);add.setEnabled(!loading&&readable&&selected!=null);if(!displayed.isEmpty())table.changeSelection(0,1,false,false);
        packing.setText(selected==null?"":selected.packing());unit.setText(selected==null?"":selected.unit());changing=false;
    }
    // Chọn
    private void select(VatTuHaoPhi material){if(material==null)return;selected=material;changing=true;var existing=selection.get(key(material.id(),material.warehouseId()));quantity.setText(existing==null?"1":existing.quantity().stripTrailingZeros().toPlainString());name.setText(material.name());packing.setText(material.packing());unit.setText(material.unit());changing=false;add.setEnabled(readable&&!loading);}
    // Thêm đang chọn
    void addSelected(){
        if(loading||!readable||selected==null)return;
        try{var n=DichVuCauHinh.number(quantity.getText());if(n==null||n.signum()<=0)throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
            var material=selected;Line line=new Line(material.id(),material.warehouseId(),material.code(),material.name(),material.unit(),material.packing(),material.warehouseName(),n,material.itemType());
            if(selection.size()>=100&&!selection.containsKey(key(line.itemId(),line.warehouseId())))throw new IllegalArgumentException("Tối đa 100 dòng hao phí.");
            selection.put(key(line.itemId(),line.warehouseId()),line);rebuildChosen();status.setText("Đã chọn "+selection.size()+" hóa chất / vật tư. Chọn thời điểm kê và nhấn Lưu.");
        }catch(IllegalArgumentException ex){status.setText(ex.getMessage());}
    }
    // Dựng lại chosen
    private void rebuildChosen(){chosenModel.clear();selection.values().forEach(chosenModel::addElement);}
    // Lấy thông tin hiện tại
    VatTuHaoPhiCauHinh current(){return new VatTuHaoPhiCauHinh(stages.entrySet().stream().filter(e->e.getValue().isSelected()).map(Map.Entry::getKey).findFirst().orElse(Stage.NONE),rounding.isSelected(),List.copyOf(selection.values()));}
    // Xử lý accept
    void accept(){if(loading||!readable)return;try{var value=current();
        if(legacyUnparsed&&value.lines().isEmpty()){status.setText("Cấu hình cũ được giữ nguyên. Chọn hóa chất / vật tư và thời điểm kê để thay đổi.");return;}
        value.validate();baseline=value.encode();accepted.accept(value);}catch(IllegalArgumentException ex){status.setText(ex.getMessage());}}
    // Kiểm tra có được phép đóng
    public boolean canClose(){return !readable||baseline==null||baseline.equals(current().encode())||(!GraphicsEnvironment.isHeadless()&&JOptionPane.showConfirmDialog(this,"Đóng và bỏ lựa chọn vật tư chưa lưu?","Vật Tư Hao Phí",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION);}
    // Đóng cửa sổ và giải phóng tài nguyên
    public void dispose(){disposed=true;}
    // Xử lý khóa
    private static String key(int item,int warehouse){return item+":"+warehouse;}
    private static String catalogType(VatTuHaoPhi item){return item.isChemical()?"HOA_CHAT":"VAT_TU";}
    // Chuẩn hóa
    private static String normalize(String value){return java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT).trim();}
    // Xử lý đơn giá
    private static String price(BigDecimal value){return value==null?"":java.text.NumberFormat.getNumberInstance(Locale.US).format(value);}
}
