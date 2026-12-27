package vn.clinicmanagement.desktop.core.diagnostics;

import javax.swing.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Công cụ soi giao diện nhanh (Dev UI Inspector) cho ứng dụng Java Swing.
 * <p>
 * Bấm {@code Ctrl+Shift+I}, {@code Cmd+Shift+I} hoặc {@code F12} để bật/tắt chế độ soi.
 * Di chuột để khoanh đỏ thành phần, bấm chuột trái để xem chính xác file {@code .java},
 * tên biến, số dòng code và nơi gắn sự kiện (không kích hoạt sự kiện gốc của nút).
 */
public final class DevUiInspector {

    private static final String TIEN_TO_GOI_UNG_DUNG = "vn.clinicmanagement.";
    private static final AtomicBoolean DA_CAI_DAT = new AtomicBoolean(false);

    private static boolean hoatDongThanhVien = false;
    private static RootPaneContainer khungChuaHoatDong;
    private static Component lopPhuTruoc;
    private static boolean lopPhuTruocHienThi;
    private static InspectorOverlay cmpCongCuPhatTrienGiaoDienKiemTraHoatDongLopPhu;

    private DevUiInspector() {}

    /**
     * Một dòng code khớp tìm thấy trong file {@code .java} (ví dụ nơi gắn {@code addActionListener} hoặc khai báo nút).
     */
    public record SourceMatch(
            String fileName,
            String relativePath,
            int lineNumber,
            String kind,
            String codeLine
    ) {
        // Xử lý tệp tin và dòng
        public String fileAndLine() {
            return fileName + ":" + lineNumber;
        }
    }

    /**
     * Kết quả phân tích một Swing Component để truy ngược về file mã nguồn {@code .java} và đúng dòng code.
     */
    public record InspectionResult(
            String simpleFileName,
            String sourceRelativePath,
            String ownerClassName,
            String fieldName,
            int primaryLineNumber,
            String componentType,
            String componentText,
            String componentName,
            List<SourceMatch> sourceMatches,
            List<String> listenerOwners,
            List<String> appAncestors,
            List<String> fullHierarchy
    ) {
        // Xử lý tệp tin và dòng
        public String fileAndLine() {
            return primaryLineNumber > 0
                    ? simpleFileName + ":" + primaryLineNumber
                    : simpleFileName;
        }
    }

    /**
     * Cài đặt phím tắt toàn cục ({@code Ctrl+Shift+I}, {@code Cmd+Shift+I}, {@code F12}, {@code Esc}).
     * An toàn khi gọi nhiều lần hoặc trong môi trường headless.
     */
    public static void installGlobally() {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        if (!DA_CAI_DAT.compareAndSet(false, true)) {
            return;
        }
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(event -> {
            if (event.getID() != KeyEvent.KEY_PRESSED) {
                return false;
            }
            if (hoatDongThanhVien && event.getKeyCode() == KeyEvent.VK_ESCAPE) {
                deactivate();
                return true;
            }
            if (isToggleShortcut(event)) {
                toggle();
                return true;
            }
            return false;
        });
    }

    // Kiểm tra xem có phải bật tắt phím tắt
    static boolean isToggleShortcut(KeyEvent event) {
        int ma = event.getKeyCode();
        if (ma == KeyEvent.VK_F12 && !event.isAltDown() && !event.isControlDown() && !event.isMetaDown()) {
            return true;
        }
        boolean dangGiuCtrlHoacMeta = event.isControlDown() || event.isMetaDown();
        return ma == KeyEvent.VK_I && dangGiuCtrlHoacMeta && event.isShiftDown() && !event.isAltDown();
    }

    /**
     * Bật/tắt chế độ soi trên cửa sổ đang focus.
     */
    public static void toggle() {
        if (hoatDongThanhVien) {
            deactivate();
        } else {
            activateOnActiveWindow();
        }
    }

    // Kiểm tra xem có phải đang hoạt động
    public static boolean isActive() {
        return hoatDongThanhVien;
    }

    // Bật chế độ khi đang hoạt động cửa sổ
    private static void activateOnActiveWindow() {
        Window cuaSo = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (!(cuaSo instanceof RootPaneContainer khungChua)) {
            return;
        }
        deactivate();

        khungChuaHoatDong = khungChua;
        lopPhuTruoc = khungChua.getGlassPane();
        lopPhuTruocHienThi = lopPhuTruoc != null && lopPhuTruoc.isVisible();

        cmpCongCuPhatTrienGiaoDienKiemTraHoatDongLopPhu = new InspectorOverlay(khungChua);
        khungChua.setGlassPane(cmpCongCuPhatTrienGiaoDienKiemTraHoatDongLopPhu);
        cmpCongCuPhatTrienGiaoDienKiemTraHoatDongLopPhu.setVisible(true);
        hoatDongThanhVien = true;
    }

    // Tắt chế độ
    public static void deactivate() {
        if (!hoatDongThanhVien) {
            return;
        }
        hoatDongThanhVien = false;
        if (khungChuaHoatDong != null) {
            if (lopPhuTruoc != null) {
                khungChuaHoatDong.setGlassPane(lopPhuTruoc);
                lopPhuTruoc.setVisible(lopPhuTruocHienThi);
            } else if (cmpCongCuPhatTrienGiaoDienKiemTraHoatDongLopPhu != null) {
                cmpCongCuPhatTrienGiaoDienKiemTraHoatDongLopPhu.setVisible(false);
            }
        }
        khungChuaHoatDong = null;
        lopPhuTruoc = null;
        lopPhuTruocHienThi = false;
        cmpCongCuPhatTrienGiaoDienKiemTraHoatDongLopPhu = null;
    }

    /**
     * Phân tích một component để truy ngược tên file {@code .java}, tên biến, đúng số dòng code và chuỗi cha-con.
     */
    public static InspectionResult inspectComponent(Component target) {
        if (target == null) {
            return new InspectionResult(
                    "(Không xác định)", "", "", "", -1, "null", "", "",
                    List.of(), List.of(), List.of(), List.of()
            );
        }

        List<String> ungDungCacToTien = new ArrayList<>();
        List<Component> ungDungToTienCacTheHien = new ArrayList<>();
        List<String> dayDuPhanCap = new ArrayList<>();
        String lopChuGanNhat = null;

        Component hienTai = target;
        while (hienTai != null) {
            String thoTenLop = hienTai.getClass().getName();
            String lopCapCaoNhat = toTopLevelClassName(thoTenLop);
            dayDuPhanCap.add(buildHierarchyLabel(hienTai, thoTenLop));

            if (lopCapCaoNhat.startsWith(TIEN_TO_GOI_UNG_DUNG)) {
                if (lopChuGanNhat == null) {
                    lopChuGanNhat = lopCapCaoNhat;
                }
                if (!ungDungCacToTien.contains(lopCapCaoNhat)) {
                    ungDungCacToTien.add(lopCapCaoNhat);
                    ungDungToTienCacTheHien.add(hienTai);
                }
            }
            hienTai = hienTai.getParent();
        }

        List<String> boLangNgheCacChuSoHuu = extractListenerOwners(target);
        if (lopChuGanNhat == null && !boLangNgheCacChuSoHuu.isEmpty()) {
            lopChuGanNhat = boLangNgheCacChuSoHuu.get(0);
        }

        // Dùng reflection tìm tên biến (field) giữ component này trong các màn hình cha
        FieldMatch truongKetQuaKhop = findHoldingField(target, ungDungToTienCacTheHien);
        String tenTruong = truongKetQuaKhop != null ? truongKetQuaKhop.fieldName() : "";
        if (truongKetQuaKhop != null && truongKetQuaKhop.ownerClassName().startsWith(TIEN_TO_GOI_UNG_DUNG)) {
            lopChuGanNhat = truongKetQuaKhop.ownerClassName();
        }

        String donGianTenTep = lopChuGanNhat != null
                ? simpleClassName(lopChuGanNhat) + ".java"
                : simpleClassName(toTopLevelClassName(target.getClass().getName())) + ".java";
        String duongDanTuongDoiMaNguon = lopChuGanNhat != null
                ? toSourceRelativePath(lopChuGanNhat)
                : "";
        String vanBanThanhPhan = extractText(target);
        String tenThanhPhan = target.getName() != null ? target.getName() : "";

        // Tìm đúng số dòng trong file .java (cả màn hình chính và các class gắn listener)
        List<SourceMatch> matches = findSourceMatches(
                lopChuGanNhat, boLangNgheCacChuSoHuu, ungDungCacToTien, tenTruong, vanBanThanhPhan, tenThanhPhan);
        int chinhDongChiTiet = matches.isEmpty() ? -1 : matches.get(0).lineNumber();
        if (!matches.isEmpty()) {
            SourceMatch chinh = matches.get(0);
            donGianTenTep = chinh.fileName();
            duongDanTuongDoiMaNguon = chinh.relativePath();
        }

        return new InspectionResult(
                donGianTenTep,
                duongDanTuongDoiMaNguon,
                lopChuGanNhat != null ? lopChuGanNhat : target.getClass().getName(),
                tenTruong,
                chinhDongChiTiet,
                target.getClass().getSimpleName().isEmpty()
                        ? target.getClass().getName()
                        : target.getClass().getSimpleName(),
                vanBanThanhPhan,
                tenThanhPhan,
                matches,
                boLangNgheCacChuSoHuu,
                ungDungCacToTien,
                dayDuPhanCap
        );
    }

    private record FieldMatch(String ownerClassName, String fieldName) {}

    // Tìm holding ô nhập
    private static FieldMatch findHoldingField(Component target, List<Component> appAncestorInstances) {
        for (Component toTien : appAncestorInstances) {
            if (toTien == target) {
                continue;
            }
            Class<?> cls = toTien.getClass();
            while (cls != null && toTopLevelClassName(cls.getName()).startsWith(TIEN_TO_GOI_UNG_DUNG)) {
                for (Field truong : cls.getDeclaredFields()) {
                    if (!Component.class.isAssignableFrom(truong.getType()) && truong.getType() != Object.class) {
                        continue;
                    }
                    try {
                        truong.setAccessible(true);
                        if (truong.get(toTien) == target) {
                            return new FieldMatch(toTopLevelClassName(cls.getName()), truong.getName());
                        }
                    } catch (Exception ignored) {
                    }
                }
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    // Tìm mã nguồn matches
    static List<SourceMatch> findSourceMatches(
            String primaryOwnerClass,
            List<String> listenerOwners,
            List<String> appAncestors,
            String fieldName,
            String componentText,
            String componentName) {
        Set<String> cacLopUngVien = new LinkedHashSet<>();
        if (primaryOwnerClass != null && primaryOwnerClass.startsWith(TIEN_TO_GOI_UNG_DUNG)) {
            cacLopUngVien.add(primaryOwnerClass);
        }
        cacLopUngVien.addAll(listenerOwners);
        cacLopUngVien.addAll(appAncestors);

        List<SourceMatch> hanhDongCacKetQuaKhop = new ArrayList<>();
        List<SourceMatch> vanBanCacKetQuaKhop = new ArrayList<>();
        List<SourceMatch> truongCacKetQuaKhop = new ArrayList<>();

        for (String cls : cacLopUngVien) {
            String duongDanQuanHe = toSourceRelativePath(cls);
            Path daXacDinh = resolveSourceFile(duongDanQuanHe);
            if (daXacDinh == null) {
                continue;
            }
            String tenTep = simpleClassName(cls) + ".java";
            scanSourceFile(daXacDinh, tenTep, duongDanQuanHe, fieldName, componentText, componentName,
                    hanhDongCacKetQuaKhop, vanBanCacKetQuaKhop, truongCacKetQuaKhop);
        }

        List<SourceMatch> daChiDinh = new ArrayList<>();
        daChiDinh.addAll(hanhDongCacKetQuaKhop);
        daChiDinh.addAll(vanBanCacKetQuaKhop);
        daChiDinh.addAll(truongCacKetQuaKhop);
        return daChiDinh;
    }

    // Xử lý scan mã nguồn tệp tin
    static void scanSourceFile(
            Path filePath,
            String fileName,
            String relPath,
            String fieldName,
            String componentText,
            String componentName,
            List<SourceMatch> actionMatches,
            List<SourceMatch> textMatches,
            List<SourceMatch> fieldMatches) {
        List<String> cacDongChiTiet;
        try {
            cacDongChiTiet = Files.readAllLines(filePath, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return;
        }

        boolean coTruong = fieldName != null && !fieldName.isBlank();
        boolean coVanBan = componentText != null && componentText.length() >= 2
                && !componentText.startsWith("JTable (");
        boolean coTen = componentName != null && !componentName.isBlank();

        for (int i = 0; i < cacDongChiTiet.size(); i++) {
            String tho = cacDongChiTiet.get(i);
            String trimmed = tho.trim();
            int dongChiTietNo = i + 1;

            if (coTruong && containsIdentifier(trimmed, fieldName)) {
                if (trimmed.contains("addActionListener") || trimmed.contains("addMouseListener")
                        || trimmed.contains("addChangeListener") || trimmed.contains("addItemListener")) {
                    actionMatches.add(new SourceMatch(fileName, relPath, dongChiTietNo, "Gắn sự kiện", trimmed));
                } else if (fieldMatches.size() < 5) {
                    fieldMatches.add(new SourceMatch(fileName, relPath, dongChiTietNo, "Khai báo / dùng biến", trimmed));
                }
            }

            if (coVanBan && trimmed.contains("\"" + componentText + "\"")) {
                textMatches.add(new SourceMatch(fileName, relPath, dongChiTietNo, "Tạo nút / nhãn", trimmed));
            } else if (coTen && trimmed.contains("\"" + componentName + "\"")) {
                textMatches.add(new SourceMatch(fileName, relPath, dongChiTietNo, "Đặt tên component", trimmed));
            }
        }
    }

    // Xử lý contains identifier
    private static boolean containsIdentifier(String line, String identifier) {
        int idx = line.indexOf(identifier);
        while (idx >= 0) {
            boolean traiDongY = idx == 0 || !Character.isJavaIdentifierPart(line.charAt(idx - 1));
            int ketThuc = idx + identifier.length();
            boolean phaiDongY = ketThuc == line.length() || !Character.isJavaIdentifierPart(line.charAt(ketThuc));
            if (traiDongY && phaiDongY) {
                return true;
            }
            idx = line.indexOf(identifier, idx + 1);
        }
        return false;
    }

    // Xác định mã nguồn tệp tin
    static Path resolveSourceFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        String duongDanKiemThuQuanHe = relativePath.replace("/src/main/java/", "/src/test/java/");
        Path dir = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        for (int doSau = 0; doSau < 6 && dir != null; doSau++) {
            for (String ungVien : List.of(relativePath, "desktop/" + relativePath, duongDanKiemThuQuanHe, "desktop/" + duongDanKiemThuQuanHe)) {
                Path p = dir.resolve(ungVien);
                if (Files.isRegularFile(p)) {
                    return p;
                }
            }
            dir = dir.getParent();
        }
        return null;
    }

    // Chuyển sang nổi bật mức lớp tên
    static String toTopLevelClassName(String className) {
        if (className == null) {
            return "";
        }
        int viTriDauDoLa = className.indexOf('$');
        return viTriDauDoLa >= 0 ? className.substring(0, viTriDauDoLa) : className;
    }

    // Xử lý đơn giản lớp tên
    static String simpleClassName(String fullClassName) {
        if (fullClassName == null || fullClassName.isEmpty()) {
            return "";
        }
        int dauChamChiSo = fullClassName.lastIndexOf('.');
        return dauChamChiSo >= 0 ? fullClassName.substring(dauChamChiSo + 1) : fullClassName;
    }

    // Chuyển sang mã nguồn tương đối đường dẫn
    static String toSourceRelativePath(String topLevelClassName) {
        if (topLevelClassName == null || topLevelClassName.isEmpty()) {
            return "";
        }
        String thuMucPhanHe;
        if (topLevelClassName.startsWith("vn.clinicmanagement.desktop.")) {
            thuMucPhanHe = "clinic-desktop";
        } else if (topLevelClassName.startsWith("vn.clinicmanagement.application.")) {
            thuMucPhanHe = "clinic-application";
        } else if (topLevelClassName.startsWith("vn.clinicmanagement.domain.")) {
            thuMucPhanHe = "clinic-domain";
        } else if (topLevelClassName.startsWith("vn.clinicmanagement.infrastructure.")) {
            thuMucPhanHe = "clinic-infrastructure";
        } else {
            return topLevelClassName.replace('.', '/') + ".java";
        }
        return thuMucPhanHe + "/src/main/java/" + topLevelClassName.replace('.', '/') + ".java";
    }

    // Trích xuất bộ lắng nghe sự kiện owners
    private static List<String> extractListenerOwners(Component target) {
        Set<String> cacChuSoHuu = new LinkedHashSet<>();
        if (target instanceof AbstractButton btnCongCuPhatTrienGiaoDienKiemTraDieuKhien2) {
            for (ActionListener boLangNghe : btnCongCuPhatTrienGiaoDienKiemTraDieuKhien2.getActionListeners()) {
                addAppClassOwner(cacChuSoHuu, boLangNghe.getClass().getName());
            }
        }
        for (var boLangNghe : target.getMouseListeners()) {
            addAppClassOwner(cacChuSoHuu, boLangNghe.getClass().getName());
        }
        return new ArrayList<>(cacChuSoHuu);
    }

    // Thêm app lớp chủ sở hữu
    private static void addAppClassOwner(Set<String> owners, String listenerClassName) {
        String tren = toTopLevelClassName(listenerClassName);
        if (tren.startsWith(TIEN_TO_GOI_UNG_DUNG) && !tren.equals(DevUiInspector.class.getName())) {
            owners.add(tren);
        }
    }

    // Trích xuất nội dung chữ
    private static String extractText(Component target) {
        if (target instanceof AbstractButton btnCongCuPhatTrienGiaoDienKiemTraDieuKhien) {
            return safeTrim(btnCongCuPhatTrienGiaoDienKiemTraDieuKhien.getText());
        }
        if (target instanceof JLabel lblCongCuPhatTrienGiaoDienKiemTraThongTin2) {
            return safeTrim(lblCongCuPhatTrienGiaoDienKiemTraThongTin2.getText());
        }
        if (target instanceof JTextComponent txtCongCuPhatTrienGiaoDienKiemTraVanBanPhan2) {
            String giaTri = safeTrim(txtCongCuPhatTrienGiaoDienKiemTraVanBanPhan2.getText());
            return giaTri.length() > 60 ? giaTri.substring(0, 60) + "..." : giaTri;
        }
        if (target instanceof JTabbedPane tabCongCuPhatTrienGiaoDienKiemTraThe) {
            int idx = tabCongCuPhatTrienGiaoDienKiemTraThe.getSelectedIndex();
            return idx >= 0 ? safeTrim(tabCongCuPhatTrienGiaoDienKiemTraThe.getTitleAt(idx)) : "";
        }
        if (target instanceof JTable tblCongCuPhatTrienGiaoDienKiemTraBang) {
            return "JTable (" + tblCongCuPhatTrienGiaoDienKiemTraBang.getRowCount() + " dòng, " + tblCongCuPhatTrienGiaoDienKiemTraBang.getColumnCount() + " cột)";
        }
        return "";
    }

    // Dựng cấu trúc phân cấp nhãn
    private static String buildHierarchyLabel(Component c, String rawClassName) {
        String donGian = simpleClassName(rawClassName);
        String vanBan = extractText(c);
        String ten = c.getName();
        StringBuilder sb = new StringBuilder(donGian);
        if (ten != null && !ten.isBlank()) {
            sb.append(" [name=").append(ten).append("]");
        }
        if (!vanBan.isEmpty()) {
            sb.append(" \"").append(vanBan).append("\"");
        }
        return sb.toString();
    }

    // Lấy giá trị an toàn trim
    private static String safeTrim(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
    }

    // Hiển thị inspection hộp thoại
    private static void showInspectionDialog(Window ownerWindow, InspectionResult result) {
        logToConsole(result);

        JDialog hopThoai = new JDialog(ownerWindow, "Dev UI Inspector — " + result.fileAndLine(),
                Dialog.ModalityType.APPLICATION_MODAL);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel pnlCongCuPhatTrienGiaoDienKiemTraGoc = new JPanel(new BorderLayout(10, 10));
        pnlCongCuPhatTrienGiaoDienKiemTraGoc.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel pnlCongCuPhatTrienGiaoDienKiemTraThongTin = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int dong = 0;
        addInfoRow(pnlCongCuPhatTrienGiaoDienKiemTraThongTin, gbc, dong++, "File & Dòng code:", result.fileAndLine(), true);
        addInfoRow(pnlCongCuPhatTrienGiaoDienKiemTraThongTin, gbc, dong++, "Đường dẫn:", result.sourceRelativePath().isEmpty()
                ? result.ownerClassName() : result.sourceRelativePath(), false);
        if (!result.fieldName().isEmpty()) {
            addInfoRow(pnlCongCuPhatTrienGiaoDienKiemTraThongTin, gbc, dong++, "Tên biến trong code:", result.fieldName(), false);
        }
        addInfoRow(pnlCongCuPhatTrienGiaoDienKiemTraThongTin, gbc, dong++, "Thành phần:", result.componentType()
                + (result.componentText().isEmpty() ? "" : "  —  \"" + result.componentText() + "\""), false);
        if (!result.listenerOwners().isEmpty()) {
            List<String> boLangNgheCacTep = result.listenerOwners().stream()
                    .map(c -> simpleClassName(c) + ".java")
                    .toList();
            addInfoRow(pnlCongCuPhatTrienGiaoDienKiemTraThongTin, gbc, dong++, "Nơi xử lý sự kiện:", String.join(", ", boLangNgheCacTep), false);
        }

        pnlCongCuPhatTrienGiaoDienKiemTraGoc.add(pnlCongCuPhatTrienGiaoDienKiemTraThongTin, BorderLayout.NORTH);

        StringBuilder cacChiTiet = new StringBuilder();
        cacChiTiet.append("VỊ TRÍ CHÍNH XÁC TRONG CODE (DÁN VÀO CMD+P / SHIFT+SHIFT ĐỂ NHẢY TỚI NGAY)\n");
        if (result.sourceMatches().isEmpty()) {
            cacChiTiet.append("  (Không tìm thấy file mã nguồn cục bộ để đọc số dòng — hãy mở file trên và Cmd+F chữ nút)\n");
        } else {
            for (SourceMatch m : result.sourceMatches()) {
                cacChiTiet.append("  • [").append(m.kind()).append("] ")
                        .append(m.fileAndLine()).append("\n")
                        .append("      ").append(m.codeLine()).append("\n");
            }
        }

        cacChiTiet.append("\nCÁC FILE MÀN HÌNH DỰ ÁN (TỪ GẦN NHẤT → NGOÀI CÙNG)\n");
        if (result.appAncestors().isEmpty()) {
            cacChiTiet.append("  (Không thuộc package vn.clinicmanagement.*)\n");
        } else {
            for (int i = 0; i < result.appAncestors().size(); i++) {
                String cls = result.appAncestors().get(i);
                cacChiTiet.append("  ").append(i + 1).append(". ")
                        .append(simpleClassName(cls)).append(".java")
                        .append("  (").append(toSourceRelativePath(cls)).append(")\n");
            }
        }

        JTextArea txaCongCuPhatTrienGiaoDienKiemTraVanBanVung = new JTextArea(cacChiTiet.toString(), 14, 72);
        txaCongCuPhatTrienGiaoDienKiemTraVanBanVung.setEditable(false);
        txaCongCuPhatTrienGiaoDienKiemTraVanBanVung.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        txaCongCuPhatTrienGiaoDienKiemTraVanBanVung.setCaretPosition(0);
        pnlCongCuPhatTrienGiaoDienKiemTraGoc.add(new JScrollPane(txaCongCuPhatTrienGiaoDienKiemTraVanBanVung), BorderLayout.CENTER);

        JPanel pnlCongCuPhatTrienGiaoDienKiemTraHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

        JButton btnCongCuPhatTrienGiaoDienKiemTraSaoChepTepDong = new JButton("Copy File:Dòng");
        btnCongCuPhatTrienGiaoDienKiemTraSaoChepTepDong.addActionListener(e -> {
            copyToClipboard(result.fileAndLine());
            btnCongCuPhatTrienGiaoDienKiemTraSaoChepTepDong.setText("Đã copy!");
        });

        JButton btnCongCuPhatTrienGiaoDienKiemTraSaoChepDuongDan = new JButton("Copy đường dẫn");
        btnCongCuPhatTrienGiaoDienKiemTraSaoChepDuongDan.setEnabled(!result.sourceRelativePath().isEmpty());
        btnCongCuPhatTrienGiaoDienKiemTraSaoChepDuongDan.addActionListener(e -> {
            String dich = result.primaryLineNumber() > 0
                    ? result.sourceRelativePath() + ":" + result.primaryLineNumber()
                    : result.sourceRelativePath();
            copyToClipboard(dich);
            btnCongCuPhatTrienGiaoDienKiemTraSaoChepDuongDan.setText("Đã copy!");
        });

        JButton btnCongCuPhatTrienGiaoDienKiemTraSaoChepChuNutNhan = new JButton("Copy chữ nút/nhãn");
        btnCongCuPhatTrienGiaoDienKiemTraSaoChepChuNutNhan.setEnabled(!result.componentText().isEmpty());
        btnCongCuPhatTrienGiaoDienKiemTraSaoChepChuNutNhan.addActionListener(e -> {
            copyToClipboard(result.componentText());
            btnCongCuPhatTrienGiaoDienKiemTraSaoChepChuNutNhan.setText("Đã copy!");
        });

        JButton btnCongCuPhatTrienGiaoDienKiemTraDong = new JButton("Đóng");
        btnCongCuPhatTrienGiaoDienKiemTraDong.addActionListener(e -> hopThoai.dispose());

        JButton xemCayXuLy = new JButton("Xem cây xử lý đến DB");
        xemCayXuLy.addActionListener(e -> SourceFlowInspector.show(hopThoai, result));
        pnlCongCuPhatTrienGiaoDienKiemTraHanhDong.add(xemCayXuLy);
        pnlCongCuPhatTrienGiaoDienKiemTraHanhDong.add(btnCongCuPhatTrienGiaoDienKiemTraSaoChepTepDong);
        pnlCongCuPhatTrienGiaoDienKiemTraHanhDong.add(btnCongCuPhatTrienGiaoDienKiemTraSaoChepDuongDan);
        pnlCongCuPhatTrienGiaoDienKiemTraHanhDong.add(btnCongCuPhatTrienGiaoDienKiemTraSaoChepChuNutNhan);
        pnlCongCuPhatTrienGiaoDienKiemTraHanhDong.add(btnCongCuPhatTrienGiaoDienKiemTraDong);
        pnlCongCuPhatTrienGiaoDienKiemTraGoc.add(pnlCongCuPhatTrienGiaoDienKiemTraHanhDong, BorderLayout.SOUTH);

        hopThoai.setContentPane(pnlCongCuPhatTrienGiaoDienKiemTraGoc);
        hopThoai.pack();
        hopThoai.setLocationRelativeTo(ownerWindow);
        hopThoai.setVisible(true);
    }

    // Thêm thông tin dòng
    private static void addInfoRow(JPanel pnlCongCuPhatTrienGiaoDienKiemTraKhung, GridBagConstraints gbc, int row,
                                   String label, String value, boolean highlight) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        JLabel lblCongCuPhatTrienGiaoDienKiemTraThongTin = new JLabel(label);
        lblCongCuPhatTrienGiaoDienKiemTraThongTin.setFont(lblCongCuPhatTrienGiaoDienKiemTraThongTin.getFont().deriveFont(Font.BOLD));
        pnlCongCuPhatTrienGiaoDienKiemTraKhung.add(lblCongCuPhatTrienGiaoDienKiemTraThongTin, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        JTextField txtCongCuPhatTrienGiaoDienKiemTraTruong = new JTextField(value);
        txtCongCuPhatTrienGiaoDienKiemTraTruong.setEditable(false);
        txtCongCuPhatTrienGiaoDienKiemTraTruong.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        txtCongCuPhatTrienGiaoDienKiemTraTruong.setOpaque(false);
        if (highlight) {
            txtCongCuPhatTrienGiaoDienKiemTraTruong.setFont(txtCongCuPhatTrienGiaoDienKiemTraTruong.getFont().deriveFont(Font.BOLD, 14f));
            txtCongCuPhatTrienGiaoDienKiemTraTruong.setForeground(new Color(180, 35, 24));
        }
        pnlCongCuPhatTrienGiaoDienKiemTraKhung.add(txtCongCuPhatTrienGiaoDienKiemTraTruong, gbc);
    }

    // Sao chép đến bộ nhớ tạm
    private static void copyToClipboard(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
    }

    // Ghi nhật ký đến bảng điều khiển
    private static void logToConsole(InspectionResult result) {
        System.out.println("[Dev UI Inspector]");
        System.out.println("File: " + result.fileAndLine());
        if (!result.fieldName().isEmpty()) {
            System.out.println("Field: " + result.fieldName());
        }
        if (!result.sourceMatches().isEmpty()) {
            for (SourceMatch m : result.sourceMatches()) {
                // Định dạng giống Java stacktrace để IntelliJ / VS Code bấm thẳng vào là nhảy tới đúng dòng
                System.out.println("  -> [" + m.kind() + "] at " + result.ownerClassName()
                        + ".inspect(" + m.fileAndLine() + ")  // " + m.codeLine());
            }
        } else if (!result.sourceRelativePath().isEmpty()) {
            System.out.println("Path: " + result.sourceRelativePath());
        }
        System.out.println("");
    }

    /**
     * Lớp phủ trong suốt vẽ khung viền đỏ quanh thành phần đang trỏ chuột.
     */
    private static final class InspectorOverlay extends JComponent {
        private final RootPaneContainer khungChuaThanhVien;
        private Component thanhPhanDaReChuot;
        private Rectangle daReChuotGioiHan;
        private Point chuotDiem;
        private String tongHopReChuot = "Chế độ soi UI (Click chọn • Esc tắt)";

        InspectorOverlay(RootPaneContainer container) {
            this.khungChuaThanhVien = container;
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));

            addMouseMotionListener(new MouseMotionAdapter() {
                // Xử lý khi người dùng di chuyển chuột
                @Override
                public void mouseMoved(MouseEvent e) {
                    updateHover(e.getPoint());
                }
            });

            addMouseListener(new MouseAdapter() {
                // Xử lý khi người dùng giữ chuột
                @Override
                public void mousePressed(MouseEvent e) {
                    e.consume();
                    if (SwingUtilities.isRightMouseButton(e)) {
                        deactivate();
                        return;
                    }
                    Component daChon = findTargetComponent(e.getPoint());
                    Window chuSoHuuCuaSo = (container instanceof Window w) ? w : null;
                    deactivate();
                    if (daChon != null) {
                        InspectionResult ketQua = inspectComponent(daChon);
                        SwingUtilities.invokeLater(() -> showInspectionDialog(chuSoHuuCuaSo, ketQua));
                    }
                }
            });
        }

        // Cập nhật di chuột
        private void updateHover(Point point) {
            this.chuotDiem = point;
            Component dich = findTargetComponent(point);
            this.thanhPhanDaReChuot = dich;
            if (dich != null && dich.isShowing()) {
                Point loc = SwingUtilities.convertPoint(dich, 0, 0, this);
                this.daReChuotGioiHan = new Rectangle(loc.x, loc.y, dich.getWidth(), dich.getHeight());
                String tenChuSoHuu = findQuickOwnerFileName(dich);
                String vanBan = extractText(dich);
                String vanBanPhan = vanBan.isEmpty() ? "" : " \"" + vanBan + "\"";
                this.tongHopReChuot = tenChuSoHuu + "  •  " + dich.getClass().getSimpleName() + vanBanPhan;
            } else {
                this.daReChuotGioiHan = null;
                this.tongHopReChuot = "Chế độ soi UI (Click chọn • Esc tắt)";
            }
            repaint();
        }

        // Tìm nhanh chủ sở hữu tệp tin tên
        private String findQuickOwnerFileName(Component target) {
            Component c = target;
            while (c != null) {
                String tren = toTopLevelClassName(c.getClass().getName());
                if (tren.startsWith(TIEN_TO_GOI_UNG_DUNG)) {
                    return simpleClassName(tren) + ".java";
                }
                c = c.getParent();
            }
            return target.getClass().getSimpleName();
        }

        // Tìm đích thành phần giao diện
        private Component findTargetComponent(Point glassPoint) {
            JRootPane rpnCongCuPhatTrienGiaoDienKiemTraGocKhung = khungChuaThanhVien.getRootPane();
            if (rpnCongCuPhatTrienGiaoDienKiemTraGocKhung == null) {
                return null;
            }
            JLayeredPane lypCongCuPhatTrienGiaoDienKiemTraPhanLop = rpnCongCuPhatTrienGiaoDienKiemTraGocKhung.getLayeredPane();
            Point phanLopDiem = SwingUtilities.convertPoint(this, glassPoint, lypCongCuPhatTrienGiaoDienKiemTraPhanLop);
            Component deepest = SwingUtilities.getDeepestComponentAt(lypCongCuPhatTrienGiaoDienKiemTraPhanLop, phanLopDiem.x, phanLopDiem.y);
            if (deepest == this) {
                return null;
            }
            return deepest;
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                String bangThongBao = "DEV UI INSPECTOR — Di chuột & Click để xem đúng File & Dòng code  (Esc / Chuột phải để tắt)";
                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
                FontMetrics thongSoChuBangThongBao = g2.getFontMetrics();
                int bw = thongSoChuBangThongBao.stringWidth(bangThongBao) + 24;
                int bh = 26;
                int bx = Math.max(8, (getWidth() - bw) / 2);
                g2.setColor(new Color(24, 24, 27, 225));
                g2.fillRoundRect(bx, 6, bw, bh, 8, 8);
                g2.setColor(new Color(250, 204, 21));
                g2.drawString(bangThongBao, bx + 12, 6 + thongSoChuBangThongBao.getAscent() + 5);

                if (daReChuotGioiHan != null && thanhPhanDaReChuot != null) {
                    g2.setColor(new Color(220, 38, 38, 45));
                    g2.fillRect(daReChuotGioiHan.x, daReChuotGioiHan.y, daReChuotGioiHan.width, daReChuotGioiHan.height);

                    g2.setColor(new Color(220, 38, 38, 230));
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRect(daReChuotGioiHan.x, daReChuotGioiHan.y,
                            Math.max(1, daReChuotGioiHan.width - 1),
                            Math.max(1, daReChuotGioiHan.height - 1));
                }

                if (chuotDiem != null && tongHopReChuot != null) {
                    FontMetrics fm = g2.getFontMetrics();
                    int tw = fm.stringWidth(tongHopReChuot) + 18;
                    int th = 24;
                    int giaoDich = chuotDiem.x + 14;
                    int ty = chuotDiem.y + 18;
                    if (giaoDich + tw > getWidth() - 8) {
                        giaoDich = Math.max(8, chuotDiem.x - tw - 12);
                    }
                    if (ty + th > getHeight() - 8) {
                        ty = Math.max(36, chuotDiem.y - th - 12);
                    }
                    g2.setColor(new Color(17, 24, 39, 235));
                    g2.fillRoundRect(giaoDich, ty, tw, th, 6, 6);
                    g2.setColor(Color.WHITE);
                    g2.drawString(tongHopReChuot, giaoDich + 9, ty + fm.getAscent() + 4);
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
