package vn.clinicmanagement.application.reception;

import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.register.DangKyBienNhan;

import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.facility.CoSo;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.BenhNhanDinhDanhXungDotNgoaiLe;
import vn.clinicmanagement.domain.repositories.IBaoHiemRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanCoSoRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterBenhNhanTrungLapCCCDTest {
    private static final UUID MA_PHIEN =
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final PhanQuyenNguCanh NGU_CANH =
            new PhanQuyenNguCanh(1, 31, "RECEPTIONIST", 1, 2, MA_PHIEN);

    @Test
    void duplicateDuringPatientInsertReturnsGuidanceAndRollsBackBeforeInsuranceOrVisit() {
        AtomicInteger baoHiemCacLanGoi = new AtomicInteger();
        AtomicInteger luotKhamCacLanGoi = new AtomicInteger();
        AtomicInteger benhNhanChenCacLanGoi = new AtomicInteger();

        IBenhNhanRepository cacBenhNhan = proxy(IBenhNhanRepository.class, (method, args) -> {
            if (method.equals("findTheoCCCDTrongPhamVi")) return Optional.empty();
            if (method.equals("them")) {
                benhNhanChenCacLanGoi.incrementAndGet();
                throw new BenhNhanDinhDanhXungDotNgoaiLe();
            }
            return defaultValue(method);
        });
        IBaoHiemRepository baoHiem = proxy(IBaoHiemRepository.class, (method, args) -> {
            baoHiemCacLanGoi.incrementAndGet();
            return defaultValue(method);
        });
        IPhongKhamRepository cacPhong = proxy(IPhongKhamRepository.class, (method, args) -> {
            if (method.equals("findTheoId")) return Optional.of(activeRoom());
            return defaultValue(method);
        });
        ITiepDonHangDoiRepository hangDoi = proxy(ITiepDonHangDoiRepository.class, (method, args) -> {
            if (method.equals("dangKyLuotKham")) luotKhamCacLanGoi.incrementAndGet();
            return method.equals("getHangDoiTiepDon") || method.equals("getTongHopPhongKhamTheoNgay") ? List.of() : defaultValue(method);
        });
        AtomicInteger hoanTacCacLanGoi = new AtomicInteger();
        ITransactionBoundary quanLyGiaoDich = new ITransactionBoundary() {
            @Override
            public <T> KetQua<T> inTransaction(java.util.function.Supplier<KetQua<T>> operation) {
                KetQua<T> ketQua = operation.get();
                if (ketQua.isFailure()) hoanTacCacLanGoi.incrementAndGet();
                return ketQua;
            }
        };
        IBenhNhanCoSoRepository benhNhanCacCoSo = proxy(IBenhNhanCoSoRepository.class,
                (method, args) -> method.equals("ensureLienKetConHieuLuc") ? true : defaultValue(method));
        RegisterBenhNhanHandler boXuLy = new RegisterBenhNhanHandler(cacBenhNhan, benhNhanCacCoSo, baoHiem, cacPhong,
                hangDoi, quanLyGiaoDich, noOpAudit(), authorizationService(),
                proxy(vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository.class, (method, args) -> {
                    var dichVu = new vn.clinicmanagement.domain.service.DanhMucDichVu(); dichVu.setId(11);
                    dichVu.setLoaiDichVu(vn.clinicmanagement.domain.common.enums.LoaiDichVu.KHAM); dichVu.setHoatDong(true);
                    return method.equals("findDichVuTheoId") ? Optional.of(dichVu) : defaultValue(method);
                }));

        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setHo("Nguyen");
        benhNhan.setTen("Synthetic");
        benhNhan.setNgaySinh(LocalDate.of(1990, 1, 1));
        benhNhan.setSoCCCD("synthetic-cccd");
        BaoHiem the = new BaoHiem();
        the.setSoBaoHiem("synthetic-insurance");
        the.setNgayHetHan(LocalDate.of(2030, 1, 1));
        RegisterBenhNhanCommand lenh = new RegisterBenhNhanCommand(benhNhan, the, 3, 11,
                "Khám bệnh", "Synthetic test", DoiTuongKham.BHYT, false, 1, NGU_CANH,
                new KiemToanTacNhanNguCanh(1, 31, "RECEPTIONIST", 1, 2, "test-station", MA_PHIEN));

        KetQua<DangKyBienNhan> ketQua = boXuLy.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("PATIENT_REGISTRATION_FAILED", ketQua.getError().orElseThrow().ma());
        assertFalse(ketQua.getError().orElseThrow().thongDiep().toLowerCase().contains("cccd"));
        assertEquals(1, benhNhanChenCacLanGoi.get());
        assertEquals(1, hoanTacCacLanGoi.get());
        assertEquals(0, baoHiemCacLanGoi.get());
        assertEquals(0, luotKhamCacLanGoi.get());
        assertFalse(ketQua.getError().orElseThrow().thongDiep().contains("synthetic-cccd"));
    }

    private static PhanQuyenDichVu authorizationService() {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(NGU_CANH.idNhanVien());
        VaiTro vaiTro = new VaiTro();
        vaiTro.setId(NGU_CANH.idVaiTro());
        vaiTro.setTenVaiTro(NGU_CANH.maVaiTro());
        INhanVienRepository nhanVienKhoLuuTru = proxy(INhanVienRepository.class, (method, args) -> switch (method) {
            case "findTheoId" -> Optional.of(nhanVien);
            case "getVaiTroDaPhanCong" -> List.of(vaiTro);
            case "getPhamViLamViecDaPhanCong" -> List.of(new NhanVienWorkPhamVi(
                    1, "Synthetic facility", 2, "Synthetic department"));
            default -> defaultValue(method);
        });
        IHeThongRepository heThongKhoLuuTru = new IHeThongRepository() {
            @Override
            public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
                return List.of(permission("PATIENT", HanhDongQuyen.TAO),
                        permission("RECEPTION", HanhDongQuyen.TAO));
            }
            @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
        };
        ITraCuuPhienHoatDong congHoatDongPhien = id -> Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                id, NGU_CANH.idNhanVien(), NGU_CANH.idVaiTro(), NGU_CANH.maVaiTro(),
                NGU_CANH.idCoSo(), NGU_CANH.idKhoa(), true, true, true));
        return new PhanQuyenDichVu(congHoatDongPhien, nhanVienKhoLuuTru, heThongKhoLuuTru);
    }

    private static IKiemToanWriteRepository noOpAudit() {
        return new IKiemToanWriteRepository() {
            @Override public void recordTrongGiaoDichHienTai(vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu entry) {}
            @Override public void recordDocLap(vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnTrongGiaoDichHienTai(
                    vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnDocLap(
                    vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu entry) {}
        };
    }

    private static MaTranPhanQuyen permission(String module, HanhDongQuyen action) {
        MaTranPhanQuyen quyen = new MaTranPhanQuyen();
        quyen.setId(1);
        quyen.setMaVaiTro(NGU_CANH.idVaiTro());
        quyen.setPhanHe(module);
        quyen.setHanhDong(action);
        quyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
        quyen.setDuocPhep(true);
        return quyen;
    }

    private static PhongKham activeRoom() {
        CoSo coSo = new CoSo();
        coSo.setId(1);
        Khoa khoa = new Khoa();
        khoa.setId(2);
        khoa.setCoSo(coSo);
        PhongKham phong = new PhongKham();
        phong.setId(3);
        phong.setMaKhoa(2);
        phong.setKhoa(khoa);
        return phong;
    }

    private static <T> T proxy(Class<T> type, Invocation invocation) {
        Object doiTuongDaiDien = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (instance, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> instance == args[0];
                    case "hashCode" -> System.identityHashCode(instance);
                    case "toString" -> type.getSimpleName() + " test proxy";
                    default -> null;
                };
            }
            return invocation.invoke(method.getName(), args);
        });
        return type.cast(doiTuongDaiDien);
    }

    private static Object defaultValue(String method) {
        return switch (method) {
            case "findTheoId", "findBaoHiemMoiNhatTheoBenhNhan", "findTheoCCCD", "findTheoCCCDTrongPhamVi", "findTheoSoDienThoai" -> Optional.empty();
            default -> null;
        };
    }

    @FunctionalInterface
    private interface Invocation {
        Object invoke(String method, Object[] args);
    }
}
