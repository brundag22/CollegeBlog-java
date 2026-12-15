package com.college.blog;

import com.college.blog.entity.*;
import com.college.blog.repository.AttemptRepository;
import com.college.blog.repository.QuizRepository;
import com.college.blog.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Renders the main pages end-to-end (Thymeleaf compilation included).
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PageRenderSmokeTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private QuizRepository quizRepository;
    @Autowired private AttemptRepository attemptRepository;

    private User teacher;
    private Quiz quiz;

    @BeforeEach
    void setUp() {
        teacher = userRepository.findByUsername("smoke_teacher");
        if (teacher == null) {
            teacher = new User();
            teacher.setUsername("smoke_teacher");
            teacher.setPassword("x");
            teacher.setRole("TEACHER");
            teacher = userRepository.save(teacher);
        }
        if (userRepository.findByUsername("smoke_student") == null) {
            User s = new User();
            s.setUsername("smoke_student");
            s.setPassword("x");
            s.setRole("STUDENT");
            userRepository.save(s);
        }
        if (quizRepository.findAll().isEmpty()) {
            quiz = new Quiz();
            quiz.setTitle("Smoke Quiz");
            quiz.setCreatedBy(teacher);
            quiz.setPublished(true);
            quiz.setMaxAttempts(10); // result-page and take-page tests share this quiz in any order
            Question q = new Question();
            q.setQuiz(quiz);
            q.setText("2 + 2 = ?");
            q.setMarks(1);
            QuizOption correct = new QuizOption();
            correct.setText("4"); correct.setCorrect(true); correct.setOrderIndex(0);
            q.addOption(correct);
            QuizOption wrong = new QuizOption();
            wrong.setText("3"); wrong.setOrderIndex(1);
            q.addOption(wrong);
            quiz.getQuestions().add(q);
            quiz = quizRepository.save(quiz);
        } else {
            quiz = quizRepository.findAll().get(0);
        }
    }

    @Test
    void loginAndRegisterPagesRender() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
        mockMvc.perform(get("/register")).andExpect(status().isOk()).andExpect(view().name("register"));
    }

    @Test
    @WithMockUser(username = "smoke_teacher", roles = "TEACHER")
    void teacherPagesRender() throws Exception {
        mockMvc.perform(get("/teacher/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/teacher/quizzes")).andExpect(status().isOk());
        mockMvc.perform(get("/teacher/quizzes/new")).andExpect(status().isOk()).andExpect(view().name("teacher-quiz-form"));
        mockMvc.perform(get("/teacher/quizzes/question-bank")).andExpect(status().isOk());
        mockMvc.perform(get("/teacher/attendance")).andExpect(status().isOk());
        mockMvc.perform(get("/teacher/assignments")).andExpect(status().isOk());
        mockMvc.perform(get("/teacher/notes")).andExpect(status().isOk());
        mockMvc.perform(get("/teacher/analytics/quizzes/" + quiz.getId())).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "smoke_student", roles = "STUDENT")
    void studentPagesRender() throws Exception {
        mockMvc.perform(get("/student/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/student/quizzes")).andExpect(status().isOk());
        mockMvc.perform(get("/student/notes")).andExpect(status().isOk());
        mockMvc.perform(get("/student/assignments")).andExpect(status().isOk());
        mockMvc.perform(get("/student/attendance")).andExpect(status().isOk());
        mockMvc.perform(get("/student/analytics")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "smoke_student", roles = "STUDENT")
    void quizResultPageRenders() throws Exception {
        if (quiz.getQuestions().isEmpty()) return;
        User student = userRepository.findByUsername("smoke_student");
        Attempt attempt = new Attempt();
        attempt.setQuiz(quiz);
        attempt.setStudent(student);
        attempt.setStatus(AttemptStatus.SUBMITTED);
        attempt.setStartedAt(java.time.LocalDateTime.now().minusMinutes(5));
        attempt.setSubmittedAt(java.time.LocalDateTime.now());
        attempt.setMaxScore(quiz.totalMarks());
        attempt.setScore(quiz.totalMarks());
        AttemptAnswer answer = new AttemptAnswer();
        answer.setAttempt(attempt);
        answer.setQuestion(quiz.getQuestions().get(0));
        answer.setMarksAwarded(quiz.getQuestions().get(0).getMarks());
        attempt.getAnswers().add(answer);
        attempt = attemptRepository.save(attempt);

        mockMvc.perform(get("/student/quizzes/attempts/" + attempt.getId() + "/result"))
                .andExpect(status().isOk())
                .andExpect(view().name("student-quiz-result"));
    }

    @Test
    @WithMockUser(username = "smoke_student", roles = "STUDENT")
    void quizTakePageRenders() throws Exception {
        if (quiz.isPublished() && quiz.getQuestions().size() == 1) {
            mockMvc.perform(get("/student/quizzes/" + quiz.getId() + "/start"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("student-quiz-take"));
        }
    }
}
