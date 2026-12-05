package pl.pcz.io2.fishquizdb;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Miejsce danych aplikacji w systemie plików użytkownika: {@code ~/.fishquiz/} (baza, obrazy, kopie zapasowe).
 * Katalog można zmienić właściwością systemową {@code fishquiz.home} (np. w testach).
 */
public final class AppPaths {
    private static final Logger log = LoggerFactory.getLogger(AppPaths.class);

    /** Klasa narzędziowa (same metody statyczne), nie do tworzenia instancji. */
    private AppPaths() {
    }

    /** @return katalog danych aplikacji (jeszcze niekoniecznie istniejący) */
    public static Path dataDir() {
        String override = System.getProperty("fishquiz.home");
        return override != null && !override.isBlank()
                ? Path.of(override)
                : Path.of(System.getProperty("user.home"), ".fishquiz");
    }

    /** @return plik bazy SQLite */
    public static Path databaseFile() {
        return dataDir().resolve("database.db");
    }

    /** @return katalog kopii obrazów fiszek i pytań */
    public static Path imagesDir() {
        return dataDir().resolve("images");
    }

    /** @return katalog kopii zapasowych bazy */
    public static Path backupDir() {
        return dataDir().resolve("backups");
    }

    /**
     * Przenosi dane z dawnego położenia (katalog roboczy: {@code database.db} i {@code images/}) do katalogu danych,
     * ale tylko wtedy, gdy nowej bazy jeszcze nie ma. Oryginały zostają na miejscu (kopiujemy, nie przenosimy).
     * @param legacyDir dawny katalog roboczy
     * @param dataDir docelowy katalog danych
     * @return {@code true}, jeśli coś skopiowano
     * @throws UncheckedIOException gdy kopiowanie się nie uda
     */
    public static boolean migrateLegacyData(Path legacyDir, Path dataDir) {
        Path oldDb = legacyDir.resolve("database.db");
        Path newDb = dataDir.resolve("database.db");
        if (Files.exists(newDb) || !Files.isRegularFile(oldDb)) {
            return false;
        }
        try {
            Files.createDirectories(dataDir);
            Path oldImages = legacyDir.resolve("images");
            if (Files.isDirectory(oldImages)) {
                try (Stream<Path> files = Files.list(oldImages)) {
                    Path newImages = Files.createDirectories(dataDir.resolve("images"));
                    for (Path file : files.filter(Files::isRegularFile).toList()) {
                        Files.copy(file, newImages.resolve(file.getFileName()));
                    }
                }
            }
            // Baza na końcu: jej obecność oznacza zakończoną migrację
            Files.copy(oldDb, newDb);
            log.info("Skopiowano dane z {} do {}", legacyDir.toAbsolutePath(), dataDir);
            return true;
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się skopiować danych z " + legacyDir.toAbsolutePath(), e);
        }
    }
}
