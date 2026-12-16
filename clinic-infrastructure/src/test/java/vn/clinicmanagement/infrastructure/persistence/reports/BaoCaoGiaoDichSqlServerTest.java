package vn.clinicmanagement.infrastructure.persistence.reports;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.inventory.NhaThuocBaoCaoReadPort.LoaiBaoCao;
import vn.clinicmanagement.application.inventory.NhaThuocBaoCaoReadPort.XuatNhapTonOptions;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Phieu;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.TruyVan;
import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoQuery;
import vn.clinicmanagement.application.reports.get.GetKhoBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetKhoBaoCaoQuery;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.billing.PhieuInVienPhiRepository;
import vn.clinicmanagement.infrastructure.persistence.billing.QuanLyDoanhThuRepository;
import vn.clinicmanagement.infrastructure.persistence.inventory.NhaThuocBaoCaoRepository;

import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.reports.sql", matches = "true")
final class BaoCaoGiaoDichSqlServerTest {
    private static final String TAG = "RQA-" + UUID.randomUUID().toString().substring(0, 8);
    private static final LocalDate DAY = LocalDate.of(2026, 11, 9);
    private static final LocalDateTime FROM = DAY.atStartOfDay();
    private static final LocalDateTime END = DAY.plusDays(1).atStartOfDay();
    private static final ThongKeBaoCaoRepository STATS = new ThongKeBaoCaoRepository();
    private static int facility, otherFacility, department, otherDepartment, doctor, patient;
    private static int visit, corruptVisit, invoice, wrongInvoice, warehouse, otherWarehouse, item, lot, room;
    private static int prescription, activeOrder, cancelledOrder, appointment;

    @BeforeAll
    static void fixture() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_reports_"), "Cần database QA dành riêng cho báo cáo.");
            c.setAutoCommit(false);
            facility = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES (?)", TAG + " A");
            otherFacility = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES (?)", TAG + " B");
            department = id(c, "INSERT Khoa(tenKhoa,maCoSo) OUTPUT inserted.id VALUES (?,?)", TAG + " K1", facility);
            otherDepartment = id(c, "INSERT Khoa(tenKhoa,maCoSo) OUTPUT inserted.id VALUES (?,?)", TAG + " K2", facility);
            int departmentB = id(c, "INSERT Khoa(tenKhoa,maCoSo) OUTPUT inserted.id VALUES (?,?)", TAG + " KB", otherFacility);
            room = id(c, "INSERT PhongKham(tenPhong,maKhoa) OUTPUT inserted.id VALUES (?,?)", TAG + " P1", department);
            doctor = id(c, "INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT inserted.id VALUES (?,N'QA',N'Bác sĩ',?)", TAG, TAG);
            patient = patient(c, TAG);
            int wrongPatient = patient(c, TAG + "-XX");
            visit = visit(c, facility, department, DAY, room);
            int sameFacility = visit(c, facility, otherDepartment, DAY, null);
            int visitB = visit(c, otherFacility, departmentB, DAY, null);
            int earlier = visit(c, facility, department, DAY.minusDays(1), room);
            int corrupt = visit(c, facility, department, DAY, room);
            corruptVisit = corrupt;
            int cancelled = visit(c, facility, department, DAY, room);
            write(c, "UPDATE LuotKham SET trangThai='DA_HUY' WHERE id=?", cancelled);
            write(c, "UPDATE LuotKham SET tomTatBenhAn=? WHERE id=?", TAG + " Tóm tắt BA", visit);
            write(c, "INSERT BaoHiem(maBenhNhan,soBaoHiem,loaiBaoHiem,ngayBatDau,ngayHetHan) VALUES (?,?,'BHYT',?,?)",
                    patient, TAG + "-EXP", DAY.minusYears(2), DAY.minusDays(1));
            write(c, "INSERT BaoHiem(maBenhNhan,soBaoHiem,loaiBaoHiem,ngayBatDau,ngayHetHan) VALUES (?,?,'BHYT',?,?)",
                    patient, TAG + "-BHYT", DAY.minusMonths(1), DAY.plusMonths(6));
            invoice = invoice(c, visit, patient, TAG, 130000, "THANH_TOAN_MOT_PHAN");
            write(c, "UPDATE HoaDon SET soTienBaoHiemChiTra=32000,soTienBenhNhanChiTra=93000,soTienGiamGia=5000,daThanhToan=60000 WHERE id=?", invoice);
            wrongInvoice = invoice(c, corrupt, wrongPatient, TAG + " BAD", 900000, "CHO_THANH_TOAN");
            invoice(c, sameFacility, patient, TAG + " K2", 500000, "CHO_THANH_TOAN");
            invoice(c, cancelled, patient, TAG + " HUY", 700000, "DA_HUY");
            for (int i = 0; i < 2; i++) {
                write(c, "INSERT PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu) VALUES (?,?,?,?,?)",
                        invoice, i == 0 ? 20000 : 40000, FROM.plusHours(11), i == 0 ? "TIEN_MAT" : "CHUYEN_KHOAN", doctor);
            }
            write(c, "INSERT PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu,isDeleted) VALUES (?,88888,?,'TIEN_MAT',?,1)",
                    invoice, FROM, doctor);
            write(c, "INSERT PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu) VALUES (?,77777,?,'TIEN_MAT',?)",
                    wrongInvoice, FROM.plusHours(11), doctor);
            line(c, invoice, "KHAM_BENH", TAG + " Khám", 40000, 32000, 8000, 0);
            line(c, invoice, "DON_THUOC", TAG + " Thuốc", 90000, 0, 85000, 5000);
            line(c, wrongInvoice, "KHAM_BENH", TAG + " Sai", 900000, 0, 900000, 0);

            int icd = id(c, "INSERT ICD(maICD,tenBenh) OUTPUT inserted.id VALUES (?,?)", TAG, "ICD tổng hợp");
            for (int id : List.of(visit, sameFacility, visitB, earlier, cancelled)) {
                write(c, "INSERT ChanDoan(maLuotKham,maICD,chanDoanText) VALUES (?,?,N'Chẩn đoán QA')", id, icd);
            }
            warehouse = id(c, "INSERT Kho(tenKho,maCoSo,loaiKho) OUTPUT inserted.id VALUES (?,?,'KHO_LE')", TAG + " kho", facility);
            otherWarehouse = id(c, "INSERT Kho(tenKho,maCoSo,loaiKho) OUTPUT inserted.id VALUES (?,?,'KHO_LE')", TAG + " kho B", otherFacility);
            item = id(c, "INSERT Item(maItem,tenItem,loaiItem,donViCoBan) OUTPUT inserted.id VALUES (?,?,'THUOC',N'Viên')", TAG, TAG + " thuốc");
            lot = stock(c, warehouse, TAG + "-1", 8, 1000);
            stock(c, warehouse, TAG + "-2", 5, 2000);
            stock(c, otherWarehouse, TAG + "-B", 1000, 2000);
            int supplier = id(c, "INSERT NhaCungCap(tenNhaCungCap) OUTPUT inserted.id VALUES (?)", TAG);
            int receipt = id(c, """
                    INSERT PhieuNhapKho(soPhieuNhap,maKho,maNhaCungCap,ngayNhap,tongTien,trangThai,createdBy)
                    OUTPUT inserted.id VALUES (?,?,?,?,10000,'DA_NHAP',?)
                    """, TAG + "-PN", warehouse, supplier, FROM.plusHours(8), doctor);
            int draft = id(c, """
                    INSERT PhieuNhapKho(soPhieuNhap,maKho,maNhaCungCap,ngayNhap,tongTien,trangThai,createdBy)
                    OUTPUT inserted.id VALUES (?,?,?,?,99000,'TAM',?)
                    """, TAG + "-TAM", warehouse, supplier, FROM.plusHours(8), doctor);
            for (int id : List.of(receipt, draft)) {
                write(c, "INSERT ChiTietNhapKho(maPhieuNhap,maItem,soLo,hanSuDung,soLuong,giaNhap,giaBan) VALUES (?,?,?,?,?,1000,1500)",
                        id, item, TAG + "-1", DAY.plusYears(1), id == receipt ? 10 : 99);
            }
            int issue = id(c, """
                    INSERT PhieuXuatKho(soPhieuXuat,maKhoXuat,ngayXuat,loaiXuat,trangThaiNoiBo,tongTien,createdBy)
                    OUTPUT inserted.id VALUES (?,?,?,'XUAT_LE','DA_XUAT',3000,?)
                    """, TAG + "-PX", warehouse, FROM.plusHours(15), doctor);
            write(c, "INSERT ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia) VALUES (?,?,?,2,1500)", issue, item, lot);
            int cancelledIssue = id(c, """
                    INSERT PhieuXuatKho(soPhieuXuat,maKhoXuat,ngayXuat,loaiXuat,trangThaiNoiBo,tongTien,createdBy)
                    OUTPUT inserted.id VALUES (?,?,?,'XUAT_LE','DA_HUY',77000,?)
                    """, TAG + "-PX-HUY", warehouse, FROM.plusHours(16), doctor);
            write(c, "INSERT ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia) VALUES (?,?,?,50,1540)", cancelledIssue, item, lot);
            movement(c, 10, 0, 10, FROM.plusHours(8), TAG + "-PN");
            movement(c, -2, 10, 8, FROM.plusHours(15), TAG + "-PX");

            prescription = id(c, """
                    INSERT DonThuoc(maLuotKham,maBacSi,maCoSo,ngayKe,trangThai)
                    OUTPUT inserted.id VALUES (?,?,?,?,'DA_KE')
                    """, visit, doctor, facility, FROM.plusHours(10));
            write(c, "INSERT ChiTietDonThuoc(maDonThuoc,maItem,soLuongKe,lieuDung) VALUES (?,?,4,N'Sáng 2 chiều 2')",
                    prescription, item);
            int service = id(c, "INSERT DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu,donGia) OUTPUT inserted.id VALUES (?,?,'CLS',50000)",
                    TAG + "-DV", TAG + " Siêu âm");
            activeOrder = id(c, """
                    INSERT ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,thoiGianChiDinh,soLuong,donGia,trangThai)
                    OUTPUT inserted.id VALUES (?,?,?,?,1,50000,'CHO_THUC_HIEN')
                    """, visit, service, doctor, FROM.plusHours(10));
            cancelledOrder = id(c, """
                    INSERT ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,thoiGianChiDinh,soLuong,donGia,trangThai)
                    OUTPUT inserted.id VALUES (?,?,?,?,1,50000,'DA_HUY')
                    """, visit, service, doctor, FROM.plusHours(10));
            appointment = id(c, """
                    INSERT LichHen(maBenhNhan,maBacSi,maCoSo,maKhoa,thoiGianBatDau,thoiGianKetThuc,trangThai,lyDo)
                    OUTPUT inserted.id VALUES (?,?,?,?,?,?,'DA_DAT',?)
                    """, patient, doctor, facility, department, FROM.plusDays(7), FROM.plusDays(7).plusMinutes(30), TAG + " Tái khám");
            c.commit();
        }
    }

    @Test
    void visitAndIcdReportsOnlyUseTheSelectedDepartmentAndDate() {
        assertAll(
                () -> assertEquals(3, STATS.getVisits(DAY, DAY, facility, department).size()),
                () -> assertEquals("1", STATS.getIcd10Statistics(DAY, DAY, facility, department).get(0)[3]),
                () -> assertEquals("1", STATS.getIcd10Statistics(DAY, DAY, facility, department).get(0)[4]),
                () -> assertEquals("2", STATS.getDoctorPerformanceStatistics(DAY, DAY, facility, department).get(0)[4]));
    }

    @Test
    void revenueMatchesBilledLinesAndTenderSource() {
        var actual = new GetDoanhThuBaoCaoHandler(STATS)
                .handle(new GetDoanhThuBaoCaoQuery(context(), DAY, DAY)).valueOrThrow();
        assertEquals(1, actual.getTotalInvoices());
        money(130000, actual.getTotalRevenue());
        var invoices = STATS.getInvoices(DAY, DAY, facility, department);
        var header = invoices.get(0);
        assertEquals(invoice, header.getId().intValue());
        money(5000, header.getSoTienGiamGia());
        assertEquals(2, header.getChiTietHoaDons().size());
        money(60000, header.getPhieuThus().stream().map(p -> p.getSoTien()).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test
    void stockSnapshotOnlyContainsTheFacilityOfTheSession() {
        var result = new GetKhoBaoCaoHandler(STATS).handle(new GetKhoBaoCaoQuery(context(), null)).valueOrThrow();
        money(13, result.getTotalStockQuantity());
        money(18000, result.getTotalStockValue());
        money(0, new GetKhoBaoCaoHandler(STATS).handle(new GetKhoBaoCaoQuery(context(), otherWarehouse))
                .valueOrThrow().getTotalStockQuantity());
    }

    @Test
    void invoiceRegisterAndPrintedPayerSplitsMatchStoredRows() {
        var rows = new PhieuBaoCaoRepository().load(scope(), Loai.HOA_DON);
        assertTrue(rows.stream().anyMatch(p -> p.id() == invoice));
        assertFalse(rows.stream().anyMatch(p -> p.id() == wrongInvoice));
        var bill = PhieuInVienPhiRepository.load(visit, facility, department);
        assertNotNull(bill);
        money(130000, bill.totalAmount());
        assertNull(PhieuInVienPhiRepository.load(visit, otherFacility, null));
        var printedService = bill.costRows().stream().filter(r -> r.content().equals(TAG + " Khám")).findFirst().orElseThrow();
        var printedDrug = bill.costRows().stream().filter(r -> r.content().equals(TAG + " Thuốc")).findFirst().orElseThrow();
        assertEquals("32000", digits(printedService.bhytFundPaid()));
        assertEquals("0", digits(printedDrug.bhytFundPaid()));
        assertEquals("85000", digits(printedDrug.patientSelfPay()));
    }

    @Test
    void billingBreakdownsUseValidInvoicesAndCorrectRoomCatalog() {
        var revenue = new QuanLyDoanhThuRepository(connections());
        assertTrue(revenue.listClinicRooms(facility).stream().anyMatch(option -> option.id() == room));
        var lines = revenue.listServiceTypeReport(facility, FROM, END.minusNanos(100), room, null, null, false, false);
        assertEquals(2, lines.size());
        assertTrue(revenue.listService019Report(facility, 2, FROM, END.minusNanos(100)).stream()
                .noneMatch(line -> line.serviceName().equals(TAG + " Sai")));

        var visits = revenue.listVisits(facility, false, FROM, END.minusNanos(100));
        var corruptRow = visits.stream().filter(v -> v.visitId() == corruptVisit).findFirst().orElseThrow();
        money(0, corruptRow.totalCost());

        var receipts = revenue.listReceiptReport(facility, true, 0, FROM, END.minusNanos(100), 0);
        assertEquals(2, receipts.size());
        money(60000, receipts.stream().map(r -> r.amount()).reduce(BigDecimal.ZERO, BigDecimal::add));

        var roomRows = revenue.listRoomReport(facility, FROM, END.minusNanos(100), room, false, true, false);
        assertEquals(2, roomRows.size());
        var validRoomRow = roomRows.stream().filter(r -> r.visitId() == visit).findFirst().orElseThrow();
        money(130000, validRoomRow.amount());
        money(60000, validRoomRow.paid());

        var summary = revenue.getClinicSummary(facility, FROM, END.minusNanos(100));
        assertEquals(3, summary.visitCount());
        money(630000, summary.totalRevenue());
        money(60000, summary.totalCollected());
    }

    @Test
    void pharmacyMovementAndPrintOnlyUsePostedQuantitiesOnce() {
        var pharmacy = new NhaThuocBaoCaoRepository(connections());
        var compact = pharmacy.getReport(LoaiBaoCao.XUAT_NHAP_TON, facility, warehouse, FROM, END);
        assertEquals(1, compact.rows().size());
        money(10, (BigDecimal) compact.rows().get(0).get(3));
        var split = new XuatNhapTonOptions("NONE", "CODE", false, true, false, "ALL",
                false, null, List.of(warehouse), "", "", "");
        var printed = pharmacy.getXuatNhapTonPrintData(facility, warehouse, FROM, END, split);
        money(10, printed.rows().stream().map(row -> row.importQty()).reduce(BigDecimal.ZERO, BigDecimal::add));
        money(2, printed.rows().stream().map(row -> row.exportQty()).reduce(BigDecimal.ZERO, BigDecimal::add));
        money(13, printed.rows().stream().map(row -> row.closingQty()).reduce(BigDecimal.ZERO, BigDecimal::add));

        var rev = pharmacy.getReport(LoaiBaoCao.DOANH_THU_NHA_THUOC, facility, warehouse, FROM, END);
        assertEquals(1, rev.rows().size());
        money(3000, (BigDecimal) rev.rows().get(0).get(4));

        var profit = pharmacy.getReport(LoaiBaoCao.LOI_NHUAN_NHA_THUOC, facility, warehouse, FROM, END);
        assertEquals(1, profit.rows().size());
        money(3000, (BigDecimal) profit.rows().get(0).get(4));
        money(2000, (BigDecimal) profit.rows().get(0).get(5));
        money(1000, (BigDecimal) profit.rows().get(0).get(6));

        var imports = pharmacy.getReport(LoaiBaoCao.PHIEU_NHAP_NCC, facility, warehouse, FROM, END);
        assertEquals(1, imports.rows().size());
        money(10000, (BigDecimal) imports.rows().get(0).get(5));

        var importLines = pharmacy.getReport(LoaiBaoCao.THUOC_NHAP_NCC, facility, warehouse, FROM, END);
        assertEquals(1, importLines.rows().size());
        money(10, (BigDecimal) importLines.rows().get(0).get(8));

        var issueVouchers = pharmacy.getReport(LoaiBaoCao.XUAT_THUOC_THEO_PHIEU, facility, warehouse, FROM, END);
        assertEquals(1, issueVouchers.rows().size());
        money(3000, (BigDecimal) issueVouchers.rows().get(0).get(6));

        var salesLines = pharmacy.getReport(LoaiBaoCao.XUAT_BAN_HANG, facility, warehouse, FROM, END);
        assertEquals(1, salesLines.rows().size());
        money(3000, (BigDecimal) salesLines.rows().get(0).get(8));
    }

    @Test
    void clinicalPrintsMatchScopedSourceAndExcludeCancelledOrExpiredData() {
        var wrongFacilityScope = new TruyVan(FROM, END, otherFacility, null);
        var wrongDeptScope = new TruyVan(FROM, END, facility, otherDepartment);

        var rxTicket = ticket(Loai.DON_THUOC, prescription, visit);
        var rx = PhieuInLamSangRepository.loadPrescriptionData(rxTicket, scope());
        assertEquals(TAG + "-BHYT", rx.bhyt());
        assertEquals(1, rx.medicines().size());
        assertEquals("4", rx.medicines().get(0).quantity());
        assertThrows(IllegalStateException.class, () -> PhieuInLamSangRepository.loadPrescriptionData(rxTicket, wrongFacilityScope));

        var orderTicket = ticket(Loai.CHI_DINH, activeOrder, visit);
        var order = PhieuInLamSangRepository.loadClinicalOrderData(orderTicket, scope());
        assertEquals(TAG, order.invoiceCode());
        assertEquals(TAG + "-BHYT", order.patientBhyt());
        assertEquals(1, order.items().size());
        assertThrows(IllegalStateException.class,
                () -> PhieuInLamSangRepository.loadClinicalOrderData(ticket(Loai.CHI_DINH, cancelledOrder, visit), scope()));
        assertThrows(IllegalStateException.class,
                () -> PhieuInLamSangRepository.loadClinicalOrderData(orderTicket, wrongDeptScope));

        var mrTicket = ticket(Loai.KHAM_BENH, visit, visit);
        var mr = PhieuInLamSangRepository.loadMedicalRecordData(mrTicket, scope());
        assertEquals(TAG + "-BHYT", mr.bhyt());
        assertEquals(TAG + " Tóm tắt BA", mr.summary());
        assertThrows(IllegalStateException.class, () -> PhieuInLamSangRepository.loadMedicalRecordData(mrTicket, wrongDeptScope));

        var apptTicket = ticket(Loai.LICH_HEN, appointment, 0);
        var appt = PhieuInLamSangRepository.loadAppointment(apptTicket, scope());
        assertEquals(TAG + " Tái khám", appt.instructions());
        assertThrows(IllegalStateException.class, () -> PhieuInLamSangRepository.loadAppointment(apptTicket, wrongFacilityScope));
    }

    private static Phieu ticket(Loai type, int id, int visitId) {
        return new Phieu(type, id, visitId, String.valueOf(id), FROM.plusHours(10), "", TAG, "", "", "", "", null, null, java.util.Map.of());
    }

    private static PhanQuyenNguCanh context() {
        return new PhanQuyenNguCanh(doctor, 1, "ADMIN", facility, department, UUID.randomUUID());
    }

    private static TruyVan scope() {
        return new TruyVan(FROM, END, facility, department);
    }

    private static JdbcConnectionProvider connections() {
        return new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
    }

    private static int patient(Connection c, String code) throws Exception {
        return id(c, "INSERT BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) OUTPUT inserted.id VALUES (?,N'QA',N'Bệnh nhân','1990-01-01')", code);
    }

    private static int visit(Connection c, int loc, int dept, LocalDate d, Integer roomId) throws Exception {
        return id(c, """
                INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,maPhongKham,ngayKham,thoiGianTiepNhan,
                                thoiGianBatDauKham,thoiGianKetThucKham,trangThai,doiTuongKham)
                OUTPUT inserted.id VALUES(?,?,?,?,?,?,?,?,?,'HOAN_THANH','BHYT')
                """, patient, doctor, loc, dept, roomId, d, d.atTime(8,0), d.atTime(8,10), d.atTime(8,30));
    }

    private static int invoice(Connection c, int encounter, int billedPatient, String code, int amount, String status) throws Exception {
        return id(c, """
                INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo,ngayLap,tongTien,trangThai)
                OUTPUT inserted.id VALUES(?,?,?,?,?,?,?)
                """, code, encounter, billedPatient, facility, FROM.plusHours(9), amount, status);
    }

    private static void line(Connection c, int invoiceId, String type, String desc, int price, int bh, int pay, int discount) throws Exception {
        write(c, """
                INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,
                                     doiTuongThanhToan,giaBHYT,tyLeHuong,soTienBHYT,soTienBenhNhan,soTienMienGiam)
                VALUES (?,?,1,?,1,?,?,?,?,?,?,?)
                """, invoiceId, type, desc, price, bh > 0 ? "BHYT" : "THU_PHI", bh > 0 ? price : 0, bh > 0 ? 80 : 0, bh, pay, discount);
    }

    private static int stock(Connection c, int warehouseId, String batch, int qty, int price) throws Exception {
        return id(c, """
                INSERT TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan,createdAt)
                OUTPUT inserted.id VALUES(?,?,?,?,?,?,?,?)
                """, warehouseId, item, batch, DAY.plusYears(1), qty, price, price + 500, FROM.minusDays(30));
    }

    private static void movement(Connection c, int qty, int before, int after, LocalDateTime time, String document) throws Exception {
        write(c, """
                INSERT InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,
                                            tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu)
                VALUES(?,?,?,?,?,?,?,?,?)
                """, warehouse, item, lot, qty > 0 ? "NHAP_KHO" : "XUAT_LE", qty, before, after, time, document);
    }

    private static int id(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i+1, args[i]);
            try (var rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }

    private static void write(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i+1, args[i]);
            ps.executeUpdate();
        }
    }

    private static void money(long expected, BigDecimal actual) {
        assertEquals(0, BigDecimal.valueOf(expected).compareTo(actual), actual.toPlainString());
    }

    private static String digits(String value) {
        return value.replaceAll("[^0-9]", "");
    }
}
