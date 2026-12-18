package vn.clinicmanagement.application.billing.get;

import vn.clinicmanagement.application.billing.dto.BenhNhanCongNoDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GetBenhNhanCongNoHandler implements QueryHandler<GetBenhNhanCongNoQuery, List<BenhNhanCongNoDTO>> {

    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("CASHIER", "ADMIN", "RECEPTIONIST");

    private final IHoaDonRepository hoaDonKhoLuuTruThanhVien2;
    private final KiemToanWriteConnection congGhiKiemToanThanhVien;

    public GetBenhNhanCongNoHandler(IHoaDonRepository invoiceRepository, KiemToanWriteConnection auditWritePort) {
        this.hoaDonKhoLuuTruThanhVien2 = Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    @Override
    public KetQua<List<BenhNhanCongNoDTO>> handle(GetBenhNhanCongNoQuery query) {
        if (query == null) {
            return KetQua.failure("VALIDATION_ERROR", "Truy vấn công nợ không được để trống.");
        }

        // 1. Phân quyền
        PhanQuyenNguCanh auth = query.nguCanhPhanQuyen();
        if (auth == null || !HandlerQuyenHoTro.isRoleAllowed(auth.maVaiTro(), DUOC_PHEP_CAC_VAI_TRO)) {
            HandlerKiemToanHoTro.appendIndependentOptional(congGhiKiemToanThanhVien, query.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.PATIENT_VIEW, KiemToanTaiNguyenLoai.PATIENT, query.idBenhNhan(),
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Tài khoản không có quyền tra cứu công nợ bệnh nhân.");
        }

        if (query.idBenhNhan() <= 0) {
            return KetQua.failure("INVALID_PATIENT", "Mã bệnh nhân không hợp lệ.");
        }

        // 2. Tra cứu danh sách công nợ
        List<CongNoBenhNhan> cacKhoanNo = hoaDonKhoLuuTruThanhVien2.getCongNoByBenhNhan(query.idBenhNhan());
        List<BenhNhanCongNoDTO> cacKetQua = new ArrayList<>();

        if (cacKhoanNo != null) {
            for (CongNoBenhNhan cn : cacKhoanNo) {
                String soHoaDon = "";
                if (cn.getMaHoaDon() > 0) {
                    Optional<HoaDon> inv = hoaDonKhoLuuTruThanhVien2.getById(cn.getMaHoaDon());
                    if (inv.isPresent()) {
                        soHoaDon = inv.get().getSoHoaDon();
                    }
                }
                BigDecimal remaining = cn.getSoTienConLai();
                if (remaining.compareTo(BigDecimal.ZERO) < 0) {
                    remaining = BigDecimal.ZERO;
                }
                cacKetQua.add(new BenhNhanCongNoDTO(
                        cn.getId() != null ? cn.getId() : 0,
                        cn.getMaHoaDon(),
                        soHoaDon,
                        cn.getMaBenhNhan(),
                        cn.getSoTienNo(),
                        cn.getSoTienDaTra(),
                        remaining,
                        cn.getHanThanhToan(),
                        cn.getTrangThai()
                ));
            }
        }

        HandlerKiemToanHoTro.appendIndependentOptional(congGhiKiemToanThanhVien, query.nguCanhTacNhanKiemToan(),
                KiemToanHanhDongMa.PATIENT_VIEW, KiemToanTaiNguyenLoai.PATIENT, query.idBenhNhan(),
                KiemToanKetQua.SUCCESS, null);
        return KetQua.success(cacKetQua);
    }
}
