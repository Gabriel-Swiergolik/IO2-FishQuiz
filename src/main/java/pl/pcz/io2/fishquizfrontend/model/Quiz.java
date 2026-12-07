package pl.pcz.io2.fishquizfrontend.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Quiz (tabela {@code quizzes}): nazwany zestaw pytań wielokrotnego wyboru ({@link QuizQuestion}).
 */
@DatabaseTable(tableName = "quizzes")
public class Quiz {
    @DatabaseField(generatedId = true)
    private int id;

    @DatabaseField(canBeNull = false)
    private String title;

    /** Pusty quiz (wymagany przez ORMLite). */
    public Quiz() {}

    /**
     * Quiz o podanej nazwie.
     * @param id identyfikator; 0 dla quizu jeszcze niezapisanego
     * @param title nazwa quizu
     */
    public Quiz(int id, String title) {
        this.id = id;
        this.title = title;
    }

    /** @return identyfikator nadany przez bazę; 0 przed zapisem */
    public int getId() { return id; }
    /** @param id identyfikator quizu */
    public void setId(int id) { this.id = id; }
    /** @return nazwa quizu */
    public String getTitle() { return title; }
    /** @param title nazwa quizu */
    public void setTitle(String title) { this.title = title; }
}
