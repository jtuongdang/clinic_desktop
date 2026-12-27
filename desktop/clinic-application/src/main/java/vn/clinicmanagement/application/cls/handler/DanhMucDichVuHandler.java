package vn.clinicmanagement.application.cls.handler;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.cls.interfaces.IDanhMucDichVuRepository;
import vn.clinicmanagement.application.cls.interfaces.IDanhMucDichVuRepository.DichVuDanhMucDongRecord;

public final class DanhMucDichVuHandler {
    private final IDanhMucDichVuRepository duLieu;

    public DanhMucDichVuHandler(IDanhMucDichVuRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay danh muc
    public List<DichVuDanhMucDongRecord> getDanhMuc() throws SQLException {
        return duLieu.getDanhMuc();
    }

    // Tim ma dinh danh dich vu theo ma danh muc
    public int findIdDichVuTheoMa(String maDichVu) {
        return duLieu.findIdDichVuTheoMa(maDichVu);
    }

}
