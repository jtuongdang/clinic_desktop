package vn.clinicmanagement.application.reception.search;

import vn.clinicmanagement.application.reception.audit.TiepDonReadKiemToan;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.repositories.IBaoHiemRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;

import java.util.List;

/** Tìm bệnh nhân trong phạm vi được cấp quyền; ghi kiểm toán và commit trước khi trả kết quả. */
public final class SearchBenhNhanHandler implements QueryHandler<SearchBenhNhanQuery, List<BenhNhanSearchMatHang>> {
    private static final String THONG_BAO_LOI = "Không thể tìm hồ sơ lúc này. Hãy kiểm tra kết nối cơ sở dữ liệu.";
    private final IBenhNhanRepository cacBenhNhanThanhVien;
    private final IBaoHiemRepository baoHiemCacTheThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public SearchBenhNhanHandler(IBenhNhanRepository patients, IBaoHiemRepository insuranceCards,
                                 PhanQuyenDichVu authorization, KiemToanWriteConnection audit) {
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
        PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(query.nguCanhPhanQuyen(),
                query.nguCanhTacNhanKiemToan(), phanQuyenThanhVien, "PATIENT");
        if (!quyetDinh.duocPhep()) {
            TiepDonReadKiemToan.denied(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), quyetDinh);
            return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép xem hồ sơ trong phiên hiện tại.");
        }
        try {
            String keyword = query.tuKhoa() == null ? "" : query.tuKhoa().trim();
            List<BenhNhanSearchMatHang> matches = cacBenhNhanThanhVien.searchInScope(keyword,
                            query.nguCanhPhanQuyen().idCoSo(), query.nguCanhPhanQuyen().idKhoa(), 50)
                    .stream().limit(50)
                    .map(patient -> new BenhNhanSearchMatHang(patient,
                            baoHiemCacTheThanhVien.getLatestByPatientId(patient.getId()).orElse(null)))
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
