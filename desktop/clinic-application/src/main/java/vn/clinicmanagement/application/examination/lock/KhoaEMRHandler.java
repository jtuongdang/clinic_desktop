package vn.clinicmanagement.application.examination.lock;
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
import vn.clinicmanagement.domain.common.exceptions.EMRDaKhoaNgoaiLe;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class KhoaEMRHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<KhoaEMRCommand, KhoaEMRBienNhan> {
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public KhoaEMRHandler(ILuotKhamRepository visitRepository,
                          ITransactionBoundary transactions,
                          IKiemToanWriteRepository audit) {
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<KhoaEMRBienNhan> handle(KhoaEMRCommand command) {
        if (command == null || command.idLuotKham() <= 0 || command.idBacSi() <= 0
                || command.chuKy() == null || command.chuKy().trim().isEmpty()) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin khóa bệnh án không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (!phamViDuLieu(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.KHOA_BENH_AN).isPresent()
                || !phamViDuLieu(nguCanh,"BENH_AN_DIEN_TU",HanhDongQuyen.KY).isPresent()
                || command.idBacSi()!=nguCanh.idNhanVien()) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.findTheoId(command.idLuotKham());
            if (ketQuaLuotKham.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham luotKham = ketQuaLuotKham.get();
            if (!isVisitInScope(nguCanh, luotKham, "BENH_AN_DIEN_TU", HanhDongQuyen.KHOA_BENH_AN)) {
                return deny(nguCanh, command.nguCanhTacNhanKiemToan());
            }
            if (luotKham.getTrangThai() != TrangThaiLuotKham.HOAN_THANH) {
                return KetQua.failure("INVALID_STATE", "Chỉ có thể khóa bệnh án khi lượt khám đã hoàn thành.");
            }

            try {
                luotKham.lockEmr(command.chuKy(), command.idBacSi());
            } catch (EMRDaKhoaNgoaiLe ex) {
                return KetQua.failure("EMR_ALREADY_LOCKED", "Hồ sơ bệnh án đã bị khóa trước đó.");
            } catch (IllegalStateException ex) {
                return KetQua.failure("INVALID_STATE", ex.getMessage());
            } catch (IllegalArgumentException ex) {
                return KetQua.failure("VALIDATION_ERROR", ex.getMessage());
            }

            luotKhamKhoLuuTruThanhVien2.capNhat(luotKham);
            appendSuccessAudit(command.nguCanhTacNhanKiemToan(), nguCanh, command.idLuotKham());
            return KetQua.success(new KhoaEMRBienNhan(
                    luotKham.getId(), luotKham.isEmrLocked(), luotKham.getEmrLockedAt(),
                    luotKham.getEmrLockedBy(), luotKham.getEmrSignature()));
        });
    }

    private KetQua<KhoaEMRBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return KiemTraQuyen.deny(kiemToanThanhVien, context, actor,
                "AUTHORIZATION_DENIED", "Không được phép khóa bệnh án trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.EMR_LOCKED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}
