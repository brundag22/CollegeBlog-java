package com.college.blog.service;

import com.college.blog.entity.Attempt;
import com.college.blog.entity.AttemptAnswer;
import com.college.blog.entity.Question;
import com.college.blog.entity.QuizOption;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

/**
 * Single place that turns selected options into marks.
 *
 * Rules: unanswered = 0 (no penalty). Selecting a correct option earns a
 * proportional share of the question marks (exact for single-correct);
 * selecting any incorrect option subtracts the quiz negativeMarking once
 * for that question.
 */
@Service
public class QuizGradingService {

    public double gradeQuestion(Question question, Set<Long> selectedOptionIds, double negativeMarking) {
        if (selectedOptionIds == null || selectedOptionIds.isEmpty()) {
            return 0.0;
        }
        Set<Long> correctIds = new HashSet<>();
        for (QuizOption option : question.getOptions()) {
            if (option.isCorrect()) {
                correctIds.add(option.getId());
            }
        }
        if (correctIds.isEmpty()) {
            return 0.0;
        }
        long correctSelected = selectedOptionIds.stream().filter(correctIds::contains).count();
        boolean anyWrong = selectedOptionIds.stream().anyMatch(id -> !correctIds.contains(id));

        double earned = question.getMarks() * correctSelected / correctIds.size();
        if (anyWrong) {
            earned -= negativeMarking;
        }
        return earned;
    }

    /** Grades every answer in the attempt and sets its total score (floored at 0). */
    public double gradeAttempt(Attempt attempt) {
        double negative = attempt.getQuiz() == null ? 0.0 : attempt.getQuiz().getNegativeMarking();
        double total = 0.0;
        double max = 0.0;
        for (AttemptAnswer answer : attempt.getAnswers()) {
            double awarded = gradeQuestion(answer.getQuestion(), answer.getSelectedOptionIds(), negative);
            answer.setMarksAwarded(awarded);
            total += awarded;
            max += answer.getQuestion().getMarks();
        }
        attempt.setMaxScore(max);
        attempt.setScore(Math.max(0.0, total));
        return attempt.getScore();
    }
}
