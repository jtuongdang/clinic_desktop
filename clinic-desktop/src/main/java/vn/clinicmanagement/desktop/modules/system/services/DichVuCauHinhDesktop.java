package vn.clinicmanagement.desktop.modules.system.services;

import vn.clinicmanagement.application.catalog.DichVuCauHinh;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/** Giữ bố cục dịch vụ, chỉ cho sửa thiết lập có lưu và có nghiệp vụ sử dụng. */
public final class DichVuCauHinhDesktop extends JPanel {
    private static final String[] TABS={"Thông Tin Dịch Vụ","Bảng Giá Yêu Cầu","Kết quả CLS","Chỉ số CLS","Hóa Chất Xét Nghiệm","Thông Tin Khác"};
    private static final Set<String> PRICES=Set.of("insurancePrice","hospitalPrice","servicePrice","foreignPrice");
    private final DichVuDanhMucNguon source;
    private final DichVuHang item;
    private final Consumer<DichVuCauHinh> saved;
    @FunctionalInterface interface MaterialEditor {
        void open(String definition,String legacy,Consumer<vn.clinicmanagement.application.catalog.VatTuHaoPhiCauHinh> accepted);
    }
    private final MaterialEditor materialEditor;
    final Map<String,JButton> pickers=new LinkedHashMap<>();
    final JTabbedPane tabs=new JTabbedPane();
    final Form form=new Form();
    private final JScrollPane formScroll;
    private final ChiSoClsCauHinhDesktop labIndices=new ChiSoClsCauHinhDesktop();
    private final DichVuCauHinhTabForm prices;
    private final DichVuCauHinhTabForm otherInformation;
    private final KetQuaClsCauHinhDesktop labResults;
    private final HoaChatXetNghiemCauHinhDesktop labReagents;
    final Map<String,JComponent> fields=new LinkedHashMap<>();
    final JButton save=new JButton("Lưu",saveIcon(24));
    final JLabel status=new JLabel("Đang tải thông tin dịch vụ…");
    private DichVuCauHinh loaded;
    private Map<String,String> baseline=Map.of();
    private boolean loading=true,saving,disposed;

    public DichVuCauHinhDesktop(DichVuHang item,DichVuDanhMucNguon source,Consumer<DichVuCauHinh> saved){
        this(item,source,saved,null);
    }
    DichVuCauHinhDesktop(DichVuHang item,DichVuDanhMucNguon source,Consumer<DichVuCauHinh> saved,MaterialEditor materialEditor){
        super(new BorderLayout());this.item=item;this.source=source;this.saved=saved;
        this.materialEditor=materialEditor!=null?materialEditor:(definition,legacy,accepted)->{
            if(!GraphicsEnvironment.isHeadless())new VatTuHaoPhiHopThoai(SwingUtilities.getWindowAncestor(this),source,definition,legacy,accepted).setVisible(true);
        };
        setName("serviceConfiguration");setBackground(DichVuCauHinhGiaoDien.BACKGROUND);buildForm();
        labResults=new KetQuaClsCauHinhDesktop(fields);
        labReagents=new HoaChatXetNghiemCauHinhDesktop(this::openMaterialEditor);
        prices=DichVuCauHinhTabForm.prices(fields);otherInformation=DichVuCauHinhTabForm.otherInformation(fields);
        tabs.setUI(new ReferenceTabs());tabs.setFont(UngDungPhongChu.BODY_BOLD);
        formScroll=DichVuCauHinhGiaoDien.scrollPane(form);
        tabs.addTab(TABS[0],formScroll);
        tabs.addTab(TABS[1],prices);tabs.addTab(TABS[2],labResults);tabs.addTab(TABS[3],labIndices);tabs.addTab(TABS[4],labReagents);tabs.addTab(TABS[5],otherInformation);
        add(tabs,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout());footer.setBackground(DichVuCauHinhGiaoDien.BACKGROUND);
        footer.setBorder(BorderFactory.createMatteBorder(1,0,0,0,new Color(180,185,190)));footer.setPreferredSize(new Dimension(100,48));
        status.setFont(UngDungPhongChu.BODY);status.setForeground(new Color(170,45,25));status.setBorder(new EmptyBorder(4,14,4,10));footer.add(status,BorderLayout.CENTER);
        save.setName("saveServiceConfiguration");save.setFont(UngDungPhongChu.BODY_BOLD);save.setContentAreaFilled(false);
        save.setBorder(new EmptyBorder(4,12,4,20));save.setIconTextGap(8);save.setPreferredSize(new Dimension(112,46));save.setFocusPainted(false);save.setEnabled(false);
        save.addActionListener(e->save());footer.add(save,BorderLayout.EAST);add(footer,BorderLayout.SOUTH);
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control S"),"saveService");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta S"),"saveService");
        getActionMap().put("saveService",new AbstractAction(){public void actionPerformed(ActionEvent e){save();}});
        setControlsEnabled(false);load();
    }

    // Giữ bố cục đầy đủ; các trường chưa có nghiệp vụ được khóa bởi DichVuCauHinhHoTro.
    private void buildForm(){
        fields.put("consumedMaterialsDefinition",new JTextField());fields.put("consumedMaterialsLegacy",new JTextField());
        int row=0;
        form.addRow(row++,cell(text("code","Mã dịch vụ"),1),cell(text("shortcut","Phím tắt"),1),cell(text("name","Tên dịch vụ bệnh viện"),4),cell(text("serviceNumber","STT dịch vụ"),1),cell(text("unit","Đơn vị tính"),1),cell(text("insuranceCode","Mã dịch vụ BHYT"),1),cell(text("specialtyCode","Mã khám CK"),1));
        form.addRow(row++,cell(text("insuranceMaterialCode","Mã vật tư đi kèm BHYT"),2),cell(text("insuranceName","Tên dịch vụ BHYT"),2),cell(text("insuranceNumber","STT dịch vụ BHYT"),1),cell(text("sortNumber","STT sắp xếp"),1),cell(combo("category","Nhóm dịch vụ","Khám bệnh","Xét nghiệm","Chẩn đoán hình ảnh","Chuyên khoa"),2),cell(combo("group","Loại dịch vụ"),2));
        form.addRow(row++,cell(text("indexCode","Mã chỉ số"),1),cell(text("indexName","Tên chỉ số"),3),spacer(6));
        form.addRow(row++,cell(combo("ministryType","Loại dịch vụ (Bộ y tế)"),2),cell(combo("forcedPatientType","Luôn chọn đối tượng này khi chỉ định"),2),cell(combo("insuranceCostGroup","Nhóm chi phí BHYT"),2),cell(combo("reportGroup","Nhóm báo cáo"),2),cell(combo("accountGroup","Nhóm tài khoản thu tiền"),2));
        form.addRow(row++,cell(text("note","Ghi chú"),2),cell(combo("effectiveDate","Ngày áp giá"),2),cell(combo("priceBasis","Hình thức áp giá","Ngày nhập viện","Ngày chỉ định","Ngày thực hiện"),2),cell(picker("paymentExemptServices","Miễn thanh toán khi có chỉ định dịch vụ"),2),cell(picker("insuredPatientTypes","Chỉ đối tượng này mới được BHTT"),2));
        form.addRow(row++,cell(text("insurancePrice","Giá BHYT"),1),cell(text("hospitalPrice","Giá viện phí"),1),cell(text("servicePrice","Giá dịch vụ"),1),cell(text("foreignPrice","Giá nước ngoài"),1),cell(text("inNetworkPercent","% TT đúng tuyến"),1),cell(text("outNetworkPercent","% TT trái tuyến"),1),cell(text("insuranceLimit","Định mức BH trả"),1),cell(text("materialLimit","Định mức vật tư"),1),cell(text("drugLimit","Định mức thuốc"),1),spacer(1));
        form.addRow(row++,cell(picker("blockedPatientConversion","Không cho phép chuyển đối tượng sau"),2),cell(text("defaultQuantity","Số lượng mặc định"),1),cell(text("filmQuantity","Số lượng phim"),1),cell(text("reuseDays","Số ngày tái sử dụng"),1),cell(textWithUnit("duration","Thời gian thực hiện","phút"),1),cell(textWithUnit("minimumDuration","Thời gian tối thiểu","phút"),1),cell(combo("icd9","Mã ICD9"),1),spacer(2));
        form.addRow(row++,cell(picker("orderRooms","Phòng chỉ định"),2),cell(picker("executionRooms","Phòng thực hiện"),2),cell(picker("receptionRooms","Phòng đón tiếp, lấy mẫu, tiêm xạ hình"),2),cell(combo("executionArea","Khu thực hiện"),2),cell(picker("bundledServices","Dịch vụ đi kèm (thanh toán gộp)"),2));
        form.addRow(row++,cell(picker("separateServices","Dịch vụ đi kèm (thanh toán riêng)"),2),cell(picker("consumedDrugs","Thuốc hao phí"),2),cell(picker("separateDrugs","Thuốc đi kèm (thanh toán riêng)"),2),cell(picker("consumedMaterials","Hóa chất / vật tư hao phí"),2),cell(picker("separateMaterials","Vật tư đi kèm (thanh toán riêng)"),2));
        form.addRow(row++,cell(combo("surgeryType","Loại phẫu thuật, thủ thuật"),2),cell(combo("surgeryLevel","Tuyến phẫu thuật, thủ thuật"),2),cell(combo("surgeryTeam","Ê-Kíp phẫu thuật, thủ thuật"),2),cell(combo("profitGroup","Nhóm chia lợi nhuận","(Không chia)"),2),cell(combo("referralGroup","Nhóm chia hoa hồng người giới thiệu","(Không chia)"),2));
        form.addRow(row++,cell(picker("orderTemplate","Mẫu phiếu chỉ định"),2),cell(picker("resultTemplate","Mẫu phiếu trả kết quả"),2),cell(combo("resultType","Loại mẫu kết quả","Mặc định"),2),cell(text("imagingName","Tên CĐHA"),1.1),cell(text("labAbbreviation","Viết tắt XN"),.9),cell(picker("serviceStages","Công đoạn dịch vụ"),2));
        form.addSection(buildOptionsPanel(),row++,0);form.addBottomGlue(row);
        for(String key:List.of("insurancePrice","hospitalPrice","servicePrice","foreignPrice","inNetworkPercent","outNetworkPercent","insuranceLimit","materialLimit","drugLimit","defaultQuantity","filmQuantity","reuseDays","duration","minimumDuration"))((JTextField)fields.get(key)).setHorizontalAlignment(SwingConstants.RIGHT);
        for(String key:List.of("insurancePrice","hospitalPrice","servicePrice","foreignPrice","inNetworkPercent","outNetworkPercent")){var input=(JTextField)fields.get(key);input.putClientProperty("regularPrice",true);input.setFont(UngDungPhongChu.BODY);input.setForeground(new Color(90,90,90));}
    }
    private JPanel buildOptionsPanel(){
        var panel=new JPanel(new GridBagLayout());panel.setOpaque(false);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,DichVuCauHinhGiaoDien.SECTION_BORDER_COLOR),new EmptyBorder(8,0,0,0)));
        placeCheck(panel,check("servicePackage","Gói dịch vụ kỹ thuật"),0,0,1);
        placeCheck(panel,check("noSeparateResult","Không in phiếu kết quả riêng"),1,0,1);
        placeCheck(panel,check("editExecutionQuantity","Cho sửa số lượng ở phòng thực hiện"),2,0,1);
        placeCheck(panel,check("editPriceAtOrder","Cho sửa giá dịch vụ khi chỉ định"),3,0,1);
        placeCheck(panel,checkPair(check("birthCertificate","Cấp giấy chứng sinh"),check("allowReplacement","Cho thay thế dịch vụ")),4,0,1);
        placeCheck(panel,check("printOnTreatment","In trên phiếu điều trị"),0,1,1);
        placeCheck(panel,check("editPriceAtExecution","Cho sửa giá dịch vụ khi thực hiện"),1,1,1);
        placeCheck(panel,check("allowDiscount","Cho phép miễn giảm"),2,1,1);
        placeCheck(panel,check("dischargeBeforeResults","Cho phép xử trí ra viện khi chưa có kết quả"),3,1,1);
        placeCheck(panel,check("blockCancellation","Không cho phép hủy dịch vụ khi đã chỉ định"),4,1,1);
        placeCheck(panel,check("allowLateResults","Cho phép thời gian trả kết quả lớn hơn thời gian ra viện"),0,2,2);
        placeCheck(panel,checkPair(check("multiplePayments","Thu tiền nhiều lần"),check("consultation","Cần hội chẩn")),2,2,1);
        placeCheck(panel,check("quantityByDuration","Tính số lượng theo thời gian thực hiện"),3,2,1);
        placeCheck(panel,check("requireResultImages","Chặn trả kết quả khi chưa có hình ảnh"),4,2,1);
        placeCheck(panel,check("consultationRecord","Yêu cầu biên bản hội chẩn"),0,3,1);
        placeCheck(panel,check("epidemiology","Cho phép nhập thông tin dịch tễ"),1,3,1);
        placeCheck(panel,check("biometricReception","Yêu cầu xác thực sinh trắc khi đón tiếp"),2,3,1);
        placeCheck(panel,check("skipTimeOverlapCheck","Không kiểm tra trùng thời gian thực hiện"),3,3,1);
        placeCheck(panel,checkPair(check("locked","Khóa dịch vụ"),check("covidTest","Test COVID19")),4,3,1);
        return panel;
    }
    private static JPanel checkPair(JCheckBox left,JCheckBox right){var pair=new JPanel(new FlowLayout(FlowLayout.LEADING,0,0));pair.setOpaque(false);pair.add(left);pair.add(Box.createHorizontalStrut(12));pair.add(right);return pair;}
    private static void placeCheck(JPanel panel,JComponent component,int col,int row,int span){var gbc=new GridBagConstraints();gbc.gridx=col;gbc.gridy=row;gbc.gridwidth=span;gbc.weightx=span;gbc.fill=GridBagConstraints.HORIZONTAL;gbc.anchor=GridBagConstraints.WEST;gbc.insets=new Insets(3,col==0?0:10,3,0);panel.add(component,gbc);}

    // Xử lý chuỗi hiển thị
    private JPanel text(String key,String title){
        JTextField input=createTextField(key,title);
        return DichVuCauHinhGiaoDien.labeled(title,input,input);
    }
    // Xử lý chuỗi hiển thị với đơn vị tính
    private JPanel textWithUnit(String key,String title,String unit){
        JTextField input=createTextField(key,title);
        var suffix=DichVuCauHinhGiaoDien.caption(unit);
        var holder=new JPanel(new BorderLayout(4,0));holder.setOpaque(false);
        holder.add(input,BorderLayout.CENTER);holder.add(suffix,BorderLayout.EAST);
        return DichVuCauHinhGiaoDien.labeled(title,input,holder);
    }
    // Tạo nội dung chữ ô nhập
    private JTextField createTextField(String key,String title){
        JTextField input=new JTextField();
        DichVuCauHinhGiaoDien.styleTextField(input);
        input.setName(key);input.getAccessibleContext().setAccessibleName(title);
        fields.put(key,input);return input;
    }
    // Xử lý hộp chọn
    private JPanel combo(String key,String title,String...options){
        JComboBox<String> input=new JComboBox<>();input.addItem("");for(String option:options)input.addItem(option);
        input.setEditable(!key.equals("category"));DichVuCauHinhGiaoDien.styleComboBox(input);
        input.setName(key);input.getAccessibleContext().setAccessibleName(title);
        fields.put(key,input);
        return DichVuCauHinhGiaoDien.labeled(title,null,input);
    }
    // Xử lý picker
    private JPanel picker(String key,String title){
        JTextField input=createTextField(key,title);
        JButton more=new JButton("…");more.setFont(UngDungPhongChu.BODY_BOLD);
        more.setName(key+"Picker");pickers.put(key,more);
        more.setMargin(new Insets(0,0,0,0));more.setFocusable(false);
        more.setPreferredSize(new Dimension(DichVuCauHinhGiaoDien.PICKER_WIDTH,DichVuCauHinhGiaoDien.INPUT_HEIGHT));
        more.setMinimumSize(new Dimension(DichVuCauHinhGiaoDien.PICKER_WIDTH,DichVuCauHinhGiaoDien.INPUT_HEIGHT));
        more.setToolTipText("Chỉnh sửa "+title.toLowerCase(Locale.ROOT));
        if("consumedMaterials".equals(key))more.addActionListener(e->openMaterialEditor());
        input.setEditable(false);
        var holder=new JPanel(new BorderLayout(2,0));holder.setOpaque(false);
        holder.add(input,BorderLayout.CENTER);holder.add(more,BorderLayout.EAST);
        return DichVuCauHinhGiaoDien.labeled(title,input,holder);
    }
    // Xử lý ô
    private static RowCell cell(JComponent component,double weight){return new RowCell(component,weight);}
    // Xử lý spacer
    private static RowCell spacer(double weight){var p=new JPanel();p.setOpaque(false);return new RowCell(p,weight);}
    private record RowCell(JComponent component,double weight){}

    // Mở material bộ sửa ô
    private void openMaterialEditor() {
        if (loading || saving || disposed || !source.canSaveDetail()) return;
        var definition = (JTextField) fields.get("consumedMaterialsDefinition");
        var legacy = (JTextField) fields.get("consumedMaterialsLegacy");
        var summary = (JTextField) fields.get("consumedMaterials");
        String oldSummary = legacy.getText().isBlank() ? summary.getText() : legacy.getText();
        materialEditor.open(definition.getText(), oldSummary, value -> {
            if (definition.getText().isBlank() && legacy.getText().isBlank() && !summary.getText().isBlank()) {
                legacy.setText(summary.getText());
            }
            definition.setText(value.encode());
            summary.setText(value.displaySummary());
            summary.setToolTipText(value.displaySummary());
            summary.setCaretPosition(0);
            refreshReagents();
            long chemicals=value.lines().stream().filter(line->"HOA_CHAT".equals(line.itemType())).count();
            long supplies=value.lines().size()-chemicals;
            status.setText("Đã chọn " + chemicals + " hóa chất và " + supplies + " vật tư hao phí. Nhấn Lưu dịch vụ để ghi nhận cấu hình.");
        });
    }
    // Làm mới hóa chất xét nghiệm
    private void refreshReagents() {
        var definition = (JTextField) fields.get("consumedMaterialsDefinition");
        var legacy = (JTextField) fields.get("consumedMaterialsLegacy");
        var summary = (JTextField) fields.get("consumedMaterials");
        labReagents.showDefinition(definition.getText(), legacy.getText().isBlank() ? summary.getText() : legacy.getText());
    }
    // Kiểm tra
    private JCheckBox check(String key,String title){
        JCheckBox input=new JCheckBox(title);DichVuCauHinhGiaoDien.styleCheckBox(input);
        input.setIcon(checkIcon(false));input.setSelectedIcon(checkIcon(true));input.setIconTextGap(6);
        input.setName(key);fields.put(key,input);return input;
    }
    // Tải dữ liệu giao diện
    private void load(){
        new SwingWorker<DichVuCauHinh,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected DichVuCauHinh doInBackground(){return source.loadDetail(item);}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){if(disposed)return;try{loaded=get();apply(loaded);loading=false;setControlsEnabled(true);save.setEnabled(source.canSaveDetail());status.setText(" ");
                    SwingUtilities.invokeLater(()->formScroll.getViewport().setViewPosition(new Point(0,0)));}
                catch(Exception ex){loading=false;status.setText("Không tải được cấu hình. Đóng và mở lại dịch vụ để thử lại.");}}
        }.execute();
    }
    // Áp dụng
    private void apply(DichVuCauHinh value){
        labIndices.load(value);
        for(var entry:fields.entrySet()){
            String text=value.value(entry.getKey());JComponent component=entry.getValue();
            if(PRICES.contains(entry.getKey())&&!text.isBlank()){
                var number=NumberFormat.getNumberInstance(Locale.US);number.setMaximumFractionDigits(2);text=number.format(DichVuCauHinh.number(text));
            }
            if(component instanceof JTextComponent input){input.setText(text);input.setCaretPosition(0);}
            else if(component instanceof JComboBox<?> input)((JComboBox<String>)input).setSelectedItem(text);
            else if(component instanceof JCheckBox input)input.setSelected(Boolean.parseBoolean(text));
        }
        if(!value.value("consumedMaterialsDefinition").isBlank()){
            var display=vn.clinicmanagement.application.catalog.VatTuHaoPhiCauHinh.decode(value.value("consumedMaterialsDefinition")).displaySummary();
            var summary=(JTextField)fields.get("consumedMaterials");summary.setText(display);summary.setToolTipText(display);summary.setCaretPosition(0);
        }
        refreshReagents();
        baseline=snapshotValues();
    }
    // Xử lý snapshot các giá trị
    Map<String,String> snapshotValues(){
        Map<String,String> values=new LinkedHashMap<>(loaded==null?Map.of():loaded.values());
        fields.forEach((key,component)->{
            if(!DichVuCauHinhHoTro.supports(key))return;
            String text=component instanceof JTextComponent input?input.getText():component instanceof JCheckBox check?String.valueOf(check.isSelected()):Objects.toString(((JComboBox<?>)component).isEditable()?((JComboBox<?>)component).getEditor().getItem():((JComboBox<?>)component).getSelectedItem(),"");
            if (!(component instanceof JTextArea) || !text.isBlank() || values.containsKey(key)) values.put(key,text.trim());
        });
        labIndices.copyValuesTo(values);
        String definition=values.getOrDefault("consumedMaterialsDefinition","");
        if(!definition.isBlank())values.put("consumedMaterials",vn.clinicmanagement.application.catalog.VatTuHaoPhiCauHinh.decode(definition).summary());
        return values;
    }
    // Lưu dữ liệu giao diện
    public void save(){
        if(loading||saving||disposed||loaded==null||!source.canSaveDetail())return;
        DichVuCauHinh value=new DichVuCauHinh(loaded.id(),loaded.version(),snapshotValues());
        try{value.validate();}catch(IllegalArgumentException ex){status.setText(ex.getMessage());return;}
        var actor=KhamBenhPhienNguCanh.current();saving=true;save.setEnabled(false);setControlsEnabled(false);status.setText("Đang lưu cấu hình…");
        new SwingWorker<vn.clinicmanagement.application.common.KetQua<DichVuCauHinh>,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected vn.clinicmanagement.application.common.KetQua<DichVuCauHinh> doInBackground(){return source.saveDetail(value,actor);}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){if(disposed)return;saving=false;setControlsEnabled(true);save.setEnabled(source.canSaveDetail());
                try{var result=get();if(result.isSuccess()){loaded=result.valueOrThrow();apply(loaded);status.setText("Đã lưu thông tin dịch vụ.");saved.accept(loaded);}
                    else status.setText(result.getError().orElseThrow().message());}
                catch(Exception ex){status.setText("Không lưu được cấu hình. Nội dung đang nhập vẫn được giữ.");}
            }
        }.execute();
    }
    // Gán controls cho phép thao tác
    private void setControlsEnabled(boolean enabled){
        boolean writable=enabled&&source.canSaveDetail();
        fields.forEach((key,component)->DichVuCauHinhHoTro.setEditable(component,key,writable));
        pickers.forEach((key,button)->DichVuCauHinhHoTro.setEditable(button,key,writable));
        prices.setEditable(writable);otherInformation.setEditable(writable);labIndices.setEditable(writable);
        labResults.setEditable(writable);
        labReagents.setEditable(writable);
    }
    // Kiểm tra xem có phải có thay đổi chưa lưu
    public boolean isDirty(){return loaded!=null&&!baseline.equals(snapshotValues());}
    // Kiểm tra có được phép đóng
    public boolean canClose(){
        if(saving){status.setText("Đang lưu cấu hình. Vui lòng chờ hoàn tất.");return false;}
        return !isDirty()||(!GraphicsEnvironment.isHeadless()&&JOptionPane.showConfirmDialog(this,"Đóng và bỏ những thay đổi chưa lưu?","Cập Nhật Dịch Vụ",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION);
    }
    // Đóng cửa sổ và giải phóng tài nguyên
    public void dispose(){disposed=true;}

    static final class Form extends DichVuCauHinhGiaoDien.ScrollableColumn {
        // Thêm dòng
        void addRow(int row,RowCell...cells){
            var line=new JPanel(new GridBagLayout());
            line.setOpaque(false);
            for(int i=0;i<cells.length;i++){
                var gbc=new GridBagConstraints();
                gbc.gridx=i;gbc.gridy=0;gbc.weightx=cells[i].weight();gbc.weighty=0;
                gbc.fill=GridBagConstraints.HORIZONTAL;gbc.anchor=GridBagConstraints.NORTH;
                gbc.insets=new Insets(0,i==0?0:8,0,0);
                cells[i].component().setPreferredSize(new Dimension(0,cells[i].component().getPreferredSize().height));
                cells[i].component().setMinimumSize(new Dimension(0,cells[i].component().getPreferredSize().height));
                line.add(cells[i].component(),gbc);
            }
            var rowGbc=new GridBagConstraints();
            rowGbc.gridx=0;rowGbc.gridy=row;rowGbc.weightx=1.0;rowGbc.weighty=0;
            rowGbc.fill=GridBagConstraints.HORIZONTAL;rowGbc.anchor=GridBagConstraints.NORTH;
            rowGbc.insets=new Insets(row==0?0:6,0,0,0);
            add(line,rowGbc);
        }
    }
    private static final class ReferenceTabs extends BasicTabbedPaneUI {
        @Override protected void installDefaults(){super.installDefaults();tabInsets=new Insets(6,14,6,14);contentBorderInsets=new Insets(0,0,0,0);tabAreaInsets=new Insets(4,0,0,0);selectedTabPadInsets=new Insets(0,0,0,0);}
        @Override protected int calculateTabWidth(int placement,int index,FontMetrics metrics){return super.calculateTabWidth(placement,index,metrics)+(index==0?20:0);}
        @Override protected void paintTabBackground(Graphics graphics,int placement,int index,int x,int y,int w,int h,boolean selected){
            Graphics2D g=(Graphics2D)graphics.create();g.setPaint(new GradientPaint(0,y,selected?new Color(250,252,254):new Color(222,239,253),0,y+h,new Color(177,205,228)));
            if(index==0)g.fillPolygon(new int[]{x,x+22,x+w,x+w},new int[]{y+h,y,y,y+h+6},4);
            else g.fillRoundRect(x,y,w,h+6,9,9);g.dispose();
        }
        @Override protected void paintTabBorder(Graphics g,int placement,int index,int x,int y,int w,int h,boolean selected){g.setColor(new Color(125,151,172));
            if(index==0){g.drawLine(x,y+h,x+22,y);g.drawLine(x+22,y,x+w-1,y);g.drawLine(x+w-1,y,x+w-1,y+h);}
            else g.drawRoundRect(x,y,w-1,h+6,9,9);}
        @Override protected void paintContentBorder(Graphics g,int placement,int selected){g.setColor(new Color(142,160,174));g.drawLine(0,calculateTabAreaHeight(placement,runCount,maxTabHeight),tabPane.getWidth(),calculateTabAreaHeight(placement,runCount,maxTabHeight));}
    }
    // Kiểm tra biểu tượng
    private static Icon checkIcon(boolean selected){return new Icon(){public int getIconWidth(){return 14;}public int getIconHeight(){return 14;}
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c,Graphics g,int x,int y){g.setColor(Color.WHITE);g.fillRect(x,y,13,13);g.setColor(new Color(145,145,145));g.drawRect(x,y,13,13);
            if(selected){Graphics2D copy=(Graphics2D)g.create();copy.setColor(Color.BLACK);copy.setStroke(new BasicStroke(2));copy.drawLine(x+2,y+7,x+5,y+11);copy.drawLine(x+5,y+11,x+12,y+2);copy.dispose();}}};}
    // Lưu biểu tượng
    static Icon saveIcon(){return saveIcon(38);}
    // Lưu biểu tượng
    static Icon saveIcon(int size){return new Icon(){public int getIconWidth(){return size;}public int getIconHeight(){return size;}
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);double s=size/38.0;g.scale(s,s);
            g.setColor(new Color(112,55,145));g.fillRoundRect(2,2,34,34,2,2);
            g.setColor(Color.WHITE);g.fillRect(8,3,19,12);g.fillRect(8,22,22,12);g.setColor(new Color(112,55,145));g.fillRect(20,5,4,8);g.dispose();}};}
}
