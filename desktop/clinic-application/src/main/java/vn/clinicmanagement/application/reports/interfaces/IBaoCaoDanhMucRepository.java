package vn.clinicmanagement.application.reports.interfaces;

import java.io.IOException;
import java.util.List;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;

public interface IBaoCaoDanhMucRepository {
    List<BaoCaoMau> getDanhMucBaoCao() throws IOException;
    List<BaoCaoMau> getDanhMucBaoCaoMacDinh() throws IOException;
    void saveDanhMucBaoCao(List<BaoCaoMau> danhMucBaoCao) throws IOException;
}
