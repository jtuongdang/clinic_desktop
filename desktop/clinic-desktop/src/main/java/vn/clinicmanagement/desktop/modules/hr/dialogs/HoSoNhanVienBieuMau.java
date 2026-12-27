package vn.clinicmanagement.desktop.modules.hr.dialogs;

import vn.clinicmanagement.application.hr.handler.HoSoNhanSuHandler;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.DepartmentOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.EmployeeDetail;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.PositionOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.ProfileExtra;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.RoleOption;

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
public class HoSoNhanVienBieuMau extends JPanel {
    public static final String TIEU_DE_THEM = "Thêm Nhân Viên Mới";
    public static final String TIEU_DE_CAP_NHAT = "Cập Nhật Hồ Sơ Nhân Viên";
    private static final Font VAN_BAN = new Font("Tahoma", Font.PLAIN, 12);
    private static final Color MAU_NEN_THANH_VIEN = new Color(249, 249, 249);
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0.##");
    private static final String[] HOP_DONG_CAC_LOAI = {
            "", "Thử việc", "Có thời hạn", "Không xác định thời hạn", "Cộng tác viên"
    };

    private final INhanSuRepository congDoc;
    private final int maNhanVienThanhVien; // <= 0: chế độ thêm mới
    private final int maCoSoThanhVien;
    private final int maNguoiThucHienThanhVien;
    private final Runnable batDaLuu;

    private final Map<String, JComponent> cacTruongThanhVien = new LinkedHashMap<>();
    private final List<JCheckBox> vaiTroCacHop = new ArrayList<>();
    private final List<JCheckBox> cacHopKhoa = new ArrayList<>();
    private final JPanel pnlNhanSuHoSoNhanVienVaiTro = new JPanel(new GridLayout(0, 4, 6, 4));
    private final JPanel pnlNhanSuHoSoNhanVienKhoa = new JPanel(new GridLayout(0, 4, 6, 4));
    private Set<Integer> vaiTroDaTai = Set.of();
    private Set<Integer> khoaDaTai = Set.of();

    private final JTabbedPane tabNhanSuHoSoNhanVienThe = new JTabbedPane();
    private final JLabel lblNhanSuHoSoNhanVienDangTaiThongTinNhan = new JLabel("Đang tải thông tin nhân viên...");
    private final JButton btnNhanSuHoSoNhanVienLuu2 = new JButton("▣  Lưu (F2)");

    private List<PositionOption> cacViTri = List.of();
    private boolean daTaiThanhVien;
    private boolean dangLuu;

    public HoSoNhanVienBieuMau(
            INhanSuRepository readPort,
            int employeeId,
            int facilityId,
            int actorId,
            Runnable onSaved) {
        this.congDoc = Objects.requireNonNull(readPort, "readPort");
        this.maNhanVienThanhVien = employeeId;
        this.maCoSoThanhVien = facilityId;
        this.maNguoiThucHienThanhVien = actorId;
        this.batDaLuu = onSaved;

        setLayout(new BorderLayout());
        setBackground(MAU_NEN_THANH_VIEN);

        tabNhanSuHoSoNhanVienThe.setFont(VAN_BAN.deriveFont(Font.BOLD, 12.5f));
        tabNhanSuHoSoNhanVienThe.addTab("Thông tin chung & Pháp lý", wrapScroll(buildGeneralTab()));
        tabNhanSuHoSoNhanVienThe.addTab("Công tác, Hợp đồng & Lương", wrapScroll(buildWorkAndPayrollTab()));
        tabNhanSuHoSoNhanVienThe.addTab("Phân quyền & Khoa phòng", wrapScroll(buildAccessTab()));
        add(tabNhanSuHoSoNhanVienThe, BorderLayout.CENTER);

        JPanel pnlNhanSuHoSoNhanVienChanTrang = new JPanel(new BorderLayout());
        pnlNhanSuHoSoNhanVienChanTrang.setBackground(new Color(239, 239, 239));
        pnlNhanSuHoSoNhanVienChanTrang.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(214, 214, 214)));
        pnlNhanSuHoSoNhanVienChanTrang.setPreferredSize(new Dimension(100, 43));

        JButton btnNhanSuHoSoNhanVienTrinhDon = new JButton("☰");
        btnNhanSuHoSoNhanVienTrinhDon.setFocusPainted(false);
        btnNhanSuHoSoNhanVienTrinhDon.setPreferredSize(new Dimension(42, 30));
        JPopupMenu pumNhanSuHoSoNhanVienCuaSoBatLen = new JPopupMenu();
        JMenuItem mniNhanSuHoSoNhanVienDong = new JMenuItem("Đóng");
        mniNhanSuHoSoNhanVienDong.addActionListener(e -> {
            Window cuaSo = SwingUtilities.getWindowAncestor(this);
            if (cuaSo != null) cuaSo.dispose();
        });
        pumNhanSuHoSoNhanVienCuaSoBatLen.add(mniNhanSuHoSoNhanVienDong);
        btnNhanSuHoSoNhanVienTrinhDon.addActionListener(e -> pumNhanSuHoSoNhanVienCuaSoBatLen.show(btnNhanSuHoSoNhanVienTrinhDon, 0, -pumNhanSuHoSoNhanVienCuaSoBatLen.getPreferredSize().height));

        JPanel pnlNhanSuHoSoNhanVienChanTrangTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        pnlNhanSuHoSoNhanVienChanTrangTrai.setOpaque(false);
        pnlNhanSuHoSoNhanVienChanTrangTrai.add(btnNhanSuHoSoNhanVienTrinhDon);

        lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setFont(VAN_BAN);
        lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setForeground(new Color(90, 90, 90));
        pnlNhanSuHoSoNhanVienChanTrangTrai.add(lblNhanSuHoSoNhanVienDangTaiThongTinNhan);
        pnlNhanSuHoSoNhanVienChanTrang.add(pnlNhanSuHoSoNhanVienChanTrangTrai, BorderLayout.WEST);

        btnNhanSuHoSoNhanVienLuu2.setFont(VAN_BAN.deriveFont(Font.BOLD));
        btnNhanSuHoSoNhanVienLuu2.setForeground(new Color(18, 92, 166));
        btnNhanSuHoSoNhanVienLuu2.setFocusPainted(false);
        btnNhanSuHoSoNhanVienLuu2.setPreferredSize(new Dimension(112, 30));
        btnNhanSuHoSoNhanVienLuu2.setEnabled(false);
        btnNhanSuHoSoNhanVienLuu2.addActionListener(e -> saveNhanSuHoSoNhanVien());

        JPanel pnlNhanSuHoSoNhanVienChanTrangPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
        pnlNhanSuHoSoNhanVienChanTrangPhai.setOpaque(false);
        pnlNhanSuHoSoNhanVienChanTrangPhai.add(btnNhanSuHoSoNhanVienLuu2);
        pnlNhanSuHoSoNhanVienChanTrang.add(pnlNhanSuHoSoNhanVienChanTrangPhai, BorderLayout.EAST);
        add(pnlNhanSuHoSoNhanVienChanTrang, BorderLayout.SOUTH);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "save-employee");
        getActionMap().put("save-employee", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { saveNhanSuHoSoNhanVien(); }
        });

        loadNhanSuHoSoNhanVienDuLieuBanDau();
    }

    // Kiểm tra xem có phải tạo mode
    private boolean isCreateMode() {
        return maNhanVienThanhVien <= 0;
    }

    // Bọc giao diện cuộn
    private JScrollPane wrapScroll(JPanel pnlNhanSuHoSoNhanVienKhung7) {
        JScrollPane scrNhanSuHoSoNhanVienCuon = new JScrollPane(pnlNhanSuHoSoNhanVienKhung7);
        scrNhanSuHoSoNhanVienCuon.setBorder(null);
        scrNhanSuHoSoNhanVienCuon.getVerticalScrollBar().setUnitIncrement(16);
        scrNhanSuHoSoNhanVienCuon.getViewport().setBackground(MAU_NEN_THANH_VIEN);
        return scrNhanSuHoSoNhanVienCuon;
    }

    // Dựng general thẻ
    private JPanel buildGeneralTab() {
        JPanel pnlNhanSuHoSoNhanVienKhung2 = tabContainer();
        pnlNhanSuHoSoNhanVienKhung2.add(section("Thông tin cơ bản nhân viên"));
        pnlNhanSuHoSoNhanVienKhung2.add(row(
                field("maNhanVien", isCreateMode() ? "Mã nhân viên*" : "Mã nhân viên", "code", 3),
                field("ho", "Họ và tên đệm*", "text", 4),
                field("ten", "Tên*", "text", 3),
                field("gioiTinh", "Giới tính", "gender", 2)
        ));
        pnlNhanSuHoSoNhanVienKhung2.add(row(
                field("ngaySinh", "Ngày sinh (dd/MM/yyyy)", "date", 3),
                field("soDienThoai", "Số điện thoại", "text", 3),
                field("email", "Email", "text", 3),
                field("diaChi", "Địa chỉ", "text", 3)
        ));

        pnlNhanSuHoSoNhanVienKhung2.add(Box.createVerticalStrut(10));
        pnlNhanSuHoSoNhanVienKhung2.add(section("Giấy tờ pháp lý & Liên hệ khẩn cấp"));
        pnlNhanSuHoSoNhanVienKhung2.add(row(
                field("soCccd", "Số CCCD / CMND", "text", 3),
                field("ngayCapCccd", "Ngày cấp CCCD (dd/MM/yyyy)", "date", 3),
                field("noiCapCccd", "Nơi cấp CCCD", "text", 6)
        ));
        pnlNhanSuHoSoNhanVienKhung2.add(row(
                field("lienHeKhanCap", "Người liên hệ khẩn cấp (Họ tên · Quan hệ · SĐT)", "text", 12)
        ));
        pnlNhanSuHoSoNhanVienKhung2.add(Box.createVerticalGlue());
        return pnlNhanSuHoSoNhanVienKhung2;
    }

    // Dựng làm việc và bảng lương thẻ
    private JPanel buildWorkAndPayrollTab() {
        JPanel pnlNhanSuHoSoNhanVienKhung5 = tabContainer();
        pnlNhanSuHoSoNhanVienKhung5.add(section("Tài khoản & Chuyên môn y tế"));
        pnlNhanSuHoSoNhanVienKhung5.add(row(
                field("username", "Tên đăng nhập*", "text", 3),
                field("matKhauMoi", isCreateMode() ? "Mật khẩu* (>= 6 ký tự)" : "Mật khẩu mới (để trống nếu giữ)", "password", 3),
                field("chucVu", "Chức vụ", "position", 3),
                field("trinhDoChuyenMon", "Trình độ / Học vị", "text", 3)
        ));
        pnlNhanSuHoSoNhanVienKhung5.add(row(
                field("chuyenKhoa", "Chuyên khoa", "text", 3),
                field("chungChiHanhNghe", "Số chứng chỉ hành nghề (CCHN)", "text", 3),
                field("ngayCapCchn", "Ngày cấp CCHN (dd/MM/yyyy)", "date", 3),
                field("ngayHetHanCchn", "Ngày hết hạn CCHN", "date", 3)
        ));

        pnlNhanSuHoSoNhanVienKhung5.add(Box.createVerticalStrut(10));
        pnlNhanSuHoSoNhanVienKhung5.add(section("Hợp đồng lao động, Lương & Ngân hàng"));
        pnlNhanSuHoSoNhanVienKhung5.add(row(
                field("loaiHopDong", "Loại hợp đồng", "contract", 3),
                field("ngayVaoLam", "Ngày vào làm (dd/MM/yyyy)", "date", 3),
                field("ngayHetHanHopDong", "Ngày hết hạn HĐLĐ", "date", 3),
                field("dangNhapCuoi", "Đăng nhập gần nhất", "readonly", 3)
        ));
        pnlNhanSuHoSoNhanVienKhung5.add(row(
                field("luongCoBan", "Lương cơ bản (VNĐ)", "number", 3),
                field("heSoLuong", "Hệ số lương", "number", 3),
                field("phuCap", "Phụ cấp (VNĐ)", "number", 3),
                field("maSoThueCaNhan", "Mã số thuế cá nhân", "text", 3)
        ));
        pnlNhanSuHoSoNhanVienKhung5.add(row(
                field("soTaiKhoanNganHang", "Số tài khoản ngân hàng", "text", 4),
                field("tenNganHang", "Tên ngân hàng / Chi nhánh", "text", 4),
                field("soSoBhxh", "Số sổ BHXH", "text", 4)
        ));
        pnlNhanSuHoSoNhanVienKhung5.add(row(
                field("ngayNghiViec", "Ngày nghỉ việc (dd/MM/yyyy)", "date", 3),
                field("lyDoNghiViec", "Lý do nghỉ việc", "text", 9)
        ));
        pnlNhanSuHoSoNhanVienKhung5.add(Box.createVerticalGlue());
        return pnlNhanSuHoSoNhanVienKhung5;
    }

    // Dựng access thẻ
    private JPanel buildAccessTab() {
        JPanel pnlNhanSuHoSoNhanVienKhung4 = tabContainer();
        if (!isCreateMode()) {
            JButton moPhanQuyen = new JButton("Mở quản lý phân quyền và phân công");
            moPhanQuyen.addActionListener(e -> openPermissionManager());
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
            actions.setOpaque(false);
            actions.setAlignmentX(LEFT_ALIGNMENT);
            actions.add(moPhanQuyen);
            pnlNhanSuHoSoNhanVienKhung4.add(actions);
            pnlNhanSuHoSoNhanVienKhung4.add(new JLabel("Xem quyền từng chức năng, phạm vi và lịch sử trong màn hình quản lý."));
            pnlNhanSuHoSoNhanVienKhung4.add(Box.createVerticalStrut(10));
        }
        pnlNhanSuHoSoNhanVienKhung4.add(section("Trạng thái tài khoản"));
        pnlNhanSuHoSoNhanVienKhung4.add(checkRow(new String[][]{{"hoatDong", "Đang hoạt động"}}));

        pnlNhanSuHoSoNhanVienKhung4.add(Box.createVerticalStrut(8));
        pnlNhanSuHoSoNhanVienKhung4.add(section("Vai trò phân quyền"));
        pnlNhanSuHoSoNhanVienVaiTro.setOpaque(false);
        pnlNhanSuHoSoNhanVienVaiTro.setAlignmentX(LEFT_ALIGNMENT);
        pnlNhanSuHoSoNhanVienKhung4.add(pnlNhanSuHoSoNhanVienVaiTro);

        pnlNhanSuHoSoNhanVienKhung4.add(Box.createVerticalStrut(12));
        pnlNhanSuHoSoNhanVienKhung4.add(section("Khoa / Phòng ban công tác"));
        pnlNhanSuHoSoNhanVienKhoa.setOpaque(false);
        pnlNhanSuHoSoNhanVienKhoa.setAlignmentX(LEFT_ALIGNMENT);
        pnlNhanSuHoSoNhanVienKhung4.add(pnlNhanSuHoSoNhanVienKhoa);
        pnlNhanSuHoSoNhanVienKhung4.add(Box.createVerticalGlue());
        return pnlNhanSuHoSoNhanVienKhung4;
    }

    private void openPermissionManager() {
        if (!daTaiThanhVien || dangLuu) return;
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (!vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(auth, "HE_THONG",
                vn.clinicmanagement.domain.common.enums.HanhDongQuyen.QUAN_LY_PHAN_QUYEN)) {
            JOptionPane.showMessageDialog(this, "Bạn chưa có quyền quản lý phân quyền.");
            return;
        }
        boolean changed = !vaiTroDaTai.equals(selectedIds(vaiTroCacHop, "roleId"))
                || !khoaDaTai.equals(selectedIds(cacHopKhoa, "deptId"));
        if (changed && JOptionPane.showConfirmDialog(this,
                "Thay đổi vai trò và khoa chưa lưu trong hồ sơ sẽ được thay bằng phân công mới nhất. Tiếp tục?",
                "Mở quản lý phân quyền", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        MaTranPhanQuyenVaiTroBieuMau.openNhanSuMaTranPhanQuyenHopThoai(
                this, congDoc, auth.idNhanVien(), maNhanVienThanhVien);
        daTaiThanhVien = false;
        btnNhanSuHoSoNhanVienLuu2.setEnabled(false);
        vaiTroCacHop.forEach(c -> c.setEnabled(false));
        cacHopKhoa.forEach(c -> c.setEnabled(false));
        lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText("Đang tải lại phân công…");
        new SwingWorker<EmployeeDetail, Void>() {
            @Override protected EmployeeDetail doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc))
                        .getChiTietHoSoNhanVien(maNhanVienThanhVien);
            }
            @Override protected void done() {
                try {
                    EmployeeDetail detail = Objects.requireNonNull(get());
                    vaiTroDaTai = new HashSet<>(detail.dsIdVaiTro());
                    khoaDaTai = new HashSet<>(detail.dsIdKhoa());
                    for (JCheckBox c : vaiTroCacHop) {
                        c.setSelected(vaiTroDaTai.contains(c.getClientProperty("roleId")));
                        c.setEnabled(true);
                    }
                    for (JCheckBox c : cacHopKhoa) {
                        c.setSelected(khoaDaTai.contains(c.getClientProperty("deptId")));
                        c.setEnabled(true);
                    }
                    lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText("Đã tải lại phân công.");
                    daTaiThanhVien = true;
                    btnNhanSuHoSoNhanVienLuu2.setEnabled(true);
                } catch (Exception ex) {
                    lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText("Không tải lại được phân công. Hãy đóng và mở lại hồ sơ trước khi lưu.");
                    daTaiThanhVien = false;
                }
            }
        }.execute();
    }

    private static Set<Integer> selectedIds(List<JCheckBox> boxes, String key) {
        Set<Integer> ids = new HashSet<>();
        for (JCheckBox box : boxes) if (box.isSelected()) ids.add((Integer) box.getClientProperty(key));
        return ids;
    }

    // Xử lý thẻ khung chứa
    private static JPanel tabContainer() {
        JPanel pnlNhanSuHoSoNhanVienKhung6 = new JPanel();
        pnlNhanSuHoSoNhanVienKhung6.setLayout(new BoxLayout(pnlNhanSuHoSoNhanVienKhung6, BoxLayout.Y_AXIS));
        pnlNhanSuHoSoNhanVienKhung6.setBackground(MAU_NEN_THANH_VIEN);
        pnlNhanSuHoSoNhanVienKhung6.setBorder(new EmptyBorder(12, 16, 12, 16));
        return pnlNhanSuHoSoNhanVienKhung6;
    }

    private record LoadPayload(
            EmployeeDetail detail,
            List<PositionOption> positions,
            List<RoleOption> roles,
            List<DepartmentOption> departments) {}

    // Tải ban đầu dữ liệu
    private void loadNhanSuHoSoNhanVienDuLieuBanDau() {
        new SwingWorker<LoadPayload, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected LoadPayload doInBackground() {
                EmployeeDetail chiTiet = isCreateMode() ? null : vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc)).getChiTietHoSoNhanVien(maNhanVienThanhVien);
                List<PositionOption> viTri = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc)).getDanhSachChucVu();
                List<RoleOption> cacVaiTro = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc)).getDanhSachVaiTro();
                List<DepartmentOption> depts = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc)).getDanhSachKhoaPhong(maCoSoThanhVien);
                return new LoadPayload(chiTiet, viTri, cacVaiTro, depts);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    applyLoadedPayload(get());
                } catch (Exception ex) {
                    lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setForeground(new Color(170, 0, 0));
                    lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText("Không tải được dữ liệu nhân viên: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Áp dụng loaded payload
    private void applyLoadedPayload(LoadPayload payload) {
        this.cacViTri = payload.positions() != null ? payload.positions() : List.of();
        EmployeeDetail d = payload.detail();
        if (!isCreateMode() && d == null) {
            lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setForeground(new Color(170, 0, 0));
            lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText("Không tìm thấy hồ sơ nhân viên #" + maNhanVienThanhVien);
            return;
        }

        if (isCreateMode()) {
            setText("maNhanVien", "");
            setText("ho", "");
            setText("ten", "");
            setCombo("gioiTinh", "Nam");
            setText("ngayVaoLam", LocalDate.now().format(NGAY_DINH_DANG));
            setText("luongCoBan", "0");
            setText("heSoLuong", "1");
            setText("phuCap", "0");
            setText("dangNhapCuoi", "Tài khoản mới");
            setCheck("hoatDong", true);
        } else {
            ((JTextField) cacTruongThanhVien.get("maNhanVien")).setEditable(false);
            ((JTextField) cacTruongThanhVien.get("username")).setEditable(false);
            ProfileExtra ex = d.boSung() != null ? d.boSung() : ProfileExtra.RONG;
            setText("maNhanVien", d.maNhanVien());
            setText("ho", d.ho());
            setText("ten", d.ten());
            setCombo("gioiTinh", toDisplayGender(d.gioiTinh()));
            setText("ngaySinh", formatDate(d.ngaySinh()));
            setText("soDienThoai", d.soDienThoai());
            setText("email", d.thuDienTu());
            setText("diaChi", d.diaChi());
            setText("soCccd", ex.soCccd());
            setText("ngayCapCccd", formatDate(ex.ngayCapCccd()));
            setText("noiCapCccd", ex.noiCapCccd());
            setText("lienHeKhanCap", ex.lienHeKhanCap());

            setText("username", d.tenTaiKhoan());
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
        JComboBox<String> cmpNhanSuHoSoNhanVienViTriHopChon = (JComboBox<String>) cacTruongThanhVien.get("chucVu");
        cmpNhanSuHoSoNhanVienViTriHopChon.removeAllItems();
        cmpNhanSuHoSoNhanVienViTriHopChon.addItem("");
        String tenDaChonViTri = "";
        for (PositionOption p : cacViTri) {
            cmpNhanSuHoSoNhanVienViTriHopChon.addItem(p.ten());
            if (d != null && d.maChucVu() != null && d.maChucVu() == p.id()) {
                tenDaChonViTri = p.ten();
            }
        }
        cmpNhanSuHoSoNhanVienViTriHopChon.setSelectedItem(tenDaChonViTri);

        Set<Integer> daPhanCongCacVaiTro = d != null ? new HashSet<>(d.dsIdVaiTro()) : Set.of();
        pnlNhanSuHoSoNhanVienVaiTro.removeAll();
        vaiTroCacHop.clear();
        for (RoleOption vaiTro : payload.roles()) {
            JCheckBox chkNhanSuHoSoNhanVienLuaChon5 = new JCheckBox(vaiTro.ten(), daPhanCongCacVaiTro.contains(vaiTro.id()));
            chkNhanSuHoSoNhanVienLuaChon5.setFont(VAN_BAN);
            chkNhanSuHoSoNhanVienLuaChon5.setOpaque(false);
            chkNhanSuHoSoNhanVienLuaChon5.putClientProperty("roleId", vaiTro.id());
            vaiTroCacHop.add(chkNhanSuHoSoNhanVienLuaChon5);
            pnlNhanSuHoSoNhanVienVaiTro.add(chkNhanSuHoSoNhanVienLuaChon5);
        }

        Set<Integer> daPhanCongCacKhoa = d != null ? new HashSet<>(d.dsIdKhoa()) : Set.of();
        vaiTroDaTai = new HashSet<>(daPhanCongCacVaiTro);
        khoaDaTai = new HashSet<>(daPhanCongCacKhoa);
        pnlNhanSuHoSoNhanVienKhoa.removeAll();
        cacHopKhoa.clear();
        for (DepartmentOption dept : payload.departments()) {
            JCheckBox chkNhanSuHoSoNhanVienLuaChon4 = new JCheckBox(dept.ten(), daPhanCongCacKhoa.contains(dept.id()));
            chkNhanSuHoSoNhanVienLuaChon4.setFont(VAN_BAN);
            chkNhanSuHoSoNhanVienLuaChon4.setOpaque(false);
            chkNhanSuHoSoNhanVienLuaChon4.putClientProperty("deptId", dept.id());
            cacHopKhoa.add(chkNhanSuHoSoNhanVienLuaChon4);
            pnlNhanSuHoSoNhanVienKhoa.add(chkNhanSuHoSoNhanVienLuaChon4);
        }

        daTaiThanhVien = true;
        btnNhanSuHoSoNhanVienLuu2.setEnabled(true);
        lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setForeground(new Color(90, 90, 90));
        lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText(isCreateMode()
                ? "Nhập đầy đủ thông tin các tab rồi nhấn Lưu (F2) để tạo nhân viên mới"
                : "Nhấn Lưu (F2) để cập nhật hồ sơ nhân viên");
        revalidate();
        repaint();
    }

    // Lưu dữ liệu giao diện
    public void saveNhanSuHoSoNhanVien() {
        if (dangLuu || !daTaiThanhVien) return;

        String maNv = getText("maNhanVien");
        String ho = getText("ho");
        String ten = getText("ten");
        String tenNguoiDung = getText("username");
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
        if (tenNguoiDung.isEmpty()) {
            showValidationError("Vui lòng nhập Tên đăng nhập.", 1, "username");
            return;
        }

        JPasswordField pwdNhanSuHoSoNhanVienOMatKhau = (JPasswordField) cacTruongThanhVien.get("matKhauMoi");
        char[] moiMatKhau = pwdNhanSuHoSoNhanVienOMatKhau.getPassword();
        if (isCreateMode() && (moiMatKhau == null || moiMatKhau.length < 6)) {
            showValidationError("Mật khẩu khởi tạo phải có ít nhất 6 ký tự.", 1, "matKhauMoi");
            return;
        }
        if (!isCreateMode() && moiMatKhau != null && moiMatKhau.length > 0 && moiMatKhau.length < 6) {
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
            String thongBao = ex.getMessage();
            String khoaTruong = validationFieldKey(thongBao);
            showValidationError(thongBao, isGeneralField(khoaTruong) ? 0 : 1, khoaTruong);
            return;
        }

        Integer maChucVu = null;
        String daChonViTri = getCombo("chucVu");
        for (PositionOption p : cacViTri) {
            if (p.ten().equals(daChonViTri)) {
                maChucVu = p.id();
                break;
            }
        }

        List<Integer> daChonVaiTroCacMa = new ArrayList<>();
        for (JCheckBox chkNhanSuHoSoNhanVienLuaChon3 : vaiTroCacHop) {
            if (chkNhanSuHoSoNhanVienLuaChon3.isSelected()) daChonVaiTroCacMa.add((Integer) chkNhanSuHoSoNhanVienLuaChon3.getClientProperty("roleId"));
        }
        List<Integer> daChonKhoaCacMa = new ArrayList<>();
        for (JCheckBox chkNhanSuHoSoNhanVienLuaChon : cacHopKhoa) {
            if (chkNhanSuHoSoNhanVienLuaChon.isSelected()) daChonKhoaCacMa.add((Integer) chkNhanSuHoSoNhanVienLuaChon.getClientProperty("deptId"));
        }

        ProfileExtra boSung = new ProfileExtra(
                getText("soCccd"), ngayCapCccd, getText("noiCapCccd"), getText("lienHeKhanCap"),
                getText("trinhDoChuyenMon"), getText("chuyenKhoa"), ngayCapCchn, ngayHetHanCchn,
                getCombo("loaiHopDong"), ngayHetHanHopDong, getText("soTaiKhoanNganHang"),
                getText("tenNganHang"), getText("maSoThueCaNhan"), getText("soSoBhxh")
        );

        EmployeeDetail updated = new EmployeeDetail(
                maNhanVienThanhVien, maNv, ho, ten,
                getText("soDienThoai"), getText("email"), getText("diaChi"),
                toStorageGender(getCombo("gioiTinh")), ngaySinh, maChucVu, tenNguoiDung,
                getText("chungChiHanhNghe"), ngayVaoLam, luongCoBan, heSoLuong, phuCap,
                isChecked("hoatDong"), daChonVaiTroCacMa, daChonKhoaCacMa,
                ngayNghiViec, getText("lyDoNghiViec"), null, boSung
        );

        dangLuu = true;
        btnNhanSuHoSoNhanVienLuu2.setEnabled(false);
        lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setForeground(new Color(90, 90, 90));
        lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText(isCreateMode() ? "Đang tạo hồ sơ nhân viên mới..." : "Đang lưu thông tin nhân viên...");

        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() {
                if (isCreateMode()) {
                    vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc)).createChiTietHoSoNhanVien(updated, moiMatKhau, maCoSoThanhVien, maNguoiThucHienThanhVien);
                } else {
                    vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc)).saveChiTietHoSoNhanVien(updated, moiMatKhau, maCoSoThanhVien, maNguoiThucHienThanhVien);
                }
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    get();
                    if (moiMatKhau != null) Arrays.fill(moiMatKhau, '\0');
                    if (batDaLuu != null) batDaLuu.run();
                    lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setForeground(new Color(0, 120, 0));
                    lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText("Đã lưu nhân viên " + updated.maNhanVien());
                    Window cuaSo = SwingUtilities.getWindowAncestor(HoSoNhanVienBieuMau.this);
                    if (cuaSo != null) cuaSo.dispose();
                } catch (Exception ex) {
                    lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setForeground(new Color(170, 0, 0));
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText("Lỗi khi lưu: " + msg);
                } finally {
                    dangLuu = false;
                    btnNhanSuHoSoNhanVienLuu2.setEnabled(true);
                }
            }
        }.execute();
    }

    private void showValidationError(String message, int tabIndex, String fieldKey) {
        lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setForeground(new Color(170, 0, 0));
        lblNhanSuHoSoNhanVienDangTaiThongTinNhan.setText(message);
        tabNhanSuHoSoNhanVienThe.setSelectedIndex(tabIndex);
        JComponent cmpNhanSuHoSoNhanVienTruong = cacTruongThanhVien.get(fieldKey);
        if (cmpNhanSuHoSoNhanVienTruong != null) SwingUtilities.invokeLater(cmpNhanSuHoSoNhanVienTruong::requestFocusInWindow);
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
        JLabel lblNhanSuHoSoNhanVienThongTin = new JLabel(title);
        lblNhanSuHoSoNhanVienThongTin.setFont(VAN_BAN.deriveFont(Font.BOLD, 14.5f));
        lblNhanSuHoSoNhanVienThongTin.setForeground(new Color(18, 72, 130));
        lblNhanSuHoSoNhanVienThongTin.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 226, 234)),
                new EmptyBorder(3, 0, 4, 0)));
        lblNhanSuHoSoNhanVienThongTin.setAlignmentX(LEFT_ALIGNMENT);
        lblNhanSuHoSoNhanVienThongTin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        lblNhanSuHoSoNhanVienThongTin.setPreferredSize(new Dimension(100, 28));
        return lblNhanSuHoSoNhanVienThongTin;
    }

    private record Cell(JPanel pnlNhanSuHoSoNhanVienKhung3, int width) {}

    // Tạo ô nhập
    private Cell field(String key, String title, String type, int width) {
        JPanel pnlNhanSuHoSoNhanVienKhung = new JPanel(new BorderLayout(0, 2));
        pnlNhanSuHoSoNhanVienKhung.setOpaque(false);
        pnlNhanSuHoSoNhanVienKhung.setBorder(new EmptyBorder(4, 2, 2, 4));
        JLabel lblNhanSuHoSoNhanVienThongTin2 = new JLabel(title);
        lblNhanSuHoSoNhanVienThongTin2.setFont(VAN_BAN);
        pnlNhanSuHoSoNhanVienKhung.add(lblNhanSuHoSoNhanVienThongTin2, BorderLayout.NORTH);

        JComponent cmpNhanSuHoSoNhanVienDauVao;
        if ("gender".equals(type)) {
            JComboBox<String> cmpNhanSuHoSoNhanVienDieuKhien3 = new JComboBox<>(new String[]{"", "Nam", "Nữ", "Khác"});
            cmpNhanSuHoSoNhanVienDieuKhien3.setFont(VAN_BAN.deriveFont(13f));
            cmpNhanSuHoSoNhanVienDauVao = cmpNhanSuHoSoNhanVienDieuKhien3;
        } else if ("position".equals(type)) {
            JComboBox<String> cmpNhanSuHoSoNhanVienDieuKhien4 = new JComboBox<>(new String[]{""});
            cmpNhanSuHoSoNhanVienDieuKhien4.setFont(VAN_BAN.deriveFont(13f));
            cmpNhanSuHoSoNhanVienDauVao = cmpNhanSuHoSoNhanVienDieuKhien4;
        } else if ("contract".equals(type)) {
            JComboBox<String> cmpNhanSuHoSoNhanVienDieuKhien = new JComboBox<>(HOP_DONG_CAC_LOAI);
            cmpNhanSuHoSoNhanVienDieuKhien.setFont(VAN_BAN.deriveFont(13f));
            cmpNhanSuHoSoNhanVienDauVao = cmpNhanSuHoSoNhanVienDieuKhien;
        } else if ("password".equals(type)) {
            JPasswordField pwdNhanSuHoSoNhanVienPw = new JPasswordField();
            pwdNhanSuHoSoNhanVienPw.setFont(VAN_BAN.deriveFont(13f));
            if (isCreateMode()) pwdNhanSuHoSoNhanVienPw.setBackground(new Color(255, 255, 215));
            cmpNhanSuHoSoNhanVienDauVao = pwdNhanSuHoSoNhanVienPw;
        } else {
            JTextField txtNhanSuHoSoNhanVienVanBan = new JTextField();
            txtNhanSuHoSoNhanVienVanBan.setFont(VAN_BAN.deriveFont(13f));
            if ("number".equals(type)) {
                txtNhanSuHoSoNhanVienVanBan.setHorizontalAlignment(SwingConstants.RIGHT);
                txtNhanSuHoSoNhanVienVanBan.setText("0");
            } else if ("code".equals(type)) {
                txtNhanSuHoSoNhanVienVanBan.setForeground(new Color(190, 0, 0));
                txtNhanSuHoSoNhanVienVanBan.setFont(VAN_BAN.deriveFont(Font.BOLD, 13f));
                if (isCreateMode()) txtNhanSuHoSoNhanVienVanBan.setBackground(new Color(255, 255, 215));
            } else if ("date".equals(type)) {
                txtNhanSuHoSoNhanVienVanBan.setToolTipText("dd/MM/yyyy");
            } else if ("readonly".equals(type)) {
                txtNhanSuHoSoNhanVienVanBan.setEditable(false);
                txtNhanSuHoSoNhanVienVanBan.setBackground(new Color(240, 240, 240));
            }
            if ("ho".equals(key) || "ten".equals(key) || "username".equals(key)) {
                txtNhanSuHoSoNhanVienVanBan.setBackground(new Color(255, 255, 215));
            }
            cmpNhanSuHoSoNhanVienDauVao = txtNhanSuHoSoNhanVienVanBan;
        }

        cmpNhanSuHoSoNhanVienDauVao.setName(key);
        cmpNhanSuHoSoNhanVienDauVao.setMinimumSize(new Dimension(0, 25));
        cmpNhanSuHoSoNhanVienDauVao.setPreferredSize(new Dimension(80, 25));
        cmpNhanSuHoSoNhanVienDauVao.getAccessibleContext().setAccessibleName(title);
        cacTruongThanhVien.put(key, cmpNhanSuHoSoNhanVienDauVao);
        pnlNhanSuHoSoNhanVienKhung.add(cmpNhanSuHoSoNhanVienDauVao, BorderLayout.CENTER);
        return new Cell(pnlNhanSuHoSoNhanVienKhung, width);
    }

    // Xử lý dòng
    private JPanel row(Cell... cells) {
        JPanel pnlNhanSuHoSoNhanVienDong2 = new JPanel(new GridBagLayout());
        pnlNhanSuHoSoNhanVienDong2.setOpaque(false);
        pnlNhanSuHoSoNhanVienDong2.setAlignmentX(LEFT_ALIGNMENT);
        pnlNhanSuHoSoNhanVienDong2.setPreferredSize(new Dimension(100, 50));
        pnlNhanSuHoSoNhanVienDong2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        pnlNhanSuHoSoNhanVienDong2.setMinimumSize(new Dimension(0, 50));
        int x = 0;
        for (Cell o : cells) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = x;
            c.gridy = 0;
            c.gridwidth = o.width();
            c.weightx = o.width();
            c.weighty = 1;
            c.fill = GridBagConstraints.BOTH;
            o.pnlNhanSuHoSoNhanVienKhung3().setMinimumSize(new Dimension(0, 44));
            pnlNhanSuHoSoNhanVienDong2.add(o.pnlNhanSuHoSoNhanVienKhung3(), c);
            x += o.width();
        }
        return pnlNhanSuHoSoNhanVienDong2;
    }

    // Kiểm tra dòng
    private JPanel checkRow(String[][] items) {
        JPanel pnlNhanSuHoSoNhanVienDong22 = new JPanel(new GridLayout(1, 3, 3, 0));
        pnlNhanSuHoSoNhanVienDong22.setOpaque(false);
        pnlNhanSuHoSoNhanVienDong22.setAlignmentX(LEFT_ALIGNMENT);
        pnlNhanSuHoSoNhanVienDong22.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        pnlNhanSuHoSoNhanVienDong22.setPreferredSize(new Dimension(100, 28));
        for (String[] phanTu : items) {
            JCheckBox chkNhanSuHoSoNhanVienDauVao = new JCheckBox(phanTu[1]);
            chkNhanSuHoSoNhanVienDauVao.setFont(VAN_BAN);
            chkNhanSuHoSoNhanVienDauVao.setOpaque(false);
            chkNhanSuHoSoNhanVienDauVao.setName(phanTu[0]);
            cacTruongThanhVien.put(phanTu[0], chkNhanSuHoSoNhanVienDauVao);
            pnlNhanSuHoSoNhanVienDong22.add(chkNhanSuHoSoNhanVienDauVao);
        }
        for (int i = items.length; i < 3; i++) pnlNhanSuHoSoNhanVienDong22.add(new JLabel());
        return pnlNhanSuHoSoNhanVienDong22;
    }

    // Gán nội dung chữ
    private void setText(String key, String value) {
        if (cacTruongThanhVien.get(key) instanceof JTextField txtNhanSuHoSoNhanVienTf2) txtNhanSuHoSoNhanVienTf2.setText(value != null ? value : "");
    }

    // Lấy nội dung chữ
    private String getText(String key) {
        return cacTruongThanhVien.get(key) instanceof JTextField txtNhanSuHoSoNhanVienTf ? txtNhanSuHoSoNhanVienTf.getText().trim() : "";
    }

    // Gán hộp chọn
    @SuppressWarnings("unchecked")
    private void setCombo(String key, String value) {
        if (cacTruongThanhVien.get(key) instanceof JComboBox<?> cboNhanSuHoSoNhanVienLuaChon2) {
            ((JComboBox<String>) cboNhanSuHoSoNhanVienLuaChon2).setSelectedItem(value != null ? value : "");
        }
    }

    // Lấy hộp chọn
    private String getCombo(String key) {
        return cacTruongThanhVien.get(key) instanceof JComboBox<?> cboNhanSuHoSoNhanVienLuaChon ? Objects.toString(cboNhanSuHoSoNhanVienLuaChon.getSelectedItem(), "").trim() : "";
    }

    // Gán kiểm tra
    private void setCheck(String key, boolean checked) {
        if (cacTruongThanhVien.get(key) instanceof JCheckBox chkNhanSuHoSoNhanVienLuaChon6) chkNhanSuHoSoNhanVienLuaChon6.setSelected(checked);
    }

    // Kiểm tra xem có phải checked
    private boolean isChecked(String key) {
        return cacTruongThanhVien.get(key) instanceof JCheckBox chkNhanSuHoSoNhanVienLuaChon2 && chkNhanSuHoSoNhanVienLuaChon2.isSelected();
    }

    // Định dạng ngày
    private static String formatDate(LocalDate d) {
        return d != null ? d.format(NGAY_DINH_DANG) : "";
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
        return value == null ? "0" : TIEN_DINH_DANG.format(value);
    }

    // Phân tích ngày
    private static LocalDate parseDate(String text, String label) {
        if (text == null || text.isBlank()) return null;
        try {
            return LocalDate.parse(text.trim(), NGAY_DINH_DANG);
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
    public boolean isLoaded() { return daTaiThanhVien; }
    // Lấy ô nhập
    public JComponent getField(String key) { return cacTruongThanhVien.get(key); }
    // Lấy lưu nút bấm
    public JButton getSaveButton() { return btnNhanSuHoSoNhanVienLuu2; }
    // Lấy trạng thái nội dung chữ
    public String getStatusText() { return lblNhanSuHoSoNhanVienDangTaiThongTinNhan.getText(); }
    // Lấy vai trò boxes
    public List<JCheckBox> getRoleBoxes() { return List.copyOf(vaiTroCacHop); }
    // Lấy khoa boxes
    public List<JCheckBox> getDeptBoxes() { return List.copyOf(cacHopKhoa); }

    // Hiển thị tạo hộp thoại
    public static void openNhanSuTaoHoSoNhanVienHopThoai(
            Component parent, INhanSuRepository readPort, int facilityId, int actorId, Runnable onSaved) {
        openNhanSuHoSoNhanVienDangMo(parent, TIEU_DE_THEM, readPort, 0, facilityId, actorId, onSaved);
    }

    // Hiển thị hộp thoại
    public static void openNhanSuHoSoNhanVienHopThoai(
            Component parent, INhanSuRepository readPort, int employeeId, int facilityId, int actorId, Runnable onSaved) {
        openNhanSuHoSoNhanVienDangMo(parent, TIEU_DE_CAP_NHAT, readPort, employeeId, facilityId, actorId, onSaved);
    }

    // Mở hộp thoại
    private static void openNhanSuHoSoNhanVienDangMo(
            Component parent, String title, INhanSuRepository readPort,
            int employeeId, int facilityId, int actorId, Runnable onSaved) {
        Window chuSoHuu = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog hopThoai = new JDialog(chuSoHuu, title, Dialog.ModalityType.APPLICATION_MODAL);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        HoSoNhanVienBieuMau cmpNhanSuHoSoNhanVienDieuKhien2 = new HoSoNhanVienBieuMau(readPort, employeeId, facilityId, actorId, onSaved);
        hopThoai.setContentPane(cmpNhanSuHoSoNhanVienDieuKhien2);
        hopThoai.setSize(980, 620);
        hopThoai.setMinimumSize(new Dimension(780, 500));
        hopThoai.setLocationRelativeTo(chuSoHuu);
        hopThoai.setVisible(true);
    }
}
