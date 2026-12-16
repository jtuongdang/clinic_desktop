package vn.clinicmanagement.domain.common.enums;

public enum LoaiMatHang {
    THUOC(1, "Thuốc"),
    VAT_TU(2, "Vật tư y tế"),
    HOA_CHAT(3, "Hóa chất");

    private final int value;
    private final String description;

    LoaiMatHang(int value, String description) {
        this.value = value;
        this.description = description;
    }

    public int getValue() { return value; }
    public String getDescription() { return description; }

    public static LoaiMatHang fromValue(int value) {
        for (LoaiMatHang item : values()) {
            if (item.value == value) return item;
        }
        throw new IllegalArgumentException("Unknown LoaiItem value: " + value);
    }
}
