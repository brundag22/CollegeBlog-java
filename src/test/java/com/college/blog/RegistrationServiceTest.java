package com.college.blog;

import com.college.blog.dto.RegistrationForm;
import com.college.blog.entity.User;
import com.college.blog.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class RegistrationServiceTest {

    @Autowired private RegistrationService registrationService;
    @Autowired private PasswordEncoder passwordEncoder;

    private RegistrationForm student(String username, String email, String usn) {
        RegistrationForm f = new RegistrationForm();
        f.setFullName("Test Student");
        f.setUsername(username);
        f.setEmail(email);
        f.setPassword("password123");
        f.setRole("STUDENT");
        f.setUsn(usn);
        f.setBranch("CSE");
        f.setSemester(3);
        return f;
    }

    @Test
    void registersStudentWithHashedPassword() {
        RegistrationForm form = student("stud_one", "one@test.local", "USN001");
        assertNull(registrationService.validate(form));
        User saved = registrationService.register(form);
        assertNotEquals("password123", saved.getPassword());
        assertTrue(passwordEncoder.matches("password123", saved.getPassword()));
        assertEquals("STUDENT", saved.getRole());
    }

    @Test
    void rejectsDuplicateEmail() {
        registrationService.register(student("stud_two", "dup@test.local", "USN002"));
        RegistrationForm dupe = student("stud_two_b", "dup@test.local", "USN003");
        assertEquals("An account with this email already exists", registrationService.validate(dupe));
    }

    @Test
    void rejectsDuplicateUsn() {
        registrationService.register(student("stud_usn_first", "usnfirst@test.local", "USN009"));
        RegistrationForm dupe = student("stud_three", "three@test.local", "USN009");
        assertEquals("An account with this USN already exists", registrationService.validate(dupe));
    }

    @Test
    void rejectsTeacherWithoutValidInviteCode() {
        RegistrationForm teacher = new RegistrationForm();
        teacher.setFullName("Test Teacher");
        teacher.setUsername("teach_one");
        teacher.setEmail("teach@test.local");
        teacher.setPassword("password123");
        teacher.setRole("TEACHER");
        teacher.setDepartment("CSE");
        teacher.setInviteCode("wrong-code");
        assertNotNull(registrationService.validate(teacher));
    }
}
