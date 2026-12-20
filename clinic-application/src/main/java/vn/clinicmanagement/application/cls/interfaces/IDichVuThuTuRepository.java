package vn.clinicmanagement.application.cls.interfaces;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public interface IDichVuThuTuRepository {
    Map<Integer,Integer> getThuTuDichVu() throws IOException;
    void saveThuTuDichVu(List<Integer> danhSachMaDichVu) throws IOException;
}
