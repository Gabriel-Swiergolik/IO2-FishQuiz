package pl.pcz.io2.fishquizfrontend.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.util.ArrayList;
import java.util.List;

/**
 * Pytanie quizu (tabela {@code quiz_questions}): treść (może zawierać znaczniki {@code <b>}, {@code <i>}, {@code <u>}),
 * opcjonalny obraz, jedna poprawna odpowiedź i od jednej do trzech błędnych. Stan algorytmu powtórek
 * dziedziczy z {@link Reviewable}, więc pytania wracają do powtórki tak samo jak fiszki.
 */
@DatabaseTable(tableName = "quiz_questions")
public class QuizQuestion extends Reviewable {
    /** Nazwa kolumny id, używana w zapytaniach DAO. */
    public static final String ID_FIELD = "id";
    /** Nazwa kolumny z id quizu, używana w zapytaniach DAO. */
    public static final String QUIZ_ID_FIELD = "quizId";
    /** Największa liczba błędnych odpowiedzi w pytaniu (razem z poprawną: 4 opcje). */
    public static final int MAX_WRONG_ANSWERS = 3;

    @DatabaseField(generatedId = true)
    private int id;

    @DatabaseField(canBeNull = false)
    private int quizId;

    @DatabaseField(canBeNull = false)
    private String questionText;

    @DatabaseField
    private String imagePath;

    @DatabaseField(canBeNull = false)
    private String correctAnswer;

    @DatabaseField
    private String wrongAnswer1;

    @DatabaseField
    private String wrongAnswer2;

    @DatabaseField
    private String wrongAnswer3;

    /** Puste pytanie (wymagane przez ORMLite). */
    public QuizQuestion() {}

    /**
     * Pytanie z odpowiedziami i domyślnym stanem algorytmu powtórek.
     * @param id identyfikator; 0 dla pytania jeszcze niezapisanego
     * @param quizId id quizu, do którego należy pytanie
     * @param questionText treść pytania
     * @param imagePath nazwa pliku obrazu w katalogu obrazów albo {@code null}
     * @param correctAnswer poprawna odpowiedź
     * @param wrongAnswers od jednej do trzech błędnych odpowiedzi
     */
    public QuizQuestion(int id, int quizId, String questionText, String imagePath,
                        String correctAnswer, List<String> wrongAnswers) {
        this.id = id;
        this.quizId = quizId;
        this.questionText = questionText;
        this.imagePath = imagePath;
        this.correctAnswer = correctAnswer;
        setWrongAnswers(wrongAnswers);
    }

    /** @return identyfikator nadany przez bazę; 0 przed zapisem */
    public int getId() { return id; }
    /** @param id identyfikator pytania */
    public void setId(int id) { this.id = id; }

    /** @return id quizu, do którego należy pytanie */
    public int getQuizId() { return quizId; }
    /** @param quizId id quizu */
    public void setQuizId(int quizId) { this.quizId = quizId; }

    /** @return treść pytania */
    public String getQuestionText() { return questionText; }
    /** @param questionText treść pytania */
    public void setQuestionText(String questionText) { this.questionText = questionText; }

    /** @return nazwa pliku obrazu albo {@code null}, gdy pytanie nie ma obrazu */
    public String getImagePath() { return imagePath; }
    /** @param imagePath nazwa pliku obrazu albo {@code null} */
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    /** @return poprawna odpowiedź */
    public String getCorrectAnswer() { return correctAnswer; }
    /** @param correctAnswer poprawna odpowiedź */
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }

    /** @return błędne odpowiedzi w kolejności zapisu (od 1 do 3 elementów, nowa lista) */
    public List<String> getWrongAnswers() {
        List<String> wrong = new ArrayList<>();
        for (String answer : new String[]{wrongAnswer1, wrongAnswer2, wrongAnswer3}) {
            if (answer != null && !answer.isBlank()) {
                wrong.add(answer);
            }
        }
        return wrong;
    }

    /**
     * Ustawia błędne odpowiedzi; nadmiarowe (ponad {@value #MAX_WRONG_ANSWERS}) są odrzucane.
     * @param wrongAnswers błędne odpowiedzi
     */
    public void setWrongAnswers(List<String> wrongAnswers) {
        wrongAnswer1 = wrongAnswers.size() > 0 ? wrongAnswers.get(0) : null;
        wrongAnswer2 = wrongAnswers.size() > 1 ? wrongAnswers.get(1) : null;
        wrongAnswer3 = wrongAnswers.size() > 2 ? wrongAnswers.get(2) : null;
    }
}
