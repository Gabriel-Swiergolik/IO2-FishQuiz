package pl.pcz.io2.fishquizfrontend.dao.impl;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.misc.TransactionManager;
import com.j256.ormlite.stmt.DeleteBuilder;
import com.j256.ormlite.support.ConnectionSource;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.dao.FlashcardSetDAO;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSetItem;
import pl.pcz.io2.fishquizdb.DatabaseManager;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * {@link FlashcardSetDAO} na ORMLite. Skład zestawu jest w tabeli {@link FlashcardSetItem}.
 */
public class FlashcardSetDAOImpl implements FlashcardSetDAO {
    private final ConnectionSource connectionSource;
    private final Dao<FlashcardSet, Integer> setDao;
    private final Dao<FlashcardSetItem, Integer> itemDao;
    private final Dao<Flashcard, Integer> flashcardDao;

    /**
     * Tworzy DAO ORMLite na połączeniu z {@link DatabaseManager#getConnectionSource()}.
     * @throws DataAccessException gdy nie udało się przygotować DAO
     */
    public FlashcardSetDAOImpl() {
        connectionSource = DatabaseManager.getConnectionSource();
        try {
            setDao = DaoManager.createDao(connectionSource, FlashcardSet.class);
            itemDao = DaoManager.createDao(connectionSource, FlashcardSetItem.class);
            flashcardDao = DaoManager.createDao(connectionSource, Flashcard.class);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się przygotować dostępu do flashcardSetów", e);
        }
    }

    /**
     * Zapisuje nowy zestaw; ORMLite ustawia wygenerowane id w obiekcie.
     * @param entity zestaw do zapisania
     * @throws DataAccessException gdy zapis się nie uda
     */
    @Override
    public void create(FlashcardSet entity) {
        try {
            setDao.create(entity);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zapisać quizu", e);
        }
    }

    /**
     * Odczytuje zestaw o podanym id.
     * @param id identyfikator
     * @return zestaw albo pusty {@code Optional}, gdy nie istnieje
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public Optional<FlashcardSet> read(Integer id) {
        try {
            return Optional.ofNullable(setDao.queryForId(id));
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się odczytać quizu o id " + id, e);
        }
    }

    /**
     * Zapisuje zmiany zestawu (wg id).
     * @param entity zestaw ze zmianami
     * @throws DataAccessException gdy zapis się nie uda
     */
    @Override
    public void update(FlashcardSet entity) {
        try {
            setDao.update(entity);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zaktualizować quizu o id " + entity.getId(), e);
        }
    }

    /**
     * Usuwa zestaw i jego przypisania w jednej transakcji; same fiszki zostają.
     * @param id identyfikator zestawu
     * @throws DataAccessException gdy usunięcie się nie uda (nic nie zostaje usunięte)
     */
    @Override
    public void delete(Integer id) {
        try {
            // Najpierw powiązania z fiszkami, potem sam zestaw; fiszki zostają
            TransactionManager.callInTransaction(connectionSource, () -> {
                DeleteBuilder<FlashcardSetItem, Integer> links = itemDao.deleteBuilder();
                links.where().eq(FlashcardSetItem.SET_ID_FIELD, id);
                links.delete();
                setDao.deleteById(id);
                return null;
            });
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się usunąć quizu o id " + id, e);
        }
    }

    /**
     * @return wszystkie zestawy
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public List<FlashcardSet> findAll() {
        try {
            return setDao.queryForAll();
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się wczytać flashcardSetów", e);
        }
    }

    @Override
    public List<Flashcard> getFlashcardsForSet(int setId) {
        try {
            // Kolumny powiązań to zwykłe inty (nie pola foreign), więc zamiast joina są dwa zapytania
            List<FlashcardSetItem> links = itemDao.queryBuilder()
                    .orderBy(FlashcardSetItem.ORDER_INDEX_FIELD, true)
                    .orderBy(FlashcardSetItem.ID_FIELD, true)
                    .where().eq(FlashcardSetItem.SET_ID_FIELD, setId)
                    .query();
            if (links.isEmpty()) {
                return new ArrayList<>();
            }
            List<Integer> ids = links.stream().map(FlashcardSetItem::getFlashcardId).toList();
            Map<Integer, Flashcard> byId = flashcardDao.queryBuilder()
                    .where().in(Flashcard.ID_FIELD, ids)
                    .query().stream()
                    .collect(Collectors.toMap(Flashcard::getId, Function.identity()));
            // Kolejność z tabeli powiązań; powiązania do nieistniejących fiszek pomijamy
            List<Flashcard> result = new ArrayList<>();
            for (Integer id : ids) {
                Flashcard card = byId.get(id);
                if (card != null) {
                    result.add(card);
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się wczytać fiszek quizu o id " + setId, e);
        }
    }

    @Override
    public boolean addFlashcardToSet(int setId, int flashcardId) {
        try {
            return TransactionManager.callInTransaction(connectionSource, () -> {
                long existing = itemDao.queryBuilder()
                        .where().eq(FlashcardSetItem.SET_ID_FIELD, setId)
                        .and().eq(FlashcardSetItem.FLASHCARD_ID_FIELD, flashcardId)
                        .countOf();
                if (existing > 0) {
                    return false;
                }
                FlashcardSetItem last = itemDao.queryBuilder()
                        .orderBy(FlashcardSetItem.ORDER_INDEX_FIELD, false)
                        .limit(1L)
                        .where().eq(FlashcardSetItem.SET_ID_FIELD, setId)
                        .queryForFirst();
                int nextIndex = last == null ? 0 : last.getOrderIndex() + 1;
                itemDao.create(new FlashcardSetItem(setId, flashcardId, nextIndex));
                return true;
            });
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się dodać fiszki " + flashcardId + " do quizu " + setId, e);
        }
    }

    @Override
    public void removeFlashcardFromSet(int setId, int flashcardId) {
        try {
            DeleteBuilder<FlashcardSetItem, Integer> links = itemDao.deleteBuilder();
            links.where().eq(FlashcardSetItem.SET_ID_FIELD, setId)
                    .and().eq(FlashcardSetItem.FLASHCARD_ID_FIELD, flashcardId);
            links.delete();
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się usunąć fiszki " + flashcardId + " z quizu " + setId, e);
        }
    }
}
