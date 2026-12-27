package vn.clinicmanagement.application.attendance.adjust;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.attendance.audit.ChamCongKiemToanNhapLieu;
import vn.clinicmanagement.domain.attendance.repository.IChamCongRepository;
import vn.clinicmanagement.application.attendance.interfaces.IChamCongKiemToanWriter;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiChamCong;
import vn.clinicmanagement.domain.common.enums.TrangThaiDieuChinhChamCong;
import vn.clinicmanagement.domain.attendance.CaTruc;
import vn.clinicmanagement.domain.attendance.ChamCong;
import vn.clinicmanagement.domain.attendance.DieuChinhChamCong;
import vn.clinicmanagement.domain.attendance.LichLamViec;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Xử lý lệnh điều chỉnh chấm công từ Quản trị viên (ADMIN hoặc HR_ADMIN).
 * Ghi nhận nhật ký kiểm toán ATTENDANCE_ADJUSTED vào AuditWritePort.
 */
public final class AdjustChamCongHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<AdjustChamCongCommand, AdjustChamCongBienNhan> {


    private final IChamCongRepository khoLuuTruThanhVien;
    private final IChamCongKiemToanWriter congGhiKiemToanThanhVien;

    public AdjustChamCongHandler(IChamCongRepository repository, IChamCongKiemToanWriter auditWritePort) {
        this.khoLuuTruThanhVien = Objects.requireNonNull(repository, "repository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    public AdjustChamCongHandler(IChamCongRepository repository, IKiemToanWriteRepository systemAuditPort) {
        this(repository, systemAuditWriter(systemAuditPort));
    }

    private static IChamCongKiemToanWriter systemAuditWriter(
            IKiemToanWriteRepository audit) {
        Objects.requireNonNull(audit, "systemAuditPort");
        return entry -> audit.recordDocLap(new vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu(
                entry.idNhanVienTacDong(), null, null, null, null,
                vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.ATTENDANCE_ADJUSTED,
                vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai.ATTENDANCE,
                entry.idChamCong(),
                vn.clinicmanagement.application.audit.model.KiemToanKetQua.SUCCESS,
                null, entry.mocThoiGian(), null, java.util.UUID.randomUUID()));
    }

    @Override
    public KetQua<AdjustChamCongBienNhan> handle(AdjustChamCongCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh điều chỉnh chấm công không được để trống.");
        }

        // Phân quyền: Chỉ ADMIN hoặc HR_ADMIN
        PhanQuyenNguCanh auth = command.nguCanhPhanQuyen();
        if (phamViDuLieu(auth, "NHAN_SU", HanhDongQuyen.QUAN_LY_CHAM_CONG).isEmpty()) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Chỉ ADMIN hoặc HR_ADMIN mới có quyền điều chỉnh chấm công.");
        }

        // Kiểm tra tính hợp lệ dữ liệu
        if (command.idChamCong() <= 0) {
            return KetQua.failure("INVALID_ATTENDANCE", "Mã chấm công không hợp lệ.");
        }
        if (command.lyDo() == null || command.lyDo().trim().isEmpty()) {
            return KetQua.failure("VALIDATION_ERROR", "Lý do điều chỉnh không được để trống.");
        }

        // Tìm bản ghi chấm công
        Optional<ChamCong> attOpt = khoLuuTruThanhVien.getBanGhiChamCongTheoMa(command.idChamCong());
        if (attOpt.isEmpty()) {
            return KetQua.failure("ATTENDANCE_NOT_FOUND", "Không tìm thấy bản ghi chấm công: " + command.idChamCong());
        }
        ChamCong chamCong = attOpt.get();

        // Tìm thông tin ca trực để tính lại đi muộn / về sớm nếu có
        Optional<LichLamViec> lichLamViecTuyChon = khoLuuTruThanhVien.getLichLamViecTheoMa(chamCong.getMaLichLamViec());
        if (lichLamViecTuyChon.filter(lich -> !lich.isDeleted() && lich.getMaCoSo() == auth.idCoSo()).isEmpty()) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Bản ghi chấm công ngoài phạm vi cơ sở.");
        }
        CaTruc caTruc = lichLamViecTuyChon.flatMap(s -> khoLuuTruThanhVien.getCaTrucTheoMa(s.getMaCaTruc())).orElse(null);

        LocalDateTime caTrucBatDau = null;
        LocalDateTime caTrucKetThuc = null;
        if (lichLamViecTuyChon.isPresent() && caTruc != null) {
            LocalDate ngayLamViec = lichLamViecTuyChon.get().getNgayLamViec() != null ? lichLamViecTuyChon.get().getNgayLamViec() : LocalDate.now();
            caTrucBatDau = LocalDateTime.of(ngayLamViec, caTruc.getGioBatDau());
            if (caTruc.getGioKetThuc().isBefore(caTruc.getGioBatDau())) {
                caTrucKetThuc = LocalDateTime.of(ngayLamViec.plusDays(1), caTruc.getGioKetThuc());
            } else {
                caTrucKetThuc = LocalDateTime.of(ngayLamViec, caTruc.getGioKetThuc());
            }
        }

        // 5. Cập nhật các trường được chỉ định
        if (command.gioVaoMoi() != null) {
            chamCong.setThoiGianCheckIn(command.gioVaoMoi());
        }
        if (command.gioRaMoi() != null) {
            chamCong.setThoiGianCheckOut(command.gioRaMoi());
        }

        if (chamCong.getThoiGianCheckIn() != null && chamCong.getThoiGianCheckOut() != null) {
            if (chamCong.getThoiGianCheckOut().isBefore(chamCong.getThoiGianCheckIn())) {
                return KetQua.failure("INVALID_TIME", "Thời gian check-out không thể trước thời gian check-in.");
            }
        }

        // Cập nhật số giờ làm việc
        if (command.soGioLamDaDieuChinh() != null) {
            chamCong.setSoGioLam(command.soGioLamDaDieuChinh().setScale(2, RoundingMode.HALF_UP));
        } else if (chamCong.getThoiGianCheckIn() != null && chamCong.getThoiGianCheckOut() != null) {
            long soGiayDaLam = Duration.between(chamCong.getThoiGianCheckIn(), chamCong.getThoiGianCheckOut()).getSeconds();
            chamCong.setSoGioLam(BigDecimal.valueOf(soGiayDaLam).divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP));
        }

        // Tính lại số giờ đi muộn nếu có mốc ca bắt đầu
        if (caTrucBatDau != null && chamCong.getThoiGianCheckIn() != null) {
            if (chamCong.getThoiGianCheckIn().isAfter(caTrucBatDau)) {
                long soGiayMuon = Duration.between(caTrucBatDau, chamCong.getThoiGianCheckIn()).getSeconds();
                chamCong.setSoGioDiMuon(BigDecimal.valueOf(soGiayMuon).divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP));
            } else {
                chamCong.setSoGioDiMuon(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
        }

        // Tính lại số giờ về sớm nếu có mốc ca kết thúc
        if (caTrucKetThuc != null && chamCong.getThoiGianCheckOut() != null) {
            if (chamCong.getThoiGianCheckOut().isBefore(caTrucKetThuc)) {
                long soGiaySom = Duration.between(chamCong.getThoiGianCheckOut(), caTrucKetThuc).getSeconds();
                chamCong.setSoGioVeSom(BigDecimal.valueOf(soGiaySom).divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP));
            } else {
                chamCong.setSoGioVeSom(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
        }

        // Cập nhật lại trạng thái chấm công
        if (chamCong.getThoiGianCheckIn() != null && chamCong.getThoiGianCheckOut() != null) {
            boolean laMuon = chamCong.getSoGioDiMuon() != null && chamCong.getSoGioDiMuon().compareTo(BigDecimal.ZERO) > 0;
            boolean laSom = chamCong.getSoGioVeSom() != null && chamCong.getSoGioVeSom().compareTo(BigDecimal.ZERO) > 0;

            if (laMuon && laSom) {
                chamCong.setTrangThai(TrangThaiChamCong.DI_MUON_VE_SOM);
            } else if (laMuon) {
                chamCong.setTrangThai(TrangThaiChamCong.DI_MUON);
            } else if (laSom) {
                chamCong.setTrangThai(TrangThaiChamCong.VE_SOM);
            } else {
                chamCong.setTrangThai(TrangThaiChamCong.DI_DUNG_GIO);
            }
        }

        // 6. Lưu bản ghi phiếu điều chỉnh
        DieuChinhChamCong dieuChinh = new DieuChinhChamCong();
        dieuChinh.setMaChamCong(chamCong.getId());
        dieuChinh.setGioCheckInDeXuat(command.gioVaoMoi());
        dieuChinh.setGioCheckOutDeXuat(command.gioRaMoi());
        dieuChinh.setLyDo(command.lyDo().trim());
        dieuChinh.setTrangThai(TrangThaiDieuChinhChamCong.DA_DUYET);
        khoLuuTruThanhVien.saveDieuChinhChamCong(dieuChinh);

        // 7. Lưu bản ghi chấm công cập nhật
        ChamCong daLuu = khoLuuTruThanhVien.saveBanGhiChamCong(chamCong);

        // 8. Ghi nhật ký kiểm toán ATTENDANCE_ADJUSTED vào AuditWritePort
        congGhiKiemToanThanhVien.recordNhatKyChamCong("ATTENDANCE_ADJUSTED", auth.idNhanVien(), daLuu.getId(), command.lyDo().trim());

        AdjustChamCongBienNhan phieuThu = new AdjustChamCongBienNhan(
                daLuu.getId(),
                daLuu.getMaLichLamViec(),
                daLuu.getThoiGianCheckIn(),
                daLuu.getThoiGianCheckOut(),
                daLuu.getSoGioLam() != null ? daLuu.getSoGioLam() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                daLuu.getSoGioDiMuon() != null ? daLuu.getSoGioDiMuon() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                daLuu.getSoGioVeSom() != null ? daLuu.getSoGioVeSom() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                daLuu.getTrangThai(),
                command.lyDo().trim(),
                LocalDateTime.now()
        );

        return KetQua.success(phieuThu);
    }

}
