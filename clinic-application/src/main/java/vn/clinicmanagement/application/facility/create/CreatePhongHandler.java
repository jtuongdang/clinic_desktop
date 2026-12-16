package vn.clinicmanagement.application.facility.create;

import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Xử lý lệnh tạo mới phòng khám / buồng kỹ thuật (FAC-01).
 * Xác thực thẩm quyền ADMIN, tính duy nhất của mã phòng và tính hợp lệ của tên/khoa/cơ sở.
 */
public final class CreatePhongHandler implements CommandHandler<CreatePhongCommand, CreatePhongBienNhan> {
    private final IPhongKhamRepository phongKhamRepository;
    private final TransactionBoundary transactionBoundary;
    private final KiemToanWriteConnection auditWritePort;

    public CreatePhongHandler(IPhongKhamRepository phongKhamRepository) {
        this(phongKhamRepository, null, null);
    }

    public CreatePhongHandler(IPhongKhamRepository phongKhamRepository, TransactionBoundary transactionBoundary) {
        this(phongKhamRepository, transactionBoundary, null);
    }

    public CreatePhongHandler(
            IPhongKhamRepository phongKhamRepository,
            TransactionBoundary transactionBoundary,
            KiemToanWriteConnection auditWritePort) {
        this.phongKhamRepository = Objects.requireNonNull(phongKhamRepository, "phongKhamRepository");
        this.transactionBoundary = transactionBoundary;
        this.auditWritePort = auditWritePort;
    }

    @Override
    public KetQua<CreatePhongBienNhan> handle(CreatePhongCommand command) {
        if (command == null) {
            return KetQua.failure("ROOM_INVALID", "Lệnh tạo phòng khám không được để trống.");
        }

        // 1. Kiểm tra thẩm quyền (Chỉ ADMIN)
        String role = command.getCurrentUserRole();
        if (role == null || role.isBlank() || !role.trim().equalsIgnoreCase("ADMIN")) {
            return KetQua.failure("AUTHZ_DENIED", "Chỉ Quản trị viên (ADMIN) mới có quyền tạo phòng khám.");
        }

        // 2. Kiểm tra mã phòng không rỗng
        if (command.getMaPhong() == null || command.getMaPhong().trim().isEmpty()) {
            return KetQua.failure("ROOM_CODE_REQUIRED", "Mã phòng không được để trống.");
        }
        String maPhong = command.getMaPhong().trim();

        // 3. Kiểm tra tên phòng không rỗng
        if (command.getTenPhong() == null || command.getTenPhong().trim().isEmpty()) {
            return KetQua.failure("ROOM_NAME_REQUIRED", "Tên phòng không được để trống.");
        }
        String tenPhong = command.getTenPhong().trim();

        // 4. Kiểm tra phân cấp Khoa & Cơ sở
        if (command.getMaKhoa() <= 0) {
            return KetQua.failure("ROOM_DEPARTMENT_INVALID", "Khoa trực thuộc không hợp lệ.");
        }
        if (command.getMaCoSo() <= 0) {
            return KetQua.failure("ROOM_FACILITY_INVALID", "Cơ sở trực thuộc không hợp lệ.");
        }

        // 5. Kiểm tra mã phòng duy nhất
        if (phongKhamRepository.existsByMaPhong(maPhong)) {
            return KetQua.failure("ROOM_CODE_DUPLICATE", "Mã phòng khám đã tồn tại trong hệ thống: " + maPhong);
        }

        // 6. Khởi tạo đối tượng PhongKham miền
        PhongKham room = new PhongKham();
        room.setMaPhong(maPhong);
        room.setMaKhoa(command.getMaKhoa());
        room.setTenPhong(tenPhong);
        room.setViTri(command.getViTri() != null && !command.getViTri().isBlank()
                ? command.getViTri().trim()
                : command.getLoaiPhong());
        room.setHoatDong(true);

        if (transactionBoundary != null) {
            return transactionBoundary.inTransaction(() -> persistAndBuildReceipt(room, command, maPhong, tenPhong));
        }

        return persistAndBuildReceipt(room, command, maPhong, tenPhong);
    }

    private KetQua<CreatePhongBienNhan> persistAndBuildReceipt(PhongKham room, CreatePhongCommand command,
                                                            String maPhong, String tenPhong) {
        phongKhamRepository.add(room);
        int generatedId = room.getId() != null && room.getId() > 0 ? room.getId() : 1;
        if (auditWritePort != null) {
            HeThongKiemToanNhapLieu entry = new HeThongKiemToanNhapLieu(
                    1, 1, command.getCurrentUserRole(), command.getMaCoSo(), command.getMaKhoa(),
                    KiemToanHanhDongMa.SYSTEM_PARAM_UPDATED, KiemToanTaiNguyenLoai.SYSTEM_PARAMETER,
                    generatedId, KiemToanKetQua.SUCCESS, null, Instant.now(), "DESKTOP", UUID.randomUUID());
            auditWritePort.appendIndependently(entry);
        }

        CreatePhongBienNhan receipt = new CreatePhongBienNhan(
                generatedId,
                maPhong,
                tenPhong,
                command.getMaKhoa(),
                command.getMaCoSo(),
                command.getLoaiPhong(),
                room.getViTri(),
                room.isHoatDong(),
                LocalDateTime.now(),
                "Tạo phòng khám thành công."
        );
        return KetQua.success(receipt);
    }
}
