package pl.pcz.io2.fishquizfrontend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Bez toolkitu JavaFX nie tworzymy obiektów Image; sprawdzamy pliki i ścieżki
class ImageManagerTest {
    private static final byte[] CONTENT = TestImages.png();

    @TempDir
    Path tempDir;

    private Path imagesDir;
    private ImageManager manager;

    @BeforeEach
    void setUp() {
        imagesDir = tempDir.resolve("images");
        manager = new ImageManager(imagesDir);
    }

    private File sourceFile(String name) throws IOException {
        Path file = tempDir.resolve(name);
        Files.write(file, CONTENT);
        return file.toFile();
    }

    @Test
    void saveCopiesFileUnderUniqueRelativeName() throws IOException {
        File source = sourceFile("kot.PNG");

        String first = manager.saveImage(source);
        String second = manager.saveImage(source);

        assertNotEquals(first, second);
        assertTrue(first.endsWith(".png"));
        assertFalse(Path.of(first).isAbsolute());
        assertEquals(first, Path.of(first).getFileName().toString());
        assertArrayEquals(CONTENT, Files.readAllBytes(imagesDir.resolve(first)));
        // Oryginał zostaje na miejscu
        assertTrue(source.exists());
    }

    @Test
    void saveCreatesImagesDirOnDemand() throws IOException {
        assertFalse(Files.exists(imagesDir));

        manager.saveImage(sourceFile("kot.jpg"));

        assertTrue(Files.isDirectory(imagesDir));
    }

    @Test
    void saveRejectsNonImageExtensions() throws IOException {
        File text = sourceFile("notatki.txt");
        File noExtension = sourceFile("plik");

        assertThrows(IllegalArgumentException.class, () -> manager.saveImage(text));
        assertThrows(IllegalArgumentException.class, () -> manager.saveImage(noExtension));
        assertFalse(Files.exists(imagesDir));
    }

    @Test
    void saveBytesWritesUnderUniqueName() throws IOException {
        String first = manager.saveImage(CONTENT, "stara-nazwa.PNG");
        String second = manager.saveImage(CONTENT, "stara-nazwa.PNG");

        assertNotEquals(first, second);
        assertNotEquals("stara-nazwa.PNG", first);
        assertTrue(first.endsWith(".png"));
        assertArrayEquals(CONTENT, Files.readAllBytes(imagesDir.resolve(first)));
    }

    @Test
    void saveRejectsFilesThatAreNotImagesDespiteImageExtension() throws IOException {
        byte[] notAnImage = "to jest tekst, nie obraz".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] truncated = java.util.Arrays.copyOf(CONTENT, 5);
        Path fake = tempDir.resolve("falszywy.png");
        Files.write(fake, notAnImage);

        assertThrows(IllegalArgumentException.class, () -> manager.saveImage(fake.toFile()));
        assertThrows(IllegalArgumentException.class, () -> manager.saveImage(notAnImage, "a.png"));
        assertThrows(IllegalArgumentException.class, () -> manager.saveImage(truncated, "a.png"));
        assertThrows(IllegalArgumentException.class, () -> manager.saveImage(new byte[0], "a.png"));
        assertFalse(Files.exists(imagesDir));
    }

    @Test
    void saveAcceptsOtherSupportedFormatsRegardlessOfExtensionCase() {
        assertTrue(manager.saveImage(TestImages.gif(), "a.GIF").endsWith(".gif"));
        // Rozszerzenie decyduje o nazwie, a zawartość tylko o tym, że to w ogóle obraz
        assertTrue(manager.saveImage(TestImages.gif(), "a.png").endsWith(".png"));
    }

    @Test
    void saveBytesRejectsNonImageExtensions() {
        assertThrows(IllegalArgumentException.class, () -> manager.saveImage(CONTENT, "notatki.txt"));
        assertThrows(IllegalArgumentException.class, () -> manager.saveImage(CONTENT, "plik"));
        assertFalse(Files.exists(imagesDir));
    }

    @Test
    void relativePathResolvesAgainstImagesDir() {
        assertEquals(imagesDir.resolve("abc.png"), manager.resolvePath("abc.png"));
    }

    @Test
    void pathsOutsideImagesDirAreRejected() throws IOException {
        Path absolute = tempDir.resolve("gdzies/indziej.png").toAbsolutePath();

        assertThrows(IllegalArgumentException.class, () -> manager.resolvePath(absolute.toString()));
        assertThrows(IllegalArgumentException.class, () -> manager.resolvePath("../sekret.png"));
        assertThrows(IllegalArgumentException.class, () -> manager.resolvePath("a/../../sekret.png"));
        assertThrows(IllegalArgumentException.class, () -> manager.resolvePath(""));
        assertFalse(manager.isSafeName(absolute.toString()));
        assertFalse(manager.isSafeName("../sekret.png"));
        assertFalse(manager.isSafeName("podkatalog/obraz.png"));
        assertTrue(manager.isSafeName("abc.png"));
    }

    @Test
    void deleteNeverTouchesFilesOutsideImagesDir() throws IOException {
        Path outside = tempDir.resolve("wazny.txt");
        Files.write(outside, CONTENT);

        manager.deleteImage("../wazny.txt");
        manager.deleteImage(outside.toAbsolutePath().toString());

        assertTrue(Files.exists(outside));
        assertNull(manager.loadImage("../wazny.txt"));
    }

    @Test
    void loadReturnsNullForMissingOrEmptyPath() {
        assertNull(manager.loadImage(null));
        assertNull(manager.loadImage(" "));
        assertNull(manager.loadImage("nie-ma-takiego.png"));
    }

    @Test
    void deleteRemovesSavedFile() throws IOException {
        String saved = manager.saveImage(sourceFile("kot.gif"));

        manager.deleteImage(saved);

        assertFalse(Files.exists(imagesDir.resolve(saved)));
    }

    @Test
    void deleteOfMissingFileIsNotAnError() {
        assertDoesNotThrow(() -> manager.deleteImage("nie-ma-takiego.png"));
        assertDoesNotThrow(() -> manager.deleteImage(null));
    }
}
