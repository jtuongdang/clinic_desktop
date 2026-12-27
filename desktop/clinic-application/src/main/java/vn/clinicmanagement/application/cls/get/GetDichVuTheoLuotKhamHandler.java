package vn.clinicmanagement.application.cls.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;
import vn.clinicmanagement.application.cls.dto.XetNghiemKetQuaDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;

public final class GetDichVuTheoLuotKhamHandler extends BoXuLyCoPhanQuyen implements IQueryHandler<GetDichVuTheoLuotKhamQuery, List<DichVuYeuCauDTO>> {


    private final IChiDinhDichVuRepository dichVuKhoLuuTruThanhVien;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final BiFunction<Integer, PhanQuyenNguCanh, Optional<List<ChiDinhDichVu>>> docCacChiDinh;

    public GetDichVuTheoLuotKhamHandler(
            IChiDinhDichVuRepository serviceRepository,
            IKiemToanWriteRepository auditWritePort) {
        this(serviceRepository, auditWritePort,
                (visitId, context) -> Optional.of(serviceRepository.getChiDinhTheoLuotKham(visitId)));
    }

    /** Bộ đọc theo phạm vi trả Optional.empty() khi phiên không được đọc lượt. */
    public GetDichVuTheoLuotKhamHandler(
            IChiDinhDichVuRepository serviceRepository,
            IKiemToanWriteRepository auditWritePort,
            BiFunction<Integer, PhanQuyenNguCanh, Optional<List<ChiDinhDichVu>>> readOrders) {
        this.dichVuKhoLuuTruThanhVien = Objects.requireNonNull(serviceRepository, "serviceRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.docCacChiDinh = Objects.requireNonNull(readOrders, "readOrders");
    }

    @Override
    public KetQua<List<DichVuYeuCauDTO>> handle(GetDichVuTheoLuotKhamQuery query) {
        if (query == null) {
            return KetQua.failure("VALIDATION_ERROR", "Truy vấn chỉ định dịch vụ không được để trống.");
        }
        if (query.idLuotKham() <= 0) {
            return KetQua.failure("INVALID_VISIT", "Mã lượt khám không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = query.nguCanhPhien();
        if (!isAuthorized(nguCanh)) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền tra cứu dịch vụ kỹ thuật/cận lâm sàng trong phiên hiện tại.");
        }

        var cacChiDinh = docCacChiDinh.apply(query.idLuotKham(), nguCanh);
        if (cacChiDinh.isEmpty()) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Lượt khám không có trong phạm vi được phép đọc chỉ định.");
        }
        List<DichVuYeuCauDTO> cacDto = new ArrayList<>();

        for (ChiDinhDichVu chiDinh : cacChiDinh.orElseThrow()) {
            if (chiDinh == null) continue;
            if (phamViDuLieu(nguCanh,"CAN_LAM_SANG",HanhDongQuyen.XEM)
                    .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG::equals).isPresent()
                    && (chiDinh.getId()==null || !chiDinhTrongPhamVi(nguCanh,chiDinh.getId()))) continue;
            int maChiDinh = chiDinh.getId() != null ? chiDinh.getId() : 0;
            Optional<DanhMucDichVu> catalogOpt = dichVuKhoLuuTruThanhVien.findDichVuTheoId(chiDinh.getMaDichVu());
            String maDichVu = catalogOpt.map(DanhMucDichVu::getMaDichVu).orElse("");
            String tenDichVu = catalogOpt.map(DanhMucDichVu::getTenDichVu).orElse("");
            String loaiDichVu = catalogOpt.map(d -> d.getLoaiDichVu() != null ? d.getLoaiDichVu().name() : "").orElse("");

            List<ChiTietKetQuaXetNghiem> cacKetQua = dichVuKhoLuuTruThanhVien.getKetQuaTheoChiDinh(maChiDinh);
            List<XetNghiemKetQuaDTO> ketQuaCacDto = new ArrayList<>();
            for (ChiTietKetQuaXetNghiem res : cacKetQua) {
                if (res == null) continue;
                ketQuaCacDto.add(new XetNghiemKetQuaDTO(
                        res.getId() != null ? res.getId() : 0,
                        maChiDinh,
                        res.getTenChiSo(),
                        res.getGiaTri(),
                        res.getDonViDo(),
                        res.getKhoangThamChieu(),
                        res.getDanhGia()));
            }

            cacDto.add(new DichVuYeuCauDTO(
                    maChiDinh,
                    chiDinh.getMaLuotKham(),
                    chiDinh.getMaDichVu(),
                    maDichVu,
                    tenDichVu,
                    loaiDichVu,
                    chiDinh.getMaBacSiChiDinh(),
                    chiDinh.getSoLuong(),
                    chiDinh.getDonGia(),
                    chiDinh.getTrangThai() != null ? chiDinh.getTrangThai().name() : "",
                    chiDinh.getKetQua(),
                    chiDinh.getKetLuan(),
                    chiDinh.getDanhSachHinhAnhUrl(),
                    chiDinh.getMaPhongThucHien(),
                    chiDinh.getBacSiThucHien(),
                    chiDinh.getThoiGianChiDinh(),
                    chiDinh.getThoiGianThucHien(),
                    chiDinh.getThoiGianTraKetQua(),
                    ketQuaCacDto));
        }

        emitSuccessAudit(nguCanh, query.nguCanhTacNhanKiemToan(), query.idLuotKham());
        return KetQua.success(cacDto);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) { return phamViDuLieu(context, "CAN_LAM_SANG", HanhDongQuyen.XEM).isPresent(); }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        GhiNhatKyKiemToan.appendDenied(congGhiKiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int visitId) {
        GhiNhatKyKiemToan.appendIndependent(congGhiKiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.PATIENT_VIEW, KiemToanTaiNguyenLoai.SERVICE_ORDER, visitId,
                KiemToanKetQua.SUCCESS, null);
    }
}
