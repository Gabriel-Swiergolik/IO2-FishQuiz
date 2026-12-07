package pl.pcz.io2.fishquizfrontend.dao.impl;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.misc.TransactionManager;
import com.j256.ormlite.stmt.DeleteBuilder;
import com.j256.ormlite.support.ConnectionSource;
import pl.pcz.io2.fishquizdb.DatabaseManager;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.dao.QuizDAO;
import pl.pcz.io2.fishquizfrontend.model.Quiz;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;
import pl.pcz.io2.fishquizfrontend.model.Reviewable;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * {@link QuizDAO} na ORMLite. Usunięcie quizu i zapis wielu pytań odbywają się w transakcji.
 */
public class QuizDAOImpl implements QuizDAO {
    private final ConnectionSource connectionSource;
    private final Dao<Quiz, Integer> quizDao;
    private final Dao<QuizQuestion, Integer> questionDao;

    /**
     * Tworzy DAO ORMLite na połączeniu z {@link DatabaseManager#getConnectionSource()}.
     * @throws DataAccessException gdy nie udało się przygotować DAO
     */
    public QuizDAOImpl() {
        connectionSource = DatabaseManager.getConnectionSource();
        try {
            quizDao = DaoManager.createDao(connectionSource, Quiz.class);
            questionDao = DaoManager.createDao(connectionSource, QuizQuestion.class);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się przygotować dostępu do quizów", e);
        }
    }

    /**
     * Zapisuje nowy quiz; ORMLite ustawia wygenerowane id w obiekcie.
     * @param entity quiz do zapisania
     * @throws DataAccessException gdy zapis się nie uda
     */
    @Override
    public void create(Quiz entity) {
        try {
            quizDao.create(entity);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zapisać quizu", e);
        }
    }

    /**
     * Odczytuje quiz o podanym id.
     * @param id identyfikator
     * @return quiz albo pusty {@code Optional}, gdy nie istnieje
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public Optional<Quiz> read(Integer id) {
        try {
            return Optional.ofNullable(quizDao.queryForId(id));
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się odczytać quizu o id " + id, e);
        }
    }

    /**
     * Zapisuje zmiany quizu (wg id).
     * @param entity quiz ze zmianami
     * @throws DataAccessException gdy zapis się nie uda
     */
    @Override
    public void update(Quiz entity) {
        try {
            quizDao.update(entity);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zaktualizować quizu o id " + entity.getId(), e);
        }
    }

    /**
     * Usuwa quiz razem z jego pytaniami w jednej transakcji.
     * @param id identyfikator quizu
     * @throws DataAccessException gdy usunięcie się nie uda (nic nie zostaje usunięte)
     */
    @Override
    public void delete(Integer id) {
        try {
            TransactionManager.callInTransaction(connectionSource, () -> {
                DeleteBuilder<QuizQuestion, Integer> questions = questionDao.deleteBuilder();
                questions.where().eq(QuizQuestion.QUIZ_ID_FIELD, id);
                questions.delete();
                quizDao.deleteById(id);
                return null;
            });
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się usunąć quizu o id " + id, e);
        }
    }

    /**
     * @return wszystkie quizy
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public List<Quiz> findAll() {
        try {
            return quizDao.queryForAll();
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się wczytać quizów", e);
        }
    }

    /**
     * Pytania quizu w kolejności dodania (wg id).
     * @param quizId id quizu
     * @return pytania quizu
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public List<QuizQuestion> getQuestions(int quizId) {
        try {
            return questionDao.queryBuilder()
                    .orderBy(QuizQuestion.ID_FIELD, true)
                    .where().eq(QuizQuestion.QUIZ_ID_FIELD, quizId)
                    .query();
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się wczytać pytań quizu o id " + quizId, e);
        }
    }

    /**
     * Pytania quizu do powtórki, od najbardziej zaległych.
     * @param quizId id quizu
     * @param now chwila odniesienia
     * @return pytania do powtórki
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public List<QuizQuestion> getDueQuestions(int quizId, LocalDateTime now) {
        try {
            // Daty są zapisane jako tekst ISO, więc porównanie "<=" odpowiada porównaniu chronologicznemu
            return questionDao.queryBuilder()
                    .orderBy(Reviewable.NEXT_REVIEW_DATE_FIELD, true)
                    .orderBy(QuizQuestion.ID_FIELD, true)
                    .where().eq(QuizQuestion.QUIZ_ID_FIELD, quizId)
                    .and().le(Reviewable.NEXT_REVIEW_DATE_FIELD, now)
                    .query();
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się wczytać pytań do powtórki z quizu o id " + quizId, e);
        }
    }

    /**
     * Odczytuje pytanie o podanym id.
     * @param id identyfikator pytania
     * @return pytanie albo pusty {@code Optional}
     * @throws DataAccessException gdy odczyt się nie uda
     */
    @Override
    public Optional<QuizQuestion> readQuestion(int id) {
        try {
            return Optional.ofNullable(questionDao.queryForId(id));
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się odczytać pytania o id " + id, e);
        }
    }

    /**
     * Zapisuje nowe pytanie; ORMLite ustawia wygenerowane id.
     * @param question pytanie do zapisania
     * @throws DataAccessException gdy zapis się nie uda
     */
    @Override
    public void createQuestion(QuizQuestion question) {
        try {
            questionDao.create(question);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zapisać pytania", e);
        }
    }

    /**
     * Zapisuje wiele pytań w jednej transakcji.
     * @param questions nowe pytania
     * @throws DataAccessException gdy zapis się nie uda (nic nie zostaje zapisane)
     */
    @Override
    public void createQuestions(List<QuizQuestion> questions) {
        try {
            TransactionManager.callInTransaction(connectionSource, () -> {
                for (QuizQuestion question : questions) {
                    questionDao.create(question);
                }
                return null;
            });
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zapisać " + questions.size() + " pytań", e);
        }
    }

    /**
     * Zapisuje zmiany pytania (wg id).
     * @param question pytanie ze zmianami
     * @throws DataAccessException gdy zapis się nie uda
     */
    @Override
    public void updateQuestion(QuizQuestion question) {
        try {
            questionDao.update(question);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się zaktualizować pytania o id " + question.getId(), e);
        }
    }

    /**
     * Usuwa pytanie.
     * @param id identyfikator pytania
     * @throws DataAccessException gdy usunięcie się nie uda
     */
    @Override
    public void deleteQuestion(int id) {
        try {
            questionDao.deleteById(id);
        } catch (SQLException e) {
            throw new DataAccessException("Nie udało się usunąć pytania o id " + id, e);
        }
    }
}
