package vn.clinicmanagement.application.hr.handler;

import java.util.List;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import java.util.Objects;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.MatrixChange;

// Dieu phoi quyen vai tro nhan su voi nguon du lieu hien tai
public final class QuyenVaiTroNhanSuHandler extends BoXuLyCoPhanQuyen {
    private final INhanSuPhanQuyenRepository duLieu;

    public int countNhanVienTheoVaiTro(int roleId) {
        yeuCauQuyen("HE_THONG", HanhDongQuyen.QUAN_LY_PHAN_QUYEN);
        return duLieu.countNhanVienTheoVaiTro(roleId);
    }

    public void saveMaTranCoLichSu(int roleId, List<MatrixChange> changes, String reason, int actorId) {
        var context = yeuCauQuyen("HE_THONG", HanhDongQuyen.QUAN_LY_PHAN_QUYEN, actorId);
        duLieu.saveMaTranCoLichSu(roleId, changes, context.idCoSo(), actorId, LyDoPhanQuyen.kiemTra(reason));
    }
    public List<vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PendingPermission>
            getChoChot(int roleId) {
        yeuCauQuyen("HE_THONG", HanhDongQuyen.QUAN_LY_PHAN_QUYEN);
        return duLieu.getChoChotPhanQuyen(roleId);
    }
    public void saveMaTranCoLichSu(int roleId, List<MatrixChange> changes, List<String> resolved, String reason, int actorId) {
        var context = yeuCauQuyen("HE_THONG", HanhDongQuyen.QUAN_LY_PHAN_QUYEN, actorId);
        duLieu.saveMaTranCoLichSu(roleId, changes, resolved, context.idCoSo(), actorId, LyDoPhanQuyen.kiemTra(reason));
    }

    public List<vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionHistory>
            getLichSu(String type, int page) {
        var context = yeuCauQuyen("HE_THONG", HanhDongQuyen.QUAN_LY_PHAN_QUYEN);
        var audit = phamViDuLieu(context, "KIEM_TOAN", HanhDongQuyen.AUDIT_READ);
        if (audit.orElse(null) != vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO)
            throw new SecurityException("Cần quyền đọc kiểm toán toàn cơ sở.");
        return duLieu.getLichSuPhanQuyen(context.idCoSo(), type, page, 100);
    }

    public QuyenVaiTroNhanSuHandler(INhanSuPhanQuyenRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public List<PermissionRow> getDanhSachQuyenVaiTro(int maVaiTro) {
        yeuCauQuyen("HE_THONG", HanhDongQuyen.QUAN_LY_PHAN_QUYEN);
        return duLieu.getDanhSachQuyenVaiTro(maVaiTro);
    }

    public boolean hasQuyenTrenChucNang(String tenVaiTro, String phanHe, String hanhDong) {
        var auth = nguCanhHienTai();
        if (auth == null || !auth.maVaiTro().equalsIgnoreCase(tenVaiTro)) return false;
        return duocPhep(auth, phanHe, HanhDongQuyen.tuMa(hanhDong));
    }

    public void saveDanhSachQuyenVaiTro(int maVaiTro, List<PermissionRow> danhSachQuyen, int maNguoiThucHien) {
        yeuCauQuyen("HE_THONG", HanhDongQuyen.QUAN_LY_PHAN_QUYEN, maNguoiThucHien);
        duLieu.saveDanhSachQuyenVaiTro(maVaiTro, danhSachQuyen, maNguoiThucHien);
    }
}
