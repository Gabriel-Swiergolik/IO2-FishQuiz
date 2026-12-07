package pl.pcz.io2.fishquizfrontend.controller;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextFlow;
import javafx.util.StringConverter;
import pl.pcz.io2.fishquizfrontend.dto.QuizDTO;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;
import pl.pcz.io2.fishquizfrontend.service.ImageManager;
import pl.pcz.io2.fishquizfrontend.service.QuizService;
import pl.pcz.io2.fishquizfrontend.service.QuizSession;
import pl.pcz.io2.fishquizfrontend.util.FxTasks;
import pl.pcz.io2.fishquizfrontend.util.RichTextFormatter;

import java.util.ArrayList;
import java.util.List;

/**
 * Zakładka „Rozwiązywanie quizu” ({@code quiz-solve.fxml}): wybór quizu, pytania wielokrotnego wyboru
 * (z formatowaniem tekstu i obrazkiem), natychmiastowa informacja o poprawności i podsumowanie.
 * Wynik każdej odpowiedzi trafia do algorytmu powtórek interwałowych.
 */
public class QuizSolveController {
    private final QuizSession session;
    private final QuizService quizService;
    private final ImageManager imageManager;
    private final FxTasks fxTasks;

    @FXML private VBox startPane;
    @FXML private ComboBox<QuizDTO> quizCombo;
    @FXML private CheckBox dueOnlyCheck;
    @FXML private Button startButton;
    @FXML private Label startInfoLabel;
    @FXML private Node questionPane;
    @FXML private Label progressLabel;
    @FXML private TextFlow questionFlow;
    @FXML private ImageView questionImage;
    @FXML private VBox optionsBox;
    @FXML private Label feedbackLabel;
    @FXML private Button nextButton;
    @FXML private VBox summaryPane;
    @FXML private Label summaryLabel;

    private final BooleanProperty busy = new SimpleBooleanProperty();
    private final List<Button> optionButtons = new ArrayList<>();

    /**
     * Kontroler tworzony przez fabrykę z {@link pl.pcz.io2.fishquizfrontend.AppContext}.
     * @param session stan rozwiązywanego quizu
     * @param quizService lista quizów
     * @param imageManager obrazy pytań
     * @param fxTasks praca w tle
     */
    public QuizSolveController(QuizSession session, QuizService quizService, ImageManager imageManager,
                               FxTasks fxTasks) {
        this.session = session;
        this.quizService = quizService;
        this.imageManager = imageManager;
        this.fxTasks = fxTasks;
    }

    @FXML
    private void initialize() {
        quizCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(QuizDTO quiz) {
                return quiz == null ? "" : quiz.getTitle() + " (" + quiz.getQuestionCount() + " pytań)";
            }

            @Override
            public QuizDTO fromString(String text) {
                throw new UnsupportedOperationException();
            }
        });
        startButton.disableProperty().bind(busy.or(quizCombo.valueProperty().isNull()));
        quizCombo.disableProperty().bind(busy);
        optionsBox.disableProperty().bind(busy);
        questionImage.managedProperty().bind(questionImage.visibleProperty());
        nextButton.managedProperty().bind(nextButton.visibleProperty());
        showOnly(startPane);
    }

    /** Wołane przez HomeController przy wejściu na zakładkę: quizy mogły się zmienić. */
    public void refreshQuizzes() {
        fxTasks.run(busy, "Nie udało się wczytać quizów.", quizService::findAll, quizzes -> {
            int selectedId = quizCombo.getValue() == null ? 0 : quizCombo.getValue().getId();
            quizCombo.getItems().setAll(quizzes);
            quizzes.stream().filter(quiz -> quiz.getId() == selectedId).findFirst()
                    .ifPresent(quizCombo::setValue);
        });
    }

    /** Rozpoczyna sesję dla wybranego quizu. */
    @FXML
    private void onStart() {
        startInfoLabel.setText("");
        QuizDTO quiz = quizCombo.getValue();
        boolean dueOnly = dueOnlyCheck.isSelected();
        fxTasks.run(busy, "Nie udało się wczytać pytań quizu.", () -> session.start(quiz.getId(), dueOnly), count -> {
            if (count == 0) {
                startInfoLabel.setText(dueOnly && quiz.getQuestionCount() > 0
                        ? "Brak pytań do powtórki w tym quizie" : "Ten quiz nie ma pytań");
            } else {
                showQuestion();
            }
        });
    }

    @FXML
    private void onNext() {
        session.next();
        showQuestion();
    }

    @FXML
    private void onBackToStart() {
        startInfoLabel.setText("");
        showOnly(startPane);
        refreshQuizzes();
    }

    private void showQuestion() {
        if (session.isFinished()) {
            summaryLabel.setText("Poprawne odpowiedzi: " + session.correctCount() + " z "
                    + (session.correctCount() + session.wrongCount()) + " (" + session.percentCorrect() + "%)");
            showOnly(summaryPane);
            return;
        }
        QuizQuestion question = session.current();
        progressLabel.setText("Pytanie " + session.position() + " z " + session.size());
        questionFlow.getChildren().setAll(RichTextFormatter.toTextNodes(question.getQuestionText(), "quiz-front"));
        Image image = imageManager.loadImage(question.getImagePath());
        questionImage.setImage(image);
        questionImage.setVisible(image != null);
        feedbackLabel.setText("");
        feedbackLabel.getStyleClass().removeAll("status-error", "status-ok");
        nextButton.setVisible(false);

        optionButtons.clear();
        List<String> options = session.options();
        for (int i = 0; i < options.size(); i++) {
            int index = i;
            Button button = new Button(options.get(i));
            button.setMaxWidth(Double.MAX_VALUE);
            button.setWrapText(true);
            button.setOnAction(event -> onOption(index));
            optionButtons.add(button);
        }
        optionsBox.getChildren().setAll(optionButtons);
        showOnly(questionPane);
    }

    /**
     * Zapisuje odpowiedź w tle, zaznacza poprawną opcję i pokazuje przycisk „Dalej”.
     * @param index indeks wybranej opcji
     */
    private void onOption(int index) {
        fxTasks.run(busy, "Nie udało się zapisać odpowiedzi.", () -> session.answer(index), result -> {
            optionButtons.forEach(button -> button.setDisable(true));
            List<String> options = session.options();
            for (int i = 0; i < options.size(); i++) {
                if (options.get(i).equals(result.correctAnswer())) {
                    optionButtons.get(i).getStyleClass().add("option-correct");
                }
            }
            if (!result.correct()) {
                optionButtons.get(index).getStyleClass().add("option-wrong");
            }
            feedbackLabel.getStyleClass().add(result.correct() ? "status-ok" : "status-error");
            feedbackLabel.setText((result.correct() ? "Dobrze!" : "Błąd. Poprawna odpowiedź: " + result.correctAnswer())
                    + " Powtórka tego pytania za " + result.nextReview() + ".");
            nextButton.setText(session.position() >= session.size() ? "Zakończ" : "Dalej");
            nextButton.setVisible(true);
            nextButton.requestFocus();
        });
    }

    private void showOnly(Node pane) {
        for (Node candidate : new Node[]{startPane, questionPane, summaryPane}) {
            candidate.setVisible(candidate == pane);
        }
    }
}
