package rule;

import exception.DocuRadarException;
import model.*;
import java.util.*;

public abstract class ClassificationRule {
    public record Vote(String category, int points, String reason) {}
    public abstract List<Vote> evaluate(FileItem item, List<FileItem> batch) throws DocuRadarException;
    public abstract String getRuleName();
    protected List<Vote> match(String text, List<CategoryDefinition> categories) {
        String tokens = " " + FileItem.words(text) + " ";
        List<Vote> votes = new ArrayList<>();
        for (CategoryDefinition category : categories)
            category.weights().forEach((key, weight) -> {
                if (tokens.contains(" " + key + " "))
                    votes.add(new Vote(category.name(), weight, getRuleName() + " memuat ‘" + key + "’"));
            });
        return votes;
    }
}
