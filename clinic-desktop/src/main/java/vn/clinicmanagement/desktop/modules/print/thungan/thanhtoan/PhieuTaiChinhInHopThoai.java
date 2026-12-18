package vn.clinicmanagement.desktop.modules.print.thungan.thanhtoan;

import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.PhieuTaiChinhIn;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Window;
import java.awt.print.PrinterJob;
import java.util.NoSuchElementException;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class PhieuTaiChinhInHopThoai extends JDialog {
    private final PhieuTaiChinhIn xemTruocDuLieu;
    private final Supplier<PhieuTaiChinhIn> taiDeIn;
    private final BooleanSupplier vanHienTaiThanhVien;
    private final JLabel lblInThuNganPhieuTaiChinhInTrangThaiVien2 = new JLabel(" ");
    private SwingWorker<?, ?> dangChoThanhVien2;

    public PhieuTaiChinhInHopThoai(Window owner, PhieuTaiChinhIn data,
                                  Supplier<PhieuTaiChinhIn> loadForPrint, BooleanSupplier stillCurrent) {
        super(owner, data.phieu().loai().title() + " — " + data.phieu().ma(), ModalityType.DOCUMENT_MODAL);
        this.xemTruocDuLieu = data;
        this.taiDeIn = loadForPrint;
        this.vanHienTaiThanhVien = stillCurrent;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var tuoiBenhNhan = new PhieuTaiChinhTrangIn(data);
        add(PhieuInKhungHoTro.createPreviewToolbar(data.phieu().ma(), "In phiếu", this::yeuCauInPhieuTaiChinh, this::dispose),
                BorderLayout.NORTH);
        add(PhieuInKhungHoTro.wrapPaperViewport(new JLabel(new ImageIcon(tuoiBenhNhan.preview(1.15)))), BorderLayout.CENTER);
        lblInThuNganPhieuTaiChinhInTrangThaiVien2.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        add(lblInThuNganPhieuTaiChinhInTrangThaiVien2, BorderLayout.SOUTH);
        setSize(590, 780);
        setLocationRelativeTo(owner);
    }

    // Xử lý request in
    private void yeuCauInPhieuTaiChinh() {
        if (dangChoThanhVien2 != null) return;
        verify("Đang kiểm tra quyền in…", data -> {
            PrinterJob congViec;
            try {
                congViec = PrinterJob.getPrinterJob();
                congViec.setJobName(data.phieu().ma());
                congViec.setPrintable(new PhieuTaiChinhTrangIn(data), PhieuTaiChinhTrangIn.pageFormat());
                if (!congViec.printDialog()) {
                    lblInThuNganPhieuTaiChinhInTrangThaiVien2.setText("Đã hủy in.");
                    return;
                }
            } catch (RuntimeException ex) {
                lblInThuNganPhieuTaiChinhInTrangThaiVien2.setText("Không mở được hộp thoại in. Kiểm tra máy in và thử lại.");
                return;
            }
            verify("Đang xác nhận phiếu trước khi gửi máy in…", confirmed -> {
                lblInThuNganPhieuTaiChinhInTrangThaiVien2.setText("Đang gửi phiếu đến máy in…");
                dangChoThanhVien2 = DocDuLieuNen.load(() -> {
                    congViec.print();
                    return null;
                }, ignored -> finished("Đã gửi phiếu đến máy in."), error -> finished("Không in được phiếu. Kiểm tra máy in và thử lại."));
            });
        });
    }

    // Xác minh
    private void verify(String progress, java.util.function.Consumer<PhieuTaiChinhIn> next) {
        if (!isShowing() || !vanHienTaiThanhVien.getAsBoolean()) {
            lblInThuNganPhieuTaiChinhInTrangThaiVien2.setText("Phiên làm việc đã thay đổi. Vui lòng mở lại phiếu.");
            return;
        }
        lblInThuNganPhieuTaiChinhInTrangThaiVien2.setText(progress);
        dangChoThanhVien2 = DocDuLieuNen.load(taiDeIn::get, data -> {
            dangChoThanhVien2 = null;
            if (!isShowing()) return;
            if (!vanHienTaiThanhVien.getAsBoolean()) {
                lblInThuNganPhieuTaiChinhInTrangThaiVien2.setText("Phiên làm việc đã thay đổi. Vui lòng mở lại phiếu.");
            } else if (!xemTruocDuLieu.equals(data)) {
                lblInThuNganPhieuTaiChinhInTrangThaiVien2.setText("Thông tin phiếu đã thay đổi. Vui lòng mở lại phiếu trước khi in.");
            } else {
                next.accept(data);
            }
        }, error -> finished(error instanceof SecurityException || error instanceof NoSuchElementException
                ? error.getMessage() : "Không kiểm tra được phiếu. Kiểm tra kết nối và thử lại."));
    }

    // Xử lý finished
    private void finished(String message) {
        dangChoThanhVien2 = null;
        if (isShowing()) lblInThuNganPhieuTaiChinhInTrangThaiVien2.setText(message);
    }

    @Override public void dispose() {
        if (dangChoThanhVien2 != null) dangChoThanhVien2.cancel(true);
        super.dispose();
    }
}
