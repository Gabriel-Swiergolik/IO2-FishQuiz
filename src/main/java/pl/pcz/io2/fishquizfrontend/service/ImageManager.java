package pl.pcz.io2.fishquizfrontend.service;

import javafx.scene.image.Image;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Obrazy fiszek kopiujemy do własnego katalogu, żeby nie zależeć od miejsca oryginału.
 * W bazie zapisujemy ścieżkę względną (samą nazwę pliku w katalogu obrazów).
 * Przed zapisem sprawdzamy zawartość (nagłówek musi być rozpoznawanym obrazem, najwyżej 20 MB), nie tylko rozszerzenie.
 */
public class ImageManager {
    /** Formaty, które JavaFX potrafi wyświetlić. */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "bmp");
    private static final int MAX_BYTES = 20 * 1024 * 1024;

    private final Path imagesDir;

    /** Domyślnie {@code ~/.fishquiz/images} (obok bazy, zob. {@code AppPaths}). */
    public ImageManager() {
        this(pl.pcz.io2.fishquizdb.AppPaths.imagesDir());
    }

    /**
     * Menedżer z własnym katalogiem obrazów (np. tymczasowym w testach).
     * @param imagesDir katalog obrazów; tworzony przy pierwszym zapisie
     */
    public ImageManager(Path imagesDir) {
        this.imagesDir = imagesDir;
    }

    /**
     * Kopiuje plik pod unikalną nazwą (UUID + rozszerzenie) i zwraca ścieżkę względną.
     * @param sourceFile plik wybrany przez użytkownika
     * @return nazwa nowego pliku w katalogu obrazów
     * @throws IllegalArgumentException gdy rozszerzenie nie jest jednym z: png, jpg, jpeg, gif, bmp,
     *         plik jest za duży albo jego zawartość nie jest rozpoznawanym obrazem
     * @throws java.io.UncheckedIOException gdy odczyt lub kopiowanie się nie uda
     */
    public String saveImage(File sourceFile) {
        checkedExtension(sourceFile.getName());
        byte[] data;
        try {
            if (Files.size(sourceFile.toPath()) > MAX_BYTES) {
                throw new IllegalArgumentException("Obraz jest za duży (najwyżej 20 MB): " + sourceFile.getName());
            }
            data = Files.readAllBytes(sourceFile.toPath());
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się odczytać obrazu " + sourceFile, e);
        }
        return saveImage(data, sourceFile.getName());
    }

    /**
     * Zapisuje bajty obrazu (np. z importu CSV) pod unikalną nazwą; rozszerzenie bierzemy z originalName.
     * @param data zawartość pliku obrazu
     * @param originalName nazwa, z której brane jest rozszerzenie
     * @return nazwa nowego pliku w katalogu obrazów
     * @throws IllegalArgumentException gdy rozszerzenie nie jest jednym z: png, jpg, jpeg, gif, bmp,
     *         dane są za duże albo nie są rozpoznawanym obrazem
     * @throws java.io.UncheckedIOException gdy zapis się nie uda
     */
    public String saveImage(byte[] data, String originalName) {
        String fileName = UUID.randomUUID() + "." + checkedExtension(originalName);
        requireImage(data, originalName);
        try {
            Files.createDirectories(imagesDir);
            Files.write(imagesDir.resolve(fileName), data);
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się zapisać obrazu " + fileName, e);
        }
        return fileName;
    }

    /**
     * Ścieżkę liczymy od katalogu obrazów; wynik nigdy nie wychodzi poza ten katalog, więc spreparowana
     * wartość (np. z pliku CSV) typu {@code ../../plik} albo ścieżka bezwzględna nie dosięgnie cudzych plików.
     * @param path nazwa pliku zapisana w fiszce
     * @return ścieżka do pliku na dysku
     * @throws IllegalArgumentException gdy ścieżka wskazuje poza katalog obrazów
     */
    public Path resolvePath(String path) {
        Path base = imagesDir.toAbsolutePath().normalize();
        Path resolved;
        try {
            resolved = base.resolve(path).normalize();
        } catch (java.nio.file.InvalidPathException e) {
            throw new IllegalArgumentException("Niepoprawna nazwa pliku obrazu: " + path, e);
        }
        if (!resolved.startsWith(base) || resolved.equals(base)) {
            throw new IllegalArgumentException("Nazwa obrazu wskazuje poza katalog obrazów: " + path);
        }
        return resolved;
    }

    /**
     * Sprawdza, czy wartość jest zwykłą nazwą pliku w katalogu obrazów (bez katalogów i {@code ..}).
     * @param path nazwa pliku, np. z kolumny {@code imagePath} importowanego CSV
     * @return {@code true}, gdy {@link #resolvePath} nie wyjdzie poza katalog obrazów
     */
    public boolean isSafeName(String path) {
        try {
            return resolvePath(path).getParent().equals(imagesDir.toAbsolutePath().normalize());
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Wczytuje obraz do wyświetlenia (wymaga działającego JavaFX).
     * @param path ścieżka zapisana w fiszce albo {@code null}
     * @return obraz albo {@code null}, jeśli fiszka nie ma obrazu, pliku już nie ma albo nie da się go odczytać jako obrazu
     */
    public Image loadImage(String path) {
        if (path == null || path.isBlank() || !isSafeName(path)) return null;
        Path file = resolvePath(path);
        if (!Files.isRegularFile(file)) return null;
        // Wczytanie synchroniczne, więc błąd (np. uszkodzony plik) jest znany od razu
        Image image = new Image(file.toUri().toString());
        return image.isError() ? null : image;
    }

    /**
     * Usuwa plik obrazu. Brak pliku nie jest błędem.
     * @param path ścieżka zapisana w fiszce; {@code null}, pusta albo wskazująca poza katalog obrazów nic nie robi
     * @throws java.io.UncheckedIOException gdy usunięcie się nie uda
     */
    public void deleteImage(String path) {
        if (path == null || path.isBlank() || !isSafeName(path)) return;
        try {
            Files.deleteIfExists(resolvePath(path));
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się usunąć obrazu " + path, e);
        }
    }

    // Rozszerzenie nie wystarczy: sprawdzamy nagłówek pliku (czytnik ImageIO), bez dekodowania całego obrazu
    private static void requireImage(byte[] data, String name) {
        if (data.length > MAX_BYTES) {
            throw new IllegalArgumentException("Obraz jest za duży (najwyżej 20 MB): " + name);
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            Iterator<ImageReader> readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers != null && readers.hasNext()) {
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input);
                    if (reader.getWidth(0) > 0 && reader.getHeight(0) > 0) {
                        return;
                    }
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException | RuntimeException e) {
            // uszkodzony nagłówek: traktujemy jak brak obrazu
        }
        throw new IllegalArgumentException("Plik nie jest poprawnym obrazem: " + name);
    }

    private static String checkedExtension(String fileName) {
        String extension = extensionOf(fileName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Nieobsługiwany format obrazu: " + fileName
                    + " (dozwolone: png, jpg, jpeg, gif, bmp)");
        }
        return extension;
    }

    private static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
