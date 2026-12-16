package vn.clinicmanagement.desktop.modules.doctor;

import vn.clinicmanagement.desktop.core.components.TabChuaKetNoi;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.BenhAnDienTuTheDesktop;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.MucLuotKham;

import vn.clinicmanagement.desktop.modules.doctor.model.BenhNhanKhamDuLieu;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiHangDoiThanhBen;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiTienSuDesktop;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiLamSangBieuMau;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiHanhDongThanh;

import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiQuery;
import vn.clinicmanagement.application.reception.TiepDonHangDoiMatHang;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.diagnostics.MayTinhTacVuNenChanDoanLoi;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Màn hình Bàn Khám Bác Sĩ & Quản Lý Điều Trị (Doctor Station)
 * Đóng gói độc lập trong package vn.clinicmanagement.desktop.modules.doctor
 * Tách biệt hoàn toàn với Admin và các phân hệ khác để dễ mở rộng & bảo trì.
 */
public class BacSiTramDesktop extends CoSoManHinhDesktop {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final BacSiCompositionRoot.Services services;
    private final PhienVongDoiDichVu sessionLifecycleService;
    private final BiConsumer<BenhNhanKhamDuLieu, MucLuotKham> openExamination;
    private final Map<MucLuotKham, JButton> examinationButtons = new EnumMap<>(MucLuotKham.class);
    private PhanQuyenNguCanh displayedQueueScope;
    private final List<SwingWorker<?, ?>> inFlightWorkers = new CopyOnWriteArrayList<>();
    private final AtomicLong refreshSequence = new AtomicLong();
    private final AtomicLong viewSessionEpoch = new AtomicLong();

    private BacSiHanhDongThanh actionBar;
    private BacSiHangDoiThanhBen queueSidebar;
    private BacSiLamSangBieuMau clinicalForm;
    private BacSiTienSuDesktop historyPanel;
    private JTabbedPane clinicalTabs;
    private BenhAnDienTuTheDesktop medicalRecordTab;
    private BenhNhanKhamDuLieu currentPatient;

    public BacSiTramDesktop() {
        this(resolveDefaultServices(), null);
    }

    public BacSiTramDesktop(BacSiCompositionRoot.Services services) {
        this(services, null);
    }

    public BacSiTramDesktop(BacSiCompositionRoot.Services services, PhienVongDoiDichVu sessionLifecycleService) {
        this(services, sessionLifecycleService, null);
    }

    public BacSiTramDesktop(BacSiCompositionRoot.Services services, PhienVongDoiDichVu sessionLifecycleService,
                             BiConsumer<BenhNhanKhamDuLieu, MucLuotKham> openExamination) {
        super("treatment", "Điều Trị", "👨‍⚕️");
        this.services = services;
        this.sessionLifecycleService = sessionLifecycleService;
        this.openExamination = openExamination;
        buildUI();
    }

    // Xác định mặc định các dịch vụ
    private static BacSiCompositionRoot.Services resolveDefaultServices() {
        try {
            return BacSiCompositionRoot.createDefault();
        } catch (Exception ex) {
            return null;
        }
    }

    // Dựng các thành phần hiển thị trên giao diện
    private void buildUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. Top Action Bar + Banner tóm tắt bệnh nhân
        actionBar = new BacSiHanhDongThanh();
        actionBar.setOnActionClickListener(this::handleDoctorAction);
        actionBar.getBtnPrint().setEnabled(false);
        actionBar.getBtnPrint().setToolTipText("Mở bệnh án ngoại trú đã lưu để xem trước khi in.");
        add(actionBar, BorderLayout.NORTH);

        // 2. Main Split: Cột trái (Hàng đợi) + Cột phải (Hồ sơ khám)
        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplit.setDividerLocation(250);
        mainSplit.setDividerSize(4);
        mainSplit.setBorder(null);

        // Cột trái
        queueSidebar = new BacSiHangDoiThanhBen(new ArrayList<>());
        queueSidebar.setOnPatientSelectedListener(this::onPatientChanged);
        mainSplit.setLeftComponent(queueSidebar);

        // Cột phải
        JPanel rightWorkPanel = new JPanel(new BorderLayout());
        rightWorkPanel.setBackground(Color.WHITE);

        clinicalTabs = new JTabbedPane();
        clinicalTabs.setFont(UngDungPhongChu.BODY_BOLD);

        // Tab "Bệnh Nhân"
        JPanel patientTab = new JPanel(new BorderLayout(0, 4));
        patientTab.setBackground(Color.WHITE);
        patientTab.setBorder(new EmptyBorder(8, 12, 8, 12));

        clinicalForm = new BacSiLamSangBieuMau();
        patientTab.add(clinicalForm, BorderLayout.NORTH);

        historyPanel = new BacSiTienSuDesktop();
        patientTab.add(historyPanel, BorderLayout.CENTER);

        clinicalTabs.addTab("Bệnh Nhân", patientTab);
        addExaminationLink("Công Khám", MucLuotKham.CONG_KHAM);
        addExaminationLink("Thuốc", MucLuotKham.THUOC);
        addExaminationLink("Xử Trí", MucLuotKham.XU_TRI);
        if (services != null && services.medicalRecord() != null && sessionLifecycleService != null) {
            medicalRecordTab = new BenhAnDienTuTheDesktop(services.medicalRecord(), this::currentAuthorizationContext);
            clinicalTabs.addTab("BA Điện Tử", medicalRecordTab);
            clinicalTabs.addChangeListener(event -> updateMedicalRecord());
        } else {
            TabChuaKetNoi.addTo(clinicalTabs, "BA Điện Tử");
        }

        rightWorkPanel.add(clinicalTabs, BorderLayout.CENTER);
        mainSplit.setRightComponent(rightWorkPanel);

        add(mainSplit, BorderLayout.CENTER);
    }

    // Thêm khám bệnh link
    private void addExaminationLink(String title, MucLuotKham section) {
        if (openExamination == null) {
            TabChuaKetNoi.addTo(clinicalTabs, title);
            return;
        }
        JPanel content = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton open = new JButton("Mở " + title + " tại Khám Bệnh");
        open.setName("doctor.open." + section.name());
        open.setEnabled(false);
        open.addActionListener(event -> {
            var actor = currentAuthorizationContext();
            if (actor == null || !actor.equals(displayedQueueScope)
                    || currentPatient == null || currentPatient.getVisitId() <= 0) return;
            openExamination.accept(currentPatient, section);
        });
        examinationButtons.put(section, open);
        content.add(open);
        clinicalTabs.addTab(title, content);
    }

    // Xử lý sự kiện bệnh nhân thay đổi
    private void onPatientChanged(BenhNhanKhamDuLieu p) {
        this.currentPatient = p;
        examinationButtons.values().forEach(button -> button.setEnabled(
                displayedQueueScope != null && p != null && p.getVisitId() > 0));
        actionBar.updatePatient(p);
        clinicalForm.updatePatient(p);
        historyPanel.updateHistory(p);
        actionBar.getBtnPrint().setEnabled(medicalRecordTab != null && selectedMedicalVisit() > 0);
        updateMedicalRecord();
    }

    // Xử lý đang chọn y tế lượt khám
    private int selectedMedicalVisit() {
        var actor = currentAuthorizationContext();
        return actor != null && actor.equals(displayedQueueScope) && currentPatient != null
                ? currentPatient.getVisitId() : 0;
    }

    // Cập nhật y tế hồ sơ
    private void updateMedicalRecord() {
        if (medicalRecordTab == null) return;
        if (clinicalTabs.getSelectedComponent() == medicalRecordTab) {
            medicalRecordTab.openVisit(selectedMedicalVisit());
        } else {
            medicalRecordTab.clear();
        }
    }

    // Xử lý bác sĩ thao tác
    private void handleDoctorAction(String action) {
        if (action == null) return;
        switch (action) {
            case "Làm mới" -> refreshData();
            case "Bệnh Án" -> {
                if (clinicalTabs != null && clinicalTabs.getTabCount() > 0) {
                    if (medicalRecordTab == null) clinicalTabs.setSelectedIndex(0);
                    else clinicalTabs.setSelectedComponent(medicalRecordTab);
                }
            }
            case "Thuốc/VT" -> {
                int index = clinicalTabs.indexOfTab("Thuốc");
                if (index >= 0 && clinicalTabs.isEnabledAt(index)) clinicalTabs.setSelectedIndex(index);
            }
            case "Tìm Kiếm" -> {
                if (queueSidebar != null) {
                    queueSidebar.requestFocusInWindow();
                }
            }
            case "In" -> printPatientSummary();
            case "Menu" -> {
                if (isShowing() && !java.awt.GraphicsEnvironment.isHeadless()) {
                    JOptionPane.showMessageDialog(this,
                            "Menu tác vụ mở rộng của Bác sĩ đang hoạt động.",
                            "Tác Vụ Bác Sĩ",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            }
            default -> {}
        }
    }

    // In bệnh nhân tóm tắt
    public void printPatientSummary() {
        if (medicalRecordTab == null || selectedMedicalVisit() <= 0) {
            actionBar.getBtnPrint().setEnabled(false);
            if (medicalRecordTab != null) medicalRecordTab.clear();
            return;
        }
        clinicalTabs.setSelectedComponent(medicalRecordTab);
        updateMedicalRecord();
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        refreshData();
    }

    // Xử lý sự kiện ẩn
    @Override
    public void onHide() {
        viewSessionEpoch.incrementAndGet();
        cancelInFlightWorkers();
        displayedQueueScope = null;
        queueSidebar.setPatients(List.of());
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        if (services == null || services.doctorQueue() == null) {
            queueSidebar.setPatients(List.of());
            onPatientChanged(null);
            return;
        }

        cancelInFlightWorkers();
        displayedQueueScope = null;
        actionBar.getBtnPrint().setEnabled(false);
        if (medicalRecordTab != null) medicalRecordTab.clear();
        examinationButtons.values().forEach(button -> button.setEnabled(false));

        PhanQuyenNguCanh authzContext = currentAuthorizationContext();
        KiemToanTacNhanNguCanh auditContext = currentAuditActorContext();
        if (authzContext == null) {
            queueSidebar.setPatients(List.of());
            onPatientChanged(null);
            return;
        }

        long epoch = viewSessionEpoch.get();
        long sequence = refreshSequence.incrementAndGet();

        SwingWorker<KetQua<List<TiepDonHangDoiMatHang>>, Void> worker = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<List<TiepDonHangDoiMatHang>> doInBackground() {
                GetBacSiHangDoiQuery query = new GetBacSiHangDoiQuery(
                        LocalDate.now(BUSINESS_ZONE), authzContext, auditContext);
                return services.doctorQueue().handle(query);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                inFlightWorkers.remove(this);
                if (epoch != viewSessionEpoch.get() || sequence != refreshSequence.get() || isCancelled()) {
                    return;
                }
                try {
                    KetQua<List<TiepDonHangDoiMatHang>> result = get();
                    if (result != null && result.isSuccess()) {
                        List<TiepDonHangDoiMatHang> items = result.getValue().orElse(List.of());
                        if (sessionLifecycleService != null
                                && !authzContext.equals(currentAuthorizationContext())) {
                            queueSidebar.setPatients(List.of());
                            return;
                        }
                        List<BenhNhanKhamDuLieu> mapped = new ArrayList<>();
                        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
                        for (TiepDonHangDoiMatHang item : items) {
                            if (item == null) continue;
                            String regTime = item.registeredAt() != null
                                    ? item.registeredAt().format(formatter)
                                    : "";
                            mapped.add(new BenhNhanKhamDuLieu(
                                    item.patientName(),
                                    item.patientCode() != null ? item.patientCode() : "",
                                    "-",
                                    "-",
                                    "-",
                                    "",
                                    "-",
                                    "-",
                                    "",
                                    regTime,
                                    authzContext.roleCode(),
                                    item.roomName() != null ? item.roomName() : "",
                                    item.status() != null ? item.status() : "",
                                    "",
                                    item.visitId(),
                                    item.visitDate()
                            ));
                        }
                        displayedQueueScope = authzContext;
                        queueSidebar.setPatients(mapped);
                    } else {
                        queueSidebar.setPatients(List.of());
                        onPatientChanged(null);
                    }
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException ex) {
                    // Normal worker cancellation
                } catch (ExecutionException ex) {
                    queueSidebar.setPatients(List.of());
                    onPatientChanged(null);
                }
            }
        };

        inFlightWorkers.add(worker);
        worker.execute();
    }

    // Hủy trong flight workers
    public void cancelInFlightWorkers() {
        for (SwingWorker<?, ?> worker : inFlightWorkers) {
            worker.cancel(true);
        }
        inFlightWorkers.clear();
    }

    // Lấy trong flight workers số lượng
    public int getInFlightWorkersCount() {
        return inFlightWorkers.size();
    }

    // Lấy các dịch vụ
    public BacSiCompositionRoot.Services getServices() {
        return services;
    }

    // Lấy hàng chờ khám thanh bên
    public BacSiHangDoiThanhBen getQueueSidebar() {
        return queueSidebar;
    }

    // Lấy thao tác thanh
    public BacSiHanhDongThanh getActionBar() {
        return actionBar;
    }

    // Lấy lâm sàng biểu mẫu
    public BacSiLamSangBieuMau getClinicalForm() {
        return clinicalForm;
    }

    // Lấy lịch sử khung
    public BacSiTienSuDesktop getHistoryPanel() {
        return historyPanel;
    }

    // Lấy lâm sàng các thẻ
    public JTabbedPane getClinicalTabs() {
        return clinicalTabs;
    }

    // Lấy thông tin hiện tại authorization ngữ cảnh
    private PhanQuyenNguCanh currentAuthorizationContext() {
        if (sessionLifecycleService != null) {
            return sessionLifecycleService.currentAuthorizationContext().orElse(null);
        }
        NguoiDungPhien session = NguoiDungPhien.getInstance();
        int employeeId = session.getUserId() > 0 ? session.getUserId() : 1;
        int roleId = session.getRoleId() > 0 ? session.getRoleId() : 1;
        String roleCode = session.getRoleCode() != null && !session.getRoleCode().isBlank()
                ? session.getRoleCode() : "DOCTOR";
        int facilityId = session.getFacilityId() > 0 ? session.getFacilityId() : 1;
        int departmentId = session.getDepartmentId() > 0 ? session.getDepartmentId() : 1;
        UUID sessionId;
        try {
            sessionId = session.getSessionId() != null ? UUID.fromString(session.getSessionId()) : UUID.randomUUID();
        } catch (Exception ex) {
            sessionId = UUID.randomUUID();
        }
        return new PhanQuyenNguCanh(employeeId, roleId, roleCode, facilityId, departmentId, sessionId);
    }

    // Lấy thông tin hiện tại kiểm toán actor ngữ cảnh
    private KiemToanTacNhanNguCanh currentAuditActorContext() {
        if (sessionLifecycleService != null) {
            return sessionLifecycleService.currentAuditActorContext().orElse(null);
        }
        NguoiDungPhien session = NguoiDungPhien.getInstance();
        int employeeId = session.getUserId() > 0 ? session.getUserId() : 1;
        int roleId = session.getRoleId() > 0 ? session.getRoleId() : 1;
        String roleCode = session.getRoleCode() != null && !session.getRoleCode().isBlank()
                ? session.getRoleCode() : "DOCTOR";
        int facilityId = session.getFacilityId() > 0 ? session.getFacilityId() : 1;
        int departmentId = session.getDepartmentId() > 0 ? session.getDepartmentId() : 1;
        String workstationId = session.getWorkstationId();
        if (workstationId == null || workstationId.isBlank()) {
            workstationId = "DOCTOR-01";
        }
        return new KiemToanTacNhanNguCanh(employeeId, roleId, roleCode, facilityId, departmentId, workstationId, UUID.randomUUID());
    }
}
