package pl.pcz.io2.fishquizfrontend.e2e;

import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Labeled;
import javafx.scene.control.TabPane;
import javafx.scene.input.KeyCode;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.testfx.api.FxAssert;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import pl.pcz.io2.fishquizdb.DatabaseManager;
import pl.pcz.io2.fishquizfrontend.AppContext;
import pl.pcz.io2.fishquizfrontend.FishQuizApp;
import pl.pcz.io2.fishquizfrontend.dao.FlashcardDAO;
import pl.pcz.io2.fishquizfrontend.dao.QuizDAO;
import pl.pcz.io2.fishquizfrontend.dao.impl.FlashcardDAOImpl;
import pl.pcz.io2.fishquizfrontend.dao.impl.QuizDAOImpl;
import pl.pcz.io2.fishquizfrontend.dto.QuizDTO;
import pl.pcz.io2.fishquizfrontend.dto.QuizQuestionDTO;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;
import pl.pcz.io2.fishquizfrontend.service.ActionLogger;
import pl.pcz.io2.fishquizfrontend.service.ImageManager;
import pl.pcz.io2.fishquizfrontend.service.QuizCsvService;
import pl.pcz.io2.fishquizfrontend.service.QuizService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.testfx.util.NodeQueryUtils.hasText;
import static org.testfx.util.NodeQueryUtils.isVisible;

/**
 * Testy E2E: prawdziwe okno aplikacji ({@code main-view.fxml}, ten sam {@link AppContext} co w produkcji)
 * na wirtualnym ekranie Monocle i tymczasowej bazie. Klikamy i piszemy jak użytkownik, a wynik sprawdzamy
 * w interfejsie oraz w bazie. Dane z polskimi znakami wpisujemy tylko w ASCII (robot klawiatury ich nie zna).
 */
class AppE2ETest extends ApplicationTest {
    private Path home;
    private AppContext context;

    @Override
    public void start(Stage stage) throws IOException {
        home = Files.createTempDirectory("fishquiz-e2e");
        System.setProperty("fishquiz.home", home.toString());
        DatabaseManager.init("jdbc:sqlite:" + home.resolve("database.db"));
        context = new AppContext();
        FXMLLoader loader = new FXMLLoader(FishQuizApp.class.getResource("main-view.fxml"));
        loader.setControllerFactory(context.controllerFactory());
        stage.setScene(new Scene(loader.load(), 900, 700));
        stage.show();
    }

    @Override
    public void stop() throws IOException {
        context.shutdown();
        DatabaseManager.close();
        System.clearProperty("fishquiz.home");
        try (Stream<Path> files = Files.walk(home)) {
            files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        }
    }

    // --- pomocnicy ---

    /** Zawartość aktualnie wybranej zakładki: te same id występują w kilku zakładkach, a niewybrane też są w scenie. */
    private Node selectedContent() {
        TabPane tabs = lookup(".tab-pane").queryAs(TabPane.class);
        return tabs.getSelectionModel().getSelectedItem().getContent();
    }

    private Node visibleNode(String id) {
        return from(selectedContent()).lookup(id).match(isVisible()).queryAll().stream().findFirst()
                .orElseThrow(() -> new AssertionError("Brak widocznego węzła " + id));
    }

    private void clickId(String id) {
        clickOn(visibleNode(id));
    }

    private void clickTab(String name) {
        clickOn(lookup(".tab-label").match(hasText(name)).queryAll().stream().findFirst()
                .orElseThrow(() -> new AssertionError("Brak zakładki " + name)));
    }

    /** Element z tekstem w wybranej zakładce (przyciski, opcje quizu). */
    private void clickText(String text) {
        clickOn(from(selectedContent()).lookup(hasText(text)).match(isVisible()).queryAll().stream().findFirst()
                .orElseThrow(() -> new AssertionError("Brak widocznego elementu z tekstem „" + text + "”")));
    }

    /** Element z tekstem w liście rozwijanej (poza zawartością zakładki). */
    private void clickPopupText(String text) {
        clickOn(lookup(".list-cell").match(hasText(text)).match(isVisible()).queryAll().stream().findFirst()
                .orElseThrow(() -> new AssertionError("Brak elementu listy z tekstem „" + text + "”")));
    }

    private boolean isShown(String text) {
        return !from(selectedContent()).lookup(hasText(text)).match(isVisible()).queryAll().isEmpty();
    }

    private String labelText(String id) {
        return ((Labeled) visibleNode(id)).getText();
    }

    private String flowText(String id) {
        return ((TextFlow) visibleNode(id)).getChildren().stream()
                .map(child -> ((Text) child).getText()).collect(Collectors.joining());
    }

    /** Czeka na zakończenie pracy w tle (wątek bazy) i zdarzeń interfejsu. */
    private void await(String what, BooleanSupplier condition) {
        long deadline = System.currentTimeMillis() + 10_000;
        while (true) {
            WaitForAsyncUtils.waitForFxEvents();
            try {
                if (condition.getAsBoolean()) {
                    return;
                }
            } catch (RuntimeException ignored) {
                // warunek może zależeć od elementu, który jeszcze się nie pojawił
            }
            if (System.currentTimeMillis() > deadline) {
                fail("Przekroczono czas oczekiwania na: " + what);
            }
            sleep(50);
        }
    }

    private static QuizService quizService() {
        ImageManager images = new ImageManager();
        return new QuizService(new QuizDAOImpl(), images, new QuizCsvService(images), new ActionLogger());
    }

    /** Quiz z pytaniami przygotowany bezpośrednio w bazie (bez klikania). */
    private QuizDTO seedQuiz(String title, String question, String correct, String... wrong) {
        QuizService service = quizService();
        QuizDTO quiz = service.create(title);
        QuizQuestionDTO dto = new QuizQuestionDTO();
        dto.setQuizId(quiz.getId());
        dto.setQuestionText(question);
        dto.setCorrectAnswer(correct);
        dto.getWrongAnswers().addAll(List.of(wrong));
        service.saveQuestion(dto, null, false);
        return quiz;
    }

    /** Przechodzi do quizu w zakładce rozwiązywania i go uruchamia. */
    private void startQuiz(String comboLabel) {
        clickTab("Rozwiązywanie quizu");
        await("lista quizów", () -> !((javafx.scene.control.ComboBox<?>) visibleNode("#quizCombo")).getItems().isEmpty());
        clickId("#quizCombo");
        clickPopupText(comboLabel);
        clickText("Rozpocznij quiz");
        await("pierwsze pytanie", () -> labelText("#progressLabel").startsWith("Pytanie 1 z"));
    }

    // --- scenariusze ---

    @Test
    void addedFlashcardShowsInBrowseTabAndCanBeReviewed() {
        clickId("#frontField");
        write("kot");
        clickId("#backArea");
        write("cat");
        clickId("#saveButton");
        FlashcardDAO dao = new FlashcardDAOImpl();
        await("zapis fiszki w bazie", () -> dao.findAll().size() == 1);

        clickTab("Przeglądanie");
        await("fiszka na liście", () -> isShown("cat"));
        assertTrue(isShown("kot"));

        clickTab("Powtórka fiszek");
        clickText("Rozpocznij test");
        await("awers", () -> flowText("#frontFlow").equals("kot"));
        clickText("Pokaż odpowiedź");
        await("rewers", () -> flowText("#backFlow").equals("cat"));
        // Przycisk oceny ma w podpisie podgląd odstępu, np. "Dobrze (10 min)"
        clickOn(lookup((Node n) -> n instanceof javafx.scene.control.Button b && b.getText() != null
                && b.getText().startsWith("Dobrze")).match(isVisible()).queryAll().iterator().next());

        await("zapis oceny", () -> dao.findAll().get(0).getRepetitions() == 1);
        Flashcard graded = dao.findAll().get(0);
        assertEquals(0, graded.getInterval());
        assertTrue(graded.getNextReviewDate().isAfter(java.time.LocalDateTime.now()));
    }

    @Test
    void flashcardFormRejectsEmptyBackAndSavesNothing() {
        clickId("#frontField");
        write("sam awers");
        clickId("#saveButton");

        await("komunikat o błędzie", () -> labelText("#statusLabel").contains("Uzupełnij"));
        assertEquals(0, new FlashcardDAOImpl().findAll().size());
    }

    @Test
    void userCreatesQuizWithFormattedQuestionAndSolvesItCorrectly() {
        clickTab("Quizy");
        clickId("#newQuizButton");
        await("okno nowego quizu", () -> lookup(".dialog-pane").tryQuery().isPresent());
        clickOn(lookup(".dialog-pane .text-field").queryAll().iterator().next());
        write("Geografia");
        clickOn(lookup(".dialog-pane .button").match(hasText("OK")).queryAll().iterator().next());
        QuizDAO dao = new QuizDAOImpl();
        await("quiz w bazie", () -> dao.findAll().size() == 1);
        int quizId = dao.findAll().get(0).getId();

        // Formatowanie: B wstawia znaczniki wokół kursora, a tekst wpisany między nimi jest pogrubiony
        clickId("#questionArea");
        write("Stolica ");
        clickId("#boldButton");
        write("Polski?");
        clickId("#correctField");
        write("Warszawa");
        clickId("#wrong1Field");
        write("Krakow");
        clickId("#wrong2Field");
        write("Gdansk");
        clickId("#saveButton");
        WaitForAsyncUtils.waitForFxEvents();
        await("pytanie w bazie", () -> dao.getQuestions(quizId).size() == 1);

        QuizQuestion saved = dao.getQuestions(quizId).get(0);
        assertEquals("Stolica <b>Polski?</b>", saved.getQuestionText());
        assertEquals("Warszawa", saved.getCorrectAnswer());
        assertEquals(List.of("Krakow", "Gdansk"), saved.getWrongAnswers());
        await("pytanie w tabeli", () -> isShown("Stolica Polski?"));

        startQuiz("Geografia (1 pytań)");
        // Formatowanie jest wyrenderowane, a nie pokazane jako znaczniki
        assertEquals("Stolica Polski?", flowText("#questionFlow"));
        clickText("Warszawa");
        await("informacja o poprawnej odpowiedzi", () -> labelText("#feedbackLabel").startsWith("Dobrze!"));
        clickText("Zakończ");
        await("podsumowanie", () -> labelText("#summaryLabel").contains("1 z 1 (100%)"));

        QuizQuestion reviewed = dao.readQuestion(saved.getId()).orElseThrow();
        assertEquals(1, reviewed.getRepetitions());
        assertTrue(reviewed.getNextReviewDate().isAfter(java.time.LocalDateTime.now()));
    }

    @Test
    void wrongAnswerIsShownAndQuestionComesBackUntilAnsweredCorrectly() {
        seedQuiz("Kolory", "Kolor nieba?", "niebieski", "czerwony", "zielony");

        startQuiz("Kolory (1 pytań)");
        clickText("czerwony");
        await("informacja o błędzie", () -> labelText("#feedbackLabel").startsWith("Błąd. Poprawna odpowiedź: niebieski"));
        clickText("Dalej");
        await("to samo pytanie drugi raz", () -> labelText("#progressLabel").equals("Pytanie 2 z 2"));
        clickText("niebieski");
        await("poprawna odpowiedź", () -> labelText("#feedbackLabel").startsWith("Dobrze!"));
        clickText("Zakończ");
        await("podsumowanie", () -> labelText("#summaryLabel").contains("1 z 2 (50%)"));
    }

    @Test
    void quizQuestionFormRequiresAWrongAnswer() {
        QuizDTO quiz = seedQuiz("Pusty", "Pytanie?", "tak", "nie");
        QuizDAO dao = new QuizDAOImpl();

        clickTab("Quizy");
        await("quiz na liście", () -> isShown("Pusty (1)"));
        clickText("Pusty (1)");
        clickId("#questionArea");
        write("Nowe pytanie");
        clickId("#correctField");
        write("odp");
        clickId("#saveButton");

        await("komunikat o błędzie", () -> labelText("#statusLabel").contains("błędną odpowiedź"));
        assertEquals(1, dao.getQuestions(quiz.getId()).size());
    }

    @Test
    void deletingQuizAfterConfirmationRemovesItAndItsQuestions() {
        QuizDTO quiz = seedQuiz("Do usuniecia", "q?", "a", "b");
        QuizDAO dao = new QuizDAOImpl();

        clickTab("Quizy");
        await("quiz na liście", () -> isShown("Do usuniecia (1)"));
        clickText("Do usuniecia (1)");
        clickId("#deleteQuizButton");
        // Okno potwierdzenia: Enter wybiera domyślny przycisk OK
        await("okno potwierdzenia", () -> !lookup(hasText("OK")).queryAll().isEmpty());
        push(KeyCode.ENTER);

        await("quiz usunięty z bazy", () -> dao.findAll().isEmpty());
        assertEquals(0, dao.getQuestions(quiz.getId()).size());
        await("lista pusta", () -> !isShown("Do usuniecia (1)"));
        assertNotNull(visibleNode("#newQuizButton"));
        assertFalse(isShown("Do usuniecia (1)"));
    }
}
