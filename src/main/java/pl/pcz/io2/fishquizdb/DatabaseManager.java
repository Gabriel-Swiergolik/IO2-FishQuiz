package pl.pcz.io2.fishquizdb;

import com.j256.ormlite.jdbc.JdbcConnectionSource;
import com.j256.ormlite.support.ConnectionSource;
import com.j256.ormlite.support.DatabaseConnection;
import com.j256.ormlite.table.TableUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSetItem;
import pl.pcz.io2.fishquizfrontend.model.Quiz;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.io.IOException;
import java.nio.file.Files;
import java.sql.SQLException;

/**
 * Statyczny punkt dostępu do połączenia z bazą SQLite (ORMLite {@code ConnectionSource}).
 *
 * <p>Przy otwarciu tworzy brakujące tabele dla {@link Flashcard}, {@link FlashcardSet}, {@link FlashcardSetItem}, {@link Quiz}
 * i {@link QuizQuestion}; starsze bazy (gdzie "quizy" były zestawami fiszek) przenosi na nowe nazwy tabel.
 * Połączenie jest jedno na całą aplikację; {@link #close()} je zamyka i pozwala otworzyć inne.
 */
public final class DatabaseManager {
    private static final Logger log = LoggerFactory.getLogger(DatabaseManager.class);
    private static ConnectionSource connectionSource;

    /** Klasa narzędziowa (same metody statyczne), nie do tworzenia instancji. */
    private DatabaseManager(){
    }

    /**
     * Otwiera domyślną bazę {@code ~/.fishquiz/database.db} (katalog jest tworzony, gdy go brak, zob. {@link AppPaths}).
     * @throws DataAccessException gdy nie udało się otworzyć bazy lub utworzyć tabel
     */
    public static void init(){
        try {
            Files.createDirectories(AppPaths.dataDir());
        } catch (IOException e) {
            throw new DataAccessException("Nie udało się utworzyć katalogu danych " + AppPaths.dataDir(), e);
        }
        init("jdbc:sqlite:" + AppPaths.databaseFile());
    }

    /**
     * Otwiera bazę o podanym adresie JDBC (np. plik tymczasowy w testach).
     * Nie robi nic, jeśli połączenie jest już otwarte; wtedy najpierw trzeba wywołać {@link #close()}.
     * Przy błędzie zostawia stan "bez połączenia", żeby można było spróbować ponownie.
     * @param databaseUrl adres JDBC, np. {@code jdbc:sqlite:database.db}
     * @throws DataAccessException gdy nie udało się otworzyć bazy lub utworzyć tabel
     */
    public static void init(String databaseUrl){
        if (connectionSource != null){
            return;
        }
        try{
            connectionSource = new JdbcConnectionSource(databaseUrl);
            migrateLegacyTables(connectionSource);
            createTables(connectionSource);
            log.info("Połączono z bazą danych: {}", new java.io.File(databaseUrl.replace("jdbc:sqlite:", "")).getAbsolutePath());
        }catch (SQLException e){
            log.error("Błąd połączenia z bazą danych {}", databaseUrl, e);
            if (connectionSource != null){
                connectionSource.closeQuietly();
                connectionSource = null;
            }
            throw new DataAccessException("Nie udało się otworzyć bazy danych: " + databaseUrl, e);
        }
    }

    /**
     * Starsze wersje nazywały zestawy fiszek "quizami" (tabele {@code quizzes} i {@code quiz_flashcards}).
     * Rozpoznajemy je po tabeli {@code quiz_flashcards} i zmieniamy nazwy, żeby dane zestawów przetrwały,
     * a nazwa {@code quizzes} była wolna dla prawdziwych quizów.
     * @param source źródło połączeń ORMLite
     * @throws SQLException gdy zapytanie lub zmiana nazwy tabeli się nie powiodły
     */
    private static void migrateLegacyTables(ConnectionSource source) throws SQLException {
        DatabaseConnection connection = source.getReadWriteConnection(null);
        try {
            long legacy = connection.queryForLong(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'quiz_flashcards'");
            if (legacy == 0) {
                return;
            }
            connection.executeStatement("ALTER TABLE quiz_flashcards RENAME TO flashcard_set_items", -1);
            connection.executeStatement("ALTER TABLE flashcard_set_items RENAME COLUMN quizId TO setId", -1);
            connection.executeStatement("ALTER TABLE quizzes RENAME TO flashcard_sets", -1);
            log.info("Przeniesiono zestawy fiszek ze starych tabel quizzes/quiz_flashcards");
        } finally {
            source.releaseConnection(connection);
        }
    }

    /**
     * Tworzy brakujące tabele; istniejące (i ich dane) zostają bez zmian.
     * @param source źródło połączeń ORMLite
     * @throws SQLException gdy utworzenie którejś tabeli się nie powiodło
     */
    private static void createTables(ConnectionSource source) throws SQLException {
        TableUtils.createTableIfNotExists(source, Flashcard.class);
        TableUtils.createTableIfNotExists(source, FlashcardSet.class);
        TableUtils.createTableIfNotExists(source, FlashcardSetItem.class);
        TableUtils.createTableIfNotExists(source, Quiz.class);
        TableUtils.createTableIfNotExists(source, QuizQuestion.class);
    }

    /**
     * Zwraca bieżące połączenie; jeśli go nie ma, otwiera domyślną bazę ({@link #init()}).
     * @return źródło połączeń ORMLite używane przez DAO
     * @throws DataAccessException gdy trzeba było otworzyć bazę i się nie udało
     */
    public static ConnectionSource getConnectionSource(){
        if (connectionSource == null){
            init();
        }
        return connectionSource;
    }

    /**
     * Zamyka połączenie, jeśli jest otwarte. Błąd zamknięcia trafia tylko do logu.
     * Po wywołaniu można ponownie wywołać {@link #init()} (np. z innym plikiem).
     */
    public static void close(){
        if (connectionSource != null){
            try{
                connectionSource.close();
                log.info("Zamknięto połączenie z bazą danych");
            } catch (Exception e){
                log.error("Błąd podczas zamykania połączenia z bazą danych", e);
            } finally {
                // Reset, żeby można było ponownie wywołać init() (np. w kolejnym teście)
                connectionSource = null;
            }
        }
    }

    /**
     * Tworzy plik {@code database.db} z tabelami w katalogu roboczym i zamyka połączenie.
     * @param args nieużywane
     */
    public static void main(String[] args){
        init();
        close();

    }
}
