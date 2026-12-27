package vn.clinicmanagement.desktop.modules.reports.components;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Phieu;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.TruyVan;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc.DonThuocInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.BenhAnNgoaiTruInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuHenTaiKhamInHopThoai;
import vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.PhieuInVienPhiRepository;
import vn.clinicmanagement.infrastructure.persistence.baocao.PhieuInLamSangRepository;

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
            // Nếu vẫn đang hiển thị và vẫn là phiếu hiện tại, thông báo lỗi
            if (owner.isShowing() && stillCurrent.getAsBoolean()) {
                JOptionPane.showMessageDialog(owner, "Không tải được phiếu. Kiểm tra dữ liệu và thử lại.",
                        "Không thể mở phiếu in", JOptionPane.WARNING_MESSAGE);
            }
        });
    }

    // Tải xem trước
    private static Function<Window, JDialog> loadPreview(Phieu ticket, TruyVan scope) {
        return switch (ticket.loai()) {
            case HOA_DON -> {
                var duLieu = UngDungHandlerFactory.getPhieuInVienPhiHandler().getDuLieuInPhieuVienPhi(ticket.idLuotKham(), scope.idCoSo(), vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.coQuyenToanCoSo(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current(), "VIEN_PHI", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.IN) ? null : scope.idKhoa());
                if (duLieu == null) throw new IllegalStateException("Không tìm thấy bảng kê viện phí.");
                yield owner -> new BangKeChiPhiKhamChuaBenhInHopThoai(owner, duLieu);
            }
            case DON_THUOC -> {
                var duLieu = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getPhieuInLamSangHandler()).getDuLieuInDonThuoc(ticket, scope);
                yield owner -> new DonThuocInHopThoai(owner, duLieu);
            }
            case CHI_DINH -> {
                var duLieu = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getPhieuInLamSangHandler()).getDuLieuPhieuChiDinh(ticket, scope);
                yield owner -> new PhieuChiDinhCanLamSangInHopThoai(owner, duLieu);
            }
            case KHAM_BENH -> {
                var duLieu = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getPhieuInLamSangHandler()).getDuLieuInBenhAn(ticket, scope);
                yield owner -> new BenhAnNgoaiTruInHopThoai(owner, duLieu);
            }
            case LICH_HEN -> {
                var duLieu = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getPhieuInLamSangHandler()).getLichHenInPhieu(ticket, scope);
                yield owner -> new PhieuHenTaiKhamInHopThoai(owner, duLieu.code(), duLieu.name(), duLieu.age(), duLieu.gender(),
                        duLieu.address(), duLieu.appointmentTime(), duLieu.instructions(), duLieu.date(), duLieu.doctor());
            }
            case PHIEU_THU, PHIEU_HOAN_TRA -> throw new IllegalArgumentException("Phiếu tài chính sử dụng luồng xem và in riêng.");
        };
    }
}
