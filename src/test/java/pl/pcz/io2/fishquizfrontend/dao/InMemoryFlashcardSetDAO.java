package pl.pcz.io2.fishquizfrontend.dao;

import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Atrapa FlashcardSetDAO w pamięci dla testów serwisów. Fiszki bierze z InMemoryFlashcardDAO,
// więc (jak w bazie) powiązania z usuniętymi fiszkami są pomijane.
public class InMemoryFlashcardSetDAO implements FlashcardSetDAO {
    private final InMemoryFlashcardDAO flashcards;
    private final Map<Integer, FlashcardSet> rows = new LinkedHashMap<>();
    // id zestawu → id fiszek w kolejności dodania
    private final Map<Integer, List<Integer>> links = new LinkedHashMap<>();
    private int nextId = 1;

    public InMemoryFlashcardSetDAO(InMemoryFlashcardDAO flashcards) {
        this.flashcards = flashcards;
    }

    @Override
    public void create(FlashcardSet entity) {
        entity.setId(nextId++);
        rows.put(entity.getId(), copy(entity));
    }

    @Override
    public Optional<FlashcardSet> read(Integer id) {
        return Optional.ofNullable(rows.get(id)).map(InMemoryFlashcardSetDAO::copy);
    }

    @Override
    public void update(FlashcardSet entity) {
        if (rows.containsKey(entity.getId())) {
            rows.put(entity.getId(), copy(entity));
        }
    }

    @Override
    public void delete(Integer id) {
        rows.remove(id);
        links.remove(id);
    }

    @Override
    public List<FlashcardSet> findAll() {
        return rows.values().stream().map(InMemoryFlashcardSetDAO::copy).toList();
    }

    @Override
    public List<Flashcard> getFlashcardsForSet(int setId) {
        List<Flashcard> result = new ArrayList<>();
        for (Integer id : links.getOrDefault(setId, List.of())) {
            flashcards.read(id).ifPresent(result::add);
        }
        return result;
    }

    @Override
    public boolean addFlashcardToSet(int setId, int flashcardId) {
        List<Integer> ids = links.computeIfAbsent(setId, key -> new ArrayList<>());
        if (ids.contains(flashcardId)) {
            return false;
        }
        ids.add(flashcardId);
        return true;
    }

    @Override
    public void removeFlashcardFromSet(int setId, int flashcardId) {
        links.getOrDefault(setId, new ArrayList<>()).remove(Integer.valueOf(flashcardId));
    }

    private static FlashcardSet copy(FlashcardSet source) {
        return new FlashcardSet(source.getId(), source.getTitle());
    }
}
