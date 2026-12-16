package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.examination.KyDuyetTaiLieuRepository;
import vn.clinicmanagement.infrastructure.persistence.examination.KyDuyetTaiLieuRepository.SignatureRecord;

import java.time.format.DateTimeFormatter;

public final class KyDuyetTaiLieuDichVu {
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private KyDuyetTaiLieuDichVu() {}

    // Ghi nhận thao tác
    public static String recordAction(String docType, String refCode, String title, String contentSummary, String status, String note) {
        return recordActionAndReturn(docType, refCode, title, contentSummary, status, note).signerName();
    }

    // Ghi nhận thao tác và return
    public static SignatureRecord recordActionAndReturn(
            String docType, String refCode, String title, String contentSummary, String status, String note) {
        var auth = KhamBenhPhienNguCanh.current();
        int userId = auth != null ? auth.employeeId() : 1;
        return KyDuyetTaiLieuRepository.recordActionAndReturn(
                docType, refCode, title, contentSummary, status, note, userId, NguoiDungPhien.getInstance().getFullName());
    }

    // Xử lý mới nhất hồ sơ
    public static SignatureRecord latestRecord(String docType, String refCode) {
        return KyDuyetTaiLieuRepository.latestRecord(docType, refCode);
    }

    // Xử lý mới nhất trạng thái
    public static String latestStatus(String docType, String refCode) {
        return KyDuyetTaiLieuRepository.latestStatus(docType, refCode);
    }

    // Xử lý chữ ký loại nội dung chữ
    public static String signatureTypeText(SignatureRecord rec) {
        if (rec == null || rec.isCancelled()) return "Loại chữ ký :  ---";
        if (rec.isSignedOrApproved()) return "Loại chữ ký :  Chữ ký điện tử nội bộ (SHA-256)";
        return "Loại chữ ký :  Đã lưu nháp hồ sơ";
    }

    // Xử lý validity nội dung chữ
    public static String validityText(SignatureRecord rec) {
        if (rec == null) return "Hiệu lực :       Chưa ký";
        if (rec.isCancelled()) return "Hiệu lực :       Đã hủy chữ ký";
        if (rec.isSignedOrApproved()) {
            String when = rec.signedAt() != null ? rec.signedAt().format(DT_FMT) : "";
            return "Hiệu lực :       Hợp lệ (" + when + ")";
        }
        return "Hiệu lực :       Chưa ký xác nhận";
    }

    // Xác minh báo cáo
    public static String verifyReport(String docType, String refCode, String contentSummary, String baseInfo) {
        SignatureRecord rec = latestRecord(docType, refCode);
        if (rec == null) {
            return baseInfo + "\n\nTrạng thái chữ ký: CHƯA KÝ ĐIỆN TỬ.";
        }
        if (rec.isCancelled()) {
            return baseInfo + "\n\nTrạng thái chữ ký: ĐÃ HỦY KÝ bởi " + rec.signerName()
                    + (rec.signedAt() != null ? " lúc " + rec.signedAt().format(DT_FMT) : "") + ".";
        }
        String currentHash = KyDuyetTaiLieuRepository.computeContentHash(docType, refCode, contentSummary);
        boolean intact = rec.contentHash() != null && rec.contentHash().equalsIgnoreCase(currentHash);
        String shortHash = rec.contentHash() != null && rec.contentHash().length() >= 16
                ? rec.contentHash().substring(0, 16).toUpperCase() + "..."
                : String.valueOf(rec.contentHash());
        return baseInfo
                + "\n\n• Trạng thái: " + rec.displayStatus()
                + "\n• Loại chữ ký: Chữ ký điện tử nội bộ EMR (SHA-256)"
                + "\n• Thời gian ký: " + (rec.signedAt() != null ? rec.signedAt().format(DT_FMT) : "---")
                + "\n• Mã xác thực: " + shortHash
                + "\n• Kiểm tra toàn vẹn: " + (intact ? "HỢP LỆ — Nội dung không bị chỉnh sửa sau khi ký." : "CẢNH BÁO — Nội dung phiếu đã thay đổi sau thời điểm ký!");
    }
}
