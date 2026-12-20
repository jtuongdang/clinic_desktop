package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.application.hr.handler.BangLuongNhanSuHandler;
import vn.clinicmanagement.application.hr.handler.QuyenVaiTroNhanSuHandler;
import vn.clinicmanagement.application.hr.handler.LichLamViecChamCongHandler;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.payroll.policy.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.application.payroll.period.GhiKyLuongHandler;
import vn.clinicmanagement.application.payroll.dto.KyLuongChotKiemTra;
import java.time.LocalDate;
import java.time.ZoneId;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.AttendanceRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.dialogs.CauHinhThamSoLuongHopThoai;
import vn.clinicmanagement.desktop.modules.print.hr.PhieuLuongInHopThoai;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static vn.clinicmanagement.desktop.modules.hr.components.NhanSuTableUi.*;

/**
 * Panel quản lý 2 cấp cho Tiền Lương: Danh sách Kỳ Lương -> Chi tiết Bảng Lương từng nhân viên,
 * xem chấm công trong kỳ, điều chỉnh dòng lương và in phiếu lương cá nhân / toàn kỳ.
 */
public final class KyLuongVaBangLuongKhung extends JPanel {
    private final INhanSuRepository congDoc;
    private final GhiKyLuongHandler bangLuongThanhVien;
    private final CauHinhThamSoLuongHandler bangLuongChinhSach;
    private final JComboBox<PayrollPeriodOption> cmpNhanSuKyLuongBangLuongKy3;
    private final Consumer<String> trangThaiBat;
    private final Consumer<String> tieuDeBatMuc;
    private final Consumer<String> vanBanBatTongBangLuong;
    private final BiConsumer<Integer, Integer> batMoChamCongMaTran;

    private final DefaultTableModel moHinhThanhToanKy = readOnlyModel(new String[]{
            "STT", "Tên kỳ lương", "Tháng/Năm", "Từ ngày", "Đến ngày", "Số nhân viên", "Tổng quỹ lương", "Trạng thái"});
    private final DefaultTableModel moHinhThanhToan = readOnlyModel(new String[]{
            "STT", "Mã NV", "Nhân viên", "Chức vụ", "Lương cơ bản", "Hệ số", "Lương theo công", "Phụ cấp", "Thù lao khám", "Khấu trừ", "Thực lĩnh"});
    private final JTable tblNhanSuKyLuongBangLuongBangLuongKy = createStyledTable(moHinhThanhToanKy);
    private final JTable tblNhanSuKyLuongBangLuongBangLuong = createStyledTable(moHinhThanhToan);
    private final CardLayout bangLuongCacThe = new CardLayout();
    private final JLabel lblNhanSuKyLuongBangLuongLuong = new JLabel("CHI TIẾT BẢNG LƯƠNG");
    private final JButton btnNhanSuKyLuongBangLuongXemChiTietChamCong = new JButton("Xem Chi Tiết Chấm Công");
    private final JButton btnNhanSuKyLuongBangLuongTrong = new JButton("In " + PhieuLuongInHopThoai.TEN_BANG_LUONG);

    private List<PayrollPeriodSummary> tatCaBangLuongCacKy = List.of();
    private List<PayrollPeriodSummary> daHienThiBangLuongCacKy = List.of();
    private List<PayrollRow> tatCaBangLuong = List.of();
    private List<PayrollRow> daHienThiBangLuong = List.of();
    private boolean dangXemChiTietLuong;
    private boolean dangDongBoLuaChon;
    private boolean dangGhiBangLuong;
    private boolean tuyChonDangTaiKy;
    private int bangLuongCacDongChiTietYeuCau;
    private int bangLuongCacKyYeuCau;
    private Integer daTaiBangLuongMaKy;
    private PhanQuyenNguCanh daTaiBangLuongNguoiThucHien;
    private String tuKhoaCuoi = "";

    public KyLuongVaBangLuongKhung(
            INhanSuRepository readPort,
            GhiKyLuongHandler payroll,
            JComboBox<PayrollPeriodOption> cmpNhanSuKyLuongBangLuongKy2,
            Consumer<String> onStatus,
            Consumer<String> onSectionTitle,
            Consumer<String> onTotalPayrollText,
            BiConsumer<Integer, Integer> onOpenAttendanceMatrix) {
        this(readPort, payroll, null, cmpNhanSuKyLuongBangLuongKy2, onStatus, onSectionTitle, onTotalPayrollText, onOpenAttendanceMatrix);
    }

    public KyLuongVaBangLuongKhung(
            INhanSuRepository readPort,
            GhiKyLuongHandler payroll,
            CauHinhThamSoLuongHandler payrollPolicy,
            JComboBox<PayrollPeriodOption> cmpNhanSuKyLuongBangLuongKy,
            Consumer<String> onStatus,
            Consumer<String> onSectionTitle,
            Consumer<String> onTotalPayrollText,
            BiConsumer<Integer, Integer> onOpenAttendanceMatrix) {
        this.congDoc = Objects.requireNonNull(readPort, "readPort");
        this.bangLuongThanhVien = payroll;
        this.bangLuongChinhSach = payrollPolicy;
        this.cmpNhanSuKyLuongBangLuongKy3 = Objects.requireNonNull(cmpNhanSuKyLuongBangLuongKy, "cboPeriod");
        this.trangThaiBat = onStatus;
        this.tieuDeBatMuc = onSectionTitle;
        this.vanBanBatTongBangLuong = onTotalPayrollText;
        this.batMoChamCongMaTran = onOpenAttendanceMatrix;
        setLayout(bangLuongCacThe);
        buildViews();
        cmpNhanSuKyLuongBangLuongKy.addActionListener(e -> xuLyNhanSuKyLuongDuocChon());
        tblNhanSuKyLuongBangLuongBangLuongKy.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || dangDongBoLuaChon || dangXemChiTietLuong) return;
            int chiSo = tblNhanSuKyLuongBangLuongBangLuongKy.getSelectedRow();
            if (chiSo < 0) return;
            int moHinh = tblNhanSuKyLuongBangLuongBangLuongKy.convertRowIndexToModel(chiSo);
            if (moHinh >= 0 && moHinh < daHienThiBangLuongCacKy.size()) selectNhanSuKyLuong(daHienThiBangLuongCacKy.get(moHinh).id());
        });
        tblNhanSuKyLuongBangLuongBangLuong.getSelectionModel().addListSelectionListener(e -> updateDetailActions());
    }

    // Dựng views
    private void buildViews() {
        JPanel pnlNhanSuKyLuongBangLuongKyKhung = new JPanel(new BorderLayout());
        pnlNhanSuKyLuongBangLuongKyKhung.setBackground(Color.WHITE);
        JLabel lblNhanSuKyLuongBangLuongChonKyLuongNhapDup = new JLabel("Chọn kỳ lương và nhấp đúp để mở bảng lương chi tiết từng nhân viên");
        lblNhanSuKyLuongBangLuongChonKyLuongNhapDup.setFont(UngDungPhongChu.NHO);
        lblNhanSuKyLuongBangLuongChonKyLuongNhapDup.setForeground(new Color(65, 80, 95));
        lblNhanSuKyLuongBangLuongChonKyLuongNhapDup.setBackground(new Color(245, 248, 252));
        lblNhanSuKyLuongBangLuongChonKyLuongNhapDup.setOpaque(true);
        lblNhanSuKyLuongBangLuongChonKyLuongNhapDup.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 228, 238)),
                new EmptyBorder(4, 8, 4, 8)));
        pnlNhanSuKyLuongBangLuongKyKhung.add(lblNhanSuKyLuongBangLuongChonKyLuongNhapDup, BorderLayout.NORTH);
        pnlNhanSuKyLuongBangLuongKyKhung.add(scrollOf(tblNhanSuKyLuongBangLuongBangLuongKy), BorderLayout.CENTER);

        installPayrollPopup(tblNhanSuKyLuongBangLuongBangLuongKy);
        tblNhanSuKyLuongBangLuongBangLuongKy.addMouseListener(new java.awt.event.MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openNhanSuKyLuongChiTietKyDangChon();
                }
            }
        });

        JPanel pnlNhanSuKyLuongBangLuongChiTietKhung = new JPanel(new BorderLayout());
        pnlNhanSuKyLuongBangLuongChiTietKhung.setBackground(Color.WHITE);
        JPanel pnlNhanSuKyLuongBangLuongChiTiet = new JPanel(new BorderLayout());
        pnlNhanSuKyLuongBangLuongChiTiet.setBackground(new Color(245, 248, 252));
        pnlNhanSuKyLuongBangLuongChiTiet.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 228, 238)));

        JPanel pnlNhanSuKyLuongBangLuongChiTietTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pnlNhanSuKyLuongBangLuongChiTietTrai.setOpaque(false);
        JButton btnNhanSuKyLuongBangLuongQuayLaiKyLuong = new JButton("← Quay lại DS Kỳ Lương");
        btnNhanSuKyLuongBangLuongQuayLaiKyLuong.setFont(UngDungPhongChu.THAN_DAM);
        btnNhanSuKyLuongBangLuongQuayLaiKyLuong.setFocusPainted(false);
        btnNhanSuKyLuongBangLuongQuayLaiKyLuong.addActionListener(e -> hienThiNhanSuTongQuanKyLuong(tuKhoaCuoi));
        lblNhanSuKyLuongBangLuongLuong.setFont(UngDungPhongChu.THAN_DAM);
        lblNhanSuKyLuongBangLuongLuong.setForeground(new Color(10, 86, 179));
        btnNhanSuKyLuongBangLuongQuayLaiKyLuong.setVisible(!isPersonalMode());
        pnlNhanSuKyLuongBangLuongChiTietTrai.add(btnNhanSuKyLuongBangLuongQuayLaiKyLuong);
        pnlNhanSuKyLuongBangLuongChiTietTrai.add(lblNhanSuKyLuongBangLuongLuong);
        pnlNhanSuKyLuongBangLuongChiTiet.add(pnlNhanSuKyLuongBangLuongChiTietTrai, BorderLayout.WEST);

        JPanel pnlNhanSuKyLuongBangLuongChiTietPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pnlNhanSuKyLuongBangLuongChiTietPhai.setOpaque(false);
        btnNhanSuKyLuongBangLuongXemChiTietChamCong.setFont(UngDungPhongChu.THAN_DAM);
        btnNhanSuKyLuongBangLuongXemChiTietChamCong.setFocusPainted(false);
        btnNhanSuKyLuongBangLuongXemChiTietChamCong.addActionListener(e -> openNhanSuKyLuongChamCongNhanVien());
        JButton btnNhanSuKyLuongBangLuongMaTranChamCong = new JButton("Ma Trận Chấm Công");
        btnNhanSuKyLuongBangLuongMaTranChamCong.setFont(UngDungPhongChu.THAN);
        btnNhanSuKyLuongBangLuongMaTranChamCong.setFocusPainted(false);
        btnNhanSuKyLuongBangLuongMaTranChamCong.addActionListener(e -> {
            PayrollPeriodOption p = resolveTargetPeriod();
            if (p != null && batMoChamCongMaTran != null) {
                batMoChamCongMaTran.accept(p.thang(), p.nam());
            }
        });
        btnNhanSuKyLuongBangLuongTrong.setFont(UngDungPhongChu.THAN_DAM);
        btnNhanSuKyLuongBangLuongTrong.setForeground(new Color(18, 92, 166));
        btnNhanSuKyLuongBangLuongTrong.setFocusPainted(false);
        btnNhanSuKyLuongBangLuongTrong.addActionListener(e -> openNhanSuKyLuongHopThoaiInBangLuong());
        pnlNhanSuKyLuongBangLuongChiTietPhai.add(btnNhanSuKyLuongBangLuongXemChiTietChamCong);
        pnlNhanSuKyLuongBangLuongChiTietPhai.add(btnNhanSuKyLuongBangLuongMaTranChamCong);
        btnNhanSuKyLuongBangLuongTrong.setVisible(!isPersonalMode());
        pnlNhanSuKyLuongBangLuongChiTietPhai.add(btnNhanSuKyLuongBangLuongTrong);
        pnlNhanSuKyLuongBangLuongChiTiet.add(pnlNhanSuKyLuongBangLuongChiTietPhai, BorderLayout.EAST);

        installPayrollPopup(tblNhanSuKyLuongBangLuongBangLuong);
        tblNhanSuKyLuongBangLuongBangLuong.addMouseListener(new java.awt.event.MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    if (isPersonalMode()) openNhanSuKyLuongPhieuLuongCaNhan();
                    else openNhanSuKyLuongDieuChinhDongLuong();
                }
            }
        });

        pnlNhanSuKyLuongBangLuongChiTietKhung.add(pnlNhanSuKyLuongBangLuongChiTiet, BorderLayout.NORTH);
        pnlNhanSuKyLuongBangLuongChiTietKhung.add(scrollOf(tblNhanSuKyLuongBangLuongBangLuong), BorderLayout.CENTER);

        add(pnlNhanSuKyLuongBangLuongKyKhung, "PERIODS");
        add(pnlNhanSuKyLuongBangLuongChiTietKhung, "DETAIL");
        bangLuongCacThe.show(this, "PERIODS");
    }

    // Lấy tbl bảng lương periods
    public JTable getTblPayrollPeriods() { return tblNhanSuKyLuongBangLuongBangLuongKy; }
    // Lấy tbl bảng lương
    public JTable getTblPayroll() { return tblNhanSuKyLuongBangLuongBangLuong; }
    // Lấy đang hoạt động bảng
    public JTable getActiveTable() { return dangXemChiTietLuong ? tblNhanSuKyLuongBangLuongBangLuong : tblNhanSuKyLuongBangLuongBangLuongKy; }

    // Hiển thị bảng lương periods tổng quan
    public void hienThiNhanSuTongQuanKyLuong(String kw) {
        this.tuKhoaCuoi = kw;
        dangXemChiTietLuong = false;
        tblNhanSuKyLuongBangLuongBangLuong.clearSelection();
        bangLuongCacThe.show(this, "PERIODS");
        if (tieuDeBatMuc != null) tieuDeBatMuc.accept(NhanSuTableUi.ViewSection.PAYROLL.nhanThanhVien.toUpperCase(Locale.ROOT));
        if (!canShowPayroll()) {
            clearPayrollData();
            showPayrollMessage("Chỉ quản trị viên có phiên hợp lệ được xem kỳ lương.", false);
            return;
        }
        if (!ownsLoadedPayroll()) {
            clearPayrollData();
            loadNhanSuKyLuongDanhSachKyLuong(kw);
        }
        renderPayrollPeriods(kw);
        if (isPersonalMode() && resolveTargetPeriod() != null) openNhanSuKyLuongChiTietKyDangChon();
    }

    // Lọc danh sách theo điều kiện đang chọn
    public void locNhanSuKyLuongTheoBoLoc(String kw) {
        this.tuKhoaCuoi = kw;
        if (dangXemChiTietLuong) renderPayroll(kw);
        else renderPayrollPeriods(kw);
    }

    // Mở đang chọn bảng lương kỳ chi tiết
    public void openNhanSuKyLuongChiTietKyDangChon() {
        PayrollPeriodOption ky = resolveTargetPeriod();
        if (ky == null) {
            showPayrollMessage("Vui lòng chọn một kỳ lương.", true);
            return;
        }
        PayrollPeriodSummary tongHop = tatCaBangLuongCacKy.stream().filter(p -> p.id() == ky.id()).findFirst().orElse(null);
        if (tongHop == null) return;
        dangXemChiTietLuong = true;
        updateDetailHeader(tongHop);
        if (tieuDeBatMuc != null) tieuDeBatMuc.accept("CHI TIẾT BẢNG LƯƠNG - " + tongHop.ten().toUpperCase(Locale.ROOT));
        bangLuongCacThe.show(this, "DETAIL");
        updateDetailActions();
        loadNhanSuKyLuongDongLuong(tuKhoaCuoi);
    }

    // Cập nhật chi tiết phần đầu
    private void updateDetailHeader(PayrollPeriodSummary summary) {
        lblNhanSuKyLuongBangLuongLuong.setText(summary.ten() + (summary.daChot() ? " (Đã chốt)" : " (Đang mở)")
                + "  •  Tổng quỹ: " + TIEN_DINH_DANG.format(summary.tongLuongThucLanh()) + "đ");
    }

    // Tải bảng lương periods
    public void loadNhanSuKyLuongDanhSachKyLuong(String kw) {
        loadNhanSuKyLuongDanhSachKyLuong(kw, null);
    }

    // Tải bảng lương periods
    private void loadNhanSuKyLuongDanhSachKyLuong(String kw, Integer preferredPeriod) {
        this.tuKhoaCuoi = kw;
        if (!canShowPayroll()) {
            clearPayrollData();
            return;
        }
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        int yeuCau = ++bangLuongCacKyYeuCau;
        new SwingWorker<List<PayrollPeriodSummary>, Void>() {
            @Override protected List<PayrollPeriodSummary> doInBackground() {
                return canReadPayroll(nguoiThucHien) ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BangLuongNhanSuHandler(congDoc)).getTongHopCacKyLuong() : List.of();
            }

            @Override protected void done() {
                if (yeuCau != bangLuongCacKyYeuCau) return;
                if (!isSameViewSession(nguoiThucHien)) {
                    clearPayrollData();
                    return;
                }
                try {
                    tatCaBangLuongCacKy = get();
                    daTaiBangLuongNguoiThucHien = nguoiThucHien;
                    Integer maDangChon = preferredPeriod;
                    if (maDangChon == null && cmpNhanSuKyLuongBangLuongKy3.getSelectedItem() instanceof PayrollPeriodOption p) {
                        maDangChon = p.id();
                    }
                    tuyChonDangTaiKy = true;
                    try {
                        cmpNhanSuKyLuongBangLuongKy3.removeAllItems();
                        int chiSoDangChon = 0;
                        for (int i = 0; i < tatCaBangLuongCacKy.size(); i++) {
                            PayrollPeriodSummary tongHop = tatCaBangLuongCacKy.get(i);
                            cmpNhanSuKyLuongBangLuongKy3.addItem(new PayrollPeriodOption(
                                    tongHop.id(), tongHop.ten(), tongHop.thang(), tongHop.nam(), tongHop.daChot()));
                            if (Objects.equals(maDangChon, tongHop.id())) chiSoDangChon = i;
                        }
                        if (cmpNhanSuKyLuongBangLuongKy3.getItemCount() > 0) cmpNhanSuKyLuongBangLuongKy3.setSelectedIndex(chiSoDangChon);
                    } finally {
                        tuyChonDangTaiKy = false;
                    }
                    renderPayrollPeriods(tuKhoaCuoi);
                    if (preferredPeriod != null && !dangXemChiTietLuong) {
                        for (int i = 0; i < daHienThiBangLuongCacKy.size(); i++) {
                            if (daHienThiBangLuongCacKy.get(i).id() == preferredPeriod) {
                                int dongHienThi = tblNhanSuKyLuongBangLuongBangLuongKy.convertRowIndexToView(i);
                                if (dongHienThi >= 0) tblNhanSuKyLuongBangLuongBangLuongKy.setRowSelectionInterval(dongHienThi, dongHienThi);
                                break;
                            }
                        }
                    }
                    xuLyNhanSuKyLuongDuocChon();
                } catch (Exception ex) {
                    if (trangThaiBat != null) trangThaiBat.accept("Không thể tải kỳ lương: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Tải bảng lương các dòng
    public void loadNhanSuKyLuongDongLuong(String kw) {
        this.tuKhoaCuoi = kw;
        if (tuyChonDangTaiKy) return;
        if (!canShowPayroll() || !ownsLoadedPayroll()) {
            clearPayrollData();
            return;
        }
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        int yeuCau = ++bangLuongCacDongChiTietYeuCau;
        daTaiBangLuongMaKy = null;
        tatCaBangLuong = List.of();
        renderPayroll(tuKhoaCuoi);
        if (!(cmpNhanSuKyLuongBangLuongKy3.getSelectedItem() instanceof PayrollPeriodOption ky)) {
            if (vanBanBatTongBangLuong != null) vanBanBatTongBangLuong.accept("0đ");
            return;
        }
        tatCaBangLuongCacKy.stream().filter(s -> s.id() == ky.id()).findFirst().ifPresent(this::updateDetailHeader);
        new SwingWorker<List<PayrollRow>, Void>() {
            @Override protected List<PayrollRow> doInBackground() {
                return canReadPayroll(nguoiThucHien) ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BangLuongNhanSuHandler(congDoc)).getBangLuongTheoKy(ky.id()) : List.of();
            }
            @Override protected void done() {
                if (yeuCau != bangLuongCacDongChiTietYeuCau) return;
                if (!isCurrentPeriod(nguoiThucHien, ky.id())) return;
                try {
                    tatCaBangLuong = get();
                    daTaiBangLuongMaKy = ky.id();
                    BigDecimal tong = tatCaBangLuong.stream().map(PayrollRow::luongThucLanh).reduce(BigDecimal.ZERO, BigDecimal::add);
                    if (vanBanBatTongBangLuong != null) vanBanBatTongBangLuong.accept(TIEN_DINH_DANG.format(tong) + "đ");
                    renderPayroll(tuKhoaCuoi);
                    if (isPersonalMode() && tblNhanSuKyLuongBangLuongBangLuong.getRowCount() == 1) tblNhanSuKyLuongBangLuongBangLuong.setRowSelectionInterval(0, 0);
                } catch (Exception ex) {
                    if (trangThaiBat != null) trangThaiBat.accept("Không thể tải chi tiết lương: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Kiểm tra có được phép hiện bảng lương
    public boolean canShowPayroll() {
        return bangLuongThanhVien == null || bangLuongThanhVien.canAccess(KhamBenhPhienNguCanh.current());
    }

    // Xử lý owns loaded bảng lương
    public boolean ownsLoadedPayroll() {
        return isSameViewSession(daTaiBangLuongNguoiThucHien);
    }

    // Kiểm tra có được phép read bảng lương
    private boolean canReadPayroll(PhanQuyenNguCanh actor) {
        if (congDoc instanceof vn.clinicmanagement.application.hr.interfaces.INhanSuCaNhanRepository) {
            return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.coQuyenTheoPhamVi(actor, "NHAN_SU",
                    vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_DU_LIEU_CA_NHAN);
        }
        return bangLuongThanhVien == null || bangLuongThanhVien.canAccess(actor);
    }

    // Kiểm tra xem có phải same khung hiển thị phiên làm việc
    private boolean isSameViewSession(PhanQuyenNguCanh actor) {
        return bangLuongThanhVien == null || actor != null && actor.equals(KhamBenhPhienNguCanh.current());
    }

    // Xóa trắng bảng lương dữ liệu
    private void clearPayrollData() {
        bangLuongCacKyYeuCau++;
        bangLuongCacDongChiTietYeuCau++;
        daTaiBangLuongNguoiThucHien = null;
        daTaiBangLuongMaKy = null;
        tatCaBangLuongCacKy = List.of();
        tatCaBangLuong = List.of();
        renderPayrollPeriods(tuKhoaCuoi);
        renderPayroll(tuKhoaCuoi);
        tuyChonDangTaiKy = true;
        try {
            cmpNhanSuKyLuongBangLuongKy3.removeAllItems();
        } finally {
            tuyChonDangTaiKy = false;
        }
        if (vanBanBatTongBangLuong != null) vanBanBatTongBangLuong.accept("0đ");
    }

    // Hiển thị bảng lương periods
    private void renderPayrollPeriods(String kw) {
        dangDongBoLuaChon = true;
        try {
            moHinhThanhToanKy.setRowCount(0);
            List<PayrollPeriodSummary> filtered = new ArrayList<>();
            int stt = 1;
            for (PayrollPeriodSummary s : tatCaBangLuongCacKy) {
                String vanBanTimKiem = (s.ten() + " " + s.thang() + "/" + s.nam() + " " + (s.daChot() ? "đã chốt" : "đang mở")).toLowerCase(Locale.ROOT);
                if (!kw.isBlank() && !vanBanTimKiem.contains(kw)) continue;
                filtered.add(s);
                moHinhThanhToanKy.addRow(new Object[]{
                        stt++,
                        s.ten(),
                        String.format("%02d/%d", s.thang(), s.nam()),
                        s.ngayBatDau() != null ? s.ngayBatDau().format(NGAY_DINH_DANG) : "",
                        s.ngayKetThuc() != null ? s.ngayKetThuc().format(NGAY_DINH_DANG) : "",
                        s.soNhanVien(),
                        TIEN_DINH_DANG.format(s.tongLuongThucLanh()) + "đ",
                        s.daChot() ? "Đã chốt" : "Đang mở"
                });
            }
            daHienThiBangLuongCacKy = List.copyOf(filtered);
            PayrollPeriodOption daChon = resolveTargetPeriod();
            if (daChon != null) {
                for (int i = 0; i < daHienThiBangLuongCacKy.size(); i++) {
                    if (daHienThiBangLuongCacKy.get(i).id() == daChon.id()) {
                        int dong = tblNhanSuKyLuongBangLuongBangLuongKy.convertRowIndexToView(i);
                        if (dong >= 0) tblNhanSuKyLuongBangLuongBangLuongKy.setRowSelectionInterval(dong, dong);
                        break;
                    }
                }
            }
        } finally { dangDongBoLuaChon = false; }
    }

    // Hiển thị bảng lương
    private void renderPayroll(String kw) {
        moHinhThanhToan.setRowCount(0);
        List<PayrollRow> filtered = new ArrayList<>();
        int stt = 1;
        for (PayrollRow r : tatCaBangLuong) {
            String vanBanTimKiem = (r.maNhanVien() + " " + r.hoTen() + " " + r.tenChucVu()).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !vanBanTimKiem.contains(kw)) continue;
            filtered.add(r);
            moHinhThanhToan.addRow(new Object[]{
                    stt++, r.maNhanVien(), r.hoTen(), r.tenChucVu(),
                    TIEN_DINH_DANG.format(r.luongCoBan()), r.heSo(), TIEN_DINH_DANG.format(r.luongTheoCong()),
                    TIEN_DINH_DANG.format(r.phuCap()), TIEN_DINH_DANG.format(r.hoaHongKham()),
                    TIEN_DINH_DANG.format(r.khoanTru()), TIEN_DINH_DANG.format(r.luongThucLanh())
            });
        }
        daHienThiBangLuong = List.copyOf(filtered);
        updateDetailActions();
    }

    // Tính toán bảng lương
    public void calculateNhanSuKyLuongDangChon(int month, int year) {
        var nguoiThucHien = payrollActor("SUA");
        if (nguoiThucHien == null || dangGhiBangLuong) return;
        PayrollPeriodOption ky = resolveTargetPeriod();
        if (ky == null || ky.thang() != month || ky.nam() != year) {
            showPayrollMessage("Chọn đúng kỳ lương trước khi tính lại.", true);
            return;
        }
        if (!GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(this,
                "Tính lại bảng lương tháng " + month + "/" + year + "?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        saveNhanSuKyLuongBangLuong(nguoiThucHien, () -> bangLuongThanhVien.calculate(month, year, nguoiThucHien),
                "Đã tính lương tháng " + month + "/" + year + ".", null);
    }

    // Khóa bảng lương
    public void closeNhanSuKyLuongDangChon() {
        doiNhanSuKyLuongTrangThaiKy(true);
    }

    // Xử lý reopen bảng lương
    public void reopenPayroll() {
        doiNhanSuKyLuongTrangThaiKy(false);
    }

    // Thay đổi kỳ trạng thái
    private void doiNhanSuKyLuongTrangThaiKy(boolean closed) {
        var nguoiThucHien = payrollActor("DUYET");
        if (nguoiThucHien == null || dangGhiBangLuong) return;
        PayrollPeriodOption ky = resolveTargetPeriod();
        if (ky == null || ky.daChot() == closed) {
            showPayrollMessage(ky == null ? "Vui lòng chọn kỳ lương."
                    : closed ? "Kỳ lương đã được chốt." : "Kỳ lương đang mở.", true);
            return;
        }
        if (closed) {
            prepareClosing(ky, nguoiThucHien);
            return;
        }
        String hanhDong = "Mở khóa kỳ lương ";
        if (!GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(this, hanhDong + ky.ten() + "?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        saveNhanSuKyLuongBangLuong(nguoiThucHien, () -> bangLuongThanhVien.setClosed(ky.id(), closed, nguoiThucHien),
                closed ? "Đã chốt kỳ lương " + ky.ten() : "Đã mở khóa kỳ lương " + ky.ten(), ky.id());
    }

    private void prepareClosing(PayrollPeriodOption period, PhanQuyenNguCanh actor) {
        dangGhiBangLuong = true;
        if (trangThaiBat != null) trangThaiBat.accept("Đang kiểm tra nhân viên và tổng tiền trước khi chốt " + period.ten() + "…");
        new SwingWorker<KetQua<KyLuongChotKiemTra>, Void>() {
            @Override protected KetQua<KyLuongChotKiemTra> doInBackground() {
                return bangLuongThanhVien.inspectClosing(period.id(), actor);
            }
            @Override protected void done() {
                dangGhiBangLuong = false;
                if (!isCurrentPeriod(actor, period.id())) return;
                try {
                    var ketQua = get();
                    if (ketQua.isFailure()) {
                        showPayrollMessage(ketQua.getError().orElseThrow().thongDiep(), true);
                        loadNhanSuKyLuongDanhSachKyLuong(tuKhoaCuoi, period.id());
                        return;
                    }
                    var kiemTra = ketQua.valueOrThrow();
                    if (kiemTra.idKyLuong() != period.id() || !mayWrite("DUYET")) return;
                    LocalDate homNay = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
                    String thongBao = closingConfirmationMessage(kiemTra, homNay);
                    if (!kiemTra.canClose()) {
                        String lyDo = kiemTra.nhanVienConThieu().isEmpty() ? "Kỳ lương chưa có dòng lương."
                                : "Còn " + kiemTra.nhanVienConThieu().size() + " nhân viên chưa có dòng lương.";
                        showPayrollMessage(lyDo + " Mở chi tiết và tính lại kỳ trước khi chốt.", false);
                        if (!GraphicsEnvironment.isHeadless()) {
                            JPanel pnlNhanSuKyLuongBangLuongNoiDung = new JPanel(new BorderLayout(0, 8));
                            JTextArea txaNhanSuKyLuongBangLuongTongHop = new JTextArea(thongBao);
                            txaNhanSuKyLuongBangLuongTongHop.setEditable(false); txaNhanSuKyLuongBangLuongTongHop.setLineWrap(true); txaNhanSuKyLuongBangLuongTongHop.setWrapStyleWord(true);
                            txaNhanSuKyLuongBangLuongTongHop.setColumns(60); txaNhanSuKyLuongBangLuongTongHop.setOpaque(false);
                            pnlNhanSuKyLuongBangLuongNoiDung.add(txaNhanSuKyLuongBangLuongTongHop, BorderLayout.NORTH);
                            if (!kiemTra.nhanVienConThieu().isEmpty()) {
                                var moHinh = readOnlyModel(new String[]{"Mã NV", "Nhân viên chưa có dòng lương"});
                                kiemTra.nhanVienConThieu().forEach(e -> moHinh.addRow(new Object[]{e.ma(), e.hoTen()}));
                                var scrNhanSuKyLuongBangLuongConThieu = new JScrollPane(new JTable(moHinh));
                                scrNhanSuKyLuongBangLuongConThieu.setPreferredSize(new Dimension(560, 220));
                                pnlNhanSuKyLuongBangLuongNoiDung.add(scrNhanSuKyLuongBangLuongConThieu, BorderLayout.CENTER);
                            }
                            JOptionPane.showMessageDialog(KyLuongVaBangLuongKhung.this, pnlNhanSuKyLuongBangLuongNoiDung, "Không thể chốt kỳ lương", JOptionPane.WARNING_MESSAGE);
                        }
                        loadNhanSuKyLuongDanhSachKyLuong(tuKhoaCuoi, period.id());
                        return;
                    }
                    boolean daXacNhan = GraphicsEnvironment.isHeadless() || JOptionPane.showOptionDialog(
                            KyLuongVaBangLuongKhung.this, thongBao,
                            kiemTra.closesEarly(homNay) ? "Cảnh báo chốt kỳ lương trước hạn" : "Xác nhận chốt kỳ lương",
                            JOptionPane.DEFAULT_OPTION, kiemTra.closesEarly(homNay) ? JOptionPane.WARNING_MESSAGE : JOptionPane.QUESTION_MESSAGE,
                            null, new String[]{"Chốt kỳ", "Hủy"}, "Hủy") == 0;
                    if (!daXacNhan) {
                        if (isCurrentPeriod(actor, period.id())) showPayrollMessage("Đã hủy chốt kỳ lương " + kiemTra.ten(), false);
                        return;
                    }
                    if (!isCurrentPeriod(actor, period.id()) || !mayWrite("DUYET")) return;
                    saveNhanSuKyLuongBangLuong(actor, () -> bangLuongThanhVien.closeConfirmed(period.id(), kiemTra.maXacNhan(), actor),
                            "Đã chốt kỳ lương " + kiemTra.ten(), period.id());
                } catch (Exception ex) {
                    showPayrollMessage("Không thể kiểm tra dữ liệu để chốt kỳ lương. Kiểm tra kết nối CSDL rồi thử lại.", true);
                }
            }
        }.execute();
    }

    static String closingConfirmationMessage(KyLuongChotKiemTra check, LocalDate today) {
        String vanBan = check.ten() + "\nTừ " + check.ngayBatDau().format(NGAY_DINH_DANG) + " đến " + check.ngayKetThuc().format(NGAY_DINH_DANG)
                + "\nNhân viên có dòng lương: " + check.soNhanVien()
                + "\nNhân viên đang hoạt động: " + check.soNhanVienDangHoatDong()
                + "\nTổng thực lĩnh: " + TIEN_DINH_DANG.format(check.tongLuongThucLanh()) + "đ\n";
        if (!check.nhanVienConThieu().isEmpty()) vanBan += "\nCòn " + check.nhanVienConThieu().size() + " nhân viên chưa có dòng lương. Không thể chốt.\n";
        else if (check.soNhanVien() == 0) vanBan += "\nKỳ chưa có dòng lương. Không thể chốt.\n";
        if (check.closesEarly(today)) vanBan += "\nCẢNH BÁO CHỐT SỚM:\nHôm nay " + today.format(NGAY_DINH_DANG)
                + ", kỳ kết thúc ngày " + check.ngayKetThuc().format(NGAY_DINH_DANG)
                + ".\nChấm công và các khoản phát sinh trong kỳ có thể chưa đầy đủ.\n";
        return vanBan + (check.canClose() ? "\nSau khi chốt sẽ không thể sửa hoặc tính lại cho đến khi mở khóa.\nBạn xác nhận chốt kỳ này?"
                : "\nMở chi tiết, tính lại kỳ và rà soát bảng lương trước khi chốt.");
    }

    // Mở adjust bảng lương dòng hộp thoại
    public void openNhanSuKyLuongDieuChinhDongLuong() {
        var nguoiThucHien = payrollActor("SUA");
        if (nguoiThucHien == null || dangGhiBangLuong || GraphicsEnvironment.isHeadless() || !dangXemChiTietLuong) return;
        PayrollPeriodOption ky = resolveTargetPeriod();
        int dongHienThi = tblNhanSuKyLuongBangLuongBangLuong.getSelectedRow();
        if (ky == null || !Objects.equals(daTaiBangLuongMaKy, ky.id()) || dongHienThi < 0) {
            showPayrollMessage("Vui lòng chọn một dòng lương.", true);
            return;
        }
        if (ky.daChot()) {
            showPayrollMessage("Kỳ lương đã chốt, không thể điều chỉnh.", true);
            return;
        }
        int dongMoHinh = tblNhanSuKyLuongBangLuongBangLuong.convertRowIndexToModel(dongHienThi);
        if (dongMoHinh < 0 || dongMoHinh >= daHienThiBangLuong.size()) return;
        PayrollRow dong = daHienThiBangLuong.get(dongMoHinh);

        JTextField txtNhanSuKyLuongBangLuongChoPhep = new JTextField(dong.phuCapThuCong() ? dong.phuCap().toPlainString() : "", 14);
        JTextField txtNhanSuKyLuongBangLuongComm = new JTextField(dong.hoaHongThuCong() ? dong.hoaHongKham().toPlainString() : "", 14);
        JTextField txtNhanSuKyLuongBangLuongDed = new JTextField(dong.khoanTru().toPlainString(), 14);
        txtNhanSuKyLuongBangLuongChoPhep.setToolTipText("Để trống để lấy phụ cấp từ hồ sơ nhân viên");
        txtNhanSuKyLuongBangLuongComm.setToolTipText("Để trống để lấy thù lao theo lượt khám trong tháng");

        JPanel pnlNhanSuKyLuongBangLuongBieuMau2 = new JPanel(new GridLayout(0, 2, 8, 6));
        pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel("Nhân viên")); pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel(dong.maNhanVien() + " - " + dong.hoTen()));
        pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel("Lương cơ bản × hệ số")); pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel(TIEN_DINH_DANG.format(dong.luongCoBan()) + " × " + dong.heSo()));
        pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel("Lương theo công kỳ này"));
        pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel(TIEN_DINH_DANG.format(dong.luongTheoCong()) + "đ"));
        pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel("Phụ cấp ghi tay (đ)")); pnlNhanSuKyLuongBangLuongBieuMau2.add(txtNhanSuKyLuongBangLuongChoPhep);
        pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel("Thù lao khám ghi tay (đ)")); pnlNhanSuKyLuongBangLuongBieuMau2.add(txtNhanSuKyLuongBangLuongComm);
        pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel("Khấu trừ (đ)")); pnlNhanSuKyLuongBangLuongBieuMau2.add(txtNhanSuKyLuongBangLuongDed);
        pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel("Phụ cấp/thù lao để trống sẽ tính tự động."));
        pnlNhanSuKyLuongBangLuongBieuMau2.add(new JLabel("Dùng dấu chấm cho phần thập phân."));

        if (JOptionPane.showConfirmDialog(this, pnlNhanSuKyLuongBangLuongBieuMau2, "Điều chỉnh dòng lương", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            BigDecimal phuCap = parseAmount(txtNhanSuKyLuongBangLuongChoPhep);
            BigDecimal hoaHong = parseAmount(txtNhanSuKyLuongBangLuongComm);
            BigDecimal khauTru = parseAmount(txtNhanSuKyLuongBangLuongDed);
            saveNhanSuKyLuongBangLuong(nguoiThucHien, () -> bangLuongThanhVien.adjust(dong.id(), phuCap, hoaHong, khauTru, nguoiThucHien),
                    "Đã cập nhật dòng lương của " + dong.hoTen(), ky.id());
        } catch (NumberFormatException ex) {
            showPayrollMessage("Số tiền không hợp lệ.", true);
        }
    }

    // Xử lý bảng lương actor
    private PhanQuyenNguCanh payrollActor(String action) {
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        if (!mayWrite(action)) {
            showPayrollMessage("Phiên hiện tại không có quyền thực hiện thao tác kỳ lương này.", true);
            return null;
        }
        return nguoiThucHien;
    }

    // Phân tích số tiền
    private static BigDecimal parseAmount(JTextField txtNhanSuKyLuongBangLuongTruong) {
        String giaTri = txtNhanSuKyLuongBangLuongTruong.getText().strip();
        if (giaTri.isEmpty()) return null;
        if (!giaTri.matches("(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:[.][0-9]{1,2})?")) {
            throw new NumberFormatException("Số tiền không hợp lệ");
        }
        return new BigDecimal(giaTri.replace(",", ""));
    }

    // Gửi bảng lương
    private void saveNhanSuKyLuongBangLuong(PhanQuyenNguCanh actor, Supplier<KetQua<Integer>> action,
                               String success, Integer selectedPeriod) {
        if (dangGhiBangLuong) return;
        dangGhiBangLuong = true;
        new SwingWorker<KetQua<Integer>, Void>() {
            @Override protected KetQua<Integer> doInBackground() { return action.get(); }
            @Override protected void done() {
                dangGhiBangLuong = false;
                if (!actor.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    var ketQua = get();
                    if (ketQua.isFailure()) {
                        showPayrollMessage(ketQua.getError().orElseThrow().thongDiep(), true);
                        String ma = ketQua.getErrorCode().orElse("");
                        if (selectedPeriod != null && (ma.startsWith("PAYROLL_CLOSE_") || ma.equals("PAYROLL_EMPLOYEES_MISSING")
                                || ma.equals("PAYROLL_PERIOD_STATE_UNCHANGED"))) loadNhanSuKyLuongDanhSachKyLuong(tuKhoaCuoi, selectedPeriod);
                        return;
                    }
                    loadNhanSuKyLuongDanhSachKyLuong(tuKhoaCuoi, selectedPeriod == null ? ketQua.valueOrThrow() : selectedPeriod);
                    showPayrollMessage(success, false);
                } catch (Exception ex) {
                    showPayrollMessage("Không thể hoàn tất thao tác kỳ lương.", true);
                }
            }
        }.execute();
    }

    // Hiển thị bảng lương thông báo
    private void showPayrollMessage(String message, boolean error) {
        if (trangThaiBat != null) trangThaiBat.accept(message);
        if (error && !GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(this, message, "Kỳ lương", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Hiển thị bảng lương nhân viên chấm công hộp thoại
    public void openNhanSuKyLuongChamCongNhanVien() {
        if (GraphicsEnvironment.isHeadless() || selectedPayrollRow() == null) return;
        var auth = KhamBenhPhienNguCanh.current();
        PayrollPeriodOption ky = resolveTargetPeriod();
        if (auth == null || ky == null) return;

        PayrollRow daChonNhanVien = null;
        int dongHienThi = tblNhanSuKyLuongBangLuongBangLuong.getSelectedRow();
        if (dongHienThi >= 0) {
            int dongMoHinh = tblNhanSuKyLuongBangLuongBangLuong.convertRowIndexToModel(dongHienThi);
            if (dongMoHinh >= 0 && dongMoHinh < daHienThiBangLuong.size()) daChonNhanVien = daHienThiBangLuong.get(dongMoHinh);
        }
        final PayrollRow dichNhanVien = daChonNhanVien;
        String tieuDe = dichNhanVien != null
                ? "Chi Tiết Chấm Công - " + dichNhanVien.hoTen() + " (" + ky.thang() + "/" + ky.nam() + ")"
                : "Chi Tiết Chấm Công Toàn Bộ Nhân Viên (" + ky.thang() + "/" + ky.nam() + ")";

        DefaultTableModel m = readOnlyModel(new String[]{
                "STT", "Mã NV", "Nhân viên", "Ngày", "Ca trực", "Giờ vào", "Giờ ra", "Số giờ làm", "Đi muộn", "Trạng thái"});
        JTable tblNhanSuKyLuongBangLuongDanhSach = createStyledTable(m);
        JLabel lblNhanSuKyLuongBangLuongDangTaiDuLieuCham = new JLabel("Đang tải dữ liệu chấm công...");
        lblNhanSuKyLuongBangLuongDangTaiDuLieuCham.setFont(UngDungPhongChu.THAN_DAM);
        lblNhanSuKyLuongBangLuongDangTaiDuLieuCham.setForeground(new Color(10, 86, 179));
        lblNhanSuKyLuongBangLuongDangTaiDuLieuCham.setBorder(new EmptyBorder(6, 10, 6, 10));

        JDialog hopThoai = new JDialog(SwingUtilities.getWindowAncestor(this), tieuDe, Dialog.ModalityType.APPLICATION_MODAL);
        hopThoai.setLayout(new BorderLayout());
        hopThoai.add(lblNhanSuKyLuongBangLuongDangTaiDuLieuCham, BorderLayout.NORTH);
        hopThoai.add(scrollOf(tblNhanSuKyLuongBangLuongDanhSach), BorderLayout.CENTER);
        JButton btnNhanSuKyLuongBangLuongDong = new JButton("Đóng");
        btnNhanSuKyLuongBangLuongDong.addActionListener(e -> hopThoai.dispose());
        JPanel pnlNhanSuKyLuongBangLuongPhiaDuoi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        pnlNhanSuKyLuongBangLuongPhiaDuoi.add(btnNhanSuKyLuongBangLuongDong);
        hopThoai.add(pnlNhanSuKyLuongBangLuongPhiaDuoi, BorderLayout.SOUTH);
        hopThoai.setSize(900, 480);
        hopThoai.setLocationRelativeTo(this);

        new SwingWorker<List<AttendanceRow>, Void>() {
            @Override protected List<AttendanceRow> doInBackground() {
                return canReadPayroll(auth) ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).getBangChamCongTheoThang(auth.idCoSo(), ky.thang(), ky.nam()) : null;
            }
            @Override protected void done() {
                if (!hopThoai.isDisplayable()) return;
                if (!isSameViewSession(auth)) {
                    hopThoai.dispose();
                    return;
                }
                try {
                    List<AttendanceRow> cacDong = get();
                    if (cacDong == null) {
                        lblNhanSuKyLuongBangLuongDangTaiDuLieuCham.setText("Phiên hiện tại không có quyền xem chấm công từ kỳ lương.");
                        return;
                    }
                    int stt = 1, thoiGianBat = 0, muon = 0, som = 0;
                    BigDecimal soGioTong = BigDecimal.ZERO, tongMuon = BigDecimal.ZERO;
                    for (AttendanceRow r : cacDong) {
                        if (dichNhanVien != null && !dichNhanVien.maNhanVien().equals(r.maNhanVien())) continue;
                        m.addRow(new Object[]{
                                stt++, r.maNhanVien(), r.hoTen(),
                                r.ngayLamViec() != null ? r.ngayLamViec().format(NGAY_DINH_DANG) : "",
                                r.tenCaTruc(),
                                r.gioVao() != null ? r.gioVao().format(DINH_DANG_NGAY_GIO) : "",
                                r.gioRa() != null ? r.gioRa().format(DINH_DANG_NGAY_GIO) : "",
                                r.soGioLam(), r.soGioDiMuon(), r.trangThai()
                        });
                        if ("DUNG_GIO".equals(r.trangThai())) thoiGianBat++;
                        if ("DI_MUON".equals(r.trangThai()) || "DI_MUON_VE_SOM".equals(r.trangThai())) muon++;
                        if ("VE_SOM".equals(r.trangThai()) || "DI_MUON_VE_SOM".equals(r.trangThai())) som++;
                        if (r.soGioLam() != null) soGioTong = soGioTong.add(r.soGioLam());
                        if (r.soGioDiMuon() != null) tongMuon = tongMuon.add(r.soGioDiMuon());
                    }
                    lblNhanSuKyLuongBangLuongDangTaiDuLieuCham.setText("Tổng ngày công: " + (stt - 1)
                            + "  |  Đúng giờ: " + thoiGianBat
                            + "  |  Đi muộn: " + muon
                            + "  |  Về sớm: " + som
                            + "  |  Tổng giờ làm: " + soGioTong + "h"
                            + "  |  Tổng giờ muộn: " + tongMuon + "h");
                } catch (Exception ex) {
                    lblNhanSuKyLuongBangLuongDangTaiDuLieuCham.setText("Lỗi tải chấm công: " + ex.getMessage());
                }
            }
        }.execute();

        hopThoai.setVisible(true);
    }

    // Hiển thị kỳ bảng lương in hộp thoại
    public void openNhanSuKyLuongHopThoaiInBangLuong() {
        if (GraphicsEnvironment.isHeadless() || !ownsLoadedPayroll() || isPersonalMode()) return;
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        PayrollPeriodOption ky = resolveTargetPeriod();
        if (ky == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một kỳ lương để in.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        new SwingWorker<List<PayrollRow>, Void>() {
            @Override protected List<PayrollRow> doInBackground() {
                return canReadPayroll(nguoiThucHien) ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BangLuongNhanSuHandler(congDoc)).getBangLuongTheoKy(ky.id()) : List.of();
            }
            @Override protected void done() {
                if (!isCurrentPeriod(nguoiThucHien, ky.id())) return;
                try {
                    List<PayrollRow> cacDong = get();
                    if (cacDong.isEmpty()) {
                        JOptionPane.showMessageDialog(KyLuongVaBangLuongKhung.this, "Kỳ lương này chưa có dữ liệu nhân viên.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    PhieuLuongInHopThoai.openHopThoaiInBangLuongCaKy(
                            SwingUtilities.getWindowAncestor(KyLuongVaBangLuongKhung.this),
                            printPeriodName(ky),
                            cacDong);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KyLuongVaBangLuongKhung.this, "Không tải được bảng lương: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Hiển thị payslip hộp thoại
    public void openNhanSuKyLuongPhieuLuongCaNhan() {
        if (GraphicsEnvironment.isHeadless()) return;
        PayrollRow r = selectedPayrollRow();
        PayrollPeriodOption ky = resolveTargetPeriod();
        if (r == null || ky == null) {
            showPayrollMessage("Vui lòng mở đúng kỳ lương và chọn nhân viên để in.", true);
            return;
        }
        String tenKy = printPeriodName(ky);
        var auth = KhamBenhPhienNguCanh.current();
        new SwingWorker<BigDecimal[], Void>() {
            @Override protected BigDecimal[] doInBackground() {
                if (!canReadPayroll(auth)) return null;
                int soNgay = 0;
                BigDecimal soGio = BigDecimal.ZERO;
                if (auth != null && ky != null) {
                    for (AttendanceRow a : vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).getBangChamCongTheoThang(auth.idCoSo(), ky.thang(), ky.nam())) {
                        if (r.maNhanVien().equals(a.maNhanVien())) {
                            soNgay++;
                            if (a.soGioLam() != null) soGio = soGio.add(a.soGioLam());
                        }
                    }
                }
                return new BigDecimal[]{BigDecimal.valueOf(soNgay), soGio};
            }
            @Override protected void done() {
                if (!isCurrentPeriod(auth, ky.id()) || !r.equals(selectedPayrollRow())) return;
                try {
                    BigDecimal[] ketQua = get();
                    if (ketQua == null) return;
                    PhieuLuongInHopThoai.openHopThoaiInPhieuLuongNhanVien(SwingUtilities.getWindowAncestor(KyLuongVaBangLuongKhung.this),
                            r, tenKy, ketQua[0].intValue(), ketQua[1]);
                } catch (Exception ex) {
                    showPayrollMessage("Không thể tải dữ liệu cho phiếu lương.", true);
                }
            }
        }.execute();
    }

    // Mở bảng lương chính sách hộp thoại
    public void openNhanSuKyLuongCauHinhThamSo() {
        if (bangLuongChinhSach == null) {
            showPayrollMessage("Cấu hình tham số lương chưa được kết nối trong phiên hiện tại.", true);
            return;
        }
        if (GraphicsEnvironment.isHeadless()) return;
        new CauHinhThamSoLuongHopThoai(SwingUtilities.getWindowAncestor(this), bangLuongChinhSach, congDoc).setVisible(true);
    }

    // Ô Kỳ là nguồn lựa chọn duy nhất; chọn dòng trong danh sách cũng cập nhật ô này.
    public PayrollPeriodOption resolveTargetPeriod() {
        return cmpNhanSuKyLuongBangLuongKy3.getSelectedItem() instanceof PayrollPeriodOption p ? p : null;
    }

    private void selectNhanSuKyLuong(int id) {
        for (int i = 0; i < cmpNhanSuKyLuongBangLuongKy3.getItemCount(); i++) {
            if (cmpNhanSuKyLuongBangLuongKy3.getItemAt(i).id() == id) {
                if (cmpNhanSuKyLuongBangLuongKy3.getSelectedIndex() != i) cmpNhanSuKyLuongBangLuongKy3.setSelectedIndex(i);
                return;
            }
        }
    }

    public void xuLyNhanSuKyLuongDuocChon() {
        if (tuyChonDangTaiKy || dangDongBoLuaChon) return;
        tblNhanSuKyLuongBangLuongBangLuong.clearSelection();
        renderPayrollPeriods(tuKhoaCuoi);
        PayrollPeriodOption ky = resolveTargetPeriod();
        if (ky != null) {
            tatCaBangLuongCacKy.stream().filter(p -> p.id() == ky.id()).findFirst().ifPresent(this::updateDetailHeader);
            if (dangXemChiTietLuong && tieuDeBatMuc != null) tieuDeBatMuc.accept("CHI TIẾT BẢNG LƯƠNG - " + ky.ten().toUpperCase(Locale.ROOT));
        }
        loadNhanSuKyLuongDongLuong(tuKhoaCuoi);
    }

    private boolean isCurrentPeriod(PhanQuyenNguCanh actor, int periodId) {
        PayrollPeriodOption hienTai = resolveTargetPeriod();
        return isSameViewSession(actor) && hienTai != null && hienTai.id() == periodId;
    }

    public PayrollRow selectedPayrollRow() {
        PayrollPeriodOption ky = resolveTargetPeriod();
        if (!dangXemChiTietLuong || !ownsLoadedPayroll() || ky == null
                || !Objects.equals(daTaiBangLuongMaKy, ky.id())) return null;
        int dong = tblNhanSuKyLuongBangLuongBangLuong.getSelectedRow();
        if (dong < 0) return null;
        int moHinh = tblNhanSuKyLuongBangLuongBangLuong.convertRowIndexToModel(dong);
        return moHinh >= 0 && moHinh < daHienThiBangLuong.size() ? daHienThiBangLuong.get(moHinh) : null;
    }

    private boolean isPersonalMode() {
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        return nguoiThucHien != null && !vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(nguoiThucHien, "NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_LUONG);
    }

    private boolean mayWrite(String action) {
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        return !isPersonalMode() && bangLuongThanhVien != null
                && ("DUYET".equals(action) ? bangLuongThanhVien.canClose(nguoiThucHien) : bangLuongThanhVien.canManage(nguoiThucHien));
    }

    private String printPeriodName(PayrollPeriodOption period) {
        return period.ten() + (period.daChot() ? " — Đã chốt" : " — BẢN TẠM TÍNH");
    }

    private void installPayrollPopup(JTable tblNhanSuKyLuongBangLuongBang) {
        JPopupMenu pumNhanSuKyLuongBangLuongCuaSoBatLen = new JPopupMenu();
        pumNhanSuKyLuongBangLuongCuaSoBatLen.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                pumNhanSuKyLuongBangLuongCuaSoBatLen.removeAll();
                JPopupMenu pumNhanSuKyLuongBangLuongTrinhDon = buildPayrollMenu(true);
                while (pumNhanSuKyLuongBangLuongTrinhDon.getComponentCount() > 0) pumNhanSuKyLuongBangLuongCuaSoBatLen.add(pumNhanSuKyLuongBangLuongTrinhDon.getComponent(0));
            }
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) {}
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) {}
        });
        tblNhanSuKyLuongBangLuongBang.setComponentPopupMenu(pumNhanSuKyLuongBangLuongCuaSoBatLen);
        tblNhanSuKyLuongBangLuongBang.addMouseListener(new java.awt.event.MouseAdapter() {
            private void select(java.awt.event.MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                int dong = tblNhanSuKyLuongBangLuongBang.rowAtPoint(e.getPoint());
                if (dong >= 0) tblNhanSuKyLuongBangLuongBang.setRowSelectionInterval(dong, dong);
                else tblNhanSuKyLuongBangLuongBang.clearSelection();
            }
            public void mousePressed(java.awt.event.MouseEvent e) { select(e); }
            public void mouseReleased(java.awt.event.MouseEvent e) { select(e); }
        });
    }

    public JPopupMenu buildPayrollMenu(boolean active) {
        JPopupMenu pumNhanSuKyLuongBangLuongTrinhDon2 = new JPopupMenu();
        if (!active || dangGhiBangLuong) return pumNhanSuKyLuongBangLuongTrinhDon2;
        PayrollPeriodOption ky = resolveTargetPeriod();
        PayrollRow nhanVien = selectedPayrollRow();
        if (isPersonalMode()) {
            addMenuItem(pumNhanSuKyLuongBangLuongTrinhDon2, dangXemChiTietLuong ? "Xem / In Phiếu Lương Của Tôi" : "Xem Phiếu Lương Của Tôi", () -> {
                if (dangXemChiTietLuong) openNhanSuKyLuongPhieuLuongCaNhan();
                else openNhanSuKyLuongChiTietKyDangChon();
            });
            pumNhanSuKyLuongBangLuongTrinhDon2.getComponent(0).setEnabled(ky != null && (!dangXemChiTietLuong || nhanVien != null));
            return pumNhanSuKyLuongBangLuongTrinhDon2;
        }
        if (!dangXemChiTietLuong && mayWrite("SUA")) addMenuItem(pumNhanSuKyLuongBangLuongTrinhDon2, "Tạo Kỳ Lương Mới", this::openNhanSuTaoKyLuongMoi);
        if (ky == null || dangGhiBangLuong || !ownsLoadedPayroll()) return pumNhanSuKyLuongBangLuongTrinhDon2;
        if (!dangXemChiTietLuong) addMenuItem(pumNhanSuKyLuongBangLuongTrinhDon2, "Xem Chi Tiết Kỳ Đang Chọn", this::openNhanSuKyLuongChiTietKyDangChon);
        if (dangXemChiTietLuong && !ky.daChot() && mayWrite("SUA")) addMenuItem(pumNhanSuKyLuongBangLuongTrinhDon2, "Tính Lại Kỳ Đang Chọn", this::recalculateNhanSuKyLuongDangChon);
        if (nhanVien != null) {
            addMenuItem(pumNhanSuKyLuongBangLuongTrinhDon2, "Xem Chấm Công Nhân Viên Đang Chọn", this::openNhanSuKyLuongChamCongNhanVien);
            if (!ky.daChot() && mayWrite("SUA")) addMenuItem(pumNhanSuKyLuongBangLuongTrinhDon2, "Điều Chỉnh Lương Nhân Viên Đang Chọn", this::openNhanSuKyLuongDieuChinhDongLuong);
            if (mayReadPrint()) addMenuItem(pumNhanSuKyLuongBangLuongTrinhDon2, "Xem / In " + PhieuLuongInHopThoai.TEN_PHIEU_LUONG, this::openNhanSuKyLuongPhieuLuongCaNhan);
        }
        if (mayReadPrint()) addMenuItem(pumNhanSuKyLuongBangLuongTrinhDon2, "In " + PhieuLuongInHopThoai.TEN_BANG_LUONG, this::openNhanSuKyLuongHopThoaiInBangLuong);
        if (mayWrite("DUYET")) addMenuItem(pumNhanSuKyLuongBangLuongTrinhDon2, ky.daChot() ? "Mở Khóa Kỳ Đang Chọn" : "Chốt Kỳ Đang Chọn",
                ky.daChot() ? this::reopenPayroll : this::closeNhanSuKyLuongDangChon);
        return pumNhanSuKyLuongBangLuongTrinhDon2;
    }

    private boolean mayReadPrint() {
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        return nguoiThucHien != null && vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new QuyenVaiTroNhanSuHandler(congDoc)).hasQuyenTrenChucNang(nguoiThucHien.maVaiTro(), "NHAN_SU", "IN");
    }

    private void updateDetailActions() {
        btnNhanSuKyLuongBangLuongXemChiTietChamCong.setVisible(selectedPayrollRow() != null);
        btnNhanSuKyLuongBangLuongTrong.setVisible(!isPersonalMode() && resolveTargetPeriod() != null && mayReadPrint());
    }

    public void recalculateNhanSuKyLuongDangChon() {
        PayrollPeriodOption ky = resolveTargetPeriod();
        if (!dangXemChiTietLuong || ky == null || ky.daChot() || !mayWrite("SUA")) return;
        calculateNhanSuKyLuongDangChon(ky.thang(), ky.nam());
    }

    public void openNhanSuTaoKyLuongMoi() {
        if (dangXemChiTietLuong || !mayWrite("SUA") || dangGhiBangLuong || GraphicsEnvironment.isHeadless()) return;
        var spnNhanSuKyLuongBangLuongThang = new JSpinner(new SpinnerNumberModel(java.time.LocalDate.now().getMonthValue(), 1, 12, 1));
        var spnNhanSuKyLuongBangLuongNam = new JSpinner(new SpinnerNumberModel(java.time.LocalDate.now().getYear(), 1, 9998, 1));
        JPanel pnlNhanSuKyLuongBangLuongBieuMau = new JPanel(new GridLayout(0, 2, 8, 8));
        pnlNhanSuKyLuongBangLuongBieuMau.add(new JLabel("Tháng")); pnlNhanSuKyLuongBangLuongBieuMau.add(spnNhanSuKyLuongBangLuongThang);
        pnlNhanSuKyLuongBangLuongBieuMau.add(new JLabel("Năm")); pnlNhanSuKyLuongBangLuongBieuMau.add(spnNhanSuKyLuongBangLuongNam);
        if (JOptionPane.showConfirmDialog(this, pnlNhanSuKyLuongBangLuongBieuMau, "Tạo kỳ lương mới", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        var nguoiThucHien = payrollActor("SUA");
        if (nguoiThucHien == null) return;
        int m = (Integer) spnNhanSuKyLuongBangLuongThang.getValue(), y = (Integer) spnNhanSuKyLuongBangLuongNam.getValue();
        saveNhanSuKyLuongBangLuong(nguoiThucHien, () -> bangLuongThanhVien.create(m, y, nguoiThucHien), "Đã tạo kỳ lương " + m + "/" + y + ".", null);
    }
}
