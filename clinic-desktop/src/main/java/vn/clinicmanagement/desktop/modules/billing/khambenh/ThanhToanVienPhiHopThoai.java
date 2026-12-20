package vn.clinicmanagement.desktop.modules.billing.khambenh;

import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

/** Hộp thoại xem và điều chỉnh thanh toán viện phí cho lượt khám đang chọn. */
public final class ThanhToanVienPhiHopThoai extends JDialog {
    private final ThanhToanVienPhiBieuMau cmpThuNganThanhToanVienPhi = new ThanhToanVienPhiBieuMau(null);
    private final Supplier<ThanhToanKhamBenhDuLieu> nguonThanhVien;
    private SwingWorker<ThanhToanKhamBenhDuLieu, Void> tacVuNenThanhVien;

    public ThanhToanVienPhiHopThoai(Window owner, Supplier<ThanhToanKhamBenhDuLieu> source) {
        super(owner, "Thanh toán viện phí", ModalityType.MODELESS);
        this.nguonThanhVien = source;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(cmpThuNganThanhToanVienPhi);
        setMinimumSize(new Dimension(1024, 620));
        cmpThuNganThanhToanVienPhi.setRefreshAction(this::loadLaiThuNganThanhToanVienPhi);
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
        Rectangle gioiHan = config.getBounds();
        Insets le = Toolkit.getDefaultToolkit().getScreenInsets(config);
        int suDungDuocChieuRong = Math.max(1024, gioiHan.width - le.left - le.right);
        int suDungDuocChieuCao = Math.max(620, gioiHan.height - le.top - le.bottom);

        int dichChieuRong = Math.min(Math.max(1160, (int) Math.round(suDungDuocChieuRong * 0.88)), suDungDuocChieuRong - 40);
        int dichChieuCao = Math.min(Math.max(680, (int) Math.round(suDungDuocChieuCao * 0.86)), suDungDuocChieuCao - 40);
        setSize(dichChieuRong, dichChieuCao);
        setLocationRelativeTo(getOwner());
    }

    // Hiển thị hộp thoại và tự động tải dữ liệu ở luồng nền
    @Override
    public void setVisible(boolean visible) {
        if (visible) {
            if (tacVuNenThanhVien == null) {
                loadLaiThuNganThanhToanVienPhi();
            }
        }
        super.setVisible(visible);
    }

    // Tải lại dữ liệu thanh toán viện phí mới nhất lên giao diện
    private void loadLaiThuNganThanhToanVienPhi() {
        if (tacVuNenThanhVien != null && !tacVuNenThanhVien.isDone()) {
            return;
        }
        cmpThuNganThanhToanVienPhi.setLoading(true);
        tacVuNenThanhVien = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected ThanhToanKhamBenhDuLieu doInBackground() {
                return nguonThanhVien.get();
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (isCancelled()) {
                    return;
                }
                try {
                    cmpThuNganThanhToanVienPhi.bindData(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    cmpThuNganThanhToanVienPhi.showError("Đã dừng tải thanh toán.");
                } catch (ExecutionException ex) {
                    Throwable nguyenNhan = ex.getCause();
                    cmpThuNganThanhToanVienPhi.showError(nguyenNhan instanceof IllegalArgumentException || nguyenNhan instanceof IllegalStateException
                            ? nguyenNhan.getMessage()
                            : "Không thể tải dữ liệu thanh toán. Bấm Làm Mới để thử lại.");
                }
            }
        };
        tacVuNenThanhVien.execute();
    }

    // Hủy tác vụ nền và đóng hộp thoại
    @Override
    public void dispose() {
        if (tacVuNenThanhVien != null) {
            tacVuNenThanhVien.cancel(true);
        }
        super.dispose();
    }

    // Mở hộp thoại thanh toán viện phí cho lượt khám đang chọn
    public static void showForVisit(Component parent, AdminPatientItem patient) {
        if (patient == null || patient.maLuotKhamThanhVien <= 0) {
            JOptionPane.showMessageDialog(parent, "Chọn bệnh nhân và lượt khám để xem thanh toán.");
            return;
        }
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) {
            JOptionPane.showMessageDialog(parent, "Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }
        var hopThoai = new ThanhToanVienPhiHopThoai(
                SwingUtilities.getWindowAncestor(parent),
                () -> ThanhToanKhamBenhNguonDuLieu.load(patient, auth));
        hopThoai.getPaymentPanel().setPayerChangeHandler((invoiceId, lineId, targetPayer, svcPrice, insPrice, rate) ->
                ThanhToanKhamBenhNguonDuLieu.changePayer(invoiceId, lineId, targetPayer, svcPrice, insPrice, rate, auth));
        hopThoai.setVisible(true);
    }

    // Lấy khung giao diện thanh toán bên trong hộp thoại
    public ThanhToanVienPhiBieuMau getPaymentPanel() {
        return cmpThuNganThanhToanVienPhi;
    }
}
