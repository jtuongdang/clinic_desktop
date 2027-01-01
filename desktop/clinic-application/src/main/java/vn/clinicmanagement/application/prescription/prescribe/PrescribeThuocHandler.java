package vn.clinicmanagement.application.prescription.prescribe;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.prescription.DonThuocMatHangDauVao;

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
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.LamSangThuocAnToanDichVu;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.prescription.valueobjects.LieuDungThuoc;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public final class PrescribeThuocHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<PrescribeThuocCommand, PrescribeThuocBienNhan> {
    private static final AtomicInteger MA_TONG_HOP_DON_THUOC = new AtomicInteger(Integer.MAX_VALUE);

    private final IDonThuocRepository donThuocKhoLuuTruThanhVien;
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final IBenhNhanRepository benhNhanKhoLuuTruThanhVien2;
    private final IKhoRepository tonKhoKhoLuuTruThanhVien;
    private final LamSangThuocAnToanDichVu anToanThuocDichVu;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    private final DonThuocVienPhiDongBo vienPhiDongBo;

    public PrescribeThuocHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            IBenhNhanRepository patientRepository,
            IKhoRepository inventoryRepository,
            LamSangThuocAnToanDichVu drugSafetyService,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit) {
        this(prescriptionRepository, visitRepository, patientRepository, inventoryRepository,
                drugSafetyService, transactions, audit, null);
    }

    public PrescribeThuocHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            IBenhNhanRepository patientRepository,
            IKhoRepository inventoryRepository,
            LamSangThuocAnToanDichVu drugSafetyService,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit,
            DonThuocVienPhiDongBo billingSync) {
        this.donThuocKhoLuuTruThanhVien = Objects.requireNonNull(prescriptionRepository, "prescriptionRepository");
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.benhNhanKhoLuuTruThanhVien2 = Objects.requireNonNull(patientRepository, "patientRepository");
        this.tonKhoKhoLuuTruThanhVien = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        this.anToanThuocDichVu = Objects.requireNonNull(drugSafetyService, "drugSafetyService");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
        this.vienPhiDongBo = billingSync;
    }

    @Override
    public KetQua<PrescribeThuocBienNhan> handle(PrescribeThuocCommand command) {
        if (command == null || command.idLuotKham() <= 0 || command.idBacSi() <= 0 || command.idCoSo() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin kê đơn không hợp lệ.");
        }
        if (command.cacMatHang() == null || command.cacMatHang().isEmpty()) {
            return KetQua.failure("VALIDATION_ERROR", "Đơn thuốc phải có ít nhất một loại thuốc.");
        }
        for (DonThuocMatHangDauVao phanTu : command.cacMatHang()) {
            if (phanTu == null || phanTu.idMatHang() <= 0 || phanTu.soLuongKe() == null
                    || phanTu.soLuongKe().compareTo(BigDecimal.ZERO) <= 0) {
                return KetQua.failure("VALIDATION_ERROR", "Chi tiết thuốc kê đơn không hợp lệ.");
            }
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (phamViDuLieu(nguCanh, "DON_THUOC", HanhDongQuyen.TAO).isEmpty()) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.findTheoId(command.idLuotKham());
        if (ketQuaLuotKham.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }

        LuotKham luotKham = ketQuaLuotKham.get();
        if (!isVisitInScope(nguCanh, luotKham, "DON_THUOC", HanhDongQuyen.TAO)) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }
        if (!duocPhep(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA)
                && luotKham.getMaBacSi() != null && luotKham.getMaBacSi() != command.idBacSi()) {
            return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ phụ trách mới có quyền kê đơn thuốc.");
        }
        if (luotKham.isEmrLocked()) {
            return KetQua.failure("EMR_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể kê đơn thuốc.");
        }
        if (!luotKham.isActiveExamination()) {
            return KetQua.failure("INVALID_STATE", "Chỉ có thể kê đơn khi lượt khám đang diễn ra.");
        }

        Optional<BenhNhan> ketQuaBenhNhan = benhNhanKhoLuuTruThanhVien2.findTheoId(luotKham.getMaBenhNhan());
        if (ketQuaBenhNhan.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy bệnh nhân.");
        }
        BenhNhan benhNhan = ketQuaBenhNhan.get();

        List<MatHang> cacPhanTuDaXacDinh = new ArrayList<>(command.cacMatHang().size());
        for (DonThuocMatHangDauVao phanTuDauVao : command.cacMatHang()) {
            Optional<MatHang> ketQuaPhanTu = tonKhoKhoLuuTruThanhVien.findMatHangTheoId(phanTuDauVao.idMatHang());
            if (ketQuaPhanTu.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy thuốc.");
            }
            cacPhanTuDaXacDinh.add(ketQuaPhanTu.get());
        }

        napDiUngDaBiet(benhNhan);
        List<LamSangThuocAnToanDichVu.SafetyWarning> cacCanhBao = new ArrayList<>(
                anToanThuocDichVu.evaluatePrescriptionSafety(benhNhan, cacPhanTuDaXacDinh));
        boolean diUng = !cacCanhBao.isEmpty();
        cacCanhBao.addAll(anToanThuocDichVu.findTrungHoatChat(cacPhanTuDaXacDinh));
        String noiDung = cacCanhBao.stream().map(LamSangThuocAnToanDichVu.SafetyWarning::warningMessage)
                .distinct().collect(java.util.stream.Collectors.joining("\n"));
        if (!cacCanhBao.isEmpty() && !command.ghiDeCanhBaoDiUng()) {
            return KetQua.failure(diUng ? "ALLERGY_WARNING" : "DUPLICATE_DRUG_WARNING", noiDung);
        }
        PrescribeThuocCommand daXacNhan = cacCanhBao.isEmpty() ? command : command.withGhiChuCanhBao(noiDung);

        return quanLyGiaoDichThanhVien.inTransaction(() -> createPrescription(daXacNhan, nguCanh, luotKham, cacPhanTuDaXacDinh));
    }

    /** Hồ sơ đọc từ database không kèm tiền sử, nên phải nạp riêng trước khi đối chiếu. */
    private void napDiUngDaBiet(BenhNhan benhNhan) {
        if (benhNhan.getId() == null) return;
        List<String> daBiet = benhNhanKhoLuuTruThanhVien2.getDiUngDaBiet(benhNhan.getId());
        if (daBiet == null || daBiet.isEmpty()) return;
        List<vn.clinicmanagement.domain.patient.TienSuBenh> tienSu = new ArrayList<>(
                benhNhan.getTienSuBenhs() == null ? List.of() : benhNhan.getTienSuBenhs());
        for (String moTa : daBiet) {
            var dong = new vn.clinicmanagement.domain.patient.TienSuBenh();
            dong.setMaBenhNhan(benhNhan.getId());
            dong.setLoaiTienSu(vn.clinicmanagement.domain.common.enums.LoaiTienSu.DI_UNG);
            dong.setMoTa(moTa);
            tienSu.add(dong);
        }
        benhNhan.setTienSuBenhs(tienSu);
    }

    private KetQua<PrescribeThuocBienNhan> createPrescription(
            PrescribeThuocCommand command,
            PhanQuyenNguCanh context,
            LuotKham visit,
            List<MatHang> resolvedItems) {
        DonThuoc donThuoc = new DonThuoc();
        donThuoc.setMaLuotKham(visit.getId());
        donThuoc.setMaBacSi(command.idBacSi());
        donThuoc.setMaCoSo(command.idCoSo());
        donThuoc.setMaKhoXuat(command.idKho());
        donThuoc.setGhiChu(command.ghiChu() != null ? command.ghiChu() : "");
        donThuoc.setLoiDanDonThuoc(command.loiDanDonThuoc() != null ? command.loiDanDonThuoc() : "");
        donThuoc.setTrangThai(TrangThaiDonThuoc.TAM);
        donThuoc.setNgayKe(LocalDateTime.now());

        BigDecimal soTienTong = BigDecimal.ZERO;
        List<ChiTietDonThuoc> cacChiTiet = new ArrayList<>(command.cacMatHang().size());
        for (int chiSo = 0; chiSo < command.cacMatHang().size(); chiSo++) {
            DonThuocMatHangDauVao phanTuDauVao = command.cacMatHang().get(chiSo);
            BigDecimal donGia = phanTuDauVao.donGiaKe() != null ? phanTuDauVao.donGiaKe() : BigDecimal.ZERO;
            ChiTietDonThuoc chiTiet = new ChiTietDonThuoc();
            chiTiet.setMaItem(phanTuDauVao.idMatHang());
            chiTiet.setSoLuongKe(phanTuDauVao.soLuongKe());
            chiTiet.setDonGiaKe(donGia);
            chiTiet.updateLieuDung(new LieuDungThuoc(
                    phanTuDauVao.duongDung(), phanTuDauVao.lieuDung(), phanTuDauVao.tanSuat(), phanTuDauVao.soNgay(),
                    phanTuDauVao.sang(), phanTuDauVao.trua(), phanTuDauVao.chieu(), phanTuDauVao.toi(), phanTuDauVao.huongDan()));
            chiTiet.setDonThuoc(donThuoc);
            chiTiet.setItem(resolvedItems.get(chiSo));
            cacChiTiet.add(chiTiet);
            soTienTong = soTienTong.add(chiTiet.getThanhTienVO().getAmount());
        }
        donThuoc.setChiTietDonThuocs(cacChiTiet);

        donThuocKhoLuuTruThanhVien.them(donThuoc);
        if (donThuoc.getId() == null) {
            donThuoc.setId(MA_TONG_HOP_DON_THUOC.getAndUpdate(
                    current -> current > 1 ? current - 1 : Integer.MAX_VALUE));
        }

        if (vienPhiDongBo != null) {
            boolean luotKhamCoBhyt = visit.getDoiTuongKham() == vn.clinicmanagement.domain.common.enums.DoiTuongKham.BHYT;
            var synced = vienPhiDongBo.syncPrescriptionCharges(donThuoc, luotKhamCoBhyt, 0,
                    context.idNhanVien(), command.idCoSo());
            if (synced.isFailure()) {
                var err = synced.getError().orElseThrow();
                return KetQua.failure(err.ma(), err.thongDiep());
            }
        }

        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, context, command.nguCanhTacNhanKiemToan(),
                KiemToanHanhDongMa.RX_CREATED, KiemToanTaiNguyenLoai.PRESCRIPTION, donThuoc.getId());

        return KetQua.success(new PrescribeThuocBienNhan(
                donThuoc.getId(),
                visit.getId(),
                cacChiTiet.size(),
                soTienTong,
                donThuoc.getTrangThai(),
                donThuoc.getNgayKe()));
    }

    private KetQua<PrescribeThuocBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return KiemTraQuyen.deny(kiemToanThanhVien, context, actor,
                "AUTH_ACCESS_DENIED", "Không được phép kê đơn thuốc trong phiên hiện tại.");
    }
}
