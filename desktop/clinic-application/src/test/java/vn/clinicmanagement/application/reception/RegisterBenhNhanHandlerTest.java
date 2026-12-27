package vn.clinicmanagement.application.reception;

import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.register.DangKyBienNhan;

import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.BaseEntity;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.LoaiBaoHiem;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.CoSo;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.BenhNhanDinhDanhXungDotNgoaiLe;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.IBaoHiemRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanCoSoRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterBenhNhanHandlerTest {
    private static final int MA_PHONG = 31;
    private static final int MA_CO_SO = 11;
    private static final int MA_KHOA = 21;
    private static final String TONG_HOP_CCCD = "synthetic-cccd-001";
    private static final UUID MA_LIEN_KET =
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final PhanQuyenNguCanh NGUOI_THUC_HIEN =
            new PhanQuyenNguCanh(5, 31, "RECEPTIONIST", MA_CO_SO, MA_KHOA, MA_LIEN_KET);
    private static final UUID KIEM_TOAN_MA_LIEN_KET = UUID.fromString("f48e1b30-1ca3-4f24-9a01-5ddc001ac123");

    @Test
    void invalidCommandIsRejectedBeforeTransactionOrPersistence() {
        Fixture duLieuKiemThu = new Fixture();

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(null);

        assertFailure(ketQua, "PATIENT_VALIDATION");
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertNoWritesOrVisit(duLieuKiemThu);
    }

    @Test
    void optionalPatientAndEmergencyPhonesRemainUnchangedOnInsertAndUpdate() {
        for (boolean existing : List.of(false, true)) {
            for (String chinh : new String[]{null, "", " \t "}) {
                for (String capCuu : new String[]{null, "", " \t "}) {
                    Fixture duLieuKiemThu = new Fixture();
                    BenhNhan benhNhan = validPatient();
                    benhNhan.setDienThoai(chinh);
                    if (existing) {
                        benhNhan.setId(52);
                        duLieuKiemThu.trungBenhNhan = validPatient();
                        duLieuKiemThu.trungBenhNhan.setId(52);
                        duLieuKiemThu.trungBenhNhan.setNguoiLienHeDienThoai(capCuu);
                    } else {
                        benhNhan.setNguoiLienHeDienThoai(capCuu);
                    }

                    KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, null,
                            DoiTuongKham.THU_PHI));

                    assertTrue(ketQua.isSuccess());
                    assertEquals(existing ? 0 : 1, duLieuKiemThu.benhNhanCacThem.get());
                    assertEquals(existing ? 1 : 0, duLieuKiemThu.benhNhanCacCapNhat.get());
                    assertEquals(chinh, duLieuKiemThu.daLuuBenhNhanSoDienThoai);
                    assertEquals(capCuu, duLieuKiemThu.daLuuCapCuuSoDienThoai);
                    assertEquals(chinh, benhNhan.getDienThoai());
                }
            }
        }
    }

    @Test
    void normalizesEditablePhonesAndPreservesStoredEmergencyPhoneOnUpdate() {
        for (boolean existing : List.of(false, true)) {
            for (boolean quocTeChinh : List.of(false, true)) {
                Fixture duLieuKiemThu = new Fixture();
                BenhNhan benhNhan = validPatient();
                benhNhan.setDienThoai(quocTeChinh ? " +84 3.123-456\t78 " : " 03 123.456-78 ");
                String capCuu = quocTeChinh ? " 09 123.456-78 " : " +84 9.123-456\t78 ";
                if (existing) {
                    benhNhan.setId(52);
                    duLieuKiemThu.trungBenhNhan = validPatient();
                    duLieuKiemThu.trungBenhNhan.setId(52);
                    duLieuKiemThu.trungBenhNhan.setNguoiLienHeDienThoai(capCuu);
                } else {
                    benhNhan.setNguoiLienHeDienThoai(capCuu);
                }

                KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, null,
                        DoiTuongKham.THU_PHI));

                assertTrue(ketQua.isSuccess());
                assertEquals(existing ? 0 : 1, duLieuKiemThu.benhNhanCacThem.get());
                assertEquals(existing ? 1 : 0, duLieuKiemThu.benhNhanCacCapNhat.get());
                assertEquals(quocTeChinh ? "+84312345678" : "0312345678", duLieuKiemThu.daLuuBenhNhanSoDienThoai);
                String daChuanHoaCapCuu = quocTeChinh ? "0912345678" : "+84912345678";
                assertEquals(existing ? capCuu : daChuanHoaCapCuu, duLieuKiemThu.daLuuCapCuuSoDienThoai);
            }
        }
    }

    @Test
    void rejectsInvalidPatientOrEmergencyPhoneBeforeTransaction() {
        for (boolean capCuuSoDienThoai : List.of(false, true)) {
            Fixture duLieuKiemThu = new Fixture();
            BenhNhan benhNhan = validPatient();
            if (capCuuSoDienThoai) benhNhan.setNguoiLienHeDienThoai("not-a-phone");
            else benhNhan.setDienThoai("not-a-phone");

            KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, null,
                    DoiTuongKham.THU_PHI));

            assertFailure(ketQua, "PATIENT_VALIDATION");
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertNoWritesOrVisit(duLieuKiemThu);
            assertFalse(ketQua.getError().orElseThrow().thongDiep().contains("not-a-phone"));
            assertTrue(duLieuKiemThu.kiemToanCacBanGhi.isEmpty());
            assertTrue(duLieuKiemThu.docLapKiemToanCacBanGhi.isEmpty());
        }
    }

    @Test
    void insuranceWithUnknownStartAndValidExpiryIsAcceptedWithoutInventingStart() {
        Fixture duLieuKiemThu = new Fixture();
        BaoHiem baoHiem = validInsurance();
        LocalDate hanDung = LocalDate.now().plusYears(1);
        baoHiem.setNgayBatDau(null);
        baoHiem.setNgayHetHan(hanDung);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), baoHiem));

        assertCardRegistrationSucceeded(duLieuKiemThu, ketQua);
        assertNull(baoHiem.getNgayBatDau());
        assertEquals(hanDung, baoHiem.getNgayHetHan());
    }

    @Test
    void expiredInsuranceIsAcceptedWithoutAdjudicatingCoverage() {
        Fixture duLieuKiemThu = new Fixture();
        BaoHiem baoHiem = validInsurance();
        LocalDate hanDung = LocalDate.now().minusDays(1);
        LocalDate batDau = hanDung.minusYears(1);
        baoHiem.setNgayBatDau(batDau);
        baoHiem.setNgayHetHan(hanDung);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), baoHiem));

        assertCardRegistrationSucceeded(duLieuKiemThu, ketQua);
        assertEquals(batDau, baoHiem.getNgayBatDau());
        assertEquals(hanDung, baoHiem.getNgayHetHan());
    }

    @Test
    void insuranceStartingInFutureIsAcceptedWithoutAdjudicatingCoverage() {
        Fixture duLieuKiemThu = new Fixture();
        BaoHiem baoHiem = validInsurance();
        LocalDate batDau = LocalDate.now().plusDays(1);
        LocalDate hanDung = batDau.plusYears(1);
        baoHiem.setNgayBatDau(batDau);
        baoHiem.setNgayHetHan(hanDung);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), baoHiem));

        assertCardRegistrationSucceeded(duLieuKiemThu, ketQua);
        assertEquals(batDau, baoHiem.getNgayBatDau());
        assertEquals(hanDung, baoHiem.getNgayHetHan());
    }

    @Test
    void insuranceStartingAndExpiringTodayIsAcceptedWithInclusiveBoundary() {
        Fixture duLieuKiemThu = new Fixture();
        BaoHiem baoHiem = validInsurance();
        LocalDate homNay = LocalDate.now();
        baoHiem.setNgayBatDau(homNay);
        baoHiem.setNgayHetHan(homNay);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), baoHiem));

        assertCardRegistrationSucceeded(duLieuKiemThu, ketQua);
        assertEquals(homNay, baoHiem.getNgayBatDau());
        assertEquals(homNay, baoHiem.getNgayHetHan());
    }

    @Test
    void invertedKnownInsuranceDatesAreRejectedBeforeTransactionForAnyPayerWithCardNumber() {
        for (DoiTuongKham benChiTra : List.of(DoiTuongKham.BHYT, DoiTuongKham.THU_PHI)) {
            Fixture duLieuKiemThu = new Fixture();
            BaoHiem baoHiem = validInsurance();
            baoHiem.setNgayBatDau(LocalDate.of(2025, 1, 2));
            baoHiem.setNgayHetHan(LocalDate.of(2025, 1, 1));

            KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), baoHiem, benChiTra));

            assertValidationBeforeTransaction(duLieuKiemThu, ketQua,
                    "Ngày bắt đầu thẻ BHYT phải trước hoặc bằng ngày hết hạn.");
        }
    }

    @Test
    void missingInsuranceExpiryIsRejectedBeforeTransactionForKnownOrUnknownStart() {
        for (DoiTuongKham benChiTra : List.of(DoiTuongKham.BHYT, DoiTuongKham.THU_PHI)) {
            for (boolean batDauDaBiet : List.of(false, true)) {
                Fixture duLieuKiemThu = new Fixture();
                BaoHiem baoHiem = validInsurance();
                baoHiem.setNgayBatDau(batDauDaBiet ? LocalDate.of(2025, 1, 1) : null);
                baoHiem.setNgayHetHan(null);

                KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), baoHiem, benChiTra));

                assertValidationBeforeTransaction(duLieuKiemThu, ketQua, "Vui lòng nhập hạn thẻ BHYT.");
            }
        }
    }

    @Test
    void bhytPayerWithoutInsuranceOrCardNumberIsRejectedBeforeTransaction() {
        List<BaoHiem> cacThe = new ArrayList<>();
        cacThe.add(null);
        for (String so : new String[]{null, "", "  "}) {
            BaoHiem baoHiem = validInsurance();
            baoHiem.setSoBaoHiem(so);
            cacThe.add(baoHiem);
        }
        for (BaoHiem baoHiem : cacThe) {
            Fixture duLieuKiemThu = new Fixture();

            KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), baoHiem));

            assertValidationBeforeTransaction(duLieuKiemThu, ketQua, "Đối tượng BHYT cần có số thẻ và hạn thẻ.");
        }
    }

    @Test
    void insuranceDatesWithoutCardNumberDoNotBlockSelfPayReceptionOrPersistCard() {
        Fixture duLieuKiemThu = new Fixture();
        BaoHiem baoHiem = validInsurance();
        baoHiem.setSoBaoHiem("  ");
        baoHiem.setNgayBatDau(LocalDate.of(2025, 1, 2));
        baoHiem.setNgayHetHan(LocalDate.of(2025, 1, 1));

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), baoHiem,
                DoiTuongKham.THU_PHI));

        assertTrue(ketQua.isSuccess());
        assertEquals(1, duLieuKiemThu.benhNhanCacThem.get());
        assertEquals(1, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(0, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(0, duLieuKiemThu.baoHiemCacCapNhat.get());
        assertFalse(duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGhiDaXacNhan.contains("insurance"));
    }

    @Test
    void newPatientRegistrationPersistsPatientInsuranceAndVisitReceipt() {
        Fixture duLieuKiemThu = new Fixture();
        LocalDateTime benhNhanThoiDiemTao = LocalDateTime.of(2026, 5, 1, 8, 0);
        LocalDateTime baoHiemThoiDiemTao = LocalDateTime.of(2026, 5, 1, 8, 1);
        BenhNhan benhNhan = validPatient();
        benhNhan.setCreatedAt(benhNhanThoiDiemTao);
        benhNhan.setCreatedBy(NGUOI_THUC_HIEN.idNhanVien());
        BaoHiem baoHiem = validInsurance();
        baoHiem.setCreatedAt(baoHiemThoiDiemTao);
        baoHiem.setCreatedBy(NGUOI_THUC_HIEN.idNhanVien());
        duLieuKiemThu.maBenhNhanChen = 41;
        duLieuKiemThu.luotKhamThanhVien = visit(91, 7, "Q-007");

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, baoHiem));

        assertTrue(ketQua.isSuccess());
        DangKyBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals(41, phieuThu.idBenhNhan());
        assertEquals("SYNTH-PATIENT-41", phieuThu.maBenhNhan());
        assertEquals(91, phieuThu.idLuotKham());
        assertEquals(7, phieuThu.soThuTu());
        assertEquals("Q-007", phieuThu.soThuTuHienThi());
        assertEquals(1, duLieuKiemThu.benhNhanCacThem.get());
        assertEquals(0, duLieuKiemThu.benhNhanCacCapNhat.get());
        assertEquals(1, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(0, duLieuKiemThu.baoHiemCacCapNhat.get());
        assertEquals(41, baoHiem.getMaBenhNhan());
        assertNotNull(duLieuKiemThu.daThemBenhNhanSieuDuLieu);
        assertNull(duLieuKiemThu.daThemBenhNhanSieuDuLieu.id());
        assertEquals(0L, duLieuKiemThu.daThemBenhNhanSieuDuLieu.phienBan());
        assertEquals(benhNhanThoiDiemTao, duLieuKiemThu.daThemBenhNhanSieuDuLieu.thoiDiemTao());
        assertEquals(NGUOI_THUC_HIEN.idNhanVien(), duLieuKiemThu.daThemBenhNhanSieuDuLieu.nguoiTao());
        assertNull(duLieuKiemThu.daThemBenhNhanSieuDuLieu.updatedBy());
        assertNull(duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu);
        assertNotNull(duLieuKiemThu.daThemBaoHiemSieuDuLieu);
        assertNull(duLieuKiemThu.daThemBaoHiemSieuDuLieu.id());
        assertEquals(0L, duLieuKiemThu.daThemBaoHiemSieuDuLieu.phienBan());
        assertEquals(baoHiemThoiDiemTao, duLieuKiemThu.daThemBaoHiemSieuDuLieu.thoiDiemTao());
        assertEquals(NGUOI_THUC_HIEN.idNhanVien(), duLieuKiemThu.daThemBaoHiemSieuDuLieu.nguoiTao());
        assertNull(duLieuKiemThu.daThemBaoHiemSieuDuLieu.updatedBy());
        assertNull(duLieuKiemThu.daCapNhatBaoHiemSieuDuLieu);
        assertEquals(1, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(java.util.Arrays.asList(41, MA_CO_SO, MA_KHOA, MA_PHONG, 11, "Khám bệnh",
                "Synthetic reason", DoiTuongKham.BHYT, true, 5), duLieuKiemThu.cacDoiSoLuotKham);
        assertEquals(1, duLieuKiemThu.benhNhanCoSoCacLanGoi.get());
        assertEquals(List.of(41, MA_CO_SO, NGUOI_THUC_HIEN.idNhanVien()), duLieuKiemThu.cacDoiSoBenhNhanCoSo);
        assertTrue(duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGhiDaXacNhan.contains("patient-facility"));
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
        assertAuditEvents(duLieuKiemThu.kiemToanCacBanGhi,
                KiemToanHanhDongMa.PATIENT_CREATED, KiemToanTaiNguyenLoai.PATIENT, 41,
                KiemToanHanhDongMa.INSURANCE_CREATED, KiemToanTaiNguyenLoai.INSURANCE, 71,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.VISIT, 91);
    }

    @Test
    void newPatientAndInsuranceWithNullCreatedByPopulatesCreatedByBeforeCallingAdd() {
        Fixture duLieuKiemThu = new Fixture();
        BenhNhan benhNhan = validPatient();
        BaoHiem baoHiem = validInsurance();
        assertNull(benhNhan.getCreatedBy());
        assertNull(baoHiem.getCreatedBy());
        duLieuKiemThu.maBenhNhanChen = 41;
        duLieuKiemThu.luotKhamThanhVien = visit(91, 7, "Q-007");

        RegisterBenhNhanCommand lenh = command(benhNhan, baoHiem);
        assertEquals(NGUOI_THUC_HIEN.idNhanVien(), lenh.nguoiTao());

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, duLieuKiemThu.benhNhanCacThem.get());
        assertEquals(1, duLieuKiemThu.baoHiemCacThem.get());
        assertNotNull(duLieuKiemThu.daThemBenhNhanSieuDuLieu);
        assertEquals(lenh.nguoiTao(), duLieuKiemThu.daThemBenhNhanSieuDuLieu.nguoiTao());
        assertEquals(lenh.nguoiTao(), benhNhan.getCreatedBy());
        assertNotNull(duLieuKiemThu.daThemBaoHiemSieuDuLieu);
        assertEquals(lenh.nguoiTao(), duLieuKiemThu.daThemBaoHiemSieuDuLieu.nguoiTao());
        assertEquals(lenh.nguoiTao(), baoHiem.getCreatedBy());
    }

    @Test
    void existingPatientAndInsuranceMergeFormFieldsAndPreserveStoredData() {
        Fixture duLieuKiemThu = new Fixture();
        LocalDateTime daLuuBenhNhanThoiDiemTao = LocalDateTime.of(2025, 2, 10, 8, 15);
        LocalDateTime daLuuBaoHiemThoiDiemTao = LocalDateTime.of(2025, 2, 10, 8, 20);
        BenhNhan benhNhan = validPatient();
        benhNhan.setId(52);
        benhNhan.setMaBenhNhanFormat("SYNTH-SUBMITTED-52");
        benhNhan.setHo("Updated Synthetic");
        benhNhan.setTen("Record");
        benhNhan.setNgaySinh(LocalDate.of(1991, 3, 4));
        benhNhan.setGioiTinh(GioiTinh.O);
        benhNhan.setNoiSinh("Synthetic birthplace");
        benhNhan.setSoNhaThonPho("Synthetic street");
        benhNhan.setMaXa("XA-UPDATED");
        benhNhan.setDiaChi("Synthetic updated address");
        benhNhan.setNgheNghiep("Synthetic job");
        benhNhan.setDienThoai(" 03 123.456-78 ");
        benhNhan.setEmail("");
        benhNhan.setDanToc("Legacy ethnicity");
        benhNhan.setQuocTich("Legacy nationality");
        benhNhan.setSoCCCD("synthetic-cccd-edited");
        benhNhan.setNgayCapCCCD(LocalDate.of(2020, 5, 6));
        benhNhan.setNoiCapCCCD("Synthetic issuing authority");
        benhNhan.setNoiLamViec("Synthetic workplace");
        benhNhan.setCreatedAt(LocalDateTime.of(2026, 6, 1, 9, 0));
        benhNhan.setCreatedBy(99);
        BenhNhan benhNhanDaLuu = validPatient();
        benhNhanDaLuu.setId(52);
        benhNhanDaLuu.setMaBenhNhanFormat("SYNTH-EXISTING-52");
        benhNhanDaLuu.setGioiTinh(GioiTinh.O);
        benhNhanDaLuu.setDanToc("Legacy ethnicity");
        benhNhanDaLuu.setQuocTich("Legacy nationality");
        benhNhanDaLuu.setEmail("stored@example.test");
        benhNhanDaLuu.setMaTinh("TINH-01");
        benhNhanDaLuu.setMaHuyen("HUYEN-01");
        benhNhanDaLuu.setNguoiLienHeTen("Synthetic Contact");
        benhNhanDaLuu.setNguoiLienHeDienThoai("legacy extension 42");
        benhNhanDaLuu.setUsername("synthetic-account");
        benhNhanDaLuu.setPasswordHash("synthetic-hash-marker");
        TienSuBenh lichSu = new TienSuBenh();
        benhNhanDaLuu.setTienSuBenhs(List.of(lichSu));
        benhNhanDaLuu.setVersion(4L);
        benhNhanDaLuu.setCreatedAt(daLuuBenhNhanThoiDiemTao);
        benhNhanDaLuu.setCreatedBy(2);
        duLieuKiemThu.trungBenhNhan = benhNhanDaLuu;
        BaoHiem baoHiem = validInsurance();
        baoHiem.setNgayBatDau(LocalDate.of(2029, 1, 1));
        baoHiem.setMaNoiSong("K2");
        baoHiem.setMaNoiDangKyKCB("SYNTH-KCB");
        baoHiem.setNoiDangKyKCB("Synthetic facility");
        baoHiem.setDiaChiThe("Synthetic card address");
        baoHiem.setDungTuyen(false);
        baoHiem.setCoGiayKhaiSinh(true);
        baoHiem.setKhongGiuThe(true);
        baoHiem.setMienCungChiTra(true);
        baoHiem.setNgayMienCungChiTra(LocalDate.of(2029, 2, 1));
        baoHiem.setNgayDu5NamLienTuc(LocalDate.of(2029, 3, 1));
        baoHiem.setCreatedAt(LocalDateTime.of(2026, 6, 1, 9, 5));
        baoHiem.setCreatedBy(98);
        BaoHiem hienTaiBaoHiem = new BaoHiem();
        hienTaiBaoHiem.setId(8);
        hienTaiBaoHiem.setMaBenhNhan(52);
        hienTaiBaoHiem.setLoaiBaoHiem(LoaiBaoHiem.BAO_HIEM_TAI_NAN);
        hienTaiBaoHiem.setBenhNhan(benhNhanDaLuu);
        hienTaiBaoHiem.setVersion(3L);
        hienTaiBaoHiem.setCreatedAt(daLuuBaoHiemThoiDiemTao);
        hienTaiBaoHiem.setCreatedBy(3);
        duLieuKiemThu.hienTaiBaoHiemThanhVien = hienTaiBaoHiem;
        duLieuKiemThu.luotKhamThanhVien = visit(92, 8, "Q-008");

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, baoHiem));

        assertTrue(ketQua.isSuccess());
        assertEquals(52, ketQua.valueOrThrow().idBenhNhan());
        assertEquals("SYNTH-EXISTING-52", ketQua.valueOrThrow().maBenhNhan());
        assertEquals(0, duLieuKiemThu.benhNhanCacThem.get());
        assertEquals(1, duLieuKiemThu.benhNhanCacCapNhat.get());
        assertEquals(0, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(1, duLieuKiemThu.baoHiemCacCapNhat.get());
        assertNotNull(duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu);
        assertEquals(52, duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.id());
        assertEquals(4L, duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.phienBan());
        assertEquals(daLuuBenhNhanThoiDiemTao, duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.thoiDiemTao());
        assertEquals(2, duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.nguoiTao());
        assertEquals(NGUOI_THUC_HIEN.idNhanVien(), duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.updatedBy());
        BenhNhan daLuuBenhNhan = duLieuKiemThu.daCapNhatBenhNhanThanhVien;
        assertEquals("TINH-01", daLuuBenhNhan.getMaTinh());
        assertEquals("HUYEN-01", daLuuBenhNhan.getMaHuyen());
        assertEquals("Synthetic Contact", daLuuBenhNhan.getNguoiLienHeTen());
        assertEquals("legacy extension 42", daLuuBenhNhan.getNguoiLienHeDienThoai());
        assertEquals("synthetic-account", daLuuBenhNhan.getUsername());
        assertEquals("synthetic-hash-marker", daLuuBenhNhan.getPasswordHash());
        assertEquals(List.of(lichSu), daLuuBenhNhan.getTienSuBenhs());
        assertEquals(benhNhan.getHo(), daLuuBenhNhan.getHo());
        assertEquals(benhNhan.getTen(), daLuuBenhNhan.getTen());
        assertEquals(benhNhan.getNgaySinh(), daLuuBenhNhan.getNgaySinh());
        assertEquals(GioiTinh.O, daLuuBenhNhan.getGioiTinh());
        assertEquals(benhNhan.getNoiSinh(), daLuuBenhNhan.getNoiSinh());
        assertEquals(benhNhan.getSoNhaThonPho(), daLuuBenhNhan.getSoNhaThonPho());
        assertEquals(benhNhan.getMaXa(), daLuuBenhNhan.getMaXa());
        assertEquals(benhNhan.getDiaChi(), daLuuBenhNhan.getDiaChi());
        assertEquals(benhNhan.getNgheNghiep(), daLuuBenhNhan.getNgheNghiep());
        assertEquals("0312345678", daLuuBenhNhan.getDienThoai());
        assertEquals("", daLuuBenhNhan.getEmail());
        assertEquals("Legacy ethnicity", daLuuBenhNhan.getDanToc());
        assertEquals("Legacy nationality", daLuuBenhNhan.getQuocTich());
        assertEquals(benhNhan.getSoCCCD(), daLuuBenhNhan.getSoCCCD());
        assertEquals(benhNhan.getNgayCapCCCD(), daLuuBenhNhan.getNgayCapCCCD());
        assertEquals(benhNhan.getNoiCapCCCD(), daLuuBenhNhan.getNoiCapCCCD());
        assertEquals(benhNhan.getNoiLamViec(), daLuuBenhNhan.getNoiLamViec());
        assertNotNull(duLieuKiemThu.daCapNhatBaoHiemSieuDuLieu);
        assertEquals(8, duLieuKiemThu.daCapNhatBaoHiemSieuDuLieu.id());
        assertEquals(3L, duLieuKiemThu.daCapNhatBaoHiemSieuDuLieu.phienBan());
        assertEquals(daLuuBaoHiemThoiDiemTao, duLieuKiemThu.daCapNhatBaoHiemSieuDuLieu.thoiDiemTao());
        assertEquals(3, duLieuKiemThu.daCapNhatBaoHiemSieuDuLieu.nguoiTao());
        assertEquals(NGUOI_THUC_HIEN.idNhanVien(), duLieuKiemThu.daCapNhatBaoHiemSieuDuLieu.updatedBy());
        BaoHiem daLuuThe = duLieuKiemThu.daCapNhatBaoHiemThanhVien;
        assertEquals(52, daLuuThe.getMaBenhNhan());
        assertEquals(LoaiBaoHiem.BAO_HIEM_TAI_NAN, daLuuThe.getLoaiBaoHiem());
        assertSame(benhNhanDaLuu, daLuuThe.getBenhNhan());
        assertEquals(baoHiem.getSoBaoHiem(), daLuuThe.getSoBaoHiem());
        assertEquals(baoHiem.getNgayBatDau(), daLuuThe.getNgayBatDau());
        assertEquals(baoHiem.getNgayHetHan(), daLuuThe.getNgayHetHan());
        assertEquals(baoHiem.getMucHuong(), daLuuThe.getMucHuong());
        assertEquals(baoHiem.getMaNoiSong(), daLuuThe.getMaNoiSong());
        assertEquals(baoHiem.getMaNoiDangKyKCB(), daLuuThe.getMaNoiDangKyKCB());
        assertEquals(baoHiem.getNoiDangKyKCB(), daLuuThe.getNoiDangKyKCB());
        assertEquals(baoHiem.getDiaChiThe(), daLuuThe.getDiaChiThe());
        assertFalse(daLuuThe.isDungTuyen());
        assertTrue(daLuuThe.isCoGiayKhaiSinh());
        assertTrue(daLuuThe.isKhongGiuThe());
        assertTrue(daLuuThe.isMienCungChiTra());
        assertEquals(baoHiem.getNgayMienCungChiTra(), daLuuThe.getNgayMienCungChiTra());
        assertEquals(baoHiem.getNgayDu5NamLienTuc(), daLuuThe.getNgayDu5NamLienTuc());
        assertEquals(1, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(1, duLieuKiemThu.benhNhanCoSoCacLanGoi.get());
        assertEquals(List.of(52, MA_CO_SO, NGUOI_THUC_HIEN.idNhanVien()), duLieuKiemThu.cacDoiSoBenhNhanCoSo);
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
        assertAuditEvents(duLieuKiemThu.kiemToanCacBanGhi,
                KiemToanHanhDongMa.PATIENT_UPDATED, KiemToanTaiNguyenLoai.PATIENT, 52,
                KiemToanHanhDongMa.INSURANCE_UPDATED, KiemToanTaiNguyenLoai.INSURANCE, 8,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.VISIT, 92);
    }

    @Test
    void existingInsuranceIsRetainedWhenFormOmitsCardOrCardNumber() {
        for (BaoHiem baoHiem : new BaoHiem[]{null, new BaoHiem()}) {
            Fixture duLieuKiemThu = new Fixture();
            BenhNhan benhNhan = validPatient();
            benhNhan.setId(52);
            duLieuKiemThu.trungBenhNhan = validPatient();
            duLieuKiemThu.trungBenhNhan.setId(52);
            duLieuKiemThu.hienTaiBaoHiemThanhVien = validInsurance();
            duLieuKiemThu.hienTaiBaoHiemThanhVien.setId(8);
            duLieuKiemThu.hienTaiBaoHiemThanhVien.setMaBenhNhan(52);
            duLieuKiemThu.hienTaiBaoHiemThanhVien.setLoaiBaoHiem(LoaiBaoHiem.KHAC);

            KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, baoHiem,
                    DoiTuongKham.THU_PHI));

            assertTrue(ketQua.isSuccess());
            assertEquals(0, duLieuKiemThu.baoHiemCacThem.get());
            assertEquals(0, duLieuKiemThu.baoHiemCacCapNhat.get());
            assertEquals("synthetic-insurance-001", duLieuKiemThu.hienTaiBaoHiemThanhVien.getSoBaoHiem());
            assertEquals(LoaiBaoHiem.KHAC, duLieuKiemThu.hienTaiBaoHiemThanhVien.getLoaiBaoHiem());
            assertAuditEvents(duLieuKiemThu.kiemToanCacBanGhi,
                    KiemToanHanhDongMa.PATIENT_UPDATED, KiemToanTaiNguyenLoai.PATIENT, 52,
                    KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.VISIT, 93);
        }
    }

    @Test
    void existingPatientWithoutExistingInsuranceUpdatesPatientMetadataAndAddsNewInsurance() {
        Fixture duLieuKiemThu = new Fixture();
        LocalDateTime daLuuBenhNhanThoiDiemTao = LocalDateTime.of(2025, 3, 15, 10, 30);
        LocalDateTime moiBaoHiemThoiDiemTao = LocalDateTime.of(2026, 6, 2, 11, 0);
        BenhNhan benhNhan = validPatient();
        benhNhan.setId(52);
        benhNhan.setMaBenhNhanFormat("SYNTH-EXISTING-52");
        benhNhan.setCreatedAt(LocalDateTime.of(2026, 6, 2, 10, 59));
        benhNhan.setCreatedBy(99);
        duLieuKiemThu.trungBenhNhan = validPatient();
        duLieuKiemThu.trungBenhNhan.setId(52);
        duLieuKiemThu.trungBenhNhan.setVersion(6L);
        duLieuKiemThu.trungBenhNhan.setCreatedAt(daLuuBenhNhanThoiDiemTao);
        duLieuKiemThu.trungBenhNhan.setCreatedBy(2);
        BaoHiem baoHiem = validInsurance();
        baoHiem.setCreatedAt(moiBaoHiemThoiDiemTao);
        baoHiem.setCreatedBy(NGUOI_THUC_HIEN.idNhanVien());
        duLieuKiemThu.luotKhamThanhVien = visit(95, 11, "Q-011");

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, baoHiem));

        assertTrue(ketQua.isSuccess());
        assertEquals(0, duLieuKiemThu.benhNhanCacThem.get());
        assertEquals(1, duLieuKiemThu.benhNhanCacCapNhat.get());
        assertEquals(1, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(0, duLieuKiemThu.baoHiemCacCapNhat.get());
        assertNotNull(duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu);
        assertEquals(52, duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.id());
        assertEquals(6L, duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.phienBan());
        assertEquals(daLuuBenhNhanThoiDiemTao, duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.thoiDiemTao());
        assertEquals(2, duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.nguoiTao());
        assertEquals(NGUOI_THUC_HIEN.idNhanVien(), duLieuKiemThu.daCapNhatBenhNhanSieuDuLieu.updatedBy());
        assertNotNull(duLieuKiemThu.daThemBaoHiemSieuDuLieu);
        assertNull(duLieuKiemThu.daThemBaoHiemSieuDuLieu.id());
        assertEquals(0L, duLieuKiemThu.daThemBaoHiemSieuDuLieu.phienBan());
        assertEquals(moiBaoHiemThoiDiemTao, duLieuKiemThu.daThemBaoHiemSieuDuLieu.thoiDiemTao());
        assertEquals(NGUOI_THUC_HIEN.idNhanVien(), duLieuKiemThu.daThemBaoHiemSieuDuLieu.nguoiTao());
        assertNull(duLieuKiemThu.daThemBaoHiemSieuDuLieu.updatedBy());
        assertNull(duLieuKiemThu.daCapNhatBaoHiemSieuDuLieu);
        assertAuditEvents(duLieuKiemThu.kiemToanCacBanGhi,
                KiemToanHanhDongMa.PATIENT_UPDATED, KiemToanTaiNguyenLoai.PATIENT, 52,
                KiemToanHanhDongMa.INSURANCE_CREATED, KiemToanTaiNguyenLoai.INSURANCE, 71,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.VISIT, 95);
    }

    @Test
    void registrationWithoutPersistedInsuranceWritesNoInsuranceAuditEvent() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.luotKhamThanhVien = visit(94, 10, "Q-010");

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), null,
                DoiTuongKham.THU_PHI));

        assertTrue(ketQua.isSuccess());
        assertEquals(0, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(0, duLieuKiemThu.baoHiemCacCapNhat.get());
        assertAuditEvents(duLieuKiemThu.kiemToanCacBanGhi,
                KiemToanHanhDongMa.PATIENT_CREATED, KiemToanTaiNguyenLoai.PATIENT, 41,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.VISIT, 94);
    }

    @Test
    void inactiveOrUnlinkedRoomIsRejectedWithoutWrites() {
        List<PhongKham> khongKhaDungCacPhong = new ArrayList<>();
        PhongKham ngungHoatDong = activeRoom();
        ngungHoatDong.setHoatDong(false);
        khongKhaDungCacPhong.add(ngungHoatDong);
        PhongKham khongCoKhoa = activeRoom();
        khongCoKhoa.setKhoa(null);
        khongKhaDungCacPhong.add(khongCoKhoa);
        PhongKham khongCoCoSo = activeRoom();
        khongCoCoSo.getKhoa().setCoSo(null);
        khongKhaDungCacPhong.add(khongCoCoSo);

        for (PhongKham phong : khongKhaDungCacPhong) {
            Fixture duLieuKiemThu = new Fixture();
            duLieuKiemThu.phongThanhVien = phong;

            KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), validInsurance()));

            assertFailure(ketQua, "ROOM_UNAVAILABLE");
            assertNoWritesOrVisit(duLieuKiemThu);
            assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
        }
    }

    @Test
    void receptionistCanRegisterIntoAnotherDepartmentWithinSameFacility() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.phongThanhVien = activeRoom(MA_CO_SO, MA_KHOA + 1);
        BenhNhan benhNhan = validPatient();

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, validInsurance()));

        assertTrue(ketQua.isSuccess());
        assertEquals(Integer.valueOf(MA_KHOA + 1), duLieuKiemThu.cacDoiSoLuotKham.get(2));
    }

    @Test
    void roomOutsideSelectedFacilityIsDeniedAndAudited() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.phongThanhVien = activeRoom(MA_CO_SO + 1, MA_KHOA);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), validInsurance()));

        assertFailure(ketQua, "AUTH_SCOPE_MISMATCH");
        assertNoWritesOrVisit(duLieuKiemThu);
        assertEquals(1, duLieuKiemThu.docLapKiemToanCacBanGhi.size());
        assertNull(duLieuKiemThu.docLapKiemToanCacBanGhi.get(0).idTaiNguyen());
    }

    @Test
    void missingPatientGrantIsDeniedAndAuditedWithoutFormOrPatientDetails() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacQuyenCapThanhVien.removeIf(grant -> grant.getPhanHe().equals("BENH_NHAN"));
        BenhNhan benhNhan = validPatient();
        benhNhan.setDienThoai("03 123.456-78");
        benhNhan.setNguoiLienHeDienThoai("+84 9.123-456 78");

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, validInsurance()));

        assertFailure(ketQua, "AUTHORIZATION_DENIED");
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertNoWritesOrVisit(duLieuKiemThu);
        assertEquals("03 123.456-78", benhNhan.getDienThoai());
        assertEquals("+84 9.123-456 78", benhNhan.getNguoiLienHeDienThoai());
        assertEquals(1, duLieuKiemThu.docLapKiemToanCacBanGhi.size());
        HeThongKiemToanNhapLieu tuChoi = duLieuKiemThu.docLapKiemToanCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, tuChoi.maHanhDong());
        assertNull(tuChoi.idTaiNguyen());
        assertNull(tuChoi.loaiTaiNguyen());
        assertFalse(tuChoi.toString().contains(TONG_HOP_CCCD));
        assertFalse(tuChoi.toString().contains("Synthetic reason"));
        assertFalse(tuChoi.toString().contains("synthetic-insurance-001"));
    }

    @Test
    void denialAuditFailureCannotPermitRegistrationOrExposeAuditError() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacQuyenCapThanhVien.removeIf(grant -> grant.getPhanHe().equals("BENH_NHAN"));
        duLieuKiemThu.docLapKiemToanThatBai =
                new IllegalStateException("synthetic audit failure containing " + TONG_HOP_CCCD);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), validInsurance()));

        assertFailure(ketQua, "AUTHORIZATION_DENIED");
        assertNoWritesOrVisit(duLieuKiemThu);
        assertFalse(ketQua.getError().orElseThrow().thongDiep().contains("synthetic audit failure"));
        assertFalse(ketQua.getError().orElseThrow().thongDiep().contains(TONG_HOP_CCCD));
    }

    @Test
    void existingPatientRequiresPatientUpdateGrant() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacQuyenCapThanhVien.removeIf(grant -> grant.getPhanHe().equals("BENH_NHAN")
                && grant.getHanhDong() == HanhDongQuyen.SUA);
        BenhNhan benhNhan = validPatient();
        benhNhan.setId(52);
        duLieuKiemThu.trungBenhNhan = validPatient();
        duLieuKiemThu.trungBenhNhan.setId(52);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, validInsurance()));

        assertFailure(ketQua, "AUTHORIZATION_DENIED");
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, duLieuKiemThu.benhNhanCacCapNhat.get());
        assertEquals(0, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(1, duLieuKiemThu.docLapKiemToanCacBanGhi.size());
    }

    @Test
    void visitRequiresReceptionCreateGrant() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacQuyenCapThanhVien.removeIf(grant -> grant.getPhanHe().equals("TIEP_DON"));

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), validInsurance()));

        assertFailure(ketQua, "AUTHORIZATION_DENIED");
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertNoWritesOrVisit(duLieuKiemThu);
        assertEquals(1, duLieuKiemThu.docLapKiemToanCacBanGhi.size());
    }

    @Test
    void existingPatientOutsideScopeIsNeverUpdated() {
        Fixture duLieuKiemThu = new Fixture();
        BenhNhan benhNhan = validPatient();
        benhNhan.setId(912);
        benhNhan.setDienThoai("03 123.456-78");
        benhNhan.setNguoiLienHeDienThoai("+84 9.123-456 78");

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, validInsurance()));

        assertFailure(ketQua, "AUTH_SCOPE_MISMATCH");
        assertEquals("03 123.456-78", benhNhan.getDienThoai());
        assertEquals("+84 9.123-456 78", benhNhan.getNguoiLienHeDienThoai());
        assertEquals(0, duLieuKiemThu.benhNhanCacCapNhat.get());
        assertEquals(0, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(0, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
    }

    @Test
    void databaseCccdConflictOnInsertOrUpdateReturnsStableErrorWithoutInsuranceOrVisit() {
        for (boolean existing : List.of(false, true)) {
            Fixture duLieuKiemThu = new Fixture();
            duLieuKiemThu.dinhDanhXungDotBatGhi = true;
            BenhNhan benhNhan = validPatient();
            if (existing) {
                benhNhan.setId(52);
                duLieuKiemThu.trungBenhNhan = validPatient();
                duLieuKiemThu.trungBenhNhan.setId(52);
            }

            KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, validInsurance()));

            assertFailure(ketQua, "PATIENT_REGISTRATION_FAILED");
            assertEquals(existing ? 0 : 1, duLieuKiemThu.benhNhanCacThem.get());
            assertEquals(existing ? 1 : 0, duLieuKiemThu.benhNhanCacCapNhat.get());
            assertEquals(0, duLieuKiemThu.baoHiemCacThem.get());
            assertEquals(0, duLieuKiemThu.baoHiemCacCapNhat.get());
            assertEquals(0, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
            assertTrue(duLieuKiemThu.kiemToanCacBanGhi.isEmpty());
            assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
        }
    }

    @Test
    void insuranceFailureReturnsSafeErrorAndDoesNotCreateVisit() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.baoHiemThatBai = new IllegalStateException("failure containing " + TONG_HOP_CCCD);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), validInsurance()));

        assertSafePersistenceFailure(ketQua);
        assertEquals(1, duLieuKiemThu.benhNhanCacThem.get());
        assertEquals(1, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(0, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
    }

    @Test
    void queueFailureReturnsSafeErrorWithoutFurtherPersistenceCalls() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.hangDoiThatBai = new IllegalStateException("failure containing " + TONG_HOP_CCCD);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), validInsurance()));

        assertSafePersistenceFailure(ketQua);
        assertEquals(1, duLieuKiemThu.benhNhanCacThem.get());
        assertEquals(1, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(1, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
    }

    @Test
    void existingActivePatientFacilityLinkDoesNotStageAnotherInsert() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.benhNhanCoSoDaHoatDong = true;
        BenhNhan benhNhan = validPatient();
        benhNhan.setId(52);
        duLieuKiemThu.trungBenhNhan = validPatient();
        duLieuKiemThu.trungBenhNhan.setId(52);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(benhNhan, validInsurance()));

        assertTrue(ketQua.isSuccess());
        assertEquals(1, duLieuKiemThu.benhNhanCoSoCacLanGoi.get());
        assertEquals(List.of(52, MA_CO_SO, NGUOI_THUC_HIEN.idNhanVien()), duLieuKiemThu.cacDoiSoBenhNhanCoSo);
        assertFalse(duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGhiDaXacNhan.contains("patient-facility"));
    }

    @Test
    void patientFacilityFailureRollsBackFullRegistrationAndReturnsSafeFailure() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.benhNhanCoSoThatBai =
                new IllegalStateException("synthetic facility-link failure containing " + TONG_HOP_CCCD);

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), validInsurance()));

        assertSafePersistenceFailure(ketQua);
        assertEquals(1, duLieuKiemThu.benhNhanCacThem.get());
        assertEquals(1, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(1, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(1, duLieuKiemThu.benhNhanCoSoCacLanGoi.get());
        assertEquals(List.of(41, MA_CO_SO, NGUOI_THUC_HIEN.idNhanVien()), duLieuKiemThu.cacDoiSoBenhNhanCoSo);
        assertEquals(List.of(), duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGhiDaXacNhan);
        assertEquals(List.of(), duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGhiChoXacNhan);
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
    }

    @Test
    void auditFailureAfterBusinessWritesReturnsSafeFailureAndTransactionRollsBackAllWrites() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.kiemToanThatBaiHanhDong = KiemToanHanhDongMa.VISIT_REGISTERED;
        duLieuKiemThu.kiemToanThatBaiThanhVien = new IllegalStateException("synthetic audit storage failure");

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), validInsurance()));

        assertSafePersistenceFailure(ketQua);
        assertEquals(1, duLieuKiemThu.benhNhanCacThem.get());
        assertEquals(1, duLieuKiemThu.baoHiemCacThem.get());
        assertEquals(1, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(List.of(), duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGhiDaXacNhan);
        assertEquals(List.of(), duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGhiChoXacNhan);
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
    }

    private static void assertCardRegistrationSucceeded(Fixture fixture, KetQua<DangKyBienNhan> result) {
        assertTrue(result.isSuccess());
        assertEquals(1, fixture.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, fixture.quanLyGiaoDichThanhVien.soLanThatBai);
        assertEquals(1, fixture.benhNhanCacThem.get());
        assertEquals(1, fixture.baoHiemCacThem.get());
        assertEquals(1, fixture.luotKhamCacLanGoiThanhVien.get());
        assertEquals(1, fixture.benhNhanCoSoCacLanGoi.get());
        assertTrue(fixture.quanLyGiaoDichThanhVien.cacLanGhiDaXacNhan.contains("insurance"));
    }

    @Test
    void validatesAndForwardsSelectedClinicalServiceToVisitRegistration() {
        Fixture duLieuKiemThu = new Fixture();
        DanhMucDichVu dichVu = new DanhMucDichVu();
        dichVu.setId(11);
        dichVu.setMaDichVu("DV_KHAM_TMH");
        dichVu.setTenDichVu("Khám Tai mũi họng");
        dichVu.setLoaiDichVu(LoaiDichVu.KHAM);
        dichVu.setHoatDong(true);
        duLieuKiemThu.lamSangDichVu = dichVu;

        RegisterBenhNhanCommand cmd = new RegisterBenhNhanCommand(
                validPatient(), null, MA_PHONG, 11, "Khám bệnh", "Đau họng",
                DoiTuongKham.THU_PHI, false, 5, NGUOI_THUC_HIEN,
                new KiemToanTacNhanNguCanh(5, 31, "RECEPTIONIST", MA_CO_SO,
                        MA_KHOA, "synthetic-station", KIEM_TOAN_MA_LIEN_KET));

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(cmd);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
        assertEquals(Integer.valueOf(11), duLieuKiemThu.cacDoiSoLuotKham.get(4));
    }

    @Test
    void rejectsMissingInactiveOrNonExamClinicalServiceBeforePatientOrVisitWrites() {
        for (int kichBan = 0; kichBan < 3; kichBan++) {
            Fixture duLieuKiemThu = new Fixture();
            if (kichBan == 0) duLieuKiemThu.lamSangDichVu = null;
            if (kichBan == 1) {
                DanhMucDichVu ngungHoatDong = new DanhMucDichVu();
                ngungHoatDong.setId(11);
                ngungHoatDong.setLoaiDichVu(LoaiDichVu.KHAM);
                ngungHoatDong.setHoatDong(false);
                duLieuKiemThu.lamSangDichVu = ngungHoatDong;
            } else if (kichBan == 2) {
                DanhMucDichVu xetNghiem = new DanhMucDichVu();
                xetNghiem.setId(11);
                xetNghiem.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
                xetNghiem.setHoatDong(true);
                duLieuKiemThu.lamSangDichVu = xetNghiem;
            }

            RegisterBenhNhanCommand cmd = new RegisterBenhNhanCommand(
                    validPatient(), null, MA_PHONG, 11, "Khám bệnh", "Đau họng",
                    DoiTuongKham.THU_PHI, false, 5, NGUOI_THUC_HIEN,
                    new KiemToanTacNhanNguCanh(5, 31, "RECEPTIONIST", MA_CO_SO,
                            MA_KHOA, "synthetic-station", KIEM_TOAN_MA_LIEN_KET));

            KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(cmd);

            assertFailure(ketQua, "SERVICE_UNAVAILABLE");
            assertNoWritesOrVisit(duLieuKiemThu);
            assertEquals(0, duLieuKiemThu.benhNhanCoSoCacLanGoi.get());
            assertTrue(duLieuKiemThu.kiemToanCacBanGhi.isEmpty());
        }
    }

    @Test
    void loiTaiDanhMucDichVuChanDangKyTruocKhiGhiDuLieu() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.dichVuThatBai = new IllegalStateException("synthetic catalog unavailable");
        var ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), null, DoiTuongKham.THU_PHI));
        assertFailure(ketQua, "SERVICE_CATALOG_FAILED");
        assertNoWritesOrVisit(duLieuKiemThu);
        assertTrue(ketQua.getError().orElseThrow().thongDiep().contains("danh mục dịch vụ"));
    }

    @Test
    void theBaoHiemDaLuuCoIdKhongDuongTraLoiDuLieuVaRollback() {
        for (Integer khongHopLe : java.util.Arrays.asList(0, -1, null)) {
            Fixture duLieuKiemThu = new Fixture();
            duLieuKiemThu.hienTaiBaoHiemThanhVien = validInsurance();
            duLieuKiemThu.hienTaiBaoHiemThanhVien.setId(khongHopLe);
            var ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), validInsurance()));
            assertFailure(ketQua, "REGISTRATION_DATA_INVALID");
            assertTrue(ketQua.getError().orElseThrow().thongDiep().contains("thẻ BHYT"));
            assertEquals(0, duLieuKiemThu.baoHiemCacCapNhat.get());
            assertEquals(0, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
            assertTrue(duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGhiDaXacNhan.isEmpty());
            assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.soLanThatBai);
        }
    }

    @Test
    void maBenhNhanDuocCapKhongDuongKhongDuocGhiAuditThanhCong() {
        Fixture duLieuKiemThu = new Fixture(); duLieuKiemThu.maBenhNhanChen = 0;
        var ketQua = duLieuKiemThu.boXuLyThanhVien.handle(command(validPatient(), null, DoiTuongKham.THU_PHI));
        assertFailure(ketQua, "REGISTRATION_DATA_INVALID");
        assertTrue(duLieuKiemThu.kiemToanCacBanGhi.isEmpty());
        assertTrue(duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGhiDaXacNhan.isEmpty());
        assertEquals(0, duLieuKiemThu.luotKhamCacLanGoiThanhVien.get());
    }

    @Test
    void rejectsAbsentServiceIdBeforeOpeningTransaction() {
        Fixture duLieuKiemThu = new Fixture();
        var cmd = new RegisterBenhNhanCommand(validPatient(), null, MA_PHONG, "Khám bệnh", "",
                DoiTuongKham.THU_PHI, false, 5, NGUOI_THUC_HIEN,
                new KiemToanTacNhanNguCanh(5, 31, "RECEPTIONIST", MA_CO_SO, MA_KHOA, "synthetic-station", KIEM_TOAN_MA_LIEN_KET));
        assertValidationBeforeTransaction(duLieuKiemThu, duLieuKiemThu.boXuLyThanhVien.handle(cmd), "Vui lòng chọn dịch vụ khám trước khi đăng ký.");
        assertNoWritesOrVisit(duLieuKiemThu);
    }

    @Test
    void rejectsNonPositiveClinicalServiceIdBeforeTransaction() {
        Fixture duLieuKiemThu = new Fixture();
        RegisterBenhNhanCommand cmd = new RegisterBenhNhanCommand(
                validPatient(), null, MA_PHONG, 0, "Khám bệnh", "Đau họng",
                DoiTuongKham.THU_PHI, false, 5, NGUOI_THUC_HIEN,
                new KiemToanTacNhanNguCanh(5, 31, "RECEPTIONIST", MA_CO_SO,
                        MA_KHOA, "synthetic-station", KIEM_TOAN_MA_LIEN_KET));

        KetQua<DangKyBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(cmd);

        assertValidationBeforeTransaction(duLieuKiemThu, ketQua, "Mã dịch vụ khám không hợp lệ.");
    }

    private static void assertValidationBeforeTransaction(Fixture fixture, KetQua<DangKyBienNhan> result,
                                                         String message) {
        assertFailure(result, "PATIENT_VALIDATION");
        assertEquals(message, result.getError().orElseThrow().thongDiep());
        assertEquals(0, fixture.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertNoWritesOrVisit(fixture);
        assertEquals(0, fixture.benhNhanCoSoCacLanGoi.get());
        assertTrue(fixture.kiemToanCacBanGhi.isEmpty());
        assertTrue(fixture.docLapKiemToanCacBanGhi.isEmpty());
        assertTrue(fixture.quanLyGiaoDichThanhVien.cacLanGhiChoXacNhan.isEmpty());
        assertTrue(fixture.quanLyGiaoDichThanhVien.cacLanGhiDaXacNhan.isEmpty());
    }

    private static void assertSafePersistenceFailure(KetQua<DangKyBienNhan> result) {
        assertFailure(result, "PATIENT_REGISTRATION_FAILED");
        String thongBao = result.getError().orElseThrow().thongDiep();
        assertFalse(thongBao.contains("failure containing"));
        assertFalse(thongBao.contains(TONG_HOP_CCCD));
    }

    private static void assertFailure(KetQua<DangKyBienNhan> result, String code) {
        assertTrue(result.isFailure());
        assertEquals(code, result.getError().orElseThrow().ma());
    }

    private static void assertNoWritesOrVisit(Fixture fixture) {
        assertEquals(0, fixture.benhNhanCacThem.get());
        assertEquals(0, fixture.benhNhanCacCapNhat.get());
        assertEquals(0, fixture.baoHiemCacThem.get());
        assertEquals(0, fixture.baoHiemCacCapNhat.get());
        assertEquals(0, fixture.luotKhamCacLanGoiThanhVien.get());
    }

    private static RegisterBenhNhanCommand command(BenhNhan patient, BaoHiem insurance) {
        return command(patient, insurance, DoiTuongKham.BHYT);
    }

    private static RegisterBenhNhanCommand command(BenhNhan patient, BaoHiem insurance, DoiTuongKham payerType) {
        return new RegisterBenhNhanCommand(patient, insurance, MA_PHONG, 11, "Khám bệnh", "Synthetic reason",
                payerType, true, 5, NGUOI_THUC_HIEN, new KiemToanTacNhanNguCanh(5, 31, "RECEPTIONIST", MA_CO_SO,
                MA_KHOA, "synthetic-station", KIEM_TOAN_MA_LIEN_KET));
    }

    private static void assertAuditEvents(List<HeThongKiemToanNhapLieu> events, Object... expected) {
        assertEquals(expected.length / 3, events.size());
        for (int i = 0; i < events.size(); i++) {
            HeThongKiemToanNhapLieu suKien = events.get(i);
            assertEquals(expected[i * 3], suKien.maHanhDong());
            assertEquals(expected[i * 3 + 1], suKien.loaiTaiNguyen());
            assertEquals(expected[i * 3 + 2], suKien.idTaiNguyen());
            assertEquals(NGUOI_THUC_HIEN.idNhanVien(), suKien.idNhanVienTacDong());
            assertEquals(NGUOI_THUC_HIEN.idVaiTro(), suKien.idVaiTro());
            assertEquals(NGUOI_THUC_HIEN.maVaiTro(), suKien.maVaiTro());
            assertEquals(NGUOI_THUC_HIEN.idCoSo(), suKien.idCoSo());
            assertEquals(NGUOI_THUC_HIEN.idKhoa(), suKien.idKhoa());
            assertEquals("synthetic-station", suKien.idMayTram());
            assertEquals(KIEM_TOAN_MA_LIEN_KET, suKien.maTuongQuan());
            assertEquals(KiemToanKetQua.SUCCESS, suKien.ketQua());
            assertNull(suKien.maLyDo());
            assertNotNull(suKien.thoiDiemPhatSinhUTC());
            assertFalse(suKien.toString().contains(TONG_HOP_CCCD));
            assertFalse(suKien.toString().contains("Synthetic Patient"));
            assertFalse(suKien.toString().contains("Synthetic reason"));
            assertFalse(suKien.toString().contains("synthetic-insurance-001"));
        }
    }

    private static BenhNhan validPatient() {
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setHo("Synthetic");
        benhNhan.setTen("Patient");
        benhNhan.setNgaySinh(LocalDate.of(1990, 1, 1));
        benhNhan.setSoCCCD(TONG_HOP_CCCD);
        return benhNhan;
    }

    private static BaoHiem validInsurance() {
        BaoHiem baoHiem = new BaoHiem();
        baoHiem.setSoBaoHiem("synthetic-insurance-001");
        baoHiem.setNgayHetHan(LocalDate.of(2030, 1, 1));
        baoHiem.setMucHuong(80);
        return baoHiem;
    }

    private static PhongKham activeRoom() {
        return activeRoom(MA_CO_SO, MA_KHOA);
    }

    private static PhongKham activeRoom(int facilityId, int departmentId) {
        CoSo coSo = new CoSo();
        coSo.setId(facilityId);
        Khoa khoa = new Khoa();
        khoa.setId(departmentId);
        khoa.setCoSo(coSo);
        PhongKham phong = new PhongKham();
        phong.setId(MA_PHONG);
        phong.setMaKhoa(departmentId);
        phong.setKhoa(khoa);
        return phong;
    }

    private static LuotKham visit(int id, int queueNumber, String displayNumber) {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(id);
        luotKham.setSoThuTu(queueNumber);
        luotKham.setSoThuTuDisplay(displayNumber);
        return luotKham;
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
            case "findTheoId", "findTheoIdTrongPhamVi", "findBaoHiemMoiNhatTheoBenhNhan", "findTheoCCCD", "findTheoCCCDTrongPhamVi", "findTheoSoDienThoai" -> Optional.empty();
            case "getTatCa", "findKiem", "getBaoHiemTheoBenhNhan", "getPhongDangHoatDong" -> List.of();
            default -> null;
        };
    }

    @FunctionalInterface
    private interface Invocation {
        Object invoke(String method, Object[] args);
    }

    private static final class Fixture {
        private final AtomicInteger benhNhanCacThem = new AtomicInteger();
        private final AtomicInteger benhNhanCacCapNhat = new AtomicInteger();
        private final AtomicInteger baoHiemCacThem = new AtomicInteger();
        private final AtomicInteger baoHiemCacCapNhat = new AtomicInteger();
        private final AtomicInteger luotKhamCacLanGoiThanhVien = new AtomicInteger();
        private final AtomicInteger benhNhanCoSoCacLanGoi = new AtomicInteger();
        private final List<Object> cacDoiSoLuotKham = new ArrayList<>();
        private final List<Object> cacDoiSoBenhNhanCoSo = new ArrayList<>();
        private final List<HeThongKiemToanNhapLieu> kiemToanCacBanGhi = new ArrayList<>();
        private final List<HeThongKiemToanNhapLieu> docLapKiemToanCacBanGhi = new ArrayList<>();
        private final TransactionProbe quanLyGiaoDichThanhVien = new TransactionProbe();
        private final RegisterBenhNhanHandler boXuLyThanhVien;
        private final List<MaTranPhanQuyen> cacQuyenCapThanhVien = new ArrayList<>(List.of(
                grant("BENH_NHAN", HanhDongQuyen.TAO),
                grant("BENH_NHAN", HanhDongQuyen.SUA),
                grant("TIEP_DON", HanhDongQuyen.TAO),
                grant("TIEP_DON", HanhDongQuyen.TIEP_DON_TOAN_CO_SO)));
        private PhongKham phongThanhVien = activeRoom();
        private RuntimeException dichVuThatBai;
        private DanhMucDichVu lamSangDichVu = defaultService();
        private static DanhMucDichVu defaultService() {
            var dichVu = new DanhMucDichVu(); dichVu.setId(11); dichVu.setLoaiDichVu(LoaiDichVu.KHAM);
            dichVu.setTenDichVu("Khám kiểm thử"); dichVu.setHoatDong(true); return dichVu;
        }
        private BenhNhan trungBenhNhan;
        private BaoHiem hienTaiBaoHiemThanhVien;
        private MetadataSnapshot daThemBenhNhanSieuDuLieu;
        private MetadataSnapshot daCapNhatBenhNhanSieuDuLieu;
        private MetadataSnapshot daThemBaoHiemSieuDuLieu;
        private MetadataSnapshot daCapNhatBaoHiemSieuDuLieu;
        private BenhNhan daCapNhatBenhNhanThanhVien;
        private BaoHiem daCapNhatBaoHiemThanhVien;
        private String daLuuBenhNhanSoDienThoai;
        private String daLuuCapCuuSoDienThoai;
        private int maBenhNhanChen = 41;
        private boolean dinhDanhXungDotBatGhi;
        private RuntimeException baoHiemThatBai;
        private RuntimeException hangDoiThatBai;
        private RuntimeException benhNhanCoSoThatBai;
        private RuntimeException kiemToanThatBaiThanhVien;
        private RuntimeException docLapKiemToanThatBai;
        private KiemToanHanhDongMa kiemToanThatBaiHanhDong;
        private int maBaoHiemChen = 71;
        private boolean benhNhanCoSoDaHoatDong;
        private LuotKham luotKhamThanhVien = visit(93, 9, "Q-009");

        private Fixture() {
            IBenhNhanRepository cacBenhNhan = proxy(IBenhNhanRepository.class, (method, args) -> {
                return switch (method) {
                    case "findTheoIdTrongPhamVi" -> Optional.ofNullable(trungBenhNhan);
                    case "them" -> {
                        benhNhanCacThem.incrementAndGet();
                        if (dinhDanhXungDotBatGhi) throw new BenhNhanDinhDanhXungDotNgoaiLe();
                        BenhNhan benhNhan = (BenhNhan) args[0];
                        daThemBenhNhanSieuDuLieu = MetadataSnapshot.of(benhNhan);
                        daLuuBenhNhanSoDienThoai = benhNhan.getDienThoai();
                        daLuuCapCuuSoDienThoai = benhNhan.getNguoiLienHeDienThoai();
                        benhNhan.setId(maBenhNhanChen);
                        benhNhan.setMaBenhNhanFormat("SYNTH-PATIENT-" + maBenhNhanChen);
                        quanLyGiaoDichThanhVien.stage("patient");
                        yield null;
                    }
                    case "capNhat" -> {
                        benhNhanCacCapNhat.incrementAndGet();
                        if (dinhDanhXungDotBatGhi) throw new BenhNhanDinhDanhXungDotNgoaiLe();
                        BenhNhan benhNhan = (BenhNhan) args[0];
                        daCapNhatBenhNhanThanhVien = benhNhan;
                        daCapNhatBenhNhanSieuDuLieu = MetadataSnapshot.of(benhNhan);
                        daLuuBenhNhanSoDienThoai = benhNhan.getDienThoai();
                        daLuuCapCuuSoDienThoai = benhNhan.getNguoiLienHeDienThoai();
                        quanLyGiaoDichThanhVien.stage("patient");
                        yield null;
                    }
                    default -> defaultValue(method);
                };
            });
            IBenhNhanCoSoRepository benhNhanCacCoSo = proxy(IBenhNhanCoSoRepository.class, (method, args) -> {
                if (!method.equals("ensureLienKetConHieuLuc")) return defaultValue(method);
                benhNhanCoSoCacLanGoi.incrementAndGet();
                cacDoiSoBenhNhanCoSo.clear();
                cacDoiSoBenhNhanCoSo.addAll(List.of(args));
                if (benhNhanCoSoThatBai != null) throw benhNhanCoSoThatBai;
                if (benhNhanCoSoDaHoatDong) return false;
                quanLyGiaoDichThanhVien.stage("patient-facility");
                return true;
            });
            IBaoHiemRepository baoHiemCacThe = proxy(IBaoHiemRepository.class, (method, args) -> {
                return switch (method) {
                    case "findBaoHiemMoiNhatTheoBenhNhan" -> Optional.ofNullable(hienTaiBaoHiemThanhVien);
                    case "them" -> {
                        baoHiemCacThem.incrementAndGet();
                        if (baoHiemThatBai != null) throw baoHiemThatBai;
                        BaoHiem the = (BaoHiem) args[0];
                        daThemBaoHiemSieuDuLieu = MetadataSnapshot.of(the);
                        the.setId(maBaoHiemChen);
                        quanLyGiaoDichThanhVien.stage("insurance");
                        yield null;
                    }
                    case "capNhat" -> {
                        baoHiemCacCapNhat.incrementAndGet();
                        if (baoHiemThatBai != null) throw baoHiemThatBai;
                        daCapNhatBaoHiemThanhVien = (BaoHiem) args[0];
                        daCapNhatBaoHiemSieuDuLieu = MetadataSnapshot.of(daCapNhatBaoHiemThanhVien);
                        quanLyGiaoDichThanhVien.stage("insurance");
                        yield null;
                    }
                    default -> defaultValue(method);
                };
            });
            IPhongKhamRepository cacPhong = proxy(IPhongKhamRepository.class, (method, args) ->
                    method.equals("findTheoId") ? Optional.ofNullable(phongThanhVien) : defaultValue(method));
            ITiepDonHangDoiRepository hangDoi = proxy(ITiepDonHangDoiRepository.class, (method, args) -> {
                if (!method.equals("dangKyLuotKham")) return defaultValue(method);
                luotKhamCacLanGoiThanhVien.incrementAndGet();
                cacDoiSoLuotKham.clear();
                cacDoiSoLuotKham.addAll(java.util.Arrays.asList(args));
                if (hangDoiThatBai != null) throw hangDoiThatBai;
                quanLyGiaoDichThanhVien.stage("visit");
                return luotKhamThanhVien;
            });
            IChiDinhDichVuRepository dichVuKhoLuuTru = proxy(IChiDinhDichVuRepository.class, (method, args) -> {
                if (method.equals("findDichVuTheoId")) {
                    if (dichVuThatBai != null) throw dichVuThatBai;
                    return Optional.ofNullable(lamSangDichVu).filter(service -> service.getId() != null && service.getId().equals(args[0]));
                }
                return defaultValue(method);
            });
            IKiemToanWriteRepository kiemToan = proxy(IKiemToanWriteRepository.class, (method, args) -> {
                if (method.equals("recordDocLap")) {
                    if (docLapKiemToanThatBai != null) throw docLapKiemToanThatBai;
                    docLapKiemToanCacBanGhi.add((HeThongKiemToanNhapLieu) args[0]);
                    return null;
                }
                if (!method.equals("recordTrongGiaoDichHienTai")) return null;
                HeThongKiemToanNhapLieu banGhi = (HeThongKiemToanNhapLieu) args[0];
                if (banGhi.maHanhDong() == kiemToanThatBaiHanhDong && kiemToanThatBaiThanhVien != null) throw kiemToanThatBaiThanhVien;
                kiemToanCacBanGhi.add(banGhi);
                quanLyGiaoDichThanhVien.stage("audit");
                return null;
            });
            boXuLyThanhVien = new RegisterBenhNhanHandler(cacBenhNhan, benhNhanCacCoSo, baoHiemCacThe, cacPhong, hangDoi,
                    quanLyGiaoDichThanhVien, kiemToan, authorizationService(), dichVuKhoLuuTru);
        }

        private PhanQuyenDichVu authorizationService() {
            NhanVien nhanVien = new NhanVien();
            nhanVien.setId(NGUOI_THUC_HIEN.idNhanVien());
            VaiTro vaiTro = new VaiTro();
            vaiTro.setId(NGUOI_THUC_HIEN.idVaiTro());
            vaiTro.setTenVaiTro(NGUOI_THUC_HIEN.maVaiTro());
            INhanVienRepository nhanVienKhoLuuTru = proxy(INhanVienRepository.class, (method, args) -> switch (method) {
                case "findTheoId" -> Optional.of(nhanVien);
                case "getVaiTroDaPhanCong" -> List.of(vaiTro);
                case "getPhamViLamViecDaPhanCong" -> List.of(new NhanVienWorkPhamVi(
                        MA_CO_SO, "Synthetic facility", MA_KHOA, "Synthetic department"));
                default -> defaultValue(method);
            });
            IHeThongRepository heThongKhoLuuTru = new IHeThongRepository() {
                @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) { return cacQuyenCapThanhVien; }
                @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
            };
            ITraCuuPhienHoatDong congHoatDongPhien = sessionId -> Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                    sessionId, NGUOI_THUC_HIEN.idNhanVien(), NGUOI_THUC_HIEN.idVaiTro(), NGUOI_THUC_HIEN.maVaiTro(),
                    MA_CO_SO, MA_KHOA, true, true, true));
            return new PhanQuyenDichVu(congHoatDongPhien, nhanVienKhoLuuTru, heThongKhoLuuTru);
        }
    }

    private static MaTranPhanQuyen grant(String module, HanhDongQuyen action) {
        MaTranPhanQuyen capQuyen = new MaTranPhanQuyen();
        capQuyen.setId(1);
        capQuyen.setMaVaiTro(NGUOI_THUC_HIEN.idVaiTro());
        capQuyen.setPhanHe(module);
        capQuyen.setHanhDong(action);
        capQuyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
        capQuyen.setDuocPhep(true);
        return capQuyen;
    }

    private static final class TransactionProbe implements ITransactionBoundary {
        private int cacLanGoiThanhVien;
        private int soLanThatBai;
        private final List<String> cacLanGhiChoXacNhan = new ArrayList<>();
        private final List<String> cacLanGhiDaXacNhan = new ArrayList<>();

        @Override
        public <T> KetQua<T> inTransaction(java.util.function.Supplier<KetQua<T>> operation) {
            cacLanGoiThanhVien++;
            int diemKiemTraGhi = cacLanGhiChoXacNhan.size();
            KetQua<T> ketQua = operation.get();
            if (ketQua.isFailure()) {
                soLanThatBai++;
                cacLanGhiChoXacNhan.subList(diemKiemTraGhi, cacLanGhiChoXacNhan.size()).clear();
            } else {
                cacLanGhiDaXacNhan.addAll(cacLanGhiChoXacNhan.subList(diemKiemTraGhi, cacLanGhiChoXacNhan.size()));
                cacLanGhiChoXacNhan.subList(diemKiemTraGhi, cacLanGhiChoXacNhan.size()).clear();
            }
            return ketQua;
        }

        private void stage(String write) {
            cacLanGhiChoXacNhan.add(write);
        }
    }

    private record MetadataSnapshot(Integer id, Long phienBan, LocalDateTime thoiDiemTao,
                                    Integer nguoiTao, LocalDateTime thoiDiemCapNhat, Integer updatedBy) {
        private static MetadataSnapshot of(BaseEntity<Integer> entity) {
            return new MetadataSnapshot(entity.getId(), entity.getVersion(), entity.getCreatedAt(),
                    entity.getCreatedBy(), entity.getUpdatedAt(), entity.getUpdatedBy());
        }
    }
}
