package vn.clinicmanagement.application.examination.update;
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
import vn.clinicmanagement.domain.examination.valueobjects.BenhAnLamSang;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class UpdateEMRLamSangRecordHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<UpdateEMRLamSangRecordCommand, UpdateEMRLamSangRecordBienNhan> {
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public UpdateEMRLamSangRecordHandler(ILuotKhamRepository visitRepository,
                                         ITransactionBoundary transactions,
                                         IKiemToanWriteRepository audit) {
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<UpdateEMRLamSangRecordBienNhan> handle(UpdateEMRLamSangRecordCommand command) {
        if (command == null || command.idLuotKham() <= 0 || command.idBacSi() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin cập nhật bệnh án không hợp lệ.");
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
            if (!duocPhep(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA)
                    && luotKham.getMaBacSi() != null
                    && luotKham.getMaBacSi() != command.idBacSi()) {
                return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ phụ trách mới có quyền cập nhật bệnh án.");
            }

            if (luotKham.isEmrLocked()) {
                return KetQua.failure("EMR_ALREADY_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể chỉnh sửa.");
            }

            if (!luotKham.isActiveExamination() && luotKham.getTrangThai() != TrangThaiLuotKham.HOAN_THANH) {
                return KetQua.failure("INVALID_STATE", "Chỉ có thể cập nhật bệnh án khi đang khám.");
            }

            BenhAnLamSang hienTai = luotKham.getBenhAnLamSang();
            luotKham.updateBenhAnLamSang(new BenhAnLamSang(
                    hienTai.lyDoKham(),
                    command.quaTrinhBenhLy() != null ? command.quaTrinhBenhLy() : hienTai.quaTrinhBenhLy(),
                    command.tienSuBanThan() != null ? command.tienSuBanThan() : hienTai.tienSuBanThan(),
                    command.tienSuGiaDinh() != null ? command.tienSuGiaDinh() : hienTai.tienSuGiaDinh(),
                    command.khamToanThan() != null ? command.khamToanThan() : hienTai.khamToanThan(),
                    command.khamBoPhan() != null ? command.khamBoPhan() : hienTai.khamBoPhan(),
                    command.tomTatBenhAn() != null ? command.tomTatBenhAn() : hienTai.tomTatBenhAn(),
                    command.huongDieuTri() != null ? command.huongDieuTri() : hienTai.huongDieuTri(),
                    command.loiDanBacSi() != null ? command.loiDanBacSi() : hienTai.loiDanBacSi()));

            luotKhamKhoLuuTruThanhVien2.capNhat(luotKham);
            appendSuccessAudit(command.nguCanhTacNhanKiemToan(), nguCanh, command.idLuotKham());
            return KetQua.success(new UpdateEMRLamSangRecordBienNhan(
                    luotKham.getId(), luotKham.isEmrLocked(), LocalDateTime.now()));
        });
    }

    private KetQua<UpdateEMRLamSangRecordBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return KiemTraQuyen.deny(kiemToanThanhVien, context, actor,
                "AUTHORIZATION_DENIED", "Không được phép cập nhật bệnh án trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.EMR_UPDATED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}
