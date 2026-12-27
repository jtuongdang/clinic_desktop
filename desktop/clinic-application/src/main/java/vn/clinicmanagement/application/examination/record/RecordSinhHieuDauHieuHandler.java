package vn.clinicmanagement.application.examination.record;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.examination.SinhHieu;
import vn.clinicmanagement.domain.examination.valueobjects.ChiSoSinhHieu;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class RecordSinhHieuDauHieuHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<RecordSinhHieuDauHieuCommand, RecordSinhHieuDauHieuBienNhan> {
    private static final BigDecimal NHIET_DO_TOI_THIEU = new BigDecimal("30.0");
    private static final BigDecimal TOI_DA_NHIET_DO = new BigDecimal("45.0");
    private static final BigDecimal CAN_NANG_TOI_THIEU = new BigDecimal("0.5");
    private static final BigDecimal TOI_DA_TRONG_SO = new BigDecimal("500.0");
    private static final BigDecimal CHIEU_CAO_TOI_THIEU = new BigDecimal("20.0");
    private static final BigDecimal CHIEU_CAO_TOI_DA = new BigDecimal("300.0");
    private static final BigDecimal SPO2_TOI_THIEU = new BigDecimal("50.0");
    private static final BigDecimal SPO2_TOI_DA = new BigDecimal("100.0");
    private static final String SINH_HIEU_LOI_KIEM_TRA =
            "Chỉ số sinh hiệu không nằm trong giới hạn sinh lý hợp lệ.";

    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public RecordSinhHieuDauHieuHandler(ILuotKhamRepository visitRepository,
                                   ITransactionBoundary transactions,
                                   IKiemToanWriteRepository audit) {
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<RecordSinhHieuDauHieuBienNhan> handle(RecordSinhHieuDauHieuCommand command) {
        if (command == null || command.idLuotKham() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Mã lượt khám không hợp lệ.");
        }
        if (!hasValidPhysiologicalValues(command)) {
            return KetQua.failure("VALIDATION_ERROR", SINH_HIEU_LOI_KIEM_TRA);
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (!phamViDuLieu(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA).isPresent()) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.findTheoId(command.idLuotKham());
            if (ketQuaLuotKham.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham luotKham = ketQuaLuotKham.get();
            if (!isVisitInScope(nguCanh, luotKham, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA)) {
                return deny(nguCanh, command.nguCanhTacNhanKiemToan());
            }
            if (luotKham.isEmrLocked()) {
                return KetQua.failure("EMR_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể ghi thêm sinh hiệu.");
            }
            if (luotKham.getTrangThai() == TrangThaiLuotKham.DA_HUY) {
                return KetQua.failure("INVALID_STATE", "Lượt khám đã bị hủy.");
            }

            SinhHieu sinhHieuCacDauHieu = new SinhHieu();
            sinhHieuCacDauHieu.setMaLuotKham(luotKham.getId());
            sinhHieuCacDauHieu.setCreatedBy(nguCanh.idNhanVien());
            sinhHieuCacDauHieu.updateChiSoSinhHieu(new ChiSoSinhHieu(
                    command.mach(), command.nhietDo(), command.huyetApTamThu(), command.huyetApTamTruong(),
                    command.nhipTho(), command.canNang(), command.chieuCao(), null, command.spo2()));
            sinhHieuCacDauHieu.setLuotKham(luotKham);
            BigDecimal bmi = sinhHieuCacDauHieu.getBmi();

            if (luotKham.getSinhHieus() == null) {
                luotKham.setSinhHieus(new ArrayList<>());
            }
            luotKham.getSinhHieus().add(sinhHieuCacDauHieu);

            luotKhamKhoLuuTruThanhVien2.capNhat(luotKham);
            appendSuccessAudit(command.nguCanhTacNhanKiemToan(), nguCanh, luotKham.getId());
            return KetQua.success(new RecordSinhHieuDauHieuBienNhan(luotKham.getId(), bmi, LocalDateTime.now()));
        });
    }

    private static boolean hasValidPhysiologicalValues(RecordSinhHieuDauHieuCommand command) {
        return within(command.mach(), 20, 300)
                && within(command.huyetApTamThu(), 40, 300)
                && within(command.huyetApTamTruong(), 20, 200)
                && within(command.nhipTho(), 5, 100)
                && within(command.nhietDo(), NHIET_DO_TOI_THIEU, TOI_DA_NHIET_DO)
                && within(command.canNang(), CAN_NANG_TOI_THIEU, TOI_DA_TRONG_SO)
                && within(command.chieuCao(), CHIEU_CAO_TOI_THIEU, CHIEU_CAO_TOI_DA)
                && within(command.spo2(), SPO2_TOI_THIEU, SPO2_TOI_DA);
    }

    private static boolean within(Integer value, int minimum, int maximum) {
        return value == null || (value >= minimum && value <= maximum);
    }

    private static boolean within(BigDecimal value, BigDecimal minimum, BigDecimal maximum) {
        return value == null || (value.compareTo(minimum) >= 0 && value.compareTo(maximum) <= 0);
    }

    private KetQua<RecordSinhHieuDauHieuBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return KiemTraQuyen.deny(kiemToanThanhVien, context, actor,
                "AUTHORIZATION_DENIED", "Không được phép ghi sinh hiệu trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.EMR_UPDATED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}
