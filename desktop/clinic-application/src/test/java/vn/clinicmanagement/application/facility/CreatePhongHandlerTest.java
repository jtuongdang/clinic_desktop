package vn.clinicmanagement.application.facility;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.facility.create.CreatePhongBienNhan;
import vn.clinicmanagement.application.facility.create.CreatePhongCommand;
import vn.clinicmanagement.application.facility.create.CreatePhongHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CreateRoomHandler Tests (FAC-01)")
class CreatePhongHandlerTest {

    private InMemoryPhongKhamRepository phongKhamKhoLuuTru;
    private CreatePhongHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        phongKhamKhoLuuTru = new InMemoryPhongKhamRepository();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new CreatePhongHandler(phongKhamKhoLuuTru));
    }

    @Test
    @DisplayName("Tạo phòng khám thành công khi thông tin hợp lệ và quyền ADMIN")
    void shouldCreateRoomSuccessfullyWhenDataIsValid() {
        CreatePhongCommand lenh = PhanQuyenTestFixture.coPhien(new CreatePhongCommand(
                "ADMIN",
                "PK-NOI-01",
                "Phòng Khám Nội 01",
                1,
                10,
                "KHAM_BENH",
                "Tầng 1 - Khu A"
        ));

        KetQua<CreatePhongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess(), () -> "Kết quả phải thành công khi dữ liệu hợp lệ: " + ketQua.getError());
        CreatePhongBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals("PK-NOI-01", phieuThu.getMaPhong());
        assertEquals("Phòng Khám Nội 01", phieuThu.getTenPhong());
        assertEquals(1, phieuThu.getMaKhoa());
        assertEquals(10, phieuThu.getMaCoSo());
        assertEquals("KHAM_BENH", phieuThu.getLoaiPhong());
        assertTrue(phieuThu.getRoomId() > 0);
        assertTrue(phieuThu.isHoatDong());
        assertNotNull(phieuThu.getCreatedAt());

        // Kiểm tra phòng đã được lưu vào repository in-memory
        assertTrue(phongKhamKhoLuuTru.existsByMaPhong("PK-NOI-01"));
        assertEquals(1, phongKhamKhoLuuTru.getAll().size());
    }

    @Test
    @DisplayName("Từ chối khi mã phòng khám đã tồn tại trong hệ thống")
    void shouldFailWhenRoomCodeAlreadyExists() {
        // Chuẩn bị dữ liệu mẫu đã có mã phòng PK-RHM-01
        phongKhamKhoLuuTru.hienCoCacMa.add("PK-RHM-01");

        CreatePhongCommand lenh = PhanQuyenTestFixture.coPhien(new CreatePhongCommand(
                "ADMIN",
                "PK-RHM-01",
                "Phòng Khám Răng Hàm Mặt",
                2,
                10,
                "CHUYEN_KHOA"
        ));

        KetQua<CreatePhongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure(), "Phải thất bại khi mã phòng đã trùng");
        KetQua.ApplicationError loi = ketQua.getError().orElseThrow();
        assertEquals("ROOM_CODE_DUPLICATE", loi.ma());
        assertTrue(loi.thongDiep().contains("PK-RHM-01"));
    }

    @Test
    @DisplayName("Từ chối khi mã phòng trống hoặc chỉ có khoảng trắng")
    void shouldFailWhenRoomCodeIsEmpty() {
        CreatePhongCommand rongMaLenh = PhanQuyenTestFixture.coPhien(new CreatePhongCommand(
                "ADMIN",
                "   ",
                "Phòng Cấp Cứu",
                1,
                10,
                "CAP_CUU"
        ));

        KetQua<CreatePhongBienNhan> ketQua = boXuLyThanhVien.handle(rongMaLenh);

        assertTrue(ketQua.isFailure());
        assertEquals("ROOM_CODE_REQUIRED", ketQua.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Từ chối khi tên phòng trống hoặc chỉ có khoảng trắng")
    void shouldFailWhenRoomNameIsEmpty() {
        CreatePhongCommand rongTenLenh = PhanQuyenTestFixture.coPhien(new CreatePhongCommand(
                "ADMIN",
                "PK-XQ-01",
                "   ",
                3,
                10,
                "CAN_LAM_SANG"
        ));

        KetQua<CreatePhongBienNhan> ketQua = boXuLyThanhVien.handle(rongTenLenh);

        assertTrue(ketQua.isFailure());
        assertEquals("ROOM_NAME_REQUIRED", ketQua.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Từ chối khi vai trò không phải ADMIN")
    void shouldFailWhenUserIsNotAdmin() {
        CreatePhongCommand bacSiLenh = PhanQuyenTestFixture.coPhien(new CreatePhongCommand(
                "DOCTOR",
                "PK-001",
                "Phòng Khám Tim Mạch",
                1,
                10,
                "KHAM_BENH"
        ));

        KetQua<CreatePhongBienNhan> ketQua = boXuLyThanhVien.handle(bacSiLenh);

        assertTrue(ketQua.isFailure(), "Bác sĩ không được phép tạo phòng khám");
        assertEquals("AUTHZ_DENIED", ketQua.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Từ chối khi vai trò bị null hoặc rỗng")
    void shouldFailWhenRoleIsNull() {
        CreatePhongCommand rongVaiTroLenh = PhanQuyenTestFixture.coPhien(new CreatePhongCommand(
                null,
                "PK-001",
                "Phòng Khám Da Liễu",
                1,
                10,
                "KHAM_BENH"
        ));

        KetQua<CreatePhongBienNhan> ketQua = boXuLyThanhVien.handle(rongVaiTroLenh);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHZ_DENIED", ketQua.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Từ chối khi mã khoa hoặc mã cơ sở không hợp lệ (<= 0)")
    void shouldFailWhenDepartmentOrFacilityIsInvalid() {
        CreatePhongCommand khongHopLeKhoa = PhanQuyenTestFixture.coPhien(new CreatePhongCommand("ADMIN", "PK-01", "Phòng 1", 0, 10, "KHAM"));
        KetQua<CreatePhongBienNhan> resDept = boXuLyThanhVien.handle(khongHopLeKhoa);
        assertTrue(resDept.isFailure());
        assertEquals("AUTHZ_DENIED", resDept.getError().orElseThrow().ma());

        CreatePhongCommand khongHopLeCoSo = PhanQuyenTestFixture.coPhien(new CreatePhongCommand("ADMIN", "PK-02", "Phòng 2", 1, -1, "KHAM"));
        KetQua<CreatePhongBienNhan> resFac = boXuLyThanhVien.handle(khongHopLeCoSo);
        assertTrue(resFac.isFailure());
        assertEquals("AUTHZ_DENIED", resFac.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Hỗ trợ ITransactionBoundary khi được cấu hình")
    void shouldExecuteWithinTransactionWhenTransactionBoundaryProvided() {
        AtomicInteger soLuongGiaoDich = new AtomicInteger(0);
        ITransactionBoundary giaoDichRanhGioi = new ITransactionBoundary() {
            @Override
            public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
                soLuongGiaoDich.incrementAndGet();
                return operation.get();
            }
        };

        CreatePhongHandler boXuLyGiaoDich = PhanQuyenTestFixture.gan(new CreatePhongHandler(phongKhamKhoLuuTru, giaoDichRanhGioi));

        CreatePhongCommand lenh = PhanQuyenTestFixture.coPhien(new CreatePhongCommand(
                "ADMIN",
                "PK-TX-01",
                "Phòng Giao Dịch",
                1,
                1,
                "HANH_CHINH"
        ));

        KetQua<CreatePhongBienNhan> ketQua = boXuLyGiaoDich.handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, soLuongGiaoDich.get(), "Thao tác phải được bọc trong giao tác");
    }

    @Test
    @DisplayName("Từ chối khi command null")
    void shouldFailWhenCommandIsNull() {
        KetQua<CreatePhongBienNhan> ketQua = boXuLyThanhVien.handle(null);
        assertTrue(ketQua.isFailure());
        assertEquals("ROOM_INVALID", ketQua.getError().orElseThrow().ma());
    }

    // In-memory Mock Repository hoàn toàn độc lập, không truy cập CSDL thật
    private static class InMemoryPhongKhamRepository implements IPhongKhamRepository {
        final Set<String> hienCoCacMa = new HashSet<>();
        final Map<Integer, PhongKham> khoThanhVien = new HashMap<>();
        final Map<String, PhongKham> maToPhong = new HashMap<>();
        int boDemMa = 1;

        @Override
        public Optional<PhongKham> findTheoId(int id) {
            return Optional.ofNullable(khoThanhVien.get(id));
        }

        @Override
        public Optional<PhongKham> getByMaPhong(String maPhong) {
            return Optional.ofNullable(maToPhong.get(maPhong));
        }

        @Override
        public boolean existsByMaPhong(String maPhong) {
            return hienCoCacMa.contains(maPhong) || maToPhong.containsKey(maPhong);
        }

        @Override
        public List<PhongKham> getAll() {
            return new ArrayList<>(khoThanhVien.values());
        }

        @Override
        public List<PhongKham> getByMaKhoa(int maKhoa) {
            return khoThanhVien.values().stream().filter(p -> p.getMaKhoa() == maKhoa).toList();
        }

        @Override
        public List<PhongKham> getByMaCoSo(int maCoSo) {
            return new ArrayList<>(khoThanhVien.values());
        }

        @Override
        public void add(PhongKham phongKham) {
            int id = boDemMa++;
            phongKham.setId(id);
            khoThanhVien.put(id, phongKham);
            if (phongKham.getMaPhong() != null) {
                maToPhong.put(phongKham.getMaPhong(), phongKham);
                hienCoCacMa.add(phongKham.getMaPhong());
            }
            maToPhong.put(phongKham.getTenPhong(), phongKham);
            hienCoCacMa.add(phongKham.getTenPhong());
        }

        @Override
        public void update(PhongKham phongKham) {
            if (phongKham.getId() != null) {
                khoThanhVien.put(phongKham.getId(), phongKham);
            }
        }

        @Override
        public void delete(PhongKham phongKham) {
            if (phongKham.getId() != null) {
                khoThanhVien.remove(phongKham.getId());
            }
        }
    }
}
