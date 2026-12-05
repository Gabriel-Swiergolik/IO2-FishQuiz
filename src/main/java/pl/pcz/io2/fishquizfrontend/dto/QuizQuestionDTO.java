package pl.pcz.io2.fishquizfrontend.dto;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * Pytanie quizu w widoku (właściwości JavaFX). Konwersja w
 * {@link pl.pcz.io2.fishquizfrontend.mapper.QuizQuestionMapper}.
 */
public class QuizQuestionDTO {
    // 0 = pytanie jeszcze niezapisane w bazie
    private final IntegerProperty id = new SimpleIntegerProperty();
    private final IntegerProperty quizId = new SimpleIntegerProperty();
    private final StringProperty questionText = new SimpleStringProperty();
    private final StringProperty imagePath = new SimpleStringProperty();
    private final StringProperty correctAnswer = new SimpleStringProperty();
    private final List<String> wrongAnswers = new ArrayList<>();

    /** Puste pytanie (id 0). */
    public QuizQuestionDTO() {}

    /** @return właściwość JavaFX: identyfikator; 0 dla pytania jeszcze niezapisanego */
    public IntegerProperty idProperty() { return id; }
    /** @return identyfikator; 0 dla pytania jeszcze niezapisanego */
    public int getId() { return id.get(); }
    /** @param value identyfikator pytania */
    public void setId(int value) { id.set(value); }

    /** @return id quizu, do którego należy pytanie */
    public int getQuizId() { return quizId.get(); }
    /** @param value id quizu */
    public void setQuizId(int value) { quizId.set(value); }

    /** @return właściwość JavaFX: treść pytania (ze znacznikami formatowania) */
    public StringProperty questionTextProperty() { return questionText; }
    /** @return treść pytania (ze znacznikami formatowania) */
    public String getQuestionText() { return questionText.get(); }
    /** @param value treść pytania */
    public void setQuestionText(String value) { questionText.set(value); }

    /** @return nazwa pliku obrazu albo {@code null} */
    public String getImagePath() { return imagePath.get(); }
    /** @param value nazwa pliku obrazu albo {@code null} */
    public void setImagePath(String value) { imagePath.set(value); }

    /** @return właściwość JavaFX: poprawna odpowiedź */
    public StringProperty correctAnswerProperty() { return correctAnswer; }
    /** @return poprawna odpowiedź */
    public String getCorrectAnswer() { return correctAnswer.get(); }
    /** @param value poprawna odpowiedź */
    public void setCorrectAnswer(String value) { correctAnswer.set(value); }

    /** @return modyfikowalna lista błędnych odpowiedzi (od 1 do 3) */
    public List<String> getWrongAnswers() { return wrongAnswers; }
}
