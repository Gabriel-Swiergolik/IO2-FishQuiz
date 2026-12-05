package pl.pcz.io2.fishquizfrontend.service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Prawdziwe, malutkie obrazy do testów (aplikacja sprawdza zawartość plików, nie tylko rozszerzenie). */
final class TestImages {
    private TestImages() {}

    /** @return bajty poprawnego pliku PNG o rozmiarze 2x2 */
    static byte[] png() {
        return encode("png", 2, 2, 0xFF3366);
    }

    /** @return bajty innego niż {@link #png()} poprawnego pliku PNG (3x3) */
    static byte[] otherPng() {
        return encode("png", 3, 3, 0x66CC33);
    }

    /** @return bajty poprawnego pliku GIF o rozmiarze 2x2 */
    static byte[] gif() {
        return encode("gif", 2, 2, 0x112233);
    }

    private static byte[] encode(String format, int width, int height, int rgb) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                image.setRGB(x, y, rgb);
            }
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, format, out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
