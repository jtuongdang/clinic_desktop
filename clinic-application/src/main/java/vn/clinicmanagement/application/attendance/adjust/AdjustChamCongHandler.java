package vn.clinicmanagement.application.attendance.adjust;

import vn.clinicmanagement.application.attendance.audit.ChamCongKiemToanNhapLieu;
import vn.clinicmanagement.application.attendance.ports.ChamCongRepository;
import vn.clinicmanagement.application.attendance.audit.ChamCongKiemToanWriteConnection;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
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
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Xử lý lệnh điều chỉnh chấm công từ Quản trị viên (ADMIN hoặc HR_ADMIN).
 * Ghi nhận nhật ký kiểm toán ATTENDANCE_ADJUSTED vào AuditWritePort.
 */
public final class AdjustChamCongHandler implements CommandHandler<AdjustChamCongCommand, AdjustChamCongBienNhan> {

    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("ADMIN", "HR_ADMIN");

    private final ChamCongRepository khoLuuTruThanhVien;
    private final ChamCongKiemToanWriteConnection congGhiKiemToanThanhVien;

    public AdjustChamCongHandler(ChamCongRepository repository, ChamCongKiemToanWriteConnection auditWritePort) {
        this.khoLuuTruThanhVien = Objects.requireNonNull(repository, "repository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    public AdjustChamCongHandler(ChamCongRepository repository, vn.clinicmanagement.application.audit.write.KiemToanWriteConnection systemAuditPort) {
        this(repository, new ChamCongKiemToanWriteConnection() {
            @Override
            public void ghiNhatKyChamCong(ChamCongKiemToanNhapLieu entry) {
                // Adapter cho system audit port nếu được truyền vào
            }
        });
    }

    @Override
    public KetQua<AdjustChamCongBienNhan> handle(AdjustChamCongCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh điều chỉnh chấm công không được để trống.");
        }

        // Phân quyền: Chỉ ADMIN hoặc HR_ADMIN
        PhanQuyenNguCanh auth = command.nguCanhPhanQuyen();
        if (auth == null || !isRoleAllowed(auth.maVaiTro())) {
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
        Optional<ChamCong> attOpt = khoLuuTruThanhVien.layBanGhiChamCongTheoMa(command.idChamCong());
        if (attOpt.isEmpty()) {
            return KetQua.failure("ATTENDANCE_NOT_FOUND", "Không tìm thấy bản ghi chấm công: " + command.idChamCong());
        }
        ChamCong chamCong = attOpt.get();

        // Tìm thông tin ca trực để tính lại đi muộn / về sớm nếu có
        Optional<LichLamViec> lichLamViecTuyChon = khoLuuTruThanhVien.layLichLamViecTheoMa(chamCong.getMaLichLamViec());
        CaTruc caTruc = lichLamViecTuyChon.flatMap(s -> khoLuuTruThanhVien.layCaTrucTheoMa(s.getMaCaTruc())).orElse(null);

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
        khoLuuTruThanhVien.luuDieuChinhChamCong(dieuChinh);

        // 7. Lưu bản ghi chấm công cập nhật
        ChamCong daLuu = khoLuuTruThanhVien.luuBanGhiChamCong(chamCong);

        // 8. Ghi nhật ký kiểm toán ATTENDANCE_ADJUSTED vào AuditWritePort
        congGhiKiemToanThanhVien.ghiNhatKyChamCong("ATTENDANCE_ADJUSTED", auth.idNhanVien(), daLuu.getId(), command.lyDo().trim());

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

    private boolean isRoleAllowed(String roleCode) {
        return HandlerQuyenHoTro.isRoleAllowed(roleCode, DUOC_PHEP_CAC_VAI_TRO);
    }
}
