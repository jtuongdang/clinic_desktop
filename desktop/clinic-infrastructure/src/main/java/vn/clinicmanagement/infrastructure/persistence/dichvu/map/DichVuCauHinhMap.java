package vn.clinicmanagement.infrastructure.persistence.dichvu.map;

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

import vn.clinicmanagement.infrastructure.persistence.dichvu.*;

public final class DichVuCauHinhMap {
    private DichVuCauHinhMap() {}

    public static DichVuCauHinh map(ResultSet rs)throws SQLException{
            Map<String,String> cacTruong=new LinkedHashMap<>(decode(rs.getString("giaTriXml")));
            cacTruong.put("code",rs.getString("maDichVu"));cacTruong.put("name",rs.getString("tenDichVu"));
            cacTruong.put("category",switch(rs.getString("loaiDichVu")){case "KHAM","KHAM_BENH"->"Khám bệnh";case "XET_NGHIEM"->"Xét nghiệm";case "CDHA","CHAN_DOAN_HINH_ANH"->"Chẩn đoán hình ảnh";default->"Chuyên khoa";});
            cacTruong.put("group",Objects.toString(rs.getString("nhomDichVu"),""));
            cacTruong.put("insurancePrice",rs.getBigDecimal("giaBHYT").toPlainString());cacTruong.put("servicePrice",rs.getBigDecimal("donGia").toPlainString());
            var giaBenhVien=rs.getBigDecimal("giaVienPhi");if(giaBenhVien!=null)cacTruong.put("hospitalPrice",giaBenhVien.toPlainString());
            var giaNuocNgoai2=rs.getBigDecimal("giaNuocNgoai");if(giaNuocNgoai2!=null)cacTruong.put("foreignPrice",giaNuocNgoai2.toPlainString());
            cacTruong.put("note",Objects.toString(rs.getString("moTa"),""));cacTruong.put("locked",String.valueOf(!rs.getBoolean("hoatDong")));
            String loaiBenhPham2=rs.getString("loaiBenhPham");
            if(loaiBenhPham2!=null)cacTruong.put("labSpecimenType",loaiBenhPham2);
            return new DichVuCauHinh(rs.getInt("id"),rs.getLong("version"),cacTruong);
        }

    public static Map<String,String> decode(String xml){
            if(xml==null||xml.isBlank())return Map.of();Properties p=new Properties();
            try(var bytes=new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))){p.loadFromXML(bytes);}
            catch(IOException ex){throw new IllegalStateException("Cấu hình dịch vụ bị lỗi; không thể mở để ghi đè.",ex);}
            Map<String,String> ketQua=new LinkedHashMap<>();p.forEach((k,v)->ketQua.put(k.toString(),v.toString()));return ketQua;
        }
}
