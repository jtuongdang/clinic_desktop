package vn.clinicmanagement.application.reception.register;

import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.valueobjects.DienThoaiSo;
import vn.clinicmanagement.domain.common.valueobjects.NgayKhoang;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;

import java.time.LocalDate;

/**
 * Kiểm tra hợp lệ đầu vào và ánh xạ dữ liệu biểu mẫu tiếp đón sang thực thể bệnh nhân / BHYT.
 */
final class RegisterBenhNhanValidator {
    private RegisterBenhNhanValidator() {}

    static String validate(RegisterBenhNhanCommand command) {
        if (command == null || command.patient() == null) return "Thiếu dữ liệu người bệnh.";
        BenhNhan patient = command.patient();
        if (patient.getHo() == null || patient.getHo().isBlank() || patient.getTen() == null || patient.getTen().isBlank())
            return "Vui lòng nhập họ và tên người bệnh.";
        if (patient.getNgaySinh() == null || patient.getNgaySinh().isAfter(LocalDate.now()))
            return "Ngày sinh không hợp lệ.";
        if (patient.getNgayCapCCCD() != null
                && (patient.getNgayCapCCCD().getYear() < 1900 || patient.getNgayCapCCCD().isAfter(LocalDate.now())))
            return "Ngày cấp CCCD không hợp lệ (vui lòng nhập năm 4 chữ số, không lớn hơn ngày hiện tại).";
        if (patient.getGioiTinh() == null) return "Vui lòng chọn giới tính.";
        if (!isValidOptionalPhone(patient.getDienThoai())
                || (!isExistingPatient(patient) && !isValidOptionalPhone(patient.getNguoiLienHeDienThoai()))) {
            return "Số điện thoại người bệnh hoặc liên hệ khẩn cấp không hợp lệ.";
        }
        if (command.roomId() <= 0) return "Vui lòng chọn phòng khám.";
        if (command.serviceId() == null) return "Vui lòng chọn dịch vụ khám trước khi đăng ký.";
        if (command.serviceId() <= 0) return "Mã dịch vụ khám không hợp lệ.";
        if (command.registrationType() == null || command.registrationType().isBlank()) return "Vui lòng chọn loại đăng ký khám.";
        if (command.payerType() == null) return "Vui lòng chọn đối tượng khám.";
        if (hasInsuranceNumber(command.insurance())) {
            BaoHiem card = command.insurance();
            if (card.getNgayHetHan() == null) return "Vui lòng nhập hạn thẻ BHYT.";
            if (card.getMucHuong() < 0 || card.getMucHuong() > 100) return "Mức hưởng BHYT phải từ 0 đến 100%.";
            try {
                // Tiếp đón ghi nhận khoảng thời gian trên thẻ; việc xác định quyền lợi bảo hiểm được xử lý riêng.
                new NgayKhoang(card.getNgayBatDau(), card.getNgayHetHan());
            } catch (IllegalArgumentException ignored) {
                return "Ngày bắt đầu thẻ BHYT phải trước hoặc bằng ngày hết hạn.";
            }
        } else if (command.payerType() == DoiTuongKham.BHYT) {
            return "Đối tượng BHYT cần có số thẻ và hạn thẻ.";
        }
        return null;
    }

    static void applyPatientForm(BenhNhan patient, BenhNhan form) {
        // Mã bệnh nhân được cấp khi tạo mới và không thuộc nội dung cập nhật của repository.
        patient.setHo(form.getHo());
        patient.setTen(form.getTen());
        patient.setNgaySinh(form.getNgaySinh());
        patient.setGioiTinh(form.getGioiTinh());
        patient.setNoiSinh(form.getNoiSinh());
        patient.setSoNhaThonPho(form.getSoNhaThonPho());
        patient.setMaXa(form.getMaXa());
        patient.setDiaChi(form.getDiaChi());
        patient.setNgheNghiep(form.getNgheNghiep());
        patient.setDienThoai(normalizeOptionalPhone(form.getDienThoai()));
        patient.setEmail(form.getEmail());
        patient.setDanToc(form.getDanToc());
        patient.setQuocTich(form.getQuocTich());
        patient.setSoCCCD(form.getSoCCCD());
        patient.setNgayCapCCCD(form.getNgayCapCCCD());
        patient.setNoiCapCCCD(form.getNoiCapCCCD());
        patient.setNoiLamViec(form.getNoiLamViec());
    }

    static void applyInsuranceForm(BaoHiem card, BaoHiem form) {
        card.setSoBaoHiem(form.getSoBaoHiem());
        card.setMaNoiSong(form.getMaNoiSong());
        card.setMaNoiDangKyKCB(form.getMaNoiDangKyKCB());
        card.setNoiDangKyKCB(form.getNoiDangKyKCB());
        card.setNgayBatDau(form.getNgayBatDau());
        card.setNgayHetHan(form.getNgayHetHan());
        card.setDiaChiThe(form.getDiaChiThe());
        card.setDungTuyen(form.isDungTuyen());
        card.setMucHuong(form.getMucHuong());
        card.setCoGiayKhaiSinh(form.isCoGiayKhaiSinh());
        card.setKhongGiuThe(form.isKhongGiuThe());
        card.setMienCungChiTra(form.isMienCungChiTra());
        card.setNgayMienCungChiTra(form.getNgayMienCungChiTra());
        card.setNgayDu5NamLienTuc(form.getNgayDu5NamLienTuc());
    }

    static boolean isExistingPatient(BenhNhan patient) {
        return patient.getId() != null && patient.getId() > 0;
    }

    static boolean hasInsuranceNumber(BaoHiem insurance) {
        return insurance != null && insurance.getSoBaoHiem() != null && !insurance.getSoBaoHiem().isBlank();
    }

    static boolean isValidOptionalPhone(String value) {
        if (value == null || value.isBlank()) return true;
        try {
            new DienThoaiSo(value);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    static String normalizeOptionalPhone(String value) {
        return value == null || value.isBlank() ? value : new DienThoaiSo(value).getValue();
    }
}
