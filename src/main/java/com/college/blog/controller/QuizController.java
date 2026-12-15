package com.college.blog.controller;

import com.college.blog.entity.Quiz;
import com.college.blog.entity.QuizResult;
import com.college.blog.entity.User;
import com.college.blog.repository.QuizRepository;
import com.college.blog.repository.QuizResultRepository;
import com.college.blog.service.CurrentUserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class QuizController {

    private final QuizRepository quizRepository;
    private final QuizResultRepository quizResultRepository;
    private final CurrentUserService currentUserService;

    public QuizController(QuizRepository quizRepository, QuizResultRepository quizResultRepository,
                          CurrentUserService currentUserService) {
        this.quizRepository = quizRepository;
        this.quizResultRepository = quizResultRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/teacher/quizzes")
    public String teacherQuizzes(Model model) {
        model.addAttribute("quizzes", quizRepository.findAll());
        model.addAttribute("results", quizResultRepository.findAll());
        return "teacher-quizzes";
    }

    @PostMapping("/teacher/quizzes/create")
    public String createQuiz(Quiz quiz) {
        quizRepository.save(quiz);
        return "redirect:/teacher/quizzes";
    }

    @GetMapping("/student/quizzes")
    public String studentQuizzes(Model model) {
        User student = currentUserService.currentUser();
        model.addAttribute("quizzes", quizRepository.findAll());
        model.addAttribute("results", quizResultRepository.findByStudent(student));
        return "student-quizzes";
    }

    @PostMapping("/student/quizzes/submit")
    public String submitQuiz(@RequestParam("quizId") Long quizId, @RequestParam("answer") String answer) {
        User student = currentUserService.currentUser();
        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        if (quiz != null) {
            QuizResult result = new QuizResult();
            result.setQuiz(quiz);
            result.setStudent(student);
            result.setScore(quiz.getCorrectOption().equalsIgnoreCase(answer) ? 100 : 0);
            quizResultRepository.save(result);
        }
        return "redirect:/student/quizzes";
    }
}
