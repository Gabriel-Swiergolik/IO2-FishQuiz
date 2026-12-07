package pl.pcz.io2.fishquizfrontend.mapper;

import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizfrontend.dto.QuizDTO;
import pl.pcz.io2.fishquizfrontend.model.Quiz;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuizMapperTest {
    @Test
    void toDtoCopiesIdTitleAndQuestionCount() {
        QuizDTO dto = QuizMapper.toDto(new Quiz(7, "Biologia"), 12);

        assertEquals(7, dto.getId());
        assertEquals("Biologia", dto.getTitle());
        assertEquals(12, dto.getQuestionCount());
    }
}
