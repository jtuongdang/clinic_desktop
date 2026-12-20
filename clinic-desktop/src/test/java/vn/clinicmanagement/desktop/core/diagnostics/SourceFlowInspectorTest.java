package vn.clinicmanagement.desktop.core.diagnostics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SourceFlowInspectorTest {
    @TempDir Path root;

    private void source(String module, String path, String text) throws Exception {
        Path file = root.resolve(module + "/src/main/java/vn/clinicmanagement/" + path + ".java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static List<SourceFlowInspector.Location> flatten(SourceFlowInspector.Node node) {
        var result = new ArrayList<SourceFlowInspector.Location>();
        result.add(node.location());
        for (var child : node.children()) result.addAll(flatten(child));
        return result;
    }

    @Test void tracesListenerThroughLambdaAndInterfaceToSql() throws Exception {
        source("clinic-desktop", "desktop/demo/Screen", """
                package vn.clinicmanagement.desktop.demo;
                import javax.swing.*;
                import vn.clinicmanagement.application.demo.Handler;
                public class Screen {
                    interface Action { void save(); }
                    JButton button = new JButton();
                    Action action;
                    Screen(Handler handler) {
                        action = () -> handler.handle();
                        button.addActionListener(e -> save());
                    }
                    void save() { action.save(); }
                }
                """);
        source("clinic-application", "application/demo/Handler", """
                package vn.clinicmanagement.application.demo;
                import vn.clinicmanagement.domain.demo.Port;
                public class Handler {
                    Port port;
                    public void handle() { port.persist(); }
                }
                """);
        source("clinic-domain", "domain/demo/Port", """
                package vn.clinicmanagement.domain.demo;
                public interface Port { void persist(); }
                """);
        source("clinic-infrastructure", "infrastructure/demo/Store", """
                package vn.clinicmanagement.infrastructure.demo;
                import vn.clinicmanagement.domain.demo.Port;
                public class Store implements Port {
                    public void persist() { String sql = "INSERT INTO Item VALUES (?)"; }
                }
                """);
        var selection = new DevUiInspector.InspectionResult("Screen.java", "",
                "vn.clinicmanagement.desktop.demo.Screen", "button", 1, "JButton", "Lưu", "",
                List.of(), List.of(), List.of(), List.of());
        var result = SourceFlowInspector.trace(root, selection);
        var locations = flatten(result.root());
        assertTrue(locations.stream().anyMatch(l -> l.method().equals("handle()")), locations.toString());
        assertTrue(locations.stream().anyMatch(l -> l.className().equals("Store") && l.method().equals("persist()")), locations.toString());
        assertTrue(locations.stream().anyMatch(l -> l.kind().equals("SQL") && l.detail().contains("INSERT INTO Item")), locations.toString());
        assertTrue(result.uniqueMethods() >= 3);
        assertFalse(result.truncated());

        source("clinic-infrastructure", "infrastructure/demo/Store", """
                package vn.clinicmanagement.infrastructure.demo;
                import vn.clinicmanagement.domain.demo.Port;
                public class Store implements Port {
                    public void persist() { String sql = "UPDATE Item SET name = ?"; }
                }
                """);
        var updated = flatten(SourceFlowInspector.trace(root, selection).root());
        assertTrue(updated.stream().anyMatch(l -> l.kind().equals("SQL") && l.detail().contains("UPDATE Item")));
        assertFalse(updated.stream().anyMatch(l -> l.kind().equals("SQL") && l.detail().contains("INSERT INTO Item")));
    }
    @Test
    @org.junit.jupiter.api.condition.EnabledIfSystemProperty(named = "clinic.flow.smoke", matches = "true")
    void tracesRealDrugForm() throws Exception {
        var selection = new DevUiInspector.InspectionResult("ThongTinThuocBieuMau.java", "",
                "vn.clinicmanagement.desktop.modules.pharmacy.thuoc.ThongTinThuocBieuMau",
                "btnNhaThuocThongTinThuocLuu2", 67, "JButton", "Lưu", "",
                List.of(), List.of(), List.of(), List.of());
        var result = SourceFlowInspector.trace(selection);
        var locations = flatten(result.root());
        System.out.println("Drug flow: " + result.uniqueMethods() + " methods, " + locations.size() + " nodes");
        assertTrue(locations.stream().anyMatch(l -> l.method().equals("handle()")), locations.toString());
        assertTrue(locations.stream().anyMatch(l -> l.kind().equals("SQL") && l.detail().contains("INSERT INTO Item")), locations.toString());
    }

    @Test
    @org.junit.jupiter.api.condition.EnabledIfSystemProperty(named = "clinic.flow.smoke", matches = "true")
    void tracesRealServiceConfiguration() throws Exception {
        var selection = new DevUiInspector.InspectionResult("CapNhatDichVuBieuMau.java", "",
                "vn.clinicmanagement.desktop.modules.system.dichvu.CapNhatDichVuBieuMau",
                "btnHeThongCapNhatDichVuLuu", 71, "JButton", "Lưu", "",
                List.of(), List.of(), List.of(), List.of());
        var result = SourceFlowInspector.trace(selection);
        var locations = flatten(result.root());
        System.out.println("Service flow: " + result.uniqueMethods() + " methods, " + locations.size() + " nodes");
        assertTrue(locations.stream().anyMatch(l -> l.className().equals("DichVuCauHinhRepository")
                && l.method().equals("saveCauHinhDichVu()")), locations.stream()
                .filter(l -> l.method().contains("CauHinh") || l.kind().equals("Callback có thể")).limit(35).toList().toString());
        assertTrue(locations.stream().anyMatch(l -> l.kind().equals("SQL") && l.detail().contains("UPDATE DanhMucDichVu")));
    }

}
