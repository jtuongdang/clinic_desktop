package vn.clinicmanagement.domain.common.valueobjects;

import java.io.Serializable;
import java.time.LocalDate;

/** Value Object bất biến biểu diễn thông tin định danh CCCD/CMND. */
public record GiayToCccd(String soCccd, LocalDate ngayCap, String noiCap) implements Serializable {
    public static final GiayToCccd EMPTY = new GiayToCccd(null, null, null);

    public GiayToCccd {
        soCccd = soCccd != null ? soCccd.trim() : null;
        noiCap = noiCap != null ? noiCap.trim() : null;
    }

    public boolean hasSoCccd() {
        return soCccd != null && !soCccd.isBlank();
    }
}
