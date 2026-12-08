package makanq.gui;

import javax.swing.table.AbstractTableModel;

/**
 * A table model backed by a plain 2D array (Object[][]) instead of the
 * Vector-based DefaultTableModel, so the GUI also follows the
 * "no Java Collections" rule. Cells are read-only.
 */
public class ArrayTableModel extends AbstractTableModel {

    private final String[] columns;
    private Object[][] rows = new Object[0][];

    public ArrayTableModel(String[] columns) {
        this.columns = columns;
    }

    /** Replaces all rows and tells the JTable to repaint. */
    public void setRows(Object[][] newRows) {
        this.rows = newRows;
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return rows.length;
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Object getValueAt(int row, int column) {
        return rows[row][column];
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }
}
