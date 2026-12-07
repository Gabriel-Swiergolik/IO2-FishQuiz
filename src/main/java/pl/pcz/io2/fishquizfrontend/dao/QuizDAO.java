package pl.pcz.io2.fishquizfrontend.dao;

import pl.pcz.io2.fishquizfrontend.model.Quiz;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Dostęp do quizów i ich pytań. Usunięcie quizu usuwa też jego pytania (pliki obrazów usuwa serwis).
 */
public interface QuizDAO extends GenericDAO<Quiz, Integer> {
    /**
     * Pytania quizu w kolejności dodania.
     * @param quizId id quizu
     * @return pytania; pusta lista, gdy quiz jest pusty lub nie istnieje
     * @throws DataAccessException gdy odczyt się nie uda
     */
    List<QuizQuestion> getQuestions(int quizId);

    /**
     * Pytania quizu, których termin powtórki nie jest późniejszy niż {@code now}, od najbardziej zaległych.
     * @param quizId id quizu
     * @param now chwila odniesienia
     * @return pytania do powtórki
     * @throws DataAccessException gdy odczyt się nie uda
     */
    List<QuizQuestion> getDueQuestions(int quizId, LocalDateTime now);

    /**
     * Odczytuje pytanie.
     * @param id identyfikator pytania
     * @return pytanie albo pusty {@code Optional}
     * @throws DataAccessException gdy odczyt się nie uda
     */
    Optional<QuizQuestion> readQuestion(int id);

    /**
     * Zapisuje nowe pytanie; wygenerowane id jest ustawiane w obiekcie.
     * @param question pytanie do zapisania
     * @throws DataAccessException gdy zapis się nie uda
     */
    void createQuestion(QuizQuestion question);

    /**
     * Zapisuje wiele pytań w jednej transakcji (wszystkie albo żadne).
     * @param questions nowe pytania
     * @throws DataAccessException gdy zapis się nie uda
     */
    void createQuestions(List<QuizQuestion> questions);

    /**
     * Zapisuje zmiany pytania (wg id).
     * @param question pytanie ze zmianami
     * @throws DataAccessException gdy zapis się nie uda
     */
    void updateQuestion(QuizQuestion question);

    /**
     * Usuwa pytanie.
     * @param id identyfikator pytania
     * @throws DataAccessException gdy usunięcie się nie uda
     */
    void deleteQuestion(int id);
}
