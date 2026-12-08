package makanq.gui;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/**
 * A simple bar chart drawn with paintComponent (no external libraries).
 * Labels and values are plain parallel arrays.
 */
public class BarChartPanel extends JPanel {

    private String title = "";
    private String[] labels = new String[0];
    private double[] values = new double[0];

    public BarChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(500, 260));
    }

    /** Sets new data and repaints. */
    public void setData(String title, String[] labels, double[] values) {
        this.title = title;
        this.labels = labels;
        this.values = values;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        // background card
        g2.setColor(Theme.SURFACE);
        g2.fillRoundRect(0, 0, w - 1, h - 1, Theme.RADIUS, Theme.RADIUS);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, w - 1, h - 1, Theme.RADIUS, Theme.RADIUS);

        g2.setFont(Theme.BODY_BOLD);
        g2.setColor(Theme.TEXT);
        g2.drawString(title, 16, 26);

        if (values.length == 0) {
            g2.setFont(Theme.BODY);
            g2.setColor(Theme.MUTED);
            g2.drawString("No data yet", w / 2 - 40, h / 2);
            g2.dispose();
            return;
        }

        double max = 0;
        for (int i = 0; i < values.length; i++) {
            max = Math.max(max, values[i]);
        }
        if (max == 0) {
            max = 1;
        }
        int left = 20;
        int right = 20;
        int top = 50;
        int bottom = 40;
        int chartH = h - top - bottom;
        int slot = (w - left - right) / values.length;
        int barW = Math.max(6, (int) (slot * 0.6));

        // base line
        g2.setColor(Theme.BORDER);
        g2.drawLine(left, h - bottom, w - right, h - bottom);

        g2.setFont(Theme.SMALL);
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < values.length; i++) {
            int barH = (int) (values[i] / max * (chartH - 14));
            int x = left + i * slot + (slot - barW) / 2;
            int y = h - bottom - barH;
            g2.setColor(values[i] == max ? Theme.PRIMARY : new java.awt.Color(0xF4A06B));
            g2.fillRoundRect(x, y, barW, barH, 6, 6);

            // value above the bar
            String v = values[i] >= 100 ? String.format("%.0f", values[i]) : String.format("%.1f", values[i]);
            g2.setColor(Theme.TEXT);
            g2.drawString(v, x + (barW - fm.stringWidth(v)) / 2, y - 4);

            // label under the bar (shortened to fit)
            String label = labels[i];
            while (label.length() > 1 && fm.stringWidth(label) > slot - 2) {
                label = label.substring(0, label.length() - 1);
            }
            g2.setColor(Theme.MUTED);
            g2.drawString(label, left + i * slot + (slot - fm.stringWidth(label)) / 2, h - bottom + 18);
        }
        g2.dispose();
    }
}
