package ui;

import model.*;
import service.DocuRadarService;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.*;
import static ui.UiStyle.*;

@SuppressWarnings("serial")
final class RulePanel extends JPanel {
    private final MainFrame app;
    private final DefaultTableModel model = readOnly("Kategori","Kata kunci dan bobot");
    private final JTable table = table(model);
    private final JTextField name = field("Contoh: Basis Data",18);
    private final JTextField weights = field("sql=70,create table=90",34);
    RulePanel(MainFrame app) {
        super(new BorderLayout(6,8));
        this.app = app;
        table.getSelectionModel().addListSelectionListener(e -> SwingUtilities.invokeLater(() -> {
            int i = table.getSelectedRow();
            if (i >= 0) {
                name.setText(model.getValueAt(i,0).toString());
                weights.setText(model.getValueAt(i,1).toString());
            }
        }));
        add(new JScrollPane(table));
        add(column(row(new JLabel("Kategori"),name,new JLabel("Kata=bobot"),weights),
                row(primary("Tambah",() -> save(false)),button("Ubah Terpilih",() -> save(true)),
                        button("Impor Aturan",() -> transfer(false)),button("Ekspor Aturan",() -> transfer(true)))),BorderLayout.SOUTH);
    }
    private void save(boolean edit) {
        try {
            var list = new ArrayList<>(app.service.categories());
            var rule = DocuRadarService.parseRule(name.getText() + "|" + weights.getText());
            if (edit) {
                int i = table.getSelectedRow();
                if (i < 0) throw new IllegalArgumentException("Pilih kategori untuk diubah.");
                list.set(i,rule);
            } else list.add(rule);
            app.service.saveRules(list);
            refresh();
        } catch (Exception ex) { app.error(ex); }
    }
    private void transfer(boolean export) {
        var file = app.choose(export,export ? "aturan.txt" : null);
        if (file == null) return;
        try {
            if (export) app.service.exportRules(file);
            else { app.service.saveRules(app.service.readRules(file)); refresh(); }
        } catch (Exception ex) { app.error(ex); }
    }
    void refresh() {
        model.setRowCount(0);
        for (var c : app.service.categories()) model.addRow(new Object[]{c.name(),
                DocuRadarService.formatRule(c).substring(c.name().length()+1)});
    }
}
