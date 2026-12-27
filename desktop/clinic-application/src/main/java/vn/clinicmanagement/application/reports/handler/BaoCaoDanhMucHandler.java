package vn.clinicmanagement.application.reports.handler;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.reports.interfaces.IBaoCaoDanhMucRepository;
import vn.clinicmanagement.application.reports.print.BaoCaoMau;

public final class BaoCaoDanhMucHandler {
    private final IBaoCaoDanhMucRepository duLieu;

    public BaoCaoDanhMucHandler(IBaoCaoDanhMucRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay danh muc bao cao
    public List<BaoCaoMau> getDanhMucBaoCao() throws IOException {
        return duLieu.getDanhMucBaoCao();
    }

    // Lay danh muc bao cao mac dinh
    public List<BaoCaoMau> getDanhMucBaoCaoMacDinh() throws IOException {
        return duLieu.getDanhMucBaoCaoMacDinh();
    }

    // Luu danh muc bao cao
    public void saveDanhMucBaoCao(List<BaoCaoMau> danhMucBaoCao) throws IOException {
        duLieu.saveDanhMucBaoCao(danhMucBaoCao);
    }

}
