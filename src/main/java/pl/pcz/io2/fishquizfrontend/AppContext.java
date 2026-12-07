package pl.pcz.io2.fishquizfrontend;

import javafx.util.Callback;
import pl.pcz.io2.fishquizfrontend.controller.FlashcardController;
import pl.pcz.io2.fishquizfrontend.controller.FlashcardListController;
import pl.pcz.io2.fishquizfrontend.controller.HomeController;
import pl.pcz.io2.fishquizfrontend.controller.QuizManagerController;
import pl.pcz.io2.fishquizfrontend.controller.QuizSolveController;
import pl.pcz.io2.fishquizfrontend.controller.ReviewController;
import pl.pcz.io2.fishquizfrontend.controller.FlashcardSetsController;
import pl.pcz.io2.fishquizfrontend.dao.FlashcardDAO;
import pl.pcz.io2.fishquizfrontend.dao.FlashcardSetDAO;
import pl.pcz.io2.fishquizfrontend.dao.QuizDAO;
import pl.pcz.io2.fishquizfrontend.dao.impl.FlashcardDAOImpl;
import pl.pcz.io2.fishquizfrontend.dao.impl.FlashcardSetDAOImpl;
import pl.pcz.io2.fishquizfrontend.dao.impl.QuizDAOImpl;
import pl.pcz.io2.fishquizfrontend.service.ActionLogger;
import pl.pcz.io2.fishquizfrontend.service.CsvImportExportService;
import pl.pcz.io2.fishquizfrontend.service.FlashcardService;
import pl.pcz.io2.fishquizfrontend.service.ImageManager;
import pl.pcz.io2.fishquizfrontend.service.QuizCsvService;
import pl.pcz.io2.fishquizfrontend.service.QuizService;
import pl.pcz.io2.fishquizfrontend.service.QuizSession;
import pl.pcz.io2.fishquizfrontend.service.ReviewSession;
import pl.pcz.io2.fishquizfrontend.service.FlashcardSetService;
import pl.pcz.io2.fishquizfrontend.service.SpacedRepetitionService;
import pl.pcz.io2.fishquizfrontend.util.FxTasks;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Jedno miejsce, w którym powstają DAO i serwisy (po jednym egzemplarzu na aplikację).
 * Kontrolery dostają je przez konstruktor z fabryki podpiętej do FXMLLoader.
 * Tworzyć po DatabaseManager.init(); przy błędzie przygotowania DAO konstruktor rzuca DataAccessException.
 */
public class AppContext {
    private final FlashcardDAO flashcardDAO = new FlashcardDAOImpl();
    private final FlashcardSetDAO setDAO = new FlashcardSetDAOImpl();
    private final SpacedRepetitionService spacedRepetitionService = new SpacedRepetitionService();
    private final ImageManager imageManager = new ImageManager();
    private final CsvImportExportService csvService = new CsvImportExportService(imageManager);
    private final ActionLogger actionLogger = new ActionLogger();
    private final FlashcardService flashcardService = new FlashcardService(flashcardDAO, imageManager, csvService, actionLogger);
    private final FlashcardSetService flashcardSetService = new FlashcardSetService(setDAO, actionLogger);
    private final QuizDAO quizDAO = new QuizDAOImpl();
    private final QuizCsvService quizCsvService = new QuizCsvService(imageManager);
    private final QuizService quizService = new QuizService(quizDAO, imageManager, quizCsvService, actionLogger);
    private final FxTasks fxTasks = new FxTasks();

    private final Map<Class<?>, Supplier<Object>> controllers = Map.of(
            HomeController.class, HomeController::new,
            FlashcardController.class, () -> new FlashcardController(flashcardService, imageManager, fxTasks),
            FlashcardListController.class, () -> new FlashcardListController(flashcardService, fxTasks),
            ReviewController.class, () -> new ReviewController(
                    new ReviewSession(flashcardDAO, setDAO, spacedRepetitionService, actionLogger),
                    flashcardSetService, imageManager, fxTasks, controllerFactory()),
            FlashcardSetsController.class, () -> new FlashcardSetsController(flashcardSetService, flashcardService, fxTasks),
            QuizManagerController.class, () -> new QuizManagerController(quizService, imageManager, fxTasks),
            QuizSolveController.class, () -> new QuizSolveController(
                    new QuizSession(quizDAO, spacedRepetitionService, actionLogger), quizService, imageManager, fxTasks)
    );

    /**
     * Fabryka kontrolerów dla {@code FXMLLoader.setControllerFactory}; działa też dla plików z fx:include.
     * Każde wywołanie fabryki tworzy nowy kontroler.
     * @return fabryka tworząca kontroler danej klasy z zależnościami z tego kontekstu
     * @throws IllegalArgumentException (przy wywołaniu fabryki) dla nieznanej klasy kontrolera
     */
    public Callback<Class<?>, Object> controllerFactory() {
        return type -> {
            Supplier<Object> supplier = controllers.get(type);
            if (supplier == null) {
                throw new IllegalArgumentException("Nieznany kontroler: " + type.getName());
            }
            return supplier.get();
        };
    }

    /**
     * Kończy zadania w tle ({@link pl.pcz.io2.fishquizfrontend.util.FxTasks#shutdown()}); wołać przed zamknięciem bazy.
     */
    public void shutdown() {
        fxTasks.shutdown();
    }
}
