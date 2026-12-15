package com.college.blog;

import com.college.blog.entity.*;
import com.college.blog.service.QuizGradingService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuizGradingServiceTest {

    private final QuizGradingService grading = new QuizGradingService();

    private Question question(QuestionType type, double marks, long... correctIds) {
        Question q = new Question();
        q.setType(type);
        q.setMarks(marks);
        for (long id = 1; id <= 4; id++) {
            QuizOption o = new QuizOption();
            o.setId(id);
            o.setText("Option " + id);
            boolean correct = false;
            for (long c : correctIds) correct |= (c == id);
            o.setCorrect(correct);
            q.addOption(o);
        }
        return q;
    }

    @Test
    void singleCorrectAwardFullMarks() {
        Question q = question(QuestionType.SINGLE_CORRECT, 4, 2);
        assertEquals(4.0, grading.gradeQuestion(q, Set.of(2L), 1.0), 0.001);
    }

    @Test
    void singleWrongAppliesNegativeMarking() {
        Question q = question(QuestionType.SINGLE_CORRECT, 4, 2);
        assertEquals(-1.0, grading.gradeQuestion(q, Set.of(1L), 1.0), 0.001);
    }

    @Test
    void unansweredScoresZeroWithoutPenalty() {
        Question q = question(QuestionType.SINGLE_CORRECT, 4, 2);
        assertEquals(0.0, grading.gradeQuestion(q, Set.of(), 1.0), 0.001);
        assertEquals(0.0, grading.gradeQuestion(q, null, 1.0), 0.001);
    }

    @Test
    void multiCorrectExactSetScoresFullMarks() {
        Question q = question(QuestionType.MULTI_CORRECT, 4, 1, 3);
        assertEquals(4.0, grading.gradeQuestion(q, Set.of(1L, 3L), 0.5), 0.001);
    }

    @Test
    void multiCorrectPartialCreditMinusNegativeForWrongPick() {
        Question q = question(QuestionType.MULTI_CORRECT, 4, 1, 3);
        // 1 of 2 correct = 2 marks, minus 0.5 for picking a wrong option
        assertEquals(1.5, grading.gradeQuestion(q, Set.of(1L, 2L), 0.5), 0.001);
    }

    @Test
    void trueFalseBehavesLikeSingleCorrect() {
        Question q = question(QuestionType.TRUE_FALSE, 2, 1);
        assertEquals(2.0, grading.gradeQuestion(q, Set.of(1L), 0.25), 0.001);
        assertEquals(-0.25, grading.gradeQuestion(q, Set.of(2L), 0.25), 0.001);
    }

    @Test
    void gradeAttemptSumsAndFloorsAtZero() {
        Quiz quiz = new Quiz();
        quiz.setNegativeMarking(1.0);
        Attempt attempt = new Attempt();
        attempt.setQuiz(quiz);
        Question q1 = question(QuestionType.SINGLE_CORRECT, 4, 2);
        Question q2 = question(QuestionType.SINGLE_CORRECT, 4, 1);
        AttemptAnswer a1 = new AttemptAnswer();
        a1.setAttempt(attempt); a1.setQuestion(q1); a1.setSelectedOptionIds(Set.of(2L));
        AttemptAnswer a2 = new AttemptAnswer();
        a2.setAttempt(attempt); a2.setQuestion(q2); a2.setSelectedOptionIds(Set.of(3L));
        attempt.setAnswers(List.of(a1, a2));

        grading.gradeAttempt(attempt);
        assertEquals(4.0, a1.getMarksAwarded(), 0.001);
        assertEquals(-1.0, a2.getMarksAwarded(), 0.001);
        assertEquals(3.0, attempt.getScore(), 0.001);
        assertEquals(8.0, attempt.getMaxScore(), 0.001);
    }
}
