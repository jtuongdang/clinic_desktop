package vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap;

import vn.clinicmanagement.application.inventory.handler.NhapNhaCungCapHandler;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.SupplierPayment;

import javax.swing.*;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap.ThanhPhanNhapNhaCungCap.*;

/** Khối quản lý phiếu chi thanh toán và công nợ nhà cung cấp nằm bên phải màn hình nhập kho. */
final class NhapNhaCungCapThanhToanKhung extends JPanel {
    private final IPhieuNhapNhaCungCapRepository dichVuThanhVien;
    private final PhanQuyenNguCanh xacThucThanhVien;
    private final Supplier<BigDecimal> hoaDonTongNhaCungCap;
    private final BooleanSupplier boKiemTraPhien;
    private final Runnable batTongHopDaDoi;
    private final Consumer<String> trangThaiBoTiepNhanThanhVien;
    private final Consumer<String> thongTinBoTiepNhan;

    private final List<SupplierPayment> cacThanhToan = new ArrayList<>();
    private final JTable tblNhaThuocNhapNhaCungCapToan;
    private final JLabel lblNhaThuocNhapNhaCungCapToanMa;
    private final JComboBox<Object> cmpNhaThuocNhapNhaCungCapToanLoaiHopChon;
    private final JTextField txtNhaThuocNhapNhaCungCapToanSoTien;
    private final JTextArea txaNhaThuocNhapNhaCungCapGhiChuVung;
    private final JButton btnNhaThuocNhapNhaCungCapThemToan;
    private final JButton btnNhaThuocNhapNhaCungCapLuuToan;
    private final JButton btnNhaThuocNhapNhaCungCapHuyToanChinhSua;
    private final JButton btnNhaThuocNhapNhaCungCapHuyToan;

    private String maDaLuuPhieuThu;
    private boolean thanhToanDangSua;

    NhapNhaCungCapThanhToanKhung(IPhieuNhapNhaCungCapRepository service,
                                 PhanQuyenNguCanh auth,
                                 Supplier<BigDecimal> billTotalSupplier,
                                 BooleanSupplier sessionChecker,
                                 Runnable onSummaryChanged,
                                 Consumer<String> statusConsumer,
                                 Consumer<String> infoConsumer) {
        super(new BorderLayout());
        this.dichVuThanhVien = service;
        this.xacThucThanhVien = auth;
        this.hoaDonTongNhaCungCap = billTotalSupplier;
        this.boKiemTraPhien = sessionChecker;
        this.batTongHopDaDoi = onSummaryChanged;
        this.trangThaiBoTiepNhanThanhVien = statusConsumer;
        this.thongTinBoTiepNhan = infoConsumer;

        setBackground(Color.WHITE);
        setMinimumSize(new Dimension(245, 200));

        tblNhaThuocNhapNhaCungCapToan = table(new String[]{"Mã Phiếu", "Ngày Thu", "Số Tiền"}, new int[]{97, 95, 100});
        MauPanel cmpNhaThuocNhapNhaCungCapDauVao = new MauPanel(213, 296);
        JLabel lblNhaThuocNhapNhaCungCapThanhToanHoaDon = label("Thanh Toán Hóa Đơn");
        lblNhaThuocNhapNhaCungCapThanhToanHoaDon.setHorizontalAlignment(SwingConstants.CENTER);
        lblNhaThuocNhapNhaCungCapThanhToanHoaDon.setBorder(new MatteBorder(1, 0, 1, 0, VIEN));
        cmpNhaThuocNhapNhaCungCapDauVao.place(lblNhaThuocNhapNhaCungCapThanhToanHoaDon, 0, 0, 296, 25);
        cmpNhaThuocNhapNhaCungCapDauVao.place(label("Số phiếu:"), 2, 28, 76, 21);
        lblNhaThuocNhapNhaCungCapToanMa = new JLabel("(Chưa lưu phiếu)");
        lblNhaThuocNhapNhaCungCapToanMa.setFont(CHU.deriveFont(Font.BOLD));
        lblNhaThuocNhapNhaCungCapToanMa.setForeground(new Color(0, 95, 175));
        cmpNhaThuocNhapNhaCungCapDauVao.place(lblNhaThuocNhapNhaCungCapToanMa, 79, 28, 213, 21);

        cmpNhaThuocNhapNhaCungCapToanLoaiHopChon = combo("Tiền mặt");
        cmpNhaThuocNhapNhaCungCapToanLoaiHopChon.addItem("Chuyển khoản");
        cmpNhaThuocNhapNhaCungCapToanLoaiHopChon.addItem("Công nợ");
        cmpNhaThuocNhapNhaCungCapDauVao.place(label("Loại phiếu:"), 2, 49, 77, 23);
        cmpNhaThuocNhapNhaCungCapDauVao.place(cmpNhaThuocNhapNhaCungCapToanLoaiHopChon, 79, 49, 213, 23);

        txtNhaThuocNhapNhaCungCapToanSoTien = number();
        txtNhaThuocNhapNhaCungCapToanSoTien.setEditable(false);
        cmpNhaThuocNhapNhaCungCapDauVao.place(label("Số tiền:"), 2, 73, 77, 23);
        cmpNhaThuocNhapNhaCungCapDauVao.place(txtNhaThuocNhapNhaCungCapToanSoTien, 79, 73, 213, 23);

        txaNhaThuocNhapNhaCungCapGhiChuVung = new JTextArea();
        txaNhaThuocNhapNhaCungCapGhiChuVung.setFont(CHU);
        txaNhaThuocNhapNhaCungCapGhiChuVung.setLineWrap(true);
        txaNhaThuocNhapNhaCungCapGhiChuVung.setWrapStyleWord(true);
        cmpNhaThuocNhapNhaCungCapDauVao.place(label("Ghi chú:"), 2, 112, 76, 42);
        cmpNhaThuocNhapNhaCungCapDauVao.place(new JScrollPane(txaNhaThuocNhapNhaCungCapGhiChuVung), 79, 98, 213, 85);

        JPanel pnlNhaThuocNhapNhaCungCapCongCu = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        pnlNhaThuocNhapNhaCungCapCongCu.setOpaque(false);
        btnNhaThuocNhapNhaCungCapThemToan = paymentButton("Thêm", "plus");
        btnNhaThuocNhapNhaCungCapLuuToan = paymentButton("Lưu", "save");
        btnNhaThuocNhapNhaCungCapHuyToanChinhSua = paymentButton("Hủy", "cancel");
        btnNhaThuocNhapNhaCungCapHuyToan = paymentButton("Hủy Phiếu", "cancel");
        btnNhaThuocNhapNhaCungCapLuuToan.setEnabled(false);
        btnNhaThuocNhapNhaCungCapHuyToanChinhSua.setEnabled(false);
        btnNhaThuocNhapNhaCungCapHuyToan.setEnabled(false);
        btnNhaThuocNhapNhaCungCapThemToan.addActionListener(e -> beginAddPayment());
        btnNhaThuocNhapNhaCungCapLuuToan.addActionListener(e -> saveNhaThuocThanhToanNhaCungCap());
        btnNhaThuocNhapNhaCungCapHuyToanChinhSua.addActionListener(e -> cancelNhaThuocThanhToanChinhSua());
        btnNhaThuocNhapNhaCungCapHuyToan.addActionListener(e -> voidSelectedPayment());
        pnlNhaThuocNhapNhaCungCapCongCu.add(btnNhaThuocNhapNhaCungCapThemToan);
        pnlNhaThuocNhapNhaCungCapCongCu.add(btnNhaThuocNhapNhaCungCapLuuToan);
        pnlNhaThuocNhapNhaCungCapCongCu.add(btnNhaThuocNhapNhaCungCapHuyToanChinhSua);
        pnlNhaThuocNhapNhaCungCapCongCu.add(btnNhaThuocNhapNhaCungCapHuyToan);
        cmpNhaThuocNhapNhaCungCapDauVao.place(pnlNhaThuocNhapNhaCungCapCongCu, 4, 191, 290, 22);
        add(cmpNhaThuocNhapNhaCungCapDauVao, BorderLayout.NORTH);

        tblNhaThuocNhapNhaCungCapToan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updatePaymentButtons();
        });
        add(scroll(tblNhaThuocNhapNhaCungCapToan, false), BorderLayout.CENTER);
    }

    // Lấy thanh toán bảng
    JTable getPaymentTable() {
        return tblNhaThuocNhapNhaCungCapToan;
    }

    // Lấy ghi chú nội dung chữ
    String getNoteText() {
        return txaNhaThuocNhapNhaCungCapGhiChuVung.getText().trim();
    }

    // Tính toán đã thu tổng
    BigDecimal computePaidTotal() {
        BigDecimal paid = BigDecimal.ZERO;
        for (SupplierPayment p : cacThanhToan) {
            if (p.isActive() && p.soTien() != null) paid = paid.add(p.soTien());
        }
        return paid;
    }

    // Xử lý sự kiện phiếu thu đã lưu
    void onReceiptSaved(String code) {
        this.maDaLuuPhieuThu = code;
        lblNhaThuocNhapNhaCungCapToanMa.setText(code);
        loadLaiNhaThuocThanhToanNhaCungCap();
        updatePaymentButtons();
    }

    // Xử lý begin thêm thanh toán
    private void beginAddPayment() {
        if (dichVuThanhVien == null || !vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(xacThucThanhVien, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM)) return;
        if (maDaLuuPhieuThu == null || maDaLuuPhieuThu.isBlank()) {
            thongTinBoTiepNhan.accept("Vui lòng bấm Lưu Tạm hoặc Nhập Kho trước khi tạo phiếu thanh toán.");
            return;
        }
        BigDecimal remaining = hoaDonTongNhaCungCap.get().subtract(computePaidTotal()).max(BigDecimal.ZERO);
        if (remaining.signum() <= 0) {
            thongTinBoTiepNhan.accept("Hóa đơn này đã thanh toán đủ.");
            return;
        }
        thanhToanDangSua = true;
        txtNhaThuocNhapNhaCungCapToanSoTien.setEditable(true);
        txtNhaThuocNhapNhaCungCapToanSoTien.setText(formatDecimal(remaining));
        txtNhaThuocNhapNhaCungCapToanSoTien.requestFocusInWindow();
        txtNhaThuocNhapNhaCungCapToanSoTien.selectAll();
        updatePaymentButtons();
    }

    // Hủy thanh toán sửa
    private void cancelNhaThuocThanhToanChinhSua() {
        thanhToanDangSua = false;
        txtNhaThuocNhapNhaCungCapToanSoTien.setEditable(false);
        txtNhaThuocNhapNhaCungCapToanSoTien.setText("0");
        txaNhaThuocNhapNhaCungCapGhiChuVung.setText("");
        updatePaymentButtons();
    }

    // Lưu thanh toán
    private void saveNhaThuocThanhToanNhaCungCap() {
        if (!thanhToanDangSua || dichVuThanhVien == null || maDaLuuPhieuThu == null) return;
        if (!boKiemTraPhien.getAsBoolean()) return;
        BigDecimal soTien;
        try {
            soTien = parseDecimal(txtNhaThuocNhapNhaCungCapToanSoTien.getText());
        } catch (NumberFormatException ex) {
            thongTinBoTiepNhan.accept("Số tiền thanh toán không hợp lệ.");
            return;
        }
        if (soTien.signum() <= 0) {
            thongTinBoTiepNhan.accept("Số tiền thanh toán phải lớn hơn 0.");
            return;
        }
        String loai = Objects.toString(cmpNhaThuocNhapNhaCungCapToanLoaiHopChon.getSelectedItem(), "Tiền mặt");
        String ghiChu = txaNhaThuocNhapNhaCungCapGhiChuVung.getText().trim();
        btnNhaThuocNhapNhaCungCapLuuToan.setEnabled(false);
        trangThaiBoTiepNhanThanhVien.accept("Đang lưu phiếu thanh toán...");
        new SwingWorker<KetQua<SupplierPayment>, Void>() {
            @Override protected KetQua<SupplierPayment> doInBackground() {
                return new NhapNhaCungCapHandler(dichVuThanhVien).addThanhToanNhaCungCap(maDaLuuPhieuThu, loai, soTien, ghiChu, xacThucThanhVien);
            }

            @Override protected void done() {
                if (!boKiemTraPhien.getAsBoolean()) return;
                try {
                    KetQua<SupplierPayment> res = get();
                    if (res.isFailure()) {
                        btnNhaThuocNhapNhaCungCapLuuToan.setEnabled(true);
                        String msg = res.getError().orElseThrow().thongDiep();
                        trangThaiBoTiepNhanThanhVien.accept(msg);
                        thongTinBoTiepNhan.accept(msg);
                    } else {
                        SupplierPayment created = res.valueOrThrow();
                        cancelNhaThuocThanhToanChinhSua();
                        trangThaiBoTiepNhanThanhVien.accept("Đã thanh toán: " + created.maThanhToan());
                        loadLaiNhaThuocThanhToanNhaCungCap();
                    }
                } catch (Exception ex) {
                    btnNhaThuocNhapNhaCungCapLuuToan.setEnabled(true);
                    trangThaiBoTiepNhanThanhVien.accept("Lỗi lưu thanh toán.");
                    thongTinBoTiepNhan.accept("Không thể lưu thanh toán: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Hủy bỏ đang chọn thanh toán
    private void voidSelectedPayment() {
        int dong = tblNhaThuocNhapNhaCungCapToan.getSelectedRow();
        if (dong < 0 || dong >= cacThanhToan.size() || dichVuThanhVien == null) return;
        if (!boKiemTraPhien.getAsBoolean()) return;
        SupplierPayment daChon = cacThanhToan.get(dong);
        if (!daChon.isActive()) {
            thongTinBoTiepNhan.accept("Phiếu thanh toán này đã bị hủy trước đó.");
            return;
        }
        if (!GraphicsEnvironment.isHeadless()) {
            int cauTraLoi = JOptionPane.showConfirmDialog(this,
                    "Hủy phiếu thanh toán " + daChon.maThanhToan() + " (" + TIEN_DINH_DANG.format(daChon.soTien()) + "đ)?",
                    "Xác nhận hủy phiếu", JOptionPane.YES_NO_OPTION);
            if (cauTraLoi != JOptionPane.YES_OPTION) return;
        }
        btnNhaThuocNhapNhaCungCapHuyToan.setEnabled(false);
        trangThaiBoTiepNhanThanhVien.accept("Đang hủy phiếu thanh toán...");
        new SwingWorker<KetQua<Void>, Void>() {
            @Override protected KetQua<Void> doInBackground() {
                return new NhapNhaCungCapHandler(dichVuThanhVien).cancelThanhToanNhaCungCap(daChon.id(), xacThucThanhVien);
            }

            @Override protected void done() {
                if (!boKiemTraPhien.getAsBoolean()) return;
                try {
                    KetQua<Void> res = get();
                    if (res.isFailure()) {
                        String msg = res.getError().orElseThrow().thongDiep();
                        trangThaiBoTiepNhanThanhVien.accept(msg);
                        thongTinBoTiepNhan.accept(msg);
                        updatePaymentButtons();
                    } else {
                        trangThaiBoTiepNhanThanhVien.accept("Đã hủy phiếu thanh toán: " + daChon.maThanhToan());
                        loadLaiNhaThuocThanhToanNhaCungCap();
                    }
                } catch (Exception ex) {
                    trangThaiBoTiepNhanThanhVien.accept("Lỗi hủy phiếu thanh toán.");
                    thongTinBoTiepNhan.accept("Không thể hủy phiếu thanh toán: " + ex.getMessage());
                    updatePaymentButtons();
                }
            }
        }.execute();
    }

    // Tải lại thanh toán
    private void loadLaiNhaThuocThanhToanNhaCungCap() {
        if (dichVuThanhVien == null || maDaLuuPhieuThu == null || maDaLuuPhieuThu.isBlank()) return;
        new SwingWorker<List<SupplierPayment>, Void>() {
            @Override protected List<SupplierPayment> doInBackground() {
                return new NhapNhaCungCapHandler(dichVuThanhVien).getDanhSachKhoanThanhToan(maDaLuuPhieuThu, xacThucThanhVien);
            }

            @Override protected void done() {
                if (!boKiemTraPhien.getAsBoolean()) return;
                try {
                    cacThanhToan.clear();
                    cacThanhToan.addAll(get());
                    redrawPaymentTable();
                    batTongHopDaDoi.run();
                    updatePaymentButtons();
                } catch (Exception ex) {
                    trangThaiBoTiepNhanThanhVien.accept("Không tải được dữ liệu thanh toán từ CSDL.");
                }
            }
        }.execute();
    }

    // Xử lý redraw thanh toán bảng
    private void redrawPaymentTable() {
        DefaultTableModel moHinh = (DefaultTableModel) tblNhaThuocNhapNhaCungCapToan.getModel();
        moHinh.setRowCount(0);
        DateTimeFormatter thanhToanNgayDinhDang = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (SupplierPayment p : cacThanhToan) {
            String ma = p.isActive() ? p.maThanhToan() : p.maThanhToan() + " (Hủy)";
            String ngay = p.thoiDiemThanhToan() != null ? thanhToanNgayDinhDang.format(p.thoiDiemThanhToan()) : "";
            String soTien2 = TIEN_DINH_DANG.format(p.soTien()) + "đ";
            moHinh.addRow(new Object[]{ma, ngay, soTien2});
        }
    }

    // Cập nhật thanh toán các nút bấm
    private void updatePaymentButtons() {
        boolean duocSuDung = dichVuThanhVien != null && vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(xacThucThanhVien, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM) && maDaLuuPhieuThu != null;
        btnNhaThuocNhapNhaCungCapThemToan.setEnabled(!thanhToanDangSua && dichVuThanhVien != null);
        btnNhaThuocNhapNhaCungCapLuuToan.setEnabled(thanhToanDangSua && duocSuDung);
        btnNhaThuocNhapNhaCungCapHuyToanChinhSua.setEnabled(thanhToanDangSua);
        int dong = tblNhaThuocNhapNhaCungCapToan.getSelectedRow();
        boolean hoatDongDaChon = dong >= 0 && dong < cacThanhToan.size() && cacThanhToan.get(dong).isActive();
        btnNhaThuocNhapNhaCungCapHuyToan.setEnabled(!thanhToanDangSua && duocSuDung && hoatDongDaChon);
    }
}
