package pl.pcz.io2.fishquizfrontend.service;

import pl.pcz.io2.fishquizfrontend.dao.QuizDAO;
import pl.pcz.io2.fishquizfrontend.model.AnswerQuality;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Stan jednego rozwiązywania quizu: kolejka pytań, opcje bieżącego pytania w losowej kolejności i wynik.
 *
 * <p>Każda odpowiedź wchodzi do algorytmu powtórek: poprawna jako {@link AnswerQuality#GOOD},
 * błędna jako {@link AnswerQuality#AGAIN}. Błędnie odpowiedziane pytanie wraca na koniec kolejki
 * bieżącej sesji, a poprawnie odpowiedziane dostaje termin kolejnej powtórki i do sesji nie wraca.
 *
 * <p>Przebieg: {@link #start}, potem dla każdego pytania {@link #answer} i {@link #next}.
 */
public class QuizSession {
    /**
     * Wynik odpowiedzi na pytanie.
     * @param correct czy wybrana opcja była poprawna
     * @param correctAnswer poprawna odpowiedź (do pokazania po błędzie)
     * @param nextReview krótki opis czasu kolejnej powtórki pytania, np. {@code "10 min"} albo {@code "1 dzień"}
     */
    public record Result(boolean correct, String correctAnswer, String nextReview) {}

    private final QuizDAO quizDAO;
    private final SpacedRepetitionService spacedRepetitionService;
    private final ActionLogger actionLogger;
    private final Clock clock;
    private final Random random;

    private final List<QuizQuestion> queue = new ArrayList<>();
    private List<String> options = List.of();
    private int index;
    private boolean answered;
    private int correctCount;
    private int wrongCount;

    /**
     * Tworzy sesję z zegarem systemowym i losowością systemową.
     * @param quizDAO dostęp do pytań
     * @param spacedRepetitionService algorytm powtórek interwałowych
     * @param actionLogger log akcji użytkownika
     */
    public QuizSession(QuizDAO quizDAO, SpacedRepetitionService spacedRepetitionService, ActionLogger actionLogger) {
        this(quizDAO, spacedRepetitionService, actionLogger, Clock.systemDefaultZone(), new Random());
    }

    /**
     * Tworzy sesję z wstrzykniętym zegarem i losowością (do testów jednostkowych).
     * @param quizDAO dostęp do pytań
     * @param spacedRepetitionService algorytm powtórek interwałowych
     * @param actionLogger log akcji użytkownika
     * @param clock zegar wyznaczający bieżącą chwilę
     * @param random źródło losowej kolejności opcji
     */
    public QuizSession(QuizDAO quizDAO, SpacedRepetitionService spacedRepetitionService, ActionLogger actionLogger,
                       Clock clock, Random random) {
        this.quizDAO = quizDAO;
        this.spacedRepetitionService = spacedRepetitionService;
        this.actionLogger = actionLogger;
        this.clock = clock;
        this.random = random;
    }

    /**
     * Rozpoczyna nową sesję dla quizu.
     * @param quizId identyfikator quizu
     * @param dueOnly {@code true}: tylko pytania, których termin powtórki już nadszedł; {@code false}: wszystkie
     * @return liczba pytań w kolejce startowej
     * @throws pl.pcz.io2.fishquizfrontend.dao.DataAccessException gdy odczyt z bazy się nie uda
     */
    public int start(int quizId, boolean dueOnly) {
        List<QuizQuestion> questions = dueOnly
                ? quizDAO.getDueQuestions(quizId, LocalDateTime.now(clock))
                : quizDAO.getQuestions(quizId);
        queue.clear();
        queue.addAll(questions);
        index = 0;
        correctCount = 0;
        wrongCount = 0;
        answered = false;
        shuffleOptions();
        return queue.size();
    }

    /** @return {@code true}, gdy kolejka jest wyczerpana */
    public boolean isFinished() {
        return index >= queue.size();
    }

    /**
     * @return bieżące pytanie
     * @throws IllegalStateException gdy sesja jest zakończona
     */
    public QuizQuestion current() {
        if (isFinished()) {
            throw new IllegalStateException("Quiz jest zakończony");
        }
        return queue.get(index);
    }

    /** @return opcje bieżącego pytania (poprawna i błędne) w losowej, stałej dla tego pytania kolejności */
    public List<String> options() {
        return options;
    }

    /** @return numer bieżącego pytania w kolejce, liczony od 1 */
    public int position() {
        return index + 1;
    }

    /** @return długość kolejki (rośnie, gdy błędnie odpowiedziane pytania wracają na koniec) */
    public int size() {
        return queue.size();
    }

    /** @return liczba poprawnych odpowiedzi w sesji */
    public int correctCount() {
        return correctCount;
    }

    /** @return liczba błędnych odpowiedzi w sesji */
    public int wrongCount() {
        return wrongCount;
    }

    /** @return odsetek poprawnych odpowiedzi (0–100); 0, gdy jeszcze nie odpowiedziano */
    public int percentCorrect() {
        int answeredCount = correctCount + wrongCount;
        return answeredCount == 0 ? 0 : (int) Math.round(100.0 * correctCount / answeredCount);
    }

    /**
     * Odpowiada na bieżące pytanie, przelicza termin kolejnej powtórki i zapisuje go w bazie.
     * @param optionIndex indeks wybranej opcji w {@link #options()}
     * @return wynik odpowiedzi
     * @throws IllegalStateException gdy sesja jest zakończona albo na to pytanie już odpowiedziano
     * @throws IndexOutOfBoundsException gdy indeks nie wskazuje opcji
     * @throws pl.pcz.io2.fishquizfrontend.dao.DataAccessException gdy zapis do bazy się nie uda
     */
    public Result answer(int optionIndex) {
        QuizQuestion shown = current();
        if (answered) {
            throw new IllegalStateException("Na to pytanie już odpowiedziano");
        }
        boolean correct = options.get(optionIndex).equals(shown.getCorrectAnswer());
        AnswerQuality quality = correct ? AnswerQuality.GOOD : AnswerQuality.AGAIN;
        String nextReview = spacedRepetitionService.previewInterval(shown, quality);

        // Świeży odczyt: edycja pytania mogła w międzyczasie zmienić jego treść
        Optional<QuizQuestion> stored = quizDAO.readQuestion(shown.getId());
        if (stored.isPresent()) {
            QuizQuestion question = stored.get();
            spacedRepetitionService.calculateNextReview(question, quality);
            quizDAO.updateQuestion(question);
            actionLogger.logAction("ANSWER", "pytanie #" + question.getId() + ": "
                    + (correct ? "poprawnie" : "błędnie") + ", następna powtórka " + question.getNextReviewDate());
            if (!correct) {
                queue.add(question);
            }
        }
        if (correct) {
            correctCount++;
        } else {
            wrongCount++;
        }
        answered = true;
        return new Result(correct, shown.getCorrectAnswer(), nextReview);
    }

    /**
     * Przechodzi do następnego pytania.
     * @throws IllegalStateException gdy bieżące pytanie czeka jeszcze na odpowiedź
     */
    public void next() {
        if (!isFinished() && !answered) {
            throw new IllegalStateException("Najpierw odpowiedz na pytanie");
        }
        index++;
        answered = false;
        shuffleOptions();
    }

    private void shuffleOptions() {
        if (isFinished()) {
            options = List.of();
            return;
        }
        QuizQuestion question = queue.get(index);
        List<String> shuffled = new ArrayList<>(question.getWrongAnswers());
        shuffled.add(question.getCorrectAnswer());
        Collections.shuffle(shuffled, random);
        options = List.copyOf(shuffled);
    }
}
