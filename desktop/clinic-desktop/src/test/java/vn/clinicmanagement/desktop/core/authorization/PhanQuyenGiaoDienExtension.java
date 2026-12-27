package vn.clinicmanagement.desktop.core.authorization;
import org.junit.jupiter.api.extension.*;
import vn.clinicmanagement.desktop.core.session.*;
public final class PhanQuyenGiaoDienExtension implements BeforeEachCallback, BeforeTestExecutionCallback, AfterEachCallback {
    private AutoCloseable scope;
    private AutoCloseable warehouses;
    private AutoCloseable clinicalScope;
    @Override public void beforeEach(ExtensionContext context) {
        PhanQuyenDesktopFixture.reset();
        scope = PhanQuyenDesktop.dungDichVu(PhanQuyenDesktopFixture.dichVu());
        clinicalScope = PhanQuyenDesktop.dungPhamViCanLamSang(new vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang() {
            public boolean coQuyenXem(vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh c) { return c != null; }
            public boolean hasQuyenXem(vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh c, int id) { return c != null && id > 0; }
            public boolean hasQuyenChiDinhDichVu(vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh c, int id, Integer room) { return c != null && id > 0; }
            public boolean hasQuyenHuyChiDinhDichVu(vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh c, int id) { return c != null && id > 0; }
            public boolean hasQuyenGhiNhanKetQuaDichVu(vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh c, int id) { return c != null && id > 0; }
            public boolean hasQuyenThucHien(vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh c, int id, vn.clinicmanagement.domain.common.enums.HanhDongQuyen action) { return c != null && id > 0; }
        });
        warehouses=PhanQuyenDesktop.dungKhoPhamVi((vn.clinicmanagement.domain.repositories.IKhoRepository)java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(),new Class[]{vn.clinicmanagement.domain.repositories.IKhoRepository.class},(proxy,method,args)-> {
                    var c=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
                    var k=new vn.clinicmanagement.domain.inventory.Kho(); k.setId(1); k.setMaCoSo(c==null?1:c.idCoSo());
                    k.setTrangThai(vn.clinicmanagement.domain.common.enums.TrangThaiKho.HOAT_DONG);
                    return switch(method.getName()) {
                        case "getKhoTheoCoSo" -> java.util.List.of(k);
                        case "findKhoTheoId" -> java.util.Objects.equals(args[0],1) ? java.util.Optional.of(k) : java.util.Optional.empty();
                        case "isKhoDuocGiao" -> java.util.Objects.equals(args[0],1) && c!=null && java.util.Objects.equals(args[1],c.idCoSo());
                        default -> throw new UnsupportedOperationException(method.getName());
                    };
                }));
        PhienThuNganKiemThu.login(context.getRequiredTestClass().getSimpleName().equals("BacSiTramKetNoiTest") ? "DOCTOR" : "ADMIN");
    }
    @Override public void beforeTestExecution(ExtensionContext context) {
        var session=NguoiDungPhien.getInstance();
        if(!session.isLoggedOn()) PhienThuNganKiemThu.login(context.getRequiredTestClass().getSimpleName().equals("BacSiTramKetNoiTest") ? "DOCTOR" : "ADMIN");
        else PhienThuNganKiemThu.ensureLifecycle();
    }
    @Override public void afterEach(ExtensionContext context) throws Exception {
        if(warehouses!=null) warehouses.close();
        if(clinicalScope!=null) clinicalScope.close();
        if(scope!=null) scope.close();
        PhanQuyenDesktopFixture.reset();
        NguoiDungPhien.getInstance().clearSession();
    }
}
