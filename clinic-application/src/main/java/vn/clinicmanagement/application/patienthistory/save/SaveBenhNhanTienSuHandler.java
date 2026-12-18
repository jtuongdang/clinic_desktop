package vn.clinicmanagement.application.patienthistory.save;

import vn.clinicmanagement.application.patienthistory.BenhNhanTienSuBienNhan;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.ITienSuBenhRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Luồng tạo/cập nhật có ghi kiểm toán, giới hạn đúng phạm vi phiên và các nhóm tiền sử bệnh đã được phê duyệt.
 */
public final class SaveBenhNhanTienSuHandler implements CommandHandler<SaveBenhNhanTienSuCommand, BenhNhanTienSuBienNhan> {
    private static final String THONG_BAO_LOI = "Không thể lưu tiền sử bệnh lúc này.";
    private final ITienSuBenhRepository cacLichSuThanhVien;
    private final IBenhNhanRepository cacBenhNhanThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final TransactionBoundary quanLyGiaoDichThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public SaveBenhNhanTienSuHandler(ITienSuBenhRepository histories, IBenhNhanRepository patients,
                                     PhanQuyenDichVu authorization, TransactionBoundary transactions,
                                     KiemToanWriteConnection audit) {
        this.cacLichSuThanhVien = histories;
        this.cacBenhNhanThanhVien = patients;
        this.phanQuyenThanhVien = authorization;
        this.quanLyGiaoDichThanhVien = transactions;
        this.kiemToanThanhVien = audit;
    }

    @Override
    public KetQua<BenhNhanTienSuBienNhan> handle(SaveBenhNhanTienSuCommand command) {
        KetQua<BenhNhanTienSuBienNhan> khongHopLe = validatePayload(command);
        if (khongHopLe != null) return khongHopLe;
        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        KiemToanTacNhanNguCanh nguoiThucHien = command.nguCanhTacNhanKiemToan();
        if (cacLichSuThanhVien == null || cacBenhNhanThanhVien == null || phanQuyenThanhVien == null || quanLyGiaoDichThanhVien == null || kiemToanThanhVien == null
                || !isClinicalRole(nguCanh) || !sameActor(nguCanh, nguoiThucHien)) return denied();
        try {
            PhanQuyenQuyetDinh quyetDinh = phanQuyenThanhVien.evaluate(new PhanQuyenYeuCau(
                    nguCanh, "PATIENT", HanhDongQuyen.XEM, nguCanh.idCoSo(), nguCanh.idKhoa()));
            if (quyetDinh == null || !quyetDinh.duocPhep()) return denied();
        } catch (RuntimeException ignored) {
            return denied();
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try {
                Optional<BenhNhan> benhNhan = cacBenhNhanThanhVien.getByIdInScope(
                        command.idBenhNhan(), nguCanh.idCoSo(), nguCanh.idKhoa());
                if (benhNhan == null || benhNhan.isEmpty() || benhNhan.get().isDeleted()
                        || benhNhan.get().getId() == null || benhNhan.get().getId() != command.idBenhNhan()) return denied();
                TienSuBenh lichSu;
                boolean tao = command.idTienSu() == null;
                if (tao) {
                    lichSu = new TienSuBenh();
                    lichSu.setMaBenhNhan(command.idBenhNhan());
                    lichSu.setCreatedBy(nguCanh.idNhanVien());
                    lichSu.setOwnershipScope(nguCanh.idCoSo(), nguCanh.idKhoa());
                } else {
                    Optional<TienSuBenh> existing = cacLichSuThanhVien.getActiveByIdPatientAndScope(
                            command.idTienSu(), command.idBenhNhan(), nguCanh.idCoSo(), nguCanh.idKhoa());
                    if (existing == null || existing.isEmpty()) return denied();
                    lichSu = existing.get();
                    if (!Objects.equals(lichSu.getId(), command.idTienSu())
                            || lichSu.getMaBenhNhan() != command.idBenhNhan() || lichSu.isDeleted()
                            || !lichSu.hasExactOwnershipScope(nguCanh.idCoSo(), nguCanh.idKhoa())
                            || lichSu.getVersion() == null || !lichSu.getVersion().equals(command.phienBanDuKien())) {
                        return denied();
                    }
                    lichSu.setUpdatedBy(nguCanh.idNhanVien());
                }
                lichSu.setLoaiTienSu(command.phanLoai());
                lichSu.setMoTa(command.moTa().trim());
                if (tao) cacLichSuThanhVien.add(lichSu);
                else if (!cacLichSuThanhVien.update(lichSu, command.phienBanDuKien())) {
                    return KetQua.failure("PATIENT_HISTORY_CONFLICT", "Tiền sử đã thay đổi hoặc không còn khả dụng.");
                }
                HandlerKiemToanHoTro.appendSuccess(kiemToanThanhVien, nguoiThucHien,
                        KiemToanHanhDongMa.PATIENT_UPDATED, KiemToanTaiNguyenLoai.PATIENT, command.idBenhNhan());
                return KetQua.success(new BenhNhanTienSuBienNhan(command.idBenhNhan(), lichSu.getId(),
                        lichSu.getVersion() == null ? 0L : lichSu.getVersion()));
            } catch (RuntimeException exception) {
                UngDungThatBaiChanDoanLoi.logUnexpectedFailure("PATIENT_HISTORY_WRITE",
                        "PATIENT_HISTORY_FAILED", nguoiThucHien.maTuongQuan().toString(), exception);
                return KetQua.failure("PATIENT_HISTORY_FAILED", THONG_BAO_LOI);
            }
        });
    }

    private static KetQua<BenhNhanTienSuBienNhan> validatePayload(SaveBenhNhanTienSuCommand command) {
        if (command == null || command.idBenhNhan() <= 0
                || (command.idTienSu() != null && command.idTienSu() <= 0)
                || (command.idTienSu() == null) != (command.phienBanDuKien() == null)
                || (command.phienBanDuKien() != null && command.phienBanDuKien() < 0)) {
            return KetQua.failure("PATIENT_HISTORY_INVALID", "Thông tin tiền sử bệnh không hợp lệ.");
        }
        if (!isApproved(command.phanLoai())) {
            return KetQua.failure("PATIENT_HISTORY_CATEGORY_INVALID", "Loại tiền sử bệnh không được hỗ trợ.");
        }
        if (command.moTa() == null || command.moTa().isBlank() || command.moTa().length() > 1000) {
            return KetQua.failure("PATIENT_HISTORY_NARRATIVE_INVALID", "Mô tả phải có nội dung và không quá 1000 ký tự.");
        }
        return null;
    }

    private static boolean isApproved(LoaiTienSu category) {
        return category == LoaiTienSu.BENH_NEN || category == LoaiTienSu.DI_UNG || category == LoaiTienSu.PHAU_THUAT;
    }

    private static boolean isClinicalRole(PhanQuyenNguCanh context) {
        return context != null && context.isValid() && ("DOCTOR".equals(context.maVaiTro()) || "ADMIN".equals(context.maVaiTro()));
    }

    private static boolean sameActor(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return HandlerQuyenHoTro.isSameActor(context, actor);
    }

    private static KetQua<BenhNhanTienSuBienNhan> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép lưu tiền sử bệnh trong phiên hiện tại.");
    }
}
