package vn.clinicmanagement.desktop.modules.reception.dangky;

import vn.clinicmanagement.desktop.modules.reception.giaodien.TiepDonKieuMau;

import vn.clinicmanagement.application.reception.queue.PhongKhamPhongHangDoiTongHop;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.queue.TiepDonLichSuKhamMatHang;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonBangTheoDoiRepository;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Khung hiển thị Trạng Thái Phòng Khám & DS Đăng Ký Khám.
 * 1. Khi chọn Tab "DS Đăng Ký Khám": Bảng danh sách phiếu khám của người bệnh
 * 2. Khi chọn Tab "Trạng Thái Phòng Khám": Bố cục 3 cột (Cột 1 phòng khám, Cột 2 phòng khám có phòng chọn màu ĐỎ, Cột 3 bảng tìm kiếm STT khám)
 */
public class TrangThaiPhongKhamKhung extends JPanel {

    private int chiSoHoatDongThe = 2; // Mặc định hiển thị Tab 2: "Trạng Thái Phòng Khám"
    private String daChonTenPhong = "Phòng Tiêm Chủng"; // Phòng đang được chọn trên form
    private final QuanLyTabPhuTiepDon boSungCacTheHoTro = new QuanLyTabPhuTiepDon();
    private final TiepDonLichHenThe cmpTiepDonTrangThaiPhongKhamLichHenThe = new TiepDonLichHenThe();
    private java.util.function.Consumer<TiepDonHangDoiMatHang> chuyenPhongBoLangNghe;
    private java.util.function.Consumer<TiepDonHangDoiMatHang> hangDoiDongDaChonBoLangNghe;
    private java.util.function.IntConsumer theDaDoiBoLangNghe;

    private final CardLayout theBoCucThanhVien;
    private final JPanel pnlTiepDonTrangThaiPhongKhamThe;
    private final JPanel pnlTiepDonTrangThaiPhongKhamTheCatBo;
    private DefaultTableModel moHinhHangDoiThanhVien;
    private DefaultTableModel moHinhLichSu;
    private DefaultTableModel moHinhDauTienPhong;
    private DefaultTableModel moHinhThuHaiPhong;
    private DefaultTableModel moHinhLichTrucPhong;
    private JTable tblTiepDonTrangThaiPhongKhamHangDoi;
    private JTable tblTiepDonTrangThaiPhongKhamLichSu;
    private JTable tblTiepDonTrangThaiPhongKhamDauTienPhong;
    private JTable tblTiepDonTrangThaiPhongKhamThuHaiPhong;
    private JTable tblTiepDonTrangThaiPhongKhamLichTruc;

    private List<TiepDonHangDoiMatHang> inDuocHangDoi = List.of();

    /** Lượt được chọn trên bảng danh sách, không suy đoán từ tên người bệnh. */
    public Integer getSelectedVisitId() {
        int dong = tblTiepDonTrangThaiPhongKhamHangDoi.getSelectedRow();
        if (dong < 0) return null;
        int chiSo = tblTiepDonTrangThaiPhongKhamHangDoi.convertRowIndexToModel(dong);
        return chiSo < inDuocHangDoi.size() ? inDuocHangDoi.get(chiSo).idLuotKham() : null;
    }

    public TrangThaiPhongKhamKhung() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. DẢI 9 TAB NGANG
        pnlTiepDonTrangThaiPhongKhamTheCatBo = buildTabStrip();
        add(pnlTiepDonTrangThaiPhongKhamTheCatBo, BorderLayout.NORTH);

        // 2. VÙNG NỘI DUNG CHUYỂN ĐỔI THEO TAB (CARDLAYOUT)
        theBoCucThanhVien = new CardLayout();
        pnlTiepDonTrangThaiPhongKhamThe = new JPanel(theBoCucThanhVien);
        pnlTiepDonTrangThaiPhongKhamThe.setBackground(Color.WHITE);

        // Card 0: Bảng "DS Đăng Ký Khám"
        pnlTiepDonTrangThaiPhongKhamThe.add(buildRegistrationQueueView(), "TAB_REGISTRATION_QUEUE");

        // Card 1: Bảng "Lịch Sử Khám Và Điều Trị" của bệnh nhân từ CSDL
        pnlTiepDonTrangThaiPhongKhamThe.add(buildPatientHistoryView(), "TAB_PATIENT_HISTORY");

        // Card 2: 3 Cột "Trạng Thái Phòng Khám"
        pnlTiepDonTrangThaiPhongKhamThe.add(buildClinicRoomStatusView(), "TAB_ROOM_STATUS");

        // Card 3..7: Sinh Hiệu, Zalo, Thông Tin Xác Thực, Gia Đình, Ghi Chú
        pnlTiepDonTrangThaiPhongKhamThe.add(boSungCacTheHoTro.buildVitalSignsCard(), "TAB_VITAL_SIGNS");
        pnlTiepDonTrangThaiPhongKhamThe.add(boSungCacTheHoTro.buildZaloCard(), "TAB_ZALO");
        pnlTiepDonTrangThaiPhongKhamThe.add(boSungCacTheHoTro.buildVerificationCard(), "TAB_VERIFICATION");
        pnlTiepDonTrangThaiPhongKhamThe.add(boSungCacTheHoTro.buildFamilyCard(), "TAB_FAMILY");
        pnlTiepDonTrangThaiPhongKhamThe.add(boSungCacTheHoTro.buildNotesCard(), "TAB_NOTES");
        pnlTiepDonTrangThaiPhongKhamThe.add(cmpTiepDonTrangThaiPhongKhamLichHenThe, "TAB_APPOINTMENTS");

        add(pnlTiepDonTrangThaiPhongKhamThe, BorderLayout.CENTER);

        tblTiepDonTrangThaiPhongKhamHangDoi.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int dong = tblTiepDonTrangThaiPhongKhamHangDoi.getSelectedRow();
            if (dong < 0) return;
            int dongMoHinh = tblTiepDonTrangThaiPhongKhamHangDoi.convertRowIndexToModel(dong);
            if (dongMoHinh >= 0 && dongMoHinh < inDuocHangDoi.size()) {
                TiepDonHangDoiMatHang phanTu = inDuocHangDoi.get(dongMoHinh);
                boSungCacTheHoTro.setContext(phanTu.idBenhNhan(), phanTu.idLuotKham(), phanTu.tenBenhNhan());
                if (hangDoiDongDaChonBoLangNghe != null) {
                    hangDoiDongDaChonBoLangNghe.accept(phanTu);
                }
            }
        });
        JPopupMenu pumTiepDonTrangThaiPhongKhamHangDoi = new JPopupMenu();
        JMenuItem mniTiepDonTrangThaiPhongKhamChuyenSangPhongKhamKhac = new JMenuItem("Chuyển sang phòng khám khác...");
        mniTiepDonTrangThaiPhongKhamChuyenSangPhongKhamKhac.addActionListener(e -> {
            int dong = tblTiepDonTrangThaiPhongKhamHangDoi.getSelectedRow();
            if (dong >= 0 && dong < inDuocHangDoi.size() && chuyenPhongBoLangNghe != null) {
                chuyenPhongBoLangNghe.accept(inDuocHangDoi.get(dong));
            }
        });
        pumTiepDonTrangThaiPhongKhamHangDoi.add(mniTiepDonTrangThaiPhongKhamChuyenSangPhongKhamKhac);
        tblTiepDonTrangThaiPhongKhamHangDoi.setComponentPopupMenu(pumTiepDonTrangThaiPhongKhamHangDoi);

        // Mặc định hiển thị Tab 2 (Trạng Thái Phòng Khám)
        switchTab(2);
    }

    // Gán bộ lắng nghe khi chọn dòng bệnh nhân trên bảng danh sách đăng ký khám
    public void setOnQueueRowSelectedListener(java.util.function.Consumer<TiepDonHangDoiMatHang> listener) {
        this.hangDoiDongDaChonBoLangNghe = listener;
    }

    // Gán đang chọn phòng khám
    public void setSelectedClinicRoom(String roomName) {
        this.daChonTenPhong = roomName;
        if (tblTiepDonTrangThaiPhongKhamDauTienPhong != null) tblTiepDonTrangThaiPhongKhamDauTienPhong.repaint();
        if (tblTiepDonTrangThaiPhongKhamThuHaiPhong != null) tblTiepDonTrangThaiPhongKhamThuHaiPhong.repaint();
    }

    // Gán hàng chờ khám
    public void setQueue(List<TiepDonHangDoiMatHang> items) {
        Objects.requireNonNull(items, "items");
        inDuocHangDoi = List.copyOf(items);
        moHinhHangDoiThanhVien.setRowCount(0);
        DateTimeFormatter boDinhDang = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
        for (TiepDonHangDoiMatHang phanTu : items) {
            moHinhHangDoiThanhVien.addRow(new Object[]{
                    phanTu.thoiDiemDangKy() == null ? "" : phanTu.thoiDiemDangKy().format(boDinhDang),
                    phanTu.soThuTuHienThi() == null || phanTu.soThuTuHienThi().isBlank()
                            ? Integer.toString(phanTu.soThuTu()) : phanTu.soThuTuHienThi(),
                    phanTu.trangThai(),
                    phanTu.maBenhNhan(),
                    phanTu.tenBenhNhan(),
                    phanTu.tenPhong(),
                    phanTu.thoiDiemDangKy() == null ? "" : phanTu.thoiDiemDangKy().toLocalDate().toString()
            });
        }
    }

    // Gán phòng khám summaries
    public void setRoomSummaries(List<PhongKhamPhongHangDoiTongHop> rooms) {
        Objects.requireNonNull(rooms, "rooms");
        moHinhDauTienPhong.setRowCount(0);
        moHinhThuHaiPhong.setRowCount(0);
        int kichThuocDauTienCot = (rooms.size() + 1) / 2;
        for (int i = 0; i < rooms.size(); i++) {
            PhongKhamPhongHangDoiTongHop phong = rooms.get(i);
            Object[] dong = {
                    phong.tenPhong(),
                    phong.soLuotDaDangKy(),
                    phong.soLuotDangCho(),
                    phong.soLuotDangKham()
            };
            (i < kichThuocDauTienCot ? moHinhDauTienPhong : moHinhThuHaiPhong).addRow(dong);
        }
        tblTiepDonTrangThaiPhongKhamDauTienPhong.repaint();
        tblTiepDonTrangThaiPhongKhamThuHaiPhong.repaint();
    }

    // Cập nhật bảng Lịch Trực Bác Sĩ Hôm Nay (Cột 3)
    public void setRoomDuties(List<TiepDonBangTheoDoiRepository.LichTrucPhongHomNay> duties) {
        if (moHinhLichTrucPhong == null) return;
        moHinhLichTrucPhong.setRowCount(0);
        if (duties == null || duties.isEmpty()) {
            moHinhLichTrucPhong.addRow(new Object[]{"Chưa có lịch trực hôm nay", "", ""});
        } else {
            for (TiepDonBangTheoDoiRepository.LichTrucPhongHomNay d : duties) {
                moHinhLichTrucPhong.addRow(new Object[]{d.roomName(), d.doctorName(), d.shiftText()});
            }
        }
        if (tblTiepDonTrangThaiPhongKhamLichTruc != null) tblTiepDonTrangThaiPhongKhamLichTruc.repaint();
    }

    // Gán bệnh nhân lịch sử
    public void setPatientHistory(List<TiepDonLichSuKhamMatHang> items) {
        if (moHinhLichSu == null) return;
        moHinhLichSu.setRowCount(0);
        if (items == null || items.isEmpty()) {
            tblTiepDonTrangThaiPhongKhamLichSu.repaint();
            return;
        }
        DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
        DateTimeFormatter dFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (TiepDonLichSuKhamMatHang phanTu : items) {
            String thoiGianChuoi = phanTu.thoiDiemDangKy() != null ? phanTu.thoiDiemDangKy().format(dtFmt) : "";
            String stt = phanTu.soThuTuHienThi() != null && !phanTu.soThuTuHienThi().isBlank()
                    ? phanTu.soThuTuHienThi() : Integer.toString(phanTu.soThuTu());
            String phongPhan = phanTu.tenPhong() != null && !phanTu.tenPhong().isBlank() ? " - " + phanTu.tenPhong() : "";
            String lyDoPhan = phanTu.lyDo() != null && !phanTu.lyDo().isBlank() ? " (" + phanTu.lyDo() + ")" : "";
            String col0 = thoiGianChuoi + (stt.isBlank() ? "" : " | STT " + stt) + phongPhan + lyDoPhan;
            String nhanTrangThai = switch (phanTu.trangThai() == null ? "" : phanTu.trangThai()) {
                case "HOAN_TAT" -> "Hoàn tất";
                case "CHO_KHAM" -> "Chờ khám";
                case "DANG_KHAM" -> "Đang khám";
                case "CHO_CLS" -> "Chờ CLS";
                case "DA_HUY" -> "Đã hủy";
                default -> phanTu.trangThai();
            };
            String taiKhamChuoi = phanTu.ngayTaiKham() != null ? phanTu.ngayTaiKham().format(dFmt) : "";
            String luotKhamNgayChuoi = phanTu.ngayKham() != null ? phanTu.ngayKham().format(dFmt) : "";
            String bacSiChuoi = phanTu.tenBacSi() != null ? phanTu.tenBacSi() : "";
            String completedStr = phanTu.thoiDiemHoanThanh() != null ? phanTu.thoiDiemHoanThanh().format(dtFmt) : "";
            moHinhLichSu.addRow(new Object[]{
                    col0,
                    stt,
                    nhanTrangThai,
                    taiKhamChuoi,
                    luotKhamNgayChuoi,
                    bacSiChuoi,
                    completedStr
            });
        }
        tblTiepDonTrangThaiPhongKhamLichSu.repaint();
    }

    // Gán khi chuyển phòng khám phòng khám requested
    public void setOnTransferRoomRequested(java.util.function.Consumer<TiepDonHangDoiMatHang> listener) {
        this.chuyenPhongBoLangNghe = listener;
    }

    // Lấy hàng chờ khám bảng
    public JTable getQueueTable() {
        return tblTiepDonTrangThaiPhongKhamHangDoi;
    }

    // Lấy lịch sử bảng
    public JTable getHistoryTable() {
        return tblTiepDonTrangThaiPhongKhamLichSu;
    }

    // Lấy đầu tiên phòng khám bảng
    JTable getFirstRoomTable() {
        return tblTiepDonTrangThaiPhongKhamDauTienPhong;
    }

    // Lấy giây phòng khám bảng
    JTable getSecondRoomTable() {
        return tblTiepDonTrangThaiPhongKhamThuHaiPhong;
    }

    // Gán khi thẻ thay đổi bộ lắng nghe sự kiện
    public void setOnTabChangedListener(java.util.function.IntConsumer listener) {
        this.theDaDoiBoLangNghe = listener;
    }

    // Lấy lịch hẹn thẻ khung
    public TiepDonLichHenThe getAppointmentsTabPanel() {
        return cmpTiepDonTrangThaiPhongKhamLichHenThe;
    }

    // Chuyển thẻ
    public void switchTab(int index) {
        this.chiSoHoatDongThe = index;
        switch (index) {
            case 1 -> theBoCucThanhVien.show(pnlTiepDonTrangThaiPhongKhamThe, "TAB_PATIENT_HISTORY");
            case 2 -> theBoCucThanhVien.show(pnlTiepDonTrangThaiPhongKhamThe, "TAB_ROOM_STATUS");
            case 3 -> theBoCucThanhVien.show(pnlTiepDonTrangThaiPhongKhamThe, "TAB_VITAL_SIGNS");
            case 4 -> theBoCucThanhVien.show(pnlTiepDonTrangThaiPhongKhamThe, "TAB_ZALO");
            case 5 -> theBoCucThanhVien.show(pnlTiepDonTrangThaiPhongKhamThe, "TAB_VERIFICATION");
            case 6 -> theBoCucThanhVien.show(pnlTiepDonTrangThaiPhongKhamThe, "TAB_FAMILY");
            case 7 -> theBoCucThanhVien.show(pnlTiepDonTrangThaiPhongKhamThe, "TAB_NOTES");
            case 8 -> {
                theBoCucThanhVien.show(pnlTiepDonTrangThaiPhongKhamThe, "TAB_APPOINTMENTS");
                cmpTiepDonTrangThaiPhongKhamLichHenThe.loadTiepDonLichHen();
            }
            default -> theBoCucThanhVien.show(pnlTiepDonTrangThaiPhongKhamThe, "TAB_REGISTRATION_QUEUE");
        }
        pnlTiepDonTrangThaiPhongKhamTheCatBo.repaint();
        if (theDaDoiBoLangNghe != null) theDaDoiBoLangNghe.accept(index);
    }

    /**
     * Giao diện Card 0: "DS Đăng Ký Khám" (Khớp 100% Ảnh 1)
     */
    private JPanel buildRegistrationQueueView() {
        JPanel pnlTiepDonTrangThaiPhongKhamKhung2 = new JPanel(new BorderLayout());
        pnlTiepDonTrangThaiPhongKhamKhung2.setBackground(Color.WHITE);

        String[] cols = {
                "Ngày Đăng Ký | Số thứ tự",
                "STT Khám",
                "Trạng Thái",
                "Mã Bệnh Nhân",
                "Họ Và Tên",
                "Phòng Khám",
                "Ngày Khám"
        };

        DefaultTableModel moHinh = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        moHinhHangDoiThanhVien = moHinh;
        tblTiepDonTrangThaiPhongKhamHangDoi = createGridTable(moHinh);
        JTable tblTiepDonTrangThaiPhongKhamBang4 = tblTiepDonTrangThaiPhongKhamHangDoi;
        tblTiepDonTrangThaiPhongKhamBang4.getColumnModel().getColumn(0).setPreferredWidth(220);
        tblTiepDonTrangThaiPhongKhamBang4.getColumnModel().getColumn(1).setPreferredWidth(80);
        tblTiepDonTrangThaiPhongKhamBang4.getColumnModel().getColumn(2).setPreferredWidth(110);
        tblTiepDonTrangThaiPhongKhamBang4.getColumnModel().getColumn(3).setPreferredWidth(120);
        tblTiepDonTrangThaiPhongKhamBang4.getColumnModel().getColumn(4).setPreferredWidth(120);
        tblTiepDonTrangThaiPhongKhamBang4.getColumnModel().getColumn(5).setPreferredWidth(160);
        tblTiepDonTrangThaiPhongKhamBang4.getColumnModel().getColumn(6).setPreferredWidth(120);

        DefaultTableCellRenderer rdrTiepDonTrangThaiPhongKhamGiua3 = new DefaultTableCellRenderer();
        rdrTiepDonTrangThaiPhongKhamGiua3.setHorizontalAlignment(SwingConstants.CENTER);
        tblTiepDonTrangThaiPhongKhamBang4.getColumnModel().getColumn(1).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua3);
        tblTiepDonTrangThaiPhongKhamBang4.getColumnModel().getColumn(2).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua3);

        JScrollPane scrTiepDonTrangThaiPhongKhamVungCuon2 = new JScrollPane(tblTiepDonTrangThaiPhongKhamBang4);
        scrTiepDonTrangThaiPhongKhamVungCuon2.setBorder(BorderFactory.createEmptyBorder());
        scrTiepDonTrangThaiPhongKhamVungCuon2.getViewport().setBackground(Color.WHITE);

        pnlTiepDonTrangThaiPhongKhamKhung2.add(scrTiepDonTrangThaiPhongKhamVungCuon2, BorderLayout.CENTER);
        return pnlTiepDonTrangThaiPhongKhamKhung2;
    }

    /**
     * Giao diện Card 1: "Lịch Sử Khám Và Điều Trị" của bệnh nhân từ CSDL.
     */
    private JPanel buildPatientHistoryView() {
        JPanel pnlTiepDonTrangThaiPhongKhamKhung = new JPanel(new BorderLayout());
        pnlTiepDonTrangThaiPhongKhamKhung.setBackground(Color.WHITE);

        String[] cols = {
                "Ngày Đăng Ký | Số thứ tự",
                "STT Khám",
                "Trạng Thái",
                "Ngày Hẹn",
                "Ngày Khám",
                "Bác Sĩ Khám",
                "Ngày Ra"
        };

        DefaultTableModel moHinh = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        moHinhLichSu = moHinh;
        tblTiepDonTrangThaiPhongKhamLichSu = createGridTable(moHinh);
        JTable tblTiepDonTrangThaiPhongKhamBang = tblTiepDonTrangThaiPhongKhamLichSu;
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(0).setPreferredWidth(260);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(1).setPreferredWidth(70);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(2).setPreferredWidth(100);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(3).setPreferredWidth(110);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(4).setPreferredWidth(110);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(5).setPreferredWidth(160);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(6).setPreferredWidth(130);

        DefaultTableCellRenderer rdrTiepDonTrangThaiPhongKhamGiua2 = new DefaultTableCellRenderer();
        rdrTiepDonTrangThaiPhongKhamGiua2.setHorizontalAlignment(SwingConstants.CENTER);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(1).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua2);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(2).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua2);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(3).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua2);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(4).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua2);
        tblTiepDonTrangThaiPhongKhamBang.getColumnModel().getColumn(6).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua2);

        JScrollPane scrTiepDonTrangThaiPhongKhamVungCuon = new JScrollPane(tblTiepDonTrangThaiPhongKhamBang);
        scrTiepDonTrangThaiPhongKhamVungCuon.setBorder(BorderFactory.createEmptyBorder());
        scrTiepDonTrangThaiPhongKhamVungCuon.getViewport().setBackground(Color.WHITE);

        pnlTiepDonTrangThaiPhongKhamKhung.add(scrTiepDonTrangThaiPhongKhamVungCuon, BorderLayout.CENTER);
        return pnlTiepDonTrangThaiPhongKhamKhung;
    }

    /**
     * Giao diện Card 2: "Trạng Thái Phòng Khám" (Khớp 100% Ảnh 2 với 3 Cột song song)
     */
    private JPanel buildClinicRoomStatusView() {
        JPanel pnlTiepDonTrangThaiPhongKhamKhung3 = new JPanel(new GridLayout(1, 3, 2, 0));
        pnlTiepDonTrangThaiPhongKhamKhung3.setBackground(new Color(225, 230, 238));

        // --- CỘT 1 (Bên trái): Tên Phòng Khám | ĐK | Chờ | Khám ---
        String[] cols1 = {"Tên Phòng Khám", "ĐK", "Chờ", "Khám"};
        moHinhDauTienPhong = new DefaultTableModel(cols1, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblTiepDonTrangThaiPhongKhamDauTienPhong = createGridTable(moHinhDauTienPhong);
        JTable tblTiepDonTrangThaiPhongKhamDanhSach3 = tblTiepDonTrangThaiPhongKhamDauTienPhong;
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(0).setPreferredWidth(260);
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(1).setPreferredWidth(35);
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(1).setMaxWidth(40);
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(2).setPreferredWidth(35);
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(2).setMaxWidth(40);
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(3).setPreferredWidth(65);
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(3).setMaxWidth(65);

        DefaultTableCellRenderer rdrTiepDonTrangThaiPhongKhamGiua = new DefaultTableCellRenderer();
        rdrTiepDonTrangThaiPhongKhamGiua.setHorizontalAlignment(SwingConstants.CENTER);
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(1).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua);
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(2).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua);
        tblTiepDonTrangThaiPhongKhamDanhSach3.getColumnModel().getColumn(3).setCellRenderer(rdrTiepDonTrangThaiPhongKhamGiua);

        JScrollPane scrTiepDonTrangThaiPhongKhamSp1 = new JScrollPane(tblTiepDonTrangThaiPhongKhamDanhSach3);
        scrTiepDonTrangThaiPhongKhamSp1.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(215, 222, 232)));
        scrTiepDonTrangThaiPhongKhamSp1.getViewport().setBackground(Color.WHITE);
        scrTiepDonTrangThaiPhongKhamSp1.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);

        // --- CỘT 2 (Ở giữa): Tên Phòng Khám | ĐK | Chờ | Khám (Có phòng Tiêm Chủng màu ĐỎ) ---
        String[] cols2 = {"Tên Phòng Khám", "ĐK", "Chờ", "Khám"};
        moHinhThuHaiPhong = new DefaultTableModel(cols2, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblTiepDonTrangThaiPhongKhamThuHaiPhong = createGridTable(moHinhThuHaiPhong);
        JTable tblTiepDonTrangThaiPhongKhamDanhSach4 = tblTiepDonTrangThaiPhongKhamThuHaiPhong;
        tblTiepDonTrangThaiPhongKhamDanhSach4.getColumnModel().getColumn(0).setPreferredWidth(260);
        tblTiepDonTrangThaiPhongKhamDanhSach4.getColumnModel().getColumn(1).setPreferredWidth(35);
        tblTiepDonTrangThaiPhongKhamDanhSach4.getColumnModel().getColumn(1).setMaxWidth(40);
        tblTiepDonTrangThaiPhongKhamDanhSach4.getColumnModel().getColumn(2).setPreferredWidth(35);
        tblTiepDonTrangThaiPhongKhamDanhSach4.getColumnModel().getColumn(2).setMaxWidth(40);
        tblTiepDonTrangThaiPhongKhamDanhSach4.getColumnModel().getColumn(3).setPreferredWidth(65);
        tblTiepDonTrangThaiPhongKhamDanhSach4.getColumnModel().getColumn(3).setMaxWidth(65);

        tblTiepDonTrangThaiPhongKhamDanhSach3.setDefaultRenderer(Object.class, createSelectedRoomRenderer());
        tblTiepDonTrangThaiPhongKhamDanhSach4.setDefaultRenderer(Object.class, createSelectedRoomRenderer());

        JScrollPane scrTiepDonTrangThaiPhongKhamSp2 = new JScrollPane(tblTiepDonTrangThaiPhongKhamDanhSach4);
        scrTiepDonTrangThaiPhongKhamSp2.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(215, 222, 232)));
        scrTiepDonTrangThaiPhongKhamSp2.getViewport().setBackground(Color.WHITE);
        scrTiepDonTrangThaiPhongKhamSp2.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);

        // --- CỘT 3 (Bên phải): Lịch Trực Bác Sĩ Hôm Nay (Phòng Khám | Bác Sĩ Trực | Ca Trực) ---
        String[] cols3 = {"Phòng Đang Trực", "Bác Sĩ Trực Hôm Nay", "Ca Trực"};
        moHinhLichTrucPhong = new DefaultTableModel(cols3, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        moHinhLichTrucPhong.addRow(new Object[]{"Đang tải lịch trực hôm nay...", "", ""});
        tblTiepDonTrangThaiPhongKhamLichTruc = createGridTable(moHinhLichTrucPhong);
        tblTiepDonTrangThaiPhongKhamLichTruc.getColumnModel().getColumn(0).setPreferredWidth(135);
        tblTiepDonTrangThaiPhongKhamLichTruc.getColumnModel().getColumn(1).setPreferredWidth(155);
        tblTiepDonTrangThaiPhongKhamLichTruc.getColumnModel().getColumn(2).setPreferredWidth(110);
        tblTiepDonTrangThaiPhongKhamLichTruc.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setForeground(new Color(21, 128, 61));
                    c.setFont(UngDungPhongChu.TIEP_DON.deriveFont(Font.BOLD));
                }
                return c;
            }
        });

        JScrollPane scrTiepDonTrangThaiPhongKhamSp3 = new JScrollPane(tblTiepDonTrangThaiPhongKhamLichTruc);
        scrTiepDonTrangThaiPhongKhamSp3.setBorder(BorderFactory.createEmptyBorder());
        scrTiepDonTrangThaiPhongKhamSp3.getViewport().setBackground(Color.WHITE);
        scrTiepDonTrangThaiPhongKhamSp3.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);

        pnlTiepDonTrangThaiPhongKhamKhung3.add(scrTiepDonTrangThaiPhongKhamSp1);
        pnlTiepDonTrangThaiPhongKhamKhung3.add(scrTiepDonTrangThaiPhongKhamSp2);
        pnlTiepDonTrangThaiPhongKhamKhung3.add(scrTiepDonTrangThaiPhongKhamSp3);

        return pnlTiepDonTrangThaiPhongKhamKhung3;
    }

    // Dựng thẻ strip
    private JPanel buildTabStrip() {
        JPanel pnlTiepDonTrangThaiPhongKhamCatBo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlTiepDonTrangThaiPhongKhamCatBo.setBackground(new Color(230, 238, 246));
        pnlTiepDonTrangThaiPhongKhamCatBo.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(185, 200, 218)));

        String[] cacThe = {
                "DS Đăng Ký Khám",
                "Lịch Sử Khám Và Điều Trị",
                "Trạng Thái Phòng Khám",
                "Sinh Hiệu",
                "Zalo",
                "Thông Tin Xác Thực",
                "Gia Đình",
                "Ghi Chú",
                "Lịch Hẹn"
        };

        for (int i = 0; i < cacThe.length; i++) {
            final int chiSo = i;
            String ten = cacThe[i];

            JPanel pnlTiepDonTrangThaiPhongKhamThePhanTu = new JPanel(new BorderLayout()) {
                @Override public void doLayout() {
                    super.doLayout();
                    for (Component con : getComponents())
                        if (con instanceof JLabel lblTiepDonTrangThaiPhongKhamThongTin) TiepDonKieuMau.fitLabel(lblTiepDonTrangThaiPhongKhamThongTin);
                }
                // Vẽ giao diện thành phần
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth() - 1, h = getHeight() - 1;
                    java.awt.geom.Path2D hinhDang = new java.awt.geom.Path2D.Double();
                    hinhDang.moveTo(1, h);
                    hinhDang.lineTo(chiSo == 0 || chiSo == chiSoHoatDongThe ? 18 : 1, 5);
                    hinhDang.quadTo(chiSo == 0 || chiSo == chiSoHoatDongThe ? 21 : 1, 1, 26, 1);
                    hinhDang.lineTo(w - 6, 1);
                    hinhDang.quadTo(w, 1, w, 7);
                    hinhDang.lineTo(w, h);
                    hinhDang.closePath();
                    g2.setPaint(new GradientPaint(0, 0, new Color(244, 250, 254), 0, h,
                            chiSo == chiSoHoatDongThe ? new Color(230, 241, 250) : new Color(160, 188, 216)));
                    g2.fill(hinhDang);
                    g2.setColor(new Color(95, 134, 163));
                    g2.draw(hinhDang);
                    g2.dispose();
                }
            };
            pnlTiepDonTrangThaiPhongKhamThePhanTu.setPreferredSize(new Dimension(new int[]{130, 150, 142, 65, 39, 122, 61, 60, 78}[chiSo], 24));
            pnlTiepDonTrangThaiPhongKhamThePhanTu.setOpaque(false);
            pnlTiepDonTrangThaiPhongKhamThePhanTu.setBackground(new Color(225, 234, 244));
            pnlTiepDonTrangThaiPhongKhamThePhanTu.setBorder(BorderFactory.createEmptyBorder());
            pnlTiepDonTrangThaiPhongKhamThePhanTu.setCursor(new Cursor(Cursor.HAND_CURSOR));

            JLabel lblTiepDonTrangThaiPhongKhamThongTin2 = new JLabel(ten);
            lblTiepDonTrangThaiPhongKhamThongTin2.setFont(UngDungPhongChu.TIEP_DON);
            lblTiepDonTrangThaiPhongKhamThongTin2.setForeground(Color.BLACK);
            lblTiepDonTrangThaiPhongKhamThongTin2.setBorder(new EmptyBorder(3, chiSo == 0 || chiSo == chiSoHoatDongThe ? 18 : 6, 3, 6));
            pnlTiepDonTrangThaiPhongKhamThePhanTu.add(lblTiepDonTrangThaiPhongKhamThongTin2, BorderLayout.CENTER);

            pnlTiepDonTrangThaiPhongKhamThePhanTu.addMouseListener(new MouseAdapter() {
                // Xử lý khi người dùng giữ chuột
                @Override
                public void mousePressed(MouseEvent e) {
                    switchTab(chiSo);
                }
            });

            pnlTiepDonTrangThaiPhongKhamCatBo.add(pnlTiepDonTrangThaiPhongKhamThePhanTu);
        }

        return pnlTiepDonTrangThaiPhongKhamCatBo;
    }

    // Tạo lưới bảng
    private JTable createGridTable(DefaultTableModel model) {
        JTable tblTiepDonTrangThaiPhongKhamBang2 = new JTable(model) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int chieuCaoDong = getRowHeight();
                int soLuongDong = getRowCount();
                int chieuCaoBang = soLuongDong * chieuCaoDong;
                int chieuCaoKhungHienThi = getHeight();

                if (chieuCaoBang < chieuCaoKhungHienThi) {
                    g.setColor(getGridColor());
                    for (int y = chieuCaoBang; y < chieuCaoKhungHienThi; y += chieuCaoDong) {
                        g.drawLine(0, y, getWidth(), y);
                    }
                    int x = 0;
                    for (int c = 0; c < getColumnCount(); c++) {
                        x += getColumnModel().getColumn(c).getWidth();
                        g.drawLine(x - 1, chieuCaoBang, x - 1, chieuCaoKhungHienThi);
                    }
                }
            }
        };

        tblTiepDonTrangThaiPhongKhamBang2.setRowHeight(19);
        tblTiepDonTrangThaiPhongKhamBang2.setFont(UngDungPhongChu.TIEP_DON);
        tblTiepDonTrangThaiPhongKhamBang2.setShowGrid(true);
        tblTiepDonTrangThaiPhongKhamBang2.setGridColor(new Color(230, 230, 230));
        tblTiepDonTrangThaiPhongKhamBang2.setSelectionBackground(new Color(210, 232, 252));
        tblTiepDonTrangThaiPhongKhamBang2.setSelectionForeground(Color.BLACK);

        JTableHeader thdTiepDonTrangThaiPhongKhamTieuDe = tblTiepDonTrangThaiPhongKhamBang2.getTableHeader();
        thdTiepDonTrangThaiPhongKhamTieuDe.setPreferredSize(new Dimension(100, 22));
        thdTiepDonTrangThaiPhongKhamTieuDe.setFont(UngDungPhongChu.TIEP_DON);
        thdTiepDonTrangThaiPhongKhamTieuDe.setBackground(Color.WHITE);
        thdTiepDonTrangThaiPhongKhamTieuDe.setForeground(new Color(30, 40, 50));
        thdTiepDonTrangThaiPhongKhamTieuDe.setReorderingAllowed(false);
        thdTiepDonTrangThaiPhongKhamTieuDe.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblTiepDonTrangThaiPhongKhamDanhSach2, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(tblTiepDonTrangThaiPhongKhamDanhSach2, value, false, false, row, column);
                setFont(UngDungPhongChu.TIEP_DON);
                setBackground(Color.WHITE);
                setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(new EmptyBorder(0, 5, 0, 3));
                return this;
            }
        });

        return tblTiepDonTrangThaiPhongKhamBang2;
    }

    // Tạo floating nút bấm
    private JButton createFloatingButton(Icon icon, JScrollPane scrTiepDonTrangThaiPhongKhamDichSp, boolean isUp) {
        JButton btnTiepDonTrangThaiPhongKhamThaoTac = new JButton(icon) {
            private boolean dangReChuot = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { dangReChuot = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { dangReChuot = false; repaint(); }
                });
            }

            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();

                g2.setColor(dangReChuot ? new Color(90, 100, 110, 235) : new Color(125, 135, 145, 210));
                g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 8, 8));
                g2.dispose();
                super.paintComponent(g);
            }
        };

        btnTiepDonTrangThaiPhongKhamThaoTac.setFocusPainted(false);
        btnTiepDonTrangThaiPhongKhamThaoTac.setContentAreaFilled(false);
        btnTiepDonTrangThaiPhongKhamThaoTac.setBorderPainted(false);
        btnTiepDonTrangThaiPhongKhamThaoTac.setOpaque(false);
        btnTiepDonTrangThaiPhongKhamThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnTiepDonTrangThaiPhongKhamThaoTac.addActionListener(e -> {
            JScrollBar sbrTiepDonTrangThaiPhongKhamVbar = scrTiepDonTrangThaiPhongKhamDichSp.getVerticalScrollBar();
            if (sbrTiepDonTrangThaiPhongKhamVbar != null) {
                int soTien = sbrTiepDonTrangThaiPhongKhamVbar.getBlockIncrement() * (isUp ? -1 : 1);
                sbrTiepDonTrangThaiPhongKhamVbar.setValue(sbrTiepDonTrangThaiPhongKhamVbar.getValue() + soTien);
            }
        });

        return btnTiepDonTrangThaiPhongKhamThaoTac;
    }

    // Tạo đang chọn phòng khám bộ hiển thị ô
    private DefaultTableCellRenderer createSelectedRoomRenderer() {
        return new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblTiepDonTrangThaiPhongKhamBang3, Object value, boolean selected,
                                                           boolean hasFocus, int row, int column) {
                Component thanhPhan = super.getTableCellRendererComponent(tblTiepDonTrangThaiPhongKhamBang3, value, selected, hasFocus, row, column);
                setHorizontalAlignment(column > 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
                if (!selected) {
                    String tenPhong = Objects.toString(tblTiepDonTrangThaiPhongKhamBang3.getValueAt(row, 0), "");
                    boolean highlighted = daChonTenPhong != null && daChonTenPhong.equalsIgnoreCase(tenPhong);
                    thanhPhan.setForeground(highlighted && column == 0 ? new Color(210, 35, 35) : new Color(25, 30, 40));
                    thanhPhan.setFont(highlighted ? UngDungPhongChu.TIEP_DON : UngDungPhongChu.TIEP_DON);
                    thanhPhan.setBackground(row % 2 == 0 ? Color.WHITE : new Color(245, 245, 245));
                }
                return thanhPhan;
            }
        };
    }
}
