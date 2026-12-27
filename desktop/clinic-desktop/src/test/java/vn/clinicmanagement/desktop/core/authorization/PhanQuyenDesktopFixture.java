package vn.clinicmanagement.desktop.core.authorization;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.identity.*;
import vn.clinicmanagement.domain.repositories.*;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Test accounts, active assignments and explicit permission rows. Production still defaults to deny. */
public final class PhanQuyenDesktopFixture {
    private static final Map<UUID, PhanQuyenNguCanh> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> OVERRIDES = new ConcurrentHashMap<>();
    public static void datQuyen(String role, String module, HanhDongQuyen action, boolean allowed) { OVERRIDES.put(role + "/" + module + "/" + action, allowed); }
    public static void reset() { OVERRIDES.clear(); SESSIONS.clear(); CURRENT.remove(); }
    private static final ThreadLocal<PhanQuyenNguCanh> CURRENT = new ThreadLocal<>();
    private PhanQuyenDesktopFixture() {}

    public static PhanQuyenNguCanh nguCanh(int employee, int role, String code, int facility, int department, UUID session) {
        UUID unique = session == null ? null : UUID.nameUUIDFromBytes(
                (session + "/" + employee + "/" + role + "/" + code + "/" + facility + "/" + department).getBytes(StandardCharsets.UTF_8));
        var context = new PhanQuyenNguCanh(employee, role, code, facility, department, unique);
        if (context.isValid()) SESSIONS.put(unique, context);
        CURRENT.set(context);
        return context;
    }

    public static <T extends BoXuLyCoPhanQuyen> T gan(T handler) {
        handler.ganPhanQuyen(dichVu(Set.of("CancelLuotKhamHandler", "TransferLuotKhamHandler", "RecordSinhHieuDauHieuHandler").contains(handler.getClass().getSimpleName())));
        handler.ganNguCanhHienTai(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh::current);
        return handler;
    }

    public static PhanQuyenDichVu dichVu() { return dichVu(false); }

    private static PhanQuyenDichVu dichVu(boolean receptionistTransfer) {
        ThreadLocal<PhanQuyenNguCanh> evaluated = new ThreadLocal<>();
        INhanVienRepository employees = (INhanVienRepository) Proxy.newProxyInstance(
                INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class}, (proxy, method, args) -> {
                    int employee = args != null && args.length > 0 && args[0] instanceof Integer ? (int) args[0] : 0;
                    var current = evaluated.get();
                    var contexts = current != null && current.idNhanVien() == employee ? List.of(current) : List.<PhanQuyenNguCanh>of();
                    return switch (method.getName()) {
                        case "findTheoId" -> {
                            NhanVien nv = new NhanVien(); nv.setId(employee); nv.setHoatDong(true);
                            yield contexts.isEmpty() ? Optional.empty() : Optional.of(nv);
                        }
                        case "getVaiTroDaPhanCong" -> contexts.stream().map(c -> {
                            var role = new VaiTro(); role.setId(c.idVaiTro()); role.setTenVaiTro(c.maVaiTro()); return role;
                        }).collect(java.util.stream.Collectors.toMap(v -> v.getId() + "/" + v.getTenVaiTro(), v -> v, (a,b) -> a)).values().stream().toList();
                        case "getPhamViLamViecDaPhanCong" -> contexts.stream().map(c -> new NhanVienWorkPhamVi(c.idCoSo(), "Test facility", c.idKhoa(), "Test department")).distinct().toList();
                        default -> null;
                    };
                });
        IHeThongRepository system = new IHeThongRepository() {
            public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
            public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int id) {
                var current = evaluated.get();
                var codes = current != null && current.idVaiTro() == id ? Set.of(current.maVaiTro().trim().toUpperCase(Locale.ROOT)) : Set.<String>of();
                List<MaTranPhanQuyen> rows = new ArrayList<>();
                for (var module : MaPhanHeQuyen.values()) for (var action : HanhDongQuyen.values()) {
                    if (!action.apDungCho(module.ma()) || codes.stream().noneMatch(code -> seeded(code, module.ma(), action) || receptionistTransfer && code.equals("RECEPTIONIST") && module.ma().equals("BENH_AN_DIEN_TU") && action == HanhDongQuyen.SUA)) continue;
                    var row = new MaTranPhanQuyen(); row.setMaVaiTro(id); row.setPhanHe(module.ma()); row.setHanhDong(action);
                    row.setDuocPhep(true); row.setPhamViDuLieu(phamVi(current.maVaiTro(), module.ma(), action)); rows.add(row);
                }
                return rows;
            }
        };
        return new PhanQuyenDichVu(session -> {
            var current = SESSIONS.get(session);
            var live = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
            if (live != null && live.idPhien().equals(session)) {
                current = live;
            }
            evaluated.set(current);
            return Optional.ofNullable(current).map(c -> new ITraCuuPhienHoatDong.ActiveSession(c.idPhien(), c.idNhanVien(), c.idVaiTro(), c.maVaiTro(), c.idCoSo(), c.idKhoa(), true, true, true));
        }, employees, system);
    }

    private static PhamViDuLieu phamVi(String vaiTro, String module, HanhDongQuyen action) {
        if (module.equals("NHAN_SU") && action == HanhDongQuyen.XEM_DU_LIEU_CA_NHAN) return PhamViDuLieu.CA_NHAN;
        if (module.equals("BAO_CAO") && action.hoTroPhamVi(module, PhamViDuLieu.CO_SO)
                && !vaiTro.equals("DOCTOR")) return PhamViDuLieu.CO_SO;
        if (module.equals("VIEN_PHI") && action.hoTroPhamVi(module, PhamViDuLieu.CO_SO)) {
            if (vaiTro.equals("DOCTOR")) {
                return action == HanhDongQuyen.XEM_HOA_DON ? PhamViDuLieu.PHAN_CONG : PhamViDuLieu.KHOA_PHONG;
            }
            return PhamViDuLieu.CO_SO;
        }
        if (module.equals("LICH_HEN") && action.hoTroPhamVi(module, PhamViDuLieu.CO_SO)
                && Set.of("ADMIN", "RECEPTIONIST").contains(vaiTro)) return PhamViDuLieu.CO_SO;
        return PhamViDuLieu.KHOA_PHONG;
    }

    public static boolean seeded(String role, String module, HanhDongQuyen action) {
        var explicit = OVERRIDES.get(role + "/" + module + "/" + action);
        if (explicit != null) return explicit;
        if (module.equals("NHAN_SU") && action == HanhDongQuyen.XEM_DU_LIEU_CA_NHAN) return true;
        if (role.equals("ADMIN")) return true;
        if (role.equals("RECEPTIONIST") && module.equals("BENH_AN_DIEN_TU") && action == HanhDongQuyen.THAO_TAC_TOAN_CO_SO) return true;
        if (Set.of(HanhDongQuyen.THAO_TAC_TOAN_CO_SO,HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA,HanhDongQuyen.XEM_LUOT_TOAN_KHOA,
                HanhDongQuyen.XEM_TAT_CA_KHOA,HanhDongQuyen.QUAN_LY_TU_TRUC,HanhDongQuyen.QUAN_LY_PHAN_QUYEN).contains(action)) return false;
        return switch (module) {
            case "BENH_AN_DIEN_TU", "DON_THUOC", "TIEN_SU_BENH" -> role.equals("DOCTOR") || role.equals("RECEPTIONIST") && action == HanhDongQuyen.XEM
                    || module.equals("DON_THUOC") && role.equals("PHARMACIST") && action == HanhDongQuyen.XEM;
            case "TIEP_DON", "BENH_NHAN" -> role.equals("RECEPTIONIST");
            case "LICH_HEN" -> role.equals("RECEPTIONIST") || role.equals("DOCTOR") && action == HanhDongQuyen.XEM;
            case "VIEN_PHI" -> role.equals("DOCTOR") && action == HanhDongQuyen.XEM_HOA_DON || role.equals("CASHIER") || Set.of("DOCTOR","RECEPTIONIST").contains(role) && (action == HanhDongQuyen.DOI_DOI_TUONG_CHI_TRA || action == HanhDongQuyen.XEM);
            case "CAN_LAM_SANG" -> role.equals("RECEPTIONIST") && action == HanhDongQuyen.XEM || role.equals("LAB_TECH") || role.equals("DOCTOR") && action != HanhDongQuyen.DUYET;
            case "KHO" -> Set.of("PHARMACIST", "WAREHOUSE_MANAGER").contains(role) || role.equals("DOCTOR") && action == HanhDongQuyen.XEM;
            case "NHAN_SU" -> Set.of("HR_ADMIN", "MANAGER").contains(role);
            case "BAO_CAO" -> switch (action) {
                case XEM_BAO_CAO_DOANH_THU, XEM_BAO_CAO_TOAN_CO_SO -> Set.of("DIRECTOR", "ACCOUNTANT").contains(role);
                case XEM_BAO_CAO_KHO -> Set.of("DIRECTOR","PHARMACIST").contains(role);
                case XEM_BAO_CAO_LUOT_KHAM -> Set.of("DIRECTOR", "DOCTOR").contains(role);
                default -> false;
            };
            case "KIEM_TOAN" -> role.equals("AUDITOR");
            case "DANH_MUC" -> role.equals("PHARMACIST") || action == HanhDongQuyen.XEM && Set.of("DOCTOR", "RECEPTIONIST", "LAB_TECH").contains(role);
            default -> false;
        };
    }
    public static vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot.Services coPhamVi(
            vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot.Services services) {
        var scope=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        var delegate=services.examQueue();
        var type=vn.clinicmanagement.application.examination.interfaces.IKhamBenhHangDoiRepository.class;
        var queue=(vn.clinicmanagement.application.examination.interfaces.IKhamBenhHangDoiRepository) Proxy.newProxyInstance(
                type.getClassLoader(),new Class<?>[]{type},(p,m,a)->{
                    if(m.getName().equals("getHangDoiTrongPhamVi")) {
                        org.junit.jupiter.api.Assertions.assertEquals(scope.idCoSo(),a[0]);
                        org.junit.jupiter.api.Assertions.assertEquals(scope.idKhoa(),a[2]);
                        return delegate.getHangDoiKhamBenhTheoTieuChi((int)a[0],(int)a[1],scope.maVaiTro(),(int)a[2],(int)a[3],(java.time.LocalDate)a[4],(java.time.LocalDate)a[5]);
                    }
                    if(m.getName().equals("getLichSuTrongPhamVi")) {
                        org.junit.jupiter.api.Assertions.assertEquals(scope.idCoSo(),a[1]);
                        org.junit.jupiter.api.Assertions.assertEquals("ADMIN".equals(scope.maVaiTro()) ? 0 : scope.idKhoa(),a[2]);
                        return delegate.getLichSuLuotKhamBenhNhan((int)a[0]);
                    }
                    try { return m.invoke(delegate,a); } catch(java.lang.reflect.InvocationTargetException ex) { throw ex.getCause(); }
                });
        try {
            var components=services.getClass().getRecordComponents();
            Object[] args=new Object[components.length];Class<?>[] types=new Class<?>[components.length];
            for(int i=0;i<components.length;i++) { types[i]=components[i].getType();args[i]=components[i].getName().equals("examQueue")?queue:components[i].getAccessor().invoke(services); }
            return (vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot.Services)services.getClass().getDeclaredConstructor(types).newInstance(args);
        } catch(ReflectiveOperationException ex) { throw new IllegalStateException(ex); }
    }
}
