package vn.clinicmanagement.application.examination.dto;

import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record LuotKhamChiTietDTO(
        int idLuotKham,
        int idBenhNhan,
        Integer idBacSi,
        int idCoSo,
        int idKhoa,
        Integer idPhong,
        String hienThiHangDoi,
        Integer soThuTu,
        TrangThaiLuotKham trangThai,
        String lyDoKham,
        String dienBienLamSang,
        String tienSuBanThan,
        String tienSuGiaDinh,
        String khamToanThan,
        String khamCoQuan,
        String tomTat,
        String keHoachDieuTri,
        String loiDanBacSi,
        KetQuaDieuTri ketQuaDieuTri,
        HuongXuTri tieuHao,
        LocalDate ngayTaiKham,
        boolean hoSoDienTuDaKhoa,
        LocalDateTime thoiDiemKhoaHoSoDienTu,
        Integer nguoiKhoaHoSoDienTu,
        String chuKyHoSoDienTu,
        LocalDateTime thoiDiemBatDau,
        LocalDateTime thoiDiemHoanThanh) {
}
