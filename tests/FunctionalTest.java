import exception.DocuRadarException;
import export.*;
import model.*;
import service.DocuRadarService;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.*;
import java.util.zip.*;

public final class FunctionalTest {
    private static final DocuRadarService.Monitor QUIET = (message, percent) -> {};
    private static int passed;
    private static void check(boolean value, String name) {
        if (!value) throw new AssertionError(name);
        passed++;
    }
    private interface Action { void run() throws Exception; }
    private static void fails(Action action, String name) throws Exception {
        try { action.run(); } catch (DocuRadarException expected) { check(true,name); return; }
        throw new AssertionError(name);
    }
    private static ClassificationResult file(DocuRadarService service,String name) {
        return service.results().stream().filter(r -> r.item().name().equals(name)).findFirst().orElseThrow();
    }
    public static void main(String[] args) throws Exception {
        Path temp = Files.createTempDirectory("docuradar-test-");
        try { exercise(temp); }
        finally {
            try (var paths = Files.walk(temp)) {
                for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
            }
        }
        System.out.println(passed + " pemeriksaan fungsional lulus.");
    }
    private static void exercise(Path temp) throws Exception {
        Path root = Files.createDirectory(temp.resolve("Downloads"));
        Path data = temp.resolve("data");
        var service = new DocuRadarService(data);
        check(service.categories().size()==4,"Preset dibuat");
        Path anchor = Files.writeString(root.resolve("lagrange.m"),"polinom");
        Path ambiguous = Files.writeString(root.resolve("M081.bin"),"123");
        long start = 1700000000000L;
        Files.setLastModifiedTime(anchor,FileTime.fromMillis(start));
        Files.setLastModifiedTime(ambiguous,FileTime.fromMillis(start+600000));
        Files.writeString(root.resolve("graf_lagrange.txt"),"matriks");
        Files.writeString(root.resolve("M081_2026.pdf"),"%PDF-1.4 /Title (himpunan) /Subject (kombinatorik)");
        Files.writeString(root.resolve("acak.sql"),"CREATE TABLE mahasiswa (id int);");
        Files.write(root.resolve("kosong"),new byte[0]);
        Files.writeString(root.resolve("a.bin"),"konten kembar");
        Files.copy(root.resolve("a.bin"),root.resolve("b.bin"));
        Files.writeString(root.resolve("c.bin"),"konten beda!!");
        Files.writeString(root.resolve("Screenshot 2026.png"),"contoh gambar");
        Files.writeString(root.resolve("rusak.docx"),"bukan arsip");
        Path sub = Files.createDirectory(root.resolve("sub"));
        Path doc = sub.resolve("M081.docx");
        try (var zip = new ZipOutputStream(Files.newOutputStream(doc))) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<w:p><w:t>Pemrograman Berorientasi Objek</w:t></w:p>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        String special = "a_%,&file.txt";
        Files.writeString(root.resolve(special),"swing");
        Files.createDirectories(root.resolve("PBO"));
        Files.writeString(root.resolve("PBO").resolve(special),"file lama");
        fails(() -> service.scan(root.resolve("hilang"),true,QUIET),"Folder hilang");
        service.scan(root,false,QUIET);
        check(service.results().size()==12,"Scan satu tingkat");
        service.scan(root,true,QUIET);
        check(service.results().size()==13,"Scan rekursif tanpa folder hasil");
        check(file(service,"M081.docx").category().equals("PBO"),"Cuplikan DOCX");
        check(file(service,"M081_2026.pdf").category().equals("Matematika Diskrit"),"Metadata PDF");
        check(file(service,"graf_lagrange.txt").status().equals(DocuRadarService.REVIEW),"Konflik Diskrit dan Numerik");
        check(file(service,"M081.bin").confidence()==18,"Batas jendela waktu");
        check(file(service,"rusak.docx").reason().contains("gagal"),"Penjelasan DOCX rusak");
        check(file(service,"Screenshot 2026.png").destination().matches("Media & Screenshot/\\d{4}-\\d{2}"),"Folder media");
        check(file(service,"kosong").status().equals(DocuRadarService.JUNK),"File kosong");
        check(file(service,"b.bin").item().digest().length()==64 && file(service,"b.bin").status().equals(DocuRadarService.JUNK),"Salinan SHA-256");
        check(!file(service,"c.bin").status().equals(DocuRadarService.JUNK),"Ukuran sama isi berbeda");
        check(service.search("create table").size()==1 && service.search("create table").get(0).name().equals("acak.sql"),"Pencarian isi beberapa kata");
        check(service.search("lagrange").size()==2,"Pencarian nama");
        var junk = file(service,"b.bin");
        service.move(List.of(junk),QUIET);
        check(Files.exists(root.resolve("_Karantina_Sampah/b.bin")) && Files.exists(root.resolve("a.bin")),"Karantina mempertahankan file asli");
        service.scan(root,true,QUIET);
        var original = file(service,special);
        var movedDoc = file(service,"M081.docx");
        service.move(List.of(original,movedDoc),QUIET);
        Path renamed = root.resolve("PBO/a_%,&file_1.txt");
        check(Files.readString(renamed).equals("swing") && Files.readString(root.resolve("PBO").resolve(special)).equals("file lama"),"Tabrakan nama aman");
        check(service.audit().stream().anyMatch(r -> r.location().equals(renamed)),"Lokasi aktual dalam laporan");
        var audit = service.audit();
        var csv = temp.resolve("hasil.csv");
        var html = temp.resolve("hasil.html");
        var tex = temp.resolve("hasil.tex");
        new CsvReportExporter().export(audit,csv.toFile());
        new HtmlReportExporter().export(audit,html.toFile());
        new LatexReportExporter().export(audit,tex.toFile());
        check(Files.readString(csv).contains("\""+special+"\""),"Escaping CSV");
        check(Files.readString(html).contains("a_%,&amp;file"),"Escaping HTML");
        check(Files.readString(tex).contains("a\\_\\%,\\&file"),"Escaping LaTeX");
        var reopened = new DocuRadarService(data);
        Files.writeString(doc,"isi baru");
        fails(() -> reopened.undo(QUIET),"Undo menolak menimpa");
        check(Files.readString(doc).equals("isi baru"),"Isi baru tetap utuh");
        Files.delete(doc);
        reopened.undo(QUIET);
        check(Files.exists(doc) && Files.readString(root.resolve(special)).equals("swing") && Files.notExists(renamed),"Undo satu batch setelah restart");
        check(Files.notExists(root.resolve("b.bin")),"Batch sebelumnya masih di karantina");
        reopened.undo(QUIET);
        check(Files.mismatch(root.resolve("b.bin"),root.resolve("a.bin"))==-1,"Undo karantina");
        fails(() -> reopened.undo(QUIET),"Riwayat habis");
        var rulesFile = temp.resolve("aturan.txt");
        var updated = new ArrayList<>(reopened.categories());
        updated.add(DocuRadarService.parseRule("Jaringan|router=85"));
        reopened.saveRules(updated);
        reopened.exportRules(rulesFile);
        check(reopened.readRules(rulesFile).equals(updated),"Putaran aturan");
        Files.writeString(rulesFile,"rusak");
        fails(() -> reopened.readRules(rulesFile),"Impor konfigurasi rusak");
        reopened.scan(root,true,QUIET);
        var rows = List.of(file(reopened,"acak.sql"),file(reopened,"lagrange.m"));
        fails(() -> reopened.move(rows,new DocuRadarService.Monitor() {
            boolean stop;
            public void update(String message,int percent) { stop = true; }
            public void check() throws InterruptedIOException { if (stop) throw new InterruptedIOException("Batal"); }
        }),"Batalkan saat batch berlangsung");
        reopened.undo(QUIET);
        check(Files.exists(anchor) && Files.exists(root.resolve("acak.sql")),"Undo batch parsial");
    }
}
