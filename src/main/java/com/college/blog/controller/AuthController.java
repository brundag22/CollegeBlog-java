package com.college.blog.controller;

import com.college.blog.dto.RegistrationForm;
import com.college.blog.entity.User;
import com.college.blog.service.CurrentUserService;
import com.college.blog.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final RegistrationService registrationService;
    private final CurrentUserService currentUserService;

    public AuthController(RegistrationService registrationService, CurrentUserService currentUserService) {
        this.registrationService = registrationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping({"/", "/login"})
    public String loginPage(Model model) {
        User user = currentUserService.currentUser();
        if (user != null) {
            return "redirect:" + dashboardFor(user.getRole());
        }
        model.addAttribute("user", new RegistrationForm());
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        if (currentUserService.currentUser() != null) {
            return "redirect:" + dashboardFor(currentUserService.currentUser().getRole());
        }
        model.addAttribute("form", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form,
                           BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            return "register";
        }
        String error = registrationService.validate(form);
        if (error != null) {
            model.addAttribute("error", error);
            return "register";
        }
        registrationService.register(form);
        return "redirect:/login?registered=true";
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }

    static String dashboardFor(String role) {
        if ("ADMIN".equals(role)) return "/admin/dashboard";
        if ("TEACHER".equals(role)) return "/teacher/dashboard";
        return "/student/dashboard";
    }
}
