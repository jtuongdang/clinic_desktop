package vn.clinicmanagement.application.reception.register;

import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.BenhNhanDinhDanhXungDotNgoaiLe;
import vn.clinicmanagement.domain.repositories.IBaoHiemRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanCoSoRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.time.Instant;

public final class RegisterBenhNhanHandler implements ICommandHandler<RegisterBenhNhanCommand, DangKyBienNhan> {
    private final IBenhNhanRepository cacBenhNhanThanhVien;
    private final IBenhNhanCoSoRepository benhNhanCacCoSoThanhVien;
    private final IBaoHiemRepository baoHiemCacTheThanhVien;
    private final IPhongKhamRepository cacPhongThanhVien;
    private final ITiepDonHangDoiRepository tiepDonHangDoi;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final IChiDinhDichVuRepository dichVuKhoLuuTruThanhVien;
    /** Kho hóa đơn được dùng để lập khoản phí đăng ký trong cùng giao dịch tiếp đón. */
    private final IHoaDonRepository hoaDonKhoLuuTruThanhVien2;

    public RegisterBenhNhanHandler(IBenhNhanRepository patients, IBenhNhanCoSoRepository patientFacilities,
                                   IBaoHiemRepository insuranceCards,
                                   IPhongKhamRepository rooms, ITiepDonHangDoiRepository receptionQueue,
                                   ITransactionBoundary transactions, IKiemToanWriteRepository audit,
                                   PhanQuyenDichVu authorization) {
        this(patients, patientFacilities, insuranceCards, rooms, receptionQueue,
                transactions, audit, authorization, null, null);
    }

    public RegisterBenhNhanHandler(IBenhNhanRepository patients, IBenhNhanCoSoRepository patientFacilities,
                                   IBaoHiemRepository insuranceCards,
                                   IPhongKhamRepository rooms, ITiepDonHangDoiRepository receptionQueue,
                                   ITransactionBoundary transactions, IKiemToanWriteRepository audit,
                                   PhanQuyenDichVu authorization, IChiDinhDichVuRepository serviceRepository) {
        this(patients, patientFacilities, insuranceCards, rooms, receptionQueue, transactions,
                audit, authorization, serviceRepository, null);
    }

    public RegisterBenhNhanHandler(IBenhNhanRepository patients, IBenhNhanCoSoRepository patientFacilities,
                                   IBaoHiemRepository insuranceCards, IPhongKhamRepository rooms,
                                   ITiepDonHangDoiRepository receptionQueue, ITransactionBoundary transactions,
                                   IKiemToanWriteRepository audit, PhanQuyenDichVu authorization,
                                   IChiDinhDichVuRepository serviceRepository, IHoaDonRepository invoiceRepository) {
        this.cacBenhNhanThanhVien = patients;
        this.benhNhanCacCoSoThanhVien = patientFacilities;
        this.baoHiemCacTheThanhVien = insuranceCards;
        this.cacPhongThanhVien = rooms;
        this.tiepDonHangDoi = receptionQueue;
        this.quanLyGiaoDichThanhVien = transactions;
        this.kiemToanThanhVien = audit;
        this.phanQuyenThanhVien = authorization;
        this.dichVuKhoLuuTruThanhVien = serviceRepository;
        this.hoaDonKhoLuuTruThanhVien2 = invoiceRepository;
    }

    @Override
    public KetQua<DangKyBienNhan> handle(RegisterBenhNhanCommand command) {
        String loiKiemTra = RegisterBenhNhanValidator.checkThongTinDangKyBenhNhan(command);
        if (loiKiemTra != null) return KetQua.failure("PATIENT_VALIDATION", loiKiemTra);

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        boolean existing = RegisterBenhNhanValidator.isBenhNhanDaTonTai(command.benhNhan());
        HanhDongQuyen benhNhanHanhDong = existing ? HanhDongQuyen.SUA : HanhDongQuyen.TAO;
        if (!isAuthorized(nguCanh, "BENH_NHAN", benhNhanHanhDong)
                || !isAuthorized(nguCanh, "TIEP_DON", HanhDongQuyen.TAO)) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan(), KiemToanLyDoMa.AUTH_FORBIDDEN);
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try {
                BenhNhan benhNhan = command.benhNhan();
                PhongKham phong = cacPhongThanhVien.findTheoId(command.idPhong()).orElse(null);
                if (phong == null || !phong.isHoatDong() || phong.getKhoa() == null || phong.getKhoa().getId() == null
                        || phong.getKhoa().getCoSo() == null || phong.getKhoa().getCoSo().getId() == null) {
                    return KetQua.failure("ROOM_UNAVAILABLE", "Phòng khám không hoạt động hoặc chưa gắn với cơ sở/khoa.");
                }
                boolean toanCoSoTiepDon = vn.clinicmanagement.application.reception.audit.TiepDonReadKiemToan.toanCoSo(nguCanh, phanQuyenThanhVien);
                if (phong.getKhoa().getCoSo().getId() != nguCanh.idCoSo()
                        || (!toanCoSoTiepDon && (phong.getKhoa().getId() != nguCanh.idKhoa()
                        || phong.getMaKhoa() != nguCanh.idKhoa()))) {
                    return deny(nguCanh, command.nguCanhTacNhanKiemToan(), KiemToanLyDoMa.SCOPE_MISMATCH);
                }
                int dichMaKhoa = toanCoSoTiepDon ? phong.getKhoa().getId() : nguCanh.idKhoa();

                Integer maDichVu = command.idDichVu();
                if (dichVuKhoLuuTruThanhVien == null) return KetQua.failure("SERVICE_UNAVAILABLE", "Chưa kết nối được danh mục dịch vụ khám. Vui lòng thử tải lại.");
                DanhMucDichVu daXacDinhDichVu = null;
                if (maDichVu != null) {
                    try { daXacDinhDichVu = dichVuKhoLuuTruThanhVien.findDichVuTheoId(maDichVu).orElse(null); }
                    catch (RuntimeException error) {
                        UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_VALIDATE_SERVICE", "SERVICE_CATALOG_FAILED",
                                command.nguCanhTacNhanKiemToan().maTuongQuan().toString(), error);
                        return KetQua.failure("SERVICE_CATALOG_FAILED", "Không thể kiểm tra danh mục dịch vụ khám. Vui lòng bấm Làm Mới và thử lại.");
                    }
                    if (daXacDinhDichVu == null || !daXacDinhDichVu.isHoatDong() || daXacDinhDichVu.getLoaiDichVu() != LoaiDichVu.KHAM) {
                        return KetQua.failure("SERVICE_UNAVAILABLE",
                                "Dịch vụ khám không tồn tại, không đúng loại khám hoặc đã ngừng hoạt động.");
                    }
                }

                if (existing) {
                    var theoPhamViBenhNhan = phanQuyenThanhVien.getPhamViDuLieu(nguCanh, "BENH_NHAN", benhNhanHanhDong)
                            .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent()
                            ? cacBenhNhanThanhVien.findTheoIdTrongCoSo(benhNhan.getId(), nguCanh.idCoSo())
                            : cacBenhNhanThanhVien.findTheoIdTrongPhamVi(benhNhan.getId(), nguCanh.idCoSo(), nguCanh.idKhoa());
                    if (theoPhamViBenhNhan.isEmpty()) {
                        return deny(nguCanh, command.nguCanhTacNhanKiemToan(), KiemToanLyDoMa.SCOPE_MISMATCH);
                    }
                    benhNhan = theoPhamViBenhNhan.get();
                    RegisterBenhNhanValidator.applyPatientForm(benhNhan, command.benhNhan());
                    benhNhan.setUpdatedBy(command.nguoiTao());
                    cacBenhNhanThanhVien.capNhat(benhNhan);
                } else {
                    benhNhan.setDienThoai(RegisterBenhNhanValidator.normalizeSoDienThoaiTuyChon(benhNhan.getDienThoai()));
                    benhNhan.setNguoiLienHeDienThoai(RegisterBenhNhanValidator.normalizeSoDienThoaiTuyChon(benhNhan.getNguoiLienHeDienThoai()));
                    benhNhan.setCreatedBy(command.nguoiTao());
                    cacBenhNhanThanhVien.them(benhNhan);
                }

                if (!hasPositiveId(benhNhan.getId())) return invalidStoredId("hồ sơ người bệnh");
                appendAudit(command.nguCanhTacNhanKiemToan(), nguCanh,
                        existing ? KiemToanHanhDongMa.PATIENT_UPDATED : KiemToanHanhDongMa.PATIENT_CREATED,
                        KiemToanTaiNguyenLoai.PATIENT, benhNhan.getId());

                BaoHiem theDaGui = command.baoHiem();
                if (RegisterBenhNhanValidator.hasMaTheBaoHiem(theDaGui)) {
                    var hienTaiThe = baoHiemCacTheThanhVien.findBaoHiemMoiNhatTheoBenhNhan(benhNhan.getId());
                    if (hienTaiThe.isPresent()) {
                        BaoHiem the = hienTaiThe.get();
                        if (!hasPositiveId(the.getId())) return invalidStoredId("thẻ BHYT");
                        RegisterBenhNhanValidator.applyInsuranceForm(the, theDaGui);
                        the.setUpdatedBy(command.nguoiTao());
                        baoHiemCacTheThanhVien.capNhat(the);
                        appendAudit(command.nguCanhTacNhanKiemToan(), nguCanh, KiemToanHanhDongMa.INSURANCE_UPDATED,
                                KiemToanTaiNguyenLoai.INSURANCE, the.getId());
                    } else {
                        theDaGui.setMaBenhNhan(benhNhan.getId());
                        theDaGui.setCreatedBy(command.nguoiTao());
                        baoHiemCacTheThanhVien.them(theDaGui);
                        if (!hasPositiveId(theDaGui.getId())) return invalidStoredId("thẻ BHYT");
                        appendAudit(command.nguCanhTacNhanKiemToan(), nguCanh, KiemToanHanhDongMa.INSURANCE_CREATED,
                                KiemToanTaiNguyenLoai.INSURANCE, theDaGui.getId());
                    }
                }

                var luotKham = tiepDonHangDoi.dangKyLuotKham(benhNhan.getId(), nguCanh.idCoSo(), dichMaKhoa,
                        command.idPhong(), maDichVu, command.loaiDangKy(), command.lyDo(), command.loaiBenTra(),
                        command.uuTien(), command.nguoiTao());
                if (!hasPositiveId(luotKham.getId())) return invalidStoredId("lượt khám");
                appendAudit(command.nguCanhTacNhanKiemToan(), nguCanh, KiemToanHanhDongMa.VISIT_REGISTERED,
                        KiemToanTaiNguyenLoai.VISIT, luotKham.getId());

                benhNhanCacCoSoThanhVien.ensureLienKetConHieuLuc(benhNhan.getId(), nguCanh.idCoSo(), nguCanh.idNhanVien());

                if (hoaDonKhoLuuTruThanhVien2 != null) {
                    var anhChup = tiepDonHangDoi.getGiaDichVuTiepDon(luotKham.getId(), maDichVu)
                            .orElseThrow(() -> new IllegalStateException("Không tìm thấy giá dịch vụ đã chốt."));
                    if (anhChup.donGia() == null || anhChup.donGia().signum() < 0
                            || anhChup.tenDichVu() == null || anhChup.tenDichVu().isBlank()) {
                        throw new IllegalStateException("Giá hoặc tên dịch vụ đã chốt không hợp lệ.");
                    }
                    boolean luotKhamCoBhyt = command.loaiBenTra() == vn.clinicmanagement.domain.common.enums.DoiTuongKham.BHYT;
                    int tyLeBhyt = 0;
                    if (luotKhamCoBhyt) {
                        BaoHiem the = theDaGui != null && theDaGui.getMucHuong() > 0 ? theDaGui
                                : baoHiemCacTheThanhVien.findBaoHiemMoiNhatTheoBenhNhan(benhNhan.getId()).orElse(null);
                        // Thẻ hết hạn hoặc chưa tới ngày hiệu lực vẫn được tiếp đón, nhưng tiền khám tính như tự trả.
                        var homNay = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
                        if (the != null && the.getNgayHetHan() != null && !the.getNgayHetHan().isBefore(homNay)
                                && (the.getNgayBatDau() == null || !the.getNgayBatDau().isAfter(homNay))) {
                            tyLeBhyt = Math.max(0, the.getMucHuong());
                        }
                    }
                    java.math.BigDecimal giaDanhMucBhyt = (daXacDinhDichVu != null && daXacDinhDichVu.getGiaBHYT() != null)
                            ? daXacDinhDichVu.getGiaBHYT() : java.math.BigDecimal.ZERO;
                    RegisterBenhNhanVienPhiHelper.createHoaDonDangKyKham(
                            hoaDonKhoLuuTruThanhVien2, kiemToanThanhVien, luotKham.getId(), benhNhan.getId(), nguCanh.idCoSo(),
                            anhChup.idDichVu(), anhChup.tenDichVu(), anhChup.donGia(),
                            giaDanhMucBhyt, luotKhamCoBhyt, tyLeBhyt, command.nguoiTao(),
                            command.nguCanhTacNhanKiemToan(), nguCanh);
                }

                return KetQua.success(new DangKyBienNhan(benhNhan.getId(), benhNhan.getMaBenhNhanFormat(),
                        luotKham.getId(), luotKham.getSoThuTu() == null ? 0 : luotKham.getSoThuTu(), luotKham.getSoThuTuDisplay()));
            } catch (BenhNhanDinhDanhXungDotNgoaiLe ex) {
                return registrationFailure();
            } catch (RuntimeException ex) {
                UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_REGISTER_PATIENT",
                        "PATIENT_REGISTRATION_FAILED", command.nguCanhTacNhanKiemToan().maTuongQuan().toString(), ex);
                return KetQua.failure("PATIENT_REGISTRATION_FAILED", "Không thể lưu đăng ký. Dữ liệu chưa được ghi; hãy thử lại.");
            }
        });
    }

    /** Lỗi định danh của dữ liệu lưu trữ không phải lỗi thiếu trường trên form. */
    private static KetQua<DangKyBienNhan> invalidStoredId(String entity) {
        return KetQua.failure("REGISTRATION_DATA_INVALID", "Dữ liệu " + entity
                + " đang lưu có mã định danh không hợp lệ. Cần sửa dữ liệu hệ thống trước khi đăng ký lại.");
    }

    private static boolean hasPositiveId(Integer id) { return id != null && id > 0; }

    private boolean isAuthorized(PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        return KiemTraQuyen.isAuthorized(phanQuyenThanhVien, context, module, action);
    }

    private KetQua<DangKyBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh auditActor,
                                        KiemToanLyDoMa reasonCode) {
        String ma = reasonCode == KiemToanLyDoMa.SCOPE_MISMATCH
                ? "AUTH_SCOPE_MISMATCH" : "AUTHORIZATION_DENIED";
        return KiemTraQuyen.deny(kiemToanThanhVien, context, auditActor, null, null, reasonCode,
                ma, "Không được phép thực hiện đăng ký trong phiên hiện tại.");
    }

    private static KetQua<DangKyBienNhan> registrationFailure() {
        return KetQua.failure("PATIENT_REGISTRATION_FAILED",
                "Không thể hoàn tất đăng ký người bệnh. Vui lòng kiểm tra thông tin và thử lại.");
    }

    private void appendAudit(KiemToanTacNhanNguCanh auditActor, PhanQuyenNguCanh actor,
                             KiemToanHanhDongMa actionCode, KiemToanTaiNguyenLoai resourceType, Integer resourceId) {
        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, actor, auditActor, actionCode, resourceType, resourceId);
    }
}
