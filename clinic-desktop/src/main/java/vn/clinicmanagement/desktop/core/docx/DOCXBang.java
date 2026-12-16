package vn.clinicmanagement.desktop.core.docx;

import java.util.ArrayList;
import java.util.List;

/**
 * Biểu diễn bảng trong tài liệu DOCX (WordprocessingML Table).
 */
public class DOCXBang {
    private final List<List<String>> rows = new ArrayList<>();
    private final List<Integer> columnWidthsPercent = new ArrayList<>();
    private final List<String> columnAlignments = new ArrayList<>();
    private boolean hasHeader = true;
    private boolean showBorders = true;

    public DOCXBang() {}

    public DOCXBang(boolean hasHeader) {
        this.hasHeader = hasHeader;
    }

    // Gán cột widths phần trăm
    public void setColumnWidthsPercent(int... widths) {
        columnWidthsPercent.clear();
        for (int w : widths) {
            columnWidthsPercent.add(w);
        }
    }

    // Gán cột alignments
    public void setColumnAlignments(String... alignments) {
        columnAlignments.clear();
        if (alignments == null) return;
        for (String a : alignments) {
            columnAlignments.add(a != null && !a.isBlank() ? a.trim().toLowerCase() : "left");
        }
    }

    // Thêm dòng
    public void addRow(String... cells) {
        List<String> row = new ArrayList<>();
        for (String c : cells) {
            row.add(c != null ? c : "");
        }
        rows.add(row);
    }

    // Lấy các dòng
    public List<List<String>> getRows() {
        return rows;
    }

    // Lấy cột widths phần trăm
    public List<Integer> getColumnWidthsPercent() {
        return columnWidthsPercent;
    }

    // Lấy cột alignments
    public List<String> getColumnAlignments() {
        return columnAlignments;
    }

    // Kiểm tra xem có phải has phần đầu
    public boolean isHasHeader() {
        return hasHeader;
    }

    // Gán has phần đầu
    public void setHasHeader(boolean hasHeader) {
        this.hasHeader = hasHeader;
    }

    /** Controls whether Word draws the table grid. Defaults to true for existing tabular forms. */
    public boolean isShowBorders() {
        return showBorders;
    }

    public void setShowBorders(boolean showBorders) {
        this.showBorders = showBorders;
    }
}
