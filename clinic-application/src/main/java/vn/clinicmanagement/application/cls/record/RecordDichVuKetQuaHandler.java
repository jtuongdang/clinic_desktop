package vn.clinicmanagement.application.cls.record;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository;

import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.application.cls.sync.ClsLuotKhamTrangThaiDongBo;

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
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.valueobjects.KetQuaCanLamSang;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class RecordDichVuKetQuaHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<RecordDichVuKetQuaCommand, RecordDichVuKetQuaBienNhan> {


    private final IChiDinhDichVuRepository dichVuKhoLuuTruThanhVien;
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final IKiemTraPhamViGhiCanLamSang phamViGhi;
    private final ITieuHaoDichVuRepository tieuHaoThanhVien;

    public RecordDichVuKetQuaHandler(
            IChiDinhDichVuRepository serviceRepository,
            IKiemToanWriteRepository auditWritePort) {
        this(serviceRepository, ClsLuotKhamTrangThaiDongBo.RONG_LUOT_KHAM_KHO_LUU_TRU,
                ClsLuotKhamTrangThaiDongBo.TRUC_TIEP_QUAN_LY_GIAO_DICH, auditWritePort);
    }

    public RecordDichVuKetQuaHandler(
            IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository auditWritePort) {
        this(serviceRepository,visitRepository,transactions,auditWritePort,null);
    }

    public RecordDichVuKetQuaHandler(IChiDinhDichVuRepository serviceRepository,ILuotKhamRepository visitRepository,
            ITransactionBoundary transactions,IKiemToanWriteRepository auditWritePort,
            ITieuHaoDichVuRepository consumption) {
        this(serviceRepository, visitRepository, transactions, auditWritePort, consumption, null);
    }

    public RecordDichVuKetQuaHandler(IChiDinhDichVuRepository serviceRepository,ILuotKhamRepository visitRepository,
            ITransactionBoundary transactions,IKiemToanWriteRepository auditWritePort,
            ITieuHaoDichVuRepository consumption, IKiemTraPhamViGhiCanLamSang phamViGhi) {
        this.dichVuKhoLuuTruThanhVien = Objects.requireNonNull(serviceRepository, "serviceRepository");
        this.luotKhamKhoLuuTruThanhVien2 = visitRepository != null ? visitRepository : ClsLuotKhamTrangThaiDongBo.RONG_LUOT_KHAM_KHO_LUU_TRU;
        this.quanLyGiaoDichThanhVien = transactions != null ? transactions : ClsLuotKhamTrangThaiDongBo.TRUC_TIEP_QUAN_LY_GIAO_DICH;
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.phamViGhi = phamViGhi;
        this.tieuHaoThanhVien=consumption;
    }

    public java.util.List<ITieuHaoDichVuRepository.CauHinh> getConsumptionDefinition(PhanQuyenNguCanh context,int orderId){
        return tieuHaoThanhVien == null || !phamViDuLieu(context, "CAN_LAM_SANG", HanhDongQuyen.XEM).isPresent()
                ? java.util.List.of() : tieuHaoThanhVien.getDinhMucVatTuDichVu(context, orderId);
    }

    @Override
    public KetQua<RecordDichVuKetQuaBienNhan> handle(RecordDichVuKetQuaCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh nhập kết quả dịch vụ không được để trống.");
        }
        if (command.idChiDinh() <= 0) {
            return KetQua.failure("INVALID_ORDER", "Mã chỉ định dịch vụ không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhien();
        if (!isAuthorized(nguCanh)
                || (command.duyetCuoi() && !phamViDuLieu(nguCanh, "CAN_LAM_SANG", HanhDongQuyen.DUYET_KET_QUA).isPresent())) {
            emitDeniedAudit(nguCanh, command.nguCanhTacNhanKiemToan(), "Quyền không được phép nhập kết quả dịch vụ.");
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền nhập kết quả kỹ thuật/cận lâm sàng trong phiên hiện tại.");
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (phamViGhi != null && !phamViGhi.hasQuyenGhiNhanKetQuaDichVu(nguCanh, command.idChiDinh())) {
                emitDeniedAudit(nguCanh, command.nguCanhTacNhanKiemToan(), "Quyền không được phép nhập kết quả.");
                return KetQua.failure("AUTH_ACCESS_DENIED", "Không được ghi chỉ định hoặc kết quả ngoài cơ sở/khoa của phiên.");
            }

            Optional<ChiDinhDichVu> chiDinhTuyChon = dichVuKhoLuuTruThanhVien.findTheoId(command.idChiDinh());
            if (chiDinhTuyChon.isEmpty()) {
                return KetQua.failure("ORDER_NOT_FOUND", "Không tìm thấy chỉ định dịch vụ.");
            }
            ChiDinhDichVu chiDinh = chiDinhTuyChon.get();
            if (chiDinh.getTrangThai() == TrangThaiChiDinhDichVu.DA_HUY) {
                return KetQua.failure("ORDER_CANCELLED", "Chỉ định dịch vụ đã bị hủy, không thể nhập kết quả.");
            }
            if (chiDinh.getTrangThai() == TrangThaiChiDinhDichVu.DA_CO_KET_QUA
                    || chiDinh.getTrangThai() == TrangThaiChiDinhDichVu.DA_DUYET_KET_QUA) {
                return KetQua.failure("ORDER_ALREADY_COMPLETED", "Chỉ định dịch vụ đã trả kết quả, không thể nhập lại.");
            }

            boolean xetNghiem = dichVuKhoLuuTruThanhVien.findDichVuTheoId(chiDinh.getMaDichVu())
                    .map(service -> service.getLoaiDichVu() == LoaiDichVu.XET_NGHIEM).orElse(false);
            if (xetNghiem && chiDinh.getTrangThai() != TrangThaiChiDinhDichVu.DANG_THUC_HIEN) {
                return KetQua.failure("ORDER_NOT_EXECUTING", "Cần lấy mẫu và bắt đầu thực hiện trước khi ghi kết quả xét nghiệm.");
            }
            LocalDateTime hienTai = LocalDateTime.now();
            String tongHop = command.tomTatKetQua() != null ? command.tomTatKetQua().trim() : "";
            String ketLuan = command.ketLuan() != null ? command.ketLuan().trim() : "";
            if (tongHop.isEmpty() && command.cacKetQua() != null && !command.cacKetQua().isEmpty()) {
                var hopLe = command.cacKetQua().stream()
                        .filter(i -> i != null && i.giaTri() != null && !i.giaTri().isBlank())
                        .toList();
                if (hopLe.size() == 1) {
                    var duyNhat = hopLe.get(0);
                    String u = duyNhat.donVi() != null && !duyNhat.donVi().isBlank() ? " " + duyNhat.donVi().trim() : "";
                    tongHop = duyNhat.giaTri().trim() + u;
                } else if (!hopLe.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (var it : hopLe) {
                        if (!sb.isEmpty()) sb.append("; ");
                        String u = it.donVi() != null && !it.donVi().isBlank() ? " " + it.donVi().trim() : "";
                        sb.append(it.tenChiSo() != null ? it.tenChiSo().trim() : "").append(": ")
                                .append(it.giaTri().trim()).append(u);
                    }
                    tongHop = sb.toString();
                }
            }
            if (ketLuan.isEmpty() && command.cacKetQua() != null && !command.cacKetQua().isEmpty()) {
                var evals = command.cacKetQua().stream()
                        .filter(i -> i != null && i.danhGia() != null && !i.danhGia().isBlank())
                        .map(i -> i.danhGia().trim())
                        .distinct()
                        .toList();
                if (!evals.isEmpty()) {
                    ketLuan = String.join("; ", evals);
                }
            }
            if (tongHop.isEmpty() && ketLuan.isEmpty()) {
                return KetQua.failure("RESULT_REQUIRED", "Nhập kết quả hoặc kết luận trước khi lưu.");
            }

            String trangThaiTieuHao=command.duyetCuoi() ? "NOT_CONFIGURED" : "NOT_TRIGGERED";
            if(command.duyetCuoi() && tieuHaoThanhVien!=null){
                var consumed=tieuHaoThanhVien.recordTieuHaoDichVu(nguCanh,chiDinh.getId(),command.maThaoTacTieuHao(),command.soLuongTieuHaoThucTe(),null);
                if(consumed==null||consumed.isFailure())return KetQua.failure(consumed==null?"CONSUMPTION_FAILED":consumed.getError().map(e->e.ma()).orElse("CONSUMPTION_FAILED"),
                        consumed==null?"Không ghi được tiêu hao vật tư.":consumed.getError().map(e->e.thongDiep()).orElse("Không ghi được tiêu hao vật tư."));
                trangThaiTieuHao=consumed.getValue().map(v->v.trangThai()).orElse("PENDING");
            }
            if (command.duyetCuoi()) {
                chiDinh.setTrangThai(xetNghiem ? TrangThaiChiDinhDichVu.DA_DUYET_KET_QUA
                        : TrangThaiChiDinhDichVu.DA_CO_KET_QUA);
            }
            String cacHinhAnh = command.duongDanTepHinhAnhDinhKem() != null && !command.duongDanTepHinhAnhDinhKem().isBlank()
                    ? command.duongDanTepHinhAnhDinhKem() : chiDinh.getDanhSachHinhAnhUrl();
            chiDinh.updateKetQuaCanLamSang(new KetQuaCanLamSang(tongHop, ketLuan, cacHinhAnh));
            chiDinh.setBacSiThucHien(nguCanh.idNhanVien());
            if (chiDinh.getThoiGianThucHien() == null) {
                chiDinh.setThoiGianThucHien(hienTai);
            }
            if (command.duyetCuoi() && !xetNghiem) chiDinh.setThoiGianTraKetQua(hienTai);
            chiDinh.markAsUpdated(nguCanh.idNhanVien());

            dichVuKhoLuuTruThanhVien.saveChiDinh(chiDinh);

            int soLuongPhanTu = 0;
            if (command.cacKetQua() != null) {
                for (XetNghiemKetQuaMatHangDauVao phanTu : command.cacKetQua()) {
                    if (phanTu == null) continue;
                    ChiTietKetQuaXetNghiem dongChiTiet = new ChiTietKetQuaXetNghiem();
                    dongChiTiet.setMaChiDinhDichVu(chiDinh.getId());
                    dongChiTiet.setTenChiSo(phanTu.tenChiSo() != null ? phanTu.tenChiSo() : "");
                    dongChiTiet.setGiaTri(phanTu.giaTri() != null ? phanTu.giaTri() : "");
                    dongChiTiet.setDonViDo(phanTu.donVi());
                    dongChiTiet.setKhoangThamChieu(phanTu.khoangThamChieu());
                    dongChiTiet.setDanhGia(phanTu.danhGia());
                    dongChiTiet.setCreatedBy(nguCanh.idNhanVien());
                    dichVuKhoLuuTruThanhVien.saveKetQua(dongChiTiet);
                    soLuongPhanTu++;
                }
            }
            if (command.duyetCuoi() && !xetNghiem) ClsLuotKhamTrangThaiDongBo.duaLuotKhamVeDangKhamNeuKhongConChiDinhCho(
                    chiDinh.getMaLuotKham(), nguCanh.idNhanVien(), dichVuKhoLuuTruThanhVien, luotKhamKhoLuuTruThanhVien2);

            emitSuccessAudit(nguCanh, command.nguCanhTacNhanKiemToan(), chiDinh.getId());

            RecordDichVuKetQuaBienNhan phieuThu = new RecordDichVuKetQuaBienNhan(
                    chiDinh.getId(),
                    chiDinh.getMaLuotKham(),
                    chiDinh.getTrangThai().name(),
                    nguCanh.idNhanVien(),
                    soLuongPhanTu,
                    chiDinh.getThoiGianThucHien(),
                    chiDinh.getThoiGianTraKetQua(),
                    trangThaiTieuHao);

            return KetQua.success(phieuThu);
        });
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) { return phamViDuLieu(context, "CAN_LAM_SANG", HanhDongQuyen.NHAP_KET_QUA).filter(scope -> scope != vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG || phamViGhi != null).isPresent(); }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, String reason) {
        GhiNhatKyKiemToan.appendDenied(congGhiKiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int orderId) {
        GhiNhatKyKiemToan.appendIndependent(congGhiKiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.SERVICE_RESULT_RECORDED, KiemToanTaiNguyenLoai.SERVICE_ORDER, orderId,
                KiemToanKetQua.SUCCESS, null);
    }
}
