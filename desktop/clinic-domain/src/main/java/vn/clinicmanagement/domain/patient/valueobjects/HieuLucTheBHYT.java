package vn.clinicmanagement.domain.patient.valueobjects;

import vn.clinicmanagement.domain.common.valueobjects.NgayKhoang;

import java.io.Serializable;
import java.time.LocalDate;

/** Value Object bất biến biểu diễn khoảng hiệu lực thẻ BHYT dựa trên {@link NgayKhoang}. */
public record HieuLucTheBHYT(NgayKhoang khoangHieuLuc) implements Serializable {
    public HieuLucTheBHYT(LocalDate ngayBatDau, LocalDate ngayHetHan) {
        this(new NgayKhoang(ngayBatDau, ngayHetHan));
    }

    public LocalDate ngayBatDau() {
        return khoangHieuLuc != null ? khoangHieuLuc.getStartDate() : null;
    }

    public LocalDate ngayHetHan() {
        return khoangHieuLuc != null ? khoangHieuLuc.getEndDate() : null;
    }

    public boolean conHieuLucTai(LocalDate date) {
        if (date == null || khoangHieuLuc == null) return false;
        LocalDate ketThuc = khoangHieuLuc.getEndDate();
        if (ketThuc != null && date.isAfter(ketThuc)) return false;
        LocalDate batDau = khoangHieuLuc.getStartDate();
        return batDau == null || !date.isBefore(batDau);
    }

    public boolean isDaHetHanTai(LocalDate date) {
        LocalDate ketThuc = ngayHetHan();
        return date != null && ketThuc != null && date.isAfter(ketThuc);
    }
}
