package vn.clinicmanagement.desktop.modules.reports.components;

import vn.clinicmanagement.infrastructure.persistence.reports.PhieuInLamSangRepository;

import vn.clinicmanagement.application.reports.PhieuBaoCaoReadCongKetNoi.Loai;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadCongKetNoi.Phieu;
import vn.clinicmanagement.desktop.modules.print.billing.*;
import vn.clinicmanagement.desktop.modules.print.examination.*;

import javax.swing.*;
import java.awt.*;

/**
 * Cầu nối mở đúng mẫu phiếu in xem trước từ một dòng dữ liệu trên màn hình Danh Sách Báo Cáo.
 */
public final class BaoCaoPhieuInLienKet {
    private BaoCaoPhieuInLienKet() {}

    /** Mở hộp thoại xem trước mẫu phiếu in phù hợp với loại phiếu đang chọn (chạy nền truy vấn CSDL). */
    public static void openForTicket(Window owner, Phieu ticket) {
        if (ticket == null || GraphicsEnvironment.isHeadless()) return;
        new SwingWorker<JDialog, Void>() {
            private String error;
            @Override
            protected JDialog doInBackground() {
                try {
                    return buildDialog(owner, ticket);
                } catch (Exception ex) {
                    error = ex.getMessage();
                    return null;
                }
            }

            @Override
            protected void done() {
                try {
                    JDialog dialog = get();
                    if (dialog != null) {
                        dialog.setVisible(true);
                    } else {
                        JOptionPane.showMessageDialog(owner,
                                error != null && !error.isBlank()
                                        ? error
                                        : "Không tải được mẫu phiếu in cho dòng đã chọn.",
                                "Không thể mở phiếu in",
                                JOptionPane.WARNING_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(owner,
                            "Không thể mở mẫu phiếu in: " + ex.getMessage(),
                            "Lỗi mở phiếu in",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static JDialog buildDialog(Window owner, Phieu ticket) {
        return switch (ticket.type()) {
            case HOA_DON, PHIEU_THU, PHIEU_HOAN_TRA -> {
                var slip = YTeVienPhiPhieuManHinh.loadFromDatabase(ticket.visitId());
                if (slip == null) {
                    throw new IllegalStateException("Chưa tìm thấy dữ liệu hóa đơn / viện phí cho lượt khám #" + ticket.visitId());
                }
                yield new YTeVienPhiPhieuHopThoai(owner, slip);
            }
            case DON_THUOC -> new DonThuocPrintPreviewHopThoai(owner, PhieuInLamSangRepository.loadPrescriptionData(ticket));
            case CHI_DINH -> new LamSangYeuCauPrintPreviewHopThoai(owner, PhieuInLamSangRepository.loadClinicalOrderData(ticket));
            case KHAM_BENH -> new NgoaiTruYTeRecordPrintHopThoai(owner, PhieuInLamSangRepository.loadMedicalRecordData(ticket));
            case LICH_HEN -> buildAppointmentDialog(owner, ticket);
        };
    }

    private static JDialog buildAppointmentDialog(Window owner, Phieu ticket) {
        var data = PhieuInLamSangRepository.loadAppointment(ticket);
        return new TheoTiepLichHenPrintHopThoai(owner, data.code(), data.name(), data.age(), data.gender(), data.address(),
                data.appointmentTime(), data.instructions(), data.date(), data.doctor());
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
}
