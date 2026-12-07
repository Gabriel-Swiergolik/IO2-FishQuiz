package pl.pcz.io2.fishquizfrontend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizdb.DbTestSupport;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.dao.QuizDAO;
import pl.pcz.io2.fishquizfrontend.dao.impl.QuizDAOImpl;
import pl.pcz.io2.fishquizfrontend.dto.QuizDTO;
import pl.pcz.io2.fishquizfrontend.dto.QuizQuestionDTO;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testy quizów (CRUD, obrazy, CSV) na prawdziwej, tymczasowej bazie SQLite. */
class QuizServiceTest extends DbTestSupport {
    private Path imagesDir;
    private QuizDAO dao;
    private QuizService service;

    @BeforeEach
    void setUp() {
        imagesDir = tempDir.resolve("images");
        ImageManager images = new ImageManager(imagesDir);
        dao = new QuizDAOImpl();
        service = new QuizService(dao, images, new QuizCsvService(images), new ActionLogger());
    }

    private File image(String name) throws IOException {
        Path file = tempDir.resolve(name);
        Files.write(file, TestImages.png());
        return file.toFile();
    }

    private long imageCount() throws IOException {
        if (!Files.isDirectory(imagesDir)) return 0;
        try (Stream<Path> files = Files.list(imagesDir)) {
            return files.count();
        }
    }

    static QuizQuestionDTO form(int id, int quizId, String question, String correct, String... wrong) {
        QuizQuestionDTO dto = new QuizQuestionDTO();
        dto.setId(id);
        dto.setQuizId(quizId);
        dto.setQuestionText(question);
        dto.setCorrectAnswer(correct);
        dto.getWrongAnswers().addAll(List.of(wrong));
        return dto;
    }

    @Test
    void createRenameAndListQuizzesInPolishOrder() {
        service.create("Żaba");
        QuizDTO b = service.create("  Bobry ");
        service.create("Zebra");
        service.rename(b.getId(), "Aaa");

        assertEquals(List.of("Aaa", "Zebra", "Żaba"), service.findAll().stream().map(QuizDTO::getTitle).toList());
        assertThrows(IllegalArgumentException.class, () -> service.create("  "));
        assertThrows(IllegalArgumentException.class, () -> service.rename(b.getId(), ""));
    }

    @Test
    void savesAndEditsQuestionKeepingReviewState() throws IOException {
        QuizDTO quiz = service.create("Geografia");
        QuizQuestion saved = service.saveQuestion(
                form(0, quiz.getId(), " Stolica <b>Polski</b>? ", " Warszawa", "Kraków", " "), image("a.png"), false);

        assertTrue(saved.getId() > 0);
        assertEquals("Stolica <b>Polski</b>?", saved.getQuestionText());
        assertEquals(List.of("Kraków"), saved.getWrongAnswers());
        assertNotNull(saved.getImagePath());
        assertEquals(1, imageCount());

        saved.setRepetitions(4);
        dao.updateQuestion(saved);
        QuizQuestion edited = service.saveQuestion(
                form(saved.getId(), quiz.getId(), "Stolica?", "Warszawa", "Kraków", "Gdańsk"), null, true);

        assertEquals(List.of("Kraków", "Gdańsk"), edited.getWrongAnswers());
        assertNull(edited.getImagePath());
        assertEquals(4, dao.readQuestion(saved.getId()).orElseThrow().getRepetitions());
        assertEquals(0, imageCount());
    }

    @Test
    void invalidQuestionIsRejectedWithoutSideEffects() throws IOException {
        QuizDTO quiz = service.create("Q");

        assertThrows(IllegalArgumentException.class,
                () -> service.saveQuestion(form(0, quiz.getId(), "q", "a", "a"), image("a.png"), false));

        assertEquals(0, dao.getQuestions(quiz.getId()).size());
        assertEquals(0, imageCount());
    }

    @Test
    void questionInMissingQuizIsRejectedAndImageCleanedUp() throws IOException {
        assertThrows(DataAccessException.class,
                () -> service.saveQuestion(form(0, 999, "q", "a", "b"), image("a.png"), false));

        assertEquals(0, imageCount());
    }

    @Test
    void deletingQuizRemovesQuestionsAndTheirImages() throws IOException {
        QuizDTO quiz = service.create("Do usunięcia");
        service.saveQuestion(form(0, quiz.getId(), "q1", "a", "b"), image("1.png"), false);
        service.saveQuestion(form(0, quiz.getId(), "q2", "a", "b"), null, false);
        QuizDTO other = service.create("Zostaje");
        service.saveQuestion(form(0, other.getId(), "q3", "a", "b"), image("3.png"), false);

        service.delete(quiz.getId());

        assertEquals(List.of("Zostaje"), service.findAll().stream().map(QuizDTO::getTitle).toList());
        assertEquals(0, dao.getQuestions(quiz.getId()).size());
        assertEquals(1, dao.getQuestions(other.getId()).size());
        assertEquals(1, imageCount());
    }

    @Test
    void deleteQuestionRemovesItsImage() throws IOException {
        QuizDTO quiz = service.create("Q");
        QuizQuestion question = service.saveQuestion(form(0, quiz.getId(), "q", "a", "b"), image("1.png"), false);

        service.deleteQuestion(question.getId());
        service.deleteQuestion(question.getId());

        assertTrue(service.questions(quiz.getId()).isEmpty());
        assertEquals(0, imageCount());
    }

    @Test
    void exportAndImportRoundTripCreatesNewQuizWithImages() throws IOException {
        QuizDTO quiz = service.create("Zwierzęta");
        service.saveQuestion(form(0, quiz.getId(), "Kto \"miauczy\", a kto szczeka?", "kot, oczywiście", "pies", "krowa"),
                image("kot.png"), false);
        service.saveQuestion(form(0, quiz.getId(), "Ile łap?", "4", "3"), null, false);
        File csv = tempDir.resolve("zwierzeta.csv").toFile();

        assertEquals(2, service.exportCsv(quiz.getId(), csv));
        QuizService.ImportOutcome outcome = service.importCsv(csv);

        assertEquals("zwierzeta", outcome.quiz().getTitle());
        assertEquals(2, outcome.imported());
        assertTrue(outcome.skippedRows().isEmpty());
        List<QuizQuestion> imported = dao.getQuestions(outcome.quiz().getId());
        assertEquals("Kto \"miauczy\", a kto szczeka?", imported.get(0).getQuestionText());
        assertEquals("kot, oczywiście", imported.get(0).getCorrectAnswer());
        assertEquals(List.of("pies", "krowa"), imported.get(0).getWrongAnswers());
        assertEquals(List.of("3"), imported.get(1).getWrongAnswers());
        // Obraz został odtworzony jako osobny plik
        assertNotNull(imported.get(0).getImagePath());
        assertFalse(imported.get(0).getImagePath().equals(dao.getQuestions(quiz.getId()).get(0).getImagePath()));
        assertEquals(2, imageCount());
    }

    @Test
    void importSkipsBadRowsAndCreatesNothingWhenAllAreBad() throws IOException {
        Path csv = tempDir.resolve("zle.csv");
        Files.writeString(csv, "question,correct,wrong1\nq,a,a\n,x,y\nq,a\n", StandardCharsets.UTF_8);

        QuizService.ImportOutcome outcome = service.importCsv(csv.toFile());

        assertNull(outcome.quiz());
        assertEquals(3, outcome.skippedRows().size());
        assertTrue(service.findAll().isEmpty());
    }

    @Test
    void importRejectsImagePathOutsideImagesDir() throws IOException {
        Path csv = tempDir.resolve("sciezki.csv");
        Files.writeString(csv, "question,correct,wrong1,wrong2,wrong3,imagePath\n"
                + "q1,a,b,,,../sekret.png\nq2,a,b,,,ok.png\n", StandardCharsets.UTF_8);

        QuizService.ImportOutcome outcome = service.importCsv(csv.toFile());

        assertEquals(1, outcome.imported());
        assertEquals(1, outcome.skippedRows().size());
        assertEquals("ok.png", dao.getQuestions(outcome.quiz().getId()).get(0).getImagePath());
    }
}
