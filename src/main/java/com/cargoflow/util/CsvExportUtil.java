package com.cargoflow.util;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Rapor verilerini Excel ile tam uyumlu UTF-8 BOM CSV formatına dönüştürür.
 */
public final class CsvExportUtil {

    private CsvExportUtil() {}

    public static byte[] toCsv(List<String> headers, List<String> keys, List<Map<String, Object>> rows) {
        StringBuilder sb = new StringBuilder();
        // Excel'de Türkçe karakterlerin düzgün açılması için UTF-8 BOM
        sb.append('\uFEFF');

        for (int i = 0; i < headers.size(); i++) {
            if (i > 0) sb.append(';');
            sb.append(escape(headers.get(i)));
        }
        sb.append("\r\n");

        for (Map<String, Object> row : rows) {
            for (int i = 0; i < keys.size(); i++) {
                if (i > 0) sb.append(';');
                Object val = row.get(keys.get(i));
                sb.append(escape(val == null ? "" : String.valueOf(val)));
            }
            sb.append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String escape(String value) {
        String clean = value.replace("\"", "\"\"");
        if (clean.contains(";") || clean.contains("\"") || clean.contains("\n") || clean.contains("\r")) {
            return "\"" + clean + "\"";
        }
        return clean;
    }
}
