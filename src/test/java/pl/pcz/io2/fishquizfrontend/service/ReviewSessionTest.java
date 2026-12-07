package pl.pcz.io2.fishquizfrontend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.dao.InMemoryFlashcardDAO;
import pl.pcz.io2.fishquizfrontend.dao.InMemoryFlashcardSetDAO;
import pl.pcz.io2.fishquizfrontend.model.AnswerQuality;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testy jednostkowe przebiegu sesji powtórki {@link ReviewSession}.
 */
class ReviewSessionTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 10, 10, 0);
    private static final Clock CLOCK = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private InMemoryFlashcardDAO dao;
    private InMemoryFlashcardSetDAO setDao;
    private ReviewSession session;

    @BeforeEach
    void setUp() {
        dao = new InMemoryFlashcardDAO();
        setDao = new InMemoryFlashcardSetDAO(dao);
        session = new ReviewSession(dao, setDao, new SpacedRepetitionService(CLOCK), new ActionLogger(), CLOCK);
    }

    private Flashcard card(String front, LocalDateTime nextReview) {
        Flashcard card = new Flashcard(0, front, front + "-tył", null);
        card.setNextReviewDate(nextReview);
        dao.create(card);
        return card;
    }

    private int set(String title, Flashcard... cards) {
        FlashcardSet flashcardSet = new FlashcardSet(0, title);
        setDao.create(flashcardSet);
        for (Flashcard card : cards) {
            setDao.addFlashcardToSet(flashcardSet.getId(), card.getId());
        }
        return flashcardSet.getId();
    }

    @Test
    void emptyQueueWhenNothingIsDue() {
        card("jutro", NOW.plusDays(1));

        assertEquals(0, session.start());
        assertTrue(session.isFinished());
        assertThrows(IllegalStateException.class, () -> session.current());
    }

    @Test
    void dueCardsComeInDateOrderAndGraduateAfterTwoGoods() {
        Flashcard today = card("dziś", NOW);
        card("jutro", NOW.plusDays(1));
        Flashcard old = card("dawno", NOW.minusDays(5));

        assertEquals(2, session.start());
        assertEquals(old.getId(), session.current().getId());
        assertEquals(1, session.position());

        // Pierwsze „Dobrze” ustawia 10 min i cofa fiszkę na koniec kolejki sesji
        session.grade(AnswerQuality.GOOD);
        assertEquals(today.getId(), session.current().getId());
        assertEquals(2, session.position());

        session.grade(AnswerQuality.GOOD);
        assertFalse(session.isFinished());
        assertEquals(old.getId(), session.current().getId());

        // Drugie „Dobrze” zatwierdza fiszki na 1 dzień
        session.grade(AnswerQuality.GOOD);
        assertEquals(today.getId(), session.current().getId());
        session.grade(AnswerQuality.GOOD);
        assertTrue(session.isFinished());
        assertEquals(NOW.plusDays(1), dao.read(old.getId()).orElseThrow().getNextReviewDate());
        assertEquals(NOW.plusDays(1), dao.read(today.getId()).orElseThrow().getNextReviewDate());
    }

    @Test
    void gradingEasySavesAnkiStateAndAdvances() {
        Flashcard card = card("kot", NOW);
        session.start();

        session.grade(AnswerQuality.EASY);

        Flashcard stored = dao.read(card.getId()).orElseThrow();
        assertEquals(2, stored.getRepetitions());
        assertEquals(4, stored.getInterval());
        assertEquals(2.65, stored.getEasinessFactor(), 1e-9);
        assertEquals(NOW.plusDays(4), stored.getNextReviewDate());
        assertTrue(session.isFinished());
    }

    @Test
    void againSchedulesFiveMinutesAndRequeuesCardInCurrentSession() {
        Flashcard easyCard = card("kot", NOW.minusMinutes(5));
        Flashcard forgottenCard = card("pies", NOW);
        session.start();

        session.grade(AnswerQuality.EASY);
        session.grade(AnswerQuality.AGAIN);

        // Sesja NIE kończy się, ponieważ zapomniana fiszka wraca na koniec kolejki z czasem +5 min
        assertFalse(session.isFinished());
        assertEquals(forgottenCard.getId(), session.current().getId());

        Flashcard storedForgotten = dao.read(forgottenCard.getId()).orElseThrow();
        assertEquals(NOW.plusMinutes(5), storedForgotten.getNextReviewDate());
        assertEquals(0, storedForgotten.getRepetitions());

        // Pierwsze „Dobrze” nadaje 10 min, drugie „Dobrze” zatwierdza na 1 dzień i kończy sesję
        session.grade(AnswerQuality.GOOD);
        assertFalse(session.isFinished());
        assertEquals(NOW.plusMinutes(10), dao.read(forgottenCard.getId()).orElseThrow().getNextReviewDate());

        session.grade(AnswerQuality.GOOD);
        assertTrue(session.isFinished());
        assertEquals(NOW.plusDays(1), dao.read(forgottenCard.getId()).orElseThrow().getNextReviewDate());
        assertEquals(4, session.reviewedCount());
        assertEquals(75, session.percentCorrect());
    }

    @Test
    void statisticsCountGradesAndPercentCorrect() {
        card("a", NOW);
        card("b", NOW);
        card("c", NOW);
        session.start();

        session.grade(AnswerQuality.EASY);
        session.grade(AnswerQuality.GOOD);
        session.grade(AnswerQuality.HARD);

        assertEquals(3, session.reviewedCount());
        assertEquals(1, session.countFor(AnswerQuality.EASY));
        assertEquals(1, session.countFor(AnswerQuality.GOOD));
        assertEquals(1, session.countFor(AnswerQuality.HARD));
        assertEquals(0, session.countFor(AnswerQuality.AGAIN));
        assertEquals(100, session.percentCorrect());
    }

    @Test
    void percentCorrectIsZeroWithoutAnswers() {
        session.start();

        assertEquals(0, session.percentCorrect());
    }

    @Test
    void startResetsStatistics() {
        card("a", NOW);
        session.start();
        session.grade(AnswerQuality.EASY);

        session.start();

        assertEquals(0, session.reviewedCount());
    }

    @Test
    void cardDeletedDuringSessionIsSkipped() {
        Flashcard deleted = card("kot", NOW);
        card("pies", NOW);
        session.start();
        dao.delete(deleted.getId());

        session.grade(AnswerQuality.EASY);

        assertEquals(0, session.reviewedCount());
        assertEquals(0, dao.updateCount);
        assertFalse(session.isFinished());
        assertEquals("pies", session.current().getFrontText());
    }

    @Test
    void editMadeDuringSessionIsKept() {
        Flashcard card = card("kot", NOW);
        session.start();
        Flashcard edited = dao.read(card.getId()).orElseThrow();
        edited.setFrontText("kotek");
        dao.update(edited);

        session.grade(AnswerQuality.GOOD);

        Flashcard stored = dao.read(card.getId()).orElseThrow();
        assertEquals("kotek", stored.getFrontText());
        assertEquals(1, stored.getRepetitions());
        assertEquals(0, stored.getInterval());
        assertEquals(NOW.plusMinutes(10), stored.getNextReviewDate());
    }

    @Test
    void failedSaveKeepsCurrentCard() {
        Flashcard card = card("kot", NOW);
        session.start();
        dao.failWrites = true;

        assertThrows(DataAccessException.class, () -> session.grade(AnswerQuality.GOOD));

        assertEquals(card.getId(), session.current().getId());
        assertEquals(0, session.reviewedCount());
    }

    @Test
    void setModeKeepsSetOrder() {
        Flashcard later = card("później", NOW.minusDays(1));
        Flashcard earlier = card("wcześniej", NOW.minusDays(5));
        int setId = set("Zwierzęta", later, earlier);

        assertEquals(2, session.start(setId, true));
        assertEquals(later.getId(), session.current().getId());
        session.grade(AnswerQuality.GOOD);
        assertEquals(earlier.getId(), session.current().getId());
    }

    @Test
    void setModeDueOnlySkipsFutureCardsAndCardsOutsideTheSet() {
        Flashcard due = card("kot", NOW);
        Flashcard future = card("pies", NOW.plusDays(3));
        card("spoza zestawu", NOW);
        int setId = set("Zwierzęta", due, future);

        assertEquals(1, session.start(setId, true));
        assertEquals(due.getId(), session.current().getId());
    }

    @Test
    void setModeAllCardsIncludesFutureCards() {
        Flashcard due = card("kot", NOW);
        Flashcard future = card("pies", NOW.plusDays(3));
        int setId = set("Zwierzęta", future, due);

        assertEquals(2, session.start(setId, false));
        assertEquals(future.getId(), session.current().getId());
    }

    @Test
    void setModeWithEmptyOrUnknownSetHasNoCards() {
        card("kot", NOW);
        int empty = set("Pusty");

        assertEquals(0, session.start(empty, false));
        assertTrue(session.isFinished());
        assertEquals(0, session.start(999, true));
    }

    @Test
    void gradingInSetModeSavesAnkiState() {
        Flashcard future = card("pies", NOW.plusDays(3));
        int setId = set("Zwierzęta", future);
        session.start(setId, false);

        session.grade(AnswerQuality.EASY);

        Flashcard stored = dao.read(future.getId()).orElseThrow();
        assertEquals(2, stored.getRepetitions());
        assertEquals(4, stored.getInterval());
        assertEquals(NOW.plusDays(4), stored.getNextReviewDate());
        assertEquals(1, session.reviewedCount());
        assertTrue(session.isFinished());
    }
}