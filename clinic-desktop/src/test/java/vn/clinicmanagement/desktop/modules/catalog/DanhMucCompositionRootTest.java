package vn.clinicmanagement.desktop.modules.catalog;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.facility.create.CreatePhongCommand;
import vn.clinicmanagement.application.facility.create.CreatePhongBienNhan;
import vn.clinicmanagement.application.inventory.create.CreateMatHangCommand;
import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;
import vn.clinicmanagement.application.inventory.get.GetMatHangDanhMucQuery;
import vn.clinicmanagement.application.inventory.dto.MatHangTongHopDTO;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.inventory.MatHang;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class DanhMucCompositionRootTest {

    @BeforeEach
    @AfterEach
    void resetRoot() {
        DanhMucCompositionRoot.reset();
    }

    @Test
    @DisplayName("CreateDefault must assemble all handlers and repositories cleanly with pre-seeded data")
    void testCreateDefaultAssemblesAllHandlersAndRepositories() {
        DanhMucCompositionRoot.Services cacDichVu = DanhMucCompositionRoot.createDefault();

        assertNotNull(cacDichVu, "Services bundle must not be null");
        assertNotNull(cacDichVu.createItem(), "CreateItemHandler must be present");
        assertNotNull(cacDichVu.getItemCatalog(), "GetItemCatalogHandler must be present");
        assertNotNull(cacDichVu.createRoom(), "CreateRoomHandler must be present");
        assertNotNull(cacDichVu.inventoryRepository(), "IKhoRepository must be present");
        assertNotNull(cacDichVu.roomRepository(), "IPhongKhamRepository must be present");
        assertNotNull(cacDichVu.serviceRepository(), "IChiDinhDichVuRepository must be present");

        // Kiểm tra các mục đã được tạo sẵn.
        assertFalse(cacDichVu.inventoryRepository().findMatHang(null, true).isEmpty());
        // Kiểm tra các phòng đã được tạo sẵn.
        assertFalse(cacDichVu.roomRepository().getAll().isEmpty());
        // Kiểm tra các dịch vụ đã được tạo sẵn.
        assertFalse(cacDichVu.serviceRepository().findDichVu(null, null).isEmpty());
    }

    @Test
    @DisplayName("Singleton getInstance, configure, and reset work properly")
    void testSingletonLifecycle() {
        DanhMucCompositionRoot.Services s1 = DanhMucCompositionRoot.getInstance();
        DanhMucCompositionRoot.Services s2 = DanhMucCompositionRoot.getInstance();
        assertSame(s1, s2, "getInstance must return identical singleton instance");

        DanhMucCompositionRoot.Services tuyChinh = DanhMucCompositionRoot.createDefault();
        DanhMucCompositionRoot.configure(tuyChinh);
        assertSame(tuyChinh, DanhMucCompositionRoot.getInstance(), "configure must update instance");

        DanhMucCompositionRoot.reset();
        DanhMucCompositionRoot.Services renewed = DanhMucCompositionRoot.getInstance();
        assertNotNull(renewed);
    }

    @Test
    @DisplayName("CreateItemHandler validates input and creates item successfully")
    void testCreateItemHandler() {
        DanhMucCompositionRoot.Services cacDichVu = DanhMucCompositionRoot.createDefault();

        // Lệnh `null` -> `VALIDATION_ERROR`.
        var ketQuaRong = cacDichVu.createItem().handle(null);
        assertFalse(ketQuaRong.isSuccess());
        assertEquals("VALIDATION_ERROR", ketQuaRong.getErrorCode().orElse(null));

        // Lệnh hợp lệ với ngữ cảnh phân quyền `ADMIN`.
        PhanQuyenNguCanh xacThucQuanTri = PhanQuyenDesktopFixture.nguCanh(
                1, 1, "ADMIN", 1, 1, java.util.UUID.randomUUID());

        CreateMatHangCommand cmd = new CreateMatHangCommand(
                "MED-TEST-01",
                "Thuốc Thử Nghiệm",
                LoaiMatHang.THUOC,
                "Hoạt chất X",
                "100mg",
                "Hộp",
                "Hộp 10 vỉ x 10 viên",
                new BigDecimal("50000"),
                new BigDecimal("75000"),
                new BigDecimal("10"),
                new BigDecimal("1000"),
                "Viên nén",
                "Việt Nam",
                "Dược Hậu Giang",
                "VD-12345-21",
                xacThucQuanTri
        );

        var ketQua = cacDichVu.createItem().handle(cmd);
        assertTrue(ketQua.isSuccess(), () -> "Tạo mặt hàng phải thành công: " + ketQua.getError());
        CreateMatHangBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals("MED-TEST-01", phieuThu.maMatHang());
        assertTrue(phieuThu.idMatHang() > 0);

        // Duplicate code -> DUPLICATE_CODE
        var ketQuaTrung = cacDichVu.createItem().handle(cmd);
        assertFalse(ketQuaTrung.isSuccess());
        assertEquals("DUPLICATE_CODE", ketQuaTrung.getErrorCode().orElse(null));
    }

    @Test
    @DisplayName("GetItemCatalogHandler validates query and queries catalog")
    void testGetItemCatalogHandler() {
        DanhMucCompositionRoot.Services cacDichVu = DanhMucCompositionRoot.createDefault();

        var ketQuaRong = cacDichVu.getItemCatalog().handle(null);
        assertFalse(ketQuaRong.isSuccess());
        assertEquals("VALIDATION_ERROR", ketQuaRong.getErrorCode().orElse(null));

        PhanQuyenNguCanh auth = PhanQuyenDesktopFixture.nguCanh(
                2, 2, "PHARMACIST", 1, 2, java.util.UUID.randomUUID());
        GetMatHangDanhMucQuery truyVan = new GetMatHangDanhMucQuery("Para", true, auth);
        var ketQua = cacDichVu.getItemCatalog().handle(truyVan);
        assertTrue(ketQua.isSuccess(), () -> ketQua.getError().toString());
        List<MatHangTongHopDTO> danhSach = ketQua.valueOrThrow();
        assertFalse(danhSach.isEmpty());
        assertTrue(danhSach.stream().anyMatch(i -> i.tenMatHang().contains("Paracetamol")));
    }

    @Test
    @DisplayName("CreateRoomHandler validates input and creates room successfully")
    void testCreateRoomHandler() {
        DanhMucCompositionRoot.Services cacDichVu = DanhMucCompositionRoot.createDefault();

        var ketQuaRong = cacDichVu.createRoom().handle(null);
        assertFalse(ketQuaRong.isSuccess());
        assertEquals("ROOM_INVALID", ketQuaRong.getErrorCode().orElse(null));

        CreatePhongCommand cmd = new CreatePhongCommand(
                vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current(),
                "PK-999",
                "Phòng Khám Test 999",
                1,
                1,
                "KHAM_BENH",
                "Tầng 9"
        );
        var ketQua = cacDichVu.createRoom().handle(cmd);
        assertTrue(ketQua.isSuccess(), () -> "Tạo phòng phải thành công: " + ketQua.getError());
        CreatePhongBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals("PK-999", phieuThu.getMaPhong());
        assertTrue(cacDichVu.roomRepository().existsByMaPhong("PK-999"));
    }

    @Test
    @DisplayName("InMemory repositories behave correctly")
    void testInMemoryRepositories() {
        DanhMucCompositionRoot.InMemoryKhoRepository khoRepo = new DanhMucCompositionRoot.InMemoryKhoRepository();
        MatHang matHang = new MatHang();
        matHang.setMaItem("ITEM-01");
        matHang.setTenItem("Khẩu trang y tế");
        matHang.setLoaiItem(LoaiMatHang.VAT_TU);
        matHang.setDonViCoBan("Hộp");
        khoRepo.saveMatHang(matHang);

        assertTrue(khoRepo.findMatHangTheoMa("ITEM-01").isPresent());
        assertEquals("Khẩu trang y tế", khoRepo.findMatHangTheoMa("ITEM-01").get().getTenItem());
        assertEquals(1, khoRepo.findMatHang("khẩu", true).size());

        DanhMucCompositionRoot.InMemoryPhongKhamRepository phongKhoLuuTru =
                new DanhMucCompositionRoot.InMemoryPhongKhamRepository();
        PhongKham pk = new PhongKham();
        pk.setMaPhong("PK-TEST");
        pk.setTenPhong("Phòng Khám A");
        pk.setMaKhoa(5);
        phongKhoLuuTru.add(pk);

        assertTrue(phongKhoLuuTru.existsByMaPhong("PK-TEST"));
        assertTrue(phongKhoLuuTru.getByMaPhong("PK-TEST").isPresent());
        assertEquals(1, phongKhoLuuTru.getByMaKhoa(5).size());
    }
}
