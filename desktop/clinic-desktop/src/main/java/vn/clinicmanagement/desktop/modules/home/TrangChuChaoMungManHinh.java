package vn.clinicmanagement.desktop.modules.home;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * Màn hình Trang Chủ / Chào Mừng hiển thị ảnh banner toàn màn hình.
 */
public class TrangChuChaoMungManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Chào Mừng";

    private static BufferedImage hinhAnhChinh = null;

    static {
        loadHeroImage();
    }

    // Tải hero hình ảnh
    private static void loadHeroImage() {
        try {
            // 1. Thử đọc từ classpath resource
            InputStream is = TrangChuChaoMungManHinh.class.getResourceAsStream("/images/jtuongtech_home_hero.png");
            if (is != null) {
                hinhAnhChinh = ImageIO.read(is);
                is.close();
                return;
            }

            // 2. Thử đọc từ thư mục file hệ thống dự án
            File tep = new File("desktop/clinic-desktop/src/main/resources/images/jtuongtech_home_hero.png");
            if (tep.exists()) {
                hinhAnhChinh = ImageIO.read(tep);
                return;
            }

            File tepThayThe = new File("src/main/resources/images/jtuongtech_home_hero.png");
            if (tepThayThe.exists()) {
                hinhAnhChinh = ImageIO.read(tepThayThe);
            }
        } catch (Exception ignored) {
            // Fallback sang vẽ vector nếu không tìm thấy file ảnh
        }
    }

    public TrangChuChaoMungManHinh() {
        super("HOME", TIEU_DE, "🏠");
        initUI();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setBackground(Color.WHITE);
        setLayout(new BorderLayout());

        // KHU VỰC HERO CHÍNH TOÀN MÀN HÌNH
        add(new MedicalHeroPanel(), BorderLayout.CENTER);
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {}

    private static class MedicalHeroPanel extends JPanel {
        private BufferedImage anhTheoKichThuoc;
        private boolean dangCoAnh;

        public MedicalHeroPanel() {
            setBackground(Color.WHITE);
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int w = getWidth();
            int h = getHeight();

            if (hinhAnhChinh != null) {
                int width = (int) Math.ceil(w * g2.getTransform().getScaleX());
                int height = (int) Math.ceil(h * g2.getTransform().getScaleY());
                if (anhTheoKichThuoc != null && anhTheoKichThuoc.getWidth() == width
                        && anhTheoKichThuoc.getHeight() == height) {
                    g2.drawImage(anhTheoKichThuoc, 0, 0, w, h, null);
                } else {
                    // Hiển thị ngay trong lúc co ảnh chất lượng cao trên luồng nền.
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2.drawImage(hinhAnhChinh, 0, 0, w, h, null);
                    if (!dangCoAnh && width > 0 && height > 0 && !isPaintingForPrint()) {
                        dangCoAnh = true;
                        DocDuLieuNen.load(() -> scaleImage(width, height), image -> {
                            anhTheoKichThuoc = image;
                            dangCoAnh = false;
                            repaint();
                        }, error -> dangCoAnh = false);
                    }
                }
            } else {
                // Fallback nếu không có file ảnh: vẽ vector
                drawVectorFallback(g2, w, h);
            }

            g2.dispose();
        }

        private static BufferedImage scaleImage(int width, int height) {
            var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            var graphics = image.createGraphics();
            try {
                graphics.setColor(Color.WHITE);
                graphics.fillRect(0, 0, width, height);
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                graphics.drawImage(hinhAnhChinh, 0, 0, width, height, null);
            } finally {
                graphics.dispose();
            }
            return image;
        }

        // Vẽ vector phương án dự phòng
        private void drawVectorFallback(Graphics2D g2, int w, int h) {
            GradientPaint mauNenChuyenSac = new GradientPaint(
                    0, 0, new Color(242, 248, 252),
                    w, h, new Color(225, 238, 247)
            );
            g2.setPaint(mauNenChuyenSac);
            g2.fillRect(0, 0, w, h);

            drawMedicalCross(g2, 120, 80, 50, new Color(210, 230, 245, 120));
            drawMedicalCross(g2, w - 200, 100, 80, new Color(210, 230, 245, 90));
            drawMedicalCross(g2, w / 2 - 60, h / 2 - 40, 110, new Color(215, 235, 248, 70));

            drawDoctorTeam(g2, w, h);
            drawHanoiHospitalLogo(g2, 40, h - 85);
            drawBrandLogo(g2, w - 240, h - 90);
        }

        // Vẽ y tế cross
        private void drawMedicalCross(Graphics2D g2, int cx, int cy, int size, Color color) {
            int canhTay = size / 3;
            g2.setColor(color);
            g2.fillRect(cx - canhTay / 2, cy - size / 2, canhTay, size);
            g2.fillRect(cx - size / 2, cy - canhTay / 2, size, canhTay);
        }

        // Vẽ hanoi hospital biểu trưng
        private void drawHanoiHospitalLogo(Graphics2D g2, int x, int y) {
            // Huy hiệu tròn Bệnh Viện Ung Bướu Hà Nội
            g2.setColor(new Color(25, 65, 125));
            g2.fillOval(x, y, 46, 46);
            g2.setColor(Color.WHITE);
            g2.fillOval(x + 4, y + 4, 38, 38);

            g2.setColor(new Color(220, 45, 45));
            g2.fillRect(x + 20, y + 12, 6, 22);
            g2.fillRect(x + 12, y + 20, 22, 6);

            g2.setColor(new Color(20, 55, 110));
            g2.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 15));
            g2.drawString("CLINIC MANAGEMENT", x + 56, y + 22);

            String tenCoSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current().upperFacilityName();
            g2.setColor(new Color(15, 95, 75));
            g2.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 16));
            g2.drawString(tenCoSo.isBlank() ? "HỆ THỐNG QUẢN LÝ PHÒNG KHÁM" : tenCoSo, x + 56, y + 42);
        }

        // Vẽ bác sĩ team
        private void drawDoctorTeam(Graphics2D g2, int w, int h) {
            int coSoY = h - 20;
            drawDoctorFigure(g2, (int) (w * 0.20), (int) (coSoY * 0.95), 150, new Color(245, 210, 190), new Color(45, 30, 20), new Color(255, 255, 255), true);
            drawDoctorFigure(g2, (int) (w * 0.35), (int) (coSoY * 0.90), 140, new Color(215, 175, 145), new Color(30, 20, 15), new Color(60, 120, 175), false);
            drawDoctorFigure(g2, (int) (w * 0.48), (int) (coSoY * 0.92), 155, new Color(240, 205, 175), new Color(25, 20, 20), new Color(65, 130, 190), false);
            drawDoctorFigure(g2, (int) (w * 0.60), (int) (coSoY * 0.93), 150, new Color(250, 220, 200), new Color(175, 120, 60), new Color(70, 140, 200), true);
            drawMainSeniorDoctor(g2, (int) (w * 0.74), coSoY, 220);
        }

        // Vẽ bác sĩ figure
        private void drawDoctorFigure(Graphics2D g2, int x, int y, int height, Color skin, Color hair, Color scrubColor, boolean isFemale) {
            int dauR = height / 5;
            int chieuRongVai = (int) (dauR * 2.8);

            g2.setColor(scrubColor);
            g2.fillRoundRect(x - chieuRongVai / 2, y - (int) (height * 0.65), chieuRongVai, (int) (height * 0.75), 25, 25);

            g2.setColor(Color.WHITE);
            Polygon aoKhoac = new Polygon();
            aoKhoac.addPoint(x - dauR, y - (int) (height * 0.65));
            aoKhoac.addPoint(x + dauR, y - (int) (height * 0.65));
            aoKhoac.addPoint(x, y - (int) (height * 0.40));
            g2.fillPolygon(aoKhoac);

            g2.setColor(skin);
            g2.fillOval(x - dauR, y - height, dauR * 2, (int) (dauR * 2.2));

            g2.setColor(hair);
            if (isFemale) {
                g2.fillArc(x - dauR - 3, y - height - 4, dauR * 2 + 6, dauR * 2, 0, 180);
                g2.fillRect(x - dauR - 4, y - height + dauR / 2, 8, dauR);
                g2.fillRect(x + dauR - 4, y - height + dauR / 2, 8, dauR);
            } else {
                g2.fillArc(x - dauR - 2, y - height - 5, dauR * 2 + 4, (int) (dauR * 1.6), 0, 180);
            }
        }

        // Vẽ chính senior bác sĩ
        private void drawMainSeniorDoctor(Graphics2D g2, int x, int y, int height) {
            int dauR = height / 5;
            int chieuRongVai = (int) (dauR * 3.4);

            g2.setColor(new Color(250, 252, 255));
            g2.fillRoundRect(x - chieuRongVai / 2, y - (int) (height * 0.68), chieuRongVai, (int) (height * 0.75), 30, 30);
            g2.setColor(new Color(215, 222, 230));
            g2.drawRoundRect(x - chieuRongVai / 2, y - (int) (height * 0.68), chieuRongVai, (int) (height * 0.75), 30, 30);

            g2.setColor(new Color(230, 240, 252));
            Polygon aoSoMi = new Polygon();
            aoSoMi.addPoint(x - (int) (dauR * 1.1), y - (int) (height * 0.68));
            aoSoMi.addPoint(x + (int) (dauR * 1.1), y - (int) (height * 0.68));
            aoSoMi.addPoint(x, y - (int) (height * 0.35));
            g2.fillPolygon(aoSoMi);

            g2.setColor(new Color(24, 100, 185));
            Polygon caVat = new Polygon();
            caVat.addPoint(x - 8, y - (int) (height * 0.62));
            caVat.addPoint(x + 8, y - (int) (height * 0.62));
            caVat.addPoint(x + 12, y - (int) (height * 0.25));
            caVat.addPoint(x, y - (int) (height * 0.20));
            caVat.addPoint(x - 12, y - (int) (height * 0.25));
            g2.fillPolygon(caVat);

            g2.setColor(new Color(55, 65, 75));
            g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawArc(x - dauR - 10, y - (int) (height * 0.68), (dauR + 10) * 2, dauR * 2, 190, 160);

            g2.setColor(new Color(250, 218, 198));
            g2.fillOval(x - dauR, y - height, dauR * 2, (int) (dauR * 2.2));

            g2.setColor(new Color(165, 125, 75));
            g2.fillArc(x - dauR - 3, y - height - 6, dauR * 2 + 6, (int) (dauR * 1.7), 0, 180);
        }

        // Vẽ brand biểu trưng
        private void drawBrandLogo(Graphics2D g2, int x, int y) {
            g2.setColor(new Color(0, 120, 215));
            g2.fillRoundRect(x, y + 10, 22, 22, 5, 5);
            g2.setColor(new Color(0, 75, 165));
            g2.fillRoundRect(x + 16, y + 20, 18, 18, 5, 5);

            g2.setColor(new Color(0, 75, 165));
            g2.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 24));
            g2.drawString("JTuongTech", x + 44, y + 36);

            g2.setColor(new Color(70, 95, 130));
            g2.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.ITALIC, 12));
            g2.drawString("SOFTWARE SOLUTIONS", x + 46, y + 54);
        }
    }
}
