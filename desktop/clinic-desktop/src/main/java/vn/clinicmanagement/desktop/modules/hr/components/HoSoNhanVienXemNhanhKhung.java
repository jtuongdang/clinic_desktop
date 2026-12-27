package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.EmployeeDetail;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.EmployeeRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.ProfileExtra;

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
public final class HoSoNhanVienXemNhanhKhung extends JPanel {
    private static final Font KIEU_CHU_THAN = new Font("Tahoma", Font.PLAIN, 12);
    private static final Font KIEU_CHU_DAM = new Font("Tahoma", Font.BOLD, 12);
    private static final Font TIEU_DE_KIEU_CHU = new Font("Tahoma", Font.BOLD, 14);
    private static final Color MAU_VIEN = new Color(214, 220, 228);
    private static final Color NHAN_MAU_NHAT = new Color(102, 112, 126);
    private static final Color DIEM_NHAN_XANH_DUONG = new Color(18, 72, 130);
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");

    private final JLabel lblNhanSuHoSoNhanVienChonMotNhanVienDe = new JLabel("Chọn một nhân viên để xem hồ sơ");
    private final JLabel lblNhanSuHoSoNhanVienSub = new JLabel(" ");
    private final JLabel lblNhanSuHoSoNhanVienHuyHieu = new JLabel();
    private final JLabel lblNhanSuHoSoNhanVienCanhBao = new JLabel();
    private final JPanel pnlNhanSuHoSoNhanVienThan = new JPanel();
    private final JButton btnNhanSuHoSoNhanVienSuaHoSo = new JButton("Sửa hồ sơ");
    private final JButton btnNhanSuHoSoNhanVienDatLaiMk = new JButton("Đặt lại MK");
    private final JButton btnNhanSuHoSoNhanVienKhoaMo = new JButton("Khóa / Mở");

    public HoSoNhanVienXemNhanhKhung(Runnable onEdit, Runnable onResetPw, Runnable onToggleStatus) {
        super(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(new MatteBorder(0, 1, 0, 0, MAU_VIEN));
        setMinimumSize(new Dimension(260, 200));
        setPreferredSize(new Dimension(330, 500));

        // Header
        JPanel pnlNhanSuHoSoNhanVienTieuDe = new JPanel(new BorderLayout(4, 4));
        pnlNhanSuHoSoNhanVienTieuDe.setBackground(new Color(245, 248, 252));
        pnlNhanSuHoSoNhanVienTieuDe.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, MAU_VIEN),
                new EmptyBorder(10, 12, 10, 12)));

        JPanel pnlNhanSuHoSoNhanVienTieuDeBaoLai = new JPanel();
        pnlNhanSuHoSoNhanVienTieuDeBaoLai.setOpaque(false);
        pnlNhanSuHoSoNhanVienTieuDeBaoLai.setLayout(new BoxLayout(pnlNhanSuHoSoNhanVienTieuDeBaoLai, BoxLayout.Y_AXIS));
        lblNhanSuHoSoNhanVienChonMotNhanVienDe.setFont(TIEU_DE_KIEU_CHU);
        lblNhanSuHoSoNhanVienChonMotNhanVienDe.setForeground(new Color(24, 34, 48));
        lblNhanSuHoSoNhanVienSub.setFont(KIEU_CHU_THAN);
        lblNhanSuHoSoNhanVienSub.setForeground(NHAN_MAU_NHAT);
        pnlNhanSuHoSoNhanVienTieuDeBaoLai.add(lblNhanSuHoSoNhanVienChonMotNhanVienDe);
        pnlNhanSuHoSoNhanVienTieuDeBaoLai.add(Box.createVerticalStrut(2));
        pnlNhanSuHoSoNhanVienTieuDeBaoLai.add(lblNhanSuHoSoNhanVienSub);
        pnlNhanSuHoSoNhanVienTieuDe.add(pnlNhanSuHoSoNhanVienTieuDeBaoLai, BorderLayout.CENTER);

        lblNhanSuHoSoNhanVienHuyHieu.setFont(KIEU_CHU_DAM.deriveFont(11f));
        lblNhanSuHoSoNhanVienHuyHieu.setOpaque(true);
        lblNhanSuHoSoNhanVienHuyHieu.setBorder(new EmptyBorder(3, 8, 3, 8));
        lblNhanSuHoSoNhanVienHuyHieu.setVisible(false);
        JPanel pnlNhanSuHoSoNhanVienHuyHieuBaoLai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNhanSuHoSoNhanVienHuyHieuBaoLai.setOpaque(false);
        pnlNhanSuHoSoNhanVienHuyHieuBaoLai.add(lblNhanSuHoSoNhanVienHuyHieu);
        pnlNhanSuHoSoNhanVienTieuDe.add(pnlNhanSuHoSoNhanVienHuyHieuBaoLai, BorderLayout.EAST);

        lblNhanSuHoSoNhanVienCanhBao.setFont(KIEU_CHU_DAM.deriveFont(11.5f));
        lblNhanSuHoSoNhanVienCanhBao.setOpaque(true);
        lblNhanSuHoSoNhanVienCanhBao.setBorder(new EmptyBorder(5, 8, 5, 8));
        lblNhanSuHoSoNhanVienCanhBao.setVisible(false);
        pnlNhanSuHoSoNhanVienTieuDe.add(lblNhanSuHoSoNhanVienCanhBao, BorderLayout.SOUTH);
        add(pnlNhanSuHoSoNhanVienTieuDe, BorderLayout.NORTH);

        // Scrollable detail body
        pnlNhanSuHoSoNhanVienThan.setLayout(new BoxLayout(pnlNhanSuHoSoNhanVienThan, BoxLayout.Y_AXIS));
        pnlNhanSuHoSoNhanVienThan.setBackground(Color.WHITE);
        pnlNhanSuHoSoNhanVienThan.setBorder(new EmptyBorder(10, 12, 10, 12));
        JScrollPane scrNhanSuHoSoNhanVienCuon = new JScrollPane(pnlNhanSuHoSoNhanVienThan);
        scrNhanSuHoSoNhanVienCuon.setBorder(null);
        scrNhanSuHoSoNhanVienCuon.getViewport().setBackground(Color.WHITE);
        scrNhanSuHoSoNhanVienCuon.getVerticalScrollBar().setUnitIncrement(14);
        add(scrNhanSuHoSoNhanVienCuon, BorderLayout.CENTER);

        // Quick action footer
        JPanel pnlNhanSuHoSoNhanVienHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        pnlNhanSuHoSoNhanVienHanhDong.setBackground(new Color(246, 247, 249));
        pnlNhanSuHoSoNhanVienHanhDong.setBorder(new MatteBorder(1, 0, 0, 0, MAU_VIEN));
        styleButton(btnNhanSuHoSoNhanVienSuaHoSo, DIEM_NHAN_XANH_DUONG);
        styleButton(btnNhanSuHoSoNhanVienDatLaiMk, new Color(60, 70, 82));
        styleButton(btnNhanSuHoSoNhanVienKhoaMo, new Color(150, 50, 40));
        btnNhanSuHoSoNhanVienSuaHoSo.addActionListener(e -> { if (onEdit != null) onEdit.run(); });
        btnNhanSuHoSoNhanVienDatLaiMk.addActionListener(e -> { if (onResetPw != null) onResetPw.run(); });
        btnNhanSuHoSoNhanVienKhoaMo.addActionListener(e -> { if (onToggleStatus != null) onToggleStatus.run(); });
        pnlNhanSuHoSoNhanVienHanhDong.add(btnNhanSuHoSoNhanVienSuaHoSo);
        pnlNhanSuHoSoNhanVienHanhDong.add(btnNhanSuHoSoNhanVienDatLaiMk);
        pnlNhanSuHoSoNhanVienHanhDong.add(btnNhanSuHoSoNhanVienKhoaMo);
        add(pnlNhanSuHoSoNhanVienHanhDong, BorderLayout.SOUTH);

        showEmpty();
    }

    // Định kiểu giao diện nút bấm
    private static void styleButton(JButton btnNhanSuHoSoNhanVienThaoTac, Color fg) {
        btnNhanSuHoSoNhanVienThaoTac.setFont(KIEU_CHU_DAM.deriveFont(11.5f));
        btnNhanSuHoSoNhanVienThaoTac.setForeground(fg);
        btnNhanSuHoSoNhanVienThaoTac.setFocusPainted(false);
        btnNhanSuHoSoNhanVienThaoTac.setMargin(new Insets(3, 8, 3, 8));
    }

    // Hiển thị trống
    public void showEmpty() {
        lblNhanSuHoSoNhanVienChonMotNhanVienDe.setText("Chưa chọn nhân viên");
        lblNhanSuHoSoNhanVienSub.setText("Nhấn chọn 1 dòng trong danh sách để xem nhanh");
        lblNhanSuHoSoNhanVienHuyHieu.setVisible(false);
        lblNhanSuHoSoNhanVienCanhBao.setVisible(false);
        pnlNhanSuHoSoNhanVienThan.removeAll();
        setButtonsEnabled(false);
        pnlNhanSuHoSoNhanVienThan.revalidate();
        pnlNhanSuHoSoNhanVienThan.repaint();
    }

    // Hiển thị đang tải
    public void showLoading(EmployeeRow row) {
        lblNhanSuHoSoNhanVienChonMotNhanVienDe.setText(row.hoTen());
        lblNhanSuHoSoNhanVienSub.setText(row.maNhanVien() + " · " + safe(row.tenChucVu()));
        updateBadge(row.dangHoatDong());
        lblNhanSuHoSoNhanVienCanhBao.setVisible(false);
        pnlNhanSuHoSoNhanVienThan.removeAll();
        JLabel lblNhanSuHoSoNhanVienDangTaiChiTietHo = new JLabel("Đang tải chi tiết hồ sơ...");
        lblNhanSuHoSoNhanVienDangTaiChiTietHo.setFont(KIEU_CHU_THAN);
        lblNhanSuHoSoNhanVienDangTaiChiTietHo.setForeground(NHAN_MAU_NHAT);
        pnlNhanSuHoSoNhanVienThan.add(lblNhanSuHoSoNhanVienDangTaiChiTietHo);
        setButtonsEnabled(true);
        pnlNhanSuHoSoNhanVienThan.revalidate();
        pnlNhanSuHoSoNhanVienThan.repaint();
    }

    // Hiển thị chi tiết
    public void showDetail(EmployeeRow row, EmployeeDetail d) {
        if (d == null) {
            showBasicRowOnly(row);
            return;
        }
        ProfileExtra ex = d.boSung() != null ? d.boSung() : ProfileExtra.RONG;
        lblNhanSuHoSoNhanVienChonMotNhanVienDe.setText((d.ho() + " " + d.ten()).trim());
        lblNhanSuHoSoNhanVienSub.setText(d.maNhanVien() + " · @" + d.tenTaiKhoan()
                + (row != null && !safe(row.tenChucVu()).isEmpty() ? " · " + row.tenChucVu() : ""));
        updateBadge(d.hoatDong());
        updateExpiryAlert(ex.ngayHetHanCchn(), ex.ngayHetHanHopDong());

        pnlNhanSuHoSoNhanVienThan.removeAll();
        addSection("Thông tin cá nhân & Pháp lý");
        addPair("Giới tính / Ngày sinh", genderLabel(d.gioiTinh()) + " · " + fmtDate(d.ngaySinh()));
        addPair("Điện thoại", safe(d.soDienThoai()));
        addPair("Email", safe(d.thuDienTu()));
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
            addPair("Vai trò", safe(row.cacVaiTro()));
            addPair("Khoa phòng", safe(row.khoa()));
        }
        addPair("Đăng nhập gần nhất", d.dangNhapCuoi() != null
                ? d.dangNhapCuoi().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                : "Chưa đăng nhập");

        pnlNhanSuHoSoNhanVienThan.add(Box.createVerticalGlue());
        setButtonsEnabled(true);
        pnlNhanSuHoSoNhanVienThan.revalidate();
        pnlNhanSuHoSoNhanVienThan.repaint();
    }

    // Hiển thị basic dòng chỉ
    private void showBasicRowOnly(EmployeeRow row) {
        if (row == null) { showEmpty(); return; }
        lblNhanSuHoSoNhanVienChonMotNhanVienDe.setText(row.hoTen());
        lblNhanSuHoSoNhanVienSub.setText(row.maNhanVien() + " · @" + row.tenTaiKhoan());
        updateBadge(row.dangHoatDong());
        lblNhanSuHoSoNhanVienCanhBao.setVisible(false);
        pnlNhanSuHoSoNhanVienThan.removeAll();
        addSection("Thông tin tóm tắt");
        addPair("Chức vụ", safe(row.tenChucVu()));
        addPair("SĐT", safe(row.soDienThoai()));
        addPair("Email", safe(row.thuDienTu()));
        addPair("Vai trò", safe(row.cacVaiTro()));
        addPair("Khoa phòng", safe(row.khoa()));
        pnlNhanSuHoSoNhanVienThan.add(Box.createVerticalGlue());
        setButtonsEnabled(true);
        pnlNhanSuHoSoNhanVienThan.revalidate();
        pnlNhanSuHoSoNhanVienThan.repaint();
    }

    // Cập nhật nhãn trạng thái
    private void updateBadge(boolean active) {
        lblNhanSuHoSoNhanVienHuyHieu.setVisible(true);
        if (active) {
            lblNhanSuHoSoNhanVienHuyHieu.setText("Hoạt động");
            lblNhanSuHoSoNhanVienHuyHieu.setForeground(new Color(14, 115, 56));
            lblNhanSuHoSoNhanVienHuyHieu.setBackground(new Color(224, 245, 232));
        } else {
            lblNhanSuHoSoNhanVienHuyHieu.setText("Đã khóa");
            lblNhanSuHoSoNhanVienHuyHieu.setForeground(new Color(165, 28, 28));
            lblNhanSuHoSoNhanVienHuyHieu.setBackground(new Color(252, 232, 232));
        }
    }

    // Cập nhật hạn sử dụng cảnh báo
    private void updateExpiryAlert(LocalDate cchnExpiry, LocalDate contractExpiry) {
        LocalDate homNay = LocalDate.now();
        StringBuilder sb = new StringBuilder();
        boolean expired = false;
        if (cchnExpiry != null) {
            long soNgay = ChronoUnit.DAYS.between(homNay, cchnExpiry);
            if (soNgay < 0) { sb.append("CCHN đã hết hạn ").append(-soNgay).append(" ngày"); expired = true; }
            else if (soNgay <= 30) sb.append("CCHN còn ").append(soNgay).append(" ngày hết hạn");
        }
        if (contractExpiry != null) {
            long soNgay = ChronoUnit.DAYS.between(homNay, contractExpiry);
            if (soNgay < 0) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append("HĐLĐ hết hạn ").append(-soNgay).append(" ngày");
                expired = true;
            } else if (soNgay <= 30) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append("HĐLĐ còn ").append(soNgay).append(" ngày");
            }
        }
        if (sb.length() == 0) {
            lblNhanSuHoSoNhanVienCanhBao.setVisible(false);
        } else {
            lblNhanSuHoSoNhanVienCanhBao.setVisible(true);
            lblNhanSuHoSoNhanVienCanhBao.setText("⚠ " + sb);
            lblNhanSuHoSoNhanVienCanhBao.setForeground(expired ? new Color(165, 24, 24) : new Color(148, 86, 0));
            lblNhanSuHoSoNhanVienCanhBao.setBackground(expired ? new Color(253, 233, 233) : new Color(255, 244, 214));
        }
    }

    // Thêm mục
    private void addSection(String title) {
        if (pnlNhanSuHoSoNhanVienThan.getComponentCount() > 0) pnlNhanSuHoSoNhanVienThan.add(Box.createVerticalStrut(8));
        JLabel lblNhanSuHoSoNhanVienThongTin3 = new JLabel(title);
        lblNhanSuHoSoNhanVienThongTin3.setFont(KIEU_CHU_DAM);
        lblNhanSuHoSoNhanVienThongTin3.setForeground(DIEM_NHAN_XANH_DUONG);
        lblNhanSuHoSoNhanVienThongTin3.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(228, 233, 240)),
                new EmptyBorder(0, 0, 3, 0)));
        lblNhanSuHoSoNhanVienThongTin3.setAlignmentX(LEFT_ALIGNMENT);
        lblNhanSuHoSoNhanVienThongTin3.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        pnlNhanSuHoSoNhanVienThan.add(lblNhanSuHoSoNhanVienThongTin3);
        pnlNhanSuHoSoNhanVienThan.add(Box.createVerticalStrut(4));
    }

    // Thêm cặp thông tin
    private void addPair(String key, String value) {
        JPanel pnlNhanSuHoSoNhanVienDongChiTiet = new JPanel(new BorderLayout(8, 0));
        pnlNhanSuHoSoNhanVienDongChiTiet.setOpaque(false);
        pnlNhanSuHoSoNhanVienDongChiTiet.setAlignmentX(LEFT_ALIGNMENT);
        pnlNhanSuHoSoNhanVienDongChiTiet.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        JLabel lblNhanSuHoSoNhanVienThongTin2 = new JLabel(key + ":");
        lblNhanSuHoSoNhanVienThongTin2.setFont(KIEU_CHU_THAN);
        lblNhanSuHoSoNhanVienThongTin2.setForeground(NHAN_MAU_NHAT);
        JLabel lblNhanSuHoSoNhanVienThongTin = new JLabel(value == null || value.isBlank() ? "—" : value);
        lblNhanSuHoSoNhanVienThongTin.setFont(KIEU_CHU_THAN);
        lblNhanSuHoSoNhanVienThongTin.setForeground(new Color(30, 38, 48));
        lblNhanSuHoSoNhanVienThongTin.setHorizontalAlignment(SwingConstants.RIGHT);
        pnlNhanSuHoSoNhanVienDongChiTiet.add(lblNhanSuHoSoNhanVienThongTin2, BorderLayout.WEST);
        pnlNhanSuHoSoNhanVienDongChiTiet.add(lblNhanSuHoSoNhanVienThongTin, BorderLayout.CENTER);
        pnlNhanSuHoSoNhanVienThan.add(pnlNhanSuHoSoNhanVienDongChiTiet);
        pnlNhanSuHoSoNhanVienThan.add(Box.createVerticalStrut(3));
    }

    // Gán các nút bấm cho phép thao tác
    private void setButtonsEnabled(boolean enabled) {
        btnNhanSuHoSoNhanVienSuaHoSo.setEnabled(enabled);
        btnNhanSuHoSoNhanVienDatLaiMk.setEnabled(enabled);
        btnNhanSuHoSoNhanVienKhoaMo.setEnabled(enabled);
    }

    // Lấy giá trị an toàn
    private static String safe(String s) { return s == null ? "" : s.trim(); }
    // Định dạng ngày
    private static String fmtDate(LocalDate d) { return d != null ? d.format(NGAY_DINH_DANG) : "—"; }
    // Định dạng tiền
    private static String fmtMoney(BigDecimal v) { return v == null ? "0đ" : TIEN_DINH_DANG.format(v) + "đ"; }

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
