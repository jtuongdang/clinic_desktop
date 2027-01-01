import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Mở bản máy tính trên database demo, đăng nhập rồi tự vẽ cửa sổ ra ảnh. Không quay màn hình thật. */
public class ChupMayTinh {
    public static void main(String[] a) throws Exception {
        String ra = a[0], mk = System.getenv("DEMO_MAT_KHAU");
        Class.forName(a[1]).getMethod("main", String[].class).invoke(null, (Object) new String[0]);
        JPasswordField o = cho(JPasswordField.class, 40);
        Window w = SwingUtilities.getWindowAncestor(o);
        SwingUtilities.invokeAndWait(() -> {
            w.setSize(1600, 900);
            var ten = tatCa(w, JTextField.class).stream().filter(t -> !(t instanceof JPasswordField) && t.isShowing()).findFirst().orElseThrow();
            ten.setText("admin"); o.setText(mk);
        });
        chup(w, ra + "/mt-dang-nhap.png");
        SwingUtilities.invokeLater(() -> tatCa(w, JButton.class).stream().filter(b -> b.isShowing() && (chu(b).toLowerCase().contains("đăng nhập") || chu(b).equalsIgnoreCase("Sign In"))).findFirst().orElseThrow().doClick());
        Thread.sleep(9000);
        for (var x : Window.getWindows()) if (x.isShowing()) System.out.println(x.getClass().getSimpleName() + " " + x.getSize());
        Window chinh = Arrays.stream(Window.getWindows()).filter(Window::isShowing).max(Comparator.comparingInt(x -> x.getWidth() * x.getHeight())).orElseThrow();
        SwingUtilities.invokeAndWait(() -> { chinh.setSize(1600, 900); chinh.validate(); });
        Thread.sleep(1200); chup(chinh, ra + "/mt-chinh.png");
        var nut = new TreeSet<String>(); for (var b : tatCa(chinh, AbstractButton.class)) if (b.isShowing() && !chu(b).isBlank()) nut.add(chu(b)); System.out.println(nut);
        for (int i = 2; i < a.length; i++) {
            String ten = a[i]; int so = i;
            SwingUtilities.invokeLater(() -> tatCa(chinh, AbstractButton.class).stream().filter(b -> b.isShowing() && chu(b).equalsIgnoreCase(ten)).findFirst().ifPresentOrElse(AbstractButton::doClick, () -> System.out.println("không thấy " + ten)));
            Thread.sleep(3500); chup(chinh, ra + "/mt-" + (so - 1) + ".png");
        }
        System.exit(0);
    }
    static String chu(AbstractButton b) { return (b.getText() == null ? "" : b.getText()).replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim(); }
    static <T extends Component> List<T> tatCa(Container c, Class<T> loai) {
        var ds = new ArrayList<T>();
        for (var x : c.getComponents()) { if (loai.isInstance(x)) ds.add(loai.cast(x)); if (x instanceof Container k) ds.addAll(tatCa(k, loai)); }
        return ds;
    }
    static <T extends Component> T cho(Class<T> loai, int giay) throws Exception {
        for (int i = 0; i < giay * 4; i++) { for (var w : Window.getWindows()) if (w.isShowing()) { var d = tatCa(w, loai); if (!d.isEmpty()) return d.get(0); } Thread.sleep(250); }
        throw new IllegalStateException("Không thấy " + loai.getSimpleName());
    }
    static void chup(Window w, String tep) throws Exception {
        var g = w instanceof JFrame f ? f.getRootPane() : w; var im = new BufferedImage(g.getWidth() * 2, g.getHeight() * 2, BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(() -> { var q = im.createGraphics(); q.scale(2, 2); q.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); RepaintManager.currentManager(g).setDoubleBufferingEnabled(false); g.printAll(q); RepaintManager.currentManager(g).setDoubleBufferingEnabled(true); q.dispose(); });
        ImageIO.write(im, "png", new File(tep));
    }
}
