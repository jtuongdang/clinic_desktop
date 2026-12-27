package vn.clinicmanagement.desktop.modules.cabinet.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.function.Consumer;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

/** Thanh công cụ chuẩn 62px đồng bộ với các phân hệ chính. */
public final class TuTrucThanhCongCu extends JPanel {
    public final JButton btnTuTrucChinhTrinhDon = tool("Menu", NhaThuocBieuTuong.createMenuIcon(), 58);
    public final JButton btnTuTrucChinhBaoCao = tool("Báo Cáo", printer(), 72);
    public final JButton btnTuTrucChinhDanhSach = tool("Danh Sách", NhaThuocBieuTuong.createListIcon(), 82);
    public final JButton btnTuTrucChinhTaoPhieu = tool("Tạo Phiếu", NhaThuocBieuTuong.createPlusIcon(), 86);
    public final JTextField txtTuTrucChinhMa = new JTextField();
    public final JSpinner spnTuTrucChinhTuNgay = date(false), spnTuTrucChinhDenVien2 = date(true);
    public final JButton btnTuTrucChinhTimKiem = new JButton("Tìm Kiếm", scaled(NhaThuocBieuTuong.createSearchIcon(), 24));
    private Consumer<String> taoPhieuBoLangNghe;
    private final TuTrucTaoPhieuMenu cmpTuTrucChinhTaoPhieu = new TuTrucTaoPhieuMenu(type -> {
        if (taoPhieuBoLangNghe != null) taoPhieuBoLangNghe.accept(type);
    });

    public TuTrucThanhCongCu() {
        super(new BorderLayout());
        setName("tuTrucToolbar");
        setPreferredSize(new Dimension(1000, 62));
        setBackground(new Color(247,247,249));
        setBorder(BorderFactory.createMatteBorder(0,0,1,0,new Color(150,150,150)));
        JPanel pnlTuTrucChinhTrai = new JPanel(new FlowLayout(FlowLayout.LEFT,0,0)); pnlTuTrucChinhTrai.setOpaque(false);
        pnlTuTrucChinhTrai.add(btnTuTrucChinhTrinhDon); pnlTuTrucChinhTrai.add(btnTuTrucChinhBaoCao); pnlTuTrucChinhTrai.add(separator()); pnlTuTrucChinhTrai.add(btnTuTrucChinhDanhSach); pnlTuTrucChinhTrai.add(separator()); pnlTuTrucChinhTrai.add(btnTuTrucChinhTaoPhieu);
        JLabel lblTuTrucChinhMaPhieu = new JLabel("Mã phiếu:"); lblTuTrucChinhMaPhieu.setFont(UngDungPhongChu.TU_TRUC);
        lblTuTrucChinhMaPhieu.setBorder(new EmptyBorder(0,8,0,6)); pnlTuTrucChinhTrai.add(lblTuTrucChinhMaPhieu);
        txtTuTrucChinhMa.setName("tuTrucMaPhieu"); txtTuTrucChinhMa.setFont(UngDungPhongChu.TU_TRUC);
        txtTuTrucChinhMa.setPreferredSize(new Dimension(150,26)); pnlTuTrucChinhTrai.add(txtTuTrucChinhMa);
        add(pnlTuTrucChinhTrai,BorderLayout.WEST);
        JPanel pnlTuTrucChinhPhai = new JPanel(new BorderLayout(10,0)); pnlTuTrucChinhPhai.setOpaque(false);
        pnlTuTrucChinhPhai.setBorder(new EmptyBorder(4,6,4,10));
        JPanel pnlTuTrucChinhNgay = new JPanel(new BorderLayout(8,0)); pnlTuTrucChinhNgay.setOpaque(false);
        JPanel pnlTuTrucChinhKhung2 = new JPanel(new GridLayout(2,1,0,4)); pnlTuTrucChinhKhung2.setOpaque(false);
        JPanel pnlTuTrucChinhGiaTri = new JPanel(new GridLayout(2,1,0,4)); pnlTuTrucChinhGiaTri.setOpaque(false);
        for (String tieuDe:new String[]{"Từ ngày", "Đến ngày"}) {
            JLabel lblTuTrucChinhNgay=new JLabel(tieuDe); lblTuTrucChinhNgay.setFont(UngDungPhongChu.TU_TRUC); pnlTuTrucChinhKhung2.add(lblTuTrucChinhNgay);
            pnlTuTrucChinhGiaTri.add(tieuDe.equals("Từ ngày")?spnTuTrucChinhTuNgay:spnTuTrucChinhDenVien2);
        }
        pnlTuTrucChinhNgay.add(pnlTuTrucChinhKhung2,BorderLayout.WEST);pnlTuTrucChinhNgay.add(pnlTuTrucChinhGiaTri,BorderLayout.CENTER);
        pnlTuTrucChinhPhai.add(pnlTuTrucChinhNgay,BorderLayout.CENTER);
        btnTuTrucChinhTimKiem.setName("tuTrucTimKiem"); btnTuTrucChinhTimKiem.setFont(UngDungPhongChu.TU_TRUC_DAM);
        btnTuTrucChinhTimKiem.setContentAreaFilled(false); btnTuTrucChinhTimKiem.setBorder(new EmptyBorder(0,4,0,4));
        btnTuTrucChinhTimKiem.setFocusPainted(false);btnTuTrucChinhTimKiem.setPreferredSize(new Dimension(112,52)); pnlTuTrucChinhPhai.add(btnTuTrucChinhTimKiem,BorderLayout.EAST); add(pnlTuTrucChinhPhai,BorderLayout.EAST);

        btnTuTrucChinhTaoPhieu.setName("tuTrucTaoPhieu");
        btnTuTrucChinhTaoPhieu.getAccessibleContext().setAccessibleName("Tạo Phiếu");
        cmpTuTrucChinhTaoPhieu.addPopupMenuListener(new PopupMenuListener() {
            // Hiển thị menu bật lên menu will become hiển thị
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) { highlightCreate(true); }
            // Hiển thị menu bật lên menu will become invisible
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) { highlightCreate(false); }
            // Hiển thị menu bật lên menu canceled
            public void popupMenuCanceled(PopupMenuEvent e) { highlightCreate(false); }
        });
        btnTuTrucChinhTaoPhieu.addActionListener(e -> {
            if (cmpTuTrucChinhTaoPhieu.isVisible()) cmpTuTrucChinhTaoPhieu.setVisible(false);
            else if (btnTuTrucChinhTaoPhieu.isShowing()) cmpTuTrucChinhTaoPhieu.show(btnTuTrucChinhTaoPhieu, -12, btnTuTrucChinhTaoPhieu.getHeight());
        });
        btnTuTrucChinhTaoPhieu.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("DOWN"), "openCreateMenu");
        btnTuTrucChinhTaoPhieu.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("F4"), "openCreateMenu");
        btnTuTrucChinhTaoPhieu.getActionMap().put("openCreateMenu", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(java.awt.event.ActionEvent e) { btnTuTrucChinhTaoPhieu.doClick(); }
        });
    }

    // Lấy tạo phiếu menu
    public TuTrucTaoPhieuMenu getCreateTicketMenu() { return cmpTuTrucChinhTaoPhieu; }
    // Gán khi tạo phiếu bộ lắng nghe sự kiện
    public void setOnCreateTicketListener(Consumer<String> listener) { taoPhieuBoLangNghe = listener; }
    // Đánh dấu nổi bật tạo
    private void highlightCreate(boolean open) {
        btnTuTrucChinhTaoPhieu.putClientProperty("tuTrucMenuMo", open);
        btnTuTrucChinhTaoPhieu.getAccessibleContext().setAccessibleDescription(open ? "Menu tạo phiếu đang mở" : "Mở menu tạo phiếu");
        btnTuTrucChinhTaoPhieu.repaint();
    }

    // Xử lý khoảng thời gian
    public LocalDateTime[] range() {
        try {
            spnTuTrucChinhTuNgay.commitEdit(); spnTuTrucChinhDenVien2.commitEdit();
            LocalDateTime f=LocalDateTime.ofInstant(((java.util.Date)spnTuTrucChinhTuNgay.getValue()).toInstant(),ZoneId.systemDefault());
            LocalDateTime t=LocalDateTime.ofInstant(((java.util.Date)spnTuTrucChinhDenVien2.getValue()).toInstant(),ZoneId.systemDefault());
            if (f.isAfter(t)) throw new IllegalArgumentException();
            return new LocalDateTime[]{f,t.plusMinutes(1)};
        } catch (java.text.ParseException|IllegalArgumentException ex) {
            throw new IllegalArgumentException("Kiểm tra từ ngày và đến ngày (HH:mm dd/MM/yyyy).");
        }
    }

    // Xử lý ngày
    private static JSpinner date(boolean end) {
        var giaTri=LocalDate.now().atTime(end?LocalTime.of(23,59):LocalTime.MIDNIGHT);
        JSpinner spnTuTrucChinhBoChonSo=new JSpinner(new SpinnerDateModel(java.sql.Timestamp.valueOf(giaTri),null,null,java.util.Calendar.DAY_OF_MONTH));
        var spnTuTrucChinhBoChinhSua=new JSpinner.DateEditor(spnTuTrucChinhBoChonSo,"HH:mm dd/MM/yyyy");
        spnTuTrucChinhBoChinhSua.getFormat().setLenient(false); spnTuTrucChinhBoChonSo.setEditor(spnTuTrucChinhBoChinhSua);
        spnTuTrucChinhBoChinhSua.getTextField().setFont(UngDungPhongChu.TU_TRUC); spnTuTrucChinhBoChonSo.setPreferredSize(new Dimension(148,24));
        return spnTuTrucChinhBoChonSo;
    }
    // Xử lý separator
    private static JComponent separator() {
        JPanel pnlTuTrucChinhKhung=new JPanel(); pnlTuTrucChinhKhung.setOpaque(false); pnlTuTrucChinhKhung.setPreferredSize(new Dimension(1,50));
        pnlTuTrucChinhKhung.setBorder(BorderFactory.createMatteBorder(0,0,0,1,new Color(165,165,165))); return pnlTuTrucChinhKhung;
    }
    // Xử lý tool
    private static JButton tool(String title,Icon icon,int width) {
        JButton btnTuTrucChinhTuTrucTrinhDonMo=new JButton(title,scaled(icon,24)) {
            @Override protected void paintComponent(Graphics g){
                if(Boolean.TRUE.equals(getClientProperty("tuTrucMenuMo"))){
                    Graphics2D banSao=(Graphics2D)g.create();
                    banSao.setPaint(new GradientPaint(0,0,new Color(225,241,255),0,getHeight(),new Color(170,208,240)));
                    banSao.fillRect(1,1,getWidth()-2,getHeight()-2);banSao.setColor(new Color(83,137,182));
                    banSao.drawRect(1,1,getWidth()-3,getHeight()-3);banSao.setColor(new Color(65,90,110));
                    banSao.setStroke(new BasicStroke(1,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER,1,new float[]{1,2},0));
                    banSao.drawRect(3,3,getWidth()-7,getHeight()-7);banSao.dispose();
                }
                super.paintComponent(g);if(!title.equals("Menu")){
                g.setColor(new Color(40,40,40));int x=getWidth()-10,y=25;
                g.fillPolygon(new int[]{x,x+6,x+3},new int[]{y,y,y+3},3);
            }}
        }; btnTuTrucChinhTuTrucTrinhDonMo.setFont(UngDungPhongChu.TU_TRUC);
        btnTuTrucChinhTuTrucTrinhDonMo.setHorizontalTextPosition(SwingConstants.CENTER); btnTuTrucChinhTuTrucTrinhDonMo.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnTuTrucChinhTuTrucTrinhDonMo.setPreferredSize(new Dimension(width,60)); btnTuTrucChinhTuTrucTrinhDonMo.setFocusPainted(false);
        btnTuTrucChinhTuTrucTrinhDonMo.setContentAreaFilled(false); btnTuTrucChinhTuTrucTrinhDonMo.setBorder(new EmptyBorder(3,2,3,2));
        btnTuTrucChinhTuTrucTrinhDonMo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); return btnTuTrucChinhTuTrucTrinhDonMo;
    }
    // Xử lý scaled
    public static Icon scaled(Icon icon,int size) {
        return new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth(){return size;} public int getIconHeight(){return size;}
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c,Graphics g,int x,int y){
                Graphics2D banSao=(Graphics2D)g.create(); banSao.translate(x,y);
                banSao.scale((double)size/icon.getIconWidth(),(double)size/icon.getIconHeight());
                icon.paintIcon(c,banSao,0,0); banSao.dispose();
            }
        };
    }
    // Xử lý bộ in
    private static Icon printer() {
        return new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth(){return 32;} public int getIconHeight(){return 32;}
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c,Graphics original,int x,int y){
            Graphics2D g=(Graphics2D)original.create();g.translate(x,y);
            g.setColor(new Color(135,145,150));g.fillRoundRect(2,11,28,15,3,3);
            g.setColor(Color.WHITE);g.fillRect(9,1,14,13);g.fillRect(9,20,14,11);
            g.setColor(new Color(75,105,125));g.drawRect(9,1,14,13);g.drawRect(9,20,14,11);
            g.drawLine(12,24,20,24);g.drawLine(12,27,20,27);g.setColor(new Color(30,135,210));g.fillRect(24,15,3,2);
            g.dispose();
            }
        };
    }
}
