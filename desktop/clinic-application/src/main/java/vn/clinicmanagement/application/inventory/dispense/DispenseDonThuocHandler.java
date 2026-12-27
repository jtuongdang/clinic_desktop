package vn.clinicmanagement.application.inventory.dispense;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.inventory.dto.DaCapPhatMatHangPhanBoDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.LoaiXuatKho;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.inventory.ChiTietXuatKho;
import vn.clinicmanagement.domain.inventory.FEFOPhanBoDichVu;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.PhieuXuatKho;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class DispenseDonThuocHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<DispenseDonThuocCommand, DispenseDonThuocBienNhan> {


    private final IDonThuocRepository donThuocKhoLuuTruThanhVien;
    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final FEFOPhanBoDichVu fefoDichVuThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    private final DonThuocVienPhiDongBo vienPhiDongBo;

    public DispenseDonThuocHandler(
            IDonThuocRepository prescriptionRepository,
            IKhoRepository inventoryRepository,
            FEFOPhanBoDichVu fefoService,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit) {
        this(prescriptionRepository, inventoryRepository, fefoService, transactions, audit, null);
    }

    public DispenseDonThuocHandler(
            IDonThuocRepository prescriptionRepository,
            IKhoRepository inventoryRepository,
            FEFOPhanBoDichVu fefoService,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit,
            DonThuocVienPhiDongBo billingSync) {
        this.donThuocKhoLuuTruThanhVien = Objects.requireNonNull(prescriptionRepository, "prescriptionRepository");
        this.tonKhoKhoLuuTruThanhVien = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.fefoDichVuThanhVien = Objects.requireNonNull(fefoService, "fefoService");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
        this.vienPhiDongBo = billingSync;
    }

    @Override
    public KetQua<DispenseDonThuocBienNhan> handle(DispenseDonThuocCommand command) {
        if (command == null
                || command.idDonThuoc() <= 0
                || command.idDuocSi() <= 0
                || command.idKho() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin cấp phát thuốc không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        var quyenCapPhat = phamViDuLieu(nguCanh, "DON_THUOC", HanhDongQuyen.CAP_PHAT);
        boolean theoKhoDuocGiao = quyenCapPhat
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHO_DUOC_GIAO::equals).isPresent();
        if ((!theoKhoDuocGiao && !isAuthorized(nguCanh))
                || (theoKhoDuocGiao && (command.idDuocSi() != nguCanh.idNhanVien()
                || !isWarehouseInScope(nguCanh, tonKhoKhoLuuTruThanhVien, command.idKho(), "DON_THUOC", HanhDongQuyen.CAP_PHAT)))) {
            deny(nguCanh, command.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền cấp phát đơn thuốc trong phiên hiện tại.");
        }
        if (nguCanh == null || command.idDuocSi() != nguCanh.idNhanVien()) {
            deny(nguCanh, command.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Người cấp phát phải khớp với nhân viên trong phiên.");
        }

        Optional<DonThuoc> donThuocTuyChon = donThuocKhoLuuTruThanhVien.findTheoId(command.idDonThuoc());
        if (donThuocTuyChon.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy đơn thuốc.");
        }

        DonThuoc donThuoc = donThuocTuyChon.get();
        if (donThuoc.getMaCoSo() != nguCanh.idCoSo()) {
            deny(nguCanh, command.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Đơn thuốc ngoài phạm vi cơ sở.");
        }
        if (donThuoc.getTrangThai() != TrangThaiDonThuoc.DA_DUYET) {
            return KetQua.failure("INVALID_STATE", "Chỉ có thể cấp phát đơn thuốc đã được duyệt.");
        }

        if (vienPhiDongBo != null) {
            var daTraKiemTra = vienPhiDongBo.confirmDonThuocDaThanhToanDeCapPhat(donThuoc, nguCanh.idCoSo());
            if (daTraKiemTra.isFailure()) {
                var err = daTraKiemTra.getError().orElseThrow();
                return KetQua.failure(err.ma(), err.thongDiep());
            }
        }

        Optional<Kho> khoTuyChon = tonKhoKhoLuuTruThanhVien.findKhoTheoId(command.idKho());
        if (khoTuyChon.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy kho dược.");
        }
        if (khoTuyChon.get().getTrangThai() != vn.clinicmanagement.domain.common.enums.TrangThaiKho.HOAT_DONG) {
            return KetQua.failure("WAREHOUSE_INACTIVE", "Kho đã ngừng hoạt động. Tải lại danh sách đơn để lấy kho cấp phát.");
        }
        if (khoTuyChon.get().getMaCoSo() != nguCanh.idCoSo()
                || (!theoKhoDuocGiao && !isWarehouseInScope(
                        nguCanh, tonKhoKhoLuuTruThanhVien, command.idKho(), "KHO", HanhDongQuyen.XUAT_KHO))) {
            deny(nguCanh, command.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Kho cấp phát ngoài phạm vi cơ sở hoặc quyền hiện tại.");
        }

        KetQua<DispenseDonThuocBienNhan> ketQuaGiaoDich = quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (theoKhoDuocGiao && !isWarehouseInScope(nguCanh, tonKhoKhoLuuTruThanhVien,
                    command.idKho(), "DON_THUOC", HanhDongQuyen.CAP_PHAT)) {
                return KetQua.failure("AUTH_ACCESS_DENIED", "Phân công kho không còn hiệu lực.");
            }
            if (!theoKhoDuocGiao && !isWarehouseInScope(
                    nguCanh, tonKhoKhoLuuTruThanhVien, command.idKho(), "KHO", HanhDongQuyen.XUAT_KHO)) {
                return KetQua.failure("AUTH_ACCESS_DENIED", "Kho cấp phát không còn trong phạm vi phiên.");
            }
            List<DaCapPhatMatHangPhanBoDTO> cacPhanBo = new ArrayList<>();
            List<ChiTietXuatKho> chiTietXuatKhos = new ArrayList<>();
            BigDecimal[] tongTienBoChua = new BigDecimal[]{BigDecimal.ZERO};

            List<ChiTietDonThuoc> cacPhanTu = donThuoc.getChiTietDonThuocs() != null
                    ? donThuoc.getChiTietDonThuocs()
                    : List.of();

            for (ChiTietDonThuoc phanTu : cacPhanTu) {
                BigDecimal soLuongKe = phanTu.getSoLuongKe() != null ? phanTu.getSoLuongKe() : BigDecimal.ZERO;
                BigDecimal soLuongDaXuat = phanTu.getSoLuongDaXuat() != null ? phanTu.getSoLuongDaXuat() : BigDecimal.ZERO;
                BigDecimal neededQty = soLuongKe.subtract(soLuongDaXuat);

                if (neededQty.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                List<TonKho> batches = tonKhoKhoLuuTruThanhVien.getDanhSachLoConTon(command.idKho(), phanTu.getMaItem());
                List<FEFOPhanBoDichVu.AllocationLine> cacDongDaPhanBo;
                try {
                    cacDongDaPhanBo = fefoDichVuThanhVien.allocateFefo(batches, neededQty);
                } catch (IllegalStateException ex) {
                    return KetQua.failure("INSUFFICIENT_STOCK", ex.getMessage());
                }

                for (FEFOPhanBoDichVu.AllocationLine alloc : cacDongDaPhanBo) {
                    TonKho tonKho = alloc.batch();
                    BigDecimal laySoLuong = alloc.quantityToTake();
                    tonKho.setSoLuongTon(tonKho.getSoLuongTon().subtract(laySoLuong));
                    tonKhoKhoLuuTruThanhVien.saveTonKho(tonKho);

                    int tonKhoId = tonKho.getId() != null ? tonKho.getId() : 0;
                    cacPhanBo.add(new DaCapPhatMatHangPhanBoDTO(
                            phanTu.getMaItem(),
                            tonKhoId,
                            tonKho.getSoLo(),
                            laySoLuong));

                    BigDecimal donGia = phanTu.getDonGiaKe() != null && phanTu.getDonGiaKe().compareTo(BigDecimal.ZERO) > 0
                            ? phanTu.getDonGiaKe()
                            : (tonKho.getGiaBan() != null ? tonKho.getGiaBan() : BigDecimal.ZERO);
                    tongTienBoChua[0] = tongTienBoChua[0].add(donGia.multiply(laySoLuong));

                    ChiTietXuatKho ctxk = new ChiTietXuatKho();
                    ctxk.setMaItem(phanTu.getMaItem());
                    ctxk.setMaTonKho(tonKhoId);
                    ctxk.setSoLuong(laySoLuong);
                    ctxk.setDonGia(donGia);
                    chiTietXuatKhos.add(ctxk);
                }

                phanTu.setSoLuongDaXuat(phanTu.getSoLuongKe());
            }

            PhieuXuatKho phieuXuat = new PhieuXuatKho();
            phieuXuat.setMaKhoXuat(command.idKho());
            phieuXuat.setLoaiXuat(LoaiXuatKho.BAN_THUOC);
            phieuXuat.setMaDonThuoc(command.idDonThuoc());
            phieuXuat.setTongTien(tongTienBoChua[0]);
            phieuXuat.setChiTiets(chiTietXuatKhos);
            phieuXuat.setSoPhieuXuat("PXK-" + command.idDonThuoc());

            PhieuXuatKho daLuuPhieuXuat = tonKhoKhoLuuTruThanhVien.savePhieuXuatKho(phieuXuat);
            int maXuatKhoPhieuThu = (daLuuPhieuXuat != null && daLuuPhieuXuat.getId() != null)
                    ? daLuuPhieuXuat.getId()
                    : 0;
            String soPhieuXuat = (daLuuPhieuXuat != null && daLuuPhieuXuat.getSoPhieuXuat() != null && !daLuuPhieuXuat.getSoPhieuXuat().isBlank())
                    ? daLuuPhieuXuat.getSoPhieuXuat()
                    : phieuXuat.getSoPhieuXuat();

            donThuoc.setMaKhoXuat(command.idKho());
            donThuoc.completeDispense(command.idDuocSi());
            donThuocKhoLuuTruThanhVien.capNhat(donThuoc);

            return KetQua.success(new DispenseDonThuocBienNhan(
                    command.idDonThuoc(),
                    maXuatKhoPhieuThu,
                    soPhieuXuat,
                    tongTienBoChua[0],
                    cacPhanBo));
        });

        if (ketQuaGiaoDich.isFailure()) {
            return ketQuaGiaoDich;
        }

        DispenseDonThuocBienNhan phieuThu = ketQuaGiaoDich.valueOrThrow();
        int maDonThuoc = donThuoc.getId() != null ? donThuoc.getId() : command.idDonThuoc();
        appendSuccessAudit(nguCanh, command.nguCanhTacNhanKiemToan(), maDonThuoc);
        return KetQua.success(phieuThu);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) { return duocPhep(context, "KHO", HanhDongQuyen.XUAT_KHO); }

    private void deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        GhiNhatKyKiemToan.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void appendSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int prescriptionId) {
        GhiNhatKyKiemToan.appendIndependent(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.RX_DISPENSED, KiemToanTaiNguyenLoai.PRESCRIPTION, prescriptionId,
                KiemToanKetQua.SUCCESS, null);
    }
}
