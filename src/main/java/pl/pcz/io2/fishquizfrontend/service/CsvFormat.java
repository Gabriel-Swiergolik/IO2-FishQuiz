package pl.pcz.io2.fishquizfrontend.service;

import java.util.ArrayList;
import java.util.List;

/**
 * Wspólny format plików CSV (RFC 4180) dla importu i eksportu fiszek oraz quizów:
 * cytowanie pól i parser tolerujący CRLF, LF, samo CR i brak końcowego znaku nowej linii.
 */
final class CsvFormat {
    /** Znak kolejności bajtów (BOM) dopisywany na początku eksportu, żeby Excel rozpoznał UTF-8. */
    static final char BOM = '﻿';
    /** Koniec wiersza w eksporcie. */
    static final String EOL = "\r\n";

    /**
     * Jeden rekord CSV.
     * @param line numer linii w pliku, od której zaczyna się rekord
     * @param fields pola rekordu
     * @param error opis błędu składni albo {@code null}, gdy rekord jest poprawny składniowo
     */
    record Record(int line, List<String> fields, String error) {}

    private CsvFormat() {}

    /**
     * Ujmuje pole w cudzysłowy, gdy zawiera {@code ,}, {@code "} albo znak nowej linii.
     * @param value wartość pola; {@code null} daje pusty tekst
     * @return pole gotowe do zapisu
     */
    static String quote(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /**
     * Prosty parser RFC 4180: pola w cudzysłowach mogą zawierać przecinki, {@code ""} i nowe linie.
     * Puste linie są pomijane; wiersz ze źle postawionym cudzysłowem zwraca rekord z opisem błędu.
     * @param text cała zawartość pliku (bez BOM)
     * @return rekordy w kolejności z pliku
     */
    static List<Record> parse(String text) {
        List<Record> records = new ArrayList<>();
        int n = text.length();
        int i = 0;
        int line = 1;

        while (i < n) {
            int recordLine = line;
            List<String> fields = new ArrayList<>();
            StringBuilder field = new StringBuilder();
            String error = null;
            boolean blank = true;

            while (true) {
                if (i < n && text.charAt(i) == '"') {
                    blank = false;
                    i++;
                    boolean closed = false;
                    while (i < n) {
                        char c = text.charAt(i);
                        if (c == '"') {
                            if (i + 1 < n && text.charAt(i + 1) == '"') {
                                field.append('"');
                                i += 2;
                            } else {
                                i++;
                                closed = true;
                                break;
                            }
                        } else {
                            if (c == '\n') line++;
                            field.append(c);
                            i++;
                        }
                    }
                    if (!closed) {
                        // Do końca pliku nie było zamykającego cudzysłowu: reszta pliku to ten jeden wiersz
                        error = "niezamknięty cudzysłów";
                        break;
                    }
                    if (i < n && !isSeparator(text.charAt(i))) {
                        error = "nieoczekiwany znak po zamykającym cudzysłowie";
                        while (i < n && text.charAt(i) != '\n') i++;
                    }
                } else {
                    while (i < n && !isSeparator(text.charAt(i))) {
                        field.append(text.charAt(i));
                        i++;
                    }
                    if (field.length() > 0) blank = false;
                }

                fields.add(field.toString());
                field.setLength(0);
                if (i < n && text.charAt(i) == ',') {
                    blank = false;
                    i++;
                    continue;
                }
                // Koniec rekordu: CRLF, LF, samo CR albo koniec pliku
                if (i < n && text.charAt(i) == '\r') i++;
                if (i < n && text.charAt(i) == '\n') i++;
                line++;
                break;
            }

            if (!blank || error != null) {
                records.add(new Record(recordLine, fields, error));
            }
        }
        return records;
    }

    private static boolean isSeparator(char c) {
        return c == ',' || c == '\r' || c == '\n';
    }
}
