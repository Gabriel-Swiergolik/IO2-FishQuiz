package pl.pcz.io2.fishquizfrontend.service;

import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;
import pl.pcz.io2.fishquizfrontend.util.RichTextFormatter;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reguły poprawnego pytania quizu: treść, poprawna odpowiedź i od jednej do trzech błędnych,
 * wszystkie opcje niepuste (po usunięciu znaczników formatowania) i różne od siebie.
 * Bez JavaFX UI, więc da się to testować bez wyświetlacza.
 */
public final class QuizValidator {
    private QuizValidator() {}

    /**
     * Sprawdza pytanie.
     * @param questionText treść pytania
     * @param correctAnswer poprawna odpowiedź
     * @param wrongAnswers błędne odpowiedzi (puste pozycje nie są liczone)
     * @return opis pierwszego problemu po polsku albo {@code null}, gdy pytanie jest poprawne
     */
    public static String validate(String questionText, String correctAnswer, List<String> wrongAnswers) {
        if (isBlank(questionText)) {
            return "Treść pytania jest wymagana";
        }
        if (isBlank(correctAnswer)) {
            return "Poprawna odpowiedź jest wymagana";
        }
        List<String> wrong = wrongAnswers.stream().filter(answer -> !isBlank(answer)).toList();
        if (wrong.isEmpty()) {
            return "Podaj co najmniej jedną błędną odpowiedź";
        }
        if (wrong.size() > QuizQuestion.MAX_WRONG_ANSWERS) {
            return "Błędnych odpowiedzi może być najwyżej " + QuizQuestion.MAX_WRONG_ANSWERS;
        }
        Set<String> seen = new HashSet<>();
        seen.add(normalize(correctAnswer));
        for (String answer : wrong) {
            if (!seen.add(normalize(answer))) {
                return "Odpowiedzi nie mogą się powtarzać: " + RichTextFormatter.toPlainText(answer).strip();
            }
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return RichTextFormatter.toPlainText(value).isBlank();
    }

    private static String normalize(String value) {
        return RichTextFormatter.toPlainText(value).strip().toLowerCase(Locale.ROOT);
    }
}
