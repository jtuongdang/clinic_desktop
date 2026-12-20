package vn.clinicmanagement.application.payroll;

import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;
import vn.clinicmanagement.application.payroll.policy.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.application.payroll.interfaces.ICauHinhThamSoLuongRepository;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

final class CauHinhThamSoLuongHandlerTest {
    private static final UUID MA_PHIEN = UUID.randomUUID();
    private static final PhanQuyenNguCanh QUAN_TRI = new PhanQuyenNguCanh(1, 1, "ADMIN", 1, 1, MA_PHIEN);
    private static final PhanQuyenNguCanh BAC_SI_THANH_VIEN = new PhanQuyenNguCanh(2, 2, "DOCTOR", 1, 1, MA_PHIEN);

    @Test
    void adminSavesValidPolicyWithBhxhAndOtAndAudits() {
        var soLuongDaLuu = new AtomicInteger();
        var soLuongKiemToan = new AtomicInteger();
        var boXuLy = new CauHinhThamSoLuongHandler(
                repo(soLuongDaLuu), auth(QUAN_TRI), audit(soLuongKiemToan), directTx());

        var chinhSach = new CauHinhThamSoLuongDTO(
                0, 2, "DOCTOR", 5, "Nội tổng hợp",
                new BigDecimal("45000"), new BigDecimal("26"), new BigDecimal("208"),
                new BigDecimal("1.50"), new BigDecimal("250000"), new BigDecimal("500000"),
                CauHinhThamSoLuongDTO.TY_LE_BAO_HIEM_XA_HOI_MAC_DINH, true);

        var res = boXuLy.save(chinhSach, QUAN_TRI);
        assertTrue(res.isSuccess());
        assertEquals(1, soLuongDaLuu.get());
        assertEquals(1, soLuongKiemToan.get());
    }

    @Test
    void rejectsInvalidValuesAndNonAdminRole() {
        var soLuongDaLuu = new AtomicInteger();
        var boXuLy = new CauHinhThamSoLuongHandler(
                repo(soLuongDaLuu), auth(QUAN_TRI), audit(new AtomicInteger()), directTx());

        var khongHopLeBhxh = new CauHinhThamSoLuongDTO(
                0, null, "", null, "",
                new BigDecimal("30000"), new BigDecimal("26"), new BigDecimal("208"),
                new BigDecimal("1.50"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1.20"), true);
        assertEquals("INVALID_PAYROLL_POLICY", boXuLy.save(khongHopLeBhxh, QUAN_TRI).getErrorCode().orElseThrow());

        var hopLe = new CauHinhThamSoLuongDTO(
                0, null, "", null, "",
                new BigDecimal("30000"), new BigDecimal("26"), new BigDecimal("208"),
                new BigDecimal("1.50"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("0.1050"), true);
        assertEquals("AUTHORIZATION_DENIED", boXuLy.save(hopLe, BAC_SI_THANH_VIEN).getErrorCode().orElseThrow());
        assertEquals("AUTHORIZATION_DENIED", boXuLy.delete(2, BAC_SI_THANH_VIEN).getErrorCode().orElseThrow());
        assertEquals(0, soLuongDaLuu.get());
    }

    private static ICauHinhThamSoLuongRepository repo(AtomicInteger savedCount) {
        return new ICauHinhThamSoLuongRepository() {
            @Override public List<CauHinhThamSoLuongDTO> getDanhSachThamSoLuong() { return List.of(); }
            @Override public KetQua<Integer> saveThamSoLuong(CauHinhThamSoLuongDTO policy, int actorId) {
                savedCount.incrementAndGet();
                return KetQua.success(policy.id() > 0 ? policy.id() : 9);
            }
            @Override public KetQua<Integer> deleteThamSoLuong(int id, int actorId) { return KetQua.success(id); }
        };
    }

    private static ITransactionBoundary directTx() {
        return new ITransactionBoundary() {
            @Override public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> op) { return op.get(); }
        };
    }

    private static IKiemToanWriteRepository audit(AtomicInteger counter) {
        return (IKiemToanWriteRepository) Proxy.newProxyInstance(
                IKiemToanWriteRepository.class.getClassLoader(), new Class<?>[]{IKiemToanWriteRepository.class},
                (proxy, method, args) -> {
                    counter.incrementAndGet();
                    return null;
                });
    }

    private static PhanQuyenDichVu auth(PhanQuyenNguCanh ctx) {
        var phien = new ActiveSession(ctx.idPhien(), ctx.idNhanVien(), ctx.idVaiTro(), ctx.maVaiTro(),
                ctx.idCoSo(), ctx.idKhoa(), true, true, true);
        var nv = new NhanVien();
        nv.setId(ctx.idNhanVien());
        nv.setHoatDong(true);
        var vaiTro = new VaiTro();
        vaiTro.setId(ctx.idVaiTro());
        vaiTro.setTenVaiTro(ctx.maVaiTro());
        var empRepo = (INhanVienRepository) Proxy.newProxyInstance(
                INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class},
                (p, m, a) -> switch (m.getName()) {
                    case "findTheoId" -> Optional.of(nv);
                    case "getVaiTroDaPhanCong" -> List.of(vaiTro);
                    case "getPhamViLamViecDaPhanCong" -> List.of(new NhanVienWorkPhamVi(ctx.idCoSo(), "A", ctx.idKhoa(), "K1"));
                    default -> null;
                });
        var sysRepo = new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int id) {
                var grant=new MaTranPhanQuyen(); grant.setMaVaiTro(ctx.idVaiTro()); grant.setPhanHe("NHAN_SU");
                grant.setHanhDong(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.CAU_HINH_LUONG);
                grant.setPhamViDuLieu(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG); grant.setDuocPhep(true);
                return List.of(grant);
            }
            @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
        };
        return new PhanQuyenDichVu(id -> Optional.of(phien), empRepo, sysRepo);
    }
}
