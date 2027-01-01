package vn.clinicmanagement.desktop.modules.paraclinical.support;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Hộp thoại quản lý & xem Ảnh Kết Quả CĐHA (Siêu âm, X-quang, Nội soi, ECG...).
 * Lưu trực tiếp danh sách đường dẫn ảnh vào cột dbo.ChiDinhDichVu.danhSachHinhAnhUrl.
 */
public final class AnhKetQuaCdhaHopThoai extends JDialog {

    private record OrderOption(int id, String label, String imageUrls) {
        @Override public String toString() { return label; }
    }

    private final List<OrderOption> orders;
    private final java.util.function.BiPredicate<String, String> onApplyAiDraft;
    private final JComboBox<OrderOption> cboOrders = new JComboBox<>();
    private final JPanel pnlGallery = new JPanel(new GridLayout(0, 3, 10, 10));
    private final JLabel lblStatus = new JLabel(" ");
    private final List<String> currentPaths = new ArrayList<>();
    private int selectedIndex = -1;

    private static final Path UPLOAD_DIR = Path.of(System.getProperty("user.dir"), "uploads", "cdha");

    public static void moTheoLuotKham(Component parent, int visitId) {
        if (visitId <= 0) {
            JOptionPane.showMessageDialog(parent, "Vui lòng chọn bệnh nhân trước khi xem Ảnh kết quả.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<OrderOption> list = loadOrdersByVisit(visitId);
        if (list.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "Lượt khám này chưa có chỉ định CĐHA / Thăm dò nào.", "Ảnh kết quả", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(parent);
        new AnhKetQuaCdhaHopThoai(owner, "Ảnh Kết Quả CĐHA — Lượt khám #" + visitId, list, null).setVisible(true);
    }

    public static void moTheoChiDinh(Component parent, int orderId, String titleInfo) {
        moTheoChiDinh(parent, orderId, titleInfo, null);
    }

    public static void moTheoChiDinh(
            Component parent,
            int orderId,
            String titleInfo,
            java.util.function.BiPredicate<String, String> onApplyAiDraft) {
        if (orderId <= 0) {
            JOptionPane.showMessageDialog(parent, "Vui lòng chọn chỉ định CĐHA trước.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<OrderOption> list = loadSingleOrder(orderId);
        if (list.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "Không tìm thấy chỉ định #" + orderId + ".", "Ảnh kết quả", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(parent);
        String title = (titleInfo != null && !titleInfo.isBlank()) ? "Ảnh Kết Quả — " + titleInfo : "Ảnh Kết Quả CĐHA #" + orderId;
        new AnhKetQuaCdhaHopThoai(owner, title, list, onApplyAiDraft).setVisible(true);
    }

    private AnhKetQuaCdhaHopThoai(
            Window owner,
            String title,
            List<OrderOption> orders,
            java.util.function.BiPredicate<String, String> onApplyAiDraft) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.orders = new ArrayList<>(orders);
        this.onApplyAiDraft = onApplyAiDraft;

        setSize(820, 560);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(0, 8));
        getContentPane().setBackground(Color.WHITE);

        // Top bar: Order picker + Actions
        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setBackground(new Color(245, 248, 252));
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(180, 195, 215)),
                new EmptyBorder(8, 12, 8, 12)
        ));

        JPanel left = new JPanel(new BorderLayout(6, 0));
        left.setOpaque(false);
        JLabel lbl = new JLabel("Chỉ định CĐHA:");
        lbl.setFont(UngDungPhongChu.THAN_DAM);
        cboOrders.setFont(UngDungPhongChu.THAN);
        for (OrderOption o : this.orders) cboOrders.addItem(o);
        cboOrders.addActionListener(e -> loadSelectedOrderImages());
        left.add(lbl, BorderLayout.WEST);
        left.add(cboOrders, BorderLayout.CENTER);
        top.add(left, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        JButton btnAdd = new JButton("+ Thêm ảnh");
        btnAdd.setFont(UngDungPhongChu.THAN_DAM);
        btnAdd.setBackground(new Color(29, 110, 194));
        btnAdd.setForeground(Color.WHITE);
        btnAdd.setFocusPainted(false);
        btnAdd.addActionListener(e -> handleAddImages());

        JButton btnAi = new JButton("Phân tích AI (CXR)");
        btnAi.setFont(UngDungPhongChu.THAN_DAM);
        btnAi.setBackground(new Color(109, 40, 217));
        btnAi.setForeground(Color.WHITE);
        btnAi.setFocusPainted(false);
        btnAi.setToolTipText("Phân tích ảnh X-quang ngực bằng AI (U-Net++ & YOLOv11m)");
        btnAi.addActionListener(e -> handleAnalyzeSelectedWithAi(btnAi));

        JButton btnZoom = new JButton("Xem phóng to");
        btnZoom.setFont(UngDungPhongChu.THAN);
        btnZoom.setFocusPainted(false);
        btnZoom.addActionListener(e -> handleZoomSelected());

        JButton btnRemove = new JButton("Xóa ảnh");
        btnRemove.setFont(UngDungPhongChu.THAN);
        btnRemove.setForeground(new Color(185, 28, 28));
        btnRemove.setFocusPainted(false);
        btnRemove.addActionListener(e -> handleRemoveSelected());

        actions.add(btnAdd);
        actions.add(btnAi);
        actions.add(btnZoom);
        actions.add(btnRemove);
        top.add(actions, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // Center gallery
        pnlGallery.setBackground(Color.WHITE);
        pnlGallery.setBorder(new EmptyBorder(12, 12, 12, 12));
        JScrollPane scroll = new JScrollPane(pnlGallery);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        add(scroll, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(248, 250, 252));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(200, 210, 222)),
                new EmptyBorder(6, 12, 6, 12)
        ));
        lblStatus.setFont(UngDungPhongChu.NHO);
        lblStatus.setForeground(new Color(30, 41, 59));
        JButton btnClose = new JButton("Đóng");
        btnClose.setFont(UngDungPhongChu.THAN);
        btnClose.addActionListener(e -> dispose());
        footer.add(lblStatus, BorderLayout.WEST);
        footer.add(btnClose, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        loadSelectedOrderImages();
    }

    private OrderOption currentOrder() {
        return (OrderOption) cboOrders.getSelectedItem();
    }

    private void loadSelectedOrderImages() {
        currentPaths.clear();
        selectedIndex = -1;
        OrderOption ord = currentOrder();
        if (ord != null && ord.imageUrls() != null && !ord.imageUrls().isBlank()) {
            Arrays.stream(ord.imageUrls().split("[;\n]+"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(currentPaths::add);
        }
        renderGallery();
    }

    private void renderGallery() {
        pnlGallery.removeAll();
        if (currentPaths.isEmpty()) {
            pnlGallery.setLayout(new BorderLayout());
            JLabel empty = new JLabel("Chưa có ảnh kết quả. Bấm \"+ Thêm ảnh\" để đính kèm ảnh siêu âm, X-quang, nội soi...", SwingConstants.CENTER);
            empty.setFont(UngDungPhongChu.THAN);
            empty.setForeground(new Color(71, 85, 105));
            pnlGallery.add(empty, BorderLayout.CENTER);
        } else {
            pnlGallery.setLayout(new GridLayout(0, 3, 12, 12));
            for (int i = 0; i < currentPaths.size(); i++) {
                final int idx = i;
                String pathStr = currentPaths.get(i);
                File f = resolveFile(pathStr);

                JPanel card = new JPanel(new BorderLayout(0, 4));
                card.setBackground(idx == selectedIndex ? new Color(219, 234, 254) : Color.WHITE);
                card.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(idx == selectedIndex ? new Color(29, 78, 216) : new Color(180, 190, 204), idx == selectedIndex ? 2 : 1),
                        new EmptyBorder(6, 6, 6, 6)
                ));
                card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

                JLabel pic = new JLabel("", SwingConstants.CENTER);
                pic.setPreferredSize(new Dimension(220, 165));
                if (f != null && f.exists()) {
                    try {
                        BufferedImage img = ImageIO.read(f);
                        if (img != null) {
                            Image scaled = scaleToFit(img, 220, 165);
                            pic.setIcon(new ImageIcon(scaled));
                        } else {
                            pic.setText("Không đọc được ảnh");
                        }
                    } catch (Exception ex) {
                        pic.setText("Lỗi tải ảnh");
                    }
                } else {
                    pic.setText("Không tìm thấy tệp ảnh");
                }

                JLabel cap = new JLabel((idx + 1) + ". " + (f != null ? f.getName() : pathStr), SwingConstants.CENTER);
                cap.setFont(UngDungPhongChu.NHO);
                cap.setForeground(Color.BLACK);

                card.add(pic, BorderLayout.CENTER);
                card.add(cap, BorderLayout.SOUTH);
                card.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) {
                        selectedIndex = idx;
                        renderGallery();
                        if (e.getClickCount() == 2) handleZoomSelected();
                    }
                });
                pnlGallery.add(card);
            }
        }
        lblStatus.setText("Tổng số ảnh đính kèm: " + currentPaths.size() + " (Nhấp đúp vào ảnh để xem phóng to)");
        pnlGallery.revalidate();
        pnlGallery.repaint();
    }

    private void handleAddImages() {
        OrderOption ord = currentOrder();
        if (ord == null) return;
        JFileChooser fc = new JFileChooser();
        fc.setMultiSelectionEnabled(true);
        fc.setFileFilter(new FileNameExtensionFilter("Hình ảnh (PNG, JPG, JPEG, BMP, WEBP)", "png", "jpg", "jpeg", "bmp", "webp"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File[] files = fc.getSelectedFiles();
        if (files == null || files.length == 0) return;

        List<String> cu = new ArrayList<>(currentPaths);
        try {
            yeuCauQuyenSuaAnh(ord.id());
            Files.createDirectories(UPLOAD_DIR);
            for (File src : files) {
                String cleanName = src.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
                String destName = "order_" + ord.id() + "_" + System.currentTimeMillis() + "_" + cleanName;
                Path dest = UPLOAD_DIR.resolve(destName);
                Files.copy(src.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
                currentPaths.add("uploads/cdha/" + destName);
            }
            persistCurrentPaths(ord.id());
            renderGallery();
        } catch (Exception ex) {
            khoiPhucAnh(cu);
            JOptionPane.showMessageDialog(this, "Không thể lưu ảnh: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void khoiPhucAnh(List<String> cu) {
        currentPaths.clear();
        currentPaths.addAll(cu);
        renderGallery();
    }

    private void handleRemoveSelected() {
        OrderOption ord = currentOrder();
        if (ord == null || selectedIndex < 0 || selectedIndex >= currentPaths.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn 1 ảnh cần xóa.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<String> cu = new ArrayList<>(currentPaths);
        currentPaths.remove(selectedIndex);
        selectedIndex = -1;
        try {
            persistCurrentPaths(ord.id());
            renderGallery();
        } catch (Exception ex) {
            khoiPhucAnh(cu);
            JOptionPane.showMessageDialog(this, "Không thể xóa ảnh: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleAnalyzeSelectedWithAi(JButton btnAi) {
        OrderOption ord = currentOrder();
        if (ord == null || currentPaths.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng thêm ít nhất 1 ảnh X-quang ngực trước khi phân tích AI.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int idx = selectedIndex;
        if (idx < 0 || idx >= currentPaths.size()) {
            idx = 0;
            while (idx < currentPaths.size() - 1 && laAnhAi(currentPaths.get(idx))) idx++;
        }
        if (laAnhAi(currentPaths.get(idx))) {
            JOptionPane.showMessageDialog(this, "Đây là ảnh AI đã khoanh vùng. Hãy chọn hoặc thêm phim gốc để phân tích.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        final int targetIdx = idx;
        String analyzedPath = currentPaths.get(targetIdx);
        File imageFile = resolveFile(analyzedPath);
        if (imageFile == null || !imageFile.exists()) {
            JOptionPane.showMessageDialog(this, "Không tìm thấy tệp ảnh trên máy để phân tích AI.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        btnAi.setEnabled(false);
        String oldText = btnAi.getText();
        btnAi.setText("Đang chạy AI...");
        lblStatus.setText("Đang gửi ảnh tới dịch vụ AI X-quang ngực (U-Net++ & YOLOv11m)...");

        new SwingWorker<CxrAiDesktopClient.AnalysisResult, Void>() {
            @Override
            protected CxrAiDesktopClient.AnalysisResult doInBackground() throws Exception {
                return new CxrAiDesktopClient().analyzeFile(ord.id(), imageFile);
            }

            @Override
            protected void done() {
                btnAi.setEnabled(true);
                btnAi.setText(oldText);
                int currentIndex = selectedIndex >= 0 ? selectedIndex : targetIdx;
                if (!AnhKetQuaCdhaHopThoai.this.isShowing() || currentOrder() != ord
                        || currentIndex >= currentPaths.size()
                        || !analyzedPath.equals(currentPaths.get(currentIndex))) {
                    return;
                }
                lblStatus.setText("Tổng số ảnh đính kèm: " + currentPaths.size() + " (Nhấp đúp vào ảnh để xem phóng to)");
                try {
                    CxrAiDesktopClient.AnalysisResult res = get();
                    new CxrAiResultDialog(AnhKetQuaCdhaHopThoai.this, res, () -> applyAiResultToOrder(ord.id(), res)).setVisible(true);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(AnhKetQuaCdhaHopThoai.this,
                            "Không thể phân tích AI: " + cause.getMessage(),
                            "Lỗi phân tích AI", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleZoomSelected() {
        if (selectedIndex < 0 || selectedIndex >= currentPaths.size()) return;
        File f = resolveFile(currentPaths.get(selectedIndex));
        if (f == null || !f.exists()) return;
        try {
            BufferedImage img = ImageIO.read(f);
            if (img == null) return;
            JDialog dlg = new JDialog(this, f.getName(), ModalityType.APPLICATION_MODAL);
            dlg.setSize(900, 680);
            dlg.setLocationRelativeTo(this);
            JLabel lbl = new JLabel(new ImageIcon(scaleToFit(img, 860, 620)), SwingConstants.CENTER);
            dlg.add(new JScrollPane(lbl));
            dlg.setVisible(true);
        } catch (Exception ignored) {}
    }

    private static void yeuCauQuyenSuaAnh(int orderId) {
        var phien = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (phien == null || !vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.coQuyenGhiKetQua(phien, orderId)) {
            throw new SecurityException("tài khoản không có quyền nhập kết quả cho phiếu này.");
        }
    }

    /** Ảnh là một phần của kết quả: cần quyền nhập kết quả và phiếu chưa trả kết quả, chưa hủy. */
    private void persistCurrentPaths(int orderId) throws SQLException {
        yeuCauQuyenSuaAnh(orderId);
        String joined = String.join(";", currentPaths);
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.ChiDinhDichVu SET danhSachHinhAnhUrl = ?, updatedAt = GETDATE() WHERE id = ? AND isDeleted = 0"
                             + " AND ISNULL(trangThai, '') NOT IN ('DA_CO_KET_QUA', 'DA_DUYET_KET_QUA', 'DA_HUY')")) {
            ps.setString(1, joined);
            ps.setInt(2, orderId);
            if (ps.executeUpdate() == 0) {
                throw new IllegalStateException("phiếu đã trả kết quả hoặc đã hủy.");
            }
        }
        // Sync local combobox option cache
        int idx = cboOrders.getSelectedIndex();
        if (idx >= 0) {
            OrderOption old = cboOrders.getItemAt(idx);
            OrderOption updated = new OrderOption(old.id(), old.label(), joined);
            orders.set(idx, updated);
            cboOrders.removeItemAt(idx);
            cboOrders.insertItemAt(updated, idx);
            cboOrders.setSelectedIndex(idx);
        }
    }

    /** Ảnh do AI tạo mang tên order_{phiếu}_ai_{phiên}.png; ảnh tải lên luôn có mốc thời gian sau mã phiếu. */
    public static boolean laAnhAi(String path) {
        if (path == null) return false;
        String normalized = path.replace('\\', '/');
        return normalized.contains("/ai/") || normalized.substring(normalized.lastIndexOf('/') + 1).matches("order_\\d+_ai_.*");
    }

    /** Danh sách ảnh sau khi thay ảnh AI cũ của phiếu bằng ảnh mới. */
    static List<String> thayAnhAi(List<String> paths, String newAiPath) {
        List<String> ketQua = new ArrayList<>();
        for (String path : paths) if (!laAnhAi(path)) ketQua.add(path);
        ketQua.add(newAiPath);
        return ketQua;
    }

    /** @return nội dung báo thành công, hoặc null khi không đính kèm được (đã báo lỗi). */
    private String applyAiResultToOrder(int orderId, CxrAiDesktopClient.AnalysisResult res) {
        // Không dùng ảnh gốc thay thế: ảnh gốc mang nhãn "khoanh vùng" sẽ khiến bác sĩ hiểu nhầm.
        BufferedImage image = res.compositeImage() != null ? res.compositeImage()
                : res.detImage() != null ? res.detImage() : res.segImage();
        List<String> cu = new ArrayList<>(currentPaths);
        try {
            if (image == null) throw new IllegalStateException("dịch vụ AI không trả về ảnh khoanh vùng, hãy phân tích lại.");
            Files.createDirectories(UPLOAD_DIR);
            String destName = "order_" + orderId + "_ai_" + res.examId().replaceAll("[^a-zA-Z0-9_-]", "_") + ".png";
            ImageIO.write(image, "png", UPLOAD_DIR.resolve(destName).toFile());
            List<String> moi = thayAnhAi(cu, "uploads/cdha/" + destName);
            currentPaths.clear();
            currentPaths.addAll(moi);
            persistCurrentPaths(orderId);
            selectedIndex = -1;
            renderGallery();
        } catch (Exception ex) {
            currentPaths.clear();
            currentPaths.addAll(cu);
            renderGallery();
            JOptionPane.showMessageDialog(this, "Không thể đính kèm ảnh AI: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            return null;
        }
        boolean daChen = onApplyAiDraft != null && onApplyAiDraft.test(res.summaryText(), res.draftConclusion());
        return daChen
                ? "Đã đính kèm ảnh AI và chèn gợi ý vào nháp kết quả.\nBác sĩ cần rà soát, rồi bấm Lưu / Trả Kết Quả."
                : "Đã đính kèm ảnh AI vào phiếu CĐHA. Phần mô tả và kết luận không thay đổi.";
    }

    public static File resolveFile(String pathStr) {
        if (pathStr == null || pathStr.isBlank()) return null;
        File f = new File(pathStr);
        if (f.exists()) return f;
        String base = System.getProperty("user.dir", ".");
        for (Path candidate : List.of(
                Path.of(base, pathStr),
                Path.of(base, "desktop", pathStr),
                Path.of(base, "..", pathStr))) {
            File cf = candidate.normalize().toFile();
            if (cf.exists()) return cf;
        }
        return f;
    }

    private static Image scaleToFit(BufferedImage img, int maxW, int maxH) {
        double ratio = Math.min((double) maxW / img.getWidth(), (double) maxH / img.getHeight());
        ratio = Math.min(ratio, 1.0);
        int w = Math.max(1, (int) Math.round(img.getWidth() * ratio));
        int h = Math.max(1, (int) Math.round(img.getHeight() * ratio));
        return img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
    }

    private static List<OrderOption> loadOrdersByVisit(int visitId) {
        List<OrderOption> list = new ArrayList<>();
        String sql = "SELECT cd.id, ISNULL(cd.maPhieuChiDinh, CONCAT('CD-', cd.id)) AS maPhieu, "
                + "dv.tenDichVu, ISNULL(cd.danhSachHinhAnhUrl, '') AS urls "
                + "FROM dbo.ChiDinhDichVu cd JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu "
                + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 "
                + "AND dv.loaiDichVu IN ('CDHA', 'CHAN_DOAN_HINH_ANH', 'DICH_VU_KY_THUAT') "
                + "ORDER BY cd.id DESC";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, visitId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new OrderOption(
                            rs.getInt("id"),
                            rs.getString("maPhieu") + " — " + rs.getString("tenDichVu"),
                            rs.getString("urls")));
                }
            }
        } catch (SQLException ignored) {}
        return list;
    }

    private static List<OrderOption> loadSingleOrder(int orderId) {
        List<OrderOption> list = new ArrayList<>();
        String sql = "SELECT cd.id, ISNULL(cd.maPhieuChiDinh, CONCAT('CD-', cd.id)) AS maPhieu, "
                + "dv.tenDichVu, ISNULL(cd.danhSachHinhAnhUrl, '') AS urls "
                + "FROM dbo.ChiDinhDichVu cd JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu "
                + "WHERE cd.id = ? AND cd.isDeleted = 0";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    list.add(new OrderOption(
                            rs.getInt("id"),
                            rs.getString("maPhieu") + " — " + rs.getString("tenDichVu"),
                            rs.getString("urls")));
                }
            }
        } catch (SQLException ignored) {}
        return list;
    }
}
