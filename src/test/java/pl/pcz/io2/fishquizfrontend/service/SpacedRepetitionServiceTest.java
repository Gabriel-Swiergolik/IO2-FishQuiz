package pl.pcz.io2.fishquizfrontend.service;

import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizfrontend.model.AnswerQuality;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Testy jednostkowe algorytmu powtórek interwałowych {@link SpacedRepetitionService}.
 */
class SpacedRepetitionServiceTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 10, 12, 0);
    private static final double DELTA = 1e-9;

    private final SpacedRepetitionService service = new SpacedRepetitionService(
            Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    private Flashcard freshCard() {
        return new Flashcard(0, "kot", "cat", null);
    }

    @Test
    void againSchedulesFiveMinutesAndResetsProgress() {
        Flashcard card = freshCard();
        card.setRepetitions(3);
        card.setInterval(15);
        card.setEasinessFactor(2.5);

        Flashcard result = service.calculateNextReview(card, AnswerQuality.AGAIN);

        assertSame(card, result);
        assertEquals(0, card.getRepetitions());
        assertEquals(0, card.getInterval());
        assertEquals(2.3, card.getEasinessFactor(), DELTA);
        assertEquals(NOW.plusMinutes(SpacedRepetitionService.AGAIN_DELAY_MINUTES), card.getNextReviewDate());
    }

    @Test
    void hardScalesGraduallyThroughTenFifteenTwentyMinutesThenDays() {
        Flashcard card = freshCard();

        // 1. „Trudno”: 10 min
        service.calculateNextReview(card, AnswerQuality.HARD);
        assertEquals(1, card.getRepetitions());
        assertEquals(0, card.getInterval());
        assertEquals(2.35, card.getEasinessFactor(), DELTA);
        assertEquals(NOW.plusMinutes(SpacedRepetitionService.HARD_STEP_1_MINUTES), card.getNextReviewDate());

        // 2. „Trudno”: 15 min
        service.calculateNextReview(card, AnswerQuality.HARD);
        assertEquals(2, card.getRepetitions());
        assertEquals(0, card.getInterval());
        assertEquals(NOW.plusMinutes(SpacedRepetitionService.HARD_STEP_2_MINUTES), card.getNextReviewDate());

        // 3. „Trudno”: 20 min
        service.calculateNextReview(card, AnswerQuality.HARD);
        assertEquals(3, card.getRepetitions());
        assertEquals(0, card.getInterval());
        assertEquals(NOW.plusMinutes(SpacedRepetitionService.HARD_STEP_3_MINUTES), card.getNextReviewDate());

        // 4. „Trudno”: przejście na 1 dzień
        service.calculateNextReview(card, AnswerQuality.HARD);
        assertEquals(4, card.getRepetitions());
        assertEquals(1, card.getInterval());
        assertEquals(NOW.plusDays(1), card.getNextReviewDate());

        // 5. „Trudno”: dalsze skalowanie w dniach (1 -> 2 dni)
        service.calculateNextReview(card, AnswerQuality.HARD);
        assertEquals(5, card.getRepetitions());
        assertEquals(2, card.getInterval());
        assertEquals(NOW.plusDays(2), card.getNextReviewDate());

        // Dla utrwalonej fiszki o odstępie 10 dni mnoży przez 1.2 -> 12 dni
        Flashcard mature = freshCard();
        mature.setRepetitions(4);
        mature.setInterval(10);
        service.calculateNextReview(mature, AnswerQuality.HARD);
        assertEquals(5, mature.getRepetitions());
        assertEquals(12, mature.getInterval());
        assertEquals(NOW.plusDays(12), mature.getNextReviewDate());
    }

    @Test
    void goodStartsWithTenMinutesThenOneSixAndEasinessFactor() {
        Flashcard card = freshCard();

        // 1. użycie „Dobrze”: krok nauki 10 min
        service.calculateNextReview(card, AnswerQuality.GOOD);
        assertEquals(1, card.getRepetitions());
        assertEquals(0, card.getInterval());
        assertEquals(NOW.plusMinutes(SpacedRepetitionService.GOOD_INITIAL_DELAY_MINUTES), card.getNextReviewDate());

        // 2. użycie „Dobrze”: wyjście z fazy nauki na 1 dzień
        service.calculateNextReview(card, AnswerQuality.GOOD);
        assertEquals(2, card.getRepetitions());
        assertEquals(1, card.getInterval());
        assertEquals(NOW.plusDays(1), card.getNextReviewDate());

        // 3. użycie „Dobrze”: 6 dni
        service.calculateNextReview(card, AnswerQuality.GOOD);
        assertEquals(3, card.getRepetitions());
        assertEquals(6, card.getInterval());
        assertEquals(NOW.plusDays(6), card.getNextReviewDate());

        // 4. użycie „Dobrze”: round(6 * 2.5) = 15 dni
        service.calculateNextReview(card, AnswerQuality.GOOD);
        assertEquals(4, card.getRepetitions());
        assertEquals(15, card.getInterval());
        assertEquals(2.5, card.getEasinessFactor(), DELTA);
        assertEquals(NOW.plusDays(15), card.getNextReviewDate());
    }

    @Test
    void easyGivesFourDaysInitiallyAndIncreasesEasiness() {
        Flashcard card = freshCard();

        service.calculateNextReview(card, AnswerQuality.EASY);

        assertEquals(2, card.getRepetitions());
        assertEquals(4, card.getInterval());
        assertEquals(2.65, card.getEasinessFactor(), DELTA);
        assertEquals(NOW.plusDays(4), card.getNextReviewDate());
    }

    @Test
    void easinessNeverDropsBelowFloor() {
        Flashcard card = freshCard();
        for (int i = 0; i < 10; i++) {
            service.calculateNextReview(card, AnswerQuality.AGAIN);
        }
        assertEquals(SpacedRepetitionService.MIN_EASINESS_FACTOR, card.getEasinessFactor(), DELTA);
    }

    @Test
    void previewIntervalDoesNotMutateCard() {
        Flashcard card = freshCard();

        assertEquals("5 min", service.previewInterval(card, AnswerQuality.AGAIN));
        assertEquals("10 min", service.previewInterval(card, AnswerQuality.HARD));
        assertEquals("10 min", service.previewInterval(card, AnswerQuality.GOOD));
        assertEquals("4 dni", service.previewInterval(card, AnswerQuality.EASY));
        assertEquals(0, card.getRepetitions());
        assertEquals(0, card.getInterval());

        // Po pierwszym „Trudno” (10 min) podgląd kolejnych kroków: Trudno -> 15 min, Dobrze -> 1 dzień
        service.calculateNextReview(card, AnswerQuality.HARD);
        assertEquals("15 min", service.previewInterval(card, AnswerQuality.HARD));
        assertEquals("1 dzień", service.previewInterval(card, AnswerQuality.GOOD));

        // Po drugim „Trudno” (15 min) podgląd Trudno -> 20 min
        service.calculateNextReview(card, AnswerQuality.HARD);
        assertEquals("20 min", service.previewInterval(card, AnswerQuality.HARD));

        // Po trzecim „Trudno” (20 min) podgląd Trudno -> 1 dzień
        service.calculateNextReview(card, AnswerQuality.HARD);
        assertEquals("1 dzień", service.previewInterval(card, AnswerQuality.HARD));
    }
}