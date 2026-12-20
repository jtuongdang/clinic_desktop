package vn.clinicmanagement.desktop.modules.system.views;

import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;
import vn.clinicmanagement.application.payroll.policy.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.dialogs.CauHinhThamSoLuongHopThoai;
import vn.clinicmanagement.desktop.modules.hr.NhanSuCompositionRoot;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Giao diện Cấu Hình Tham Số Lương trong phân hệ Quản Lý Hệ Thống
 * (đồng bộ bảng lưới, tìm kiếm và thanh công cụ với Tham Số Cấu Hình).
 */
public final class CauHinhThamSoLuongDieuKhien {
    public enum LoadStatus { LOADING, READY, EMPTY, ERROR }
    public record LoadState(LoadStatus status, String message) {}
    private record LoadedPolicies(NhanSuCompositionRoot.Services services, List<CauHinhThamSoLuongDTO> policies) {}
    private static final Logger NHAT_KY = Logger.getLogger(CauHinhThamSoLuongDieuKhien.class.getName());
    private static final NumberFormat TIEN_DINH_DANG = NumberFormat.getNumberInstance(Locale.US);

    private final Component chaThanhVien;
    private final JTable tblHeThongCauHinhThamSoCauHinh;
    private final JTableHeader thdHeThongCauHinhThamSoTieuDeMacDinh;
    private final AtomicInteger tacVuDangChay;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> moHinhBoTiepNhan;

    private final Consumer<LoadState> trangThaiBoTiepNhan;
    private final Supplier<NhanSuCompositionRoot.Services> dichVuBoTao;
    private final JPanel pnlHeThongCauHinhThamSoTrangThai = new JPanel(new BorderLayout(12, 0));
    private final JLabel lblHeThongCauHinhThamSoTrangThaiVien2 = new JLabel();
    private final JButton btnHeThongCauHinhThamSoThuLai = new JButton("Thử lại");
    private long taiTheHeThanhVien;
    private boolean daTaiThanhVien;
    private DefaultTableModel moHinhHienTai;
    private List<CauHinhThamSoLuongDTO> cacChinhSachThanhVien = List.of();
    private CauHinhThamSoLuongHandler boXuLyThanhVien;
    private INhanSuRepository congDoc;

    public CauHinhThamSoLuongDieuKhien(
            Component parent,
            JTable tblHeThongCauHinhThamSoCauHinhBang2,
            JTableHeader thdHeThongCauHinhThamSoDefaultDauTrang,
            AtomicInteger inFlightWorkers,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer) {
        this(parent, tblHeThongCauHinhThamSoCauHinhBang2, thdHeThongCauHinhThamSoDefaultDauTrang, inFlightWorkers, modelConsumer, state -> {});
    }

    public CauHinhThamSoLuongDieuKhien(Component parent, JTable tblHeThongCauHinhThamSoCauHinhBang, JTableHeader thdHeThongCauHinhThamSoDefaultDauTrang3,
            AtomicInteger inFlightWorkers,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer,
            Consumer<LoadState> stateConsumer) {
        this(parent, tblHeThongCauHinhThamSoCauHinhBang, thdHeThongCauHinhThamSoDefaultDauTrang3, inFlightWorkers, modelConsumer, stateConsumer,
                NhanSuCompositionRoot::createProduction);
    }

    CauHinhThamSoLuongDieuKhien(Component parent, JTable tblHeThongCauHinhThamSoCauHinhBang3, JTableHeader thdHeThongCauHinhThamSoDefaultDauTrang2,
            AtomicInteger inFlightWorkers,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer,
            Consumer<LoadState> stateConsumer, Supplier<NhanSuCompositionRoot.Services> serviceFactory) {
        this.chaThanhVien = parent;
        this.tblHeThongCauHinhThamSoCauHinh = tblHeThongCauHinhThamSoCauHinhBang3;
        this.thdHeThongCauHinhThamSoTieuDeMacDinh = thdHeThongCauHinhThamSoDefaultDauTrang2;
        this.tacVuDangChay = inFlightWorkers;
        this.moHinhBoTiepNhan = modelConsumer;
        this.trangThaiBoTiepNhan = stateConsumer;
        this.dichVuBoTao = serviceFactory;
        pnlHeThongCauHinhThamSoTrangThai.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        pnlHeThongCauHinhThamSoTrangThai.add(lblHeThongCauHinhThamSoTrangThaiVien2, BorderLayout.CENTER);
        pnlHeThongCauHinhThamSoTrangThai.add(btnHeThongCauHinhThamSoThuLai, BorderLayout.EAST);
        pnlHeThongCauHinhThamSoTrangThai.setVisible(false);
        btnHeThongCauHinhThamSoThuLai.addActionListener(e -> loadHeThongCauHinhThamSoLuong());
    }

    public JPanel getStatusPanel() { return pnlHeThongCauHinhThamSoTrangThai; }

    public void deactivate() {
        taiTheHeThanhVien++;
        daTaiThanhVien = false;
        pnlHeThongCauHinhThamSoTrangThai.setVisible(false);
    }

    private void showState(LoadStatus status, String message) {
        boolean loi = status == LoadStatus.ERROR;
        pnlHeThongCauHinhThamSoTrangThai.setVisible(true);
        pnlHeThongCauHinhThamSoTrangThai.setBackground(loi ? new Color(255, 235, 235) : new Color(235, 244, 252));
        lblHeThongCauHinhThamSoTrangThaiVien2.setForeground(loi ? new Color(155, 25, 25) : new Color(30, 65, 95));
        lblHeThongCauHinhThamSoTrangThaiVien2.setText(message);
        lblHeThongCauHinhThamSoTrangThaiVien2.setToolTipText(message);
        btnHeThongCauHinhThamSoThuLai.setVisible(status == LoadStatus.ERROR || status == LoadStatus.EMPTY);
        trangThaiBoTiepNhan.accept(new LoadState(status, message));
    }

    private boolean isCurrent(long generation, DefaultTableModel model, String sessionId) {
        return generation == taiTheHeThanhVien && tblHeThongCauHinhThamSoCauHinh.getModel() == model
                && Objects.equals(sessionId, NguoiDungPhien.getInstance().getSessionId());
    }

    private static String loadError(Throwable failure) {
        for (Throwable nguyenNhan = failure; nguyenNhan != null; nguyenNhan = nguyenNhan.getCause()) {
            if (nguyenNhan instanceof SQLException sql) {
                if (sql.getSQLState() != null && sql.getSQLState().startsWith("08")) {
                    return "Không kết nối được CSDL để tải cấu hình lương. Kiểm tra kết nối rồi bấm Thử lại.";
                }
                return "Không đọc được cấu hình lương từ CSDL. Kiểm tra CSDL và cập nhật cấu trúc dữ liệu rồi bấm Thử lại.";
            }
        }
        return "Không thể tải cấu hình tham số lương. Bấm Thử lại; nếu vẫn lỗi, liên hệ quản trị hệ thống.";
    }

    // Tải khung hiển thị
    public void loadHeThongCauHinhThamSoLuong() {
        final long theHe = ++taiTheHeThanhVien;
        final String maPhien = NguoiDungPhien.getInstance().getSessionId();
        daTaiThanhVien = false;
        cacChinhSachThanhVien = List.of();
        tblHeThongCauHinhThamSoCauHinh.setEnabled(false);
        tblHeThongCauHinhThamSoCauHinh.setTableHeader(thdHeThongCauHinhThamSoTieuDeMacDinh);
        tblHeThongCauHinhThamSoCauHinh.setShowGrid(true);
        tblHeThongCauHinhThamSoCauHinh.setGridColor(new Color(230, 235, 240));

        String[] cols = {
                "Vai Trò", "Khoa", "Đơn Giá Khám (đ)", "Công Chuẩn", "Giờ Chuẩn",
                "Hệ Số OT", "Phụ Cấp Trực (đ)", "Chuyên Cần (đ)", "BHXH (%)", "Trạng Thái"
        };
        moHinhHienTai = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return daTaiThanhVien && column >= 2 && column <= 8;
            }
        };
        tblHeThongCauHinhThamSoCauHinh.setModel(moHinhHienTai);
        TableRowSorter<DefaultTableModel> boSapXep = new TableRowSorter<>(moHinhHienTai);
        tblHeThongCauHinhThamSoCauHinh.setRowSorter(boSapXep);
        moHinhBoTiepNhan.accept(moHinhHienTai, boSapXep);

        DefaultTableCellRenderer rdrHeThongCauHinhThamSoDamBoVe = new DefaultTableCellRenderer();
        rdrHeThongCauHinhThamSoDamBoVe.setFont(UngDungPhongChu.THAN_DAM);
        tblHeThongCauHinhThamSoCauHinh.getColumnModel().getColumn(0).setCellRenderer(rdrHeThongCauHinhThamSoDamBoVe);
        for (int c = 1; c < cols.length; c++) {
            tblHeThongCauHinhThamSoCauHinh.getColumnModel().getColumn(c).setCellRenderer(new DefaultTableCellRenderer());
        }

        final DefaultTableModel moHinh = moHinhHienTai;
        showState(LoadStatus.LOADING, "Đang tải cấu hình tham số lương từ CSDL…");
        tacVuDangChay.incrementAndGet();
        new SwingWorker<LoadedPolicies, Void>() {
            @Override
            protected LoadedPolicies doInBackground() {
                var cacDichVu = Objects.requireNonNull(dichVuBoTao.get(), "Không khởi tạo được dịch vụ nhân sự");
                Objects.requireNonNull(cacDichVu.payrollPolicy(), "Thiếu dịch vụ cấu hình lương");
                Objects.requireNonNull(cacDichVu.readPort(), "Thiếu dịch vụ danh mục nhân sự");
                return new LoadedPolicies(cacDichVu, List.copyOf(cacDichVu.payrollPolicy().listAll(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())));
            }

            @Override
            protected void done() {
                try {
                    if (!isCurrent(theHe, moHinh, maPhien)) return;
                    var ketQua = get();
                    // Prepare all rows first so malformed data cannot leave a partially loaded table.
                    var cacDong = ketQua.policies().stream().map(p -> new Object[]{
                            p.tenVaiTro(), p.tenKhoa(), TIEN_DINH_DANG.format(p.tyLeKhamLuot()),
                            p.soNgayCongChuan().stripTrailingZeros().toPlainString(),
                            p.soGioCongChuan().stripTrailingZeros().toPlainString(),
                            p.heSoTangCa().stripTrailingZeros().toPlainString(),
                            TIEN_DINH_DANG.format(p.phuCapCaTruc()), TIEN_DINH_DANG.format(p.thuongChuyenCan()),
                            p.tyLeBaoHiemXaHoi().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString(),
                            p.dangHoatDong() ? "Đang áp dụng" : "Tạm dừng"
                    }).toList();
                    boXuLyThanhVien = ketQua.services().payrollPolicy();
                    congDoc = ketQua.services().readPort();
                    cacChinhSachThanhVien = ketQua.policies();
                    moHinh.setRowCount(0);
                    cacDong.forEach(moHinh::addRow);
                    daTaiThanhVien = true;
                    tblHeThongCauHinhThamSoCauHinh.setEnabled(true);
                    if (cacChinhSachThanhVien.isEmpty()) {
                        showState(LoadStatus.EMPTY, "CSDL chưa có cấu hình lương. Chọn Sửa Giá Trị để thêm quy tắc.");
                    } else {
                        tblHeThongCauHinhThamSoCauHinh.setRowSelectionInterval(0, 0);
                        showState(LoadStatus.READY, "Đã tải " + cacChinhSachThanhVien.size()
                                + " cấu hình lương từ CSDL. Sửa dòng rồi bấm Lưu Cấu Hình; tính lại kỳ đang mở để áp dụng.");
                    }
                } catch (Exception ex) {
                    daTaiThanhVien = false;
                    cacChinhSachThanhVien = List.of();
                    boXuLyThanhVien = null;
                    congDoc = null;
                    moHinh.setRowCount(0);
                    tblHeThongCauHinhThamSoCauHinh.setEnabled(false);
                    NHAT_KY.log(Level.WARNING, "Không tải được cấu hình tham số lương", ex);
                    showState(LoadStatus.ERROR, loadError(ex));
                } finally {
                    tacVuDangChay.decrementAndGet();
                }
            }
        }.execute();
    }

    // Xử lý sự kiện sửa được bấm
    public void suaHeThongThamSoLuongDaChon() {
        if (!daTaiThanhVien || tblHeThongCauHinhThamSoCauHinh.getModel() != moHinhHienTai || boXuLyThanhVien == null || congDoc == null || GraphicsEnvironment.isHeadless()) return;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(chaThanhVien);
        new CauHinhThamSoLuongHopThoai(chuSoHuu, boXuLyThanhVien, congDoc).setVisible(true);
        loadHeThongCauHinhThamSoLuong();
    }

    // Xử lý sự kiện lưu được bấm
    public void saveHeThongThamSoLuongDaChon() {
        if (!daTaiThanhVien || moHinhHienTai == null || tblHeThongCauHinhThamSoCauHinh.getModel() != moHinhHienTai || boXuLyThanhVien == null) return;
        if (tblHeThongCauHinhThamSoCauHinh.isEditing()) {
            if (!tblHeThongCauHinhThamSoCauHinh.getCellEditor().stopCellEditing()) return;
        }
        int dongHienThi = tblHeThongCauHinhThamSoCauHinh.getSelectedRow();
        if (dongHienThi < 0) {
            if (chaThanhVien.isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(chaThanhVien, "Vui lòng chọn một dòng cấu hình lương để lưu.",
                        "Thông Báo", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }
        int dongMoHinh = tblHeThongCauHinhThamSoCauHinh.convertRowIndexToModel(dongHienThi);
        if (dongMoHinh < 0 || dongMoHinh >= cacChinhSachThanhVien.size()) return;
        var nguonGoc = cacChinhSachThanhVien.get(dongMoHinh);
        try {
            var updated = new CauHinhThamSoLuongDTO(
                    nguonGoc.id(),
                    nguonGoc.idVaiTro(), nguonGoc.tenVaiTro(),
                    nguonGoc.idKhoa(), nguonGoc.tenKhoa(),
                    parseNumber(moHinhHienTai.getValueAt(dongMoHinh, 2)),
                    parseNumber(moHinhHienTai.getValueAt(dongMoHinh, 3)),
                    parseNumber(moHinhHienTai.getValueAt(dongMoHinh, 4)),
                    parseNumber(moHinhHienTai.getValueAt(dongMoHinh, 5)),
                    parseNumber(moHinhHienTai.getValueAt(dongMoHinh, 6)),
                    parseNumber(moHinhHienTai.getValueAt(dongMoHinh, 7)),
                    parseNumber(moHinhHienTai.getValueAt(dongMoHinh, 8))
                            .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP),
                    nguonGoc.dangHoatDong()
            );
            var nguoiThucHien = KhamBenhPhienNguCanh.current();
            var ketQua = boXuLyThanhVien.save(updated, nguoiThucHien);
            if (ketQua.isFailure()) {
                showState(LoadStatus.READY, "Không thể lưu: " + ketQua.getError().orElseThrow().thongDiep());
                if (!GraphicsEnvironment.isHeadless()) {
                    JOptionPane.showMessageDialog(chaThanhVien, ketQua.getError().orElseThrow().thongDiep(),
                            "Không thể lưu cấu hình lương", JOptionPane.WARNING_MESSAGE);
                }
                return;
            }
            if (!GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(chaThanhVien, "Đã lưu cấu hình tham số lương thành công!",
                        "Thành Công", JOptionPane.INFORMATION_MESSAGE);
            }
            loadHeThongCauHinhThamSoLuong();
        } catch (IllegalArgumentException ex) {
            showState(LoadStatus.READY, "Không thể lưu: " + ex.getMessage());
            if (!GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(chaThanhVien, ex.getMessage(),
                        "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
            }
        } catch (RuntimeException ex) {
            NHAT_KY.log(Level.WARNING, "Không lưu được cấu hình tham số lương", ex);
            daTaiThanhVien = false;
            tblHeThongCauHinhThamSoCauHinh.setEnabled(false);
            showState(LoadStatus.ERROR, "Không xác nhận được kết quả lưu cấu hình lương. Bấm Thử lại để tải dữ liệu mới nhất trước khi lưu tiếp.");
            if (!GraphicsEnvironment.isHeadless() && chaThanhVien.isShowing()) {
                JOptionPane.showMessageDialog(chaThanhVien, "Không thể lưu cấu hình lương. Kiểm tra kết nối CSDL và bấm Làm Mới để kiểm tra lại.",
                        "Lỗi Lưu Cấu Hình Lương", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Phân tích số
    private static BigDecimal parseNumber(Object raw) {
        String s = Objects.toString(raw, "").trim().replace(",", "").replace("%", "");
        if (s.isEmpty()) throw new IllegalArgumentException("Giá trị số không được để trống.");
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Giá trị số không hợp lệ: " + raw);
        }
    }
}
