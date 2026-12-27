package vn.clinicmanagement.application.facility.interfaces;

import java.util.Map;

public interface IThongTinCoSoInRepository {
    CoSo getThongTinCoSoIn(int maCoSo);

    public record CoSo(String name, String address, String phone, Map<String, String> parameters) {}
}
