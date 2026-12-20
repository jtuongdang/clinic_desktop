package vn.clinicmanagement.application.examination.add;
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
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.ChanDoan;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class AddChanDoanHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<AddChanDoanCommand, AddChanDoanBienNhan> {
    private static final Set<String> CHAN_DOAN_CAC_LOAI = Set.of("SO_BO", "XAC_DINH", "KEM_THEO", "BIEN_CHUNG");

    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public AddChanDoanHandler(ILuotKhamRepository visitRepository,
                               ITransactionBoundary transactions,
                               IKiemToanWriteRepository audit) {
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<AddChanDoanBienNhan> handle(AddChanDoanCommand command) {
        if (command == null || command.idLuotKham() <= 0 || command.idBacSi() <= 0
                || command.chanDoanDangChu() == null || command.chanDoanDangChu().isBlank()) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin chẩn đoán không hợp lệ.");
        }

        String loaiChanDoan2 = command.loaiChanDoan();
        if (loaiChanDoan2 == null || loaiChanDoan2.isBlank()) {
            loaiChanDoan2 = "XAC_DINH";
        }
        if (!CHAN_DOAN_CAC_LOAI.contains(loaiChanDoan2)) {
            return KetQua.failure("VALIDATION_ERROR", "Loại chẩn đoán không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (!phamViDuLieu(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.TAO).isPresent()) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        String loaiCuoiChanDoan = loaiChanDoan2;
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.findTheoId(command.idLuotKham());
            if (ketQuaLuotKham.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham luotKham = ketQuaLuotKham.get();
            if (!isVisitInScope(nguCanh, luotKham, "BENH_AN_DIEN_TU", HanhDongQuyen.TAO)) {
                return deny(nguCanh, command.nguCanhTacNhanKiemToan());
            }
            if (!duocPhep(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA)
                    && luotKham.getMaBacSi() != null && luotKham.getMaBacSi() != command.idBacSi()) {
                return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ phụ trách mới có quyền thêm chẩn đoán.");
            }
            if (!luotKham.isActiveExamination()
                    && luotKham.getTrangThai() != vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham.HOAN_THANH) {
                return KetQua.failure("INVALID_STATE", "Chỉ có thể thêm chẩn đoán khi lượt khám đang diễn ra.");
            }
            if (luotKham.isEmrLocked()) {
                return KetQua.failure("EMR_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể thêm chẩn đoán.");
            }

            String vanBanDaChuanHoa = command.chanDoanDangChu().trim();
            if (luotKham.getChanDoans() != null) {
                if (command.laChinh()) {
                    for (ChanDoan existing : luotKham.getChanDoans()) {
                        if (!existing.isDeleted() && existing.isLaChinh()
                                && Objects.equals(existing.getMaICD(), command.idICD())
                                && vanBanDaChuanHoa.equalsIgnoreCase(existing.getChanDoanText() != null ? existing.getChanDoanText().trim() : "")
                                && loaiCuoiChanDoan.equals(existing.getLoaiChanDoan())) {
                            return KetQua.success(new AddChanDoanBienNhan(
                                    luotKham.getId(), existing.getChanDoanText(), existing.isLaChinh(),
                                    existing.getLoaiChanDoan(), LocalDateTime.now()));
                        }
                    }
                    for (ChanDoan chanDoan : luotKham.getChanDoans()) {
                        if (chanDoan.isLaChinh()) {
                            chanDoan.setLaChinh(false);
                        }
                    }
                } else if ("KEM_THEO".equals(loaiCuoiChanDoan)) {
                    for (ChanDoan existing : luotKham.getChanDoans()) {
                        if (!existing.isDeleted() && "KEM_THEO".equals(existing.getLoaiChanDoan())) {
                            boolean cungIcd = command.idICD() != null && Objects.equals(existing.getMaICD(), command.idICD());
                            boolean vanBanCung = vanBanDaChuanHoa.equalsIgnoreCase(existing.getChanDoanText() != null ? existing.getChanDoanText().trim() : "");
                            if (cungIcd || vanBanCung) {
                                return KetQua.success(new AddChanDoanBienNhan(
                                        luotKham.getId(), existing.getChanDoanText(), existing.isLaChinh(),
                                        existing.getLoaiChanDoan(), LocalDateTime.now()));
                            }
                        }
                    }
                }
            }

            ChanDoan chanDoan = new ChanDoan();
            chanDoan.setMaLuotKham(luotKham.getId());
            chanDoan.setMaICD(command.idICD());
            chanDoan.setChanDoanText(vanBanDaChuanHoa);
            chanDoan.setLaChinh(command.laChinh());
            chanDoan.setLoaiChanDoan(loaiCuoiChanDoan);
            chanDoan.setLuotKham(luotKham);
            if (luotKham.getChanDoans() == null) {
                luotKham.setChanDoans(new ArrayList<>());
            }
            luotKham.getChanDoans().add(chanDoan);

            luotKhamKhoLuuTruThanhVien2.capNhat(luotKham);
            appendSuccessAudit(command.nguCanhTacNhanKiemToan(), nguCanh, luotKham.getId());
            return KetQua.success(new AddChanDoanBienNhan(
                    luotKham.getId(), chanDoan.getChanDoanText(), chanDoan.isLaChinh(),
                    chanDoan.getLoaiChanDoan(), LocalDateTime.now()));
        });
    }

    private KetQua<AddChanDoanBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return KiemTraQuyen.deny(kiemToanThanhVien, context, actor,
                "AUTHORIZATION_DENIED", "Không được phép thêm chẩn đoán trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.EMR_UPDATED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}
