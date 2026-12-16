package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.application.hr.NhanSuHoSoPort.EmployeeDetail;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.EmployeeRow;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.ProfileExtra;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Khung xem nhanh hồ sơ nhân viên đặt bên phải bảng danh sách, đồng bộ phong cách phẳng của phân hệ Nhân sự.
 */
public final class NhanSuHoSoXemNhanhPanel extends JPanel {
    private static final Font FONT_BODY = new Font("Tahoma", Font.PLAIN, 12);
    private static final Font FONT_BOLD = new Font("Tahoma", Font.BOLD, 12);
    private static final Font FONT_TITLE = new Font("Tahoma", Font.BOLD, 14);
    private static final Color BORDER_COLOR = new Color(214, 220, 228);
    private static final Color LABEL_MUTED = new Color(102, 112, 126);
    private static final Color ACCENT_BLUE = new Color(18, 72, 130);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat MONEY_FMT = new DecimalFormat("#,##0");

    private final JLabel lblName = new JLabel("Chọn một nhân viên để xem hồ sơ");
    private final JLabel lblSub = new JLabel(" ");
    private final JLabel lblBadge = new JLabel();
    private final JLabel lblAlert = new JLabel();
    private final JPanel body = new JPanel();
    private final JButton btnEdit = new JButton("Sửa hồ sơ");
    private final JButton btnResetPw = new JButton("Đặt lại MK");
    private final JButton btnToggle = new JButton("Khóa / Mở");

    public NhanSuHoSoXemNhanhPanel(Runnable onEdit, Runnable onResetPw, Runnable onToggleStatus) {
        super(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(new MatteBorder(0, 1, 0, 0, BORDER_COLOR));
        setMinimumSize(new Dimension(260, 200));
        setPreferredSize(new Dimension(330, 500));

        // Header
        JPanel header = new JPanel(new BorderLayout(4, 4));
        header.setBackground(new Color(245, 248, 252));
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(10, 12, 10, 12)));

        JPanel titleWrap = new JPanel();
        titleWrap.setOpaque(false);
        titleWrap.setLayout(new BoxLayout(titleWrap, BoxLayout.Y_AXIS));
        lblName.setFont(FONT_TITLE);
        lblName.setForeground(new Color(24, 34, 48));
        lblSub.setFont(FONT_BODY);
        lblSub.setForeground(LABEL_MUTED);
        titleWrap.add(lblName);
        titleWrap.add(Box.createVerticalStrut(2));
        titleWrap.add(lblSub);
        header.add(titleWrap, BorderLayout.CENTER);

        lblBadge.setFont(FONT_BOLD.deriveFont(11f));
        lblBadge.setOpaque(true);
        lblBadge.setBorder(new EmptyBorder(3, 8, 3, 8));
        lblBadge.setVisible(false);
        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badgeWrap.setOpaque(false);
        badgeWrap.add(lblBadge);
        header.add(badgeWrap, BorderLayout.EAST);

        lblAlert.setFont(FONT_BOLD.deriveFont(11.5f));
        lblAlert.setOpaque(true);
        lblAlert.setBorder(new EmptyBorder(5, 8, 5, 8));
        lblAlert.setVisible(false);
        header.add(lblAlert, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // Scrollable detail body
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(10, 12, 10, 12));
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        add(scroll, BorderLayout.CENTER);

        // Quick action footer
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        actions.setBackground(new Color(246, 247, 249));
        actions.setBorder(new MatteBorder(1, 0, 0, 0, BORDER_COLOR));
        styleButton(btnEdit, ACCENT_BLUE);
        styleButton(btnResetPw, new Color(60, 70, 82));
        styleButton(btnToggle, new Color(150, 50, 40));
        btnEdit.addActionListener(e -> { if (onEdit != null) onEdit.run(); });
        btnResetPw.addActionListener(e -> { if (onResetPw != null) onResetPw.run(); });
        btnToggle.addActionListener(e -> { if (onToggleStatus != null) onToggleStatus.run(); });
        actions.add(btnEdit);
        actions.add(btnResetPw);
        actions.add(btnToggle);
        add(actions, BorderLayout.SOUTH);

        showEmpty();
    }

    // Định kiểu giao diện nút bấm
    private static void styleButton(JButton btn, Color fg) {
        btn.setFont(FONT_BOLD.deriveFont(11.5f));
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setMargin(new Insets(3, 8, 3, 8));
    }

    // Hiển thị trống
    public void showEmpty() {
        lblName.setText("Chưa chọn nhân viên");
        lblSub.setText("Nhấn chọn 1 dòng trong danh sách để xem nhanh");
        lblBadge.setVisible(false);
        lblAlert.setVisible(false);
        body.removeAll();
        setButtonsEnabled(false);
        body.revalidate();
        body.repaint();
    }

    // Hiển thị đang tải
    public void showLoading(EmployeeRow row) {
        lblName.setText(row.fullName());
        lblSub.setText(row.maNhanVien() + " · " + safe(row.positionName()));
        updateBadge(row.active());
        lblAlert.setVisible(false);
        body.removeAll();
        JLabel loading = new JLabel("Đang tải chi tiết hồ sơ...");
        loading.setFont(FONT_BODY);
        loading.setForeground(LABEL_MUTED);
        body.add(loading);
        setButtonsEnabled(true);
        body.revalidate();
        body.repaint();
    }

    // Hiển thị chi tiết
    public void showDetail(EmployeeRow row, EmployeeDetail d) {
        if (d == null) {
            showBasicRowOnly(row);
            return;
        }
        ProfileExtra ex = d.extra() != null ? d.extra() : ProfileExtra.EMPTY;
        lblName.setText((d.ho() + " " + d.ten()).trim());
        lblSub.setText(d.maNhanVien() + " · @" + d.username()
                + (row != null && !safe(row.positionName()).isEmpty() ? " · " + row.positionName() : ""));
        updateBadge(d.hoatDong());
        updateExpiryAlert(ex.ngayHetHanCchn(), ex.ngayHetHanHopDong());

        body.removeAll();
        addSection("Thông tin cá nhân & Pháp lý");
        addPair("Giới tính / Ngày sinh", genderLabel(d.gioiTinh()) + " · " + fmtDate(d.ngaySinh()));
        addPair("Điện thoại", safe(d.soDienThoai()));
        addPair("Email", safe(d.email()));
        addPair("Địa chỉ", safe(d.diaChi()));
        addPair("CCCD / CMND", safe(ex.soCccd())
                + (ex.ngayCapCccd() != null ? " (cấp " + fmtDate(ex.ngayCapCccd()) + ")" : ""));
        addPair("Liên hệ khẩn cấp", safe(ex.lienHeKhanCap()));

        addSection("Chuyên môn & Hợp đồng");
        addPair("Trình độ / Chuyên khoa", joinNonEmpty(" · ", ex.trinhDoChuyenMon(), ex.chuyenKhoa()));
        addPair("Số CCHN", safe(d.chungChiHanhNghe())
                + (ex.ngayHetHanCchn() != null ? " (hạn " + fmtDate(ex.ngayHetHanCchn()) + ")" : ""));
        addPair("Hợp đồng", safe(ex.loaiHopDong())
                + (ex.ngayHetHanHopDong() != null ? " (hạn " + fmtDate(ex.ngayHetHanHopDong()) + ")" : ""));
        addPair("Ngày vào làm", fmtDate(d.ngayVaoLam()));

        addSection("Lương & Thanh toán");
        addPair("Lương cơ bản", fmtMoney(d.luongCoBan()) + " (HS " + (d.heSoLuong() != null ? d.heSoLuong().stripTrailingZeros().toPlainString() : "1") + ")");
        addPair("Phụ cấp", fmtMoney(d.phuCap()));
        addPair("Ngân hàng", joinNonEmpty(" - ", ex.soTaiKhoanNganHang(), ex.tenNganHang()));
        addPair("MST / Sổ BHXH", joinNonEmpty(" · ", ex.maSoThueCaNhan(), ex.soSoBhxh()));

        addSection("Phân quyền & Truy cập");
        if (row != null) {
            addPair("Vai trò", safe(row.roles()));
            addPair("Khoa phòng", safe(row.departments()));
        }
        addPair("Đăng nhập gần nhất", d.dangNhapCuoi() != null
                ? d.dangNhapCuoi().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                : "Chưa đăng nhập");

        body.add(Box.createVerticalGlue());
        setButtonsEnabled(true);
        body.revalidate();
        body.repaint();
    }

    // Hiển thị basic dòng chỉ
    private void showBasicRowOnly(EmployeeRow row) {
        if (row == null) { showEmpty(); return; }
        lblName.setText(row.fullName());
        lblSub.setText(row.maNhanVien() + " · @" + row.username());
        updateBadge(row.active());
        lblAlert.setVisible(false);
        body.removeAll();
        addSection("Thông tin tóm tắt");
        addPair("Chức vụ", safe(row.positionName()));
        addPair("SĐT", safe(row.phone()));
        addPair("Email", safe(row.email()));
        addPair("Vai trò", safe(row.roles()));
        addPair("Khoa phòng", safe(row.departments()));
        body.add(Box.createVerticalGlue());
        setButtonsEnabled(true);
        body.revalidate();
        body.repaint();
    }

    // Cập nhật nhãn trạng thái
    private void updateBadge(boolean active) {
        lblBadge.setVisible(true);
        if (active) {
            lblBadge.setText("Hoạt động");
            lblBadge.setForeground(new Color(14, 115, 56));
            lblBadge.setBackground(new Color(224, 245, 232));
        } else {
            lblBadge.setText("Đã khóa");
            lblBadge.setForeground(new Color(165, 28, 28));
            lblBadge.setBackground(new Color(252, 232, 232));
        }
    }

    // Cập nhật hạn sử dụng cảnh báo
    private void updateExpiryAlert(LocalDate cchnExpiry, LocalDate contractExpiry) {
        LocalDate today = LocalDate.now();
        StringBuilder sb = new StringBuilder();
        boolean expired = false;
        if (cchnExpiry != null) {
            long days = ChronoUnit.DAYS.between(today, cchnExpiry);
            if (days < 0) { sb.append("CCHN đã hết hạn ").append(-days).append(" ngày"); expired = true; }
            else if (days <= 30) sb.append("CCHN còn ").append(days).append(" ngày hết hạn");
        }
        if (contractExpiry != null) {
            long days = ChronoUnit.DAYS.between(today, contractExpiry);
            if (days < 0) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append("HĐLĐ hết hạn ").append(-days).append(" ngày");
                expired = true;
            } else if (days <= 30) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append("HĐLĐ còn ").append(days).append(" ngày");
            }
        }
        if (sb.length() == 0) {
            lblAlert.setVisible(false);
        } else {
            lblAlert.setVisible(true);
            lblAlert.setText("⚠ " + sb);
            lblAlert.setForeground(expired ? new Color(165, 24, 24) : new Color(148, 86, 0));
            lblAlert.setBackground(expired ? new Color(253, 233, 233) : new Color(255, 244, 214));
        }
    }

    // Thêm mục
    private void addSection(String title) {
        if (body.getComponentCount() > 0) body.add(Box.createVerticalStrut(8));
        JLabel lbl = new JLabel(title);
        lbl.setFont(FONT_BOLD);
        lbl.setForeground(ACCENT_BLUE);
        lbl.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(228, 233, 240)),
                new EmptyBorder(0, 0, 3, 0)));
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        lbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        body.add(lbl);
        body.add(Box.createVerticalStrut(4));
    }

    // Thêm cặp thông tin
    private void addPair(String key, String value) {
        JPanel line = new JPanel(new BorderLayout(8, 0));
        line.setOpaque(false);
        line.setAlignmentX(LEFT_ALIGNMENT);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        JLabel k = new JLabel(key + ":");
        k.setFont(FONT_BODY);
        k.setForeground(LABEL_MUTED);
        JLabel v = new JLabel(value == null || value.isBlank() ? "—" : value);
        v.setFont(FONT_BODY);
        v.setForeground(new Color(30, 38, 48));
        v.setHorizontalAlignment(SwingConstants.RIGHT);
        line.add(k, BorderLayout.WEST);
        line.add(v, BorderLayout.CENTER);
        body.add(line);
        body.add(Box.createVerticalStrut(3));
    }

    // Gán các nút bấm cho phép thao tác
    private void setButtonsEnabled(boolean enabled) {
        btnEdit.setEnabled(enabled);
        btnResetPw.setEnabled(enabled);
        btnToggle.setEnabled(enabled);
    }

    // Lấy giá trị an toàn
    private static String safe(String s) { return s == null ? "" : s.trim(); }
    // Định dạng ngày
    private static String fmtDate(LocalDate d) { return d != null ? d.format(DATE_FMT) : "—"; }
    // Định dạng tiền
    private static String fmtMoney(BigDecimal v) { return v == null ? "0đ" : MONEY_FMT.format(v) + "đ"; }

    // Xử lý giới tính nhãn
    private static String genderLabel(String g) {
        if (g == null || g.isBlank()) return "—";
        return switch (g.trim().toUpperCase(Locale.ROOT)) {
            case "M", "NAM" -> "Nam";
            case "F", "NU", "NỮ" -> "Nữ";
            default -> "Khác";
        };
    }

    // Xử lý join không trống
    private static String joinNonEmpty(String sep, String a, String b) {
        String sa = safe(a), sb = safe(b);
        if (sa.isEmpty()) return sb;
        if (sb.isEmpty()) return sa;
        return sa + sep + sb;
    }
}
