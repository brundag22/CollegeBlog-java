package com.college.blog.service;

import com.college.blog.entity.*;
import com.college.blog.repository.AttemptRepository;
import com.college.blog.repository.QuizRepository;
import com.college.blog.repository.QuizResultRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * One-time, idempotent copy of legacy single-question quizzes/results into
 * the new model. Legacy columns are left untouched (nothing is deleted);
 * the guards (questions already present / migratedFromResultId) make
 * re-runs no-ops.
 */
@Service
public class LegacyQuizMigrationService {

    private static final Logger log = LoggerFactory.getLogger(LegacyQuizMigrationService.class);

    private final QuizRepository quizRepository;
    private final QuizResultRepository quizResultRepository;
    private final AttemptRepository attemptRepository;

    public LegacyQuizMigrationService(QuizRepository quizRepository, QuizResultRepository quizResultRepository,
                                      AttemptRepository attemptRepository) {
        this.quizRepository = quizRepository;
        this.quizResultRepository = quizResultRepository;
        this.attemptRepository = attemptRepository;
    }

    @Transactional
    public void migrate() {
        int quizzesMigrated = 0;
        for (Quiz quiz : quizRepository.findAll()) {
            if (quiz.getQuestion() == null || quiz.getQuestion().isBlank()) continue;
            if (!quiz.getQuestions().isEmpty()) continue;

            Question question = new Question();
            question.setQuiz(quiz);
            question.setText(quiz.getQuestion());
            question.setType(QuestionType.SINGLE_CORRECT);
            question.setMarks(1.0);
            question.setDifficulty("MEDIUM");
            addOption(question, quiz.getOptionA(), "A", quiz.getCorrectOption(), 0);
            addOption(question, quiz.getOptionB(), "B", quiz.getCorrectOption(), 1);
            addOption(question, quiz.getOptionC(), "C", quiz.getCorrectOption(), 2);
            addOption(question, quiz.getOptionD(), "D", quiz.getCorrectOption(), 3);
            quiz.getQuestions().add(question);
            quiz.setPublished(true);
            quizRepository.save(quiz);
            quizzesMigrated++;
        }

        int resultsMigrated = 0;
        for (QuizResult result : quizResultRepository.findAll()) {
            if (attemptRepository.existsByMigratedFromResultId(result.getId())) continue;
            Quiz quiz = result.getQuiz();
            if (quiz.getQuestions().isEmpty()) continue;
            Question question = quiz.getQuestions().get(0);

            Attempt attempt = new Attempt();
            attempt.setQuiz(quiz);
            attempt.setStudent(result.getStudent());
            attempt.setStatus(AttemptStatus.SUBMITTED);
            attempt.setStartedAt(LocalDateTime.now());
            attempt.setSubmittedAt(LocalDateTime.now());
            attempt.setMigratedFromResultId(result.getId());
            // Old scores were percentages (0/100) of the single question's marks.
            attempt.setMaxScore(question.getMarks());
            attempt.setScore(result.getScore() >= 100 ? question.getMarks() : 0.0);

            AttemptAnswer answer = new AttemptAnswer();
            answer.setAttempt(attempt);
            answer.setQuestion(question);
            answer.setMarksAwarded(attempt.getScore());
            attempt.getAnswers().add(answer);
            attemptRepository.save(attempt);
            resultsMigrated++;
        }
        if (quizzesMigrated > 0 || resultsMigrated > 0) {
            log.info("Legacy quiz migration: {} quizzes, {} results copied to new model",
                    quizzesMigrated, resultsMigrated);
        }
    }

    private void addOption(Question question, String text, String letter, String correctOption, int index) {
        if (text == null) return;
        QuizOption option = new QuizOption();
        option.setText(text);
        option.setOrderIndex(index);
        option.setCorrect(correctOption != null && correctOption.equalsIgnoreCase(letter));
        question.addOption(option);
    }
}
