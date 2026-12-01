package ui;

import model.FileItem;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;
import static ui.UiStyle.*;

@SuppressWarnings("serial")
final class SearchPanel extends JPanel {
    private final MainFrame app;
    private final JTextField query = field("Kata dari nama atau isi file…",32);
    private final DefaultTableModel model = readOnly("Nama File","Lokasi","Ukuran");
    private final JTable table = table(model);
    private final JTextArea snippet = new JTextArea(4,50);
    private List<FileItem> hits = List.of();
    SearchPanel(MainFrame app) {
        super(new BorderLayout(6,8));
        this.app = app;
        add(row(new JLabel("Kata kunci"),query),BorderLayout.NORTH);
        add(new JScrollPane(table));
        snippet.setEditable(false);
        snippet.setLineWrap(true);
        snippet.setWrapStyleWord(true);
        add(column(new JScrollPane(snippet),row(button("Buka File",() -> open(false)),
                button("Buka Lokasi Folder",() -> open(true)))),BorderLayout.SOUTH);
        query.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { SwingUtilities.invokeLater(SearchPanel.this::refresh); }
            public void removeUpdate(DocumentEvent e) { insertUpdate(e); }
            public void changedUpdate(DocumentEvent e) { insertUpdate(e); }
        });
        table.getSelectionModel().addListSelectionListener(e -> SwingUtilities.invokeLater(this::preview));
    }
    private FileItem selected() {
        int row = table.getSelectedRow();
        return row < 0 || row >= hits.size() ? null : hits.get(row);
    }
    private void preview() {
        FileItem item = selected();
        if (item == null) { snippet.setText("Pilih hasil untuk melihat cuplikan."); return; }
        String content = item.content().replaceAll("\\s+"," ").strip();
        int at = -1;
        for (String token : FileItem.words(query.getText()).split(" ")) {
            at = content.toLowerCase(Locale.ROOT).indexOf(token);
            if (at >= 0) break;
        }
        int start = Math.max(0,at-75);
        snippet.setText(content.isEmpty() ? "Cocok pada nama file: " + item.name() :
                content.substring(start,Math.min(content.length(),start+400)));
    }
    private void open(boolean directory) {
        FileItem item = selected();
        if (item == null) return;
        try { Desktop.getDesktop().open((directory ? item.path().getParent() : item.path()).toFile()); }
        catch (Exception ex) { app.error(new IllegalStateException("Gagal membuka lokasi atau aplikasi file.",ex)); }
    }
    void refresh() {
        hits = app.service.search(query.getText());
        model.setRowCount(0);
        for (var item : hits) model.addRow(new Object[]{item.name(),item.path(),FileItem.formatSize(item.size())});
        if (!hits.isEmpty()) table.setRowSelectionInterval(0,0);
        preview();
    }
}
