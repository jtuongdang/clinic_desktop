package vn.clinicmanagement.application.reports.interfaces;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.lock.KhoaEMRBienNhan;
import vn.clinicmanagement.application.examination.lock.KhoaEMRCommand;

@FunctionalInterface
public interface IKhoaBenhAnDienTu {
    KetQua<KhoaEMRBienNhan> lock(KhoaEMRCommand command);
}
