package vn.clinicmanagement.application.inventory.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.inventory.dto.MatHangTongHopDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class GetMatHangDanhMucHandler extends BoXuLyCoPhanQuyen
        implements IQueryHandler<GetMatHangDanhMucQuery, List<MatHangTongHopDTO>> {

    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public GetMatHangDanhMucHandler(IKhoRepository inventoryRepository, IKiemToanWriteRepository audit) {
        this.tonKhoKhoLuuTruThanhVien = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<List<MatHangTongHopDTO>> handle(GetMatHangDanhMucQuery query) {
        if (query == null) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin tra cứu danh mục không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = query.nguCanhPhanQuyen();
        if (!isAuthorized(nguCanh)) {
            deny(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép xem danh mục hàng hóa trong phiên hiện tại.");
        }

        List<MatHangTongHopDTO> cacPhanTu = tonKhoKhoLuuTruThanhVien.findMatHang(query.tuKhoa(), query.chiDangHoatDong()).stream()
                .map(GetMatHangDanhMucHandler::toSummary)
                .toList();
        appendSuccessAudit(nguCanh, query.nguCanhTacNhanKiemToan());
        return KetQua.success(cacPhanTu);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) { return duocPhep(context, "DANH_MUC", HanhDongQuyen.XEM); }

    private void deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        boolean hopLeNguCanh = context != null && context.isValid();
        kiemToanThanhVien.recordDocLap(new HeThongKiemToanNhapLieu(
                hopLeNguCanh ? context.idNhanVien() : actor == null ? null : actor.idNhanVien(),
                hopLeNguCanh ? context.idVaiTro() : actor == null ? null : actor.idVaiTro(),
                hopLeNguCanh ? context.maVaiTro() : actor == null ? null : actor.maVaiTro(),
                hopLeNguCanh ? context.idCoSo() : actor == null ? null : actor.idCoSo(),
                hopLeNguCanh ? context.idKhoa() : actor == null ? null : actor.idKhoa(),
                KiemToanHanhDongMa.AUTH_ACCESS_DENIED, null, null, KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN,
                Instant.now(), actor == null ? null : actor.idMayTram(), correlationId(context, actor)));
    }

    private void appendSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        kiemToanThanhVien.recordDocLap(new HeThongKiemToanNhapLieu(
                context.idNhanVien(), context.idVaiTro(), context.maVaiTro(), context.idCoSo(),
                context.idKhoa(), KiemToanHanhDongMa.CATALOG_VIEW, null, null,
                KiemToanKetQua.SUCCESS, null, Instant.now(), actor == null ? null : actor.idMayTram(),
                correlationId(context, actor)));
    }

    private static UUID correlationId(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (actor != null) return actor.maTuongQuan();
        return context != null && context.idPhien() != null ? context.idPhien() : UUID.randomUUID();
    }

    private static MatHangTongHopDTO toSummary(MatHang item) {
        return new MatHangTongHopDTO(item.getId(), item.getMaItem(), item.getTenItem(), item.getLoaiItem(),
                item.getHoatChat(), item.getHamLuong(), item.getDonViCoBan(), item.getGiaBanMacDinh(),
                item.isHoatDong());
    }
}
