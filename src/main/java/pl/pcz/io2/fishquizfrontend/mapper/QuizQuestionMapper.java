package pl.pcz.io2.fishquizfrontend.mapper;

import pl.pcz.io2.fishquizfrontend.dto.QuizQuestionDTO;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

/**
 * Przepisywanie danych między {@link QuizQuestion} a {@link QuizQuestionDTO}.
 * Stan algorytmu powtórek nie jest częścią DTO: przy edycji zostaje w modelu z bazy.
 */
public final class QuizQuestionMapper {
    private QuizQuestionMapper() {}

    /**
     * Kopiuje treść, odpowiedzi i obraz pytania.
     * @param question pytanie z bazy
     * @return nowy DTO
     */
    public static QuizQuestionDTO toDto(QuizQuestion question) {
        QuizQuestionDTO dto = new QuizQuestionDTO();
        dto.setId(question.getId());
        dto.setQuizId(question.getQuizId());
        dto.setQuestionText(question.getQuestionText());
        dto.setImagePath(question.getImagePath());
        dto.setCorrectAnswer(question.getCorrectAnswer());
        dto.getWrongAnswers().addAll(question.getWrongAnswers());
        return dto;
    }

    /**
     * Przenosi treść, odpowiedzi i obraz z DTO do istniejącego pytania; id, quiz i stan powtórek zostają.
     * @param dto dane z formularza
     * @param question pytanie do zaktualizowania
     */
    public static void updateModel(QuizQuestionDTO dto, QuizQuestion question) {
        question.setQuestionText(dto.getQuestionText());
        question.setImagePath(dto.getImagePath());
        question.setCorrectAnswer(dto.getCorrectAnswer());
        question.setWrongAnswers(dto.getWrongAnswers());
    }
}
