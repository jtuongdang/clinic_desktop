package vn.clinicmanagement.application.inventory.create;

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
import vn.clinicmanagement.domain.inventory.valueobjects.GiaMatHang;
import vn.clinicmanagement.domain.inventory.valueobjects.NguongTonKho;
import vn.clinicmanagement.domain.inventory.valueobjects.ThongTinDuocLy;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.Set;

public final class CreateMatHangHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<CreateMatHangCommand, CreateMatHangBienNhan> {

    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public CreateMatHangHandler(IKhoRepository inventoryRepository, ITransactionBoundary transactions,
                             IKiemToanWriteRepository audit) {
        this.tonKhoKhoLuuTruThanhVien = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<CreateMatHangBienNhan> handle(CreateMatHangCommand command) {
        if (command == null || isBlank(command.maMatHang()) || isBlank(command.tenMatHang())
                || isBlank(command.donViCoBan())) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin danh mục không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (!isAuthorized(nguCanh)) {
            deny(nguCanh, command.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép tạo danh mục hàng hóa trong phiên hiện tại.");
        }

        String maPhanTu = command.maMatHang().trim();
        if (tonKhoKhoLuuTruThanhVien.findMatHangTheoMa(maPhanTu).isPresent()) {
            return KetQua.failure("DUPLICATE_CODE", "Mã hàng đã tồn tại trên hệ thống.");
        }

        MatHang matHang = new MatHang();
        matHang.setMaItem(maPhanTu);
        matHang.setTenItem(command.tenMatHang());
        matHang.setLoaiItem(command.loaiMatHang());
        matHang.setHoatChat(command.hoatChat());
        matHang.setHamLuong(command.hamLuong());
        matHang.setDonViCoBan(command.donViCoBan());
        matHang.updateGiaMacDinh(new GiaMatHang(command.giaNhapMacDinh(), command.giaBanMacDinh()));
        matHang.updateNguongTonKho(new NguongTonKho(command.tonToiThieu(), command.tonToiDa()));
        matHang.updateThongTinDuocLy(new ThongTinDuocLy(
                matHang.getHoatChat(), matHang.getHamLuong(), command.dangBaoChe(), command.quyCachDongGoi(),
                command.soDangKy(), command.hangSanXuat(), command.nuocSanXuat()));

        KetQua<MatHang> ketQuaDaLuu = quanLyGiaoDichThanhVien.inTransaction(
                () -> KetQua.success(tonKhoKhoLuuTruThanhVien.saveMatHang(matHang)));
        if (ketQuaDaLuu.isFailure()) {
            KetQua.ApplicationError loi = ketQuaDaLuu.getError().orElseThrow();
            return KetQua.failure(loi.ma(), loi.thongDiep());
        }

        MatHang daLuuPhanTu = ketQuaDaLuu.valueOrThrow();
        appendSuccessAudit(nguCanh, command.nguCanhTacNhanKiemToan(), daLuuPhanTu.getId());
        return KetQua.success(new CreateMatHangBienNhan(daLuuPhanTu.getId(), daLuuPhanTu.getMaItem(), daLuuPhanTu.getTenItem()));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) { return duocPhep(context, "DANH_MUC", HanhDongQuyen.TAO); }

    private void deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        GhiNhatKyKiemToan.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void appendSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int itemId) {
        GhiNhatKyKiemToan.appendIndependent(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.INV_ITEM_CREATED, KiemToanTaiNguyenLoai.ITEM, itemId,
                KiemToanKetQua.SUCCESS, null);
    }
}
