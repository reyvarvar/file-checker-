package model;

import java.nio.file.Path;
import java.util.Objects;

public record ClassificationResult(FileItem item, String category, int confidence, String status,
                                   String reason, String destination, Path location) {
    public ClassificationResult(FileItem item, String category, int confidence, String status,
                                String reason, String destination) {
        this(item, category, confidence, status, reason, destination, item.path());
    }
    public ClassificationResult {
        Objects.requireNonNull(item);
        location = Objects.requireNonNull(location).toAbsolutePath().normalize();
        if (category.isBlank() || status.isBlank() || reason.isBlank() || confidence < 0 || confidence > 100)
            throw new IllegalArgumentException("Hasil klasifikasi tidak valid.");
        if (destination.isBlank() || Path.of(destination).isAbsolute() ||
                !Path.of(destination).normalize().equals(Path.of(destination)) || destination.startsWith(".."))
            throw new IllegalArgumentException("Folder tujuan tidak valid.");
    }
    public ClassificationResult at(Path path) {
        return new ClassificationResult(item, category, confidence, status, reason, destination, path);
    }
    public ClassificationResult withDestination(String value) {
        return new ClassificationResult(item, category, confidence, status, reason, value, location);
    }
}
