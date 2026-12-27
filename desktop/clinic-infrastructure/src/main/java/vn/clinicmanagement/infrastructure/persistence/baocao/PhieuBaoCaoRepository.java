package vn.clinicmanagement.infrastructure.persistence.baocao;


import vn.clinicmanagement.infrastructure.persistence.baocao.map.PhieuBaoCaoMap;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import java.sql.*;
import java.util.*;

/** One row per persisted ticket/header. No query creates or changes documents. */
public final class PhieuBaoCaoRepository implements IPhieuBaoCaoRepository {
    @FunctionalInterface public interface Connections {Connection open() throws SQLException;}
    private final Connections nguonKetNoiThanhVien;
    public PhieuBaoCaoRepository(){this(SqlConnection::getConnection);}
    public PhieuBaoCaoRepository(Connections connections){this.nguonKetNoiThanhVien=Objects.requireNonNull(connections);}
    static String sql(Loai type,boolean department){
        return sql(type, department, false);
    }

    private static String sql(Loai type, boolean department, boolean singleVoucher) {
        String benhNhan="p.maBenhNhanFormat patientCode,p.ho+N' '+p.ten patientName,p.dienThoai phone,ISNULL(k.tenKhoa,N'') department, ";
        String luotKham=" JOIN LuotKham v ON v.id=t.maLuotKham AND v.isDeleted=0 JOIN BenhNhan p ON p.id=v.maBenhNhan AND p.isDeleted=0 LEFT JOIN Khoa k ON k.id=v.maKhoa ";
        String soCai=" JOIN HoaDon h ON h.id=t.maHoaDon AND h.isDeleted=0 JOIN LuotKham v ON v.id=h.maLuotKham AND v.isDeleted=0 AND v.maCoSo=h.maCoSo JOIN BenhNhan p ON p.id=v.maBenhNhan AND p.id=h.maBenhNhan AND p.isDeleted=0 JOIN Khoa k ON k.id=v.maKhoa AND k.maCoSo=h.maCoSo JOIN CoSo c ON c.id=h.maCoSo ";
        String cacTruong,tu,ngay,phamVi,boSung;
        switch(type){
            case KHAM_BENH->{cacTruong="t.id,t.id visitId,CAST(t.id AS NVARCHAR(50)) code,t.thoiGianTiepNhan docDate,t.trangThai status,"+benhNhan+"ISNULL(n.ho+N' '+n.ten,N'') author,CAST(NULL AS DECIMAL(18,2)) amount,CAST(NULL AS DECIMAL(18,2)) paid,ISNULL(t.huongXuTri,N'') extra1,CAST(t.emrLocked AS NVARCHAR(10)) extra2";
                tu="LuotKham t JOIN BenhNhan p ON p.id=t.maBenhNhan AND p.isDeleted=0 LEFT JOIN Khoa k ON k.id=t.maKhoa LEFT JOIN NhanVien n ON n.id=t.createdBy";ngay="t.thoiGianTiepNhan";phamVi="t.maCoSo";boSung="t.maKhoa";}
            case LICH_HEN->{cacTruong="t.id,0 visitId,CAST(t.id AS NVARCHAR(50)) code,t.thoiGianBatDau docDate,t.trangThai status,"+benhNhan+"ISNULL(n.ho+N' '+n.ten,N'') author,CAST(NULL AS DECIMAL(18,2)) amount,CAST(NULL AS DECIMAL(18,2)) paid,ISNULL(t.lyDo,N'') extra1,ISNULL(t.ghiChuHuy,N'') extra2";
                tu="LichHen t JOIN BenhNhan p ON p.id=t.maBenhNhan AND p.isDeleted=0 LEFT JOIN Khoa k ON k.id=t.maKhoa LEFT JOIN NhanVien n ON n.id=t.maBacSi";ngay="t.thoiGianBatDau";phamVi="t.maCoSo";boSung="t.maKhoa";}
            case HOA_DON->{cacTruong="t.id,t.maLuotKham visitId,t.soHoaDon code,t.ngayLap docDate,t.trangThai status,"+benhNhan+"ISNULL(n.ho+N' '+n.ten,N'') author,t.tongTien amount,t.daThanhToan paid,ISNULL(t.ghiChu,N'') extra1,CAST(t.soTienBaoHiemChiTra AS NVARCHAR(50)) extra2";
                tu="HoaDon t"+luotKham+" LEFT JOIN NhanVien n ON n.id=t.createdBy";ngay="t.ngayLap";phamVi="t.maCoSo";boSung="v.maKhoa";}
            case DON_THUOC->{cacTruong="t.id,t.maLuotKham visitId,CAST(t.id AS NVARCHAR(50)) code,t.ngayKe docDate,t.trangThai status,"+benhNhan+"ISNULL(n.ho+N' '+n.ten,N'') author,CAST(NULL AS DECIMAL(18,2)) amount,CAST(NULL AS DECIMAL(18,2)) paid,ISNULL(t.ghiChu,N'') extra1,ISNULL(t.loiDanDonThuoc,N'') extra2";
                tu="DonThuoc t"+luotKham+" LEFT JOIN NhanVien n ON n.id=t.maBacSi";ngay="t.ngayKe";phamVi="t.maCoSo";boSung="v.maKhoa";}
            case CHI_DINH->{cacTruong="t.id,t.maLuotKham visitId,CAST(t.id AS NVARCHAR(50)) code,t.thoiGianChiDinh docDate,t.trangThai status,"+benhNhan+"ISNULL(n.ho+N' '+n.ten,N'') author,t.soLuong*t.donGia amount,CAST(NULL AS DECIMAL(18,2)) paid,ISNULL(d.tenDichVu,N'') extra1,ISNULL(t.ketLuan,N'') extra2";
                tu="ChiDinhDichVu t"+luotKham+" LEFT JOIN DanhMucDichVu d ON d.id=t.maDichVu LEFT JOIN NhanVien n ON n.id=t.maBacSiChiDinh";ngay="t.thoiGianChiDinh";phamVi="v.maCoSo";boSung="v.maKhoa";}
            case PHIEU_THU->{cacTruong="t.id,h.maLuotKham visitId,CONCAT(N'PT-',t.id) code,t.ngayThu docDate,t.phuongThuc status,"+benhNhan+"ISNULL(n.ho+N' '+n.ten,N'') author,h.tongTien amount,t.soTien paid,c.tenCoSo facility,ISNULL(t.ghiChu,N'') extra1,ISNULL(h.soHoaDon,N'') extra2";
                tu="PhieuThu t"+soCai+"LEFT JOIN NhanVien n ON n.id=t.nguoiThu";ngay="t.ngayThu";phamVi="h.maCoSo";boSung="v.maKhoa";}
            case PHIEU_HOAN_TRA->{cacTruong="t.id,h.maLuotKham visitId,CONCAT(N'HT-',t.id) code,t.ngayHoan docDate,t.phuongThuc status,"+benhNhan+"ISNULL(n.ho+N' '+n.ten,N'') author,h.tongTien amount,t.soTien paid,c.tenCoSo facility,ISNULL(t.lyDo,N'') extra1,ISNULL(h.soHoaDon,N'') extra2";
                tu="PhieuHoanTra t"+soCai+"LEFT JOIN NhanVien n ON n.id=t.nguoiHoan";ngay="t.ngayHoan";phamVi="h.maCoSo";boSung="v.maKhoa";}
            default->throw new IllegalArgumentException("Loại phiếu không hợp lệ.");
        }
        String boBaoVe = switch (type) {
            case HOA_DON -> " AND v.maCoSo=t.maCoSo AND v.maBenhNhan=t.maBenhNhan";
            case DON_THUOC -> " AND v.maCoSo=t.maCoSo";
            default -> "";
        };
        String chon = "SELECT " + cacTruong + " FROM " + tu + " WHERE t.isDeleted=0";
        if (singleVoucher) return chon + " AND t.id=? AND " + phamVi + "=?" + (department ? " AND " + boSung + "=?" : "");
        return chon+" AND "+ngay+">=? AND "+ngay+"<? AND "+phamVi+"=?"+boBaoVe+(department?" AND "+boSung+"=?":"")+" ORDER BY "+ngay+" DESC,t.id DESC";
    }
    @Override public List<Phieu> loadDuLieuBaoCao(TruyVan query){return getBaoCaoTheoLoai(query,List.of(Loai.values()));}
    @Override public List<Phieu> loadDuLieuBaoCao(TruyVan query,Loai type){return getBaoCaoTheoLoai(query,List.of(type));}
    @Override
    public Optional<PhieuTaiChinhIn> findPhieuTaiChinhTheoLoai(Loai type, int id, int facility, Integer department) {
        if ((type != Loai.PHIEU_THU && type != Loai.PHIEU_HOAN_TRA) || id <= 0 || facility <= 0 || (department != null && department <= 0)) {
            throw new IllegalArgumentException("Yêu cầu đọc phiếu tài chính thiếu loại, mã hoặc phạm vi.");
        }
        try (Connection ketNoi = nguonKetNoiThanhVien.open();
             PreparedStatement cauLenh = ketNoi.prepareStatement(sql(type, department != null, true))) {
            cauLenh.setQueryTimeout(30);
            cauLenh.setInt(1, id);
            cauLenh.setInt(2, facility);
            if (department != null) cauLenh.setInt(3, department);
            try (ResultSet dong = cauLenh.executeQuery()) {
                if (!dong.next()) return Optional.empty();
                return Optional.of(new PhieuTaiChinhIn(PhieuBaoCaoMap.map(dong, type), dong.getString("facility")));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được phiếu. Kiểm tra kết nối và thử lại.", ex);
        }
    }

    private List<Phieu> getBaoCaoTheoLoai(TruyVan query,List<Loai> types){
        List<Phieu> cacDong=new ArrayList<>();
        try(Connection c=nguonKetNoiThanhVien.open()){
            for(Loai loai:types) {
                String querySql=sql(loai,query.idKhoa()!=null);
                if(query.idBacSi()!=null) {
                    String doctorColumn=switch(loai) {
                        case KHAM_BENH, LICH_HEN -> "t.maBacSi";
                        case DON_THUOC, CHI_DINH -> "v.maBacSi";
                        default -> throw new SecurityException("Loại phiếu không hỗ trợ phạm vi bác sĩ.");
                    };
                    int order=querySql.lastIndexOf(" ORDER BY ");
                    querySql=querySql.substring(0,order)+" AND "+doctorColumn+"=?"+querySql.substring(order);
                }
                try(PreparedStatement lenhTruyVan=c.prepareStatement(querySql)){
                lenhTruyVan.setQueryTimeout(30);lenhTruyVan.setTimestamp(1,Timestamp.valueOf(query.tuNgay()));lenhTruyVan.setTimestamp(2,Timestamp.valueOf(query.denNgayKhongBaoGom()));lenhTruyVan.setInt(3,query.idCoSo());if(query.idKhoa()!=null)lenhTruyVan.setInt(4,query.idKhoa());
                if(query.idBacSi()!=null)lenhTruyVan.setInt(query.idKhoa()==null?4:5,query.idBacSi());
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) cacDong.add(PhieuBaoCaoMap.map(ketQuaTruyVan, loai));
                }
                if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
                }
            }
        }catch(SQLException ex){throw new IllegalStateException("Không tải được danh sách phiếu báo cáo. Kiểm tra kết nối và thử lại.",ex);}
        cacDong.sort(Comparator.comparing(Phieu::ngay,Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(Phieu::key));return List.copyOf(cacDong);
    }
    

    
}
