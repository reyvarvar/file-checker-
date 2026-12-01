package rule;

import model.*;
import java.util.*;

public final class KeywordWeightRule extends ClassificationRule {
    private final List<CategoryDefinition> categories;
    public KeywordWeightRule(List<CategoryDefinition> categories) { this.categories = List.copyOf(categories); }
    public String getRuleName() { return "Nama file"; }
    public List<Vote> evaluate(FileItem item, List<FileItem> batch) { return match(item.name(), categories); }
}
