package vn.clinicmanagement.infrastructure.persistence.baocao.map;

import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoDoanhThuRepository;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoKhoRepository;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoLuotKhamRepository;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoMoRongRepository;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import vn.clinicmanagement.infrastructure.persistence.baocao.*;

public final class MatHangThongKeMap {
    private MatHangThongKeMap() {}

    public static MatHang readDongMatHang(ResultSet rs) throws SQLException {
            MatHang mh = new MatHang();
            mh.setId(rs.getInt("id"));
            mh.setMaItem(rs.getString("maItem"));
            mh.setTenItem(rs.getString("tenItem"));
            mh.setDonViCoBan(rs.getString("donViCoBan"));
            mh.setGiaNhapMacDinh(nonNull(rs.getBigDecimal("giaNhapMacDinh")));
            mh.setGiaBanMacDinh(nonNull(rs.getBigDecimal("giaBanMacDinh")));
            mh.setTonToiThieu(nonNull(rs.getBigDecimal("tonToiThieu")));
            return mh;
        }

    public static BigDecimal nonNull(BigDecimal value) {
            return value != null ? value : BigDecimal.ZERO;
        }
}
