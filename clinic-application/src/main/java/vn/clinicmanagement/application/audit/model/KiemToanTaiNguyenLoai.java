package vn.clinicmanagement.application.audit.model;

/** Danh sach loai tai nguyen duoc theo doi trong nhat ky. */
public enum KiemToanTaiNguyenLoai {
    // Nguoi dung la nhan vien
    EMPLOYEE,
    // Ho so benh nhan
    PATIENT,
    // The bao hiem
    INSURANCE,
    // Luot kham
    VISIT,
    // Don thuoc
    PRESCRIPTION,
    // Hoa don
    INVOICE,
    // Ma tran phan quyen
    PERMISSION_MATRIX,
    // Tham so he thong
    SYSTEM_PARAMETER,
    // Phieu nhap kho
    INVENTORY_RECEIPT,
    // Phieu xuat kho
    INVENTORY_ISSUE,
    // Dinh muc tu truc
    CABINET_PAR,
    // Pham vi su dung tu truc
    CABINET_SCOPE,
    // Phieu kiem ke kho
    STOCKTAKE,
    // Mat hang
    ITEM,
    // Phieu chi dinh dich vu
    SERVICE_ORDER,
    // Danh muc dich vu
    SERVICE_CATALOG,
    // Giao dich vat tu tieu hao dich vu
    SERVICE_CONSUMPTION,
    // Ban ghi cham cong
    ATTENDANCE,
    // Ky luong
    PAYROLL_PERIOD,
    // Dong chi tiet bang luong
    PAYROLL_LINE
}
