package pl.pcz.io2.fishquizfrontend.dao.impl;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizdb.DatabaseManager;
import pl.pcz.io2.fishquizdb.DbTestSupport;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSetItem;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlashcardDAOImplTest extends DbTestSupport {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 10, 12, 0);

    private FlashcardDAOImpl dao;

    @BeforeEach
    void createDao() {
        dao = new FlashcardDAOImpl();
    }

    private Flashcard card(String front, LocalDateTime nextReview) {
        Flashcard card = new Flashcard(0, front, front + "-tył", null);
        card.setNextReviewDate(nextReview);
        dao.create(card);
        return card;
    }

    @Test
    void createSetsGeneratedId() {
        Flashcard first = card("kot", NOW);
        Flashcard second = card("pies", NOW);

        assertTrue(first.getId() > 0);
        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void readReturnsSavedCard() {
        Flashcard saved = card("kot", NOW);

        Optional<Flashcard> read = dao.read(saved.getId());

        assertTrue(read.isPresent());
        assertEquals("kot", read.get().getFrontText());
        assertEquals("kot-tył", read.get().getBackText());
        assertEquals(NOW, read.get().getNextReviewDate());
    }

    @Test
    void readMissingIdReturnsEmpty() {
        assertTrue(dao.read(12345).isEmpty());
    }

    @Test
    void updatePersistsChanges() {
        Flashcard saved = card("kot", NOW);
        saved.setBackText("cat");
        saved.setInterval(6);
        saved.setNextReviewDate(NOW.plusDays(6));

        dao.update(saved);

        Flashcard read = dao.read(saved.getId()).orElseThrow();
        assertEquals("cat", read.getBackText());
        assertEquals(6, read.getInterval());
        assertEquals(NOW.plusDays(6), read.getNextReviewDate());
    }

    @Test
    void findAllReturnsEveryCard() {
        assertTrue(dao.findAll().isEmpty());
        card("kot", NOW);
        card("pies", NOW.plusDays(3));

        assertEquals(2, dao.findAll().size());
    }

    @Test
    void deleteRemovesCardAndItsQuizLinks() throws SQLException {
        Flashcard deleted = card("kot", NOW);
        Flashcard kept = card("pies", NOW);
        Dao<FlashcardSetItem, Integer> links = DaoManager.createDao(DatabaseManager.getConnectionSource(), FlashcardSetItem.class);
        links.create(new FlashcardSetItem(1, deleted.getId(), 0));
        links.create(new FlashcardSetItem(2, deleted.getId(), 0));
        links.create(new FlashcardSetItem(1, kept.getId(), 1));

        dao.delete(deleted.getId());

        assertTrue(dao.read(deleted.getId()).isEmpty());
        assertTrue(dao.read(kept.getId()).isPresent());
        List<FlashcardSetItem> remaining = links.queryForAll();
        assertEquals(1, remaining.size());
        assertEquals(kept.getId(), remaining.get(0).getFlashcardId());
    }

    @Test
    void dueFlashcardsIncludeNowAndPastInChronologicalOrder() {
        Flashcard inTenMinutes = card("za 10 min", NOW.plusMinutes(10));
        Flashcard nowCard = card("teraz", NOW);
        Flashcard lastWeek = card("tydzień temu", NOW.minusDays(7));
        Flashcard tenMinutesAgo = card("10 min temu", NOW.minusMinutes(10));

        List<Flashcard> due = dao.getDueFlashcards(NOW);

        assertEquals(List.of(lastWeek.getId(), tenMinutesAgo.getId(), nowCard.getId()),
                due.stream().map(Flashcard::getId).toList());
        assertTrue(due.stream().noneMatch(c -> c.getId() == inTenMinutes.getId()));
    }

    @Test
    void dueFlashcardsSkipCardsWithoutDate() {
        card("bez daty", null);
        Flashcard dated = card("teraz", NOW);

        assertEquals(List.of(dated.getId()), dao.getDueFlashcards(NOW).stream().map(Flashcard::getId).toList());
    }

    @Test
    void createAllSavesEveryCardWithIds() {
        List<Flashcard> cards = List.of(
                new Flashcard(0, "kot", "cat", null),
                new Flashcard(0, "pies", "dog", "pies.png"));

        dao.createAll(cards);

        assertEquals(2, dao.findAll().size());
        assertTrue(cards.stream().allMatch(c -> c.getId() > 0));
    }

    @Test
    void createAllIsAllOrNothing() {
        List<Flashcard> cards = List.of(
                new Flashcard(0, "kot", "cat", null),
                new Flashcard(0, null, "dog", null));

        assertThrows(DataAccessException.class, () -> dao.createAll(cards));
        assertTrue(dao.findAll().isEmpty());
    }

    @Test
    void sqlErrorIsWrappedInDataAccessException() {
        Flashcard invalid = new Flashcard(0, null, "tył", null);

        DataAccessException e = assertThrows(DataAccessException.class, () -> dao.create(invalid));
        assertTrue(e.getCause() instanceof SQLException);
    }
}