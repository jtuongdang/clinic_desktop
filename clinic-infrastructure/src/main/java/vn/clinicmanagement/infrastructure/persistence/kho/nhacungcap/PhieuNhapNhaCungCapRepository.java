package vn.clinicmanagement.infrastructure.persistence.kho.nhacungcap;

import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.kho.KiemTraQuyenKho;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.application.common.*;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;
import vn.clinicmanagement.infrastructure.persistence.jdbc.SqlStringUtils;

import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Triển khai JDBC lưu phiếu nhập nhà cung cấp, nhà cung cấp và tồn kho theo lô. */
public final class PhieuNhapNhaCungCapRepository implements IPhieuNhapNhaCungCapRepository {
    private final KiemTraQuyenKho quyenKho;
    private static final DateTimeFormatter THOI_GIAN_MA = DateTimeFormatter.ofPattern("yyMMddHHmmssSSS");
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public PhieuNhapNhaCungCapRepository(
            JdbcConnectionProvider connections,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit) {
        this(connections, transactions, audit, null);
    }

    public PhieuNhapNhaCungCapRepository(JdbcConnectionProvider connections, ITransactionBoundary transactions,
            IKiemToanWriteRepository audit, PhanQuyenDichVu authorization) {
        this.quyenKho = new KiemTraQuyenKho(authorization, connections);
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public List<Warehouse> getDanhSachKho(PhanQuyenNguCanh auth) {
        if (!quyenKho.duocPhep(auth, HanhDongQuyen.XEM)) return List.of();
        String sql = "SELECT id, tenKho FROM Kho WHERE maCoSo=? AND isDeleted=0 AND trangThai='HOAT_DONG' "
                + "AND loaiKho IN ('KHO_TONG','TONG_HOP') ORDER BY tenKho, id";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, auth.idCoSo());
            List<Warehouse> ketQua = new ArrayList<>();
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) if (quyenKho.trongKho(auth, ketQuaTruyVan.getInt(1), HanhDongQuyen.XEM)) ketQua.add(new Warehouse(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getString(2)));
            }
            return List.copyOf(ketQua);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách kho.", ex);
        }
    }

    @Override
    public List<Supplier> getDanhSachNhaCungCap(PhanQuyenNguCanh auth) {
        if (!quyenKho.duocPhep(auth, HanhDongQuyen.XEM)) return List.of();
        String sql = "SELECT id, tenNhaCungCap, maSoThue, soDienThoai, email, diaChi FROM NhaCungCap "
                + "WHERE isDeleted=0 AND trangThai='DANG_GIAO_DICH' ORDER BY tenNhaCungCap, id";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql);
             var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            List<Supplier> ketQua = new ArrayList<>();
            while (ketQuaTruyVan.next()) {
                ketQua.add(new Supplier(
                        ketQuaTruyVan.getInt("id"),
                        text(ketQuaTruyVan, "tenNhaCungCap"),
                        text(ketQuaTruyVan, "maSoThue"),
                        text(ketQuaTruyVan, "soDienThoai"),
                        text(ketQuaTruyVan, "email"),
                        text(ketQuaTruyVan, "diaChi")));
            }
            return List.copyOf(ketQua);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách nhà cung cấp.", ex);
        }
    }

    @Override
    public KetQua<Supplier> saveNhaCungCap(Supplier supplier, PhanQuyenNguCanh auth) {
        if (!quyenKho.danhMuc(auth, supplier != null && supplier.id()>0 ? HanhDongQuyen.SUA : HanhDongQuyen.TAO)) {
            return KetQua.failure("FORBIDDEN", "Tài khoản chưa có quyền quản lý nhà cung cấp.");
        }
        if (supplier == null || supplier.ten() == null || supplier.ten().isBlank()) {
            return KetQua.failure("VALIDATION_ERROR", "Vui lòng nhập tên nhà cung cấp.");
        }
        String ten = supplier.ten().trim();
        if (ten.length() > 255) {
            return KetQua.failure("VALIDATION_ERROR", "Tên nhà cung cấp tối đa 255 ký tự.");
        }
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                Connection c = phienMuonKetNoi.connection();
                if (supplier.id() <= 0) {
                    String sql = "INSERT INTO NhaCungCap (tenNhaCungCap, maSoThue, soDienThoai, email, diaChi, trangThai, createdBy) "
                            + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, 'DANG_GIAO_DICH', ?)";
                    try (var lenhTruyVan = c.prepareStatement(sql)) {
                        lenhTruyVan.setString(1, ten);
                        lenhTruyVan.setString(2, trimTo(supplier.maSoThue(), 50));
                        lenhTruyVan.setString(3, trimTo(supplier.soDienThoai(), 20));
                        lenhTruyVan.setString(4, trimTo(supplier.thuDienTu(), 100));
                        lenhTruyVan.setString(5, trimTo(supplier.diaChi(), 500));
                        lenhTruyVan.setInt(6, auth.idNhanVien());
                        try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                            if (ketQuaTruyVan.next()) {
                                return KetQua.success(new Supplier(ketQuaTruyVan.getInt(1), ten,
                                        trimTo(supplier.maSoThue(), 50), trimTo(supplier.soDienThoai(), 20),
                                        trimTo(supplier.thuDienTu(), 100), trimTo(supplier.diaChi(), 500)));
                            }
                        }
                    }
                } else {
                    String sql = "UPDATE NhaCungCap SET tenNhaCungCap=?, maSoThue=?, soDienThoai=?, email=?, diaChi=?, "
                            + "updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 WHERE id=? AND isDeleted=0";
                    try (var lenhTruyVan = c.prepareStatement(sql)) {
                        lenhTruyVan.setString(1, ten);
                        lenhTruyVan.setString(2, trimTo(supplier.maSoThue(), 50));
                        lenhTruyVan.setString(3, trimTo(supplier.soDienThoai(), 20));
                        lenhTruyVan.setString(4, trimTo(supplier.thuDienTu(), 100));
                        lenhTruyVan.setString(5, trimTo(supplier.diaChi(), 500));
                        lenhTruyVan.setInt(6, auth.idNhanVien());
                        lenhTruyVan.setInt(7, supplier.id());
                        if (lenhTruyVan.executeUpdate() != 1) {
                            return KetQua.failure("NOT_FOUND", "Không tìm thấy nhà cung cấp để cập nhật.");
                        }
                        return KetQua.success(new Supplier(supplier.id(), ten,
                                trimTo(supplier.maSoThue(), 50), trimTo(supplier.soDienThoai(), 20),
                                trimTo(supplier.thuDienTu(), 100), trimTo(supplier.diaChi(), 500)));
                    }
                }
                return KetQua.failure("SAVE_FAILED", "Không lưu được nhà cung cấp.");
            } catch (SQLException ex) {
                throw new IllegalStateException("Không lưu được nhà cung cấp.", ex);
            }
        });
    }

    @Override
    public List<DrugOption> getDanhSachThuoc(PhanQuyenNguCanh auth) {
        if (!quyenKho.duocPhep(auth, HanhDongQuyen.XEM)) return List.of();
        String sql = "SELECT id, maItem, tenItem, donViCoBan, nongDo, hamLuong, nuocSanXuat, hangSanXuat, "
                + "soDangKy, nhomThuoc, giaNhapMacDinh, giaBanMacDinh "
                + "FROM Item WHERE isDeleted=0 AND hoatDong=1 ORDER BY tenItem, maItem";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            Connection ketNoi = phienMuonKetNoi.connection();
            Map<Integer, List<UnitOption>> cacQuyDoi = getQuyDoiDonVi(ketNoi);
            List<DrugOption> ketQua = new ArrayList<>();
            try (var lenhTruyVan = ketNoi.prepareStatement(sql); var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    int maMatHang = ketQuaTruyVan.getInt("id");
                    String coSoDonVi = text(ketQuaTruyVan, "donViCoBan");
                    BigDecimal giaMacDinh = money(ketQuaTruyVan, "giaBanMacDinh");
                    List<UnitOption> cacDonVi = new ArrayList<>();
                    cacDonVi.add(new UnitOption(coSoDonVi, BigDecimal.ONE, giaMacDinh, true));
                    for (UnitOption boSung : cacQuyDoi.getOrDefault(maMatHang, List.of())) {
                        if (!boSung.donVi().equalsIgnoreCase(coSoDonVi)) {
                            cacDonVi.add(boSung);
                        }
                    }
                    ketQua.add(new DrugOption(
                            maMatHang,
                            text(ketQuaTruyVan, "maItem"),
                            text(ketQuaTruyVan, "tenItem"),
                            coSoDonVi,
                            text(ketQuaTruyVan, "nongDo"),
                            text(ketQuaTruyVan, "hamLuong"),
                            text(ketQuaTruyVan, "nuocSanXuat"),
                            text(ketQuaTruyVan, "hangSanXuat"),
                            text(ketQuaTruyVan, "soDangKy"),
                            text(ketQuaTruyVan, "nhomThuoc"),
                            money(ketQuaTruyVan, "giaNhapMacDinh"),
                            giaMacDinh,
                            cacDonVi));
                }
            }
            return List.copyOf(ketQua);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh mục thuốc.", ex);
        }
    }

    private static Map<Integer, List<UnitOption>> getQuyDoiDonVi(Connection conn) throws SQLException {
        String sql = "SELECT maItem, tenDonVi, tyLeQuyDoi, giaBan FROM dbo.DonViTinhQuyDoi "
                + "WHERE isDeleted=0 AND tyLeQuyDoi > 0 ORDER BY maItem, tyLeQuyDoi, id";
        Map<Integer, List<UnitOption>> anhXa = new HashMap<>();
        try (var lenhTruyVan = conn.prepareStatement(sql); var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                int maMatHang = ketQuaTruyVan.getInt(1);
                String donVi = ketQuaTruyVan.getString(2);
                BigDecimal tyLe = ketQuaTruyVan.getBigDecimal(3);
                BigDecimal gia = ketQuaTruyVan.getBigDecimal(4);
                if (donVi != null && !donVi.isBlank() && tyLe != null && tyLe.signum() > 0) {
                    anhXa.computeIfAbsent(maMatHang, k -> new ArrayList<>())
                            .add(new UnitOption(donVi, tyLe, gia != null ? gia : BigDecimal.ZERO, false));
                }
            }
        }
        return anhXa;
    }

    @Override
    public KetQua<String> savePhieuNhapNhaCungCap(DraftReceipt receipt, PhanQuyenNguCanh auth) {
        if (!quyenKho.duocPhep(auth, HanhDongQuyen.TAO_PHIEU_KHO)) {
            return KetQua.failure("FORBIDDEN", "Tài khoản chưa có quyền nhập kho nhà cung cấp.");
        }
        if (receipt == null) {
            return KetQua.failure("VALIDATION_ERROR", "Dữ liệu phiếu nhập không hợp lệ.");
        }
        try {
            receipt.checkPhieuNhapNhaCungCap();
        } catch (IllegalArgumentException ex) {
            return KetQua.failure("VALIDATION_ERROR", ex.getMessage());
        }

        if (!quyenKho.trongKho(auth, receipt.idKho(), HanhDongQuyen.TAO_PHIEU_KHO)
                || (receipt.ghiNhanTonKho() && !quyenKho.trongKho(auth, receipt.idKho(), HanhDongQuyen.NHAN_KHO)))
            return KetQua.failure("FORBIDDEN", "Kho ngoài phạm vi lập hoặc nhận phiếu.");

        String maPhieuThu = receipt.so() != null && !receipt.so().isBlank()
                ? receipt.so().trim()
                : "PNK-" + LocalDateTime.now().format(THOI_GIAN_MA);
        String trangThai2 = receipt.ghiNhanTonKho() ? "DA_NHAP" : "TAM";
        String ghiChu = createGhiChu(receipt);

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                Connection c = phienMuonKetNoi.connection();
                if (!quyenKho.trongKho(auth, receipt.idKho(), HanhDongQuyen.TAO_PHIEU_KHO)
                        || (receipt.ghiNhanTonKho() && !quyenKho.trongKho(auth, receipt.idKho(), HanhDongQuyen.NHAN_KHO)))
                    return KetQua.failure("FORBIDDEN", "Phân công kho đã thay đổi.");
                int maPhieuThu2 = addPhieuNhapNhaCungCap(c, maPhieuThu, receipt, trangThai2, ghiChu, auth);
                if (maPhieuThu2 == 0) {
                    return KetQua.failure("INVALID_TARGET", "Kho thuốc không hoạt động tại cơ sở hoặc nhà cung cấp không hợp lệ.");
                }

                String sqlChiTiet = "INSERT INTO ChiTietNhapKho (maPhieuNhap, maItem, soLo, hanSuDung, soLuong, giaNhap, giaBan, "
                        + "donViGiaoDich, tyLeQuyDoi, soLuongGiaoDich, donGiaGiaoDich, createdBy) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                String sqlTimLo = "SELECT TOP 1 id, soLuongTon FROM TonKho WITH (UPDLOCK, HOLDLOCK) "
                        + "WHERE maKho=? AND maItem=? AND soLo=? AND isDeleted=0 ORDER BY id";
                String sqlCapNhatLo = "UPDATE TonKho SET soLuongTon=?, giaNhap=?, giaBan=?, hanSuDung=?, "
                        + "updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 WHERE id=?";
                String sqlChenLo = "INSERT INTO TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                String txSql = "INSERT INTO InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, "
                        + "tonTruocKhiThayDoi, tonSauKhiThayDoi, maChungTu, createdBy) VALUES (?, ?, ?, 'NHAP_KHO', ?, ?, ?, ?, ?)";

                try (var dps = c.prepareStatement(sqlChiTiet);
                     var fps = receipt.ghiNhanTonKho() ? c.prepareStatement(sqlTimLo) : null;
                     var lenhCapNhatLo = receipt.ghiNhanTonKho() ? c.prepareStatement(sqlCapNhatLo) : null;
                     var lps = receipt.ghiNhanTonKho() ? c.prepareStatement(sqlChenLo) : null;
                     var tps = receipt.ghiNhanTonKho() ? c.prepareStatement(txSql) : null) {
                    for (ReceiptLine dongChiTiet : receipt.cacDong()) {
                        String loCatKhoangTrang = dongChiTiet.lo().trim();
                        BigDecimal thucChiPhi = dongChiTiet.realUnitCost();
                        BigDecimal coSoSoLuong = dongChiTiet.calculateSoLuongCoSo();
                        BigDecimal coSoChiPhi = dongChiTiet.calculateGiaThucTeDonViCoSo();
                        dps.setInt(1, maPhieuThu2);
                        dps.setInt(2, dongChiTiet.idMatHang());
                        dps.setString(3, loCatKhoangTrang);
                        dps.setDate(4, java.sql.Date.valueOf(dongChiTiet.hanSuDung()));
                        dps.setBigDecimal(5, coSoSoLuong);
                        dps.setBigDecimal(6, coSoChiPhi);
                        dps.setBigDecimal(7, dongChiTiet.giaBan());
                        dps.setString(8, trimTo(dongChiTiet.donVi(), 50));
                        dps.setBigDecimal(9, dongChiTiet.tyLeQuyDoi());
                        dps.setBigDecimal(10, dongChiTiet.soLuong());
                        dps.setBigDecimal(11, thucChiPhi);
                        dps.setInt(12, auth.idNhanVien());
                        dps.executeUpdate();

                        if (receipt.ghiNhanTonKho()) {
                            int tonKhoId = 0;
                            BigDecimal truocSoLuong = BigDecimal.ZERO;
                            fps.setInt(1, receipt.idKho());
                            fps.setInt(2, dongChiTiet.idMatHang());
                            fps.setString(3, loCatKhoangTrang);
                            try (var frs = fps.executeQuery()) {
                                if (frs.next()) {
                                    tonKhoId = frs.getInt(1);
                                    BigDecimal existing = frs.getBigDecimal(2);
                                    truocSoLuong = existing != null ? existing : BigDecimal.ZERO;
                                }
                            }
                            BigDecimal sauSoLuong = truocSoLuong.add(coSoSoLuong);
                            if (tonKhoId > 0) {
                                lenhCapNhatLo.setBigDecimal(1, sauSoLuong);
                                lenhCapNhatLo.setBigDecimal(2, coSoChiPhi);
                                lenhCapNhatLo.setBigDecimal(3, dongChiTiet.giaBan());
                                lenhCapNhatLo.setDate(4, java.sql.Date.valueOf(dongChiTiet.hanSuDung()));
                                lenhCapNhatLo.setInt(5, auth.idNhanVien());
                                lenhCapNhatLo.setInt(6, tonKhoId);
                                lenhCapNhatLo.executeUpdate();
                            } else {
                                lps.setInt(1, receipt.idKho());
                                lps.setInt(2, dongChiTiet.idMatHang());
                                lps.setString(3, loCatKhoangTrang);
                                lps.setDate(4, java.sql.Date.valueOf(dongChiTiet.hanSuDung()));
                                lps.setBigDecimal(5, sauSoLuong);
                                lps.setBigDecimal(6, coSoChiPhi);
                                lps.setBigDecimal(7, dongChiTiet.giaBan());
                                lps.setInt(8, auth.idNhanVien());
                                try (var lrs = lps.executeQuery()) {
                                    if (lrs.next()) tonKhoId = lrs.getInt(1);
                                }
                            }
                            if (tonKhoId > 0) {
                                tps.setInt(1, receipt.idKho());
                                tps.setInt(2, dongChiTiet.idMatHang());
                                tps.setInt(3, tonKhoId);
                                tps.setBigDecimal(4, coSoSoLuong);
                                tps.setBigDecimal(5, truocSoLuong);
                                tps.setBigDecimal(6, sauSoLuong);
                                tps.setString(7, maPhieuThu);
                                tps.setInt(8, auth.idNhanVien());
                                tps.executeUpdate();
                            }
                        }
                    }
                }

                if (receipt.ghiNhanTonKho()) {
                    kiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(
                            auth.idNhanVien(),
                            auth.idVaiTro(),
                            auth.maVaiTro(),
                            auth.idCoSo(),
                            auth.idKhoa(),
                            KiemToanHanhDongMa.INV_RECEIPT_CREATED,
                            KiemToanTaiNguyenLoai.INVENTORY_RECEIPT,
                            maPhieuThu2,
                            KiemToanKetQua.SUCCESS,
                            null,
                            Instant.now(),
                            null,
                            auth.idPhien() != null ? auth.idPhien() : UUID.randomUUID()));
                }
                return KetQua.success(maPhieuThu);
            } catch (SQLException ex) {
                if (ex.getErrorCode() == 2627 || ex.getErrorCode() == 2601) {
                    return KetQua.failure("DUPLICATE_CODE", "Mã phiếu nhập " + maPhieuThu + " đã tồn tại. Vui lòng đổi mã phiếu.");
                }
                throw new IllegalStateException("Không thể lưu phiếu nhập kho.", ex);
            }
        });
    }

    @Override
    public List<SupplierPayment> getDanhSachKhoanThanhToan(String receiptCode, PhanQuyenNguCanh auth) {
        return new ThanhToanNhaCungCapJdbc(nguonKetNoiThanhVien, quanLyGiaoDichThanhVien, quyenKho).getDanhSachKhoanThanhToan(receiptCode, auth);
    }

    @Override
    public KetQua<SupplierPayment> addThanhToanNhaCungCap(String receiptCode, String paymentType, BigDecimal amount,
                                              String note, PhanQuyenNguCanh auth) {
        return new ThanhToanNhaCungCapJdbc(nguonKetNoiThanhVien, quanLyGiaoDichThanhVien, quyenKho).addKhoanThanhToan(receiptCode, paymentType, amount, note, auth);
    }

    @Override
    public KetQua<Void> cancelThanhToanNhaCungCap(int paymentId, PhanQuyenNguCanh auth) {
        return new ThanhToanNhaCungCapJdbc(nguonKetNoiThanhVien, quanLyGiaoDichThanhVien, quyenKho).cancelKhoanThanhToan(paymentId, auth);
    }

    private static int addPhieuNhapNhaCungCap(Connection c, String code, DraftReceipt r, String status, String ghiChu, PhanQuyenNguCanh auth)
            throws SQLException {
        try (var chkKho = c.prepareStatement(
                "SELECT 1 FROM Kho WITH (HOLDLOCK) WHERE id=? AND maCoSo=? AND isDeleted=0 "
                        + "AND trangThai='HOAT_DONG' AND loaiKho IN ('KHO_TONG','TONG_HOP')")) {
            chkKho.setInt(1, r.idKho());
            chkKho.setInt(2, auth.idCoSo());
            try (var ketQuaTruyVan = chkKho.executeQuery()) {
                if (!ketQuaTruyVan.next()) return 0;
            }
        }
        try (var oChonNhaCungCap = c.prepareStatement(
                "SELECT 1 FROM NhaCungCap WHERE id=? AND isDeleted=0")) {
            oChonNhaCungCap.setInt(1, r.idNhaCungCap());
            try (var ketQuaTruyVan = oChonNhaCungCap.executeQuery()) {
                if (!ketQuaTruyVan.next()) return 0;
            }
        }
        String sql = "INSERT INTO PhieuNhapKho (soPhieuNhap, maKho, maNhaCungCap, ngayNhap, tongTien, trangThai, ghiChu, createdBy) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setString(1, code);
            lenhTruyVan.setInt(2, r.idKho());
            lenhTruyVan.setInt(3, r.idNhaCungCap());
            lenhTruyVan.setTimestamp(4, Timestamp.valueOf(r.ngayChungTu().atTime(LocalTime.now())));
            lenhTruyVan.setBigDecimal(5, r.calculateTongTienPhieuNhap());
            lenhTruyVan.setString(6, status);
            lenhTruyVan.setString(7, ghiChu);
            lenhTruyVan.setInt(8, auth.idNhanVien());
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                return ketQuaTruyVan.next() ? ketQuaTruyVan.getInt(1) : 0;
            }
        }
    }

    private static String createGhiChu(DraftReceipt r) {
        List<String> cacPhan = new ArrayList<>();
        if (r.soHoaDon() != null && !r.soHoaDon().isBlank()) cacPhan.add("Số HĐ: " + r.soHoaDon().trim());
        if (r.ngayHoaDon() != null) cacPhan.add("Ngày HĐ: " + r.ngayHoaDon());
        if (r.nguoiGiaoHang() != null && !r.nguoiGiaoHang().isBlank()) cacPhan.add("Người giao: " + r.nguoiGiaoHang().trim());
        if (r.ghiChu() != null && !r.ghiChu().isBlank()) cacPhan.add(r.ghiChu().trim());
        String joined = String.join(" | ", cacPhan);
        return joined.length() > 500 ? joined.substring(0, 500) : joined;
    }

    private static String text(ResultSet rs, String col) throws SQLException {
        return ResultSetReader.text(rs, col);
    }

    private static BigDecimal money(ResultSet rs, String col) throws SQLException {
        return ResultSetReader.money(rs, col);
    }

    private static String trimTo(String s, int max) {
        return SqlStringUtils.trimTo(s, max);
    }
}
