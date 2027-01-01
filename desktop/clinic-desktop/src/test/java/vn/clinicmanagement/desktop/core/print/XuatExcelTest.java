package vn.clinicmanagement.desktop.core.print;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import javax.xml.parsers.DocumentBuilderFactory;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;
import static org.junit.jupiter.api.Assertions.*;

class XuatExcelTest {
    @TempDir Path thuMuc;

    /** Đọc lại tệp như Excel: mọi phần là XML hợp lệ, trả về ô và kiểu của ô. */
    private static Map<String,String> doc(Path tep) throws Exception {
        var o=new LinkedHashMap<String,String>();
        try (var zip=new ZipFile(tep.toFile())) {
            for (var e:java.util.Collections.list(zip.entries())) {
                Document xml=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(zip.getInputStream(e));
                if (!e.getName().endsWith("sheet1.xml")) continue;
                var cac=xml.getElementsByTagName("c");
                for (int i=0;i<cac.getLength();i++) { var c=(Element)cac.item(i);o.put(c.getAttribute("r"),(c.getAttribute("t").isEmpty()?"số:":"chữ:")+c.getTextContent()); }
            }
        }
        return o;
    }

    @Test void giuMaVaSoDienThoaiNhungTienLaSo() throws Exception {
        Path tep=thuMuc.resolve("a.xlsx");
        XuatExcel.ghi("PHÒNG KHÁM","Báo cáo","Tháng 6",List.of("Mã","Điện thoại","SL","Thành tiền","Đã thu","Ghi chú"),List.of(
                new Object[]{"00123","0901234567",3,"1,234,000","1.500.000 đ","<b>A & B</b>"},
                new Object[]{"BN-1","-",new BigDecimal("2.5000"),"0","-","=1+1\u0001"},
                new Object[]{"X",null,"1.125",BigDecimal.TEN,"500",""}),tep);
        var o=doc(tep);
        assertEquals("chữ:PHÒNG KHÁM",o.get("A1"));assertEquals("chữ:Thành tiền",o.get("D5"));
        assertEquals("chữ:00123",o.get("A6"));assertEquals("chữ:0901234567",o.get("B6"));assertEquals("số:3",o.get("C6"));
        assertEquals("số:1234000",o.get("D6"));assertEquals("số:1500000",o.get("E6"));assertEquals("chữ:<b>A & B</b>",o.get("F6"));
        assertEquals("số:2.5",o.get("C7"));assertEquals("chữ:-",o.get("E7"));assertEquals("chữ:=1+1",o.get("F7"));
        assertEquals("chữ:1.125",o.get("C8"),"số lượng lẻ không được hiểu thành 1125");assertEquals("số:10",o.get("D8"));assertEquals("số:500",o.get("E8"));
    }

    @Test void ghiDeTepCuVaKhongDeLaiTepTam() throws Exception {
        Path tep=thuMuc.resolve("b.xlsx");java.nio.file.Files.writeString(tep,"cũ");
        String[] cot=new String[30];java.util.Arrays.fill(cot,"Cột");Object[] dong=new Object[30];java.util.Arrays.fill(dong,"x");
        XuatExcel.ghi("","T","",List.of(cot),List.<Object[]>of(dong),tep);
        assertEquals("chữ:x",doc(tep).get("AD4"));
        try (var ds=java.nio.file.Files.list(thuMuc)) { assertEquals(1,ds.count()); }
    }
}
