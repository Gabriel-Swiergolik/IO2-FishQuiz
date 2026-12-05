package pl.pcz.io2.fishquizfrontend.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class QuizValidatorTest {
    @Test
    void acceptsQuestionWithOneToThreeWrongAnswers() {
        assertNull(QuizValidator.validate("Stolica Polski?", "Warszawa", List.of("Kraków")));
        assertNull(QuizValidator.validate("Stolica Polski?", "Warszawa", List.of("Kraków", "Gdańsk", "Łódź")));
    }

    @Test
    void rejectsMissingParts() {
        assertNotNull(QuizValidator.validate(" ", "a", List.of("b")));
        assertNotNull(QuizValidator.validate("<b></b>", "a", List.of("b")));
        assertNotNull(QuizValidator.validate("q", "", List.of("b")));
        assertNotNull(QuizValidator.validate("q", "a", List.of()));
        assertNotNull(QuizValidator.validate("q", "a", List.of(" ", "")));
    }

    @Test
    void rejectsTooManyWrongAnswers() {
        assertNotNull(QuizValidator.validate("q", "a", List.of("b", "c", "d", "e")));
    }

    @Test
    void rejectsDuplicateOptionsIgnoringCaseAndFormatting() {
        assertNotNull(QuizValidator.validate("q", "kot", List.of("KOT")));
        assertNotNull(QuizValidator.validate("q", "kot", List.of("pies", "<b>pies</b>")));
    }
}
