package makanq.gui;

import java.awt.Component;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

/**
 * Table cell renderer that draws a coloured pill (PENDING, READY, ...)
 * instead of plain text.
 */
public class StatusRenderer implements TableCellRenderer {

    private final PillLabel pill = new PillLabel("");

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
            boolean hasFocus, int row, int column) {
        pill.setStyleFor(value == null ? "" : value.toString());
        pill.setOpaque(true);
        pill.setBackground(isSelected ? Theme.SELECTION : (row % 2 == 0 ? Theme.SURFACE : Theme.ROW_ALT));
        return pill;
    }
}
