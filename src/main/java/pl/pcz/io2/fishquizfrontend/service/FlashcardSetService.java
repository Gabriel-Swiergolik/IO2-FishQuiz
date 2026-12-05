package pl.pcz.io2.fishquizfrontend.service;

import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.dao.FlashcardSetDAO;
import pl.pcz.io2.fishquizfrontend.dto.FlashcardSetDTO;
import pl.pcz.io2.fishquizfrontend.mapper.FlashcardSetMapper;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;

import java.text.Collator;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Zestawy fiszek (FlashcardSet): tworzenie, zmiana nazwy, usuwanie i przypisywanie fiszek.
 * Bez JavaFX UI; metody blokują (baza), więc kontrolery wołają je przez FxTasks.
 */
public class FlashcardSetService {
    private static final Comparator<String> POLISH_ORDER = Collator.getInstance(Locale.of("pl", "PL"))::compare;

    private final FlashcardSetDAO setDAO;
    private final ActionLogger actionLogger;

    /**
     * Serwis na podanych zależnościach (w aplikacji tworzy go {@link pl.pcz.io2.fishquizfrontend.AppContext}).
     * @param setDAO dostęp do zestawów
     * @param actionLogger log akcji użytkownika
     */
    public FlashcardSetService(FlashcardSetDAO setDAO, ActionLogger actionLogger) {
        this.setDAO = setDAO;
        this.actionLogger = actionLogger;
    }

    /**
     * Zestawy alfabetycznie po nazwie (bez fiszek, te wczytuje flashcardIds).
     * @return zestawy posortowane wg polskiego alfabetu
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public List<FlashcardSetDTO> findAll() {
        return setDAO.findAll().stream()
                .map(FlashcardSetMapper::toDto)
                .sorted(Comparator.comparing(FlashcardSetDTO::getTitle, POLISH_ORDER))
                .toList();
    }

    /**
     * Tworzy nowy, pusty zestaw.
     * @param title nazwa (białe znaki na brzegach są obcinane)
     * @return zapisany zestaw z nadanym id
     * @throws IllegalArgumentException gdy nazwa jest pusta
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public FlashcardSetDTO create(String title) {
        FlashcardSet flashcardSet = new FlashcardSet(0, requireTitle(title));
        setDAO.create(flashcardSet);
        actionLogger.logAction("CREATE_SET", describe(flashcardSet));
        return FlashcardSetMapper.toDto(flashcardSet);
    }

    /**
     * Zmienia nazwę zestawu.
     * @param id identyfikator zestawu
     * @param title nowa nazwa (białe znaki na brzegach są obcinane)
     * @throws IllegalArgumentException gdy nazwa jest pusta
     * @throws DataAccessException gdy zapis się nie uda albo zestaw został w międzyczasie usunięty
     */
    public void rename(int id, String title) {
        String newTitle = requireTitle(title);
        FlashcardSet flashcardSet = setDAO.read(id)
                .orElseThrow(() -> new DataAccessException("Zestaw został w międzyczasie usunięty"));
        flashcardSet.setTitle(newTitle);
        setDAO.update(flashcardSet);
        actionLogger.logAction("RENAME_SET", describe(flashcardSet));
    }

    /**
     * Usuwa zestaw i jego powiązania; same fiszki zostają.
     * @param id identyfikator zestawu
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public void delete(int id) {
        setDAO.delete(id);
        actionLogger.logAction("DELETE_SET", "#" + id);
    }

    /**
     * Identyfikatory fiszek zestawu.
     * @param setId id zestawu
     * @return id fiszek w kolejności z zestawu
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public Set<Integer> flashcardIds(int setId) {
        Set<Integer> ids = new LinkedHashSet<>();
        for (Flashcard card : setDAO.getFlashcardsForSet(setId)) {
            ids.add(card.getId());
        }
        return ids;
    }

    /**
     * Ustawia skład zestawu na selectedIds: nowe fiszki dopisuje na koniec (w podanej kolejności),
     * odznaczone usuwa, a pozostałe zachowują swoje miejsce.
     * @param setId id zestawu
     * @param selectedIds id fiszek, które mają być w zestawie
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public void updateFlashcards(int setId, Collection<Integer> selectedIds) {
        Set<Integer> current = flashcardIds(setId);
        Set<Integer> selected = new LinkedHashSet<>(selectedIds);
        int added = 0;
        int removed = 0;
        for (Integer id : current) {
            if (!selected.contains(id)) {
                setDAO.removeFlashcardFromSet(setId, id);
                removed++;
            }
        }
        for (Integer id : selected) {
            if (!current.contains(id) && setDAO.addFlashcardToSet(setId, id)) {
                added++;
            }
        }
        actionLogger.logAction("ASSIGN", "zestaw #" + setId + ": dodano " + added + ", usunięto " + removed);
    }

    private static String requireTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Nazwa zestawu jest wymagana");
        }
        return title.strip();
    }

    private static String describe(FlashcardSet flashcardSet) {
        return "#" + flashcardSet.getId() + " " + flashcardSet.getTitle();
    }
}
