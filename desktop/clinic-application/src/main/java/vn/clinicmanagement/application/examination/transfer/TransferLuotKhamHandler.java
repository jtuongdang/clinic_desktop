package vn.clinicmanagement.application.examination.transfer;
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
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class TransferLuotKhamHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<TransferLuotKhamCommand, TransferLuotKhamBienNhan> {
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final IPhongKhamRepository phongKhoLuuTruThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public TransferLuotKhamHandler(ILuotKhamRepository visitRepository,
                                IPhongKhamRepository roomRepository,
                                ITransactionBoundary transactions,
                                IKiemToanWriteRepository audit) {
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.phongKhoLuuTruThanhVien = Objects.requireNonNull(roomRepository, "roomRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<TransferLuotKhamBienNhan> handle(TransferLuotKhamCommand command) {
        if (command == null || command.idLuotKham() <= 0 || command.idPhongDichDen() <= 0) {
            return KetQua.failure("COMMAND_INVALID", "Yêu cầu chuyển phòng không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.context() != null ? command.context() : command.nguCanhPhanQuyen();
        if (!phamViDuLieu(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA).isPresent()) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan(), KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        TransferLyDoMa maLyDo = command.maLyDo();

        if (nguCanh == null || !nguCanh.isValid() || maLyDo == null
                || (!maLyDo.isEligibleRole(nguCanh.maVaiTro())
                    && !("ADMIN".equals(nguCanh.maVaiTro()) && duocPhep(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.THAO_TAC_TOAN_CO_SO)))) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan(), KiemToanLyDoMa.AUTH_FORBIDDEN);
        }

        Optional<LuotKham> luotKhamTuyChon = luotKhamKhoLuuTruThanhVien2.findTheoId(command.idLuotKham());
        if (luotKhamTuyChon.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }
        LuotKham luotKham = luotKhamTuyChon.get();

        if (!isVisitInScope(nguCanh, luotKham, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA)) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan(), KiemToanLyDoMa.SCOPE_MISMATCH);
        }
        if (luotKham.isEmrLocked()) return KetQua.failure("EMR_LOCKED", "Bệnh án đã khóa, không thể chuyển phòng.");
        if (!duocPhep(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA) && luotKham.getMaBacSi() != null
                && luotKham.getMaBacSi() != nguCanh.idNhanVien()) {
            return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ phụ trách mới có quyền chuyển phòng khám.");
        }
        if (luotKham.getTrangThai() == TrangThaiLuotKham.CHO_CLS) {
            return KetQua.failure("WAITING_CLS", "Lượt khám đang chờ cận lâm sàng. Vui lòng xử lý các chỉ định trước khi chuyển phòng.");
        }
        if (luotKham.isDeleted() || (luotKham.getTrangThai() != TrangThaiLuotKham.CHO_KHAM && !luotKham.isActiveExamination())) {
            return KetQua.failure("INVALID_STATE", "Lượt khám không ở trạng thái có thể chuyển phòng.");
        }

        Optional<PhongKham> phongTuyChon = phongKhoLuuTruThanhVien.findTheoId(command.idPhongDichDen());
        if (phongTuyChon.isEmpty()) {
            return KetQua.failure("ROOM_UNAVAILABLE", "Phòng khám đích không hợp lệ hoặc không hoạt động.");
        }
        PhongKham dichPhong = phongTuyChon.get();
        if (!dichPhong.isHoatDong() || dichPhong.isDeleted()
                || dichPhong.getKhoa() == null
                || dichPhong.getKhoa().getId() == null
                || dichPhong.getKhoa().getId() <= 0
                || dichPhong.getMaKhoa() != dichPhong.getKhoa().getId()
                || !dichPhong.getKhoa().isHoatDong() || dichPhong.getKhoa().isDeleted()
                || dichPhong.getKhoa().getCoSo() == null
                || dichPhong.getKhoa().getCoSo().getId() == null
                || dichPhong.getKhoa().getCoSo().getId() != nguCanh.idCoSo()) {
            return KetQua.failure("ROOM_UNAVAILABLE", "Phòng khám đích không hợp lệ hoặc không hoạt động.");
        }

        if (luotKham.getMaPhongKham() != null && luotKham.getMaPhongKham().intValue() == command.idPhongDichDen()) {
            return KetQua.failure("SAME_ROOM", "Phòng khám đích trùng với phòng khám hiện tại.");
        }

        int truocMaPhong = luotKham.getMaPhongKham() != null ? luotKham.getMaPhongKham() : 0;
        int dichMaKhoa = dichPhong.getKhoa().getId();
        int truocMaKhoa = luotKham.getMaKhoa();
        Integer truocPhong = luotKham.getMaPhongKham();
        var truocKhoa = luotKham.getKhoa();
        var truocPhongThucThe = luotKham.getPhongKham();
        String lyDoTruoc = luotKham.getLyDoChuyenTuyen();
        var truocBacSi = luotKham.getMaBacSi();
        var truocBacSiThucThe = luotKham.getBacSi();
        var trangThaiTruoc = luotKham.getTrangThai();
        var truocHuong = luotKham.getHuongXuTri();
        var truocBatDau = luotKham.getThoiGianBatDauKham();
        var truocKetThuc = luotKham.getThoiGianKetThucKham();
        var truocTaiKham = luotKham.getNgayHenTaiKham();
        KetQua<TransferLuotKhamBienNhan> ketQua;
        try {
            ketQua = quanLyGiaoDichThanhVien.inTransaction(() -> {
                try {
                    luotKham.setMaKhoa(dichMaKhoa);
                    luotKham.setMaPhongKham(command.idPhongDichDen());
                    luotKham.setKhoa(dichPhong.getKhoa());
                    luotKham.setPhongKham(dichPhong);
                    luotKham.setMaBacSi(null);
                    luotKham.setBacSi(null);
                    luotKham.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
                    luotKham.setHuongXuTri(vn.clinicmanagement.domain.common.enums.HuongXuTri.CHUYEN_CHUYEN_KHOA);
                    luotKham.setThoiGianBatDauKham(null);
                    luotKham.setThoiGianKetThucKham(null);
                    luotKham.setNgayHenTaiKham(null);
                    applyTransferReason(luotKham, maLyDo, command.ghiChuChuyen());
                    luotKhamKhoLuuTruThanhVien2.capNhat(luotKham);

                    kiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(
                            nguCanh.idNhanVien(),
                            nguCanh.idVaiTro(),
                            nguCanh.maVaiTro(),
                            nguCanh.idCoSo(),
                            dichMaKhoa,
                            KiemToanHanhDongMa.VISIT_TRANSFERRED,
                            KiemToanTaiNguyenLoai.VISIT,
                            command.idPhongDichDen(),
                            KiemToanKetQua.SUCCESS,
                            null,
                            Instant.now(),
                            command.nguCanhTacNhanKiemToan() != null ? command.nguCanhTacNhanKiemToan().idMayTram() : null,
                            command.nguCanhTacNhanKiemToan() != null ? command.nguCanhTacNhanKiemToan().maTuongQuan() : UUID.randomUUID()));

                    return KetQua.success(new TransferLuotKhamBienNhan(
                            luotKham.getId() != null ? luotKham.getId() : command.idLuotKham(),
                            truocMaPhong,
                            command.idPhongDichDen(),
                            maLyDo,
                            command.ghiChuChuyen()));
                } catch (RuntimeException ex) {
                    return KetQua.failure("TRANSFER_FAILED", "Không thể hoàn tất chuyển phòng khám: " + ex.getMessage());
                }
            });
        } catch (RuntimeException ex) {
            ketQua = KetQua.failure("TRANSFER_FAILED", "Không thể hoàn tất chuyển phòng khám. Vui lòng tải lại và thử lại.");
        }
        if (ketQua == null || ketQua.isFailure()) {
            // JDBC rolls back storage; restore the loaded entity too (including in-memory repositories).
            luotKham.setMaKhoa(truocMaKhoa);
            luotKham.setMaPhongKham(truocPhong);
            luotKham.setKhoa(truocKhoa);
            luotKham.setPhongKham(truocPhongThucThe);
            luotKham.setLyDoChuyenTuyen(lyDoTruoc);
            luotKham.setMaBacSi(truocBacSi);
            luotKham.setBacSi(truocBacSiThucThe);
            luotKham.setTrangThai(trangThaiTruoc);
            luotKham.setHuongXuTri(truocHuong);
            luotKham.setThoiGianBatDauKham(truocBatDau);
            luotKham.setThoiGianKetThucKham(truocKetThuc);
            luotKham.setNgayHenTaiKham(truocTaiKham);
        }
        return ketQua != null ? ketQua : KetQua.failure("TRANSFER_FAILED", "Không nhận được kết quả chuyển phòng khám.");
    }

    private static void applyTransferReason(LuotKham visit, TransferLyDoMa reasonCode, String transferNote) {
        String lyDoDaDinhDang = reasonCode.name();
        if (transferNote != null && !transferNote.isBlank()) {
            lyDoDaDinhDang += ": " + transferNote.trim();
        }
        String lyDoHienTai = visit.getLyDoChuyenTuyen();
        if (lyDoHienTai == null || lyDoHienTai.isBlank()) {
            visit.setLyDoChuyenTuyen(lyDoDaDinhDang);
        } else {
            visit.setLyDoChuyenTuyen(lyDoHienTai + "; " + lyDoDaDinhDang);
        }
    }

    private KetQua<TransferLuotKhamBienNhan> deny(PhanQuyenNguCanh context,
                                              KiemToanTacNhanNguCanh auditActor,
                                              KiemToanLyDoMa reasonCode) {
        if (context != null && context.isValid()) {
            GhiNhatKyKiemToan.appendDenied(kiemToanThanhVien, context, auditActor, null, null, reasonCode);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép thực hiện chuyển phòng khám.");
    }
}
