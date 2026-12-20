package vn.clinicmanagement.application.system.handler;

import java.util.List;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import java.util.Objects;
import java.util.Optional;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import vn.clinicmanagement.domain.system.ThamSoHeThong;


public final class CauHinhHeThongHandler extends BoXuLyCoPhanQuyen {
    private final IHeThongRepository repository;

    public CauHinhHeThongHandler(IHeThongRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int maVaiTro) {
        yeuCauQuyen("HE_THONG", HanhDongQuyen.QUAN_LY_PHAN_QUYEN);
        return repository.getMaTranQuyenTheoVaiTro(maVaiTro);
    }

    public List<ThamSoHeThong> getTatCaThamSoHeThong() {
        yeuCauQuyen("HE_THONG", HanhDongQuyen.XEM);
        return repository.getTatCaThamSoHeThong();
    }

    public void updateThamSoHeThong(String maThamSo, String giaTri, Integer maNguoiCapNhat) {
        yeuCauQuyen("HE_THONG", HanhDongQuyen.SUA, maNguoiCapNhat);
        repository.updateThamSoHeThong(maThamSo, giaTri, maNguoiCapNhat);
    }

    public Optional<String> getTenCoSo(int maCoSo) {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.XEM);
        if (maCoSo != auth.idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return repository.getTenCoSo(maCoSo);
    }

    public void updateTenCoSo(int maCoSo, String tenCoSo, Integer maNguoiCapNhat) {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.SUA, maNguoiCapNhat);
        if (maCoSo != auth.idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        repository.updateTenCoSo(maCoSo, tenCoSo, maNguoiCapNhat);
    }
}
