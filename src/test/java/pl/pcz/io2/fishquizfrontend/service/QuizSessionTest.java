package pl.pcz.io2.fishquizfrontend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pcz.io2.fishquizdb.DbTestSupport;
import pl.pcz.io2.fishquizfrontend.dao.QuizDAO;
import pl.pcz.io2.fishquizfrontend.dao.impl.QuizDAOImpl;
import pl.pcz.io2.fishquizfrontend.model.Quiz;
import pl.pcz.io2.fishquizfrontend.model.QuizQuestion;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testy przebiegu rozwiązywania quizu i powtórek pytań (prawdziwa baza, stały zegar). */
class QuizSessionTest extends DbTestSupport {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 5, 10, 0);
    private static final Clock CLOCK = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private QuizDAO dao;
    private QuizSession session;
    private int quizId;

    @BeforeEach
    void setUp() {
        dao = new QuizDAOImpl();
        session = new QuizSession(dao, new SpacedRepetitionService(CLOCK), new ActionLogger(), CLOCK, new Random(1));
        Quiz quiz = new Quiz(0, "Test");
        dao.create(quiz);
        quizId = quiz.getId();
    }

    private QuizQuestion question(String text, LocalDateTime nextReview) {
        QuizQuestion question = new QuizQuestion(0, quizId, text, null, text + "-ok", List.of(text + "-zle1", text + "-zle2"));
        question.setNextReviewDate(nextReview);
        dao.createQuestion(question);
        return question;
    }

    private int indexOf(String option) {
        return session.options().indexOf(option);
    }

    @Test
    void optionsContainCorrectAndWrongAnswersOnce() {
        question("q", NOW);
        session.start(quizId, false);

        assertEquals(Set.of("q-ok", "q-zle1", "q-zle2"), Set.copyOf(session.options()));
        assertEquals(3, session.options().size());
    }

    @Test
    void emptyQuizHasNothingToSolve() {
        assertEquals(0, session.start(quizId, false));
        assertTrue(session.isFinished());
        assertThrows(IllegalStateException.class, session::current);
    }

    @Test
    void dueOnlySkipsQuestionsScheduledForLater() {
        question("dziś", NOW.minusHours(1));
        question("jutro", NOW.plusDays(1));

        assertEquals(1, session.start(quizId, true));
        assertEquals("dziś", session.current().getQuestionText());
        assertEquals(2, session.start(quizId, false));
    }

    @Test
    void correctAnswerSchedulesReviewAndDoesNotReturnInSession() {
        QuizQuestion q = question("q", NOW);
        session.start(quizId, false);

        QuizSession.Result result = session.answer(indexOf("q-ok"));
        session.next();

        assertTrue(result.correct());
        assertEquals("10 min", result.nextReview());
        assertTrue(session.isFinished());
        QuizQuestion stored = dao.readQuestion(q.getId()).orElseThrow();
        assertEquals(1, stored.getRepetitions());
        assertEquals(NOW.plusMinutes(10), stored.getNextReviewDate());
        assertEquals(100, session.percentCorrect());
    }

    @Test
    void wrongAnswerResetsProgressAndReturnsQuestionToEndOfQueue() {
        QuizQuestion q = question("q", NOW);
        q.setRepetitions(3);
        q.setInterval(6);
        dao.updateQuestion(q);
        session.start(quizId, false);

        QuizSession.Result result = session.answer(indexOf("q-zle1"));

        assertFalse(result.correct());
        assertEquals("q-ok", result.correctAnswer());
        assertEquals(2, session.size());
        QuizQuestion stored = dao.readQuestion(q.getId()).orElseThrow();
        assertEquals(0, stored.getRepetitions());
        assertEquals(0, stored.getInterval());
        assertEquals(NOW.plusMinutes(5), stored.getNextReviewDate());

        session.next();
        assertFalse(session.isFinished());
        session.answer(indexOf("q-ok"));
        session.next();
        assertTrue(session.isFinished());
        assertEquals(1, session.correctCount());
        assertEquals(1, session.wrongCount());
        assertEquals(50, session.percentCorrect());
    }

    @Test
    void cannotAnswerTwiceOrSkipUnansweredQuestion() {
        question("q", NOW);
        session.start(quizId, false);

        assertThrows(IllegalStateException.class, session::next);
        session.answer(0);
        assertThrows(IllegalStateException.class, () -> session.answer(0));
    }

    @Test
    void questionDeletedDuringSessionDoesNotBreakAnswering() {
        QuizQuestion q = question("q", NOW);
        session.start(quizId, false);
        dao.deleteQuestion(q.getId());

        session.answer(indexOf("q-ok"));
        session.next();

        assertTrue(session.isFinished());
    }

    @Test
    void passedQuestionIsNotDueUntilItsReviewDate() {
        question("q", NOW);
        session.start(quizId, true);
        session.answer(indexOf("q-ok"));

        // Druga sesja zaraz potem: pytanie jest zaplanowane za 10 minut
        assertEquals(0, session.start(quizId, true));
        QuizSession later = new QuizSession(dao, new SpacedRepetitionService(CLOCK), new ActionLogger(),
                Clock.fixed(NOW.plusMinutes(11).toInstant(ZoneOffset.UTC), ZoneOffset.UTC), new Random(1));
        assertEquals(1, later.start(quizId, true));
    }
}
