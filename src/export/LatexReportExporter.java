package export;

import model.ClassificationResult;
import exception.DocuRadarException;
import java.io.*;
import java.util.*;

public final class LatexReportExporter implements ReportExporter {
    private static String escape(String cell) {
        StringBuilder value = new StringBuilder();
        for (char c : cell.toCharArray()) value.append(switch (c) {
            case '\\' -> "\\textbackslash{}";
            case '~' -> "\\textasciitilde{}";
            case '^' -> "\\textasciicircum{}";
            case '&', '%', '$', '#', '_', '{', '}' -> "\\" + c;
            case '\r', '\n' -> " ";
            default -> Character.toString(c);
        });
        return value.toString();
    }
    private static String row(List<String> cells) {
        return String.join(" & ", cells.stream().map(LatexReportExporter::escape).toList()) + " \\\\" + "\n";
    }
    public void export(List<ClassificationResult> results, File targetFile) throws DocuRadarException {
        ReportExporter.save(targetFile, out -> {
            out.write("\\begin{tabular}{lllllllll}\n\\hline\n" + row(COLUMNS) + "\\hline\n");
            for (var result : results) out.write(row(ReportExporter.cells(result)));
            out.write("\\hline\n\\end{tabular}\n");
        });
    }
}
