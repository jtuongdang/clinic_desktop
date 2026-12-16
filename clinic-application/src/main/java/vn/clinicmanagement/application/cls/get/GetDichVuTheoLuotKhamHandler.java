package vn.clinicmanagement.application.cls.get;

import vn.clinicmanagement.application.cls.DichVuYeuCauDuLieu;
import vn.clinicmanagement.application.cls.XetNghiemKetQuaDuLieu;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.QueryHandler;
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

public final class GetDichVuTheoLuotKhamHandler implements QueryHandler<GetDichVuTheoLuotKhamQuery, List<DichVuYeuCauDuLieu>> {

    private static final Set<String> ALLOWED_ROLES = Set.of("DOCTOR", "LAB_TECH", "RECEPTIONIST", "ADMIN");

    private final IChiDinhDichVuRepository serviceRepository;
    private final KiemToanWriteConnection auditWritePort;
    private final BiFunction<Integer, PhanQuyenNguCanh, Optional<List<ChiDinhDichVu>>> readOrders;

    public GetDichVuTheoLuotKhamHandler(
            IChiDinhDichVuRepository serviceRepository,
            KiemToanWriteConnection auditWritePort) {
        this(serviceRepository, auditWritePort,
                (visitId, context) -> Optional.of(serviceRepository.getByLuotKham(visitId)));
    }

    /** Bộ đọc theo phạm vi trả Optional.empty() khi phiên không được đọc lượt. */
    public GetDichVuTheoLuotKhamHandler(
            IChiDinhDichVuRepository serviceRepository,
            KiemToanWriteConnection auditWritePort,
            BiFunction<Integer, PhanQuyenNguCanh, Optional<List<ChiDinhDichVu>>> readOrders) {
        this.serviceRepository = Objects.requireNonNull(serviceRepository, "serviceRepository");
        this.auditWritePort = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.readOrders = Objects.requireNonNull(readOrders, "readOrders");
    }

    @Override
    public KetQua<List<DichVuYeuCauDuLieu>> handle(GetDichVuTheoLuotKhamQuery query) {
        if (query == null) {
            return KetQua.failure("VALIDATION_ERROR", "Truy vấn chỉ định dịch vụ không được để trống.");
        }
        if (query.visitId() <= 0) {
            return KetQua.failure("INVALID_VISIT", "Mã lượt khám không hợp lệ.");
        }

        PhanQuyenNguCanh context = query.sessionContext();
        if (!isAuthorized(context)) {
            emitDeniedAudit(context, query.auditActorContext());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền tra cứu dịch vụ kỹ thuật/cận lâm sàng trong phiên hiện tại.");
        }

        var orders = readOrders.apply(query.visitId(), context);
        if (orders.isEmpty()) {
            emitDeniedAudit(context, query.auditActorContext());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Lượt khám không có trong phạm vi được phép đọc chỉ định.");
        }
        List<DichVuYeuCauDuLieu> dtos = new ArrayList<>();

        for (ChiDinhDichVu order : orders.orElseThrow()) {
            if (order == null) continue;
            int orderId = order.getId() != null ? order.getId() : 0;
            Optional<DanhMucDichVu> catalogOpt = serviceRepository.getDichVuById(order.getMaDichVu());
            String serviceCode = catalogOpt.map(DanhMucDichVu::getMaDichVu).orElse("");
            String serviceName = catalogOpt.map(DanhMucDichVu::getTenDichVu).orElse("");
            String serviceType = catalogOpt.map(d -> d.getLoaiDichVu() != null ? d.getLoaiDichVu().name() : "").orElse("");

            List<ChiTietKetQuaXetNghiem> results = serviceRepository.getKetQuaByChiDinh(orderId);
            List<XetNghiemKetQuaDuLieu> resultDtos = new ArrayList<>();
            for (ChiTietKetQuaXetNghiem res : results) {
                if (res == null) continue;
                resultDtos.add(new XetNghiemKetQuaDuLieu(
                        res.getId() != null ? res.getId() : 0,
                        orderId,
                        res.getTenChiSo(),
                        res.getGiaTri(),
                        res.getDonViDo(),
                        res.getKhoangThamChieu(),
                        res.getDanhGia()));
            }

            dtos.add(new DichVuYeuCauDuLieu(
                    orderId,
                    order.getMaLuotKham(),
                    order.getMaDichVu(),
                    serviceCode,
                    serviceName,
                    serviceType,
                    order.getMaBacSiChiDinh(),
                    order.getSoLuong(),
                    order.getDonGia(),
                    order.getTrangThai() != null ? order.getTrangThai().name() : "",
                    order.getKetQua(),
                    order.getKetLuan(),
                    order.getDanhSachHinhAnhUrl(),
                    order.getMaPhongThucHien(),
                    order.getBacSiThucHien(),
                    order.getThoiGianChiDinh(),
                    order.getThoiGianThucHien(),
                    order.getThoiGianTraKetQua(),
                    resultDtos));
        }

        emitSuccessAudit(context, query.auditActorContext(), query.visitId());
        return KetQua.success(dtos);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) {
        return HandlerQuyenHoTro.hasAnyRole(context, ALLOWED_ROLES);
    }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        HandlerKiemToanHoTro.appendDenied(auditWritePort, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int visitId) {
        HandlerKiemToanHoTro.appendIndependent(auditWritePort, context, actor,
                KiemToanHanhDongMa.PATIENT_VIEW, KiemToanTaiNguyenLoai.SERVICE_ORDER, visitId,
                KiemToanKetQua.SUCCESS, null);
    }
}
