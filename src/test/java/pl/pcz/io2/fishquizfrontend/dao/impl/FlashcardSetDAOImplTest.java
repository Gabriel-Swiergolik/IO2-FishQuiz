package pl.pcz.io2.fishquizfrontend.dao.impl;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizdb.DatabaseManager;
import pl.pcz.io2.fishquizdb.DbTestSupport;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSetItem;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlashcardSetDAOImplTest extends DbTestSupport {
    private FlashcardSetDAOImpl dao;
    private FlashcardDAOImpl flashcardDao;

    @BeforeEach
    void createDaos() {
        dao = new FlashcardSetDAOImpl();
        flashcardDao = new FlashcardDAOImpl();
    }

    private FlashcardSet flashcardSet(String title) {
        FlashcardSet flashcardSet = new FlashcardSet(0, title);
        dao.create(flashcardSet);
        return flashcardSet;
    }

    private Flashcard card(String front) {
        Flashcard card = new Flashcard(0, front, front + "-tył", null);
        flashcardDao.create(card);
        return card;
    }

    private List<Integer> cardIds(int setId) {
        return dao.getFlashcardsForSet(setId).stream().map(Flashcard::getId).toList();
    }

    private List<FlashcardSetItem> allLinks() throws SQLException {
        Dao<FlashcardSetItem, Integer> links = DaoManager.createDao(DatabaseManager.getConnectionSource(), FlashcardSetItem.class);
        return links.queryForAll();
    }

    @Test
    void createSetsGeneratedId() {
        FlashcardSet first = flashcardSet("Zwierzęta");
        FlashcardSet second = flashcardSet("Kolory");

        assertTrue(first.getId() > 0);
        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void readReturnsSavedQuiz() {
        FlashcardSet saved = flashcardSet("Zwierzęta");

        Optional<FlashcardSet> read = dao.read(saved.getId());

        assertTrue(read.isPresent());
        assertEquals("Zwierzęta", read.get().getTitle());
    }

    @Test
    void readMissingIdReturnsEmpty() {
        assertTrue(dao.read(12345).isEmpty());
    }

    @Test
    void updatePersistsChanges() {
        FlashcardSet saved = flashcardSet("Zwierzęta");
        saved.setTitle("Zwierzęta domowe");

        dao.update(saved);

        assertEquals("Zwierzęta domowe", dao.read(saved.getId()).orElseThrow().getTitle());
    }

    @Test
    void findAllReturnsEveryQuiz() {
        assertTrue(dao.findAll().isEmpty());
        flashcardSet("Zwierzęta");
        flashcardSet("Kolory");

        assertEquals(2, dao.findAll().size());
    }

    @Test
    void quizWithoutCardsHasEmptyList() {
        FlashcardSet flashcardSet = flashcardSet("Pusty");

        assertTrue(dao.getFlashcardsForSet(flashcardSet.getId()).isEmpty());
    }

    @Test
    void flashcardsComeBackInInsertionOrder() {
        FlashcardSet flashcardSet = flashcardSet("Zwierzęta");
        Flashcard kot = card("kot");
        Flashcard pies = card("pies");
        Flashcard mysz = card("mysz");

        // Kolejność dodawania inna niż kolejność id
        assertTrue(dao.addFlashcardToSet(flashcardSet.getId(), mysz.getId()));
        assertTrue(dao.addFlashcardToSet(flashcardSet.getId(), kot.getId()));
        assertTrue(dao.addFlashcardToSet(flashcardSet.getId(), pies.getId()));

        assertEquals(List.of(mysz.getId(), kot.getId(), pies.getId()), cardIds(flashcardSet.getId()));
    }

    @Test
    void removedCardDisappearsAndReAddGoesToTheEnd() {
        FlashcardSet flashcardSet = flashcardSet("Zwierzęta");
        Flashcard kot = card("kot");
        Flashcard pies = card("pies");
        Flashcard mysz = card("mysz");
        dao.addFlashcardToSet(flashcardSet.getId(), kot.getId());
        dao.addFlashcardToSet(flashcardSet.getId(), pies.getId());
        dao.addFlashcardToSet(flashcardSet.getId(), mysz.getId());

        dao.removeFlashcardFromSet(flashcardSet.getId(), kot.getId());
        assertEquals(List.of(pies.getId(), mysz.getId()), cardIds(flashcardSet.getId()));

        dao.addFlashcardToSet(flashcardSet.getId(), kot.getId());
        assertEquals(List.of(pies.getId(), mysz.getId(), kot.getId()), cardIds(flashcardSet.getId()));
        // Sama fiszka nie jest usuwana
        assertTrue(flashcardDao.read(kot.getId()).isPresent());
    }

    @Test
    void addingSameCardTwiceIsIgnored() throws SQLException {
        FlashcardSet flashcardSet = flashcardSet("Zwierzęta");
        Flashcard kot = card("kot");

        assertTrue(dao.addFlashcardToSet(flashcardSet.getId(), kot.getId()));
        assertFalse(dao.addFlashcardToSet(flashcardSet.getId(), kot.getId()));

        assertEquals(List.of(kot.getId()), cardIds(flashcardSet.getId()));
        assertEquals(1, allLinks().size());
    }

    @Test
    void sameCardCanBeInSeveralQuizzes() {
        FlashcardSet zwierzeta = flashcardSet("Zwierzęta");
        FlashcardSet powtorka = flashcardSet("Powtórka");
        Flashcard kot = card("kot");

        assertTrue(dao.addFlashcardToSet(zwierzeta.getId(), kot.getId()));
        assertTrue(dao.addFlashcardToSet(powtorka.getId(), kot.getId()));

        assertEquals(List.of(kot.getId()), cardIds(zwierzeta.getId()));
        assertEquals(List.of(kot.getId()), cardIds(powtorka.getId()));
    }

    @Test
    void deleteRemovesQuizAndItsLinksButKeepsCards() throws SQLException {
        FlashcardSet deleted = flashcardSet("Zwierzęta");
        FlashcardSet kept = flashcardSet("Kolory");
        Flashcard kot = card("kot");
        Flashcard czerwony = card("czerwony");
        dao.addFlashcardToSet(deleted.getId(), kot.getId());
        dao.addFlashcardToSet(deleted.getId(), czerwony.getId());
        dao.addFlashcardToSet(kept.getId(), czerwony.getId());

        dao.delete(deleted.getId());

        assertTrue(dao.read(deleted.getId()).isEmpty());
        assertTrue(dao.read(kept.getId()).isPresent());
        assertEquals(2, flashcardDao.findAll().size());
        List<FlashcardSetItem> remaining = allLinks();
        assertEquals(1, remaining.size());
        assertEquals(kept.getId(), remaining.get(0).getSetId());
    }

    @Test
    void linkToDeletedCardIsSkipped() {
        FlashcardSet flashcardSet = flashcardSet("Zwierzęta");
        Flashcard kot = card("kot");
        Flashcard pies = card("pies");
        dao.addFlashcardToSet(flashcardSet.getId(), kot.getId());
        dao.addFlashcardToSet(flashcardSet.getId(), pies.getId());

        flashcardDao.delete(kot.getId());

        assertEquals(List.of(pies.getId()), cardIds(flashcardSet.getId()));
    }

    @Test
    void sqlErrorIsWrappedInDataAccessException() {
        // title ma NOT NULL, więc baza odrzuca zapis
        FlashcardSet invalid = new FlashcardSet(0, null);

        DataAccessException e = assertThrows(DataAccessException.class, () -> dao.create(invalid));
        assertTrue(e.getCause() instanceof SQLException);
    }
}
