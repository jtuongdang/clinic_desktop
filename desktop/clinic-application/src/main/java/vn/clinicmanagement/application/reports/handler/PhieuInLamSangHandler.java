package vn.clinicmanagement.application.reports.handler;

import java.util.Objects;

import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Phieu;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.TruyVan;
import vn.clinicmanagement.application.reports.interfaces.IPhieuInLamSangRepository;
import vn.clinicmanagement.application.reports.interfaces.IPhieuInLamSangRepository.LichHenIn;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;

public final class PhieuInLamSangHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IPhieuInLamSangRepository duLieu;

    public PhieuInLamSangHandler(IPhieuInLamSangRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay benh an
    public MedicalRecordData getBenhAn(int maLuotKham) {
        var scope = nguCanhHienTai();
        var permission = phamViDuLieu(scope, "BENH_AN_DIEN_TU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.IN)
                .orElseThrow(() -> new SecurityException("Không có quyền in bệnh án."));
        if (permission == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG)
            return duLieu.getBenhAnTheoBacSi(maLuotKham, scope.idCoSo(), scope.idKhoa(), scope.idNhanVien());
        return duLieu.getBenhAnTrongPhamVi(maLuotKham, scope.idCoSo(), permission == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO ? 0 : scope.idKhoa());
    }

    private TruyVan kiemTraPhamVi(TruyVan query) {
        var scope = nguCanhHienTai();
        if (phamViDuLieu(scope, "BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.IN).isEmpty())
            throw new SecurityException("Không có quyền in báo cáo.");
        if (query == null || query.idCoSo() != scope.idCoSo() || (!coQuyenToanCoSo(scope, "BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.IN) && !Objects.equals(query.idKhoa(), scope.idKhoa())))
            throw new SecurityException("Phạm vi in không hợp lệ.");
        return new TruyVan(query.tuNgay(), query.denNgayKhongBaoGom(), scope.idCoSo(),
                coQuyenToanCoSo(scope, "BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.IN) ? null : scope.idKhoa(), query.idBacSi());
    }

    // Lay du lieu in benh an
    public MedicalRecordData getDuLieuInBenhAn(Phieu phieu, TruyVan phamVi) {
        phamVi = kiemTraPhamVi(phamVi);
        return getBenhAn(phieu.idLuotKham());
    }

    // Lay du lieu in don thuoc
    public PrescriptionData getDuLieuInDonThuoc(Phieu phieu, TruyVan phamVi) {
        phamVi = kiemTraPhamVi(phamVi);
        return duLieu.getDuLieuInDonThuoc(phieu, phamVi);
    }

    // Lay du lieu phieu chi dinh
    public ClinicalOrderData getDuLieuPhieuChiDinh(Phieu phieu, TruyVan phamVi) {
        phamVi = kiemTraPhamVi(phamVi);
        return duLieu.getDuLieuPhieuChiDinh(phieu, phamVi);
    }

    // Lay lich hen in phieu
    public LichHenIn getLichHenInPhieu(Phieu phieu, TruyVan phamVi) {
        phamVi = kiemTraPhamVi(phamVi);
        return duLieu.getLichHenInPhieu(phieu, phamVi);
    }

}
