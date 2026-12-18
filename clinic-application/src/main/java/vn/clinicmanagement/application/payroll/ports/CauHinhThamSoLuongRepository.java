package vn.clinicmanagement.application.payroll.ports;

import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;

import vn.clinicmanagement.application.common.KetQua;

import java.util.List;

/** Cổng đọc/ghi bảng cấu hình tham số lương. */
public interface CauHinhThamSoLuongRepository {
    List<CauHinhThamSoLuongDTO> layDanhSachThamSoLuong();

    KetQua<Integer> luuThamSoLuong(CauHinhThamSoLuongDTO policy, int actorId);

    KetQua<Integer> xoaThamSoLuong(int id, int actorId);
}
