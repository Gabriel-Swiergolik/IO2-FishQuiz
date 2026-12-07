package pl.pcz.io2.fishquizfrontend.dao.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizdb.DbTestSupport;
import pl.pcz.io2.fishquizfrontend.dao.DataAccessException;
import pl.pcz.io2.fishquizfrontend.model.Quiz;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuizDAOImplTest extends DbTestSupport {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 10, 12, 0);

    private QuizDAOImpl dao;

    @BeforeEach
    void createDao() {
        dao = new QuizDAOImpl();
    }

    private Quiz quiz(String title) {
        Quiz quiz = new Quiz(0, title);
        dao.create(quiz);
        return quiz;
    }

    private QuizQuestion question(Quiz quiz, String text) {
        QuizQuestion question = new QuizQuestion(0, quiz.getId(), text, null, "tak", List.of("nie", "może"));
        dao.createQuestion(question);
        return question;
    }

    private List<Integer> ids(List<QuizQuestion> questions) {
        return questions.stream().map(QuizQuestion::getId).toList();
    }

    @Test
    void createSetsGeneratedIdAndReadReturnsQuiz() {
        Quiz first = quiz("Biologia");
        Quiz second = quiz("Chemia");

        assertTrue(first.getId() > 0);
        assertNotEquals(first.getId(), second.getId());
        assertEquals("Chemia", dao.read(second.getId()).orElseThrow().getTitle());
    }

    @Test
    void readMissingReturnsEmpty() {
        assertTrue(dao.read(999).isEmpty());
    }

    @Test
    void updateChangesTitle() {
        Quiz quiz = quiz("Biologia");
        quiz.setTitle("Biologia 2");

        dao.update(quiz);

        assertEquals("Biologia 2", dao.read(quiz.getId()).orElseThrow().getTitle());
    }

    @Test
    void findAllReturnsEveryQuiz() {
        quiz("A");
        quiz("B");

        assertEquals(2, dao.findAll().size());
    }

    @Test
    void questionKeepsAllAnswersAfterRoundTrip() {
        Quiz quiz = quiz("Biologia");
        QuizQuestion saved = new QuizQuestion(0, quiz.getId(), "<b>Stolica?</b>", "obraz.png", "Warszawa",
                List.of("Kraków", "Gdańsk", "Łódź"));
        dao.createQuestion(saved);

        QuizQuestion read = dao.readQuestion(saved.getId()).orElseThrow();

        assertTrue(saved.getId() > 0);
        assertEquals("<b>Stolica?</b>", read.getQuestionText());
        assertEquals("obraz.png", read.getImagePath());
        assertEquals("Warszawa", read.getCorrectAnswer());
        assertEquals(List.of("Kraków", "Gdańsk", "Łódź"), read.getWrongAnswers());
        assertEquals(2.5, read.getEasinessFactor());
    }

    @Test
    void getQuestionsReturnsOnlyThisQuizInInsertionOrder() {
        Quiz first = quiz("A");
        Quiz second = quiz("B");
        QuizQuestion q1 = question(first, "pierwsze");
        question(second, "obce");
        QuizQuestion q2 = question(first, "drugie");

        assertEquals(List.of(q1.getId(), q2.getId()), ids(dao.getQuestions(first.getId())));
        assertTrue(dao.getQuestions(999).isEmpty());
    }

    @Test
    void getDueQuestionsFiltersByDateAndSortsMostOverdueFirst() {
        Quiz quiz = quiz("A");
        QuizQuestion later = question(quiz, "jutro");
        QuizQuestion overdue = question(quiz, "dawno");
        QuizQuestion exact = question(quiz, "teraz");
        later.setNextReviewDate(NOW.plusDays(1));
        overdue.setNextReviewDate(NOW.minusDays(3));
        exact.setNextReviewDate(NOW);
        dao.updateQuestion(later);
        dao.updateQuestion(overdue);
        dao.updateQuestion(exact);

        assertEquals(List.of(overdue.getId(), exact.getId()), ids(dao.getDueQuestions(quiz.getId(), NOW)));
    }

    @Test
    void getDueQuestionsIgnoresOtherQuizzes() {
        Quiz first = quiz("A");
        Quiz second = quiz("B");
        QuizQuestion mine = question(first, "moje");
        QuizQuestion other = question(second, "obce");
        mine.setNextReviewDate(NOW.minusDays(1));
        other.setNextReviewDate(NOW.minusDays(1));
        dao.updateQuestion(mine);
        dao.updateQuestion(other);

        assertEquals(List.of(mine.getId()), ids(dao.getDueQuestions(first.getId(), NOW)));
    }

    @Test
    void updateQuestionPersistsTextAndReviewState() {
        Quiz quiz = quiz("A");
        QuizQuestion question = question(quiz, "stare");
        question.setQuestionText("nowe");
        question.setWrongAnswers(List.of("jedna"));
        question.setRepetitions(3);
        question.setInterval(6);
        question.setNextReviewDate(NOW.plusDays(6));

        dao.updateQuestion(question);

        QuizQuestion read = dao.readQuestion(question.getId()).orElseThrow();
        assertEquals("nowe", read.getQuestionText());
        assertEquals(List.of("jedna"), read.getWrongAnswers());
        assertEquals(3, read.getRepetitions());
        assertEquals(6, read.getInterval());
        assertEquals(NOW.plusDays(6), read.getNextReviewDate());
    }

    @Test
    void deleteQuestionRemovesOnlyThatQuestion() {
        Quiz quiz = quiz("A");
        QuizQuestion keep = question(quiz, "zostaje");
        QuizQuestion drop = question(quiz, "znika");

        dao.deleteQuestion(drop.getId());

        assertTrue(dao.readQuestion(drop.getId()).isEmpty());
        assertEquals(List.of(keep.getId()), ids(dao.getQuestions(quiz.getId())));
    }

    @Test
    void deleteQuizRemovesItsQuestionsButNotOthers() {
        Quiz doomed = quiz("A");
        Quiz survivor = quiz("B");
        question(doomed, "1");
        question(doomed, "2");
        QuizQuestion kept = question(survivor, "3");

        dao.delete(doomed.getId());

        assertTrue(dao.read(doomed.getId()).isEmpty());
        assertTrue(dao.getQuestions(doomed.getId()).isEmpty());
        assertEquals(List.of(kept.getId()), ids(dao.getQuestions(survivor.getId())));
        assertFalse(dao.read(survivor.getId()).isEmpty());
    }

    @Test
    void createQuestionsSavesEveryQuestionWithIds() {
        Quiz quiz = quiz("A");
        List<QuizQuestion> questions = List.of(
                new QuizQuestion(0, quiz.getId(), "1", null, "t", List.of("n")),
                new QuizQuestion(0, quiz.getId(), "2", null, "t", List.of("n")));

        dao.createQuestions(questions);

        assertEquals(2, dao.getQuestions(quiz.getId()).size());
        assertTrue(questions.stream().allMatch(q -> q.getId() > 0));
    }

    @Test
    void createQuestionsIsAllOrNothing() {
        Quiz quiz = quiz("A");
        List<QuizQuestion> questions = List.of(
                new QuizQuestion(0, quiz.getId(), "dobre", null, "t", List.of("n")),
                new QuizQuestion(0, quiz.getId(), null, null, "t", List.of("n")));

        assertThrows(DataAccessException.class, () -> dao.createQuestions(questions));
        assertTrue(dao.getQuestions(quiz.getId()).isEmpty());
    }

    @Test
    void sqlErrorIsWrappedInDataAccessException() {
        Quiz invalid = new Quiz(0, null);

        DataAccessException e = assertThrows(DataAccessException.class, () -> dao.create(invalid));
        assertTrue(e.getCause() instanceof SQLException);
    }
}
