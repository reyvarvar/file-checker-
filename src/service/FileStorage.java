package service;

import exception.DocuRadarException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;

public final class FileStorage<T> {
    private final Path path;
    private final Function<String,T> decode;
    private final Function<T,String> encode;
    public FileStorage(Path path, Function<String,T> decode, Function<T,String> encode) {
        this.path = path.toAbsolutePath();
        this.decode = decode;
        this.encode = encode;
    }
    public List<T> read() throws DocuRadarException {
        List<T> rows = new ArrayList<>();
        try (BufferedReader input = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = input.readLine()) != null) rows.add(decode.apply(line));
            return List.copyOf(rows);
        } catch (IOException | RuntimeException ex) {
            throw new DocuRadarException("Tidak dapat membaca data " + path, ex);
        }
    }
    public void write(List<T> rows) throws DocuRadarException {
        try {
            Files.createDirectories(path.getParent());
            Path temp = Files.createTempFile(path.getParent(), ".docuradar-", ".tmp");
            try {
                try (BufferedWriter output = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                    for (T row : rows) { output.write(encode.apply(row)); output.newLine(); }
                }
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally { Files.deleteIfExists(temp); }
        } catch (IOException ex) { throw new DocuRadarException("Gagal menyimpan " + path, ex); }
    }
}
