package ui;

import service.DocuRadarService;
import model.ClassificationResult;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import static ui.UiStyle.*;

@SuppressWarnings("serial")
public final class MainFrame extends JFrame {
    final DocuRadarService service;
    final ScanPanel scan;
    final SearchPanel search;
    final DuplicatePanel duplicates;
    final RulePanel rules;
    final StatsPanel stats;
    List<ClassificationResult> audit = List.of();
    private final JLabel status = new JLabel("Pilih folder untuk mulai.");
    interface Job { void run(DocuRadarService.Monitor monitor) throws Exception; }
    public MainFrame(DocuRadarService service) {
        super("DocuRadar");
        this.service = service;
        scan = new ScanPanel(this);
        search = new SearchPanel(this);
        duplicates = new DuplicatePanel(this);
        rules = new RulePanel(this);
        stats = new StatsPanel(this);
        var layout = new CardLayout();
        JPanel pages = new JPanel(layout);
        JPanel nav = new RoundedPanel(new GridLayout(0,1,0,8));
        JLabel brand = new JLabel("DocuRadar");
        brand.setForeground(BLUE);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD,24f));
        nav.add(brand);
        String[] names = {"Scan & Rapikan","Cari Cepat","Duplikat & 0 KB","Aturan Kategori","Statistik & Laporan"};
        JPanel[] panels = {scan,search,duplicates,rules,stats};
        JLabel heading = new JLabel(names[0]);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD,24f));
        for (int i=0;i<names.length;i++) {
            String name = names[i];
            pages.add(panels[i],name);
            JButton link = button(name, () -> { layout.show(pages,name); heading.setText(name); });
            link.setHorizontalAlignment(SwingConstants.LEFT);
            nav.add(link);
        }
        JPanel side = new JPanel(new BorderLayout());
        side.add(nav,BorderLayout.NORTH);
        JPanel content = new JPanel(new BorderLayout(12,12));
        content.add(heading,BorderLayout.NORTH);
        content.add(pages);
        content.add(status,BorderLayout.SOUTH);
        JPanel shell = new JPanel(new BorderLayout(18,0));
        shell.setBorder(new EmptyBorder(16,16,16,16));
        shell.add(side,BorderLayout.WEST);
        shell.add(content);
        setContentPane(shell);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200,720);
        setLocationRelativeTo(null);
        refresh();
    }
    void refresh() { scan.refresh(); search.refresh(); duplicates.refresh(); rules.refresh(); stats.refresh(); }
    void error(Exception ex) { JOptionPane.showMessageDialog(this,ex.getMessage(),"DocuRadar",JOptionPane.ERROR_MESSAGE); }
    Path choose(boolean save, String suggested) {
        JFileChooser chooser = new JFileChooser();
        if (suggested != null) chooser.setSelectedFile(new File(suggested));
        int answer = save ? chooser.showSaveDialog(this) : chooser.showOpenDialog(this);
        if (answer != JFileChooser.APPROVE_OPTION) return null;
        File file = chooser.getSelectedFile();
        if (save && file.exists() && JOptionPane.showConfirmDialog(this,"Timpa " + file.getName() + "?",
                "Konfirmasi",JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return null;
        return file.toPath();
    }
    void work(String title, Job job, Runnable success) {
        JDialog dialog = new JDialog(this,title,true);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        JProgressBar progress = new JProgressBar(0,100);
        progress.setIndeterminate(true);
        JLabel activity = new JLabel(title);
        AtomicBoolean stop = new AtomicBoolean();
        JButton cancel = button("Batalkan",() -> { stop.set(true); activity.setText("Menyelesaikan langkah aktif…"); });
        JPanel body = new RoundedPanel(new BorderLayout(8,12));
        body.add(activity,BorderLayout.NORTH);
        body.add(progress);
        body.add(cancel,BorderLayout.SOUTH);
        dialog.setContentPane(body);
        dialog.setSize(440,165);
        dialog.setLocationRelativeTo(this);
        record Update(String message,int percent) {}
        new SwingWorker<Void,Update>() {
            protected Void doInBackground() throws Exception {
                job.run(new DocuRadarService.Monitor() {
                    int last = -1;
                    public void check() throws InterruptedIOException {
                        if (stop.get()) throw new InterruptedIOException("Dibatalkan pengguna.");
                    }
                    public void update(String message,int percent) {
                        if (last != percent) { last = percent; publish(new Update(message,percent)); }
                    }
                });
                return null;
            }
            protected void process(List<Update> updates) {
                var update = updates.get(updates.size()-1);
                progress.setIndeterminate(false);
                progress.setValue(update.percent());
                activity.setText(update.message());
            }
            protected void done() {
                SwingUtilities.invokeLater(() -> {
                    dialog.dispose();
                    try { get(); success.run(); status.setText(title + " selesai."); }
                    catch (ExecutionException ex) { error(new IOException(ex.getCause().getMessage(),ex.getCause())); }
                    catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
                    refresh();
                });
            }
        }.execute();
        dialog.setVisible(true);
    }
}
