package ui;

import export.*;
import model.*;
import javax.swing.*;
import java.awt.*;
import java.util.*;
import static ui.UiStyle.*;

@SuppressWarnings("serial")
final class StatsPanel extends JPanel {
    private final MainFrame app;
    private final JLabel total = new JLabel(), savings = new JLabel();
    private final Map<String,Integer> distribution = new TreeMap<>();
    private final JPanel chart = new JPanel() {
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D canvas = (Graphics2D)g.create();
            int max = distribution.values().stream().mapToInt(Integer::intValue).max().orElse(1);
            int y = 28;
            for (var entry : distribution.entrySet()) {
                canvas.setColor(INK);
                canvas.drawString(entry.getKey() + "  ·  " + entry.getValue(),12,y);
                canvas.setColor(BLUE);
                canvas.fillRoundRect(12,y+6,Math.max(2,(getWidth()-32)*entry.getValue()/max),9,9,9);
                y += 45;
            }
            canvas.dispose();
        }
    };
    StatsPanel(MainFrame app) {
        super(new BorderLayout(8,12));
        this.app = app;
        JPanel a = new RoundedPanel(new FlowLayout()), b = new RoundedPanel(new FlowLayout());
        a.add(total); b.add(savings);
        add(row(a,b),BorderLayout.NORTH);
        add(new JScrollPane(chart));
        add(row(new JLabel("Ekspor laporan"),button("CSV",() -> export("csv",new CsvReportExporter())),
                button("HTML",() -> export("html",new HtmlReportExporter())),
                button("LaTeX",() -> export("tex",new LatexReportExporter()))),BorderLayout.SOUTH);
    }
    private void export(String extension,ReportExporter exporter) {
        var file = app.choose(true,"audit." + extension);
        if (file == null) return;
        try { exporter.export(app.service.audit(),file.toFile()); }
        catch (Exception ex) { app.error(ex); }
    }
    void refresh() {
        long bytes = 0;
        distribution.clear();
        for (var r : app.service.audit()) {
            distribution.merge(r.category(),1,Integer::sum);
            if (r.status().equals(service.DocuRadarService.JUNK)) bytes += r.item().size();
        }
        total.setText("File pada audit terakhir   " + app.service.audit().size());
        savings.setText("Potensi hemat ruang   " + FileItem.formatSize(bytes));
        chart.setPreferredSize(new Dimension(280,distribution.size()*45+25));
        chart.revalidate();
        chart.repaint();
    }
}
