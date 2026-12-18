package vn.clinicmanagement.desktop.modules.system;

import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import vn.clinicmanagement.domain.system.ThamSoHeThong;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Triển khai InMemory phục vụ kiểm thử và chạy độc lập cho phân hệ Hệ Thống.
 */
public class HeThongBoNhoRepository implements IHeThongRepository {

    private final Map<String, ThamSoHeThong> cacThamSoThanhVien = new ConcurrentHashMap<>();
    private final List<MaTranPhanQuyen> cacQuyenThanhVien = new ArrayList<>();

    public HeThongBoNhoRepository() {
        seedDefaults();
    }

    // Xử lý seed defaults
    private void seedDefaults() {
        addParam("CLINIC_NAME", "Phòng Khám Đa Khoa JTuongTech", "Tên cơ sở phòng khám", "Tên đơn vị phòng khám");
        addParam("MAX_QUEUE_PER_DAY", "150", "Số lượt khám tối đa / ngày", "Giới hạn số lượng bệnh nhân tiếp nhận");
        addParam("SESSION_IDLE_TIMEOUT_MINUTES", "15", "Thời gian không hoạt động của phiên", "Số phút không thao tác trước khi tự khóa phiên");
        addParam("SESSION_ABSOLUTE_TIMEOUT_HOURS", "12", "Tuổi thọ tối đa của phiên", "Số giờ tối đa cho một phiên đăng nhập");
        addParam("DEFAULT_EXAM_PRICE", "150000", "Giá khám mặc định (VNĐ)", "Đơn giá khám ban đầu");
        addParam("AUTO_PRINT_PRESCRIPTION", "TRUE", "Tự động in đơn thuốc", "In ngay sau khi bác sĩ hoàn tất khám");

        addPerm(1, "SYSTEM", HanhDongQuyen.DUYET, PhamViDuLieu.TOAN_HE_THONG, true);
        addPerm(1, "EXAMINATION", HanhDongQuyen.XEM, PhamViDuLieu.KHOA_PHONG, true);
        addPerm(1, "PHARMACY", HanhDongQuyen.SUA, PhamViDuLieu.KHOA_PHONG, true);
        addPerm(1, "PARACLINICAL", HanhDongQuyen.TAO, PhamViDuLieu.KHOA_PHONG, true);
        addPerm(1, "BILLING", HanhDongQuyen.XEM, PhamViDuLieu.TOAN_HE_THONG, true);
    }

    // Thêm param
    public void addParam(String code, String value, String name, String desc) {
        ThamSoHeThong p = new ThamSoHeThong();
        p.setMaThamSo(code);
        p.setGiaTri(value);
        p.setTenThamSo(name);
        p.setMoTa(desc);
        cacThamSoThanhVien.put(code, p);
    }

    // Thêm perm
    public void addPerm(int roleId, String module, HanhDongQuyen action, PhamViDuLieu scope, boolean allowed) {
        MaTranPhanQuyen quyen = new MaTranPhanQuyen();
        quyen.setMaVaiTro(roleId);
        quyen.setPhanHe(module);
        quyen.setHanhDong(action);
        quyen.setPhamViDuLieu(scope);
        quyen.setDuocPhep(allowed);
        cacQuyenThanhVien.add(quyen);
    }

    // Lấy matrix theo vai trò mã định danh
    @Override
    public List<MaTranPhanQuyen> getMatrixByRoleId(int roleId) {
        return cacQuyenThanhVien.stream().filter(p -> p.getMaVaiTro() == roleId).toList();
    }

    // Lấy hệ thống parameter giá trị
    @Override
    public Optional<String> getSystemParameterValue(String key) {
        ThamSoHeThong p = cacThamSoThanhVien.get(key);
        return p != null ? Optional.ofNullable(p.getGiaTri()) : Optional.empty();
    }

    // Lấy tất cả hệ thống parameters
    @Override
    public List<ThamSoHeThong> getAllSystemParameters() {
        return new ArrayList<>(cacThamSoThanhVien.values());
    }

    // Cập nhật hệ thống parameter
    @Override
    public void updateSystemParameter(String key, String value, Integer updatedBy) {
        ThamSoHeThong p = cacThamSoThanhVien.get(key);
        if (p != null) {
            p.setGiaTri(value);
            p.setUpdatedBy(updatedBy);
        } else {
            addParam(key, value, key, "");
        }
    }
}
