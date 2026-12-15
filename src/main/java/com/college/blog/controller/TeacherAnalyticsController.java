package com.college.blog.controller;

import com.college.blog.entity.Attempt;
import com.college.blog.entity.Quiz;
import com.college.blog.repository.AttemptRepository;
import com.college.blog.repository.QuizRepository;
import com.college.blog.repository.SubjectRepository;
import com.college.blog.service.AnalyticsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/teacher/analytics")
public class TeacherAnalyticsController {

    private final QuizRepository quizRepository;
    private final AttemptRepository attemptRepository;
    private final SubjectRepository subjectRepository;
    private final AnalyticsService analyticsService;
    private final double defaultThreshold;

    public TeacherAnalyticsController(QuizRepository quizRepository, AttemptRepository attemptRepository,
                                      SubjectRepository subjectRepository, AnalyticsService analyticsService,
                                      @Value("${app.analytics.attainment-threshold:60}") double defaultThreshold) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.subjectRepository = subjectRepository;
        this.analyticsService = analyticsService;
        this.defaultThreshold = defaultThreshold;
    }

    @GetMapping("/quizzes/{id}")
    public String quizAnalytics(@PathVariable Long id,
                                @RequestParam(required = false) Double threshold, Model model) {
        Quiz quiz = quizRepository.findById(id).orElseThrow();
        double t = threshold == null ? defaultThreshold : threshold;
        List<Attempt> attempts = attemptRepository.findByQuizOrderBySubmittedAtDesc(quiz);
        fill(model, quiz.getTitle(), analyticsService.summarize(attempts, quiz.getQuestions(), t), t,
                "/teacher/analytics/quizzes/" + id + "/export.csv");
        return "teacher-analytics";
    }

    @GetMapping("/subjects/{id}")
    public String subjectAnalytics(@PathVariable Long id,
                                   @RequestParam(required = false) Double threshold, Model model) {
        var subject = subjectRepository.findById(id).orElseThrow();
        double t = threshold == null ? defaultThreshold : threshold;
        List<Attempt> attempts = attemptRepository.findByQuiz_Subject_Id(id);
        List<com.college.blog.entity.Question> questions = attempts.stream()
                .flatMap(a -> a.getQuiz().getQuestions().stream()).distinct().toList();
        fill(model, "Subject: " + subject.getName(), analyticsService.summarize(attempts, questions, t), t,
                "/teacher/analytics/subjects/" + id + "/export.csv");
        return "teacher-analytics";
    }

    @GetMapping("/quizzes/{id}/export.csv")
    public ResponseEntity<String> exportQuiz(@PathVariable Long id) {
        Quiz quiz = quizRepository.findById(id).orElseThrow();
        var stats = analyticsService.summarize(
                attemptRepository.findByQuizOrderBySubmittedAtDesc(quiz), quiz.getQuestions(), defaultThreshold);
        return csv("quiz-" + id + "-results.csv", stats);
    }

    @GetMapping("/subjects/{id}/export.csv")
    public ResponseEntity<String> exportSubject(@PathVariable Long id) {
        List<Attempt> attempts = attemptRepository.findByQuiz_Subject_Id(id);
        List<com.college.blog.entity.Question> questions = attempts.stream()
                .flatMap(a -> a.getQuiz().getQuestions().stream()).distinct().toList();
        var stats = analyticsService.summarize(attempts, questions, defaultThreshold);
        return csv("subject-" + id + "-results.csv", stats);
    }

    private void fill(Model model, String title, AnalyticsService.QuizStats stats, double threshold, String exportUrl) {
        model.addAttribute("title", title);
        model.addAttribute("stats", stats);
        model.addAttribute("threshold", threshold);
        model.addAttribute("exportUrl", exportUrl);
        model.addAttribute("subjects", subjectRepository.findAll());
    }

    private ResponseEntity<String> csv(String filename, AnalyticsService.QuizStats stats) {
        StringBuilder sb = new StringBuilder("rank,student,quiz,score,maxScore,percent,submittedAt\n");
        int rank = 1;
        for (var r : stats.ranked()) {
            Attempt a = r.attempt();
            sb.append(rank++).append(',')
              .append(csvCell(a.getStudent().getUsername())).append(',')
              .append(csvCell(a.getQuiz().getTitle())).append(',')
              .append(a.getScore()).append(',')
              .append(a.getMaxScore()).append(',')
              .append(String.format("%.1f", r.percent())).append(',')
              .append(a.getSubmittedAt()).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(sb.toString());
    }

    private String csvCell(String value) {
        if (value == null) return "";
        return value.contains(",") || value.contains("\"") ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
}
