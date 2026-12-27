package vn.clinicmanagement.application.billing.refund;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.common.support.XuLyLoiVaGiaoDich;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class RecordHoanTraHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<RecordHoanTraCommand, RecordHoanTraBienNhan> {


    private final IHoaDonRepository hoaDonKhoLuuTruThanhVien2;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    public RecordHoanTraHandler(IHoaDonRepository invoiceRepository, IKiemToanWriteRepository auditWritePort) {
        this(invoiceRepository, auditWritePort, XuLyLoiVaGiaoDich.directTransaction());
    }

    public RecordHoanTraHandler(
            IHoaDonRepository invoiceRepository,
            IKiemToanWriteRepository auditWritePort,
            ITransactionBoundary transactions
    ) {
        this.hoaDonKhoLuuTruThanhVien2 = Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
    }

    @Override
    public KetQua<RecordHoanTraBienNhan> handle(RecordHoanTraCommand command) {
        return quanLyGiaoDichThanhVien.inTransaction(() -> handleInTransaction(command));
    }

    private KetQua<RecordHoanTraBienNhan> handleInTransaction(RecordHoanTraCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh hoàn trả viện phí không được để trống.");
        }
        PhanQuyenNguCanh auth = command.nguCanhPhanQuyen();
        if (!phamViDuLieu(auth, "VIEN_PHI", HanhDongQuyen.HOAN_TIEN).isPresent()) {
            GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.BILL_REFUND_ISSUED, KiemToanTaiNguyenLoai.INVOICE, command.idHoaDon(),
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Tài khoản không có quyền chi hoàn tiền viện phí.");
        }
        if (command.idHoaDon() <= 0) {
            return KetQua.failure("INVALID_INVOICE", "Mã hóa đơn không hợp lệ.");
        }
        if (command.soTien() == null || command.soTien().compareTo(BigDecimal.ZERO) <= 0) {
            return KetQua.failure("INVALID_AMOUNT", "Số tiền hoàn trả phải lớn hơn 0.");
        }
        if (command.soTien().stripTrailingZeros().scale() > 2 || command.idYeuCau() == null) {
            return KetQua.failure("INVALID_AMOUNT", "Số tiền chỉ được có tối đa 2 chữ số thập phân và yêu cầu phải có mã giao dịch.");
        }

        Optional<HoaDon> hoaDonTuyChon = hoaDonKhoLuuTruThanhVien2.findTheoId(command.idHoaDon());
        if (hoaDonTuyChon.isEmpty()) {
            return KetQua.failure("INVOICE_NOT_FOUND", "Không tìm thấy hóa đơn mã: " + command.idHoaDon());
        }
        HoaDon hoaDon = hoaDonTuyChon.get();
        if (hoaDon.getMaCoSo() != auth.idCoSo()) {
            GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.BILL_REFUND_ISSUED, KiemToanTaiNguyenLoai.INVOICE, command.idHoaDon(),
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Hóa đơn không thuộc cơ sở đang làm việc.");
        }

        PhuongThucThanhToan phuongThuc = command.phuongThucThanhToan() != null ? command.phuongThucThanhToan() : PhuongThucThanhToan.TIEN_MAT;
        List<PhieuHoanTra> daGhiNhanCacPhieuHoanTra = hoaDonKhoLuuTruThanhVien2.getPhieuHoanTraTheoHoaDon(command.idHoaDon());
        var truocDo = daGhiNhanCacPhieuHoanTra.stream()
                .filter(item -> command.idYeuCau().equals(item.getRequestId()))
                .findFirst();
        if (truocDo.isPresent()) {
            PhieuHoanTra hoanTra = truocDo.get();
            if (hoanTra.getSoTien().compareTo(command.soTien()) != 0 || hoanTra.getPhuongThuc() != phuongThuc
                    || hoanTra.getNguoiHoan() != auth.idNhanVien()) {
                return KetQua.failure("REFUND_REQUEST_CONFLICT", "Mã giao dịch đã được sử dụng cho một phiếu hoàn trả khác.");
            }
            BigDecimal remaining = hoaDon.getRemainingAmount();
            BigDecimal dangCho = hoaDon.getPendingRefundAmount();
            return KetQua.success(new RecordHoanTraBienNhan(
                    hoanTra.getId() != null ? hoanTra.getId() : 0,
                    hoaDon.getId(),
                    hoanTra.getSoTien(),
                    hoaDon.getDaThanhToan(),
                    hoaDon.getSoTienHoanTra(),
                    dangCho,
                    remaining,
                    hoaDon.getTrangThai(),
                    remaining.signum() > 0 ? TrangThaiCongNo.DANG_NO : TrangThaiCongNo.DA_TAT_TOAN,
                    hoanTra.getNgayHoan()
            ));
        }

        if (hoaDon.getTrangThai() == TrangThaiHoaDon.DA_HUY) {
            return KetQua.failure("INVOICE_CANCELLED", "Hóa đơn đã bị hủy, không thể chi hoàn tiền.");
        }

        BigDecimal tongPhieuThu = hoaDonKhoLuuTruThanhVien2.getPhieuThuTheoHoaDon(command.idHoaDon()).stream()
                .map(PhieuThu::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tongHoanTra = daGhiNhanCacPhieuHoanTra.stream()
                .map(PhieuHoanTra::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (tongPhieuThu.subtract(tongHoanTra).compareTo(hoaDon.getDaThanhToan()) != 0) {
            return KetQua.failure("BILLING_BALANCE_MISMATCH", "Số đã thu chưa khớp lịch sử phiếu thu/hoàn trả. Vui lòng đối soát trước khi chi hoàn.");
        }

        BigDecimal dangChoTruoc = hoaDon.getPendingRefundAmount();
        if (dangChoTruoc.signum() <= 0) {
            return KetQua.failure("NO_REFUND_DUE", "Hóa đơn không có khoản tiền dư cần hoàn trả.");
        }
        if (command.soTien().compareTo(dangChoTruoc) > 0) {
            return KetQua.failure("EXCESS_REFUND",
                    String.format("Số tiền hoàn trả (%s) vượt quá số tiền cần hoàn (%s).",
                            command.soTien().toPlainString(), dangChoTruoc.toPlainString()));
        }

        String lyDo = command.lyDo() != null && !command.lyDo().isBlank()
                ? command.lyDo().trim()
                : "Hoàn tiền chênh lệch viện phí tại quầy thu ngân";
        PhieuHoanTra moiNhatHoanTra = hoaDon.recordRefund(command.soTien(), phuongThuc, auth.idNhanVien(), lyDo);

        hoaDon.markAsUpdated(auth.idNhanVien());
        hoaDonKhoLuuTruThanhVien2.luu(hoaDon);

        moiNhatHoanTra.setMaHoaDon(hoaDon.getId());
        moiNhatHoanTra.setRequestId(command.idYeuCau());
        moiNhatHoanTra.setCreatedBy(auth.idNhanVien());
        hoaDonKhoLuuTruThanhVien2.savePhieuHoanTra(moiNhatHoanTra);

        TrangThaiCongNo trangThaiCongNo = ClsVienPhiDongBo.synchronizeDebt(hoaDonKhoLuuTruThanhVien2, hoaDon, auth.idNhanVien(), null);
        GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                KiemToanHanhDongMa.BILL_REFUND_ISSUED, KiemToanTaiNguyenLoai.INVOICE, command.idHoaDon(),
                KiemToanKetQua.SUCCESS, null);

        int maHoanTra = moiNhatHoanTra.getId() != null ? moiNhatHoanTra.getId() : 0;
        return KetQua.success(new RecordHoanTraBienNhan(
                maHoanTra,
                hoaDon.getId(),
                command.soTien(),
                hoaDon.getDaThanhToan(),
                hoaDon.getSoTienHoanTra(),
                hoaDon.getPendingRefundAmount(),
                hoaDon.getRemainingAmount(),
                hoaDon.getTrangThai(),
                trangThaiCongNo,
                moiNhatHoanTra.getNgayHoan() != null ? moiNhatHoanTra.getNgayHoan() : LocalDateTime.now()
        ));
    }
}
