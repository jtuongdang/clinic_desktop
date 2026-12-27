package vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi;

import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhHangDoiRepository;
import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang;
import vn.clinicmanagement.application.examination.queue.KhamBenhLichSuMatHang;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.ChanDoan;
import vn.clinicmanagement.domain.examination.ICD;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;
import vn.clinicmanagement.infrastructure.persistence.coso.PhongKhamRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Triển khai JDBC truy vấn hàng đợi khám bệnh trong ngày và lịch sử lượt khám của người bệnh.
 */
public final class KhamBenhHangDoiRepository implements IKhamBenhHangDoiRepository {

    private static final ZoneId NGHIEP_VU_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public KhamBenhHangDoiRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public List<KhamBenhHangDoiMatHang> getHangDoiKhamBenhHomNay(int facilityId, int doctorId) {
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
        return readHangDoiKhamBenh(facilityId, 0, doctorId > 0 ? "DOCTOR" : null,
                doctorId, 0, 0, homNay, homNay, false);
    }

    @Override
    public List<KhamBenhHangDoiMatHang> getHangDoiKhamBenhHomNay(int facilityId, int employeeId, String roleCode,
                                                       int departmentId, int roomId) {
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
        return getHangDoiKhamBenhTheoTieuChi(facilityId, employeeId, roleCode, departmentId, roomId, homNay, homNay);
    }

    @Override
    public List<KhamBenhHangDoiMatHang> getHangDoiKhamBenhTheoTieuChi(int facilityId, int employeeId, String roleCode,
                                                  int departmentId, int roomId,
                                                  LocalDate fromDate, LocalDate toDate) {
        if (employeeId <= 0 || roleCode == null
                || (!"DOCTOR".equalsIgnoreCase(roleCode) && !"ADMIN".equalsIgnoreCase(roleCode))) {
            return List.of();
        }
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
        LocalDate batDau = fromDate != null ? fromDate : homNay;
        LocalDate ketThuc = toDate != null ? toDate : batDau;
        if (batDau.isAfter(ketThuc)) {
            LocalDate tmp = batDau;
            batDau = ketThuc;
            ketThuc = tmp;
        }
        int maBacSi2 = "DOCTOR".equalsIgnoreCase(roleCode) ? employeeId : 0;
        return readHangDoiKhamBenh(facilityId, employeeId, roleCode, maBacSi2,
                departmentId, roomId, batDau, ketThuc, true);
    }

    private static final int SO_NGAY_CHUYEN_TIEP_VUOT = 7;

    private List<KhamBenhHangDoiMatHang> readHangDoiKhamBenh(int facilityId, int employeeId, String roleCode,
                                                          int doctorId, int departmentId, int roomId,
                                                          LocalDate fromDate, LocalDate toDate,
                                                          boolean enforceAssignedScope) {
        return readHangDoiKhamBenh(facilityId, employeeId, roleCode, doctorId, departmentId, roomId,
                fromDate, toDate, enforceAssignedScope, 0, 0);
    }

    @Override
    public List<KhamBenhHangDoiMatHang> getHangDoiTrongPhamVi(int facility, int employee, int department,
            int room, LocalDate from, LocalDate to, boolean allInDepartment) {
        if (facility <= 0 || employee <= 0 || department <= 0) return List.of();
        return readHangDoiKhamBenh(facility, employee, null, allInDepartment ? 0 : employee,
                department, room, from, to, true, 0, 0);
    }

    @Override
    public List<KhamBenhHangDoiMatHang> getHangDoiTheoCoSo(int facility, int department,
            int room, LocalDate from, LocalDate to) {
        if (facility <= 0 || department < 0 || room < 0) return List.of();
        return readHangDoiKhamBenh(facility, 0, null, 0, department, room, from, to, false);
    }

    @Override
    public Optional<KhamBenhHangDoiMatHang> getLuotKhamLichSu(int patientId, int visitId,
            vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh context) {
        if (patientId <= 0 || visitId <= 0 || context == null || !context.isValid()) return Optional.empty();
        return readHangDoiKhamBenh(context.idCoSo(), context.idNhanVien(), context.maVaiTro(), 0,
                "ADMIN".equals(context.maVaiTro()) ? 0 : context.idKhoa(), 0, LocalDate.of(1900, 1, 1), LocalDate.of(9999, 12, 31),
                !"ADMIN".equals(context.maVaiTro()), visitId, patientId).stream().findFirst();
    }

    private List<KhamBenhHangDoiMatHang> readHangDoiKhamBenh(int facilityId, int employeeId, String roleCode,
            int doctorId, int departmentId, int roomId, LocalDate fromDate, LocalDate toDate,
            boolean enforceAssignedScope, int historyVisitId, int historyPatientId) {
        if (facilityId <= 0) return List.of();
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
        boolean baoGomChuyenTiepVuot = toDate != null && !toDate.isBefore(homNay);
        LocalDate chuyenTiepVuotTuNgay = fromDate != null ? fromDate.minusDays(SO_NGAY_CHUYEN_TIEP_VUOT) : homNay.minusDays(SO_NGAY_CHUYEN_TIEP_VUOT);
        String sql = "SELECT bn.id, bn.maBenhNhanFormat, bn.ho, bn.ten, bn.gioiTinh, bn.ngaySinh, "
                + "       bn.diaChi, bn.dienThoai, bn.danToc, bn.ngheNghiep, bn.quocTich, bn.soCCCD, "
                + "       bn.ngayCapCCCD, bn.noiCapCCCD, lk.xacThucTrangThai, lk.xacThucGhiChu, "
                + "       lk.id AS maLuotKham, lk.trangThai, lk.loaiDangKyKham, lk.soThuTu, lk.ngayKham, lk.maPhongKham, lk.maBacSi, lh.thoiGianBatDau AS gioHen, "
                + "       lk.soThuTuDisplay, lk.doiTuongKham, pk.tenPhong, kp.tenKhoa, "
                + "       ISNULL(NULLIF(LTRIM(RTRIM(CONCAT(nv.ho, N' ', nv.ten))), N''), N'Chưa phân công') AS tenBacSi, "
                + "       lk.thoiGianTiepNhan, lk.thoiGianKetThucKham, "
                + "       COALESCE(NULLIF(diag.chanDoanDisplay, N''), lk.lyDoKham, N'') AS lyDoKham, "
                + "       ISNULL(bh.soBaoHiem, '') AS soBaoHiem, ISNULL(bh.mucHuong, 0) AS mucHuong "
                + "FROM BenhNhan bn "
                + "INNER JOIN LuotKham lk ON lk.maBenhNhan = bn.id AND lk.isDeleted = 0 "
                + "LEFT JOIN LichHen lh ON lh.id=lk.maLichHen AND lh.isDeleted=0 "
                + "LEFT JOIN PhongKham pk ON lk.maPhongKham = pk.id "
                + "LEFT JOIN Khoa kp ON lk.maKhoa = kp.id "
                + "LEFT JOIN NhanVien nv ON lk.maBacSi = nv.id "
                + "OUTER APPLY (SELECT TOP 1 CASE WHEN icd.maICD IS NOT NULL AND icd.maICD <> '' "
                + "             THEN icd.maICD + N' - ' + cd.chanDoanText ELSE cd.chanDoanText END AS chanDoanDisplay "
                + "             FROM ChanDoan cd LEFT JOIN ICD icd ON icd.id = cd.maICD "
                + "             WHERE cd.maLuotKham = lk.id AND cd.isDeleted = 0 "
                + "             ORDER BY cd.laChinh DESC, cd.id DESC) diag "
                + "OUTER APPLY (SELECT TOP 1 b.soBaoHiem, b.mucHuong FROM BaoHiem b "
                + "             WHERE b.maBenhNhan = bn.id AND b.isDeleted = 0 "
                + "             ORDER BY b.ngayHetHan DESC, b.id DESC) bh "
                + "WHERE bn.isDeleted = 0 "
                + "AND ((lk.ngayKham >= ? AND lk.ngayKham <= ?) "
                + "     OR (? = 1 AND lk.ngayKham >= ? AND lk.ngayKham < ? "
                + "         AND lk.trangThai IN ('CHO_KHAM', 'DANG_KHAM', 'CHO_CLS'))) "
                + "AND lk.maCoSo = ? "
                + "AND (? = 0 OR lk.maBacSi = ?) "
                + "AND (? = 0 OR lk.maKhoa = ?) "
                + "AND (? = 0 OR lk.maPhongKham = ?) ";
        if (enforceAssignedScope) {
            sql += "AND EXISTS (SELECT 1 FROM PhanQuyenCoSo pq "
                    + "INNER JOIN NhanVienKhoa nk ON nk.maNhanVien = pq.maNhanVien "
                    + "INNER JOIN Khoa allowedK ON allowedK.id = nk.maKhoa AND allowedK.maCoSo = pq.maCoSo "
                    + "WHERE pq.maNhanVien = ? AND pq.maCoSo = lk.maCoSo AND pq.isDeleted = 0 "
                    + "AND nk.isDeleted = 0 AND allowedK.isDeleted = 0 AND allowedK.hoatDong = 1 "
                    + "AND allowedK.id = lk.maKhoa) ";
        }
        if (historyVisitId > 0) sql += "AND lk.id=? AND bn.id=? ";
        sql += "ORDER BY lk.ngayKham DESC, "
                + "CASE WHEN lk.trangThai IN ('CHO_KHAM','DANG_KHAM','CHO_CLS') THEN 0 ELSE 1 END, "
                + "ISNULL(lk.soThuTu, 999999) ASC, lk.id ASC";

        List<KhamBenhHangDoiMatHang> cacPhanTu = new ArrayList<>();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            int idx = 1;
            lenhTruyVan.setObject(idx++, fromDate);
            lenhTruyVan.setObject(idx++, toDate);
            lenhTruyVan.setInt(idx++, baoGomChuyenTiepVuot ? 1 : 0);
            lenhTruyVan.setObject(idx++, chuyenTiepVuotTuNgay);
            lenhTruyVan.setObject(idx++, fromDate);
            lenhTruyVan.setInt(idx++, facilityId);
            lenhTruyVan.setInt(idx++, doctorId);
            lenhTruyVan.setInt(idx++, doctorId);
            lenhTruyVan.setInt(idx++, departmentId);
            lenhTruyVan.setInt(idx++, departmentId);
            lenhTruyVan.setInt(idx++, roomId);
            lenhTruyVan.setInt(idx++, roomId);
            if (enforceAssignedScope) {
                lenhTruyVan.setInt(idx++, employeeId);
            }
            if (historyVisitId > 0) {
                lenhTruyVan.setInt(idx++, historyVisitId);
                lenhTruyVan.setInt(idx++, historyPatientId);
            }
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    String hoTen = (nullToEmpty(ketQuaTruyVan.getString("ho")) + " " + nullToEmpty(ketQuaTruyVan.getString("ten")))
                            .trim().toUpperCase();
                    cacPhanTu.add(new KhamBenhHangDoiMatHang(
                            ketQuaTruyVan.getInt("id"),
                            ketQuaTruyVan.getString("maBenhNhanFormat"),
                            hoTen,
                            ketQuaTruyVan.getString("gioiTinh"),
                            localDate(ketQuaTruyVan, "ngaySinh"),
                            nullToEmpty(ketQuaTruyVan.getString("diaChi")),
                            nullToEmpty(ketQuaTruyVan.getString("dienThoai")),
                            nullToEmpty(ketQuaTruyVan.getString("danToc")),
                            nullToEmpty(ketQuaTruyVan.getString("ngheNghiep")),
                            nullToEmpty(ketQuaTruyVan.getString("quocTich")),
                            nullToEmpty(ketQuaTruyVan.getString("soCCCD")),
                            ketQuaTruyVan.getInt("maLuotKham"),
                            ketQuaTruyVan.getString("soThuTuDisplay"),
                            ketQuaTruyVan.getString("trangThai"),
                            nullToEmpty(ketQuaTruyVan.getString("loaiDangKyKham")),
                            ketQuaTruyVan.getString("doiTuongKham"),
                            nullToEmpty(ketQuaTruyVan.getString("tenKhoa")),
                            nullToEmpty(ketQuaTruyVan.getString("tenPhong")),
                            nullToEmpty(ketQuaTruyVan.getString("tenBacSi")),
                            localDateTime(ketQuaTruyVan, "thoiGianTiepNhan"),
                            localDateTime(ketQuaTruyVan, "thoiGianKetThucKham"),
                            nullToEmpty(ketQuaTruyVan.getString("lyDoKham")),
                            nullToEmpty(ketQuaTruyVan.getString("soBaoHiem")),
                            ketQuaTruyVan.getInt("mucHuong"),
                            new KhamBenhHangDoiMatHang.ThongTinXacThuc(
                                    nullToEmpty(ketQuaTruyVan.getString("soCCCD")), localDate(ketQuaTruyVan, "ngayCapCCCD"),
                                    nullToEmpty(ketQuaTruyVan.getString("noiCapCCCD")), nullToEmpty(ketQuaTruyVan.getString("soBaoHiem")),
                                    nullToEmpty(ketQuaTruyVan.getString("xacThucTrangThai")), nullToEmpty(ketQuaTruyVan.getString("xacThucGhiChu"))),
                            new KhamBenhHangDoiMatHang.ThongTinHangCho(ketQuaTruyVan.getInt("maPhongKham"),
                                    ketQuaTruyVan.getInt("maBacSi"), localDate(ketQuaTruyVan,"ngayKham"),
                                    new vn.clinicmanagement.domain.examination.HangDoiUuTienChinhSach.UngVien(
                                            ketQuaTruyVan.getInt("maLuotKham"),ketQuaTruyVan.getInt("soThuTu"),
                                            localDateTime(ketQuaTruyVan,"thoiGianTiepNhan"),localDateTime(ketQuaTruyVan,"gioHen")))
                    ));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách bệnh nhân khám bệnh.", ex);
        }
        var order = vn.clinicmanagement.application.examination.queue.HangDoiUuTienCauHinh.hienTai()
                .thuTu(LocalDateTime.now(NGHIEP_VU_MUI_GIO));
        cacPhanTu.sort(java.util.Comparator.comparing((KhamBenhHangDoiMatHang row) -> row.hangCho().ngayKham(),
                        java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()))
                .thenComparingInt(row -> switch (row.trangThaiLuotKham() == null ? "" : row.trangThaiLuotKham()) {
                    case "DANG_KHAM" -> 0; case "CHO_CLS" -> 1; case "CHO_KHAM" -> 2; default -> 3;
                }).thenComparing((a,b) -> "CHO_KHAM".equals(a.trangThaiLuotKham())
                        && "CHO_KHAM".equals(b.trangThaiLuotKham())
                        ? order.compare(a.hangCho().ungVien(),b.hangCho().ungVien()) : Integer.compare(a.idLuotKham(),b.idLuotKham())));
        return cacPhanTu;
    }

    @Override
    public List<Khoa> getDanhSachKhoaDuocQuyen(int facilityId, int employeeId) {
        if (facilityId <= 0 || employeeId <= 0) return List.of();
        String sql = "SELECT DISTINCT k.id, k.maCoSo, k.tenKhoa FROM Khoa k "
                + "INNER JOIN NhanVienKhoa nk ON nk.maKhoa = k.id "
                + "INNER JOIN PhanQuyenCoSo pq ON pq.maNhanVien = nk.maNhanVien AND pq.maCoSo = k.maCoSo "
                + "INNER JOIN CoSo cs ON cs.id = k.maCoSo "
                + "WHERE nk.maNhanVien = ? AND k.maCoSo = ? AND nk.isDeleted = 0 AND pq.isDeleted = 0 "
                + "AND k.isDeleted = 0 AND k.hoatDong = 1 AND cs.isDeleted = 0 AND cs.hoatDong = 1 "
                + "ORDER BY k.tenKhoa";
        List<Khoa> cacKhoa = new ArrayList<>();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, employeeId);
            lenhTruyVan.setInt(2, facilityId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    Khoa khoa2 = new Khoa();
                    khoa2.setId(ketQuaTruyVan.getInt("id"));
                    khoa2.setMaCoSo(ketQuaTruyVan.getInt("maCoSo"));
                    khoa2.setTenKhoa(nullToEmpty(ketQuaTruyVan.getString("tenKhoa")));
                    khoa2.setHoatDong(true);
                    cacKhoa.add(khoa2);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách khoa được phân công.", ex);
        }
        return cacKhoa;
    }

    @Override
    public List<KhamBenhLichSuMatHang> getLichSuLuotKhamBenhNhan(int patientId) {
        return getLichSuTheoKhoa(patientId, null, null);
    }

    @Override
    public List<KhamBenhLichSuMatHang> getLichSuTrongPhamVi(int patientId, int facilityId, int departmentId) {
        return getLichSuTheoKhoa(patientId, facilityId, departmentId == 0 ? null : departmentId);
    }

    private List<KhamBenhLichSuMatHang> getLichSuTheoKhoa(int patientId, Integer facilityId, Integer departmentId) {
        if (patientId <= 0) {
            return List.of();
        }
        String sql = "SELECT l.id, l.trangThai, l.thoiGianTiepNhan, l.thoiGianKetThucKham, "
                + "       ISNULL(l.loaiDangKyKham, N'Khám bệnh') AS loaiDangKyKham, "
                + "       ISNULL(l.doiTuongKham, 'THU_PHI') AS doiTuongKham, "
                + "       ISNULL(kp.tenKhoa, N'Khoa Khám Bệnh') AS tenKhoa, "
                + "       ISNULL(pk.tenPhong, N'') AS tenPhong, "
                + "       ISNULL(bh.soBaoHiem, '') AS soBaoHiem "
                + "FROM LuotKham l "
                + "LEFT JOIN Khoa kp ON kp.id = l.maKhoa "
                + "LEFT JOIN PhongKham pk ON pk.id = l.maPhongKham "
                + "OUTER APPLY (SELECT TOP 1 b.soBaoHiem FROM BaoHiem b "
                + "             WHERE b.maBenhNhan = l.maBenhNhan AND b.isDeleted = 0 "
                + "             ORDER BY b.ngayHetHan DESC, b.id DESC) bh "
                + "WHERE l.maBenhNhan = ? AND l.isDeleted = 0 "
                + (facilityId == null ? "" : "AND l.maCoSo = ? ")
                + (departmentId == null ? "" : "AND l.maKhoa = ? ")
                + "ORDER BY l.thoiGianTiepNhan DESC, l.id DESC";

        List<KhamBenhLichSuMatHang> lichSu = new ArrayList<>();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, patientId);
            if (facilityId != null) lenhTruyVan.setInt(2, facilityId);
            if (departmentId != null) lenhTruyVan.setInt(3, departmentId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    lichSu.add(new KhamBenhLichSuMatHang(
                            ketQuaTruyVan.getInt("id"),
                            ketQuaTruyVan.getString("trangThai"),
                            localDateTime(ketQuaTruyVan, "thoiGianTiepNhan"),
                            localDateTime(ketQuaTruyVan, "thoiGianKetThucKham"),
                            nullToEmpty(ketQuaTruyVan.getString("loaiDangKyKham")),
                            ketQuaTruyVan.getString("doiTuongKham"),
                            nullToEmpty(ketQuaTruyVan.getString("tenKhoa")),
                            nullToEmpty(ketQuaTruyVan.getString("tenPhong")),
                            nullToEmpty(ketQuaTruyVan.getString("soBaoHiem"))
                    ));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải lịch sử lượt khám của bệnh nhân.", ex);
        }
        return lichSu;
    }

    @Override
    public List<ICD> findDanhMucChanDoanIcd(String keyword) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, maICD, tenBenh, moTa, hoatDong FROM ICD WHERE isDeleted = 0 AND hoatDong = 1");
        String q = keyword == null ? "" : keyword.trim();
        if (!q.isEmpty()) {
            sql.append(" AND (LOWER(maICD) LIKE ? OR LOWER(tenBenh) LIKE ? OR LOWER(ISNULL(moTa, N'')) LIKE ?)");
        }
        sql.append(" ORDER BY maICD ASC");

        List<ICD> danhSach = new ArrayList<>();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql.toString())) {
            if (!q.isEmpty()) {
                String mau = "%" + q.toLowerCase(java.util.Locale.ROOT) + "%";
                lenhTruyVan.setString(1, mau);
                lenhTruyVan.setString(2, mau);
                lenhTruyVan.setString(3, mau);
            }
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    ICD icd = new ICD();
                    icd.setId(ketQuaTruyVan.getInt("id"));
                    icd.setMaICD(nullToEmpty(ketQuaTruyVan.getString("maICD")));
                    icd.setTenBenh(nullToEmpty(ketQuaTruyVan.getString("tenBenh")));
                    icd.setMoTa(ketQuaTruyVan.getString("moTa"));
                    icd.setHoatDong(ketQuaTruyVan.getBoolean("hoatDong"));
                    danhSach.add(icd);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh mục ICD-10 từ CSDL.", ex);
        }
        return danhSach;
    }

    @Override
    public List<Khoa> getDanhSachKhoaDieuTri(int facilityId) {
        if (facilityId <= 0) return List.of();
        var cacKhoa = new ArrayList<Khoa>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(
                "SELECT id, maCoSo, tenKhoa FROM dbo.Khoa WHERE maCoSo=? AND hoatDong=1 AND isDeleted=0 ORDER BY tenKhoa,id")) {
            lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    var khoa2 = new Khoa();
                    khoa2.setId(ketQuaTruyVan.getInt("id"));
                    khoa2.setMaCoSo(ketQuaTruyVan.getInt("maCoSo"));
                    khoa2.setTenKhoa(ketQuaTruyVan.getString("tenKhoa"));
                    cacKhoa.add(khoa2);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải khoa điều trị. Vui lòng thử lại.", ex);
        }
        return cacKhoa;
    }

    @Override
    public Optional<LuotKham> getChiTietLuotKham(int visitId) {
        if (visitId <= 0) return Optional.empty();
        String sqlLuotKham = "SELECT id, maBenhNhan, maBacSi, maCoSo, maKhoa, maPhongKham, hinhThucDieuTri, trangThai, "
                + "thoiGianBatDauKham, thoiGianKetThucKham, thoiGianTiepNhan, lyDoKham, tienSuBanThan, tienSuGiaDinh, quaTrinhBenhLy, khamToanThan, khamBoPhan, "
                + "huongDieuTri, lyDoChuyenTuyen, emrLocked, loiDanBacSi, ketQuaDieuTri, huongXuTri, ngayHenTaiKham, soNgayNghiHuongBHXH "
                + "FROM LuotKham WHERE id = ? AND isDeleted = 0";
        String diagSql = "SELECT cd.id, cd.maLuotKham, cd.maICD, cd.chanDoanText, cd.laChinh, cd.loaiChanDoan, "
                + "       icd.maICD AS icdCode, icd.tenBenh AS icdName "
                + "FROM ChanDoan cd LEFT JOIN ICD icd ON icd.id = cd.maICD "
                + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id ASC";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sqlLuotKham)) {
            lenhTruyVan.setInt(1, visitId);
            LuotKham luotKham = null;
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    luotKham = new LuotKham();
                    luotKham.setId(ketQuaTruyVan.getInt("id"));
                    luotKham.setMaBenhNhan(ketQuaTruyVan.getInt("maBenhNhan"));
                    luotKham.setMaBacSi((Integer) ketQuaTruyVan.getObject("maBacSi"));
                    luotKham.setMaCoSo(ketQuaTruyVan.getInt("maCoSo"));
                    luotKham.setMaKhoa(ketQuaTruyVan.getInt("maKhoa"));
                    luotKham.setMaPhongKham((Integer) ketQuaTruyVan.getObject("maPhongKham"));
                    String htdt = ketQuaTruyVan.getString("hinhThucDieuTri");
                    if (htdt != null) luotKham.setHinhThucDieuTri(HinhThucDieuTri.valueOf(htdt));
                    String st = ketQuaTruyVan.getString("trangThai");
                    if (st != null) luotKham.setTrangThai(TrangThaiLuotKham.valueOf(st));
                    luotKham.setThoiGianBatDauKham(localDateTime(ketQuaTruyVan, "thoiGianBatDauKham"));
                    luotKham.setThoiGianKetThucKham(localDateTime(ketQuaTruyVan, "thoiGianKetThucKham"));
                    luotKham.setThoiGianTiepNhan(localDateTime(ketQuaTruyVan, "thoiGianTiepNhan"));
                    luotKham.setLyDoKham(ketQuaTruyVan.getString("lyDoKham"));
                    luotKham.setTienSuBanThan(ketQuaTruyVan.getString("tienSuBanThan"));
                    luotKham.setTienSuGiaDinh(ketQuaTruyVan.getString("tienSuGiaDinh"));
                    luotKham.setQuaTrinhBenhLy(ketQuaTruyVan.getString("quaTrinhBenhLy"));
                    luotKham.setKhamToanThan(ketQuaTruyVan.getString("khamToanThan"));
                    luotKham.setKhamBoPhan(ketQuaTruyVan.getString("khamBoPhan"));
                    luotKham.setHuongDieuTri(ketQuaTruyVan.getString("huongDieuTri"));
                    luotKham.setLyDoChuyenTuyen(ketQuaTruyVan.getString("lyDoChuyenTuyen"));
                    luotKham.setEmrLocked(ketQuaTruyVan.getBoolean("emrLocked"));
                    luotKham.setLoiDanBacSi(ketQuaTruyVan.getString("loiDanBacSi"));
                    String kq = ketQuaTruyVan.getString("ketQuaDieuTri");
                    if (kq != null) luotKham.setKetQuaDieuTri(KetQuaDieuTri.valueOf(kq));
                    String hxt = ketQuaTruyVan.getString("huongXuTri");
                    if (hxt != null) luotKham.setHuongXuTri(HuongXuTri.valueOf(hxt));
                    luotKham.setNgayHenTaiKham(localDate(ketQuaTruyVan, "ngayHenTaiKham"));
                    luotKham.setSoNgayNghiHuongBHXH((Integer) ketQuaTruyVan.getObject("soNgayNghiHuongBHXH"));
                }
            }
            if (luotKham == null) return Optional.empty();
            try (PreparedStatement dps = phienMuonKetNoi.connection().prepareStatement(diagSql)) {
                dps.setInt(1, visitId);
                try (ResultSet drs = dps.executeQuery()) {
                    while (drs.next()) {
                        ChanDoan cd = new ChanDoan();
                        cd.setId(drs.getInt("id"));
                        cd.setMaLuotKham(visitId);
                        cd.setMaICD((Integer) drs.getObject("maICD"));
                        cd.setChanDoanText(nullToEmpty(drs.getString("chanDoanText")));
                        cd.setLaChinh(drs.getBoolean("laChinh"));
                        cd.setLoaiChanDoan(drs.getString("loaiChanDoan"));
                        String maIcd = drs.getString("icdCode");
                        if (maIcd != null && !maIcd.isBlank()) {
                            ICD icd = new ICD();
                            icd.setId(cd.getMaICD());
                            icd.setMaICD(maIcd);
                            icd.setTenBenh(nullToEmpty(drs.getString("icdName")));
                            cd.setIcd(icd);
                        }
                        luotKham.getChanDoans().add(cd);
                    }
                }
            }
            var dayDu = new LuotKhamRepository(nguonKetNoiThanhVien).findTheoId(visitId).orElse(null);
            if (dayDu != null) {
                luotKham.setSinhHieus(dayDu.getSinhHieus());
                luotKham.setTomTatBenhAn(dayDu.getTomTatBenhAn());
            }
            return Optional.of(luotKham);
        } catch (SQLException ex) {
            return Optional.empty();
        }
    }

    @Override
    public List<PhongKham> getDanhSachPhongKhamDangHoatDong() {
        try {
            return new PhongKhamRepository(nguonKetNoiThanhVien).getPhongDangHoatDong();
        } catch (Exception ex) {
            return List.of();
        }
    }

    @Override
    public List<PhongKham> getDanhSachPhongKhamDangHoatDong(int facilityId) {
        return new PhongKhamRepository(nguonKetNoiThanhVien).getPhongDangHoatDongTaiCoSo(facilityId);
    }

    @Override
    public List<PhongKham> getDanhSachPhongKhamDangHoatDong(int facilityId, int departmentId) {
        if (facilityId <= 0 || departmentId < 0) return List.of();
        if (departmentId == 0) return getDanhSachPhongKhamDangHoatDong(facilityId);
        try {
            return new PhongKhamRepository(nguonKetNoiThanhVien).getPhongDangHoatDongTrongPhamVi(facilityId, departmentId);
        } catch (Exception ex) {
            return List.of();
        }
    }

    private static LocalDate localDate(ResultSet rs, String column) throws SQLException {
        return ResultSetReader.localDate(rs, column);
    }

    private static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        return ResultSetReader.localDateTime(rs, column);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
