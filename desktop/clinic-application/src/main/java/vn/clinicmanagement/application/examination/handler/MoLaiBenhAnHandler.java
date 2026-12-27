package vn.clinicmanagement.application.examination.handler;

import java.sql.SQLException;
import java.util.Objects;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.examination.interfaces.IMoLaiBenhAnRepository;
import vn.clinicmanagement.application.examination.interfaces.IMoLaiBenhAnRepository.CheDo;
import vn.clinicmanagement.application.examination.interfaces.IMoLaiBenhAnRepository.KetQuaMoLai;

public final class MoLaiBenhAnHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IMoLaiBenhAnRepository duLieu;

    public MoLaiBenhAnHandler(IMoLaiBenhAnRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Mo lai benh an
    public KetQuaMoLai reopenBenhAn(int maLuotKham, PhanQuyenNguCanh nguCanhPhanQuyen, CheDo cheDo) throws SQLException {
        if (nguCanhPhanQuyen == null || !nguCanhPhanQuyen.equals(nguCanhHienTai()) || !duocPhep(nguCanhPhanQuyen, "BENH_AN_DIEN_TU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.MO_KHOA_EMR)) throw new SecurityException("Không có quyền mở khóa bệnh án.");
        return duLieu.reopenBenhAn(maLuotKham, nguCanhPhanQuyen, cheDo);
    }

}
