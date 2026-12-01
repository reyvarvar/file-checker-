package export;

import model.ClassificationResult;
import exception.DocuRadarException;
import java.io.*;
import java.util.*;

public final class HtmlReportExporter implements ReportExporter {
    private static String escape(String value) {
        return value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");
    }
    public void export(List<ClassificationResult> results, File targetFile) throws DocuRadarException {
        ReportExporter.save(targetFile, out -> {
            out.write("<!doctype html><html lang='id'><meta charset='utf-8'><title>Audit DocuRadar</title>"
                    + "<style>body{font:15px sans-serif;margin:2em;color:#1e1e2e}table{border-collapse:collapse}"
                    + "td,th{padding:.6em;border:1px solid #bbc;text-align:left}th{background:#dce9ff}</style>"
                    + "<h1>Audit DocuRadar</h1><table><thead><tr>");
            for (String column : COLUMNS) out.write("<th>" + column + "</th>");
            out.write("</tr></thead><tbody>");
            for (var result : results) {
                out.write("<tr>");
                for (String value : ReportExporter.cells(result)) out.write("<td>" + escape(value) + "</td>");
                out.write("</tr>");
            }
            out.write("</tbody></table></html>");
        });
    }
}
