package pl.pcz.io2.fishquizfrontend.mapper;

import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizfrontend.dto.FlashcardDTO;
import pl.pcz.io2.fishquizfrontend.dto.FlashcardSetDTO;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlashcardSetMapperTest {
    @Test
    void roundTripKeepsIdAndTitle() {
        FlashcardSet back = FlashcardSetMapper.toModel(FlashcardSetMapper.toDto(new FlashcardSet(4, "Zwierzęta")));

        assertEquals(4, back.getId());
        assertEquals("Zwierzęta", back.getTitle());
    }

    @Test
    void toDtoWithoutCardsHasEmptyList() {
        assertTrue(FlashcardSetMapper.toDto(new FlashcardSet(4, "Zwierzęta")).getFlashcards().isEmpty());
    }

    @Test
    void toDtoMapsCardsInGivenOrder() {
        List<Flashcard> cards = List.of(
                new Flashcard(2, "pies", "dog", null),
                new Flashcard(1, "kot", "cat", "abc.png"));

        FlashcardSetDTO dto = FlashcardSetMapper.toDto(new FlashcardSet(4, "Zwierzęta"), cards);

        assertEquals(4, dto.getId());
        assertEquals("Zwierzęta", dto.getTitle());
        assertEquals(List.of(2, 1), dto.getFlashcards().stream().map(FlashcardDTO::getId).toList());
        assertEquals("abc.png", dto.getFlashcards().get(1).getImagePath());
    }
}
