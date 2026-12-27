package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.khambenh.KyDuyetTaiLieuRepository;
import vn.clinicmanagement.application.examination.interfaces.IKyDuyetTaiLieuRepository.SignatureRecord;

import java.time.format.DateTimeFormatter;

public final class KyDuyetTaiLieuDichVu {
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private KyDuyetTaiLieuDichVu() {}

    // Ghi nhận thao tác
    public static String recordAction(String docType, String refCode, String title, String contentSummary, String status, String note) {
        return recordActionAndReturn(docType, refCode, title, contentSummary, status, note).signerName();
    }

    // Ghi nhận thao tác và return
    public static SignatureRecord recordActionAndReturn(
            String docType, String refCode, String title, String contentSummary, String status, String note) {
        var auth = KhamBenhPhienNguCanh.current();
        int maNguoiDung = auth != null ? auth.idNhanVien() : 1;
        return UngDungHandlerFactory.getKyDuyetTaiLieuHandler().recordVaLayBanGhiKyDuyet(
                docType, refCode, title, contentSummary, status, note, maNguoiDung, NguoiDungPhien.getInstance().getFullName());
    }

    // Xử lý mới nhất hồ sơ
    public static SignatureRecord latestRecord(String docType, String refCode) {
        return UngDungHandlerFactory.getKyDuyetTaiLieuHandler().findBanGhiMoiNhat(docType, refCode);
    }

    // Xử lý mới nhất trạng thái
    public static String latestStatus(String docType, String refCode) {
        return UngDungHandlerFactory.getKyDuyetTaiLieuHandler().getTrangThaiMoiNhat(docType, refCode);
    }

    // Xử lý chữ ký loại nội dung chữ
    public static String signatureTypeText(SignatureRecord rec) {
        if (rec == null || rec.isDaHuy()) return "Loại chữ ký :  ---";
        if (rec.isDaKyHoacDuyet()) return "Loại chữ ký :  Chữ ký điện tử nội bộ (SHA-256)";
        return "Loại chữ ký :  Đã lưu nháp hồ sơ";
    }

    // Xử lý validity nội dung chữ
    public static String validityText(SignatureRecord rec) {
        if (rec == null) return "Hiệu lực :       Chưa ký";
        if (rec.isDaHuy()) return "Hiệu lực :       Đã hủy chữ ký";
        if (rec.isDaKyHoacDuyet()) {
            String thoiDiemKy = rec.signedAt() != null ? rec.signedAt().format(DINH_DANG_NGAY_GIO) : "";
            return "Hiệu lực :       Hợp lệ (" + thoiDiemKy + ")";
        }
        return "Hiệu lực :       Chưa ký xác nhận";
    }

    // Xác minh báo cáo
    public static String verifyReport(String docType, String refCode, String contentSummary, String baseInfo) {
        SignatureRecord rec = latestRecord(docType, refCode);
        if (rec == null) {
            return baseInfo + "\n\nTrạng thái chữ ký: CHƯA KÝ ĐIỆN TỬ.";
        }
        if (rec.isDaHuy()) {
            return baseInfo + "\n\nTrạng thái chữ ký: ĐÃ HỦY KÝ bởi " + rec.signerName()
                    + (rec.signedAt() != null ? " lúc " + rec.signedAt().format(DINH_DANG_NGAY_GIO) : "") + ".";
        }
        String hienTaiMaBam = UngDungHandlerFactory.getKyDuyetTaiLieuHandler().computeContentHash(docType, refCode, contentSummary);
        boolean noiDungConNguyenVen = rec.contentHash() != null && rec.contentHash().equalsIgnoreCase(hienTaiMaBam);
        String nganMaBam = rec.contentHash() != null && rec.contentHash().length() >= 16
                ? rec.contentHash().substring(0, 16).toUpperCase() + "..."
                : String.valueOf(rec.contentHash());
        return baseInfo
                + "\n\n• Trạng thái: " + rec.trangThaiHienThi()
                + "\n• Loại chữ ký: Chữ ký điện tử nội bộ EMR (SHA-256)"
                + "\n• Thời gian ký: " + (rec.signedAt() != null ? rec.signedAt().format(DINH_DANG_NGAY_GIO) : "---")
                + "\n• Mã xác thực: " + nganMaBam
                + "\n• Kiểm tra toàn vẹn: " + (noiDungConNguyenVen ? "HỢP LỆ — Nội dung không bị chỉnh sửa sau khi ký." : "CẢNH BÁO — Nội dung phiếu đã thay đổi sau thời điểm ký!");
    }
}
