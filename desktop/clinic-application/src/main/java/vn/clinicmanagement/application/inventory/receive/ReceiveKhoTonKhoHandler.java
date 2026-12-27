package vn.clinicmanagement.application.inventory.receive;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiPhieuNhap;
import vn.clinicmanagement.domain.inventory.ChiTietNhapKho;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.PhieuNhapKho;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class ReceiveKhoTonKhoHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<ReceiveKhoTonKhoCommand, ReceiveKhoTonKhoBienNhan> {

    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public ReceiveKhoTonKhoHandler(
            IKhoRepository inventoryRepository,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit) {
        this.tonKhoKhoLuuTruThanhVien = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<ReceiveKhoTonKhoBienNhan> handle(ReceiveKhoTonKhoCommand command) {
        KetQua<ReceiveKhoTonKhoBienNhan> loiKiemTra = validate(command);
        if (loiKiemTra != null) {
            return loiKiemTra;
        }

        if (!isAuthorized(command.nguCanhPhanQuyen())) {
            return deny(command, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }

        Optional<Kho> kho2 = tonKhoKhoLuuTruThanhVien.findKhoTheoId(command.idKho());
        if (kho2.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy kho hàng.");
        }

        if (phamViDuLieu(command.nguCanhPhanQuyen(), "KHO", HanhDongQuyen.NHAN_KHO)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG::equals).isEmpty()
                && !isWarehouseInScope(command.nguCanhPhanQuyen(), tonKhoKhoLuuTruThanhVien, command.idKho(), "KHO", HanhDongQuyen.NHAN_KHO)) {
            return deny(command, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        KetQua<ReceiveKhoTonKhoBienNhan> ketQuaGiaoDich;
        try {
            ketQuaGiaoDich = quanLyGiaoDichThanhVien.inTransaction(() -> {
                if (!isAuthorized(command.nguCanhPhanQuyen())) return deny(command, KiemToanLyDoMa.AUTH_FORBIDDEN);
                if (phamViDuLieu(command.nguCanhPhanQuyen(), "KHO", HanhDongQuyen.NHAN_KHO)
                        .filter(scope -> scope != vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG).isPresent()
                        && !isWarehouseInScope(command.nguCanhPhanQuyen(), tonKhoKhoLuuTruThanhVien,
                                command.idKho(), "KHO", HanhDongQuyen.NHAN_KHO))
                    return deny(command, KiemToanLyDoMa.SCOPE_MISMATCH);
                List<ChiTietNhapKho> chiTiets = new ArrayList<>();
                BigDecimal tongTien = BigDecimal.ZERO;

                for (TonKhoBienNhanMatHangDauVao phanTu : command.cacMatHang()) {
                    BigDecimal soLuong = phanTu.soLuong() != null ? phanTu.soLuong() : BigDecimal.ZERO;
                    BigDecimal giaNhap = phanTu.giaNhap() != null ? phanTu.giaNhap() : BigDecimal.ZERO;
                    BigDecimal giaBan = phanTu.giaBan() != null ? phanTu.giaBan() : BigDecimal.ZERO;

                    ChiTietNhapKho ct = new ChiTietNhapKho();
                    ct.setMaItem(phanTu.idMatHang());
                    ct.setSoLo(phanTu.soLo());
                    ct.setHanSuDung(phanTu.hanSuDung());
                    ct.setSoLuong(soLuong);
                    ct.setGiaNhap(giaNhap);
                    ct.setGiaBan(giaBan);
                    if (command.nguCanhPhanQuyen() != null) {
                        ct.setCreatedBy(command.nguCanhPhanQuyen().idNhanVien());
                    }
                    chiTiets.add(ct);

                    BigDecimal thanhTien = soLuong.multiply(giaNhap);
                    tongTien = tongTien.add(thanhTien);
                }

                PhieuNhapKho phieu = new PhieuNhapKho();
                phieu.setSoPhieuNhap(command.soPhieuNhap());
                phieu.setMaKho(command.idKho());
                phieu.setMaNhaCungCap(command.idNhaCungCap());
                phieu.setNgayNhap(LocalDateTime.now());
                phieu.setTrangThai(TrangThaiPhieuNhap.DA_NHAP);
                phieu.setTongTien(tongTien);
                phieu.setChiTiets(chiTiets);
                if (command.nguCanhPhanQuyen() != null) {
                    phieu.setCreatedBy(command.nguCanhPhanQuyen().idNhanVien());
                }

                PhieuNhapKho daLuuPhieu = tonKhoKhoLuuTruThanhVien.savePhieuNhapKho(phieu);
                int maPhieuThu = daLuuPhieu != null && daLuuPhieu.getId() != null ? daLuuPhieu.getId() : 0;

                for (ChiTietNhapKho ct : chiTiets) {
                    ct.setMaPhieuNhap(maPhieuThu);
                }

                for (TonKhoBienNhanMatHangDauVao phanTu : command.cacMatHang()) {
                    BigDecimal soLuong = phanTu.soLuong() != null ? phanTu.soLuong() : BigDecimal.ZERO;
                    BigDecimal giaNhap = phanTu.giaNhap() != null ? phanTu.giaNhap() : BigDecimal.ZERO;
                    BigDecimal giaBan = phanTu.giaBan() != null ? phanTu.giaBan() : BigDecimal.ZERO;

                    TonKho lo = new TonKho();
                    lo.setMaKho(command.idKho());
                    lo.setMaItem(phanTu.idMatHang());
                    lo.setSoLo(phanTu.soLo());
                    lo.setHanSuDung(phanTu.hanSuDung());
                    lo.setSoLuongTon(soLuong);
                    lo.setGiaNhap(giaNhap);
                    lo.setGiaBan(giaBan);
                    if (command.nguCanhPhanQuyen() != null) {
                        lo.setCreatedBy(command.nguCanhPhanQuyen().idNhanVien());
                    }
                    tonKhoKhoLuuTruThanhVien.saveTonKho(lo);
                }

                return KetQua.success(new ReceiveKhoTonKhoBienNhan(
                        maPhieuThu,
                        command.soPhieuNhap(),
                        tongTien,
                        command.cacMatHang().size()));
            });
        } catch (RuntimeException ex) {
            return KetQua.failure("TRANSACTION_FAILED", "Không thể hoàn tất nhập kho. Lỗi giao dịch.");
        }

        if (ketQuaGiaoDich != null && ketQuaGiaoDich.isSuccess()) {
            ReceiveKhoTonKhoBienNhan phieuThu = ketQuaGiaoDich.valueOrThrow();
            logSuccessAudit(command, phieuThu.idPhieuThu());
        }

        return ketQuaGiaoDich;
    }

    private static KetQua<ReceiveKhoTonKhoBienNhan> validate(ReceiveKhoTonKhoCommand command) {
        if (command == null) {
            return KetQua.failure("INVALID_INPUT", "Lệnh nhập kho không được để trống.");
        }
        if (command.idKho() <= 0) {
            return KetQua.failure("INVALID_INPUT", "Mã kho không hợp lệ.");
        }
        if (command.idNhaCungCap() <= 0) {
            return KetQua.failure("INVALID_INPUT", "Mã nhà cung cấp không hợp lệ.");
        }
        if (command.soPhieuNhap() == null || command.soPhieuNhap().isBlank()) {
            return KetQua.failure("INVALID_INPUT", "Số phiếu nhập không được để trống.");
        }
        if (command.cacMatHang() == null || command.cacMatHang().isEmpty()) {
            return KetQua.failure("INVALID_INPUT", "Danh sách mặt hàng nhập kho không được để trống.");
        }
        for (TonKhoBienNhanMatHangDauVao phanTu : command.cacMatHang()) {
            if (phanTu == null) {
                return KetQua.failure("INVALID_INPUT", "Mặt hàng nhập kho không hợp lệ.");
            }
            if (phanTu.idMatHang() <= 0) {
                return KetQua.failure("INVALID_INPUT", "Mã mặt hàng không hợp lệ.");
            }
            if (phanTu.soLo() == null || phanTu.soLo().isBlank()) {
                return KetQua.failure("INVALID_INPUT", "Số lô không được để trống.");
            }
            if (phanTu.hanSuDung() == null) {
                return KetQua.failure("INVALID_INPUT", "Hạn sử dụng không được để trống.");
            }
            if (phanTu.soLuong() == null || phanTu.soLuong().compareTo(BigDecimal.ZERO) <= 0) {
                return KetQua.failure("INVALID_INPUT", "Số lượng nhập phải lớn hơn 0.");
            }
            if (phanTu.hanSuDung().isBefore(LocalDate.now())) {
                return KetQua.failure("EXPIRED_BATCH", "Không thể nhập lô hàng đã hết hạn sử dụng.");
            }
        }
        return null;
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) {
        return phamViDuLieu(context, "KHO", HanhDongQuyen.NHAN_KHO).isPresent();
    }

    private KetQua<ReceiveKhoTonKhoBienNhan> deny(
            ReceiveKhoTonKhoCommand command,
            KiemToanLyDoMa reasonCode) {
        PhanQuyenNguCanh nguCanh = command != null ? command.nguCanhPhanQuyen() : null;
        KiemToanTacNhanNguCanh kiemToanNguoiThucHien = command != null ? command.nguCanhTacNhanKiemToan() : null;

        Integer nguoiThucHienMaNhanVien = nguCanh != null && nguCanh.idNhanVien() > 0 ? nguCanh.idNhanVien()
                : (kiemToanNguoiThucHien != null && kiemToanNguoiThucHien.idNhanVien() > 0 ? kiemToanNguoiThucHien.idNhanVien() : null);
        Integer maVaiTro = nguCanh != null && nguCanh.idVaiTro() > 0 ? nguCanh.idVaiTro()
                : (kiemToanNguoiThucHien != null && kiemToanNguoiThucHien.idVaiTro() > 0 ? kiemToanNguoiThucHien.idVaiTro() : null);
        String maVaiTro2 = nguCanh != null && nguCanh.maVaiTro() != null && !nguCanh.maVaiTro().isBlank()
                ? nguCanh.maVaiTro()
                : (kiemToanNguoiThucHien != null ? kiemToanNguoiThucHien.maVaiTro() : null);
        if ((maVaiTro == null) != (maVaiTro2 == null)) {
            maVaiTro = null;
            maVaiTro2 = null;
        }
        Integer maCoSo = nguCanh != null && nguCanh.idCoSo() > 0 ? nguCanh.idCoSo()
                : (kiemToanNguoiThucHien != null && kiemToanNguoiThucHien.idCoSo() > 0 ? kiemToanNguoiThucHien.idCoSo() : null);
        Integer maKhoa = nguCanh != null && nguCanh.idKhoa() > 0 ? nguCanh.idKhoa()
                : (kiemToanNguoiThucHien != null && kiemToanNguoiThucHien.idKhoa() > 0 ? kiemToanNguoiThucHien.idKhoa() : null);
        String maMayTram = kiemToanNguoiThucHien != null ? kiemToanNguoiThucHien.idMayTram() : null;
        UUID maLienKet = kiemToanNguoiThucHien != null && kiemToanNguoiThucHien.maTuongQuan() != null ? kiemToanNguoiThucHien.maTuongQuan()
                : (nguCanh != null && nguCanh.idPhien() != null ? nguCanh.idPhien() : UUID.randomUUID());

        try {
            kiemToanThanhVien.recordDocLap(new HeThongKiemToanNhapLieu(
                    nguoiThucHienMaNhanVien,
                    maVaiTro,
                    maVaiTro2,
                    maCoSo,
                    maKhoa,
                    KiemToanHanhDongMa.AUTH_ACCESS_DENIED,
                    null,
                    null,
                    KiemToanKetQua.DENIED,
                    reasonCode,
                    Instant.now(),
                    maMayTram,
                    maLienKet));
        } catch (RuntimeException ignored) {
            // Yêu cầu vẫn bị từ chối ngay cả khi ghi kiểm toán thất bại.
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không có quyền thực hiện nhập kho.");
    }

    private void logSuccessAudit(ReceiveKhoTonKhoCommand command, int receiptId) {
        GhiNhatKyKiemToan.appendIndependent(kiemToanThanhVien, command.nguCanhPhanQuyen(), command.nguCanhTacNhanKiemToan(),
                KiemToanHanhDongMa.INV_RECEIPT_CREATED, KiemToanTaiNguyenLoai.INVENTORY_RECEIPT,
                receiptId > 0 ? receiptId : 1, KiemToanKetQua.SUCCESS, null);
    }
}
