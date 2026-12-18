package vn.clinicmanagement.application.examination.get;

import vn.clinicmanagement.application.examination.dto.LuotKhamChiTietDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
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

public final class GetLuotKhamChiTietHandler implements QueryHandler<GetLuotKhamChiTietQuery, LuotKhamChiTietDTO> {
    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("DOCTOR", "RECEPTIONIST", "ADMIN");

    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final KiemToanWriteConnection congGhiKiemToanThanhVien;

    public GetLuotKhamChiTietHandler(ILuotKhamRepository visitRepository, KiemToanWriteConnection auditWritePort) {
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    @Override
    public KetQua<LuotKhamChiTietDTO> handle(GetLuotKhamChiTietQuery query) {
        if (query == null || query.idLuotKham() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Mã lượt khám không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = query.nguCanhPhien();
        if (!isAuthorized(nguCanh)) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền xem lượt khám trong phiên hiện tại.");
        }

        Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.getById(query.idLuotKham());
        if (ketQuaLuotKham.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }

        if (!HandlerQuyenHoTro.isVisitInScope(nguCanh, ketQuaLuotKham.get())) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Lượt khám không thuộc cơ sở/khoa đang làm việc.");
        }
        LuotKhamChiTietDTO chiTiet = toDto(ketQuaLuotKham.get());
        emitSuccessAudit(nguCanh, query.nguCanhTacNhanKiemToan(), query.idLuotKham());
        return KetQua.success(chiTiet);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) {
        return HandlerQuyenHoTro.hasAnyRole(context, DUOC_PHEP_CAC_VAI_TRO);
    }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        HandlerKiemToanHoTro.appendDenied(congGhiKiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int visitId) {
        HandlerKiemToanHoTro.appendIndependent(congGhiKiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.EMR_VIEW, KiemToanTaiNguyenLoai.VISIT, visitId,
                KiemToanKetQua.SUCCESS, null);
    }

    private LuotKhamChiTietDTO toDto(LuotKham visit) {
        return new LuotKhamChiTietDTO(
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
