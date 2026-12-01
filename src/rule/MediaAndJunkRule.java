package rule;

import model.*;
import java.util.*;
import java.time.*;

public final class MediaAndJunkRule extends ClassificationRule {
    public static final String QUARANTINE = "_Karantina_Sampah";
    private final Set<FileItem> copies;
    public MediaAndJunkRule(Set<FileItem> copies) { this.copies = Set.copyOf(copies); }
    public String getRuleName() { return "Media dan sampah"; }
    public List<Vote> evaluate(FileItem item, List<FileItem> batch) {
        if (item.size() == 0 || copies.contains(item))
            return List.of(new Vote(QUARANTINE, 100, item.size() == 0 ? "File kosong (0 KB)" : "Ukuran dan SHA-256 identik"));
        if (item.name().matches("(?i)^(WhatsApp[ _-]+Image|Screenshot|Tangkapan[ _-]+Layar).*")) {
            var month = YearMonth.from(Instant.ofEpochMilli(item.modified()).atZone(ZoneId.systemDefault()));
            return List.of(new Vote("Media & Screenshot/" + month, 100, "Pola nama media, bulan modifikasi " + month));
        }
        return List.of();
    }
}
