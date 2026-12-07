package pl.pcz.io2.fishquizfrontend.dto;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Quiz w widoku: id, nazwa i liczba pytań jako właściwości JavaFX.
 * Konwersja w {@link pl.pcz.io2.fishquizfrontend.mapper.QuizMapper}.
 */
public class QuizDTO {
    // 0 = quiz jeszcze niezapisany w bazie
    private final IntegerProperty id = new SimpleIntegerProperty();
    private final StringProperty title = new SimpleStringProperty();
    private final IntegerProperty questionCount = new SimpleIntegerProperty();

    /** Pusty quiz (id 0, bez nazwy). */
    public QuizDTO() {}

    /**
     * Quiz o podanej nazwie (id 0).
     * @param title nazwa quizu
     */
    public QuizDTO(String title) {
        this.title.set(title);
    }

    /** @return właściwość JavaFX: identyfikator; 0 dla quizu jeszcze niezapisanego */
    public IntegerProperty idProperty() { return id; }
    /** @return identyfikator; 0 dla quizu jeszcze niezapisanego */
    public int getId() { return id.get(); }
    /** @param value identyfikator; 0 dla quizu jeszcze niezapisanego */
    public void setId(int value) { id.set(value); }

    /** @return właściwość JavaFX: nazwa quizu */
    public StringProperty titleProperty() { return title; }
    /** @return nazwa quizu */
    public String getTitle() { return title.get(); }
    /** @param value nazwa quizu */
    public void setTitle(String value) { title.set(value); }

    /** @return właściwość JavaFX: liczba pytań w quizie */
    public IntegerProperty questionCountProperty() { return questionCount; }
    /** @return liczba pytań w quizie */
    public int getQuestionCount() { return questionCount.get(); }
    /** @param value liczba pytań w quizie */
    public void setQuestionCount(int value) { questionCount.set(value); }
}
