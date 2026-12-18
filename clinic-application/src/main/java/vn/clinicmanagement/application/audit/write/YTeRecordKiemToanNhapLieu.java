package vn.clinicmanagement.application.audit.write;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;

import java.time.Instant;
import java.util.UUID;

/** Du lieu kiem toan gan voi benh an cua mot luot kham */
public record YTeRecordKiemToanNhapLieu(
        // Ma luot kham co benh an duoc truy cap.
        int idLuotKham,
        // Ma nhan vien thuc hien.
        int idNhanVienTacDong,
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

    // Kiem tra ma luot kham va sieu du lieu kiem toan.
    public YTeRecordKiemToanNhapLieu {
        if (idLuotKham <= 0) throw new IllegalArgumentException("visitId must be positive.");
        if (idNhanVienTacDong <= 0) throw new IllegalArgumentException("actorEmployeeId must be positive.");
        KiemToanSieuDuLieuKiemTra.kiemTraSieuDuLieuKiemToan(idNhanVienTacDong, idVaiTro, maVaiTro, idCoSo, idKhoa, maHanhDong,
                KiemToanTaiNguyenLoai.VISIT, idLuotKham, ketQua, thoiDiemPhatSinhUTC, idMayTram, maTuongQuan);
    }

    // Lay loai tai nguyen co dinh la luot kham.
    public KiemToanTaiNguyenLoai resourceType() {
        return KiemToanTaiNguyenLoai.VISIT;
    }

    // Lay ma luot kham lam ma tai nguyen.
    public int resourceId() {
        return idLuotKham;
    }
}
