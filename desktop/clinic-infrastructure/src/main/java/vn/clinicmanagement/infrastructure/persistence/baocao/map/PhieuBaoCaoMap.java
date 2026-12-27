package vn.clinicmanagement.infrastructure.persistence.baocao.map;

import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import java.sql.*;
import java.util.*;

import vn.clinicmanagement.infrastructure.persistence.baocao.*;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Phieu;

public final class PhieuBaoCaoMap {
    private PhieuBaoCaoMap() {}

    public static Phieu map(ResultSet rs, Loai type) throws SQLException {
            Timestamp ngay=rs.getTimestamp("docDate");Map<String,String> cacChiTiet=new LinkedHashMap<>();
            String dauTien=safe(rs.getString("extra1")),thuHai=safe(rs.getString("extra2"));
            switch(type){
                case KHAM_BENH->{cacChiTiet.put("Xử trí",dauTien);cacChiTiet.put("Đã khóa bệnh án",("1".equals(thuHai)||"true".equalsIgnoreCase(thuHai))?"Đã khóa":"Chưa khóa");}
                case LICH_HEN->{cacChiTiet.put("Lý do hẹn",dauTien);cacChiTiet.put("Ghi chú hủy",thuHai);}
                case HOA_DON->{cacChiTiet.put("Ghi chú",dauTien);cacChiTiet.put("BHYT chi trả",thuHai);}
                case DON_THUOC->{cacChiTiet.put("Ghi chú",dauTien);cacChiTiet.put("Lời dặn",thuHai);}
                case CHI_DINH->{cacChiTiet.put("Dịch vụ",dauTien);cacChiTiet.put("Kết luận",thuHai);}
                case PHIEU_THU->{cacChiTiet.put("Ghi chú",dauTien);cacChiTiet.put("Số hóa đơn",thuHai);}
                case PHIEU_HOAN_TRA->{cacChiTiet.put("Lý do",dauTien);cacChiTiet.put("Số hóa đơn",thuHai);}
            }
            return new Phieu(type,rs.getInt("id"),rs.getInt("visitId"),rs.getString("code"),ngay==null?null:ngay.toLocalDateTime(),rs.getString("status"),rs.getString("patientCode"),rs.getString("patientName"),rs.getString("phone"),rs.getString("department"),rs.getString("author"),rs.getBigDecimal("amount"),rs.getBigDecimal("paid"),cacChiTiet);
        }

    public static String safe(String s){return s==null?"":s;}
}
