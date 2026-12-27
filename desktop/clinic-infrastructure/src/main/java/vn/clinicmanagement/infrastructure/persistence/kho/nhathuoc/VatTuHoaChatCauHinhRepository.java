package vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.inventory.config.VatTuHoaChatCauHinh;
import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;

/** Danh mục hệ thống: lưu vật tư/hóa chất và metadata cùng giao dịch, không tác động tồn kho. */
public final class VatTuHoaChatCauHinhRepository {
    private static final List<String> CAC_KHOA=List.of("maThuoc","maThuocBHYT","tenThuoc","donViTinh","tenHoatChat","hamLuong","quyCach",
            "nuocSanXuat","hangSanXuat","soDangKy","maVach","maTuongDuong","loaiDichVu","nongDo","theTich",
            "giaMua","vatMua","giaBan","canhBaoHSD","canhBaoTon","nhomBHYT","khoa");
    private static final List<String> CAC_COT=List.of("maItem","maThuocBHYT","tenItem","donViCoBan","hoatChat","hamLuong","quyCachDongGoi",
            "nuocSanXuat","hangSanXuat","soDangKy","maVach","maTuongDuong","nhomThuoc","nongDo","theTich",
            "giaNhapMacDinh","vatMua","giaBanMacDinh","canhBaoHSD","tonToiThieu","thuocBHYT","hoatDong");
    private static final Set<String> CAC_SO=Set.of("giaMua","vatMua","giaBan","canhBaoHSD","canhBaoTon");
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final JdbcGiaoDichQuanLy quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    public VatTuHoaChatCauHinhRepository(JdbcConnectionProvider connections,JdbcGiaoDichQuanLy transactions,IKiemToanWriteRepository audit){
        this.nguonKetNoiThanhVien=Objects.requireNonNull(connections);this.quanLyGiaoDichThanhVien=Objects.requireNonNull(transactions);this.kiemToanThanhVien=Objects.requireNonNull(audit);
    }
    private static void checkQuyen(PhanQuyenNguCanh actor){
        if(actor==null||!actor.isValid()||!Set.of("ADMIN","PHARMACIST").contains(actor.maVaiTro()))throw new IllegalStateException("Không có quyền cấu hình vật tư / hóa chất.");
    }
    public Map<String,String> getBieuMauVatTuHoaChat(int id,PhanQuyenNguCanh actor){
        checkQuyen(actor);
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
            var cacTruong=getCauHinhVatTuHoaChat(phienMuonKetNoi.connection(),id,false);
            if(cacTruong==null)throw new IllegalStateException("Vật tư / hóa chất không còn tồn tại.");
            return cacTruong;
        }catch(SQLException|IOException ex){throw new IllegalStateException("Không tải được cấu hình vật tư / hóa chất.",ex);}
    }
    public KetQua<CreateMatHangBienNhan> luu(Integer id,Map<String,String> fields,PhanQuyenNguCanh actor){
        try{checkQuyen(actor);VatTuHoaChatCauHinh.checkCauHinhVatTuHoaChat(fields);if(id!=null&&id<=0)throw new IllegalArgumentException("Mã định danh không hợp lệ.");}
        catch(IllegalArgumentException|IllegalStateException ex){return KetQua.failure("INVALID",ex.getMessage());}
        return quanLyGiaoDichThanhVien.inTransaction(()->{
            try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
                Connection c=phienMuonKetNoi.connection();Map<String,String> cu=id==null?Map.of():getCauHinhVatTuHoaChat(c,id,true);
                if(cu==null)return KetQua.failure("NOT_FOUND","Vật tư / hóa chất không còn tồn tại.");
                long phienBan=0;
                if(id!=null){
                    if(!Objects.equals(cu.get(VatTuHoaChatCauHinh.PHIEN_BAN),fields.get(VatTuHoaChatCauHinh.PHIEN_BAN)))return KetQua.failure("CONFLICT","Danh mục đã được sửa. Đóng và mở lại để tải bản mới.");
                    if(!cu.get("loaiItem").equals(fields.get("loaiItem")))return KetQua.failure("ITEM_TYPE_CHANGED","Không được đổi loại danh mục của vật tư / hóa chất đã tạo.");
                    phienBan=Long.parseLong(cu.get(VatTuHoaChatCauHinh.PHIEN_BAN));
                }
                // Giữ nguyên metadata cũ của các ô đã khóa, kể cả khóa chưa được form nhận biết.
                Map<String,String> merged=new LinkedHashMap<>(cu);
                for(String khoa2:VatTuHoaChatCauHinh.SUA_DUOC_CAC_TRUONG)merged.put(khoa2,fields.getOrDefault(khoa2,"").trim());
                for(String khoa2:CAC_SO)merged.put(khoa2,VatTuHoaChatCauHinh.number(fields,khoa2).stripTrailingZeros().toPlainString());
                merged.remove(VatTuHoaChatCauHinh.PHIEN_BAN);merged.remove("loaiItem");
                String xml=encode(merged);int maMatHang;
                if(id==null){
                    String sql="INSERT INTO dbo.Item("+String.join(",",CAC_COT)+",thongTinThuoc,loaiItem,tonToiDa,createdBy) OUTPUT INSERTED.id VALUES("
                            +String.join(",",Collections.nCopies(CAC_COT.size()+2,"?"))+",1000000,?)";
                    try(var lenhTruyVan=c.prepareStatement(sql)){
                        int chiSo=bind(lenhTruyVan,merged);lenhTruyVan.setString(chiSo++,xml);lenhTruyVan.setString(chiSo++,fields.get("loaiItem"));lenhTruyVan.setInt(chiSo,actor.idNhanVien());
                        try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){if(!ketQuaTruyVan.next())throw new SQLException("Missing material ID");maMatHang=ketQuaTruyVan.getInt(1);}
                    }
                }else{
                    maMatHang=id;
                    String sql="UPDATE dbo.Item SET "+String.join(",",CAC_COT.stream().map(column->column+"=?").toList())
                            +",thongTinThuoc=?,updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1 WHERE id=? AND version=? AND isDeleted=0 AND loaiItem IN ('VAT_TU','HOA_CHAT')";
                    try(var lenhTruyVan=c.prepareStatement(sql)){
                        int chiSo=bind(lenhTruyVan,merged);lenhTruyVan.setString(chiSo++,xml);lenhTruyVan.setInt(chiSo++,actor.idNhanVien());lenhTruyVan.setInt(chiSo++,id);lenhTruyVan.setLong(chiSo,phienBan);
                        if(lenhTruyVan.executeUpdate()!=1)return KetQua.failure("CONFLICT","Danh mục đã được sửa. Đóng và mở lại để tải bản mới.");
                    }
                }
                GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien,actor,null,id==null?KiemToanHanhDongMa.INV_ITEM_CREATED:KiemToanHanhDongMa.INV_ITEM_UPDATED,KiemToanTaiNguyenLoai.ITEM,maMatHang);
                return KetQua.success(new CreateMatHangBienNhan(maMatHang,merged.get("maThuoc"),merged.get("tenThuoc")));
            }catch(SQLException ex){
                if(ex.getErrorCode()==2601||ex.getErrorCode()==2627)return KetQua.failure("DUPLICATE_CODE","Mã danh mục đã tồn tại. Vui lòng chọn mã khác.");
                throw new IllegalStateException("Không lưu được cấu hình vật tư / hóa chất.",ex);
            }catch(IOException ex){throw new IllegalStateException("Cấu hình cũ bị lỗi; chưa ghi đè dữ liệu.",ex);}
        });
    }
    private static Map<String,String> getCauHinhVatTuHoaChat(Connection c,int id,boolean lock)throws SQLException,IOException{
        String sql="SELECT "+String.join(",",CAC_COT)+",loaiItem,version,thongTinThuoc FROM dbo.Item"
                +(lock?" WITH(UPDLOCK,HOLDLOCK)":"")+" WHERE id=? AND isDeleted=0 AND loaiItem IN ('VAT_TU','HOA_CHAT')";
        try(var lenhTruyVan=c.prepareStatement(sql)){
            lenhTruyVan.setInt(1,id);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
                if(!ketQuaTruyVan.next())return null;
                Map<String,String> ketQua=new LinkedHashMap<>(NhaThuocDanhSachRepository.giaiMaBieuMauThuoc(ketQuaTruyVan.getString("thongTinThuoc")));
                for(int i=0;i<CAC_KHOA.size();i++){
                    String khoa2=CAC_KHOA.get(i),cot=CAC_COT.get(i),giaTri;
                    if(CAC_SO.contains(khoa2)){var n=ketQuaTruyVan.getBigDecimal(cot);giaTri=n==null?"0":n.stripTrailingZeros().toPlainString();}
                    else if("khoa".equals(khoa2))giaTri=Boolean.toString(!ketQuaTruyVan.getBoolean(cot));
                    else if("nhomBHYT".equals(khoa2)){Boolean coBaoHiem=(Boolean)ketQuaTruyVan.getObject(cot);giaTri=coBaoHiem==null?"Chưa xác định":coBaoHiem?"Trong danh mục BHYT":"Ngoài danh mục BHYT";}
                    else giaTri=Objects.toString(ketQuaTruyVan.getString(cot),"");
                    ketQua.put(khoa2,giaTri);
                }
                ketQua.put("loaiItem",ketQuaTruyVan.getString("loaiItem"));ketQua.put(VatTuHoaChatCauHinh.PHIEN_BAN,Long.toString(ketQuaTruyVan.getLong("version")));
                return Map.copyOf(ketQua);
            }
        }
    }
    private static int bind(PreparedStatement ps,Map<String,String> values)throws SQLException{
        int chiSo=1;for(String khoa2:CAC_KHOA){
            if("canhBaoHSD".equals(khoa2))ps.setInt(chiSo,VatTuHoaChatCauHinh.number(values,khoa2).intValue());
            else if(CAC_SO.contains(khoa2))ps.setBigDecimal(chiSo,VatTuHoaChatCauHinh.number(values,khoa2));
            else if("khoa".equals(khoa2))ps.setBoolean(chiSo,!Boolean.parseBoolean(values.get(khoa2)));
            else if("nhomBHYT".equals(khoa2)){
                String nhom=values.get(khoa2);Boolean coBaoHiem="Trong danh mục BHYT".equals(nhom)?Boolean.TRUE:"Ngoài danh mục BHYT".equals(nhom)?Boolean.FALSE:null;
                ps.setObject(chiSo,coBaoHiem,Types.BIT);
            }else ps.setString(chiSo,values.getOrDefault(khoa2,""));chiSo++;
        }return chiSo;
    }
    private static String encode(Map<String,String> fields)throws IOException{
        Properties cacThuocTinh=new Properties();cacThuocTinh.putAll(fields);
        try(var bytes=new ByteArrayOutputStream()){cacThuocTinh.storeToXML(bytes,"Cấu hình vật tư / hóa chất",StandardCharsets.UTF_8);return bytes.toString(StandardCharsets.UTF_8);}
    }
}
