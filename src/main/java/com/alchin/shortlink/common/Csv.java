package com.alchin.shortlink.common;

import java.util.StringJoiner;

/** Minimal RFC 4180 CSV encoding with protection against spreadsheet formula injection. */
public final class Csv {
    private Csv() {}

    public static String row(Object... cells) {
        StringJoiner joiner = new StringJoiner(",", "", "\r\n");
        for (Object cell : cells) joiner.add(cell(cell));
        return joiner.toString();
    }

    static String cell(Object value) {
        if (value == null) return "";
        String text = value.toString();
        // Spreadsheets execute cells starting with these characters as formulas (CWE-1236).
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0 && !(value instanceof Number)) {
            text = "'" + text;
        }
        boolean quote = text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r");
        return quote ? "\"" + text.replace("\"", "\"\"") + "\"" : text;
    }
}
