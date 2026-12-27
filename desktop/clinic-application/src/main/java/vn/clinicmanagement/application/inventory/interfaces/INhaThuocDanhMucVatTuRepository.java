package vn.clinicmanagement.application.inventory.interfaces;

import java.util.List;

public interface INhaThuocDanhMucVatTuRepository {
    List<VatTuRow> getDanhMucVatTuNhaThuoc();

    public record VatTuRow(
                int id, String code, String equivalentCode, String name,
                String unit, String packing, String manufacturer, String origin,
                String group, Boolean insured, String itemType
        ) {}
}
