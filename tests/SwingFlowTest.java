import ui.*;
import service.DocuRadarService;
import javax.swing.*;
import java.awt.*;
import java.nio.file.*;
import java.util.Comparator;
import java.util.concurrent.*;
import java.util.function.Predicate;

public final class SwingFlowTest {
    private static <T> T edt(Callable<T> task) throws Exception {
        FutureTask<T> future = new FutureTask<>(task);
        SwingUtilities.invokeAndWait(future);
        return future.get();
    }
    private static <T extends Component> T find(Component parent, Class<T> type, Predicate<T> match) {
        if (type.isInstance(parent) && parent.isShowing() && match.test(type.cast(parent))) return type.cast(parent);
        if (parent instanceof Container container) for (Component child : container.getComponents()) {
            T found = find(child,type,match);
            if (found != null) return found;
        }
        return null;
    }
    private static void click(JFrame frame,String label) throws Exception {
        edt(() -> { find(frame,JButton.class,b -> b.getText().equals(label)).doClick(); return null; });
    }
    private static void until(Callable<Boolean> condition) throws Exception {
        long end = System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime()<end) {
            if (edt(condition)) return;
            Thread.sleep(25);
        }
        throw new AssertionError("Tampilan tidak mencapai keadaan yang diharapkan.");
    }
    public static void main(String[] args) throws Exception {
        Path temp = Files.createTempDirectory("docuradar-swing-");
        System.setProperty("user.home",temp.toString());
        Path root = Files.createDirectory(temp.resolve("Downloads"));
        Files.writeString(root.resolve("acak.sql"),"create table mahasiswa");
        Files.createFile(root.resolve("kosong"));
        var service = new DocuRadarService(temp.resolve("data"));
        MainFrame frame = edt(() -> {
            UiStyle.install();
            var app = new MainFrame(service);
            app.setVisible(true);
            return app;
        });
        try {
            click(frame,"Downloads");
            click(frame,"Scan Sekarang");
            until(() -> find(frame,JTable.class,t -> t.getRowCount()==2) != null);
            click(frame,"Cari Cepat");
            edt(() -> { find(frame,JTextField.class,t -> true).setText("create table"); return null; });
            until(() -> find(frame,JTextArea.class,t -> t.getText().contains("create table mahasiswa"))!=null);
            click(frame,"Duplikat & 0 KB");
            edt(() -> { find(frame,JTable.class,t -> true).setValueAt(true,0,0); return null; });
            click(frame,"Pindahkan ke Karantina");
            until(() -> Files.exists(root.resolve("_Karantina_Sampah/kosong")) &&
                    find(frame,JTable.class,t -> t.getRowCount()==0)!=null);
            click(frame,"Scan & Rapikan");
            click(frame,"Undo Terakhir");
            until(() -> Files.exists(root.resolve("kosong")) && find(frame,JLabel.class,t -> "Undo selesai.".equals(t.getText()))!=null);
            click(frame,"Aturan Kategori");
            until(() -> find(frame,JTable.class,t -> t.getRowCount()==4)!=null);
            click(frame,"Statistik & Laporan");
            until(() -> find(frame,JButton.class,b -> b.getText().equals("LaTeX"))!=null);
            System.out.println("Lima menu Swing, scan, pencarian, karantina dan Undo lulus.");
        } finally {
            edt(() -> { frame.dispose(); return null; });
            try (var paths = Files.walk(temp)) {
                for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
            }
        }
    }
}
