package vn.clinicmanagement.domain.patient;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.events.BenhNhanDaDangKySuKien;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.examination.LuotKham;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BenhNhanTest {

    @Test
    void defaultsPatientFieldsAndCollections() {
        BenhNhan benhNhan = new BenhNhan();

        assertEquals("", benhNhan.getHo());
        assertEquals("", benhNhan.getTen());
        assertNull(benhNhan.getNgaySinh());
        assertEquals(GioiTinh.M, benhNhan.getGioiTinh());
        assertEquals("", benhNhan.getDienThoai());
        assertNull(benhNhan.getEmail());
        assertNull(benhNhan.getSoCCCD());
        assertNull(benhNhan.getDiaChi());
        assertEquals("", benhNhan.getMaBenhNhanFormat());
        assertEquals("", benhNhan.getNgheNghiep());
        assertEquals("Kinh", benhNhan.getDanToc());
        assertEquals("Việt Nam", benhNhan.getQuocTich());
        assertEquals("", benhNhan.getNoiSinh());
        assertEquals("", benhNhan.getSoNhaThonPho());
        assertNull(benhNhan.getNgayCapCCCD());
        assertEquals("", benhNhan.getNoiCapCCCD());
        assertEquals("", benhNhan.getNoiLamViec());
        assertTrue(benhNhan.getBenhNhanCoSo().isEmpty());
        assertTrue(benhNhan.getBaoHiems().isEmpty());
        assertTrue(benhNhan.getTienSuBenhs().isEmpty());
        assertTrue(benhNhan.getLuotKhams().isEmpty());
        assertTrue(benhNhan.getHoaDons().isEmpty());
        assertFalse(benhNhan.isDeleted());
        assertNotNull(benhNhan.getCreatedAt());
    }

    @Test
    void constructorSetsPatientDataAndRegistersRegistrationEvent() {
        LocalDate ngaySinh = LocalDate.of(1990, 5, 20);
        BenhNhan benhNhan = new BenhNhan(
                "Nguyen", "An", ngaySinh, GioiTinh.F, "0900000000",
                "an@example.test", "000000000001", "Synthetic address", 17);

        assertEquals("Nguyen", benhNhan.getHo());
        assertEquals("An", benhNhan.getTen());
        assertEquals("Nguyen An", benhNhan.getHoTen());
        assertEquals(ngaySinh, benhNhan.getNgaySinh());
        assertEquals(GioiTinh.F, benhNhan.getGioiTinh());
        assertEquals("0900000000", benhNhan.getDienThoai());
        assertEquals("an@example.test", benhNhan.getEmail());
        assertEquals("000000000001", benhNhan.getSoCCCD());
        assertEquals("Synthetic address", benhNhan.getDiaChi());
        assertEquals(17, benhNhan.getCreatedBy());
        assertEquals(1, benhNhan.getDomainEvents().size());

        BenhNhanDaDangKySuKien suKien = assertInstanceOf(
                BenhNhanDaDangKySuKien.class, benhNhan.getDomainEvents().get(0));
        assertEquals(0, suKien.getPatientId());
        assertEquals("000000000001", suKien.getCccd());
        assertEquals("Nguyen An", suKien.getFullName());
    }

    @Test
    void constructorRequiresPositiveCreatorId() {
        assertThrows(IllegalArgumentException.class, () -> new BenhNhan(
                "Nguyen", "An", LocalDate.of(1990, 5, 20), GioiTinh.F,
                "0900000000", null, "000000000001", null, 0));
        assertThrows(IllegalArgumentException.class, () -> new BenhNhan(
                "Nguyen", "An", LocalDate.of(1990, 5, 20), GioiTinh.F,
                "0900000000", null, "000000000001", null, -1));
    }

    @Test
    void calculatesAgeAndFullNameFromAvailablePatientData() {
        BenhNhan benhNhan = new BenhNhan();

        assertEquals(0, benhNhan.getTuoi());
        assertEquals("", benhNhan.getHoTen());
        benhNhan.setHo("  Nguyen  ");
        benhNhan.setTen("  An  ");
        assertEquals("Nguyen     An", benhNhan.getHoTen());

        LocalDate homNay = LocalDate.now();
        benhNhan.setNgaySinh(homNay.minusYears(30));
        assertEquals(30, benhNhan.getTuoi());
        benhNhan.setNgaySinh(homNay.minusYears(30).plusDays(1));
        assertEquals(29, benhNhan.getTuoi());
    }

    @Test
    void exposesPatientPropertiesThroughGettersAndSetters() {
        BenhNhan benhNhan = new BenhNhan();
        LocalDate ngay = LocalDate.of(2020, 2, 3);
        List<BenhNhanCoSo> cacCoSo = List.of(new BenhNhanCoSo());
        List<BaoHiem> cacBaoHiem = List.of(new BaoHiem());
        List<TienSuBenh> cacLichSu = List.of(new TienSuBenh());
        List<LuotKham> cacLuotKham = List.of(new LuotKham());
        List<HoaDon> cacHoaDon = List.of(new HoaDon());

        benhNhan.setHo("Tran");
        benhNhan.setTen("Binh");
        benhNhan.setNgaySinh(ngay);
        benhNhan.setGioiTinh(GioiTinh.O);
        benhNhan.setDienThoai("0911111111");
        benhNhan.setEmail("binh@example.test");
        benhNhan.setSoCCCD("000000000002");
        benhNhan.setDiaChi("Another synthetic address");
        benhNhan.setNguoiLienHeTen("Synthetic contact");
        benhNhan.setNguoiLienHeDienThoai("0922222222");
        benhNhan.setUsername("synthetic-user");
        benhNhan.setPasswordHash("synthetic-hash");
        benhNhan.setMaBenhNhanFormat("BN-SYN-001");
        benhNhan.setNgheNghiep("Synthetic occupation");
        benhNhan.setDanToc("Synthetic ethnicity");
        benhNhan.setQuocTich("Synthetic nationality");
        benhNhan.setMaTinh("01");
        benhNhan.setMaHuyen("001");
        benhNhan.setMaXa("00001");
        benhNhan.setNoiSinh("Synthetic birthplace");
        benhNhan.setSoNhaThonPho("Synthetic street");
        benhNhan.setNgayCapCCCD(ngay);
        benhNhan.setNoiCapCCCD("Synthetic issuing authority");
        benhNhan.setNoiLamViec("Synthetic workplace");
        benhNhan.setBenhNhanCoSo(cacCoSo);
        benhNhan.setBaoHiems(cacBaoHiem);
        benhNhan.setTienSuBenhs(cacLichSu);
        benhNhan.setLuotKhams(cacLuotKham);
        benhNhan.setHoaDons(cacHoaDon);

        assertEquals("Tran", benhNhan.getHo());
        assertEquals("Binh", benhNhan.getTen());
        assertEquals(ngay, benhNhan.getNgaySinh());
        assertEquals(GioiTinh.O, benhNhan.getGioiTinh());
        assertEquals("0911111111", benhNhan.getDienThoai());
        assertEquals("binh@example.test", benhNhan.getEmail());
        assertEquals("000000000002", benhNhan.getSoCCCD());
        assertEquals("Another synthetic address", benhNhan.getDiaChi());
        assertEquals("Synthetic contact", benhNhan.getNguoiLienHeTen());
        assertEquals("0922222222", benhNhan.getNguoiLienHeDienThoai());
        assertEquals("synthetic-user", benhNhan.getUsername());
        assertEquals("synthetic-hash", benhNhan.getPasswordHash());
        assertEquals("BN-SYN-001", benhNhan.getMaBenhNhanFormat());
        assertEquals("Synthetic occupation", benhNhan.getNgheNghiep());
        assertEquals("Synthetic ethnicity", benhNhan.getDanToc());
        assertEquals("Synthetic nationality", benhNhan.getQuocTich());
        assertEquals("01", benhNhan.getMaTinh());
        assertEquals("001", benhNhan.getMaHuyen());
        assertEquals("00001", benhNhan.getMaXa());
        assertEquals("Synthetic birthplace", benhNhan.getNoiSinh());
        assertEquals("Synthetic street", benhNhan.getSoNhaThonPho());
        assertEquals(ngay, benhNhan.getNgayCapCCCD());
        assertEquals("Synthetic issuing authority", benhNhan.getNoiCapCCCD());
        assertEquals("Synthetic workplace", benhNhan.getNoiLamViec());
        assertEquals(cacCoSo, benhNhan.getBenhNhanCoSo());
        assertEquals(cacBaoHiem, benhNhan.getBaoHiems());
        assertEquals(cacLichSu, benhNhan.getTienSuBenhs());
        assertEquals(cacLuotKham, benhNhan.getLuotKhams());
        assertEquals(cacHoaDon, benhNhan.getHoaDons());
    }

    @Test
    void supportsUpdateSoftDeleteAndRestoreLifecycle() {
        BenhNhan benhNhan = new BenhNhan();

        benhNhan.markAsUpdated(21);
        assertEquals(21, benhNhan.getUpdatedBy());
        assertNotNull(benhNhan.getUpdatedAt());

        benhNhan.softDelete(22);
        assertTrue(benhNhan.isDeleted());
        assertEquals(22, benhNhan.getDeletedBy());
        assertNotNull(benhNhan.getDeletedAt());

        benhNhan.restore();
        assertFalse(benhNhan.isDeleted());
        assertNull(benhNhan.getDeletedAt());
        assertNull(benhNhan.getDeletedBy());
    }
}
