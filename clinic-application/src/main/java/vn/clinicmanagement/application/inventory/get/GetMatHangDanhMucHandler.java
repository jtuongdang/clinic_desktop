package vn.clinicmanagement.application.inventory.get;

import vn.clinicmanagement.application.inventory.dto.MatHangTongHopDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class GetMatHangDanhMucHandler
        implements QueryHandler<GetMatHangDanhMucQuery, List<MatHangTongHopDTO>> {
    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("ADMIN", "PHARMACIST", "DOCTOR", "RECEPTIONIST");

    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public GetMatHangDanhMucHandler(IKhoRepository inventoryRepository, KiemToanWriteConnection audit) {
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

        List<MatHangTongHopDTO> cacPhanTu = tonKhoKhoLuuTruThanhVien.searchItems(query.tuKhoa(), query.chiDangHoatDong()).stream()
                .map(GetMatHangDanhMucHandler::toSummary)
                .toList();
        appendSuccessAudit(nguCanh, query.nguCanhTacNhanKiemToan());
        return KetQua.success(cacPhanTu);
    }

    private static boolean isAuthorized(PhanQuyenNguCanh context) {
        return context != null && context.isValid() && DUOC_PHEP_CAC_VAI_TRO.contains(context.maVaiTro());
    }

    private void deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        boolean hopLeNguCanh = context != null && context.isValid();
        kiemToanThanhVien.ghiDocLap(new HeThongKiemToanNhapLieu(
                hopLeNguCanh ? context.idNhanVien() : actor == null ? null : actor.idNhanVien(),
                hopLeNguCanh ? context.idVaiTro() : actor == null ? null : actor.idVaiTro(),
                hopLeNguCanh ? context.maVaiTro() : actor == null ? null : actor.maVaiTro(),
                hopLeNguCanh ? context.idCoSo() : actor == null ? null : actor.idCoSo(),
                hopLeNguCanh ? context.idKhoa() : actor == null ? null : actor.idKhoa(),
                KiemToanHanhDongMa.AUTH_ACCESS_DENIED, null, null, KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN,
                Instant.now(), actor == null ? null : actor.idMayTram(), correlationId(context, actor)));
    }

    private void appendSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        kiemToanThanhVien.ghiDocLap(new HeThongKiemToanNhapLieu(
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
