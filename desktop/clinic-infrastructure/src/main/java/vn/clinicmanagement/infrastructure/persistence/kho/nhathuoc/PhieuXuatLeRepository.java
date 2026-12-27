package vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc;

import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.kho.KiemTraQuyenKho;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.application.common.*;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public final class PhieuXuatLeRepository implements IPhieuXuatLeRepository {
    private final KiemTraQuyenKho quyenKho;
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    public PhieuXuatLeRepository(JdbcConnectionProvider connections, ITransactionBoundary transactions) {
        this(connections, transactions, null);
    }

    public PhieuXuatLeRepository(JdbcConnectionProvider connections, ITransactionBoundary transactions, PhanQuyenDichVu authorization) {
        this.quyenKho = new KiemTraQuyenKho(authorization, connections);
        this.nguonKetNoiThanhVien = connections;
        this.quanLyGiaoDichThanhVien = transactions;
    }

    @Override public List<Warehouse> getDanhSachKho(PhanQuyenNguCanh auth) {
        if (!quyenKho.duocPhep(auth, HanhDongQuyen.XEM)) return List.of();
        String sql = "SELECT id,tenKho FROM Kho WHERE maCoSo=? AND isDeleted=0 AND trangThai='HOAT_DONG' "
                + "AND loaiKho IN ('KHO_TONG','TONG_HOP') ORDER BY tenKho,id";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1,auth.idCoSo());
            var ketQua = new ArrayList<Warehouse>();
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) if (quyenKho.trongKho(auth,ketQuaTruyVan.getInt(1),HanhDongQuyen.XEM)) ketQua.add(new Warehouse(ketQuaTruyVan.getInt(1),ketQuaTruyVan.getString(2)));
            }
            return ketQua;
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được danh sách kho.",ex); }
    }

    @Override public List<Lot> getDanhSachLoTon(int warehouseId, PhanQuyenNguCanh auth) {
        if (!quyenKho.trongKho(auth, warehouseId, HanhDongQuyen.XEM)) return List.of();
        String sql = """
                SELECT t.id,i.id,i.maItem,i.tenItem,i.donViCoBan,i.hamLuong,i.quyCachDongGoi,i.nuocSanXuat,
                       i.hangSanXuat,i.soDangKy,t.soLo,t.hanSuDung,t.soLuongTon,t.giaNhap,t.giaBan,i.thongTinThuoc
                FROM TonKho t JOIN Item i ON t.maItem=i.id JOIN Kho k ON t.maKho=k.id
                WHERE k.maCoSo=? AND k.id=? AND k.trangThai='HOAT_DONG' AND k.isDeleted=0
                  AND k.loaiKho IN ('KHO_TONG','TONG_HOP')
                  AND i.isDeleted=0 AND i.hoatDong=1 AND t.isDeleted=0
                  AND t.hanSuDung>=CAST(GETDATE() AS date) AND t.soLuongTon>0
                ORDER BY i.tenItem,t.hanSuDung,t.id
                """;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            Connection ketNoi = phienMuonKetNoi.connection();
            Map<Integer, List<UnitOption>> cacQuyDoi = getQuyDoiDonVi(ketNoi);
            var ketQua = new ArrayList<Lot>();
            try (var lenhTruyVan = ketNoi.prepareStatement(sql)) {
                lenhTruyVan.setInt(1,auth.idCoSo()); lenhTruyVan.setInt(2,warehouseId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        var bieuMau = NhaThuocDanhSachRepository.giaiMaBieuMauThuoc(ketQuaTruyVan.getString(16));
                        String vat = bieuMau.getOrDefault("vatBan","").trim();
                        int maMatHang = ketQuaTruyVan.getInt(2);
                        String coSoDonVi = ketQuaTruyVan.getString(5);
                        BigDecimal giaCoSo = ketQuaTruyVan.getBigDecimal(15);
                        List<UnitOption> cacDonVi = new ArrayList<>();
                        cacDonVi.add(new UnitOption(coSoDonVi, BigDecimal.ONE, giaCoSo, true));
                        for (UnitOption boSung : cacQuyDoi.getOrDefault(maMatHang, List.of())) {
                            if (!boSung.donVi().equalsIgnoreCase(coSoDonVi)) {
                                BigDecimal giaHieuLuc = boSung.giaBan().signum() > 0
                                        ? boSung.giaBan()
                                        : giaCoSo.multiply(boSung.tyLeQuyDoi()).setScale(2, java.math.RoundingMode.HALF_UP);
                                cacDonVi.add(new UnitOption(boSung.donVi(), boSung.tyLeQuyDoi(), giaHieuLuc, false));
                            }
                        }
                        ketQua.add(new Lot(ketQuaTruyVan.getInt(1),maMatHang,ketQuaTruyVan.getString(3),ketQuaTruyVan.getString(4),coSoDonVi,
                                ketQuaTruyVan.getString(6),ketQuaTruyVan.getString(7),ketQuaTruyVan.getString(8),ketQuaTruyVan.getString(9),ketQuaTruyVan.getString(10),
                                ketQuaTruyVan.getString(11),ketQuaTruyVan.getDate(12).toLocalDate(),ketQuaTruyVan.getBigDecimal(13),ketQuaTruyVan.getBigDecimal(14),
                                giaCoSo,vat.isEmpty()?BigDecimal.ZERO:new BigDecimal(vat.replace(',','.')),
                                bieuMau.getOrDefault("maVach",""),bieuMau.getOrDefault("huongDan",""),cacDonVi));
                    }
                }
            }
            return ketQua;
        } catch (SQLException | java.io.IOException ex) { throw new IllegalStateException("Không tải được lô thuốc.",ex); }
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

    @Override public KetQua<String> savePhieuXuatLe(Ticket ticket, PhanQuyenNguCanh auth) {
        if (!quyenKho.duocPhep(auth, HanhDongQuyen.XUAT_KHO)) return KetQua.failure("FORBIDDEN","Tài khoản chưa có quyền xuất thuốc.");
        try { ticket.checkDuLieuPhieuXuatLe(); }
        catch (IllegalArgumentException ex) { return KetQua.failure("INVALID_TICKET",ex.getMessage()); }
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                Connection c = phienMuonKetNoi.connection();
                if (!quyenKho.trongKho(auth,ticket.idKho(),HanhDongQuyen.TAO_PHIEU_KHO)
                        || !quyenKho.trongKho(auth,ticket.idKho(),HanhDongQuyen.XUAT_KHO))
                    return KetQua.failure("FORBIDDEN","Kho ngoài phạm vi lập và xuất phiếu.");
                int id = addPhieuXuatLe(c,ticket,auth);
                if (id == 0) return KetQua.failure("INVALID_WAREHOUSE","Kho không còn hoạt động tại cơ sở.");
                // Use a consistent lock order when multiple tills issue the same lots.
                for (var dongChiTiet : ticket.cacDong().stream().sorted(Comparator.comparingInt(l -> l.lo().id())).toList()) {
                    BigDecimal remaining = truTonKho(c,dongChiTiet,ticket.idKho(),auth.idNhanVien());
                    if (remaining == null) return KetQua.failure("STOCK_CHANGED",
                            "Lô " + dongChiTiet.lo().lo() + " đã đổi giá, hết hạn hoặc không đủ tồn. Hãy tải lại lô thuốc.");
                    addDongPhieuXuatLe(c,id,dongChiTiet,auth.idNhanVien());
                    recordBienDongKho(c,ticket,dongChiTiet,remaining,auth.idNhanVien());
                }
                return KetQua.success(ticket.number());
            } catch (SQLException ex) {
                if (ex.getErrorCode()==2627 || ex.getErrorCode()==2601)
                    return KetQua.failure("ALREADY_SAVED","Mã phiếu đã được lưu. Kiểm tra Danh Sách Phiếu Xuất Lẻ.");
                throw new IllegalStateException("Không lưu được phiếu xuất.",ex);
            }
        });
    }

    private static int addPhieuXuatLe(Connection c, Ticket t, PhanQuyenNguCanh auth) throws SQLException {
        String sql = """
                INSERT INTO PhieuXuatKho(soPhieuXuat,maKhoXuat,loaiXuat,trangThaiNoiBo,ngayXuat,
                    tongTien,createdBy,ghiChu,maKhachLe,tenKhachLe,tuoiKhachLe,gioiTinhKhachLe,
                    diaChiKhachLe,dienThoaiKhachLe,emailKhachLe,bacSiKe)
                OUTPUT inserted.id
                SELECT ?,id,'XUAT_LE','DA_XUAT',?,?,?,?,?,?,?,?,?,?,?,?
                FROM Kho WITH (HOLDLOCK) WHERE id=? AND maCoSo=? AND isDeleted=0 AND trangThai='HOAT_DONG'
                  AND loaiKho IN ('KHO_TONG','TONG_HOP')
                """;
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            var nguoiMua = t.khachHang();
            lenhTruyVan.setString(1,t.number());
            lenhTruyVan.setTimestamp(2,Timestamp.valueOf(t.ngay().atTime(java.time.LocalTime.now())));
            lenhTruyVan.setBigDecimal(3,t.calculateTongTien()); lenhTruyVan.setInt(4,auth.idNhanVien()); lenhTruyVan.setString(5,nguoiMua.ghiChu());
            lenhTruyVan.setString(6,nguoiMua.ma()); lenhTruyVan.setString(7,nguoiMua.ten());
            lenhTruyVan.setObject(8,nguoiMua.tuoi().isBlank()?null:Integer.valueOf(nguoiMua.tuoi()),Types.INTEGER);
            lenhTruyVan.setString(9,nguoiMua.gioiTinh()); lenhTruyVan.setString(10,nguoiMua.diaChi()); lenhTruyVan.setString(11,nguoiMua.soDienThoai());
            lenhTruyVan.setString(12,nguoiMua.thuDienTu()); lenhTruyVan.setString(13,nguoiMua.bacSi());
            lenhTruyVan.setInt(14,t.idKho()); lenhTruyVan.setInt(15,auth.idCoSo());
            try (var ketQuaTruyVan=lenhTruyVan.executeQuery()) { return ketQuaTruyVan.next()?ketQuaTruyVan.getInt(1):0; }
        }
    }

    private static BigDecimal truTonKho(Connection c, Line l, int warehouse, int employee) throws SQLException {
        BigDecimal coSoSoLuong = l.calculateSoLuongQuyDoiCoSo();
        String sql = """
                UPDATE t SET soLuongTon=soLuongTon-?,version=t.version+1,updatedBy=?,updatedAt=GETDATE()
                OUTPUT inserted.soLuongTon
                FROM TonKho t JOIN Item i ON i.id=t.maItem
                WHERE t.id=? AND t.maKho=? AND t.maItem=? AND t.isDeleted=0 AND t.soLuongTon>=?
                  AND t.hanSuDung>=CAST(GETDATE() AS date) AND t.giaBan=? AND i.hoatDong=1
                  AND i.isDeleted=0 AND t.soLo=? AND t.hanSuDung=?
                """;
        try (var lenhTruyVan=c.prepareStatement(sql)) {
            lenhTruyVan.setBigDecimal(1,coSoSoLuong); lenhTruyVan.setInt(2,employee); lenhTruyVan.setInt(3,l.lo().id()); lenhTruyVan.setInt(4,warehouse);
            lenhTruyVan.setInt(5,l.lo().idMatHang()); lenhTruyVan.setBigDecimal(6,coSoSoLuong); lenhTruyVan.setBigDecimal(7,l.lo().gia());
            lenhTruyVan.setString(8,l.lo().lo()); lenhTruyVan.setDate(9,java.sql.Date.valueOf(l.lo().hanSuDung()));
            try (var ketQuaTruyVan=lenhTruyVan.executeQuery()) { return ketQuaTruyVan.next()?ketQuaTruyVan.getBigDecimal(1):null; }
        }
    }

    private static void addDongPhieuXuatLe(Connection c,int id,Line l,int actor) throws SQLException {
        BigDecimal coSoSoLuong = l.calculateSoLuongQuyDoiCoSo();
        try (var lenhTruyVan=c.prepareStatement("""
                INSERT INTO ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia,vatBanLe,mienGiamBanLe,
                    thanhTienBanLe,huongDanBanLe,chanDoanBanLe,donViGiaoDich,tyLeQuyDoi,soLuongGiaoDich,donGiaGiaoDich,createdBy)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """)) {
            lenhTruyVan.setInt(1,id); lenhTruyVan.setInt(2,l.lo().idMatHang()); lenhTruyVan.setInt(3,l.lo().id()); lenhTruyVan.setBigDecimal(4,coSoSoLuong);
            lenhTruyVan.setBigDecimal(5,l.lo().gia()); lenhTruyVan.setBigDecimal(6,l.vat()); lenhTruyVan.setBigDecimal(7,l.giamGia());
            lenhTruyVan.setBigDecimal(8,l.calculateThanhTien()); lenhTruyVan.setString(9,l.huongDan()); lenhTruyVan.setString(10,l.chanDoan());
            lenhTruyVan.setString(11,l.donViBan()); lenhTruyVan.setBigDecimal(12,l.tyLeQuyDoi());
            lenhTruyVan.setBigDecimal(13,l.soLuong()); lenhTruyVan.setBigDecimal(14,l.donGia());
            lenhTruyVan.setInt(15,actor); lenhTruyVan.executeUpdate();
        }
    }

    private static void recordBienDongKho(Connection c,Ticket t,Line l,BigDecimal remaining,int actor) throws SQLException {
        BigDecimal coSoSoLuong = l.calculateSoLuongQuyDoiCoSo();
        try (var lenhTruyVan=c.prepareStatement("""
                INSERT INTO InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,
                    tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'XUAT_LE',?,?,?,?,?)
                """)) {
            lenhTruyVan.setInt(1,t.idKho()); lenhTruyVan.setInt(2,l.lo().idMatHang()); lenhTruyVan.setInt(3,l.lo().id());
            lenhTruyVan.setBigDecimal(4,coSoSoLuong.negate()); lenhTruyVan.setBigDecimal(5,remaining.add(coSoSoLuong));
            lenhTruyVan.setBigDecimal(6,remaining); lenhTruyVan.setString(7,t.number()); lenhTruyVan.setInt(8,actor); lenhTruyVan.executeUpdate();
        }
    }
}
