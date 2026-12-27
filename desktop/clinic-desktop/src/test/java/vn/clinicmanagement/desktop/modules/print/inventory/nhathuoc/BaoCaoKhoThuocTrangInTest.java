package vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.BaoCaoKetQua;
import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import static org.junit.jupiter.api.Assertions.*;

class BaoCaoKhoThuocTrangInTest {
    @Test void paginationKeepsAllRowsAndAmounts() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            List<List<Object>> rows=new ArrayList<>();
            for(int i=0;i<70;i++) rows.add(List.of("PX-"+i,"Thuốc có tên dài để kiểm tra xuống dòng và phân trang "+i,new BigDecimal("12345.75")));
            var data=new BaoCaoKetQua("Báo cáo doanh thu",List.of("Số phiếu","Tên thuốc / Vật tư","Doanh thu"),rows,"Tổng doanh thu 864,202.50đ");
            var pages=BaoCaoKhoThuocTrangIn.cacTrang(data,LocalDateTime.of(2026,12,1,0,0),LocalDateTime.of(2027,1,1,0,0));
            assertTrue(pages.size()>1);
            List<JTable> tables=new ArrayList<>();
            for(var page:pages){page.setSize(page.getPreferredSize());layout(page);collect(page,tables);}
            assertEquals(70,tables.stream().mapToInt(JTable::getRowCount).sum());
            assertEquals(1,tables.get(0).getValueAt(0,0));
            assertEquals("PX-0",tables.get(0).getValueAt(0,1));
            var last=tables.get(tables.size()-1);assertEquals("PX-69",last.getValueAt(last.getRowCount()-1,1));
            assertEquals(70,last.getValueAt(last.getRowCount()-1,0));
            assertEquals(new BigDecimal("12345.75"),last.getValueAt(0,3));
            for(var table:tables) assertTrue(table.getHeight()<=412);
        });
    }
    @Test void emptyReportStillHasOnePrintablePage() {
        var data=new BaoCaoKetQua("Báo cáo hoàn trả",List.of("Mã","Thành tiền"),List.of(),"Không có dữ liệu");
        var now=LocalDateTime.now();
        assertEquals(1,BaoCaoKhoThuocTrangIn.cacTrang(data,now,now.plusDays(1)).size());
    }
    private static void layout(Container c){c.doLayout();for(var child:c.getComponents())if(child instanceof Container nested)layout(nested);}
    private static void collect(Container c,List<JTable> tables){for(var child:c.getComponents()){if(child instanceof JTable t)tables.add(t);else if(child instanceof Container nested)collect(nested,tables);}}
}
