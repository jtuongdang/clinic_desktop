package vn.clinicmanagement.desktop.core.session;

import java.time.Instant;
import java.util.UUID;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;

public final class PhienThuNganKiemThu {
    private PhienThuNganKiemThu() {}
    public static void ensureLifecycle() {
        var session=NguoiDungPhien.getInstance();
        if(session.isLoggedOn() && session.getSessionId()==null) {
            var now=Instant.now();
            session.setLifecycleMetadata(UUID.randomUUID().toString(),now,now,now.plusSeconds(3600));
        }
    }
    public static void login(String role) {
        var phien=NguoiDungPhien.getInstance();
        phien.setSession(1,"test","Test",new RoleChoice(1,role,role),new WorkScopeChoice(1,"Test",1,"Test"));
        var hienTai=Instant.now();
        phien.setLifecycleMetadata(UUID.randomUUID().toString(),hienTai,hienTai,hienTai.plusSeconds(3600));
    }
}
