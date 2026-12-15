package com.college.blog.controller;

import com.college.blog.entity.*;
import com.college.blog.repository.AttemptRepository;
import com.college.blog.repository.QuizRepository;
import com.college.blog.service.CurrentUserService;
import com.college.blog.service.StudentQuizService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Controller
@RequestMapping("/student/quizzes")
public class StudentQuizController {

    private final QuizRepository quizRepository;
    private final AttemptRepository attemptRepository;
    private final StudentQuizService studentQuizService;
    private final CurrentUserService currentUserService;

    public StudentQuizController(QuizRepository quizRepository, AttemptRepository attemptRepository,
                                 StudentQuizService studentQuizService, CurrentUserService currentUserService) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.studentQuizService = studentQuizService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        User student = currentUserService.currentUser();
        LocalDateTime now = LocalDateTime.now();
        List<Quiz> openQuizzes = quizRepository.findByPublishedTrue().stream()
                .filter(q -> q.isOpenNow(now))
                .toList();
        Map<Long, Long> attemptsLeft = new HashMap<>();
        for (Quiz q : openQuizzes) {
            long used = attemptRepository.countByQuizAndStudent(q, student);
            int max = q.getMaxAttempts() == null ? 1 : q.getMaxAttempts();
            attemptsLeft.put(q.getId(), Math.max(0, max - used));
        }
        model.addAttribute("quizzes", openQuizzes);
        model.addAttribute("attemptsLeft", attemptsLeft);
        model.addAttribute("myAttempts", attemptRepository.findByStudentOrderByStartedAtDesc(
                student, org.springframework.data.domain.PageRequest.of(page, 10)));
        return "student-quizzes";
    }

    @GetMapping("/{quizId}/start")
    public String start(@PathVariable Long quizId, Model model) {
        Quiz quiz = quizRepository.findById(quizId).orElseThrow();
        if (!quiz.isOpenNow(LocalDateTime.now())) {
            return "redirect:/student/quizzes";
        }
        Attempt attempt;
        try {
            attempt = studentQuizService.startOrResume(quiz, currentUserService.currentUser());
        } catch (IllegalStateException e) {
            return "redirect:/student/quizzes";
        }
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            return "redirect:/student/quizzes/attempts/" + attempt.getId() + "/result";
        }
        List<Question> questions = new ArrayList<>(quiz.getQuestions());
        if (quiz.isShuffleQuestions()) Collections.shuffle(questions);
        Map<Long, List<QuizOption>> optionsByQuestion = new HashMap<>();
        for (Question q : questions) {
            List<QuizOption> options = new ArrayList<>(q.getOptions());
            if (quiz.isShuffleOptions()) Collections.shuffle(options);
            optionsByQuestion.put(q.getId(), options);
        }
        LocalDateTime deadline = studentQuizService.deadline(attempt);
        model.addAttribute("quiz", quiz);
        model.addAttribute("attempt", attempt);
        model.addAttribute("questions", questions);
        model.addAttribute("optionsByQuestion", optionsByQuestion);
        Map<Long, Set<Long>> selectedByQuestion = new HashMap<>();
        for (AttemptAnswer a : attempt.getAnswers()) {
            selectedByQuestion.put(a.getQuestion().getId(), a.getSelectedOptionIds());
        }
        model.addAttribute("selectedByQuestion", selectedByQuestion);
        model.addAttribute("remainingSeconds", deadline == null ? -1
                : Math.max(0, Duration.between(LocalDateTime.now(), deadline).getSeconds()));
        return "student-quiz-take";
    }

    @PostMapping("/{quizId}/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(@PathVariable Long quizId,
                                                     @RequestParam Long attemptId,
                                                     jakarta.servlet.http.HttpServletRequest request) {
        Attempt attempt = ownedInProgressAttempt(attemptId);
        if (attempt == null) {
            return ResponseEntity.status(410).body(Map.of("status", "expired-or-submitted"));
        }
        studentQuizService.saveAnswers(attempt, parseSelections(request));
        if (studentQuizService.isExpired(attempt)) {
            return ResponseEntity.status(410).body(Map.of("status", "expired"));
        }
        return ResponseEntity.ok(Map.of("status", "saved"));
    }

    @PostMapping("/{quizId}/submit")
    public String submit(@PathVariable Long quizId, @RequestParam Long attemptId,
                         jakarta.servlet.http.HttpServletRequest request) {
        Attempt attempt = attemptRepository.findById(attemptId).orElseThrow();
        if (!attempt.getStudent().getId().equals(currentUserService.currentUser().getId())) {
            return "redirect:/student/quizzes";
        }
        studentQuizService.submit(attempt, parseSelections(request));
        return "redirect:/student/quizzes/attempts/" + attempt.getId() + "/result";
    }

    @GetMapping("/attempts/{attemptId}/result")
    public String result(@PathVariable Long attemptId, Model model) {
        Attempt attempt = attemptRepository.findById(attemptId).orElseThrow();
        if (!attempt.getStudent().getId().equals(currentUserService.currentUser().getId())) {
            return "redirect:/student/quizzes";
        }
        model.addAttribute("attempt", attempt);
        model.addAttribute("showReview", attempt.getQuiz().isShowExplanations());
        model.addAttribute("percent", attempt.getMaxScore() <= 0 ? 0
                : Math.round(attempt.getScore() * 1000.0 / attempt.getMaxScore()) / 10.0);
        return "student-quiz-result";
    }

    private Attempt ownedInProgressAttempt(Long attemptId) {
        Attempt attempt = attemptRepository.findById(attemptId).orElse(null);
        if (attempt == null || attempt.getStatus() != AttemptStatus.IN_PROGRESS) return null;
        if (!attempt.getStudent().getId().equals(currentUserService.currentUser().getId())) return null;
        return attempt;
    }

    /** Parses answer_<questionId>=<optionId> request parameters (multi-value safe). */
    private Map<Long, Set<Long>> parseSelections(jakarta.servlet.http.HttpServletRequest request) {
        Map<Long, Set<Long>> selections = new HashMap<>();
        for (Map.Entry<String, String[]> e : request.getParameterMap().entrySet()) {
            if (!e.getKey().startsWith("answer_")) continue;
            Long questionId = Long.parseLong(e.getKey().substring("answer_".length()));
            Set<Long> ids = new HashSet<>();
            for (String value : e.getValue()) {
                for (String part : value.split(",")) {
                    if (!part.isBlank()) ids.add(Long.parseLong(part.trim()));
                }
            }
            selections.put(questionId, ids);
        }
        return selections;
    }
}
