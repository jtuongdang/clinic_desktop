package vn.clinicmanagement.infrastructure.persistence.kho.baocao;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Đọc chi tiết chứng từ theo nhóm báo cáo và áp dụng bộ lọc dùng chung. */
final class NhaThuocBaoCaoNhomJdbc {
    private final JdbcConnectionProvider ketNoi;
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private record Dong(List<Object> giaTri, String nhom, String ten, String ma, BigDecimal luong, BigDecimal tien) {}

    NhaThuocBaoCaoNhomJdbc(JdbcConnectionProvider ketNoi) { this.ketNoi = ketNoi; }

    BaoCaoKetQua load(LoaiBaoCao loai, int coSo, Integer kho, LocalDateTime tu, LocalDateTime den, XuatNhapTonOptions o) {
        loai = loai.nhomChinh();
        if (tu == null || den == null || !tu.isBefore(den)) throw new IllegalArgumentException("Khoảng ngày không hợp lệ.");
        boolean nhap = loai == LoaiBaoCao.PHIEU_NHAP_NCC;
        boolean canHan = loai == LoaiBaoCao.THU_HOI_KHA_DUNG;
        boolean lai = loai == LoaiBaoCao.LOI_NHUAN_NHA_THUOC;
        boolean doanhThu = loai == LoaiBaoCao.DOANH_THU_NHA_THUOC;
        String sql = canHan ? canHanSql() : nhap ? nhapSql() : loai == LoaiBaoCao.PHIEU_HOAN_TRA_THUOC ? hoanTraSql() : xuatSql(doanhThu || lai);
        List<Object> thamSo = new ArrayList<>(List.of(coSo));
        if (kho != null) { sql += " AND d.khoId = ?"; thamSo.add(kho); }
        if (!canHan) {
            sql += " AND d.ngay >= ? AND d.ngay < ?";
            thamSo.add(Timestamp.valueOf(tu)); thamSo.add(Timestamp.valueOf(den));
        }
        if (!o.baoGomMatHangDaKhoa()) sql += " AND d.hoatDong = 1";
        if (!o.boLocNhaCungCap().isBlank()) { sql += " AND d.ncc LIKE ?"; thamSo.add("%"+o.boLocNhaCungCap()+"%"); }
        if (!o.boLocTacNhan().isBlank()) { sql += " AND d.nguoi LIKE ?"; thamSo.add("%"+o.boLocTacNhan()+"%"); }
        if (!o.boLocNguon().isBlank()) { sql += " AND (d.loai LIKE ? OR d.trangThai LIKE ?)"; thamSo.add("%"+o.boLocNguon()+"%"); thamSo.add("%"+o.boLocNguon()+"%"); }
        if (o.chiNguoiDungHienTai()) {
            if (o.idNguoiDungHienTai() == null) throw new IllegalArgumentException("Chưa xác định người dùng.");
            sql += " AND d.actorId = ?"; thamSo.add(o.idNguoiDungHienTai());
        }
        sql += canHan ? " ORDER BY d.hsd, d.ma" : " ORDER BY d.ngay DESC, d.phieu, d.ma";
        List<String> cot = new ArrayList<>();
        if (!"NONE".equals(o.nhomTheo())) cot.add("Nhóm");
        if (canHan) cot.addAll(List.of("Kho", "Mã hàng", "Tên thuốc / Vật tư", "ĐVT", "Số lô", "Hạn dùng", "Tồn", "Giá nhập", "Giá trị tồn"));
        else {
            cot.addAll(List.of("Số phiếu", "Ngày", "Kho", nhap ? "Nhà cung cấp" : "Loại phiếu", "Mã hàng", "Tên thuốc / Vật tư", "ĐVT", "Số lô", "Hạn dùng", "Số lượng"));
            if (lai) cot.addAll(List.of("Doanh thu", "Giá vốn", "Lãi gộp"));
            else cot.addAll(List.of(nhap ? "Giá nhập" : "Đơn giá", doanhThu ? "Doanh thu" : "Thành tiền"));
        }
        List<Dong> cacDong = new ArrayList<>();
        try (var lease = ketNoi.acquire(); var q = lease.connection().prepareStatement(sql)) {
            for (int i=0;i<thamSo.size();i++) q.setObject(i+1,thamSo.get(i));
            try (var r=q.executeQuery()) {
                while (r.next()) {
                    String nhom = switch (o.nhomTheo()) {
                        case "WAREHOUSE" -> chu(r,"kho"); case "SUPPLIER" -> chu(r,"ncc");
                        case "IMPORTER", "EXPORTER" -> chu(r,"nguoi"); case "ITEM_TYPE" -> chu(r,"loaiItem");
                        case "PHARMACY_GROUP" -> chu(r,"nhomThuoc"); default -> "";
                    };
                    var giaTri = new ArrayList<Object>();
                    if (!"NONE".equals(o.nhomTheo())) giaTri.add(nhom);
                    var hsd=r.getDate("hsd"); String han=hsd==null?"":hsd.toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                    BigDecimal luong=so(r,"luong"), tien=so(r,"tien"), von=so(r,"von");
                    if (canHan) giaTri.addAll(List.of(chu(r,"kho"),chu(r,"ma"),chu(r,"ten"),chu(r,"dvt"),chu(r,"lo"),han,luong,so(r,"gia"),tien));
                    else {
                        var ngay=r.getTimestamp("ngay");
                        giaTri.addAll(List.of(chu(r,"phieu"),ngay==null?"":ngay.toLocalDateTime().format(NGAY),chu(r,"kho"),nhap?chu(r,"ncc"):tenLoai(chu(r,"loai")),chu(r,"ma"),chu(r,"ten"),chu(r,"dvt"),chu(r,"lo"),han,luong));
                        if (lai) { tien=tien.subtract(von); giaTri.addAll(List.of(so(r,"tien"),von,tien)); }
                        else giaTri.addAll(List.of(so(r,"gia"),tien));
                    }
                    cacDong.add(new Dong(giaTri,nhom,chu(r,"ten"),chu(r,"ma"),luong,tien));
                }
            }
        } catch (SQLException e) { throw new IllegalStateException("Không thể tải "+loai.title()+".",e); }
        Comparator<Dong> sapXep = switch (o.sapXepTheo()) {
            case "NAME" -> Comparator.comparing(Dong::ten); case "CODE" -> Comparator.comparing(Dong::ma);
            case "STOCK_VALUE_DESC" -> Comparator.comparing(Dong::tien).reversed();
            case "STOCK_QTY_DESC" -> Comparator.comparing(Dong::luong).reversed();
            default -> (a,b)->0;
        };
        cacDong.sort(Comparator.comparing(Dong::nhom).thenComparing(sapXep));
        BigDecimal tong=cacDong.stream().map(Dong::tien).reduce(BigDecimal.ZERO,BigDecimal::add);
        String nhan = lai ? "Lãi gộp" : doanhThu ? "Doanh thu xuất bán" : canHan ? "Giá trị tồn cận hạn" : "Tổng thành tiền";
        String ghiChu = lai ? " · Lãi gộp theo giá vốn lô, chưa trừ chi phí vận hành."
                : doanhThu ? " · Giá trị thuốc đã xuất bán theo chứng từ."
                : canHan ? " · Tồn hiện tại có hạn dùng trong 30 ngày tới hoặc đã hết hạn." : "";
        return new BaoCaoKetQua(loai.title(),cot,cacDong.stream().map(Dong::giaTri).toList(),
                "Số dòng "+cacDong.size()+" · "+nhan+" "+java.text.NumberFormat.getNumberInstance(Locale.US).format(tong)+"đ"+ghiChu);
    }

    private static String nhapSql() {
        return "SELECT * FROM (" + """
                SELECT k.id khoId,k.maCoSo,k.tenKho kho,p.soPhieuNhap phieu,p.ngayNhap ngay,
                    N'NHAP_NCC' loai,p.trangThai,p.createdBy actorId,
                    COALESCE(n.ho+N' '+n.ten,N'') nguoi,COALESCE(s.tenNhaCungCap,N'') ncc,
                    i.maItem ma,i.tenItem ten,i.donViCoBan dvt,i.loaiItem,i.nhomThuoc,i.hoatDong,
                    c.soLo lo,c.hanSuDung hsd,c.soLuong luong,c.giaNhap gia,
                    c.soLuong*c.giaNhap tien,c.soLuong*c.giaNhap von
                FROM dbo.PhieuNhapKho p JOIN dbo.Kho k ON k.id=p.maKho
                JOIN dbo.ChiTietNhapKho c ON c.maPhieuNhap=p.id AND c.isDeleted=0
                JOIN dbo.Item i ON i.id=c.maItem AND i.isDeleted=0
                JOIN dbo.NhaCungCap s ON s.id=p.maNhaCungCap
                LEFT JOIN dbo.NhanVien n ON n.id=p.createdBy
                WHERE p.isDeleted=0 AND k.isDeleted=0 AND p.trangThai IN ('DA_NHAP','HOAN_THANH')
                """ + ") d WHERE d.maCoSo = ?";
    }

    private static String xuatSql(boolean banHang) {
        return "SELECT * FROM (" + """
                SELECT k.id khoId,k.maCoSo,k.tenKho kho,p.soPhieuXuat phieu,p.ngayXuat ngay,
                    p.loaiXuat loai,p.trangThaiNoiBo trangThai,p.createdBy actorId,
                    COALESCE(n.ho+N' '+n.ten,N'') nguoi,N'' ncc,
                    i.maItem ma,i.tenItem ten,i.donViCoBan dvt,i.loaiItem,i.nhomThuoc,i.hoatDong,
                    t.soLo lo,t.hanSuDung hsd,c.soLuong luong,c.donGia gia,
                    COALESCE(c.thanhTienBanLe,c.soLuong*c.donGia) tien,
                    c.soLuong*COALESCE(t.giaNhap,0) von
                FROM dbo.PhieuXuatKho p JOIN dbo.Kho k ON k.id=p.maKhoXuat
                JOIN dbo.ChiTietXuatKho c ON c.maPhieuXuat=p.id AND c.isDeleted=0
                JOIN dbo.Item i ON i.id=c.maItem AND i.isDeleted=0
                LEFT JOIN dbo.TonKho t ON t.id=c.maTonKho
                LEFT JOIN dbo.NhanVien n ON n.id=p.createdBy
                WHERE p.isDeleted=0 AND k.isDeleted=0
                  AND p.trangThaiNoiBo IN ('DA_XUAT','DA_NHAN','DA_NHAN_HANG')
                """ + (banHang ? " AND p.loaiXuat IN ('BAN_THUOC','XUAT_LE','XUAT_DON')" : "") + ") d WHERE d.maCoSo = ?";
    }

    private static String hoanTraSql() {
        // Lấy bút toán kho thực tế, mỗi chiều nhập hoặc xuất được thể hiện riêng.
        return "SELECT * FROM (" + """
                SELECT k.id khoId,k.maCoSo,k.tenKho kho,x.maChungTu phieu,x.thoiGian ngay,
                    x.loaiGiaoDich loai,x.loaiGiaoDich trangThai,x.createdBy actorId,
                    COALESCE(n.ho+N' '+n.ten,N'') nguoi,N'' ncc,
                    i.maItem ma,i.tenItem ten,i.donViCoBan dvt,i.loaiItem,i.nhomThuoc,i.hoatDong,
                    t.soLo lo,t.hanSuDung hsd,ABS(x.soLuongThayDoi) luong,t.giaNhap gia,
                    ABS(x.soLuongThayDoi)*t.giaNhap tien,ABS(x.soLuongThayDoi)*t.giaNhap von
                FROM dbo.InventoryTransaction x JOIN dbo.Kho k ON k.id=x.maKho
                JOIN dbo.TonKho t ON t.id=x.maTonKho
                JOIN dbo.Item i ON i.id=x.maItem AND i.isDeleted=0
                LEFT JOIN dbo.NhanVien n ON n.id=x.createdBy
                WHERE x.isDeleted=0 AND k.isDeleted=0
                  AND x.loaiGiaoDich IN ('TRA_NCC','NHAP_TRA_BENH_NHAN','NHAP_TRA','TRA_LE','HOAN_TRA')
                """ + ") d WHERE d.maCoSo = ?";
    }

    private static String canHanSql() {
        return "SELECT * FROM (" + """
                SELECT k.id khoId,k.maCoSo,k.tenKho kho,N'' ncc,N'' nguoi,NULL actorId,
                    N'CAN_HAN' loai,N'CAN_HAN' trangThai,i.maItem ma,i.tenItem ten,i.donViCoBan dvt,
                    i.loaiItem,i.nhomThuoc,i.hoatDong,t.soLo lo,t.hanSuDung hsd,
                    t.soLuongTon luong,COALESCE(t.giaNhap,0) gia,
                    t.soLuongTon*COALESCE(t.giaNhap,0) tien,CAST(0 AS decimal(18,2)) von
                FROM dbo.TonKho t JOIN dbo.Kho k ON k.id=t.maKho
                JOIN dbo.Item i ON i.id=t.maItem AND i.isDeleted=0
                WHERE t.isDeleted=0 AND k.isDeleted=0 AND t.soLuongTon>0
                  AND t.hanSuDung<=DATEADD(day,30,CONVERT(date,SYSDATETIME()))
                """ + ") d WHERE d.maCoSo = ?";
    }

    private static String tenLoai(String ma) {
        return switch (ma) {
            case "XUAT_DON" -> "Xuất theo đơn"; case "BAN_THUOC" -> "Bán thuốc";
            case "XUAT_LE" -> "Xuất lẻ"; case "TRA_NCC" -> "Trả nhà cung cấp";
            case "NHAP_TRA_BENH_NHAN" -> "Bệnh nhân trả thuốc";
            case "CHUYEN_KHO" -> "Chuyển kho"; case "XUAT_NOI_BO_KHOA_PHONG" -> "Xuất khoa phòng";
            case "XUAT_NOI_BO" -> "Xuất nội bộ"; case "XUAT_HUY", "HUY" -> "Xuất hủy";
            default -> ma;
        };
    }

    private static String chu(ResultSet r,String cot) throws SQLException { return Objects.requireNonNullElse(r.getString(cot),""); }
    private static BigDecimal so(ResultSet r,String cot) throws SQLException { return Objects.requireNonNullElse(r.getBigDecimal(cot),BigDecimal.ZERO); }
}
