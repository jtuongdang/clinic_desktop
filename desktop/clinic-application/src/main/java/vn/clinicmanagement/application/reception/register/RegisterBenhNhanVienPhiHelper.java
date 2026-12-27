package vn.clinicmanagement.application.reception.register;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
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
    static void createHoaDonDangKyKham(
            IHoaDonRepository invoiceRepository, IKiemToanWriteRepository audit,
            int visitId, int patientId, int facilityId, int serviceId,
            String serviceName, BigDecimal unitPrice, int createdBy,
            KiemToanTacNhanNguCanh auditActor, PhanQuyenNguCanh actor) {
        createHoaDonDangKyKham(invoiceRepository, audit, visitId, patientId, facilityId,
                serviceId, serviceName, unitPrice, BigDecimal.ZERO, false, 0,
                createdBy, auditActor, actor);
    }

    static void createHoaDonDangKyKham(
            IHoaDonRepository invoiceRepository, IKiemToanWriteRepository audit,
            int visitId, int patientId, int facilityId, int serviceId,
            String serviceName, BigDecimal unitPrice, BigDecimal catalogBhytPrice,
            boolean visitIsBhyt, int bhytCoverageRate, int createdBy,
            KiemToanTacNhanNguCanh auditActor, PhanQuyenNguCanh actor) {
        if (invoiceRepository.getHoaDonTheoLuotKham(visitId).isPresent()) {
            throw new IllegalStateException("Lượt khám đã có hóa đơn; từ chối tạo hóa đơn trùng.");
        }
        LocalDateTime hienTai = LocalDateTime.now();
        HoaDon hoaDon = new HoaDon();
        hoaDon.setSoHoaDon("DK" + hienTai.format(DateTimeFormatter.ofPattern("yyMMdd"))
                + String.format("%08d", visitId));
        hoaDon.setMaLuotKham(visitId);
        hoaDon.setMaBenhNhan(patientId);
        hoaDon.setMaCoSo(facilityId);
        hoaDon.setNgayLap(hienTai);
        hoaDon.setDaThanhToan(BigDecimal.ZERO);
        hoaDon.setSoTienTamUng(BigDecimal.ZERO);
        hoaDon.setSoTienGiamGia(BigDecimal.ZERO);
        hoaDon.setChietKhauPhanTram(BigDecimal.ZERO);
        hoaDon.setLyDoGiamGia("");
        hoaDon.setSoTienHoanTra(BigDecimal.ZERO);
        hoaDon.setGhiChu("Phí dịch vụ khám đã chốt lúc đăng ký; chưa ghi nhận thu tiền.");
        hoaDon.setCreatedBy(createdBy);

        ChiTietHoaDon chiTiet = new ChiTietHoaDon();
        chiTiet.setLoaiDoiTuong("DICH_VU_KHAM");
        chiTiet.setMaDoiTuong(serviceId);
        chiTiet.setMoTa(serviceName);
        chiTiet.setSoLuong(BigDecimal.ONE);
        chiTiet.setDonGia(unitPrice);
        if (visitIsBhyt && bhytCoverageRate > 0 && catalogBhytPrice != null && catalogBhytPrice.signum() > 0) {
            chiTiet.applyPayerRule("BHYT", unitPrice, catalogBhytPrice, bhytCoverageRate);
        } else {
            chiTiet.applyPayerRule("THU_PHI", unitPrice, BigDecimal.ZERO, 0);
        }
        hoaDon.addChiTiet(chiTiet);
        hoaDon.recalculateCharges();

        BigDecimal benhNhanCanTra = hoaDon.getSoTienBenhNhanChiTra();
        HoaDon daLuu = invoiceRepository.luu(hoaDon);
        if (daLuu == null || daLuu.getId() == null || daLuu.getId() <= 0) {
            throw new IllegalStateException("Không nhận được mã hóa đơn sau khi lưu.");
        }
        if (benhNhanCanTra != null && benhNhanCanTra.signum() > 0) {
            CongNoBenhNhan congNo = new CongNoBenhNhan();
            congNo.setMaHoaDon(daLuu.getId());
            congNo.setMaBenhNhan(patientId);
            congNo.setSoTienNo(benhNhanCanTra);
            congNo.setSoTienDaTra(BigDecimal.ZERO);
            congNo.setHanThanhToan(LocalDate.now().plusDays(30));
            congNo.setTrangThai(TrangThaiCongNo.DANG_NO);
            congNo.setCreatedBy(createdBy);
            invoiceRepository.saveCongNo(congNo);
        }
        audit.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(
                actor.idNhanVien(), actor.idVaiTro(), actor.maVaiTro(), actor.idCoSo(), actor.idKhoa(),
                KiemToanHanhDongMa.BILL_INVOICE_CREATED, KiemToanTaiNguyenLoai.INVOICE, daLuu.getId(),
                KiemToanKetQua.SUCCESS, null, Instant.now(), auditActor.idMayTram(), auditActor.maTuongQuan()));
    }
}
