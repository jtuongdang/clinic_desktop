package vn.clinicmanagement.application.reception.search;

import vn.clinicmanagement.application.reception.audit.TiepDonReadKiemToan;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.repositories.IBaoHiemRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;

import java.util.List;

/** Tìm bệnh nhân trong phạm vi được cấp quyền; ghi kiểm toán và commit trước khi trả kết quả. */
public final class SearchBenhNhanHandler implements IQueryHandler<SearchBenhNhanQuery, List<BenhNhanSearchMatHang>> {
    private static final String THONG_BAO_LOI = "Không thể tìm hồ sơ lúc này. Hãy kiểm tra kết nối cơ sở dữ liệu.";
    private final IBenhNhanRepository cacBenhNhanThanhVien;
    private final IBaoHiemRepository baoHiemCacTheThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public SearchBenhNhanHandler(IBenhNhanRepository patients, IBaoHiemRepository insuranceCards,
                                 PhanQuyenDichVu authorization, IKiemToanWriteRepository audit) {
        this.cacBenhNhanThanhVien = patients;
        this.baoHiemCacTheThanhVien = insuranceCards;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanThanhVien = audit;
    }

    /** Cách ghép nối cũ từ chối an toàn; để trả dữ liệu được bảo vệ phải có dịch vụ phân quyền và cổng kiểm toán. */
    @Deprecated
    public SearchBenhNhanHandler(IBenhNhanRepository patients, IBaoHiemRepository insuranceCards) {
        this(patients, insuranceCards, null, null);
    }

    @Override
    public KetQua<List<BenhNhanSearchMatHang>> handle(SearchBenhNhanQuery query) {
        if (query == null || query.tuKhoa() == null || query.tuKhoa().isBlank()) {
            return KetQua.failure("SEARCH_KEYWORD_REQUIRED",
                    "Nhập mã bệnh nhân, CCCD, số điện thoại hoặc họ tên để tìm.");
        }
        var context = query.nguCanhPhanQuyen();
        var scope = phanQuyenThanhVien == null ? java.util.Optional.<vn.clinicmanagement.domain.common.enums.PhamViDuLieu>empty()
                : phanQuyenThanhVien.getPhamViDuLieu(context, "BENH_NHAN", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_HANH_CHINH);
        if (scope.isEmpty() || !TiepDonReadKiemToan.sameActor(context, query.nguCanhTacNhanKiemToan())) {
            TiepDonReadKiemToan.denied(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), null);
            return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép xem hồ sơ trong phiên hiện tại.");
        }
        try {
            String keyword = query.tuKhoa() == null ? "" : query.tuKhoa().trim();
            var patients = switch (scope.get()) {
                case CO_SO -> cacBenhNhanThanhVien.findBenhNhanTrongCoSo(keyword, context.idCoSo(), 50);
                case PHAN_CONG -> cacBenhNhanThanhVien.findBenhNhanTheoPhanCong(keyword,
                        context.idCoSo(), context.idKhoa(), context.idNhanVien(), context.maVaiTro(), 50);
                case KHOA_PHONG -> cacBenhNhanThanhVien.findBenhNhanTrongPhamVi(keyword, context.idCoSo(), context.idKhoa(), 50);
                default -> java.util.List.<vn.clinicmanagement.domain.patient.BenhNhan>of();
            };
            List<BenhNhanSearchMatHang> matches = patients
                    .stream().limit(50)
                    .map(patient -> new BenhNhanSearchMatHang(patient,
                            baoHiemCacTheThanhVien.findBaoHiemMoiNhatTheoBenhNhan(patient.getId()).orElse(null)))
                    .toList();
            TiepDonReadKiemToan.success(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), KiemToanHanhDongMa.PATIENT_SEARCH);
            return KetQua.success(matches);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_SEARCH_PATIENTS", "PATIENT_SEARCH_FAILED",
                    correlationId(query), ex);
            return KetQua.failure("PATIENT_SEARCH_FAILED", THONG_BAO_LOI);
        }
    }

    private static String correlationId(SearchBenhNhanQuery query) {
        return query.nguCanhTacNhanKiemToan() == null || query.nguCanhTacNhanKiemToan().maTuongQuan() == null
                ? null : query.nguCanhTacNhanKiemToan().maTuongQuan().toString();
    }
}
