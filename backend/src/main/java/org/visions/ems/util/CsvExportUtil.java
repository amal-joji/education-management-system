package org.visions.ems.util;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class CsvExportUtil {

    private CsvExportUtil() {}

    public static byte[] writeCsv(List<String> headers, List<List<Object>> rows) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader(headers.toArray(String[]::new))
                     .build())) {
            // UTF-8 BOM for clean Excel rendering of Tamil/Unicode text
            out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            for (List<Object> row : rows) {
                List<String> sanitized = row.stream()
                        .map(CsvExportUtil::sanitizeCell)
                        .toList();
                printer.printRecord(sanitized);
            }
            printer.flush();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate CSV report", ex);
        }
    }

    private static String sanitizeCell(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        if (!text.isEmpty()) {
            char first = text.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                return "'" + text;
            }
        }
        return text;
    }
}
