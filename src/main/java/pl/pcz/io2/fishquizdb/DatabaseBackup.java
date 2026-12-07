package pl.pcz.io2.fishquizdb;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

/**
 * Kopie zapasowe pliku bazy (ryzyko „utrata danych” z karty projektu): najwyżej jedna kopia na dobę,
 * wykonywana przy starcie aplikacji, przed otwarciem bazy (plik nie jest wtedy używany).
 * Starsze kopie ponad limit są usuwane.
 */
public final class DatabaseBackup {
    private static final Logger log = LoggerFactory.getLogger(DatabaseBackup.class);
    private static final String PREFIX = "database-";
    private static final String SUFFIX = ".db";

    /** Klasa narzędziowa (same metody statyczne), nie do tworzenia instancji. */
    private DatabaseBackup() {
    }

    /**
     * Kopiuje bazę do {@code database-RRRR-MM-DD.db}, jeśli z dzisiaj jeszcze nie ma kopii, i przycina stare.
     * @param databaseFile plik bazy; gdy nie istnieje (pierwsze uruchomienie), nic się nie dzieje
     * @param backupDir katalog kopii (tworzony w razie potrzeby)
     * @param clock zegar wyznaczający dzisiejszą datę
     * @param keep ile najnowszych kopii zachować (co najmniej 1)
     * @return plik nowej kopii albo {@code null}, gdy nic nie skopiowano
     * @throws UncheckedIOException gdy kopiowanie się nie uda
     */
    public static Path backupIfNeeded(Path databaseFile, Path backupDir, Clock clock, int keep) {
        if (!Files.isRegularFile(databaseFile)) {
            return null;
        }
        Path target = backupDir.resolve(PREFIX + LocalDate.now(clock) + SUFFIX);
        try {
            Files.createDirectories(backupDir);
            Path created = null;
            if (!Files.exists(target)) {
                Files.copy(databaseFile, target);
                created = target;
                log.info("Utworzono kopię zapasową bazy: {}", target);
            }
            prune(backupDir, Math.max(1, keep));
            return created;
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się wykonać kopii zapasowej bazy do " + backupDir, e);
        }
    }

    // Nazwy zawierają datę ISO, więc sortowanie alfabetyczne = chronologiczne
    private static void prune(Path backupDir, int keep) throws IOException {
        List<Path> backups;
        try (Stream<Path> files = Files.list(backupDir)) {
            backups = files.filter(file -> file.getFileName().toString().startsWith(PREFIX)
                            && file.getFileName().toString().endsWith(SUFFIX))
                    .sorted()
                    .toList();
        }
        for (Path old : backups.subList(0, Math.max(0, backups.size() - keep))) {
            Files.delete(old);
        }
    }
}
