package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface TiepNhanDieuTriConnection {
    record ChiDinh(int sourceVisitId, String patientCode, String patientName, String sourceDepartment,
                   String diagnosis, HinhThucDieuTri treatmentType, LocalDateTime orderedAt,
                   Integer destinationVisitId, LocalDate destinationVisitDate) {}

    record DaTiepNhan(int visitId, LocalDate date) {}

    /** Tạo hoặc cập nhật chỉ định đang chờ trong cùng giao dịch kết thúc lượt khám nguồn. */
    boolean send(int sourceVisitId, int targetDepartmentId, HinhThucDieuTri treatmentType, int orderedBy);

    List<ChiDinh> list(PhanQuyenNguCanh scope);

    KetQua<DaTiepNhan> accept(int sourceVisitId, Integer roomId, PhanQuyenNguCanh scope);
}
