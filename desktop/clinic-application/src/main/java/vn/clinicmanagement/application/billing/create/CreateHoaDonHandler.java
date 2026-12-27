package vn.clinicmanagement.application.billing.create;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.common.support.XuLyLoiVaGiaoDich;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class CreateHoaDonHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<CreateHoaDonCommand, CreateHoaDonBienNhan> {


    private final IHoaDonRepository hoaDonKhoLuuTruThanhVien2;
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    public CreateHoaDonHandler(
            IHoaDonRepository invoiceRepository,
            ILuotKhamRepository visitRepository,
            IKiemToanWriteRepository auditWritePort) {
        this(invoiceRepository, visitRepository, auditWritePort, XuLyLoiVaGiaoDich.directTransaction());
    }

    public CreateHoaDonHandler(IHoaDonRepository invoiceRepository, ILuotKhamRepository visitRepository,
            IKiemToanWriteRepository auditWritePort,
            ITransactionBoundary transactions) {
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions);
        this.hoaDonKhoLuuTruThanhVien2 = Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    @Override
    public KetQua<CreateHoaDonBienNhan> handle(CreateHoaDonCommand command) {
        return quanLyGiaoDichThanhVien.inTransaction(() -> handleInTransaction(command));
    }

    private KetQua<CreateHoaDonBienNhan> handleInTransaction(CreateHoaDonCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh tạo hóa đơn không được để trống.");
        }

        // 1. Phân quyền vai trò
        PhanQuyenNguCanh auth = command.nguCanhPhanQuyen();
        if (phamViDuLieu(auth, "VIEN_PHI", HanhDongQuyen.TAO).isEmpty()) {
            GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.BILL_INVOICE_CREATED, KiemToanTaiNguyenLoai.INVOICE, 0,
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Tài khoản không có quyền lập hóa đơn viện phí.");
        }

        // 2. Kiểm tra dữ liệu đầu vào
        if (command.idLuotKham() <= 0) {
            return KetQua.failure("INVALID_VISIT", "Mã lượt khám không hợp lệ.");
        }
        if (command.idBenhNhan() <= 0) {
            return KetQua.failure("INVALID_PATIENT", "Mã bệnh nhân không hợp lệ.");
        }
        if (command.idCoSo() <= 0 || command.idCoSo() != auth.idCoSo()) {
            return KetQua.failure("INVALID_FACILITY", "Mã cơ sở không hợp lệ.");
        }
        if (command.cacMatHang() == null || command.cacMatHang().isEmpty()) {
            return KetQua.failure("EMPTY_ITEMS", "Danh sách chi tiết hóa đơn không được để trống.");
        }

        // 3. Kiểm tra sự tồn tại của lượt khám
        Optional<LuotKham> luotKhamTuyChon = luotKhamKhoLuuTruThanhVien2.findTheoId(command.idLuotKham());
        if (luotKhamTuyChon.isEmpty()) {
            return KetQua.failure("VISIT_NOT_FOUND", "Không tìm thấy lượt khám với mã: " + command.idLuotKham());
        }
        if (luotKhamTuyChon.get().getMaCoSo() != auth.idCoSo()
                || luotKhamTuyChon.get().getMaBenhNhan() != command.idBenhNhan()) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Lượt khám không thuộc cơ sở hoặc bệnh nhân đã chọn.");
        }

        // 4. Kiểm tra xem lượt khám đã có hóa đơn chưa (mỗi lượt khám 1 hóa đơn chính)
        Optional<HoaDon> hienCoHoaDon = hoaDonKhoLuuTruThanhVien2.getHoaDonTheoLuotKham(command.idLuotKham());
        if (hienCoHoaDon.isPresent()) {
            return KetQua.failure("INVOICE_ALREADY_EXISTS",
                    "Lượt khám đã có hóa đơn viện phí mã: " + hienCoHoaDon.get().getSoHoaDon());
        }

        // 5. Tính toán chi phí từng dòng & tổng cộng
        BigDecimal tongTien = BigDecimal.ZERO;
        for (HoaDonMatHangDauVao phanTu : command.cacMatHang()) {
            if (phanTu == null) {
                return KetQua.failure("INVALID_ITEM", "Dòng chi tiết chi phí không được null.");
            }
            if (phanTu.soLuong() == null || phanTu.soLuong().compareTo(BigDecimal.ZERO) <= 0) {
                return KetQua.failure("INVALID_QUANTITY", "Số lượng trong chi tiết phải > 0: " + phanTu.moTa());
            }
            if (phanTu.donGia() == null || phanTu.donGia().compareTo(BigDecimal.ZERO) < 0) {
                return KetQua.failure("INVALID_PRICE", "Đơn giá không được âm: " + phanTu.moTa());
            }
            BigDecimal thanhTien = phanTu.soLuong().multiply(phanTu.donGia());
            tongTien = tongTien.add(thanhTien);
        }

        BigDecimal baoHiemDaTra = command.soTienBaoHiemDaTra() != null && command.soTienBaoHiemDaTra().compareTo(BigDecimal.ZERO) > 0
                ? command.soTienBaoHiemDaTra()
                : BigDecimal.ZERO;
        if (baoHiemDaTra.compareTo(tongTien) > 0) {
            baoHiemDaTra = tongTien;
        }

        BigDecimal tamUng = command.soTienTamUng() != null && command.soTienTamUng().compareTo(BigDecimal.ZERO) > 0
                ? command.soTienTamUng()
                : BigDecimal.ZERO;

        BigDecimal giamGia = command.soTienGiamGia() != null && command.soTienGiamGia().compareTo(BigDecimal.ZERO) > 0
                ? command.soTienGiamGia()
                : BigDecimal.ZERO;

        // Tính số tiền bệnh nhân cần chi trả sau BHYT, tạm ứng và giảm giá
        BigDecimal benhNhanDongChiTra = tongTien.subtract(baoHiemDaTra).subtract(tamUng).subtract(giamGia);
        if (benhNhanDongChiTra.compareTo(BigDecimal.ZERO) < 0) {
            benhNhanDongChiTra = BigDecimal.ZERO;
        }

        // 6. Khởi tạo đối tượng Hóa Đơn & chi tiết
        String soHoaDon = generateInvoiceNumber(command.idLuotKham());
        HoaDon hoaDon = new HoaDon();
        hoaDon.setSoHoaDon(soHoaDon);
        hoaDon.setMaLuotKham(command.idLuotKham());
        hoaDon.setMaBenhNhan(command.idBenhNhan());
        hoaDon.setMaCoSo(command.idCoSo());
        hoaDon.setNgayLap(LocalDateTime.now());
        hoaDon.setTongTien(tongTien);
        hoaDon.setSoTienBaoHiemChiTra(baoHiemDaTra);
        hoaDon.setSoTienTamUng(tamUng);
        hoaDon.setSoTienGiamGia(giamGia);
        hoaDon.setChietKhauPhanTram(command.phanTramGiamGia() != null ? command.phanTramGiamGia() : BigDecimal.ZERO);
        hoaDon.setLyDoGiamGia(command.lyDoGiamGia() != null ? command.lyDoGiamGia() : "");
        hoaDon.setSoTienBenhNhanChiTra(benhNhanDongChiTra);
        hoaDon.setDaThanhToan(BigDecimal.ZERO);
        hoaDon.setTrangThai(benhNhanDongChiTra.compareTo(BigDecimal.ZERO) == 0 ? TrangThaiHoaDon.DA_THANH_TOAN : TrangThaiHoaDon.CHO_THANH_TOAN);
        hoaDon.setGhiChu(command.ghiChu() != null ? command.ghiChu() : "");

        for (HoaDonMatHangDauVao phanTu : command.cacMatHang()) {
            ChiTietHoaDon chiTiet = new ChiTietHoaDon();
            chiTiet.setLoaiDoiTuong(phanTu.loaiMatHang() != null ? phanTu.loaiMatHang() : "DICH_VU");
            chiTiet.setMaDoiTuong(phanTu.idNguon());
            chiTiet.setMoTa(phanTu.moTa() != null ? phanTu.moTa() : "");
            chiTiet.setSoLuong(phanTu.soLuong());
            chiTiet.setDonGia(phanTu.donGia());
            hoaDon.addChiTiet(chiTiet);
        }

        hoaDon.setCreatedBy(auth.idNhanVien());
        // 7. Lưu trữ
        HoaDon daLuu = hoaDonKhoLuuTruThanhVien2.luu(hoaDon);
        int maHoaDon = daLuu != null && daLuu.getId() != null ? daLuu.getId() : 0;

        vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo.synchronizeDebt(
                hoaDonKhoLuuTruThanhVien2, hoaDon, auth.idNhanVien(), null);

        // 8. Ghi nhật ký kiểm toán
        GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                KiemToanHanhDongMa.BILL_INVOICE_CREATED, KiemToanTaiNguyenLoai.INVOICE, maHoaDon,
                KiemToanKetQua.SUCCESS, null);

        CreateHoaDonBienNhan phieuThu = new CreateHoaDonBienNhan(
                maHoaDon,
                hoaDon.getSoHoaDon(),
                hoaDon.getMaLuotKham(),
                hoaDon.getMaBenhNhan(),
                hoaDon.getMaCoSo(),
                hoaDon.getNgayLap(),
                hoaDon.getTongTien(),
                hoaDon.getSoTienBaoHiemChiTra(),
                hoaDon.getSoTienTamUng(),
                hoaDon.getSoTienGiamGia(),
                hoaDon.getSoTienBenhNhanChiTra(),
                hoaDon.getDaThanhToan(),
                hoaDon.getTrangThai()
        );

        return KetQua.success(phieuThu);
    }

    private String generateInvoiceNumber(int visitId) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"));
        int hauTo = 1000 + Math.abs(visitId % 9000);
        return "HD" + timestamp + "-" + hauTo;
    }
}
