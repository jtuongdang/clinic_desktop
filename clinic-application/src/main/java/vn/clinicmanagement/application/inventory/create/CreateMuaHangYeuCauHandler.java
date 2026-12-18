package vn.clinicmanagement.application.inventory.create;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonDatHang;
import vn.clinicmanagement.domain.inventory.ChiTietDonDatHang;
import vn.clinicmanagement.domain.inventory.DonDatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class CreateMuaHangYeuCauHandler
        implements CommandHandler<CreateMuaHangYeuCauCommand, CreateMuaHangYeuCauBienNhan> {
    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("PHARMACIST", "ADMIN");
    private static final String THONG_BAO_KIEM_TRA = "Thông tin đơn đặt hàng không hợp lệ.";

    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final TransactionBoundary quanLyGiaoDichThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public CreateMuaHangYeuCauHandler(
            IKhoRepository inventoryRepository,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit) {
        this.tonKhoKhoLuuTruThanhVien = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<CreateMuaHangYeuCauBienNhan> handle(CreateMuaHangYeuCauCommand command) {
        if (command == null || command.soDonDatHang() == null || command.soDonDatHang().isBlank()
                || command.idNhaCungCap() <= 0 || command.cacMatHang() == null || command.cacMatHang().isEmpty()
                || command.cacMatHang().stream().anyMatch(item -> item == null || item.idMatHang() <= 0
                        || item.soLuong() == null || item.soLuong().compareTo(BigDecimal.ZERO) <= 0
                        || item.donGia() == null)) {
            return KetQua.failure("VALIDATION_ERROR", THONG_BAO_KIEM_TRA);
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (!isAuthorized(nguCanh)) {
            deny(nguCanh, command.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED",
                    "Không được phép tạo đơn đặt hàng trong phiên hiện tại.");
        }

        DonDatHang muaHangChiDinh = new DonDatHang();
        muaHangChiDinh.setSoDonDatHang(command.soDonDatHang().trim());
        muaHangChiDinh.setMaNhaCungCap(command.idNhaCungCap());
        muaHangChiDinh.setTrangThai(TrangThaiDonDatHang.CHO_DUYET);

        ArrayList<ChiTietDonDatHang> cacPhanTu = new ArrayList<>();
        BigDecimal tong = BigDecimal.ZERO;
        for (MuaHangYeuCauMatHangDauVao phanTuDauVao : command.cacMatHang()) {
            ChiTietDonDatHang phanTu = new ChiTietDonDatHang();
            phanTu.setMaItem(phanTuDauVao.idMatHang());
            phanTu.setSoLuongDat(phanTuDauVao.soLuong());
            phanTu.setDonGia(phanTuDauVao.donGia());
            cacPhanTu.add(phanTu);
            tong = tong.add(phanTuDauVao.soLuong().multiply(phanTuDauVao.donGia()));
        }
        muaHangChiDinh.setChiTiets(cacPhanTu);
        muaHangChiDinh.setTongTien(tong);

        KetQua<DonDatHang> ketQuaDaLuu =
                quanLyGiaoDichThanhVien.inTransaction(() -> KetQua.success(tonKhoKhoLuuTruThanhVien.savePurchaseOrder(muaHangChiDinh)));
        if (ketQuaDaLuu.isFailure()) {
            KetQua.ApplicationError loi = ketQuaDaLuu.getError().orElseThrow();
            return KetQua.failure(loi.ma(), loi.thongDiep());
        }

        DonDatHang daLuuChiDinh = ketQuaDaLuu.valueOrThrow();
        appendSuccessAudit(nguCanh, command.nguCanhTacNhanKiemToan(), daLuuChiDinh.getId());
        return KetQua.success(new CreateMuaHangYeuCauBienNhan(
                daLuuChiDinh.getId(), daLuuChiDinh.getSoDonDatHang(), daLuuChiDinh.getTongTien()));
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
                KiemToanHanhDongMa.AUTH_ACCESS_DENIED,
                null,
                null,
                KiemToanKetQua.DENIED,
                KiemToanLyDoMa.AUTH_FORBIDDEN,
                Instant.now(),
                actor == null ? null : actor.idMayTram(),
                correlationId(context, actor)));
    }

    private void appendSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int purchaseOrderId) {
        kiemToanThanhVien.ghiDocLap(new HeThongKiemToanNhapLieu(
                context.idNhanVien(),
                context.idVaiTro(),
                context.maVaiTro(),
                context.idCoSo(),
                context.idKhoa(),
                KiemToanHanhDongMa.INV_RECEIPT_CREATED,
                KiemToanTaiNguyenLoai.INVENTORY_RECEIPT,
                purchaseOrderId,
                KiemToanKetQua.SUCCESS,
                null,
                Instant.now(),
                actor == null ? null : actor.idMayTram(),
                correlationId(context, actor)));
    }

    private static UUID correlationId(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (actor != null) {
            return actor.maTuongQuan();
        }
        return context != null && context.idPhien() != null ? context.idPhien() : UUID.randomUUID();
    }
}
