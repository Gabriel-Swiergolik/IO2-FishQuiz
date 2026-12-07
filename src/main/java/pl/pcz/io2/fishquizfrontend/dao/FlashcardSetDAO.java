package pl.pcz.io2.fishquizfrontend.dao;

import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;
import java.util.List;

/**
 * Dostęp do zestawów fiszek i ich składu. Usunięcie zestawu usuwa przypisania, ale nie same fiszki.
 */
public interface FlashcardSetDAO extends GenericDAO<FlashcardSet, Integer> {
    /**
     * Fiszki quizu w kolejności orderIndex.
     * @param setId id zestawu
     * @return fiszki zestawu; pusta lista, gdy zestaw jest pusty lub nie istnieje
     * @throws DataAccessException gdy odczyt się nie uda
     */
    List<Flashcard> getFlashcardsForSet(int setId);

    /**
     * Dopisuje fiszkę na koniec quizu.
     * @param setId id zestawu
     * @param flashcardId id fiszki
     * @return {@code false}, jeśli fiszka już jest w zestawie
     * @throws DataAccessException gdy zapis się nie uda
     */
    boolean addFlashcardToSet(int setId, int flashcardId);

    /**
     * Usuwa fiszkę z quizu (sama fiszka zostaje).
     * @param setId id zestawu
     * @param flashcardId id fiszki
     * @throws DataAccessException gdy usunięcie się nie uda
     */
    void removeFlashcardFromSet(int setId, int flashcardId);
}
