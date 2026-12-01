package model;

import java.nio.file.Path;
import java.util.Objects;

public record ClassificationResult(FileItem item, String category, int confidence, String status,
                                   String reason, String destination) {
    public ClassificationResult {
        Objects.requireNonNull(item);
        if (category.isBlank() || status.isBlank() || reason.isBlank() || confidence < 0 || confidence > 100)
            throw new IllegalArgumentException("Hasil klasifikasi tidak valid.");
        if (destination.isBlank() || Path.of(destination).isAbsolute() ||
                !Path.of(destination).normalize().equals(Path.of(destination)) || destination.startsWith(".."))
            throw new IllegalArgumentException("Folder tujuan tidak valid.");
    }
    public ClassificationResult withDestination(String value) {
        return new ClassificationResult(item, category, confidence, status, reason, value);
    }
}
