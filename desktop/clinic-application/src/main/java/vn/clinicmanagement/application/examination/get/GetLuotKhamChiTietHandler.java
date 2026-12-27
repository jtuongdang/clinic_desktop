package vn.clinicmanagement.application.examination.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.examination.dto.LuotKhamChiTietDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GetLuotKhamChiTietHandler extends BoXuLyCoPhanQuyen implements IQueryHandler<GetLuotKhamChiTietQuery, LuotKhamChiTietDTO> {

    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;

    public GetLuotKhamChiTietHandler(ILuotKhamRepository visitRepository, IKiemToanWriteRepository auditWritePort) {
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

        Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.findTheoId(query.idLuotKham());
        if (ketQuaLuotKham.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }

        if (!isVisitInScope(nguCanh, ketQuaLuotKham.get(), "BENH_AN_DIEN_TU", HanhDongQuyen.XEM)) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Lượt khám không thuộc cơ sở/khoa đang làm việc.");
        }
        LuotKhamChiTietDTO chiTiet = toDto(ketQuaLuotKham.get());
        emitSuccessAudit(nguCanh, query.nguCanhTacNhanKiemToan(), query.idLuotKham());
        return KetQua.success(chiTiet);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) { return phamViDuLieu(context, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM).isPresent(); }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        GhiNhatKyKiemToan.appendDenied(congGhiKiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int visitId) {
        GhiNhatKyKiemToan.appendIndependent(congGhiKiemToanThanhVien, context, actor,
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
