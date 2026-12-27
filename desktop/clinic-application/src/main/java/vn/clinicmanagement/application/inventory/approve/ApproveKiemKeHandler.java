package vn.clinicmanagement.application.inventory.approve;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.inventory.dto.KiemKeDieuChinhDongDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiKiemKe;
import vn.clinicmanagement.domain.inventory.KiemKe;
import vn.clinicmanagement.domain.inventory.KiemKeDem;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class ApproveKiemKeHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<ApproveKiemKeCommand, ApproveKiemKeBienNhan> {
    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public ApproveKiemKeHandler(
            IKhoRepository inventoryRepository,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit) {
        this.tonKhoKhoLuuTruThanhVien = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<ApproveKiemKeBienNhan> handle(ApproveKiemKeCommand command) {
        if (command == null || command.idKiemKe() <= 0 || command.idNguoiDuyet() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin phê duyệt kiểm kê không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (!duocPhep(nguCanh, "KHO", HanhDongQuyen.DUYET_KIEM_KE)
                || !duocPhep(nguCanh, "KHO", HanhDongQuyen.DIEU_CHINH_TON)
                || command.idNguoiDuyet() != nguCanh.idNhanVien()) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        Optional<KiemKe> stocktakeOpt = tonKhoKhoLuuTruThanhVien.findPhieuKiemKeTheoId(command.idKiemKe());
        if (stocktakeOpt.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy phiếu kiểm kê.");
        }

        KiemKe stocktake = stocktakeOpt.get();
        if (stocktake.getTrangThai() != TrangThaiKiemKe.MOI_TAO && stocktake.getTrangThai() != TrangThaiKiemKe.DA_NOP) {
            return KetQua.failure("INVALID_STATE", "Phiếu kiểm kê đã được duyệt hoặc bị hủy trước đó.");
        }

        KetQua<ApproveKiemKeBienNhan> ketQuaGiaoDich = quanLyGiaoDichThanhVien.inTransaction(() -> {
            stocktake.approve();
            stocktake.markAsUpdated(command.idNguoiDuyet());
            List<KiemKeDieuChinhDongDTO> cacDieuChinh = new ArrayList<>();
            if (stocktake.getCounts() != null) {
                for (KiemKeDem soLuong : stocktake.getCounts()) {
                    if (soLuong == null) continue;
                    Optional<TonKho> loTuyChon = tonKhoKhoLuuTruThanhVien.findLoTheoId(soLuong.getMaTonKho());
                    if (loTuyChon.isPresent()) {
                        TonKho lo = loTuyChon.get();
                        lo.setSoLuongTon(soLuong.getSoLuongThucTe());
                        lo.markAsUpdated(command.idNguoiDuyet());
                        tonKhoKhoLuuTruThanhVien.saveTonKho(lo);
                        cacDieuChinh.add(new KiemKeDieuChinhDongDTO(
                                lo.getId() == null ? 0 : lo.getId(),
                                soLuong.getSoLuongSoSach(),
                                soLuong.getSoLuongThucTe(),
                                soLuong.getChenhLech()));
                    }
                }
            }
            tonKhoKhoLuuTruThanhVien.savePhieuKiemKe(stocktake);
            return KetQua.success(new ApproveKiemKeBienNhan(
                    stocktake.getId() == null ? command.idKiemKe() : stocktake.getId(),
                    cacDieuChinh.size(),
                    cacDieuChinh));
        });

        if (ketQuaGiaoDich.isFailure()) {
            return ketQuaGiaoDich;
        }

        kiemToanThanhVien.recordDocLap(new HeThongKiemToanNhapLieu(
                nguCanh.idNhanVien(),
                nguCanh.idVaiTro(),
                nguCanh.maVaiTro(),
                nguCanh.idCoSo(),
                nguCanh.idKhoa(),
                KiemToanHanhDongMa.INV_STOCKTAKE_APPROVED,
                KiemToanTaiNguyenLoai.STOCKTAKE,
                stocktake.getId(),
                KiemToanKetQua.SUCCESS,
                null,
                Instant.now(),
                command.nguCanhTacNhanKiemToan() == null ? null : command.nguCanhTacNhanKiemToan().idMayTram(),
                command.nguCanhTacNhanKiemToan() == null
                        ? nguCanh.idPhien()
                        : command.nguCanhTacNhanKiemToan().maTuongQuan()));

        return ketQuaGiaoDich;
    }

    private KetQua<ApproveKiemKeBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        boolean hopLeNguCanh = context != null && context.isValid();
        kiemToanThanhVien.recordDocLap(new HeThongKiemToanNhapLieu(
                hopLeNguCanh ? context.idNhanVien() : null,
                hopLeNguCanh ? context.idVaiTro() : null,
                hopLeNguCanh ? context.maVaiTro() : null,
                hopLeNguCanh ? context.idCoSo() : null,
                hopLeNguCanh ? context.idKhoa() : null,
                KiemToanHanhDongMa.AUTH_ACCESS_DENIED,
                null,
                null,
                KiemToanKetQua.DENIED,
                KiemToanLyDoMa.AUTH_FORBIDDEN,
                Instant.now(),
                actor == null ? null : actor.idMayTram(),
                actor == null ? UUID.randomUUID() : actor.maTuongQuan()));
        return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền phê duyệt kiểm kê kho.");
    }
}
