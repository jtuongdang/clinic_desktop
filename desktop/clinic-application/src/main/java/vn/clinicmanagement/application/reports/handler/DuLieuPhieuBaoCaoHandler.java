package vn.clinicmanagement.application.reports.handler;

import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Phieu;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.TruyVan;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;

// Dieu phoi du lieu phieu bao cao voi nguon du lieu hien tai
public final class DuLieuPhieuBaoCaoHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IPhieuBaoCaoRepository duLieu;

    public DuLieuPhieuBaoCaoHandler(IPhieuBaoCaoRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public List<Phieu> loadDuLieuBaoCao(TruyVan truyVan, Loai loai) {
        var context = nguCanhHienTai();
        if (context == null || truyVan == null || loai == null || truyVan.idCoSo() != context.idCoSo())
            throw new SecurityException("Phạm vi báo cáo không hợp lệ.");
        String module = switch (loai) {
            case KHAM_BENH -> "BAO_CAO";
            case LICH_HEN -> "LICH_HEN";
            case DON_THUOC -> "DON_THUOC";
            case CHI_DINH -> "CAN_LAM_SANG";
            default -> throw new SecurityException("Phiếu tài chính cần quyền báo cáo tài chính.");
        };
        var action = loai == Loai.KHAM_BENH ? HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM : HanhDongQuyen.XEM;
        var scope = phamViDuLieu(context, module, action).orElseThrow(() -> new SecurityException("Không có quyền xem loại phiếu này."));
        if (scope != PhamViDuLieu.CO_SO && truyVan.idKhoa() != null && !Objects.equals(truyVan.idKhoa(), context.idKhoa()))
            throw new SecurityException("Phạm vi báo cáo không hợp lệ.");
        Integer department = scope == PhamViDuLieu.CO_SO ? null : Integer.valueOf(context.idKhoa());
        Integer doctor = null;
        if (scope == PhamViDuLieu.PHAN_CONG) {
            if ("DOCTOR".equals(context.maVaiTro())) doctor = context.idNhanVien();
            else if (loai == Loai.CHI_DINH) {
                var query = new TruyVan(truyVan.tuNgay(),truyVan.denNgayKhongBaoGom(),context.idCoSo(),department);
                return duLieu.loadDuLieuBaoCao(query,loai).stream().filter(p -> chiDinhTrongPhamVi(context,p.id())).toList();
            } else throw new SecurityException("Loại phiếu cần phạm vi phân công riêng.");
        }
        return duLieu.loadDuLieuBaoCao(new TruyVan(truyVan.tuNgay(),truyVan.denNgayKhongBaoGom(),
                context.idCoSo(),department,doctor), loai);
    }
}
