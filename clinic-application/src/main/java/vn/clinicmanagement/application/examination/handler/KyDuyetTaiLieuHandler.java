package vn.clinicmanagement.application.examination.handler;

import java.util.Objects;

import vn.clinicmanagement.application.examination.interfaces.IKyDuyetTaiLieuRepository;
import vn.clinicmanagement.application.examination.interfaces.IKyDuyetTaiLieuRepository.SignatureRecord;

public final class KyDuyetTaiLieuHandler {
    private final IKyDuyetTaiLieuRepository duLieu;

    public KyDuyetTaiLieuHandler(IKyDuyetTaiLieuRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Tinh content hash
    public String computeContentHash(String loaiTaiLieu, String maThamChieu, String tomTatNoiDung) {
        return duLieu.computeContentHash(loaiTaiLieu, maThamChieu, tomTatNoiDung);
    }

    // Xu ly va lay ban ghi ky duyet
    public SignatureRecord recordVaLayBanGhiKyDuyet(String loaiTaiLieu,
             String maThamChieu,
             String tieuDe,
             String tomTatNoiDung,
             String trangThai,
             String ghiChu,
             int maNhanVien,
             String tenNhanVien) {
        return duLieu.recordVaLayBanGhiKyDuyet(loaiTaiLieu, maThamChieu, tieuDe, tomTatNoiDung, trangThai, ghiChu, maNhanVien, tenNhanVien);
    }

    // Lay trang thai moi nhat
    public String getTrangThaiMoiNhat(String loaiTaiLieu, String maThamChieu) {
        return duLieu.getTrangThaiMoiNhat(loaiTaiLieu, maThamChieu);
    }

    // Tim ban ghi moi nhat
    public SignatureRecord findBanGhiMoiNhat(String loaiTaiLieu, String maThamChieu) {
        return duLieu.findBanGhiMoiNhat(loaiTaiLieu, maThamChieu);
    }

}
