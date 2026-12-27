package vn.clinicmanagement.domain.inventory;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Dịch vụ phân bổ tồn kho theo nguyên tắc FEFO (hết hạn trước xuất trước). */
public class FEFOPhanBoDichVu {
    public record AllocationLine(
        TonKho batch, // Lô tồn kho được chọn
        BigDecimal quantityToTake, // Số lượng cần lấy từ lô
        BigDecimal quantityBefore // Số lượng tồn kho trước khi lấy
    ) {}


    // Phân bổ tồn kho theo nguyên tắc FEFO nhận vào danh sách các lô tồn kho và số lượng cần xuất, trả về danh sách các AllocationLine ( danh sách phân bổ được trả về).
    public List<AllocationLine> allocateFefo(List<TonKho> batches, BigDecimal requiredQty) {
        if (requiredQty == null || requiredQty.compareTo(BigDecimal.ZERO) <= 0) return List.of();
        List<TonKho> daSapXep = batches.stream() // create 1 luồn xử lý dữ liệu từ danh sách các lô tồn kho.
                .filter(b -> b.getSoLuongTon().compareTo(BigDecimal.ZERO) > 0)
                .sorted(Comparator.comparing(TonKho::getHanSuDung))
                .toList();
        List<AllocationLine> res = new ArrayList<>();
        BigDecimal rem = requiredQty; // Số lượng còn thiếu
        for (TonKho b : daSapXep) {
            if (rem.compareTo(BigDecimal.ZERO) <= 0) break;
            BigDecimal lay = b.getSoLuongTon().min(rem); // số lượng cần lấy từ lô tồn kho hiện tại
            res.add(new AllocationLine(b, lay, b.getSoLuongTon()));
            rem = rem.subtract(lay);
        }
        if (rem.compareTo(BigDecimal.ZERO) > 0) throw new IllegalStateException("Không đủ tồn kho.");
        return res;
    }
}
