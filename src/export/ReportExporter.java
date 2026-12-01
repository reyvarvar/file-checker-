package export;

import model.ClassificationResult;
import exception.DocuRadarException;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public interface ReportExporter {
    void export(List<ClassificationResult> results, File targetFile) throws DocuRadarException;

    List<String> COLUMNS = List.of("Nama File", "Lokasi Saat Scan", "Ukuran (B)", "Kategori", "Confidence (%)",
            "Status", "Alasan Deteksi", "Folder Tujuan", "Lokasi Setelah Tindakan");
    static List<String> cells(ClassificationResult r) {
        return List.of(r.item().name(), r.item().path().toString(), Long.toString(r.item().size()), r.category(),
                Integer.toString(r.confidence()), r.status(), r.reason(), r.destination(), r.location().toString());
    }
    interface WriterTask { void write(BufferedWriter out) throws IOException; }
    static void save(File target, WriterTask task) throws DocuRadarException {
        try (var out = Files.newBufferedWriter(target.toPath())) { task.write(out); }
        catch (IOException ex) { throw new DocuRadarException("Gagal menulis laporan ke " + target, ex); }
    }
}
