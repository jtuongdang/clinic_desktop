package vn.clinicmanagement.desktop.modules.examination.components.common;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChonDanhMucIcdHopThoai;
import vn.clinicmanagement.domain.examination.ICD;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Hỗ trợ chọn/tìm kiếm Chẩn đoán & mã bệnh ICD-10 (liên kết CSDL `ICD`)
 * dùng chung cho ô mã ICD, ô tên bệnh và nút `[...]` trên màn Chỉ Định Thuốc & Vật Tư.
 */
public final class ChonChanDoanIcdHoTro {

    private final JComboBox<String> cmpKhamBenhChonChanDoanICDMa;
    private final JComboBox<String> cmpKhamBenhChonChanDoanICDTen2;
    private final Component chuSoHuuDiemNeo;
    private final List<ICD> danhMucIcd = new ArrayList<>();
    private boolean dangCapNhatTuMa = false;

    public ChonChanDoanIcdHoTro(
            JComboBox<String> cmpKhamBenhChonChanDoanICDMa2,
            JButton btnKhamBenhChonChanDoanICDBrowseMa,
            JComboBox<String> cmpKhamBenhChonChanDoanICDTen,
            JButton btnKhamBenhChonChanDoanICDBrowseTen2,
            Supplier<List<ICD>> catalogSupplier,
            Component ownerAnchor) {
        this.cmpKhamBenhChonChanDoanICDMa = cmpKhamBenhChonChanDoanICDMa2;
        this.cmpKhamBenhChonChanDoanICDTen2 = cmpKhamBenhChonChanDoanICDTen;
        this.chuSoHuuDiemNeo = ownerAnchor;

        this.cmpKhamBenhChonChanDoanICDMa.setEditable(true);
        this.cmpKhamBenhChonChanDoanICDTen2.setEditable(true);

        if (catalogSupplier != null) {
            try {
                taiKhamBenhChonChanDoanDanhMucIcd(catalogSupplier.get());
            } catch (Exception ignored) {
            }
        }
        wireComboInteractions(btnKhamBenhChonChanDoanICDBrowseMa, btnKhamBenhChonChanDoanICDBrowseTen2);
    }

    // Tải danh mục
    public void taiKhamBenhChonChanDoanDanhMucIcd(List<ICD> items) {
        if (items != danhMucIcd) {
            List<ICD> keTiep = new ArrayList<>();
            if (items != null) {
                for (ICD phanTu : items) {
                    if (phanTu != null) keTiep.add(phanTu);
                }
            }
            danhMucIcd.clear();
            danhMucIcd.addAll(keTiep);
        }
        dangCapNhatTuMa = true;
        try {
            String maHienTai = getEditorText(cmpKhamBenhChonChanDoanICDMa);
            String tenHienTai = getEditorText(cmpKhamBenhChonChanDoanICDTen2);
            rebuildComboItems();
            setEditorText(cmpKhamBenhChonChanDoanICDMa, maHienTai);
            setEditorText(cmpKhamBenhChonChanDoanICDTen2, tenHienTai);
        } finally {
            dangCapNhatTuMa = false;
        }
    }

    // Dựng lại hộp chọn các mục
    private void rebuildComboItems() {
        cmpKhamBenhChonChanDoanICDMa.removeAllItems();
        cmpKhamBenhChonChanDoanICDTen2.removeAllItems();
        cmpKhamBenhChonChanDoanICDMa.addItem("");
        cmpKhamBenhChonChanDoanICDTen2.addItem("");
        for (ICD icd : danhMucIcd) {
            cmpKhamBenhChonChanDoanICDMa.addItem(safe(icd.getMaICD()));
            cmpKhamBenhChonChanDoanICDTen2.addItem(safe(icd.getTenBenh()));
        }
    }

    // Kết nối hộp chọn interactions
    private void wireComboInteractions(JButton btnKhamBenhChonChanDoanICDBrowseMa2, JButton btnKhamBenhChonChanDoanICDBrowseTen) {
        cmpKhamBenhChonChanDoanICDMa.addActionListener(e -> {
            if (dangCapNhatTuMa || !"comboBoxChanged".equals(e.getActionCommand())) return;
            String ma = getEditorText(cmpKhamBenhChonChanDoanICDMa);
            ICD timThay = findByCode(ma);
            if (timThay != null) {
                apDungKhamBenhChonChanDoanIcd(timThay.getMaICD(), timThay.getTenBenh());
            }
        });

        cmpKhamBenhChonChanDoanICDTen2.addActionListener(e -> {
            if (dangCapNhatTuMa || !"comboBoxChanged".equals(e.getActionCommand())) return;
            String ten = getEditorText(cmpKhamBenhChonChanDoanICDTen2);
            ICD timThay = findByName(ten);
            if (timThay != null) {
                apDungKhamBenhChonChanDoanIcd(timThay.getMaICD(), timThay.getTenBenh());
            }
        });

        attachSearchFilter(cmpKhamBenhChonChanDoanICDMa, true);
        attachSearchFilter(cmpKhamBenhChonChanDoanICDTen2, false);

        if (btnKhamBenhChonChanDoanICDBrowseMa2 != null) {
            btnKhamBenhChonChanDoanICDBrowseMa2.addActionListener(e -> moKhamBenhChonChanDoanTraCuuIcd(getEditorText(cmpKhamBenhChonChanDoanICDMa)));
        }
        if (btnKhamBenhChonChanDoanICDBrowseTen != null) {
            btnKhamBenhChonChanDoanICDBrowseTen.addActionListener(e -> moKhamBenhChonChanDoanTraCuuIcd(getEditorText(cmpKhamBenhChonChanDoanICDTen2)));
        }
    }

    // Gắn tìm kiếm bộ lọc
    private void attachSearchFilter(JComboBox<String> cmpKhamBenhChonChanDoanICDDieuKhien, boolean byCode) {
        Component boChinhSuaThanhPhan = cmpKhamBenhChonChanDoanICDDieuKhien.getEditor().getEditorComponent();
        if (!(boChinhSuaThanhPhan instanceof JTextField txtKhamBenhChonChanDoanICDTf)) return;
        txtKhamBenhChonChanDoanICDTf.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { xuLyKhamBenhChonChanDoanNhapMa(); }
            @Override public void removeUpdate(DocumentEvent e) { xuLyKhamBenhChonChanDoanNhapMa(); }
            @Override public void changedUpdate(DocumentEvent e) { xuLyKhamBenhChonChanDoanNhapMa(); }

            // Xử lý sự kiện loại
            private void xuLyKhamBenhChonChanDoanNhapMa() {
                if (dangCapNhatTuMa || danhMucIcd.isEmpty()) return;
                SwingUtilities.invokeLater(() -> {
                    if (dangCapNhatTuMa) return;
                    String truyVan = txtKhamBenhChonChanDoanICDTf.getText();
                    String chuanHoaQ = normalize(truyVan);
                    dangCapNhatTuMa = true;
                    try {
                        cmpKhamBenhChonChanDoanICDDieuKhien.removeAllItems();
                        if (chuanHoaQ.isEmpty()) {
                            cmpKhamBenhChonChanDoanICDDieuKhien.addItem("");
                            for (ICD icd : danhMucIcd) {
                                cmpKhamBenhChonChanDoanICDDieuKhien.addItem(byCode ? safe(icd.getMaICD()) : safe(icd.getTenBenh()));
                            }
                        } else {
                            for (ICD icd : danhMucIcd) {
                                String ma = safe(icd.getMaICD());
                                String ten = safe(icd.getTenBenh());
                                if (normalize(ma).contains(chuanHoaQ) || normalize(ten).contains(chuanHoaQ)) {
                                    cmpKhamBenhChonChanDoanICDDieuKhien.addItem(byCode ? ma : ten);
                                }
                            }
                        }
                        txtKhamBenhChonChanDoanICDTf.setText(truyVan);
                        txtKhamBenhChonChanDoanICDTf.setCaretPosition(truyVan.length());
                        if (cmpKhamBenhChonChanDoanICDDieuKhien.isShowing() && txtKhamBenhChonChanDoanICDTf.hasFocus() && cmpKhamBenhChonChanDoanICDDieuKhien.getItemCount() > 0) {
                            cmpKhamBenhChonChanDoanICDDieuKhien.setPopupVisible(true);
                        }
                    } finally {
                        dangCapNhatTuMa = false;
                    }
                });
            }
        });
    }

    // Mở lookup hộp thoại
    public void moKhamBenhChonChanDoanTraCuuIcd(String initialQuery) {
        Window chuSoHuu = chuSoHuuDiemNeo != null ? SwingUtilities.getWindowAncestor(chuSoHuuDiemNeo) : null;
        String duLieuKhoiTao = initialQuery == null ? "" : initialQuery.trim();
        new ChonDanhMucIcdHopThoai(chuSoHuu, duLieuKhoiTao, danhMucIcd, this::apDungKhamBenhChonChanDoanIcd).setVisible(true);
    }

    // Áp dụng mã bệnh ICD
    public void apDungKhamBenhChonChanDoanIcd(String code, String name) {
        dangCapNhatTuMa = true;
        try {
            rebuildComboItems();
            setEditorText(cmpKhamBenhChonChanDoanICDMa, safe(code));
            setEditorText(cmpKhamBenhChonChanDoanICDTen2, safe(name));
        } finally {
            dangCapNhatTuMa = false;
        }
    }

    // Gán chẩn đoán
    public void setDiagnosis(String diagnosisDisplay) {
        String diag = safe(diagnosisDisplay);
        if (diag.isEmpty()) {
            apDungKhamBenhChonChanDoanIcd("", "");
            return;
        }
        int sep = diag.indexOf(" - ");
        if (sep > 0) {
            apDungKhamBenhChonChanDoanIcd(diag.substring(0, sep).trim(), diag.substring(sep + 3).trim());
        } else {
            int dauGach = diag.indexOf('-');
            if (dauGach > 0 && dauGach <= 8 && !diag.substring(0, dauGach).contains(" ")) {
                apDungKhamBenhChonChanDoanIcd(diag.substring(0, dauGach).trim(), diag.substring(dauGach + 1).trim());
            } else {
                ICD maTheo = findByCode(diag);
                if (maTheo != null) {
                    apDungKhamBenhChonChanDoanIcd(maTheo.getMaICD(), maTheo.getTenBenh());
                } else {
                    apDungKhamBenhChonChanDoanIcd("", diag);
                }
            }
        }
    }

    // Lấy đang chọn mã bệnh ICD mã định danh
    public Integer getSelectedIcdId() {
        ICD maTheo = findByCode(getEditorText(cmpKhamBenhChonChanDoanICDMa));
        if (maTheo != null) return maTheo.getId();
        ICD tenTheo = findByName(getEditorText(cmpKhamBenhChonChanDoanICDTen2));
        return tenTheo != null ? tenTheo.getId() : null;
    }

    // Lấy chẩn đoán nội dung chữ chỉ
    public String getDiagnosisTextOnly() {
        String ten = getEditorText(cmpKhamBenhChonChanDoanICDTen2);
        if (!ten.isEmpty()) return ten;
        return getEditorText(cmpKhamBenhChonChanDoanICDMa);
    }

    // Lấy chẩn đoán display
    public String getDiagnosisDisplay() {
        String ma = getEditorText(cmpKhamBenhChonChanDoanICDMa);
        String ten = getEditorText(cmpKhamBenhChonChanDoanICDTen2);
        if (!ma.isEmpty() && !ten.isEmpty()) return ma + " - " + ten;
        return !ten.isEmpty() ? ten : ma;
    }

    // Lấy mã bệnh ICD danh mục
    public List<ICD> getIcdCatalog() {
        return List.copyOf(danhMucIcd);
    }

    // Tìm theo mã
    private ICD findByCode(String code) {
        if (code == null || code.isBlank()) return null;
        String q = code.trim();
        for (ICD icd : danhMucIcd) {
            if (q.equalsIgnoreCase(safe(icd.getMaICD()))) return icd;
        }
        return null;
    }

    // Tìm theo tên
    private ICD findByName(String name) {
        if (name == null || name.isBlank()) return null;
        String q = name.trim();
        for (ICD icd : danhMucIcd) {
            if (q.equalsIgnoreCase(safe(icd.getTenBenh()))) return icd;
        }
        return null;
    }

    // Lấy bộ sửa ô nội dung chữ
    private static String getEditorText(JComboBox<String> cmpKhamBenhChonChanDoanICDDieuKhien3) {
        if (cmpKhamBenhChonChanDoanICDDieuKhien3 == null) return "";
        Object val = cmpKhamBenhChonChanDoanICDDieuKhien3.isEditable() ? cmpKhamBenhChonChanDoanICDDieuKhien3.getEditor().getItem() : cmpKhamBenhChonChanDoanICDDieuKhien3.getSelectedItem();
        return val == null ? "" : val.toString().trim();
    }

    // Gán bộ sửa ô nội dung chữ
    private static void setEditorText(JComboBox<String> cmpKhamBenhChonChanDoanICDDieuKhien2, String text) {
        if (cmpKhamBenhChonChanDoanICDDieuKhien2 == null) return;
        cmpKhamBenhChonChanDoanICDDieuKhien2.setSelectedItem(text);
        if (cmpKhamBenhChonChanDoanICDDieuKhien2.isEditable() && cmpKhamBenhChonChanDoanICDDieuKhien2.getEditor() != null) {
            cmpKhamBenhChonChanDoanICDDieuKhien2.getEditor().setItem(text);
        }
    }

    // Chuẩn hóa
    private static String normalize(String text) {
        if (text == null) return "";
        String nfd = Normalizer.normalize(text.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").replace('đ', 'd');
    }

    // Lấy giá trị an toàn
    private static String safe(String val) {
        return val == null ? "" : val.trim();
    }
}
