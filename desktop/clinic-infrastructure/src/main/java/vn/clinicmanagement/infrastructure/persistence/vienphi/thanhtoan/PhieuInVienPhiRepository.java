package vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.*;

public final class PhieuInVienPhiRepository {
    private PhieuInVienPhiRepository() {}

    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter THOI_GIAN_DAY_DU_DINH_DANG = DateTimeFormatter.ofPattern("HH 'giờ' mm 'phút, ngày' dd / MM / yyyy");

    public static BillingSlipData getDuLieuInPhieuVienPhi(int visitId) {
        return getDuLieuInPhieuVienPhi(visitId, null, null);
    }

    public static BillingSlipData getDuLieuInPhieuVienPhi(int visitId, Integer facilityId, Integer departmentId) {
        try (Connection c = SqlConnection.getConnection()) {
            String sqlLuotKham = "SELECT lk.id, lk.maBenhNhan, lk.thoiGianTiepNhan, lk.thoiGianKetThucKham, lk.doiTuongKham, "
                    + "bn.maBenhNhanFormat, bn.ho + ' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, bn.diaChi, "
                    + "ISNULL(k.tenKhoa, N'Khoa khám bệnh') AS tenKhoa, "
                    + "CASE WHEN k.id IS NOT NULL THEN CONCAT('K', RIGHT('00' + CAST(k.id AS VARCHAR(10)), 2)) ELSE 'K01' END AS maKhoa, "
                    + "pk.tenPhong "
                    + "FROM dbo.LuotKham lk "
                    + "JOIN dbo.BenhNhan bn ON lk.maBenhNhan = bn.id "
                    + "LEFT JOIN dbo.Khoa k ON lk.maKhoa = k.id "
                    + "LEFT JOIN dbo.PhongKham pk ON lk.maPhongKham = pk.id "
                    + "WHERE lk.id = ? AND lk.isDeleted = 0 AND bn.isDeleted = 0"
                    + (facilityId == null ? "" : " AND lk.maCoSo = ?")
                    + (departmentId == null ? "" : " AND lk.maKhoa = ?");
            int maBenhNhan2 = 0;
            String tenBenhNhan = "", maBenhNhan3 = "", namSinhBenhNhan = "", tuoiBenhNhan = "", gioiTinhBenhNhan = "", pAddr = "", doiTuong = "VIEN_PHI";
            String dept = "Khoa khám bệnh", maKhoa2 = "K01", vanBanMang = "", vanBanKetThuc = "";
            try (PreparedStatement lenhTruyVan = c.prepareStatement(sqlLuotKham)) {
                lenhTruyVan.setInt(1, visitId);
                int thamSo = 2;
                if (facilityId != null) lenhTruyVan.setInt(thamSo++, facilityId);
                if (departmentId != null) lenhTruyVan.setInt(thamSo, departmentId);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (!ketQuaTruyVan.next()) return null;
                    maBenhNhan2 = ketQuaTruyVan.getInt("maBenhNhan");
                    maBenhNhan3 = safe(ketQuaTruyVan.getString("maBenhNhanFormat"));
                    tenBenhNhan = safe(ketQuaTruyVan.getString("hoTen")).toUpperCase(Locale.ROOT);
                    Date sqlNgaySinh = ketQuaTruyVan.getDate("ngaySinh");
                    if (sqlNgaySinh != null) {
                        LocalDate ngaySinh2 = sqlNgaySinh.toLocalDate();
                        namSinhBenhNhan = ngaySinh2.format(NGAY_DINH_DANG);
                        tuoiBenhNhan = String.valueOf(Math.max(0, LocalDate.now().getYear() - ngaySinh2.getYear()));
                    }
                    String g = safe(ketQuaTruyVan.getString("gioiTinh"));
                    gioiTinhBenhNhan = ("NAM".equalsIgnoreCase(g) || "M".equalsIgnoreCase(g)) ? "Nam" : (g.isEmpty() ? "" : "Nữ");
                    pAddr = safe(ketQuaTruyVan.getString("diaChi"));
                    dept = safe(ketQuaTruyVan.getString("tenKhoa"));
                    String phong = safe(ketQuaTruyVan.getString("tenPhong"));
                    if (!phong.isEmpty()) dept = dept + " - " + phong;
                    maKhoa2 = safe(ketQuaTruyVan.getString("maKhoa"));
                    doiTuong = safe(ketQuaTruyVan.getString("doiTuongKham"));
                    Timestamp arr = ketQuaTruyVan.getTimestamp("thoiGianTiepNhan");
                    if (arr != null) vanBanMang = arr.toLocalDateTime().format(THOI_GIAN_DAY_DU_DINH_DANG);
                    Timestamp ketThuc = ketQuaTruyVan.getTimestamp("thoiGianKetThucKham");
                    if (ketThuc != null) vanBanKetThuc = ketThuc.toLocalDateTime().format(THOI_GIAN_DAY_DU_DINH_DANG);
                }
            }

            // Bảo hiểm
            String bhytNo = "", bhytPct = "0%", bhytHopLe = "", bhytFac = "", maBhytCoSo = "", vanBanSoNgayTrai = "";
            boolean laInTuyen = true;
            int mucHuong = 0;
            String sqlBaoHiem = "SELECT TOP 1 soBaoHiem, ngayBatDau, ngayHetHan, mucHuong, maNoiDangKyKCB, noiDangKyKCB, dungTuyen "
                    + "FROM dbo.BaoHiem WHERE maBenhNhan = ? AND isDeleted = 0 ORDER BY id DESC";
            try (PreparedStatement lenhTruyVan = c.prepareStatement(sqlBaoHiem)) {
                lenhTruyVan.setInt(1, maBenhNhan2);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        bhytNo = safe(ketQuaTruyVan.getString("soBaoHiem"));
                        mucHuong = ketQuaTruyVan.getInt("mucHuong");
                        if (mucHuong > 0) bhytPct = mucHuong + "%";
                        Date ngayBatDau = ketQuaTruyVan.getDate("ngayBatDau");
                        Date dTo = ketQuaTruyVan.getDate("ngayHetHan");
                        if (ngayBatDau != null && dTo != null) {
                            bhytHopLe = "Giá trị từ " + ngayBatDau.toLocalDate().format(NGAY_DINH_DANG) + " đến " + dTo.toLocalDate().format(NGAY_DINH_DANG);
                        }
                        if (dTo != null) {
                            long soNgay = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), dTo.toLocalDate());
                            vanBanSoNgayTrai = soNgay >= 0 ? ("Còn " + soNgay + " ngày") : "Hết hạn";
                        }
                        bhytFac = safe(ketQuaTruyVan.getString("noiDangKyKCB"));
                        maBhytCoSo = safe(ketQuaTruyVan.getString("maNoiDangKyKCB"));
                        laInTuyen = ketQuaTruyVan.getObject("dungTuyen") == null || ketQuaTruyVan.getBoolean("dungTuyen");
                    }
                }
            } catch (SQLException ignored) {}

            // Chẩn đoán
            String maChanDoan = "", vanBanChanDoan = "";
            String diagSql = "SELECT cd.chanDoanText, icd.maICD, cd.laChinh "
                    + "FROM dbo.ChanDoan cd LEFT JOIN dbo.ICD icd ON cd.maICD = icd.id "
                    + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id DESC";
            try (PreparedStatement lenhTruyVan = c.prepareStatement(diagSql)) {
                lenhTruyVan.setInt(1, visitId);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    List<String> phu = new ArrayList<>();
                    while (ketQuaTruyVan.next()) {
                        String ma = safe(ketQuaTruyVan.getString("maICD"));
                        String txt = safe(ketQuaTruyVan.getString("chanDoanText"));
                        if (ketQuaTruyVan.getBoolean("laChinh") && vanBanChanDoan.isEmpty()) {
                            maChanDoan = ma;
                            vanBanChanDoan = txt;
                        } else if (!txt.isEmpty()) {
                            phu.add(ma.isEmpty() ? txt : (ma + " - " + txt));
                        }
                    }
                    if (vanBanChanDoan.isEmpty() && !phu.isEmpty()) {
                        vanBanChanDoan = String.join("; ", phu);
                    }
                }
            } catch (SQLException ignored) {}

            // Chi tiết chi phí từ HoaDon mới nhất (hoặc tổng hợp từ ChiDinhDichVu + DonThuoc nếu chưa lập HoaDon)
            BigDecimal tongSoTien = BigDecimal.ZERO;
            BigDecimal bhytSoTien = BigDecimal.ZERO;
            BigDecimal benhNhanSoTien = BigDecimal.ZERO;
            List<RawLine> cacDongChiTietTho = new ArrayList<>();

            String invSql = "SELECT TOP 1 h.id, h.tongTien, h.soTienBaoHiemChiTra, h.soTienBenhNhanChiTra "
                    + "FROM dbo.HoaDon h JOIN dbo.LuotKham l ON l.id=h.maLuotKham AND l.maCoSo=h.maCoSo "
                    + "AND l.maBenhNhan=h.maBenhNhan AND l.isDeleted=0 "
                    + "WHERE h.maLuotKham = ? AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' ORDER BY h.id DESC";
            int maHoaDon2 = 0;
            try (PreparedStatement lenhTruyVan = c.prepareStatement(invSql)) {
                lenhTruyVan.setInt(1, visitId);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        maHoaDon2 = ketQuaTruyVan.getInt("id");
                        tongSoTien = nz(ketQuaTruyVan.getBigDecimal("tongTien"));
                        bhytSoTien = nz(ketQuaTruyVan.getBigDecimal("soTienBaoHiemChiTra"));
                        benhNhanSoTien = nz(ketQuaTruyVan.getBigDecimal("soTienBenhNhanChiTra"));
                    }
                }
            }

            if (maHoaDon2 > 0) {
                // Dòng phí khám giữ mã dịch vụ chứ không phải mã chỉ định, nối vào sẽ xếp nhầm nhóm khi trùng số.
                String sqlHoaDonDongChiTiet = "SELECT ct.loaiDoiTuong, ct.moTa, ct.soLuong, ct.donGia, dv.loaiDichVu, "
                        + "ct.doiTuongThanhToan, ct.giaBHYT, ct.tyLeHuong, ct.soTienBHYT, ct.soTienMienGiam, ct.soTienBenhNhan "
                        + "FROM dbo.ChiTietHoaDon ct "
                        + "LEFT JOIN dbo.ChiDinhDichVu cd ON ct.loaiDoiTuong IN ('DICH_VU','DICH_VU_CLS','CLS') AND ct.maDoiTuong = cd.id "
                        + "LEFT JOIN dbo.DanhMucDichVu dv ON cd.maDichVu = dv.id "
                        + "WHERE ct.maHoaDon = ? AND ct.isDeleted = 0 ORDER BY ct.id ASC";
                try (PreparedStatement lenhTruyVan = c.prepareStatement(sqlHoaDonDongChiTiet)) {
                    lenhTruyVan.setInt(1, maHoaDon2);
                    try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        while (ketQuaTruyVan.next()) {
                            String loaiPhanTu = safe(ketQuaTruyVan.getString("loaiDoiTuong"));
                            String loaiDichVu2 = safe(ketQuaTruyVan.getString("loaiDichVu"));
                            String donVi = loaiPhanTu.contains("THUOC") ? "Viên" : "Lần";
                            BigDecimal qty = nz(ketQuaTruyVan.getBigDecimal("soLuong"));
                            if (qty.signum() <= 0) qty = BigDecimal.ONE;
                            BigDecimal gia = nz(ketQuaTruyVan.getBigDecimal("donGia"));
                            cacDongChiTietTho.add(new RawLine(classifyGroup(loaiPhanTu, loaiDichVu2), safe(ketQuaTruyVan.getString("moTa")), donVi, qty, gia,
                                    new Funding(ketQuaTruyVan.getString("doiTuongThanhToan"), ketQuaTruyVan.getBigDecimal("giaBHYT"),
                                            ketQuaTruyVan.getInt("tyLeHuong"), ketQuaTruyVan.getBigDecimal("soTienBHYT"),
                                            ketQuaTruyVan.getBigDecimal("soTienMienGiam"), ketQuaTruyVan.getBigDecimal("soTienBenhNhan"))));
                        }
                    }
                }
            }

            if (maHoaDon2 == 0) {
                // Chưa lập hóa đơn → tổng hợp từ chỉ định dịch vụ và đơn thuốc hiện tại
                String svcSql = "SELECT dv.loaiDichVu, dv.tenDichVu, N'Lần' AS dvt, cd.soLuong, cd.donGia "
                        + "FROM dbo.ChiDinhDichVu cd JOIN dbo.DanhMucDichVu dv ON cd.maDichVu = dv.id "
                        + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 AND cd.trangThai <> 'DA_HUY'";
                try (PreparedStatement lenhTruyVan = c.prepareStatement(svcSql)) {
                    lenhTruyVan.setInt(1, visitId);
                    try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        while (ketQuaTruyVan.next()) {
                            BigDecimal q = nz(ketQuaTruyVan.getBigDecimal("soLuong"));
                            if (q.signum() <= 0) q = BigDecimal.ONE;
                            BigDecimal p = nz(ketQuaTruyVan.getBigDecimal("donGia"));
                            cacDongChiTietTho.add(new RawLine(classifyGroup("DICH_VU", safe(ketQuaTruyVan.getString("loaiDichVu"))),
                                    safe(ketQuaTruyVan.getString("tenDichVu")), safe(ketQuaTruyVan.getString("dvt")), q, p));
                        }
                    }
                }
                String rxSql = "SELECT mh.tenItem, ISNULL(mh.donViCoBan, N'Viên') AS dvt, ct.soLuongKe, ct.donGiaKe "
                        + "FROM dbo.DonThuoc dt JOIN dbo.ChiTietDonThuoc ct ON dt.id = ct.maDonThuoc AND ct.isDeleted = 0 "
                        + "JOIN dbo.Item mh ON ct.maItem = mh.id "
                        + "WHERE dt.maLuotKham = ? AND dt.isDeleted = 0 AND dt.trangThai <> 'DA_HUY'";
                try (PreparedStatement lenhTruyVan = c.prepareStatement(rxSql)) {
                    lenhTruyVan.setInt(1, visitId);
                    try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        while (ketQuaTruyVan.next()) {
                            BigDecimal q = nz(ketQuaTruyVan.getBigDecimal("soLuongKe"));
                            if (q.signum() <= 0) q = BigDecimal.ONE;
                            BigDecimal p = nz(ketQuaTruyVan.getBigDecimal("donGiaKe"));
                            cacDongChiTietTho.add(new RawLine("6. Thuốc, dịch truyền:", safe(ketQuaTruyVan.getString("tenItem")),
                                    safe(ketQuaTruyVan.getString("dvt")), q, p));
                        }
                    }
                }
                for (RawLine rl : cacDongChiTietTho) {
                    tongSoTien = tongSoTien.add(rl.soLuong().multiply(rl.gia()));
                }
                benhNhanSoTien = tongSoTien;
            }

            List<CostRow> cacDong = buildGroupedCostRows(dept, cacDongChiTietTho, tongSoTien, bhytSoTien, benhNhanSoTien,
                    !bhytNo.isEmpty() && "BHYT".equalsIgnoreCase(doiTuong) ? mucHuong : 0);

            return new BillingSlipData(
                    tenBenhNhan,
                    maBenhNhan3,
                    namSinhBenhNhan,
                    tuoiBenhNhan,
                    gioiTinhBenhNhan,
                    String.valueOf(visitId),
                    bhytNo.isEmpty() ? doiTuong : bhytNo,
                    vanBanSoNgayTrai,
                    pAddr,
                    bhytPct,
                    tongSoTien,
                    bhytSoTien,
                    benhNhanSoTien,
                    dept,
                    maKhoa2,
                    bhytHopLe,
                    bhytFac,
                    maBhytCoSo,
                    vanBanMang,
                    vanBanKetThuc,
                    maChanDoan,
                    vanBanChanDoan,
                    laInTuyen,
                    cacDong
            );
        } catch (SQLException ex) {
            return null;
        }
    }

}
