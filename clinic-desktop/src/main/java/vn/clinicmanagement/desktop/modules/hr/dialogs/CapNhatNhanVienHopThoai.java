package vn.clinicmanagement.desktop.modules.hr.dialogs;

import vn.clinicmanagement.application.hr.NhanSuReadPort;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.DepartmentOption;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.EmployeeDetail;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.PositionOption;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.ProfileExtra;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.RoleOption;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

/**
 * Form thêm mới và cập nhật hồ sơ nhân viên đầy đủ theo phong cách EHC, chia 3 tab:
 * Thông tin chung & Pháp lý · Công tác, Hợp đồng & Lương · Phân quyền & Khoa phòng.
 */
public class CapNhatNhanVienHopThoai extends JPanel {
    private static final Font TEXT = new Font("Tahoma", Font.PLAIN, 12);
    private static final Color BG = new Color(249, 249, 249);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat MONEY_FMT = new DecimalFormat("#,##0.##");
    private static final String[] CONTRACT_TYPES = {
            "", "Thử việc", "Có thời hạn", "Không xác định thời hạn", "Cộng tác viên"
    };

    private final NhanSuReadPort readPort;
    private final int employeeId; // <= 0: chế độ thêm mới
    private final int facilityId;
    private final int actorId;
    private final Runnable onSaved;

    private final Map<String, JComponent> fields = new LinkedHashMap<>();
    private final List<JCheckBox> roleBoxes = new ArrayList<>();
    private final List<JCheckBox> deptBoxes = new ArrayList<>();
    private final JPanel rolesPanel = new JPanel(new GridLayout(0, 4, 6, 4));
    private final JPanel deptsPanel = new JPanel(new GridLayout(0, 4, 6, 4));

    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel status = new JLabel("Đang tải thông tin nhân viên...");
    private final JButton save = new JButton("▣  Lưu (F2)");

    private List<PositionOption> positions = List.of();
    private boolean loaded;
    private boolean saving;

    public CapNhatNhanVienHopThoai(
            NhanSuReadPort readPort,
            int employeeId,
            int facilityId,
            int actorId,
            Runnable onSaved) {
        this.readPort = Objects.requireNonNull(readPort, "readPort");
        this.employeeId = employeeId;
        this.facilityId = facilityId;
        this.actorId = actorId;
        this.onSaved = onSaved;

        setLayout(new BorderLayout());
        setBackground(BG);

        tabs.setFont(TEXT.deriveFont(Font.BOLD, 12.5f));
        tabs.addTab("Thông tin chung & Pháp lý", wrapScroll(buildGeneralTab()));
        tabs.addTab("Công tác, Hợp đồng & Lương", wrapScroll(buildWorkAndPayrollTab()));
        tabs.addTab("Phân quyền & Khoa phòng", wrapScroll(buildAccessTab()));
        add(tabs, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(239, 239, 239));
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(214, 214, 214)));
        footer.setPreferredSize(new Dimension(100, 43));

        JButton menu = new JButton("☰");
        menu.setFocusPainted(false);
        menu.setPreferredSize(new Dimension(42, 30));
        JPopupMenu popup = new JPopupMenu();
        JMenuItem close = new JMenuItem("Đóng");
        close.addActionListener(e -> {
            Window window = SwingUtilities.getWindowAncestor(this);
            if (window != null) window.dispose();
        });
        popup.add(close);
        menu.addActionListener(e -> popup.show(menu, 0, -popup.getPreferredSize().height));

        JPanel leftFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        leftFooter.setOpaque(false);
        leftFooter.add(menu);

        status.setFont(TEXT);
        status.setForeground(new Color(90, 90, 90));
        leftFooter.add(status);
        footer.add(leftFooter, BorderLayout.WEST);

        save.setFont(TEXT.deriveFont(Font.BOLD));
        save.setForeground(new Color(18, 92, 166));
        save.setFocusPainted(false);
        save.setPreferredSize(new Dimension(112, 30));
        save.setEnabled(false);
        save.addActionListener(e -> save());

        JPanel rightFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
        rightFooter.setOpaque(false);
        rightFooter.add(save);
        footer.add(rightFooter, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "save-employee");
        getActionMap().put("save-employee", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { save(); }
        });

        loadInitialData();
    }

    // Kiểm tra xem có phải tạo mode
    private boolean isCreateMode() {
        return employeeId <= 0;
    }

    // Bọc giao diện cuộn
    private JScrollPane wrapScroll(JPanel panel) {
        JScrollPane scroll = new JScrollPane(panel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(BG);
        return scroll;
    }

    // Dựng general thẻ
    private JPanel buildGeneralTab() {
        JPanel p = tabContainer();
        p.add(section("Thông tin cơ bản nhân viên"));
        p.add(row(
                field("maNhanVien", isCreateMode() ? "Mã nhân viên*" : "Mã nhân viên", "code", 3),
                field("ho", "Họ và tên đệm*", "text", 4),
                field("ten", "Tên*", "text", 3),
                field("gioiTinh", "Giới tính", "gender", 2)
        ));
        p.add(row(
                field("ngaySinh", "Ngày sinh (dd/MM/yyyy)", "date", 3),
                field("soDienThoai", "Số điện thoại", "text", 3),
                field("email", "Email", "text", 3),
                field("diaChi", "Địa chỉ", "text", 3)
        ));

        p.add(Box.createVerticalStrut(10));
        p.add(section("Giấy tờ pháp lý & Liên hệ khẩn cấp"));
        p.add(row(
                field("soCccd", "Số CCCD / CMND", "text", 3),
                field("ngayCapCccd", "Ngày cấp CCCD (dd/MM/yyyy)", "date", 3),
                field("noiCapCccd", "Nơi cấp CCCD", "text", 6)
        ));
        p.add(row(
                field("lienHeKhanCap", "Người liên hệ khẩn cấp (Họ tên · Quan hệ · SĐT)", "text", 12)
        ));
        p.add(Box.createVerticalGlue());
        return p;
    }

    // Dựng làm việc và bảng lương thẻ
    private JPanel buildWorkAndPayrollTab() {
        JPanel p = tabContainer();
        p.add(section("Tài khoản & Chuyên môn y tế"));
        p.add(row(
                field("username", "Tên đăng nhập*", "text", 3),
                field("matKhauMoi", isCreateMode() ? "Mật khẩu* (>= 6 ký tự)" : "Mật khẩu mới (để trống nếu giữ)", "password", 3),
                field("chucVu", "Chức vụ", "position", 3),
                field("trinhDoChuyenMon", "Trình độ / Học vị", "text", 3)
        ));
        p.add(row(
                field("chuyenKhoa", "Chuyên khoa", "text", 3),
                field("chungChiHanhNghe", "Số chứng chỉ hành nghề (CCHN)", "text", 3),
                field("ngayCapCchn", "Ngày cấp CCHN (dd/MM/yyyy)", "date", 3),
                field("ngayHetHanCchn", "Ngày hết hạn CCHN", "date", 3)
        ));

        p.add(Box.createVerticalStrut(10));
        p.add(section("Hợp đồng lao động, Lương & Ngân hàng"));
        p.add(row(
                field("loaiHopDong", "Loại hợp đồng", "contract", 3),
                field("ngayVaoLam", "Ngày vào làm (dd/MM/yyyy)", "date", 3),
                field("ngayHetHanHopDong", "Ngày hết hạn HĐLĐ", "date", 3),
                field("dangNhapCuoi", "Đăng nhập gần nhất", "readonly", 3)
        ));
        p.add(row(
                field("luongCoBan", "Lương cơ bản (VNĐ)", "number", 3),
                field("heSoLuong", "Hệ số lương", "number", 3),
                field("phuCap", "Phụ cấp (VNĐ)", "number", 3),
                field("maSoThueCaNhan", "Mã số thuế cá nhân", "text", 3)
        ));
        p.add(row(
                field("soTaiKhoanNganHang", "Số tài khoản ngân hàng", "text", 4),
                field("tenNganHang", "Tên ngân hàng / Chi nhánh", "text", 4),
                field("soSoBhxh", "Số sổ BHXH", "text", 4)
        ));
        p.add(row(
                field("ngayNghiViec", "Ngày nghỉ việc (dd/MM/yyyy)", "date", 3),
                field("lyDoNghiViec", "Lý do nghỉ việc", "text", 9)
        ));
        p.add(Box.createVerticalGlue());
        return p;
    }

    // Dựng access thẻ
    private JPanel buildAccessTab() {
        JPanel p = tabContainer();
        p.add(section("Trạng thái tài khoản"));
        p.add(checkRow(new String[][]{{"hoatDong", "Đang hoạt động"}}));

        p.add(Box.createVerticalStrut(8));
        p.add(section("Vai trò phân quyền"));
        rolesPanel.setOpaque(false);
        rolesPanel.setAlignmentX(LEFT_ALIGNMENT);
        p.add(rolesPanel);

        p.add(Box.createVerticalStrut(12));
        p.add(section("Khoa / Phòng ban công tác"));
        deptsPanel.setOpaque(false);
        deptsPanel.setAlignmentX(LEFT_ALIGNMENT);
        p.add(deptsPanel);
        p.add(Box.createVerticalGlue());
        return p;
    }

    // Xử lý thẻ khung chứa
    private static JPanel tabContainer() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(12, 16, 12, 16));
        return p;
    }

    private record LoadPayload(
            EmployeeDetail detail,
            List<PositionOption> positions,
            List<RoleOption> roles,
            List<DepartmentOption> departments) {}

    // Tải ban đầu dữ liệu
    private void loadInitialData() {
        new SwingWorker<LoadPayload, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected LoadPayload doInBackground() {
                EmployeeDetail detail = isCreateMode() ? null : readPort.getEmployeeDetail(employeeId);
                List<PositionOption> pos = readPort.listPositions();
                List<RoleOption> roles = readPort.listRoles();
                List<DepartmentOption> depts = readPort.listDepartments(facilityId);
                return new LoadPayload(detail, pos, roles, depts);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    applyLoadedPayload(get());
                } catch (Exception ex) {
                    status.setForeground(new Color(170, 0, 0));
                    status.setText("Không tải được dữ liệu nhân viên: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Áp dụng loaded payload
    private void applyLoadedPayload(LoadPayload payload) {
        this.positions = payload.positions() != null ? payload.positions() : List.of();
        EmployeeDetail d = payload.detail();
        if (!isCreateMode() && d == null) {
            status.setForeground(new Color(170, 0, 0));
            status.setText("Không tìm thấy hồ sơ nhân viên #" + employeeId);
            return;
        }

        if (isCreateMode()) {
            setText("maNhanVien", "");
            setText("ho", "");
            setText("ten", "");
            setCombo("gioiTinh", "Nam");
            setText("ngayVaoLam", LocalDate.now().format(DATE_FMT));
            setText("luongCoBan", "0");
            setText("heSoLuong", "1");
            setText("phuCap", "0");
            setText("dangNhapCuoi", "Tài khoản mới");
            setCheck("hoatDong", true);
        } else {
            ((JTextField) fields.get("maNhanVien")).setEditable(false);
            ((JTextField) fields.get("username")).setEditable(false);
            ProfileExtra ex = d.extra() != null ? d.extra() : ProfileExtra.EMPTY;
            setText("maNhanVien", d.maNhanVien());
            setText("ho", d.ho());
            setText("ten", d.ten());
            setCombo("gioiTinh", toDisplayGender(d.gioiTinh()));
            setText("ngaySinh", formatDate(d.ngaySinh()));
            setText("soDienThoai", d.soDienThoai());
            setText("email", d.email());
            setText("diaChi", d.diaChi());
            setText("soCccd", ex.soCccd());
            setText("ngayCapCccd", formatDate(ex.ngayCapCccd()));
            setText("noiCapCccd", ex.noiCapCccd());
            setText("lienHeKhanCap", ex.lienHeKhanCap());

            setText("username", d.username());
            setText("matKhauMoi", "");
            setText("trinhDoChuyenMon", ex.trinhDoChuyenMon());
            setText("chuyenKhoa", ex.chuyenKhoa());
            setText("chungChiHanhNghe", d.chungChiHanhNghe());
            setText("ngayCapCchn", formatDate(ex.ngayCapCchn()));
            setText("ngayHetHanCchn", formatDate(ex.ngayHetHanCchn()));
            setCombo("loaiHopDong", ex.loaiHopDong());
            setText("ngayVaoLam", formatDate(d.ngayVaoLam()));
            setText("ngayHetHanHopDong", formatDate(ex.ngayHetHanHopDong()));
            setText("luongCoBan", formatDecimal(d.luongCoBan()));
            setText("heSoLuong", formatDecimal(d.heSoLuong()));
            setText("phuCap", formatDecimal(d.phuCap()));
            setText("soTaiKhoanNganHang", ex.soTaiKhoanNganHang());
            setText("tenNganHang", ex.tenNganHang());
            setText("maSoThueCaNhan", ex.maSoThueCaNhan());
            setText("soSoBhxh", ex.soSoBhxh());
            setText("ngayNghiViec", formatDate(d.ngayNghiViec()));
            setText("lyDoNghiViec", d.lyDoNghiViec());
            setText("dangNhapCuoi", d.dangNhapCuoi() != null
                    ? d.dangNhapCuoi().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    : "Chưa đăng nhập");
            setCheck("hoatDong", d.hoatDong());
        }

        @SuppressWarnings("unchecked")
        JComboBox<String> posCombo = (JComboBox<String>) fields.get("chucVu");
        posCombo.removeAllItems();
        posCombo.addItem("");
        String selectedPosName = "";
        for (PositionOption p : positions) {
            posCombo.addItem(p.name());
            if (d != null && d.maChucVu() != null && d.maChucVu() == p.id()) {
                selectedPosName = p.name();
            }
        }
        posCombo.setSelectedItem(selectedPosName);

        Set<Integer> assignedRoles = d != null ? new HashSet<>(d.roleIds()) : Set.of();
        rolesPanel.removeAll();
        roleBoxes.clear();
        for (RoleOption role : payload.roles()) {
            JCheckBox cb = new JCheckBox(role.name(), assignedRoles.contains(role.id()));
            cb.setFont(TEXT);
            cb.setOpaque(false);
            cb.putClientProperty("roleId", role.id());
            roleBoxes.add(cb);
            rolesPanel.add(cb);
        }

        Set<Integer> assignedDepts = d != null ? new HashSet<>(d.departmentIds()) : Set.of();
        deptsPanel.removeAll();
        deptBoxes.clear();
        for (DepartmentOption dept : payload.departments()) {
            JCheckBox cb = new JCheckBox(dept.name(), assignedDepts.contains(dept.id()));
            cb.setFont(TEXT);
            cb.setOpaque(false);
            cb.putClientProperty("deptId", dept.id());
            deptBoxes.add(cb);
            deptsPanel.add(cb);
        }

        loaded = true;
        save.setEnabled(true);
        status.setForeground(new Color(90, 90, 90));
        status.setText(isCreateMode()
                ? "Nhập đầy đủ thông tin các tab rồi nhấn Lưu (F2) để tạo nhân viên mới"
                : "Nhấn Lưu (F2) để cập nhật hồ sơ nhân viên");
        revalidate();
        repaint();
    }

    // Lưu dữ liệu giao diện
    public void save() {
        if (saving || !loaded) return;

        String maNv = getText("maNhanVien");
        String ho = getText("ho");
        String ten = getText("ten");
        String username = getText("username");
        if (isCreateMode() && maNv.isEmpty()) {
            showValidationError("Vui lòng nhập Mã nhân viên.", 0, "maNhanVien");
            return;
        }
        if (ho.isEmpty()) {
            showValidationError("Vui lòng nhập Họ và tên đệm.", 0, "ho");
            return;
        }
        if (ten.isEmpty()) {
            showValidationError("Vui lòng nhập Tên.", 0, "ten");
            return;
        }
        if (username.isEmpty()) {
            showValidationError("Vui lòng nhập Tên đăng nhập.", 1, "username");
            return;
        }

        JPasswordField pwField = (JPasswordField) fields.get("matKhauMoi");
        char[] newPassword = pwField.getPassword();
        if (isCreateMode() && (newPassword == null || newPassword.length < 6)) {
            showValidationError("Mật khẩu khởi tạo phải có ít nhất 6 ký tự.", 1, "matKhauMoi");
            return;
        }
        if (!isCreateMode() && newPassword != null && newPassword.length > 0 && newPassword.length < 6) {
            showValidationError("Mật khẩu mới phải có ít nhất 6 ký tự.", 1, "matKhauMoi");
            return;
        }

        LocalDate ngaySinh, ngayVaoLam, ngayNghiViec, ngayCapCccd, ngayCapCchn, ngayHetHanCchn, ngayHetHanHopDong;
        BigDecimal luongCoBan, heSoLuong, phuCap;
        try {
            ngaySinh = parseDate(getText("ngaySinh"), "Ngày sinh");
            ngayCapCccd = parseDate(getText("ngayCapCccd"), "Ngày cấp CCCD");
            ngayVaoLam = parseDate(getText("ngayVaoLam"), "Ngày vào làm");
            ngayNghiViec = parseDate(getText("ngayNghiViec"), "Ngày nghỉ việc");
            ngayCapCchn = parseDate(getText("ngayCapCchn"), "Ngày cấp CCHN");
            ngayHetHanCchn = parseDate(getText("ngayHetHanCchn"), "Ngày hết hạn CCHN");
            ngayHetHanHopDong = parseDate(getText("ngayHetHanHopDong"), "Ngày hết hạn HĐLĐ");
            luongCoBan = parseDecimal(getText("luongCoBan"), "Lương cơ bản");
            heSoLuong = parseDecimal(getText("heSoLuong"), "Hệ số lương");
            phuCap = parseDecimal(getText("phuCap"), "Phụ cấp");
        } catch (IllegalArgumentException ex) {
            String message = ex.getMessage();
            String fieldKey = validationFieldKey(message);
            showValidationError(message, isGeneralField(fieldKey) ? 0 : 1, fieldKey);
            return;
        }

        Integer maChucVu = null;
        String selectedPos = getCombo("chucVu");
        for (PositionOption p : positions) {
            if (p.name().equals(selectedPos)) {
                maChucVu = p.id();
                break;
            }
        }

        List<Integer> selectedRoleIds = new ArrayList<>();
        for (JCheckBox cb : roleBoxes) {
            if (cb.isSelected()) selectedRoleIds.add((Integer) cb.getClientProperty("roleId"));
        }
        List<Integer> selectedDeptIds = new ArrayList<>();
        for (JCheckBox cb : deptBoxes) {
            if (cb.isSelected()) selectedDeptIds.add((Integer) cb.getClientProperty("deptId"));
        }

        ProfileExtra extra = new ProfileExtra(
                getText("soCccd"), ngayCapCccd, getText("noiCapCccd"), getText("lienHeKhanCap"),
                getText("trinhDoChuyenMon"), getText("chuyenKhoa"), ngayCapCchn, ngayHetHanCchn,
                getCombo("loaiHopDong"), ngayHetHanHopDong, getText("soTaiKhoanNganHang"),
                getText("tenNganHang"), getText("maSoThueCaNhan"), getText("soSoBhxh")
        );

        EmployeeDetail updated = new EmployeeDetail(
                employeeId, maNv, ho, ten,
                getText("soDienThoai"), getText("email"), getText("diaChi"),
                toStorageGender(getCombo("gioiTinh")), ngaySinh, maChucVu, username,
                getText("chungChiHanhNghe"), ngayVaoLam, luongCoBan, heSoLuong, phuCap,
                isChecked("hoatDong"), selectedRoleIds, selectedDeptIds,
                ngayNghiViec, getText("lyDoNghiViec"), null, extra
        );

        saving = true;
        save.setEnabled(false);
        status.setForeground(new Color(90, 90, 90));
        status.setText(isCreateMode() ? "Đang tạo hồ sơ nhân viên mới..." : "Đang lưu thông tin nhân viên...");

        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() {
                if (isCreateMode()) {
                    readPort.createEmployeeDetail(updated, newPassword, facilityId, actorId);
                } else {
                    readPort.saveEmployeeDetail(updated, newPassword, facilityId, actorId);
                }
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    get();
                    if (newPassword != null) Arrays.fill(newPassword, '\0');
                    if (onSaved != null) onSaved.run();
                    status.setForeground(new Color(0, 120, 0));
                    status.setText("Đã lưu nhân viên " + updated.maNhanVien());
                    Window window = SwingUtilities.getWindowAncestor(CapNhatNhanVienHopThoai.this);
                    if (window != null) window.dispose();
                } catch (Exception ex) {
                    status.setForeground(new Color(170, 0, 0));
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    status.setText("Lỗi khi lưu: " + msg);
                } finally {
                    saving = false;
                    save.setEnabled(true);
                }
            }
        }.execute();
    }

    private void showValidationError(String message, int tabIndex, String fieldKey) {
        status.setForeground(new Color(170, 0, 0));
        status.setText(message);
        tabs.setSelectedIndex(tabIndex);
        JComponent field = fields.get(fieldKey);
        if (field != null) SwingUtilities.invokeLater(field::requestFocusInWindow);
    }

    private static String validationFieldKey(String message) {
        if (message == null) return "";
        String normalized = message.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("ngày sinh ")) return "ngaySinh";
        if (normalized.startsWith("ngày cấp cccd ")) return "ngayCapCccd";
        if (normalized.startsWith("ngày vào làm ")) return "ngayVaoLam";
        if (normalized.startsWith("ngày nghỉ việc ")) return "ngayNghiViec";
        if (normalized.startsWith("ngày cấp cchn ")) return "ngayCapCchn";
        if (normalized.startsWith("ngày hết hạn cchn ")) return "ngayHetHanCchn";
        if (normalized.startsWith("ngày hết hạn hđlđ ")) return "ngayHetHanHopDong";
        if (normalized.startsWith("lương cơ bản ")) return "luongCoBan";
        if (normalized.startsWith("hệ số lương ")) return "heSoLuong";
        if (normalized.startsWith("phụ cấp ")) return "phuCap";
        return "";
    }

    private static boolean isGeneralField(String key) {
        return Set.of("ngaySinh", "ngayCapCccd").contains(key);
    }

    // Tạo mục
    private JLabel section(String title) {
        JLabel label = new JLabel(title);
        label.setFont(TEXT.deriveFont(Font.BOLD, 14.5f));
        label.setForeground(new Color(18, 72, 130));
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 226, 234)),
                new EmptyBorder(3, 0, 4, 0)));
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        label.setPreferredSize(new Dimension(100, 28));
        return label;
    }

    private record Cell(JPanel panel, int width) {}

    // Tạo ô nhập
    private Cell field(String key, String title, String type, int width) {
        JPanel cell = new JPanel(new BorderLayout(0, 2));
        cell.setOpaque(false);
        cell.setBorder(new EmptyBorder(4, 2, 2, 4));
        JLabel label = new JLabel(title);
        label.setFont(TEXT);
        cell.add(label, BorderLayout.NORTH);

        JComponent input;
        if ("gender".equals(type)) {
            JComboBox<String> combo = new JComboBox<>(new String[]{"", "Nam", "Nữ", "Khác"});
            combo.setFont(TEXT.deriveFont(13f));
            input = combo;
        } else if ("position".equals(type)) {
            JComboBox<String> combo = new JComboBox<>(new String[]{""});
            combo.setFont(TEXT.deriveFont(13f));
            input = combo;
        } else if ("contract".equals(type)) {
            JComboBox<String> combo = new JComboBox<>(CONTRACT_TYPES);
            combo.setFont(TEXT.deriveFont(13f));
            input = combo;
        } else if ("password".equals(type)) {
            JPasswordField pw = new JPasswordField();
            pw.setFont(TEXT.deriveFont(13f));
            if (isCreateMode()) pw.setBackground(new Color(255, 255, 215));
            input = pw;
        } else {
            JTextField text = new JTextField();
            text.setFont(TEXT.deriveFont(13f));
            if ("number".equals(type)) {
                text.setHorizontalAlignment(SwingConstants.RIGHT);
                text.setText("0");
            } else if ("code".equals(type)) {
                text.setForeground(new Color(190, 0, 0));
                text.setFont(TEXT.deriveFont(Font.BOLD, 13f));
                if (isCreateMode()) text.setBackground(new Color(255, 255, 215));
            } else if ("date".equals(type)) {
                text.setToolTipText("dd/MM/yyyy");
            } else if ("readonly".equals(type)) {
                text.setEditable(false);
                text.setBackground(new Color(240, 240, 240));
            }
            if ("ho".equals(key) || "ten".equals(key) || "username".equals(key)) {
                text.setBackground(new Color(255, 255, 215));
            }
            input = text;
        }

        input.setName(key);
        input.setMinimumSize(new Dimension(0, 25));
        input.setPreferredSize(new Dimension(80, 25));
        input.getAccessibleContext().setAccessibleName(title);
        fields.put(key, input);
        cell.add(input, BorderLayout.CENTER);
        return new Cell(cell, width);
    }

    // Xử lý dòng
    private JPanel row(Cell... cells) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setPreferredSize(new Dimension(100, 50));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        row.setMinimumSize(new Dimension(0, 50));
        int x = 0;
        for (Cell cell : cells) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = x;
            c.gridy = 0;
            c.gridwidth = cell.width();
            c.weightx = cell.width();
            c.weighty = 1;
            c.fill = GridBagConstraints.BOTH;
            cell.panel().setMinimumSize(new Dimension(0, 44));
            row.add(cell.panel(), c);
            x += cell.width();
        }
        return row;
    }

    // Kiểm tra dòng
    private JPanel checkRow(String[][] items) {
        JPanel row = new JPanel(new GridLayout(1, 3, 3, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        row.setPreferredSize(new Dimension(100, 28));
        for (String[] item : items) {
            JCheckBox input = new JCheckBox(item[1]);
            input.setFont(TEXT);
            input.setOpaque(false);
            input.setName(item[0]);
            fields.put(item[0], input);
            row.add(input);
        }
        for (int i = items.length; i < 3; i++) row.add(new JLabel());
        return row;
    }

    // Gán nội dung chữ
    private void setText(String key, String value) {
        if (fields.get(key) instanceof JTextField tf) tf.setText(value != null ? value : "");
    }

    // Lấy nội dung chữ
    private String getText(String key) {
        return fields.get(key) instanceof JTextField tf ? tf.getText().trim() : "";
    }

    // Gán hộp chọn
    @SuppressWarnings("unchecked")
    private void setCombo(String key, String value) {
        if (fields.get(key) instanceof JComboBox<?> combo) {
            ((JComboBox<String>) combo).setSelectedItem(value != null ? value : "");
        }
    }

    // Lấy hộp chọn
    private String getCombo(String key) {
        return fields.get(key) instanceof JComboBox<?> combo ? Objects.toString(combo.getSelectedItem(), "").trim() : "";
    }

    // Gán kiểm tra
    private void setCheck(String key, boolean checked) {
        if (fields.get(key) instanceof JCheckBox cb) cb.setSelected(checked);
    }

    // Kiểm tra xem có phải checked
    private boolean isChecked(String key) {
        return fields.get(key) instanceof JCheckBox cb && cb.isSelected();
    }

    // Định dạng ngày
    private static String formatDate(LocalDate d) {
        return d != null ? d.format(DATE_FMT) : "";
    }

    // Chuyển sang display giới tính
    private static String toDisplayGender(String code) {
        if (code == null) return "";
        return switch (code.trim().toUpperCase(Locale.ROOT)) {
            case "M", "NAM" -> "Nam";
            case "F", "NU", "NỮ" -> "Nữ";
            case "O", "KHAC", "KHÁC" -> "Khác";
            default -> code.trim();
        };
    }

    // Chuyển sang storage giới tính
    private static String toStorageGender(String label) {
        if (label == null) return "";
        return switch (label.trim().toLowerCase(Locale.ROOT)) {
            case "nam" -> "M";
            case "nữ", "nu" -> "F";
            case "khác", "khac" -> "O";
            default -> label.trim();
        };
    }

    // Định dạng decimal
    private static String formatDecimal(BigDecimal value) {
        return value == null ? "0" : MONEY_FMT.format(value);
    }

    // Phân tích ngày
    private static LocalDate parseDate(String text, String label) {
        if (text == null || text.isBlank()) return null;
        try {
            return LocalDate.parse(text.trim(), DATE_FMT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(label + " không đúng định dạng dd/MM/yyyy.");
        }
    }

    // Phân tích decimal
    private static BigDecimal parseDecimal(String text, String label) {
        if (text == null || text.isBlank()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(text.trim().replace(",", "").replace(" ", ""));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " phải là số hợp lệ.");
        }
    }

    // Kiểm tra xem có phải loaded
    public boolean isLoaded() { return loaded; }
    // Lấy ô nhập
    public JComponent getField(String key) { return fields.get(key); }
    // Lấy lưu nút bấm
    public JButton getSaveButton() { return save; }
    // Lấy trạng thái nội dung chữ
    public String getStatusText() { return status.getText(); }
    // Lấy vai trò boxes
    public List<JCheckBox> getRoleBoxes() { return List.copyOf(roleBoxes); }
    // Lấy khoa boxes
    public List<JCheckBox> getDeptBoxes() { return List.copyOf(deptBoxes); }

    // Hiển thị tạo hộp thoại
    public static void showCreateDialog(
            Component parent, NhanSuReadPort readPort, int facilityId, int actorId, Runnable onSaved) {
        openModal(parent, "JTuongTech - Thêm Nhân Viên Mới", readPort, 0, facilityId, actorId, onSaved);
    }

    // Hiển thị hộp thoại
    public static void showDialog(
            Component parent, NhanSuReadPort readPort, int employeeId, int facilityId, int actorId, Runnable onSaved) {
        openModal(parent, "JTuongTech - Cập Nhật Hồ Sơ Nhân Viên", readPort, employeeId, facilityId, actorId, onSaved);
    }

    // Mở hộp thoại
    private static void openModal(
            Component parent, String title, NhanSuReadPort readPort,
            int employeeId, int facilityId, int actorId, Runnable onSaved) {
        Window owner = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        CapNhatNhanVienHopThoai panel = new CapNhatNhanVienHopThoai(readPort, employeeId, facilityId, actorId, onSaved);
        dialog.setContentPane(panel);
        dialog.setSize(980, 620);
        dialog.setMinimumSize(new Dimension(780, 500));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
