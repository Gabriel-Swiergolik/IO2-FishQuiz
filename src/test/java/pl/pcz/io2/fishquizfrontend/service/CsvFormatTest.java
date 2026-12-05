package pl.pcz.io2.fishquizfrontend.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class CsvFormatTest {
    @Test
    void quoteLeavesPlainValuesAndTurnsNullIntoEmpty() {
        assertEquals("kot", CsvFormat.quote("kot"));
        assertEquals("", CsvFormat.quote(null));
    }

    @Test
    void quoteWrapsFieldsWithSpecialCharactersAndDoublesQuotes() {
        assertEquals("\"a,b\"", CsvFormat.quote("a,b"));
        assertEquals("\"powiedział \"\"cześć\"\"\"", CsvFormat.quote("powiedział \"cześć\""));
        assertEquals("\"a\nb\"", CsvFormat.quote("a\nb"));
        assertEquals("\"a\rb\"", CsvFormat.quote("a\rb"));
    }

    @Test
    void parseReadsRecordsWithAnyLineEnding() {
        for (String eol : List.of("\r\n", "\n", "\r")) {
            List<CsvFormat.Record> records = CsvFormat.parse("a,b" + eol + "c,d" + eol);

            assertEquals(2, records.size());
            assertEquals(List.of("a", "b"), records.get(0).fields());
            assertEquals(List.of("c", "d"), records.get(1).fields());
        }
    }

    @Test
    void parseAcceptsMissingTrailingNewline() {
        assertEquals(List.of("c", "d"), CsvFormat.parse("a,b\nc,d").get(1).fields());
    }

    @Test
    void parseHandlesQuotedCommasQuotesAndNewlines() {
        List<CsvFormat.Record> records = CsvFormat.parse("\"a,b\",\"x\"\"y\",\"l1\nl2\"\nnext,row,here\n");

        assertEquals(List.of("a,b", "x\"y", "l1\nl2"), records.get(0).fields());
        assertNull(records.get(0).error());
        assertEquals(List.of("next", "row", "here"), records.get(1).fields());
    }

    @Test
    void parseKeepsEmptyFields() {
        assertEquals(List.of("a", "", "c"), CsvFormat.parse("a,,c\n").get(0).fields());
        assertEquals(List.of("", ""), CsvFormat.parse(",\n").get(0).fields());
    }

    @Test
    void parseSkipsBlankLines() {
        assertEquals(2, CsvFormat.parse("a,b\n\n\r\nc,d\n").size());
    }

    @Test
    void parseReportsLineNumberOfRecordStart() {
        List<CsvFormat.Record> records = CsvFormat.parse("\"a\nb\",c\nd,e\n");

        assertEquals(1, records.get(0).line());
        assertEquals(3, records.get(1).line());
    }

    @Test
    void parseFlagsUnclosedQuote() {
        assertNotNull(CsvFormat.parse("a,\"niezamknięte\nb,c\n").get(0).error());
    }

    @Test
    void parseFlagsCharactersAfterClosingQuoteAndKeepsNextRecords() {
        List<CsvFormat.Record> records = CsvFormat.parse("\"a\"x,b\nc,d\n");

        assertNotNull(records.get(0).error());
        assertNull(records.get(1).error());
        assertEquals(List.of("c", "d"), records.get(1).fields());
    }

    @Test
    void quoteAndParseRoundTrip() {
        String tricky = "a,\"b\"\nc";

        List<CsvFormat.Record> records = CsvFormat.parse(CsvFormat.quote(tricky) + "," + CsvFormat.quote("ok") + CsvFormat.EOL);

        assertEquals(List.of(tricky, "ok"), records.get(0).fields());
        assertNull(records.get(0).error());
    }
}
