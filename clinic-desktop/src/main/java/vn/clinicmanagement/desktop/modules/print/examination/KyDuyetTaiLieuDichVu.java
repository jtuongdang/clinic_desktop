package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.examination.KyDuyetTaiLieuRepository;

public final class KyDuyetTaiLieuDichVu {
    private KyDuyetTaiLieuDichVu() {}

    public static String recordAction(String docType, String refCode, String title, String contentSummary, String status, String note) {
        var auth = KhamBenhPhienNguCanh.current();
        int userId = auth != null ? auth.employeeId() : 1;
        return KyDuyetTaiLieuRepository.recordAction(
                docType, refCode, title, contentSummary, status, note, userId, NguoiDungPhien.getInstance().getFullName());
    }

    public static String latestStatus(String docType, String refCode) {
        return KyDuyetTaiLieuRepository.latestStatus(docType, refCode);
    }
}
