package model;

import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;

public record FileItem(Path path, long size, long modified, String content, String digest, String warning) {
    private static final Pattern CAMEL = Pattern.compile("(?<=[a-z])(?=[A-Z])");
    private static final Pattern BREAK = Pattern.compile("[^\\p{L}\\p{N}]+");
    public FileItem {
        path = Objects.requireNonNull(path).toAbsolutePath().normalize();
        if (size < 0) throw new IllegalArgumentException("Ukuran file tidak valid.");
        Objects.requireNonNull(content);
        Objects.requireNonNull(digest);
        Objects.requireNonNull(warning);
    }
    public String name() { return path.getFileName().toString(); }
    public String extension() {
        int dot = name().lastIndexOf('.');
        return dot < 0 ? "" : name().substring(dot + 1).toLowerCase(Locale.ROOT);
    }
    public static String words(String text) {
        return BREAK.matcher(CAMEL.matcher(text).replaceAll(" ").toLowerCase(Locale.ROOT)).replaceAll(" ").strip();
    }
    public static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1048576) return String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.ROOT, "%.1f MB", bytes / 1048576.0);
    }
}
