package vn.clinicmanagement.desktop.modules.print.billing;

import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.PhieuTaiChinhIn;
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
    private final PhieuTaiChinhIn previewData;
    private final Supplier<PhieuTaiChinhIn> loadForPrint;
    private final BooleanSupplier stillCurrent;
    private final JLabel status = new JLabel(" ");
    private SwingWorker<?, ?> pending;

    public PhieuTaiChinhInHopThoai(Window owner, PhieuTaiChinhIn data,
                                  Supplier<PhieuTaiChinhIn> loadForPrint, BooleanSupplier stillCurrent) {
        super(owner, data.phieu().type().title() + " — " + data.phieu().code(), ModalityType.DOCUMENT_MODAL);
        this.previewData = data;
        this.loadForPrint = loadForPrint;
        this.stillCurrent = stillCurrent;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var page = new PhieuTaiChinhTrangIn(data);
        add(PhieuInKhungHoTro.createPreviewToolbar(data.phieu().code(), "In phiếu", this::requestPrint, this::dispose),
                BorderLayout.NORTH);
        add(PhieuInKhungHoTro.wrapPaperViewport(new JLabel(new ImageIcon(page.preview(1.15)))), BorderLayout.CENTER);
        status.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        add(status, BorderLayout.SOUTH);
        setSize(590, 780);
        setLocationRelativeTo(owner);
    }

    // Xử lý request in
    private void requestPrint() {
        if (pending != null) return;
        verify("Đang kiểm tra quyền in…", data -> {
            PrinterJob job;
            try {
                job = PrinterJob.getPrinterJob();
                job.setJobName(data.phieu().code());
                job.setPrintable(new PhieuTaiChinhTrangIn(data), PhieuTaiChinhTrangIn.pageFormat());
                if (!job.printDialog()) {
                    status.setText("Đã hủy in.");
                    return;
                }
            } catch (RuntimeException ex) {
                status.setText("Không mở được hộp thoại in. Kiểm tra máy in và thử lại.");
                return;
            }
            verify("Đang xác nhận phiếu trước khi gửi máy in…", confirmed -> {
                status.setText("Đang gửi phiếu đến máy in…");
                pending = DocDuLieuNen.load(() -> {
                    job.print();
                    return null;
                }, ignored -> finished("Đã gửi phiếu đến máy in."), error -> finished("Không in được phiếu. Kiểm tra máy in và thử lại."));
            });
        });
    }

    // Xác minh
    private void verify(String progress, java.util.function.Consumer<PhieuTaiChinhIn> next) {
        if (!isShowing() || !stillCurrent.getAsBoolean()) {
            status.setText("Phiên làm việc đã thay đổi. Vui lòng mở lại phiếu.");
            return;
        }
        status.setText(progress);
        pending = DocDuLieuNen.load(loadForPrint::get, data -> {
            pending = null;
            if (!isShowing()) return;
            if (!stillCurrent.getAsBoolean()) {
                status.setText("Phiên làm việc đã thay đổi. Vui lòng mở lại phiếu.");
            } else if (!previewData.equals(data)) {
                status.setText("Thông tin phiếu đã thay đổi. Vui lòng mở lại phiếu trước khi in.");
            } else {
                next.accept(data);
            }
        }, error -> finished(error instanceof SecurityException || error instanceof NoSuchElementException
                ? error.getMessage() : "Không kiểm tra được phiếu. Kiểm tra kết nối và thử lại."));
    }

    // Xử lý finished
    private void finished(String message) {
        pending = null;
        if (isShowing()) status.setText(message);
    }

    @Override public void dispose() {
        if (pending != null) pending.cancel(true);
        super.dispose();
    }
}
