package vn.clinicmanagement.desktop.modules.paraclinical;
import vn.clinicmanagement.desktop.modules.paraclinical.support.XetNghiemDuLieuNguon;
import vn.clinicmanagement.desktop.modules.paraclinical.dialogs.HopThoaiXacNhanVatTuTieuHao;
import vn.clinicmanagement.desktop.modules.paraclinical.dialogs.KetQuaCanLamSangHopThoai;

import vn.clinicmanagement.application.cls.handler.ChiDinhCanLamSangHandler;
import vn.clinicmanagement.application.cls.handler.XetNghiemHandler;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import vn.clinicmanagement.application.cls.interfaces.IXetNghiemRepository.LichSuKetQuaDong;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository.CauHinh;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository.SoLuongThucTe;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.application.cls.record.LuuKetQuaXetNghiemHandler;

import vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem.XetNghiemRepository;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.record.XetNghiemKetQuaMatHangDauVao;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.paraclinical.components.XetNghiemKetQuaBoCuc;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import java.awt.*;
import java.awt.event.*;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemInHopThoai;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/** Separate laboratory result workspace; specimen collection has its own view key and layout. */
public final class XetNghiemManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Xét Nghiệm";
    private static final ZoneId MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter THOI_GIAN = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DateTimeFormatter NGAN_DAY = DateTimeFormatter.ofPattern("dd/MM/yy");
    private String doiTuongBoLocCheDo = "ALL";
    private record ResultRowBinding(PhieuXetNghiem.DongXetNghiem test, ChiTietKetQuaXetNghiem detail) {}
    private final CanLamSangCompositionRoot.Services cacDichVuThanhVien;
    private final XetNghiemRepository cacBenhPham;
    private final XetNghiemHandler boXuLyHangDoi;
    private final ChiDinhCanLamSangHandler boXuLyChiTiet;
    private final Map<Integer,UUID> tieuHaoThaoTacCacKhoa=new HashMap<>();
    private final XetNghiemKetQuaBoCuc giaoDien;
    private final List<PhieuXetNghiem> cacChiDinhThanhVien = new ArrayList<>();
    private final List<PhieuXetNghiem> tatCaDaLoc = new ArrayList<>();
    private final List<PhieuXetNghiem> daLoc = new ArrayList<>();
    private final List<ResultRowBinding> dongCacLienKet = new ArrayList<>();
    private LocalDate denThanhVien = LocalDate.now(MUI_GIO), tuThanhVien = denThanhVien.minusDays(29);
    private PhieuXetNghiem daChonThanhVien;
    private boolean dangTaiThanhVien, dangDoiCacBoLoc, daMoRong, dangDoiBenhPham;
    private long benhPhamKhungHienThiTheHe;
    private long phienBanLuaChon;
    private long lanTaiHangDoi;
    private boolean dangDienHangDoi;
    private PhanQuyenNguCanh nguCanhChiTiet;
    private SwingWorker<List<LichSuKetQuaDong>, Void> boTaiLichSu;
    private SwingWorker<List<PhieuXetNghiem>, Void> boTai;
    private record ResultDetails(Map<Integer, List<ChiTietKetQuaXetNghiem>> rows,
            Map<Integer, ThietLapThucHienDichVu> settings) {}
    private SwingWorker<ResultDetails, Void> chiTietBoTai;
    private Map<Integer, ThietLapThucHienDichVu> thucHienCaiDat = Map.of();
    private Map<Integer, List<ChiTietKetQuaXetNghiem>> cacChiTietDaTaiKetQua = Map.of();
    private boolean cacChiTietDaTai;

    public XetNghiemManHinh() {
        this(GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null
                ? CanLamSangCompositionRoot.createDefault() : CanLamSangCompositionRoot.createProduction());
    }
    // Tạo live
    public static XetNghiemManHinh createLive(PhienVongDoiDichVu lifecycle) {
        return new XetNghiemManHinh(CanLamSangCompositionRoot.createProduction(lifecycle),
                XetNghiemDuLieuNguon.create(true, lifecycle));
    }

    public XetNghiemManHinh(CanLamSangCompositionRoot.Services services) {
        this(services, XetNghiemDuLieuNguon.repository());
    }

    private XetNghiemManHinh(CanLamSangCompositionRoot.Services services, XetNghiemRepository specimens) {
        this(services, specimens, vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(
                UngDungHandlerFactory.createXetNghiemHandler(specimens)));
    }

    XetNghiemManHinh(CanLamSangCompositionRoot.Services services, XetNghiemRepository specimens,
                    XetNghiemHandler handler) {
        super("lab", TIEU_DE, "");
        this.cacDichVuThanhVien = Objects.requireNonNull(services);
        this.cacBenhPham = Objects.requireNonNull(specimens);
        this.boXuLyHangDoi = Objects.requireNonNull(handler);
        this.boXuLyChiTiet = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(
                new ChiDinhCanLamSangHandler(services.serviceRepository()));
        giaoDien = new XetNghiemKetQuaBoCuc(this);
        installRenderers(); bindActions();
    }
    @Override public void doLayout() {
        if (giaoDien != null) giaoDien.resize(this);
        super.doLayout();
        if (giaoDien != null && daMoRong) giaoDien.splCanLamSangXetNghiemKetQuaTach.setDividerLocation(0);
    }

    // Gắn kết các thao tác
    private void bindActions() {
        giaoDien.btnCanLamSangXetNghiemKetQuaLamMoi.setToolTipText("Tải lại danh sách phiếu và chi tiết kết quả xét nghiệm từ CSDL (F5)");
        giaoDien.btnCanLamSangXetNghiemKetQuaLamMoi.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        giaoDien.btnCanLamSangXetNghiemKetQuaLamMoi.addActionListener(e -> refreshData("Đã làm mới dữ liệu xét nghiệm."));
        giaoDien.cmpCanLamSangXetNghiemKetQuaLoaiNgay.addActionListener(e -> refreshData());
        giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.addActionListener(e -> { if (!dangDoiCacBoLoc) locXetNghiemTheoBoLoc(); });
        giaoDien.chkCanLamSangXetNghiemKetQuaNgoaiTru.addActionListener(e -> locXetNghiemTheoBoLoc()); giaoDien.chkCanLamSangXetNghiemKetQuaNoiTru.addActionListener(e -> locXetNghiemTheoBoLoc());
        giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.addActionListener(e -> { if (!dangDoiCacBoLoc) locXetNghiemTheoBoLoc(); });
        giaoDien.thanhPhanTrangHangDoi.setOnPageChange((p, s) -> renderXetNghiemCurrentPage(daChonThanhVien == null ? null : daChonThanhVien.idChiDinh()));
        giaoDien.btnCanLamSangXetNghiemKetQuaXoa.addActionListener(e -> giaoDien.txtCanLamSangXetNghiemKetQuaTuKhoa.setText(""));
        giaoDien.txtCanLamSangXetNghiemKetQuaTuKhoa.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locXetNghiemTheoBoLoc(); }
            @Override public void removeUpdate(DocumentEvent e) { locXetNghiemTheoBoLoc(); }
            @Override public void changedUpdate(DocumentEvent e) { locXetNghiemTheoBoLoc(); }
        });
        giaoDien.btnCanLamSangXetNghiemKetQuaTimKiem.addActionListener(e -> { giaoDien.txtCanLamSangXetNghiemKetQuaTuKhoa.requestFocusInWindow(); giaoDien.txtCanLamSangXetNghiemKetQuaTuKhoa.selectAll(); });
        giaoDien.tblCanLamSangXetNghiemKetQuaHangDoi.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !dangDienHangDoi) {
                int dong = giaoDien.tblCanLamSangXetNghiemKetQuaHangDoi.getSelectedRow(); selectXetNghiemChiDinh(dong < 0 || dong >= daLoc.size() ? null : daLoc.get(dong));
            }
        });
        giaoDien.btnCanLamSangXetNghiemKetQuaLuu.setToolTipText("Lưu kết quả và kết luận đang nhập trên bảng vào CSDL");
        giaoDien.btnCanLamSangXetNghiemKetQuaLuu.addActionListener(e -> saveXetNghiemBanNhapHoacKetQua(false));
        giaoDien.btnCanLamSangXetNghiemKetQuaThucHien.addActionListener(e -> startExecution());
        giaoDien.btnCanLamSangXetNghiemKetQuaCauHinhCLS.addActionListener(e -> openXetNghiemCauHinhKetQua());
        giaoDien.btnCanLamSangXetNghiemKetQuaHuyThucHien.addActionListener(e -> cancelXetNghiemTacVuThucHien());
        giaoDien.btnCanLamSangXetNghiemKetQuaDuyetKetQua.addActionListener(e -> approveXetNghiemKetQua());
        giaoDien.btnCanLamSangXetNghiemKetQuaHuyDuyet.addActionListener(e -> unapproveOrRecallAction());
        giaoDien.btnCanLamSangXetNghiemKetQuaTraKetQua.addActionListener(e -> releaseResultsAction());
        giaoDien.btnCanLamSangXetNghiemKetQuaInKetQua3.addActionListener(e -> printXetNghiemKetQua());
        giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    if (giaoDien.isExecutingMode()) {
                        openXetNghiemNhapKetQua();
                    } else if (daChonThanhVien != null && daChonThanhVien.statusEnum().isSampleCollectedWaitingExec()) {
                        startExecution();
                    }
                }
            }
        });
        giaoDien.btnCanLamSangXetNghiemKetQuaPhongDen.addActionListener(e -> {
            daMoRong = !daMoRong; giaoDien.splCanLamSangXetNghiemKetQuaTach.getLeftComponent().setVisible(!daMoRong);
            giaoDien.btnCanLamSangXetNghiemKetQuaPhongDen.setText(daMoRong ? "Thu Nhỏ" : "Phóng To"); revalidate();
        });
        giaoDien.btnCanLamSangXetNghiemKetQuaIn.addActionListener(e -> printXetNghiemKetQua());
        giaoDien.btnCanLamSangXetNghiemKetQuaLichSu.addActionListener(e -> openXetNghiemLichSu(false)); giaoDien.btnCanLamSangXetNghiemKetQuaBieuDo.addActionListener(e -> openXetNghiemLichSu(true));
        giaoDien.btnCanLamSangXetNghiemKetQuaTuyChon.addActionListener(e -> openXetNghiemTuyChonLoc(giaoDien.btnCanLamSangXetNghiemKetQuaTuyChon));
        var moNgayCuaSoBatLen = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openXetNghiemChonKhoangNgay(giaoDien.pnlCanLamSangXetNghiemKetQuaKhoangNgay); }
        };
        giaoDien.pnlCanLamSangXetNghiemKetQuaKhoangNgay.addMouseListener(moNgayCuaSoBatLen);
        giaoDien.lblCanLamSangXetNghiemKetQuaNgayKhoang.addMouseListener(moNgayCuaSoBatLen);
        updateDateRangeBanner();

        JPopupMenu pumCanLamSangXetNghiemTrinhDon2 = new JPopupMenu();
        JMenuItem mniCanLamSangXetNghiemPhieuHomNay = new JMenuItem("Phiếu hôm nay"); mniCanLamSangXetNghiemPhieuHomNay.addActionListener(e -> datXetNghiemKhoangNgay(LocalDate.now(MUI_GIO), LocalDate.now(MUI_GIO)));
        JMenuItem mniCanLamSangXetNghiemPhieu7NgayGanNgay = new JMenuItem("Phiếu 7 ngày gần đây"); mniCanLamSangXetNghiemPhieu7NgayGanNgay.addActionListener(e -> datXetNghiemKhoangNgay(LocalDate.now(MUI_GIO).minusDays(6), LocalDate.now(MUI_GIO)));
        JMenuItem mniCanLamSangXetNghiemPhieu30NgayGanNgay = new JMenuItem("Phiếu 30 ngày gần đây"); mniCanLamSangXetNghiemPhieu30NgayGanNgay.addActionListener(e -> datXetNghiemKhoangNgay(LocalDate.now(MUI_GIO).minusDays(29), LocalDate.now(MUI_GIO)));
        JMenuItem mniCanLamSangXetNghiemChonKhoangNgay2 = new JMenuItem("Chọn khoảng ngày..."); mniCanLamSangXetNghiemChonKhoangNgay2.addActionListener(e -> chooseDates());
        pumCanLamSangXetNghiemTrinhDon2.add(mniCanLamSangXetNghiemPhieuHomNay); pumCanLamSangXetNghiemTrinhDon2.add(mniCanLamSangXetNghiemPhieu7NgayGanNgay); pumCanLamSangXetNghiemTrinhDon2.add(mniCanLamSangXetNghiemPhieu30NgayGanNgay); pumCanLamSangXetNghiemTrinhDon2.add(mniCanLamSangXetNghiemChonKhoangNgay2);
        giaoDien.btnCanLamSangXetNghiemKetQuaTrinhDon.addActionListener(e -> pumCanLamSangXetNghiemTrinhDon2.show(giaoDien.btnCanLamSangXetNghiemKetQuaTrinhDon, 0, giaoDien.btnCanLamSangXetNghiemKetQuaTrinhDon.getHeight()));
        shortcut("F3", "print", this::printXetNghiemKetQua); shortcut("F5", "reload", this::refreshData);
        shortcut("control F", "find", () -> giaoDien.txtCanLamSangXetNghiemKetQuaTuKhoa.requestFocusInWindow());
    }
    // Xử lý phím tắt
    private void shortcut(String key, String name, Runnable task) {
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key), name);
        getActionMap().put(name, new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { task.run(); } });
    }
    // Hiển thị popup Tùy Chọn lọc phiếu Xét Nghiệm đồng bộ Khám Bệnh / Thu Ngân / Lấy Mẫu
    private void openXetNghiemTuyChonLoc(Component invoker) {
        JPopupMenu pumCanLamSangXetNghiemTrinhDon3 = new JPopupMenu();
        int hienTaiTrangThaiChiSo = Math.max(0, giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.getSelectedIndex());

        JMenuItem mniCanLamSangXetNghiemTrangThaiXetNghiem = new JMenuItem("Trạng thái xét nghiệm");
        mniCanLamSangXetNghiemTrangThaiXetNghiem.setEnabled(false);
        mniCanLamSangXetNghiemTrangThaiXetNghiem.setFont(UngDungPhongChu.NHO_DAM);
        pumCanLamSangXetNghiemTrinhDon3.add(mniCanLamSangXetNghiemTrangThaiXetNghiem);

        ButtonGroup nhomTrangThai = new ButtonGroup();
        String[] trangThaiCacNhan = {
                "Tất cả phiếu",
                "Đã lấy mẫu (Chờ thực hiện)",
                "Đang thực hiện",
                "Đã duyệt kết quả",
                "Đã trả kết quả",
                "Đã hủy"
        };
        for (int i = 0; i < trangThaiCacNhan.length; i++) {
            final int idx = i;
            JRadioButtonMenuItem mniCanLamSangXetNghiemPhanTu2 = new JRadioButtonMenuItem(trangThaiCacNhan[i], hienTaiTrangThaiChiSo == idx);
            mniCanLamSangXetNghiemPhanTu2.setFont(UngDungPhongChu.NHO);
            mniCanLamSangXetNghiemPhanTu2.addActionListener(e -> {
                if (idx < giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.getItemCount()) giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.setSelectedIndex(idx);
                else locXetNghiemTheoBoLoc();
            });
            nhomTrangThai.add(mniCanLamSangXetNghiemPhanTu2);
            pumCanLamSangXetNghiemTrinhDon3.add(mniCanLamSangXetNghiemPhanTu2);
        }

        pumCanLamSangXetNghiemTrinhDon3.addSeparator();
        JMenuItem mniCanLamSangXetNghiemDoiTuong = new JMenuItem("Đối tượng");
        mniCanLamSangXetNghiemDoiTuong.setEnabled(false);
        mniCanLamSangXetNghiemDoiTuong.setFont(UngDungPhongChu.NHO_DAM);
        pumCanLamSangXetNghiemTrinhDon3.add(mniCanLamSangXetNghiemDoiTuong);

        ButtonGroup nhomDoiTuong = new ButtonGroup();
        String[][] tuyChonDoiTuong = {
                {"Tất cả đối tượng", "ALL"},
                {"BHYT", "BHYT"},
                {"Viện phí", "VP"}
        };
        for (String[] opt : tuyChonDoiTuong) {
            JRadioButtonMenuItem mniCanLamSangXetNghiemPhanTu = new JRadioButtonMenuItem(opt[0], opt[1].equals(doiTuongBoLocCheDo));
            mniCanLamSangXetNghiemPhanTu.setFont(UngDungPhongChu.NHO);
            mniCanLamSangXetNghiemPhanTu.addActionListener(e -> {
                doiTuongBoLocCheDo = opt[1];
                locXetNghiemTheoBoLoc();
            });
            nhomDoiTuong.add(mniCanLamSangXetNghiemPhanTu);
            pumCanLamSangXetNghiemTrinhDon3.add(mniCanLamSangXetNghiemPhanTu);
        }

        pumCanLamSangXetNghiemTrinhDon3.addSeparator();
        JMenuItem mniCanLamSangXetNghiemDatLaiBoLocMac = new JMenuItem("Đặt lại bộ lọc (Mặc định)");
        mniCanLamSangXetNghiemDatLaiBoLocMac.setFont(UngDungPhongChu.NHO_DAM);
        mniCanLamSangXetNghiemDatLaiBoLocMac.addActionListener(e -> {
            doiTuongBoLocCheDo = "ALL";
            dangDoiCacBoLoc = true;
            giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.setSelectedIndex(0);
            giaoDien.chkCanLamSangXetNghiemKetQuaNgoaiTru.setSelected(true);
            giaoDien.chkCanLamSangXetNghiemKetQuaNoiTru.setSelected(true);
            if (giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.getItemCount() > 0) giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.setSelectedIndex(0);
            dangDoiCacBoLoc = false;
            giaoDien.txtCanLamSangXetNghiemKetQuaTuKhoa.setText("");
            locXetNghiemTheoBoLoc();
        });
        pumCanLamSangXetNghiemTrinhDon3.add(mniCanLamSangXetNghiemDatLaiBoLocMac);

        pumCanLamSangXetNghiemTrinhDon3.show(invoker, 0, invoker.getHeight());
    }

    // Hiển thị menu chọn nhanh khoảng ngày xét nghiệm
    private void openXetNghiemChonKhoangNgay(Component invoker) {
        JPopupMenu pumCanLamSangXetNghiemTrinhDon = new JPopupMenu();
        LocalDate hienTai = LocalDate.now(MUI_GIO);
        JMenuItem mniCanLamSangXetNghiemHomNay = new JMenuItem("Hôm nay (" + hienTai.format(NGAN_DAY) + ")");
        mniCanLamSangXetNghiemHomNay.addActionListener(e -> datXetNghiemKhoangNgay(hienTai, hienTai));
        JMenuItem mniCanLamSangXetNghiem7NgayGanNgay = new JMenuItem("7 ngày gần đây");
        mniCanLamSangXetNghiem7NgayGanNgay.addActionListener(e -> datXetNghiemKhoangNgay(hienTai.minusDays(6), hienTai));
        JMenuItem mniCanLamSangXetNghiem30NgayGanNgay = new JMenuItem("30 ngày gần đây");
        mniCanLamSangXetNghiem30NgayGanNgay.addActionListener(e -> datXetNghiemKhoangNgay(hienTai.minusDays(29), hienTai));
        JMenuItem mniCanLamSangXetNghiemChonKhoangNgay = new JMenuItem("Chọn khoảng ngày...");
        mniCanLamSangXetNghiemChonKhoangNgay.addActionListener(e -> chooseDates());
        pumCanLamSangXetNghiemTrinhDon.add(mniCanLamSangXetNghiemHomNay);
        pumCanLamSangXetNghiemTrinhDon.add(mniCanLamSangXetNghiem7NgayGanNgay);
        pumCanLamSangXetNghiemTrinhDon.add(mniCanLamSangXetNghiem30NgayGanNgay);
        pumCanLamSangXetNghiemTrinhDon.addSeparator();
        pumCanLamSangXetNghiemTrinhDon.add(mniCanLamSangXetNghiemChonKhoangNgay);
        pumCanLamSangXetNghiemTrinhDon.show(invoker, 0, invoker.getHeight());
    }

    // Cập nhật dải ngày và đếm số phiếu BH/VP
    private void updateDateRangeBanner() {
        long bh = daLoc.stream().filter(PhieuXetNghiem::isBhyt).count();
        long vp = daLoc.size() - bh;
        giaoDien.lblCanLamSangXetNghiemKetQuaNgayKhoang.setText(tuThanhVien.format(NGAN_DAY) + " >> " + denThanhVien.format(NGAN_DAY) + " - BH(" + bh + ") VP(" + vp + ")");
    }

    // Gán ngày khoảng thời gian
    public void datXetNghiemKhoangNgay(LocalDate from, LocalDate to) {
        this.tuThanhVien = Objects.requireNonNull(from); this.denThanhVien = Objects.requireNonNull(to);
        if (from.isAfter(to)) { this.tuThanhVien = to; this.denThanhVien = from; }
        updateDateRangeBanner();
        refreshData();
    }
    // Chọn các ngày
    private void chooseDates() {
        JTextField txtCanLamSangXetNghiemBatDau = new JTextField(tuThanhVien.toString()), txtCanLamSangXetNghiemKetThuc = new JTextField(denThanhVien.toString());
        JPanel pnlCanLamSangXetNghiemNoiDung = new JPanel(new GridLayout(2, 2, 6, 6));
        pnlCanLamSangXetNghiemNoiDung.add(new JLabel("Từ ngày (yyyy-MM-dd)")); pnlCanLamSangXetNghiemNoiDung.add(txtCanLamSangXetNghiemBatDau); pnlCanLamSangXetNghiemNoiDung.add(new JLabel("Đến ngày (yyyy-MM-dd)")); pnlCanLamSangXetNghiemNoiDung.add(txtCanLamSangXetNghiemKetThuc);
        if (JOptionPane.showConfirmDialog(this, pnlCanLamSangXetNghiemNoiDung, "Khoảng ngày xét nghiệm", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try { datXetNghiemKhoangNgay(LocalDate.parse(txtCanLamSangXetNghiemBatDau.getText().trim()), LocalDate.parse(txtCanLamSangXetNghiemKetThuc.getText().trim())); }
            catch (DateTimeException ex) { giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Ngày không hợp lệ. Nhập theo định dạng yyyy-MM-dd."); }
        }
    }
    @Override public void refreshData() {
        refreshData(" ");
    }

    // Chi nhan ket qua cua khoang ngay va phien dang duoc chon.
    private void refreshData(String feedback) {
        long lanTai = ++lanTaiHangDoi;
        if (boTai != null) boTai.cancel(true);
        boTai = null;
        if (boTaiLichSu != null) boTaiLichSu.cancel(true);
        boTaiLichSu = null;
        if (chiTietBoTai != null) chiTietBoTai.cancel(true);
        chiTietBoTai = null; cacChiTietDaTai = false; phienBanLuaChon++;
        if (giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.isEditing() && giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getCellEditor() != null)
            giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getCellEditor().cancelCellEditing();
        giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaLuu.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaDuyetKetQua.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaCauHinhCLS.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaIn.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaInKetQua3.setEnabled(false);
        dangTaiThanhVien = false;
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        if (nguoiThucHien == null || !nguoiThucHien.isValid()) {
            giaoDien.btnCanLamSangXetNghiemKetQuaLamMoi.setEnabled(true);
            cacChiDinhThanhVien.clear(); locXetNghiemTheoBoLoc(); return;
        }
        dangTaiThanhVien = true;
        giaoDien.btnCanLamSangXetNghiemKetQuaLamMoi.setEnabled(false);
        giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Đang tải phiếu xét nghiệm...");
        LocalDate batDau = tuThanhVien, ketThuc = denThanhVien;
        int loaiNgay = giaoDien.cmpCanLamSangXetNghiemKetQuaLoaiNgay.getSelectedIndex();
        boTai = new SwingWorker<>() {
            @Override protected List<PhieuXetNghiem> doInBackground() {
                return boXuLyHangDoi.getMauDaThuChoXetNghiem(nguoiThucHien, batDau, ketThuc, loaiNgay);
            }
            @Override protected void done() {
                if (isCancelled() || lanTai != lanTaiHangDoi) return;
                try {
                    var cacPhieu = get();
                    cacChiDinhThanhVien.clear();
                    if (nguoiThucHien.equals(KhamBenhPhienNguCanh.current())) cacChiDinhThanhVien.addAll(cacPhieu);
                    dangTaiThanhVien = false;
                    updateXetNghiemDanhSachPhong(); locXetNghiemTheoBoLoc();
                    giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText(feedback);
                } catch (CancellationException ex) {
                    // Yeu cau da duoc thay the.
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    cacChiDinhThanhVien.clear(); locXetNghiemTheoBoLoc();
                    giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Không tải được phiếu xét nghiệm. Nhấn F5 để thử lại.");
                } finally {
                    if (boTai == this) {
                        boTai = null; dangTaiThanhVien = false;
                        giaoDien.btnCanLamSangXetNghiemKetQuaLamMoi.setEnabled(true);
                    }
                }
            }
        }; boTai.execute();
    }
    // Cập nhật các phòng khám
    private void updateXetNghiemDanhSachPhong() {
        dangDoiCacBoLoc = true;
        Object phong = giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.getSelectedItem();
        giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.removeAllItems(); giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.addItem("(Tất cả phòng xét nghiệm)");
        cacChiDinhThanhVien.stream().map(PhieuXetNghiem::tenPhong).filter(s -> !s.isBlank()).distinct().sorted().forEach(giaoDien.cmpCanLamSangXetNghiemKetQuaPhong::addItem);
        if (phong != null) for (int i = 0; i < giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.getItemCount(); i++) if (phong.equals(giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.getItemAt(i))) giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.setSelectedIndex(i);
        dangDoiCacBoLoc = false;
    }
    // Lọc danh sách theo các điều kiện đang chọn
    private void locXetNghiemTheoBoLoc() {
        Integer id = daChonThanhVien == null ? null : daChonThanhVien.idChiDinh();
        String keyword = giaoDien.txtCanLamSangXetNghiemKetQuaTuKhoa.getText().strip().toLowerCase(Locale.ROOT);
        tatCaDaLoc.clear();
        int tongDaThu = 0;
        for (var phanTu : cacChiDinhThanhVien) {
            TrangThaiChiDinhDichVu st = phanTu.statusEnum();
            if (!st.isVisibleInLabWorkspace()) continue;
            tongDaThu++;
            if (phanTu.isInpatient() ? !giaoDien.chkCanLamSangXetNghiemKetQuaNoiTru.isSelected() : !giaoDien.chkCanLamSangXetNghiemKetQuaNgoaiTru.isSelected()) continue;
            if ("BHYT".equals(doiTuongBoLocCheDo) && !phanTu.isBhyt()) continue;
            if ("VP".equals(doiTuongBoLocCheDo) && phanTu.isBhyt()) continue;
            int trangThai = giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.getSelectedIndex();
            if (trangThai == 1 && !st.isSampleCollectedWaitingExec()) continue;
            if (trangThai == 2 && !st.isExecuting()) continue;
            if (trangThai == 3 && !st.isApproved()) continue;
            if (trangThai == 4 && !st.isResultReleased()) continue;
            if (trangThai == 5 && !st.isCancelled()) continue;
            if (giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.getSelectedIndex() > 0 && !phanTu.tenPhong().equals(giaoDien.cmpCanLamSangXetNghiemKetQuaPhong.getSelectedItem())) continue;
            if (!(phanTu.tenBenhNhan()+" "+phanTu.maBenhNhan()+" "+phanTu.maVach()+" "+phanTu.maChiDinh()).toLowerCase(Locale.ROOT).contains(keyword)) continue;
            tatCaDaLoc.add(phanTu);
        }
        dangDoiCacBoLoc = true;
        int trangThai = Math.max(0, Math.min(5, giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.getSelectedIndex()));
        giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.setModel(new DefaultComboBoxModel<>(new String[]{
                "(Tất cả phiếu) - " + tongDaThu,
                TrangThaiChiDinhDichVu.DA_LAY_MAU.getDescription(),
                TrangThaiChiDinhDichVu.DANG_THUC_HIEN.getDescription(),
                TrangThaiChiDinhDichVu.DA_DUYET_KET_QUA.getDescription(),
                TrangThaiChiDinhDichVu.DA_CO_KET_QUA.getDescription(),
                TrangThaiChiDinhDichVu.DA_HUY.getDescription()
        }));
        giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.setSelectedIndex(trangThai); dangDoiCacBoLoc = false;
        String tieuDeNgan = switch (trangThai) {
            case 1 -> "Chờ thực hiện";
            case 2 -> "Đang thực hiện";
            case 3 -> "Đã duyệt KQ";
            case 4 -> "Đã trả KQ";
            case 5 -> "Đã hủy";
            default -> "Tất cả phiếu";
        };
        giaoDien.lblCanLamSangXetNghiemKetQuaTatCaPhieu0.setText(tieuDeNgan + " (" + tatCaDaLoc.size() + ")");
        updateDateRangeBanner();
        giaoDien.thanhPhanTrangHangDoi.update(giaoDien.thanhPhanTrangHangDoi.getPageIndex(), giaoDien.thanhPhanTrangHangDoi.getPageSize(), tatCaDaLoc.size());
        renderXetNghiemCurrentPage(id);
    }

    private void renderXetNghiemCurrentPage(Integer id) {
        daLoc.clear();
        daLoc.addAll(vn.clinicmanagement.desktop.core.components.ThanhPhanTrang.slice(
                tatCaDaLoc, giaoDien.thanhPhanTrangHangDoi.getPageIndex(), giaoDien.thanhPhanTrangHangDoi.getPageSize()));
        int offset = giaoDien.thanhPhanTrangHangDoi.getOffset();
        dangDienHangDoi = true;
        try {
            giaoDien.moHinhHangDoiThanhVien.setRowCount(0); int chiSoDangChon = -1;
            for (int i=0; i<daLoc.size(); i++) {
                var phanTu = daLoc.get(i); giaoDien.moHinhHangDoiThanhVien.addRow(new Object[]{phanTu, phanTu.maVach(), phanTu, phanTu.soThuTu() > 0 ? phanTu.soThuTu() : (offset + i + 1)});
                if (Objects.equals(id, phanTu.idChiDinh())) chiSoDangChon = i;
            }
            giaoDien.tblCanLamSangXetNghiemKetQuaHangDoi.clearSelection();
            if (!daLoc.isEmpty()) {
                int dich = Math.max(0, chiSoDangChon);
                giaoDien.tblCanLamSangXetNghiemKetQuaHangDoi.setRowSelectionInterval(dich, dich);
            }
        } finally { dangDienHangDoi = false; }
        int dong = giaoDien.tblCanLamSangXetNghiemKetQuaHangDoi.getSelectedRow();
        selectXetNghiemChiDinh(dong >= 0 && dong < daLoc.size() ? daLoc.get(dong) : null);
    }
    // Chọn chỉ định
    private void selectXetNghiemChiDinh(PhieuXetNghiem item) {
        var auth = KhamBenhPhienNguCanh.current();
        if (item != null && Objects.equals(item, daChonThanhVien) && Objects.equals(auth, nguCanhChiTiet)
                && (cacChiTietDaTai || chiTietBoTai != null && !chiTietBoTai.isDone())) return;
        nguCanhChiTiet = auth;
        daChonThanhVien = item; long phienBan = ++phienBanLuaChon;
        cacChiTietDaTai = false;
        thucHienCaiDat = Map.of(); cacChiTietDaTaiKetQua = Map.of();
        if (boTaiLichSu != null) boTaiLichSu.cancel(true);
        boTaiLichSu = null;
        if (chiTietBoTai != null) chiTietBoTai.cancel(true);
        chiTietBoTai = null;
        for (JLabel lblCanLamSangXetNghiemThongTin : List.of(giaoDien.lblCanLamSangXetNghiemKetQuaBenhNhan, giaoDien.lblCanLamSangXetNghiemKetQuaBaoHiem, giaoDien.lblCanLamSangXetNghiemKetQuaDiaChi, giaoDien.lblCanLamSangXetNghiemKetQuaLoaiBaoHiem, giaoDien.lblCanLamSangXetNghiemKetQuaTyLeBaoHiem, giaoDien.lblCanLamSangXetNghiemKetQuaMaChiDinhVien2,
                giaoDien.lblCanLamSangXetNghiemKetQuaMaThucHien, giaoDien.lblCanLamSangXetNghiemKetQuaMaVach, giaoDien.lblCanLamSangXetNghiemKetQuaChanDoan, giaoDien.lblCanLamSangXetNghiemKetQuaDaChiDinh, giaoDien.lblCanLamSangXetNghiemKetQuaDaThu, giaoDien.lblCanLamSangXetNghiemKetQuaDaThucHien)) lblCanLamSangXetNghiemThongTin.setText(" ");
        giaoDien.txtCanLamSangXetNghiemKetQuaKetLuan.setText("");
        giaoDien.moHinhKetQua.setRowCount(0);
        dongCacLienKet.clear();
        TrangThaiChiDinhDichVu st = item == null ? null : item.statusEnum();
        boolean hoatDong = st != null && !st.isCancelled();
        boolean laDangChoThucThi = hoatDong && st.isSampleCollectedWaitingExec();
        boolean isExecuting = hoatDong && st.isExecuting();
        boolean isApproved = hoatDong && st.isApproved();
        boolean isReleased = hoatDong && st.isResultReleased();
        giaoDien.setWorkflowStage(st);
        giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaLuu.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaThucHien.setEnabled(laDangChoThucThi);
        giaoDien.btnCanLamSangXetNghiemKetQuaCauHinhCLS.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaHuyThucHien.setEnabled(isExecuting);
        giaoDien.btnCanLamSangXetNghiemKetQuaDuyetKetQua.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaHuyDuyet.setEnabled(isApproved || isReleased);
        giaoDien.btnCanLamSangXetNghiemKetQuaTraKetQua.setEnabled(isApproved);
        giaoDien.btnCanLamSangXetNghiemKetQuaInKetQua3.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaIn.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaLichSu.setEnabled(item != null);
        giaoDien.btnCanLamSangXetNghiemKetQuaBieuDo.setEnabled(item != null);
        if (item == null) return;
        String tuoi = "";
        if (item.ngaySinh() != null) {
            long cacThang = java.time.temporal.ChronoUnit.MONTHS.between(item.ngaySinh(), LocalDate.now(MUI_GIO));
            tuoi = " | " + item.ngaySinh().getYear() + " (" + (cacThang < 72 ? cacThang + " tháng tuổi" : cacThang/12 + " tuổi") + ")";
        }
        String gioiTinh = "M".equals(item.gioiTinh()) ? "Nam" : "F".equals(item.gioiTinh()) ? "Nữ" : item.gioiTinh();
        giaoDien.lblCanLamSangXetNghiemKetQuaBenhNhan.setText(item.tenBenhNhan().toUpperCase(Locale.ROOT)+" | "+item.maBenhNhan()+tuoi+" | "+gioiTinh);
        giaoDien.lblCanLamSangXetNghiemKetQuaBaoHiem.setText("Mã VP : " + item.idLuotKham() + " | " + (item.soTheBHYT().isBlank() ? "Viện phí" : item.soTheBHYT())
                + (item.ngayHetHanBHYT() == null ? "" : " | Còn " + java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(MUI_GIO), item.ngayHetHanBHYT()) + " ngày"));
        giaoDien.lblCanLamSangXetNghiemKetQuaDiaChi.setText(item.diaChi()); giaoDien.lblCanLamSangXetNghiemKetQuaLoaiBaoHiem.setText(item.isBhyt() ? "BHYT" : "VP");
        giaoDien.lblCanLamSangXetNghiemKetQuaTyLeBaoHiem.setText(item.isBhyt() ? (item.tyLeBHYT() > 0 ? item.tyLeBHYT() : 80) + "%" : "");
        giaoDien.lblCanLamSangXetNghiemKetQuaMaChiDinhVien2.setText(item.maChiDinh());
        boolean coThucHien = isExecuting || isApproved || isReleased;
        giaoDien.lblCanLamSangXetNghiemKetQuaMaThucHien.setText(coThucHien ? formatExecutionCode(item) : " ");
        giaoDien.lblCanLamSangXetNghiemKetQuaMaVach.setText(item.maVach()); giaoDien.lblCanLamSangXetNghiemKetQuaChanDoan.setText(item.chanDoan().isBlank() ? "—" : item.chanDoan());
        String ordBy = item.tenNguoiChiDinh().isBlank() ? "Quản Trị Hệ Thống" : item.tenNguoiChiDinh();
        String gioChiDinh = item.thoiDiemChiDinh() == null ? "" : THOI_GIAN.format(item.thoiDiemChiDinh());
        giaoDien.lblCanLamSangXetNghiemKetQuaDaChiDinh.setText("<html>" + html(ordBy)
                + (gioChiDinh.isEmpty() ? "" : " CĐ lúc <b>" + html(gioChiDinh) + " (YL: " + html(gioChiDinh) + ")</b>")
                + " tại " + html(item.tenKhoa()) + "</html>");
        String boThu = item.tenNguoiThuMau() != null && !item.tenNguoiThuMau().isBlank()
                ? item.tenNguoiThuMau() : (item.tenNguoiThucHien().isBlank() ? ordBy : item.tenNguoiThucHien());
        String thuViTri = item.noiLayMau() != null && !item.noiLayMau().isBlank() ? item.noiLayMau() : item.tenPhong();
        LocalDateTime thoiGianCot = item.thoiDiemThuMau() != null ? item.thoiDiemThuMau() : item.thoiDiemChiDinh();
        giaoDien.lblCanLamSangXetNghiemKetQuaDaThu.setText(thoiGianCot == null ? " "
                : "<html>" + html(boThu) + " lấy mẫu lúc <b>" + html(THOI_GIAN.format(thoiGianCot)) + "</b> tại " + html(thuViTri) + "</html>");
        String nhomTren = (item.tenNhomXetNghiem() != null && !item.tenNhomXetNghiem().isBlank()
                ? item.tenNhomXetNghiem() : "HÓA SINH").toUpperCase(Locale.ROOT);
        String nguoiThucHien2 = !item.tenNguoiThucHien().isBlank() ? item.tenNguoiThucHien() : boThu;
        LocalDateTime thoiGianThucThi = item.thoiDiemCoKetQua() != null ? item.thoiDiemCoKetQua()
                : (item.thoiDiemKetThucLayMau() != null ? item.thoiDiemKetThucLayMau() : (thoiGianCot != null ? thoiGianCot : LocalDateTime.now(MUI_GIO)));
        if (isReleased) {
            giaoDien.lblCanLamSangXetNghiemKetQuaDaThucHien.setText("<html>" + html(nguoiThucHien2) + " trả kết quả lúc <b>" + html(THOI_GIAN.format(thoiGianThucThi))
                    + "</b> tại XÉT NGHIỆM " + html(nhomTren) + "</html>");
        } else if (isApproved) {
            giaoDien.lblCanLamSangXetNghiemKetQuaDaThucHien.setText("<html>" + html(nguoiThucHien2) + " duyệt kết quả lúc <b>" + html(THOI_GIAN.format(thoiGianThucThi))
                    + "</b> tại XÉT NGHIỆM " + html(nhomTren) + "</html>");
        } else if (isExecuting) {
            giaoDien.lblCanLamSangXetNghiemKetQuaDaThucHien.setText("<html>" + html(nguoiThucHien2) + " thực hiện lúc <b>" + html(THOI_GIAN.format(thoiGianThucThi))
                    + "</b> tại XÉT NGHIỆM " + html(nhomTren) + "</html>");
        } else {
            giaoDien.lblCanLamSangXetNghiemKetQuaDaThucHien.setText(" ");
        }
        giaoDien.txtCanLamSangXetNghiemKetQuaKetLuan.setText(Objects.toString(item.ketLuanDangChu(), ""));
        giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Phiếu " + item.maChiDinh() + " | Barcode: " + item.maVach() + " | Trạng thái: " + st.getDescription());
        populateResults(item, Map.of());
        if (dangTaiThanhVien || auth == null || !auth.isValid()) return;
        chiTietBoTai = new SwingWorker<>() {
            @Override protected ResultDetails doInBackground() {
                Map<Integer, List<ChiTietKetQuaXetNghiem>> anhXa = new LinkedHashMap<>();
                Map<Integer, ThietLapThucHienDichVu> caiDat = new LinkedHashMap<>();
                List<PhieuXetNghiem.DongXetNghiem> tests = item.xetNghiem() != null && !item.xetNghiem().isEmpty()
                        ? item.xetNghiem()
                        : List.of(new PhieuXetNghiem.DongXetNghiem(item.idChiDinh(), "", item.tenDichVu(),
                                item.soLuong(), item.loaiBenhPham(), item.ghiChu(), item.statusEnum(),
                                item.ketQuaDangChu(), item.ketLuanDangChu(), item.thoiDiemCoKetQua(), item.tenNguoiThucHien()));
                var cacChiTiet = boXuLyChiTiet.getChiTietXetNghiem(tests.stream().map(t -> t.idChiDinh()).toList(), auth);
                cacChiTiet.forEach((id, chiTiet) -> {
                    anhXa.put(id, chiTiet.cacChiSo()); caiDat.put(id, chiTiet.cauHinh());
                });
                return new ResultDetails(anhXa, caiDat);
            }
            @Override protected void done() {
                if (isCancelled() || phienBan != phienBanLuaChon || !Objects.equals(auth, KhamBenhPhienNguCanh.current())) {
                    if (chiTietBoTai == this) chiTietBoTai = null;
                    return;
                }
                try {
                    var cacChiTiet = get();
                    thucHienCaiDat = cacChiTiet.settings();
                    cacChiTietDaTaiKetQua = cacChiTiet.rows();
                    populateResults(item, cacChiTiet.rows());
                    cacChiTietDaTai = true;
                    giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.setEnabled(true);
                    giaoDien.btnCanLamSangXetNghiemKetQuaLuu.setEnabled(isExecuting);
                    giaoDien.btnCanLamSangXetNghiemKetQuaDuyetKetQua.setEnabled(isExecuting);
                    giaoDien.btnCanLamSangXetNghiemKetQuaCauHinhCLS.setEnabled(true);
                    giaoDien.btnCanLamSangXetNghiemKetQuaIn.setEnabled(canPrintResult());
                    giaoDien.btnCanLamSangXetNghiemKetQuaInKetQua3.setEnabled(isReleased && canPrintResult());
                }
                catch (Exception ex) { giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Không tải được chi tiết kết quả. Nhấn F5 để thử lại."); }
                finally { if (chiTietBoTai == this) chiTietBoTai = null; }
            }
        }; chiTietBoTai.execute();
    }

    // Định dạng execution mã
    private static String formatExecutionCode(PhieuXetNghiem item) {
        String grp = Objects.toString(item.tenNhomXetNghiem(), "").toLowerCase(Locale.ROOT);
        String tienTo = "xnhs";
        if (grp.contains("huyết") || grp.contains("máu")) tienTo = "xnhh";
        else if (grp.contains("nước tiểu")) tienTo = "xnnt";
        else if (grp.contains("miễn dịch")) tienTo = "xnmd";
        else if (grp.contains("vi sinh")) tienTo = "xnvs";
        String dayPhan = (item.thoiDiemChiDinh() != null ? item.thoiDiemChiDinh().toLocalDate() : LocalDate.now(MUI_GIO))
                .format(DateTimeFormatter.ofPattern("yyMMdd"));
        int hauTo = Math.max(1, item.idChiDinh() % 100);
        return tienTo + dayPhan + "." + hauTo;
    }

    // Đổ dữ liệu vào các kết quả
    private void populateResults(PhieuXetNghiem item, Map<Integer, List<ChiTietKetQuaXetNghiem>> detailsByOrder) {
        if (giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.isEditing() && giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getCellEditor() != null) {
            giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getCellEditor().cancelCellEditing();
        }
        giaoDien.moHinhKetQua.setRowCount(0);
        dongCacLienKet.clear();
        String tieuDeNhom = item.tenNhomXetNghiem() != null && !item.tenNhomXetNghiem().isBlank()
                ? item.tenNhomXetNghiem()
                : (item.loaiBenhPham().isBlank() ? "Hóa sinh" : item.loaiBenhPham());
        giaoDien.moHinhKetQua.addRow(new Object[]{"1. " + tieuDeNhom, "", "", "", "", "", "", ""});
        dongCacLienKet.add(null);

        List<PhieuXetNghiem.DongXetNghiem> tests = item.xetNghiem() != null && !item.xetNghiem().isEmpty()
                ? item.xetNghiem()
                : List.of(new PhieuXetNghiem.DongXetNghiem(item.idChiDinh(), "", item.tenDichVu(),
                        item.soLuong(), item.loaiBenhPham(), item.ghiChu(), item.statusEnum(),
                        item.ketQuaDangChu(), item.ketLuanDangChu(), item.thoiDiemCoKetQua(), item.tenNguoiThucHien()));

        TrangThaiChiDinhDichVu chiDinhTrangThai = item.statusEnum();
        for (var test : tests) {
            List<ChiTietKetQuaXetNghiem> cacChiTiet = detailsByOrder != null
                    ? detailsByOrder.getOrDefault(test.idChiDinh(), List.of()) : List.of();
            String qty = test.soLuong() != null ? test.soLuong().stripTrailingZeros().toPlainString() : "1";
            String tieuChuan = test.loaiBenhPham() != null && !test.loaiBenhPham().isBlank()
                    ? test.loaiBenhPham() : item.loaiBenhPham();
            String perf = (chiDinhTrangThai.isResultReleased() || chiDinhTrangThai.isApproved())
                    ? (!test.tenNguoiThucHien().isBlank() ? test.tenNguoiThucHien() : item.tenNguoiThucHien())
                    : "";
            String ma = test.maDichVu() != null && !test.maDichVu().isBlank()
                    ? test.maDichVu() : ("XN-" + test.idChiDinh());

            if (cacChiTiet.isEmpty()) {
                var caiDat = thucHienCaiDat.getOrDefault(test.idChiDinh(), ThietLapThucHienDichVu.MAC_DINH);
                String donVi = test.ketQuaDangChu() == null || test.ketQuaDangChu().isBlank() ? caiDat.donViXetNghiem() : "";
                String ghiChuHoacKetLuan = test.ketLuanDangChu() != null && !test.ketLuanDangChu().isBlank()
                        ? test.ketLuanDangChu() : Objects.toString(test.ghiChu(), "");
                giaoDien.moHinhKetQua.addRow(new Object[]{
                        test.tenDichVu(),
                        qty,
                        Objects.toString(test.ketQuaDangChu(), ""),
                        donVi,
                        tieuChuan,
                        ghiChuHoacKetLuan,
                        perf,
                        ma
                });
                dongCacLienKet.add(new ResultRowBinding(test, null));
            } else {
                for (var dongChiTiet : cacChiTiet) {
                    String tenHienThi = cacChiTiet.size() > 1
                            ? dongChiTiet.getTenChiSo()
                            : (dongChiTiet.getTenChiSo() != null && !dongChiTiet.getTenChiSo().isBlank() ? dongChiTiet.getTenChiSo() : test.tenDichVu());
                    String donVi = Objects.toString(dongChiTiet.getDonViDo(), "");
                    String ghiChuDanhGia = formatDetailNote(dongChiTiet);
                    giaoDien.moHinhKetQua.addRow(new Object[]{
                            tenHienThi,
                            qty,
                            Objects.toString(dongChiTiet.getGiaTri(), ""),
                            donVi,
                            tieuChuan,
                            ghiChuDanhGia,
                            perf,
                            ma
                    });
                    dongCacLienKet.add(new ResultRowBinding(test, dongChiTiet));
                }
            }
        }
        giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.setRowHeight(0, 23);
        if (giaoDien.moHinhKetQua.getRowCount() > 1) {
            giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.setRowSelectionInterval(1, 1);
        }
    }

    // Định dạng chi tiết ghi chú
    private static String formatDetailNote(ChiTietKetQuaXetNghiem line) {
        String ref = Objects.toString(line.getKhoangThamChieu(), "").trim();
        String eval = Objects.toString(line.getDanhGia(), "").trim();
        if (!ref.isEmpty() && !eval.isEmpty() && !eval.contains(ref)) {
            return eval + " (CSBT: " + ref + ")";
        }
        return !eval.isEmpty() ? eval : ref;
    }



    // Bắt đầu execution
    private void startExecution() {
        if (daChonThanhVien == null || !daChonThanhVien.statusEnum().isSampleCollectedWaitingExec()) return;
        doiXetNghiemMauBenhPham((nguon, maLuotKham, maVach, maChiDinh, nguCanh) -> vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.createXetNghiemHandler(nguon)).markDangXetNghiem(maLuotKham, maVach, maChiDinh, nguCanh), "Đã bắt đầu thực hiện xét nghiệm.", 2);
    }

    // Hủy execution thao tác
    private void cancelXetNghiemTacVuThucHien() {
        if (daChonThanhVien == null || !daChonThanhVien.statusEnum().isExecuting()) return;
        if (giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.isEditing() && giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getCellEditor() != null) {
            giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getCellEditor().cancelCellEditing();
        }
        doiXetNghiemMauBenhPham((nguon, maLuotKham, maVach, maChiDinh, nguCanh) -> vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.createXetNghiemHandler(nguon)).cancelThucHienXetNghiem(maLuotKham, maVach, maChiDinh, nguCanh), "Đã đưa phiếu về trạng thái đã lấy mẫu.", 1);
    }

    // Hiển thị kết quả configuration
    private void openXetNghiemCauHinhKetQua() {
        if (!cacChiTietDaTai || daChonThanhVien == null) return;
        int dong = giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getSelectedRow();
        ResultRowBinding lienKet = dong >= 0 && dong < dongCacLienKet.size() ? dongCacLienKet.get(dong) : null;
        int maChiDinh = lienKet == null ? daChonThanhVien.idChiDinh() : lienKet.test().idChiDinh();
        KetQuaCanLamSangHopThoai.openCanLamSangCauHinhKetQua(this,
                thucHienCaiDat.getOrDefault(maChiDinh, ThietLapThucHienDichVu.MAC_DINH));
    }

    // Duyệt các kết quả thao tác
    private void approveXetNghiemKetQua() {
        saveXetNghiemBanNhapHoacKetQua(true);
    }

    // Lưu nháp hoặc các kết quả
    private void saveXetNghiemBanNhapHoacKetQua(boolean approveFinal) {
        if (!cacChiTietDaTai || daChonThanhVien == null || !daChonThanhVien.statusEnum().isExecuting()) return;
        if (giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.isEditing() && giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getCellEditor() != null) {
            giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getCellEditor().stopCellEditing();
        }
        Map<Integer, List<XetNghiemKetQuaMatHangDauVao>> cacPhanTuTheoChiDinh = new LinkedHashMap<>();
        Map<Integer, String> ghiChuTheoChiDinh = new LinkedHashMap<>();
        for (int r = 1; r < giaoDien.moHinhKetQua.getRowCount() && r < dongCacLienKet.size(); r++) {
            ResultRowBinding lienKet = dongCacLienKet.get(r);
            if (lienKet == null || lienKet.test() == null) continue;
            String chiBao = Objects.toString(giaoDien.moHinhKetQua.getValueAt(r, 0), "").trim();
            String val = Objects.toString(giaoDien.moHinhKetQua.getValueAt(r, 2), "").trim();
            String donVi = Objects.toString(giaoDien.moHinhKetQua.getValueAt(r, 3), "").trim();
            String ghiChu = Objects.toString(giaoDien.moHinhKetQua.getValueAt(r, 5), "").trim();
            if (!val.isEmpty()) {
                String ref = lienKet.detail() == null ? "" : Objects.toString(lienKet.detail().getKhoangThamChieu(), "");
                String eval = ghiChu;
                cacPhanTuTheoChiDinh.computeIfAbsent(lienKet.test().idChiDinh(), k -> new ArrayList<>())
                        .add(new XetNghiemKetQuaMatHangDauVao(chiBao, val, donVi, ref, eval));
                if (!ghiChu.isEmpty()) {
                    ghiChuTheoChiDinh.putIfAbsent(lienKet.test().idChiDinh(), ghiChu);
                }
            }
        }
        if (cacPhanTuTheoChiDinh.isEmpty()) {
            if (approveFinal && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this,
                        "Vui lòng nhập kết quả xét nghiệm vào ô Kết Quả trước khi duyệt.",
                        "Duyệt Kết Quả Xét Nghiệm", JOptionPane.WARNING_MESSAGE);
                return;
            }
            giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Nhập kết quả trước khi lưu tạm.");
            return;
        }
        PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.isValid()) {
            giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Phiên làm việc không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }
        String ketLuanDauVao = giaoDien.txtCanLamSangXetNghiemKetQuaKetLuan.getText() == null ? "" : giaoDien.txtCanLamSangXetNghiemKetQuaKetLuan.getText().trim();
        giaoDien.btnCanLamSangXetNghiemKetQuaLuu.setEnabled(false);
        giaoDien.btnCanLamSangXetNghiemKetQuaDuyetKetQua.setEnabled(false);
        giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText(approveFinal ? "Đang duyệt và trả kết quả xét nghiệm..." : "Đang lưu tạm kết quả xét nghiệm vào CSDL...");
        PhieuXetNghiem hienTaiChiDinh = daChonThanhVien;
        if (!approveFinal) {
            releaseXetNghiemKetQua(cacPhanTuTheoChiDinh,ghiChuTheoChiDinh,ketLuanDauVao,auth,hienTaiChiDinh,false,Map.of());
            return;
        }
        new SwingWorker<Map<Integer,List<CauHinh>>,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected Map<Integer,List<CauHinh>> doInBackground(){
                Map<Integer,List<CauHinh>> ketQua=new LinkedHashMap<>();
                for(int maChiDinh:cacPhanTuTheoChiDinh.keySet())ketQua.put(maChiDinh,cacDichVuThanhVien.recordResult().getConsumptionDefinition(auth,maChiDinh));return ketQua;
            }
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){try{
                Map<Integer,List<CauHinh>> cacDinhNghia=get();
                Map<Integer,List<SoLuongThucTe>> thucTe=new LinkedHashMap<>();
                for(var banGhi:cacDinhNghia.entrySet()){
                    var daTiepNhan=HopThoaiXacNhanVatTuTieuHao.ask(XetNghiemManHinh.this,banGhi.getValue());
                    if(daTiepNhan==null){giaoDien.btnCanLamSangXetNghiemKetQuaLuu.setEnabled(giaoDien.isExecutingMode());giaoDien.btnCanLamSangXetNghiemKetQuaDuyetKetQua.setEnabled(giaoDien.isExecutingMode());giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Đã hủy nhập lượng tiêu hao; kết quả chưa lưu.");return;}
                    thucTe.put(banGhi.getKey(),daTiepNhan);
                }
                releaseXetNghiemKetQua(cacPhanTuTheoChiDinh,ghiChuTheoChiDinh,ketLuanDauVao,auth,hienTaiChiDinh,approveFinal,thucTe);
            }catch(Exception ex){giaoDien.btnCanLamSangXetNghiemKetQuaLuu.setEnabled(giaoDien.isExecutingMode());giaoDien.btnCanLamSangXetNghiemKetQuaDuyetKetQua.setEnabled(giaoDien.isExecutingMode());giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Không tải được cấu hình tiêu hao: "+ex.getMessage());}}
        }.execute();
    }

    // Xử lý post các kết quả
    private void releaseXetNghiemKetQua(Map<Integer,List<XetNghiemKetQuaMatHangDauVao>> itemsByOrder,Map<Integer,String> noteByOrder,
            String conclusionInput,PhanQuyenNguCanh auth,PhieuXetNghiem currentOrder,boolean approveFinal,
            Map<Integer,List<SoLuongThucTe>> actualByOrder){
        List<String> cacThongBao = new ArrayList<>();
        new SwingWorker<Integer, Void>() {
            @Override protected Integer doInBackground() {
                var ketQua = LuuKetQuaXetNghiemHandler.saveBatch(cacDichVuThanhVien.recordResult(),
                        itemsByOrder, noteByOrder, conclusionInput,
                        auth, approveFinal, actualByOrder, tieuHaoThaoTacCacKhoa);
                cacThongBao.addAll(ketQua.thongBao());
                return ketQua.soBanDaLuu();
            }
            @Override protected void done() {
                giaoDien.btnCanLamSangXetNghiemKetQuaLuu.setEnabled(giaoDien.isExecutingMode());
                giaoDien.btnCanLamSangXetNghiemKetQuaDuyetKetQua.setEnabled(giaoDien.isExecutingMode());
                try {
                    int cnt = get();
                    if (cnt > 0) {
                        giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText(approveFinal
                                ? "Đã duyệt kết quả cho phiếu " + currentOrder.maChiDinh() + ". Nhấn [Trả Kết Quả] để hoàn tất trả kết quả."
                                : "Đã lưu tạm kết quả phiếu " + currentOrder.maChiDinh() + " vào CSDL.");
                        refreshData();
                    } else {
                        giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Không thể lưu kết quả xét nghiệm. Kiểm tra quyền hạn hoặc trạng thái phiếu.");
                    }
                    if (!cacThongBao.isEmpty()) {
                        String joined = String.join("\n", cacThongBao);
                        giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Đã lưu " + cnt + "/" + itemsByOrder.size() + " chỉ định. " + joined.replace('\n', ' '));
                        if (cnt < itemsByOrder.size() && isShowing() && !GraphicsEnvironment.isHeadless()) {
                            JOptionPane.showMessageDialog(XetNghiemManHinh.this,
                                    joined,
                                    "Không thể duyệt / trả kết quả",
                                    JOptionPane.WARNING_MESSAGE);
                        }
                    }
                } catch (Exception ex) {
                    giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Lỗi khi lưu kết quả: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Xử lý release các kết quả thao tác
    private void releaseResultsAction() {
        if (daChonThanhVien == null || !daChonThanhVien.statusEnum().isApproved()) return;
        doiXetNghiemMauBenhPham((nguon, maLuotKham, maVach, maChiDinh, nguCanh) -> vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.createXetNghiemHandler(nguon)).releaseKetQuaXetNghiemDaDuyet(maLuotKham, maVach, maChiDinh, nguCanh), "Đã trả kết quả chính thức cho phiếu xét nghiệm.", 4);
    }

    // Xử lý unapprove hoặc recall thao tác
    private void unapproveOrRecallAction() {
        if (daChonThanhVien == null || !(daChonThanhVien.statusEnum().isApproved() || daChonThanhVien.statusEnum().isResultReleased())) return;
        doiXetNghiemMauBenhPham((nguon, maLuotKham, maVach, maChiDinh, nguCanh) -> vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.createXetNghiemHandler(nguon)).reopenKetQuaXetNghiem(maLuotKham, maVach, maChiDinh, nguCanh), "Đã mở lại phiếu để chỉnh sửa.", 2);
    }

    @FunctionalInterface
    private interface SpecimenChange {
        boolean apply(XetNghiemRepository repository, int visitId, String barcode, int orderId,
                      PhanQuyenNguCanh context);
    }

    // Thay đổi bệnh phẩm
    private void doiXetNghiemMauBenhPham(SpecimenChange change, String successMessage) {
        doiXetNghiemMauBenhPham(change, successMessage, -1);
    }

    // Thay đổi trạng thái phiếu và tự chuyển bộ lọc theo trạng thái mới nếu đang lọc theo trạng thái cũ
    private void doiXetNghiemMauBenhPham(SpecimenChange change, String successMessage, int followStatusIndex) {
        var nguCanh = KhamBenhPhienNguCanh.current();
        if (nguCanh == null || dangDoiBenhPham || dangTaiThanhVien || daChonThanhVien == null) return;
        var chiDinh = daChonThanhVien;
        long theHe = benhPhamKhungHienThiTheHe;
        dangDoiBenhPham = true;
        giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Đang cập nhật phiếu xét nghiệm…");
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() {
                return change.apply(cacBenhPham, chiDinh.idLuotKham(),
                        chiDinh.maVach(), chiDinh.idChiDinh(), nguCanh);
            }

            @Override protected void done() {
                dangDoiBenhPham = false;
                if (theHe != benhPhamKhungHienThiTheHe || !nguCanh.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    boolean ok = Boolean.TRUE.equals(get());
                    if (ok && followStatusIndex > 0 && giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.getSelectedIndex() > 0
                            && followStatusIndex < giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.getItemCount()) {
                        dangDoiCacBoLoc = true;
                        giaoDien.cmpCanLamSangXetNghiemKetQuaTrangThai2.setSelectedIndex(followStatusIndex);
                        dangDoiCacBoLoc = false;
                    }
                    refreshData(ok ? successMessage
                            : "Không cập nhật được phiếu. Kiểm tra trạng thái và phạm vi làm việc.");
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException error) {
                    giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Không tải được kết quả cập nhật phiếu xét nghiệm.");
                }
            }
        }.execute();
    }

    // Mở entry
    private void openXetNghiemNhapKetQua() {
        if (daChonThanhVien == null || daChonThanhVien.statusEnum().isCancelled() || GraphicsEnvironment.isHeadless()) return;
        int dong = giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getSelectedRow();
        PhieuXetNghiem.DongXetNghiem dichKiemThu = null;
        if (dong >= 1 && dong < dongCacLienKet.size() && dongCacLienKet.get(dong) != null) {
            dichKiemThu = dongCacLienKet.get(dong).test();
        } else if (dongCacLienKet.size() > 1 && dongCacLienKet.get(1) != null) {
            dichKiemThu = dongCacLienKet.get(1).test();
        }
        int dichMaChiDinh = dichKiemThu != null ? dichKiemThu.idChiDinh() : daChonThanhVien.idChiDinh();
        String dichTenDichVu = dichKiemThu != null ? dichKiemThu.tenDichVu() : daChonThanhVien.tenDichVu();
        new KetQuaCanLamSangHopThoai(
                SwingUtilities.getWindowAncestor(this),
                dichMaChiDinh,
                daChonThanhVien.tenBenhNhan(),
                dichTenDichVu,
                cacDichVuThanhVien,
                this::refreshData).setVisible(true);
    }

    // Kiểm tra có được phép in kết quả
    private boolean canPrintResult() {
        if (!cacChiTietDaTai || daChonThanhVien == null) return false;
        return thucHienCaiDat.size() != 1
                || !thucHienCaiDat.values().iterator().next().khongInPhieuRieng();
    }

    // In các kết quả
    private void printXetNghiemKetQua() {
        if (daChonThanhVien == null || GraphicsEnvironment.isHeadless()) return;
        if (!canPrintResult()) {
            giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText(cacChiTietDaTai ? "Dịch vụ được cấu hình không in phiếu kết quả riêng."
                    : "Chờ tải xong dữ liệu trước khi in.");
            return;
        }
        var duLieu = KetQuaXetNghiemXemTruocKhung.fromPhieuXetNghiem(daChonThanhVien, cacChiTietDaTaiKetQua);
        new KetQuaXetNghiemInHopThoai(SwingUtilities.getWindowAncestor(this), duLieu).setVisible(true);
    }
    // Xử lý lịch sử các dòng
    private List<LichSuKetQuaDong> historyRows(PhanQuyenNguCanh nguoiThucHien,
            PhieuXetNghiem benhNhan, List<PhieuXetNghiem> cacPhieu) {
        if (nguoiThucHien != null && nguoiThucHien.isValid()) {
            List<LichSuKetQuaDong> cacDongDb =
                    boXuLyHangDoi.getLichSuXetNghiemBenhNhan(nguoiThucHien, nguoiThucHien.idCoSo(), benhNhan.maBenhNhan());
            if (!cacDongDb.isEmpty()) return cacDongDb;
        }
        List<LichSuKetQuaDong> duPhong = new ArrayList<>();
        for (PhieuXetNghiem p : cacPhieu) {
            if (!p.maBenhNhan().equals(benhNhan.maBenhNhan())) continue;
            if (p.xetNghiem() != null && !p.xetNghiem().isEmpty()) {
                for (var t : p.xetNghiem()) {
                    if (!t.ketQuaDangChu().isBlank()) {
                        duPhong.add(new LichSuKetQuaDong(
                                p.thoiDiemChiDinh(), p.maChiDinh(), t.tenDichVu(), t.tenDichVu(),
                                t.ketQuaDangChu(), "", "", t.ketLuanDangChu()));
                    }
                }
            } else if (!p.ketQuaDangChu().isBlank()) {
                duPhong.add(new LichSuKetQuaDong(
                        p.thoiDiemChiDinh(), p.maChiDinh(), p.tenDichVu(), p.tenDichVu(),
                        p.ketQuaDangChu(), "", "", p.ketLuanDangChu()));
            }
        }
        duPhong.sort(Comparator.comparing(LichSuKetQuaDong::orderedAt,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return duPhong;
    }
    // Xử lý numeric
    private static Double numeric(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            String maXacThuc = value.strip().split("\\s+")[0].replace(',', '.');
            double v = Double.parseDouble(maXacThuc);
            return Double.isFinite(v) ? v : null;
        } catch (NumberFormatException ex) { return null; }
    }
    // Hiển thị lịch sử
    private void openXetNghiemLichSu(boolean chart) {
        var auth = KhamBenhPhienNguCanh.current();
        if (daChonThanhVien == null || auth == null || !auth.isValid()) return;
        if (boTaiLichSu != null) boTaiLichSu.cancel(true);
        var benhNhan = daChonThanhVien;
        var cacPhieu = List.copyOf(cacChiDinhThanhVien);
        long phienBan = phienBanLuaChon;
        giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Đang tải lịch sử xét nghiệm...");
        boTaiLichSu = new SwingWorker<>() {
            @Override protected List<LichSuKetQuaDong> doInBackground() {
                return historyRows(auth, benhNhan, cacPhieu);
            }
            @Override protected void done() {
                if (isCancelled() || phienBan != phienBanLuaChon || !auth.equals(KhamBenhPhienNguCanh.current())) {
                    if (boTaiLichSu == this) boTaiLichSu = null;
                    return;
                }
                try {
                    var cacDong = get();
                    giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Đã tải " + cacDong.size() + " dòng lịch sử xét nghiệm.");
                    hienThiLichSuXetNghiem(chart, benhNhan, cacDong);
                } catch (Exception ex) {
                    giaoDien.lblCanLamSangXetNghiemKetQuaPhanHoi.setText("Không tải được lịch sử xét nghiệm. Vui lòng thử lại.");
                } finally { if (boTaiLichSu == this) boTaiLichSu = null; }
            }
        };
        boTaiLichSu.execute();
    }

    private void hienThiLichSuXetNghiem(boolean chart, PhieuXetNghiem benhNhan, List<LichSuKetQuaDong> cacDong) {
        if (GraphicsEnvironment.isHeadless()) return;
        JDialog hopThoai = new JDialog(SwingUtilities.getWindowAncestor(this),
                (chart ? "Biểu đồ diễn biến kết quả xét nghiệm - " : "Lịch sử kết quả xét nghiệm - ") + benhNhan.tenBenhNhan(),
                Dialog.ModalityType.MODELESS);
        if (chart) {
            var cacDiem = cacDong.stream().map(LichSuKetQuaDong::resultValue)
                    .map(XetNghiemManHinh::numeric).filter(Objects::nonNull).toList();
            if (cacDiem.size() < 2) {
                JOptionPane.showMessageDialog(this,
                        "Cần ít nhất 2 kết quả định lượng (số) của bệnh nhân " + benhNhan.tenBenhNhan() + " để vẽ biểu đồ diễn biến.",
                        "Biểu Đồ Xét Nghiệm", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            hopThoai.add(new JPanel() {
                @Override protected void paintComponent(Graphics graphics) {
                    super.paintComponent(graphics); Graphics2D g = (Graphics2D)graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    double min = Collections.min(cacDiem), khoang = Math.max(.001, Collections.max(cacDiem) - min);
                    int truocX = 0, truocY = 0; g.setColor(XetNghiemKetQuaBoCuc.XANH_DUONG); g.setStroke(new BasicStroke(2));
                    for (int i=0; i<cacDiem.size(); i++) {
                        int x = 40 + i*(getWidth()-80)/(cacDiem.size()-1), y = getHeight()-50-(int)((cacDiem.get(i)-min)/khoang*(getHeight()-100));
                        if (i>0) g.drawLine(truocX, truocY, x, y);
                        g.fillOval(x-4,y-4,8,8); g.drawString(String.valueOf(cacDiem.get(i)), x, y-10); truocX=x; truocY=y;
                    } g.dispose();
                }
            });
        } else {
            DefaultTableModel moHinh = new DefaultTableModel(
                    new String[]{"Ngày chỉ định", "Mã phiếu", "Xét nghiệm / Chỉ số", "Kết quả", "Đơn vị", "Tham chiếu", "Đánh giá"}, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (var dong : cacDong) {
                moHinh.addRow(new Object[]{
                        dong.orderedAt() == null ? "" : THOI_GIAN.format(dong.orderedAt()),
                        dong.orderCode(),
                        dong.indicatorName(),
                        dong.resultValue(),
                        dong.unit(),
                        dong.referenceRange(),
                        dong.evaluation()
                });
            }
            JTable tblCanLamSangXetNghiemDanhSach2 = new JTable(moHinh);
            tblCanLamSangXetNghiemDanhSach2.setRowHeight(24);
            tblCanLamSangXetNghiemDanhSach2.setFont(UngDungPhongChu.THAN);
            tblCanLamSangXetNghiemDanhSach2.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
            hopThoai.add(new JScrollPane(tblCanLamSangXetNghiemDanhSach2));
        }
        hopThoai.setSize(820, 420); hopThoai.setLocationRelativeTo(this); hopThoai.setVisible(true);
    }
    // Cài đặt renderers
    private void installRenderers() {
        giaoDien.tblCanLamSangXetNghiemKetQuaHangDoi.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblCanLamSangXetNghiemBang4, Object value, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblCanLamSangXetNghiemBang4, "", s, false, r, c); setFont(tblCanLamSangXetNghiemBang4.getFont());
                if (value instanceof PhieuXetNghiem phanTu) setText("<html><b>"+html(phanTu.tenBenhNhan().toUpperCase(Locale.ROOT))+"</b><br>"+html(phanTu.maBenhNhan()+" - "+phanTu.shortSubjectTag())+"</html>");
                setBorder(new EmptyBorder(0, 7, 0, 0)); return this;
            }
        });
        DefaultTableCellRenderer rdrCanLamSangXetNghiemCanGiua = new DefaultTableCellRenderer(); rdrCanLamSangXetNghiemCanGiua.setHorizontalAlignment(SwingConstants.CENTER);
        giaoDien.tblCanLamSangXetNghiemKetQuaHangDoi.getColumnModel().getColumn(1).setCellRenderer(rdrCanLamSangXetNghiemCanGiua); giaoDien.tblCanLamSangXetNghiemKetQuaHangDoi.getColumnModel().getColumn(3).setCellRenderer(rdrCanLamSangXetNghiemCanGiua);
        giaoDien.tblCanLamSangXetNghiemKetQuaHangDoi.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            private Color mauDauCham = new Color(143, 0, 177);
            private boolean veDauCham;
            @Override public Component getTableCellRendererComponent(JTable tblCanLamSangXetNghiemDanhSach, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblCanLamSangXetNghiemDanhSach, "", false, false, r, c);
                setBackground(Color.WHITE);
                veDauCham = v instanceof PhieuXetNghiem;
                if (v instanceof PhieuXetNghiem phanTu) {
                    mauDauCham = switch (phanTu.statusEnum()) {
                        case DA_CO_KET_QUA -> new Color(26, 148, 66);
                        case DA_DUYET_KET_QUA -> new Color(14, 118, 212);
                        case DANG_THUC_HIEN -> new Color(235, 118, 5);
                        case DA_HUY -> new Color(150, 150, 150);
                        default -> new Color(143, 0, 177);
                    };
                }
                return this;
            }
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (!veDauCham) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(mauDauCham);
                int d = 13;
                g2.fillOval((getWidth() - d) / 2, (getHeight() - d) / 2, d, d);
                g2.dispose();
            }
        });
        DefaultTableCellRenderer rdrCanLamSangXetNghiemKetQua = new DefaultTableCellRenderer() {
            private boolean leBen;
            private Color mauLeBenDauCham;
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (leBen) {
                    int gw = 24;
                    g.setColor(Color.WHITE);
                    g.fillRect(0, 0, gw, getHeight());
                    if (mauLeBenDauCham != null) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(mauLeBenDauCham);
                        int d = 13;
                        g2.fillOval((gw - d) / 2, (getHeight() - d) / 2, d, d);
                        g2.dispose();
                    }
                }
            }
            @Override public Component getTableCellRendererComponent(JTable tblCanLamSangXetNghiemBang2, Object value, boolean s, boolean f, int r, int c) {
                boolean exec = XetNghiemManHinh.this.giaoDien.isExecutingMode();
                super.getTableCellRendererComponent(tblCanLamSangXetNghiemBang2, value, r != 0 && s && !exec, false, r, c);
                setFont(tblCanLamSangXetNghiemBang2.getFont());
                leBen = c == 0 && r > 0;
                mauLeBenDauCham = null;
                if (leBen && daChonThanhVien != null) {
                    mauLeBenDauCham = switch (daChonThanhVien.statusEnum()) {
                        case DANG_THUC_HIEN -> new Color(235, 118, 5);
                        case DA_DUYET_KET_QUA -> new Color(14, 118, 212);
                        case DA_CO_KET_QUA -> new Color(26, 148, 66);
                        case DA_HUY -> new Color(150, 150, 150);
                        default -> exec ? new Color(235, 118, 5) : new Color(143, 0, 177);
                    };
                }
                if (r == 0) {
                    setBackground(Color.WHITE);
                    setForeground(XetNghiemKetQuaBoCuc.XANH_DUONG);
                } else if (exec || s) {
                    setBackground(exec ? new Color(238, 238, 238) : XetNghiemKetQuaBoCuc.CHON);
                    setForeground(exec ? Color.BLACK : Color.WHITE);
                } else {
                    setBackground(Color.WHITE);
                    setForeground(Color.BLACK);
                }
                setHorizontalAlignment(c > 0 && c < 4 ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, c == 0 ? (r == 0 ? 10 : 28) : 4, 0, 0));
                return this;
            }
        };
        for (int c = 0; c < giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getColumnCount(); c++) {
            giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getColumnModel().getColumn(c).setCellRenderer(rdrCanLamSangXetNghiemKetQua);
        }
        // Custom renderer & editor for Column 2 (Kết Quả) with pale-yellow input box + [....] button in Executing Mode
        giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            private final JPanel pnlCanLamSangXetNghiemHop = new JPanel(new BorderLayout(1, 0));
            private final JLabel lblCanLamSangXetNghiemGiaTri = new JLabel("", SwingConstants.CENTER);
            private final JLabel lblCanLamSangXetNghiemDauChamNut = new JLabel("....", SwingConstants.CENTER);
            {
                pnlCanLamSangXetNghiemHop.setBorder(new EmptyBorder(2, 4, 2, 4));
                lblCanLamSangXetNghiemGiaTri.setOpaque(true);
                lblCanLamSangXetNghiemGiaTri.setBackground(new Color(255, 255, 185));
                lblCanLamSangXetNghiemGiaTri.setBorder(new LineBorder(new Color(210, 210, 155), 1));
                lblCanLamSangXetNghiemGiaTri.setFont(UngDungPhongChu.XET_NGHIEM);
                lblCanLamSangXetNghiemDauChamNut.setOpaque(true);
                lblCanLamSangXetNghiemDauChamNut.setBackground(new Color(245, 245, 245));
                lblCanLamSangXetNghiemDauChamNut.setBorder(new LineBorder(new Color(175, 175, 175), 1));
                lblCanLamSangXetNghiemDauChamNut.setPreferredSize(new Dimension(22, 20));
                lblCanLamSangXetNghiemDauChamNut.setFont(UngDungPhongChu.NHO_DAM);
                pnlCanLamSangXetNghiemHop.add(lblCanLamSangXetNghiemGiaTri, BorderLayout.CENTER);
                pnlCanLamSangXetNghiemHop.add(lblCanLamSangXetNghiemDauChamNut, BorderLayout.EAST);
            }
            @Override public Component getTableCellRendererComponent(JTable tblCanLamSangXetNghiemBang, Object value, boolean s, boolean f, int r, int c) {
                if (r > 0 && XetNghiemManHinh.this.giaoDien.isExecutingMode()) {
                    pnlCanLamSangXetNghiemHop.setBackground(new Color(238, 238, 238));
                    lblCanLamSangXetNghiemGiaTri.setText(Objects.toString(value, ""));
                    return pnlCanLamSangXetNghiemHop;
                }
                return rdrCanLamSangXetNghiemKetQua.getTableCellRendererComponent(tblCanLamSangXetNghiemBang, value, s, f, r, c);
            }
        });
        giaoDien.tblCanLamSangXetNghiemKetQuaKetQua.getColumnModel().getColumn(2).setCellEditor(new ResultBoxCellEditor());
    }

    private final class ResultBoxCellEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel pnlCanLamSangXetNghiem = new JPanel(new BorderLayout(1, 0));
        private final JTextField txtCanLamSangXetNghiemVanBan = new JTextField();
        private final JButton btnCanLamSangXetNghiemDauCham = new JButton("....");

        ResultBoxCellEditor() {
            pnlCanLamSangXetNghiem.setBackground(new Color(238, 238, 238));
            pnlCanLamSangXetNghiem.setBorder(new EmptyBorder(2, 4, 2, 4));
            txtCanLamSangXetNghiemVanBan.setBackground(new Color(255, 255, 185));
            txtCanLamSangXetNghiemVanBan.setFont(UngDungPhongChu.XET_NGHIEM);
            txtCanLamSangXetNghiemVanBan.setHorizontalAlignment(SwingConstants.CENTER);
            txtCanLamSangXetNghiemVanBan.setBorder(new LineBorder(new Color(195, 195, 130), 1));
            txtCanLamSangXetNghiemVanBan.addActionListener(e -> stopCellEditing());
            btnCanLamSangXetNghiemDauCham.setFont(UngDungPhongChu.NHO_DAM);
            btnCanLamSangXetNghiemDauCham.setMargin(new Insets(0, 0, 0, 0));
            btnCanLamSangXetNghiemDauCham.setPreferredSize(new Dimension(22, 20));
            btnCanLamSangXetNghiemDauCham.setFocusPainted(false);
            btnCanLamSangXetNghiemDauCham.setBackground(new Color(245, 245, 245));
            btnCanLamSangXetNghiemDauCham.setBorder(new LineBorder(new Color(175, 175, 175), 1));
            btnCanLamSangXetNghiemDauCham.addActionListener(e -> {
                stopCellEditing();
                openXetNghiemNhapKetQua();
            });
            pnlCanLamSangXetNghiem.add(txtCanLamSangXetNghiemVanBan, BorderLayout.CENTER);
            pnlCanLamSangXetNghiem.add(btnCanLamSangXetNghiemDauCham, BorderLayout.EAST);
        }

        @Override public Object getCellEditorValue() {
            return txtCanLamSangXetNghiemVanBan.getText().trim();
        }

        @Override public Component getTableCellEditorComponent(JTable tblCanLamSangXetNghiemBang3, Object value, boolean isSelected, int row, int column) {
            txtCanLamSangXetNghiemVanBan.setText(Objects.toString(value, ""));
            SwingUtilities.invokeLater(txtCanLamSangXetNghiemVanBan::selectAll);
            return pnlCanLamSangXetNghiem;
        }
    }
    // Xử lý nội dung HTML
    private static String html(String text) { return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
    @Override public void onHide() {
        benhPhamKhungHienThiTheHe++;
        if (boTai != null) boTai.cancel(true); if (chiTietBoTai != null) chiTietBoTai.cancel(true);
        if (boTaiLichSu != null) boTaiLichSu.cancel(true);
        boTai = null; chiTietBoTai = null; boTaiLichSu = null;
        lanTaiHangDoi++; cacChiTietDaTai = false;
        dangTaiThanhVien = false; phienBanLuaChon++;
        giaoDien.btnCanLamSangXetNghiemKetQuaLamMoi.setEnabled(true);
    }
}
