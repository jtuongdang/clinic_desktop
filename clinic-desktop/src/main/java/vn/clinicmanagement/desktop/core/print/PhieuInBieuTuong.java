package vn.clinicmanagement.desktop.core.print;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import java.awt.*;

/**
 * Biểu tượng vector dùng chung cho các nút thanh công cụ phiếu in (Máy in, PDF, Word).
 */
public final class PhieuInBieuTuong implements Icon {

    public enum Kind { PRINTER, PDF, WORD }

    private final Kind kind;
    private final int width;
    private final int height;

    public PhieuInBieuTuong(boolean pdf) {
        this(pdf ? Kind.PDF : Kind.PRINTER, 34, 34);
    }

    public PhieuInBieuTuong(Kind kind, int width, int height) {
        this.kind = kind != null ? kind : Kind.PRINTER;
        this.width = Math.max(12, width);
        this.height = Math.max(12, height);
    }

    // Xử lý bộ in
    public static Icon printer() { return new PhieuInBieuTuong(Kind.PRINTER, 34, 34); }
    // Xử lý bộ in
    public static Icon printer(int w, int h) { return new PhieuInBieuTuong(Kind.PRINTER, w, h); }
    // Xử lý file PDF
    public static Icon pdf() { return new PhieuInBieuTuong(Kind.PDF, 34, 34); }
    // Xử lý file PDF
    public static Icon pdf(int w, int h) { return new PhieuInBieuTuong(Kind.PDF, w, h); }
    // Xử lý file Word
    public static Icon word() { return new PhieuInBieuTuong(Kind.WORD, 34, 34); }
    // Xử lý file Word
    public static Icon word(int w, int h) { return new PhieuInBieuTuong(Kind.WORD, w, h); }

    @Override public int getIconWidth() { return width; }
    @Override public int getIconHeight() { return height; }

    // Vẽ biểu tượng trên giao diện
    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (width != 34 || height != 34) {
            g.scale(width / 34.0, height / 34.0);
        }
        switch (kind) {
            case PDF -> {
                g.setColor(Color.WHITE);
                g.fillPolygon(new int[]{7, 23, 29, 29, 7}, new int[]{1, 1, 7, 32, 32}, 5);
                g.setColor(new Color(140, 155, 150));
                g.drawPolygon(new int[]{7, 23, 29, 29, 7}, new int[]{1, 1, 7, 32, 32}, 5);
                g.setColor(new Color(195, 50, 45));
                g.fillRect(1, 10, 24, 12);
                g.setColor(Color.WHITE);
                g.setFont(UngDungPhongChu.TINY);
                g.drawString("PDF", 2, 20);
            }
            case WORD -> {
                g.setColor(Color.WHITE);
                g.fillPolygon(new int[]{7, 23, 29, 29, 7}, new int[]{1, 1, 7, 32, 32}, 5);
                g.setColor(new Color(45, 95, 165));
                g.drawPolygon(new int[]{7, 23, 29, 29, 7}, new int[]{1, 1, 7, 32, 32}, 5);
                g.setColor(new Color(38, 92, 168));
                g.fillRect(1, 10, 24, 12);
                g.setColor(Color.WHITE);
                g.setFont(UngDungPhongChu.TINY);
                g.drawString("W", 8, 20);
            }
            case PRINTER -> {
                g.setColor(new Color(160, 165, 165));
                g.fillRoundRect(2, 12, 30, 16, 3, 3);
                g.setColor(new Color(190, 210, 220));
                g.fillRect(8, 2, 18, 12);
                g.setColor(new Color(100, 140, 165));
                g.drawRect(8, 2, 18, 12);
                g.setColor(Color.WHITE);
                g.fillRect(9, 21, 16, 11);
                g.setColor(new Color(125, 155, 175));
                g.drawRect(9, 21, 16, 11);
                g.drawLine(12, 25, 22, 25);
                g.drawLine(12, 28, 22, 28);
            }
        }
        g.dispose();
    }
}
