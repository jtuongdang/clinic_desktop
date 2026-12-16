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

    private static final String APP_PACKAGE_PREFIX = "vn.clinicmanagement.";
    private static final AtomicBoolean INSTALLED = new AtomicBoolean(false);

    private static boolean active = false;
    private static RootPaneContainer activeContainer;
    private static Component previousGlassPane;
    private static boolean previousGlassPaneVisible;
    private static InspectorOverlay activeOverlay;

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
        if (!INSTALLED.compareAndSet(false, true)) {
            return;
        }
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(event -> {
            if (event.getID() != KeyEvent.KEY_PRESSED) {
                return false;
            }
            if (active && event.getKeyCode() == KeyEvent.VK_ESCAPE) {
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
        int code = event.getKeyCode();
        if (code == KeyEvent.VK_F12 && !event.isAltDown() && !event.isControlDown() && !event.isMetaDown()) {
            return true;
        }
        boolean ctrlOrMeta = event.isControlDown() || event.isMetaDown();
        return code == KeyEvent.VK_I && ctrlOrMeta && event.isShiftDown() && !event.isAltDown();
    }

    /**
     * Bật/tắt chế độ soi trên cửa sổ đang focus.
     */
    public static void toggle() {
        if (active) {
            deactivate();
        } else {
            activateOnActiveWindow();
        }
    }

    // Kiểm tra xem có phải đang hoạt động
    public static boolean isActive() {
        return active;
    }

    // Bật chế độ khi đang hoạt động cửa sổ
    private static void activateOnActiveWindow() {
        Window window = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (!(window instanceof RootPaneContainer container)) {
            return;
        }
        deactivate();

        activeContainer = container;
        previousGlassPane = container.getGlassPane();
        previousGlassPaneVisible = previousGlassPane != null && previousGlassPane.isVisible();

        activeOverlay = new InspectorOverlay(container);
        container.setGlassPane(activeOverlay);
        activeOverlay.setVisible(true);
        active = true;
    }

    // Tắt chế độ
    public static void deactivate() {
        if (!active) {
            return;
        }
        active = false;
        if (activeContainer != null) {
            if (previousGlassPane != null) {
                activeContainer.setGlassPane(previousGlassPane);
                previousGlassPane.setVisible(previousGlassPaneVisible);
            } else if (activeOverlay != null) {
                activeOverlay.setVisible(false);
            }
        }
        activeContainer = null;
        previousGlassPane = null;
        previousGlassPaneVisible = false;
        activeOverlay = null;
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

        List<String> appAncestors = new ArrayList<>();
        List<Component> appAncestorInstances = new ArrayList<>();
        List<String> fullHierarchy = new ArrayList<>();
        String nearestOwnerClass = null;

        Component current = target;
        while (current != null) {
            String rawClassName = current.getClass().getName();
            String topLevelClass = toTopLevelClassName(rawClassName);
            fullHierarchy.add(buildHierarchyLabel(current, rawClassName));

            if (topLevelClass.startsWith(APP_PACKAGE_PREFIX)) {
                if (nearestOwnerClass == null) {
                    nearestOwnerClass = topLevelClass;
                }
                if (!appAncestors.contains(topLevelClass)) {
                    appAncestors.add(topLevelClass);
                    appAncestorInstances.add(current);
                }
            }
            current = current.getParent();
        }

        List<String> listenerOwners = extractListenerOwners(target);
        if (nearestOwnerClass == null && !listenerOwners.isEmpty()) {
            nearestOwnerClass = listenerOwners.get(0);
        }

        // Dùng reflection tìm tên biến (field) giữ component này trong các màn hình cha
        FieldMatch fieldMatch = findHoldingField(target, appAncestorInstances);
        String fieldName = fieldMatch != null ? fieldMatch.fieldName() : "";
        if (fieldMatch != null && fieldMatch.ownerClassName().startsWith(APP_PACKAGE_PREFIX)) {
            nearestOwnerClass = fieldMatch.ownerClassName();
        }

        String simpleFileName = nearestOwnerClass != null
                ? simpleClassName(nearestOwnerClass) + ".java"
                : simpleClassName(toTopLevelClassName(target.getClass().getName())) + ".java";
        String sourceRelativePath = nearestOwnerClass != null
                ? toSourceRelativePath(nearestOwnerClass)
                : "";
        String componentText = extractText(target);
        String componentName = target.getName() != null ? target.getName() : "";

        // Tìm đúng số dòng trong file .java (cả màn hình chính và các class gắn listener)
        List<SourceMatch> matches = findSourceMatches(
                nearestOwnerClass, listenerOwners, appAncestors, fieldName, componentText, componentName);
        int primaryLine = matches.isEmpty() ? -1 : matches.get(0).lineNumber();
        if (!matches.isEmpty()) {
            SourceMatch primary = matches.get(0);
            simpleFileName = primary.fileName();
            sourceRelativePath = primary.relativePath();
        }

        return new InspectionResult(
                simpleFileName,
                sourceRelativePath,
                nearestOwnerClass != null ? nearestOwnerClass : target.getClass().getName(),
                fieldName,
                primaryLine,
                target.getClass().getSimpleName().isEmpty()
                        ? target.getClass().getName()
                        : target.getClass().getSimpleName(),
                componentText,
                componentName,
                matches,
                listenerOwners,
                appAncestors,
                fullHierarchy
        );
    }

    private record FieldMatch(String ownerClassName, String fieldName) {}

    // Tìm holding ô nhập
    private static FieldMatch findHoldingField(Component target, List<Component> appAncestorInstances) {
        for (Component ancestor : appAncestorInstances) {
            if (ancestor == target) {
                continue;
            }
            Class<?> cls = ancestor.getClass();
            while (cls != null && toTopLevelClassName(cls.getName()).startsWith(APP_PACKAGE_PREFIX)) {
                for (Field field : cls.getDeclaredFields()) {
                    if (!Component.class.isAssignableFrom(field.getType()) && field.getType() != Object.class) {
                        continue;
                    }
                    try {
                        field.setAccessible(true);
                        if (field.get(ancestor) == target) {
                            return new FieldMatch(toTopLevelClassName(cls.getName()), field.getName());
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
        Set<String> candidateClasses = new LinkedHashSet<>();
        if (primaryOwnerClass != null && primaryOwnerClass.startsWith(APP_PACKAGE_PREFIX)) {
            candidateClasses.add(primaryOwnerClass);
        }
        candidateClasses.addAll(listenerOwners);
        candidateClasses.addAll(appAncestors);

        List<SourceMatch> actionMatches = new ArrayList<>();
        List<SourceMatch> textMatches = new ArrayList<>();
        List<SourceMatch> fieldMatches = new ArrayList<>();

        for (String cls : candidateClasses) {
            String relPath = toSourceRelativePath(cls);
            Path resolved = resolveSourceFile(relPath);
            if (resolved == null) {
                continue;
            }
            String fileName = simpleClassName(cls) + ".java";
            scanSourceFile(resolved, fileName, relPath, fieldName, componentText, componentName,
                    actionMatches, textMatches, fieldMatches);
        }

        List<SourceMatch> ordered = new ArrayList<>();
        ordered.addAll(actionMatches);
        ordered.addAll(textMatches);
        ordered.addAll(fieldMatches);
        return ordered;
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
        List<String> lines;
        try {
            lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return;
        }

        boolean hasField = fieldName != null && !fieldName.isBlank();
        boolean hasText = componentText != null && componentText.length() >= 2
                && !componentText.startsWith("JTable (");
        boolean hasName = componentName != null && !componentName.isBlank();

        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            String trimmed = raw.trim();
            int lineNo = i + 1;

            if (hasField && containsIdentifier(trimmed, fieldName)) {
                if (trimmed.contains("addActionListener") || trimmed.contains("addMouseListener")
                        || trimmed.contains("addChangeListener") || trimmed.contains("addItemListener")) {
                    actionMatches.add(new SourceMatch(fileName, relPath, lineNo, "Gắn sự kiện", trimmed));
                } else if (fieldMatches.size() < 5) {
                    fieldMatches.add(new SourceMatch(fileName, relPath, lineNo, "Khai báo / dùng biến", trimmed));
                }
            }

            if (hasText && trimmed.contains("\"" + componentText + "\"")) {
                textMatches.add(new SourceMatch(fileName, relPath, lineNo, "Tạo nút / nhãn", trimmed));
            } else if (hasName && trimmed.contains("\"" + componentName + "\"")) {
                textMatches.add(new SourceMatch(fileName, relPath, lineNo, "Đặt tên component", trimmed));
            }
        }
    }

    // Xử lý contains identifier
    private static boolean containsIdentifier(String line, String identifier) {
        int idx = line.indexOf(identifier);
        while (idx >= 0) {
            boolean leftOk = idx == 0 || !Character.isJavaIdentifierPart(line.charAt(idx - 1));
            int end = idx + identifier.length();
            boolean rightOk = end == line.length() || !Character.isJavaIdentifierPart(line.charAt(end));
            if (leftOk && rightOk) {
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
        String testRelPath = relativePath.replace("/src/main/java/", "/src/test/java/");
        Path dir = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        for (int depth = 0; depth < 6 && dir != null; depth++) {
            for (String candidate : List.of(relativePath, "desktop/" + relativePath, testRelPath, "desktop/" + testRelPath)) {
                Path p = dir.resolve(candidate);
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
        int dollarIdx = className.indexOf('$');
        return dollarIdx >= 0 ? className.substring(0, dollarIdx) : className;
    }

    // Xử lý đơn giản lớp tên
    static String simpleClassName(String fullClassName) {
        if (fullClassName == null || fullClassName.isEmpty()) {
            return "";
        }
        int dotIdx = fullClassName.lastIndexOf('.');
        return dotIdx >= 0 ? fullClassName.substring(dotIdx + 1) : fullClassName;
    }

    // Chuyển sang mã nguồn tương đối đường dẫn
    static String toSourceRelativePath(String topLevelClassName) {
        if (topLevelClassName == null || topLevelClassName.isEmpty()) {
            return "";
        }
        String moduleDir;
        if (topLevelClassName.startsWith("vn.clinicmanagement.desktop.")) {
            moduleDir = "clinic-desktop";
        } else if (topLevelClassName.startsWith("vn.clinicmanagement.application.")) {
            moduleDir = "clinic-application";
        } else if (topLevelClassName.startsWith("vn.clinicmanagement.domain.")) {
            moduleDir = "clinic-domain";
        } else if (topLevelClassName.startsWith("vn.clinicmanagement.infrastructure.")) {
            moduleDir = "clinic-infrastructure";
        } else {
            return topLevelClassName.replace('.', '/') + ".java";
        }
        return moduleDir + "/src/main/java/" + topLevelClassName.replace('.', '/') + ".java";
    }

    // Trích xuất bộ lắng nghe sự kiện owners
    private static List<String> extractListenerOwners(Component target) {
        Set<String> owners = new LinkedHashSet<>();
        if (target instanceof AbstractButton button) {
            for (ActionListener listener : button.getActionListeners()) {
                addAppClassOwner(owners, listener.getClass().getName());
            }
        }
        for (var listener : target.getMouseListeners()) {
            addAppClassOwner(owners, listener.getClass().getName());
        }
        return new ArrayList<>(owners);
    }

    // Thêm app lớp chủ sở hữu
    private static void addAppClassOwner(Set<String> owners, String listenerClassName) {
        String top = toTopLevelClassName(listenerClassName);
        if (top.startsWith(APP_PACKAGE_PREFIX) && !top.equals(DevUiInspector.class.getName())) {
            owners.add(top);
        }
    }

    // Trích xuất nội dung chữ
    private static String extractText(Component target) {
        if (target instanceof AbstractButton button) {
            return safeTrim(button.getText());
        }
        if (target instanceof JLabel label) {
            return safeTrim(label.getText());
        }
        if (target instanceof JTextComponent textComp) {
            String value = safeTrim(textComp.getText());
            return value.length() > 60 ? value.substring(0, 60) + "..." : value;
        }
        if (target instanceof JTabbedPane tabs) {
            int idx = tabs.getSelectedIndex();
            return idx >= 0 ? safeTrim(tabs.getTitleAt(idx)) : "";
        }
        if (target instanceof JTable table) {
            return "JTable (" + table.getRowCount() + " dòng, " + table.getColumnCount() + " cột)";
        }
        return "";
    }

    // Dựng cấu trúc phân cấp nhãn
    private static String buildHierarchyLabel(Component c, String rawClassName) {
        String simple = simpleClassName(rawClassName);
        String text = extractText(c);
        String name = c.getName();
        StringBuilder sb = new StringBuilder(simple);
        if (name != null && !name.isBlank()) {
            sb.append(" [name=").append(name).append("]");
        }
        if (!text.isEmpty()) {
            sb.append(" \"").append(text).append("\"");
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

        JDialog dialog = new JDialog(ownerWindow, "Dev UI Inspector — " + result.fileAndLine(),
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel infoPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addInfoRow(infoPanel, gbc, row++, "File & Dòng code:", result.fileAndLine(), true);
        addInfoRow(infoPanel, gbc, row++, "Đường dẫn:", result.sourceRelativePath().isEmpty()
                ? result.ownerClassName() : result.sourceRelativePath(), false);
        if (!result.fieldName().isEmpty()) {
            addInfoRow(infoPanel, gbc, row++, "Tên biến trong code:", result.fieldName(), false);
        }
        addInfoRow(infoPanel, gbc, row++, "Thành phần:", result.componentType()
                + (result.componentText().isEmpty() ? "" : "  —  \"" + result.componentText() + "\""), false);
        if (!result.listenerOwners().isEmpty()) {
            List<String> listenerFiles = result.listenerOwners().stream()
                    .map(c -> simpleClassName(c) + ".java")
                    .toList();
            addInfoRow(infoPanel, gbc, row++, "Nơi xử lý sự kiện:", String.join(", ", listenerFiles), false);
        }

        root.add(infoPanel, BorderLayout.NORTH);

        StringBuilder details = new StringBuilder();
        details.append("=== VỊ TRÍ CHÍNH XÁC TRONG CODE (DÁN VÀO CMD+P / SHIFT+SHIFT ĐỂ NHẢY TỚI NGAY) ===\n");
        if (result.sourceMatches().isEmpty()) {
            details.append("  (Không tìm thấy file mã nguồn cục bộ để đọc số dòng — hãy mở file trên và Cmd+F chữ nút)\n");
        } else {
            for (SourceMatch m : result.sourceMatches()) {
                details.append("  • [").append(m.kind()).append("] ")
                        .append(m.fileAndLine()).append("\n")
                        .append("      ").append(m.codeLine()).append("\n");
            }
        }

        details.append("\n=== CÁC FILE MÀN HÌNH DỰ ÁN (TỪ GẦN NHẤT → NGOÀI CÙNG) ===\n");
        if (result.appAncestors().isEmpty()) {
            details.append("  (Không thuộc package vn.clinicmanagement.*)\n");
        } else {
            for (int i = 0; i < result.appAncestors().size(); i++) {
                String cls = result.appAncestors().get(i);
                details.append("  ").append(i + 1).append(". ")
                        .append(simpleClassName(cls)).append(".java")
                        .append("  (").append(toSourceRelativePath(cls)).append(")\n");
            }
        }

        JTextArea textArea = new JTextArea(details.toString(), 14, 72);
        textArea.setEditable(false);
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        textArea.setCaretPosition(0);
        root.add(new JScrollPane(textArea), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

        JButton copyFileLineBtn = new JButton("Copy File:Dòng");
        copyFileLineBtn.addActionListener(e -> {
            copyToClipboard(result.fileAndLine());
            copyFileLineBtn.setText("Đã copy!");
        });

        JButton copyPathBtn = new JButton("Copy đường dẫn");
        copyPathBtn.setEnabled(!result.sourceRelativePath().isEmpty());
        copyPathBtn.addActionListener(e -> {
            String target = result.primaryLineNumber() > 0
                    ? result.sourceRelativePath() + ":" + result.primaryLineNumber()
                    : result.sourceRelativePath();
            copyToClipboard(target);
            copyPathBtn.setText("Đã copy!");
        });

        JButton copyTextBtn = new JButton("Copy chữ nút/nhãn");
        copyTextBtn.setEnabled(!result.componentText().isEmpty());
        copyTextBtn.addActionListener(e -> {
            copyToClipboard(result.componentText());
            copyTextBtn.setText("Đã copy!");
        });

        JButton closeBtn = new JButton("Đóng");
        closeBtn.addActionListener(e -> dialog.dispose());

        actions.add(copyFileLineBtn);
        actions.add(copyPathBtn);
        actions.add(copyTextBtn);
        actions.add(closeBtn);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(ownerWindow);
        dialog.setVisible(true);
    }

    // Thêm thông tin dòng
    private static void addInfoRow(JPanel panel, GridBagConstraints gbc, int row,
                                   String label, String value, boolean highlight) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        JLabel lbl = new JLabel(label);
        lbl.setFont(lbl.getFont().deriveFont(Font.BOLD));
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        JTextField field = new JTextField(value);
        field.setEditable(false);
        field.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        field.setOpaque(false);
        if (highlight) {
            field.setFont(field.getFont().deriveFont(Font.BOLD, 14f));
            field.setForeground(new Color(180, 35, 24));
        }
        panel.add(field, gbc);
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
        System.out.println("========== [Dev UI Inspector] ==========");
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
        System.out.println("========================================");
    }

    /**
     * Lớp phủ trong suốt vẽ khung viền đỏ quanh thành phần đang trỏ chuột.
     */
    private static final class InspectorOverlay extends JComponent {
        private final RootPaneContainer container;
        private Component hoveredComponent;
        private Rectangle hoveredBounds;
        private Point mousePoint;
        private String hoverSummary = "Chế độ soi UI (Click chọn • Esc tắt)";

        InspectorOverlay(RootPaneContainer container) {
            this.container = container;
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
                    Component picked = findTargetComponent(e.getPoint());
                    Window ownerWindow = (container instanceof Window w) ? w : null;
                    deactivate();
                    if (picked != null) {
                        InspectionResult result = inspectComponent(picked);
                        SwingUtilities.invokeLater(() -> showInspectionDialog(ownerWindow, result));
                    }
                }
            });
        }

        // Cập nhật di chuột
        private void updateHover(Point point) {
            this.mousePoint = point;
            Component target = findTargetComponent(point);
            this.hoveredComponent = target;
            if (target != null && target.isShowing()) {
                Point loc = SwingUtilities.convertPoint(target, 0, 0, this);
                this.hoveredBounds = new Rectangle(loc.x, loc.y, target.getWidth(), target.getHeight());
                String ownerName = findQuickOwnerFileName(target);
                String text = extractText(target);
                String textPart = text.isEmpty() ? "" : " \"" + text + "\"";
                this.hoverSummary = ownerName + "  •  " + target.getClass().getSimpleName() + textPart;
            } else {
                this.hoveredBounds = null;
                this.hoverSummary = "Chế độ soi UI (Click chọn • Esc tắt)";
            }
            repaint();
        }

        // Tìm nhanh chủ sở hữu tệp tin tên
        private String findQuickOwnerFileName(Component target) {
            Component c = target;
            while (c != null) {
                String top = toTopLevelClassName(c.getClass().getName());
                if (top.startsWith(APP_PACKAGE_PREFIX)) {
                    return simpleClassName(top) + ".java";
                }
                c = c.getParent();
            }
            return target.getClass().getSimpleName();
        }

        // Tìm đích thành phần giao diện
        private Component findTargetComponent(Point glassPoint) {
            JRootPane rootPane = container.getRootPane();
            if (rootPane == null) {
                return null;
            }
            JLayeredPane layeredPane = rootPane.getLayeredPane();
            Point layeredPoint = SwingUtilities.convertPoint(this, glassPoint, layeredPane);
            Component deepest = SwingUtilities.getDeepestComponentAt(layeredPane, layeredPoint.x, layeredPoint.y);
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

                String banner = "DEV UI INSPECTOR — Di chuột & Click để xem đúng File & Dòng code  (Esc / Chuột phải để tắt)";
                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
                FontMetrics fmBanner = g2.getFontMetrics();
                int bw = fmBanner.stringWidth(banner) + 24;
                int bh = 26;
                int bx = Math.max(8, (getWidth() - bw) / 2);
                g2.setColor(new Color(24, 24, 27, 225));
                g2.fillRoundRect(bx, 6, bw, bh, 8, 8);
                g2.setColor(new Color(250, 204, 21));
                g2.drawString(banner, bx + 12, 6 + fmBanner.getAscent() + 5);

                if (hoveredBounds != null && hoveredComponent != null) {
                    g2.setColor(new Color(220, 38, 38, 45));
                    g2.fillRect(hoveredBounds.x, hoveredBounds.y, hoveredBounds.width, hoveredBounds.height);

                    g2.setColor(new Color(220, 38, 38, 230));
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRect(hoveredBounds.x, hoveredBounds.y,
                            Math.max(1, hoveredBounds.width - 1),
                            Math.max(1, hoveredBounds.height - 1));
                }

                if (mousePoint != null && hoverSummary != null) {
                    FontMetrics fm = g2.getFontMetrics();
                    int tw = fm.stringWidth(hoverSummary) + 18;
                    int th = 24;
                    int tx = mousePoint.x + 14;
                    int ty = mousePoint.y + 18;
                    if (tx + tw > getWidth() - 8) {
                        tx = Math.max(8, mousePoint.x - tw - 12);
                    }
                    if (ty + th > getHeight() - 8) {
                        ty = Math.max(36, mousePoint.y - th - 12);
                    }
                    g2.setColor(new Color(17, 24, 39, 235));
                    g2.fillRoundRect(tx, ty, tw, th, 6, 6);
                    g2.setColor(Color.WHITE);
                    g2.drawString(hoverSummary, tx + 9, ty + fm.getAscent() + 4);
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
