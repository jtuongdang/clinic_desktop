package vn.clinicmanagement.application.inventory.get;

import vn.clinicmanagement.application.inventory.dto.TonKhoKhaDungDTO;
import vn.clinicmanagement.application.inventory.dto.TonKhoLoDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GetTonKhoKhaDungHandler
        implements QueryHandler<GetTonKhoKhaDungQuery, TonKhoKhaDungDTO> {
    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("PHARMACIST", "DOCTOR", "ADMIN");

    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public GetTonKhoKhaDungHandler(IKhoRepository inventoryRepository, KiemToanWriteConnection audit) {
        this.tonKhoKhoLuuTruThanhVien = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<TonKhoKhaDungDTO> handle(GetTonKhoKhaDungQuery query) {
        if (query == null || query.idKho() <= 0 || query.idMatHang() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin tra cứu kho hoặc mặt hàng không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = query.nguCanhPhanQuyen();
        if (!isAuthorized(nguCanh)) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền tra cứu tồn kho trong phiên hiện tại.");
        }

        Optional<Kho> kho2 = tonKhoKhoLuuTruThanhVien.getKhoById(query.idKho());
        if (kho2.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy kho dược.");
        }

        Optional<MatHang> phanTu = tonKhoKhoLuuTruThanhVien.getItemById(query.idMatHang());
        if (phanTu.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy mặt hàng.");
        }

        LocalDate homNay = LocalDate.now();
        List<TonKho> batches = tonKhoKhoLuuTruThanhVien.getAvailableBatches(query.idKho(), query.idMatHang()).stream()
                .sorted(Comparator.comparing(TonKho::getHanSuDung, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        BigDecimal khaDungSoLuong = BigDecimal.ZERO;
        List<TonKhoLoDTO> loCacDto = batches.stream()
                .map(batch -> toDto(batch, homNay))
                .toList();
        for (TonKhoLoDTO lo : loCacDto) {
            if (!lo.hetHan() && lo.soLuongTon() != null
                    && lo.soLuongTon().compareTo(BigDecimal.ZERO) > 0) {
                khaDungSoLuong = khaDungSoLuong.add(lo.soLuongTon());
            }
        }

        TonKhoKhaDungDTO dto = new TonKhoKhaDungDTO(
                query.idKho(),
                query.idMatHang(),
                phanTu.get().getMaItem(),
                phanTu.get().getTenItem(),
                khaDungSoLuong,
                loCacDto);
        emitSuccessAudit(nguCanh, query.nguCanhTacNhanKiemToan(), query.idMatHang());
        return KetQua.success(dto);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                && DUOC_PHEP_CAC_VAI_TRO.contains(context.maVaiTro().trim().toUpperCase(Locale.ROOT));
    }

    private TonKhoLoDTO toDto(TonKho batch, LocalDate today) {
        LocalDate ngayHetHan = batch.getHanSuDung();
        return new TonKhoLoDTO(
                batch.getId(),
                batch.getSoLo(),
                ngayHetHan,
                batch.getSoLuongTon(),
                batch.getGiaNhap(),
                batch.getGiaBan(),
                ngayHetHan != null && ngayHetHan.isBefore(today));
    }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        HandlerKiemToanHoTro.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int itemId) {
        HandlerKiemToanHoTro.appendIndependent(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.CATALOG_VIEW, KiemToanTaiNguyenLoai.ITEM, itemId,
                KiemToanKetQua.SUCCESS, null);
    }
}
