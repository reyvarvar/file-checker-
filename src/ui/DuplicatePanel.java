package ui;

import model.*;
import rule.MediaAndJunkRule;
import service.DocuRadarService;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import static ui.UiStyle.*;

@SuppressWarnings("serial")
final class DuplicatePanel extends JPanel {
    private final MainFrame app;
    private List<ClassificationResult> candidates = List.of();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Pilih","Kelompok","Lokasi File","Ukuran"},0) {
        public Class<?> getColumnClass(int col) { return col == 0 ? Boolean.class : String.class; }
        public boolean isCellEditable(int row,int col) { return col == 0; }
    };
    DuplicatePanel(MainFrame app) {
        super(new BorderLayout(6,8));
        this.app = app;
        add(new JLabel("Centang salinan atau file kosong untuk dipindahkan ke karantina."),BorderLayout.NORTH);
        JTable table = table(model);
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        add(new JScrollPane(table));
        add(row(primary("Pindahkan ke Karantina",this::quarantine)),BorderLayout.SOUTH);
    }
    private void quarantine() {
        var rows = new ArrayList<ClassificationResult>();
        for (int i=0;i<candidates.size();i++)
            if (Boolean.TRUE.equals(model.getValueAt(i,0))) rows.add(candidates.get(i).withDestination(MediaAndJunkRule.QUARANTINE));
        if (rows.isEmpty()) { app.error(new IllegalStateException("Centang file yang ingin dikarantina.")); return; }
        app.work("Karantina",m -> app.service.move(rows,m),() -> {});
    }
    void refresh() {
        candidates = app.service.results().stream().filter(r -> DocuRadarService.JUNK.equals(r.status()))
                .sorted(Comparator.comparing(r -> r.item().digest())).toList();
        model.setRowCount(0);
        for (var r : candidates) model.addRow(new Object[]{false,r.item().size() == 0 ? "0 KB" :
                "SHA-256 · " + r.item().digest().substring(0,12),r.item().path().toString(),FileItem.formatSize(r.item().size())});
    }
}
