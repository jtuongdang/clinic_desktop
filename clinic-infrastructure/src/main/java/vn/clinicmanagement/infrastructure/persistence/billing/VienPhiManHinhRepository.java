package vn.clinicmanagement.infrastructure.persistence.billing;
import vn.clinicmanagement.application.billing.ports.VienPhiManHinhReadConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import java.sql.*;
import java.util.*;
public final class VienPhiManHinhRepository implements VienPhiManHinhReadConnection {
 private final JdbcConnectionProvider nguonKetNoiThanhVien;
 public VienPhiManHinhRepository(JdbcConnectionProvider connections){this.nguonKetNoiThanhVien=connections;}
 public Optional<ThongTin> layHoaDonTheoLuotKham(int visitId,int facilityId){
  String sql="SELECT p.maBenhNhanFormat,p.ho+N' '+p.ten patientName,p.ngaySinh,p.gioiTinh,p.diaChi,p.dienThoai,k.tenKhoa,r.tenPhong,l.doiTuongKham,l.hinhThucDieuTri,l.loaiDangKyKham,l.trangThai,l.thoiGianTiepNhan,l.thoiGianKetThucKham,"
   +"ISNULL(cs.tenCoSo,N'') facilityName,"
   +"ISNULL(bh.soBaoHiem,N'') bhytNumber,bh.ngayHetHan bhytExpiry,"
   +"COALESCE(NULLIF(diag.chanDoanDisplay,N''),l.lyDoKham,N'') diagnosis "
   +"FROM LuotKham l JOIN BenhNhan p ON p.id=l.maBenhNhan AND p.isDeleted=0 JOIN Khoa k ON k.id=l.maKhoa LEFT JOIN PhongKham r ON r.id=l.maPhongKham LEFT JOIN CoSo cs ON cs.id=l.maCoSo "
   +"OUTER APPLY (SELECT TOP 1 b.soBaoHiem,b.ngayHetHan FROM BaoHiem b WHERE b.maBenhNhan=p.id AND b.isDeleted=0 ORDER BY b.ngayHetHan DESC,b.id DESC) bh "
   +"OUTER APPLY (SELECT TOP 1 CASE WHEN icd.maICD IS NOT NULL AND icd.maICD<>'' THEN icd.maICD+N'-'+cd.chanDoanText ELSE cd.chanDoanText END chanDoanDisplay FROM ChanDoan cd LEFT JOIN ICD icd ON icd.id=cd.maICD WHERE cd.maLuotKham=l.id AND cd.isDeleted=0 ORDER BY cd.laChinh DESC,cd.id DESC) diag "
   +"WHERE l.id=? AND l.maCoSo=? AND l.isDeleted=0";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   lenhTruyVan.setInt(1,visitId);lenhTruyVan.setInt(2,facilityId);
   try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
    if(!ketQuaTruyVan.next())return Optional.empty();
    Map<Integer,String> cacNguoiThu=new HashMap<>();
    try(var cacTen=phienMuonKetNoi.connection().prepareStatement("SELECT DISTINCT n.id,n.ho+N' '+n.ten name FROM PhieuThu pt JOIN HoaDon h ON h.id=pt.maHoaDon JOIN NhanVien n ON n.id=pt.nguoiThu WHERE h.maLuotKham=? AND h.maCoSo=? AND h.isDeleted=0 AND pt.isDeleted=0")){
     cacTen.setInt(1,visitId);cacTen.setInt(2,facilityId);try(var cacDong=cacTen.executeQuery()){while(cacDong.next())cacNguoiThu.put(cacDong.getInt(1),cacDong.getString(2));}
    }
    var sinh=ketQuaTruyVan.getDate("ngaySinh");var daNhapVien=ketQuaTruyVan.getTimestamp("thoiGianTiepNhan");var discharged=ketQuaTruyVan.getTimestamp("thoiGianKetThucKham");var bhytExp=ketQuaTruyVan.getDate("bhytExpiry");
    return Optional.of(new ThongTin(ketQuaTruyVan.getString("maBenhNhanFormat"),ketQuaTruyVan.getString("patientName"),sinh==null?null:sinh.toLocalDate(),ketQuaTruyVan.getString("gioiTinh"),ketQuaTruyVan.getString("diaChi"),ketQuaTruyVan.getString("dienThoai"),ketQuaTruyVan.getString("tenKhoa"),ketQuaTruyVan.getString("tenPhong"),ketQuaTruyVan.getString("doiTuongKham"),ketQuaTruyVan.getString("trangThai"),daNhapVien==null?null:daNhapVien.toLocalDateTime(),discharged==null?null:discharged.toLocalDateTime(),Map.copyOf(cacNguoiThu),ketQuaTruyVan.getString("hinhThucDieuTri"),ketQuaTruyVan.getString("loaiDangKyKham"),ketQuaTruyVan.getString("bhytNumber"),bhytExp==null?null:bhytExp.toLocalDate(),ketQuaTruyVan.getString("diagnosis"),ketQuaTruyVan.getString("facilityName")));
   }
  }catch(SQLException ex){throw new IllegalStateException("Không thể tải thông tin viện phí.",ex);}
 }
}
