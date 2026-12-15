package com.college.blog.service;

import com.college.blog.entity.*;
import com.college.blog.repository.AttemptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

@Service
public class StudentQuizService {

    private final AttemptRepository attemptRepository;
    private final QuizGradingService gradingService;

    public StudentQuizService(AttemptRepository attemptRepository, QuizGradingService gradingService) {
        this.attemptRepository = attemptRepository;
        this.gradingService = gradingService;
    }

    public LocalDateTime deadline(Attempt attempt) {
        if (attempt.getQuiz().getTimeLimitMinutes() == null) return null;
        return attempt.getStartedAt().plusMinutes(attempt.getQuiz().getTimeLimitMinutes());
    }

    public boolean isExpired(Attempt attempt) {
        LocalDateTime d = deadline(attempt);
        return d != null && LocalDateTime.now().isAfter(d);
    }

    /** Returns the resumable in-progress attempt, or starts a new one if attempts remain. */
    @Transactional
    public Attempt startOrResume(Quiz quiz, User student) {
        Attempt inProgress = attemptRepository.findFirstByQuizAndStudentAndStatus(
                quiz, student, AttemptStatus.IN_PROGRESS);
        if (inProgress != null) {
            if (isExpired(inProgress)) {
                finish(inProgress, AttemptStatus.EXPIRED);
                // fall through: expired attempt counts as used
            } else {
                return inProgress;
            }
        }
        long used = attemptRepository.countByQuizAndStudent(quiz, student);
        int max = quiz.getMaxAttempts() == null ? 1 : quiz.getMaxAttempts();
        if (used >= max) {
            throw new IllegalStateException("No attempts left for this quiz");
        }
        Attempt attempt = new Attempt();
        attempt.setQuiz(quiz);
        attempt.setStudent(student);
        attempt.setStartedAt(LocalDateTime.now());
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        attempt.setMaxScore(quiz.totalMarks());
        for (Question q : quiz.getQuestions()) {
            AttemptAnswer a = new AttemptAnswer();
            a.setAttempt(attempt);
            a.setQuestion(q);
            attempt.getAnswers().add(a);
        }
        return attemptRepository.save(attempt);
    }

    @Transactional
    public void saveAnswers(Attempt attempt, Map<Long, Set<Long>> selectionsByQuestion) {
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) return;
        if (isExpired(attempt)) {
            finish(attempt, AttemptStatus.EXPIRED);
            return;
        }
        for (AttemptAnswer a : attempt.getAnswers()) {
            Set<Long> selected = selectionsByQuestion.get(a.getQuestion().getId());
            a.setSelectedOptionIds(selected == null ? new java.util.HashSet<>() : new java.util.HashSet<>(selected));
        }
        attemptRepository.save(attempt);
    }

    @Transactional
    public Attempt submit(Attempt attempt, Map<Long, Set<Long>> selectionsByQuestion) {
        if (attempt.getStatus() == AttemptStatus.SUBMITTED) {
            return attempt; // idempotent: a double submit never changes the result
        }
        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {
            saveAnswers(attempt, selectionsByQuestion);
            if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
                return attempt; // expired while saving
            }
            finish(attempt, AttemptStatus.SUBMITTED);
        }
        return attempt;
    }

    @Transactional
    public void finish(Attempt attempt, AttemptStatus finalStatus) {
        gradingService.gradeAttempt(attempt);
        attempt.setStatus(finalStatus);
        attempt.setSubmittedAt(LocalDateTime.now());
        attemptRepository.save(attempt);
    }
}
