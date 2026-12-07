package pl.pcz.io2.fishquizfrontend.controller;

import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import pl.pcz.io2.fishquizfrontend.dto.QuizDTO;
import pl.pcz.io2.fishquizfrontend.dto.QuizQuestionDTO;
import pl.pcz.io2.fishquizfrontend.service.ImageManager;
import pl.pcz.io2.fishquizfrontend.service.QuizService;
import pl.pcz.io2.fishquizfrontend.service.QuizValidator;
import pl.pcz.io2.fishquizfrontend.util.FxTasks;
import pl.pcz.io2.fishquizfrontend.util.RichTextFormatter;

import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Zakładka „Quizy” ({@code quiz-manager.fxml}): lista quizów (nowy, zmiana nazwy, usuwanie, import i eksport CSV),
 * pytania wybranego quizu oraz formularz dodawania i edycji pytania z formatowaniem tekstu i obrazkiem.
 */
public class QuizManagerController {
    private static final String INVALID = "invalid";

    private final QuizService quizService;
    private final ImageManager imageManager;
    private final FxTasks fxTasks;

    @FXML private ListView<QuizDTO> quizList;
    @FXML private Button newQuizButton;
    @FXML private Button renameQuizButton;
    @FXML private Button deleteQuizButton;
    @FXML private Button importButton;
    @FXML private Button exportButton;
    @FXML private Label questionsTitle;
    @FXML private TableView<QuizQuestionDTO> questionTable;
    @FXML private TableColumn<QuizQuestionDTO, String> questionColumn;
    @FXML private TableColumn<QuizQuestionDTO, String> correctColumn;
    @FXML private Button editQuestionButton;
    @FXML private Button deleteQuestionButton;
    @FXML private VBox formBox;
    @FXML private Label formTitle;
    @FXML private Button boldButton;
    @FXML private Button italicButton;
    @FXML private Button underlineButton;
    @FXML private TextArea questionArea;
    @FXML private TextField correctField;
    @FXML private TextField wrong1Field;
    @FXML private TextField wrong2Field;
    @FXML private TextField wrong3Field;
    @FXML private Button chooseImageButton;
    @FXML private Button removeImageButton;
    @FXML private ImageView imagePreview;
    @FXML private Label noImageLabel;
    @FXML private Button saveButton;
    @FXML private Button cancelEditButton;
    @FXML private Label statusLabel;

    private final BooleanProperty busy = new SimpleBooleanProperty();
    private final BooleanProperty editing = new SimpleBooleanProperty();
    // Stan formularza: id edytowanego pytania (0 = nowe), nowo wybrany plik, usunięcie obrazka
    private int editingId;
    private int shownQuizId;
    private File pendingImage;
    private boolean imageRemoved;

    /**
     * Kontroler tworzony przez fabrykę z {@link pl.pcz.io2.fishquizfrontend.AppContext}.
     * @param quizService operacje na quizach i pytaniach
     * @param imageManager podgląd obrazów
     * @param fxTasks praca w tle
     */
    public QuizManagerController(QuizService quizService, ImageManager imageManager, FxTasks fxTasks) {
        this.quizService = quizService;
        this.imageManager = imageManager;
        this.fxTasks = fxTasks;
    }

    @FXML
    private void initialize() {
        quizList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(QuizDTO quiz, boolean empty) {
                super.updateItem(quiz, empty);
                setText(empty || quiz == null ? null : quiz.getTitle() + " (" + quiz.getQuestionCount() + ")");
            }
        });
        questionColumn.setCellValueFactory(cell -> Bindings.createStringBinding(
                () -> RichTextFormatter.toPlainText(cell.getValue().getQuestionText()),
                cell.getValue().questionTextProperty()));
        correctColumn.setCellValueFactory(cell -> cell.getValue().correctAnswerProperty());
        questionTable.setPlaceholder(new Label("Brak pytań. Dodaj pierwsze w formularzu poniżej."));

        var noQuiz = quizList.getSelectionModel().selectedItemProperty().isNull();
        var noQuestion = questionTable.getSelectionModel().selectedItemProperty().isNull();
        newQuizButton.disableProperty().bind(busy);
        renameQuizButton.disableProperty().bind(busy.or(noQuiz));
        deleteQuizButton.disableProperty().bind(busy.or(noQuiz));
        importButton.disableProperty().bind(busy);
        exportButton.disableProperty().bind(busy.or(noQuiz));
        editQuestionButton.disableProperty().bind(busy.or(noQuestion));
        deleteQuestionButton.disableProperty().bind(busy.or(noQuestion));
        formBox.disableProperty().bind(noQuiz);
        saveButton.disableProperty().bind(busy);
        cancelEditButton.visibleProperty().bind(editing);
        cancelEditButton.managedProperty().bind(editing);
        removeImageButton.disableProperty().bind(imagePreview.imageProperty().isNull());
        noImageLabel.visibleProperty().bind(imagePreview.imageProperty().isNull());
        noImageLabel.managedProperty().bind(noImageLabel.visibleProperty());
        imagePreview.managedProperty().bind(imagePreview.imageProperty().isNotNull());
        formTitle.textProperty().bind(Bindings.when(editing).then("Edycja pytania").otherwise("Nowe pytanie"));

        quizList.getSelectionModel().selectedItemProperty().addListener((obs, old, quiz) -> {
            questionsTitle.setText(quiz == null ? "Pytania" : "Pytania quizu „" + quiz.getTitle() + "”");
            int id = quiz == null ? 0 : quiz.getId();
            // Odświeżenie listy podmienia obiekty, ale ten sam quiz nie powinien czyścić formularza
            if (id == shownQuizId) {
                return;
            }
            shownQuizId = id;
            clearForm();
            questionTable.getItems().clear();
            if (quiz != null) {
                refreshQuestions();
            }
        });
        questionTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                onEditQuestion();
            }
        });
        for (TextField field : List.of(correctField, wrong1Field, wrong2Field, wrong3Field)) {
            field.textProperty().addListener((obs, old, text) -> markInvalid(field, false));
        }
        questionArea.textProperty().addListener((obs, old, text) -> markInvalid(questionArea, false));
        refreshQuizzes();
    }

    /** Wołane przez HomeController przy wejściu na zakładkę, gdy dane mogły się zmienić. */
    public void refresh() {
        refreshQuizzes();
    }

    private void refreshQuizzes() {
        fxTasks.run(busy, "Nie udało się wczytać quizów.", quizService::findAll, quizzes -> {
            var items = quizList.getItems();
            boolean sameQuizzes = items.size() == quizzes.size() && IntStream.range(0, items.size())
                    .allMatch(i -> items.get(i).getId() == quizzes.get(i).getId());
            if (sameQuizzes) {
                // Aktualizacja w miejscu nie rusza zaznaczenia, więc nie czyści formularza w trakcie pisania
                for (int i = 0; i < items.size(); i++) {
                    items.get(i).setTitle(quizzes.get(i).getTitle());
                    items.get(i).setQuestionCount(quizzes.get(i).getQuestionCount());
                }
                quizList.refresh();
                QuizDTO selected = selectedQuiz();
                if (selected != null) {
                    questionsTitle.setText("Pytania quizu „" + selected.getTitle() + "”");
                }
                return;
            }
            int selectedId = shownQuizId;
            items.setAll(quizzes);
            quizzes.stream().filter(quiz -> quiz.getId() == selectedId).findFirst()
                    .ifPresent(quiz -> quizList.getSelectionModel().select(quiz));
        });
    }

    private void refreshQuestions() {
        QuizDTO quiz = selectedQuiz();
        if (quiz == null) {
            return;
        }
        int quizId = quiz.getId();
        fxTasks.run(busy, "Nie udało się wczytać pytań.", () -> quizService.questions(quizId), questions -> {
            if (selectedQuiz() != null && selectedQuiz().getId() == quizId) {
                questionTable.getItems().setAll(questions);
            }
        });
    }

    /** Pyta o nazwę i tworzy nowy, pusty quiz. */
    @FXML
    private void onNewQuiz() {
        askForTitle("Nowy quiz", "").ifPresent(title -> fxTasks.run(busy, "Nie udało się utworzyć quizu.",
                () -> quizService.create(title), created -> {
                    quizList.getItems().add(created);
                    quizList.getSelectionModel().select(created);
                    refreshQuizzes();
                }));
    }

    /** Pyta o nową nazwę wybranego quizu. */
    @FXML
    private void onRenameQuiz() {
        QuizDTO quiz = selectedQuiz();
        askForTitle("Zmiana nazwy quizu", quiz.getTitle()).ifPresent(title -> fxTasks.run(busy,
                "Nie udało się zmienić nazwy quizu.", () -> {
                    quizService.rename(quiz.getId(), title);
                    return null;
                }, done -> refreshQuizzes()));
    }

    /** Usuwa wybrany quiz po potwierdzeniu (razem z jego pytaniami). */
    @FXML
    private void onDeleteQuiz() {
        QuizDTO quiz = selectedQuiz();
        if (!confirm("Usunąć quiz „" + quiz.getTitle() + "” razem z " + quiz.getQuestionCount() + " pytaniami?")) {
            return;
        }
        fxTasks.run(busy, "Nie udało się usunąć quizu.", () -> {
            quizService.delete(quiz.getId());
            return null;
        }, done -> {
            quizList.getSelectionModel().clearSelection();
            refreshQuizzes();
        });
    }

    /** Importuje quiz z pliku CSV jako nowy quiz o nazwie pliku. */
    @FXML
    private void onImport() {
        FileChooser chooser = csvChooser("Importuj quiz z CSV");
        File file = chooser.showOpenDialog(quizList.getScene().getWindow());
        if (file == null) {
            return;
        }
        fxTasks.run(busy, "Nie udało się zaimportować quizu.", () -> quizService.importCsv(file), outcome -> {
            String summary = outcome.quiz() == null
                    ? "Nie zaimportowano żadnych pytań."
                    : "Zaimportowano quiz „" + outcome.quiz().getTitle() + "”: " + outcome.imported() + " pytań.";
            if (!outcome.skippedRows().isEmpty()) {
                summary += "\n\nPominięte wiersze:\n" + String.join("\n", outcome.skippedRows());
            }
            Alert alert = new Alert(Alert.AlertType.INFORMATION, summary, ButtonType.OK);
            alert.setHeaderText("Import quizu");
            alert.showAndWait();
            refreshQuizzes();
        });
    }

    /** Eksportuje pytania wybranego quizu do pliku CSV. */
    @FXML
    private void onExport() {
        QuizDTO quiz = selectedQuiz();
        FileChooser chooser = csvChooser("Eksportuj quiz do CSV");
        chooser.setInitialFileName(quiz.getTitle() + ".csv");
        File file = chooser.showSaveDialog(quizList.getScene().getWindow());
        if (file == null) {
            return;
        }
        fxTasks.run(busy, "Nie udało się wyeksportować quizu.", () -> quizService.exportCsv(quiz.getId(), file),
                count -> showStatus("Wyeksportowano " + count + " pytań do " + file.getName() + ".", false));
    }

    /** Wczytuje wybrane pytanie do formularza. */
    @FXML
    private void onEditQuestion() {
        QuizQuestionDTO question = questionTable.getSelectionModel().getSelectedItem();
        if (question == null) {
            return;
        }
        clearForm();
        editingId = question.getId();
        editing.set(true);
        questionArea.setText(question.getQuestionText());
        correctField.setText(question.getCorrectAnswer());
        List<TextField> wrongFields = List.of(wrong1Field, wrong2Field, wrong3Field);
        for (int i = 0; i < wrongFields.size(); i++) {
            wrongFields.get(i).setText(i < question.getWrongAnswers().size() ? question.getWrongAnswers().get(i) : "");
        }
        imagePreview.setImage(imageManager.loadImage(question.getImagePath()));
    }

    /** Usuwa wybrane pytanie po potwierdzeniu. */
    @FXML
    private void onDeleteQuestion() {
        QuizQuestionDTO question = questionTable.getSelectionModel().getSelectedItem();
        if (question == null || !confirm("Usunąć pytanie „"
                + RichTextFormatter.toPlainText(question.getQuestionText()) + "”?")) {
            return;
        }
        fxTasks.run(busy, "Nie udało się usunąć pytania.", () -> {
            quizService.deleteQuestion(question.getId());
            return null;
        }, done -> {
            if (editingId == question.getId()) {
                clearForm();
            }
            refreshQuestions();
            refreshQuizzes();
        });
    }

    /** Otacza zaznaczony fragment pytania znacznikami pogrubienia. */
    @FXML
    private void onBold() {
        RichTextFormatter.wrapSelection(questionArea, "b");
    }

    /** Otacza zaznaczony fragment pytania znacznikami pochylenia. */
    @FXML
    private void onItalic() {
        RichTextFormatter.wrapSelection(questionArea, "i");
    }

    /** Otacza zaznaczony fragment pytania znacznikami podkreślenia. */
    @FXML
    private void onUnderline() {
        RichTextFormatter.wrapSelection(questionArea, "u");
    }

    /** Wybór obrazka z dysku; plik jest kopiowany dopiero przy zapisie pytania. */
    @FXML
    private void onChooseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Wybierz obrazek");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Obrazy (png, jpg, gif, bmp)", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        File file = chooser.showOpenDialog(quizList.getScene().getWindow());
        if (file == null) {
            return;
        }
        Image image = new Image(file.toURI().toString());
        if (image.isError()) {
            showStatus("Nie udało się wczytać obrazka " + file.getName() + ".", true);
            return;
        }
        pendingImage = file;
        imageRemoved = false;
        imagePreview.setImage(image);
        showStatus("", false);
    }

    @FXML
    private void onRemoveImage() {
        pendingImage = null;
        imageRemoved = true;
        imagePreview.setImage(null);
    }

    /** Sprawdza formularz i zapisuje pytanie w tle. */
    @FXML
    private void onSave() {
        QuizDTO quiz = selectedQuiz();
        if (quiz == null) {
            return;
        }
        QuizQuestionDTO dto = new QuizQuestionDTO();
        dto.setId(editingId);
        dto.setQuizId(quiz.getId());
        dto.setQuestionText(questionArea.getText());
        dto.setCorrectAnswer(correctField.getText());
        for (TextField field : List.of(wrong1Field, wrong2Field, wrong3Field)) {
            if (!field.getText().isBlank()) {
                dto.getWrongAnswers().add(field.getText());
            }
        }
        markInvalid(questionArea, RichTextFormatter.toPlainText(questionArea.getText()).isBlank());
        markInvalid(correctField, correctField.getText().isBlank());
        markInvalid(wrong1Field, dto.getWrongAnswers().isEmpty());
        String problem = QuizValidator.validate(dto.getQuestionText(), dto.getCorrectAnswer(), dto.getWrongAnswers());
        if (problem != null) {
            showStatus(problem + ".", true);
            return;
        }

        File image = pendingImage;
        boolean removeImage = imageRemoved;
        fxTasks.run(busy, "Nie udało się zapisać pytania.", () -> quizService.saveQuestion(dto, image, removeImage),
                saved -> {
                    clearForm();
                    showStatus("Zapisano pytanie.", false);
                    refreshQuestions();
                    refreshQuizzes();
                });
    }

    @FXML
    private void onCancelEdit() {
        clearForm();
    }

    private QuizDTO selectedQuiz() {
        return quizList.getSelectionModel().getSelectedItem();
    }

    private void clearForm() {
        editingId = 0;
        editing.set(false);
        pendingImage = null;
        imageRemoved = false;
        questionArea.clear();
        correctField.clear();
        wrong1Field.clear();
        wrong2Field.clear();
        wrong3Field.clear();
        imagePreview.setImage(null);
        for (Node field : List.of(questionArea, correctField, wrong1Field, wrong2Field, wrong3Field)) {
            markInvalid(field, false);
        }
        showStatus("", false);
    }

    private static Optional<String> askForTitle(String header, String initial) {
        TextInputDialog dialog = new TextInputDialog(initial);
        dialog.setTitle("Quiz");
        dialog.setHeaderText(header);
        dialog.setContentText("Nazwa:");
        return dialog.showAndWait().map(String::strip).filter(title -> !title.isEmpty());
    }

    private static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    private static FileChooser csvChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Pliki CSV", "*.csv"));
        return chooser;
    }

    private void showStatus(String text, boolean error) {
        statusLabel.setText(text);
        statusLabel.getStyleClass().removeAll("status-error", "status-ok");
        statusLabel.getStyleClass().add(error ? "status-error" : "status-ok");
    }

    private static void markInvalid(Node field, boolean invalid) {
        field.getStyleClass().remove(INVALID);
        if (invalid) {
            field.getStyleClass().add(INVALID);
        }
    }
}
