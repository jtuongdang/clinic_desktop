package vn.clinicmanagement.infrastructure.persistence.hethong.map;

import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongBangQuanTriRepository.DepartmentRecord;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongBangQuanTriRepository.OptionItem;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongBangQuanTriRepository.RoomRecord;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongBangQuanTriRepository.WarehouseRecord;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

public final class HeThongBangQuanTriMap {
    private HeThongBangQuanTriMap() {
    }

    public static OptionItem readLuaChonCoSo(ResultSet row) throws SQLException {
        return new OptionItem(row.getInt(1), Objects.toString(row.getString(2), ""));
    }

    public static OptionItem readLuaChonKhoa(ResultSet row) throws SQLException {
        String tenKhoa = Objects.toString(row.getString(2), "").trim();
        String tenCoSo = Objects.toString(row.getString(3), "").trim();
        String tenHienThi = tenCoSo.isEmpty() ? tenKhoa : tenKhoa + " — " + tenCoSo;
        return new OptionItem(row.getInt(1), tenHienThi);
    }

    public static OptionItem readLuaChonNhanVien(ResultSet row) throws SQLException {
        int id = row.getInt(1);
        String hoTen = Objects.toString(row.getString(2), "").trim();
        return new OptionItem(id, hoTen.isEmpty() ? "NV #" + id : hoTen);
    }

    public static DepartmentRecord readDongKhoa(ResultSet row) throws SQLException {
        return new DepartmentRecord(row.getInt(1), row.getInt(2), Objects.toString(row.getString(3), ""),
                Objects.toString(row.getString(4), ""), row.getBoolean(5));
    }

    public static RoomRecord readDongPhongKham(ResultSet row) throws SQLException {
        return new RoomRecord(row.getInt(1), row.getInt(2), Objects.toString(row.getString(3), ""),
                Objects.toString(row.getString(4), ""), row.getBoolean(5));
    }

    public static WarehouseRecord readDongKho(ResultSet row) throws SQLException {
        Object managerValue = row.getObject(5);
        Integer managerId = managerValue instanceof Number number ? number.intValue() : null;
        String status = Objects.toString(row.getString(6), "HOAT_DONG");
        return new WarehouseRecord(row.getInt(1), row.getInt(2), Objects.toString(row.getString(3), ""),
                Objects.toString(row.getString(4), "KHO_LE"), managerId, "HOAT_DONG".equalsIgnoreCase(status));
    }
}
