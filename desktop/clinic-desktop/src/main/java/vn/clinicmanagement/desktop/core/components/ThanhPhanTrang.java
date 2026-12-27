package vn.clinicmanagement.desktop.core.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Thanh điều hướng phân trang dùng chung cho các danh sách/bảng dữ liệu nhiều dòng trong Desktop.
 * Hỗ trợ chế độ chuẩn (bảng rộng) và chế độ gọn (cột danh sách hẹp bên trái).
 */
public final class ThanhPhanTrang extends JPanel {
    private static final Color NEN = new Color(246, 248, 251);
    private static final Color VIEN = new Color(212, 220, 232);

    private final boolean compact;
    private final JButton btnFirst = navButton("«", "Trang đầu");
    private final JButton btnPrev = navButton("‹", "Trang trước");
    private final JLabel lblPage = new JLabel("Trang 1 / 1");
    private final JButton btnNext = navButton("›", "Trang sau");
    private final JButton btnLast = navButton("»", "Trang cuối");
    private final JComboBox<Integer> cboPageSize = new JComboBox<>(new Integer[]{25, 50, 100, 200});
    private final JLabel lblTotal = new JLabel("Tổng: 0");

    private int pageIndex = 1;
    private int pageSize;
    private int totalItems = 0;
    private boolean updating;
    private BiConsumer<Integer, Integer> onPageChange;

    public ThanhPhanTrang(int defaultPageSize) {
        this(defaultPageSize, false);
    }

    public ThanhPhanTrang(int defaultPageSize, boolean compact) {
        this.compact = compact;
        this.pageSize = Math.max(1, defaultPageSize);
        setLayout(new BorderLayout(6, 0));
        setBackground(NEN);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, VIEN),
                new EmptyBorder(compact ? 3 : 5, compact ? 6 : 10, compact ? 3 : 5, compact ? 6 : 10)));

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, compact ? 3 : 5, 0));
        nav.setOpaque(false);
        if (!compact) nav.add(btnFirst);
        nav.add(btnPrev);
        lblPage.setFont(UngDungPhongChu.NHO_DAM);
        lblPage.setForeground(new Color(35, 50, 72));
        nav.add(lblPage);
        nav.add(btnNext);
        if (!compact) nav.add(btnLast);
        add(nav, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, compact ? 4 : 8, 0));
        right.setOpaque(false);
        if (!compact) {
            JLabel lblSize = new JLabel("Số dòng:");
            lblSize.setFont(UngDungPhongChu.NHO);
            lblSize.setForeground(new Color(75, 88, 106));
            right.add(lblSize);
        }
        cboPageSize.setFont(UngDungPhongChu.NHO);
        cboPageSize.setPreferredSize(new Dimension(compact ? 58 : 66, 24));
        ensureSizeOption(this.pageSize);
        cboPageSize.setSelectedItem(this.pageSize);
        right.add(cboPageSize);

        lblTotal.setFont(UngDungPhongChu.NHO);
        lblTotal.setForeground(new Color(75, 88, 106));
        right.add(lblTotal);
        add(right, BorderLayout.EAST);

        btnFirst.addActionListener(e -> goTo(1));
        btnPrev.addActionListener(e -> goTo(pageIndex - 1));
        btnNext.addActionListener(e -> goTo(pageIndex + 1));
        btnLast.addActionListener(e -> goTo(getTotalPages()));
        cboPageSize.addActionListener(e -> {
            if (updating) return;
            Object sel = cboPageSize.getSelectedItem();
            if (sel instanceof Integer sz && sz > 0 && sz != pageSize) {
                pageSize = sz;
                pageIndex = 1;
                fireChange();
            }
        });
        refreshState();
    }

    private void ensureSizeOption(int size) {
        for (int i = 0; i < cboPageSize.getItemCount(); i++) {
            if (cboPageSize.getItemAt(i) == size) return;
        }
        cboPageSize.addItem(size);
    }

    private static JButton navButton(String text, String tooltip) {
        JButton b = new JButton(text);
        b.setToolTipText(tooltip);
        b.setFont(UngDungPhongChu.NHO_DAM);
        b.setMargin(new Insets(1, 7, 1, 7));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public void setOnPageChange(BiConsumer<Integer, Integer> listener) {
        this.onPageChange = listener;
    }

    public int getPageIndex() {
        return pageIndex;
    }

    public int getPageSize() {
        return pageSize;
    }

    public int getOffset() {
        return (Math.max(1, pageIndex) - 1) * Math.max(1, pageSize);
    }

    public int getTotalPages() {
        return Math.max(1, (int) Math.ceil((double) Math.max(0, totalItems) / Math.max(1, pageSize)));
    }

    public void resetToFirstPage() {
        updating = true;
        try {
            this.pageIndex = 1;
            refreshState();
        } finally {
            updating = false;
        }
    }

    public void update(int pageIndex, int pageSize, int totalItems) {
        updating = true;
        try {
            this.pageSize = Math.max(1, pageSize);
            this.totalItems = Math.max(0, totalItems);
            int maxPages = getTotalPages();
            this.pageIndex = Math.max(1, Math.min(pageIndex, maxPages));
            ensureSizeOption(this.pageSize);
            cboPageSize.setSelectedItem(this.pageSize);
            refreshState();
        } finally {
            updating = false;
        }
    }

    private void goTo(int target) {
        int clamped = Math.max(1, Math.min(target, getTotalPages()));
        if (clamped == pageIndex) return;
        pageIndex = clamped;
        refreshState();
        fireChange();
    }

    private void fireChange() {
        if (onPageChange != null) {
            onPageChange.accept(pageIndex, pageSize);
        }
    }

    private void refreshState() {
        int totalPages = getTotalPages();
        lblPage.setText(compact ? (pageIndex + "/" + totalPages) : ("Trang " + pageIndex + " / " + totalPages));
        lblTotal.setText(compact ? ("(" + totalItems + ")") : ("Tổng: " + totalItems + " bản ghi"));
        btnFirst.setEnabled(pageIndex > 1);
        btnPrev.setEnabled(pageIndex > 1);
        btnNext.setEnabled(pageIndex < totalPages);
        btnLast.setEnabled(pageIndex < totalPages);
    }

    public static <T> List<T> slice(List<T> all, int pageIndex, int pageSize) {
        if (all == null || all.isEmpty()) return List.of();
        int safeSize = Math.max(1, pageSize);
        int totalPages = Math.max(1, (int) Math.ceil((double) all.size() / safeSize));
        int safePage = Math.max(1, Math.min(pageIndex, totalPages));
        int from = (safePage - 1) * safeSize;
        int to = Math.min(from + safeSize, all.size());
        return all.subList(from, to);
    }
}
