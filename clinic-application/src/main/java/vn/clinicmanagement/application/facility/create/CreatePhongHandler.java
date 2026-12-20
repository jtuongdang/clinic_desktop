package vn.clinicmanagement.application.facility.create;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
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
public final class CreatePhongHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<CreatePhongCommand, CreatePhongBienNhan> {
    private final IPhongKhamRepository phongKhamKhoLuuTru;
    private final ITransactionBoundary giaoDichRanhGioiThanhVien2;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;

    public CreatePhongHandler(IPhongKhamRepository phongKhamRepository) {
        this(phongKhamRepository, null, null);
    }

    public CreatePhongHandler(IPhongKhamRepository phongKhamRepository, ITransactionBoundary transactionBoundary) {
        this(phongKhamRepository, transactionBoundary, null);
    }

    public CreatePhongHandler(
            IPhongKhamRepository phongKhamRepository,
            ITransactionBoundary transactionBoundary,
            IKiemToanWriteRepository auditWritePort) {
        this.phongKhamKhoLuuTru = Objects.requireNonNull(phongKhamRepository, "phongKhamRepository");
        this.giaoDichRanhGioiThanhVien2 = transactionBoundary;
        this.congGhiKiemToanThanhVien = auditWritePort;
    }

    @Override
    public KetQua<CreatePhongBienNhan> handle(CreatePhongCommand command) {
        if (command == null) {
            return KetQua.failure("ROOM_INVALID", "Lệnh tạo phòng khám không được để trống.");
        }

        var auth = command.nguCanhPhanQuyen();
        if (!duocPhep(auth, "DANH_MUC", HanhDongQuyen.TAO)
                || command.getMaCoSo() != auth.idCoSo()
                || (command.getMaKhoa() != auth.idKhoa() && (!coQuyenToanCoSo(auth, "DANH_MUC", HanhDongQuyen.TAO)
                    || !phongKhamKhoLuuTru.isKhoaTrongCoSo(command.getMaKhoa(), auth.idCoSo())))) {
            return KetQua.failure("AUTHZ_DENIED", "Không có quyền tạo phòng tại cơ sở và khoa đã chọn.");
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
        if (phongKhamKhoLuuTru.existsByMaPhong(maPhong)) {
            return KetQua.failure("ROOM_CODE_DUPLICATE", "Mã phòng khám đã tồn tại trong hệ thống: " + maPhong);
        }

        // 6. Khởi tạo đối tượng PhongKham miền
        PhongKham phong = new PhongKham();
        phong.setMaPhong(maPhong);
        phong.setMaKhoa(command.getMaKhoa());
        phong.setTenPhong(tenPhong);
        phong.setViTri(command.getViTri() != null && !command.getViTri().isBlank()
                ? command.getViTri().trim()
                : command.getLoaiPhong());
        phong.setHoatDong(true);

        if (giaoDichRanhGioiThanhVien2 != null) {
            return giaoDichRanhGioiThanhVien2.inTransaction(() -> persistAndBuildReceipt(phong, command, maPhong, tenPhong));
        }

        return persistAndBuildReceipt(phong, command, maPhong, tenPhong);
    }

    private KetQua<CreatePhongBienNhan> persistAndBuildReceipt(PhongKham room, CreatePhongCommand command,
                                                            String maPhong, String tenPhong) {
        phongKhamKhoLuuTru.add(room);
        int generatedId = room.getId() != null && room.getId() > 0 ? room.getId() : 1;
        if (congGhiKiemToanThanhVien != null) {
            var auth = command.nguCanhPhanQuyen();
            HeThongKiemToanNhapLieu banGhi = new HeThongKiemToanNhapLieu(
                    auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(), auth.idCoSo(), auth.idKhoa(),
                    KiemToanHanhDongMa.SYSTEM_PARAM_UPDATED, KiemToanTaiNguyenLoai.SYSTEM_PARAMETER,
                    generatedId, KiemToanKetQua.SUCCESS, null, Instant.now(), "DESKTOP", UUID.randomUUID());
            congGhiKiemToanThanhVien.recordDocLap(banGhi);
        }

        CreatePhongBienNhan phieuThu = new CreatePhongBienNhan(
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
        return KetQua.success(phieuThu);
    }
}
