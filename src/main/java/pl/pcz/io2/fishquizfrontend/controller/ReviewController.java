package pl.pcz.io2.fishquizfrontend.controller;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextFlow;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Callback;
import javafx.util.StringConverter;
import pl.pcz.io2.fishquizfrontend.dto.FlashcardSetDTO;
import pl.pcz.io2.fishquizfrontend.model.AnswerQuality;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.service.ImageManager;
import pl.pcz.io2.fishquizfrontend.service.ReviewSession;
import pl.pcz.io2.fishquizfrontend.service.FlashcardSetService;
import pl.pcz.io2.fishquizfrontend.util.ErrorDialogs;
import pl.pcz.io2.fishquizfrontend.util.FxTasks;
import pl.pcz.io2.fishquizfrontend.util.RichTextFormatter;

import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Zakładka „Powtórka fiszek” ({@code review-view.fxml}): powtórka fiszek na dziś albo jednego zestawu
 * z oceną w 4-stopniowej skali wzorowanej na systemie Anki oraz renderowaniem formatowania tekstu.
 */
public class ReviewController {
    private final ReviewSession session;
    private final FlashcardSetService flashcardSetService;
    private final ImageManager imageManager;
    private final FxTasks fxTasks;
    /** Do okna zestawów, żeby jego kontroler też dostał zależności z AppContext. */
    private final Callback<Class<?>, Object> controllerFactory;

    @FXML private VBox startPane;
    @FXML private ComboBox<FlashcardSetDTO> setCombo;
    @FXML private CheckBox dueOnlyCheck;
    @FXML private Button manageSetsButton;
    @FXML private Button startButton;
    @FXML private Label startInfoLabel;
    @FXML private Node cardPane;
    @FXML private Label progressLabel;
    @FXML private TextFlow frontFlow;
    @FXML private Button showAnswerButton;
    @FXML private VBox answerBox;
    @FXML private TextFlow backFlow;
    @FXML private ImageView answerImage;
    @FXML private TilePane gradePane;
    @FXML private VBox summaryPane;
    @FXML private Label summaryLabel;

    private final BooleanProperty busy = new SimpleBooleanProperty();
    /** Pierwsza pozycja listy zestawów (id 0): wszystkie fiszki do powtórki. */
    private final FlashcardSetDTO allDue = new FlashcardSetDTO("Wszystkie fiszki do powtórki");
    private final Map<AnswerQuality, Button> gradeButtons = new EnumMap<>(AnswerQuality.class);

    /**
     * Kontroler tworzony przez fabrykę z {@link pl.pcz.io2.fishquizfrontend.AppContext}.
     *
     * @param session stan sesji powtórki
     * @param flashcardSetService lista zestawów
     * @param imageManager obrazy na odwrocie fiszki
     * @param fxTasks praca w tle
     * @param controllerFactory fabryka kontrolerów dla okna zestawów
     */
    public ReviewController(ReviewSession session, FlashcardSetService flashcardSetService, ImageManager imageManager,
                          FxTasks fxTasks, Callback<Class<?>, Object> controllerFactory) {
        this.session = session;
        this.flashcardSetService = flashcardSetService;
        this.imageManager = imageManager;
        this.fxTasks = fxTasks;
        this.controllerFactory = controllerFactory;
    }

    @FXML
    private void initialize() {
        for (AnswerQuality quality : AnswerQuality.values()) {
            Button button = new Button(quality.getLabel());
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> grade(quality));
            gradeButtons.put(quality, button);
            gradePane.getChildren().add(button);
        }
        gradePane.disableProperty().bind(busy);
        startButton.disableProperty().bind(busy);
        setCombo.disableProperty().bind(busy);
        manageSetsButton.disableProperty().bind(busy);

        setCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(FlashcardSetDTO set) {
                return set == null ? "" : set.getTitle();
            }

            @Override
            public FlashcardSetDTO fromString(String text) {
                throw new UnsupportedOperationException();
            }
        });
        setCombo.getItems().setAll(allDue);
        setCombo.setValue(allDue);
        dueOnlyCheck.disableProperty().bind(setCombo.valueProperty().isEqualTo(allDue));
        answerBox.managedProperty().bind(answerBox.visibleProperty());
        showAnswerButton.managedProperty().bind(showAnswerButton.visibleProperty());
        answerImage.managedProperty().bind(answerImage.visibleProperty());
        showOnly(startPane);
    }

    /** Wołane przez HomeController przy wejściu na zakładkę: zestawy mogły się zmienić. */
    public void refreshSets() {
        fxTasks.run(busy, "Nie udało się wczytać zestawów.", flashcardSetService::findAll, sets -> {
            int selectedId = setCombo.getValue() == null ? 0 : setCombo.getValue().getId();
            setCombo.getItems().setAll(allDue);
            setCombo.getItems().addAll(sets);
            setCombo.setValue(sets.stream().filter(set -> set.getId() == selectedId).findFirst().orElse(allDue));
        });
    }

    /** Rozpoczyna sesję dla wybranego zestawu (albo wszystkich fiszek do powtórki). */
    @FXML
    private void onStart() {
        startInfoLabel.setText("");
        FlashcardSetDTO set = setCombo.getValue();
        boolean allDueMode = set == null || set == allDue;
        int setId = allDueMode ? 0 : set.getId();
        boolean dueOnly = dueOnlyCheck.isSelected();
        fxTasks.run(busy, "Nie udało się wczytać fiszek do powtórki.",
                () -> allDueMode ? session.start() : session.start(setId, dueOnly), count -> {
                    if (count == 0) {
                        startInfoLabel.setText(allDueMode ? "Brak fiszek do powtórki"
                                : dueOnly ? "Brak fiszek do powtórki w tym zestawie"
                                : "Ten zestaw jest pusty");
                    } else {
                        showCurrentCard();
                    }
                });
    }

    /** Otwiera modalne okno zestawów, a po jego zamknięciu odświeża listę zestawów. */
    @FXML
    private void onManageSets() {
        FXMLLoader loader = new FXMLLoader(
                ReviewController.class.getResource("/pl/pcz/io2/fishquizfrontend/flashcard-sets-dialog.fxml"));
        loader.setControllerFactory(controllerFactory);
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            ErrorDialogs.show("Nie udało się otworzyć okna zestawów.", e);
            return;
        }
        Stage dialog = new Stage();
        dialog.initOwner(startPane.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle("Zestawy fiszek");
        dialog.setScene(new Scene(root));
        dialog.showAndWait();
        startInfoLabel.setText("");
        refreshSets();
    }

    @FXML
    private void onShowAnswer() {
        Flashcard card = session.current();
        backFlow.getChildren().setAll(RichTextFormatter.toTextNodes(card.getBackText(), "quiz-back"));
        for (AnswerQuality quality : AnswerQuality.values()) {
            gradeButtons.get(quality).setText(quality.getLabel() + " (" + session.previewInterval(quality) + ")");
        }
        Image image = imageManager.loadImage(card.getImagePath());
        answerImage.setImage(image);
        answerImage.setVisible(image != null);
        showAnswerButton.setVisible(false);
        answerBox.setVisible(true);
    }

    @FXML
    private void onBackToStart() {
        startInfoLabel.setText("");
        showOnly(startPane);
    }

    /**
     * Zapisuje ocenę w tle i pokazuje następną fiszkę albo podsumowanie.
     * @param quality ocena odpowiedzi wybrana przez użytkownika
     */
    private void grade(AnswerQuality quality) {
        fxTasks.run(busy, "Nie udało się zapisać oceny fiszki.", () -> {
            session.grade(quality);
            return null;
        }, ignored -> showCurrentCard());
    }

    private void showCurrentCard() {
        if (session.isFinished()) {
            showSummary();
            return;
        }
        Flashcard card = session.current();
        progressLabel.setText("Fiszka " + session.position() + " z " + session.size());
        frontFlow.getChildren().setAll(RichTextFormatter.toTextNodes(card.getFrontText(), "quiz-front"));
        backFlow.getChildren().clear();
        answerImage.setImage(null);
        answerBox.setVisible(false);
        showAnswerButton.setVisible(true);
        showOnly(cardPane);
        showAnswerButton.requestFocus();
    }

    private void showSummary() {
        StringBuilder text = new StringBuilder()
                .append("Liczba ocen w sesji: ").append(session.reviewedCount()).append('\n')
                .append("Poprawne odpowiedzi: ").append(session.percentCorrect()).append("%\n");
        for (AnswerQuality quality : AnswerQuality.values()) {
            text.append('\n').append(quality.getLabel()).append(": ").append(session.countFor(quality));
        }
        summaryLabel.setText(text.toString());
        showOnly(summaryPane);
    }

    private void showOnly(Node pane) {
        for (Node candidate : List.of(startPane, cardPane, summaryPane)) {
            candidate.setVisible(candidate == pane);
        }
    }
}