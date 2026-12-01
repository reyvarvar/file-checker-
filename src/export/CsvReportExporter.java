package export;

import model.ClassificationResult;
import exception.DocuRadarException;
import java.io.*;
import java.util.*;

public final class CsvReportExporter implements ReportExporter {
    private static String row(List<String> cells) {
        return String.join(",", cells.stream().map(s -> "\"" + s.replace("\"", "\"\"") + "\"").toList()) + "\r\n";
    }
    public void export(List<ClassificationResult> results, File targetFile) throws DocuRadarException {
        ReportExporter.save(targetFile, out -> {
            out.write(row(COLUMNS));
            for (var result : results) out.write(row(ReportExporter.cells(result)));
        });
    }
}
