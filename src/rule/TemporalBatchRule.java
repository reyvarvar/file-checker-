package rule;

import model.*;
import java.util.*;

public final class TemporalBatchRule extends ClassificationRule {
    private final Map<String,NavigableSet<Long>> anchors = new TreeMap<>();
    private final Set<java.nio.file.Path> strong = new HashSet<>();
    public void anchor(FileItem item, String category) {
        strong.add(item.path());
        anchors.computeIfAbsent(category, k -> new TreeSet<>()).add(item.modified());
    }
    public String getRuleName() { return "Konteks waktu"; }
    public List<Vote> evaluate(FileItem item, List<FileItem> batch) {
        List<Vote> votes = new ArrayList<>();
        if (strong.contains(item.path())) return votes;
        anchors.forEach((category, times) -> {
            Long near = times.ceiling(item.modified() - 600000);
            if (near != null && near <= item.modified() + 600000)
                votes.add(new Vote(category, 18, "Berdekatan dengan file " + category + " (±10 menit)"));
        });
        return votes;
    }
}
