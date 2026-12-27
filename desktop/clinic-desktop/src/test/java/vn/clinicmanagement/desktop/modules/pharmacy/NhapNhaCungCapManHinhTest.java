package vn.clinicmanagement.desktop.modules.pharmacy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu;
import vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap.NhapThuocTuNhaCungCapBieuMau;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class NhapNhaCungCapManHinhTest {
    @AfterEach
    void logout() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void addsDrugLineCalculatesTotalAndPostsReceipt() throws Exception {
        PhienThuNganKiemThu.login("PHARMACIST");
        AtomicReference<IPhieuNhapNhaCungCapRepository.DraftReceipt> daLuuBanNhap = new AtomicReference<>();
        CountDownLatch refreshed = new CountDownLatch(1);

        IPhieuNhapNhaCungCapRepository dichVu = new IPhieuNhapNhaCungCapRepository() {
            public List<Warehouse> getDanhSachKho(PhanQuyenNguCanh auth) {
                return List.of(new Warehouse(1, "Kho Nhà Thuốc"));
            }

            public List<Supplier> getDanhSachNhaCungCap(PhanQuyenNguCanh auth) {
                return List.of(new Supplier(5, "Dược Hậu Giang", "1800156", "02923", "dhg@test.vn", "Cần Thơ"));
            }

            public KetQua<Supplier> saveNhaCungCap(Supplier supplier, PhanQuyenNguCanh auth) {
                return KetQua.success(supplier);
            }

            public List<DrugOption> getDanhSachThuoc(PhanQuyenNguCanh auth) {
                return List.of(new DrugOption(9, "PARA500", "Paracetamol 500mg", "Viên", "500mg", "500mg",
                        "Việt Nam", "DHG", "VD-001", "Giảm đau", BigDecimal.valueOf(1000), BigDecimal.valueOf(1500)));
            }

            public KetQua<String> savePhieuNhapNhaCungCap(DraftReceipt receipt, PhanQuyenNguCanh auth) {
                daLuuBanNhap.set(receipt);
                return KetQua.success("PNK-TEST-01");
            }
        };

        NhapThuocTuNhaCungCapBieuMau[] boChua = {null};
        SwingUtilities.invokeAndWait(() -> boChua[0] = new NhapThuocTuNhaCungCapBieuMau(dichVu, 1, refreshed::countDown));
        for (int i = 0; i < 100; i++) {
            boolean[] sanSang = {false};
            SwingUtilities.invokeAndWait(() -> {
                var ncc = findField(boChua[0], JComboBox.class, "Tên NCC:");
                var thuoc = findField(boChua[0], JComboBox.class, "Tên thuốc:");
                sanSang[0] = ncc != null && ncc.getItemCount() > 0 && thuoc != null && thuoc.getItemCount() > 0;
            });
            if (sanSang[0]) break;
            Thread.sleep(20);
        }

        SwingUtilities.invokeAndWait(() -> {
            var p = boChua[0];
            p.setSize(1240, 680);
            setFieldNearLabel(p, "SL nhập:", "10");
            setFieldNearLabel(p, "Giá mua:", "2000");
            setFieldNearLabel(p, "Số lô:", "LO-99");
            setExpiry(p, "31", "12", "2028");
            findButton(p, "Thêm Dòng (Ctrl+A)").doClick();

            assertEquals(1, p.getDrugTable().getRowCount());
            findButton(p, "Nhập Kho").doClick();
        });

        assertTrue(refreshed.await(5, TimeUnit.SECONDS));
        assertNotNull(daLuuBanNhap.get());
        assertTrue(daLuuBanNhap.get().ghiNhanTonKho());
        assertEquals(0, new BigDecimal("20000.00").compareTo(daLuuBanNhap.get().calculateTongTienPhieuNhap()));
        assertEquals("LO-99", daLuuBanNhap.get().cacDong().get(0).lo());
    }

    @Test
    void convertsBoxUnitToBaseUnitQuantityAndCost() throws Exception {
        PhienThuNganKiemThu.login("PHARMACIST");
        AtomicReference<IPhieuNhapNhaCungCapRepository.DraftReceipt> daLuuBanNhap = new AtomicReference<>();
        CountDownLatch refreshed = new CountDownLatch(1);

        IPhieuNhapNhaCungCapRepository dichVu = new IPhieuNhapNhaCungCapRepository() {
            public List<Warehouse> getDanhSachKho(PhanQuyenNguCanh auth) {
                return List.of(new Warehouse(1, "Kho Nhà Thuốc"));
            }

            public List<Supplier> getDanhSachNhaCungCap(PhanQuyenNguCanh auth) {
                return List.of(new Supplier(5, "Dược Hậu Giang", "1800156", "02923", "dhg@test.vn", "Cần Thơ"));
            }

            public KetQua<Supplier> saveNhaCungCap(Supplier supplier, PhanQuyenNguCanh auth) {
                return KetQua.success(supplier);
            }

            public List<DrugOption> getDanhSachThuoc(PhanQuyenNguCanh auth) {
                return List.of(new DrugOption(9, "PARA500", "Paracetamol 500mg", "Viên", "500mg", "500mg",
                        "Việt Nam", "DHG", "VD-001", "Giảm đau", BigDecimal.valueOf(1000), BigDecimal.valueOf(1500),
                        List.of(
                                new UnitOption("Viên", BigDecimal.ONE, BigDecimal.valueOf(1500), true),
                                new UnitOption("Hộp", BigDecimal.valueOf(100), BigDecimal.valueOf(140000), false))));
            }

            public KetQua<String> savePhieuNhapNhaCungCap(DraftReceipt receipt, PhanQuyenNguCanh auth) {
                daLuuBanNhap.set(receipt);
                return KetQua.success("PNK-CONV-01");
            }
        };

        NhapThuocTuNhaCungCapBieuMau[] boChua = {null};
        SwingUtilities.invokeAndWait(() -> boChua[0] = new NhapThuocTuNhaCungCapBieuMau(dichVu, 1, refreshed::countDown));
        for (int i = 0; i < 100; i++) {
            boolean[] sanSang = {false};
            SwingUtilities.invokeAndWait(() -> {
                var dv = findField(boChua[0], JComboBox.class, "ĐV nhập:");
                sanSang[0] = dv != null && dv.getItemCount() == 2;
            });
            if (sanSang[0]) break;
            Thread.sleep(20);
        }

        SwingUtilities.invokeAndWait(() -> {
            var p = boChua[0];
            p.setSize(1240, 680);
            var dv = findField(p, JComboBox.class, "ĐV nhập:");
            dv.setSelectedIndex(1); // Hộp (×100)
            setFieldNearLabel(p, "SL nhập:", "10");
            setFieldNearLabel(p, "Giá mua:", "200000");
            setFieldNearLabel(p, "Số lô:", "LO-BOX");
            setExpiry(p, "31", "12", "2028");
            var truongCoSoSoLuong = findField(p, JTextField.class, "Số lượng:");
            assertEquals("1000", truongCoSoSoLuong.getText());
            findButton(p, "Thêm Dòng (Ctrl+A)").doClick();
            findButton(p, "Nhập Kho").doClick();
        });

        assertTrue(refreshed.await(5, TimeUnit.SECONDS));
        assertNotNull(daLuuBanNhap.get());
        var dongChiTiet = daLuuBanNhap.get().cacDong().get(0);
        assertEquals("Hộp", dongChiTiet.donVi());
        assertEquals(0, BigDecimal.valueOf(100).compareTo(dongChiTiet.tyLeQuyDoi()));
        assertEquals(0, BigDecimal.valueOf(10).compareTo(dongChiTiet.soLuong()));
        assertEquals(0, BigDecimal.valueOf(1000).compareTo(dongChiTiet.calculateSoLuongCoSo()));
        assertEquals(0, new BigDecimal("2000.00").compareTo(dongChiTiet.calculateGiaThucTeDonViCoSo()));
        assertEquals(0, new BigDecimal("2000000.00").compareTo(daLuuBanNhap.get().calculateTongTienPhieuNhap()));
    }

    private static JButton findButton(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) return b;
            if (c instanceof Container nested) {
                JButton timThay = findButton(nested, text);
                if (timThay != null) return timThay;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <T extends JComponent> T findField(Container root, Class<T> type, String label) {
        Component[] comps = root.getComponents();
        for (int i = 0; i < comps.length - 1; i++) {
            if (comps[i] instanceof JLabel l && label.equals(l.getText()) && type.isInstance(comps[i + 1])) {
                return type.cast(comps[i + 1]);
            }
            if (comps[i] instanceof Container nested) {
                T timThay = findField(nested, type, label);
                if (timThay != null) return timThay;
            }
        }
        if (comps.length > 0 && comps[comps.length - 1] instanceof Container nested) {
            return findField(nested, type, label);
        }
        return null;
    }

    private static void setFieldNearLabel(Container root, String label, String value) {
        JTextField f = findField(root, JTextField.class, label);
        assertNotNull(f, "Missing field for " + label);
        f.setText(value);
    }

    private static void setExpiry(Container root, String d, String m, String y) {
        JPanel p = findField(root, JPanel.class, "Hạn SD:");
        assertNotNull(p);
        ((JTextField) p.getComponent(0)).setText(d);
        ((JTextField) p.getComponent(1)).setText(m);
        ((JTextField) p.getComponent(2)).setText(y);
    }
}
