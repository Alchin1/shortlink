package com.alchin.shortlink.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvTest {
    @Test
    void joinsCellsWithCrlf() {
        assertEquals("a,1,\r\n", Csv.row("a", 1, null));
    }

    @Test
    void quotesSeparatorsQuotesAndNewlines() {
        assertEquals("\"a,b\"", Csv.cell("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", Csv.cell("say \"hi\""));
        assertEquals("\"line\nbreak\"", Csv.cell("line\nbreak"));
    }

    @Test
    void neutralisesSpreadsheetFormulas() {
        assertEquals("'=1+1", Csv.cell("=1+1"));
        assertEquals("\"'=HYPERLINK(\"\"http://x\"\")\"", Csv.cell("=HYPERLINK(\"http://x\")"));
        assertEquals("'+cmd", Csv.cell("+cmd"));
        assertEquals("'-1+2", Csv.cell("-1+2"));
        assertEquals("'@SUM(A1)", Csv.cell("@SUM(A1)"));
        assertEquals("-5", Csv.cell(-5), "real numbers are left alone");
    }
}
