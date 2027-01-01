package vn.clinicmanagement.application.examination.complete;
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
import vn.clinicmanagement.domain.common.exceptions.EMRDaKhoaNgoaiLe;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import vn.clinicmanagement.application.examination.interfaces.ITiepNhanDieuTriRepository;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.facility.Khoa;

import java.util.List;
import java.util.function.Function;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class CompleteKhamHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<CompleteKhamCommand, CompleteKhamBienNhan> {
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    private final Function<PhanQuyenNguCanh, List<Khoa>> cacKhoaThanhVien;
    private final ITiepNhanDieuTriRepository cacTiepNhanDieuTri;

    public CompleteKhamHandler(ILuotKhamRepository visitRepository,
                               ITransactionBoundary transactions,
                               IKiemToanWriteRepository audit) {
        this(visitRepository, transactions, audit, context -> List.of());
    }

    public CompleteKhamHandler(ILuotKhamRepository visitRepository, ITransactionBoundary transactions,
            IKiemToanWriteRepository audit, Function<PhanQuyenNguCanh, List<Khoa>> departments) {
        this(visitRepository, transactions, audit, departments, null);
    }

    public CompleteKhamHandler(ILuotKhamRepository visitRepository, ITransactionBoundary transactions,
            IKiemToanWriteRepository audit, Function<PhanQuyenNguCanh, List<Khoa>> departments,
            ITiepNhanDieuTriRepository intakes) {
        this.cacTiepNhanDieuTri = intakes;
        this.cacKhoaThanhVien = Objects.requireNonNull(departments);
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<CompleteKhamBienNhan> handle(CompleteKhamCommand command) {
        if (command == null || command.idLuotKham() <= 0 || command.idBacSi() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin kết thúc khám không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (!phamViDuLieu(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.HOAN_TAT_KHAM).isPresent()) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.findTheoId(command.idLuotKham());
            if (ketQuaLuotKham.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham luotKham = ketQuaLuotKham.get();
            if (!isVisitInScope(nguCanh, luotKham, "BENH_AN_DIEN_TU", HanhDongQuyen.HOAN_TAT_KHAM)) {
                return deny(nguCanh, command.nguCanhTacNhanKiemToan());
            }
            if (!duocPhep(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA)
                    && luotKham.getMaBacSi() != null
                    && luotKham.getMaBacSi() != command.idBacSi()) {
                return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ phụ trách mới có quyền kết thúc lượt khám.");
            }

            if (luotKham.isEmrLocked()) {
                return KetQua.failure("INVALID_STATE", new EMRDaKhoaNgoaiLe(command.idLuotKham()).getMessage());
            }
            if (luotKham.getTrangThai() == TrangThaiLuotKham.CHO_CLS && command.huongXuTri() != HuongXuTri.BO_KHAM) {
                return KetQua.failure("WAITING_CLS", "Lượt khám đang chờ cận lâm sàng. Vui lòng xử lý các chỉ định trước khi kết thúc khám.");
            }
            HuongXuTri huong = command.huongXuTri() != null ? command.huongXuTri() : luotKham.getHuongXuTri();
            if (huong != HuongXuTri.BO_KHAM && !luotKhamKhoLuuTruThanhVien2.daCoChanDoan(command.idLuotKham())) {
                return KetQua.failure("DIAGNOSIS_REQUIRED", "Cần ghi chẩn đoán trước khi kết thúc khám.");
            }
            if (huong == HuongXuTri.CAP_GIAY_TO) {
                return KetQua.failure("UNSUPPORTED_DISPOSITION", "Chức năng cấp giấy tờ chưa được triển khai.");
            }
            if (command.ketQuaDieuTri() == KetQuaDieuTri.TU_VONG && huong != HuongXuTri.TU_VONG) {
                return KetQua.failure("INCONSISTENT_DISPOSITION", "Kết quả tử vong phải đi cùng hình thức xử trí Tử vong.");
            }
            String dieuTri = null;
            Khoa dichKhoa = null;
            boolean nhapVien = huong == HuongXuTri.NHAP_VIEN_NOI_TRU;
            boolean ngoaiTru = command.huongDieuTri() != null && command.huongDieuTri().startsWith("Điều trị ngoại trú");
            if (nhapVien || ngoaiTru) {
                if (cacTiepNhanDieuTri != null && (luotKham.getMaCoSo() != nguCanh.idCoSo()
                        || (!duocPhep(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA) && luotKham.getMaKhoa() != nguCanh.idKhoa()))) {
                    return KetQua.failure("SCOPE_MISMATCH", "Lượt khám nguồn không thuộc phạm vi làm việc hiện tại.");
                }
                dichKhoa = cacKhoaThanhVien.apply(nguCanh).stream()
                        .filter(k -> k != null && Objects.equals(k.getId(), command.idKhoaDichDen())
                                && k.getMaCoSo() == nguCanh.idCoSo() && k.isHoatDong() && !k.isDeleted())
                        .findFirst().orElse(null);
                if (dichKhoa == null) return KetQua.failure("DEPARTMENT_REQUIRED", "Vui lòng chọn khoa điều trị đang hoạt động trong cơ sở.");
                dieuTri = (nhapVien ? "Nhập viện - " : "Điều trị ngoại trú - ") + dichKhoa.getTenKhoa();
            }
            if (huong == HuongXuTri.CHUYEN_TUYEN_TREN) {
                if (command.noiChuyenDen() == null || command.noiChuyenDen().isBlank()
                        || command.lyDoChuyenTuyen() == null || command.lyDoChuyenTuyen().isBlank()) {
                    return KetQua.failure("REFERRAL_REQUIRED", "Vui lòng nhập cơ sở tiếp nhận và lý do chuyển tuyến.");
                }
                dieuTri = "Chuyển tuyến - " + command.noiChuyenDen().trim();
            }

            // Check transitions before touching fields so a rejected save cannot mutate cached entities.
            try {
                if (huong == HuongXuTri.BO_KHAM) luotKham.cancelByDropOut(command.thoiGianXuTri());
                else luotKham.completeExam(command.thoiGianXuTri());
            } catch (IllegalStateException | EMRDaKhoaNgoaiLe ex) {
                return KetQua.failure("INVALID_STATE", ex.getMessage());
            }
            luotKham.setKetQuaDieuTri(huong == HuongXuTri.TU_VONG ? KetQuaDieuTri.TU_VONG : command.ketQuaDieuTri());
            luotKham.setHuongXuTri(huong);
            luotKham.setLoiDanBacSi(command.loiDanBacSi());
            luotKham.setNgayHenTaiKham(huong == HuongXuTri.TU_VONG || huong == HuongXuTri.BO_KHAM
                    ? null : command.ngayHenTaiKham());
            if (cacTiepNhanDieuTri == null && command.hinhThucDieuTri() != null) {
                luotKham.setHinhThucDieuTri(command.hinhThucDieuTri());
            }
            luotKham.setHuongDieuTri(dieuTri);
            luotKham.setSoNgayNghiHuongBHXH(null);
            if (huong == HuongXuTri.CHUYEN_TUYEN_TREN) luotKham.setLyDoChuyenTuyen(command.lyDoChuyenTuyen().trim());

            luotKhamKhoLuuTruThanhVien2.capNhat(luotKham);
            if (cacTiepNhanDieuTri != null && dichKhoa != null && !cacTiepNhanDieuTri.sendYeuCauTiepNhanDieuTri(command.idLuotKham(), dichKhoa.getId(),
                    nhapVien ? HinhThucDieuTri.NOI_TRU : HinhThucDieuTri.NGOAI_TRU, nguCanh.idNhanVien())) {
                return KetQua.failure("INTAKE_ALREADY_ACCEPTED", "Khoa đích đã tiếp nhận lượt điều trị này.");
            }
            appendSuccessAudit(command.nguCanhTacNhanKiemToan(), nguCanh, command.idLuotKham());
            return KetQua.success(new CompleteKhamBienNhan(
                    luotKham.getId(), luotKham.getTrangThai(), luotKham.getThoiGianKetThucKham()));
        });
    }

    private KetQua<CompleteKhamBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return KiemTraQuyen.deny(kiemToanThanhVien, context, actor,
                "AUTHORIZATION_DENIED", "Không được phép kết thúc khám trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.EMR_COMPLETED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}
