import ui.*;
import service.DocuRadarService;
import javax.swing.*;
import java.nio.channels.*;
import java.nio.file.*;

public final class Main {
    private Main() {}
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UiStyle.install();
                Path data = Path.of("data");
                Files.createDirectories(data);
                FileChannel channel = FileChannel.open(data.resolve(".lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                FileLock lock = channel.tryLock();
                if (lock == null) {
                    channel.close();
                    throw new IllegalStateException("DocuRadar sudah berjalan untuk folder data ini.");
                }
                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    try { lock.release(); channel.close(); } catch (java.io.IOException ignored) {}
                }));
                new MainFrame(new DocuRadarService(data)).setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage(), "Gagal membuka DocuRadar", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
