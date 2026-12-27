package vn.clinicmanagement.application.payroll.interfaces;

import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;

import vn.clinicmanagement.application.common.KetQua;

import java.util.List;

/** Cổng đọc/ghi bảng cấu hình tham số lương. */
public interface ICauHinhThamSoLuongRepository {
    List<CauHinhThamSoLuongDTO> getDanhSachThamSoLuong();

    KetQua<Integer> saveThamSoLuong(CauHinhThamSoLuongDTO policy, int actorId);

    KetQua<Integer> deleteThamSoLuong(int id, int actorId);
}
