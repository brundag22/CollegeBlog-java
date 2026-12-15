package com.college.blog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAccessTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void anonymousIsRedirectedToLoginFromTeacherPage() throws Exception {
        mockMvc.perform(get("/teacher/quizzes"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentGets403OnTeacherQuizzes() throws Exception {
        mockMvc.perform(get("/teacher/quizzes"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void teacherCanOpenTeacherQuizzes() throws Exception {
        mockMvc.perform(get("/teacher/quizzes"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher-quizzes"));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanOpenStudentQuizzes() throws Exception {
        mockMvc.perform(get("/student/quizzes"))
                .andExpect(status().isOk())
                .andExpect(view().name("student-quizzes"));
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void teacherGets403OnStudentQuizzes() throws Exception {
        mockMvc.perform(get("/student/quizzes"))
                .andExpect(status().isForbidden());
    }
}
