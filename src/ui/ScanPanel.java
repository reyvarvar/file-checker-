package ui;

import model.*;
import service.DocuRadarService;
import rule.MediaAndJunkRule;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import static ui.UiStyle.*;

@SuppressWarnings("serial")
final class ScanPanel extends JPanel {
    private final MainFrame app;
    private Path folder;
    private final JLabel folderName = new JLabel("Belum memilih folder");
    private final JCheckBox nested = new JCheckBox("Sertakan subfolder");
    private final JComboBox<String> filter = new JComboBox<>(new String[]{"Semua status",DocuRadarService.SAFE,
            DocuRadarService.REVIEW, DocuRadarService.JUNK});
    private final List<Integer> visible = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Nama File","Ukuran","Kategori Terdeteksi",
            "Confidence & Status","Alasan Deteksi","Folder Tujuan"},0) {
        public boolean isCellEditable(int row,int col) { return col == 5; }
        public void setValueAt(Object value,int row,int col) {
            super.setValueAt(value,row,col);
            if (col == 5) {
                app.service.setDestination(visible.get(row),value.toString());
                app.audit = List.copyOf(app.service.results());
                app.stats.refresh();
            }
        }
    };
    private final JTable table = table(model);
    ScanPanel(MainFrame app) {
        super(new BorderLayout(6,8));
        this.app = app;
        add(column(row(button("Pilih Folder",() -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) select(chooser.getSelectedFile().toPath());
        }),button("Downloads",() -> select(Path.of(System.getProperty("user.home"),"Downloads"))),folderName),
                row(nested,primary("Scan Sekarang",this::scan),new JLabel("Filter"),filter)),BorderLayout.NORTH);
        filter.addActionListener(e -> SwingUtilities.invokeLater(this::refresh));
        table.putClientProperty("terminateEditOnFocusLost",true);
        table.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int r,int c) {
                super.getTableCellRendererComponent(t,v,sel,focus,r,c);
                String label = v.toString();
                setForeground(label.endsWith(DocuRadarService.REVIEW) ? YELLOW :
                        label.endsWith(DocuRadarService.SAFE) ? GREEN : PEACH);
                return this;
            }
        });
        add(new JScrollPane(table));
        add(row(primary("Rapikan Sekarang",this::organize),button("Undo Terakhir",
                () -> app.work("Undo",m -> app.service.undo(m),() -> {}))),BorderLayout.SOUTH);
    }
    private void select(Path value) { folder = value; folderName.setText(value.toString()); }
    private void scan() {
        if (folder == null) { app.error(new IllegalArgumentException("Pilih folder terlebih dahulu.")); return; }
        boolean recursive = nested.isSelected();
        app.work("Pemindaian",m -> app.service.scan(folder,recursive,m),() -> app.audit = List.copyOf(app.service.results()));
    }
    private void organize() {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        var rows = app.service.results().stream().filter(r -> !r.destination().equals(MediaAndJunkRule.QUARANTINE)).toList();
        if (rows.isEmpty()) { app.error(new IllegalStateException("Belum ada file untuk dirapikan.")); return; }
        if (JOptionPane.showConfirmDialog(this,"Pindahkan " + rows.size() + " file dari hasil scan ke folder tujuan?",
                "Rapikan hasil scan",JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION)
            app.work("Perapian",m -> app.service.move(rows,m),() -> {});
    }
    void refresh() {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        visible.clear();
        model.setRowCount(0);
        var choices = new LinkedHashSet<String>();
        app.service.categories().forEach(c -> choices.add(c.name()));
        choices.add(DocuRadarService.REVIEW);
        int i = -1;
        for (var r : app.service.results()) {
            i++;
            choices.add(r.destination());
            if (filter.getSelectedIndex() > 0 && !r.status().equals(filter.getSelectedItem())) continue;
            visible.add(i);
            model.addRow(new Object[]{r.item().name(),FileItem.formatSize(r.item().size()),r.category(),
                    r.confidence() + "% · " + r.status(),r.reason(),r.destination()});
        }
        table.getColumnModel().getColumn(5).setCellEditor(new DefaultCellEditor(new JComboBox<>(choices.toArray(String[]::new))));
        int[] widths = {150,65,125,140,210,145};
        for (int c=0;c<widths.length;c++) table.getColumnModel().getColumn(c).setPreferredWidth(widths[c]);
    }
}
