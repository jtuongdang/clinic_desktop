package vn.clinicmanagement.application.patienthistory;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuHandler;
import vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuQuery;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.*;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.repositories.ITienSuBenhRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GetBenhNhanTienSuHandlerTest {
    private static final int MA_BENH_NHAN = 52;
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");

    @Test
    void adminWithAssignedScopeCanReadHistory() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.maVaiTroThanhVien2 = "ADMIN";
        assertTrue(duLieuKiemThu.handle(duLieuKiemThu.context(), duLieuKiemThu.actor()).isSuccess());
        assertEquals(List.of("query", "audit"), duLieuKiemThu.chiDinhThanhVien);
    }

    @Test
    void doctorWithExactScopeGrantQueriesThenAuditsBeforeReturningHistory() {
        Fixture duLieuKiemThu = new Fixture();
        TienSuBenh lichSu = history(91);
        duLieuKiemThu.cacLichSuThanhVien = List.of(lichSu);

        KetQua<List<TienSuBenh>> ketQua = duLieuKiemThu.handle(duLieuKiemThu.context(), duLieuKiemThu.actor());

        assertTrue(ketQua.isSuccess());
        assertEquals(List.of("query", "audit"), duLieuKiemThu.chiDinhThanhVien);
        assertEquals(MA_BENH_NHAN, duLieuKiemThu.maBenhNhanThanhVien2);
        assertEquals(MA_CO_SO, duLieuKiemThu.maCoSoThanhVien);
        assertEquals(MA_KHOA, duLieuKiemThu.maKhoaThanhVien);
        assertEquals(List.of(lichSu), ketQua.valueOrThrow());
        HeThongKiemToanNhapLieu banGhi = duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.get(0);
        assertEquals(KiemToanHanhDongMa.PATIENT_VIEW, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.PATIENT, banGhi.loaiTaiNguyen());
        assertEquals(MA_BENH_NHAN, banGhi.idTaiNguyen());
        assertEquals(MA_NHAN_VIEN, banGhi.idNhanVienTacDong());
        assertEquals(MA_VAI_TRO_THANH_VIEN, banGhi.idVaiTro());
        assertEquals("DOCTOR", banGhi.maVaiTro());
        assertEquals(MA_CO_SO, banGhi.idCoSo());
        assertEquals(MA_KHOA, banGhi.idKhoa());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
        assertNotNull(banGhi.thoiDiemPhatSinhUTC());
        assertEquals(duLieuKiemThu.maLienKetThanhVien, banGhi.maTuongQuan());
    }

    @Test
    void validDoctorReadWithNoRowsStillWritesAudit() {
        Fixture duLieuKiemThu = new Fixture();

        KetQua<List<TienSuBenh>> ketQua = duLieuKiemThu.handle(duLieuKiemThu.context(), duLieuKiemThu.actor());

        assertTrue(ketQua.isSuccess());
        assertTrue(ketQua.valueOrThrow().isEmpty());
        assertEquals(List.of("query", "audit"), duLieuKiemThu.chiDinhThanhVien);
    }

    @Test
    void assignedReceptionistWithAnExplicitPatientViewGrantCanReadHistory() {
        Fixture fixture = new Fixture();
        fixture.maVaiTroThanhVien2 = "RECEPTIONIST";
        var result = fixture.handle(fixture.context(), fixture.actor());
        assertTrue(result.isSuccess());
        assertEquals(1, fixture.khoLuuTruCacLanGoi);
        assertEquals(1, fixture.kiemToanThanhVien.cacBanGhiThanhVien.size());
    }

    @Test
    void missingPatientViewGrantIsDeniedWithoutQuery() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.maVaiTroThanhVien2 = "RECEPTIONIST";
        duLieuKiemThu.benhNhanCapQuyen = false;

        KetQua<List<TienSuBenh>> ketQua = duLieuKiemThu.handle(duLieuKiemThu.context(), duLieuKiemThu.actor());

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanGoi);
        assertEquals(1, duLieuKiemThu.phienCacKiemTra);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    @Test
    void mismatchedActorOrRevalidatedSessionIsDeniedWithoutQuery() {
        Fixture duLieuKiemThu = new Fixture();
        KiemToanTacNhanNguCanh khongKhopNguoiThucHien = new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "DOCTOR", MA_CO_SO + 1, MA_KHOA,
                "synthetic-workstation", duLieuKiemThu.maLienKetThanhVien);
        assertTrue(duLieuKiemThu.handle(duLieuKiemThu.context(), khongKhopNguoiThucHien).isFailure());
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanGoi);
        assertEquals(0, duLieuKiemThu.phienCacKiemTra);

        duLieuKiemThu = new Fixture();
        duLieuKiemThu.hoatDongMaPhienThanhVien = UUID.randomUUID();
        assertTrue(duLieuKiemThu.handle(duLieuKiemThu.context(), duLieuKiemThu.actor()).isFailure());
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanGoi);
        assertEquals(1, duLieuKiemThu.phienCacKiemTra);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    @Test
    void missingPatientGrantOrExactAssignedScopeIsDeniedWithoutQuery() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.benhNhanCapQuyen = false;
        assertTrue(duLieuKiemThu.handle(duLieuKiemThu.context(), duLieuKiemThu.actor()).isFailure());
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanGoi);

        duLieuKiemThu = new Fixture();
        duLieuKiemThu.chinhXacPhamViDaPhanCong = false;
        assertTrue(duLieuKiemThu.handle(duLieuKiemThu.context(), duLieuKiemThu.actor()).isFailure());
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanGoi);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    @Test
    void invalidPatientOrMissingContextDoesNotQuery() {
        Fixture duLieuKiemThu = new Fixture();
        KetQua<List<TienSuBenh>> khongHopLeBenhNhan = duLieuKiemThu.handle(
                new GetBenhNhanTienSuQuery(0, duLieuKiemThu.context(), duLieuKiemThu.actor()));
        KetQua<List<TienSuBenh>> conThieuNguCanh = duLieuKiemThu.handle(
                new GetBenhNhanTienSuQuery(MA_BENH_NHAN, null, duLieuKiemThu.actor()));

        assertTrue(khongHopLeBenhNhan.isFailure());
        assertTrue(conThieuNguCanh.isFailure());
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanGoi);
        assertEquals(0, duLieuKiemThu.phienCacKiemTra);
    }

    @Test
    void auditFailureReturnsNoHistory() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacLichSuThanhVien = List.of(history(92));
        duLieuKiemThu.kiemToanThanhVien.thatBaiThanhVien = new IllegalStateException("synthetic audit unavailable");

        KetQua<List<TienSuBenh>> ketQua = duLieuKiemThu.handle(duLieuKiemThu.context(), duLieuKiemThu.actor());

        assertTrue(ketQua.isFailure());
        assertEquals("PATIENT_HISTORY_AUDIT_FAILED", ketQua.getError().orElseThrow().ma());
        assertTrue(ketQua.getValue().isEmpty());
        assertEquals(List.of("query", "audit"), duLieuKiemThu.chiDinhThanhVien);
    }

    @Test
    void repositoryFailureDoesNotWriteSuccessfulReadAudit() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.khoLuuTruThatBai = new IllegalStateException("synthetic query unavailable");

        KetQua<List<TienSuBenh>> ketQua = duLieuKiemThu.handle(duLieuKiemThu.context(), duLieuKiemThu.actor());

        assertTrue(ketQua.isFailure());
        assertTrue(ketQua.getValue().isEmpty());
        assertEquals(List.of("query"), duLieuKiemThu.chiDinhThanhVien);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    private static TienSuBenh history(int id) {
        TienSuBenh lichSu = new TienSuBenh();
        lichSu.setId(id);
        lichSu.setMaBenhNhan(MA_BENH_NHAN);
        lichSu.setLoaiTienSu(LoaiTienSu.BENH_NEN);
        lichSu.setMoTa("synthetic history narrative");
        lichSu.setOwnershipScope(MA_CO_SO, MA_KHOA);
        return lichSu;
    }

    private static MaTranPhanQuyen patientViewGrant() {
        MaTranPhanQuyen capQuyen = new MaTranPhanQuyen();
        capQuyen.setMaVaiTro(MA_VAI_TRO_THANH_VIEN);
        capQuyen.setPhanHe("TIEN_SU_BENH");
        capQuyen.setHanhDong(HanhDongQuyen.XEM);
        capQuyen.setDuocPhep(true);
        capQuyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
        return capQuyen;
    }

    private static final class Fixture {
        final UUID maLienKetThanhVien = UUID.fromString("8be904d2-8d55-4c7f-9f4b-54d8e8435bbd");
        final List<String> chiDinhThanhVien = new ArrayList<>();
        final RecordingAudit kiemToanThanhVien = new RecordingAudit(chiDinhThanhVien);
        String maVaiTroThanhVien2 = "DOCTOR";
        UUID hoatDongMaPhienThanhVien = MA_PHIEN;
        boolean hoatDongThanhVien = true;
        boolean chinhXacPhamViDaPhanCong = true;
        boolean benhNhanCapQuyen = true;
        int phienCacKiemTra;
        int khoLuuTruCacLanGoi;
        int maBenhNhanThanhVien2;
        int maCoSoThanhVien;
        int maKhoaThanhVien;
        RuntimeException khoLuuTruThatBai;
        List<TienSuBenh> cacLichSuThanhVien = List.of();
        final ITienSuBenhRepository khoLuuTruThanhVien = new ITienSuBenhRepository() {
            @Override public List<TienSuBenh> getTienSuTheoBenhNhanTrongPhamVi(
                    int patientId, int facilityId, int departmentId) {
                chiDinhThanhVien.add("query");
                khoLuuTruCacLanGoi++;
                Fixture.this.maBenhNhanThanhVien2 = patientId;
                Fixture.this.maCoSoThanhVien = facilityId;
                Fixture.this.maKhoaThanhVien = departmentId;
                if (khoLuuTruThatBai != null) throw khoLuuTruThatBai;
                return cacLichSuThanhVien;
            }
            @Override public Optional<TienSuBenh> findTienSuHieuLucTheoIdTrongPhamVi(
                    int historyId, int patientId, int facilityId, int departmentId) {
                throw new UnsupportedOperationException("Read test does not update history.");
            }
            @Override public TienSuBenh them(TienSuBenh history) {
                throw new UnsupportedOperationException("Read test does not add history.");
            }
            @Override public boolean capNhat(TienSuBenh history, long expectedVersion) {
                throw new UnsupportedOperationException("Read test does not update history.");
            }
        };
        final PhanQuyenDichVu phanQuyenThanhVien;

        Fixture() {
            NhanVien nhanVien = new NhanVien();
            nhanVien.setId(MA_NHAN_VIEN);
            INhanVienRepository cacNhanVien = (INhanVienRepository) java.lang.reflect.Proxy.newProxyInstance(
                    INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findTheoId" -> Optional.of(nhanVien);
                        case "getVaiTroDaPhanCong" -> {
                            VaiTro vaiTroDaPhanCong = new VaiTro();
                            vaiTroDaPhanCong.setId(MA_VAI_TRO_THANH_VIEN);
                            vaiTroDaPhanCong.setTenVaiTro(maVaiTroThanhVien2);
                            yield List.of(vaiTroDaPhanCong);
                        }
                        case "getPhamViLamViecDaPhanCong" -> List.of(new NhanVienWorkPhamVi(
                                MA_CO_SO, "Synthetic facility",
                                chinhXacPhamViDaPhanCong ? MA_KHOA : MA_KHOA + 1, "Synthetic department"));
                        default -> defaultValue(method.getReturnType());
                    });
            IHeThongRepository heThong = new IHeThongRepository() {
                @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
                    return benhNhanCapQuyen ? List.of(patientViewGrant()) : List.of();
                }
                @Override public Optional<String> getGiaTriThamSoHeThong(String key) {
                    return Optional.empty();
                }
            };
            phanQuyenThanhVien = new PhanQuyenDichVu(sessionId -> {
                phienCacKiemTra++;
                return Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                        hoatDongMaPhienThanhVien, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, maVaiTroThanhVien2, MA_CO_SO, MA_KHOA,
                        hoatDongThanhVien, true, true));
            }, cacNhanVien, heThong);
        }

        PhanQuyenNguCanh context() {
            return new PhanQuyenNguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, maVaiTroThanhVien2, MA_CO_SO, MA_KHOA, MA_PHIEN);
        }

        KiemToanTacNhanNguCanh actor() {
            return new KiemToanTacNhanNguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, maVaiTroThanhVien2, MA_CO_SO, MA_KHOA,
                    "synthetic-workstation", maLienKetThanhVien);
        }

        KetQua<List<TienSuBenh>> handle(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
            return new GetBenhNhanTienSuHandler(khoLuuTruThanhVien, phanQuyenThanhVien, kiemToanThanhVien)
                    .handle(new GetBenhNhanTienSuQuery(MA_BENH_NHAN, context, actor));
        }

        KetQua<List<TienSuBenh>> handle(GetBenhNhanTienSuQuery query) {
            return new GetBenhNhanTienSuHandler(khoLuuTruThanhVien, phanQuyenThanhVien, kiemToanThanhVien).handle(query);
        }
    }

    private static final class RecordingAudit implements IKiemToanWriteRepository {
        final List<String> chiDinhThanhVien;
        final List<HeThongKiemToanNhapLieu> cacBanGhiThanhVien = new ArrayList<>();
        RuntimeException thatBaiThanhVien;

        RecordingAudit(List<String> order) { this.chiDinhThanhVien = order; }

        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            chiDinhThanhVien.add("audit");
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            cacBanGhiThanhVien.add(entry);
        }
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        return null;
    }
}
