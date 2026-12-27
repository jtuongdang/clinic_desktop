package vn.clinicmanagement.infrastructure.persistence.dichvu;



import vn.clinicmanagement.infrastructure.persistence.dichvu.map.DichVuCauHinhMap;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.Instant;
import java.util.*;

/** Core catalog, optional fields and audit are updated atomically. No existing order is repriced. */
public final class DichVuCauHinhRepository {
    private static final String CHON="SELECT d.*,c.giaTriXml FROM DanhMucDichVu d LEFT JOIN DichVuCauHinh c ON c.maDichVu=d.id WHERE d.isDeleted=0";
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final JdbcGiaoDichQuanLy giaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    public DichVuCauHinhRepository(JdbcConnectionProvider connections,JdbcGiaoDichQuanLy tx,IKiemToanWriteRepository audit){this.nguonKetNoiThanhVien=connections;this.giaoDichThanhVien=tx;this.kiemToanThanhVien=audit;}
    private static void checkQuyen(PhanQuyenNguCanh context){
        if(context==null||!context.isValid()||!"ADMIN".equals(context.maVaiTro()))throw new IllegalStateException("Không có quyền cập nhật danh mục dịch vụ.");
    }
    public List<DichVuCauHinh> getCauHinhCacDichVu(PhanQuyenNguCanh context){
        checkQuyen(context);
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(CHON+" ORDER BY d.id");var ketQuaTruyVan=lenhTruyVan.executeQuery()){
            List<DichVuCauHinh> ketQua=new ArrayList<>();while(ketQuaTruyVan.next())ketQua.add(loadVatTuLienKet(phienMuonKetNoi.connection(),DichVuCauHinhMap.map(ketQuaTruyVan),context));return List.copyOf(ketQua);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được danh mục cấu hình dịch vụ.",ex);}
    }
    public DichVuCauHinh getCauHinhDichVu(int id,PhanQuyenNguCanh context){
        checkQuyen(context);
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(CHON+" AND d.id=?")){
            lenhTruyVan.setInt(1,id);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){if(ketQuaTruyVan.next())return loadVatTuLienKet(phienMuonKetNoi.connection(),DichVuCauHinhMap.map(ketQuaTruyVan),context);throw new IllegalStateException("Dịch vụ không còn tồn tại.");}
        }catch(SQLException ex){throw new IllegalStateException("Không tải được cấu hình dịch vụ.",ex);}
    }
    public List<vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi> getDanhSachVatTu(PhanQuyenNguCanh context){
        checkQuyen(context);
        String sql="SELECT i.id,i.maItem,i.tenItem,i.donViCoBan,ISNULL(i.quyCachDongGoi,N'') packing,i.loaiItem itemType,"
                +"COALESCE(NULLIF(i.nhomThuoc,N''),CASE WHEN i.loaiItem LIKE 'HOA[_]CHAT%' OR i.maItem LIKE 'HC%' THEN N'Hóa chất' ELSE N'Vật tư' END) itemGroup,i.giaBanMacDinh "
                +"FROM Item i WHERE i.isDeleted=0 AND i.hoatDong=1 "
                +"AND (i.loaiItem IN ('VAT_TU','HOA_CHAT') OR i.loaiItem LIKE 'HOA[_]CHAT%' OR i.maItem LIKE 'HC%' OR i.nhomThuoc LIKE N'%Hóa chất%') "
                +"ORDER BY i.tenItem,i.id";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
            List<vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi> ketQua=new ArrayList<>();
            try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())ketQua.add(new vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi(ketQuaTruyVan.getInt("id"),ketQuaTruyVan.getString("maItem"),ketQuaTruyVan.getString("tenItem"),
                    ketQuaTruyVan.getString("donViCoBan"),ketQuaTruyVan.getString("packing"),ketQuaTruyVan.getString("itemGroup"),0,"",null,null,ketQuaTruyVan.getBigDecimal("giaBanMacDinh"),ketQuaTruyVan.getString("itemType")));}
            return List.copyOf(ketQua);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được danh mục hóa chất / vật tư toàn hệ thống.",ex);}
    }
    public KetQua<DichVuCauHinh> saveCauHinhDichVu(DichVuCauHinh value,PhanQuyenNguCanh context){
        if(value==null)return KetQua.failure("INVALID","Thiếu thông tin dịch vụ.");
        try{checkQuyen(context);value.checkCauHinhDichVu();}catch(IllegalArgumentException|IllegalStateException ex){return KetQua.failure("INVALID",ex.getMessage());}
        Map<String,String> khongTonKhoCacGiaTri=new LinkedHashMap<>(value.cacGiaTri());
        String vatTuDinhNghia=khongTonKhoCacGiaTri.remove("consumedMaterialsDefinition");
        khongTonKhoCacGiaTri.remove("consumedMaterials");
        String loaiBenhPham2=khongTonKhoCacGiaTri.remove("labSpecimenType");
        boolean heThongCacVatTu=vatTuDinhNghia!=null&&vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(vatTuDinhNghia).isCauHinhCapHeThong();
        if(heThongCacVatTu){
            var dinhNghia=vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(vatTuDinhNghia);
            khongTonKhoCacGiaTri.put("consumedMaterialsDefinition",dinhNghia.chuyenCauHinhSangChuoi());
            khongTonKhoCacGiaTri.put("consumedMaterials",dinhNghia.tomTatCauHinhVatTuHaoPhi());
        }
        String xml=encode(khongTonKhoCacGiaTri);
        return giaoDichThanhVien.inTransaction(()->{
            try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
                if(!value.value("consumedMaterialsDefinition").isBlank()){
                    var cacVatTu=vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(value.value("consumedMaterialsDefinition"));
                    for(var dongChiTiet:cacVatTu.cacDong()){
                        if(heThongCacVatTu){
                            try(var kiemTra=phienMuonKetNoi.connection().prepareStatement("SELECT TOP 1 i.id FROM Item i WHERE i.id=? AND i.isDeleted=0 AND i.hoatDong=1 "
                                    +"AND (i.loaiItem IN ('VAT_TU','HOA_CHAT') OR i.loaiItem LIKE 'HOA[_]CHAT%' OR i.maItem LIKE 'HC%' OR i.nhomThuoc LIKE N'%Hóa chất%')")){
                                kiemTra.setInt(1,dongChiTiet.idMatHang());
                                try(var ketQuaTruyVan=kiemTra.executeQuery()){if(!ketQuaTruyVan.next())return KetQua.failure("MATERIAL_UNAVAILABLE","Hóa chất / vật tư không còn hợp lệ trong danh mục hệ thống.");}
                            }
                            continue;
                        }
                        try(var kiemTra=phienMuonKetNoi.connection().prepareStatement(
                            "SELECT TOP 1 i.id FROM Item i JOIN Kho k ON 1=1 "
                            +"WHERE i.id=? AND k.id=? AND k.maCoSo=? AND i.isDeleted=0 AND i.hoatDong=1 "
                            +"AND (i.loaiItem IN ('VAT_TU','HOA_CHAT') OR i.loaiItem LIKE 'HOA[_]CHAT%' OR i.maItem LIKE 'HC%' OR i.nhomThuoc LIKE N'%Hóa chất%') "
                            +"AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND k.loaiKho LIKE 'TU[_]TRUC%' AND EXISTS(SELECT 1 FROM dbo.TuTrucKhoKhoa m WHERE m.maKho=k.id AND m.maCoSo=k.maCoSo AND (?=0 OR m.maKhoa=?))")){
                        kiemTra.setInt(1,dongChiTiet.idMatHang());kiemTra.setInt(2,dongChiTiet.idKho());kiemTra.setInt(3,context.idCoSo());kiemTra.setInt(4,"ADMIN".equals(context.maVaiTro())?0:context.idKhoa());kiemTra.setInt(5,context.idKhoa());
                        try(var ketQuaTruyVan=kiemTra.executeQuery()){if(!ketQuaTruyVan.next())return KetQua.failure("MATERIAL_UNAVAILABLE","Hóa chất, vật tư hoặc kho hao phí không còn hợp lệ trong cơ sở hiện tại.");}
                        }
                    }
                }
                if(!heThongCacVatTu&&vatTuDinhNghia!=null)saveVatTuLienKet(phienMuonKetNoi.connection(),value.id(),context,vatTuDinhNghia);
                String sql="UPDATE DanhMucDichVu SET maDichVu=?,tenDichVu=?,loaiDichVu=?,nhomDichVu=?,giaBHYT=?,donGia=?,giaVienPhi=?,giaNuocNgoai=?,hoatDong=?,moTa=?,updatedBy=?,"
                        +"loaiBenhPham=CASE WHEN ? IS NULL THEN loaiBenhPham ELSE NULLIF(?,N'') END,"
                        +"updatedAt=SYSDATETIME(),version=version+1 WHERE id=? AND version=? AND isDeleted=0";
                try(var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
                    lenhTruyVan.setString(1,value.value("code").trim());lenhTruyVan.setString(2,value.value("name").trim());
                    lenhTruyVan.setString(3,switch(value.value("category")){case "Khám bệnh"->"KHAM";case "Xét nghiệm"->"XET_NGHIEM";case "Chẩn đoán hình ảnh"->"CDHA";default->"DVKHAC";});
                    lenhTruyVan.setString(4,value.value("group").trim());lenhTruyVan.setBigDecimal(5,DichVuCauHinh.number(value.value("insurancePrice")));
                    lenhTruyVan.setBigDecimal(6,DichVuCauHinh.number(value.value("servicePrice")));
                    lenhTruyVan.setBigDecimal(7,DichVuCauHinh.number(value.value("hospitalPrice")));
                    lenhTruyVan.setBigDecimal(8,DichVuCauHinh.number(value.value("foreignPrice")));
                    lenhTruyVan.setBoolean(9,!Boolean.parseBoolean(value.value("locked")));
                    lenhTruyVan.setString(10,value.value("note"));lenhTruyVan.setInt(11,context.idNhanVien());
                    lenhTruyVan.setString(12,loaiBenhPham2);lenhTruyVan.setString(13,loaiBenhPham2);
                    lenhTruyVan.setInt(14,value.id());lenhTruyVan.setLong(15,value.phienBan());
                    if(lenhTruyVan.executeUpdate()!=1)return KetQua.failure("CONFLICT","Dịch vụ đã được người khác sửa. Đóng và mở lại để tải bản mới; nội dung đang nhập vẫn được giữ.");
                }
                try(var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement("UPDATE DichVuCauHinh SET giaTriXml=?,updatedAt=SYSDATETIME(),updatedBy=? WHERE maDichVu=?")){
                    lenhTruyVan.setString(1,xml);lenhTruyVan.setInt(2,context.idNhanVien());lenhTruyVan.setInt(3,value.id());
                    if(lenhTruyVan.executeUpdate()==0)try(var chen=phienMuonKetNoi.connection().prepareStatement("INSERT INTO DichVuCauHinh(maDichVu,giaTriXml,updatedBy) VALUES(?,?,?)")){
                        chen.setInt(1,value.id());chen.setString(2,xml);chen.setInt(3,context.idNhanVien());chen.executeUpdate();
                    }
                }
                kiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(context.idNhanVien(),context.idVaiTro(),context.maVaiTro(),context.idCoSo(),context.idKhoa(),
                        KiemToanHanhDongMa.SERVICE_CATALOG_UPDATED,KiemToanTaiNguyenLoai.SERVICE_CATALOG,value.id(),KiemToanKetQua.SUCCESS,null,Instant.now(),null,context.idPhien()));
                return KetQua.success(getCauHinhDichVu(value.id(),context));
            }catch(SQLException ex){
                if(ex.getErrorCode()==2601||ex.getErrorCode()==2627)return KetQua.failure("DUPLICATE","Mã dịch vụ đã tồn tại. Chọn mã khác.");
                throw new IllegalStateException("Không lưu được cấu hình dịch vụ.",ex);
            }
        });
    }
    
    // Lay dinh muc vat tu theo dich vu va giu cau hinh cap he thong neu da co
    private static DichVuCauHinh loadVatTuLienKet(Connection c,DichVuCauHinh value,PhanQuyenNguCanh context)throws SQLException{
        // A system definition is shared by every department, including an explicitly empty definition.
        if(!value.value("consumedMaterialsDefinition").isBlank()
                &&vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(value.value("consumedMaterialsDefinition")).isCauHinhCapHeThong())return value;
        String sql="SELECT h.stage,h.rounding,h.version,i.id,i.maItem,i.tenItem,i.donViCoBan,ISNULL(i.quyCachDongGoi,N''),k.id,k.tenKho,d.soLuongDinhMuc,i.loaiItem "
                +"FROM dbo.DichVuVatTuHaoPhi h LEFT JOIN dbo.DichVuVatTuHaoPhiDong d ON d.maCauHinh=h.id "
                +"LEFT JOIN dbo.Item i ON i.id=d.maItem LEFT JOIN dbo.Kho k ON k.id=h.maKho "
                +"WHERE h.maDichVu=? ORDER BY h.updatedAt DESC,h.id DESC,d.id";
        Map<Integer,vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Line> cacDongChiTiet=new LinkedHashMap<>();
        vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Stage giaiDoan=null;boolean lamTron=false,timThay=false;
        try(var lenhTruyVan=c.prepareStatement(sql)){lenhTruyVan.setInt(1,value.id());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
            while(ketQuaTruyVan.next()){
                timThay=true;var dongGiaiDoan=vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Stage.valueOf(ketQuaTruyVan.getString(1));boolean dongLamTron=ketQuaTruyVan.getBoolean(2);
                if(giaiDoan!=null&&(giaiDoan!=dongGiaiDoan||lamTron!=dongLamTron))throw new SQLException("Inconsistent service consumption config scope");giaiDoan=dongGiaiDoan;lamTron=dongLamTron;
                if(ketQuaTruyVan.getObject(4)!=null)cacDongChiTiet.putIfAbsent(ketQuaTruyVan.getInt(4),new vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Line(ketQuaTruyVan.getInt(4),0,ketQuaTruyVan.getString(5),ketQuaTruyVan.getString(6),ketQuaTruyVan.getString(7),ketQuaTruyVan.getString(8),"",ketQuaTruyVan.getBigDecimal(11),ketQuaTruyVan.getString(12)));
            }
        }}
        if(!timThay)return value;
        var dinhNghia=new vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh(giaiDoan,lamTron,List.copyOf(cacDongChiTiet.values()));
        Map<String,String> cacTruong=new LinkedHashMap<>(value.cacGiaTri());cacTruong.put("consumedMaterialsDefinition",dinhNghia.chuyenCauHinhSangChuoi());cacTruong.put("consumedMaterials",dinhNghia.tomTatCauHinhVatTuHaoPhi());
        return new DichVuCauHinh(value.id(),value.phienBan(),cacTruong);
    }
    private static void saveVatTuLienKet(Connection c,int serviceId,PhanQuyenNguCanh context,String encoded)throws SQLException{
        var dinhNghia=vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(encoded);dinhNghia.checkCauHinhVatTuHaoPhi();
        Map<Integer,List<vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Line>> cacNhom=new TreeMap<>();
        for(var dongChiTiet:dinhNghia.cacDong())cacNhom.computeIfAbsent(dongChiTiet.idKho(),ignored->new ArrayList<>()).add(dongChiTiet);
        Map<Integer,Integer> existing=new HashMap<>();
        try(var lenhTruyVan=c.prepareStatement("SELECT id,maKho FROM dbo.DichVuVatTuHaoPhi WHERE maDichVu=? AND maCoSo=?")){
            lenhTruyVan.setInt(1,serviceId);lenhTruyVan.setInt(2,context.idCoSo());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())existing.put(ketQuaTruyVan.getInt(2),ketQuaTruyVan.getInt(1));}}
        Set<Integer> giu=new HashSet<>();
        for(var banGhi:cacNhom.entrySet()){
            int kho2=banGhi.getKey(),maTieuDe;
            int khoaKho;
            try (var cabinet = c.prepareStatement("SELECT maKhoa FROM dbo.TuTrucKhoKhoa WHERE maKho=? AND maCoSo=? ORDER BY maKhoa")) {
                cabinet.setInt(1,kho2); cabinet.setInt(2,context.idCoSo());
                try (var rows = cabinet.executeQuery()) {
                    if (!rows.next()) throw new IllegalStateException("Tủ trực không thuộc cơ sở hiện tại.");
                    khoaKho=rows.getInt(1);
                }
            }
            Integer cu=existing.get(kho2);
            if(cu==null){
                try(var lenhTruyVan=c.prepareStatement("INSERT INTO dbo.DichVuVatTuHaoPhi(maDichVu,maCoSo,maKhoa,maKho,stage,rounding,updatedBy) OUTPUT INSERTED.id VALUES(?,?,?,?,?,?,?)")){
                    lenhTruyVan.setInt(1,serviceId);lenhTruyVan.setInt(2,context.idCoSo());lenhTruyVan.setInt(3,khoaKho);lenhTruyVan.setInt(4,kho2);lenhTruyVan.setString(5,dinhNghia.giaiDoan().name());lenhTruyVan.setBoolean(6,dinhNghia.lamTron());lenhTruyVan.setInt(7,context.idNhanVien());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){ketQuaTruyVan.next();maTieuDe=ketQuaTruyVan.getInt(1);}}
            }else{
                maTieuDe=cu;try(var lenhTruyVan=c.prepareStatement("UPDATE dbo.DichVuVatTuHaoPhi SET stage=?,rounding=?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE id=?")){
                    lenhTruyVan.setString(1,dinhNghia.giaiDoan().name());lenhTruyVan.setBoolean(2,dinhNghia.lamTron());lenhTruyVan.setInt(3,context.idNhanVien());lenhTruyVan.setInt(4,maTieuDe);lenhTruyVan.executeUpdate();}
            }
            giu.add(maTieuDe);
            try(var xoa=c.prepareStatement("DELETE FROM dbo.DichVuVatTuHaoPhiDong WHERE maCauHinh=?")){xoa.setInt(1,maTieuDe);xoa.executeUpdate();}
            try(var baoHiem=c.prepareStatement("INSERT INTO dbo.DichVuVatTuHaoPhiDong(maCauHinh,maItem,soLuongDinhMuc,donVi) VALUES(?,?,?,?)")){
                for(var dongChiTiet:banGhi.getValue()){baoHiem.setInt(1,maTieuDe);baoHiem.setInt(2,dongChiTiet.idMatHang());baoHiem.setBigDecimal(3,dongChiTiet.soLuong());baoHiem.setString(4,dongChiTiet.donVi());baoHiem.addBatch();}baoHiem.executeBatch();
            }
        }
        List<Integer> daCu=existing.entrySet().stream().filter(e->!giu.contains(e.getValue())).map(Map.Entry::getValue).toList();
        for(int id:daCu){try(var xoa=c.prepareStatement("DELETE FROM dbo.DichVuVatTuHaoPhiDong WHERE maCauHinh=?")){xoa.setInt(1,id);xoa.executeUpdate();}try(var xoa=c.prepareStatement("DELETE FROM dbo.DichVuVatTuHaoPhi WHERE id=?")){xoa.setInt(1,id);xoa.executeUpdate();}}
    }
    static String encode(Map<String,String> values){
        Properties p=new Properties();p.putAll(values);
        try(var bytes=new ByteArrayOutputStream()){p.storeToXML(bytes,"Cấu hình dịch vụ",StandardCharsets.UTF_8);return bytes.toString(StandardCharsets.UTF_8);}
        catch(IOException ex){throw new IllegalStateException("Không chuẩn bị được dữ liệu cấu hình.",ex);}
    }
    

    public static void addDichVu(String code, String name, String type,
                                  java.math.BigDecimal price, java.math.BigDecimal insurancePrice) throws java.sql.SQLException {
        try(var ketNoi=vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection.getConnection();
            var lenhTruyVan=ketNoi.prepareStatement("INSERT INTO dbo.DanhMucDichVu (maDichVu, tenDichVu, loaiDichVu, donGia, giaBHYT, hoatDong, createdAt, isDeleted) VALUES (?, ?, ?, ?, ?, 1, SYSDATETIME(), 0)")){
            lenhTruyVan.setString(1,code);lenhTruyVan.setString(2,name);lenhTruyVan.setString(3,type);
            lenhTruyVan.setBigDecimal(4,price);
            lenhTruyVan.setBigDecimal(5,insurancePrice);
            lenhTruyVan.executeUpdate();
        }
    }

    public static void updateGiaDichVu(int id, java.math.BigDecimal price,
                                          java.math.BigDecimal insurancePrice) throws java.sql.SQLException {
        try(var ketNoi=vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection.getConnection();
            var lenhTruyVan=ketNoi.prepareStatement("UPDATE dbo.DanhMucDichVu SET donGia = ?, giaBHYT = ?, updatedAt = SYSDATETIME() WHERE id = ? AND isDeleted = 0")){
            lenhTruyVan.setBigDecimal(1,price);
            lenhTruyVan.setBigDecimal(2,insurancePrice);
            lenhTruyVan.setInt(3,id);
            lenhTruyVan.executeUpdate();
        }
    }

    public static Map<String,String> decode(String xml){ return DichVuCauHinhMap.decode(xml); }

}
