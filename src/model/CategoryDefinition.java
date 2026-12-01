package model;

import java.util.*;

public record CategoryDefinition(String name, Map<String, Integer> weights) {
    public CategoryDefinition {
        name = Objects.requireNonNull(name).strip();
        if (!name.matches("[\\p{L}\\p{N}][\\p{L}\\p{N} &_-]{0,79}") ||
                Set.of("perlu dicek","media & screenshot","data").contains(name.toLowerCase(Locale.ROOT)))
            throw new IllegalArgumentException("Nama kategori tidak valid atau sudah dicadangkan.");
        Map<String,Integer> copy = new LinkedHashMap<>();
        weights.forEach((word, weight) -> {
            String key = FileItem.words(word);
            if (key.isBlank() || weight == null || weight < 1 || weight > 100 || copy.put(key, weight) != null)
                throw new IllegalArgumentException("Kata kunci harus unik dengan bobot 1–100.");
        });
        if (copy.isEmpty()) throw new IllegalArgumentException("Tambahkan minimal satu kata kunci.");
        weights = Collections.unmodifiableMap(copy);
    }
}
