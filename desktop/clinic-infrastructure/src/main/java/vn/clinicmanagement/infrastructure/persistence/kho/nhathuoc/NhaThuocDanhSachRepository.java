package vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import java.sql.*;
import java.time.*;
import java.util.*;
public final class NhaThuocDanhSachRepository implements INhaThuocDanhSachRepository {
 private static final String KHO_TRUNG_TAM_CHO_DAT_HANG = "OUTER APPLY (SELECT TOP(1) destination.id,destination.tenKho FROM dbo.Kho destination "
  +"WHERE destination.maCoSo=d.maCoSo AND destination.isDeleted=0 AND destination.trangThai='HOAT_DONG' "
  +"AND destination.loaiKho IN ('KHO_TONG','TONG_HOP') ORDER BY CASE WHEN destination.loaiKho='KHO_TONG' THEN 0 ELSE 1 END,destination.id) central ";
 private static final String CHI_DINH_KHO_KET_HOP = "LEFT JOIN dbo.Kho k ON k.id=d.maKhoXuat AND k.maCoSo=d.maCoSo "
  +"AND (d.trangThai IN ('DA_XUAT_HET','HUY') OR (k.isDeleted=0 AND k.trangThai='HOAT_DONG')) ";
 private final JdbcConnectionProvider nguonKetNoiThanhVien;
 public NhaThuocDanhSachRepository(JdbcConnectionProvider connections){this.nguonKetNoiThanhVien=Objects.requireNonNull(connections);}
 @Override public java.util.OptionalInt getKhoCuaPhieu(String type,int documentId,int facilityId){
  String table; String warehouse;
  if ("NHAP_KHO".equals(type)){table="PhieuNhapKho";warehouse="maKho";}
  else if ("XUAT_KHO".equals(type)){table="PhieuXuatKho";warehouse="maKhoXuat";}
  else return java.util.OptionalInt.empty();
  String sql="SELECT k.id FROM dbo."+table+" p JOIN dbo.Kho k ON k.id=p."+warehouse+" WHERE p.id=? AND k.maCoSo=? AND k.isDeleted=0";
  try(var lease=nguonKetNoiThanhVien.acquire();var ps=lease.connection().prepareStatement(sql)){
   ps.setInt(1,documentId);ps.setInt(2,facilityId);try(var rows=ps.executeQuery()){return rows.next()?java.util.OptionalInt.of(rows.getInt(1)):java.util.OptionalInt.empty();}
  }catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được kho của phiếu.",ex);}
 }
 public List<Phieu> getDanhSachPhieu(int facilityId,LocalDateTime from,LocalDateTime to){
  return getDanhSachPhieu(facilityId,from,to,NgayLoc.NGAY_NHAP_XUAT);
 }
 @Override
 public List<Phieu> getDanhSachPhieu(int facilityId,LocalDateTime from,LocalDateTime to,NgayLoc dateField){
  List<Phieu> cacDong=new ArrayList<>();
  NgayLoc cheDo=dateField==null?NgayLoc.TONG_HOP:dateField;
  String inBoLoc=switch(cheDo){
   case NGAY_TAO -> "p.createdAt>=? AND p.createdAt<?";
   case NGAY_NHAP_XUAT -> "p.ngayNhap>=? AND p.ngayNhap<?";
   case TONG_HOP -> "((p.ngayNhap>=? AND p.ngayNhap<?) OR (p.createdAt>=? AND p.createdAt<?))";
  };
  String dauRaBoLoc=switch(cheDo){
   case NGAY_TAO -> "p.createdAt>=? AND p.createdAt<?";
   case NGAY_NHAP_XUAT -> "p.ngayXuat>=? AND p.ngayXuat<?";
   case TONG_HOP -> "((p.ngayXuat>=? AND p.ngayXuat<?) OR (p.createdAt>=? AND p.createdAt<?))";
  };
  String sql="SELECT p.id,'NHAP_KHO' type,p.soPhieuNhap code,CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThai END status,p.createdAt,p.ngayNhap date,p.deletedAt,ISNULL(n.ho+N' '+n.ten,N'') cancelledBy,k.id warehouseId,k.tenKho warehouse,N'' destination,N'Nhập nhà cung cấp' detailType,p.tongTien FROM PhieuNhapKho p JOIN Kho k ON k.id=p.maKho LEFT JOIN NhanVien n ON n.id=p.deletedBy WHERE k.maCoSo=? AND k.isDeleted=0 AND "+inBoLoc+" "
   +"UNION ALL SELECT p.id,'XUAT_KHO',p.soPhieuXuat,CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThaiNoiBo END,p.createdAt,p.ngayXuat,p.deletedAt,ISNULL(n.ho+N' '+n.ten,N''),k.id,k.tenKho,ISNULL(d.tenKho,N''),CASE WHEN p.maDonThuoc IS NOT NULL AND p.loaiXuat='BAN_THUOC' THEN 'XUAT_DON' ELSE p.loaiXuat END,p.tongTien FROM PhieuXuatKho p JOIN Kho k ON k.id=p.maKhoXuat LEFT JOIN Kho d ON d.id=p.maKhoNhan LEFT JOIN NhanVien n ON n.id=p.deletedBy WHERE k.maCoSo=? AND k.isDeleted=0 AND "+dauRaBoLoc+" ORDER BY date DESC,id DESC";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   int idx=1;
   Timestamp f=Timestamp.valueOf(from),t=Timestamp.valueOf(to);
   lenhTruyVan.setInt(idx++,facilityId);lenhTruyVan.setTimestamp(idx++,f);lenhTruyVan.setTimestamp(idx++,t);
   if(cheDo==NgayLoc.TONG_HOP){lenhTruyVan.setTimestamp(idx++,f);lenhTruyVan.setTimestamp(idx++,t);}
   lenhTruyVan.setInt(idx++,facilityId);lenhTruyVan.setTimestamp(idx++,f);lenhTruyVan.setTimestamp(idx++,t);
   if(cheDo==NgayLoc.TONG_HOP){lenhTruyVan.setTimestamp(idx++,f);lenhTruyVan.setTimestamp(idx++,t);}
   try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())cacDong.add(new Phieu(ketQuaTruyVan.getInt("id"),ketQuaTruyVan.getString("type"),ketQuaTruyVan.getString("code"),ketQuaTruyVan.getString("status"),time(ketQuaTruyVan,"createdAt"),time(ketQuaTruyVan,"date"),time(ketQuaTruyVan,"deletedAt"),ketQuaTruyVan.getString("cancelledBy"),ketQuaTruyVan.getInt("warehouseId"),ketQuaTruyVan.getString("warehouse"),ketQuaTruyVan.getString("destination"),ketQuaTruyVan.getString("detailType"),ketQuaTruyVan.getBigDecimal("tongTien")));}
   return List.copyOf(cacDong);
  }catch(SQLException ex){throw new IllegalStateException("Không thể tải phiếu kho từ CSDL.",ex);}
 }
 public Bang getDanhSachGiaoDichThuocVatTu(DanhSach type,int facilityId,Integer warehouseId,LocalDateTime from,LocalDateTime to){
  if(type==DanhSach.PHIEU_XUAT_LE){
   var cacDong=getDanhSachPhieu(facilityId,from,to).stream().filter(p->"XUAT_KHO".equals(p.loai())&&("BAN_THUOC".equals(p.loaiChiTiet())||"XUAT_LE".equals(p.loaiChiTiet())))
    .filter(p->warehouseId==null||p.idKho()==warehouseId).map(p->List.<Object>of(p.ma(),p.ngay(),p.kho(),p.thoiDiemHuy()!=null?"Đã hủy":p.trangThai(),p.soTien())).toList();
   return new Bang(List.of("Mã phiếu","Ngày xuất","Kho thuốc","Trạng thái","Tổng tiền"),cacDong);
  }
  boolean duTru=type==DanhSach.DU_TRU_THUOC;
  String sql=duTru
   ?"SELECT k.tenKho,i.maItem,i.tenItem,i.donViCoBan,ISNULL(SUM(CASE WHEN t.hanSuDung>=CAST(GETDATE() AS DATE) THEN t.soLuongTon ELSE 0 END),0) available,i.tonToiThieu FROM Kho k CROSS JOIN Item i LEFT JOIN TonKho t ON t.maKho=k.id AND t.maItem=i.id AND t.isDeleted=0 WHERE k.maCoSo=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND i.isDeleted=0 AND i.hoatDong=1 AND i.loaiItem='THUOC' AND (? IS NULL OR k.id=?) GROUP BY k.id,k.tenKho,i.maItem,i.tenItem,i.donViCoBan,i.tonToiThieu HAVING ISNULL(SUM(CASE WHEN t.hanSuDung>=CAST(GETDATE() AS DATE) THEN t.soLuongTon ELSE 0 END),0)<i.tonToiThieu ORDER BY k.tenKho,i.tenItem"
   :"SELECT k.tenKho,i.maItem,i.tenItem,i.donViCoBan,t.soLo,t.hanSuDung,t.soLuongTon,t.giaNhap,t.giaBan FROM TonKho t JOIN Kho k ON k.id=t.maKho JOIN Item i ON i.id=t.maItem WHERE k.maCoSo=? AND k.isDeleted=0 AND t.isDeleted=0 AND i.isDeleted=0 AND i.loaiItem='THUOC' AND (? IS NULL OR k.id=?) ORDER BY k.tenKho,i.tenItem,t.hanSuDung";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   lenhTruyVan.setInt(1,facilityId);lenhTruyVan.setObject(2,warehouseId,Types.INTEGER);lenhTruyVan.setObject(3,warehouseId,Types.INTEGER);
   List<List<Object>> cacDong=new ArrayList<>();try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()){
    if(duTru){var khaDung=ketQuaTruyVan.getBigDecimal("available");var toiThieu=ketQuaTruyVan.getBigDecimal("tonToiThieu");cacDong.add(List.of(ketQuaTruyVan.getString(1),ketQuaTruyVan.getString(2),ketQuaTruyVan.getString(3),ketQuaTruyVan.getString(4),khaDung,toiThieu,toiThieu.subtract(khaDung).max(java.math.BigDecimal.ZERO)));}
    else cacDong.add(List.of(ketQuaTruyVan.getString(1),ketQuaTruyVan.getString(2),ketQuaTruyVan.getString(3),ketQuaTruyVan.getString(4),ketQuaTruyVan.getString(5),ketQuaTruyVan.getDate(6),ketQuaTruyVan.getBigDecimal(7),ketQuaTruyVan.getBigDecimal(8),ketQuaTruyVan.getBigDecimal(9)));
   }}return new Bang(duTru?List.of("Kho thuốc","Mã thuốc","Tên thuốc","Đơn vị","Tồn khả dụng","Tồn tối thiểu","Đề nghị bổ sung"):List.of("Kho thuốc","Mã thuốc","Tên thuốc","Đơn vị","Số lô","Hạn dùng","Tồn kho","Giá nhập","Giá bán"),cacDong);
  }catch(SQLException ex){throw new IllegalStateException("Không thể tải danh sách thuốc từ CSDL.",ex);}
 }
 @Override
 public List<Thuoc> getDanhMucThuoc(int facilityId,Integer warehouseId){
  String sql="SELECT i.id,i.version,i.maItem,i.tenItem,i.hoatChat,i.hamLuong,i.donViCoBan,i.maTuongDuong,i.nhomThuoc,i.nongDo,i.theTich,i.thuocBHYT,i.maDanhMucYHCT,s.tenKho,s.soLo,s.hanSuDung,ISNULL(s.soLuongTon,0) stock FROM Item i "
   +"LEFT JOIN (SELECT t.maItem,k.tenKho,t.soLo,t.hanSuDung,t.soLuongTon FROM TonKho t JOIN Kho k ON k.id=t.maKho WHERE k.maCoSo=? AND k.isDeleted=0 AND t.isDeleted=0 AND (? IS NULL OR k.id=?)) s ON s.maItem=i.id "
   +"WHERE i.isDeleted=0 AND i.loaiItem='THUOC' AND EXISTS(SELECT 1 FROM Kho k WHERE k.maCoSo=? AND k.isDeleted=0 AND (? IS NULL OR k.id=?)) ORDER BY i.tenItem,i.maItem,s.hanSuDung";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   lenhTruyVan.setInt(1,facilityId);lenhTruyVan.setObject(2,warehouseId,Types.INTEGER);lenhTruyVan.setObject(3,warehouseId,Types.INTEGER);
   lenhTruyVan.setInt(4,facilityId);lenhTruyVan.setObject(5,warehouseId,Types.INTEGER);lenhTruyVan.setObject(6,warehouseId,Types.INTEGER);
   List<Thuoc> ketQua=new ArrayList<>();try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()){
    var hanDung=ketQuaTruyVan.getDate("hanSuDung");Boolean coBaoHiem=(Boolean)ketQuaTruyVan.getObject("thuocBHYT");
    ketQua.add(new Thuoc(ketQuaTruyVan.getInt("id"),ketQuaTruyVan.getLong("version"),text(ketQuaTruyVan,"maItem"),text(ketQuaTruyVan,"maTuongDuong"),text(ketQuaTruyVan,"tenItem"),text(ketQuaTruyVan,"hoatChat"),text(ketQuaTruyVan,"hamLuong"),text(ketQuaTruyVan,"nongDo"),text(ketQuaTruyVan,"theTich"),text(ketQuaTruyVan,"donViCoBan"),text(ketQuaTruyVan,"nhomThuoc"),coBaoHiem,text(ketQuaTruyVan,"maDanhMucYHCT"),text(ketQuaTruyVan,"tenKho"),text(ketQuaTruyVan,"soLo"),hanDung==null?null:hanDung.toLocalDate(),ketQuaTruyVan.getBigDecimal("stock")));
   }}return List.copyOf(ketQua);
  }catch(SQLException ex){throw new IllegalStateException("Không thể tải danh mục thuốc từ CSDL.",ex);}
 }
 @Override
 public void saveThongTinThuoc(Thuoc drug,int facilityId,Integer warehouseId,int employeeId){
  String sql="UPDATE Item SET maTuongDuong=?,nhomThuoc=?,nongDo=?,theTich=?,thuocBHYT=?,maDanhMucYHCT=?,updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1 WHERE id=? AND version=? AND isDeleted=0 AND loaiItem='THUOC' AND EXISTS(SELECT 1 FROM Kho k WHERE k.maCoSo=? AND k.isDeleted=0 AND (? IS NULL OR k.id=?))";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   lenhTruyVan.setString(1,drug.maTuongDuong());lenhTruyVan.setString(2,drug.nhom());lenhTruyVan.setString(3,drug.nongDo());lenhTruyVan.setString(4,drug.theTich());lenhTruyVan.setObject(5,drug.duocBaoHiem(),Types.BIT);lenhTruyVan.setString(6,drug.maTruyenThong());lenhTruyVan.setInt(7,employeeId);lenhTruyVan.setInt(8,drug.id());lenhTruyVan.setLong(9,drug.phienBan());lenhTruyVan.setInt(10,facilityId);lenhTruyVan.setObject(11,warehouseId,Types.INTEGER);lenhTruyVan.setObject(12,warehouseId,Types.INTEGER);
   if(lenhTruyVan.executeUpdate()!=1)throw new IllegalStateException("Thuốc đã thay đổi hoặc không thuộc phạm vi truy cập. Vui lòng làm mới.");
  }catch(SQLException ex){throw new IllegalStateException("Không thể lưu thông tin danh mục thuốc.",ex);}
 }
 @Override
 public void saveBieuMauThuoc(Thuoc drug,Map<String,String> fields,int facilityId,int employeeId){
  String xml=encodeBieuMau(fields);
  String sql="UPDATE Item SET maTuongDuong=?,nhomThuoc=?,nongDo=?,theTich=?,thuocBHYT=?,maDanhMucYHCT=?,thongTinThuoc=?,"
   +"maThuocBHYT=?,donViSuDung=?,maHoatChat=?,duongDung=?,bietDuoc=?,maVach=?,maATC=?,maDuocQuocGia=?,"
   +"vatMua=?,canhBaoHSD=?,laKhangSinh=?,laThuocTanDuoc=?,laThuocKeDon=?,laViThuocYHCT=?,laChePhamYHCT=?,"
   +"updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1 WHERE id=? AND version=? AND isDeleted=0 AND loaiItem='THUOC' AND EXISTS(SELECT 1 FROM Kho WHERE maCoSo=? AND isDeleted=0)";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   int idx=bindBieuMauMoRong(lenhTruyVan,drug,fields,xml);
   lenhTruyVan.setInt(idx++,employeeId);lenhTruyVan.setInt(idx++,drug.id());lenhTruyVan.setLong(idx++,drug.phienBan());lenhTruyVan.setInt(idx,facilityId);
   if(lenhTruyVan.executeUpdate()!=1)throw new IllegalStateException("Thuốc đã thay đổi hoặc cơ sở không có kho hợp lệ.");
  }catch(SQLException ex){throw new IllegalStateException("Không thể lưu biểu mẫu thuốc.",ex);}
 }

 @Override
 public void updateBieuMauThuoc(int itemId,Thuoc drug,Map<String,String> fields,int facilityId,int employeeId){
  String xml=encodeBieuMau(fields);
  String sql="UPDATE Item SET maTuongDuong=?,nhomThuoc=?,nongDo=?,theTich=?,thuocBHYT=?,maDanhMucYHCT=?,thongTinThuoc=?,"
   +"maThuocBHYT=?,donViSuDung=?,maHoatChat=?,duongDung=?,bietDuoc=?,maVach=?,maATC=?,maDuocQuocGia=?,"
   +"vatMua=?,canhBaoHSD=?,laKhangSinh=?,laThuocTanDuoc=?,laThuocKeDon=?,laViThuocYHCT=?,laChePhamYHCT=?,"
   +"updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1 WHERE id=? AND isDeleted=0 AND loaiItem='THUOC' AND EXISTS(SELECT 1 FROM Kho WHERE maCoSo=? AND isDeleted=0)";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   int idx=bindBieuMauMoRong(lenhTruyVan,drug,fields,xml);
   lenhTruyVan.setInt(idx++,employeeId);lenhTruyVan.setInt(idx++,itemId);lenhTruyVan.setInt(idx,facilityId);
   if(lenhTruyVan.executeUpdate()!=1)throw new IllegalStateException("Không thể cập nhật biểu mẫu thuốc.");
  }catch(SQLException ex){throw new IllegalStateException("Không thể lưu biểu mẫu thuốc.",ex);}
 }

 private static String encodeBieuMau(Map<String,String> fields){
  java.util.Properties cacGiaTri=new java.util.Properties();cacGiaTri.putAll(fields);
  try(var bytes=new java.io.ByteArrayOutputStream()){cacGiaTri.storeToXML(bytes,"Thông tin bổ sung danh mục thuốc",java.nio.charset.StandardCharsets.UTF_8);return bytes.toString(java.nio.charset.StandardCharsets.UTF_8);}
  catch(java.io.IOException ex){throw new IllegalStateException("Không thể chuẩn bị dữ liệu thuốc.",ex);}
 }

 private static int bindBieuMauMoRong(PreparedStatement ps,Thuoc drug,Map<String,String> fields,String xml)throws SQLException{
  int idx=1;
  ps.setString(idx++,drug.maTuongDuong());
  ps.setString(idx++,drug.nhom());
  ps.setString(idx++,drug.nongDo());
  ps.setString(idx++,drug.theTich());
  ps.setObject(idx++,drug.duocBaoHiem(),Types.BIT);
  ps.setString(idx++,drug.maTruyenThong());
  ps.setString(idx++,xml);
  ps.setString(idx++,fields.getOrDefault("maThuocBHYT",""));
  ps.setString(idx++,fields.getOrDefault("donViSuDung",""));
  ps.setString(idx++,fields.getOrDefault("maHoatChat",""));
  ps.setString(idx++,fields.getOrDefault("duongDung",""));
  ps.setString(idx++,fields.getOrDefault("bietDuoc",""));
  ps.setString(idx++,fields.getOrDefault("maVach",""));
  ps.setString(idx++,fields.getOrDefault("maATC",""));
  ps.setString(idx++,fields.getOrDefault("maDuocQuocGia",""));
  ps.setBigDecimal(idx++,parseDecimalOrZero(fields.get("vatMua")));
  ps.setInt(idx++,parseIntOrZero(fields.get("canhBaoHSD")));
  ps.setBoolean(idx++,Boolean.parseBoolean(fields.get("khangSinh")));
  ps.setBoolean(idx++,Boolean.parseBoolean(fields.get("tanDuoc")));
  ps.setBoolean(idx++,Boolean.parseBoolean(fields.get("keDon")));
  ps.setBoolean(idx++,Boolean.parseBoolean(fields.get("viThuocYHCT")));
  ps.setBoolean(idx++,Boolean.parseBoolean(fields.get("chePhamYHCT")));
  return idx;
 }

 private static java.math.BigDecimal parseDecimalOrZero(String s){
  if(s==null||s.isBlank())return java.math.BigDecimal.ZERO;
  try{return new java.math.BigDecimal(s.trim());}catch(NumberFormatException ignored){return java.math.BigDecimal.ZERO;}
 }

 private static int parseIntOrZero(String s){
  if(s==null||s.isBlank())return 0;
  try{return Integer.parseInt(s.trim());}catch(NumberFormatException ignored){return 0;}
 }

 @Override
 public Map<String,String> getDuLieuThuocDayDu(int itemId,int facilityId){
  String sql="SELECT maItem,tenItem,hoatChat,hamLuong,donViCoBan,quyCachDongGoi,giaNhapMacDinh,giaBanMacDinh,"
   +"tonToiThieu,nuocSanXuat,hangSanXuat,soDangKy,hoatDong,maTuongDuong,nhomThuoc,nongDo,theTich,thuocBHYT,maDanhMucYHCT,thongTinThuoc,"
   +"maThuocBHYT,donViSuDung,maHoatChat,duongDung,bietDuoc,maVach,maATC,maDuocQuocGia,"
   +"vatMua,canhBaoHSD,laKhangSinh,laThuocTanDuoc,laThuocKeDon,laViThuocYHCT,laChePhamYHCT "
   +"FROM Item WHERE id=? AND isDeleted=0 AND EXISTS(SELECT 1 FROM Kho WHERE maCoSo=? AND isDeleted=0)";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   lenhTruyVan.setInt(1,itemId);lenhTruyVan.setInt(2,facilityId);
   try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
    if(!ketQuaTruyVan.next())return Map.of();
    Map<String,String> ketQua=new LinkedHashMap<>(giaiMaBieuMauThuoc(ketQuaTruyVan.getString("thongTinThuoc")));
    ketQua.put("maThuoc",text(ketQuaTruyVan,"maItem"));
    ketQua.put("tenThuoc",text(ketQuaTruyVan,"tenItem"));
    ketQua.put("tenHoatChat",text(ketQuaTruyVan,"hoatChat"));
    ketQua.put("hamLuong",text(ketQuaTruyVan,"hamLuong"));
    ketQua.put("donViTinh",text(ketQuaTruyVan,"donViCoBan"));
    ketQua.put("quyCach",text(ketQuaTruyVan,"quyCachDongGoi"));
    ketQua.put("giaMua",money(ketQuaTruyVan,"giaNhapMacDinh").stripTrailingZeros().toPlainString());
    ketQua.put("giaBan",money(ketQuaTruyVan,"giaBanMacDinh").stripTrailingZeros().toPlainString());
    ketQua.put("canhBaoTon",money(ketQuaTruyVan,"tonToiThieu").stripTrailingZeros().toPlainString());
    ketQua.put("nuocSanXuat",text(ketQuaTruyVan,"nuocSanXuat"));
    ketQua.put("hangSanXuat",text(ketQuaTruyVan,"hangSanXuat"));
    ketQua.put("soDangKy",text(ketQuaTruyVan,"soDangKy"));
    ketQua.put("khoa",Boolean.toString(!ketQuaTruyVan.getBoolean("hoatDong")));
    ketQua.put("maTuongDuong",text(ketQuaTruyVan,"maTuongDuong"));
    ketQua.put("loaiDichVu",text(ketQuaTruyVan,"nhomThuoc"));
    ketQua.put("nongDo",text(ketQuaTruyVan,"nongDo"));
    ketQua.put("theTich",text(ketQuaTruyVan,"theTich"));
    Boolean baoHiem=(Boolean)ketQuaTruyVan.getObject("thuocBHYT");
    ketQua.put("nhomBHYT",baoHiem==null?"Chưa xác định":baoHiem?"Trong danh mục BHYT":"Ngoài danh mục BHYT");
    ketQua.put("maDanhMucYHCT",text(ketQuaTruyVan,"maDanhMucYHCT"));
    putIfNotBlankOrDefault(ketQua,"maThuocBHYT",text(ketQuaTruyVan,"maThuocBHYT"));
    putIfNotBlankOrDefault(ketQua,"donViSuDung",text(ketQuaTruyVan,"donViSuDung"));
    putIfNotBlankOrDefault(ketQua,"maHoatChat",text(ketQuaTruyVan,"maHoatChat"));
    putIfNotBlankOrDefault(ketQua,"duongDung",text(ketQuaTruyVan,"duongDung"));
    putIfNotBlankOrDefault(ketQua,"bietDuoc",text(ketQuaTruyVan,"bietDuoc"));
    putIfNotBlankOrDefault(ketQua,"maVach",text(ketQuaTruyVan,"maVach"));
    putIfNotBlankOrDefault(ketQua,"maATC",text(ketQuaTruyVan,"maATC"));
    putIfNotBlankOrDefault(ketQua,"maDuocQuocGia",text(ketQuaTruyVan,"maDuocQuocGia"));
    ketQua.put("vatMua",money(ketQuaTruyVan,"vatMua").stripTrailingZeros().toPlainString());
    ketQua.put("canhBaoHSD",Integer.toString(ketQuaTruyVan.getInt("canhBaoHSD")));
    ketQua.put("khangSinh",Boolean.toString(ketQuaTruyVan.getBoolean("laKhangSinh")));
    ketQua.put("tanDuoc",Boolean.toString(ketQuaTruyVan.getBoolean("laThuocTanDuoc")));
    ketQua.put("keDon",Boolean.toString(ketQuaTruyVan.getBoolean("laThuocKeDon")));
    ketQua.put("viThuocYHCT",Boolean.toString(ketQuaTruyVan.getBoolean("laViThuocYHCT")));
    ketQua.put("chePhamYHCT",Boolean.toString(ketQuaTruyVan.getBoolean("laChePhamYHCT")));
    return Map.copyOf(ketQua);
   }
  }catch(SQLException|java.io.IOException ex){throw new IllegalStateException("Không thể tải thông tin thuốc.",ex);}
 }

 private static void putIfNotBlankOrDefault(Map<String,String> target,String key,String dbVal){
  if(!dbVal.isBlank()||!target.containsKey(key))target.put(key,dbVal);
 }

 @Override
 public void updateTrangThaiThuoc(int itemId,boolean active,int facilityId,int employeeId){
  String sql="UPDATE Item SET hoatDong=?,updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1 "
   +"WHERE id=? AND isDeleted=0 AND loaiItem='THUOC' AND EXISTS(SELECT 1 FROM Kho WHERE maCoSo=? AND isDeleted=0)";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   lenhTruyVan.setBoolean(1,active);lenhTruyVan.setInt(2,employeeId);lenhTruyVan.setInt(3,itemId);lenhTruyVan.setInt(4,facilityId);
   if(lenhTruyVan.executeUpdate()!=1)throw new IllegalStateException("Không thể cập nhật trạng thái hoạt động của thuốc.");
  }catch(SQLException ex){throw new IllegalStateException("Không thể cập nhật trạng thái thuốc.",ex);}
 }

 @Override
 public TheKhoPhanTrang getTheKhoPhanTrang(int itemId,int facilityId,Integer warehouseId,int pageIndex,int pageSize){
  int safePage=Math.max(1,pageIndex);
  int safeSize=Math.max(1,Math.min(500,pageSize));
  int offset=(safePage-1)*safeSize;
  String where="FROM InventoryTransaction tx JOIN Kho k ON k.id=tx.maKho "
   +"WHERE tx.maItem=? AND k.maCoSo=? AND tx.isDeleted=0 AND (? IS NULL OR k.id=?)";
  String countSql="SELECT COUNT(*) "+where;
  String dataSql="SELECT tx.thoiGian,k.tenKho,ISNULL(t.soLo,N'') soLo,tx.loaiGiaoDich,"
   +"tx.tonTruocKhiThayDoi,tx.soLuongThayDoi,tx.tonSauKhiThayDoi,ISNULL(tx.maChungTu,N'') maChungTu,"
   +"LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) actor "
   +"FROM InventoryTransaction tx JOIN Kho k ON k.id=tx.maKho "
   +"LEFT JOIN TonKho t ON t.id=tx.maTonKho LEFT JOIN NhanVien nv ON nv.id=tx.createdBy "
   +"WHERE tx.maItem=? AND k.maCoSo=? AND tx.isDeleted=0 AND (? IS NULL OR k.id=?) "
   +"ORDER BY tx.thoiGian DESC,tx.id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
   int total=0;
   try(var psCount=phienMuonKetNoi.connection().prepareStatement(countSql)){
    psCount.setInt(1,itemId);psCount.setInt(2,facilityId);psCount.setObject(3,warehouseId,Types.INTEGER);psCount.setObject(4,warehouseId,Types.INTEGER);
    try(var rs=psCount.executeQuery()){if(rs.next())total=rs.getInt(1);}
   }
   List<TheKhoDong> cacDong=new ArrayList<>();
   try(var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(dataSql)){
    lenhTruyVan.setInt(1,itemId);lenhTruyVan.setInt(2,facilityId);lenhTruyVan.setObject(3,warehouseId,Types.INTEGER);lenhTruyVan.setObject(4,warehouseId,Types.INTEGER);
    lenhTruyVan.setInt(5,offset);lenhTruyVan.setInt(6,safeSize);
    try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()){
     cacDong.add(new TheKhoDong(time(ketQuaTruyVan,"thoiGian"),text(ketQuaTruyVan,"tenKho"),text(ketQuaTruyVan,"soLo"),text(ketQuaTruyVan,"loaiGiaoDich"),
      money(ketQuaTruyVan,"tonTruocKhiThayDoi"),money(ketQuaTruyVan,"soLuongThayDoi"),money(ketQuaTruyVan,"tonSauKhiThayDoi"),
      text(ketQuaTruyVan,"maChungTu"),text(ketQuaTruyVan,"actor")));
    }}
   }
   return new TheKhoPhanTrang(List.copyOf(cacDong),total);
  }catch(SQLException ex){throw new IllegalStateException("Không thể tải thẻ kho phân trang từ CSDL.",ex);}
 }

 @Override
 public List<TheKhoDong> getTheKho(int itemId,int facilityId,Integer warehouseId){
  String sql="SELECT TOP 200 tx.thoiGian,k.tenKho,ISNULL(t.soLo,N'') soLo,tx.loaiGiaoDich,"
   +"tx.tonTruocKhiThayDoi,tx.soLuongThayDoi,tx.tonSauKhiThayDoi,ISNULL(tx.maChungTu,N'') maChungTu,"
   +"LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) actor "
   +"FROM InventoryTransaction tx JOIN Kho k ON k.id=tx.maKho "
   +"LEFT JOIN TonKho t ON t.id=tx.maTonKho LEFT JOIN NhanVien nv ON nv.id=tx.createdBy "
   +"WHERE tx.maItem=? AND k.maCoSo=? AND tx.isDeleted=0 AND (? IS NULL OR k.id=?) "
   +"ORDER BY tx.thoiGian DESC,tx.id DESC";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   lenhTruyVan.setInt(1,itemId);lenhTruyVan.setInt(2,facilityId);lenhTruyVan.setObject(3,warehouseId,Types.INTEGER);lenhTruyVan.setObject(4,warehouseId,Types.INTEGER);
   List<TheKhoDong> cacDong=new ArrayList<>();
   try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()){
    cacDong.add(new TheKhoDong(time(ketQuaTruyVan,"thoiGian"),text(ketQuaTruyVan,"tenKho"),text(ketQuaTruyVan,"soLo"),text(ketQuaTruyVan,"loaiGiaoDich"),
     money(ketQuaTruyVan,"tonTruocKhiThayDoi"),money(ketQuaTruyVan,"soLuongThayDoi"),money(ketQuaTruyVan,"tonSauKhiThayDoi"),
     text(ketQuaTruyVan,"maChungTu"),text(ketQuaTruyVan,"actor")));
   }}
   return List.copyOf(cacDong);
  }catch(SQLException ex){throw new IllegalStateException("Không thể tải thẻ kho từ CSDL.",ex);}
 }
 @Override
 public Map<String,String> getBieuMauThuoc(int itemId,int facilityId){
  String sql="SELECT thongTinThuoc FROM Item WHERE id=? AND isDeleted=0 AND EXISTS(SELECT 1 FROM Kho WHERE maCoSo=? AND isDeleted=0)";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   lenhTruyVan.setInt(1,itemId);lenhTruyVan.setInt(2,facilityId);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
    return ketQuaTruyVan.next()?giaiMaBieuMauThuoc(ketQuaTruyVan.getString(1)):Map.of();
   }
  }catch(SQLException|java.io.IOException ex){throw new IllegalStateException("Không thể tải biểu mẫu thuốc.",ex);}
 }
 @Override
 public List<DonThuocChoCap> getDanhSachDonThuoc(int facilityId,LocalDateTime from,LocalDateTime to){
  return getDanhSachDonThuoc(facilityId,from,to,NgayLoc.NGAY_NHAP_XUAT);
 }
 @Override
 public List<DonThuocChoCap> getDanhSachDonThuoc(int facilityId,LocalDateTime from,LocalDateTime to,NgayLoc dateField){
  NgayLoc cheDo=dateField==null?NgayLoc.TONG_HOP:dateField;
  String ngayBoLoc=switch(cheDo){
   case NGAY_TAO -> "d.createdAt>=? AND d.createdAt<?";
   case NGAY_NHAP_XUAT -> "d.ngayKe>=? AND d.ngayKe<?";
   case TONG_HOP -> "((d.ngayKe>=? AND d.ngayKe<?) OR (d.createdAt>=? AND d.createdAt<?))";
  };
  String sql="SELECT d.id,CONCAT('DT-',d.id) code,d.trangThai,d.createdAt,d.ngayKe,COALESCE(k.id,central.id) maKhoXuat,"
   +"COALESCE(k.tenKho,central.tenKho,N'Chưa có Kho Tổng') warehouse,"
   +"LTRIM(RTRIM(CONCAT(ISNULL(bn.ho,N''),N' ',ISNULL(bn.ten,N'')))) patientName,"
   +"LTRIM(RTRIM(CONCAT(ISNULL(bs.ho,N''),N' ',ISNULL(bs.ten,N'')))) doctorName,"
   +"CONCAT('LK-',d.maLuotKham) visitCode,ISNULL(d.ghiChu,N'') note,"
   +"ISNULL((SELECT SUM(c.soLuongKe*c.donGiaKe) FROM ChiTietDonThuoc c WHERE c.maDonThuoc=d.id AND c.isDeleted=0),0) totalAmount,"
   +"CASE WHEN EXISTS(SELECT 1 FROM HoaDon h WHERE h.maLuotKham=d.maLuotKham AND h.isDeleted=0 AND h.trangThai<>'DA_HUY' AND h.daThanhToan>=h.soTienBenhNhanChiTra) THEN 1 ELSE 0 END isPaid "
   +"FROM DonThuoc d JOIN LuotKham lk ON lk.id=d.maLuotKham JOIN BenhNhan bn ON bn.id=lk.maBenhNhan "
   +"LEFT JOIN NhanVien bs ON bs.id=d.maBacSi "+CHI_DINH_KHO_KET_HOP+KHO_TRUNG_TAM_CHO_DAT_HANG
   +"WHERE d.maCoSo=? AND d.isDeleted=0 AND "+ngayBoLoc+" "
   +"AND NOT EXISTS(SELECT 1 FROM PhieuXuatKho px WHERE px.maDonThuoc=d.id AND px.isDeleted=0) "
   +"ORDER BY d.ngayKe DESC,d.id DESC";
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   Timestamp f=Timestamp.valueOf(from),t=Timestamp.valueOf(to);
   lenhTruyVan.setInt(1,facilityId);lenhTruyVan.setTimestamp(2,f);lenhTruyVan.setTimestamp(3,t);
   if(cheDo==NgayLoc.TONG_HOP){lenhTruyVan.setTimestamp(4,f);lenhTruyVan.setTimestamp(5,t);}
   List<DonThuocChoCap> cacDong=new ArrayList<>();
   try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()){
    cacDong.add(new DonThuocChoCap(ketQuaTruyVan.getInt("id"),ketQuaTruyVan.getString("code"),ketQuaTruyVan.getString("trangThai"),
     time(ketQuaTruyVan,"createdAt"),time(ketQuaTruyVan,"ngayKe"),(Integer)ketQuaTruyVan.getObject("maKhoXuat"),
     text(ketQuaTruyVan,"warehouse"),text(ketQuaTruyVan,"patientName"),text(ketQuaTruyVan,"doctorName"),
     text(ketQuaTruyVan,"visitCode"),ketQuaTruyVan.getBigDecimal("totalAmount"),ketQuaTruyVan.getInt("isPaid")==1,text(ketQuaTruyVan,"note")));
   }}
   return List.copyOf(cacDong);
  }catch(SQLException ex){throw new IllegalStateException("Không thể tải đơn thuốc chờ cấp phát từ CSDL.",ex);}
 }

 @Override
 public List<PhieuChiTietDong> getChiTietPhieu(String ticketType,int ticketId,int facilityId){
  if(ticketId<=0 || ticketType==null)return List.of();
  String sql=switch(ticketType){
   case "NHAP_KHO" ->
    "SELECT i.maItem,i.tenItem,i.donViCoBan,c.soLo,c.hanSuDung,c.soLuong,c.giaNhap price,(c.soLuong*c.giaNhap) amount "
    +"FROM ChiTietNhapKho c JOIN PhieuNhapKho p ON p.id=c.maPhieuNhap JOIN Kho k ON k.id=p.maKho JOIN Item i ON i.id=c.maItem "
    +"WHERE p.id=? AND k.maCoSo=? AND c.isDeleted=0 ORDER BY c.id";
   case "XUAT_KHO" ->
    "SELECT i.maItem,i.tenItem,i.donViCoBan,ISNULL(t.soLo,N'') soLo,t.hanSuDung,c.soLuong,c.donGia price,"
    +"ISNULL(c.thanhTienBanLe,c.soLuong*c.donGia) amount "
    +"FROM ChiTietXuatKho c JOIN PhieuXuatKho p ON p.id=c.maPhieuXuat JOIN Kho k ON k.id=p.maKhoXuat "
    +"JOIN Item i ON i.id=c.maItem LEFT JOIN TonKho t ON t.id=c.maTonKho "
    +"WHERE p.id=? AND k.maCoSo=? AND c.isDeleted=0 ORDER BY c.id";
   case "DON_THUOC" ->
    "SELECT i.maItem,i.tenItem,i.donViCoBan,N'' soLo,CAST(NULL AS DATE) hanSuDung,c.soLuongKe soLuong,c.donGiaKe price,"
    +"(c.soLuongKe*c.donGiaKe) amount "
    +"FROM ChiTietDonThuoc c JOIN DonThuoc d ON d.id=c.maDonThuoc JOIN Item i ON i.id=c.maItem "
    +"WHERE d.id=? AND d.maCoSo=? AND c.isDeleted=0 ORDER BY c.id";
   default -> null;
  };
  if(sql==null)return List.of();
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
   lenhTruyVan.setInt(1,ticketId);lenhTruyVan.setInt(2,facilityId);
   List<PhieuChiTietDong> cacDong=new ArrayList<>();
   try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()){
    var exp=ketQuaTruyVan.getDate("hanSuDung");
    cacDong.add(new PhieuChiTietDong(text(ketQuaTruyVan,"maItem"),text(ketQuaTruyVan,"tenItem"),text(ketQuaTruyVan,"donViCoBan"),
     text(ketQuaTruyVan,"soLo"),exp==null?null:exp.toLocalDate(),ketQuaTruyVan.getBigDecimal("soLuong"),
     ketQuaTruyVan.getBigDecimal("price"),ketQuaTruyVan.getBigDecimal("amount")));
   }}
   return List.copyOf(cacDong);
  }catch(SQLException ex){throw new IllegalStateException("Không thể tải chi tiết phiếu từ CSDL.",ex);}
 }

 @Override
 public Optional<PhieuChiTietDayDu> getChiTietDayDuPhieu(String ticketType,int ticketId,int facilityId){
  if(ticketId<=0 || ticketType==null)return Optional.empty();
  try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
   Connection c=phienMuonKetNoi.connection();
   return switch(ticketType){
    case "DON_THUOC" -> getDayDuChiTietDonThuoc(c,ticketId,facilityId);
    case "XUAT_KHO" -> getDayDuChiTietPhieuXuat(c,ticketId,facilityId);
    case "NHAP_KHO" -> getDayDuChiTietPhieuNhap(c,ticketId,facilityId);
    default -> Optional.empty();
   };
  }catch(SQLException ex){throw new IllegalStateException("Không thể tải đầy đủ chi tiết phiếu từ CSDL.",ex);}
 }

 private Optional<PhieuChiTietDayDu> getDayDuChiTietDonThuoc(Connection c,int id,int facilityId)throws SQLException{
  String hSql="SELECT d.id,CONCAT('DT-',d.id) code,d.trangThai,d.createdAt,d.ngayKe,d.ngayCapThuoc,"
   +"COALESCE(k.id,central.id) whId,COALESCE(k.tenKho,central.tenKho,N'Chưa có Kho Tổng') warehouse,"
   +"LTRIM(RTRIM(CONCAT(ISNULL(bn.ho,N''),N' ',ISNULL(bn.ten,N'')))) patientName,"
   +"LTRIM(RTRIM(CONCAT(ISNULL(bs.ho,N''),N' ',ISNULL(bs.ten,N'')))) doctorName,"
   +"LTRIM(RTRIM(CONCAT(ISNULL(nc.ho,N''),N' ',ISNULL(nc.ten,N'')))) dispenserName,"
   +"(SELECT TOP 1 h.daThanhToan FROM HoaDon h WHERE h.maLuotKham=d.maLuotKham AND h.isDeleted=0 ORDER BY h.id DESC) paidAmt,"
   +"(SELECT TOP 1 h.soTienBenhNhanChiTra FROM HoaDon h WHERE h.maLuotKham=d.maLuotKham AND h.isDeleted=0 ORDER BY h.id DESC) copayAmt,"
   +"(SELECT TOP 1 pt.ngayThu FROM HoaDon h JOIN PhieuThu pt ON pt.maHoaDon=h.id WHERE h.maLuotKham=d.maLuotKham AND h.isDeleted=0 AND pt.isDeleted=0 ORDER BY pt.id DESC) paidAt,"
   +"(SELECT TOP 1 LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) FROM HoaDon h JOIN PhieuThu pt ON pt.maHoaDon=h.id JOIN NhanVien nv ON nv.id=pt.nguoiThu WHERE h.maLuotKham=d.maLuotKham AND h.isDeleted=0 AND pt.isDeleted=0 ORDER BY pt.id DESC) paidBy "
   +"FROM DonThuoc d JOIN LuotKham lk ON lk.id=d.maLuotKham JOIN BenhNhan bn ON bn.id=lk.maBenhNhan "
   +"LEFT JOIN NhanVien bs ON bs.id=d.maBacSi LEFT JOIN NhanVien nc ON nc.id=d.maNguoiCapThuoc "
   +CHI_DINH_KHO_KET_HOP+KHO_TRUNG_TAM_CHO_DAT_HANG+"WHERE d.id=? AND d.maCoSo=? AND d.isDeleted=0";
  try(var lenhTruyVan=c.prepareStatement(hSql)){
   lenhTruyVan.setInt(1,id);lenhTruyVan.setInt(2,facilityId);
   try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
    if(!ketQuaTruyVan.next())return Optional.empty();
    int whId=ketQuaTruyVan.getInt("whId");
    String lSql="SELECT i.maItem,i.tenItem,ISNULL(i.hoatChat,N'') hoatChat,i.donViCoBan,"
     +"ISNULL((SELECT SUM(t.soLuongTon) FROM TonKho t WHERE t.maKho=? AND t.maItem=c.maItem AND t.isDeleted=0 AND t.hanSuDung>=CAST(GETDATE() AS DATE)),0) stock,"
     +"c.soLuongKe,c.donGiaKe,(c.soLuongKe*c.donGiaKe) amt,ISNULL(i.soDangKy,N'') soDangKy "
     +"FROM ChiTietDonThuoc c JOIN Item i ON i.id=c.maItem WHERE c.maDonThuoc=? AND c.isDeleted=0 ORDER BY c.id";
    List<PhieuChiTietDongDayDu> cacDongChiTiet=new ArrayList<>();
    java.math.BigDecimal tong=java.math.BigDecimal.ZERO;
    try(var lps=c.prepareStatement(lSql)){
     lps.setInt(1,whId);lps.setInt(2,id);
     try(var lrs=lps.executeQuery()){while(lrs.next()){
      var soTien=money(lrs,"amt");tong=tong.add(soTien);
      cacDongChiTiet.add(new PhieuChiTietDongDayDu(text(lrs,"maItem"),text(lrs,"tenItem"),text(lrs,"hoatChat"),
       text(lrs,"donViCoBan"),money(lrs,"stock"),money(lrs,"soLuongKe"),money(lrs,"soLuongKe"),
       money(lrs,"donGiaKe"),soTien,text(lrs,"soDangKy"),"",null));
     }}
    }
    var paid=money(ketQuaTruyVan,"paidAmt");
    var copay=ketQuaTruyVan.getBigDecimal("copayAmt");
    var congNo=copay!=null?copay.subtract(paid).max(java.math.BigDecimal.ZERO):tong.subtract(paid).max(java.math.BigDecimal.ZERO);
    String st=text(ketQuaTruyVan,"trangThai");
    LocalDateTime created=time(ketQuaTruyVan,"ngayKe")!=null?time(ketQuaTruyVan,"ngayKe"):time(ketQuaTruyVan,"createdAt");
    LocalDateTime approved="DA_DUYET".equals(st)||"DA_XUAT_HET".equals(st)?created:null;
    String approvedBy=approved!=null?text(ketQuaTruyVan,"doctorName"):"";
    return Optional.of(new PhieuChiTietDayDu(text(ketQuaTruyVan,"code"),text(ketQuaTruyVan,"patientName"),st,created,
     text(ketQuaTruyVan,"doctorName"),approved,approvedBy,time(ketQuaTruyVan,"paidAt"),text(ketQuaTruyVan,"paidBy"),
     time(ketQuaTruyVan,"ngayCapThuoc"),text(ketQuaTruyVan,"dispenserName"),text(ketQuaTruyVan,"warehouse"),tong,paid,congNo,cacDongChiTiet));
   }
  }
 }

 private Optional<PhieuChiTietDayDu> getDayDuChiTietPhieuXuat(Connection c,int id,int facilityId)throws SQLException{
  String hSql="SELECT p.id,p.soPhieuXuat code,CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThaiNoiBo END status,"
   +"p.createdAt,p.ngayXuat,p.tongTien,k.id whId,k.tenKho warehouse,p.maDonThuoc,"
   +"CASE WHEN p.loaiXuat='CHUYEN_KHO' THEN ISNULL(d.tenKho,N'') ELSE ISNULL(p.tenKhachLe,N'') END guestName,"
   +"LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) actorName "
   +"FROM PhieuXuatKho p JOIN Kho k ON k.id=p.maKhoXuat LEFT JOIN Kho d ON d.id=p.maKhoNhan AND d.maCoSo=k.maCoSo "
   +"LEFT JOIN NhanVien nv ON nv.id=p.createdBy "
   +"WHERE p.id=? AND k.maCoSo=?";
  try(var lenhTruyVan=c.prepareStatement(hSql)){
   lenhTruyVan.setInt(1,id);lenhTruyVan.setInt(2,facilityId);
   try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
    if(!ketQuaTruyVan.next())return Optional.empty();
    int whId=ketQuaTruyVan.getInt("whId");
    String lSql="SELECT i.maItem,i.tenItem,ISNULL(i.hoatChat,N'') hoatChat,i.donViCoBan,"
     +"ISNULL((SELECT SUM(tk.soLuongTon) FROM TonKho tk WHERE tk.maKho=? AND tk.maItem=c.maItem AND tk.isDeleted=0 AND tk.hanSuDung>=CAST(GETDATE() AS DATE)),0) stock,"
     +"c.soLuong,c.donGia,ISNULL(c.thanhTienBanLe,c.soLuong*c.donGia) amt,ISNULL(i.soDangKy,N'') soDangKy,ISNULL(t.soLo,N'') soLo,t.hanSuDung "
     +"FROM ChiTietXuatKho c JOIN Item i ON i.id=c.maItem LEFT JOIN TonKho t ON t.id=c.maTonKho WHERE c.maPhieuXuat=? AND c.isDeleted=0 ORDER BY c.id";
    List<PhieuChiTietDongDayDu> cacDongChiTiet=new ArrayList<>();
    try(var lps=c.prepareStatement(lSql)){
     lps.setInt(1,whId);lps.setInt(2,id);
     try(var lrs=lps.executeQuery()){while(lrs.next()){
      var exp=lrs.getDate("hanSuDung");
      cacDongChiTiet.add(new PhieuChiTietDongDayDu(text(lrs,"maItem"),text(lrs,"tenItem"),text(lrs,"hoatChat"),
       text(lrs,"donViCoBan"),money(lrs,"stock"),money(lrs,"soLuong"),money(lrs,"soLuong"),
       money(lrs,"donGia"),money(lrs,"amt"),text(lrs,"soDangKy"),text(lrs,"soLo"),exp==null?null:exp.toLocalDate()));
     }}
    }
    if(cacDongChiTiet.isEmpty()){
     String sqlTuTruc="SELECT i.maItem,i.tenItem,ISNULL(i.hoatChat,N'') hoatChat,i.donViCoBan,"
      +"ISNULL((SELECT SUM(tk.soLuongTon) FROM TonKho tk WHERE tk.maKho=? AND tk.maItem=d.maItem AND tk.isDeleted=0 AND tk.hanSuDung>=CAST(GETDATE() AS DATE)),0) stock,"
      +"d.soLuongYeuCau,ISNULL(d.soLuongDuyet,0) soLuongDuyet,ISNULL(i.giaNhapMacDinh,0) donGia,"
      +"ISNULL(d.soLuongYeuCau,0)*ISNULL(i.giaNhapMacDinh,0) amt,ISNULL(i.soDangKy,N'') soDangKy "
      +"FROM dbo.TuTrucChuyenKhoDong d JOIN Item i ON i.id=d.maItem WHERE d.maPhieuXuat=? ORDER BY d.id";
     try(var cps=c.prepareStatement(sqlTuTruc)){
      cps.setInt(1,whId);cps.setInt(2,id);
      try(var crs=cps.executeQuery()){while(crs.next()){
       cacDongChiTiet.add(new PhieuChiTietDongDayDu(text(crs,"maItem"),text(crs,"tenItem"),text(crs,"hoatChat"),
        text(crs,"donViCoBan"),money(crs,"stock"),money(crs,"soLuongYeuCau"),money(crs,"soLuongDuyet"),
        money(crs,"donGia"),money(crs,"amt"),text(crs,"soDangKy"),"",null));
      }}
     }
    }
    var tong=money(ketQuaTruyVan,"tongTien");
    String dich=text(ketQuaTruyVan,"guestName");
    if(dich.isBlank() && ketQuaTruyVan.getObject("maDonThuoc")!=null)dich="Đơn DT-"+ketQuaTruyVan.getInt("maDonThuoc");
    if(dich.isBlank())dich="Xuất kho";
    var created=time(ketQuaTruyVan,"createdAt");var issued=time(ketQuaTruyVan,"ngayXuat");
    return Optional.of(new PhieuChiTietDayDu(text(ketQuaTruyVan,"code"),dich,text(ketQuaTruyVan,"status"),created,text(ketQuaTruyVan,"actorName"),
     created,text(ketQuaTruyVan,"actorName"),issued,text(ketQuaTruyVan,"actorName"),issued,text(ketQuaTruyVan,"actorName"),
     text(ketQuaTruyVan,"warehouse"),tong,tong,java.math.BigDecimal.ZERO,cacDongChiTiet));
   }
  }
 }

 private Optional<PhieuChiTietDayDu> getDayDuChiTietPhieuNhap(Connection c,int id,int facilityId)throws SQLException{
  String hSql="SELECT p.id,p.soPhieuNhap code,CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThai END status,"
   +"p.createdAt,p.ngayNhap,p.tongTien,k.id whId,k.tenKho warehouse,ISNULL(ncc.tenNhaCungCap,N'') nccName,"
   +"LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) actorName "
   +"FROM PhieuNhapKho p JOIN Kho k ON k.id=p.maKho LEFT JOIN NhaCungCap ncc ON ncc.id=p.maNhaCungCap "
   +"LEFT JOIN NhanVien nv ON nv.id=p.createdBy WHERE p.id=? AND k.maCoSo=?";
  try(var lenhTruyVan=c.prepareStatement(hSql)){
   lenhTruyVan.setInt(1,id);lenhTruyVan.setInt(2,facilityId);
   try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
    if(!ketQuaTruyVan.next())return Optional.empty();
    int whId=ketQuaTruyVan.getInt("whId");
    String lSql="SELECT i.maItem,i.tenItem,ISNULL(i.hoatChat,N'') hoatChat,i.donViCoBan,"
     +"ISNULL((SELECT SUM(tk.soLuongTon) FROM TonKho tk WHERE tk.maKho=? AND tk.maItem=c.maItem AND tk.isDeleted=0 AND tk.hanSuDung>=CAST(GETDATE() AS DATE)),0) stock,"
     +"c.soLuong,c.giaNhap,(c.soLuong*c.giaNhap) amt,ISNULL(i.soDangKy,N'') soDangKy,c.soLo,c.hanSuDung "
     +"FROM ChiTietNhapKho c JOIN Item i ON i.id=c.maItem WHERE c.maPhieuNhap=? AND c.isDeleted=0 ORDER BY c.id";
    List<PhieuChiTietDongDayDu> cacDongChiTiet=new ArrayList<>();
    try(var lps=c.prepareStatement(lSql)){
     lps.setInt(1,whId);lps.setInt(2,id);
     try(var lrs=lps.executeQuery()){while(lrs.next()){
      var exp=lrs.getDate("hanSuDung");
      cacDongChiTiet.add(new PhieuChiTietDongDayDu(text(lrs,"maItem"),text(lrs,"tenItem"),text(lrs,"hoatChat"),
       text(lrs,"donViCoBan"),money(lrs,"stock"),money(lrs,"soLuong"),money(lrs,"soLuong"),
       money(lrs,"giaNhap"),money(lrs,"amt"),text(lrs,"soDangKy"),text(lrs,"soLo"),exp==null?null:exp.toLocalDate()));
     }}
    }
    var tong=money(ketQuaTruyVan,"tongTien");
    var created=time(ketQuaTruyVan,"createdAt");var nhap=time(ketQuaTruyVan,"ngayNhap");
    return Optional.of(new PhieuChiTietDayDu(text(ketQuaTruyVan,"code"),text(ketQuaTruyVan,"nccName"),text(ketQuaTruyVan,"status"),created,
     text(ketQuaTruyVan,"actorName"),nhap,text(ketQuaTruyVan,"actorName"),null,"",nhap,text(ketQuaTruyVan,"actorName"),
     text(ketQuaTruyVan,"warehouse"),tong,java.math.BigDecimal.ZERO,tong,cacDongChiTiet));
   }
  }
 }

 private static java.math.BigDecimal money(ResultSet rs,String col)throws SQLException{
  var v=rs.getBigDecimal(col);return v!=null?v:java.math.BigDecimal.ZERO;
 }

 public static Map<String,String> giaiMaBieuMauThuoc(String xml) throws java.io.IOException {
  if(xml==null || xml.isBlank())return Map.of();
  Properties cacGiaTri=new Properties();
  try(var dauVao=new java.io.ByteArrayInputStream(xml.getBytes(java.nio.charset.StandardCharsets.UTF_8))){cacGiaTri.loadFromXML(dauVao);}
  Map<String,String> ketQua=new HashMap<>();for(String khoa2:cacGiaTri.stringPropertyNames())ketQua.put(khoa2,cacGiaTri.getProperty(khoa2));
  return Map.copyOf(ketQua);
 }
 private static String text(ResultSet rs,String field)throws SQLException{return Objects.toString(rs.getString(field),"");}
 private static LocalDateTime time(ResultSet rs,String col)throws SQLException{var giaTri=rs.getTimestamp(col);return giaTri==null?null:giaTri.toLocalDateTime();}
}
