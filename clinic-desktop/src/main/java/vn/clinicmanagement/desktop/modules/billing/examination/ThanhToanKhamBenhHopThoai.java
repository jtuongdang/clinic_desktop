package vn.clinicmanagement.desktop.modules.billing.examination;

import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

/** Hộp thoại xem và điều chỉnh thanh toán viện phí cho lượt khám đang chọn. */
public final class ThanhToanKhamBenhHopThoai extends JDialog {
    private final ThanhToanKhamBenhDesktop panel = new ThanhToanKhamBenhDesktop(null);
    private final Supplier<ThanhToanKhamBenhDuLieu> source;
    private SwingWorker<ThanhToanKhamBenhDuLieu, Void> worker;

    public ThanhToanKhamBenhHopThoai(Window owner, Supplier<ThanhToanKhamBenhDuLieu> source) {
        super(owner, "JTuongTech - Thanh Toán Viện Phí", ModalityType.MODELESS);
        this.source = source;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(panel);
        setMinimumSize(new Dimension(1024, 620));
        panel.setRefreshAction(this::reload);
        fitToOwnerOrMonitor();
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closePayment");
        getRootPane().getActionMap().put("closePayment", new AbstractAction() {
            // Xử lý khi người dùng nhấn phím Esc để đóng hộp thoại
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
    }

    // Căn kích thước hộp thoại cân đối theo cửa sổ cha hoặc màn hình hiện tại
    private void fitToOwnerOrMonitor() {
        GraphicsConfiguration config = getOwner() != null
                ? getOwner().getGraphicsConfiguration()
                : getGraphicsConfiguration();
        if (config == null) {
            config = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice().getDefaultConfiguration();
        }
        Rectangle bounds = config.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(config);
        int usableW = Math.max(1024, bounds.width - insets.left - insets.right);
        int usableH = Math.max(620, bounds.height - insets.top - insets.bottom);

        int targetW = Math.min(Math.max(1160, (int) Math.round(usableW * 0.88)), usableW - 40);
        int targetH = Math.min(Math.max(680, (int) Math.round(usableH * 0.86)), usableH - 40);
        setSize(targetW, targetH);
        setLocationRelativeTo(getOwner());
    }

    // Hiển thị hộp thoại và tự động tải dữ liệu ở luồng nền
    @Override
    public void setVisible(boolean visible) {
        if (visible) {
            if (worker == null) {
                reload();
            }
        }
        super.setVisible(visible);
    }

    // Tải lại dữ liệu thanh toán viện phí mới nhất lên giao diện
    private void reload() {
        if (worker != null && !worker.isDone()) {
            return;
        }
        panel.setLoading(true);
        worker = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected ThanhToanKhamBenhDuLieu doInBackground() {
                return source.get();
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (isCancelled()) {
                    return;
                }
                try {
                    panel.bindData(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    panel.showError("Đã dừng tải thanh toán.");
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    panel.showError(cause instanceof IllegalArgumentException || cause instanceof IllegalStateException
                            ? cause.getMessage()
                            : "Không thể tải dữ liệu thanh toán. Bấm Làm Mới để thử lại.");
                }
            }
        };
        worker.execute();
    }

    // Hủy tác vụ nền và đóng hộp thoại
    @Override
    public void dispose() {
        if (worker != null) {
            worker.cancel(true);
        }
        super.dispose();
    }

    // Mở hộp thoại thanh toán viện phí cho lượt khám đang chọn
    public static void showForVisit(Component parent, AdminPatientItem patient) {
        if (patient == null || patient.visitId <= 0) {
            JOptionPane.showMessageDialog(parent, "Chọn bệnh nhân và lượt khám để xem thanh toán.");
            return;
        }
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) {
            JOptionPane.showMessageDialog(parent, "Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }
        var dialog = new ThanhToanKhamBenhHopThoai(
                SwingUtilities.getWindowAncestor(parent),
                () -> ThanhToanKhamBenhNguonDuLieu.load(patient, auth));
        dialog.getPaymentPanel().setPayerChangeHandler((invoiceId, lineId, targetPayer, svcPrice, insPrice, rate) ->
                ThanhToanKhamBenhNguonDuLieu.changePayer(invoiceId, lineId, targetPayer, svcPrice, insPrice, rate, auth));
        dialog.setVisible(true);
    }

    // Lấy khung giao diện thanh toán bên trong hộp thoại
    public ThanhToanKhamBenhDesktop getPaymentPanel() {
        return panel;
    }
}
