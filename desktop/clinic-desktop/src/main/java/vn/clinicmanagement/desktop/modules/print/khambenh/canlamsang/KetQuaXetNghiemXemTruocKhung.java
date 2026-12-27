package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.desktop.modules.print.khambenh.dungchung.ToDieuTriBieuTuong;


import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.dto.XetNghiemKetQuaDTO;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemTrangIn.LabResultRow;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemTrangIn.LabResultSlipData;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamPdf;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangXemTruocKhung.safeStr;
import static vn.clinicmanagement.desktop.modules.print.khambenh.dungchung.ToDieuTriBieuTuong.Kind.*;

/**
 * Màn hình xem trước & in Phiếu Kết Quả Xét Nghiệm (đồng bộ 100% bố cục với {@link PhieuChiDinhCanLamSangXemTruocKhung}).
 */
public class KetQuaXetNghiemXemTruocKhung extends JPanel {
    private static final DateTimeFormatter THOI_GIAN_TIENG_VIET =
            DateTimeFormatter.ofPattern("HH:mm, 'ngày' dd 'tháng' MM 'năm' yyyy");
    private static final DateTimeFormatter THOI_GIAN_NGAN =
            DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    // Tạo từ lượt khám các chỉ định
    public static LabResultSlipData fromVisitOrders(
            AdminPatientItem patient,
            List<DichVuYeuCauDTO> orders,
            String orderCode,
            String doctorName,
            String clinicName,
            String diagnosis) {
        String maBenhNhan = patient != null ? safeStr(patient.maThanhVien) : "";
        String tenBenhNhan = patient != null ? safeStr(patient.tenThanhVien) : "";
        String namSinhBenhNhanNam = patient != null ? safeStr(patient.namSinhThanhVien) : "";
        String tuoiBenhNhan = patient != null ? safeStr(patient.hangDoiTuoi) : "";
        String gioiTinhBenhNhan = patient != null ? safeStr(patient.gioiTinhThanhVien) : "";
        String loaiYeuCau = patient != null && !safeStr(patient.loaiYeuCauThanhVien).isEmpty()
                ? patient.loaiYeuCauThanhVien.trim() : "Viện phí";
        boolean coBhyt = loaiYeuCau.toUpperCase(Locale.ROOT).contains("BH")
                || (patient != null && !safeStr(patient.soBhytThanhVien).isEmpty());
        String pBhyt = coBhyt && patient != null ? safeStr(patient.soBhytThanhVien) : "";
        String doiTuongHuyHieu = coBhyt
                ? (patient != null && patient.tyLeBhytThanhVien > 0 ? "BHYT " + patient.tyLeBhytThanhVien + "%" : loaiYeuCau)
                : "Viện phí";
        String diaChiBenhNhan = patient != null
                ? (!safeStr(patient.bangThongBaoDiaChi).isEmpty() ? patient.bangThongBaoDiaChi : safeStr(patient.diaChiThanhVien))
                : "";
        String pDept = !safeStr(clinicName).isEmpty() ? safeStr(clinicName)
                : (patient != null && !safeStr(patient.phongKhamTenPhong).isEmpty() ? patient.phongKhamTenPhong
                : (patient != null ? safeStr(patient.tenKhoaThanhVien) : ""));
        String pDiag = !safeStr(diagnosis).isEmpty() ? safeStr(diagnosis)
                : (patient != null ? safeStr(patient.chanDoanThanhVien) : "");
        String benhAnBenhNhan = patient != null ? safeStr(patient.maBenhAnBanGhi) : "";
        String hoaDonBenhNhan = patient != null ? safeStr(patient.maHoaDonThanhVien) : "";

        List<LabResultRow> cacDong = new ArrayList<>();
        LocalDateTime daChiDinhTai = null;
        LocalDateTime daTraTai = null;
        StringBuilder cacKetLuan = new StringBuilder();
        String maDaXacDinh = safeStr(orderCode);

        if (orders != null) {
            for (DichVuYeuCauDTO o : orders) {
                if (o == null || "DA_HUY".equalsIgnoreCase(safeStr(o.trangThai()))) continue;
                if (maDaXacDinh.isEmpty() && o.idChiDinh() > 0) maDaXacDinh = "XN-" + o.idChiDinh();
                if (o.thoiDiemChiDinh() != null && (daChiDinhTai == null || o.thoiDiemChiDinh().isBefore(daChiDinhTai))) {
                    daChiDinhTai = o.thoiDiemChiDinh();
                }
                LocalDateTime thoiGianDaXong = o.thoiDiemTra() != null ? o.thoiDiemTra() : o.thoiDiemThucHien();
                if (thoiGianDaXong != null && (daTraTai == null || thoiGianDaXong.isAfter(daTraTai))) {
                    daTraTai = thoiGianDaXong;
                }
                if (!safeStr(o.ketLuan()).isEmpty()) {
                    if (!cacKetLuan.isEmpty()) cacKetLuan.append("; ");
                    cacKetLuan.append(safeStr(o.ketLuan()));
                }
                String nhom = !safeStr(o.tenDichVu()).isEmpty() ? safeStr(o.tenDichVu()) : safeStr(o.maDichVu());
                List<XetNghiemKetQuaDTO> cacChiTiet = o.ketQuaXetNghiem();
                if (cacChiTiet != null && !cacChiTiet.isEmpty()) {
                    for (XetNghiemKetQuaDTO dongChiTiet : cacChiTiet) {
                        String eval = safeStr(dongChiTiet.danhGia());
                        cacDong.add(new LabResultRow(
                                nhom,
                                safeStr(dongChiTiet.tenChiSo()),
                                !safeStr(dongChiTiet.giaTri()).isEmpty() ? safeStr(dongChiTiet.giaTri()) : "(Chưa có kết quả)",
                                safeStr(dongChiTiet.donVi()),
                                safeStr(dongChiTiet.khoangThamChieu()),
                                eval,
                                isAbnormalText(eval)));
                    }
                } else {
                    String val = !safeStr(o.tomTatKetQua()).isEmpty()
                            ? safeStr(o.tomTatKetQua()) : "(Chưa trả kết quả)";
                    cacDong.add(new LabResultRow(nhom, nhom, val, "", "", safeStr(o.ketLuan()), false));
                }
            }
        }

        return new LabResultSlipData(
                maDaXacDinh,
                maBenhNhan,
                maBenhNhan,
                tenBenhNhan,
                namSinhBenhNhanNam,
                tuoiBenhNhan,
                gioiTinhBenhNhan,
                pBhyt,
                doiTuongHuyHieu,
                diaChiBenhNhan,
                pDept,
                safeStr(doctorName),
                pDiag,
                benhAnBenhNhan,
                hoaDonBenhNhan,
                daChiDinhTai != null ? daChiDinhTai.format(THOI_GIAN_NGAN) : "",
                (daTraTai != null ? daTraTai : (daChiDinhTai != null ? daChiDinhTai : LocalDateTime.now())).format(THOI_GIAN_TIENG_VIET),
                "",
                cacKetLuan.toString(),
                cacDong);
    }

    // Tạo từ phieu xet nghiem
    public static LabResultSlipData fromPhieuXetNghiem(
            PhieuXetNghiem item,
            Map<Integer, List<ChiTietKetQuaXetNghiem>> detailsByOrder) {
        if (item == null) return null;
        String namSinh = item.ngaySinh() != null ? String.valueOf(item.ngaySinh().getYear()) : "";
        String tuoi = item.ngaySinh() != null
                ? String.valueOf(Math.max(0, Period.between(item.ngaySinh(), LocalDate.now()).getYears()))
                : "";
        String doiTuongHuyHieu = item.isBhyt()
                ? (item.tyLeBHYT() > 0 ? "BHYT " + item.tyLeBHYT() + "%" : "BHYT")
                : "Viện phí";
        String dept = !safeStr(item.tenPhong()).isEmpty() ? safeStr(item.tenPhong()) : safeStr(item.tenKhoa());

        List<PhieuXetNghiem.DongXetNghiem> tests = item.xetNghiem() != null && !item.xetNghiem().isEmpty()
                ? item.xetNghiem()
                : List.of(new PhieuXetNghiem.DongXetNghiem(
                item.idChiDinh(), "", item.tenDichVu(), item.soLuong(), item.loaiBenhPham(),
                item.ghiChu(), item.statusEnum(), item.ketQuaDangChu(), item.ketLuanDangChu(),
                item.thoiDiemCoKetQua(), item.tenNguoiThucHien()));

        List<LabResultRow> cacDong = new ArrayList<>();
        String nguoiThucHien = safeStr(item.tenNguoiThucHien());
        for (var t : tests) {
            if (nguoiThucHien.isEmpty() && !safeStr(t.tenNguoiThucHien()).isEmpty()) nguoiThucHien = safeStr(t.tenNguoiThucHien());
            List<ChiTietKetQuaXetNghiem> cacDongChiTiet = detailsByOrder != null
                    ? detailsByOrder.getOrDefault(t.idChiDinh(), List.of()) : List.of();
            String nhom = !safeStr(t.tenDichVu()).isEmpty() ? safeStr(t.tenDichVu()) : safeStr(item.tenNhomXetNghiem());
            if (cacDongChiTiet.isEmpty()) {
                String val = !safeStr(t.ketQuaDangChu()).isEmpty() ? safeStr(t.ketQuaDangChu()) : "(Chưa có kết quả)";
                String ghiChu = !safeStr(t.ketLuanDangChu()).isEmpty() ? safeStr(t.ketLuanDangChu()) : safeStr(t.ghiChu());
                cacDong.add(new LabResultRow(nhom, nhom, val, "", "", ghiChu, false));
            } else {
                for (ChiTietKetQuaXetNghiem dongChiTiet : cacDongChiTiet) {
                    String ten = !safeStr(dongChiTiet.getTenChiSo()).isEmpty() ? safeStr(dongChiTiet.getTenChiSo()) : nhom;
                    String eval = safeStr(dongChiTiet.getDanhGia());
                    cacDong.add(new LabResultRow(
                            nhom,
                            ten,
                            !safeStr(dongChiTiet.getGiaTri()).isEmpty() ? safeStr(dongChiTiet.getGiaTri()) : "(Chưa có kết quả)",
                            safeStr(dongChiTiet.getDonViDo()),
                            safeStr(dongChiTiet.getKhoangThamChieu()),
                            eval,
                            isAbnormalText(eval)));
                }
            }
        }

        LocalDateTime ngayKy = item.thoiDiemCoKetQua() != null ? item.thoiDiemCoKetQua()
                : (item.thoiDiemChiDinh() != null ? item.thoiDiemChiDinh() : LocalDateTime.now());

        return new LabResultSlipData(
                safeStr(item.maChiDinh()),
                safeStr(item.maVach()),
                safeStr(item.maBenhNhan()),
                safeStr(item.tenBenhNhan()),
                namSinh,
                tuoi,
                safeStr(item.gioiTinh()),
                safeStr(item.soTheBHYT()),
                doiTuongHuyHieu,
                safeStr(item.diaChi()),
                dept,
                safeStr(item.tenNguoiChiDinh()),
                safeStr(item.chanDoan()),
                "",
                "",
                item.thoiDiemChiDinh() != null ? item.thoiDiemChiDinh().format(THOI_GIAN_NGAN) : "",
                ngayKy.format(THOI_GIAN_TIENG_VIET),
                nguoiThucHien,
                safeStr(item.ketLuanDangChu()),
                cacDong);
    }

    // Kiểm tra xem có phải bất thường nội dung chữ
    private static boolean isAbnormalText(String eval) {
        String duoi = safeStr(eval).toLowerCase(Locale.ROOT);
        if (duoi.isEmpty() || duoi.contains("bình thường") || duoi.equals("normal")) return false;
        return duoi.contains("cao") || duoi.contains("thấp") || duoi.contains("bất thường")
                || duoi.contains("nguy hiểm") || duoi.contains("dương tính") || duoi.contains("high") || duoi.contains("low");
    }

    private LabResultSlipData gioiHanDuLieu;
    private KetQuaXetNghiemTrangIn cmpInKhamBenhKetQuaXetNghiemTaiLieu;
    private JPanel pnlInKhamBenhKetQuaXetNghiemBen, pnlInKhamBenhKetQuaXetNghiemCongCu, pnlInKhamBenhKetQuaXetNghiemHanhDong, pnlInKhamBenhKetQuaXetNghiemBoNoiDung, pnlInKhamBenhKetQuaXetNghiemDuoiVien2;
    private JScrollPane scrInKhamBenhKetQuaXetNghiem;
    private final Map<JButton, ToDieuTriBieuTuong.Kind> cacNutThanhVien = new LinkedHashMap<>();
    private double tyLeThanhVien = 1;

    public KetQuaXetNghiemXemTruocKhung(LabResultSlipData data) {
        bindData(data);
    }

    // Lấy bound dữ liệu
    public LabResultSlipData getBoundData() { return gioiHanDuLieu; }

    // Lấy document
    public KetQuaXetNghiemTrangIn getDocument() { return cmpInKhamBenhKetQuaXetNghiemTaiLieu; }

    // Gắn kết dữ liệu
    public final void bindData(LabResultSlipData data) {
        gioiHanDuLieu = data;
        removeAll();
        cacNutThanhVien.clear();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(1586, 964));

        cmpInKhamBenhKetQuaXetNghiemTaiLieu = new KetQuaXetNghiemTrangIn(data);
        pnlInKhamBenhKetQuaXetNghiemBen = new JPanel(new BorderLayout());
        pnlInKhamBenhKetQuaXetNghiemBen.setBackground(new Color(250, 250, 250));
        pnlInKhamBenhKetQuaXetNghiemBen.setBorder(new MatteBorder(0, 0, 0, 1, new Color(160, 160, 160)));
        pnlInKhamBenhKetQuaXetNghiemBen.setName("labResult.sidebar");

        boolean khaDung = data != null && data.rows() != null && !data.rows().isEmpty();

        ReferencePanel cmpInKhamBenhKetQuaXetNghiemTrai = new ReferencePanel(198, 320);
        pnlInKhamBenhKetQuaXetNghiemHanhDong = cmpInKhamBenhKetQuaXetNghiemTrai;
        cmpInKhamBenhKetQuaXetNghiemTrai.place(label("In & Xuất phiếu", UngDungPhongChu.TO_DIEU_TRI_BANG_THONG_BAO), 8, 7, 182, 24);
        JButton btnInKhamBenhKetQuaXetNghiemInPhieu = button("In Phiếu", PRINT, true);
        btnInKhamBenhKetQuaXetNghiemInPhieu.setEnabled(khaDung);
        btnInKhamBenhKetQuaXetNghiemInPhieu.addActionListener(e -> printKetQuaXetNghiem());
        cmpInKhamBenhKetQuaXetNghiemTrai.place(btnInKhamBenhKetQuaXetNghiemInPhieu, 9, 40, 178, 78);

        JButton btnInKhamBenhKetQuaXetNghiemXuatPDF2 = button("Xuất PDF", PDF, true);
        btnInKhamBenhKetQuaXetNghiemXuatPDF2.setEnabled(khaDung);
        btnInKhamBenhKetQuaXetNghiemXuatPDF2.addActionListener(e -> issuePdfKetQuaXetNghiem());
        cmpInKhamBenhKetQuaXetNghiemTrai.place(btnInKhamBenhKetQuaXetNghiemXuatPDF2, 9, 128, 178, 78);

        JButton btnInKhamBenhKetQuaXetNghiemDong = button("Đóng", CANCEL, true);
        btnInKhamBenhKetQuaXetNghiemDong.addActionListener(e -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            if (w instanceof KetQuaXetNghiemInHopThoai) w.dispose();
        });
        cmpInKhamBenhKetQuaXetNghiemTrai.place(btnInKhamBenhKetQuaXetNghiemDong, 9, 216, 178, 78);

        pnlInKhamBenhKetQuaXetNghiemBen.add(cmpInKhamBenhKetQuaXetNghiemTrai, BorderLayout.NORTH);
        add(pnlInKhamBenhKetQuaXetNghiemBen, BorderLayout.WEST);

        pnlInKhamBenhKetQuaXetNghiemCongCu = buildToolbar();
        pnlInKhamBenhKetQuaXetNghiemCongCu.setName("labResult.toolbar");

        pnlInKhamBenhKetQuaXetNghiemBoNoiDung = new JPanel(null) {
            // Trả về kích thước hiển thị mặc định
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(cmpInKhamBenhKetQuaXetNghiemTaiLieu.getPreferredSize().width + 48, cmpInKhamBenhKetQuaXetNghiemTaiLieu.getPreferredSize().height);
            }

            // Thực hiện bố cục
            @Override
            public void doLayout() {
                Dimension d = cmpInKhamBenhKetQuaXetNghiemTaiLieu.getPreferredSize();
                cmpInKhamBenhKetQuaXetNghiemTaiLieu.setBounds(Math.max(0, (getWidth() - d.width) / 2 - px(24)), 0, d.width, d.height);
            }
        };
        pnlInKhamBenhKetQuaXetNghiemBoNoiDung.setBackground(new Color(85, 85, 85));
        pnlInKhamBenhKetQuaXetNghiemBoNoiDung.add(cmpInKhamBenhKetQuaXetNghiemTaiLieu);

        scrInKhamBenhKetQuaXetNghiem = new JScrollPane(pnlInKhamBenhKetQuaXetNghiemBoNoiDung);
        scrInKhamBenhKetQuaXetNghiem.setName("labResult.scroll");
        scrInKhamBenhKetQuaXetNghiem.setBorder(null);
        scrInKhamBenhKetQuaXetNghiem.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scrInKhamBenhKetQuaXetNghiem.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
        scrInKhamBenhKetQuaXetNghiem.getVerticalScrollBar().setUnitIncrement(24);

        JPanel pnlInKhamBenhKetQuaXetNghiemWorkspace = new JPanel(new BorderLayout());
        pnlInKhamBenhKetQuaXetNghiemWorkspace.add(pnlInKhamBenhKetQuaXetNghiemCongCu, BorderLayout.NORTH);
        pnlInKhamBenhKetQuaXetNghiemWorkspace.add(scrInKhamBenhKetQuaXetNghiem);
        add(pnlInKhamBenhKetQuaXetNghiemWorkspace);

        pnlInKhamBenhKetQuaXetNghiemDuoiVien2 = new JPanel();
        pnlInKhamBenhKetQuaXetNghiemDuoiVien2.setBackground(new Color(0, 198, 211));
        add(pnlInKhamBenhKetQuaXetNghiemDuoiVien2, BorderLayout.SOUTH);

        revalidate();
        repaint();
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        ReferencePanel cmpInKhamBenhKetQuaXetNghiemDieuKhien = new ReferencePanel(1388, 68);
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.setOpaque(true);
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.setBackground(new Color(250, 250, 250));
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.setBorder(new MatteBorder(0, 0, 1, 0, Color.GRAY));

        boolean khaDung = gioiHanDuLieu != null && gioiHanDuLieu.rows() != null && !gioiHanDuLieu.rows().isEmpty();
        JButton btnInKhamBenhKetQuaXetNghiemInTaiLieu = button("In Tài Liệu", PRINT, false);
        btnInKhamBenhKetQuaXetNghiemInTaiLieu.addActionListener(e -> printKetQuaXetNghiem());
        btnInKhamBenhKetQuaXetNghiemInTaiLieu.setEnabled(khaDung);
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.place(btnInKhamBenhKetQuaXetNghiemInTaiLieu, 1, 0, 96, 67);
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.place(divider(), 97, 0, 1, 68);

        JButton btnInKhamBenhKetQuaXetNghiemXuatPDF = button("Xuất PDF", PDF, false);
        btnInKhamBenhKetQuaXetNghiemXuatPDF.addActionListener(e -> issuePdfKetQuaXetNghiem());
        btnInKhamBenhKetQuaXetNghiemXuatPDF.setEnabled(khaDung);
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.place(btnInKhamBenhKetQuaXetNghiemXuatPDF, 99, 0, 96, 67);
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.place(divider(), 196, 0, 1, 68);

        LabResultSlipData d = gioiHanDuLieu;
        String benhNhan = d == null ? "" : safeStr(d.patientName()) + " | " + safeStr(d.patientCode())
                + " | " + safeStr(d.birthYear()) + " (" + safeStr(d.age()) + " tuổi) | " + safeStr(d.gender());
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.place(right(benhNhan, true), 210, 0, 1096, 24);
        String thuHaiDongChiTiet = d == null ? "" : "Mã phiếu : " + safeStr(d.orderCode()) + " | " + cmpInKhamBenhKetQuaXetNghiemTaiLieu.subject();
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.place(right(thuHaiDongChiTiet, false), 210, 24, 1096, 22);
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.place(right(d == null ? "" : safeStr(d.address()), false), 210, 46, 1096, 20);
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.place(divider(), 1312, 0, 1, 68);

        JLabel lblInKhamBenhKetQuaXetNghiemHuyHieu = label("<html><center>"
                + (d == null ? "" : cmpInKhamBenhKetQuaXetNghiemTaiLieu.subject().startsWith("BHYT") ? cmpInKhamBenhKetQuaXetNghiemTaiLieu.subject().replace(" ", "<br>") : "Viện<br>phí")
                + "</center></html>", UngDungPhongChu.TO_DIEU_TRI_BANG_THONG_BAO);
        lblInKhamBenhKetQuaXetNghiemHuyHieu.setForeground(Color.RED);
        lblInKhamBenhKetQuaXetNghiemHuyHieu.setHorizontalAlignment(SwingConstants.CENTER);
        cmpInKhamBenhKetQuaXetNghiemDieuKhien.place(lblInKhamBenhKetQuaXetNghiemHuyHieu, 1314, 0, 74, 68);
        return cmpInKhamBenhKetQuaXetNghiemDieuKhien;
    }

    // Thực hiện bố cục
    @Override
    public void doLayout() {
        tyLeThanhVien = Math.max(.45, getWidth() / 1586.0);
        pnlInKhamBenhKetQuaXetNghiemBen.setPreferredSize(new Dimension(px(198), 0));
        pnlInKhamBenhKetQuaXetNghiemHanhDong.setPreferredSize(new Dimension(0, px(320)));
        pnlInKhamBenhKetQuaXetNghiemCongCu.setPreferredSize(new Dimension(0, px(68)));
        pnlInKhamBenhKetQuaXetNghiemDuoiVien2.setPreferredSize(new Dimension(0, px(13)));
        scaleFonts(this);
        cacNutThanhVien.forEach((btnInKhamBenhKetQuaXetNghiemThaoTac2, k) -> btnInKhamBenhKetQuaXetNghiemThaoTac2.setIcon(new ToDieuTriBieuTuong(k, px(k == PRINT ? 32 : 36))));
        scrInKhamBenhKetQuaXetNghiem.getVerticalScrollBar().setPreferredSize(new Dimension(px(19), 0));
        scrInKhamBenhKetQuaXetNghiem.getHorizontalScrollBar().setPreferredSize(new Dimension(0, px(17)));
        cmpInKhamBenhKetQuaXetNghiemTaiLieu.setDisplayScale(tyLeThanhVien);
        super.doLayout();
    }

    // Xử lý px
    private int px(int n) { return Math.max(1, (int) Math.round(n * tyLeThanhVien)); }

    // Tạo nút
    private JButton button(String text, ToDieuTriBieuTuong.Kind kind, boolean border) {
        JButton btnInKhamBenhKetQuaXetNghiemThaoTac = new JButton(text);
        cacNutThanhVien.put(btnInKhamBenhKetQuaXetNghiemThaoTac, kind);
        btnInKhamBenhKetQuaXetNghiemThaoTac.setIcon(new ToDieuTriBieuTuong(kind, 36));
        btnInKhamBenhKetQuaXetNghiemThaoTac.setFont(border ? UngDungPhongChu.TO_DIEU_TRI_NUT : UngDungPhongChu.TO_DIEU_TRI_CONG_CU);
        btnInKhamBenhKetQuaXetNghiemThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhKetQuaXetNghiemThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhKetQuaXetNghiemThaoTac.setIconTextGap(2);
        btnInKhamBenhKetQuaXetNghiemThaoTac.setFocusPainted(false);
        btnInKhamBenhKetQuaXetNghiemThaoTac.setContentAreaFilled(border);
        btnInKhamBenhKetQuaXetNghiemThaoTac.setBackground(new Color(247, 247, 247));
        btnInKhamBenhKetQuaXetNghiemThaoTac.setBorder(border ? new LineBorder(new Color(0, 0, 160)) : new EmptyBorder(0, 0, 0, 0));
        return btnInKhamBenhKetQuaXetNghiemThaoTac;
    }

    // Xử lý scale fonts
    private void scaleFonts(Component c) {
        if (c instanceof JComponent cmpInKhamBenhKetQuaXetNghiemJc) {
            Font f = (Font) cmpInKhamBenhKetQuaXetNghiemJc.getClientProperty("labResult.font");
            if (f == null && cmpInKhamBenhKetQuaXetNghiemJc.getFont() != null) {
                f = cmpInKhamBenhKetQuaXetNghiemJc.getFont();
                cmpInKhamBenhKetQuaXetNghiemJc.putClientProperty("labResult.font", f);
            }
            if (f != null) cmpInKhamBenhKetQuaXetNghiemJc.setFont(f.deriveFont((float) (f.getSize2D() * tyLeThanhVien)));
        }
        if (c instanceof Container ct) {
            for (Component con : ct.getComponents()) scaleFonts(con);
        }
    }

    // Xử lý divider
    private static JPanel divider() {
        JPanel pnlInKhamBenhKetQuaXetNghiemKhung = new JPanel();
        pnlInKhamBenhKetQuaXetNghiemKhung.setBackground(new Color(165, 165, 165));
        return pnlInKhamBenhKetQuaXetNghiemKhung;
    }

    // Tạo nhãn
    private static JLabel label(String text, Font font) {
        JLabel lblInKhamBenhKetQuaXetNghiemThongTin2 = new JLabel(text);
        lblInKhamBenhKetQuaXetNghiemThongTin2.setFont(font);
        return lblInKhamBenhKetQuaXetNghiemThongTin2;
    }

    // Xử lý bên phải
    private static JLabel right(String text, boolean bold) {
        JLabel lblInKhamBenhKetQuaXetNghiemThongTin = label(text, bold ? UngDungPhongChu.TO_DIEU_TRI_BANG_THONG_BAO : UngDungPhongChu.TO_DIEU_TRI_CONG_CU);
        lblInKhamBenhKetQuaXetNghiemThongTin.setForeground(new Color(135, 0, 0));
        lblInKhamBenhKetQuaXetNghiemThongTin.setHorizontalAlignment(SwingConstants.RIGHT);
        return lblInKhamBenhKetQuaXetNghiemThongTin;
    }

    // In document
    public void printKetQuaXetNghiem() {
        if (gioiHanDuLieu == null || gioiHanDuLieu.rows() == null || gioiHanDuLieu.rows().isEmpty() || GraphicsEnvironment.isHeadless()) return;
        PrinterJob congViec = PrinterJob.getPrinterJob();
        congViec.setJobName("PhieuKetQuaXetNghiem_" + safeStr(gioiHanDuLieu.orderCode()));
        congViec.setPrintable(cmpInKhamBenhKetQuaXetNghiemTaiLieu, cmpInKhamBenhKetQuaXetNghiemTaiLieu.pageFormat());
        if (congViec.printDialog()) {
            try {
                congViec.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Không thể in phiếu kết quả xét nghiệm: " + ex.getMessage(),
                        "Lỗi in", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Xuất file PDF
    private void issuePdfKetQuaXetNghiem() {
        if (gioiHanDuLieu == null || gioiHanDuLieu.rows() == null || gioiHanDuLieu.rows().isEmpty() || GraphicsEnvironment.isHeadless()) return;
        JFileChooser fchInKhamBenhKetQuaXetNghiemBoChon = new JFileChooser();
        fchInKhamBenhKetQuaXetNghiemBoChon.setDialogTitle("Xuất phiếu kết quả xét nghiệm ra PDF");
        String tepNhan = (!safeStr(gioiHanDuLieu.orderCode()).isEmpty() ? safeStr(gioiHanDuLieu.orderCode()) : safeStr(gioiHanDuLieu.patientCode()))
                .replaceAll("[^a-zA-Z0-9_-]", "_");
        fchInKhamBenhKetQuaXetNghiemBoChon.setSelectedFile(new java.io.File("PhieuKetQuaXetNghiem_" + tepNhan + ".pdf"));
        if (fchInKhamBenhKetQuaXetNghiemBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path daChon = fchInKhamBenhKetQuaXetNghiemBoChon.getSelectedFile().toPath();
        Path dich = daChon.toString().toLowerCase(Locale.ROOT).endsWith(".pdf") ? daChon : Path.of(daChon + ".pdf");
        if (Files.exists(dich)
                && JOptionPane.showConfirmDialog(this, "Thay thế tệp PDF đã tồn tại?", "Lưu PDF", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        KetQuaXetNghiemTrangIn cmpInKhamBenhKetQuaXetNghiemAnhChup = cmpInKhamBenhKetQuaXetNghiemTaiLieu;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() throws Exception {
                int[] cacTrang = java.util.stream.IntStream.range(0, cmpInKhamBenhKetQuaXetNghiemAnhChup.pageCount()).toArray();
                PhieuDangKyKhamPdf.write(cmpInKhamBenhKetQuaXetNghiemAnhChup, cmpInKhamBenhKetQuaXetNghiemAnhChup.pageCount(), dich, cacTrang, cmpInKhamBenhKetQuaXetNghiemAnhChup.pageFormat());
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                    JOptionPane.showMessageDialog(KetQuaXetNghiemXemTruocKhung.this,
                            "Đã lưu PDF: " + dich, "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KetQuaXetNghiemXemTruocKhung.this,
                            "Không thể lưu PDF. Kiểm tra đường dẫn và thử lại.", "Lỗi xuất PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static final class ReferencePanel extends JPanel {
        private final int chieuRongThanhVien, chieuCaoThanhVien;
        private final Map<Component, Rectangle> cacViTri = new LinkedHashMap<>();

        ReferencePanel(int w, int h) {
            super(null);
            chieuRongThanhVien = w;
            chieuCaoThanhVien = h;
            setOpaque(false);
        }

        // Đặt vị trí
        void place(Component c, int x, int y, int w, int h) {
            cacViTri.put(c, new Rectangle(x, y, w, h));
            add(c);
        }

        // Thực hiện bố cục
        @Override
        public void doLayout() {
            double sx = getWidth() / (double) chieuRongThanhVien, sy = getHeight() / (double) chieuCaoThanhVien;
            cacViTri.forEach((c, r) -> c.setBounds(
                    (int) Math.round(r.x * sx), (int) Math.round(r.y * sy),
                    (int) Math.round(r.width * sx), (int) Math.round(r.height * sy)));
        }
    }
}
