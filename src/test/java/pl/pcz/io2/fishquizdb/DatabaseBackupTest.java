package pl.pcz.io2.fishquizdb;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testy kopii zapasowych bazy i przenoszenia danych ze starego położenia. */
class DatabaseBackupTest {
    @TempDir
    Path tempDir;

    private static Clock day(int dayOfMonth) {
        return Clock.fixed(LocalDate.of(2026, 12, dayOfMonth).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    }

    private List<String> backupNames(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void firstRunWithoutDatabaseDoesNothing() {
        assertNull(DatabaseBackup.backupIfNeeded(tempDir.resolve("brak.db"), tempDir.resolve("kopie"), day(1), 3));
        assertFalse(Files.exists(tempDir.resolve("kopie")));
    }

    @Test
    void copiesDatabaseOncePerDay() throws IOException {
        Path db = tempDir.resolve("database.db");
        Path dir = tempDir.resolve("kopie");
        Files.write(db, new byte[]{1, 2, 3});

        Path first = DatabaseBackup.backupIfNeeded(db, dir, day(5), 3);
        Files.write(db, new byte[]{9, 9});
        Path second = DatabaseBackup.backupIfNeeded(db, dir, day(5), 3);

        assertEquals("database-2026-12-05.db", first.getFileName().toString());
        assertNull(second);
        // Druga kopia z tego samego dnia nie nadpisuje pierwszej, dobrej kopii
        assertArrayEquals(new byte[]{1, 2, 3}, Files.readAllBytes(first));
    }

    @Test
    void keepsOnlyNewestBackups() throws IOException {
        Path db = tempDir.resolve("database.db");
        Path dir = tempDir.resolve("kopie");
        Files.write(db, new byte[]{1});

        for (int d = 1; d <= 5; d++) {
            DatabaseBackup.backupIfNeeded(db, dir, day(d), 3);
        }

        assertEquals(List.of("database-2026-12-03.db", "database-2026-12-04.db", "database-2026-12-05.db"),
                backupNames(dir));
    }

    @Test
    void migrationCopiesLegacyDatabaseAndImagesWithoutRemovingOriginals() throws IOException {
        Path legacy = Files.createDirectories(tempDir.resolve("stary"));
        Files.write(legacy.resolve("database.db"), new byte[]{7});
        Files.createDirectories(legacy.resolve("images"));
        Files.write(legacy.resolve("images/a.png"), new byte[]{8});
        Path data = tempDir.resolve("dane");

        assertTrue(AppPaths.migrateLegacyData(legacy, data));

        assertArrayEquals(new byte[]{7}, Files.readAllBytes(data.resolve("database.db")));
        assertArrayEquals(new byte[]{8}, Files.readAllBytes(data.resolve("images/a.png")));
        assertTrue(Files.exists(legacy.resolve("database.db")));
    }

    @Test
    void migrationNeverOverwritesExistingData() throws IOException {
        Path legacy = Files.createDirectories(tempDir.resolve("stary"));
        Files.write(legacy.resolve("database.db"), new byte[]{7});
        Path data = Files.createDirectories(tempDir.resolve("dane"));
        Files.write(data.resolve("database.db"), new byte[]{1});

        assertFalse(AppPaths.migrateLegacyData(legacy, data));

        assertArrayEquals(new byte[]{1}, Files.readAllBytes(data.resolve("database.db")));
    }
}
