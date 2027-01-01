import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import javax.swing.tree.TreePath;

/**
 * Lái ứng dụng máy tính trên database demo: nhận lệnh, thao tác trong chính tiến trình và tự vẽ cửa sổ ra ảnh.
 * Không quay màn hình thật, không đụng chuột của người dùng.
 * Chạy: java May <thư mục làm việc>. Lệnh đọc từ <thư mục>/lenh.txt, mỗi dòng một lệnh (xem canh/*.txt).
 */
public class May {
    static final int RONG = 1600, CAO = 900;
    static Path lam, anhDir, canhDir;
    static JFrame chinh;
    static String canh = null;
    static int cau = 0, soAnh = 0;
    static final List<String> buoc = new ArrayList<>();
    static final Map<Window, Point> viTri = new HashMap<>();
    static StringBuilder ra = new StringBuilder();

    public static void main(String[] a) throws Exception {
        lam = Path.of(a[0]); anhDir = lam.resolve("anh"); canhDir = lam.resolve("canh");
        Files.createDirectories(anhDir); Files.createDirectories(canhDir);
        Files.deleteIfExists(lam.resolve("lenh.txt"));
        ToolTipManager.sharedInstance().setEnabled(false);
        vn.clinicmanagement.desktop.Main.main(new String[0]);
        for (int i = 0; i < 200 && tat(JPasswordField.class).isEmpty(); i++) Thread.sleep(250);
        SwingUtilities.invokeAndWait(() -> ToolTipManager.sharedInstance().setEnabled(false));
        Files.writeString(lam.resolve("xong"), "sẵn sàng; màn hình " + Toolkit.getDefaultToolkit().getScreenSize());
        while (true) {
            Path f = lam.resolve("lenh.txt");
            if (!Files.exists(f)) { Thread.sleep(100); continue; }
            List<String> dong = Files.readAllLines(f, StandardCharsets.UTF_8); Files.delete(f);
            ra = new StringBuilder();
            for (String d : dong) {
                d = d.strip();
                if (d.isEmpty() || d.startsWith("#")) continue;
                if (d.equals("thoat")) { Files.writeString(lam.resolve("xong"), ra + "đã thoát\n"); System.exit(0); }
                try { lenh(d); }
                catch (Throwable e) { ra.append("LỖI «").append(d).append("»: ").append(e.getMessage() == null ? e : e.getMessage()).append('\n'); break; }
            }
            for (Window w : cuaSo()) if (w != chinhCuaSo()) ra.append("cửa sổ mở: ").append(w.getClass().getSimpleName()).append(' ').append(tieuDe(w)).append(' ').append(w.getSize().width).append('x').append(w.getSize().height).append('\n');
            Files.writeString(lam.resolve("xong"), ra.toString());
        }
    }

    /** Vẽ trước mọi chữ cái bằng đúng phông của ứng dụng, để không chữ nào bị rỗng trong ảnh chụp. */
    static void nongChu() throws Exception {
        var sb = new StringBuilder();
        for (char c = 33; c < 127; c++) sb.append(c);
        sb.append("ÀÁẢÃẠĂẰẮẲẴẶÂẦẤẨẪẬĐÈÉẺẼẸÊỀẾỂỄỆÌÍỈĨỊÒÓỎÕỌÔỒỐỔỖỘƠỜỚỞỠỢÙÚỦŨỤƯỪỨỬỮỰỲÝỶỸỴ");
        String chu = sb + sb.toString().toLowerCase(Locale.ROOT);
        var phong = new LinkedHashSet<Font>();
        for (var f : Class.forName("vn.clinicmanagement.desktop.core.config.UngDungPhongChu").getFields()) if (f.getType() == Font.class) phong.add((Font) f.get(null));
        phong.add(UIManager.getFont("Label.font")); phong.add(UIManager.getFont("Table.font"));
        SwingUtilities.invokeAndWait(() -> {
            var im = new BufferedImage(1200, 120, BufferedImage.TYPE_INT_RGB);
            for (Font f : phong) for (float co : new float[]{f.getSize2D(), 11, 12, 13, 14}) {
                var g = im.createGraphics(); g.scale(2, 2);
                for (int i = 0; i < chu.length(); i += 40) { var l = new JLabel(chu.substring(i, Math.min(chu.length(), i + 40))); l.setFont(f.deriveFont(co)); l.setSize(600, 30); l.paint(g); }
                g.dispose();
            }
        });
    }

    // ───── lệnh ─────
    static void lenh(String d) throws Exception {
        boolean am = false;
        if (d.startsWith("am ")) { am = true; d = d.substring(3).strip(); }
        int sp = d.indexOf(' ');
        String l = sp < 0 ? d : d.substring(0, sp), con = sp < 0 ? "" : d.substring(sp + 1).strip();
        String[] p = con.split("\\s*\\|\\s*", 2);
        String muc = p[0], them = p.length > 1 ? ("$MK".equals(p[1]) ? System.getenv("DEMO_MAT_KHAU") : p[1]) : null;   // $MK: mật khẩu demo, không ghi vào tệp lệnh
        boolean ghi = !am && canh != null;
        switch (l) {
            case "canh" -> { canh = con; cau = 0; soAnh = 0; buoc.clear(); buoc("view", null, false, null, null); }
            case "cau" -> cau = Integer.parseInt(con);
            case "het" -> { Files.writeString(canhDir.resolve(canh + ".json"), "{\"id\":\"" + canh + "\",\"buoc\":[\n" + String.join(",\n", buoc) + "\n]}\n"); ra.append(canh).append(": ").append(buoc.size()).append(" bước\n"); canh = null; }
            case "cho" -> {
                long ms = Long.parseLong(con);
                Thread.sleep(ms < 5000 && Boolean.getBoolean("demo.nhanh") ? ms / 2 : ms);
                if (ghi && ms >= 1000) buoc("view", null, false, null, null);
            }
            case "cho_den" -> { for (int i = 0; i < 400; i++) { if (timHet(muc).size() > 0) return; Thread.sleep(250); } throw new IllegalStateException("chờ mãi không thấy " + muc); }
            case "bam", "phai", "kep" -> {
                Dich t = tim(muc);
                Rectangle r = t.o;
                if (ghi) truoc = chup();
                bam(t, l);
                Thread.sleep(Boolean.getBoolean("demo.nhanh") ? 450 : 900);
                if (ghi) buoc("click", new Point(r.x + Math.min(r.width / 2, 400), r.y + r.height / 2), true, null, them);
            }
            case "re" -> { Rectangle r = tim(muc).o; if (ghi) buoc("move", new Point(r.x + r.width / 2, r.y + r.height / 2), false, null, null); }
            case "khoanh" -> {
                Rectangle r = muc.startsWith("o=") ? o(muc.substring(2)) : tim(muc).o;
                if (muc.startsWith("nhieu:")) { for (Dich x : timHet(muc.substring(6))) r = r.union(x.o); }
                if (ghi) buoc("mark", null, false, r, them);
            }
            case "go" -> {
                Dich t = tim(muc);
                JTextComponent tc = t.c instanceof JTextComponent x ? x : tat((Container) t.c, JTextComponent.class).get(0);
                Point diem = new Point(t.o.x + Math.min(t.o.width / 2, 110), t.o.y + t.o.height / 2);
                chay(() -> { tc.requestFocusInWindow(); tc.setText(""); });
                if (ghi) { Thread.sleep(150); buoc("click", diem, true, null, null); }
                int n = them.length(), nhip = ghi ? Math.min(6, Math.max(1, n / 2)) : 1;
                for (int i = 1, truoc = 0; i <= nhip; i++) {
                    int den = n * i / nhip; String khuc = them.substring(truoc, den); truoc = den;
                    chay(() -> { try { tc.getDocument().insertString(tc.getDocument().getLength(), khuc, null); } catch (Exception e) { throw new RuntimeException(e); } });
                    Thread.sleep(120);
                    if (ghi) buoc("type", diem, false, null, null);
                }
                Thread.sleep(400);
            }
            case "dat" -> { Dich t = tim(muc); JTextComponent tc = (JTextComponent) t.c; chay(() -> tc.setText(them)); }
            case "chon" -> {
                Dich t = tim(muc);
                JComboBox<?> cb = (JComboBox<?>) t.c;
                int chiSo = -1;
                for (int i = 0; i < cb.getItemCount(); i++) if (gon(nhanCombo(cb, i)).contains(gon(them))) { chiSo = i; break; }
                if (chiSo < 0) { var ds = new ArrayList<String>(); for (int i = 0; i < cb.getItemCount(); i++) ds.add(nhanCombo(cb, i)); throw new IllegalStateException("không có mục " + them + " trong " + ds); }
                Point diem = new Point(t.o.x + t.o.width / 2, t.o.y + t.o.height / 2);
                if (ghi) { truoc = chup(); chay(() -> cb.setPopupVisible(true)); Thread.sleep(500); buoc("click", diem, true, null, null); }
                int so = chiSo;
                sau(() -> { cb.setSelectedIndex(so); cb.setPopupVisible(false); });
                Thread.sleep(900);
                if (ghi) buoc("view", diem, false, null, null);
            }
            case "xem" -> { if (ghi) buoc("view", null, false, null, null); }
            case "phim" -> { phim(muc, them); Thread.sleep(900); if (ghi) buoc("view", null, false, null, null); }
            case "tep" -> {
                JFileChooser fc = tat(JFileChooser.class).get(0);
                File tep = lam.getParent().resolve(con).toFile();
                if (!tep.isFile()) throw new IllegalStateException("Không tìm thấy tệp demo: " + con);
                sau(() -> { fc.setSelectedFile(tep); fc.setSelectedFiles(new File[]{tep}); fc.approveSelection(); });
                Thread.sleep(1500);
            }
            case "dong" -> { List<Window> ds = cuaSo(); Window w = ds.get(ds.size() - 1); if (w != chinhCuaSo()) { sau(w::dispose); Thread.sleep(500); } }
            case "dong_het" -> { for (Window w : cuaSo()) if (w != chinhCuaSo()) sau(w::dispose); chay(() -> MenuSelectionManager.defaultManager().clearSelectedPath()); Thread.sleep(600); }
            case "cuon" -> {
                Dich t = tim(muc);
                JScrollPane s = t.c instanceof JScrollPane x ? x : (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, t.c);
                if (s == null) s = tat((Container) t.c, JScrollPane.class).get(0);
                var thanh = s.getVerticalScrollBar(); int tong = Integer.parseInt(them);
                for (int i = 1, truoc = 0; i <= 4; i++) { int den = tong * i / 4, b = den - truoc; truoc = den; chay(() -> thanh.setValue(thanh.getValue() + b)); Thread.sleep(150); if (ghi) buoc("type", null, false, null, null); }
            }
            case "nong" -> nongChu();
            case "anh" -> ImageIO.write(thuNho(ve()), "png", lam.resolve(con + ".png").toFile());
            case "liet" -> liet(con);
            default -> throw new IllegalStateException("lệnh lạ: " + l);
        }
    }

    static void buoc(String loai, Point cur, boolean tap, Rectangle mark, String nhan) throws Exception {
        // Khung khoanh cũng chụp ảnh mới: màn hình có thể đã đổi sau lần chụp ngay khi bấm.
        String ten = chup();
        String tr = truoc; truoc = null;
        buoc.add("{\"c\":" + cau + ",\"loai\":\"" + loai + "\",\"anh\":" + "\"" + ten + "\"" + ",\"truoc\":" + (tr == null ? "null" : "\"" + tr + "\"")
                + ",\"cur\":" + (cur == null ? "null" : "[" + cur.x + "," + cur.y + "]") + ",\"tap\":" + tap
                + ",\"mark\":" + (mark == null ? "null" : "[" + mark.x + "," + mark.y + "," + mark.width + "," + mark.height + "]")
                + ",\"nhan\":" + (nhan == null ? "null" : "\"" + nhan.replace("\"", "'") + "\"") + "}");
    }

    static String truoc = null;

    static String chup() throws Exception {
        String ten = canh + "_" + String.format("%03d", soAnh++) + ".png";
        ImageIO.write(ve(), "png", anhDir.resolve(ten).toFile());
        return ten;
    }

    // ───── cửa sổ và vẽ ─────
    static Window chinhCuaSo() {
        Window lon = null;
        for (Window w : Window.getWindows()) if (w.isShowing() && w instanceof JFrame && (lon == null || w.getWidth() * w.getHeight() > lon.getWidth() * lon.getHeight())) lon = w;
        if (lon == null) for (Window w : Window.getWindows()) if (w.isShowing()) lon = w;
        if (lon instanceof JFrame f && f != chinh && f.getWidth() > 900) {
            chinh = f;
            JFrame x = f;
            chay(() -> { x.setExtendedState(Frame.NORMAL); x.setLocation(0, 0); x.setSize(RONG, CAO + x.getInsets().top); x.validate(); });
        }
        return lon;
    }

    static List<Window> cuaSo() {
        var ds = new ArrayList<Window>();
        Window c = chinhCuaSo();
        if (c != null) ds.add(c);
        for (Window w : Window.getWindows()) if (w != c && w.isShowing() && w.getWidth() > 2 && w.getHeight() > 2) ds.add(w);
        return ds;
    }

    static String tieuDe(Window w) { return w instanceof Dialog d ? String.valueOf(d.getTitle()) : w instanceof Frame f ? f.getTitle() : ""; }
    static JRootPane goc(Window w) { return ((RootPaneContainer) w).getRootPane(); }
    static int thanhTieuDe(Window w) { return w instanceof Dialog d && !d.isUndecorated() ? 32 : 0; }

    /** Vị trí góc trên trái phần nội dung của cửa sổ trên khung vẽ 1600x900. */
    static Point cho(Window w) {
        Window c = chinhCuaSo();
        if (w == c) {
            Dimension s = goc(c).getSize();
            return new Point(Math.max(0, (RONG - s.width) / 2), Math.max(0, (CAO - s.height) / 2));
        }
        Point g = goc(c).getLocationOnScreen(), q = goc(w).getLocationOnScreen(), m = cho(c);
        int h = thanhTieuDe(w), x = q.x - g.x + m.x, y = q.y - g.y + m.y;
        if (w instanceof Dialog) { x = (RONG - goc(w).getWidth()) / 2; y = Math.max(h + 4, (CAO - goc(w).getHeight() - h) / 2 + h); }
        x = Math.max(0, Math.min(x, RONG - goc(w).getWidth())); y = Math.max(h, Math.min(y, CAO - goc(w).getHeight()));
        return new Point(x, y);
    }

    /** Một số màn hình tự thu cửa sổ lại; trả về đúng cỡ trước khi đo hay chụp. */
    static void giuCo() throws Exception {
        chinhCuaSo(); JFrame f = chinh;
        if (f == null || !f.isShowing()) return;
        JRootPane r = f.getRootPane();
        if (r.getWidth() == RONG && r.getHeight() == CAO) return;
        // Màn hình máy nhỏ hơn 1600x900 nên macOS ép khung cửa sổ lại: nới riêng phần nội dung, nó vẫn vẽ đủ.
        chay(() -> { f.setExtendedState(Frame.NORMAL); r.setSize(RONG, CAO); r.validate(); });
        Thread.sleep(400);
    }

    static BufferedImage ve() throws Exception {
        giuCo();
        BufferedImage im = new BufferedImage(RONG * 2, CAO * 2, BufferedImage.TYPE_INT_RGB);
        List<Window> ds = cuaSo();
        var loi = new RuntimeException[1];
        SwingUtilities.invokeAndWait(() -> {
            // Vài hộp thoại ghi cứng tên phòng khám: đổi trên màn hình đang chạy, như demo.sh làm với bản web.
            for (Window w : ds) for (JLabel l : tat((Container) w, JLabel.class)) if (l.getText() != null && l.getText().contains("Phòng khám Đa khoa Cần Thơ")) l.setText(l.getText().replace("Phòng khám Đa khoa Cần Thơ", "Phòng khám Mẫu JTuongTech"));
            Graphics2D g = im.createGraphics();
            g.scale(2, 2);
            g.setColor(new Color(236, 239, 243)); g.fillRect(0, 0, RONG, CAO);
            for (Window w : ds) {
                if (!(w instanceof RootPaneContainer) || !w.isShowing()) continue;
                JRootPane r = goc(w);
                Point v = cho(w); int h = thanhTieuDe(w), rw = r.getWidth(), rh = r.getHeight();
                if (w instanceof Dialog) {
                    if (((Dialog) w).isModal()) { g.setColor(new Color(10, 20, 35, 70)); g.fillRect(0, 0, RONG, CAO); }
                    for (int i = 14; i > 0; i -= 2) { g.setColor(new Color(0, 0, 0, 9)); g.fillRoundRect(v.x - i, v.y - h - i + 5, rw + 2 * i, rh + h + 2 * i, 22, 22); }
                    if (h > 0) {
                        g.setColor(new Color(232, 234, 238)); g.fillRoundRect(v.x, v.y - h, rw, h + 10, 12, 12);
                        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        g.setFont(new Font("SansSerif", Font.BOLD, 13)); g.setColor(new Color(40, 45, 55));
                        String t = String.valueOf(((Dialog) w).getTitle()); g.drawString(t, v.x + (rw - g.getFontMetrics().stringWidth(t)) / 2, v.y - 11);
                        g.setColor(new Color(236, 106, 94)); g.fillOval(v.x + 11, v.y - 22, 12, 12);
                    }
                }
                Graphics2D q = (Graphics2D) g.create(v.x, v.y, rw, rh);
                q.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                boolean dem = RepaintManager.currentManager(r).isDoubleBufferingEnabled();
                RepaintManager.currentManager(r).setDoubleBufferingEnabled(false);
                try { r.printAll(q); } catch (RuntimeException e) { loi[0] = e; }
                RepaintManager.currentManager(r).setDoubleBufferingEnabled(dem);
                q.dispose();
            }
            g.dispose();
        });
        if (loi[0] != null) ra.append("cảnh báo vẽ: ").append(loi[0]).append('\n');
        return im;
    }

    static BufferedImage thuNho(BufferedImage a) {
        var b = new BufferedImage(RONG, CAO, BufferedImage.TYPE_INT_RGB);
        var g = b.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(a, 0, 0, RONG, CAO, null); g.dispose();
        return b;
    }

    // ───── tìm đích ─────
    record Dich(Component c, Window w, Rectangle o, Point diemTrong) {}

    static String gon(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.replaceAll("<br>", " ").replaceAll("<[^>]*>", " "), Normalizer.Form.NFC).replaceAll("[▾▼◀▶]", "").replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT);
    }

    static String chuCua(Component c) {
        if (c instanceof AbstractButton b) return b.getText();
        if (c instanceof JLabel l) return l.getText();
        if (c instanceof JTextComponent t) return t.getText();
        return null;
    }

    static <T extends Component> List<T> tat(Container c, Class<T> loai) {
        var ds = new ArrayList<T>();
        for (var x : c.getComponents()) { if (loai.isInstance(x)) ds.add(loai.cast(x)); if (x instanceof Container k) ds.addAll(tat(k, loai)); }
        return ds;
    }

    static <T extends Component> List<T> tat(Class<T> loai) {
        var ds = new ArrayList<T>();
        var w = new ArrayList<>(cuaSo()); Collections.reverse(w);
        for (Window x : w) ds.addAll(tat((Container) x, loai));
        ds.removeIf(x -> !x.isShowing());
        return ds;
    }

    static Rectangle khung(Component c, Window w) {
        Point q = c.getLocationOnScreen(), g = goc(w).getLocationOnScreen(), v = cho(w);
        Rectangle r = new Rectangle(q.x - g.x + v.x, q.y - g.y + v.y, c.getWidth(), c.getHeight());
        if (c instanceof JComponent j) { Rectangle nhin = j.getVisibleRect(); if (!nhin.isEmpty()) { r.x += nhin.x; r.y += nhin.y; r.width = nhin.width; r.height = nhin.height; } }
        return r;
    }

    static Rectangle o(String s) { var p = s.split(","); return new Rectangle(Integer.parseInt(p[0].strip()), Integer.parseInt(p[1].strip()), Integer.parseInt(p[2].strip()), Integer.parseInt(p[3].strip())); }

    static Dich tim(String muc) throws Exception {
        String goc = muc; int thu = 1;
        var m = java.util.regex.Pattern.compile("^(.*)#(\\d+)$").matcher(muc);
        if (m.matches()) { goc = m.group(1); thu = Integer.parseInt(m.group(2)); }
        if (goc.startsWith("nhieu:")) goc = goc.substring(6);
        for (int lan = 0; lan < 48; lan++) {
            List<Dich> ds = timHet(goc);
            if (ds.size() >= thu) return ds.get(thu - 1);
            Thread.sleep(250);
        }
        throw new IllegalStateException("không thấy " + muc);
    }

    static List<Dich> timHet(String muc) throws Exception {
        var kq = new ArrayList<Dich>();
        giuCo();
        int i = muc.indexOf(':');
        String kieu = muc.substring(0, i), s = muc.substring(i + 1), g = gon(s);
        var ds = new ArrayList<>(cuaSo()); Collections.reverse(ds);
        if (kieu.equals("diem")) {
            var p = s.split(","); Point d = new Point(Integer.parseInt(p[0].strip()), Integer.parseInt(p[1].strip()));
            for (Window w : ds) {
                Point v = cho(w); JRootPane r = goc(w);
                Point trong = new Point(d.x - v.x, d.y - v.y);
                if (trong.x < 0 || trong.y < 0 || trong.x >= r.getWidth() || trong.y >= r.getHeight()) continue;
                Component c = SwingUtilities.getDeepestComponentAt(r.getLayeredPane(), trong.x, trong.y);
                Point q = SwingUtilities.convertPoint(r.getLayeredPane(), trong, c);
                kq.add(new Dich(c, w, new Rectangle(d.x - 1, d.y - 1, 2, 2), q));
                break;
            }
            return kq;
        }
        var loi = new Exception[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                for (int vong = 0; vong < 2 && kq.isEmpty(); vong++) for (Window w : ds) {
                    for (Component c : tat((Container) w, Component.class)) {
                        if (!c.isShowing() || c.getWidth() < 2) continue;
                        if (c instanceof JComponent j && j.getVisibleRect().isEmpty()) continue;
                        switch (kieu) {
                            case "nut" -> { if (c instanceof AbstractButton b && (vong == 0 ? gon(b.getText()).equals(g) : gon(b.getText()).contains(g))) kq.add(new Dich(c, w, khung(c, w), null)); }
                            case "chu" -> { String t = chuCua(c); if (t != null && (vong == 0 ? gon(t).equals(g) : gon(t).contains(g))) kq.add(new Dich(c, w, khung(c, w), null)); }
                            case "o" -> { if (c instanceof JLabel l && (vong == 0 ? gon(l.getText()).replaceAll("\\s*:$", "").equals(g.replaceAll("\\s*:$", "")) : gon(l.getText()).contains(g))) { Component o = oCanh(l); if (o != null) kq.add(new Dich(o, w, khung(o, w), null)); } }
                            case "loai" -> { if (vong == 0 && loaiKhop(c, s)) kq.add(new Dich(c, w, khung(c, w), null)); }
                            case "tab" -> { if (c instanceof JTabbedPane t) for (int k = 0; k < t.getTabCount(); k++) if (gon(t.getTitleAt(k)).startsWith(g)) { Rectangle b = t.getBoundsAt(k), r = khung(t, w); if (b != null) { Point q = t.getLocationOnScreen(), gg = goc(w).getLocationOnScreen(), v = cho(w); kq.add(new Dich(c, w, new Rectangle(q.x - gg.x + v.x + b.x, q.y - gg.y + v.y + b.y, b.width, b.height), new Point(b.x + b.width / 2, b.y + b.height / 2))); } } }
                            case "dong", "cot" -> {
                                if (c instanceof JTable t) {
                                    if (kieu.equals("cot")) { JTableHeader h = t.getTableHeader(); if (h != null && h.isShowing()) for (int k = 0; k < t.getColumnCount(); k++) if (gon(String.valueOf(t.getColumnName(k))).contains(g)) { Rectangle b = h.getHeaderRect(k), r = khung(h, w); kq.add(new Dich(h, w, new Rectangle(r.x + b.x, r.y, b.width, r.height), new Point(b.x + b.width / 2, b.height / 2))); } continue; }
                                    for (int row = 0; row < t.getRowCount(); row++) for (int col = 0; col < t.getColumnCount(); col++) {
                                        String chu = String.valueOf(t.getValueAt(row, col)) + " " + truong(t.getValueAt(row, col));
                                        Component ren = t.prepareRenderer(t.getCellRenderer(row, col), row, col);
                                        String ve = ren instanceof JLabel l ? l.getText() : ren instanceof Container k ? chuTrong(k) : "";
                                        if (gon(chu).contains(g) || gon(ve).contains(g)) {
                                            Rectangle cell = t.getCellRect(row, col, true), hang = t.getCellRect(row, 0, true).union(t.getCellRect(row, t.getColumnCount() - 1, true));
                                            if (!t.getVisibleRect().contains(cell.x, cell.y + cell.height / 2)) t.scrollRectToVisible(hang);
                                            hang = hang.intersection(t.getVisibleRect()); if (hang.isEmpty()) break;
                                            Point q = t.getLocationOnScreen(), gg = goc(w).getLocationOnScreen(), v = cho(w);
                                            kq.add(new Dich(t, w, new Rectangle(q.x - gg.x + v.x + hang.x, q.y - gg.y + v.y + hang.y, hang.width, hang.height), new Point(cell.x + Math.min(cell.width / 2, 60), cell.y + cell.height / 2)));
                                            break;
                                        }
                                    }
                                }
                            }
                            case "cay" -> { if (c instanceof JTree t) for (int row = 0; row < t.getRowCount(); row++) { TreePath tp = t.getPathForRow(row); Component ren = t.getCellRenderer().getTreeCellRendererComponent(t, tp.getLastPathComponent(), false, t.isExpanded(row), false, row, false); String chu = ren instanceof JLabel l ? l.getText() : String.valueOf(tp.getLastPathComponent()); if (gon(chu).contains(g)) { Rectangle b = t.getRowBounds(row), r = khung(t, w); Point q = t.getLocationOnScreen(), gg = goc(w).getLocationOnScreen(), v = cho(w); kq.add(new Dich(t, w, new Rectangle(q.x - gg.x + v.x + b.x, q.y - gg.y + v.y + b.y, b.width, b.height), new Point(b.x + Math.min(b.width / 2, 40), b.y + b.height / 2))); } } }
                            case "ds" -> { if (c instanceof JList<?> t) for (int k = 0; k < t.getModel().getSize(); k++) if (gon(String.valueOf(t.getModel().getElementAt(k))).contains(g)) { Rectangle b = t.getCellBounds(k, k); Point q = t.getLocationOnScreen(), gg = goc(w).getLocationOnScreen(), v = cho(w); kq.add(new Dich(t, w, new Rectangle(q.x - gg.x + v.x + b.x, q.y - gg.y + v.y + b.y, b.width, b.height), new Point(b.x + b.width / 2, b.y + b.height / 2))); } }
                            default -> throw new IllegalStateException("kiểu đích lạ: " + kieu);
                        }
                    }
                    if (!kq.isEmpty() && w instanceof Dialog) break;
                }
            } catch (Exception e) { loi[0] = e; }
        });
        if (loi[0] != null) throw loi[0];
        return kq;
    }

    /** Một số bảng giữ cả đối tượng trong ô rồi tự vẽ; đọc các trường chữ của nó để tìm được dòng. */
    static String truong(Object o) {
        if (o == null || !o.getClass().getName().startsWith("vn.clinicmanagement")) return "";
        var sb = new StringBuilder();
        for (var f : o.getClass().getDeclaredFields()) if (f.getType() == String.class) try { f.setAccessible(true); sb.append(f.get(o)).append(' '); } catch (ReflectiveOperationException e) { return sb.toString(); }
        return sb.toString();
    }

    static boolean loaiKhop(Component c, String ten) {
        for (Class<?> k = c.getClass(); k != null; k = k.getSuperclass()) if (k.getSimpleName().equals(ten)) return true;
        return false;
    }

    static String chuTrong(Container k) {
        var sb = new StringBuilder();
        for (var x : tat(k, JLabel.class)) if (x.getText() != null) sb.append(x.getText()).append(' ');
        return sb.toString();
    }

    /** Ô nhập nằm bên phải (hoặc ngay dưới) một nhãn. */
    static Component oCanh(JLabel nhan) {
        Container cha = nhan.getParent();
        for (int cap = 0; cap < 3 && cha != null; cap++, cha = cha.getParent()) {
            Point n = SwingUtilities.convertPoint(nhan.getParent(), nhan.getLocation(), cha);
            Component tot = null; double diem = 1e9;
            for (Component c : tat(cha, Component.class)) {
                if (!(c instanceof JTextComponent || c instanceof JComboBox || c instanceof JSpinner) || !c.isShowing() || c.getParent() instanceof JComboBox) continue;
                Point q = SwingUtilities.convertPoint(c.getParent(), c.getLocation(), cha);
                int dy = Math.abs((q.y + c.getHeight() / 2) - (n.y + nhan.getHeight() / 2)), dx = q.x - (n.x + nhan.getWidth());
                double d = dy < 14 && dx > -12 && dx < 420 ? dx : q.y >= n.y + nhan.getHeight() - 4 && q.y - n.y < 50 && Math.abs(q.x - n.x) < 40 ? 500 + q.y - n.y : 1e9;
                if (d < diem) { diem = d; tot = c; }
            }
            if (tot != null) return tot;
        }
        return null;
    }

    static String nhanCombo(JComboBox<?> cb, int i) {
        @SuppressWarnings("unchecked") ListCellRenderer<Object> r = (ListCellRenderer<Object>) cb.getRenderer();
        Component c = r.getListCellRendererComponent(new JList<>(), cb.getItemAt(i), i, false, false);
        return c instanceof JLabel l && l.getText() != null ? l.getText() : String.valueOf(cb.getItemAt(i));
    }

    // ───── thao tác ─────
    static boolean coNghe(Component c) {
        for (var x : c.getMouseListeners()) if (!(x instanceof ToolTipManager)) return true;
        return false;
    }

    static void bam(Dich t, String kieu) {
        boolean phai = kieu.equals("phai"), kep = kieu.equals("kep");
        if (!phai && !kep && t.c instanceof AbstractButton b && b.getActionListeners().length > 0) {
            sau(() -> { if (b instanceof JMenuItem) MenuSelectionManager.defaultManager().clearSelectedPath(); b.doClick(0); });
            return;
        }
        sau(() -> {
            Component c = t.c; Point q = t.diemTrong != null ? t.diemTrong : new Point(Math.min(c.getWidth() / 2, 400), c.getHeight() / 2);
            while (!coNghe(c) && c.getParent() != null) { q = SwingUtilities.convertPoint(c, q, c.getParent()); c = c.getParent(); }
            int nut = phai ? MouseEvent.BUTTON3 : MouseEvent.BUTTON1, mat = phai ? InputEvent.BUTTON3_DOWN_MASK : InputEvent.BUTTON1_DOWN_MASK;
            for (int lan = 1; lan <= (kep ? 2 : 1); lan++) {
                long gio = System.currentTimeMillis();
                c.dispatchEvent(new MouseEvent(c, MouseEvent.MOUSE_ENTERED, gio, 0, q.x, q.y, 0, false));
                c.dispatchEvent(new MouseEvent(c, MouseEvent.MOUSE_PRESSED, gio, mat, q.x, q.y, lan, phai, nut));
                c.dispatchEvent(new MouseEvent(c, MouseEvent.MOUSE_RELEASED, gio, mat, q.x, q.y, lan, false, nut));
                c.dispatchEvent(new MouseEvent(c, MouseEvent.MOUSE_CLICKED, gio, mat, q.x, q.y, lan, false, nut));
            }
        });
    }

    static void phim(String muc, String phim) throws Exception {
        Dich t = tim(muc);
        KeyStroke ks = KeyStroke.getKeyStroke(phim);
        sau(() -> {
            Component c = t.c;
            if (phim.equals("ENTER") && c instanceof JTextField f && f.getActionListeners().length > 0) { f.postActionEvent(); return; }
            KeyEvent e = new KeyEvent(c, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), ks.getModifiers(), ks.getKeyCode(), KeyEvent.CHAR_UNDEFINED);
            for (var k : c.getKeyListeners()) { k.keyPressed(e); k.keyReleased(new KeyEvent(c, KeyEvent.KEY_RELEASED, System.currentTimeMillis(), ks.getModifiers(), ks.getKeyCode(), KeyEvent.CHAR_UNDEFINED)); }
            for (Component x = c; x instanceof JComponent j; x = x.getParent()) {
                for (int dk : new int[]{JComponent.WHEN_FOCUSED, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, JComponent.WHEN_IN_FOCUSED_WINDOW}) {
                    if (dk == JComponent.WHEN_FOCUSED && x != c) continue;
                    Object ten = j.getInputMap(dk).get(ks);
                    Action a = ten == null ? null : j.getActionMap().get(ten);
                    if (a != null && a.isEnabled()) { a.actionPerformed(new ActionEvent(j, ActionEvent.ACTION_PERFORMED, phim)); return; }
                }
            }
        });
    }

    static void liet(String loc) throws Exception {
        giuCo();
        String g = gon(loc);
        var ds = new ArrayList<>(cuaSo()); Collections.reverse(ds);
        SwingUtilities.invokeAndWait(() -> {
            for (Window w : ds) {
                ra.append("— ").append(w.getClass().getSimpleName()).append(' ').append(tieuDe(w)).append('\n');
                for (Component c : tat((Container) w, Component.class)) {
                    if (!c.isShowing() || c.getWidth() < 2 || (c instanceof JComponent j && j.getVisibleRect().isEmpty())) continue;
                    String mo = null;
                    if (c instanceof JTable t) {
                        var sb = new StringBuilder("BẢNG " + t.getRowCount() + " dòng, cột ");
                        for (int k = 0; k < t.getColumnCount(); k++) sb.append(t.getColumnName(k)).append('/');
                        for (int r = 0; r < Math.min(6, t.getRowCount()); r++) { sb.append("\n      "); for (int k = 0; k < t.getColumnCount(); k++) sb.append(String.valueOf(t.getValueAt(r, k)).replaceAll("\\s+", " ")).append(" ¦ "); }
                        mo = sb.toString();
                    } else if (c instanceof JComboBox<?> cb) mo = "COMBO «" + (cb.getSelectedIndex() >= 0 ? nhanCombo(cb, cb.getSelectedIndex()) : "") + "» (" + cb.getItemCount() + ")";
                    else if (c instanceof JTextComponent t && !(c.getParent() instanceof JComboBox)) mo = (t.isEditable() && t.isEnabled() ? "Ô " : "ô khóa ") + "«" + t.getText().replaceAll("\\s+", " ") + "»";
                    else if (c instanceof AbstractButton b && b.getText() != null && !b.getText().isBlank()) mo = "NÚT «" + gon(b.getText()) + "»" + (b.isEnabled() ? "" : " (tắt)");
                    else if (c instanceof JLabel l && l.getText() != null && !l.getText().isBlank()) mo = "nhãn «" + gon(l.getText()) + "»";
                    else if (c instanceof JTabbedPane t) { var sb = new StringBuilder("THẺ "); for (int k = 0; k < t.getTabCount(); k++) sb.append(t.getTitleAt(k)).append(" / "); mo = sb.toString(); }
                    else if (c instanceof JTree t) mo = "CÂY " + t.getRowCount() + " dòng";
                    else if (c instanceof JList<?> t) mo = "DANH SÁCH " + t.getModel().getSize();
                    if (mo == null || (!g.isEmpty() && !gon(mo).contains(g))) continue;
                    Rectangle r = khung(c, w);
                    ra.append("  ").append(r.x).append(',').append(r.y).append(' ').append(r.width).append('x').append(r.height).append(' ').append(mo.length() > 900 ? mo.substring(0, 900) : mo).append('\n');
                }
                if (w instanceof Dialog) break;
            }
        });
    }

    static void chay(Runnable r) {
        try { SwingUtilities.invokeAndWait(r); } catch (Exception e) { throw new RuntimeException(e.getCause() == null ? e : e.getCause()); }
    }
    static void sau(Runnable r) { SwingUtilities.invokeLater(r); }
}
