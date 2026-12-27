package vn.clinicmanagement.application.testing;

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
public final class PhanQuyenTestFixture {
    private static final Map<UUID, PhanQuyenNguCanh> SESSIONS = new ConcurrentHashMap<>();
    private static final ThreadLocal<PhanQuyenNguCanh> CURRENT = new ThreadLocal<>();
    private PhanQuyenTestFixture() {}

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
        handler.ganNguCanhHienTai(CURRENT::get);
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
            var current = SESSIONS.get(session); evaluated.set(current);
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

    private static boolean seeded(String role, String module, HanhDongQuyen action) {
        if (module.equals("NHAN_SU") && action == HanhDongQuyen.XEM_DU_LIEU_CA_NHAN) return true;
        if (role.equals("ADMIN")) return true;
        if (role.equals("RECEPTIONIST") && module.equals("BENH_AN_DIEN_TU") && action == HanhDongQuyen.THAO_TAC_TOAN_CO_SO) return true;
        if (Set.of(HanhDongQuyen.THAO_TAC_TOAN_CO_SO,HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA,HanhDongQuyen.XEM_LUOT_TOAN_KHOA,
                HanhDongQuyen.XEM_TAT_CA_KHOA,HanhDongQuyen.QUAN_LY_TU_TRUC,HanhDongQuyen.QUAN_LY_PHAN_QUYEN).contains(action)) return false;
        return switch (module) {
            case "BENH_AN_DIEN_TU", "DON_THUOC", "TIEN_SU_BENH" -> role.equals("DOCTOR") || role.equals("RECEPTIONIST") && action == HanhDongQuyen.XEM;
            case "TIEP_DON", "BENH_NHAN" -> role.equals("RECEPTIONIST");
            case "LICH_HEN" -> role.equals("RECEPTIONIST") || role.equals("DOCTOR") && action == HanhDongQuyen.XEM;
            case "VIEN_PHI" -> role.equals("DOCTOR") && action == HanhDongQuyen.XEM_HOA_DON || role.equals("CASHIER") || Set.of("DOCTOR","RECEPTIONIST").contains(role) && action == HanhDongQuyen.DOI_DOI_TUONG_CHI_TRA;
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
    public static PhanQuyenNguCanh taiKhoan(String role) {
        return nguCanh(101, Math.abs(Objects.toString(role, "INVALID").hashCode()) % 100000 + 1,
                role, 1, 1, UUID.randomUUID());
    }

    public static vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh actor(PhanQuyenNguCanh c) {
        return new vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh(c.idNhanVien(), c.idVaiTro(), c.maVaiTro(), c.idCoSo(), c.idKhoa(), "TEST", UUID.randomUUID());
    }

    public static vn.clinicmanagement.application.attendance.record.RecordChamCongCommand coPhien(vn.clinicmanagement.application.attendance.record.RecordChamCongCommand q) {
        if (q.nguCanhPhanQuyen() != null) return q;
        var c = taiKhoan("DOCTOR");
        return new vn.clinicmanagement.application.attendance.record.RecordChamCongCommand(q.maLichLamViec(), q.loai(), q.mocThoiGian(), q.gioVao(), q.gioRa(), c, actor(c));
    }
    public static vn.clinicmanagement.application.attendance.get.GetChamCongTheoKyQuery coPhien(vn.clinicmanagement.application.attendance.get.GetChamCongTheoKyQuery q) {
        return q.nguCanhPhanQuyen() != null ? q : new vn.clinicmanagement.application.attendance.get.GetChamCongTheoKyQuery(q.idNhanVien(), q.ngayBatDau(), q.ngayKetThuc(), q.idKyChamCong(), taiKhoan("ADMIN"), null);
    }
    public static vn.clinicmanagement.application.payroll.calculate.CalculateTienLuongCommand coPhien(vn.clinicmanagement.application.payroll.calculate.CalculateTienLuongCommand q) {
        return q.nguCanhPhanQuyen() != null ? q : new vn.clinicmanagement.application.payroll.calculate.CalculateTienLuongCommand(q.idKyLuong(), q.idNhanVien(), q.luongCoBan(), q.heSoLuong(), q.tongPhuCap(), q.tongPhiKham(), q.tongKhoanTru(), taiKhoan("ADMIN"));
    }
    public static vn.clinicmanagement.application.payroll.get.GetTienLuongTheoKyQuery coPhien(vn.clinicmanagement.application.payroll.get.GetTienLuongTheoKyQuery q) {
        return q.nguCanhPhanQuyen() != null ? q : new vn.clinicmanagement.application.payroll.get.GetTienLuongTheoKyQuery(q.idKyLuong(), q.thang(), q.nam(), taiKhoan("ADMIN"));
    }
    public static vn.clinicmanagement.application.facility.create.CreatePhongCommand coPhien(vn.clinicmanagement.application.facility.create.CreatePhongCommand q) {
        if(q.nguCanhPhanQuyen() != null) return q;
        var c=nguCanh(101,1,q.getCurrentUserRole(),Math.max(1,q.getMaCoSo()),Math.max(1,q.getMaKhoa()),UUID.randomUUID());
        return new vn.clinicmanagement.application.facility.create.CreatePhongCommand(c,q.getMaPhong(),q.getTenPhong(),q.getMaKhoa(),q.getMaCoSo(),q.getLoaiPhong(),q.getViTri());
    }
    public static vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoQuery coPhien(vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoQuery q) {
        if (q.getAuthorizationContext()!=null) return q;
        var c=taiKhoan(q.getEffectiveRole());
        return new vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoQuery(q.getCurrentUserRole(),q.getFromDate(),q.getToDate(),q.getFacilityId(),q.getDepartmentId(),c,q.getAuditActorContext());
    }
    public static vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeQuery coPhien(vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeQuery q) {
        if (q.getAuthorizationContext()!=null) return q;
        var c=taiKhoan(q.getEffectiveRole());
        return new vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeQuery(q.getCurrentUserRole(),q.getFromDate(),q.getToDate(),q.getFacilityId(),q.getDepartmentId(),c,q.getAuditActorContext());
    }
    public static vn.clinicmanagement.application.reports.get.GetKhoBaoCaoQuery coPhien(vn.clinicmanagement.application.reports.get.GetKhoBaoCaoQuery q) {
        if (q.getAuthorizationContext()!=null) return q;
        var c=taiKhoan(q.getEffectiveRole());
        return new vn.clinicmanagement.application.reports.get.GetKhoBaoCaoQuery(q.getCurrentUserRole(),q.getFromDate(),q.getToDate(),q.getWarehouseId(),q.getExpiryAlertDays(),c,q.getAuditActorContext());
    }
    public static vn.clinicmanagement.application.audit.get.GetKiemToanNhatKyQuery coPhien(vn.clinicmanagement.application.audit.get.GetKiemToanNhatKyQuery q) {
        if(q.nguCanhPhanQuyen()!=null)return q;
        return new vn.clinicmanagement.application.audit.get.GetKiemToanNhatKyQuery(taiKhoan(q.getCurrentUserRole()),q.getActor(),q.getResourceType(),q.getActionCode(),q.getFromTime(),q.getToTime(),q.getPage(),q.getPageSize());
    }
}
