package pl.pcz.io2.fishquizfrontend.service;

import pl.pcz.io2.fishquizfrontend.model.AnswerQuality;
import pl.pcz.io2.fishquizfrontend.model.Reviewable;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Algorytm powtórek interwałowych wzorowany na podstawowym harmonogramie systemu Anki
 * (faza nauki w minutach przechodząca w zmodyfikowany SM-2 z odstępami w dniach).
 *
 * <p>Obsługuje cztery oceny z {@link AnswerQuality}:
 * <ul>
 *   <li>{@link AnswerQuality#AGAIN} – zeruje postęp ({@code repetitions = 0}, {@code interval = 0}),
 *       obniża współczynnik łatwości o 0.20 i planuje powtórkę za 5 minut;</li>
 *   <li>{@link AnswerQuality#HARD} – obniża współczynnik łatwości o 0.15; w fazie nauki
 *       ({@code interval == 0}) skaluje powtórkę według kroków
 *       10 min → 15 min →
 *       20 min → 1 dzień, a dla fiszki utrwalonej
 *       ({@code interval >= 1}) mnoży poprzedni odstęp przez 1.2 (zaokrąglone, co najmniej o 1 dzień więcej);</li>
 *   <li>{@link AnswerQuality#GOOD} – zachowuje współczynnik łatwości; pierwsze użycie na nowej fiszce
 *       ustawia powtórkę za 10 minut ({@code repetitions = 1},
 *       {@code interval = 0}), kolejne zatwierdza kartę na 1 dzień ({@code interval = 1}),
 *       następne na 6 dni, a dalsze wyznaczają {@code round(interval * EF)} (co najmniej o 1 dzień więcej);</li>
 *   <li>{@link AnswerQuality#EASY} – podnosi współczynnik łatwości o 0.15 (bez górnej granicy); dla fiszki
 *       w fazie nauki ({@code interval == 0}) od razu zatwierdza ją z odstępem 4 dni, dla {@code interval == 1}
 *       ustawia 8 dni ({@code round(6 * 1.3)}, bez udziału EF), a dla pozostałych stosuje
 *       {@code round(interval * EF * 1.3)} (co najmniej o 1 dzień więcej).</li>
 * </ul>
 * Serwis modyfikuje przekazaną encję w pamięci; zapis do bazy należy do wywołującego.
 */
public class SpacedRepetitionService {
    /** Minimalna dopuszczalna wartość współczynnika łatwości (EF). */
    public static final double MIN_EASINESS_FACTOR = 1.3;
    /** Opóźnienie ponownej powtórki w minutach po wybraniu opcji „Nie pamiętam”. */
    public static final int AGAIN_DELAY_MINUTES = 5;
    /** Pierwszy krok nauki w minutach dla opcji „Trudno”. */
    public static final int HARD_STEP_1_MINUTES = 10;
    /** Drugi krok nauki w minutach dla opcji „Trudno”. */
    public static final int HARD_STEP_2_MINUTES = 15;
    /** Trzeci krok nauki w minutach dla opcji „Trudno”. */
    public static final int HARD_STEP_3_MINUTES = 20;
    /** Opóźnienie kroku nauki w minutach po pierwszym wybraniu opcji „Dobrze”. */
    public static final int GOOD_INITIAL_DELAY_MINUTES = 10;

    private static final double HARD_MULTIPLIER = 1.2;
    private static final double EASY_BONUS = 1.3;
    private static final int EASY_INITIAL_INTERVAL_DAYS = 4;

    private final Clock clock;

    /** Tworzy serwis korzystający z zegara systemowego. */
    public SpacedRepetitionService() {
        this(Clock.systemDefaultZone());
    }

    /**
     * Tworzy serwis z podanym zegarem (używane głównie w testach jednostkowych).
     *
     * @param clock zegar wyznaczający bieżącą datę i godzinę
     */
    public SpacedRepetitionService(Clock clock) {
        this.clock = clock;
    }

    /**
     * Przelicza stan powtórek fiszki na podstawie oceny użytkownika według schematu Anki.
     *
     * <p>Fiszki będące w fazie nauki zachowują {@code interval == 0} i otrzymują termin
     * kolejnej powtórki wyrażony w minutach (kolejne kroki zliczane są w polu {@code repetitions}).
     * Po ukończeniu fazy nauki (lub wyborze {@link AnswerQuality#EASY}) fiszka przechodzi
     * do powtórek wielodniowych ({@code interval >= 1}).
     *
     * @param flashcard fiszka albo pytanie quizu modyfikowane w miejscu
     * @param quality wybrana ocena odpowiedzi (4-stopniowa skala Anki)
     * @param <T> typ elementu ze stanem powtórek
     * @return ta sama instancja z zaktualizowanymi polami algorytmu
     */
    public <T extends Reviewable> T calculateNextReview(T flashcard, AnswerQuality quality) {
        LocalDateTime now = LocalDateTime.now(clock);
        double easiness = flashcard.getEasinessFactor();
        int repetitions = flashcard.getRepetitions();
        int currentInterval = flashcard.getInterval();

        switch (quality) {
            case AGAIN -> {
                flashcard.setRepetitions(0);
                flashcard.setInterval(0);
                flashcard.setEasinessFactor(Math.max(MIN_EASINESS_FACTOR, easiness - 0.20));
                flashcard.setNextReviewDate(now.plusMinutes(AGAIN_DELAY_MINUTES));
            }
            case HARD -> {
                flashcard.setEasinessFactor(Math.max(MIN_EASINESS_FACTOR, easiness - 0.15));
                if (currentInterval == 0) {
                    // Wolniejsze skalowanie w fazie nauki: 10 min -> 15 min -> 20 min -> 1 dzień
                    if (repetitions == 0) {
                        flashcard.setRepetitions(1);
                        flashcard.setInterval(0);
                        flashcard.setNextReviewDate(now.plusMinutes(HARD_STEP_1_MINUTES));
                    } else if (repetitions == 1) {
                        flashcard.setRepetitions(2);
                        flashcard.setInterval(0);
                        flashcard.setNextReviewDate(now.plusMinutes(HARD_STEP_2_MINUTES));
                    } else if (repetitions == 2) {
                        flashcard.setRepetitions(3);
                        flashcard.setInterval(0);
                        flashcard.setNextReviewDate(now.plusMinutes(HARD_STEP_3_MINUTES));
                    } else {
                        flashcard.setRepetitions(repetitions + 1);
                        flashcard.setInterval(1);
                        flashcard.setNextReviewDate(now.plusDays(1));
                    }
                } else {
                    int nextInterval = Math.max(currentInterval + 1,
                            (int) Math.round(currentInterval * HARD_MULTIPLIER));
                    flashcard.setRepetitions(repetitions + 1);
                    flashcard.setInterval(nextInterval);
                    flashcard.setNextReviewDate(now.plusDays(nextInterval));
                }
            }
            case GOOD -> {
                if (currentInterval == 0) {
                    if (repetitions == 0) {
                        // Pierwsze „Dobrze” w fazie nauki: powtórka za 10 minut
                        flashcard.setRepetitions(1);
                        flashcard.setInterval(0);
                        flashcard.setNextReviewDate(now.plusMinutes(GOOD_INITIAL_DELAY_MINUTES));
                    } else {
                        // Kolejne „Dobrze” po zaliczeniu kroku nauki: przejście na interwał 1 dnia
                        flashcard.setRepetitions(repetitions + 1);
                        flashcard.setInterval(1);
                        flashcard.setNextReviewDate(now.plusDays(1));
                    }
                } else if (currentInterval == 1) {
                    flashcard.setRepetitions(repetitions + 1);
                    flashcard.setInterval(6);
                    flashcard.setNextReviewDate(now.plusDays(6));
                } else {
                    int nextInterval = Math.max(currentInterval + 1, (int) Math.round(currentInterval * easiness));
                    flashcard.setRepetitions(repetitions + 1);
                    flashcard.setInterval(nextInterval);
                    flashcard.setNextReviewDate(now.plusDays(nextInterval));
                }
            }
            case EASY -> {
                int nextInterval;
                int nextRepetitions;
                if (currentInterval == 0) {
                    // Natychmiastowe ukończenie fazy nauki z bonusem początkowym 4 dni
                    nextInterval = EASY_INITIAL_INTERVAL_DAYS;
                    nextRepetitions = Math.max(2, repetitions + 1);
                } else if (currentInterval == 1) {
                    nextInterval = Math.max(6, (int) Math.round(6 * EASY_BONUS));
                    nextRepetitions = repetitions + 1;
                } else {
                    nextInterval = Math.max(currentInterval + 1,
                            (int) Math.round(currentInterval * easiness * EASY_BONUS));
                    nextRepetitions = repetitions + 1;
                }
                flashcard.setRepetitions(nextRepetitions);
                flashcard.setInterval(nextInterval);
                flashcard.setEasinessFactor(easiness + 0.15);
                flashcard.setNextReviewDate(now.plusDays(nextInterval));
            }
        }
        return flashcard;
    }

    /**
     * Wylicza czytelny opis czasu kolejnej powtórki dla podanej oceny bez modyfikowania fiszki
     * (do wyświetlenia na przyciskach oceny w widoku quizu).
     *
     * @param flashcard oceniany element (fiszka lub pytanie quizu)
     * @param quality symulowana ocena odpowiedzi
     * @return krótki opis odstępu, np. {@code "5 min"}, {@code "10 min"}, {@code "15 min"}, {@code "1 dzień"}
     */
    public String previewInterval(Reviewable flashcard, AnswerQuality quality) {
        LocalDateTime now = LocalDateTime.now(clock);
        Reviewable copy = new Reviewable() {};
        copy.setRepetitions(flashcard.getRepetitions());
        copy.setInterval(flashcard.getInterval());
        copy.setEasinessFactor(flashcard.getEasinessFactor());
        calculateNextReview(copy, quality);

        int days = copy.getInterval();
        if (days == 0) {
            long minutes = ChronoUnit.MINUTES.between(now, copy.getNextReviewDate());
            return minutes + " min";
        }
        return days == 1 ? "1 dzień" : days + " dni";
    }
}