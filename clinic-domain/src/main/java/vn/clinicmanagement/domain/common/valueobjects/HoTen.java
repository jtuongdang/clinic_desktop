package vn.clinicmanagement.domain.common.valueobjects;

import java.io.Serializable;

/** Value Object bất biến biểu diễn họ và tên đầy đủ của cá nhân. */
public record HoTen(String ho, String ten) implements Serializable {
    public static final HoTen EMPTY = new HoTen(null, null);

    public HoTen {
        ho = ho != null ? ho.trim() : null;
        ten = ten != null ? ten.trim() : null;
    }

    public String dayDu() {
        String h = ho == null ? "" : ho;
        String t = ten == null ? "" : ten;
        return (h + " " + t).trim();
    }

    public boolean isEmpty() {
        return dayDu().isEmpty();
    }
}
