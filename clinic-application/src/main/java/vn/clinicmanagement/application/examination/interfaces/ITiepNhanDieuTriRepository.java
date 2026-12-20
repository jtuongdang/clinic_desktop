package vn.clinicmanagement.application.examination.interfaces;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ITiepNhanDieuTriRepository {
    record ChiDinh(int idLuotKhamNguon, String maBenhNhan, String tenBenhNhan, String khoaNguon,
                   String chanDoan, HinhThucDieuTri loaiDieuTri, LocalDateTime thoiDiemChiDinh,
                   Integer idLuotKhamDichDen, LocalDate ngayKhamDichDen, Integer idKhoaDich, String tenKhoaDich) {
        public ChiDinh(int source, String code, String patient, String department, String diagnosis,
                       HinhThucDieuTri type, LocalDateTime ordered, Integer target, LocalDate date) {
            this(source, code, patient, department, diagnosis, type, ordered, target, date, null, "");
        }
    }

    record DaTiepNhan(int idLuotKham, LocalDate ngay) {}

    /** Tạo hoặc cập nhật chỉ định đang chờ trong cùng giao dịch kết thúc lượt khám nguồn. */
    boolean sendYeuCauTiepNhanDieuTri(int sourceVisitId, int targetDepartmentId, HinhThucDieuTri treatmentType, int orderedBy);

    List<ChiDinh> getDanhSachTiepNhanDieuTri(PhanQuyenNguCanh scope);

    KetQua<DaTiepNhan> tiepNhanDieuTri(int sourceVisitId, Integer roomId, PhanQuyenNguCanh scope);
}
