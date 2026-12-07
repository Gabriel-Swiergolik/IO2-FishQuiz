package pl.pcz.io2.fishquizfrontend;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.pcz.io2.fishquizdb.AppPaths;
import pl.pcz.io2.fishquizdb.DatabaseBackup;
import pl.pcz.io2.fishquizdb.DatabaseManager;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.util.ErrorDialogs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.Clock;

/** Aplikacja JavaFX: otwiera bazę, tworzy {@link AppContext} i pokazuje główne okno (main-view.fxml). */
public class FishQuizApp extends Application {
    private static final Logger log = LoggerFactory.getLogger(FishQuizApp.class);
    /** Ile dobowych kopii zapasowych bazy zachować. */
    private static final int BACKUPS_KEPT = 7;
    /** Najmniejsza szerokość okna w pikselach. */
    private static final double MIN_WINDOW_WIDTH = 760;
    /** Najmniejsza wysokość okna w pikselach. */
    private static final double MIN_WINDOW_HEIGHT = 560;

    private AppContext context;

    /**
     * Otwiera bazę i pokazuje główne okno. Gdy bazy nie da się otworzyć, pokazuje błąd i zamyka aplikację.
     * @param primaryStage główne okno
     * @throws IOException gdy nie udało się wczytać main-view.fxml
     */
    @Override
    public void start(Stage primaryStage) throws IOException {
        ErrorDialogs.installUncaughtExceptionHandler();

        prepareData();

        // Baza w start(), a nie w init(): Alert musi być pokazany w wątku JavaFX
        try {
            DatabaseManager.init();
            context = new AppContext();
        } catch (DataAccessException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Błąd bazy danych");
            alert.setHeaderText("Nie udało się otworzyć lokalnej bazy danych.");
            alert.setContentText("Aplikacja zostanie zamknięta.\n\n" + e.getMessage());
            alert.showAndWait();
            Platform.exit();
            return;
        }

        // Fabryka przechodzi też na pliki z fx:include, więc wszystkie kontrolery dostają zależności z AppContext
        FXMLLoader loader = new FXMLLoader(FishQuizApp.class.getResource("main-view.fxml"));
        loader.setControllerFactory(context.controllerFactory());
        Parent root = loader.load();

        Scene scene = new Scene(root, 800, 600);
        // Poniżej tego rozmiaru zakładki z tabelami przestają być czytelne
        primaryStage.setMinWidth(MIN_WINDOW_WIDTH);
        primaryStage.setMinHeight(MIN_WINDOW_HEIGHT);
        primaryStage.setTitle("System Fiszek - Zespół IO_2");
        try (InputStream iconStream = FishQuizApp.class.getResourceAsStream("icon.png")) {
            if (iconStream != null) {
                primaryStage.getIcons().add(new Image(iconStream));
            }
        }
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    /**
     * Przed otwarciem bazy: kopiuje dane ze starego położenia (katalog roboczy), jeśli to pierwsze uruchomienie
     * w nowym katalogu, i robi dobową kopię zapasową. Błąd tych kroków jest tylko logowany, bo nie powinien
     * blokować nauki.
     */
    private static void prepareData() {
        try {
            AppPaths.migrateLegacyData(Path.of("").toAbsolutePath(), AppPaths.dataDir());
            DatabaseBackup.backupIfNeeded(AppPaths.databaseFile(), AppPaths.backupDir(), Clock.systemDefaultZone(), BACKUPS_KEPT);
        } catch (RuntimeException e) {
            log.error("Nie udało się przygotować danych aplikacji (migracja lub kopia zapasowa)", e);
        }
    }

    /** Kończy zadania w tle, a potem zamyka bazę. */
    @Override
    public void stop() {
        // Najpierw dokończ zapisy w tle, potem zamknij bazę
        if (context != null) {
            context.shutdown();
        }
        DatabaseManager.close();
    }

    /**
     * Uruchamia aplikację JavaFX ({@code Application.launch}).
     * @param args argumenty wiersza poleceń
     */
    public static void main(String[] args) {
        launch(args);
    }
}
