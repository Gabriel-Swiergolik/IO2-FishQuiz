package pl.pcz.io2.fishquizfrontend.dao;

import pl.pcz.io2.fishquizfrontend.model.Flashcard;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Dostęp do fiszek. Usunięcie fiszki usuwa też jej przypisania do zestawów.
 */
public interface FlashcardDAO extends GenericDAO<Flashcard, Integer> {

    /**
     * Zwraca fiszki kwalifikujące się do powtórki ({@code nextReviewDate <= now}),
     * posortowane od najstarszego terminu.
     *
     * @param now chwila odniesienia, dla której wyznaczane są zaległe powtórki
     * @return lista fiszek do powtórki posortowana rosnąco po terminie, a następnie po id
     * @throws DataAccessException gdy odczyt z bazy się nie uda
     */
    List<Flashcard> getDueFlashcards(LocalDateTime now);

    /**
     * Zapisuje wiele fiszek w jednej transakcji (import CSV): wszystkie albo żadna.
     *
     * @param flashcards nowe fiszki; po zapisie otrzymują wygenerowane id
     * @throws DataAccessException gdy zapis się nie uda (transakcja zostaje wycofana)
     */
    void createAll(List<Flashcard> flashcards);

    /**
     * Zwraca fiszki do powtórki na bieżącą chwilę według zegara systemowego.
     *
     * @return wynik {@link #getDueFlashcards(LocalDateTime)} dla {@code LocalDateTime.now()}
     * @throws DataAccessException gdy odczyt z bazy się nie uda
     */
    default List<Flashcard> getDueFlashcards() {
        return getDueFlashcards(LocalDateTime.now());
    }
}