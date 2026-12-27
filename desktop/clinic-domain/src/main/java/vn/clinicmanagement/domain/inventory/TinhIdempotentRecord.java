package vn.clinicmanagement.domain.inventory;
import vn.clinicmanagement.domain.common.BaseEntity;
import java.time.LocalDateTime;

public class TinhIdempotentRecord extends BaseEntity<Integer> {
    private String khoaChongLap = "";
    private String tenThaoTac = "";
    private String phanHoiNoiDung;
    private int maTrangThai = 200;
    private LocalDateTime thoiGianHanDung = LocalDateTime.now().plusHours(24);

    public TinhIdempotentRecord() {}
    public String getIdempotencyKey() { return khoaChongLap; }
    public void setIdempotencyKey(String idempotencyKey) { this.khoaChongLap = idempotencyKey; }
    public String getOperationName() { return tenThaoTac; }
    public void setOperationName(String operationName) { this.tenThaoTac = operationName; }
    public String getResponsePayload() { return phanHoiNoiDung; }
    public void setResponsePayload(String responsePayload) { this.phanHoiNoiDung = responsePayload; }
    public int getStatusCode() { return maTrangThai; }
    public void setStatusCode(int statusCode) { this.maTrangThai = statusCode; }
    public LocalDateTime getExpiryTime() { return thoiGianHanDung; }
    public void setExpiryTime(LocalDateTime expiryTime) { this.thoiGianHanDung = expiryTime; }
}
