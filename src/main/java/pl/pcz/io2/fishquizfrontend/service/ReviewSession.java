package pl.pcz.io2.fishquizfrontend.service;

import pl.pcz.io2.fishquizfrontend.dao.FlashcardDAO;
import pl.pcz.io2.fishquizfrontend.dao.FlashcardSetDAO;
import pl.pcz.io2.fishquizfrontend.model.AnswerQuality;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Stan jednej sesji powtórki: kolejka fiszek do powtórki, bieżąca pozycja i statystyki ocen.
 *
 * <p>Fiszki pozostające w wewnątrzsesyjnej fazie nauki ({@code interval == 0}, tj. po ocenie
 * {@link AnswerQuality#AGAIN} na 5 minut, kolejnych krokach {@link AnswerQuality#HARD}
 * w fazie nauki na 10/15/20 minut oraz pierwszym {@link AnswerQuality#GOOD} na 10 minut)
 * otrzymują termin powtórki w minutach i wracają na koniec kolejki bieżącej sesji,
 * aż przejdą do interwałów wielodniowych.
 */
public class ReviewSession {
    private final FlashcardDAO flashcardDAO;
    private final FlashcardSetDAO setDAO;
    private final SpacedRepetitionService spacedRepetitionService;
    private final ActionLogger actionLogger;
    private final Clock clock;

    private final List<Flashcard> queue = new ArrayList<>();
    private final Map<AnswerQuality, Integer> counts = new EnumMap<>(AnswerQuality.class);
    private int index;

    /**
     * Tworzy sesję powtórki z zegarem systemowym.
     *
     * @param flashcardDAO dostęp do fiszek
     * @param setDAO dostęp do zestawów
     * @param spacedRepetitionService algorytm powtórek interwałowych
     * @param actionLogger log akcji użytkownika
     */
    public ReviewSession(FlashcardDAO flashcardDAO, FlashcardSetDAO setDAO, SpacedRepetitionService spacedRepetitionService,
                       ActionLogger actionLogger) {
        this(flashcardDAO, setDAO, spacedRepetitionService, actionLogger, Clock.systemDefaultZone());
    }

    /**
     * Tworzy sesję powtórki z wstrzykniętym zegarem (do testów jednostkowych).
     *
     * @param flashcardDAO dostęp do fiszek
     * @param setDAO dostęp do zestawów
     * @param spacedRepetitionService algorytm powtórek interwałowych
     * @param actionLogger log akcji użytkownika
     * @param clock zegar wyznaczający bieżącą chwilę
     */
    public ReviewSession(FlashcardDAO flashcardDAO, FlashcardSetDAO setDAO, SpacedRepetitionService spacedRepetitionService,
                       ActionLogger actionLogger, Clock clock) {
        this.flashcardDAO = flashcardDAO;
        this.setDAO = setDAO;
        this.spacedRepetitionService = spacedRepetitionService;
        this.actionLogger = actionLogger;
        this.clock = clock;
    }

    /**
     * Rozpoczyna nową sesję ze wszystkimi fiszkami kwalifikującymi się do powtórki.
     *
     * @return liczba fiszek w kolejce startowej
     * @throws pl.pcz.io2.fishquizfrontend.dao.DataAccessException gdy odczyt z bazy się nie uda
     */
    public int start() {
        return begin(flashcardDAO.getDueFlashcards(LocalDateTime.now(clock)));
    }

    /**
     * Rozpoczyna nową sesję dla wybranego zestawu fiszek w jego kolejności.
     *
     * @param setId identyfikator zestawu
     * @param dueOnly {@code true}: tylko fiszki, których termin powtórki już nadszedł;
     *                {@code false}: wszystkie fiszki w zestawie
     * @return liczba fiszek w kolejce startowej
     * @throws pl.pcz.io2.fishquizfrontend.dao.DataAccessException gdy odczyt z bazy się nie uda
     */
    public int start(int setId, boolean dueOnly) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Flashcard> cards = setDAO.getFlashcardsForSet(setId);
        if (dueOnly) {
            cards = cards.stream()
                    .filter(card -> card.getNextReviewDate() != null && !card.getNextReviewDate().isAfter(now))
                    .toList();
        }
        return begin(cards);
    }

    private int begin(List<Flashcard> cards) {
        queue.clear();
        queue.addAll(cards);
        counts.clear();
        index = 0;
        return queue.size();
    }

    /**
     * Sprawdza, czy wszystkie fiszki w sesji zostały zatwierdzone na kolejne dni.
     *
     * @return {@code true}, gdy kolejka jest wyczerpana
     */
    public boolean isFinished() {
        return index >= queue.size();
    }

    /**
     * Zwraca aktualnie wyświetlaną fiszkę.
     *
     * @return bieżąca fiszka z kolejki
     * @throws IllegalStateException gdy sesja jest zakończona
     */
    public Flashcard current() {
        if (isFinished()) {
            throw new IllegalStateException("Sesja powtórki jest zakończona");
        }
        return queue.get(index);
    }

    /**
     * Zwraca podgląd czasu kolejnej powtórki bieżącej fiszki dla wskazanej oceny.
     *
     * @param quality ocena odpowiedzi
     * @return krótki opis odstępu (np. {@code "5 min"}, {@code "10 min"}, {@code "15 min"}, {@code "4 dni"})
     * @throws IllegalStateException gdy sesja jest zakończona
     */
    public String previewInterval(AnswerQuality quality) {
        return spacedRepetitionService.previewInterval(current(), quality);
    }

    /**
     * Zwraca pozycję bieżącej fiszki w kolejce (liczoną od 1).
     *
     * @return numer bieżącej fiszki w kolejce
     */
    public int position() {
        return index + 1;
    }

    /**
     * Zwraca aktualną długość kolejki (uwzględniającą fiszki pozostające w fazie nauki).
     *
     * @return liczba elementów w kolejce sesji
     */
    public int size() {
        return queue.size();
    }

    /**
     * Ocenia bieżącą fiszkę, przelicza kolejny termin powtórki i zapisuje zmiany w bazie.
     *
     * <p>Jeśli po ocenie fiszka pozostaje w wewnątrzsesyjnej fazie nauki ({@code interval == 0}),
     * zostaje ponownie dodana na koniec kolejki bieżącej sesji.
     *
     * @param quality ocena odpowiedzi wybrana przez użytkownika
     * @throws IllegalStateException gdy sesja jest zakończona
     * @throws pl.pcz.io2.fishquizfrontend.dao.DataAccessException gdy zapis do bazy się nie uda
     */
    public void grade(AnswerQuality quality) {
        Flashcard shown = current();
        Optional<Flashcard> stored = flashcardDAO.read(shown.getId());
        if (stored.isPresent()) {
            Flashcard card = stored.get();
            spacedRepetitionService.calculateNextReview(card, quality);
            flashcardDAO.update(card);
            actionLogger.logAction("REVIEW", "#" + card.getId() + " " + card.getFrontText()
                    + ": ocena " + quality.getLabel() + ", następna powtórka " + card.getNextReviewDate());
            counts.merge(quality, 1, Integer::sum);

            // Fiszki w fazie nauki (interwał w minutach, interval == 0) wracają na koniec kolejki sesji
            if (card.getInterval() == 0) {
                queue.add(card);
            }
        }
        index++;
    }

    /**
     * Zwraca łączną liczbę udzielonych ocen w bieżącej sesji.
     *
     * @return liczba wszystkich ocen w sesji
     */
    public int reviewedCount() {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Zwraca liczbę odpowiedzi z wybraną oceną w bieżącej sesji.
     *
     * @param quality ocena odpowiedzi
     * @return liczba wystąpień danej oceny
     */
    public int countFor(AnswerQuality quality) {
        return counts.getOrDefault(quality, 0);
    }

    /**
     * Zwraca zaokrąglony odsetek odpowiedzi zaliczających ({@link AnswerQuality#isPassing()}).
     *
     * @return procent poprawnych odpowiedzi (0–100); {@code 0}, gdy brak ocen
     */
    public int percentCorrect() {
        int reviewed = reviewedCount();
        if (reviewed == 0) {
            return 0;
        }
        int correct = counts.entrySet().stream()
                .filter(entry -> entry.getKey().isPassing())
                .mapToInt(Map.Entry::getValue)
                .sum();
        return (int) Math.round(100.0 * correct / reviewed);
    }
}