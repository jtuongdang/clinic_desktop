package vn.clinicmanagement.application.examination.get;

import vn.clinicmanagement.application.examination.LuotKhamChiTietDuLieu;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GetLuotKhamChiTietHandler implements QueryHandler<GetLuotKhamChiTietQuery, LuotKhamChiTietDuLieu> {
    private static final Set<String> ALLOWED_ROLES = Set.of("DOCTOR", "RECEPTIONIST", "ADMIN");

    private final ILuotKhamRepository visitRepository;
    private final KiemToanWriteConnection auditWritePort;

    public GetLuotKhamChiTietHandler(ILuotKhamRepository visitRepository, KiemToanWriteConnection auditWritePort) {
        this.visitRepository = Objects.requireNonNull(visitRepository, "visitRepository");
        this.auditWritePort = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    @Override
    public KetQua<LuotKhamChiTietDuLieu> handle(GetLuotKhamChiTietQuery query) {
        if (query == null || query.visitId() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Mã lượt khám không hợp lệ.");
        }

        PhanQuyenNguCanh context = query.sessionContext();
        if (!isAuthorized(context)) {
            emitDeniedAudit(context, query.auditActorContext());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền xem lượt khám trong phiên hiện tại.");
        }

        Optional<LuotKham> visitResult = visitRepository.getById(query.visitId());
        if (visitResult.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }

        if (!HandlerQuyenHoTro.isVisitInScope(context, visitResult.get())) {
            emitDeniedAudit(context, query.auditActorContext());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Lượt khám không thuộc cơ sở/khoa đang làm việc.");
        }
        LuotKhamChiTietDuLieu detail = toDto(visitResult.get());
        emitSuccessAudit(context, query.auditActorContext(), query.visitId());
        return KetQua.success(detail);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) {
        return HandlerQuyenHoTro.hasAnyRole(context, ALLOWED_ROLES);
    }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        HandlerKiemToanHoTro.appendDenied(auditWritePort, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int visitId) {
        HandlerKiemToanHoTro.appendIndependent(auditWritePort, context, actor,
                KiemToanHanhDongMa.EMR_VIEW, KiemToanTaiNguyenLoai.VISIT, visitId,
                KiemToanKetQua.SUCCESS, null);
    }

    private LuotKhamChiTietDuLieu toDto(LuotKham visit) {
        return new LuotKhamChiTietDuLieu(
                visit.getId(),
                visit.getMaBenhNhan(),
                visit.getMaBacSi(),
                visit.getMaCoSo(),
                visit.getMaKhoa(),
                visit.getMaPhongKham(),
                visit.getSoThuTuDisplay(),
                visit.getSoThuTu(),
                visit.getTrangThai(),
                visit.getLyDoKham(),
                visit.getQuaTrinhBenhLy(),
                visit.getTienSuBanThan(),
                visit.getTienSuGiaDinh(),
                visit.getKhamToanThan(),
                visit.getKhamBoPhan(),
                visit.getTomTatBenhAn(),
                visit.getHuongDieuTri(),
                visit.getLoiDanBacSi(),
                visit.getKetQuaDieuTri(),
                visit.getHuongXuTri(),
                visit.getNgayHenTaiKham(),
                visit.isEmrLocked(),
                visit.getEmrLockedAt(),
                visit.getEmrLockedBy(),
                visit.getEmrSignature(),
                visit.getThoiGianBatDauKham(),
                visit.getThoiGianKetThucKham());
    }
}
