package pl.pcz.io2.fishquizfrontend.dao.impl;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.misc.TransactionManager;
import com.j256.ormlite.stmt.DeleteBuilder;
import com.j256.ormlite.support.ConnectionSource;
import pl.pcz.io2.fishquizdb.DatabaseManager;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.dao.FlashcardDAO;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.QuizFlashcard;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * {@link FlashcardDAO} na ORMLite. Usuwanie fiszki i zapis wielu fiszek odbywają się w transakcji.
 */
public class FlashcardDAOImpl implements FlashcardDAO {
    private final ConnectionSource connectionSource;
    private final Dao<Flashcard, Integer> flashcardDao;
    private final Dao<QuizFlashcard, Integer> quizFlashcardDao;

    /**
     * Tworzy DAO ORMLite na połączeniu z {@link DatabaseManager#getConnectionSource()}.
     *
     * @throws DataAccessException gdy nie udało się przygotować DAO
     */
    public FlashcardDAOImpl() {
        connectionSource = DatabaseManager.getConnectionSource();
        try {
            flashcardDao = DaoManager.createDao(connectionSource, Flashcard.class);
            quizFlashcardDao = DaoManager.createDao(connectionSource, QuizFlashcard.class);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się przygotować dostępu do fiszek", e);
        }
    }

    /**
     * Zapisuje nową fiszkę; ORMLite ustawia wygenerowane id w obiekcie.
     *
     * @param entity fiszka do zapisania
     * @throws DataAccessException gdy zapis się nie uda
     */
    @Override
    public void create(Flashcard entity) {
        try {
            flashcardDao.create(entity);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zapisać fiszki", e);
        }
    }

    /**
     * Zapisuje wiele fiszek w jednej transakcji.
     *
     * @param flashcards lista nowych fiszek do zapisania
     * @throws DataAccessException gdy zapis się nie uda
     */
    @Override
    public void createAll(List<Flashcard> flashcards) {
        try {
            TransactionManager.callInTransaction(connectionSource, () -> {
                for (Flashcard flashcard : flashcards) {
                    flashcardDao.create(flashcard);
                }
                return null;
            });
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zapisać " + flashcards.size() + " fiszek", e);
        }
    }

    /**
     * Odczytuje fiszkę o podanym id.
     *
     * @param id identyfikator fiszki
     * @return fiszka albo pusty {@code Optional}, gdy nie istnieje
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public Optional<Flashcard> read(Integer id) {
        try {
            return Optional.ofNullable(flashcardDao.queryForId(id));
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się odczytać fiszki o id " + id, e);
        }
    }

    /**
     * Zapisuje zmiany fiszki (wg id).
     *
     * @param entity fiszka ze zmianami
     * @throws DataAccessException gdy zapis się nie uda
     */
    @Override
    public void update(Flashcard entity) {
        try {
            flashcardDao.update(entity);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zaktualizować fiszki o id " + entity.getId(), e);
        }
    }

    /**
     * Usuwa fiszkę i jej przypisania do zestawów w jednej transakcji.
     *
     * @param id identyfikator fiszki
     * @throws DataAccessException gdy usunięcie się nie uda (nic nie zostaje usunięte)
     */
    @Override
    public void delete(Integer id) {
        try {
            TransactionManager.callInTransaction(connectionSource, () -> {
                DeleteBuilder<QuizFlashcard, Integer> links = quizFlashcardDao.deleteBuilder();
                links.where().eq(QuizFlashcard.FLASHCARD_ID_FIELD, id);
                links.delete();
                flashcardDao.deleteById(id);
                return null;
            });
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się usunąć fiszki o id " + id, e);
        }
    }

    /**
     * Zwraca wszystkie zapisane fiszki.
     *
     * @return lista wszystkich fiszek
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public List<Flashcard> findAll() {
        try {
            return flashcardDao.queryForAll();
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się wczytać fiszek", e);
        }
    }

    /**
     * Zwraca fiszki, których termin powtórki nie jest późniejszy niż {@code now}.
     *
     * @param now chwila odniesienia dla zaległych powtórek
     * @return lista fiszek posortowana po terminie powtórki oraz po id
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public List<Flashcard> getDueFlashcards(LocalDateTime now) {
        try {
            // Daty i godziny są zapisane jako tekst ISO, więc porównanie "<=" odpowiada porównaniu chronologicznemu
            return flashcardDao.queryBuilder()
                    .orderBy(Flashcard.NEXT_REVIEW_DATE_FIELD, true)
                    .orderBy(Flashcard.ID_FIELD, true)
                    .where().le(Flashcard.NEXT_REVIEW_DATE_FIELD, now)
                    .query();
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się wczytać fiszek do powtórki", e);
        }
    }
}