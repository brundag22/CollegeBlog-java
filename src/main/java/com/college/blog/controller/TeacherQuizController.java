package com.college.blog.controller;

import com.college.blog.dto.QuizForm;
import com.college.blog.entity.Question;
import com.college.blog.entity.Quiz;
import com.college.blog.entity.User;
import com.college.blog.repository.AttemptRepository;
import com.college.blog.repository.QuestionRepository;
import com.college.blog.repository.QuizRepository;
import com.college.blog.repository.SubjectRepository;
import com.college.blog.service.CurrentUserService;
import com.college.blog.service.TeacherQuizService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/teacher/quizzes")
public class TeacherQuizController {

    private final QuizRepository quizRepository;
    private final AttemptRepository attemptRepository;
    private final QuestionRepository questionRepository;
    private final SubjectRepository subjectRepository;
    private final TeacherQuizService teacherQuizService;
    private final CurrentUserService currentUserService;

    public TeacherQuizController(QuizRepository quizRepository, AttemptRepository attemptRepository,
                                 QuestionRepository questionRepository, SubjectRepository subjectRepository,
                                 TeacherQuizService teacherQuizService, CurrentUserService currentUserService) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.questionRepository = questionRepository;
        this.subjectRepository = subjectRepository;
        this.teacherQuizService = teacherQuizService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        User teacher = currentUserService.currentUser();
        org.springframework.data.domain.Page<Quiz> quizPage = (teacher == null || "ADMIN".equals(teacher.getRole()))
                ? quizRepository.findAll(org.springframework.data.domain.PageRequest.of(page, 10))
                : quizRepository.findByCreatedBy(teacher, org.springframework.data.domain.PageRequest.of(page, 10));
        List<Quiz> quizzes = quizPage.getContent();
        model.addAttribute("quizzes", quizzes);
        model.addAttribute("quizPage", quizPage);
        model.addAttribute("subjects", subjectRepository.findAll());
        model.addAttribute("results", attemptRepository.findAll().stream()
                .filter(a -> quizzes.contains(a.getQuiz())).limit(20).toList());
        return "teacher-quizzes";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        QuizForm form = new QuizForm();
        QuizForm.QuestionForm q = new QuizForm.QuestionForm();
        for (int i = 0; i < 4; i++) q.getOptions().add(new QuizForm.OptionForm());
        form.getQuestions().add(q);
        model.addAttribute("form", form);
        return "teacher-quiz-form";
    }

    @PostMapping("/create")
    public String create(@ModelAttribute("form") QuizForm form, RedirectAttributes redirect) {
        return save(form, redirect);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Quiz quiz = quizRepository.findById(id).orElseThrow();
        model.addAttribute("form", teacherQuizService.toForm(quiz));
        return "teacher-quiz-form";
    }

    @PostMapping("/save")
    public String save(@ModelAttribute("form") QuizForm form, RedirectAttributes redirect) {
        try {
            teacherQuizService.save(form, currentUserService.currentUser());
            redirect.addFlashAttribute("message", "Quiz saved");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/teacher/quizzes";
    }

    @PostMapping("/{id}/published")
    public String togglePublished(@PathVariable Long id, @RequestParam boolean published) {
        quizRepository.findById(id).ifPresent(q -> {
            q.setPublished(published);
            quizRepository.save(q);
        });
        return "redirect:/teacher/quizzes";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        quizRepository.deleteById(id);
        return "redirect:/teacher/quizzes";
    }

    @PostMapping("/import")
    public String importCsv(@RequestParam("file") MultipartFile file,
                            @RequestParam(value = "title", required = false) String title,
                            @RequestParam(value = "subjectName", required = false) String subjectName,
                            RedirectAttributes redirect) {
        try {
            TeacherQuizService.ImportResult result =
                    teacherQuizService.importCsv(file, title, subjectName, currentUserService.currentUser());
            redirect.addFlashAttribute("message", "Imported " + result.imported() + " questions"
                    + (result.quiz() == null ? "" : " into '" + result.quiz().getTitle() + "' (unpublished)"));
            redirect.addFlashAttribute("importErrors", result.errors());
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Import failed: " + e.getMessage());
        }
        return "redirect:/teacher/quizzes";
    }

    @GetMapping("/question-bank")
    public String questionBank(Model model) {
        User teacher = currentUserService.currentUser();
        model.addAttribute("bankQuestions", teacher == null ? List.of()
                : questionRepository.findByQuiz_CreatedBy_Id(teacher.getId()));
        model.addAttribute("quizzes", teacher == null ? List.of() : quizRepository.findByCreatedBy(teacher));
        return "teacher-question-bank";
    }

    @PostMapping("/question-bank/reuse")
    public String reuseQuestion(@RequestParam Long questionId, @RequestParam Long quizId, RedirectAttributes redirect) {
        Question source = questionRepository.findById(questionId).orElseThrow();
        Quiz quiz = quizRepository.findById(quizId).orElseThrow();
        teacherQuizService.reuseQuestion(source, quiz);
        redirect.addFlashAttribute("message", "Question reused in '" + quiz.getTitle() + "'");
        return "redirect:/teacher/quizzes/question-bank";
    }
}
