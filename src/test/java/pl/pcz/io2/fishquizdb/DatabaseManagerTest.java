package pl.pcz.io2.fishquizdb;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.support.ConnectionSource;
import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.model.Flashcard;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSet;
import pl.pcz.io2.fishquizfrontend.model.FlashcardSetItem;
import pl.pcz.io2.fishquizfrontend.model.Quiz;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseManagerTest extends DbTestSupport {

    @Test
    void initGivesConnectionSourceAndCloseAllowsReinit() throws Exception {
        ConnectionSource first = DatabaseManager.getConnectionSource();
        assertNotNull(first);
        // init tworzy tabele, więc plik bazy już istnieje w katalogu tymczasowym
        assertTrue(Files.exists(tempDir.resolve("test.db")));

        DatabaseManager.close();
        DatabaseManager.init("jdbc:sqlite:" + tempDir.resolve("second.db"));

        ConnectionSource second = DatabaseManager.getConnectionSource();
        assertNotNull(second);
        assertNotSame(first, second);
    }

    @Test
    void initCreatesAllTablesOnEmptyDatabase() throws Exception {
        ConnectionSource source = DatabaseManager.getConnectionSource();

        assertTrue(DaoManager.createDao(source, Flashcard.class).isTableExists());
        assertTrue(DaoManager.createDao(source, FlashcardSet.class).isTableExists());
        assertTrue(DaoManager.createDao(source, FlashcardSetItem.class).isTableExists());
        assertTrue(DaoManager.createDao(source, Quiz.class).isTableExists());
        assertTrue(DaoManager.createDao(source, QuizQuestion.class).isTableExists());
    }

    @Test
    void secondInitIsIdempotentAndKeepsData() throws Exception {
        String url = "jdbc:sqlite:" + tempDir.resolve("test.db");
        ConnectionSource source = DatabaseManager.getConnectionSource();
        DaoManager.createDao(source, FlashcardSet.class).create(new FlashcardSet(0, "Angielski"));

        // Bez close(): nic się nie dzieje, to samo połączenie
        DatabaseManager.init(url);
        assertSame(source, DatabaseManager.getConnectionSource());

        // Po close(): tabele już istnieją, dane zostają
        DatabaseManager.close();
        DatabaseManager.init(url);
        Dao<FlashcardSet, Integer> setDao = DaoManager.createDao(DatabaseManager.getConnectionSource(), FlashcardSet.class);
        assertEquals(1, setDao.countOf());
        assertEquals("Angielski", setDao.queryForAll().get(0).getTitle());
    }

    @Test
    void initFailureThrowsAndAllowsRetry() {
        DatabaseManager.close();
        String badUrl = "jdbc:sqlite:" + tempDir.resolve("brak-katalogu").resolve("test.db");

        assertThrows(DataAccessException.class, () -> DatabaseManager.init(badUrl));

        // Po błędzie nie zostaje "pół-otwarte" połączenie, więc poprawny init działa
        DatabaseManager.init("jdbc:sqlite:" + tempDir.resolve("good.db"));
        assertTrue(Files.exists(tempDir.resolve("good.db")));
    }

    @Test
    void legacyQuizTablesBecomeFlashcardSets() throws Exception {
        DatabaseManager.close();
        String url = "jdbc:sqlite:" + tempDir.resolve("legacy.db");
        // Stary schemat: "quizy" były zestawami fiszek
        try (Connection connection = DriverManager.getConnection(url); Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE quizzes (id INTEGER PRIMARY KEY AUTOINCREMENT, title VARCHAR NOT NULL)");
            statement.execute("CREATE TABLE quiz_flashcards (id INTEGER PRIMARY KEY AUTOINCREMENT, quizId INTEGER NOT NULL,"
                    + " flashcardId INTEGER NOT NULL, orderIndex INTEGER)");
            statement.execute("INSERT INTO quizzes (title) VALUES ('Angielski')");
            statement.execute("INSERT INTO quiz_flashcards (quizId, flashcardId, orderIndex) VALUES (1, 5, 0)");
        }

        DatabaseManager.init(url);

        var source = DatabaseManager.getConnectionSource();
        assertEquals("Angielski", DaoManager.createDao(source, FlashcardSet.class).queryForAll().get(0).getTitle());
        FlashcardSetItem item = DaoManager.createDao(source, FlashcardSetItem.class).queryForAll().get(0);
        assertEquals(1, item.getSetId());
        assertEquals(5, item.getFlashcardId());
        assertEquals(0, DaoManager.createDao(source, Quiz.class).countOf());

        // Drugie otwarcie nie migruje ponownie
        DatabaseManager.close();
        DatabaseManager.init(url);
        assertEquals(1, DaoManager.createDao(DatabaseManager.getConnectionSource(), FlashcardSet.class).countOf());
    }
}
