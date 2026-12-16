package vn.clinicmanagement.application.payroll;

import vn.clinicmanagement.application.common.KetQua;

import java.util.List;

/** Cổng đọc/ghi bảng cấu hình tham số lương. */
public interface CauHinhThamSoLuongRepository {
    List<CauHinhThamSoLuongDuLieu> listAll();

    KetQua<Integer> save(CauHinhThamSoLuongDuLieu policy, int actorId);

    KetQua<Integer> delete(int id, int actorId);
}
