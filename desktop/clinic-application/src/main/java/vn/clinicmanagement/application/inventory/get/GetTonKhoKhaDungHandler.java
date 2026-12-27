package vn.clinicmanagement.application.inventory.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.inventory.dto.TonKhoKhaDungDTO;
import vn.clinicmanagement.application.inventory.dto.TonKhoLoDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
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

public final class GetTonKhoKhaDungHandler extends BoXuLyCoPhanQuyen
        implements IQueryHandler<GetTonKhoKhaDungQuery, TonKhoKhaDungDTO> {

    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public GetTonKhoKhaDungHandler(IKhoRepository inventoryRepository, IKiemToanWriteRepository audit) {
        this.tonKhoKhoLuuTruThanhVien = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<TonKhoKhaDungDTO> handle(GetTonKhoKhaDungQuery query) {
        if (query == null || query.idKho() <= 0 || query.idMatHang() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin tra cứu kho hoặc mặt hàng không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = query.nguCanhPhanQuyen();
        if (!isAuthorized(nguCanh) || !isWarehouseInScope(nguCanh,
                tonKhoKhoLuuTruThanhVien, query.idKho(), "KHO", HanhDongQuyen.XEM)) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền tra cứu tồn kho trong phiên hiện tại.");
        }

        Optional<Kho> kho2 = tonKhoKhoLuuTruThanhVien.findKhoTheoId(query.idKho());
        if (kho2.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy kho dược.");
        }

        Optional<MatHang> phanTu = tonKhoKhoLuuTruThanhVien.findMatHangTheoId(query.idMatHang());
        if (phanTu.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy mặt hàng.");
        }

        LocalDate homNay = LocalDate.now();
        List<TonKho> batches = tonKhoKhoLuuTruThanhVien.getDanhSachLoConTon(query.idKho(), query.idMatHang()).stream()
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

    private boolean isAuthorized(PhanQuyenNguCanh context) { return phamViDuLieu(context, "KHO", HanhDongQuyen.XEM).isPresent(); }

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
        GhiNhatKyKiemToan.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int itemId) {
        GhiNhatKyKiemToan.appendIndependent(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.CATALOG_VIEW, KiemToanTaiNguyenLoai.ITEM, itemId,
                KiemToanKetQua.SUCCESS, null);
    }
}
