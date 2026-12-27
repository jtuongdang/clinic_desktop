package vn.clinicmanagement.application.examination.handler;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhHangDoiRepository;
import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang;
import vn.clinicmanagement.application.examination.queue.KhamBenhLichSuMatHang;
import vn.clinicmanagement.domain.examination.ICD;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;

// Dieu phoi hang doi kham benh voi nguon du lieu hien tai
public final class HangDoiKhamBenhHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private static final String MODULE = "BENH_AN_DIEN_TU";
    private static final vn.clinicmanagement.domain.common.enums.HanhDongQuyen XEM = vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM;

    private vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh scope(int facility) {
        var auth = yeuCauXem();
        if (facility != auth.idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return auth;
    }
    private PhanQuyenNguCanh yeuCauXem() {
        var auth = nguCanhHienTai();
        if (phamViDuLieu(auth, MODULE, XEM).isEmpty()) throw new SecurityException("Không có quyền xem lượt khám.");
        return auth;
    }

    private boolean theoPhanCong(PhanQuyenNguCanh auth) {
        return phamViDuLieu(auth, MODULE, XEM)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG::equals).isPresent();
    }

    private final IKhamBenhHangDoiRepository duLieu;

    public HangDoiKhamBenhHandler(IKhamBenhHangDoiRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public List<ICD> findDanhMucChanDoanIcd(String tuKhoa) {
        yeuCauXem();
        return duLieu.findDanhMucChanDoanIcd(tuKhoa);
    }

    public Optional<LuotKham> getChiTietLuotKham(int maLuotKham) {
        var auth = yeuCauXem();
        return duLieu.getChiTietLuotKham(maLuotKham)
                .filter(visit -> isVisitInScope(auth, visit, MODULE, XEM));
    }

    public List<Khoa> getDanhSachKhoaDieuTri(int maCoSo) {
        scope(maCoSo);
        return duLieu.getDanhSachKhoaDieuTri(maCoSo);
    }

    public List<Khoa> getDanhSachKhoaDuocQuyen(int maCoSo, int maNhanVien) {
        var auth = scope(maCoSo);
        if (maNhanVien != auth.idNhanVien()) throw new SecurityException("Nhân viên ngoài phạm vi phiên.");
        if (phamViDuLieu(auth, MODULE, XEM).orElseThrow() == PhamViDuLieu.CO_SO) {
            return duLieu.getDanhSachKhoaDieuTri(maCoSo);
        }
        return duLieu.getDanhSachKhoaDuocQuyen(maCoSo, maNhanVien);
    }

    public List<PhongKham> getDanhSachPhongKhamDangHoatDong(int maCoSo) {
        scope(maCoSo);
        return duLieu.getDanhSachPhongKhamDangHoatDong(maCoSo);
    }

    public List<PhongKham> getDanhSachPhongKhamDangHoatDong(int maCoSo, int maKhoa) {
        scope(maCoSo);
        return duLieu.getDanhSachPhongKhamDangHoatDong(maCoSo, maKhoa);
    }

    public List<KhamBenhHangDoiMatHang> getHangDoiKhamBenhTheoTieuChi(int maCoSo,
             int maNhanVien,
             String maVaiTro,
             int maKhoa,
             int maPhong,
             LocalDate tuNgay,
             LocalDate denNgay) {
        var auth = scope(maCoSo);
        if (maNhanVien != auth.idNhanVien() || maKhoa < 0 || maPhong < 0)
            throw new SecurityException("Hàng đợi ngoài phạm vi phiên.");
        var phamVi = phamViDuLieu(auth, MODULE, XEM).orElseThrow();
        if (phamVi == PhamViDuLieu.CO_SO) {
            return duLieu.getHangDoiTheoCoSo(maCoSo, maKhoa, maPhong, tuNgay, denNgay);
        }
        if (phamVi != PhamViDuLieu.KHOA_PHONG && phamVi != PhamViDuLieu.PHAN_CONG)
            throw new SecurityException("Phạm vi xem lượt khám không được hỗ trợ.");
        if (maKhoa != 0 && maKhoa != auth.idKhoa())
            throw new SecurityException("Khoa ngoài phạm vi phiên.");
        return duLieu.getHangDoiTrongPhamVi(maCoSo, maNhanVien, auth.idKhoa(), maPhong,
                tuNgay, denNgay, phamVi == PhamViDuLieu.KHOA_PHONG);
    }

    public List<KhamBenhLichSuMatHang> getLichSuLuotKhamBenhNhan(int maBenhNhan) {
        var auth = yeuCauXem();
        return duLieu.getLichSuTrongPhamVi(maBenhNhan, auth.idCoSo(), khoaTheoPhamVi(auth, MODULE, XEM)).stream()
                .filter(lichSu -> !theoPhanCong(auth) || getChiTietLuotKham(lichSu.idLuotKham()).isPresent()).toList();
    }

    public Optional<KhamBenhHangDoiMatHang> getLuotKhamLichSu(int maBenhNhan, int maLuotKham, PhanQuyenNguCanh nguCanhPhanQuyen) {
        var auth = yeuCauXem();
        if (!auth.equals(nguCanhPhanQuyen)) throw new SecurityException("Phiên làm việc không hợp lệ.");
        if (theoPhanCong(auth) && getChiTietLuotKham(maLuotKham).filter(luot -> luot.getMaBenhNhan() == maBenhNhan).isEmpty()) {
            return Optional.empty();
        }
        return duLieu.getLuotKhamLichSu(maBenhNhan, maLuotKham, auth);
    }
}
