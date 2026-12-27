package vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.BaoCaoKetQua;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonPrintData;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonPrintRow;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Dựng các trang in chi tiết, dùng chung khung xem trước của báo cáo kho thuốc. */
public final class BaoCaoKhoThuocTrangIn {
    private static final int RONG = 1004, CAO_BANG = 400;
    private static final Font CHU = new Font("Times New Roman", Font.PLAIN, 11);
    private BaoCaoKhoThuocTrangIn() {}

    public static BaoCaoKetQua xuatNhapTon(XuatNhapTonPrintData data) {
        boolean grouped=data.cacDong().stream().anyMatch(r -> r.tenNhom()!=null && !r.tenNhom().isBlank());
        List<String> cols=new ArrayList<>();
        if(grouped) cols.add("Nhóm");
        cols.addAll(List.of("Mã hàng","Tên thuốc / Vật tư","ĐVT","Hạn dùng","Tồn đầu SL","Tồn đầu TT",
                "Nhập SL","Nhập TT","Xuất SL","Xuất TT","Tồn cuối SL","Tồn cuối TT"));
        List<List<Object>> rows=new ArrayList<>();
        for(var r:data.cacDong()) {
            List<Object> row=new ArrayList<>();
            if(grouped) row.add(r.tenNhom());
            row.addAll(List.of(r.maMatHang(),r.tenMatHang(),r.donVi(),r.ngayHetHan(),r.soLuongTonDauKy(),r.giaTriTonDauKy(),
                    r.soLuongNhap(),r.giaTriNhap(),r.soLuongXuat(),r.giaTriXuat(),r.soLuongTonCuoiKy(),r.giaTriTonCuoiKy()));
            rows.add(row);
        }
        String total="Tổng giá trị · Đầu kỳ "+tien(data.cacDong().stream().map(XuatNhapTonPrintRow::giaTriTonDauKy).reduce(BigDecimal.ZERO,BigDecimal::add))
                +" · Nhập "+tien(data.cacDong().stream().map(XuatNhapTonPrintRow::giaTriNhap).reduce(BigDecimal.ZERO,BigDecimal::add))
                +" · Xuất "+tien(data.cacDong().stream().map(XuatNhapTonPrintRow::giaTriXuat).reduce(BigDecimal.ZERO,BigDecimal::add))
                +" · Cuối kỳ "+tien(data.cacDong().stream().map(XuatNhapTonPrintRow::giaTriTonCuoiKy).reduce(BigDecimal.ZERO,BigDecimal::add));
        return new BaoCaoKetQua("Báo cáo xuất nhập tồn thuốc — "+data.tenKho(),cols,rows,total);
    }

    private static String tien(BigDecimal n) { return new java.text.DecimalFormat("#,##0.##").format(n)+"đ"; }

    public static DefaultTableModel moHinh(BaoCaoKetQua data) {
        var model = new DefaultTableModel(data.cacCot().toArray(),0) {
            @Override public boolean isCellEditable(int row,int col) { return false; }
        };
        for (var row : data.cacDong()) model.addRow(row.toArray());
        return model;
    }

    public static List<JPanel> cacTrang(BaoCaoKetQua data, LocalDateTime tu, LocalDateTime den) {
        List<JPanel> pages = new ArrayList<>();
        List<String> cotIn=new ArrayList<>(List.of("STT"));cotIn.addAll(data.cacCot());
        List<List<Object>> dongIn=new ArrayList<>();
        for(int i=0;i<data.cacDong().size();i++) {
            List<Object> row=new ArrayList<>(List.of(i+1));row.addAll(data.cacDong().get(i));dongIn.add(row);
        }
        JTable source = bang(cotIn,dongIn);
        List<Integer> heights = new ArrayList<>();
        for (int r=0;r<source.getRowCount();r++) {
            int height = 24;
            for (int c=0;c<source.getColumnCount();c++) {
                var cell = (JTextArea)source.prepareRenderer(source.getCellRenderer(r,c),r,c);
                cell.setSize(source.getColumnModel().getColumn(c).getWidth(), Short.MAX_VALUE);
                height=Math.max(height,cell.getPreferredSize().height);
            }
            heights.add(height);
        }
        int start=0;
        do {
            int end=start, used=0;
            while (end<heights.size() && (end==start || used+heights.get(end)<=CAO_BANG)) used+=heights.get(end++);
            var table=bang(cotIn,dongIn.subList(start,end));
            for (int row=start;row<end;row++) table.setRowHeight(row-start,heights.get(row));
            table.setPreferredScrollableViewportSize(new Dimension(RONG,used));
            pages.add(trang(data,table,tu,den,pages.size()+1,end==heights.size()));
            start=end;
        } while (start<heights.size());
        return pages;
    }

    private static JTable bang(List<String> cols,List<List<Object>> rows) {
        var model = new DefaultTableModel(cols.toArray(),0) {
            @Override public boolean isCellEditable(int row,int col) { return false; }
        };
        rows.forEach(row->model.addRow(row.toArray()));
        var table=new JTable(model);
        table.setFont(CHU); table.setRowHeight(24); table.setGridColor(new Color(155,155,155));
        table.setIntercellSpacing(new Dimension(1,1));
        table.setDefaultRenderer(Object.class,new OIn());
        table.getTableHeader().setFont(CHU.deriveFont(Font.BOLD));
        table.getTableHeader().setBackground(new Color(238,241,247));
        table.getTableHeader().setPreferredSize(new Dimension(RONG,38));
        table.getTableHeader().setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col) {
                var label=(JLabel)super.getTableCellRendererComponent(t,v,selected,focus,row,col);
                String text=java.util.Objects.toString(v,"").replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
                label.setText("<html><center>"+text.replace(" SL","<br>SL").replace(" TT","<br>TT")+"</center></html>");
                label.setHorizontalAlignment(SwingConstants.CENTER);label.setFont(CHU.deriveFont(Font.BOLD));
                label.setBackground(new Color(238,241,247));label.setBorder(BorderFactory.createLineBorder(new Color(155,155,155)));
                return label;
            }
        });
        for(int c=0;c<cols.size();c++) {
            String name=cols.get(c);
            int width=name.equals("STT")?30:name.contains("Tên")?185:name.endsWith(" SL")?48:name.endsWith(" TT")?85:name.equals("ĐVT")?38
                    :name.equals("Ngày")?110:name.equals("Kho")||name.equals("Nhà cung cấp")?110:85;
            table.getColumnModel().getColumn(c).setPreferredWidth(width);
            if(name.equals("STT")) { table.getColumnModel().getColumn(c).setMinWidth(28);table.getColumnModel().getColumn(c).setMaxWidth(32); }
        }
        table.setSize(RONG,Math.max(24,rows.size()*24)); table.doLayout();
        return table;
    }

    private static JPanel trang(BaoCaoKetQua data,JTable table,LocalDateTime tu,LocalDateTime den,int page,boolean last) {
        var sheet=new JPanel(new BorderLayout(0,12));
        sheet.setBackground(Color.WHITE);
        sheet.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Color.GRAY),new EmptyBorder(22,26,22,26)));
        sheet.setPreferredSize(new Dimension(1060,720));
        var head=new JPanel(new GridLayout(0,1,0,5)); head.setOpaque(false);
        var title=new JLabel(data.tieuDe().toUpperCase(Locale.ROOT),SwingConstants.CENTER);
        title.setFont(CHU.deriveFont(Font.BOLD,17f)); head.add(title);
        String range=data.tieuDe().contains("Cận Hạn") ? "Tồn hiện tại · Hết hạn hoặc cận hạn trong 30 ngày tới"
                : "Từ "+tu.format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"))+" đến "+den.minusMinutes(1).format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"));
        var date=new JLabel(range,SwingConstants.CENTER);date.setFont(CHU.deriveFont(12f));head.add(date);
        sheet.add(head,BorderLayout.NORTH);
        var body=new JPanel(new BorderLayout());body.setOpaque(false);
        var tablePanel=new JPanel(new BorderLayout());tablePanel.setOpaque(false);
        tablePanel.add(table.getTableHeader(),BorderLayout.NORTH);tablePanel.add(table,BorderLayout.CENTER);
        body.add(tablePanel,BorderLayout.NORTH);
        if (table.getRowCount()==0) body.add(new JLabel("Không có dữ liệu trong phạm vi đã chọn.",SwingConstants.CENTER),BorderLayout.CENTER);
        sheet.add(body,BorderLayout.CENTER);
        var footer=new JPanel(new BorderLayout(0,6));footer.setOpaque(false);
        if(last) {
            var summary=new JTextArea(data.tomTatDangChu());summary.setFont(CHU.deriveFont(Font.BOLD));
            summary.setLineWrap(true);summary.setWrapStyleWord(true);summary.setEditable(false);summary.setOpaque(false);
            footer.add(summary,BorderLayout.NORTH);
            footer.add(chuKy(),BorderLayout.CENTER);
        }
        var number=new JLabel("Trang "+page,SwingConstants.RIGHT);number.setFont(CHU);footer.add(number,BorderLayout.SOUTH);
        sheet.add(footer,BorderLayout.SOUTH);
        return sheet;
    }

    private static JPanel chuKy() {
        var panel=new JPanel(new GridLayout(1,3,24,0));panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(RONG,76));
        for(String role:List.of("Người lập","Trưởng khoa Dược","Thủ trưởng đơn vị")) {
            var col=new JPanel();col.setLayout(new BoxLayout(col,BoxLayout.Y_AXIS));col.setOpaque(false);
            var title=new JLabel(role);title.setFont(CHU.deriveFont(Font.BOLD,12f));title.setAlignmentX(Component.CENTER_ALIGNMENT);
            var hint=new JLabel("(Ký, ghi rõ họ tên)");hint.setFont(CHU);hint.setAlignmentX(Component.CENTER_ALIGNMENT);
            col.add(title);col.add(Box.createVerticalStrut(4));col.add(hint);col.add(Box.createVerticalStrut(35));
            panel.add(col);
        }
        return panel;
    }

    private static final class OIn extends JTextArea implements TableCellRenderer {
        OIn(){setLineWrap(true);setWrapStyleWord(true);setFont(CHU);setBorder(new EmptyBorder(4,4,4,4));}
        @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int col){
            setText(value instanceof BigDecimal n?new java.text.DecimalFormat("#,##0.####").format(n):java.util.Objects.toString(value,""));
            setBackground(Color.WHITE);setForeground(Color.BLACK);return this;
        }
    }
}
