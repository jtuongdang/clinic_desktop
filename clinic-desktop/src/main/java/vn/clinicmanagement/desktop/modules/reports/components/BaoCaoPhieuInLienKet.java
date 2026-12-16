package vn.clinicmanagement.desktop.modules.reports.components;

import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Phieu;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.TruyVan;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.modules.print.billing.YTeVienPhiPhieuHopThoai;
import vn.clinicmanagement.desktop.modules.print.examination.DonThuocPrintPreviewHopThoai;
import vn.clinicmanagement.desktop.modules.print.examination.LamSangYeuCauPrintPreviewHopThoai;
import vn.clinicmanagement.desktop.modules.print.examination.NgoaiTruYTeRecordPrintHopThoai;
import vn.clinicmanagement.desktop.modules.print.examination.TheoTiepLichHenPrintHopThoai;
import vn.clinicmanagement.infrastructure.persistence.billing.PhieuInVienPhiRepository;
import vn.clinicmanagement.infrastructure.persistence.reports.PhieuInLamSangRepository;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/** Nạp dữ liệu phiếu trên worker, dựng hộp thoại trên EDT. */
public final class BaoCaoPhieuInLienKet {
    private BaoCaoPhieuInLienKet() {}

    // Mở cho phiếu
    static void openForTicket(Window owner, Phieu ticket, TruyVan scope, BooleanSupplier stillCurrent) {
        if (GraphicsEnvironment.isHeadless() || owner == null || !stillCurrent.getAsBoolean()) return;
        DocDuLieuNen.load(() -> loadPreview(ticket, scope), preview -> {
            if (owner.isShowing() && stillCurrent.getAsBoolean()) {
                preview.apply(owner).setVisible(true);
            }
        }, error -> {
            if (owner.isShowing() && stillCurrent.getAsBoolean()) {
                JOptionPane.showMessageDialog(owner, "Không tải được phiếu. Kiểm tra dữ liệu và thử lại.",
                        "Không thể mở phiếu in", JOptionPane.WARNING_MESSAGE);
            }
        });
    }

    // Tải xem trước
    private static Function<Window, JDialog> loadPreview(Phieu ticket, TruyVan scope) {
        return switch (ticket.type()) {
            case HOA_DON -> {
                var data = PhieuInVienPhiRepository.load(ticket.visitId(), scope.facilityId(), scope.departmentId());
                if (data == null) throw new IllegalStateException("Không tìm thấy bảng kê viện phí.");
                yield owner -> new YTeVienPhiPhieuHopThoai(owner, data);
            }
            case DON_THUOC -> {
                var data = PhieuInLamSangRepository.loadPrescriptionData(ticket, scope);
                yield owner -> new DonThuocPrintPreviewHopThoai(owner, data);
            }
            case CHI_DINH -> {
                var data = PhieuInLamSangRepository.loadClinicalOrderData(ticket, scope);
                yield owner -> new LamSangYeuCauPrintPreviewHopThoai(owner, data);
            }
            case KHAM_BENH -> {
                var data = PhieuInLamSangRepository.loadMedicalRecordData(ticket, scope);
                yield owner -> new NgoaiTruYTeRecordPrintHopThoai(owner, data);
            }
            case LICH_HEN -> {
                var data = PhieuInLamSangRepository.loadAppointment(ticket, scope);
                yield owner -> new TheoTiepLichHenPrintHopThoai(owner, data.code(), data.name(), data.age(), data.gender(),
                        data.address(), data.appointmentTime(), data.instructions(), data.date(), data.doctor());
            }
            case PHIEU_THU, PHIEU_HOAN_TRA -> throw new IllegalArgumentException("Phiếu tài chính sử dụng luồng xem và in riêng.");
        };
    }
}
