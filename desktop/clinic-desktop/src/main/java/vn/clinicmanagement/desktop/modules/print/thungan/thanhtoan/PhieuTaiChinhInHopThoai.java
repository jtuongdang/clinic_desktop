package vn.clinicmanagement.desktop.modules.print.thungan.thanhtoan;

import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.PhieuTaiChinhIn;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan;

import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Window;
import java.util.NoSuchElementException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Cửa sổ xem trước & in Phiếu Thu Tiền / Phiếu Hoàn Tiền.
 * Sử dụng chung KhungXemTruocInChuan (cùng thanh công cụ In, Máy in, Khổ giấy, Xuất PDF, Zoom
 * với Phiếu Thanh Toán Thuốc); phần giấy bên trong render từ PhieuTaiChinhTrangIn.
 */
public final class PhieuTaiChinhInHopThoai extends JDialog {
    private final PhieuTaiChinhIn xemTruocDuLieu;
    private final Supplier<PhieuTaiChinhIn> taiDeIn;
    private final BooleanSupplier vanHienTaiThanhVien;
    private final KhungXemTruocInChuan khungXemTruoc;
    private SwingWorker<?, ?> dangChoThanhVien2;

    public PhieuTaiChinhInHopThoai(Window owner, PhieuTaiChinhIn data,
                                   Supplier<PhieuTaiChinhIn> loadForPrint, BooleanSupplier stillCurrent) {
        super(owner, "In — " + data.phieu().loai().title() + " (" + data.phieu().ma() + ")", ModalityType.DOCUMENT_MODAL);
        this.xemTruocDuLieu = data;
        this.taiDeIn = loadForPrint;
        this.vanHienTaiThanhVien = stillCurrent;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        var trangIn = new PhieuTaiChinhTrangIn(data);
        String safeCode = data.phieu().ma().replaceAll("[^A-Za-z0-9_-]", "_");
        this.khungXemTruoc = new KhungXemTruocInChuan(
                trangIn,
                1,
                safeCode,
                safeCode + ".pdf",
                false,
                this::verifyBeforePrint);

        setContentPane(khungXemTruoc);
        setBounds(KhungXemTruocInChuan.usableBounds(owner));
        SwingUtilities.invokeLater(khungXemTruoc::refreshPreview);
    }

    private void verifyBeforePrint(Runnable onReady, Consumer<String> onStatus) {
        if (dangChoThanhVien2 != null) return;
        if (taiDeIn == null || vanHienTaiThanhVien == null) {
            onReady.run();
            return;
        }
        if (!isShowing() || !vanHienTaiThanhVien.getAsBoolean()) {
            onStatus.accept("Phiên làm việc đã thay đổi. Vui lòng mở lại phiếu.");
            return;
        }
        onStatus.accept("Đang kiểm tra quyền và xác nhận phiếu…");
        dangChoThanhVien2 = DocDuLieuNen.load(taiDeIn::get, data -> {
            dangChoThanhVien2 = null;
            if (!isShowing()) return;
            if (!vanHienTaiThanhVien.getAsBoolean()) {
                onStatus.accept("Phiên làm việc đã thay đổi. Vui lòng mở lại phiếu.");
            } else if (!xemTruocDuLieu.equals(data)) {
                onStatus.accept("Thông tin phiếu đã thay đổi. Vui lòng mở lại phiếu trước khi in.");
            } else {
                onReady.run();
            }
        }, error -> {
            dangChoThanhVien2 = null;
            if (isShowing()) {
                onStatus.accept(error instanceof SecurityException || error instanceof NoSuchElementException
                        ? error.getMessage() : "Không kiểm tra được phiếu. Kiểm tra kết nối và thử lại.");
            }
        });
    }

    @Override
    public void dispose() {
        if (dangChoThanhVien2 != null) dangChoThanhVien2.cancel(true);
        super.dispose();
    }
}
