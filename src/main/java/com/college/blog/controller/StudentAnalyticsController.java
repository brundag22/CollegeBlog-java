package com.college.blog.controller;

import com.college.blog.entity.User;
import com.college.blog.repository.AttemptRepository;
import com.college.blog.service.AnalyticsService;
import com.college.blog.service.CurrentUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class StudentAnalyticsController {

    private final AttemptRepository attemptRepository;
    private final AnalyticsService analyticsService;
    private final CurrentUserService currentUserService;
    private final double threshold;

    public StudentAnalyticsController(AttemptRepository attemptRepository, AnalyticsService analyticsService,
                                      CurrentUserService currentUserService,
                                      @Value("${app.analytics.attainment-threshold:60}") double threshold) {
        this.attemptRepository = attemptRepository;
        this.analyticsService = analyticsService;
        this.currentUserService = currentUserService;
        this.threshold = threshold;
    }

    @GetMapping("/student/analytics")
    public String analytics(Model model) {
        User student = currentUserService.currentUser();
        AnalyticsService.StudentStats stats = student == null
                ? analyticsService.summarizeStudent(java.util.List.of(), List.of(), threshold)
                : analyticsService.summarizeStudent(
                        attemptRepository.findByStudentOrderByStartedAtDesc(student),
                        attemptRepository.findAll(), threshold);
        model.addAttribute("stats", stats);
        model.addAttribute("threshold", threshold);
        return "student-analytics";
    }
}
