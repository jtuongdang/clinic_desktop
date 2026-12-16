package vn.clinicmanagement.application.inventory.create;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.domain.inventory.valueobjects.GiaMatHang;
import vn.clinicmanagement.domain.inventory.valueobjects.NguongTonKho;
import vn.clinicmanagement.domain.inventory.valueobjects.ThongTinDuocLy;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.Set;

public final class CreateMatHangHandler implements CommandHandler<CreateMatHangCommand, CreateMatHangBienNhan> {
    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "PHARMACIST");

    private final IKhoRepository inventoryRepository;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public CreateMatHangHandler(IKhoRepository inventoryRepository, TransactionBoundary transactions,
                             KiemToanWriteConnection audit) {
        this.inventoryRepository = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<CreateMatHangBienNhan> handle(CreateMatHangCommand command) {
        if (command == null || isBlank(command.maItem()) || isBlank(command.tenItem())
                || isBlank(command.donViCoBan())) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin danh mục không hợp lệ.");
        }

        PhanQuyenNguCanh context = command.authorizationContext();
        if (!isAuthorized(context)) {
            deny(context, command.auditActorContext());
            return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép tạo danh mục hàng hóa trong phiên hiện tại.");
        }

        String itemCode = command.maItem().trim();
        if (inventoryRepository.getItemByCode(itemCode).isPresent()) {
            return KetQua.failure("DUPLICATE_CODE", "Mã hàng đã tồn tại trên hệ thống.");
        }

        MatHang item = new MatHang();
        item.setMaItem(itemCode);
        item.setTenItem(command.tenItem());
        item.setLoaiItem(command.loaiItem());
        item.setHoatChat(command.hoatChat());
        item.setHamLuong(command.hamLuong());
        item.setDonViCoBan(command.donViCoBan());
        item.capNhatGiaMacDinh(new GiaMatHang(command.giaNhapMacDinh(), command.giaBanMacDinh()));
        item.capNhatNguongTonKho(new NguongTonKho(command.tonToiThieu(), command.tonToiDa()));
        item.capNhatThongTinDuocLy(new ThongTinDuocLy(
                item.getHoatChat(), item.getHamLuong(), command.dangBaoChe(), command.quyCachDongGoi(),
                command.soDangKy(), command.hangSanXuat(), command.nuocSanXuat()));

        KetQua<MatHang> savedResult = transactions.inTransaction(
                () -> KetQua.success(inventoryRepository.saveItem(item)));
        if (savedResult.isFailure()) {
            KetQua.ApplicationError error = savedResult.getError().orElseThrow();
            return KetQua.failure(error.code(), error.message());
        }

        MatHang savedItem = savedResult.valueOrThrow();
        appendSuccessAudit(context, command.auditActorContext(), savedItem.getId());
        return KetQua.success(new CreateMatHangBienNhan(savedItem.getId(), savedItem.getMaItem(), savedItem.getTenItem()));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean isAuthorized(PhanQuyenNguCanh context) {
        return HandlerQuyenHoTro.hasAnyRole(context, ALLOWED_ROLES);
    }

    private void deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        HandlerKiemToanHoTro.appendDenied(audit, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void appendSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int itemId) {
        HandlerKiemToanHoTro.appendIndependent(audit, context, actor,
                KiemToanHanhDongMa.INV_ITEM_CREATED, KiemToanTaiNguyenLoai.ITEM, itemId,
                KiemToanKetQua.SUCCESS, null);
    }
}
