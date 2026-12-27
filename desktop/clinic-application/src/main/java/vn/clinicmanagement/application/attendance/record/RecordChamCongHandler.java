package vn.clinicmanagement.application.attendance.record;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.attendance.model.ChamCongLoai;
import vn.clinicmanagement.domain.attendance.repository.IChamCongRepository;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiChamCong;
import vn.clinicmanagement.domain.attendance.CaTruc;
import vn.clinicmanagement.domain.attendance.ChamCong;
import vn.clinicmanagement.domain.attendance.LichLamViec;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Xử lý lệnh ghi nhận Check-in và Check-out ca trực của nhân viên.
 */
public final class RecordChamCongHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<RecordChamCongCommand, RecordChamCongBienNhan> {

    private static final Set<String> CAC_VAI_TRO_DAC_QUYEN = Set.of("ADMIN", "HR_ADMIN", "MANAGER");

    private final IChamCongRepository khoLuuTruThanhVien;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;

    public RecordChamCongHandler(IChamCongRepository repository) {
        this(repository, null);
    }

    public RecordChamCongHandler(IChamCongRepository repository, IKiemToanWriteRepository auditWritePort) {
        this.khoLuuTruThanhVien = Objects.requireNonNull(repository, "repository");
        this.congGhiKiemToanThanhVien = auditWritePort;
    }

    @Override
    public KetQua<RecordChamCongBienNhan> handle(RecordChamCongCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh chấm công không được để trống.");
        }

        if (command.maLichLamViec() <= 0) {
            return KetQua.failure("INVALID_SCHEDULE", "Mã lịch làm việc không hợp lệ.");
        }

        // 1. Tìm thông tin lịch làm việc
        Optional<LichLamViec> lichLamViecTuyChon = khoLuuTruThanhVien.getLichLamViecTheoMa(command.maLichLamViec());
        if (lichLamViecTuyChon.isEmpty()) {
            return KetQua.failure("SCHEDULE_NOT_FOUND", "Không tìm thấy lịch làm việc: " + command.maLichLamViec());
        }
        LichLamViec lichLamViec = lichLamViecTuyChon.get();

        // 2. Kiểm tra phân quyền thực hiện
        PhanQuyenNguCanh auth = command.nguCanhPhanQuyen();
        if (!phienHopLe(auth)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Phiên làm việc không hợp lệ.");
        }
        if (auth != null) {
            boolean laBanThan = auth.idNhanVien() == lichLamViec.getMaNhanVien();
            boolean coDacQuyen = duocPhep(auth, "NHAN_SU", HanhDongQuyen.TAO);
            if (!laBanThan && !coDacQuyen) {
                return KetQua.failure("AUTHORIZATION_DENIED", "Không có quyền chấm công cho nhân viên này.");
            }
        }

        // 3. Tìm thông tin ca trực
        Optional<CaTruc> caTrucTuyChon = khoLuuTruThanhVien.getCaTrucTheoMa(lichLamViec.getMaCaTruc());
        if (caTrucTuyChon.isEmpty()) {
            return KetQua.failure("SHIFT_NOT_FOUND", "Không tìm thấy ca trực của lịch làm việc: " + lichLamViec.getMaCaTruc());
        }
        CaTruc caTruc = caTrucTuyChon.get();

        LocalDate ngayLamViec = lichLamViec.getNgayLamViec() != null ? lichLamViec.getNgayLamViec() : LocalDate.now();
        LocalDateTime caTrucBatDau = LocalDateTime.of(ngayLamViec, caTruc.getGioBatDau());
        LocalDateTime caTrucKetThuc;
        if (caTruc.getGioKetThuc().isBefore(caTruc.getGioBatDau())) {
            caTrucKetThuc = LocalDateTime.of(ngayLamViec.plusDays(1), caTruc.getGioKetThuc());
        } else {
            caTrucKetThuc = LocalDateTime.of(ngayLamViec, caTruc.getGioKetThuc());
        }

        // 4. Lấy hoặc khởi tạo bản ghi ChamCong
        ChamCong chamCong = khoLuuTruThanhVien.getBanGhiChamCongTheoLichLamViec(lichLamViec.getId())
                .orElseGet(() -> {
                    ChamCong cc = new ChamCong();
                    cc.setMaLichLamViec(lichLamViec.getId());
                    return cc;
                });

        ChamCongLoai loai = command.loai() != null ? command.loai() : determineType(command);

        if (loai == ChamCongLoai.CHECK_IN) {
            LocalDateTime thoiGianIn = command.gioVao() != null ? command.gioVao() : command.mocThoiGian();
            if (thoiGianIn == null) {
                return KetQua.failure("VALIDATION_ERROR", "Thời gian check-in không được để trống.");
            }
            chamCong.setThoiGianCheckIn(thoiGianIn);

            // Tính số giờ đi muộn nếu check-in sau giờ bắt đầu ca
            if (thoiGianIn.isAfter(caTrucBatDau)) {
                long soGiayMuon = Duration.between(caTrucBatDau, thoiGianIn).getSeconds();
                BigDecimal soGioDiMuon = BigDecimal.valueOf(soGiayMuon)
                        .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP);
                chamCong.setSoGioDiMuon(soGioDiMuon);
                chamCong.setTrangThai(TrangThaiChamCong.DI_MUON);
            } else {
                chamCong.setSoGioDiMuon(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                chamCong.setTrangThai(TrangThaiChamCong.DI_DUNG_GIO);
            }

        } else if (loai == ChamCongLoai.CHECK_OUT) {
            LocalDateTime thoiGianDauRa = command.gioRa() != null ? command.gioRa() : command.mocThoiGian();
            if (thoiGianDauRa == null) {
                return KetQua.failure("VALIDATION_ERROR", "Thời gian check-out không được để trống.");
            }
            if (chamCong.getThoiGianCheckIn() == null) {
                return KetQua.failure("CHECKIN_REQUIRED", "Chưa có thông tin check-in, không thể thực hiện check-out.");
            }
            if (thoiGianDauRa.isBefore(chamCong.getThoiGianCheckIn())) {
                return KetQua.failure("INVALID_TIME", "Thời gian check-out không thể trước thời gian check-in.");
            }
            chamCong.setThoiGianCheckOut(thoiGianDauRa);

            // Tính số giờ về sớm nếu check-out trước giờ kết thúc ca
            if (thoiGianDauRa.isBefore(caTrucKetThuc)) {
                long soGiaySom = Duration.between(thoiGianDauRa, caTrucKetThuc).getSeconds();
                BigDecimal soGioVeSom = BigDecimal.valueOf(soGiaySom)
                        .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP);
                chamCong.setSoGioVeSom(soGioVeSom);
            } else {
                chamCong.setSoGioVeSom(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }

            // Tính tổng số giờ làm việc thực tế
            long soGiayDaLam = Duration.between(chamCong.getThoiGianCheckIn(), thoiGianDauRa).getSeconds();
            BigDecimal soGioLamViec = BigDecimal.valueOf(soGiayDaLam)
                    .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP);
            chamCong.setSoGioLam(soGioLamViec);

            // Cập nhật trạng thái tổng hợp
            updateAttendanceStatus(chamCong);

        } else { // BOTH
            LocalDateTime thoiGianIn = command.gioVao();
            LocalDateTime thoiGianDauRa = command.gioRa();
            if (thoiGianIn == null || thoiGianDauRa == null) {
                return KetQua.failure("VALIDATION_ERROR", "Cả thời gian check-in và check-out phải được cung cấp.");
            }
            if (thoiGianDauRa.isBefore(thoiGianIn)) {
                return KetQua.failure("INVALID_TIME", "Thời gian check-out không thể trước thời gian check-in.");
            }
            chamCong.setThoiGianCheckIn(thoiGianIn);
            chamCong.setThoiGianCheckOut(thoiGianDauRa);

            // Đi muộn
            if (thoiGianIn.isAfter(caTrucBatDau)) {
                long soGiayMuon = Duration.between(caTrucBatDau, thoiGianIn).getSeconds();
                chamCong.setSoGioDiMuon(BigDecimal.valueOf(soGiayMuon)
                        .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP));
            } else {
                chamCong.setSoGioDiMuon(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }

            // Về sớm
            if (thoiGianDauRa.isBefore(caTrucKetThuc)) {
                long soGiaySom = Duration.between(thoiGianDauRa, caTrucKetThuc).getSeconds();
                chamCong.setSoGioVeSom(BigDecimal.valueOf(soGiaySom)
                        .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP));
            } else {
                chamCong.setSoGioVeSom(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }

            // Giờ làm việc
            long soGiayDaLam = Duration.between(thoiGianIn, thoiGianDauRa).getSeconds();
            chamCong.setSoGioLam(BigDecimal.valueOf(soGiayDaLam)
                    .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP));

            updateAttendanceStatus(chamCong);
        }

        ChamCong daLuu = khoLuuTruThanhVien.saveBanGhiChamCong(chamCong);
        if (congGhiKiemToanThanhVien != null && auth != null) {
            HeThongKiemToanNhapLieu banGhi = new HeThongKiemToanNhapLieu(
                    auth.idNhanVien() > 0 ? auth.idNhanVien() : 1,
                    auth.idVaiTro() > 0 ? auth.idVaiTro() : 1,
                    auth.maVaiTro() != null && !auth.maVaiTro().isBlank() ? auth.maVaiTro() : "USER",
                    auth.idCoSo() > 0 ? auth.idCoSo() : 1,
                    auth.idKhoa() > 0 ? auth.idKhoa() : 1,
                    KiemToanHanhDongMa.USER_UPDATED,
                    KiemToanTaiNguyenLoai.EMPLOYEE,
                    daLuu.getId(),
                    KiemToanKetQua.SUCCESS,
                    null,
                    java.time.Instant.now(),
                    "DESKTOP",
                    java.util.UUID.randomUUID());
            congGhiKiemToanThanhVien.recordDocLap(banGhi);
        }

        RecordChamCongBienNhan phieuThu = new RecordChamCongBienNhan(
                daLuu.getId() != null ? daLuu.getId() : 0,
                lichLamViec.getId(),
                daLuu.getThoiGianCheckIn(),
                daLuu.getThoiGianCheckOut(),
                daLuu.getSoGioLam() != null ? daLuu.getSoGioLam() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                daLuu.getSoGioDiMuon() != null ? daLuu.getSoGioDiMuon() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                daLuu.getSoGioVeSom() != null ? daLuu.getSoGioVeSom() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                daLuu.getTrangThai()
        );

        return KetQua.success(phieuThu);
    }

    private ChamCongLoai determineType(RecordChamCongCommand command) {
        if (command.gioVao() != null && command.gioRa() != null) {
            return ChamCongLoai.BOTH;
        }
        if (command.gioRa() != null) {
            return ChamCongLoai.CHECK_OUT;
        }
        return ChamCongLoai.CHECK_IN;
    }

    private void updateAttendanceStatus(ChamCong chamCong) {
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
}
