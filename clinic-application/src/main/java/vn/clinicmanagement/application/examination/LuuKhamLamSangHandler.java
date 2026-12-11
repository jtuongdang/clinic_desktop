package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.add.AddChanDoanCommand;
import vn.clinicmanagement.application.examination.add.AddChanDoanHandler;
import vn.clinicmanagement.application.examination.record.RecordSinhHieuDauHieuCommand;
import vn.clinicmanagement.application.examination.record.RecordSinhHieuDauHieuHandler;
import vn.clinicmanagement.application.examination.start.StartKhamCommand;
import vn.clinicmanagement.application.examination.start.StartKhamHandler;
import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordCommand;
import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordHandler;

import java.util.function.Supplier;

public final class LuuKhamLamSangHandler {
    private LuuKhamLamSangHandler() {}

    public static String save(StartKhamHandler startExam, RecordSinhHieuDauHieuHandler recordVitals,
                              UpdateEMRLamSangRecordHandler updateRecord, AddChanDoanHandler addDiagnosis,
                              StartKhamCommand start, RecordSinhHieuDauHieuCommand vitals,
                              UpdateEMRLamSangRecordCommand record, Supplier<AddChanDoanCommand> diagnosis) {
        if (startExam != null) startExam.handle(start);
        if (recordVitals != null && vitals != null) {
            var failure = failureMessage(recordVitals.handle(vitals), "Không thể lưu sinh hiệu.");
            if (failure != null) return failure;
        }
        if (updateRecord != null) {
            var failure = failureMessage(updateRecord.handle(record), "Không thể lưu thông tin khám bệnh.");
            if (failure != null) return failure;
        }
        return addDiagnosis != null && diagnosis != null
                ? failureMessage(addDiagnosis.handle(diagnosis.get()), "Không thể lưu chẩn đoán ban đầu.") : null;
    }

    private static String failureMessage(KetQua<?> result, String fallback) {
        return result != null && !result.isSuccess()
                ? result.getError().map(error -> error.message()).orElse(fallback) : null;
    }
}
