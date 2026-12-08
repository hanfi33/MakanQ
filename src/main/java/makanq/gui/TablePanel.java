package makanq.gui;

import java.awt.CardLayout;
import java.awt.Font;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;

/**
 * A styled table that shows a friendly message ("No orders yet") instead of
 * an empty white box when there are no rows.
 */
public class TablePanel extends JPanel {

    private final ArrayTableModel model;
    private final JTable table;
    private final CardLayout cards = new CardLayout();

    public TablePanel(String[] columns, String emptyMessage) {
        setLayout(cards);
        setOpaque(false);
        model = new ArrayTableModel(columns);
        table = UiKit.table(model);
        JLabel empty = new JLabel(emptyMessage, SwingConstants.CENTER);
        empty.setFont(Theme.BODY.deriveFont(Font.ITALIC));
        empty.setForeground(Theme.MUTED);
        JPanel emptyCard = UiKit.card(new java.awt.BorderLayout());
        emptyCard.add(empty);
        add(UiKit.scroll(table), "table");
        add(emptyCard, "empty");
    }

    /** Replaces the rows and switches between the table and the empty message. */
    public void setRows(Object[][] rows) {
        model.setRows(rows);
        cards.show(this, rows.length == 0 ? "empty" : "table");
    }

    public JTable getTable() {
        return table;
    }

    /** Selects the row whose column holds the given value (keeps selection after refresh). */
    public void reselect(int column, Object value) {
        if (value == null) {
            return;
        }
        for (int r = 0; r < model.getRowCount(); r++) {
            if (value.equals(model.getValueAt(r, column))) {
                table.setRowSelectionInterval(r, r);
                return;
            }
        }
    }

    /** @return the value in a column of the selected row, or null if nothing is selected */
    public Object selectedValue(int column) {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return model.getValueAt(table.convertRowIndexToModel(row), column);
    }
}
