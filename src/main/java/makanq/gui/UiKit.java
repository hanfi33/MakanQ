package makanq.gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

/**
 * Factory methods for the styled Swing widgets used everywhere:
 * flat buttons with hover, rounded cards, tables with alternating rows,
 * status pills, headings and simple form dialogs.
 */
public final class UiKit {

    /** Utility class. */
    private UiKit() {
    }

    // ---------------------------------------------------------------- buttons

    /** Filled orange button (main action). */
    public static JButton primaryButton(String text) {
        return flatButton(text, Theme.PRIMARY, Theme.PRIMARY_DARK, Color.WHITE);
    }

    /** White button with dark text (secondary action). */
    public static JButton secondaryButton(String text) {
        return flatButton(text, Theme.SURFACE, Theme.PRIMARY_LIGHT, Theme.TEXT);
    }

    /** Red button for destructive actions (remove, cancel). */
    public static JButton dangerButton(String text) {
        return flatButton(text, Theme.RED_BG, new Color(0xF8C9C9), Theme.RED);
    }

    /**
     * A flat button with rounded corners that changes colour on hover.
     */
    public static JButton flatButton(String text, Color normal, Color hover, Color fg) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = (Color) getClientProperty("bg");
                if (!isEnabled()) {
                    bg = Theme.GREY_BG;
                }
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                if (normal.equals(Theme.SURFACE)) {
                    g2.setColor(Theme.BORDER);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.putClientProperty("bg", normal);
        b.setFont(Theme.BODY_BOLD);
        b.setForeground(fg);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                b.putClientProperty("bg", hover);
                b.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                b.putClientProperty("bg", normal);
                b.repaint();
            }
        });
        return b;
    }

    // ---------------------------------------------------------------- panels and labels

    /** A white panel with rounded corners and a soft border. */
    public static JPanel card(LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, Theme.RADIUS, Theme.RADIUS);
                g2.setColor(Theme.BORDER);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, Theme.RADIUS, Theme.RADIUS);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBackground(Theme.SURFACE);
        p.setBorder(padding(Theme.PAD));
        return p;
    }

    /** A transparent panel (for grouping). */
    public static JPanel clear(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    /** A row of components aligned left with a small gap. */
    public static JPanel row(Component... parts) {
        JPanel p = clear(new FlowLayout(FlowLayout.LEFT, 8, 0));
        for (int i = 0; i < parts.length; i++) {
            p.add(parts[i]);
        }
        return p;
    }

    public static Border padding(int size) {
        return BorderFactory.createEmptyBorder(size, size, size, size);
    }

    public static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.HEADING);
        l.setForeground(Theme.TEXT);
        return l;
    }

    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.BODY);
        l.setForeground(Theme.TEXT);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.SMALL);
        l.setForeground(Theme.MUTED);
        return l;
    }

    /** A read-only, word-wrapping text area. */
    public static JTextArea textArea(boolean monospace) {
        JTextArea t = new JTextArea();
        t.setEditable(false);
        t.setLineWrap(!monospace);   // keep report columns aligned
        t.setWrapStyleWord(true);
        t.setFont(monospace ? Theme.MONO : Theme.BODY);
        t.setForeground(Theme.TEXT);
        t.setBorder(padding(10));
        return t;
    }

    public static JScrollPane scroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.getViewport().setBackground(Theme.SURFACE);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    /** A small stat card: muted caption above a big number. */
    public static JPanel statCard(String caption, JLabel valueLabel) {
        JPanel c = card(new BorderLayout(0, 4));
        valueLabel.setFont(Theme.BIG_NUMBER);
        valueLabel.setForeground(Theme.PRIMARY_DARK);
        c.add(muted(caption), BorderLayout.NORTH);
        c.add(valueLabel, BorderLayout.CENTER);
        return c;
    }

    // ---------------------------------------------------------------- tables

    /**
     * A styled JTable: taller rows, alternating colours, orange selection,
     * bold header and single-row selection.
     */
    public static JTable table(ArrayTableModel model) {
        JTable t = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                if (!isRowSelected(row) && !(c instanceof PillLabel)) {
                    c.setBackground(row % 2 == 0 ? Theme.SURFACE : Theme.ROW_ALT);
                }
                return c;
            }
        };
        t.setFont(Theme.BODY);
        t.setRowHeight(30);
        t.setShowVerticalLines(false);
        t.setGridColor(Theme.BORDER);
        t.setSelectionBackground(Theme.SELECTION);
        t.setSelectionForeground(Theme.TEXT);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        t.setIntercellSpacing(new Dimension(0, 1));
        JTableHeader h = t.getTableHeader();
        h.setFont(Theme.SMALL_BOLD);
        h.setBackground(Theme.PRIMARY_LIGHT);
        h.setForeground(Theme.TEXT);
        h.setReorderingAllowed(false);
        DefaultTableCellRenderer cell = new DefaultTableCellRenderer();
        cell.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        t.setDefaultRenderer(Object.class, cell);
        return t;
    }

    /** Sets preferred column widths (pixels), one per column. */
    public static void columnWidths(JTable t, int... widths) {
        for (int i = 0; i < widths.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** Shows a coloured status pill in one column. */
    public static void usePills(JTable t, int column) {
        t.getColumnModel().getColumn(column).setCellRenderer(new StatusRenderer());
    }

    // ---------------------------------------------------------------- dialogs

    /** Shows an error message (used for every caught custom exception). */
    public static void showError(Component parent, Exception e) {
        JOptionPane.showMessageDialog(parent, e.getMessage(), "Oops - " + friendlyName(e),
                JOptionPane.WARNING_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "MakanQ", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** "OutOfStockException" -> "Out Of Stock" for the dialog title. */
    private static String friendlyName(Exception e) {
        String name = e.getClass().getSimpleName().replace("Exception", "");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (i > 0 && Character.isUpperCase(c)) {
                sb.append(' ');
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /**
     * Shows a simple form (label + field per row) in an OK/Cancel dialog.
     * Escape or Cancel closes it.
     *
     * @return true if the user pressed OK
     */
    public static boolean formDialog(Component parent, String title, String[] labels, JComponent[] fields) {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < labels.length; i++) {
            gc.gridx = 0;
            gc.gridy = i;
            gc.fill = GridBagConstraints.NONE;
            gc.weightx = 0;
            form.add(label(labels[i]), gc);
            gc.gridx = 1;
            gc.fill = GridBagConstraints.HORIZONTAL;
            gc.weightx = 1;
            fields[i].setFont(Theme.BODY);
            fields[i].setPreferredSize(new Dimension(240, 30));
            form.add(fields[i], gc);
        }
        return JOptionPane.showConfirmDialog(parent, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }
}
