package pl.pcz.io2.fishquizfrontend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.dao.QuizDAO;
import pl.pcz.io2.fishquizfrontend.dto.QuizDTO;
import pl.pcz.io2.fishquizfrontend.dto.QuizQuestionDTO;
import pl.pcz.io2.fishquizfrontend.mapper.QuizMapper;
import pl.pcz.io2.fishquizfrontend.mapper.QuizQuestionMapper;
import pl.pcz.io2.fishquizfrontend.model.Quiz;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.io.File;
import java.io.UncheckedIOException;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Quizy (zestawy pytań wielokrotnego wyboru): tworzenie, zmiana nazwy, usuwanie, pytania z obrazami
 * oraz import i eksport CSV. Bez JavaFX UI; metody blokują (baza, pliki), więc kontrolery wołają je przez FxTasks.
 */
public class QuizService {
    private static final Logger log = LoggerFactory.getLogger(QuizService.class);
    private static final Comparator<String> POLISH_ORDER = Collator.getInstance(Locale.of("pl", "PL"))::compare;

    private final QuizDAO quizDAO;
    private final ImageManager imageManager;
    private final QuizCsvService csvService;
    private final ActionLogger actionLogger;

    /**
     * Serwis na podanych zależnościach (w aplikacji tworzy go {@link pl.pcz.io2.fishquizfrontend.AppContext}).
     * @param quizDAO dostęp do quizów i pytań
     * @param imageManager pliki obrazów pytań
     * @param csvService format CSV (import i eksport)
     * @param actionLogger log akcji użytkownika
     */
    public QuizService(QuizDAO quizDAO, ImageManager imageManager, QuizCsvService csvService,
                       ActionLogger actionLogger) {
        this.quizDAO = quizDAO;
        this.imageManager = imageManager;
        this.csvService = csvService;
        this.actionLogger = actionLogger;
    }

    /**
     * Quizy alfabetycznie po nazwie, z liczbą pytań.
     * @return quizy posortowane wg polskiego alfabetu
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public List<QuizDTO> findAll() {
        return quizDAO.findAll().stream()
                .map(quiz -> QuizMapper.toDto(quiz, quizDAO.getQuestions(quiz.getId()).size()))
                .sorted(Comparator.comparing(QuizDTO::getTitle, POLISH_ORDER))
                .toList();
    }

    /**
     * Tworzy nowy, pusty quiz.
     * @param title nazwa (białe znaki na brzegach są obcinane)
     * @return zapisany quiz z nadanym id
     * @throws IllegalArgumentException gdy nazwa jest pusta
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public QuizDTO create(String title) {
        Quiz quiz = new Quiz(0, requireTitle(title));
        quizDAO.create(quiz);
        actionLogger.logAction("CREATE_QUIZ", describe(quiz));
        return QuizMapper.toDto(quiz, 0);
    }

    /**
     * Zmienia nazwę quizu.
     * @param id identyfikator quizu
     * @param title nowa nazwa (białe znaki na brzegach są obcinane)
     * @throws IllegalArgumentException gdy nazwa jest pusta
     * @throws DataAccessException gdy zapis się nie uda albo quiz został w międzyczasie usunięty
     */
    public void rename(int id, String title) {
        String newTitle = requireTitle(title);
        Quiz quiz = quizDAO.read(id).orElseThrow(() -> new DataAccessException("Quiz został w międzyczasie usunięty"));
        quiz.setTitle(newTitle);
        quizDAO.update(quiz);
        actionLogger.logAction("RENAME_QUIZ", describe(quiz));
    }

    /**
     * Usuwa quiz, jego pytania i ich obrazy.
     * @param id identyfikator quizu
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public void delete(int id) {
        List<QuizQuestion> questions = quizDAO.getQuestions(id);
        quizDAO.delete(id);
        questions.forEach(question -> deleteImageQuietly(question.getImagePath()));
        actionLogger.logAction("DELETE_QUIZ", "#" + id + ", pytań: " + questions.size());
    }

    /**
     * Pytania quizu w kolejności dodania.
     * @param quizId id quizu
     * @return pytania jako DTO
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public List<QuizQuestionDTO> questions(int quizId) {
        return quizDAO.getQuestions(quizId).stream().map(QuizQuestionMapper::toDto).toList();
    }

    /**
     * Zapis z formularza. {@code dto.getId() == 0} → nowe pytanie w quizie {@code dto.getQuizId()},
     * inaczej edycja istniejącego (stan powtórek zostaje). Poprzedni plik obrazu jest kasowany po udanym zapisie.
     * @param dto dane z formularza
     * @param newImage nowo wybrany plik obrazu albo {@code null}
     * @param removeImage {@code true}, gdy użytkownik usunął obrazek
     * @return zapisane pytanie (z nadanym id)
     * @throws IllegalArgumentException gdy pytanie jest niepoprawne ({@link QuizValidator}) albo format obrazu jest nieobsługiwany
     * @throws DataAccessException gdy zapis się nie uda albo quiz lub pytanie zostały w międzyczasie usunięte
     * @throws UncheckedIOException gdy nie udało się skopiować obrazu
     */
    public QuizQuestion saveQuestion(QuizQuestionDTO dto, File newImage, boolean removeImage) {
        String problem = QuizValidator.validate(dto.getQuestionText(), dto.getCorrectAnswer(), dto.getWrongAnswers());
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        QuizQuestionDTO values = new QuizQuestionDTO();
        values.setId(dto.getId());
        values.setQuizId(dto.getQuizId());
        values.setQuestionText(dto.getQuestionText().strip());
        values.setCorrectAnswer(dto.getCorrectAnswer().strip());
        dto.getWrongAnswers().stream().filter(answer -> !answer.isBlank()).map(String::strip)
                .forEach(values.getWrongAnswers()::add);

        String newPath = newImage != null ? imageManager.saveImage(newImage) : null;
        try {
            if (values.getId() == 0) {
                quizDAO.read(values.getQuizId())
                        .orElseThrow(() -> new DataAccessException("Quiz został w międzyczasie usunięty"));
                values.setImagePath(newPath);
                QuizQuestion question = new QuizQuestion();
                question.setQuizId(values.getQuizId());
                QuizQuestionMapper.updateModel(values, question);
                quizDAO.createQuestion(question);
                actionLogger.logAction("CREATE_QUESTION", describe(question));
                return question;
            }

            // Świeży odczyt: rozwiązywanie quizu mogło w międzyczasie zmienić stan powtórek tego pytania
            QuizQuestion question = quizDAO.readQuestion(values.getId())
                    .orElseThrow(() -> new DataAccessException("Pytanie zostało w międzyczasie usunięte"));
            String oldPath = question.getImagePath();
            values.setImagePath(newPath != null ? newPath : removeImage ? null : oldPath);
            QuizQuestionMapper.updateModel(values, question);
            quizDAO.updateQuestion(question);
            actionLogger.logAction("UPDATE_QUESTION", describe(question));
            if (oldPath != null && !oldPath.equals(question.getImagePath())) {
                deleteImageQuietly(oldPath);
            }
            return question;
        } catch (RuntimeException e) {
            // Zapis się nie udał: nie zostawiamy osieroconej kopii nowego obrazu
            deleteImageQuietly(newPath);
            throw e;
        }
    }

    /**
     * Usuwa pytanie i jego obraz.
     * @param id identyfikator pytania
     * @throws DataAccessException gdy operacja na bazie się nie uda
     */
    public void deleteQuestion(int id) {
        quizDAO.readQuestion(id).ifPresent(question -> {
            quizDAO.deleteQuestion(id);
            deleteImageQuietly(question.getImagePath());
            actionLogger.logAction("DELETE_QUESTION", describe(question));
        });
    }

    /**
     * Import CSV: tworzy nowy quiz o nazwie pliku (bez {@code .csv}) i zapisuje w nim poprawne wiersze
     * w jednej transakcji; pominięte wiersze są w wyniku. Gdy nie ma żadnego poprawnego wiersza, quiz nie powstaje.
     * @param file plik CSV
     * @return utworzony quiz (albo {@code null}, gdy nic nie zaimportowano) i opisy pominiętych wierszy
     * @throws UncheckedIOException gdy nie udało się odczytać pliku
     * @throws DataAccessException gdy zapis w bazie się nie uda (obrazy z pliku są usuwane)
     */
    public ImportOutcome importCsv(File file) {
        QuizCsvService.ImportResult result = csvService.importFromCsv(file);
        if (result.questions().isEmpty()) {
            return new ImportOutcome(null, 0, result.skippedRows());
        }
        Quiz quiz = new Quiz(0, titleFromFile(file));
        try {
            quizDAO.create(quiz);
            result.questions().forEach(question -> question.setQuizId(quiz.getId()));
            quizDAO.createQuestions(result.questions());
        } catch (RuntimeException e) {
            // Zapis się nie udał: sprzątamy obrazy i pusty quiz
            result.savedImages().forEach(this::deleteImageQuietly);
            if (quiz.getId() != 0) {
                quizDAO.delete(quiz.getId());
            }
            throw e;
        }
        actionLogger.logAction("IMPORT_QUIZ", file.getName() + ": zaimportowano " + result.questions().size()
                + ", pominięto " + result.skippedRows().size());
        return new ImportOutcome(QuizMapper.toDto(quiz, result.questions().size()), result.questions().size(),
                result.skippedRows());
    }

    /**
     * Eksportuje wszystkie pytania quizu (z obrazami w Base64) do pliku CSV.
     * @param quizId id quizu
     * @param file plik docelowy (nadpisywany)
     * @return liczba wyeksportowanych pytań
     * @throws UncheckedIOException gdy nie udało się zapisać pliku
     * @throws DataAccessException gdy odczyt z bazy się nie uda
     */
    public int exportCsv(int quizId, File file) {
        List<QuizQuestion> questions = quizDAO.getQuestions(quizId);
        csvService.exportToCsv(questions, file);
        actionLogger.logAction("EXPORT_QUIZ", "#" + quizId + " → " + file.getName() + ": " + questions.size() + " pytań");
        return questions.size();
    }

    /**
     * Wynik importu quizu z CSV.
     * @param quiz utworzony quiz albo {@code null}, gdy plik nie zawierał poprawnych wierszy
     * @param imported liczba zaimportowanych pytań
     * @param skippedRows opisy pominiętych wierszy
     */
    public record ImportOutcome(QuizDTO quiz, int imported, List<String> skippedRows) {}

    private void deleteImageQuietly(String path) {
        try {
            imageManager.deleteImage(path);
        } catch (UncheckedIOException e) {
            log.warn("Nie udało się usunąć pliku obrazu {}", path, e);
        }
    }

    private static String titleFromFile(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        String title = dot > 0 ? name.substring(0, dot) : name;
        return title.isBlank() ? "Zaimportowany quiz" : title.strip();
    }

    private static String requireTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Nazwa quizu jest wymagana");
        }
        return title.strip();
    }

    private static String describe(Quiz quiz) {
        return "#" + quiz.getId() + " " + quiz.getTitle();
    }

    private static String describe(QuizQuestion question) {
        return "#" + question.getId() + " (quiz #" + question.getQuizId() + ") " + question.getQuestionText();
    }
}
