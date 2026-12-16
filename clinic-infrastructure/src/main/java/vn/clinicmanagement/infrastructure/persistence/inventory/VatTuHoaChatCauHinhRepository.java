package vn.clinicmanagement.infrastructure.persistence.inventory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.inventory.VatTuHoaChatCauHinh;
import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;
import vn.clinicmanagement.infrastructure.persistence.*;

/** Danh mục hệ thống: lưu vật tư/hóa chất và metadata cùng giao dịch, không tác động tồn kho. */
public final class VatTuHoaChatCauHinhRepository {
    private static final List<String> KEYS=List.of("maThuoc","tenThuoc","donViTinh","tenHoatChat","hamLuong","quyCach",
            "nuocSanXuat","hangSanXuat","soDangKy","maTuongDuong","loaiDichVu","nongDo","theTich",
            "giaMua","giaBan","canhBaoTon","nhomBHYT","khoa");
    private static final List<String> COLUMNS=List.of("maItem","tenItem","donViCoBan","hoatChat","hamLuong","quyCachDongGoi",
            "nuocSanXuat","hangSanXuat","soDangKy","maTuongDuong","nhomThuoc","nongDo","theTich",
            "giaNhapMacDinh","giaBanMacDinh","tonToiThieu","thuocBHYT","hoatDong");
    private static final Set<String> NUMBERS=Set.of("giaMua","giaBan","canhBaoTon");
    private final JdbcConnectionProvider connections;
    private final JdbcGiaoDichQuanLy transactions;
    private final KiemToanWriteConnection audit;
    public VatTuHoaChatCauHinhRepository(JdbcConnectionProvider connections,JdbcGiaoDichQuanLy transactions,KiemToanWriteConnection audit){
        this.connections=Objects.requireNonNull(connections);this.transactions=Objects.requireNonNull(transactions);this.audit=Objects.requireNonNull(audit);
    }
    private static void authorize(PhanQuyenNguCanh actor){
        if(actor==null||!actor.isValid()||!Set.of("ADMIN","PHARMACIST").contains(actor.roleCode()))throw new IllegalStateException("Không có quyền cấu hình vật tư / hóa chất.");
    }
    public Map<String,String> loadForm(int id,PhanQuyenNguCanh actor){
        authorize(actor);
        try(var lease=connections.acquire()){
            var fields=read(lease.connection(),id,false);
            if(fields==null)throw new IllegalStateException("Vật tư / hóa chất không còn tồn tại.");
            return fields;
        }catch(SQLException|IOException ex){throw new IllegalStateException("Không tải được cấu hình vật tư / hóa chất.",ex);}
    }
    public KetQua<CreateMatHangBienNhan> save(Integer id,Map<String,String> fields,PhanQuyenNguCanh actor){
        try{authorize(actor);VatTuHoaChatCauHinh.validate(fields);if(id!=null&&id<=0)throw new IllegalArgumentException("Mã định danh không hợp lệ.");}
        catch(IllegalArgumentException|IllegalStateException ex){return KetQua.failure("INVALID",ex.getMessage());}
        return transactions.inTransaction(()->{
            try(var lease=connections.acquire()){
                Connection c=lease.connection();Map<String,String> old=id==null?Map.of():read(c,id,true);
                if(old==null)return KetQua.failure("NOT_FOUND","Vật tư / hóa chất không còn tồn tại.");
                long version=0;
                if(id!=null){
                    if(!Objects.equals(old.get(VatTuHoaChatCauHinh.VERSION),fields.get(VatTuHoaChatCauHinh.VERSION)))return KetQua.failure("CONFLICT","Danh mục đã được sửa. Đóng và mở lại để tải bản mới.");
                    if(!old.get("loaiItem").equals(fields.get("loaiItem")))return KetQua.failure("ITEM_TYPE_CHANGED","Không được đổi loại danh mục của vật tư / hóa chất đã tạo.");
                    version=Long.parseLong(old.get(VatTuHoaChatCauHinh.VERSION));
                }
                // Giữ nguyên metadata cũ của các ô đã khóa, kể cả khóa chưa được form nhận biết.
                Map<String,String> merged=new LinkedHashMap<>(old);
                for(String key:VatTuHoaChatCauHinh.EDITABLE_FIELDS)merged.put(key,fields.getOrDefault(key,"").trim());
                for(String key:NUMBERS)merged.put(key,VatTuHoaChatCauHinh.number(fields,key).stripTrailingZeros().toPlainString());
                merged.remove(VatTuHoaChatCauHinh.VERSION);merged.remove("loaiItem");
                String xml=encode(merged);int itemId;
                if(id==null){
                    String sql="INSERT INTO dbo.Item("+String.join(",",COLUMNS)+",thongTinThuoc,loaiItem,tonToiDa,createdBy) OUTPUT INSERTED.id VALUES("
                            +String.join(",",Collections.nCopies(COLUMNS.size()+2,"?"))+",1000000,?)";
                    try(var ps=c.prepareStatement(sql)){
                        int index=bind(ps,merged);ps.setString(index++,xml);ps.setString(index++,fields.get("loaiItem"));ps.setInt(index,actor.employeeId());
                        try(var rs=ps.executeQuery()){if(!rs.next())throw new SQLException("Missing material ID");itemId=rs.getInt(1);}
                    }
                }else{
                    itemId=id;
                    String sql="UPDATE dbo.Item SET "+String.join(",",COLUMNS.stream().map(column->column+"=?").toList())
                            +",thongTinThuoc=?,updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1 WHERE id=? AND version=? AND isDeleted=0 AND loaiItem IN ('VAT_TU','HOA_CHAT')";
                    try(var ps=c.prepareStatement(sql)){
                        int index=bind(ps,merged);ps.setString(index++,xml);ps.setInt(index++,actor.employeeId());ps.setInt(index++,id);ps.setLong(index,version);
                        if(ps.executeUpdate()!=1)return KetQua.failure("CONFLICT","Danh mục đã được sửa. Đóng và mở lại để tải bản mới.");
                    }
                }
                HandlerKiemToanHoTro.appendSuccess(audit,actor,null,id==null?KiemToanHanhDongMa.INV_ITEM_CREATED:KiemToanHanhDongMa.INV_ITEM_UPDATED,KiemToanTaiNguyenLoai.ITEM,itemId);
                return KetQua.success(new CreateMatHangBienNhan(itemId,merged.get("maThuoc"),merged.get("tenThuoc")));
            }catch(SQLException ex){
                if(ex.getErrorCode()==2601||ex.getErrorCode()==2627)return KetQua.failure("DUPLICATE_CODE","Mã danh mục đã tồn tại. Vui lòng chọn mã khác.");
                throw new IllegalStateException("Không lưu được cấu hình vật tư / hóa chất.",ex);
            }catch(IOException ex){throw new IllegalStateException("Cấu hình cũ bị lỗi; chưa ghi đè dữ liệu.",ex);}
        });
    }
    private static Map<String,String> read(Connection c,int id,boolean lock)throws SQLException,IOException{
        String sql="SELECT "+String.join(",",COLUMNS)+",loaiItem,version,thongTinThuoc FROM dbo.Item"
                +(lock?" WITH(UPDLOCK,HOLDLOCK)":"")+" WHERE id=? AND isDeleted=0 AND loaiItem IN ('VAT_TU','HOA_CHAT')";
        try(var ps=c.prepareStatement(sql)){
            ps.setInt(1,id);try(var rs=ps.executeQuery()){
                if(!rs.next())return null;
                Map<String,String> result=new LinkedHashMap<>(NhaThuocDanhSachRepository.decodeDrugForm(rs.getString("thongTinThuoc")));
                for(int i=0;i<KEYS.size();i++){
                    String key=KEYS.get(i),column=COLUMNS.get(i),value;
                    if(NUMBERS.contains(key)){var n=rs.getBigDecimal(column);value=n==null?"0":n.stripTrailingZeros().toPlainString();}
                    else if("khoa".equals(key))value=Boolean.toString(!rs.getBoolean(column));
                    else if("nhomBHYT".equals(key)){Boolean insured=(Boolean)rs.getObject(column);value=insured==null?"Chưa xác định":insured?"Trong danh mục BHYT":"Ngoài danh mục BHYT";}
                    else value=Objects.toString(rs.getString(column),"");
                    result.put(key,value);
                }
                result.put("loaiItem",rs.getString("loaiItem"));result.put(VatTuHoaChatCauHinh.VERSION,Long.toString(rs.getLong("version")));
                return Map.copyOf(result);
            }
        }
    }
    private static int bind(PreparedStatement ps,Map<String,String> values)throws SQLException{
        int index=1;for(String key:KEYS){
            if(NUMBERS.contains(key))ps.setBigDecimal(index,VatTuHoaChatCauHinh.number(values,key));
            else if("khoa".equals(key))ps.setBoolean(index,!Boolean.parseBoolean(values.get(key)));
            else if("nhomBHYT".equals(key)){
                String group=values.get(key);Boolean insured="Trong danh mục BHYT".equals(group)?Boolean.TRUE:"Ngoài danh mục BHYT".equals(group)?Boolean.FALSE:null;
                ps.setObject(index,insured,Types.BIT);
            }else ps.setString(index,values.getOrDefault(key,""));index++;
        }return index;
    }
    private static String encode(Map<String,String> fields)throws IOException{
        Properties properties=new Properties();properties.putAll(fields);
        try(var bytes=new ByteArrayOutputStream()){properties.storeToXML(bytes,"Cấu hình vật tư / hóa chất",StandardCharsets.UTF_8);return bytes.toString(StandardCharsets.UTF_8);}
    }
}
