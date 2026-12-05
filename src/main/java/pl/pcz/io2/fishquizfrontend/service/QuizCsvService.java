package pl.pcz.io2.fishquizfrontend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Eksport i import pytań jednego quizu w formacie CSV (ta sama składnia co fiszki, zob. {@link CsvFormat}).
 *
 * <p>Nagłówek: {@code question,correct,wrong1,wrong2,wrong3,imagePath,imageData}. Kolumny {@code wrong2},
 * {@code wrong3}, {@code imagePath} i {@code imageData} mogą być puste. {@code imageData} to obraz w Base64,
 * format wynika z rozszerzenia w {@code imagePath}; obrazy są zapisywane przez {@link ImageManager} pod nowymi
 * nazwami. Import jest pobłażliwy jak przy fiszkach: brak nagłówka, LF i puste linie są akceptowane,
 * a błędny wiersz (zła liczba pól, niepoprawne pytanie, błędne Base64, niedozwolona nazwa obrazu)
 * jest pomijany z opisem w {@code ImportResult.skippedRows()}. Postęp powtórek nie jest eksportowany.
 *
 * <p>Serwis nie zapisuje niczego w bazie; pytania zapisuje {@link QuizService}.
 */
public class QuizCsvService {
    private static final Logger log = LoggerFactory.getLogger(QuizCsvService.class);
    private static final String HEADER = "question,correct,wrong1,wrong2,wrong3,imagePath,imageData";
    private static final int FIELDS = 7;

    /**
     * Wynik importu.
     * @param questions nowe pytania (id 0, quizId 0, domyślny stan powtórek), jeszcze niezapisane w bazie
     * @param skippedRows opisy pominiętych wierszy, z numerem linii w pliku
     * @param savedImages nazwy plików obrazów zapisanych z kolumny imageData
     */
    public record ImportResult(List<QuizQuestion> questions, List<String> skippedRows, List<String> savedImages) {}

    private final ImageManager imageManager;

    /**
     * Serwis zapisujący i odczytujący obrazy przez podany menedżer.
     * @param imageManager zapis obrazów przy imporcie i odczyt przy eksporcie
     */
    public QuizCsvService(ImageManager imageManager) {
        this.imageManager = imageManager;
    }

    /**
     * Odczytuje pytania z pliku CSV. Błędne wiersze są pomijane.
     * @param file plik CSV w UTF-8
     * @return pytania do zapisania, pominięte wiersze i zapisane obrazy
     * @throws UncheckedIOException gdy nie udało się odczytać pliku lub zapisać obrazu
     */
    public ImportResult importFromCsv(File file) {
        String content;
        try {
            content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się odczytać pliku CSV " + file, e);
        }
        if (!content.isEmpty() && content.charAt(0) == CsvFormat.BOM) {
            content = content.substring(1);
        }

        List<QuizQuestion> questions = new ArrayList<>();
        List<String> skippedRows = new ArrayList<>();
        List<String> savedImages = new ArrayList<>();
        boolean firstRecord = true;
        try {
            for (CsvFormat.Record record : CsvFormat.parse(content)) {
                List<String> fields = record.fields();
                if (record.error() == null && firstRecord && isHeader(fields)) {
                    firstRecord = false;
                    continue;
                }
                firstRecord = false;

                String error = record.error();
                if (error == null && (fields.size() < 3 || fields.size() > FIELDS)) {
                    error = "oczekiwano od 3 do " + FIELDS + " pól, jest " + fields.size();
                }
                List<String> wrong = new ArrayList<>();
                String imagePath = null;
                byte[] imageBytes = null;
                if (error == null) {
                    for (int i = 2; i < Math.min(5, fields.size()); i++) {
                        if (!fields.get(i).isBlank()) {
                            wrong.add(fields.get(i));
                        }
                    }
                    error = QuizValidator.validate(fields.get(0), fields.get(1), wrong);
                }
                if (error == null && fields.size() > 5 && !fields.get(5).isBlank()) {
                    imagePath = fields.get(5);
                    String imageData = fields.size() > 6 ? fields.get(6).strip() : "";
                    if (imageData.isEmpty()) {
                        // Sama nazwa, bez zawartości: dozwolona tylko dla pliku z katalogu obrazów
                        if (!imageManager.isSafeName(imagePath)) {
                            error = "niedozwolona nazwa pliku obrazu (poza katalogiem obrazów)";
                        }
                    } else {
                        try {
                            imageBytes = Base64.getDecoder().decode(imageData);
                        } catch (IllegalArgumentException e) {
                            error = "niepoprawne dane obrazu (Base64)";
                        }
                    }
                } else if (error == null && fields.size() > 6 && !fields.get(6).isBlank()) {
                    error = "dane obrazu bez nazwy pliku (nie wiadomo, jaki to format)";
                }
                if (error == null && imageBytes != null) {
                    // Zapis na końcu, więc pominięty wiersz nie zostawia pliku
                    try {
                        imagePath = imageManager.saveImage(imageBytes, imagePath);
                        savedImages.add(imagePath);
                    } catch (IllegalArgumentException e) {
                        error = e.getMessage();
                    }
                }
                if (error != null) {
                    String message = "Wiersz " + record.line() + ": " + error;
                    log.warn("Import CSV quizu {}: pominięto. {}", file, message);
                    skippedRows.add(message);
                    continue;
                }
                questions.add(new QuizQuestion(0, 0, fields.get(0).strip(), imagePath, fields.get(1).strip(),
                        wrong.stream().map(String::strip).toList()));
            }
        } catch (RuntimeException e) {
            // Import przerwany (np. brak miejsca na dysku): usuwamy obrazy zapisane do tej pory
            savedImages.forEach(this::deleteImageQuietly);
            throw e;
        }
        return new ImportResult(questions, skippedRows, savedImages);
    }

    /**
     * Zapisuje pytania do pliku CSV. Brak pliku obrazu nie przerywa eksportu.
     * @param questions pytania do eksportu
     * @param file plik docelowy (nadpisywany)
     * @throws UncheckedIOException gdy nie udało się zapisać pliku
     */
    public void exportToCsv(List<QuizQuestion> questions, File file) {
        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write(CsvFormat.BOM);
            writer.write(HEADER);
            writer.write(CsvFormat.EOL);
            for (QuizQuestion question : questions) {
                List<String> wrong = question.getWrongAnswers();
                writer.write(CsvFormat.quote(question.getQuestionText()));
                writer.write(',');
                writer.write(CsvFormat.quote(question.getCorrectAnswer()));
                for (int i = 0; i < QuizQuestion.MAX_WRONG_ANSWERS; i++) {
                    writer.write(',');
                    writer.write(CsvFormat.quote(i < wrong.size() ? wrong.get(i) : ""));
                }
                writer.write(',');
                writer.write(CsvFormat.quote(question.getImagePath()));
                writer.write(',');
                writer.write(encodeImage(question.getImagePath(), file));
                writer.write(CsvFormat.EOL);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się zapisać pliku CSV " + file, e);
        }
    }

    // Base64 nie zawiera przecinków, cudzysłowów ani nowych linii, więc nie wymaga cytowania
    private String encodeImage(String imagePath, File file) {
        if (imagePath == null || imagePath.isBlank()) {
            return "";
        }
        try {
            return Base64.getEncoder().encodeToString(Files.readAllBytes(imageManager.resolvePath(imagePath)));
        } catch (IOException | IllegalArgumentException e) {
            log.warn("Eksport CSV quizu {}: nie udało się odczytać obrazu {}, pytanie bez danych obrazu ({})",
                    file, imagePath, e.toString());
            return "";
        }
    }

    private void deleteImageQuietly(String path) {
        try {
            imageManager.deleteImage(path);
        } catch (UncheckedIOException e) {
            log.warn("Nie udało się usunąć pliku obrazu {}", path, e);
        }
    }

    private static boolean isHeader(List<String> fields) {
        return fields.size() >= 2
                && fields.get(0).trim().equalsIgnoreCase("question")
                && fields.get(1).trim().equalsIgnoreCase("correct");
    }
}
