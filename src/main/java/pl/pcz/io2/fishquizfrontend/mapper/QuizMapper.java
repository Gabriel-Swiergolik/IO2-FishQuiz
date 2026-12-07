package pl.pcz.io2.fishquizfrontend.mapper;

import pl.pcz.io2.fishquizfrontend.dto.QuizDTO;
import pl.pcz.io2.fishquizfrontend.model.Quiz;

/**
 * Przepisywanie danych między {@link Quiz} a {@link QuizDTO}.
 */
public final class QuizMapper {
    private QuizMapper() {}

    /**
     * Kopiuje id i nazwę oraz ustawia liczbę pytań.
     * @param quiz quiz z bazy
     * @param questionCount liczba pytań quizu
     * @return nowy DTO
     */
    public static QuizDTO toDto(Quiz quiz, int questionCount) {
        QuizDTO dto = new QuizDTO(quiz.getTitle());
        dto.setId(quiz.getId());
        dto.setQuestionCount(questionCount);
        return dto;
    }
}
