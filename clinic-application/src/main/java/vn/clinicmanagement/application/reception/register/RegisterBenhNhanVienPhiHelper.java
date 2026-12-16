package vn.clinicmanagement.application.reception.register;

import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Lập hóa đơn phí khám và ghi nhận công nợ ban đầu trong cùng giao dịch đăng ký tiếp đón.
 */
final class RegisterBenhNhanVienPhiHelper {
    private RegisterBenhNhanVienPhiHelper() {}

    /** Lập hóa đơn phí khám từ đúng bản chụp dịch vụ đã ghi cùng lượt khám; tự áp BHYT nếu lượt BHYT và dịch vụ có giá BHYT. */
    static void createRegistrationInvoice(
            IHoaDonRepository invoiceRepository, KiemToanWriteConnection audit,
            int visitId, int patientId, int facilityId, int serviceId,
            String serviceName, BigDecimal unitPrice, int createdBy,
            KiemToanTacNhanNguCanh auditActor, PhanQuyenNguCanh actor) {
        createRegistrationInvoice(invoiceRepository, audit, visitId, patientId, facilityId,
                serviceId, serviceName, unitPrice, BigDecimal.ZERO, false, 0,
                createdBy, auditActor, actor);
    }

    static void createRegistrationInvoice(
            IHoaDonRepository invoiceRepository, KiemToanWriteConnection audit,
            int visitId, int patientId, int facilityId, int serviceId,
            String serviceName, BigDecimal unitPrice, BigDecimal catalogBhytPrice,
            boolean visitIsBhyt, int bhytCoverageRate, int createdBy,
            KiemToanTacNhanNguCanh auditActor, PhanQuyenNguCanh actor) {
        if (invoiceRepository.getByLuotKham(visitId).isPresent()) {
            throw new IllegalStateException("Lượt khám đã có hóa đơn; từ chối tạo hóa đơn trùng.");
        }
        LocalDateTime now = LocalDateTime.now();
        HoaDon invoice = new HoaDon();
        invoice.setSoHoaDon("DK" + now.format(DateTimeFormatter.ofPattern("yyMMdd"))
                + String.format("%08d", visitId));
        invoice.setMaLuotKham(visitId);
        invoice.setMaBenhNhan(patientId);
        invoice.setMaCoSo(facilityId);
        invoice.setNgayLap(now);
        invoice.setDaThanhToan(BigDecimal.ZERO);
        invoice.setSoTienTamUng(BigDecimal.ZERO);
        invoice.setSoTienGiamGia(BigDecimal.ZERO);
        invoice.setChietKhauPhanTram(BigDecimal.ZERO);
        invoice.setLyDoGiamGia("");
        invoice.setSoTienHoanTra(BigDecimal.ZERO);
        invoice.setGhiChu("Phí dịch vụ khám đã chốt lúc đăng ký; chưa ghi nhận thu tiền.");
        invoice.setCreatedBy(createdBy);

        ChiTietHoaDon detail = new ChiTietHoaDon();
        detail.setLoaiDoiTuong("DICH_VU_KHAM");
        detail.setMaDoiTuong(serviceId);
        detail.setMoTa(serviceName);
        detail.setSoLuong(BigDecimal.ONE);
        detail.setDonGia(unitPrice);
        if (visitIsBhyt && bhytCoverageRate > 0 && catalogBhytPrice != null && catalogBhytPrice.signum() > 0) {
            detail.applyPayerRule("BHYT", unitPrice, catalogBhytPrice, bhytCoverageRate);
        } else {
            detail.applyPayerRule("THU_PHI", unitPrice, BigDecimal.ZERO, 0);
        }
        invoice.addChiTiet(detail);
        invoice.recalculateCharges();

        BigDecimal patientDue = invoice.getSoTienBenhNhanChiTra();
        HoaDon saved = invoiceRepository.save(invoice);
        if (saved == null || saved.getId() == null || saved.getId() <= 0) {
            throw new IllegalStateException("Không nhận được mã hóa đơn sau khi lưu.");
        }
        if (patientDue != null && patientDue.signum() > 0) {
            CongNoBenhNhan debt = new CongNoBenhNhan();
            debt.setMaHoaDon(saved.getId());
            debt.setMaBenhNhan(patientId);
            debt.setSoTienNo(patientDue);
            debt.setSoTienDaTra(BigDecimal.ZERO);
            debt.setHanThanhToan(LocalDate.now().plusDays(30));
            debt.setTrangThai(TrangThaiCongNo.DANG_NO);
            debt.setCreatedBy(createdBy);
            invoiceRepository.saveCongNo(debt);
        }
        audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(
                actor.employeeId(), actor.roleId(), actor.roleCode(), actor.facilityId(), actor.departmentId(),
                KiemToanHanhDongMa.BILL_INVOICE_CREATED, KiemToanTaiNguyenLoai.INVOICE, saved.getId(),
                KiemToanKetQua.SUCCESS, null, Instant.now(), auditActor.workstationId(), auditActor.correlationId()));
    }
}
