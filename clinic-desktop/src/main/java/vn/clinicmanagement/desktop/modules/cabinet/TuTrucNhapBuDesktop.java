package vn.clinicmanagement.desktop.modules.cabinet;

import vn.clinicmanagement.application.cabinet.DeXuatNhapBuTuTruc;

import vn.clinicmanagement.application.cabinet.TuTrucConnection;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.*;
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
final class TuTrucNhapBuDesktop extends JPanel {
    private final TuTrucConnection data;
    private final Kho cabinet;
    private final Runnable saved;
    final JComboBox<Kho> source=new JComboBox<>();
    final JTextField note=new JTextField();
    final JLabel message=new JLabel("Đang tải kho cấp…");
    final JToggleButton allItems = new JToggleButton("Tất cả", true);
    final JToggleButton chemicals = new JToggleButton("Hóa chất");
    final JToggleButton supplies = new JToggleButton("Vật tư");
    final JButton save=new JButton("Lưu yêu cầu");
    private final JButton close = new JButton("Đóng");
    final JButton suggest=new JButton("Gợi ý cơ số");
    final JButton configurePar=new JButton("Cấu hình min / target / max");
    final DefaultTableModel model=new DefaultTableModel(new String[]{"Mã vật tư","Tên vật tư","Đơn vị","Số lô","Hạn dùng","Tồn kho cấp","Nhu cầu hao phí còn bù","Số lượng yêu cầu"},0){
        @Override public boolean isCellEditable(int row,int column){return column==7;}
    };
    final JTable table=TuTrucVatTuDesktop.grid(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private List<Lo> batches=List.of();
    private Map<Integer,DinhMucTuTruc> parByItem=Map.of();
    private Map<Integer,BigDecimal> cabinetStockByItem=Map.of();
    private Map<Integer,List<NhuCauBu>> demandByItem=Map.of();
    private int generation;
    private boolean disposed, saving;
    private final UUID operationKey=UUID.randomUUID();
    private final String session;

    static void open(Window owner, TuTrucConnection data, Kho cabinet, Runnable saved) {
        if (GraphicsEnvironment.isHeadless()) return;
        JDialog dialog = new JDialog(owner, "Nhập bù — " + cabinet.name(), Dialog.ModalityType.DOCUMENT_MODAL);
        var form = new TuTrucNhapBuDesktop(data, cabinet, () -> {
            dialog.dispose();
            saved.run();
        });
        dialog.setContentPane(form);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialog.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { if (!form.saving) dialog.dispose(); }
            @Override public void windowClosed(WindowEvent event) { form.dispose(); }
        });
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dialog.setSize(Math.min(1180, screen.width), Math.min(650, screen.height));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    TuTrucNhapBuDesktop(TuTrucConnection data,Kho cabinet,Runnable saved){
        super(new BorderLayout(0,3));this.data=data;this.cabinet=cabinet;this.saved=saved;
        var context=KhamBenhPhienNguCanh.current();session=context==null?"":context.sessionId().toString();
        JPanel fields=new JPanel(new BorderLayout(8,0));fields.setBorder(BorderFactory.createEmptyBorder(4,6,4,6));
        JPanel warehouse=new JPanel(new BorderLayout(6,0));
        var lblKho=new JLabel("Kho cấp:");lblKho.setFont(UngDungPhongChu.BODY_BOLD);warehouse.add(lblKho,BorderLayout.WEST);
        source.setName("tuTrucKhoCap");source.setFont(UngDungPhongChu.BODY);source.setPreferredSize(new Dimension(220,26));warehouse.add(source);
        fields.add(warehouse,BorderLayout.WEST);
        JPanel description=new JPanel(new BorderLayout(6,0));
        var lblGhiChu=new JLabel("Ghi chú:");lblGhiChu.setFont(UngDungPhongChu.BODY_BOLD);description.add(lblGhiChu,BorderLayout.WEST);
        note.setFont(UngDungPhongChu.BODY);note.setPreferredSize(new Dimension(note.getPreferredSize().width,26));description.add(note);fields.add(description);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        ButtonGroup filterGroup = new ButtonGroup();
        for (var button : List.of(allItems, chemicals, supplies)) {
            button.setFont(UngDungPhongChu.BODY);
            filterGroup.add(button);
            filters.add(button);
        }
        allItems.addActionListener(e -> filter(null));
        chemicals.addActionListener(e -> filter(LoaiVatTuNhapBu.HOA_CHAT));
        supplies.addActionListener(e -> filter(LoaiVatTuNhapBu.VAT_TU));
        JPanel header = new JPanel(new BorderLayout());
        header.add(fields, BorderLayout.NORTH);
        header.add(filters, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setRowSorter(sorter);
        int[] widths={95,270,72,114,100,105,175,135};
        for(int i=0;i<widths.length&&i<table.getColumnCount();i++){
            sorter.setSortable(i, false);
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setWidth(widths[i]);
        }
        var center=new javax.swing.table.DefaultTableCellRenderer();center.setHorizontalAlignment(SwingConstants.CENTER);
        var right=new javax.swing.table.DefaultTableCellRenderer();right.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(0).setCellRenderer(center);
        table.getColumnModel().getColumn(2).setCellRenderer(center);
        table.getColumnModel().getColumn(3).setCellRenderer(center);
        table.getColumnModel().getColumn(4).setCellRenderer(center);
        table.getColumnModel().getColumn(5).setCellRenderer(right);
        table.getColumnModel().getColumn(6).setCellRenderer(right);
        table.getColumnModel().getColumn(7).setCellRenderer(right);

        add(TuTrucVatTuDesktop.scrollFor(table));
        JPanel footer=new JPanel(new BorderLayout(8,0));footer.setBorder(BorderFactory.createEmptyBorder(3,6,4,6));
        message.setFont(UngDungPhongChu.SMALL);footer.add(message);
        save.setFont(UngDungPhongChu.BODY_BOLD);save.setPreferredSize(new Dimension(145,26));
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,5,0));actions.setOpaque(false);
        suggest.setFont(UngDungPhongChu.SMALL);configurePar.setFont(UngDungPhongChu.SMALL);
        close.setFont(UngDungPhongChu.SMALL);
        close.addActionListener(e -> {
            Window dialog = SwingUtilities.getWindowAncestor(this);
            if (!saving && dialog instanceof JDialog) dialog.dispose();
        });
        actions.add(configurePar);actions.add(suggest);actions.add(save);actions.add(close);footer.add(actions,BorderLayout.EAST);add(footer,BorderLayout.SOUTH);
        model.addTableModelListener(e -> {
            if (e.getColumn() == 7) updateRequestCount();
        });
        save.setEnabled(false);suggest.setEnabled(false);configurePar.setEnabled(false);
        save.addActionListener(e->submit());suggest.addActionListener(e->applySuggestions());configurePar.addActionListener(e->editPar());
        source.addActionListener(e->{if (source.isEnabled()) loadBatches();});
        if(context==null){message.setText("Vui lòng đăng nhập lại.");return;}
        configurePar.setEnabled(true);
        TuTrucVatTuDesktop.async(()->data.getSupplyWarehouses(context),warehouses->{if(!active())return;
            source.setEnabled(false);
            source.setModel(new DefaultComboBoxModel<>(warehouses.toArray(Kho[]::new)));
            warehouses.stream().filter(w -> "KHO_TONG".equals(w.type())).findFirst().ifPresent(source::setSelectedItem);
            source.setEnabled(true);
            if(warehouses.isEmpty())message.setText("Chưa có kho cấp đang hoạt động trong cơ sở.");
            else loadBatches();
        },error->{if(active())message.setText("Không tải được danh sách kho cấp. Đóng và mở lại Nhập bù để thử lại.");});
    }
    // Xử lý đang hoạt động
    private boolean active(){return !disposed&&TuTrucVatTuDesktop.current(session);}
    // Đóng cửa sổ và giải phóng tài nguyên
    void dispose(){disposed=true;++generation;}
    // Tải batches
    private void loadBatches(){
        if(!active()||saving)return;var warehouse=(Kho)source.getSelectedItem();if(warehouse==null)return;
        int token=++generation;var context=KhamBenhPhienNguCanh.current();batches=List.of();model.setRowCount(0);save.setEnabled(false);
        updateRequestCount();
        parByItem = Map.of(); cabinetStockByItem = Map.of(); demandByItem = Map.of();
        suggest.setEnabled(false);
        message.setText("Đang tải tồn kho cấp…");
        TuTrucVatTuDesktop.async(()->data.getStock(context,warehouse.id()),stock->{if(!active()||token!=generation)return;
            LocalDate today = LocalDate.now();
            batches=stock.stream().filter(b -> b.replenishmentCategory() != null
                    && b.expiry() != null && !b.expiry().isBefore(today)).toList();
            for(var b:batches)model.addRow(new Object[]{b.code(),b.name(),b.unit(),b.batch(),b.expiry(),b.quantity(),BigDecimal.ZERO,BigDecimal.ZERO});
            save.setEnabled(!batches.isEmpty());configurePar.setEnabled(true);
            message.setText(batches.isEmpty()?"Kho cấp chưa có hóa chất hoặc vật tư còn hạn.":"Nhập số lượng yêu cầu cho vật tư cần bù.");
            loadParData(token,context);
        },error->{if(active()&&token==generation)message.setText("Không tải được tồn kho cấp. Chọn lại kho để thử lại.");});
    }

    private void filter(LoaiVatTuNhapBu category) {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        sorter.setRowFilter(category == null ? null : new RowFilter<DefaultTableModel, Integer>() {
            @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> row) {
                return batches.get(row.getIdentifier()).replenishmentCategory() == category;
            }
        });
        suggest.setEnabled(!saving && !parByItem.isEmpty() && table.getRowCount() > 0);
    }

    private void updateRequestCount() {
        int count = 0;
        for (int row = 0; row < model.getRowCount(); row++) {
            try {
                if (decimal(model.getValueAt(row, 7)).signum() > 0) count++;
            } catch (NumberFormatException ignored) {
                // Invalid quantities are reported when the request is submitted.
            }
        }
        save.setText(count == 0 ? "Lưu yêu cầu" : "Lưu yêu cầu (" + count + ")");
    }
    // Gửi
    private void submit(){
        if(!active()||saving)return;
        if(table.isEditing()&&!table.getCellEditor().stopCellEditing())return;
        Map<Integer,BigDecimal> requestedByItem=new LinkedHashMap<>();
        Map<Integer,BigDecimal> availableByItem=new LinkedHashMap<>();
        try{for(int r=0;r<model.getRowCount();r++){
            BigDecimal quantity=new BigDecimal(String.valueOf(model.getValueAt(r,7)).trim().replace(',','.'));
            if(quantity.signum()<0||quantity.scale()>4||quantity.compareTo(batches.get(r).quantity())>0)throw new IllegalArgumentException();
            int itemId=batches.get(r).itemId();
            if(quantity.signum()>0)requestedByItem.merge(itemId,quantity,BigDecimal::add);
            availableByItem.merge(itemId,batches.get(r).quantity(),BigDecimal::add);
        }}catch(IllegalArgumentException ex){message.setText("Số lượng phải từ 0 đến tồn kho cấp, tối đa 4 số lẻ.");return;}
        if(requestedByItem.isEmpty()){message.setText("Nhập số lượng cần bù cho ít nhất một vật tư.");return;}
        if(requestedByItem.entrySet().stream().anyMatch(e->e.getValue().compareTo(availableByItem.getOrDefault(e.getKey(),BigDecimal.ZERO))>0)){
            message.setText("Tổng số lượng một vật tư không được vượt tồn khả dụng kho cấp.");return;
        }
        List<DongYeuCau> lines = DeXuatNhapBuTuTruc.allocate(requestedByItem, demandByItem);
        if(note.getText().length()>400){message.setText("Ghi chú tối đa 400 ký tự.");return;}
        var warehouse=(Kho)source.getSelectedItem();if(warehouse==null)return;
        var request=new YeuCau(cabinet.id(),warehouse.id(),note.getText().trim(),lines,KhamBenhPhienNguCanh.current(),operationKey);
        saving=true;save.setEnabled(false);source.setEnabled(false);note.setEnabled(false);table.setEnabled(false);
        close.setEnabled(false); configurePar.setEnabled(false); suggest.setEnabled(false);
        message.setText("Đang lưu yêu cầu…");
        TuTrucVatTuDesktop.async(()->data.requestReplenishment(request),result->{if(!active())return;
            if(result.isSuccess()){saved.run();return;}
            unlock();message.setText(result.getError().map(e->e.message()).orElse("Không lưu được yêu cầu."));
        },error->{if(active()){unlock();message.setText("Chưa xác nhận được kết quả lưu. Kiểm tra lại danh sách phiếu trước khi lập tiếp.");}});
    }
    private record ParData(List<DinhMucTuTruc> par,List<Lo> stock,List<NhuCauBu> demands){}
    // Tải định mức tủ trực dữ liệu
    private void loadParData(int token,vn.clinicmanagement.application.authorization.PhanQuyenNguCanh context){
        TuTrucVatTuDesktop.async(()->new ParData(data.getPar(context,cabinet.id()),data.getStock(context,cabinet.id()),data.getAvailableDemand(context,cabinet.id())),result->{
            if(!active()||token!=generation)return;
            Map<Integer,DinhMucTuTruc> pars=new HashMap<>();result.par().forEach(p->pars.put(p.itemId(),p));parByItem=Map.copyOf(pars);
            Map<Integer,List<NhuCauBu>> demands=new HashMap<>();result.demands().forEach(d->demands.computeIfAbsent(d.itemId(),ignored->new ArrayList<>()).add(d));demandByItem=Map.copyOf(demands);
            for(int row=0;row<batches.size();row++){BigDecimal available=demandByItem.getOrDefault(batches.get(row).itemId(),List.of()).stream().map(NhuCauBu::quantityAvailable).reduce(BigDecimal.ZERO,BigDecimal::add);model.setValueAt(available,row,6);}
            Map<Integer,BigDecimal> totals=new HashMap<>();for(var lot:result.stock())if(lot.expiry()!=null&&!lot.expiry().isBefore(LocalDate.now()))totals.merge(lot.itemId(),lot.quantity(),BigDecimal::add);
            cabinetStockByItem=Map.copyOf(totals);suggest.setEnabled(!saving && !parByItem.isEmpty() && table.getRowCount() > 0);
        },error->{if(active()&&token==generation){parByItem=Map.of();cabinetStockByItem=Map.of();suggest.setEnabled(false);}});
    }
    // Áp dụng suggestions
    private void applySuggestions(){
        if(!active()||saving||table.getRowCount()==0)return;
        var quantities = DeXuatNhapBuTuTruc.suggest(parByItem, cabinetStockByItem, batches);
        for (int row = 0; row < table.getRowCount(); row++) {
            int modelRow = table.convertRowIndexToModel(row);
            model.setValueAt(quantities.get(modelRow), modelRow, 7);
        }
        message.setText("Đã điền lượng gợi ý theo target và tồn tủ khả dụng; kiểm tra lại trước khi lưu.");
    }
    // Sửa định mức tủ trực
    private void editPar(){
        if(!active())return;var context=KhamBenhPhienNguCanh.current();if(context==null)return;
        configurePar.setEnabled(false);message.setText("Đang tải danh mục vật tư…");
        TuTrucVatTuDesktop.async(()->data.getActiveItems(context),items->{
            if(!active())return;configurePar.setEnabled(!saving);
            if (!saving) {
                message.setText("Cấu hình cơ số tủ trực.");
                showParEditor(items.stream().filter(i -> i.replenishmentCategory() != null).toList(),context);
            }
        },error->{if(active()){configurePar.setEnabled(true);message.setText("Không tải được danh mục vật tư.");}});
    }
    // Hiển thị định mức tủ trực bộ sửa ô
    private void showParEditor(List<Lo> items,vn.clinicmanagement.application.authorization.PhanQuyenNguCanh context){
        if(items.isEmpty()){message.setText("Chưa có vật tư hoạt động trong danh mục.");return;}
        DefaultTableModel parModel=new DefaultTableModel(new String[]{"Mã vật tư","Tên vật tư","Đơn vị","Min","Target","Max"},0){
            @Override public boolean isCellEditable(int row,int column){return column>=3;}
        };
        for(var item:items){var p=parByItem.get(item.itemId());parModel.addRow(new Object[]{item.code(),item.name(),item.unit(),p==null?BigDecimal.ZERO:p.minimum(),p==null?BigDecimal.ZERO:p.target(),p==null?BigDecimal.ZERO:p.maximum()});}
        JTable parTable=new JTable(parModel);parTable.setRowHeight(23);parTable.setAutoCreateRowSorter(false);
        JPanel panel=new JPanel(new BorderLayout(0,6));panel.add(new JLabel("Cấu hình cơ số cho tủ trực đang chọn. Min ≤ target ≤ max."),BorderLayout.NORTH);panel.add(new JScrollPane(parTable));
        int result=JOptionPane.showConfirmDialog(this,panel,"Cơ số tủ trực",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
        if(result!=JOptionPane.OK_OPTION)return;if(parTable.isEditing()&&!parTable.getCellEditor().stopCellEditing())return;
        List<LuuDinhMuc> commands=new ArrayList<>();
        try{for(int row=0;row<items.size();row++){
            int itemId=items.get(row).itemId();DinhMucTuTruc existing=parByItem.get(itemId);
            BigDecimal min=decimal(parModel.getValueAt(row,3)),target=decimal(parModel.getValueAt(row,4)),max=decimal(parModel.getValueAt(row,5));
            commands.add(new LuuDinhMuc(context,cabinet.id(),itemId,min,target,max,existing==null?0:existing.version()));
        }}catch(NumberFormatException ex){message.setText("Cơ số phải là số hợp lệ, tối đa 4 số lẻ.");return;}
        configurePar.setEnabled(false);suggest.setEnabled(false);message.setText("Đang lưu cơ số…");
        TuTrucVatTuDesktop.async(()->{List<vn.clinicmanagement.application.common.KetQua<DinhMucTuTruc>> saved=new ArrayList<>();for(var command:commands)saved.add(data.savePar(command));return saved;},saved->{
            if(!active())return;configurePar.setEnabled(true);boolean ok=saved.stream().allMatch(v->v!=null&&v.isSuccess());
            if(ok){message.setText("Đã lưu cơ số.");loadParData(generation,context);}else{message.setText("Một số cơ số chưa lưu được. Kiểm tra quyền và tải lại trước khi sửa tiếp.");loadParData(generation,context);}
        },error->{if(active()){configurePar.setEnabled(true);message.setText("Không xác nhận được kết quả lưu cơ số. Tải lại trước khi thử lại.");}});
    }
    // Xử lý decimal
    private static BigDecimal decimal(Object value){BigDecimal d=new BigDecimal(Objects.toString(value,"").trim().replace(',','.'));if(d.signum()<0||d.scale()>4||d.precision()>18)throw new NumberFormatException();return d;}
    // Mở khóa
    private void unlock(){
        saving=false;save.setEnabled(true);source.setEnabled(true);note.setEnabled(true);table.setEnabled(true);
        close.setEnabled(true);configurePar.setEnabled(true);
        suggest.setEnabled(!parByItem.isEmpty() && table.getRowCount() > 0);
    }
}
