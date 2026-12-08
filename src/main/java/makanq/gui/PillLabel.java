package makanq.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/**
 * A small rounded "pill" label, e.g. a green READY tag or an orange 20% OFF tag.
 * The colours are picked from the text (setStyleFor), so the same class works
 * for order statuses, suggestion types and open/closed badges.
 */
public class PillLabel extends JLabel {

    private Color pillColor = Theme.GREY_BG;

    public PillLabel(String text) {
        super(text, SwingConstants.CENTER);
        setFont(Theme.SMALL_BOLD);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        setStyleFor(text);
    }

    /** Chooses the pill colours based on the text. */
    public final void setStyleFor(String text) {
        setText(text);
        String t = text == null ? "" : text.toUpperCase();
        if (t.equals("READY") || t.equals("OPEN") || t.equals("ACTIVE") || t.startsWith("AI")) {
            setColors(Theme.GREEN_BG, Theme.GREEN);
        } else if (t.equals("PENDING") || t.equals("SLOW") || t.equals("UPCOMING") || t.startsWith("SMART")) {
            setColors(Theme.AMBER_BG, Theme.AMBER);
        } else if (t.equals("PREPARING") || t.equals("PEAK-HOUR") || t.equals("STAR")) {
            setColors(Theme.BLUE_BG, Theme.BLUE);
        } else if (t.equals("CANCELLED") || t.equals("CLOSED") || t.equals("DECLINING")) {
            setColors(Theme.RED_BG, Theme.RED);
        } else if (t.endsWith("OFF")) {
            setColors(Theme.PRIMARY_LIGHT, Theme.PRIMARY_DARK);
        } else {
            setColors(Theme.GREY_BG, Theme.MUTED);
        }
    }

    public void setColors(Color background, Color foreground) {
        this.pillColor = background;
        setForeground(foreground);
        repaint();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (isOpaque()) { // table cells: fill the row colour first
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        if (getText() != null && !getText().isEmpty()) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Dimension pref = getPreferredSize();
            int w = Math.min(getWidth() - 4, pref.width);
            int h = Math.min(getHeight() - 4, pref.height);
            int x = (getWidth() - w) / 2;
            int y = (getHeight() - h) / 2;
            g2.setColor(pillColor);
            g2.fillRoundRect(x, y, w, h, h, h);
            g2.dispose();
        }
        getUI().paint(g, this); // draw only the text (no background fill over the pill)
    }
}
