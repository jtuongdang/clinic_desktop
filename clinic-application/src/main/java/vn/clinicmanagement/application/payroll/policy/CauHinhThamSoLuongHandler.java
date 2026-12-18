package vn.clinicmanagement.application.payroll.policy;

import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;
import vn.clinicmanagement.application.payroll.period.GhiKyLuongHandler;
import vn.clinicmanagement.application.payroll.ports.CauHinhThamSoLuongRepository;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Quản lý bảng cấu hình tham số lương theo vai trò/khoa (chỉ ADMIN được ghi). */
public final class CauHinhThamSoLuongHandler {
    private final CauHinhThamSoLuongRepository khoLuuTruThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;
    private final TransactionBoundary quanLyGiaoDichThanhVien;

    public CauHinhThamSoLuongHandler(CauHinhThamSoLuongRepository repository,
                                     PhanQuyenDichVu authorization,
                                     KiemToanWriteConnection audit,
                                     TransactionBoundary transactions) {
        this.khoLuuTruThanhVien = Objects.requireNonNull(repository, "repository");
        this.phanQuyenThanhVien = Objects.requireNonNull(authorization, "authorization");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
    }

    public List<CauHinhThamSoLuongDTO> listAll() {
        return khoLuuTruThanhVien.layDanhSachThamSoLuong();
    }

    public KetQua<Integer> save(CauHinhThamSoLuongDTO policy, PhanQuyenNguCanh actor) {
        if (policy == null) {
            return KetQua.failure("INVALID_PAYROLL_POLICY", "Dữ liệu cấu hình tham số lương không hợp lệ.");
        }
        String loi = validate(policy);
        if (loi != null) {
            return KetQua.failure("INVALID_PAYROLL_POLICY", loi);
        }
        if (!canManage(actor)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Chỉ quản trị viên mới được chỉnh cấu hình tham số lương.");
        }
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (!canManage(actor)) {
                return KetQua.failure("AUTHORIZATION_DENIED", "Phiên quản trị không còn hợp lệ.");
            }
            var ketQua = khoLuuTruThanhVien.luuThamSoLuong(policy, actor.idNhanVien());
            if (ketQua.isSuccess()) {
                kiemToanThanhVien.ghiTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(
                        actor.idNhanVien(), actor.idVaiTro(), actor.maVaiTro(), actor.idCoSo(), actor.idKhoa(),
                        KiemToanHanhDongMa.USER_UPDATED, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                        ketQua.valueOrThrow(), KiemToanKetQua.SUCCESS, null,
                        Instant.now(), "DESKTOP", UUID.randomUUID()));
            }
            return ketQua;
        });
    }

    public KetQua<Integer> delete(int id, PhanQuyenNguCanh actor) {
        if (id <= 0) {
            return KetQua.failure("INVALID_PAYROLL_POLICY", "Mã cấu hình tham số lương không hợp lệ.");
        }
        if (!canManage(actor)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Chỉ quản trị viên mới được xóa cấu hình tham số lương.");
        }
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (!canManage(actor)) {
                return KetQua.failure("AUTHORIZATION_DENIED", "Phiên quản trị không còn hợp lệ.");
            }
            var ketQua = khoLuuTruThanhVien.xoaThamSoLuong(id, actor.idNhanVien());
            if (ketQua.isSuccess()) {
                kiemToanThanhVien.ghiTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(
                        actor.idNhanVien(), actor.idVaiTro(), actor.maVaiTro(), actor.idCoSo(), actor.idKhoa(),
                        KiemToanHanhDongMa.USER_UPDATED, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                        ketQua.valueOrThrow(), KiemToanKetQua.SUCCESS, null,
                        Instant.now(), "DESKTOP", UUID.randomUUID()));
            }
            return ketQua;
        });
    }

    public boolean canManage(PhanQuyenNguCanh actor) {
        return GhiKyLuongHandler.isAdministrator(actor) && phanQuyenThanhVien.evaluateActiveAssignment(actor).duocPhep();
    }

    private static String validate(CauHinhThamSoLuongDTO p) {
        if (!positive(p.soNgayCongChuan()) || !positive(p.soGioCongChuan())) {
            return "Số ngày công chuẩn và số giờ công chuẩn phải lớn hơn 0.";
        }
        if (!nonNegative(p.tyLeKhamLuot()) || !nonNegative(p.heSoTangCa())
                || !nonNegative(p.phuCapCaTruc()) || !nonNegative(p.thuongChuyenCan())) {
            return "Đơn giá, hệ số OT, phụ cấp ca trực và thưởng chuyên cần không được âm.";
        }
        if (p.tyLeBaoHiemXaHoi() == null
                || p.tyLeBaoHiemXaHoi().signum() < 0
                || p.tyLeBaoHiemXaHoi().compareTo(BigDecimal.ONE) > 0) {
            return "Tỷ lệ BHXH/BHYT/BHTN phải nằm trong khoảng từ 0% đến 100%.";
        }
        return null;
    }

    private static boolean positive(BigDecimal v) {
        return v != null && v.signum() > 0;
    }

    private static boolean nonNegative(BigDecimal v) {
        return v != null && v.signum() >= 0;
    }
}
