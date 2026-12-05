package pl.pcz.io2.fishquizfrontend.mapper;

import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizfrontend.dto.QuizQuestionDTO;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class QuizQuestionMapperTest {
    @Test
    void toDtoCopiesAllFields() {
        QuizQuestion question = new QuizQuestion(5, 2, "<i>Pytanie</i>", "a.png", "tak", List.of("nie", "może"));

        QuizQuestionDTO dto = QuizQuestionMapper.toDto(question);

        assertEquals(5, dto.getId());
        assertEquals(2, dto.getQuizId());
        assertEquals("<i>Pytanie</i>", dto.getQuestionText());
        assertEquals("a.png", dto.getImagePath());
        assertEquals("tak", dto.getCorrectAnswer());
        assertEquals(List.of("nie", "może"), dto.getWrongAnswers());
    }

    @Test
    void updateModelKeepsIdQuizAndReviewState() {
        QuizQuestion question = new QuizQuestion(5, 2, "stare", "a.png", "tak", List.of("nie"));
        LocalDateTime due = LocalDateTime.of(2026, 5, 1, 8, 0);
        question.setNextReviewDate(due);
        question.setRepetitions(4);
        QuizQuestionDTO dto = new QuizQuestionDTO();
        dto.setId(99);
        dto.setQuizId(77);
        dto.setQuestionText("nowe");
        dto.setImagePath(null);
        dto.setCorrectAnswer("inna");
        dto.getWrongAnswers().addAll(List.of("x", "y"));

        QuizQuestionMapper.updateModel(dto, question);

        assertEquals("nowe", question.getQuestionText());
        assertNull(question.getImagePath());
        assertEquals("inna", question.getCorrectAnswer());
        assertEquals(List.of("x", "y"), question.getWrongAnswers());
        assertEquals(5, question.getId());
        assertEquals(2, question.getQuizId());
        assertEquals(due, question.getNextReviewDate());
        assertEquals(4, question.getRepetitions());
    }
}
