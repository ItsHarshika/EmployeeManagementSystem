package ems.ui;

import java.awt.BorderLayout;
import java.util.*;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Reusable table with a button bar. */
class TablePanel extends JPanel {
    interface Action { void run() throws Exception; }

    final JPanel bar = new JPanel();
    private final Supplier<List<Object[]>> source;
    private final List<Object[]> data = new ArrayList<>();
    private final DefaultTableModel model;
    private final JTable table;

    TablePanel(Supplier<List<Object[]>> source, String... columns) {
        super(new BorderLayout());
        this.source = source;
        model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(24);
        add(new JScrollPane(table));
        add(bar, BorderLayout.SOUTH);
        button("Refresh", () -> { });
    }

    void button(String text, Action action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> {
            try {
                action.run();
                refresh();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });
        bar.add(b);
    }

    void refresh() {
        try {
            List<Object[]> rows = source.get();
            data.clear();
            data.addAll(rows);
            model.setRowCount(0);
            data.forEach(model::addRow);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Could not load: " + ex.getMessage());
        }
    }

    List<Object[]> selected() {
        if (table.getSelectedRow() < 0) throw new IllegalStateException("Select a row first.");
        return Arrays.stream(table.getSelectedRows()).mapToObj(data::get).toList();
    }
}
