package rule;

import model.*;
import java.util.*;

public final class ContentPeekRule extends ClassificationRule {
    private final List<CategoryDefinition> categories;
    public ContentPeekRule(List<CategoryDefinition> categories) { this.categories = List.copyOf(categories); }
    public String getRuleName() { return "Isi file"; }
    public List<Vote> evaluate(FileItem item, List<FileItem> batch) { return match(item.content(), categories); }
}
