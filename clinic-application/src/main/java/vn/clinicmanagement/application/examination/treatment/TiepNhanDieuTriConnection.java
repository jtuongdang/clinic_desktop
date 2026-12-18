package vn.clinicmanagement.application.examination.treatment;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface TiepNhanDieuTriConnection {
    record ChiDinh(int idLuotKhamNguon, String maBenhNhan, String tenBenhNhan, String khoaNguon,
                   String chanDoan, HinhThucDieuTri loaiDieuTri, LocalDateTime thoiDiemChiDinh,
                   Integer idLuotKhamDichDen, LocalDate ngayKhamDichDen) {}

    record DaTiepNhan(int idLuotKham, LocalDate ngay) {}

    /** Tạo hoặc cập nhật chỉ định đang chờ trong cùng giao dịch kết thúc lượt khám nguồn. */
    boolean guiYeuCauTiepNhanDieuTri(int sourceVisitId, int targetDepartmentId, HinhThucDieuTri treatmentType, int orderedBy);

    List<ChiDinh> layDanhSachTiepNhanDieuTri(PhanQuyenNguCanh scope);

    KetQua<DaTiepNhan> accept(int sourceVisitId, Integer roomId, PhanQuyenNguCanh scope);
}
