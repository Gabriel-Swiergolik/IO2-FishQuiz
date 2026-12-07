package pl.pcz.io2.fishquizfrontend.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;


/**
 * Fiszka (tabela {@code flashcards}): awers, rewers, opcjonalny obraz i stan algorytmu powtórek.
 * Stan algorytmu powtórek dziedziczy z {@link Reviewable}.
 */
@DatabaseTable(tableName = "flashcards")
public class Flashcard extends Reviewable {
    /** Nazwa kolumny id, używana w zapytaniach DAO. */
    public static final String ID_FIELD = "id";

    @DatabaseField(generatedId = true)
    private int id;

    @DatabaseField(canBeNull = false)
    private String frontText;

    @DatabaseField(canBeNull = false)
    private String backText;

    @DatabaseField
    private String imagePath;

    /** Pusta fiszka z domyślnym stanem algorytmu powtórek (wymagany też przez ORMLite). */
    public Flashcard() {
    }

    /**
     * Fiszka z treścią i domyślnym stanem algorytmu powtórek.
     *
     * @param id identyfikator; 0 dla fiszki jeszcze niezapisanej
     * @param frontText awers (pytanie, może zawierać znaczniki {@code <b>}, {@code <i>}, {@code <u>})
     * @param backText rewers (odpowiedź, może zawierać znaczniki {@code <b>}, {@code <i>}, {@code <u>})
     * @param imagePath nazwa pliku obrazu w katalogu obrazów albo {@code null}
     */
    public Flashcard(int id, String frontText, String backText, String imagePath) {
        this();
        this.id = id;
        this.frontText = frontText;
        this.backText = backText;
        this.imagePath = imagePath;
    }

    /** @return identyfikator nadany przez bazę; 0 przed zapisem */
    public int getId() { return id; }
    /** @param id identyfikator fiszki */
    public void setId(int id) { this.id = id; }

    /** @return awers (pytanie) */
    public String getFrontText() { return frontText; }
    /** @param frontText awers (pytanie) */
    public void setFrontText(String frontText) { this.frontText = frontText; }

    /** @return rewers (odpowiedź) */
    public String getBackText() { return backText; }
    /** @param backText rewers (odpowiedź) */
    public void setBackText(String backText) { this.backText = backText; }

    /** @return nazwa pliku obrazu w katalogu obrazów albo {@code null}, gdy fiszka nie ma obrazu */
    public String getImagePath() { return imagePath; }
    /** @param imagePath nazwa pliku obrazu albo {@code null} */
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

}
