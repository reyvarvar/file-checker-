package model;

import java.nio.file.Path;
import java.util.*;

public record MoveRecord(UUID batch, Path source, Path target, String digest) {
    public MoveRecord {
        Objects.requireNonNull(batch);
        if (!source.isAbsolute() || !target.isAbsolute() || source.equals(target) || !digest.matches("[0-9a-f]{64}"))
            throw new IllegalArgumentException("Catatan perpindahan tidak valid.");
    }
}
