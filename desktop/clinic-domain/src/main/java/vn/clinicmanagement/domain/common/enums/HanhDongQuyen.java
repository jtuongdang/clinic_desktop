package vn.clinicmanagement.domain.common.enums;

public enum HanhDongQuyen {
    XEM(1, "Xem"),
    TAO(2, "Tạo"),
    SUA(3, "Sửa"),
    XOA(4, "Xóa"),
    DUYET(5, "Duyệt"),
    IN(6, "In"),
    XUAT_FILE(7, "Xuất file"),
    MO_KHOA_EMR(8, "Mở khóa EMR"),
    AUDIT_READ(9, "Đọc nhật ký kiểm toán"),
    XUAT_KHO(10, "Xuất kho"),
    NHAN_KHO(11, "Nhận kho"),
    DAO_GIAO_DICH(12, "Đảo giao dịch"),
    GHI_NHAN_TIEU_HAO(13, "Ghi nhận tiêu hao dịch vụ"),
    XEM_BAO_CAO_DOANH_THU(14, "Xem báo cáo doanh thu"),
    XEM_BAO_CAO_KHO(15, "Xem báo cáo kho"),
    XEM_BAO_CAO_LUOT_KHAM(16, "Xem báo cáo lượt khám"),
    KHOA_BENH_AN(17, "Khóa bệnh án"),
    GHI_NHAN_THANH_TOAN(18, "Ghi nhận thanh toán"),
    DOI_DOI_TUONG_CHI_TRA(19, "Đổi đối tượng chi trả"),
    QUAN_LY_PHAN_QUYEN(20, "Quản lý ma trận quyền"),
    XEM_TAT_CA_KHOA(21, "Xem kho của tất cả khoa"),
    QUAN_LY_TU_TRUC(22, "Quản lý phân công tủ trực"),
    XEM_LUONG(23, "Xem bảng lương"),
    QUAN_LY_LUONG(24, "Quản lý kỳ và bảng lương"),
    CAU_HINH_LUONG(25, "Cấu hình tham số lương"),
    XEM_LUOT_TOAN_KHOA(26, "Xem lượt khám toàn khoa"),
    THAO_TAC_TOAN_CO_SO(27, "Thao tác bệnh án toàn cơ sở"),
    THAO_TAC_LUOT_TOAN_KHOA(28, "Thao tác lượt khám toàn khoa"),
    XEM_BAO_CAO_TOAN_CO_SO(29, "Xem báo cáo toàn cơ sở"),
    TIEP_DON_TOAN_CO_SO(30, "Tiếp đón toàn cơ sở"),
    XAC_NHAN(31, "Xác nhận lịch hẹn"),
    HUY(32, "Hủy lịch hẹn"),
    GHI_NHAN_DEN_KHAM(33, "Ghi nhận đến khám"),
    XEM_HANG_DOI(34, "Xem hàng đợi viện phí"),
    XEM_HOA_DON(35, "Xem hóa đơn"),
    XEM_CONG_NO(36, "Xem công nợ"),
    IN_BIEN_NHAN(37, "In biên nhận"),
    XEM_DU_LIEU_CA_NHAN(38, "Xem dữ liệu nhân sự cá nhân"),
    QUAN_LY_LICH_TRUC(39, "Quản lý lịch trực"),
    QUAN_LY_CHAM_CONG(40, "Quản lý chấm công"),
    CHOT_KY_LUONG(41, "Chốt kỳ lương"),
    HOAN_TIEN(42, "Hoàn tiền viện phí"),
    HOAN_TAT_KHAM(43, "Hoàn tất khám"),
    KY(44, "Ký bệnh án"),
    KY_DON(45, "Ký đơn thuốc"),
    HUY_CHI_DINH(46, "Hủy chỉ định"),
    TIEP_NHAN(47, "Tiếp nhận chỉ định"),
    LAY_MAU(48, "Lấy mẫu xét nghiệm"),
    NHAP_KET_QUA(49, "Nhập kết quả"),
    DUYET_KET_QUA(50, "Duyệt và phát hành kết quả"),
    CAP_PHAT(51, "Cấp phát thuốc"),
    XEM_HANH_CHINH(52, "Xem thông tin hành chính người bệnh"),
    HUY_LUOT(53, "Hủy lượt tiếp đón"),
    TAO_PHIEU_KHO(54, "Tạo phiếu kho"),
    LAP_KIEM_KE(55, "Lập phiếu kiểm kê"),
    YEU_CAU_NHAP_BU(56, "Yêu cầu nhập bù"),
    DUYET_KIEM_KE(57, "Duyệt phiếu kiểm kê"),
    DIEU_CHINH_TON(58, "Điều chỉnh tồn kho");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    HanhDongQuyen(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    /** Ma luu trong ma tran; cac ma cu duoc doi ten sang tieng Viet khong dau. */
    public String ma() {
        return switch (this) {
            case XUAT_FILE -> "XUAT_TEP";
            case MO_KHOA_EMR -> "MO_KHOA_BENH_AN";
            case AUDIT_READ -> "DOC_NHAT_KY_KIEM_TOAN";
            default -> name();
        };
    }

    /** Giới hạn các quyền chuyên biệt vào đúng phân hệ. */
    public boolean apDungCho(String module) {
        return switch (this) {
            case AUDIT_READ -> "KIEM_TOAN".equals(module);
            case QUAN_LY_PHAN_QUYEN -> "HE_THONG".equals(module);
            case TAO_PHIEU_KHO, LAP_KIEM_KE, YEU_CAU_NHAP_BU, DUYET_KIEM_KE, DIEU_CHINH_TON, XEM_TAT_CA_KHOA, QUAN_LY_TU_TRUC -> "KHO".equals(module);
            case XEM_LUONG, QUAN_LY_LUONG, CAU_HINH_LUONG, XEM_DU_LIEU_CA_NHAN,
                    QUAN_LY_LICH_TRUC, QUAN_LY_CHAM_CONG, CHOT_KY_LUONG -> "NHAN_SU".equals(module);
            case XEM_LUOT_TOAN_KHOA, THAO_TAC_TOAN_CO_SO, THAO_TAC_LUOT_TOAN_KHOA, HOAN_TAT_KHAM, KY -> "BENH_AN_DIEN_TU".equals(module);
            case HUY_CHI_DINH, TIEP_NHAN, LAY_MAU, NHAP_KET_QUA, DUYET_KET_QUA -> "CAN_LAM_SANG".equals(module);
            case KY_DON, CAP_PHAT -> "DON_THUOC".equals(module);
            case XAC_NHAN, HUY, GHI_NHAN_DEN_KHAM -> "LICH_HEN".equals(module);
            case XEM_HANG_DOI, XEM_HOA_DON, XEM_CONG_NO, IN_BIEN_NHAN, HOAN_TIEN -> "VIEN_PHI".equals(module);
            case XEM_HANH_CHINH -> "BENH_NHAN".equals(module);
            case HUY_LUOT, TIEP_DON_TOAN_CO_SO -> "TIEP_DON".equals(module);
            case XEM_BAO_CAO_TOAN_CO_SO -> "BAO_CAO".equals(module);
            default -> !"KIEM_TOAN".equals(module);
        };
    }

    /** Phạm vi đã được áp dụng vào truy vấn hoặc bản ghi của hành động. */
    public boolean hoTroPhamVi(String phanHe, PhamViDuLieu phamVi) {
        if ("NHAN_SU".equals(phanHe) && this == XEM_DU_LIEU_CA_NHAN)
            return phamVi == PhamViDuLieu.CA_NHAN;
        if (phamVi == PhamViDuLieu.KHOA_PHONG) return apDungCho(phanHe);
        if ("LICH_HEN".equals(phanHe)) {
            return switch (this) {
                case XEM, TAO, SUA -> phamVi == PhamViDuLieu.CO_SO || phamVi == PhamViDuLieu.PHAN_CONG;
                case HUY, XAC_NHAN, GHI_NHAN_DEN_KHAM -> phamVi == PhamViDuLieu.CO_SO;
                default -> false;
            };
        }
        if (phamVi == PhamViDuLieu.CO_SO && switch (phanHe) {
            case "TRANG_CHU" -> this == XEM;
            case "DANH_MUC", "HE_THONG" -> this == XEM || this == TAO || this == SUA || this == QUAN_LY_PHAN_QUYEN;
            case "BENH_NHAN" -> this == XEM_HANH_CHINH || this == TAO || this == SUA;
            case "TIEP_DON" -> this == XEM || this == TAO || this == SUA || this == IN || this == HUY_LUOT;
            case "NHAN_SU" -> this == XEM || this == TAO || this == SUA;
            case "KHO" -> this == DUYET_KIEM_KE || this == DIEU_CHINH_TON;
            case "VIEN_PHI" -> this == HOAN_TIEN || this == DAO_GIAO_DICH;
            default -> false;
        }) return true;
        if (phamVi == PhamViDuLieu.PHAN_CONG && switch (phanHe) {
            case "BENH_NHAN" -> this == XEM_HANH_CHINH;
            case "TIEN_SU_BENH" -> this == XEM || this == TAO || this == SUA;
            case "CAN_LAM_SANG" -> this == XEM || this == TAO || this == HUY_CHI_DINH
                    || this == TIEP_NHAN || this == LAY_MAU || this == NHAP_KET_QUA || this == DUYET_KET_QUA;
            case "KHO" -> this == GHI_NHAN_TIEU_HAO;
            default -> false;
        }) return true;
        if ("BENH_AN_DIEN_TU".equals(phanHe) && phamVi == PhamViDuLieu.PHAN_CONG) {
            return switch (this) {
                case XEM, TAO, SUA, HOAN_TAT_KHAM, KY, KHOA_BENH_AN, IN -> true;
                default -> false;
            };
        }
        if ("KHO".equals(phanHe) && (phamVi == PhamViDuLieu.CO_SO || phamVi == PhamViDuLieu.KHO_DUOC_GIAO)) {
            return switch (this) {
                case XEM, TAO_PHIEU_KHO, NHAN_KHO, XUAT_KHO, LAP_KIEM_KE, YEU_CAU_NHAP_BU -> true;
                case QUAN_LY_TU_TRUC -> phamVi == PhamViDuLieu.CO_SO;
                default -> false;
            };
        }
        if ("DON_THUOC".equals(phanHe) && this == CAP_PHAT) return phamVi == PhamViDuLieu.KHO_DUOC_GIAO;
        if ("DON_THUOC".equals(phanHe) && phamVi == PhamViDuLieu.PHAN_CONG) {
            return this == TAO || this == SUA || this == KY_DON || this == XEM;
        }
        if ("KIEM_TOAN".equals(phanHe)) return this == AUDIT_READ && phamVi == PhamViDuLieu.CO_SO;
        if ("BAO_CAO".equals(phanHe)) {
            return switch (this) {
                case XEM_BAO_CAO_KHO -> phamVi == PhamViDuLieu.CO_SO || phamVi == PhamViDuLieu.KHO_DUOC_GIAO;
                case XEM_BAO_CAO_LUOT_KHAM, XEM_BAO_CAO_DOANH_THU, IN, XUAT_FILE -> phamVi == PhamViDuLieu.CO_SO;
                default -> false;
            };
        }
        if ("NHAN_SU".equals(phanHe)) {
            return switch (this) {
                case XEM_DU_LIEU_CA_NHAN -> phamVi == PhamViDuLieu.CA_NHAN;
                case QUAN_LY_LICH_TRUC, QUAN_LY_CHAM_CONG -> phamVi == PhamViDuLieu.CO_SO;
                default -> false;
            };
        }
        if ("VIEN_PHI".equals(phanHe)) {
            return switch (this) {
                case XEM_HOA_DON -> phamVi == PhamViDuLieu.CO_SO || phamVi == PhamViDuLieu.PHAN_CONG;
                case XEM_HANG_DOI, XEM_CONG_NO, IN_BIEN_NHAN, GHI_NHAN_THANH_TOAN,
                        TAO, DOI_DOI_TUONG_CHI_TRA -> phamVi == PhamViDuLieu.CO_SO;
                default -> false;
            };
        }
        return false;
    }

    /** Doc ma moi va ca ma lich su trong du lieu cu. */
    public static HanhDongQuyen tuMa(String raw) {
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("Ma hanh dong quyen bi trong.");
        String ma = raw.trim().toUpperCase(java.util.Locale.ROOT);
        return switch (ma) {
            case "XUAT_TEP", "XUAT_FILE" -> XUAT_FILE;
            case "MO_KHOA_BENH_AN", "MO_KHOA_EMR" -> MO_KHOA_EMR;
            case "DOC_NHAT_KY_KIEM_TOAN", "AUDIT_READ" -> AUDIT_READ;
            default -> valueOf(ma);
        };
    }

    public static HanhDongQuyen fromValue(int value) {
        for (HanhDongQuyen phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown HanhDongQuyen value: " + value);
    }
}
