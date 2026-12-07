package pl.pcz.io2.fishquizfrontend.mapper;

import pl.pcz.io2.fishquizfrontend.dto.FlashcardSetDTO;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;

import java.util.List;

/**
 * Przepisywanie danych między FlashcardSet a FlashcardSetDTO. Skład quizu zapisuje się przez FlashcardSetDAO, nie przez mapper.
 */
public final class FlashcardSetMapper {
    private FlashcardSetMapper() {}

    /**
     * Kopiuje id i nazwę; lista fiszek w DTO zostaje pusta.
     * @param flashcardSet zestaw z bazy
     * @return nowy DTO
     */
    public static FlashcardSetDTO toDto(FlashcardSet flashcardSet) {
        FlashcardSetDTO dto = new FlashcardSetDTO(flashcardSet.getTitle());
        dto.setId(flashcardSet.getId());
        return dto;
    }

    /**
     * Kopiuje id, nazwę i fiszki zestawu.
     * @param flashcardSet zestaw z bazy
     * @param flashcards fiszki w kolejności z {@code FlashcardSetDAO.getFlashcardsForSet}
     * @return nowy DTO z fiszkami w tej samej kolejności
     */
    public static FlashcardSetDTO toDto(FlashcardSet flashcardSet, List<Flashcard> flashcards) {
        FlashcardSetDTO dto = toDto(flashcardSet);
        for (Flashcard flashcard : flashcards) {
            dto.getFlashcards().add(FlashcardMapper.toDto(flashcard));
        }
        return dto;
    }

    /**
     * Tworzy model z id i nazwą z DTO (bez fiszek).
     * @param dto dane z widoku
     * @return nowy model
     */
    public static FlashcardSet toModel(FlashcardSetDTO dto) {
        return new FlashcardSet(dto.getId(), dto.getTitle());
    }
}
