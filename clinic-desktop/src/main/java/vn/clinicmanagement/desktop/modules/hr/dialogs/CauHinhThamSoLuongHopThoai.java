package vn.clinicmanagement.desktop.modules.hr.dialogs;

import vn.clinicmanagement.application.hr.handler.HoSoNhanSuHandler;
import vn.clinicmanagement.desktop.modules.system.HeThongTieuDe;

import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.DepartmentOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.RoleOption;
import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;
import vn.clinicmanagement.application.payroll.policy.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Hộp thoại quản lý bảng cấu hình tham số lương theo vai trò / khoa. */
public final class CauHinhThamSoLuongHopThoai extends JDialog {
    private static final NumberFormat TIEN_DINH_DANG = NumberFormat.getNumberInstance(Locale.US);

    private final CauHinhThamSoLuongHandler boXuLyThanhVien;
    private final INhanSuRepository congDoc;

    private final DefaultTableModel moHinhThanhVien = new DefaultTableModel(new String[]{
            "ID", "Vai trò", "Khoa", "Đơn giá khám", "Công chuẩn", "Giờ chuẩn",
            "Hệ số OT", "Phụ cấp trực", "Chuyên cần", "BHXH (%)", "Hiệu lực"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tblNhanSuCauHinhThamSo = new JTable(moHinhThanhVien);

    private final JComboBox<ScopeChoice> cmpNhanSuCauHinhThamSoVaiTro = new JComboBox<>();
    private final JComboBox<ScopeChoice> cmpNhanSuCauHinhThamSoKhoa = new JComboBox<>();
    private final JTextField txtNhanSuCauHinhThamSoLuotKhamTyLe = new JTextField("30000", 10);
    private final JTextField txtNhanSuCauHinhThamSoWorkDays = new JTextField("26", 6);
    private final JTextField txtNhanSuCauHinhThamSoWorkHours = new JTextField("208", 6);
    private final JTextField txtNhanSuCauHinhThamSoHeSoTangCa = new JTextField("1.50", 6);
    private final JTextField txtNhanSuCauHinhThamSoCaTrucPhuCap = new JTextField("0", 10);
    private final JTextField txtNhanSuCauHinhThamSoPerfectThuong = new JTextField("0", 10);
    private final JTextField txtNhanSuCauHinhThamSoBhxhPhanTram = new JTextField("0", 6);
    private final JCheckBox chkNhanSuCauHinhThamSoDangApDung = new JCheckBox("Đang áp dụng", true);
    private final JLabel lblNhanSuCauHinhThamSoChonMotDongDeSua = new JLabel("Chọn một dòng để sửa hoặc bấm Thêm mới.");

    private List<CauHinhThamSoLuongDTO> cacChinhSachThanhVien = List.of();
    private int maDangSua;

    private record ScopeChoice(Integer id, String label) {
        @Override public String toString() { return label; }
    }

    public CauHinhThamSoLuongHopThoai(Window owner, CauHinhThamSoLuongHandler handler, INhanSuRepository readPort) {
        super(owner, HeThongTieuDe.THAM_SO_LUONG, ModalityType.APPLICATION_MODAL);
        this.boXuLyThanhVien = Objects.requireNonNull(handler, "handler");
        this.congDoc = Objects.requireNonNull(readPort, "readPort");
        setSize(980, 560);
        setLocationRelativeTo(owner);
        buildUi();
        loadNhanSuCauHinhLuongDuLieuBanDau();
    }

    // Dựng các thành phần hiển thị trên giao diện
    private void buildUi() {
        JPanel pnlNhanSuCauHinhThamSoGoc = new JPanel(new BorderLayout(0, 8));
        pnlNhanSuCauHinhThamSoGoc.setBorder(new EmptyBorder(10, 12, 10, 12));
        pnlNhanSuCauHinhThamSoGoc.setBackground(Color.WHITE);

        JLabel lblNhanSuCauHinhThamSoTieuDe = new JLabel("BẢNG CẤU HÌNH THAM SỐ LƯƠNG (ƯU TIÊN: VAI TRÒ + KHOA → VAI TRÒ → KHOA → MẶC ĐỊNH)");
        lblNhanSuCauHinhThamSoTieuDe.setFont(UngDungPhongChu.THAN_DAM);
        lblNhanSuCauHinhThamSoTieuDe.setForeground(new Color(10, 86, 179));
        pnlNhanSuCauHinhThamSoGoc.add(lblNhanSuCauHinhThamSoTieuDe, BorderLayout.NORTH);

        tblNhanSuCauHinhThamSo.setRowHeight(24);
        tblNhanSuCauHinhThamSo.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblNhanSuCauHinhThamSo.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int dong = tblNhanSuCauHinhThamSo.getSelectedRow();
                if (dong >= 0 && dong < cacChinhSachThanhVien.size()) {
                    populateForm(cacChinhSachThanhVien.get(dong));
                }
            }
        });
        JScrollPane scrNhanSuCauHinhThamSoCuon = new JScrollPane(tblNhanSuCauHinhThamSo);
        scrNhanSuCauHinhThamSoCuon.setPreferredSize(new Dimension(940, 230));
        pnlNhanSuCauHinhThamSoGoc.add(scrNhanSuCauHinhThamSoCuon, BorderLayout.CENTER);

        JPanel pnlNhanSuCauHinhThamSoPhiaDuoi = new JPanel(new BorderLayout(0, 8));
        pnlNhanSuCauHinhThamSoPhiaDuoi.setOpaque(false);
        pnlNhanSuCauHinhThamSoPhiaDuoi.add(buildFormPanel(), BorderLayout.CENTER);
        pnlNhanSuCauHinhThamSoPhiaDuoi.add(buildActionBar(), BorderLayout.SOUTH);
        pnlNhanSuCauHinhThamSoGoc.add(pnlNhanSuCauHinhThamSoPhiaDuoi, BorderLayout.SOUTH);

        setContentPane(pnlNhanSuCauHinhThamSoGoc);
    }

    // Dựng biểu mẫu khung
    private JPanel buildFormPanel() {
        JPanel pnlNhanSuCauHinhThamSoKhung = new JPanel(new GridBagLayout());
        pnlNhanSuCauHinhThamSoKhung.setBackground(new Color(248, 250, 253));
        pnlNhanSuCauHinhThamSoKhung.setBorder(BorderFactory.createTitledBorder("Chi tiết quy tắc áp dụng"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        int dong = 0;
        addPair(pnlNhanSuCauHinhThamSoKhung, g, 0, dong, "Vai trò:", cmpNhanSuCauHinhThamSoVaiTro);
        addPair(pnlNhanSuCauHinhThamSoKhung, g, 2, dong, "Khoa:", cmpNhanSuCauHinhThamSoKhoa);
        addPair(pnlNhanSuCauHinhThamSoKhung, g, 4, dong, "Đơn giá lượt khám (đ):", txtNhanSuCauHinhThamSoLuotKhamTyLe);

        dong++;
        addPair(pnlNhanSuCauHinhThamSoKhung, g, 0, dong, "Ngày công chuẩn:", txtNhanSuCauHinhThamSoWorkDays);
        addPair(pnlNhanSuCauHinhThamSoKhung, g, 2, dong, "Giờ công chuẩn:", txtNhanSuCauHinhThamSoWorkHours);
        addPair(pnlNhanSuCauHinhThamSoKhung, g, 4, dong, "Hệ số tăng ca (OT):", txtNhanSuCauHinhThamSoHeSoTangCa);

        dong++;
        addPair(pnlNhanSuCauHinhThamSoKhung, g, 0, dong, "Phụ cấp ca trực (đ):", txtNhanSuCauHinhThamSoCaTrucPhuCap);
        addPair(pnlNhanSuCauHinhThamSoKhung, g, 2, dong, "Thưởng chuyên cần (đ):", txtNhanSuCauHinhThamSoPerfectThuong);

        JPanel pnlNhanSuCauHinhThamSoBhxhBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlNhanSuCauHinhThamSoBhxhBox.setOpaque(false);
        pnlNhanSuCauHinhThamSoBhxhBox.add(txtNhanSuCauHinhThamSoBhxhPhanTram);
        JButton btnNhanSuCauHinhThamSo105 = new JButton("10.5%");
        btnNhanSuCauHinhThamSo105.setToolTipText("Áp dụng mức BHXH/BHYT/BHTN chuẩn 10.5%");
        btnNhanSuCauHinhThamSo105.addActionListener(e -> txtNhanSuCauHinhThamSoBhxhPhanTram.setText("10.5"));
        pnlNhanSuCauHinhThamSoBhxhBox.add(btnNhanSuCauHinhThamSo105);
        addPair(pnlNhanSuCauHinhThamSoKhung, g, 4, dong, "Tỷ lệ BHXH (%):", pnlNhanSuCauHinhThamSoBhxhBox);

        dong++;
        g.gridx = 0; g.gridy = dong; g.gridwidth = 6;
        chkNhanSuCauHinhThamSoDangApDung.setOpaque(false);
        pnlNhanSuCauHinhThamSoKhung.add(chkNhanSuCauHinhThamSoDangApDung, g);
        return pnlNhanSuCauHinhThamSoKhung;
    }

    // Thêm cặp thông tin
    private static void addPair(JPanel pnlNhanSuCauHinhThamSoKhung3, GridBagConstraints g, int col, int row, String label, Component comp) {
        g.gridwidth = 1;
        g.weightx = 0;
        g.gridx = col;
        g.gridy = row;
        JLabel lblNhanSuCauHinhThamSoThongTin = new JLabel(label);
        lblNhanSuCauHinhThamSoThongTin.setFont(UngDungPhongChu.THAN);
        pnlNhanSuCauHinhThamSoKhung3.add(lblNhanSuCauHinhThamSoThongTin, g);
        g.weightx = 1;
        g.gridx = col + 1;
        pnlNhanSuCauHinhThamSoKhung3.add(comp, g);
    }

    // Dựng thao tác thanh
    private JPanel buildActionBar() {
        JPanel pnlNhanSuCauHinhThamSoKhung2 = new JPanel(new BorderLayout(8, 0));
        pnlNhanSuCauHinhThamSoKhung2.setOpaque(false);
        lblNhanSuCauHinhThamSoChonMotDongDeSua.setFont(UngDungPhongChu.NHO);
        lblNhanSuCauHinhThamSoChonMotDongDeSua.setForeground(new Color(60, 75, 90));
        pnlNhanSuCauHinhThamSoKhung2.add(lblNhanSuCauHinhThamSoChonMotDongDeSua, BorderLayout.CENTER);

        JPanel pnlNhanSuCauHinhThamSoNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlNhanSuCauHinhThamSoNut.setOpaque(false);
        JButton btnNhanSuCauHinhThamSoThemMoi = new JButton("Thêm mới");
        btnNhanSuCauHinhThamSoThemMoi.addActionListener(e -> resetForm());
        JButton btnNhanSuCauHinhThamSoLuuCauHinh = new JButton("Lưu cấu hình");
        btnNhanSuCauHinhThamSoLuuCauHinh.setFont(UngDungPhongChu.THAN_DAM);
        btnNhanSuCauHinhThamSoLuuCauHinh.addActionListener(e -> saveNhanSuCauHinhLuongThamSo());
        JButton btnNhanSuCauHinhThamSoXoaDong = new JButton("Xóa dòng");
        btnNhanSuCauHinhThamSoXoaDong.addActionListener(e -> deleteNhanSuCauHinhLuongThamSoDaChon());
        JButton btnNhanSuCauHinhThamSoDong = new JButton("Đóng");
        btnNhanSuCauHinhThamSoDong.addActionListener(e -> dispose());
        pnlNhanSuCauHinhThamSoNut.add(btnNhanSuCauHinhThamSoThemMoi);
        pnlNhanSuCauHinhThamSoNut.add(btnNhanSuCauHinhThamSoLuuCauHinh);
        pnlNhanSuCauHinhThamSoNut.add(btnNhanSuCauHinhThamSoXoaDong);
        pnlNhanSuCauHinhThamSoNut.add(btnNhanSuCauHinhThamSoDong);
        pnlNhanSuCauHinhThamSoKhung2.add(pnlNhanSuCauHinhThamSoNut, BorderLayout.EAST);
        return pnlNhanSuCauHinhThamSoKhung2;
    }

    // Tải ban đầu dữ liệu
    private void loadNhanSuCauHinhLuongDuLieuBanDau() {
        var auth = KhamBenhPhienNguCanh.current();
        int maCoSo = auth != null ? auth.idCoSo() : 1;
        DocDuLieuNen.load(() -> new LoadedState(
                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc)).getDanhSachVaiTro(),
                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc)).getDanhSachKhoaPhong(maCoSo),
                boXuLyThanhVien.listAll(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())
        ), state -> {
            cmpNhanSuCauHinhThamSoVaiTro.removeAllItems();
            cmpNhanSuCauHinhThamSoVaiTro.addItem(new ScopeChoice(null, "Tất cả vai trò"));
            for (RoleOption r : state.roles()) {
                cmpNhanSuCauHinhThamSoVaiTro.addItem(new ScopeChoice(r.id(), r.ten()));
            }
            cmpNhanSuCauHinhThamSoKhoa.removeAllItems();
            cmpNhanSuCauHinhThamSoKhoa.addItem(new ScopeChoice(null, "Tất cả khoa"));
            for (DepartmentOption d : state.departments()) {
                cmpNhanSuCauHinhThamSoKhoa.addItem(new ScopeChoice(d.id(), d.ten()));
            }
            renderPolicies(state.policies());
        }, ex -> lblNhanSuCauHinhThamSoChonMotDongDeSua.setText("Không tải được dữ liệu cấu hình lương."));
    }

    // Tải lại policies
    private void loadLaiNhanSuCauHinhLuongThamSo() {
        DocDuLieuNen.load(() -> boXuLyThanhVien.listAll(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current()), this::renderPolicies,
                ex -> lblNhanSuCauHinhThamSoChonMotDongDeSua.setText("Không tải lại được danh sách cấu hình."));
    }

    // Hiển thị policies
    private void renderPolicies(List<CauHinhThamSoLuongDTO> rows) {
        cacChinhSachThanhVien = rows == null ? List.of() : rows;
        moHinhThanhVien.setRowCount(0);
        for (var p : cacChinhSachThanhVien) {
            BigDecimal pct = p.tyLeBaoHiemXaHoi().multiply(BigDecimal.valueOf(100)).stripTrailingZeros();
            moHinhThanhVien.addRow(new Object[]{
                    p.id(), p.tenVaiTro(), p.tenKhoa(),
                    TIEN_DINH_DANG.format(p.tyLeKhamLuot()),
                    p.soNgayCongChuan().stripTrailingZeros().toPlainString(),
                    p.soGioCongChuan().stripTrailingZeros().toPlainString(),
                    p.heSoTangCa().stripTrailingZeros().toPlainString(),
                    TIEN_DINH_DANG.format(p.phuCapCaTruc()),
                    TIEN_DINH_DANG.format(p.thuongChuyenCan()),
                    pct.toPlainString() + "%",
                    p.dangHoatDong() ? "Đang dùng" : "Tạm dừng"
            });
        }
        lblNhanSuCauHinhThamSoChonMotDongDeSua.setText("Đã tải " + cacChinhSachThanhVien.size() + " dòng cấu hình tham số lương.");
    }

    // Đổ dữ liệu vào biểu mẫu
    private void populateForm(CauHinhThamSoLuongDTO p) {
        maDangSua = p.id();
        selectNhanSuCauHinhLuongGiaTri(cmpNhanSuCauHinhThamSoVaiTro, p.idVaiTro());
        selectNhanSuCauHinhLuongGiaTri(cmpNhanSuCauHinhThamSoKhoa, p.idKhoa());
        txtNhanSuCauHinhThamSoLuotKhamTyLe.setText(p.tyLeKhamLuot().stripTrailingZeros().toPlainString());
        txtNhanSuCauHinhThamSoWorkDays.setText(p.soNgayCongChuan().stripTrailingZeros().toPlainString());
        txtNhanSuCauHinhThamSoWorkHours.setText(p.soGioCongChuan().stripTrailingZeros().toPlainString());
        txtNhanSuCauHinhThamSoHeSoTangCa.setText(p.heSoTangCa().stripTrailingZeros().toPlainString());
        txtNhanSuCauHinhThamSoCaTrucPhuCap.setText(p.phuCapCaTruc().stripTrailingZeros().toPlainString());
        txtNhanSuCauHinhThamSoPerfectThuong.setText(p.thuongChuyenCan().stripTrailingZeros().toPlainString());
        txtNhanSuCauHinhThamSoBhxhPhanTram.setText(p.tyLeBaoHiemXaHoi().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString());
        chkNhanSuCauHinhThamSoDangApDung.setSelected(p.dangHoatDong());
    }

    // Đặt lại biểu mẫu về trạng thái ban đầu
    private void resetForm() {
        maDangSua = 0;
        tblNhanSuCauHinhThamSo.clearSelection();
        if (cmpNhanSuCauHinhThamSoVaiTro.getItemCount() > 0) cmpNhanSuCauHinhThamSoVaiTro.setSelectedIndex(0);
        if (cmpNhanSuCauHinhThamSoKhoa.getItemCount() > 0) cmpNhanSuCauHinhThamSoKhoa.setSelectedIndex(0);
        txtNhanSuCauHinhThamSoLuotKhamTyLe.setText("30000");
        txtNhanSuCauHinhThamSoWorkDays.setText("26");
        txtNhanSuCauHinhThamSoWorkHours.setText("208");
        txtNhanSuCauHinhThamSoHeSoTangCa.setText("1.5");
        txtNhanSuCauHinhThamSoCaTrucPhuCap.setText("0");
        txtNhanSuCauHinhThamSoPerfectThuong.setText("0");
        txtNhanSuCauHinhThamSoBhxhPhanTram.setText("10.5");
        chkNhanSuCauHinhThamSoDangApDung.setSelected(true);
        lblNhanSuCauHinhThamSoChonMotDongDeSua.setText("Đang tạo dòng cấu hình mới.");
    }

    // Lưu biểu mẫu
    private void saveNhanSuCauHinhLuongThamSo() {
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        try {
            var vaiTro = (ScopeChoice) cmpNhanSuCauHinhThamSoVaiTro.getSelectedItem();
            var dept = (ScopeChoice) cmpNhanSuCauHinhThamSoKhoa.getSelectedItem();
            BigDecimal tyLeLuotKham = parseNumber(txtNhanSuCauHinhThamSoLuotKhamTyLe.getText());
            BigDecimal soNgayLamViec = parseNumber(txtNhanSuCauHinhThamSoWorkDays.getText());
            BigDecimal soGioLamViec = parseNumber(txtNhanSuCauHinhThamSoWorkHours.getText());
            BigDecimal otMul = parseNumber(txtNhanSuCauHinhThamSoHeSoTangCa.getText());
            BigDecimal caTrucChoPhep = parseNumber(txtNhanSuCauHinhThamSoCaTrucPhuCap.getText());
            BigDecimal thuongChuyenCan = parseNumber(txtNhanSuCauHinhThamSoPerfectThuong.getText());
            BigDecimal tyLeBhxh = parseNumber(txtNhanSuCauHinhThamSoBhxhPhanTram.getText())
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);

            var payload = new CauHinhThamSoLuongDTO(
                    maDangSua,
                    vaiTro != null ? vaiTro.id() : null, vaiTro != null ? vaiTro.label() : "",
                    dept != null ? dept.id() : null, dept != null ? dept.label() : "",
                    tyLeLuotKham, soNgayLamViec, soGioLamViec, otMul, caTrucChoPhep, thuongChuyenCan, tyLeBhxh,
                    chkNhanSuCauHinhThamSoDangApDung.isSelected());

            DocDuLieuNen.load(() -> boXuLyThanhVien.save(payload, nguoiThucHien), result -> {
                if (result.isFailure()) {
                    JOptionPane.showMessageDialog(this, result.getError().orElseThrow().thongDiep(),
                            "Không thể lưu cấu hình", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                maDangSua = result.valueOrThrow();
                lblNhanSuCauHinhThamSoChonMotDongDeSua.setText("Đã lưu cấu hình tham số lương thành công.");
                loadLaiNhanSuCauHinhLuongThamSo();
            }, ex -> JOptionPane.showMessageDialog(this, "Lỗi khi lưu cấu hình: " + ex.getMessage(),
                    "Lỗi hệ thống", JOptionPane.ERROR_MESSAGE));
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Xóa đang chọn
    private void deleteNhanSuCauHinhLuongThamSoDaChon() {
        int dong = tblNhanSuCauHinhThamSo.getSelectedRow();
        if (dong < 0 || dong >= cacChinhSachThanhVien.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng cấu hình cần xóa.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        var dich = cacChinhSachThanhVien.get(dong);
        int xacNhan = JOptionPane.showConfirmDialog(this,
                "Xóa cấu hình lương cho [" + dich.tenVaiTro() + " / " + dich.tenKhoa() + "]?",
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION);
        if (xacNhan != JOptionPane.YES_OPTION) return;
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        DocDuLieuNen.load(() -> boXuLyThanhVien.delete(dich.id(), nguoiThucHien), result -> {
            if (result.isFailure()) {
                JOptionPane.showMessageDialog(this, result.getError().orElseThrow().thongDiep(),
                        "Không thể xóa", JOptionPane.WARNING_MESSAGE);
                return;
            }
            resetForm();
            loadLaiNhanSuCauHinhLuongThamSo();
        }, ex -> JOptionPane.showMessageDialog(this, "Lỗi khi xóa cấu hình: " + ex.getMessage(),
                "Lỗi hệ thống", JOptionPane.ERROR_MESSAGE));
    }

    // Chọn choice
    private static void selectNhanSuCauHinhLuongGiaTri(JComboBox<ScopeChoice> cmpNhanSuCauHinhThamSoDieuKhien, Integer targetId) {
        for (int i = 0; i < cmpNhanSuCauHinhThamSoDieuKhien.getItemCount(); i++) {
            ScopeChoice phanTu = cmpNhanSuCauHinhThamSoDieuKhien.getItemAt(i);
            if (Objects.equals(phanTu.id(), targetId)) {
                cmpNhanSuCauHinhThamSoDieuKhien.setSelectedIndex(i);
                return;
            }
        }
        if (cmpNhanSuCauHinhThamSoDieuKhien.getItemCount() > 0) cmpNhanSuCauHinhThamSoDieuKhien.setSelectedIndex(0);
    }

    // Phân tích số
    private static BigDecimal parseNumber(String raw) {
        String cleaned = Objects.toString(raw, "").trim().replace(",", "");
        if (cleaned.isEmpty()) throw new IllegalArgumentException("Vui lòng nhập đầy đủ các trường số.");
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Giá trị số không hợp lệ: " + raw);
        }
    }

    private record LoadedState(List<RoleOption> roles, List<DepartmentOption> departments,
                               List<CauHinhThamSoLuongDTO> policies) {}
}
