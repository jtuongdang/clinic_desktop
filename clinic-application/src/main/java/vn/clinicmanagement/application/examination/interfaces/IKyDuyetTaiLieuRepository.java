package vn.clinicmanagement.application.examination.interfaces;

import java.time.LocalDateTime;

public interface IKyDuyetTaiLieuRepository {
    String computeContentHash(String loaiTaiLieu, String maThamChieu, String tomTatNoiDung);
    SignatureRecord recordVaLayBanGhiKyDuyet(String loaiTaiLieu,
             String maThamChieu,
             String tieuDe,
             String tomTatNoiDung,
             String trangThai,
             String ghiChu,
             int maNhanVien,
             String tenNhanVien);
    String getTrangThaiMoiNhat(String loaiTaiLieu, String maThamChieu);
    SignatureRecord findBanGhiMoiNhat(String loaiTaiLieu, String maThamChieu);

    public record SignatureRecord(
                String status,
                String signerName,
                LocalDateTime signedAt,
                String contentHash,
                String note
        ) {
            public boolean isDaKyHoacDuyet() {
                return "DA_KY".equals(status) || "DA_DUYET".equals(status);
            }

            public boolean isDaHuy() {
                return "DA_HUY".equals(status);
            }

            public String trangThaiHienThi() {
                return switch (status == null ? "" : status) {
                    case "DA_KY" -> "Đã ký (" + signerName + ")";
                    case "DA_DUYET" -> "Đã duyệt (" + signerName + ")";
                    case "DA_LUU" -> "Đã lưu hồ sơ";
                    case "DA_HUY" -> "Đã hủy ký";
                    default -> status != null ? status : "Chưa ký !";
                };
            }
        }
}
