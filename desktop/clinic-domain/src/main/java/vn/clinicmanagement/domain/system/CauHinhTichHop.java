package vn.clinicmanagement.domain.system;
import vn.clinicmanagement.domain.common.BaseEntity;

public class CauHinhTichHop extends BaseEntity<Integer> {
    private String maDichVuTichHop = "";
    private String diemKetNoi = "";
    private String khoaApi;
    private String khoaBiMat;
    private boolean hoatDong = true;
    public CauHinhTichHop() {}
    public String getMaDichVuTichHop() { return maDichVuTichHop; }
    public void setMaDichVuTichHop(String maDichVuTichHop) { this.maDichVuTichHop = maDichVuTichHop; }
    public String getEndpoint() { return diemKetNoi; }
    public void setEndpoint(String endpoint) { this.diemKetNoi = endpoint; }
    public String getApiKey() { return khoaApi; }
    public void setApiKey(String apiKey) { this.khoaApi = apiKey; }
    public String getSecretKey() { return khoaBiMat; }
    public void setSecretKey(String secretKey) { this.khoaBiMat = secretKey; }
    public boolean isHoatDong() { return hoatDong; }
    public void setHoatDong(boolean hoatDong) { this.hoatDong = hoatDong; }
}
