package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocCommand;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocHandler;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.*;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.inventory.FEFOPhanBoDichVu;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhSachRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhacungcap.PhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.infrastructure.persistence.donthuoc.DonThuocRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Kiểm thử SQL Server thật (rollback hoàn toàn sau khi chạy) cho Nhập NCC và Cấp phát FEFO. */
class NhapNhaCungCapSQLTest {
    @Test
    void supplierReceiptDraftImportAndPrescriptionDispenseWorkEndToEndWithRollback() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("clinic.pharmacy.sql"));
        try (Connection thuc = SqlConnection.getConnection()) {
            thuc.setAutoCommit(false);
            try {
                int wh = scalar(thuc, "SELECT TOP 1 id FROM Kho WHERE isDeleted=0 AND trangThai='HOAT_DONG'");
                int coSo = scalar(thuc, "SELECT maCoSo FROM Kho WHERE id=" + wh);
                int emp = scalar(thuc, "SELECT TOP 1 id FROM NhanVien WHERE isDeleted=0");
                int vaiTro = scalar(thuc, "SELECT TOP 1 id FROM VaiTro WHERE isDeleted=0");
                int maLuotKham = scalar(thuc, "SELECT TOP 1 id FROM LuotKham WHERE maCoSo=" + coSo + " AND isDeleted=0");

                String maPhanTu = "NCC-TST-" + UUID.randomUUID().toString().substring(0, 8);
                int maMatHang = scalar(thuc,
                        "INSERT INTO Item(maItem,tenItem,loaiItem,donViCoBan,hoatDong) OUTPUT inserted.id "
                                + "VALUES('" + maPhanTu + "',N'Thuốc kiểm thử NCC','THUOC',N'Viên',1)");

                Savepoint[] diem = {null};
                Connection doiTuongDaiDien = (Connection) Proxy.newProxyInstance(
                        Connection.class.getClassLoader(),
                        new Class<?>[]{Connection.class},
                        (o, m, a) -> {
                            if (Set.of("close", "commit").contains(m.getName())) return null;
                            if (m.getName().equals("rollback") && (a == null || a.length == 0)) {
                                thuc.rollback(diem[0]);
                                return null;
                            }
                            try {
                                return m.invoke(thuc, a);
                            } catch (InvocationTargetException ex) {
                                throw ex.getCause();
                            }
                        });
                var giaoDich = new JdbcGiaoDichQuanLy(() -> {
                    diem[0] = thuc.setSavepoint();
                    return doiTuongDaiDien;
                });
                var nhaCungCap = new JdbcConnectionProvider(giaoDich);
                var kiemToan = new KiemToanWriteRepository(nhaCungCap, () -> doiTuongDaiDien);
                var auth = new PhanQuyenNguCanh(emp, vaiTro, "PHARMACIST", coSo, 1, UUID.randomUUID());

                var nccRepo = new PhieuNhapNhaCungCapRepository(nhaCungCap, giaoDich, kiemToan);
                var ketQuaLuuNhaCungCap = nccRepo.saveNhaCungCap(
                        new Supplier(0, "NCC Kiểm Thử " + maPhanTu, "0101010101", "0909000111", "ncc@test.vn", "Hà Nội"),
                        auth);
                assertTrue(ketQuaLuuNhaCungCap.isSuccess(), () -> ketQuaLuuNhaCungCap.getError().toString());
                Supplier nhaCungCap2 = ketQuaLuuNhaCungCap.valueOrThrow();
                var daTaiCacNhaCungCap = giaoDich.inTransaction(() -> KetQua.success(nccRepo.getDanhSachNhaCungCap(auth))).valueOrThrow();
                assertTrue(daTaiCacNhaCungCap.stream().anyMatch(s -> s.id() == nhaCungCap2.id()));

                // 1. Lưu tạm -> không tạo TonKho
                var dongChiTietBanNhap = new ReceiptLine(maMatHang, maPhanTu, "Thuốc kiểm thử NCC", "Viên", "LO-DRAFT",
                        LocalDate.now().plusMonths(12), BigDecimal.valueOf(10), BigDecimal.valueOf(5000),
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.valueOf(7000));
                String maBanNhap = "PN-D-" + UUID.randomUUID().toString().substring(0, 8);
                var ketQuaLuuBanNhap = nccRepo.savePhieuNhapNhaCungCap(new DraftReceipt(maBanNhap, wh, nhaCungCap2.id(), LocalDate.now(),
                        LocalDate.now(), "HD-01", "Shipper", "Nháp", List.of(dongChiTietBanNhap), false), auth);
                assertTrue(ketQuaLuuBanNhap.isSuccess(), () -> ketQuaLuuBanNhap.getError().toString());
                assertEquals(0, scalar(thuc, "SELECT COUNT(*) FROM TonKho WHERE maItem=" + maMatHang));

                // 2. Nhập kho -> tạo PhieuNhapKho DA_NHAP + ChiTietNhapKho + TonKho + InventoryTransaction
                var dongChiTietGhiSo = new ReceiptLine(maMatHang, maPhanTu, "Thuốc kiểm thử NCC", "Viên", "LO-POST",
                        LocalDate.now().plusMonths(6), BigDecimal.valueOf(10), BigDecimal.valueOf(5000),
                        BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.valueOf(8000));
                String maGhiSo = "PN-P-" + UUID.randomUUID().toString().substring(0, 8);
                var ketQuaGhiSo = nccRepo.savePhieuNhapNhaCungCap(new DraftReceipt(maGhiSo, wh, nhaCungCap2.id(), LocalDate.now(),
                        LocalDate.now(), "HD-02", "Shipper", "Nhập thật", List.of(dongChiTietGhiSo), true), auth);
                assertTrue(ketQuaGhiSo.isSuccess(), () -> ketQuaGhiSo.getError().toString());
                assertEquals(1, scalar(thuc, "SELECT COUNT(*) FROM TonKho WHERE maItem=" + maMatHang + " AND soLuongTon=10"));
                assertEquals(1, scalar(thuc, "SELECT COUNT(*) FROM InventoryTransaction WHERE maItem=" + maMatHang + " AND loaiGiaoDich='NHAP_KHO'"));

                var danhSachKhoLuuTru = new NhaThuocDanhSachRepository(nhaCungCap);
                var tu = LocalDate.now().minusDays(1).atStartOfDay();
                var to = LocalDate.now().plusDays(1).atStartOfDay();
                var nhapPhieu = giaoDich.inTransaction(() -> KetQua.success(
                        danhSachKhoLuuTru.getDanhSachPhieu(coSo, tu, to).stream()
                                .filter(p -> maGhiSo.equals(p.ma())).findFirst().orElseThrow())).valueOrThrow();
                assertEquals("DA_NHAP", nhapPhieu.trangThai());
                var cacChiTietNhap = giaoDich.inTransaction(() -> KetQua.success(
                        danhSachKhoLuuTru.getChiTietPhieu("NHAP_KHO", nhapPhieu.id(), coSo))).valueOrThrow();
                assertEquals(1, cacChiTietNhap.size());
                assertEquals("LO-POST", cacChiTietNhap.get(0).lo());

                // 3. Cấp phát DonThuoc FEFO -> lưu PhieuXuatKho + ChiTietXuatKho + trừ TonKho + cập nhật ChiTietDonThuoc
                var rxRepo = new DonThuocRepository(nhaCungCap);
                var khoRepo = new KhoRepository(nhaCungCap);
                DonThuoc rx = new DonThuoc();
                rx.setMaLuotKham(maLuotKham);
                rx.setMaBacSi(emp);
                rx.setMaCoSo(coSo);
                rx.setMaKhoXuat(wh);
                rx.setTrangThai(TrangThaiDonThuoc.DA_DUYET);
                rx.setNgayKe(LocalDateTime.now());
                ChiTietDonThuoc chiTiet = new ChiTietDonThuoc();
                chiTiet.setMaItem(maMatHang);
                chiTiet.setSoLuongKe(BigDecimal.valueOf(4));
                chiTiet.setDonGiaKe(BigDecimal.valueOf(8000));
                rx.setChiTietDonThuocs(List.of(chiTiet));
                giaoDich.inTransaction(() -> { rxRepo.them(rx); return KetQua.success(rx.getId()); });

                var dangChoTruoc = giaoDich.inTransaction(() -> KetQua.success(danhSachKhoLuuTru.getDanhSachDonThuoc(coSo, tu, to))).valueOrThrow();
                assertTrue(dangChoTruoc.stream().anyMatch(d -> d.id() == rx.getId()));

                IKiemToanWriteRepository rongKiemToan =
                        new IKiemToanWriteRepository() {
                            public void recordTrongGiaoDichHienTai(vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu e) {}
                            public void recordDocLap(vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu e) {}
                            public void recordBenhAnTrongGiaoDichHienTai(vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu e) {}
                            public void recordBenhAnDocLap(vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu e) {}
                        };
                var boXuLyCapPhat = new DispenseDonThuocHandler(rxRepo, khoRepo, new FEFOPhanBoDichVu(), giaoDich, rongKiemToan);
                var ketQuaCapPhat = giaoDich.inTransaction(() -> boXuLyCapPhat.handle(
                        new DispenseDonThuocCommand(rx.getId(), emp, wh, auth)));
                assertTrue(ketQuaCapPhat.isSuccess(), () -> ketQuaCapPhat.getError().toString());
                assertEquals(6, scalar(thuc, "SELECT soLuongTon FROM TonKho WHERE maItem=" + maMatHang));
                assertEquals(1, scalar(thuc, "SELECT COUNT(*) FROM PhieuXuatKho WHERE maDonThuoc=" + rx.getId() + " AND trangThaiNoiBo='DA_XUAT'"));
                assertEquals(4, scalar(thuc, "SELECT soLuongDaXuat FROM ChiTietDonThuoc WHERE maDonThuoc=" + rx.getId()));
                assertEquals(1, scalar(thuc, "SELECT COUNT(*) FROM InventoryTransaction WHERE maItem=" + maMatHang + " AND loaiGiaoDich='XUAT_DON_THUOC'"));

                var dangChoSau = giaoDich.inTransaction(() -> KetQua.success(danhSachKhoLuuTru.getDanhSachDonThuoc(coSo, tu, to))).valueOrThrow();
                assertFalse(dangChoSau.stream().anyMatch(d -> d.id() == rx.getId()));
                var xuatPhieu = giaoDich.inTransaction(() -> KetQua.success(
                        danhSachKhoLuuTru.getDanhSachPhieu(coSo, tu, to).stream()
                                .filter(p -> ("PXK-" + rx.getId()).equals(p.ma())).findFirst().orElseThrow())).valueOrThrow();
                assertEquals("XUAT_DON", xuatPhieu.loaiChiTiet());
            } finally {
                thuc.rollback();
            }
        }
    }

    private int scalar(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet ketQuaTruyVan = s.executeQuery(sql)) {
            assertTrue(ketQuaTruyVan.next());
            return ketQuaTruyVan.getInt(1);
        }
    }
}
