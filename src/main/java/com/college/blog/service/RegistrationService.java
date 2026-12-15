package com.college.blog.service;

import com.college.blog.dto.RegistrationForm;
import com.college.blog.entity.User;
import com.college.blog.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String teacherInviteCode;

    public RegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                               @Value("${app.security.teacher-invite-code:}") String teacherInviteCode) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.teacherInviteCode = teacherInviteCode == null ? "" : teacherInviteCode;
    }

    /** Returns an error message, or null when the form may be registered. */
    public String validate(RegistrationForm form) {
        if (userRepository.existsByUsername(form.getUsername())) {
            return "Username is already taken";
        }
        if (userRepository.existsByEmail(form.getEmail())) {
            return "An account with this email already exists";
        }
        String role = form.getRole() == null ? "" : form.getRole().toUpperCase();
        if ("STUDENT".equals(role)) {
            if (isBlank(form.getUsn())) return "USN is required for students";
            if (userRepository.existsByUsn(form.getUsn())) return "An account with this USN already exists";
            if (isBlank(form.getBranch())) return "Branch is required for students";
            if (form.getSemester() == null) return "Semester is required for students";
        } else if ("TEACHER".equals(role)) {
            if (isBlank(form.getDepartment())) return "Department is required for teachers";
            // Invite code (env-configured, rotatable) chosen over an admin-approval
            // queue: one college-wide secret the HOD distributes beats building an
            // approval workflow before the first real users exist.
            if (teacherInviteCode.isBlank()) return "Teacher registration is currently disabled (no invite code configured)";
            if (!teacherInviteCode.equals(form.getInviteCode())) return "Invalid teacher invite code";
        } else {
            return "Role must be STUDENT or TEACHER";
        }
        return null;
    }

    @Transactional
    public User register(RegistrationForm form) {
        User user = new User();
        user.setFullName(form.getFullName());
        user.setUsername(form.getUsername().trim());
        user.setEmail(form.getEmail().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setRole(form.getRole().toUpperCase());
        user.setEnabled(true);
        if ("STUDENT".equals(user.getRole())) {
            user.setUsn(form.getUsn().trim());
            user.setBranch(form.getBranch());
            user.setSemester(form.getSemester());
        } else {
            user.setDepartment(form.getDepartment());
        }
        return userRepository.save(user);
    }

    private boolean isBlank(String s) { return s == null || s.isBlank(); }
}
