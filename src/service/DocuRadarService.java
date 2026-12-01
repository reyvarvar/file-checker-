package service;

import exception.DocuRadarException;
import model.*;
import rule.*;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.*;
import java.util.*;
import java.util.function.*;
import java.util.zip.*;

public final class DocuRadarService {
    public static final String REVIEW = "Perlu Dicek", SAFE = "Aman", JUNK = "Duplikat / 0 KB";
    private static final String PRESETS = """
        Metode Numerik|interpolasi=80,lagrange=80,galat=75,gauss=75,m=65,matriks=10,tugas=4,modul=4
        Matematika Diskrit|graf=75,himpunan=75,modulo=75,kombinatorik=80,matriks=10,tugas=4,modul=4
        Basis Data|basdat=80,sql=60,erd=75,normalisasi=80,create table=85,select=45
        PBO|pbo=85,java=65,swing=80,inheritance=80,pemrograman berorientasi objek=95
        """;
    private final Path data;
    private final FileStorage<MoveRecord> history;
    private volatile List<CategoryDefinition> categories;
    private final Map<String,List<FileItem>> index = new HashMap<>();
    private List<ClassificationResult> results = List.of();
    private final Map<Path,ClassificationResult> audit = new LinkedHashMap<>();
    public List<ClassificationResult> audit() { return List.copyOf(audit.values()); }
    private Path root;

    public DocuRadarService(Path directory) throws DocuRadarException {
        data = directory.toAbsolutePath().normalize();
        Path rules = data.resolve("rules.txt");
        if (Files.notExists(rules)) ruleStore(rules).write(PRESETS.lines().map(DocuRadarService::parseRule).toList());
        categories = readRules(rules);
        history = new FileStorage<>(data.resolve("history.csv"), line -> {
            String[] fields = line.split(",", -1);
            if (fields.length != 4) throw new IllegalArgumentException();
            return new MoveRecord(UUID.fromString(fields[0]), Path.of(URI.create(fields[1])),
                    Path.of(URI.create(fields[2])), fields[3]);
        }, r -> String.join(",", r.batch().toString(), uri(r.source()), uri(r.target()), r.digest()));
        if (Files.notExists(data.resolve("history.csv"))) history.write(List.of());
    }
    private static String uri(Path path) { return path.toUri().toASCIIString().replace(",", "%2C"); }
    public static CategoryDefinition parseRule(String line) {
        String[] fields = line.split("\\|", -1);
        if (fields.length != 2) throw new IllegalArgumentException("Format aturan harus Kategori|kata=bobot.");
        Map<String,Integer> weights = new LinkedHashMap<>();
        for (String entry : fields[1].split(",", -1)) {
            String[] pair = entry.split("=", -1);
            if (pair.length != 2 || weights.put(pair[0], Integer.valueOf(pair[1].strip())) != null)
                throw new IllegalArgumentException("Periksa kata kunci dan bobotnya.");
        }
        return new CategoryDefinition(fields[0], weights);
    }
    public static String formatRule(CategoryDefinition c) {
        return c.name() + "|" + String.join(",", c.weights().entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue()).toList());
    }
    private static FileStorage<CategoryDefinition> ruleStore(Path path) {
        return new FileStorage<>(path, DocuRadarService::parseRule, DocuRadarService::formatRule);
    }
    public List<CategoryDefinition> readRules(Path path) throws DocuRadarException {
        List<CategoryDefinition> rules = ruleStore(path).read();
        validateRules(rules);
        return rules;
    }
    private static void validateRules(List<CategoryDefinition> rules) throws DocuRadarException {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (rules.isEmpty() || rules.stream().anyMatch(c -> !names.add(c.name())))
            throw new DocuRadarException("Daftar kategori kosong atau nama kategori berulang.");
    }
    public void saveRules(List<CategoryDefinition> rules) throws DocuRadarException {
        validateRules(rules);
        ruleStore(data.resolve("rules.txt")).write(rules);
        categories = List.copyOf(rules);
    }
    public void exportRules(Path path) throws DocuRadarException { ruleStore(path).write(categories); }
    public List<CategoryDefinition> categories() { return categories; }
    public List<ClassificationResult> results() { return Collections.unmodifiableList(results); }
    public void setDestination(int row, String destination) {
        var result = results.get(row).withDestination(destination);
        results.set(row, result);
        audit.put(result.item().path(), result);
    }
    public interface Monitor {
        void update(String message, int percent);
        default void check() throws InterruptedIOException {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Dibatalkan.");
        }
    }
    private static final Set<String> TEXT = Set.of("txt","md","java","py","m","sql","csv","html","xml");
    private static String peek(Path path, String extension) throws DocuRadarException {
        try {
            if (TEXT.contains(extension)) {
                try (InputStream input = Files.newInputStream(path);
                     BufferedReader reader = new BufferedReader(new InputStreamReader(
                             new ByteArrayInputStream(input.readNBytes(8192)), StandardCharsets.UTF_8))) {
                    StringWriter out = new StringWriter();
                    reader.transferTo(out);
                    return out.toString();
                }
            }
            if (extension.equals("docx")) {
                try (ZipFile zip = new ZipFile(path.toFile())) {
                    ZipEntry xml = zip.getEntry("word/document.xml");
                    if (xml == null) throw new IOException("Dokumen XML tidak ditemukan.");
                    try (InputStream input = zip.getInputStream(xml)) {
                        return new String(input.readNBytes(512 * 1024), StandardCharsets.UTF_8)
                                .replaceAll("<[^>]+>", " ").replace("&lt;", "<").replace("&gt;", ">")
                                .replace("&amp;", "&").replaceAll("\\s+", " ").strip();
                    }
                }
            }
            if (extension.equals("pdf")) {
                try (InputStream input = Files.newInputStream(path)) {
                    return new String(input.readNBytes(32768), StandardCharsets.ISO_8859_1)
                            .replaceAll("[^ -~]+", " ");
                }
            }
            return "";
        } catch (IOException ex) { throw new DocuRadarException("Cuplikan gagal dibaca: " + path.getFileName(), ex); }
    }
    private static String hash(Path path, Monitor monitor) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[65536];
            int count;
            while ((count = input.read(buffer)) != -1) {
                monitor.check();
                digest.update(buffer, 0, count);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) { throw new AssertionError(ex); }
    }
    public void scan(Path folder, boolean recursive, Monitor monitor) throws DocuRadarException {
        try {
            Path base = folder.toRealPath();
            if (!Files.isDirectory(base) || base.startsWith(data)) throw new IOException("Pilih folder dokumen.");
            List<Path> paths = new ArrayList<>();
            Set<String> outputs = new HashSet<>(List.of(REVIEW, MediaAndJunkRule.QUARANTINE, "Media & Screenshot"));
            categories.forEach(c -> outputs.add(c.name()));
            Files.walkFileTree(base, Set.of(), recursive ? Integer.MAX_VALUE : 1, new SimpleFileVisitor<>() {
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    monitor.check();
                    return dir.equals(data) || dir.endsWith(".git") || (base.equals(dir.getParent()) &&
                            outputs.contains(dir.getFileName().toString())) ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    monitor.check();
                    if (attrs.isRegularFile()) paths.add(file);
                    return FileVisitResult.CONTINUE;
                }
            });
            paths.sort(Comparator.naturalOrder());
            Map<Long,Integer> sizes = new HashMap<>();
            for (Path path : paths) {
                monitor.check();
                sizes.merge(Files.size(path), 1, Integer::sum);
            }
            ArrayList<FileItem> items = new ArrayList<>();
            Map<String,List<FileItem>> groups = new HashMap<>();
            Set<FileItem> copies = new HashSet<>();
            for (Path path : paths) {
                monitor.check();
                long size = Files.size(path);
                String name = path.getFileName().toString();
                String content = "", warning = "";
                try { content = peek(path, name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT)); }
                catch (DocuRadarException ex) { warning = ex.getMessage(); }
                String digest = size > 0 && sizes.getOrDefault(size, 0) > 1 ? hash(path, monitor) : "";
                FileItem item = new FileItem(path, size, Files.getLastModifiedTime(path).toMillis(), content, digest, warning);
                items.add(item);
                if (!digest.isEmpty()) {
                    var group = groups.computeIfAbsent(digest, k -> new ArrayList<>());
                    if (!group.isEmpty()) copies.add(item);
                    group.add(item);
                }
                monitor.update("Membaca " + name, 65 * items.size() / paths.size());
            }
            var temporal = new TemporalBatchRule();
            var rules = new ArrayList<ClassificationRule>(List.of(new KeywordWeightRule(categories),
                    new ContentPeekRule(categories), new MediaAndJunkRule(copies), temporal));
            // Bukti waktu memakai hasil awal agar bonus tidak merambat antarfile.
            var initialRules = rules.subList(0,rules.size()-1);
            var contextRules = rules.subList(rules.size()-1,rules.size());
            List<List<ClassificationRule.Vote>> evidence = new ArrayList<>();
            for (FileItem item : items) {
                monitor.check();
                List<ClassificationRule.Vote> votes = new ArrayList<>();
                for (var rule : initialRules) votes.addAll(rule.evaluate(item, items));
                evidence.add(votes);
                var initial = decide(item, votes);
                if (SAFE.equals(initial.status()) && initial.confidence() >= 65 && !initial.category().contains("/"))
                    temporal.anchor(item, initial.category());
            }
            List<ClassificationResult> next = new ArrayList<>();
            Map<String,List<FileItem>> words = new HashMap<>();
            for (int i = 0; i < items.size(); i++) {
                monitor.check();
                FileItem item = items.get(i);
                var votes = evidence.get(i);
                for (var rule : contextRules) votes.addAll(rule.evaluate(item, items));
                next.add(decide(item, votes));
                var tokens = FileItem.words(item.name() + " " + item.content()).split(" ");
                for (String token : new HashSet<>(Arrays.asList(tokens)))
                    words.computeIfAbsent(token, k -> new ArrayList<>()).add(item);
                monitor.update("Mengindeks file", 65 + 35 * (i + 1) / items.size());
            }
            root = base;
            results = next;
            audit.clear();
            for (var result : next) audit.put(result.item().path(),result);
            index.clear();
            index.putAll(words);
        } catch (IOException ex) { throw new DocuRadarException("Pemindaian terhenti: " + ex.getMessage(), ex); }
    }
    private static ClassificationResult decide(FileItem item, List<ClassificationRule.Vote> votes) {
        Map<String,Integer> scores = new HashMap<>();
        List<String> reasons = new ArrayList<>();
        for (var vote : votes) {
            if (vote.category().equals(MediaAndJunkRule.QUARANTINE) || vote.category().startsWith("Media & Screenshot/"))
                return new ClassificationResult(item, vote.category(), 100,
                        vote.category().equals(MediaAndJunkRule.QUARANTINE) ? JUNK : SAFE, vote.reason(), vote.category());
            scores.merge(vote.category(), vote.points(), Integer::sum);
            reasons.add(vote.category() + ": " + vote.reason());
        }
        var ranked = scores.keySet().stream().sorted(Comparator.<String>comparingInt(scores::get)
                .reversed().thenComparing(Comparator.naturalOrder())).toList();
        String best = ranked.isEmpty() ? REVIEW : ranked.get(0);
        int score = Math.min(100, scores.getOrDefault(best, 0));
        int second = ranked.size() > 1 ? Math.min(100, scores.get(ranked.get(1))) : 0;
        assert score >= 0 && score <= 100;
        if (!item.warning().isEmpty()) reasons.add(item.warning());
        boolean review = score < 55 || score - second < 15 || !item.warning().isEmpty();
        return new ClassificationResult(item, best, score, review ? REVIEW : SAFE,
                reasons.isEmpty() ? "Belum ada petunjuk kategori" : String.join(" · ", reasons), review ? REVIEW : best);
    }
    public List<FileItem> search(String query) {
        String normalized = FileItem.words(query);
        if (normalized.isEmpty()) return List.of();
        Set<FileItem> matches = null;
        for (String token : normalized.split(" ")) {
            var posting = index.getOrDefault(token, List.of());
            if (matches == null) matches = new LinkedHashSet<>(posting);
            else matches.retainAll(new HashSet<>(posting));
        }
        return List.copyOf(matches);
    }

    public void move(List<ClassificationResult> selected, Monitor monitor) throws DocuRadarException {
        var records = new ArrayList<>(history.read());
        UUID batch = UUID.randomUUID();
        int done = 0;
        try {
            for (var result : selected) {
                monitor.check();
                FileItem item = result.item();
                Path source = item.path();
                assert source != null;
                if (root == null || !source.startsWith(root) || !source.equals(source.toRealPath()) ||
                        !Files.isRegularFile(source) || Files.size(source) != item.size() ||
                        Files.getLastModifiedTime(source).toMillis() != item.modified())
                    throw new IOException("File berubah sejak pemindaian: " + source);
                Path dir = root.resolve(result.destination()).normalize();
                if (!dir.startsWith(root) || dir.startsWith(data)) throw new IOException("Tujuan tidak valid.");
                for (Path ancestor = dir; ancestor != null; ancestor = ancestor.getParent())
                    if (Files.isSymbolicLink(ancestor)) throw new IOException("Tujuan mengandung tautan simbolis.");
                Files.createDirectories(dir);
                String digest = hash(source, monitor);
                if (!item.digest().isEmpty() && !item.digest().equals(digest)) throw new IOException("Isi file sudah berubah.");
                String name = item.name();
                int dot = name.lastIndexOf('.');
                if (dot <= 0) dot = name.length();
                Path target = dir.resolve(name);
                for (int suffix = 1; Files.exists(target, LinkOption.NOFOLLOW_LINKS); suffix++)
                    target = dir.resolve(name.substring(0, dot) + "_" + suffix + name.substring(dot));
                MoveRecord record = new MoveRecord(batch, source, target, digest);
                records.add(record);
                history.write(records);
                try { Files.move(source, target); }
                catch (IOException ex) {
                    records.remove(records.size() - 1);
                    history.write(records);
                    throw ex;
                }
                audit.put(source, result.at(target));
                monitor.update("Memindahkan " + name, ++done * 100 / selected.size());
            }
        } catch (IOException ex) { throw new DocuRadarException("Perpindahan terhenti: " + ex.getMessage(), ex); }
        finally { invalidate(); }
    }
    public void undo(Monitor monitor) throws DocuRadarException {
        var records = new ArrayList<>(history.read());
        if (records.isEmpty()) throw new DocuRadarException("Belum ada batch untuk dikembalikan.");
        assert !records.isEmpty();
        UUID batch = records.get(records.size() - 1).batch();
        long total = records.stream().filter(r -> r.batch().equals(batch)).count();
        int done = 0;
        try {
            while (!records.isEmpty()) {
                monitor.check();
                MoveRecord r = records.get(records.size() - 1);
                if (!r.batch().equals(batch)) break;
                if (Files.notExists(r.target(), LinkOption.NOFOLLOW_LINKS) && Files.isRegularFile(r.source()) &&
                        r.source().equals(r.source().toRealPath()) && hash(r.source(), monitor).equals(r.digest())) {
                    // Jurnal bisa bertahan jika aplikasi berhenti setelah pemulihan.
                } else {
                    if (Files.exists(r.source(), LinkOption.NOFOLLOW_LINKS) || !r.target().equals(r.target().toRealPath()) ||
                            !hash(r.target(), monitor).equals(r.digest()))
                        throw new IOException("File berubah atau lokasi asal terisi: " + r.source());
                    for (Path p = r.source().getParent(); p != null; p = p.getParent())
                        if (Files.isSymbolicLink(p)) throw new IOException("Lokasi asal mengandung tautan simbolis.");
                    Files.createDirectories(r.source().getParent());
                    Files.move(r.target(), r.source());
                }
                records.remove(records.size() - 1);
                history.write(records);
                audit.computeIfPresent(r.source(), (key,result) -> result.at(r.source()));
                monitor.update("Mengembalikan file", (int)(++done * 100 / total));
            }
        } catch (IOException ex) { throw new DocuRadarException("Undo terhenti: " + ex.getMessage(), ex); }
        finally { invalidate(); }
    }
    private void invalidate() { results = new ArrayList<>(); index.clear(); root = null; }
}
