package vn.clinicmanagement.desktop.modules.paraclinical;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.desktop.modules.paraclinical.support.XetNghiemDuLieuNguon;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.record.RecordThanhToanCommand;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraCommand;
import vn.clinicmanagement.application.cls.request.LuuChiDinhDichVuHandler;
import vn.clinicmanagement.application.cls.record.XetNghiemKetQuaMatHangDauVao;
import vn.clinicmanagement.application.cls.record.LuuKetQuaXetNghiemHandler;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.add.AddChanDoanCommand;
import vn.clinicmanagement.application.examination.complete.CompleteKhamCommand;
import vn.clinicmanagement.application.inventory.get.GetTonKhoKhaDungQuery;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.DraftReceipt;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.ReceiptLine;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.Supplier;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository.Customer;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository.Line;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository.Ticket;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository.SoLuongThucTe;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocCommand;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDauVao;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocCommand;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.pharmacy.NhaThuocCompositionRoot;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem.XetNghiemRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.cls.sql", matches = "true")
class CanLamSangDenCapThuocSqlServerTest {
    private static final String NHAN = "QA-CLS-" + UUID.randomUUID().toString().substring(0, 8);
    private static final Clock DONG_HO = Clock.systemUTC();
    private static int coSoA, coSoBThanhVien, phongKhamA, xetNghiemA, phongKhamB, xetNghiemPhongA, phongB;
    private static int benhNhanThanhVien, khoThanhVien2, tuTrucThanhVien, thuocThanhVien, vatTuThanhVien, dichVuThanhVien, thuocLo, vatTuLo;
    private static final Map<String, Account> CAC_TAI_KHOAN = new HashMap<>();
    private PhienVongDoiDichVu vongDoiThanhVien;
    private KhamBenhCompositionRoot.Services khamBenhThanhVien;
    private CanLamSangCompositionRoot.Services cls;
    private XetNghiemRepository cacBenhPham;
    private VienPhiCompositionRoot.Services vienPhiThanhVien;
    private NhaThuocCompositionRoot.Services nhaThuocThanhVien;

    private record Account(int employee, int role, String code) {}
    private record Visit(int id, int invoice) {}

    @BeforeAll
    static void seedQa() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_cls_"), "Chỉ ghi vào database QA CLS riêng");
            c.setAutoCommit(false);
            coSoA = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'Cơ sở CLS QA A')");
            coSoBThanhVien = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'Cơ sở CLS QA B')");
            phongKhamA = department(c, coSoA, "Khám QA A");
            xetNghiemA = department(c, coSoA, "Xét nghiệm QA A");
            phongKhamB = department(c, coSoBThanhVien, "Khám QA B");
            xetNghiemPhongA = id(c, "INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng xét nghiệm QA A')", xetNghiemA);
            phongB = id(c, "INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng QA B')", phongKhamB);
            for (String ma : List.of("DOCTOR", "LAB_TECH", "CASHIER", "PHARMACIST", "ADMIN")) {
                int vaiTro = id(c, "SELECT id FROM VaiTro WHERE tenVaiTro=? AND isDeleted=0", ma);
                int nhanVien = id(c, "INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT inserted.id VALUES(?,N'Nhân viên',?,?)",
                        NHAN + ma, ma, NHAN + ma);
                CAC_TAI_KHOAN.put(ma, new Account(nhanVien, vaiTro, ma));
                write(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES(?,?)", nhanVien, vaiTro);
                for (int coSo : List.of(coSoA, coSoBThanhVien)) {
                    write(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES(?,?)", nhanVien, coSo);
                }
                for (int dept : List.of(phongKhamA, xetNghiemA, phongKhamB)) {
                    write(c, "INSERT NhanVienKhoa(maNhanVien,maKhoa) VALUES(?,?)", nhanVien, dept);
                }
            }
            int otherDoctor = id(c, "INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT inserted.id VALUES(?,N'QA',N'Bác sĩ khác',?)", NHAN + "OTHER", NHAN + "OTHER");
            int doctorRole = CAC_TAI_KHOAN.get("DOCTOR").role();
            CAC_TAI_KHOAN.put("DOCTOR_OTHER", new Account(otherDoctor, doctorRole, "DOCTOR"));
            write(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES(?,?)", otherDoctor, doctorRole);
            write(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES(?,?)", otherDoctor, coSoA);
            write(c, "INSERT NhanVienKhoa(maNhanVien,maKhoa) VALUES(?,?)", otherDoctor, xetNghiemA);
            benhNhanThanhVien = id(c, """
                    INSERT BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) OUTPUT inserted.id VALUES(?,N'Bệnh nhân',N'CLS QA','1990-01-01')
                    """, NHAN);
            dichVuThanhVien = id(c, """
                    INSERT DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu,donGia) OUTPUT inserted.id
                    VALUES(?,N'Xét nghiệm tổng hợp QA','XET_NGHIEM',80000)
                    """, NHAN + "-XN");
            khoThanhVien2 = id(c, "INSERT Kho(maCoSo,tenKho,loaiKho) OUTPUT inserted.id VALUES(?,N'Nhà thuốc QA','KHO_LE')", coSoA);
            tuTrucThanhVien = id(c, "INSERT Kho(maCoSo,tenKho,loaiKho) OUTPUT inserted.id VALUES(?,N'Tủ xét nghiệm QA','TU_TRUC_XET_NGHIEM')", coSoA);
            write(c, "INSERT TuTrucKhoKhoa(maCoSo,maKhoa,maKho) VALUES(?,?,?)", coSoA, xetNghiemA, tuTrucThanhVien);
            thuocThanhVien = item(c, "THUOC");
            vatTuThanhVien = item(c, "VAT_TU");
            thuocLo = lot(c, khoThanhVien2, thuocThanhVien, 10, 12000, 20000);
            vatTuLo = lot(c, tuTrucThanhVien, vatTuThanhVien, 10, 1000, 0);
            int dinhNghia = id(c, """
                    INSERT DichVuVatTuHaoPhi(maDichVu,maCoSo,maKhoa,maKho,stage,updatedBy)
                    OUTPUT inserted.id VALUES(?,?,?,?,'RESULT',?)
                    """, dichVuThanhVien, coSoA, xetNghiemA, tuTrucThanhVien, CAC_TAI_KHOAN.get("LAB_TECH").employee());
            write(c, """
                    INSERT DichVuVatTuHaoPhiDong(maCauHinh,maItem,soLuongDinhMuc,donVi) VALUES(?,?,2,N'Cái')
                    """, dinhNghia, vatTuThanhVien);
            // Approval is an explicit site decision, denied by the default permission matrix.
            write(c, "UPDATE MaTranPhanQuyen SET duocPhep=1 WHERE maVaiTro=? AND phanHe='CAN_LAM_SANG' AND hanhDong='DUYET_KET_QUA'",
                    CAC_TAI_KHOAN.get("LAB_TECH").role());
            c.commit();
        }
    }

    @BeforeEach
    void wireProductionHandlers() throws Exception {
        try (var c = SqlConnection.getConnection()) {
            write(c, "UPDATE LuotKham SET trangThai='HOAN_THANH' WHERE maCoSo IN(?,?) AND trangThai='DANG_KHAM'", coSoA, coSoBThanhVien);
        }
        var giaoDich = new JdbcGiaoDichQuanLy();
        var nguonKetNoi = new JdbcConnectionProvider(giaoDich);
        var jdbcKiemToan = new KiemToanWriteRepository(nguonKetNoi, SqlConnection::getConnection);
        var phienKiemToan = new IKiemToanWriteRepository() {
            @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
        };
        vongDoiThanhVien = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(), new PhienHetGioChinhSach(
                Duration.ofMinutes(15), Duration.ofHours(12)), DONG_HO, phienKiemToan, Runnable::run);
        khamBenhThanhVien = KhamBenhCompositionRoot.createProduction(vongDoiThanhVien);
        cls = CanLamSangCompositionRoot.createProduction(vongDoiThanhVien);
        cacBenhPham = XetNghiemDuLieuNguon.create(true, vongDoiThanhVien);
        vienPhiThanhVien = VienPhiCompositionRoot.create(new HoaDonRepository(nguonKetNoi),
                new LuotKhamRepository(nguonKetNoi), jdbcKiemToan, giaoDich);
        nhaThuocThanhVien = NhaThuocCompositionRoot.createProduction();
    }

    @AfterEach
    void closeSession() {
        vongDoiThanhVien.clear();
    }

    @Test
    void adminReadsStockAndSavesDispositionAcrossDepartmentsWithinTheFacility() throws Exception {
        var admin = signIn("ADMIN", coSoA, phongKhamA);
        var stock = nhaThuocThanhVien.checkStock().handle(
                new GetTonKhoKhaDungQuery(khoThanhVien2, thuocThanhVien, admin)).valueOrThrow();
        assertEquals(khoThanhVien2, stock.idKho());
        assertTrue(stock.cacLo().stream().anyMatch(lo -> lo.idTonKho() == thuocLo));

        var followUp = LocalDate.now().plusDays(5);
        int doctor = admin.idNhanVien();
        var otherDepartment = visit(coSoA, xetNghiemA, xetNghiemPhongA, doctor);
        var diagnosis = new AddChanDoanCommand(otherDepartment.id(), doctor, "Chẩn đoán QA", true, admin);
        var complete = new CompleteKhamCommand(otherDepartment.id(), doctor, KetQuaDieuTri.DO_GIAM,
                HuongXuTri.CHO_VE_TOA, "Lời dặn QA", followUp, null, HinhThucDieuTri.NGOAI_TRU,
                null, null, admin);

        assertNull(KhamBenhCompositionRoot.completeDispositionWithAutoStart(khamBenhThanhVien,
                diagnosis, List.of(), null, complete, null, true));
        var otherFacility = visit(coSoBThanhVien, phongKhamB, phongB, doctor);
        assertTrue(khamBenhThanhVien.addDiagnosis().handle(new AddChanDoanCommand(
                otherFacility.id(), doctor, "Chẩn đoán QA", true, admin)).isFailure());
        try (var c = SqlConnection.getConnection()) {
            assertEquals("HOAN_THANH", text(c, "SELECT trangThai FROM LuotKham WHERE id=?", otherDepartment.id()));
            assertEquals("Lời dặn QA", text(c, "SELECT loiDanBacSi FROM LuotKham WHERE id=?", otherDepartment.id()));
            assertEquals(followUp.toString(), text(c, "SELECT ngayHenTaiKham FROM LuotKham WHERE id=?", otherDepartment.id()));
            assertEquals("DANG_KHAM", text(c, "SELECT trangThai FROM LuotKham WHERE id=?", otherFacility.id()));
        }
    }

    @Test
    void adminCanAddAProductReceiveStockAndIssueRetailWithoutOverselling() throws Exception {
        var admin = signIn("ADMIN", coSoA, phongKhamA);
        int warehouse;
        try (var c = SqlConnection.getConnection()) {
            warehouse = id(c, "INSERT Kho(maCoSo,tenKho,loaiKho) OUTPUT inserted.id VALUES(?,N'Kho tổng QA','KHO_TONG')", coSoA);
        }
        String sku = NHAN + "-RETAIL";
        var item = nhaThuocThanhVien.saveDrug().handle(Map.of("maThuoc", sku, "tenThuoc", "Thuốc nhập xuất QA",
                "donViTinh", "Viên", "giaMua", "5000", "giaBan", "8000"), admin).valueOrThrow();
        var receipts = nhaThuocThanhVien.supplierReceipt();
        var supplier = receipts.saveNhaCungCap(new Supplier(0, "NCC " + sku, "", "", "", ""), admin).valueOrThrow();
        var today = LocalDate.now();
        var receiptLine = new ReceiptLine(item.idMatHang(), sku, "Thuốc nhập xuất QA", "Viên", "QA-LOT",
                today.plusYears(1), BigDecimal.TEN, BigDecimal.valueOf(5000), BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.valueOf(8000));
        receipts.savePhieuNhapNhaCungCap(new DraftReceipt(NHAN + "-PN", warehouse, supplier.id(), today,
                today, "QA-HĐ", "", "", List.of(receiptLine), true), admin).valueOrThrow();

        var retail = nhaThuocThanhVien.retail();
        var lot = retail.getDanhSachLoTon(warehouse, admin).stream()
                .filter(row -> row.idMatHang() == item.idMatHang()).findFirst().orElseThrow();
        money(10, lot.soLuongTon());
        var customer = new Customer("", "Khách QA", "", "", "", "", "", "", "");
        var issue = new Line(lot, BigDecimal.valueOf(3), BigDecimal.ZERO, BigDecimal.ZERO, "", "");
        var ticket = new Ticket(UUID.randomUUID(), warehouse, today, customer, List.of(issue));
        retail.savePhieuXuatLe(ticket, admin).valueOrThrow();
        var tooMany = new Line(lot, BigDecimal.valueOf(8), BigDecimal.ZERO, BigDecimal.ZERO, "", "");
        assertEquals("STOCK_CHANGED", retail.savePhieuXuatLe(new Ticket(UUID.randomUUID(), warehouse, today,
                customer, List.of(tooMany)), admin).getErrorCode().orElseThrow());
        try (var c = SqlConnection.getConnection()) {
            money(7, amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", lot.id()));
            assertEquals(2, id(c, "SELECT COUNT(*) FROM InventoryTransaction WHERE maTonKho=?", lot.id()));
        }
    }

    @Test
    void rejectsOrderWritesOutsideCurrentFacilityOrDepartment() throws Exception {
        var tuA = signIn("DOCTOR", coSoA, phongKhamA);
        Visit khacKhoa = visit(coSoA, xetNghiemA, xetNghiemPhongA);
        Visit khacCoSo = visit(coSoBThanhVien, phongKhamB, phongB);
        Visit cungKhoa = visit(coSoA, phongKhamA, null);

        assertAll(
                () -> assertDenied(order(khacKhoa, xetNghiemPhongA, tuA)),
                () -> assertDenied(order(khacCoSo, phongB, tuA)),
                () -> assertDenied(order(cungKhoa, phongB, tuA)));
        try (var c = SqlConnection.getConnection()) {
            assertEquals(0, id(c, "SELECT COUNT(*) FROM ChiDinhDichVu WHERE maLuotKham IN (?,?,?)",
                    khacKhoa.id(), khacCoSo.id(), cungKhoa.id()));
            money(50000, amount(c, "SELECT tongTien FROM HoaDon WHERE id=?", khacKhoa.invoice()));
        }
    }

    @Test
    void rejectsDraftResultWritesOutsidePerformingDepartmentOrFacility() throws Exception {
        Visit luotKham = visit(coSoA, phongKhamA, null);
        int thuTu = order(luotKham, xetNghiemPhongA, signIn("DOCTOR", coSoA, phongKhamA)).valueOrThrow().idChiDinh();
        var xetNghiem = signIn("LAB_TECH", coSoA, xetNghiemA);
        assertTrue(cacBenhPham.markDaLayMau(luotKham.id(), barcode(thuTu), thuTu, xetNghiem));
        assertTrue(cacBenhPham.markDangXetNghiem(luotKham.id(), barcode(thuTu), thuTu, xetNghiem));
        var saiKhoa = signIn("LAB_TECH", coSoA, phongKhamA);
        var deniedDept = cls.recordResult().handle(draft(thuTu, saiKhoa));
        var saiCoSo = signIn("LAB_TECH", coSoBThanhVien, phongKhamB);
        var tuChoiCoSo = cls.recordResult().handle(draft(thuTu, saiCoSo));
        assertAll(() -> assertDenied(deniedDept), () -> assertDenied(tuChoiCoSo),
                () -> assertDenied(cls.recordResult().handle(draft(thuTu, xetNghiem))));
        var thuNgan = signIn("CASHIER", coSoA, xetNghiemA);
        assertDenied(cls.recordResult().handle(draft(thuTu, thuNgan)));
        try (var c = SqlConnection.getConnection()) {
            assertEquals(0, id(c, "SELECT COUNT(*) FROM ChiTietKetQuaXetNghiem WHERE maChiDinhDichVu=?", thuTu));
        }
    }

    @Test
    void rejectsReleaseBeforeApproval() throws Exception {
        Visit luotKham = visit(coSoA, phongKhamA, null);
        int thuTu = order(luotKham, xetNghiemPhongA, signIn("DOCTOR", coSoA, phongKhamA)).valueOrThrow().idChiDinh();
        var xetNghiem = signIn("LAB_TECH", coSoA, xetNghiemA);
        assertFalse(cacBenhPham.releaseKetQuaDaDuyet(luotKham.id(), barcode(thuTu), thuTu, xetNghiem));
        assertEquals("DA_CHI_DINH", status(thuTu));
    }

    @Test
    void specimenBarcodeGroupWritesOnlyLinesBelongingToThePerformingDepartment() throws Exception {
        Visit luotKham = visit(coSoA, phongKhamA, null);
        var bacSi = signIn("DOCTOR", coSoA, phongKhamA);
        int dauTien = order(luotKham, xetNghiemPhongA, bacSi).valueOrThrow().idChiDinh();
        int thuHai = order(luotKham, xetNghiemPhongA, bacSi).valueOrThrow().idChiDinh();
        int khacKhoa2 = order(luotKham, null, bacSi).valueOrThrow().idChiDinh();
        String barcode = barcode(dauTien);
        assertEquals(barcode, barcode(thuHai));
        assertEquals(barcode, barcode(khacKhoa2));

        var cungCoSoSaiKhoa = signIn("LAB_TECH", coSoA, phongKhamA);
        assertFalse(cacBenhPham.markDaLayMau(luotKham.id(), barcode, dauTien, cungCoSoSaiKhoa));
        var khacCoSo = signIn("LAB_TECH", coSoBThanhVien, phongKhamB);
        assertFalse(cacBenhPham.markDaLayMau(luotKham.id(), barcode, dauTien, khacCoSo));
        var xetNghiem = signIn("LAB_TECH", coSoA, xetNghiemA);
        assertFalse(cacBenhPham.markDaLayMau(luotKham.id(), "QA-khong-khop", dauTien, xetNghiem));
        assertTrue(cacBenhPham.markDaLayMau(luotKham.id(), barcode, dauTien, xetNghiem));
        assertFalse(cacBenhPham.markDaLayMau(luotKham.id(), barcode, dauTien, xetNghiem));
        assertEquals("DA_LAY_MAU", status(dauTien));
        assertEquals("DA_LAY_MAU", status(thuHai));
        assertEquals("DA_CHI_DINH", status(khacKhoa2));
        assertTrue(cacBenhPham.markDangXetNghiem(luotKham.id(), barcode, dauTien, xetNghiem));
        assertEquals("DANG_THUC_HIEN", status(thuHai));
        assertEquals("DA_CHI_DINH", status(khacKhoa2));
        var cacChiDinh = cacBenhPham.getMauDaThuChoXetNghiem(xetNghiem, LocalDate.now().minusDays(2), LocalDate.now().plusDays(2), 0);
        var nhom = cacChiDinh.stream().filter(row -> row.idLuotKham() == luotKham.id()).findFirst().orElseThrow();
        assertEquals(List.of(dauTien, thuHai), nhom.xetNghiem().stream().map(row -> row.idChiDinh()).sorted().toList());
    }

    @Test
    void verifiesCancellationAgainstTheRequestingDepartment() throws Exception {
        Visit luotKham = visit(coSoA, phongKhamA, null);
        var daPhanCong = signIn("DOCTOR", coSoA, phongKhamA);
        int maChiDinh = order(luotKham, xetNghiemPhongA, daPhanCong).valueOrThrow().idChiDinh();
        var khongHopLe = signIn("DOCTOR_OTHER", coSoA, xetNghiemA);
        var yeuCau = new vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand(
                maChiDinh, "Hủy QA", khongHopLe, actor(khongHopLe));
        assertDenied(khamBenhThanhVien.cancelServiceOrder().handle(yeuCau));
        assertEquals("DA_CHI_DINH", status(maChiDinh));
        var bacSi = signIn("DOCTOR", coSoA, phongKhamA);
        khamBenhThanhVien.cancelServiceOrder().handle(new vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand(
                maChiDinh, "Hủy QA", bacSi, actor(bacSi))).valueOrThrow();
        assertEquals("DA_HUY", status(maChiDinh));
        try (var c = SqlConnection.getConnection()) {
            money(50000, amount(c, "SELECT tongTien FROM HoaDon WHERE id=?", luotKham.invoice()));
        }
    }

    @Test
    void reportsPendingConsumptionWithoutDecrementWhenCabinetStockIsInsufficient() throws Exception {
        Visit luotKham = visit(coSoA, phongKhamA, null);
        int maChiDinh = order(luotKham, xetNghiemPhongA, signIn("DOCTOR", coSoA, phongKhamA)).valueOrThrow().idChiDinh();
        var xetNghiem = signIn("LAB_TECH", coSoA, xetNghiemA);
        String barcode = barcode(maChiDinh);
        assertTrue(cacBenhPham.markDaLayMau(luotKham.id(), barcode, maChiDinh, xetNghiem));
        assertTrue(cacBenhPham.markDangXetNghiem(luotKham.id(), barcode, maChiDinh, xetNghiem));
        try (var c = SqlConnection.getConnection()) {
            var truoc = amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", vatTuLo);
            var thucTe = List.of(new SoLuongThucTe(vatTuThanhVien, tuTrucThanhVien, BigDecimal.valueOf(99)));
            var approved = LuuKetQuaXetNghiemHandler.saveBatch(cls.recordResult(),
                    Map.of(maChiDinh, List.of(resultLine())), Map.of(), "Kết luận QA", xetNghiem, true,
                    Map.of(maChiDinh, thucTe), new HashMap<>());
            assertEquals(1, approved.soBanDaLuu(), () -> approved.thongBao().toString());
            assertTrue(approved.thongBao().stream().anyMatch(note -> note.contains("chờ bổ sung tồn")));
            assertEquals("PENDING", text(c, "SELECT trangThai FROM TuTrucTieuHao WHERE maChiDinhDichVu=?", maChiDinh));
            assertEquals(truoc, amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", vatTuLo));
            assertEquals(0, id(c, """
                    SELECT COUNT(*) FROM InventoryTransaction x JOIN TuTrucTieuHao t
                    ON x.maChungTu=CONCAT('TH-',t.id) WHERE t.maChiDinhDichVu=?
                    """, maChiDinh));
            assertEquals("DA_DUYET_KET_QUA", status(maChiDinh));
        }
    }

    @Test
    void linksSamplingResultConsumptionPaymentAndDispensingOnOneVisit() throws Exception {
        Visit luotKham = visit(coSoA, phongKhamA, null);
        var dr = signIn("DOCTOR", coSoA, phongKhamA);
        var daLuu = LuuChiDinhDichVuHandler.save(khamBenhThanhVien.orderService(), khamBenhThanhVien.getServicesByVisit(),
                ignored -> dichVuThanhVien, luotKham.id(), dr.idNhanVien(), dr, "Chỉ định QA", xetNghiemPhongA,
                List.of(new LuuChiDinhDichVuHandler.DongChiDinh(dichVuThanhVien, NHAN + "-XN", "Xét nghiệm tổng hợp QA",
                        "XET_NGHIEM", 1, BigDecimal.valueOf(80000)))).valueOrThrow();
        int thuTu = daLuu.cacChiDinhDaLuu().get(0).idChiDinh();
        assertEquals(xetNghiemPhongA, daLuu.cacChiDinhDaLuu().get(0).idPhong());
        assertEquals("DA_CHI_DINH", status(thuTu));

        var xetNghiem = signIn("LAB_TECH", coSoA, xetNghiemA);
        String barcode = barcode(thuTu);
        assertTrue(cacBenhPham.markDaLayMau(luotKham.id(), barcode, thuTu, xetNghiem));
        assertEquals("DA_LAY_MAU", status(thuTu));
        assertTrue(cacBenhPham.markDangXetNghiem(luotKham.id(), barcode, thuTu, xetNghiem));
        assertEquals("DANG_THUC_HIEN", status(thuTu));
        var cacPhanTu = Map.of(thuTu, List.of(resultLine()));
        var thaoTacCacKhoa = new HashMap<Integer, UUID>();
        var banNhap = LuuKetQuaXetNghiemHandler.saveBatch(cls.recordResult(), cacPhanTu, Map.of(), "",
                xetNghiem, false, Map.of(), thaoTacCacKhoa);
        assertEquals(1, banNhap.soBanDaLuu(), () -> banNhap.thongBao().toString());
        var approved = LuuKetQuaXetNghiemHandler.saveBatch(cls.recordResult(), cacPhanTu, Map.of(), "Kết luận QA",
                xetNghiem, true, Map.of(thuTu, List.of(new SoLuongThucTe(vatTuThanhVien, tuTrucThanhVien, BigDecimal.valueOf(2)))), thaoTacCacKhoa);
        assertEquals(1, approved.soBanDaLuu(), () -> approved.thongBao().toString());
        assertEquals("DA_DUYET_KET_QUA", status(thuTu));
        try (var c = SqlConnection.getConnection()) {
            assertEquals("CHO_CLS", text(c, "SELECT trangThai FROM LuotKham WHERE id=?", luotKham.id()));
            assertEquals(0, id(c, "SELECT COUNT(*) FROM ChiDinhDichVu WHERE id=? AND thoiGianTraKetQua IS NOT NULL", thuTu));
        }
        assertTrue(cacBenhPham.releaseKetQuaDaDuyet(luotKham.id(), barcode, thuTu, xetNghiem));
        assertFalse(cacBenhPham.releaseKetQuaDaDuyet(luotKham.id(), barcode, thuTu, xetNghiem));
        assertTrue(cacBenhPham.reopenVeDangXetNghiem(luotKham.id(), barcode, thuTu, xetNghiem));
        assertEquals("DANG_THUC_HIEN", status(thuTu));
        var reapproved = LuuKetQuaXetNghiemHandler.saveBatch(cls.recordResult(), cacPhanTu, Map.of(), "Kết luận QA đã chỉnh",
                xetNghiem, true, Map.of(thuTu, List.of(new SoLuongThucTe(vatTuThanhVien, tuTrucThanhVien, BigDecimal.valueOf(2)))),
                new HashMap<>());
        assertEquals(1, reapproved.soBanDaLuu(), () -> reapproved.thongBao().toString());
        assertTrue(cacBenhPham.releaseKetQuaDaDuyet(luotKham.id(), barcode, thuTu, xetNghiem));
        assertEquals("DA_CO_KET_QUA", status(thuTu));
        try (var c = SqlConnection.getConnection()) {
            assertEquals("DANG_KHAM", text(c, "SELECT trangThai FROM LuotKham WHERE id=?", luotKham.id()));
            assertEquals("POSTED", text(c, "SELECT trangThai FROM TuTrucTieuHao WHERE maChiDinhDichVu=?", thuTu));
            assertEquals(1, id(c, "SELECT COUNT(*) FROM ChiTietKetQuaXetNghiem WHERE maChiDinhDichVu=? AND isDeleted=0", thuTu));
            money(8, amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", vatTuLo));
            money(-2, amount(c, "SELECT soLuongThayDoi FROM InventoryTransaction WHERE maTonKho=? AND loaiGiaoDich='TU_TRUC_TIEU_HAO'", vatTuLo));
        }

        dr = signIn("DOCTOR", coSoA, phongKhamA);
        var rx = khamBenhThanhVien.prescribeMedication().handle(new PrescribeThuocCommand(luotKham.id(), dr.idNhanVien(),
                coSoA, khoThanhVien2, "", "", false, List.of(new DonThuocMatHangDauVao(thuocThanhVien, BigDecimal.valueOf(2),
                        BigDecimal.valueOf(20000), "1 viên", "Uống", "Mỗi ngày", 2,
                        BigDecimal.ONE, null, null, null, "")), dr)).valueOrThrow();
        nhaThuocThanhVien.approvePrescription().handle(new ApproveDonThuocCommand(rx.idDonThuoc(), dr.idNhanVien(), dr)).valueOrThrow();

        var ph = signIn("PHARMACIST", coSoA, phongKhamA);
        var capPhat = new DispenseDonThuocCommand(rx.idDonThuoc(), ph.idNhanVien(), khoThanhVien2, ph);
        assertTrue(nhaThuocThanhVien.dispensePrescription().handle(capPhat).isFailure());
        var thuNgan = signIn("CASHIER", coSoA, phongKhamA);
        var motPhan = new RecordThanhToanCommand(luotKham.invoice(), BigDecimal.valueOf(70000), PhuongThucThanhToan.TIEN_MAT,
                null, "Thu một phần QA", thuNgan, actor(thuNgan));
        vienPhiThanhVien.recordPayment().handle(motPhan).valueOrThrow();
        vienPhiThanhVien.recordPayment().handle(motPhan).valueOrThrow();
        ph = signIn("PHARMACIST", coSoA, phongKhamA);
        assertTrue(nhaThuocThanhVien.dispensePrescription().handle(new DispenseDonThuocCommand(
                rx.idDonThuoc(), ph.idNhanVien(), khoThanhVien2, ph)).isFailure());
        thuNgan = signIn("CASHIER", coSoA, phongKhamA);
        vienPhiThanhVien.recordPayment().handle(new RecordThanhToanCommand(luotKham.invoice(), BigDecimal.valueOf(100000),
                PhuongThucThanhToan.TIEN_MAT, null, "Thu đủ QA", thuNgan, actor(thuNgan))).valueOrThrow();
        var refundAdmin = signIn("ADMIN", coSoA, phongKhamA);
        var noVuotMucHoanTra = vienPhiThanhVien.recordRefund().handle(new RecordHoanTraCommand(
                luotKham.invoice(), BigDecimal.valueOf(20000), PhuongThucThanhToan.TIEN_MAT,
                "Thử hoàn khi không có tiền dư QA", refundAdmin, actor(refundAdmin)));
        assertEquals("NO_REFUND_DUE", noVuotMucHoanTra.getError().orElseThrow().ma());
        ph = signIn("PHARMACIST", coSoA, phongKhamA);
        capPhat = new DispenseDonThuocCommand(rx.idDonThuoc(), ph.idNhanVien(), khoThanhVien2, ph);
        nhaThuocThanhVien.dispensePrescription().handle(capPhat).valueOrThrow();
        assertTrue(nhaThuocThanhVien.dispensePrescription().handle(capPhat).isFailure());
        try (var c = SqlConnection.getConnection()) {
            money(170000, amount(c, "SELECT tongTien FROM HoaDon WHERE id=?", luotKham.invoice()));
            money(170000, amount(c, "SELECT SUM(soTien) FROM PhieuThu WHERE maHoaDon=? AND isDeleted=0", luotKham.invoice()));
            assertEquals(0, id(c, "SELECT COUNT(*) FROM PhieuHoanTra WHERE maHoaDon=? AND isDeleted=0", luotKham.invoice()));
            money(170000, amount(c, "SELECT daThanhToan FROM HoaDon WHERE id=?", luotKham.invoice()));
            assertEquals(2, id(c, "SELECT COUNT(*) FROM PhieuThu WHERE maHoaDon=? AND isDeleted=0", luotKham.invoice()));
            assertEquals(1, id(c, "SELECT COUNT(*) FROM PhieuXuatKho WHERE maDonThuoc=? AND isDeleted=0", rx.idDonThuoc()));
            money(8, amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", thuocLo));
        }
    }

    private PhanQuyenNguCanh signIn(String role, int facility, int dept) {
        Account taiKhoan = CAC_TAI_KHOAN.get(role);
        vongDoiThanhVien.startSession(new DaHoanTatDangNhapPhien(taiKhoan.employee(), NHAN + role, "QA " + role,
                new DaXacThucNguoiDung.RoleChoice(taiKhoan.role(), taiKhoan.code(), taiKhoan.code()),
                new DaXacThucNguoiDung.WorkScopeChoice(facility, "Cơ sở QA", dept, "Khoa QA"),
                UUID.randomUUID(), DONG_HO.instant()));
        return vongDoiThanhVien.currentAuthorizationContext().orElseThrow();
    }

    private static KiemToanTacNhanNguCanh actor(PhanQuyenNguCanh ctx) {
        return new KiemToanTacNhanNguCanh(ctx.idNhanVien(), ctx.idVaiTro(), ctx.maVaiTro(), ctx.idCoSo(),
                ctx.idKhoa(), "QA", UUID.randomUUID());
    }

    private KetQua<vn.clinicmanagement.application.cls.request.YeuCauDichVuBienNhan> order(
            Visit visit, Integer room, PhanQuyenNguCanh ctx) {
        return khamBenhThanhVien.orderService().handle(new YeuCauDichVuCommand(visit.id(), dichVuThanhVien,
                BigDecimal.ONE, room, "Chỉ định QA", ctx, actor(ctx)));
    }

    private static RecordDichVuKetQuaCommand draft(int order, PhanQuyenNguCanh ctx) {
        return new RecordDichVuKetQuaCommand(order, "", "Kết quả QA", "", List.of(resultLine()),
                ctx, actor(ctx), List.of(), UUID.randomUUID(), false);
    }

    private static XetNghiemKetQuaMatHangDauVao resultLine() {
        return new XetNghiemKetQuaMatHangDauVao("Chỉ số QA", "5.2", "mmol/L", "4–6", "Trong khoảng");
    }

    private static void assertDenied(KetQua<?> result) {
        assertTrue(result.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", result.getError().orElseThrow().ma());
    }

    private static Visit visit(int facility, int dept, Integer room) throws SQLException {
        return visit(facility, dept, room, CAC_TAI_KHOAN.get("DOCTOR").employee());
    }

    private static Visit visit(int facility, int dept, Integer room, int doctor) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            int luotKham2 = id(c, """
                    INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,maPhongKham,trangThai,thoiGianBatDauKham)
                    OUTPUT inserted.id VALUES(?,?,?,?,?,'DANG_KHAM',SYSDATETIME())
                    """, benhNhanThanhVien, doctor, facility, dept, room);
            int hoaDon = id(c, """
                    INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo,tongTien,soTienBenhNhanChiTra)
                    OUTPUT inserted.id VALUES(?,?,?,?,50000,50000)
                    """, NHAN + "-" + luotKham2, luotKham2, benhNhanThanhVien, facility);
            write(c, """
                    INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia)
                    VALUES(?,'KHAM',?,N'Công khám QA',1,50000)
                    """, hoaDon, luotKham2);
            return new Visit(luotKham2, hoaDon);
        }
    }

    private static int department(Connection c, int facility, String name) throws SQLException {
        return id(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,?)", facility, name);
    }

    private static int item(Connection c, String type) throws SQLException {
        return id(c, "INSERT Item(maItem,tenItem,loaiItem,donViCoBan) OUTPUT inserted.id VALUES(?,?,?,N'Cái')",
                NHAN + type, "Mặt hàng " + type + " QA", type);
    }

    private static int lot(Connection c, int warehouse, int itemId, int qty, int price, int sellPrice) throws SQLException {
        return id(c, """
                INSERT TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan)
                OUTPUT inserted.id VALUES(?,?,?,?,?,?,?)
                """, warehouse, itemId, NHAN, LocalDate.now().plusYears(1), qty, price, sellPrice);
    }

    private static String status(int order) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            return text(c, "SELECT trangThai FROM ChiDinhDichVu WHERE id=?", order);
        }
    }

    private static String barcode(int order) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            String barcode = text(c, "SELECT soBarcode FROM ChiDinhDichVu WHERE id=?", order);
            assertNotNull(barcode);
            assertFalse(barcode.isBlank());
            return barcode;
        }
    }

    private static void money(int expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, BigDecimal.valueOf(expected).compareTo(actual), () -> "Số thực tế " + actual);
    }

    private static int id(Connection c, String sql, Object... args) throws SQLException {
        return amount(c, sql, args).intValueExact();
    }

    private static BigDecimal amount(Connection c, String sql, Object... args) throws SQLException {
        try (var lenhTruyVan = query(c, sql, args); var ketQua = lenhTruyVan.executeQuery()) {
            assertTrue(ketQua.next());
            return ketQua.getBigDecimal(1);
        }
    }

    private static String text(Connection c, String sql, Object... args) throws SQLException {
        try (var lenhTruyVan = query(c, sql, args); var ketQua = lenhTruyVan.executeQuery()) {
            assertTrue(ketQua.next());
            return ketQua.getString(1);
        }
    }

    private static void write(Connection c, String sql, Object... args) throws SQLException {
        try (var lenhTruyVan = query(c, sql, args)) {
            assertEquals(1, lenhTruyVan.executeUpdate());
        }
    }

    private static PreparedStatement query(Connection c, String sql, Object... args) throws SQLException {
        var lenhTruyVan = c.prepareStatement(sql);
        try {
            for (int i = 0; i < args.length; i++) lenhTruyVan.setObject(i + 1, args[i]);
            return lenhTruyVan;
        } catch (SQLException error) {
            lenhTruyVan.close();
            throw error;
        }
    }
}
