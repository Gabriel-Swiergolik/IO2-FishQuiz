package pl.pcz.io2.fishquizfrontend.service;

import pl.pcz.io2.fishquizfrontend.util.RichTextFormatter;

/** Sprawdzenie formularza fiszki: awers i rewers są wymagane (same spacje lub puste znaczniki = puste). */
public final class FlashcardValidator {
    private FlashcardValidator() {}

    /**
     * Wynik sprawdzenia formularza.
     *
     * @param frontMissing awers jest pusty
     * @param backMissing rewers jest pusty
     */
    public record Result(boolean frontMissing, boolean backMissing) {
        /** @return {@code true}, gdy awers i rewers zawierają niepustą treść */
        public boolean isValid() {
            return !frontMissing && !backMissing;
        }
    }

    /**
     * Sprawdza awers i rewers z pominięciem znaczników formatujących {@code <b>}, {@code <i>}, {@code <u>}.
     *
     * @param front awers (może być {@code null})
     * @param back rewers (może być {@code null})
     * @return wynik wskazujący brakujące pola
     */
    public static Result validate(String front, String back) {
        return new Result(isBlank(front), isBlank(back));
    }

    private static boolean isBlank(String value) {
        return value == null || RichTextFormatter.toPlainText(value).isBlank();
    }
}