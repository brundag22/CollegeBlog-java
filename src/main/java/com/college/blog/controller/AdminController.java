package com.college.blog.controller;

import com.college.blog.repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminController {

    private final UserRepository userRepository;

    public AdminController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("teacherCount", userRepository.findByRole("TEACHER").size());
        model.addAttribute("studentCount", userRepository.findByRole("STUDENT").size());
        model.addAttribute("adminCount", userRepository.findByRole("ADMIN").size());
        return "admin-dashboard";
    }
}
