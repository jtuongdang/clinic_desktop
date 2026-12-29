package vn.clinicmanagement.application.billing.record;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.common.support.XuLyLoiVaGiaoDich;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class RecordThanhToanHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<RecordThanhToanCommand, RecordThanhToanBienNhan> {


    private final IHoaDonRepository hoaDonKhoLuuTruThanhVien2;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    public RecordThanhToanHandler(IHoaDonRepository invoiceRepository, IKiemToanWriteRepository auditWritePort) {
        this(invoiceRepository, auditWritePort, XuLyLoiVaGiaoDich.directTransaction());
    }

    public RecordThanhToanHandler(IHoaDonRepository invoiceRepository, IKiemToanWriteRepository auditWritePort,
                                 ITransactionBoundary transactions) {
        this.hoaDonKhoLuuTruThanhVien2 = Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
    }

    @Override
    public KetQua<RecordThanhToanBienNhan> handle(RecordThanhToanCommand command) {
        return quanLyGiaoDichThanhVien.inTransaction(() -> handleInTransaction(command));
    }

    private KetQua<RecordThanhToanBienNhan> handleInTransaction(RecordThanhToanCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh thu tiền viện phí không được để trống.");
        }

        // 1. Phân quyền vai trò
        PhanQuyenNguCanh auth = command.nguCanhPhanQuyen();
        if (phamViDuLieu(auth, "VIEN_PHI", HanhDongQuyen.GHI_NHAN_THANH_TOAN).isEmpty()) {
            GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.BILL_PAYMENT_COLLECTED, KiemToanTaiNguyenLoai.INVOICE, command.idHoaDon(),
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Tài khoản không có quyền thu viện phí.");
        }
        return record(command, auth.idCoSo(), auth.idNhanVien(), null);
    }

    /** Ghi nhận giao dịch QR mô phỏng đã được API bệnh nhân xác thực. */
    public KetQua<RecordThanhToanBienNhan> recordPatientQr(int invoiceId, BigDecimal amount, int facilityId,
            int patientId, int systemCollectorId, UUID requestId, String note) {
        if (facilityId <= 0 || patientId <= 0 || systemCollectorId <= 0) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Không xác định được phạm vi thanh toán QR.");
        }
        var command = new RecordThanhToanCommand(invoiceId, amount, PhuongThucThanhToan.CHUYEN_KHOAN,
                null, note, null, null, requestId);
        return quanLyGiaoDichThanhVien.inTransaction(() -> record(command, facilityId, systemCollectorId, patientId));
    }

    private KetQua<RecordThanhToanBienNhan> record(RecordThanhToanCommand command, int facilityId,
            int collectorId, Integer patientId) {
        // 2. Kiểm tra dữ liệu đầu vào
        if (command.idHoaDon() <= 0) {
            return KetQua.failure("INVALID_INVOICE", "Mã hóa đơn không hợp lệ.");
        }
        if (command.soTien() == null || command.soTien().compareTo(BigDecimal.ZERO) <= 0) {
            return KetQua.failure("INVALID_AMOUNT", "Số tiền thanh toán phải lớn hơn 0.");
        }

        if (command.soTien().stripTrailingZeros().scale() > 2 || command.idYeuCau() == null) {
            return KetQua.failure("INVALID_AMOUNT", "Số tiền chỉ được có tối đa 2 chữ số thập phân và yêu cầu phải có mã giao dịch.");
        }

        // 3. Tìm hóa đơn
        Optional<HoaDon> hoaDonTuyChon = hoaDonKhoLuuTruThanhVien2.findTheoId(command.idHoaDon());
        if (hoaDonTuyChon.isEmpty()) {
            return KetQua.failure("INVOICE_NOT_FOUND", "Không tìm thấy hóa đơn mã: " + command.idHoaDon());
        }

        HoaDon hoaDon = hoaDonTuyChon.get();

        if (hoaDon.getMaCoSo() != facilityId || (patientId != null && hoaDon.getMaBenhNhan() != patientId)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Hóa đơn không thuộc cơ sở đang làm việc.");
        }
        PhuongThucThanhToan phuongThuc = command.phuongThucThanhToan() != null ? command.phuongThucThanhToan() : PhuongThucThanhToan.TIEN_MAT;
        var daGhiNhanCacPhieuThu = hoaDonKhoLuuTruThanhVien2.getPhieuThuTheoHoaDon(command.idHoaDon());
        var truocDo = daGhiNhanCacPhieuThu.stream()
                .filter(item -> command.idYeuCau().equals(item.getRequestId())).findFirst();
        if (truocDo.isPresent()) {
            PhieuThu phieuThu = truocDo.get();
            if (phieuThu.getSoTien().compareTo(command.soTien()) != 0 || phieuThu.getPhuongThuc() != phuongThuc
                    || phieuThu.getNguoiThu() != collectorId) {
                return KetQua.failure("PAYMENT_REQUEST_CONFLICT", "Mã giao dịch đã được sử dụng cho một khoản thu khác.");
            }
            BigDecimal remaining = hoaDon.getSoTienBenhNhanChiTra().subtract(hoaDon.getDaThanhToan()).max(BigDecimal.ZERO);
            return KetQua.success(new RecordThanhToanBienNhan(phieuThu.getId(), hoaDon.getId(), phieuThu.getSoTien(),
                    hoaDon.getDaThanhToan(), remaining, hoaDon.getTrangThai(),
                    remaining.signum() > 0 ? TrangThaiCongNo.DANG_NO : TrangThaiCongNo.DA_TAT_TOAN, phieuThu.getNgayThu()));
        }

        // 4. Kiểm tra trạng thái hóa đơn
        if (hoaDon.getTrangThai() == TrangThaiHoaDon.DA_HUY) {
            return KetQua.failure("INVOICE_CANCELLED", "Hóa đơn đã bị hủy, không thể thu tiền.");
        }
        if (hoaDon.getTrangThai() == TrangThaiHoaDon.DA_THANH_TOAN) {
            return KetQua.failure("ALREADY_PAID", "Hóa đơn đã được thanh toán toàn bộ trước đó.");
        }

        BigDecimal conLaiTruoc = hoaDon.getSoTienBenhNhanChiTra().subtract(hoaDon.getDaThanhToan());
        if (command.soTien().compareTo(conLaiTruoc) > 0) {
            return KetQua.failure("OVERPAYMENT",
                    String.format("Số tiền thanh toán (%s) vượt quá số tiền còn nợ (%s).",
                            command.soTien().toPlainString(), conLaiTruoc.toPlainString()));
        }

        BigDecimal tongPhieuThu = daGhiNhanCacPhieuThu.stream().map(PhieuThu::getSoTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tongHoanTra = hoaDonKhoLuuTruThanhVien2.getPhieuHoanTraTheoHoaDon(command.idHoaDon()).stream()
                .map(vn.clinicmanagement.domain.billing.PhieuHoanTra::getSoTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (tongPhieuThu.subtract(tongHoanTra).compareTo(hoaDon.getDaThanhToan()) != 0) {
            return KetQua.failure("BILLING_BALANCE_MISMATCH", "Số đã thu chưa khớp lịch sử phiếu thu. Vui lòng đối soát trước khi thu tiếp.");
        }
        String cacGhiChu = command.ghiChu() != null ? command.ghiChu() : "";

        // 5. Ghi nhận thanh toán vào domain aggregate
        hoaDon.recordPayment(command.soTien(), phuongThuc, collectorId, cacGhiChu);

        // Serialize all charge/payment writes through the invoice version before inserting cash records.
        hoaDon.markAsUpdated(collectorId);
        hoaDonKhoLuuTruThanhVien2.luu(hoaDon);
        List<PhieuThu> cacPhieuThu = hoaDon.getPhieuThus();
        PhieuThu moiNhatPhieuThu = cacPhieuThu.get(cacPhieuThu.size() - 1);
        moiNhatPhieuThu.setRequestId(command.idYeuCau());
        moiNhatPhieuThu.setCreatedBy(collectorId);
        hoaDonKhoLuuTruThanhVien2.savePhieuThu(moiNhatPhieuThu);

        BigDecimal conLaiSau = hoaDon.getSoTienBenhNhanChiTra().subtract(hoaDon.getDaThanhToan()).max(BigDecimal.ZERO);
        TrangThaiCongNo trangThaiCongNo = vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo.synchronizeDebt(
                hoaDonKhoLuuTruThanhVien2, hoaDon, collectorId, command.ngayDenHanNo());

        // 7. Ghi nhật ký kiểm toán
        GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                KiemToanHanhDongMa.BILL_PAYMENT_COLLECTED, KiemToanTaiNguyenLoai.INVOICE, command.idHoaDon(),
                KiemToanKetQua.SUCCESS, null);

        int maPhieuThu = moiNhatPhieuThu != null && moiNhatPhieuThu.getId() != null ? moiNhatPhieuThu.getId() : 0;
        RecordThanhToanBienNhan phieuThu = new RecordThanhToanBienNhan(
                maPhieuThu,
                command.idHoaDon(),
                command.soTien(),
                hoaDon.getDaThanhToan(),
                conLaiSau,
                hoaDon.getTrangThai(),
                trangThaiCongNo,
                moiNhatPhieuThu != null ? moiNhatPhieuThu.getNgayThu() : LocalDateTime.now()
        );

        return KetQua.success(phieuThu);
    }
}
