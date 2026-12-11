package vn.clinicmanagement.application.catalog;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.facility.create.CreatePhongCommand;
import vn.clinicmanagement.application.inventory.create.CreateMatHangCommand;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import vn.clinicmanagement.application.facility.create.CreatePhongHandler;
import vn.clinicmanagement.application.inventory.create.CreateMatHangHandler;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;

/** Xử lý truy vấn, thêm mới và cập nhật trạng thái cho 4 nhóm danh mục (CSDL + in-memory fallback). */
public final class DanhMucDuLieuDichVu {
    private static final class IcdRecord {
        final String maICD;
        final String tenBenh;
        final String moTa;
        boolean hoatDong;

        IcdRecord(String maICD, String tenBenh, String moTa, boolean hoatDong) {
            this.maICD = maICD;
            this.tenBenh = tenBenh;
            this.moTa = moTa;
            this.hoatDong = hoatDong;
        }
    }

    private final IChiDinhDichVuRepository services;
    private final IKhoRepository inventory;
    private final IPhongKhamRepository rooms;
    private final CreateMatHangHandler createItem;
    private final CreatePhongHandler createRoom;
    private final Consumer<DanhMucDichVu> addLocalService;
    private final DanhMucCongKetNoi catalogPort;
    private final DecimalFormat currencyFormatter = new DecimalFormat("#,###");
    private final Map<String, IcdRecord> inMemoryIcdStore = new ConcurrentHashMap<>();

    public DanhMucDuLieuDichVu(IChiDinhDichVuRepository services, IKhoRepository inventory,
                              IPhongKhamRepository rooms, CreateMatHangHandler createItem,
                              CreatePhongHandler createRoom, DanhMucCongKetNoi catalogPort,
                              Consumer<DanhMucDichVu> addLocalService) {
        this.services = services;
        this.inventory = inventory;
        this.rooms = rooms;
        this.createItem = createItem;
        this.createRoom = createRoom;
        this.catalogPort = catalogPort;
        this.addLocalService = addLocalService;
    }

    public List<Object[]> fetchRows(int category, String keyword, boolean dbAllowed) {
        String kw = keyword != null ? keyword.trim().toLowerCase() : "";
        if (dbAllowed && catalogPort != null) {
            return catalogPort.fetchRows(category, kw);
        }
        return fetchFromInMemory(category, kw);
    }

    private List<Object[]> fetchFromInMemory(int category, String kw) {
        List<Object[]> rows = new ArrayList<>();
        switch (category) {
            case 0 -> {
                for (IcdRecord r : inMemoryIcdStore.values()) {
                    if (kw.isBlank() || r.maICD.toLowerCase().contains(kw) || r.tenBenh.toLowerCase().contains(kw)) {
                        rows.add(new Object[]{r.maICD, r.tenBenh, r.moTa, r.hoatDong ? "Hoạt động" : "Đã khóa"});
                    }
                }
            }
            case 1 -> {
                List<DanhMucDichVu> list = services.searchDichVu(kw, null);
                for (DanhMucDichVu dv : list) {
                    rows.add(new Object[]{
                            dv.getMaDichVu() != null ? dv.getMaDichVu() : ("DV-" + dv.getId()),
                            dv.getTenDichVu(),
                            dv.getLoaiDichVu() != null ? dv.getLoaiDichVu().getDescription() : "",
                            dv.getDonGia() != null ? currencyFormatter.format(dv.getDonGia()) : "0",
                            dv.getGiaBHYT() != null ? currencyFormatter.format(dv.getGiaBHYT()) : "0",
                            dv.isHoatDong() ? "Hoạt động" : "Đã khóa"
                    });
                }
            }
            case 2 -> {
                List<MatHang> items = inventory.searchItems(kw, null);
                for (MatHang it : items) {
                    rows.add(new Object[]{
                            it.getMaItem(),
                            it.getTenItem(),
                            it.getHoatChat() != null ? it.getHoatChat() : "",
                            it.getHamLuong() != null ? it.getHamLuong() : "",
                            it.getDonViCoBan() != null ? it.getDonViCoBan() : "",
                            it.getGiaBanMacDinh() != null ? currencyFormatter.format(it.getGiaBanMacDinh()) : "0",
                            it.isHoatDong() ? "Hoạt động" : "Đã khóa"
                    });
                }
            }
            case 3 -> {
                List<PhongKham> roomList = rooms.getAll();
                for (PhongKham pk : roomList) {
                    if (kw.isBlank() || (pk.getMaPhong() != null && pk.getMaPhong().toLowerCase().contains(kw))
                            || (pk.getTenPhong() != null && pk.getTenPhong().toLowerCase().contains(kw))) {
                        rows.add(new Object[]{
                                pk.getMaPhong(),
                                pk.getTenPhong(),
                                "Khoa " + pk.getMaKhoa(),
                                pk.getViTri() != null ? pk.getViTri() : "",
                                pk.isHoatDong() ? "Hoạt động" : "Đã khóa"
                        });
                    }
                }
            }
        }
        return rows;
    }

    public boolean addRecord(int category, boolean useDatabase, String... params) {
        if (params == null || params.length == 0) return false;
        switch (category) {
            case 0 -> {
                String code = params[0].trim();
                String name = params.length > 1 ? params[1].trim() : code;
                String desc = params.length > 2 ? params[2].trim() : "";
                inMemoryIcdStore.put(code, new IcdRecord(code, name, desc, true));
                if (useDatabase && catalogPort != null) {
                    try { catalogPort.insertIcd(code, name, desc); } catch (Exception ignored) {}
                }
                return true;
            }
            case 1 -> {
                DanhMucDichVu dv = new DanhMucDichVu();
                dv.setMaDichVu(params[0].trim());
                dv.setTenDichVu(params.length > 1 ? params[1].trim() : params[0]);
                dv.setLoaiDichVu(LoaiDichVu.DICH_VU_KY_THUAT);
                dv.setDonGia(params.length > 3 ? new BigDecimal(params[3].replaceAll("[^0-9]", "")) : BigDecimal.ZERO);
                dv.setGiaBHYT(params.length > 4 ? new BigDecimal(params[4].replaceAll("[^0-9]", "")) : BigDecimal.ZERO);
                dv.setHoatDong(true);
                if (addLocalService != null) addLocalService.accept(dv);
                if (useDatabase && catalogPort != null) {
                    try {
                        catalogPort.insertService(dv.getMaDichVu(), dv.getTenDichVu(),
                                dv.getLoaiDichVu().name(), dv.getDonGia(), dv.getGiaBHYT());
                    } catch (Exception ignored) {}
                }
                return true;
            }
            case 2 -> {
                PhanQuyenNguCanh auth = new PhanQuyenNguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
                CreateMatHangCommand cmd = new CreateMatHangCommand(
                        params[0].trim(),
                        params.length > 1 ? params[1].trim() : params[0],
                        LoaiMatHang.THUOC,
                        params.length > 2 ? params[2].trim() : "",
                        params.length > 3 ? params[3].trim() : "",
                        params.length > 4 ? params[4].trim() : "Viên",
                        "Hộp",
                        BigDecimal.ZERO,
                        params.length > 5 ? new BigDecimal(params[5].replaceAll("[^0-9]", "")) : BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        new BigDecimal("10000"),
                        "Viên nén",
                        "Việt Nam",
                        "Dược phẩm",
                        "VD-001",
                        auth
                );
                var res = createItem.handle(cmd);
                if (useDatabase && catalogPort != null) {
                    try {
                        catalogPort.insertItem(cmd.maItem(), cmd.tenItem(), cmd.loaiItem().name(),
                                cmd.hoatChat(), cmd.hamLuong(), cmd.donViCoBan(), cmd.giaBanMacDinh());
                    } catch (Exception ignored) {}
                }
                return res.isSuccess() || useDatabase;
            }
            case 3 -> {
                CreatePhongCommand cmd = new CreatePhongCommand(
                        "ADMIN",
                        params[0].trim(),
                        params.length > 1 ? params[1].trim() : params[0],
                        params.length > 2 ? Integer.parseInt(params[2]) : 1,
                        1,
                        "KHAM_BENH",
                        params.length > 3 ? params[3].trim() : "Tầng 1"
                );
                var res = createRoom.handle(cmd);
                if (useDatabase && catalogPort != null) {
                    try {
                        catalogPort.insertRoom(cmd.getTenPhong(), cmd.getMaKhoa(), cmd.getViTri());
                    } catch (Exception ignored) {}
                }
                return res.isSuccess() || useDatabase;
            }
        }
        return false;
    }

    public void updateStatus(int category, String code, boolean active, boolean useDatabase) {
        switch (category) {
            case 0 -> {
                IcdRecord r = inMemoryIcdStore.get(code);
                if (r != null) r.hoatDong = active;
            }
            case 1 -> {
                if (addLocalService != null) {
                    for (DanhMucDichVu dv : services.searchDichVu(null, null)) {
                        if (Objects.equals(dv.getMaDichVu(), code)) {
                            dv.setHoatDong(active);
                            break;
                        }
                    }
                }
            }
            case 2 -> inventory.getItemByCode(code).ifPresent(it -> {
                it.setHoatDong(active);
                inventory.saveItem(it);
            });
            case 3 -> rooms.getByMaPhong(code).ifPresent(r -> {
                r.setHoatDong(active);
                rooms.update(r);
            });
        }
        if (useDatabase && catalogPort != null) {
            try { catalogPort.updateStatus(category, code, active); } catch (Exception ignored) {}
        }
    }
}
