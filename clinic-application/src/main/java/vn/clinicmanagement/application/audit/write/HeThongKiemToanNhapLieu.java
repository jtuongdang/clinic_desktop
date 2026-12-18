package vn.clinicmanagement.application.audit.write;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;

import java.time.Instant;
import java.util.UUID;

/** Du lieu ghi nhat ky kiem toan he thong */
public record HeThongKiemToanNhapLieu(
        // Ma nhan vien thuc hien.
        Integer idNhanVienTacDong,
        // Ma vai tro dang dung.
        Integer idVaiTro,
        // Ma vai tro da chuan hoa.
        String maVaiTro,
        // Ma co so thuc hien.
        Integer idCoSo,
        // Ma khoa thuc hien.
        Integer idKhoa,
        // Hanh dong duoc ghi nhan.
        KiemToanHanhDongMa maHanhDong,
        // Loai tai nguyen duoc tac dong.
        KiemToanTaiNguyenLoai loaiTaiNguyen,
        // Ma ban ghi tai nguyen.
        Integer idTaiNguyen,
        // Ket qua cua hanh dong.
        KiemToanKetQua ketQua,
        // Ly do that bai hoac tu choi neu co.
        KiemToanLyDoMa maLyDo,
        // Thoi diem su kien theo UTC.
        Instant thoiDiemPhatSinhUTC,
        // Ma may tram thuc hien.
        String idMayTram,
        // Ma lien ket su kien.
        UUID maTuongQuan) {

    // Kiem tra tinh hop le cua cac truong kiem toan.
    public HeThongKiemToanNhapLieu {
        KiemToanSieuDuLieuKiemTra.kiemTraSieuDuLieuKiemToan(idNhanVienTacDong, idVaiTro, maVaiTro, idCoSo, idKhoa, maHanhDong,
                loaiTaiNguyen, idTaiNguyen, ketQua, thoiDiemPhatSinhUTC, idMayTram, maTuongQuan);
    }
}
