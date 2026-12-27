package vn.clinicmanagement.desktop.modules.system.views;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongGiamSatChiTietRepository;

import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongBangQuanTriRepository;

import vn.clinicmanagement.application.audit.get.KiemToanNhatKyDTO;
import vn.clinicmanagement.application.audit.get.GetKiemToanNhatKyQuery;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;

/**
 * Giao diện 3 màn hình giám sát: Phiên Đăng Nhập, Phiên Thao Tác và Phiên Làm Việc.
 */
public final class GiamSatPhienDieuKhien {

    private static final int BO_GIAM_SAT_KICH_THUOC_TRANG = 50;

    private final Component chaThanhVien;
    private final JTable tblHeThongGiamSatPhienCauHinh;
    private final JTableHeader thdHeThongGiamSatPhienTieuDeMacDinh;
    private final JTextField txtHeThongGiamSatPhienTimKiem;
    private final AtomicInteger tacVuDangChay;
    private final IntSupplier hoatDongDanhMucNhaCungCap;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> moHinhBoTiepNhan;
    private final BiConsumer<String, JComponent> noiTuyenChiTietBoMo;
    private final Runnable noiTuyenChiTietBoDong;

    private final JPanel pnlHeThongGiamSatPhienBoGiamSat;
    private JLabel lblHeThongGiamSatPhienGiamSatTongHop;
    private JComboBox<String> cmpHeThongGiamSatPhienGiamSatKhoang;
    private JComboBox<String> cmpHeThongGiamSatPhienGiamSatBoLoc;
    private JButton btnHeThongGiamSatPhienTruocTrang;
    private JButton btnHeThongGiamSatPhienTiepTrang;
    private JLabel lblHeThongGiamSatPhienTrangThongTin;

    private final List<KiemToanNhatKyDTO> daHienThiKiemToanCacNhatKy = new ArrayList<>();
    private DefaultTableModel moHinhHienTai;
    private int boGiamSatTuoiBenhNhan = 0;
    private int boGiamSatTheHe = 0;
    private boolean dangDongBoDieuKhienGiamSat = false;
    private Timer boGiamSatTimKiemBoDemGio;
    private String hienTaiKiemToanHanhDongBoLoc = null;
    private String nhanHienTaiKiemToanCheDo = "";

    public GiamSatPhienDieuKhien(
            Component parent,
            JTable tblHeThongGiamSatPhienCauHinhBang,
            JTableHeader thdHeThongGiamSatPhienDefaultDauTrang,
            JTextField txtHeThongGiamSatPhienTimKiem2,
            AtomicInteger inFlightWorkers,
            IntSupplier activeCategorySupplier,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer,
            BiConsumer<String, JComponent> inlineDetailOpener,
            Runnable inlineDetailCloser) {
        this.chaThanhVien = parent;
        this.tblHeThongGiamSatPhienCauHinh = tblHeThongGiamSatPhienCauHinhBang;
        this.thdHeThongGiamSatPhienTieuDeMacDinh = thdHeThongGiamSatPhienDefaultDauTrang;
        this.txtHeThongGiamSatPhienTimKiem = txtHeThongGiamSatPhienTimKiem2;
        this.tacVuDangChay = inFlightWorkers;
        this.hoatDongDanhMucNhaCungCap = activeCategorySupplier;
        this.moHinhBoTiepNhan = modelConsumer;
        this.noiTuyenChiTietBoMo = inlineDetailOpener;
        this.noiTuyenChiTietBoDong = inlineDetailCloser;
        this.pnlHeThongGiamSatPhienBoGiamSat = buildMonitorBar();
    }

    // Lấy monitor thanh
    public JPanel getMonitorBar() {
        return pnlHeThongGiamSatPhienBoGiamSat;
    }

    // Đặt lại trang
    public void resetPage() {
        boGiamSatTuoiBenhNhan = 0;
    }

    // Xử lý lịch làm việc debounced tìm kiếm
    public void scheduleDebouncedSearch() {
        if (boGiamSatTimKiemBoDemGio == null) {
            boGiamSatTimKiemBoDemGio = new Timer(300, e -> {
                boGiamSatTuoiBenhNhan = 0;
                chayHeThongTruyVanGiamSat();
            });
            boGiamSatTimKiemBoDemGio.setRepeats(false);
        }
        boGiamSatTimKiemBoDemGio.restart();
    }

    // Tải kiểm toán monitor khung hiển thị
    public void loadHeThongGiamSatNhatKy(String actionFilter, String modeLabel) {
        this.hienTaiKiemToanHanhDongBoLoc = actionFilter;
        this.nhanHienTaiKiemToanCheDo = modeLabel;
        if (cmpHeThongGiamSatPhienGiamSatBoLoc != null) {
            dangDongBoDieuKhienGiamSat = true;
            cmpHeThongGiamSatPhienGiamSatBoLoc.setVisible(actionFilter == null);
            cmpHeThongGiamSatPhienGiamSatBoLoc.setSelectedIndex(0);
            dangDongBoDieuKhienGiamSat = false;
        }
        tblHeThongGiamSatPhienCauHinh.setTableHeader(thdHeThongGiamSatPhienTieuDeMacDinh);
        tblHeThongGiamSatPhienCauHinh.setShowGrid(true);
        tblHeThongGiamSatPhienCauHinh.setGridColor(new Color(230, 235, 240));

        String[] cols = {"ID", "Thời Gian", "Tài Khoản / Nhân Viên", "Vai Trò", "Mã Hành Động", "Loại Tài Nguyên", "Máy Trạm / IP", "Kết Quả / Chi Tiết"};
        moHinhHienTai = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        tblHeThongGiamSatPhienCauHinh.setModel(moHinhHienTai);
        tblHeThongGiamSatPhienCauHinh.setRowSorter(null);
        moHinhBoTiepNhan.accept(moHinhHienTai, null);
        configureMonitorColumns(new int[]{64, 142, 175, 90, 195, 115, 125, 220}, new int[]{0, 1, 3, 5});
        chayHeThongTruyVanGiamSat();
    }

    // Tải làm việc phiên làm việc monitor khung hiển thị
    public void loadHeThongGiamSatPhienLamViec() {
        daHienThiKiemToanCacNhatKy.clear();
        tblHeThongGiamSatPhienCauHinh.setTableHeader(thdHeThongGiamSatPhienTieuDeMacDinh);
        tblHeThongGiamSatPhienCauHinh.setShowGrid(true);
        tblHeThongGiamSatPhienCauHinh.setGridColor(new Color(230, 235, 240));

        String[] cols = {"Loại Phiên", "Nhân Viên / Tài Khoản", "Vai Trò / Ca Trực", "Cơ Sở / Khoa", "Bắt Đầu", "Hoạt Động Cuối / Check-Out", "Trạng Thái"};
        moHinhHienTai = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        tblHeThongGiamSatPhienCauHinh.setModel(moHinhHienTai);
        TableRowSorter<DefaultTableModel> boSapXep = new TableRowSorter<>(moHinhHienTai);
        tblHeThongGiamSatPhienCauHinh.setRowSorter(boSapXep);
        moHinhBoTiepNhan.accept(moHinhHienTai, boSapXep);
        configureMonitorColumns(new int[]{120, 180, 150, 210, 140, 140, 140}, new int[]{0, 4, 5, 6});

        if (cmpHeThongGiamSatPhienGiamSatBoLoc != null) {
            dangDongBoDieuKhienGiamSat = true;
            cmpHeThongGiamSatPhienGiamSatBoLoc.setVisible(false);
            dangDongBoDieuKhienGiamSat = false;
        }
        if (btnHeThongGiamSatPhienTruocTrang != null) btnHeThongGiamSatPhienTruocTrang.setEnabled(false);
        if (btnHeThongGiamSatPhienTiepTrang != null) btnHeThongGiamSatPhienTiepTrang.setEnabled(false);
        if (lblHeThongGiamSatPhienTrangThongTin != null) lblHeThongGiamSatPhienTrangThongTin.setText("Trang 1");
        if (lblHeThongGiamSatPhienGiamSatTongHop != null) lblHeThongGiamSatPhienGiamSatTongHop.setText("Đang tải phiên làm việc...");

        NguoiDungPhien phien = NguoiDungPhien.getInstance();
        DateTimeFormatter thoiDiemDinhDang = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                .withZone(ZoneId.systemDefault());
        if (phien.isLoggedOn()) {
            moHinhHienTai.addRow(new Object[]{
                    "Phiên Máy Trạm",
                    Objects.toString(phien.getFullName(), phien.getUsername()),
                    Objects.toString(phien.getRoleName(), phien.getRoleCode()),
                    Objects.toString(vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current().facilityName(), "")
                            + " - " + Objects.toString(phien.getDepartmentName(), ""),
                    phien.getIssuedAt() != null ? thoiDiemDinhDang.format(phien.getIssuedAt()) : "Đang mở",
                    phien.getLastActivityAt() != null ? thoiDiemDinhDang.format(phien.getLastActivityAt()) : "Hiện tại",
                    phien.isLocked() ? "ĐANG KHÓA" : "ĐANG HOẠT ĐỘNG"
            });
        }

        tacVuDangChay.incrementAndGet();
        new SwingWorker<List<Object[]>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<Object[]> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).getDuLieuChamCong();
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    for (Object[] r : get()) {
                        moHinhHienTai.addRow(r);
                    }
                    if (lblHeThongGiamSatPhienGiamSatTongHop != null) {
                        lblHeThongGiamSatPhienGiamSatTongHop.setText("Tổng phiên & ca làm việc hiển thị: " + moHinhHienTai.getRowCount());
                    }
                    if (moHinhHienTai.getRowCount() == 0) {
                        moHinhHienTai.addRow(new Object[]{"Phiên Làm Việc", "Chưa có phiên hoạt động", "", "", "", "", "OFFLINE"});
                    }
                } catch (Exception ignored) {
                } finally {
                    tacVuDangChay.decrementAndGet();
                }
            }
        }.execute();
    }

    // Hiển thị dòng chi tiết
    public void openHeThongGiamSatChiTietDong(int viewRow) {
        if (GraphicsEnvironment.isHeadless() || moHinhHienTai == null) return;
        int dongMoHinh = tblHeThongGiamSatPhienCauHinh.convertRowIndexToModel(viewRow);
        StringBuilder sb = new StringBuilder();
        for (int c = 0; c < moHinhHienTai.getColumnCount(); c++) {
            sb.append(moHinhHienTai.getColumnName(c)).append(": ")
              .append(Objects.toString(tblHeThongGiamSatPhienCauHinh.getValueAt(viewRow, c), "")).append("\n");
        }
        KiemToanNhatKyDTO nhatKyBanGhi = (dongMoHinh >= 0 && dongMoHinh < daHienThiKiemToanCacNhatKy.size())
                ? daHienThiKiemToanCacNhatKy.get(dongMoHinh) : null;
        if (nhatKyBanGhi != null) {
            if (nhatKyBanGhi.getResourceId() != null && !nhatKyBanGhi.getResourceId().isBlank()) {
                sb.append("Mã Đối Tượng (Resource ID): ").append(nhatKyBanGhi.getResourceId()).append("\n");
            }
            if (nhatKyBanGhi.getCorrelationId() != null && !nhatKyBanGhi.getCorrelationId().isBlank()) {
                sb.append("Correlation ID: ").append(nhatKyBanGhi.getCorrelationId()).append("\n");
            }
        }
        final String vanBanCoSo = sb.toString();
        boolean coTaiNguyenThamChieu = nhatKyBanGhi != null
                && nhatKyBanGhi.getResourceType() != null && !nhatKyBanGhi.getResourceType().isBlank()
                && nhatKyBanGhi.getResourceId() != null && !nhatKyBanGhi.getResourceId().isBlank();

        JTextArea txaHeThongGiamSatPhienVung = new JTextArea(
                coTaiNguyenThamChieu ? vanBanCoSo + "\n--- Nội dung đối tượng liên quan ---\nĐang tải chi tiết..." : vanBanCoSo);
        txaHeThongGiamSatPhienVung.setEditable(false);
        txaHeThongGiamSatPhienVung.setLineWrap(true);
        txaHeThongGiamSatPhienVung.setWrapStyleWord(true);
        txaHeThongGiamSatPhienVung.setFont(UngDungPhongChu.THAN);
        txaHeThongGiamSatPhienVung.setBorder(new EmptyBorder(8, 10, 8, 10));

        JPanel pnlHeThongGiamSatPhienChiTiet = new JPanel(new BorderLayout());
        pnlHeThongGiamSatPhienChiTiet.setBackground(Color.WHITE);

        JPanel pnlHeThongGiamSatPhienKhung2 = new JPanel(new BorderLayout());
        pnlHeThongGiamSatPhienKhung2.setBackground(new Color(235, 241, 247));
        pnlHeThongGiamSatPhienKhung2.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(4, 10, 4, 8)));
        JLabel lblHeThongGiamSatPhienChiTietBanGhiGiam = new JLabel("Chi Tiết Bản Ghi Giám Sát");
        lblHeThongGiamSatPhienChiTietBanGhiGiam.setFont(UngDungPhongChu.THAN_DAM);
        JButton btnHeThongGiamSatPhienDong = new JButton("✕ Đóng");
        btnHeThongGiamSatPhienDong.setFont(UngDungPhongChu.NHO);
        btnHeThongGiamSatPhienDong.setFocusPainted(false);
        btnHeThongGiamSatPhienDong.addActionListener(e -> noiTuyenChiTietBoDong.run());
        pnlHeThongGiamSatPhienKhung2.add(lblHeThongGiamSatPhienChiTietBanGhiGiam, BorderLayout.WEST);
        pnlHeThongGiamSatPhienKhung2.add(btnHeThongGiamSatPhienDong, BorderLayout.EAST);

        JScrollPane scrHeThongGiamSatPhienCuon = new JScrollPane(txaHeThongGiamSatPhienVung);
        scrHeThongGiamSatPhienCuon.setBorder(null);
        pnlHeThongGiamSatPhienChiTiet.add(pnlHeThongGiamSatPhienKhung2, BorderLayout.NORTH);
        pnlHeThongGiamSatPhienChiTiet.add(scrHeThongGiamSatPhienCuon, BorderLayout.CENTER);

        noiTuyenChiTietBoMo.accept("Chi Tiết Bản Ghi Giám Sát", pnlHeThongGiamSatPhienChiTiet);

        if (coTaiNguyenThamChieu) {
            final String loaiTaiNguyen = nhatKyBanGhi.getResourceType();
            final String rId = nhatKyBanGhi.getResourceId();
            new SwingWorker<String, Void>() {
                // Chạy tác vụ tải dữ liệu ở luồng nền
                @Override
                protected String doInBackground() {
                    return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongGiamSatChiTietHandler()).getTomTatBanGhiGiamSat(loaiTaiNguyen, rId);
                }

                // Cập nhật giao diện sau khi luồng nền hoàn tất
                @Override
                protected void done() {
                    try {
                        String chiTiet = get();
                        if (chiTiet != null && !chiTiet.isBlank()) {
                            txaHeThongGiamSatPhienVung.setText(vanBanCoSo + "\n--- Nội dung đối tượng liên quan ---\n" + chiTiet);
                        } else {
                            txaHeThongGiamSatPhienVung.setText(vanBanCoSo);
                        }
                        txaHeThongGiamSatPhienVung.setCaretPosition(0);
                    } catch (Exception ignored) {
                        txaHeThongGiamSatPhienVung.setText(vanBanCoSo);
                    }
                }
            }.execute();
        }
    }

    // Dựng monitor thanh
    private JPanel buildMonitorBar() {
        JPanel pnlHeThongGiamSatPhienKhung = new JPanel(new BorderLayout(10, 0));
        pnlHeThongGiamSatPhienKhung.setBackground(new Color(246, 248, 251));
        pnlHeThongGiamSatPhienKhung.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(211, 219, 228)),
                new EmptyBorder(5, 10, 5, 10)
        ));
        pnlHeThongGiamSatPhienKhung.setVisible(false);

        lblHeThongGiamSatPhienGiamSatTongHop = new JLabel("Đang tải...");
        lblHeThongGiamSatPhienGiamSatTongHop.setFont(UngDungPhongChu.THAN_DAM);
        lblHeThongGiamSatPhienGiamSatTongHop.setForeground(new Color(30, 41, 59));
        pnlHeThongGiamSatPhienKhung.add(lblHeThongGiamSatPhienGiamSatTongHop, BorderLayout.WEST);

        JPanel pnlHeThongGiamSatPhienDieuKhien = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlHeThongGiamSatPhienDieuKhien.setOpaque(false);

        cmpHeThongGiamSatPhienGiamSatKhoang = new JComboBox<>(new String[]{"7 ngày qua", "Hôm nay (24h)", "30 ngày qua", "Tất cả"});
        cmpHeThongGiamSatPhienGiamSatKhoang.setFont(UngDungPhongChu.NHO);
        cmpHeThongGiamSatPhienGiamSatKhoang.addActionListener(e -> {
            if (dangDongBoDieuKhienGiamSat) return;
            boGiamSatTuoiBenhNhan = 0;
            loadLaiHeThongManHinhGiamSatDangMo();
        });

        cmpHeThongGiamSatPhienGiamSatBoLoc = new JComboBox<>(new String[]{"Tất cả", "Chỉ lỗi / Thất bại", "Đăng nhập (AUTH)", "Kho & Tủ trực (INV)"});
        cmpHeThongGiamSatPhienGiamSatBoLoc.setFont(UngDungPhongChu.NHO);
        cmpHeThongGiamSatPhienGiamSatBoLoc.addActionListener(e -> {
            if (dangDongBoDieuKhienGiamSat) return;
            boGiamSatTuoiBenhNhan = 0;
            loadLaiHeThongManHinhGiamSatDangMo();
        });

        btnHeThongGiamSatPhienTruocTrang = new JButton("« Trước");
        btnHeThongGiamSatPhienTruocTrang.setFont(UngDungPhongChu.NHO);
        btnHeThongGiamSatPhienTruocTrang.setFocusPainted(false);
        btnHeThongGiamSatPhienTruocTrang.addActionListener(e -> {
            if (boGiamSatTuoiBenhNhan > 0) {
                boGiamSatTuoiBenhNhan--;
                loadLaiHeThongManHinhGiamSatDangMo();
            }
        });

        lblHeThongGiamSatPhienTrangThongTin = new JLabel("Trang 1");
        lblHeThongGiamSatPhienTrangThongTin.setFont(UngDungPhongChu.NHO_DAM);
        lblHeThongGiamSatPhienTrangThongTin.setBorder(new EmptyBorder(0, 4, 0, 4));

        btnHeThongGiamSatPhienTiepTrang = new JButton("Sau »");
        btnHeThongGiamSatPhienTiepTrang.setFont(UngDungPhongChu.NHO);
        btnHeThongGiamSatPhienTiepTrang.setFocusPainted(false);
        btnHeThongGiamSatPhienTiepTrang.addActionListener(e -> {
            boGiamSatTuoiBenhNhan++;
            loadLaiHeThongManHinhGiamSatDangMo();
        });

        pnlHeThongGiamSatPhienDieuKhien.add(new JLabel("Thời gian:"));
        pnlHeThongGiamSatPhienDieuKhien.add(cmpHeThongGiamSatPhienGiamSatKhoang);
        pnlHeThongGiamSatPhienDieuKhien.add(new JLabel("Lọc:"));
        pnlHeThongGiamSatPhienDieuKhien.add(cmpHeThongGiamSatPhienGiamSatBoLoc);
        pnlHeThongGiamSatPhienDieuKhien.add(btnHeThongGiamSatPhienTruocTrang);
        pnlHeThongGiamSatPhienDieuKhien.add(lblHeThongGiamSatPhienTrangThongTin);
        pnlHeThongGiamSatPhienDieuKhien.add(btnHeThongGiamSatPhienTiepTrang);
        pnlHeThongGiamSatPhienKhung.add(pnlHeThongGiamSatPhienDieuKhien, BorderLayout.EAST);
        return pnlHeThongGiamSatPhienKhung;
    }

    // Tải lại hiện tại monitor khung hiển thị
    private void loadLaiHeThongManHinhGiamSatDangMo() {
        int catIdx = hoatDongDanhMucNhaCungCap.getAsInt();
        if (catIdx == 3 || catIdx == 4) chayHeThongTruyVanGiamSat();
        else if (catIdx == 5) loadHeThongGiamSatPhienLamViec();
    }

    // Thực thi kiểm toán truy vấn
    private void chayHeThongTruyVanGiamSat() {
        final int theHe = ++boGiamSatTheHe;
        final int tuoiBenhNhan = boGiamSatTuoiBenhNhan;
        final String maVaiTro = NguoiDungPhien.getInstance().getRoleCode();
        final String tuKhoaTim = txtHeThongGiamSatPhienTimKiem != null && !"Tìm kiếm (Ctrl+F)".equals(txtHeThongGiamSatPhienTimKiem.getText())
                ? txtHeThongGiamSatPhienTimKiem.getText().trim() : null;
        final LocalDateTime tuThoiGian = resolveMonitorFromTime();
        final String daChonBoLoc = cmpHeThongGiamSatPhienGiamSatBoLoc != null && cmpHeThongGiamSatPhienGiamSatBoLoc.isVisible()
                ? String.valueOf(cmpHeThongGiamSatPhienGiamSatBoLoc.getSelectedItem()) : "Tất cả";
        final String hieuLucHanhDong = resolveActionFilter(hienTaiKiemToanHanhDongBoLoc, daChonBoLoc);

        if (lblHeThongGiamSatPhienGiamSatTongHop != null) lblHeThongGiamSatPhienGiamSatTongHop.setText("Đang tải dữ liệu...");
        if (lblHeThongGiamSatPhienTrangThongTin != null) lblHeThongGiamSatPhienTrangThongTin.setText("Trang " + (tuoiBenhNhan + 1));
        if (btnHeThongGiamSatPhienTruocTrang != null) btnHeThongGiamSatPhienTruocTrang.setEnabled(tuoiBenhNhan > 0);
        if (btnHeThongGiamSatPhienTiepTrang != null) btnHeThongGiamSatPhienTiepTrang.setEnabled(false);

        tacVuDangChay.incrementAndGet();
        new SwingWorker<KetQua<List<KiemToanNhatKyDTO>>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<List<KiemToanNhatKyDTO>> doInBackground() {
                try {
                    var boXuLy = NhatKyKiemToanDesktop.createReadHandler();
                    var truyVan = new GetKiemToanNhatKyQuery(
                            vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current(), tuKhoaTim, null, hieuLucHanhDong, tuThoiGian, null, tuoiBenhNhan, BO_GIAM_SAT_KICH_THUOC_TRANG);
                    return boXuLy.handle(truyVan);
                } catch (Exception ex) {
                    return KetQua.failure("AUDIT_ERROR", ex.getMessage());
                }
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    if (theHe != boGiamSatTheHe || moHinhHienTai == null) return;
                    var ketQua = get();
                    moHinhHienTai.setRowCount(0);
                    daHienThiKiemToanCacNhatKy.clear();
                    if (ketQua == null || ketQua.isFailure()) {
                        String msg = ketQua == null ? "Không đọc được nhật ký."
                                : ketQua.getError().map(e -> e.thongDiep()).orElse("Không đủ quyền xem nhật ký.");
                        moHinhHienTai.addRow(new Object[]{"—", "—", msg, "", "", "", "", ""});
                        if (lblHeThongGiamSatPhienGiamSatTongHop != null) lblHeThongGiamSatPhienGiamSatTongHop.setText("Không có quyền hoặc lỗi truy vấn");
                        return;
                    }
                    List<KiemToanNhatKyDTO> cacNhatKy = ketQua.getValue().orElse(List.of());
                    boolean duyNhatCacLoi = "Chỉ lỗi / Thất bại".equals(daChonBoLoc);
                    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
                    int soLuongDongY = 0;
                    int soLuongThatBai = 0;
                    for (var nhatKy : cacNhatKy) {
                        String thoHanhDong = Objects.toString(nhatKy.getActionCode(), "");
                        String cacChiTiet = Objects.toString(nhatKy.getDetails(), "");
                        boolean laThatBai = thoHanhDong.contains("FAILED") || cacChiTiet.contains("FAILURE") || cacChiTiet.contains("DENIED");
                        if (duyNhatCacLoi && !laThatBai) continue;
                        if (laThatBai) soLuongThatBai++;
                        else soLuongDongY++;
                        daHienThiKiemToanCacNhatKy.add(nhatKy);
                        moHinhHienTai.addRow(new Object[]{
                                nhatKy.getId(),
                                nhatKy.getTimestamp() != null ? nhatKy.getTimestamp().format(fmt) : "",
                                Objects.toString(nhatKy.getActor(), ""),
                                Objects.toString(nhatKy.getActorRole(), ""),
                                formatActionLabel(thoHanhDong),
                                Objects.toString(nhatKy.getResourceType(), ""),
                                Objects.toString(nhatKy.getIpAddress(), ""),
                                cacChiTiet.isBlank() ? (laThatBai ? "FAILURE" : "SUCCESS") : cacChiTiet
                        });
                    }
                    if (btnHeThongGiamSatPhienTiepTrang != null) btnHeThongGiamSatPhienTiepTrang.setEnabled(cacNhatKy.size() >= BO_GIAM_SAT_KICH_THUOC_TRANG);
                    if (lblHeThongGiamSatPhienGiamSatTongHop != null) {
                        lblHeThongGiamSatPhienGiamSatTongHop.setText(String.format("Hiển thị %d dòng | Thành công: %d | Lỗi / Từ chối: %d",
                                moHinhHienTai.getRowCount(), soLuongDongY, soLuongThatBai));
                    }
                    if (moHinhHienTai.getRowCount() == 0) {
                        moHinhHienTai.addRow(new Object[]{"—", "—", "Không có dữ liệu " + nhanHienTaiKiemToanCheDo + " trong khoảng thời gian này", "", "", "", "", ""});
                    }
                } catch (Exception ignored) {
                } finally {
                    tacVuDangChay.decrementAndGet();
                }
            }
        }.execute();
    }

    // Xác định monitor từ thời gian
    private LocalDateTime resolveMonitorFromTime() {
        if (cmpHeThongGiamSatPhienGiamSatKhoang == null) return LocalDateTime.now().minusDays(7);
        return switch (cmpHeThongGiamSatPhienGiamSatKhoang.getSelectedIndex()) {
            case 0 -> LocalDateTime.now().minusDays(7);
            case 1 -> LocalDate.now().atStartOfDay();
            case 2 -> LocalDateTime.now().minusDays(30);
            default -> null;
        };
    }

    // Xác định thao tác bộ lọc
    private static String resolveActionFilter(String baseFilter, String selectedFilter) {
        if (baseFilter != null) return baseFilter;
        return switch (selectedFilter) {
            case "Đăng nhập (AUTH)" -> "AUTH_%";
            case "Kho & Tủ trực (INV)" -> "INV_%";
            default -> null;
        };
    }

    // Định dạng thao tác nhãn
    private static String formatActionLabel(String code) {
        return switch (code) {
            case "AUTH_LOGIN_SUCCESS" -> "Đăng nhập thành công";
            case "AUTH_LOGIN_FAILED" -> "Đăng nhập thất bại";
            case "AUTH_LOGOUT" -> "Đăng xuất";
            case "AUTH_SESSION_LOCKED" -> "Khóa phiên tự động";
            case "CATALOG_VIEW" -> "Xem danh mục";
            case "PATIENT_VIEW" -> "Xem hồ sơ bệnh nhân";
            case "RECEPTION_VIEW" -> "Xem đón tiếp";
            case "EXAMINATION_VIEW" -> "Xem khám bệnh";
            case "BILLING_VIEW" -> "Xem thu ngân";
            case "PHARMACY_VIEW" -> "Xem nhà thuốc";
            case "INVENTORY_VIEW" -> "Xem tủ trực / kho";
            case "SYSTEM_VIEW" -> "Xem cấu hình hệ thống";
            case "INV_ISSUE_CREATED" -> "Tạo phiếu xuất / nhập bù";
            case "INV_ISSUE_APPROVED" -> "Duyệt phiếu kho / tủ trực";
            case "INV_CABINET_SCOPE_UPDATED" -> "Cập nhật khoa quản lý tủ";
            default -> code;
        };
    }

    // Cấu hình monitor các cột
    private void configureMonitorColumns(int[] widths, int[] centerCols) {
        Set<Integer> canGiua = new HashSet<>();
        for (int c : centerCols) canGiua.add(c);
        DefaultTableCellRenderer rdrHeThongGiamSatPhienBoVe = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblHeThongGiamSatPhienDanhSach, Object val, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(tblHeThongGiamSatPhienDanhSach, val, sel, foc, r, c);
                String vanBan = Objects.toString(val, "");
                setHorizontalAlignment(canGiua.contains(c) ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                if (sel) return this;

                Color bg = (r % 2 == 0) ? Color.WHITE : new Color(248, 250, 252);
                Color fg = new Color(30, 41, 59);
                Font f = UngDungPhongChu.THAN;

                if (c == 4 || c == 6 || c == 7) {
                    String tren = vanBan.toUpperCase(Locale.ROOT);
                    if (tren.contains("THẤT BẠI") || tren.contains("FAILED") || tren.contains("FAILURE")
                            || tren.contains("DENIED") || tren.contains("KHÓA") || tren.contains("VANG")) {
                        bg = new Color(254, 226, 226);
                        fg = new Color(185, 28, 28);
                        f = UngDungPhongChu.THAN_DAM;
                    } else if (tren.contains("THÀNH CÔNG") || tren.contains("SUCCESS")
                            || tren.contains("ĐANG HOẠT ĐỘNG") || tren.contains("HOAN_THANH")) {
                        bg = new Color(220, 252, 231);
                        fg = new Color(21, 128, 61);
                        f = UngDungPhongChu.THAN_DAM;
                    } else if (tren.contains("ĐANG TRONG CA") || tren.contains("PHIÊN MÁY TRẠM") || tren.contains("DANG_LAM")) {
                        bg = new Color(219, 234, 254);
                        fg = new Color(29, 78, 216);
                        f = UngDungPhongChu.THAN_DAM;
                    }
                }
                setBackground(bg);
                setForeground(fg);
                setFont(f);
                return this;
            }
        };
        for (int i = 0; i < widths.length && i < tblHeThongGiamSatPhienCauHinh.getColumnModel().getColumnCount(); i++) {
            var col = tblHeThongGiamSatPhienCauHinh.getColumnModel().getColumn(i);
            col.setPreferredWidth(widths[i]);
            col.setCellRenderer(rdrHeThongGiamSatPhienBoVe);
        }
    }
}
