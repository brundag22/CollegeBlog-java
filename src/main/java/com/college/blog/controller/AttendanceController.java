package com.college.blog.controller;

import com.college.blog.entity.Attendance;
import com.college.blog.entity.User;
import com.college.blog.repository.AttendanceRepository;
import com.college.blog.repository.UserRepository;
import com.college.blog.service.CurrentUserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AttendanceController {

    private final AttendanceRepository attendanceRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    public AttendanceController(AttendanceRepository attendanceRepository, UserRepository userRepository,
                                CurrentUserService currentUserService) {
        this.attendanceRepository = attendanceRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/teacher/attendance")
    public String teacherAttendance(Model model) {
        model.addAttribute("students", userRepository.findByRole("STUDENT"));
        model.addAttribute("records", attendanceRepository.findAll());
        return "teacher-attendance";
    }

    @PostMapping("/teacher/attendance/mark")
    public String markAttendance(@RequestParam("studentId") Long studentId, @RequestParam("status") String status) {
        User student = userRepository.findById(studentId).orElse(null);
        if (student != null) {
            Attendance attendance = new Attendance();
            attendance.setStudent(student);
            attendance.setStatus(status);
            attendanceRepository.save(attendance);
        }
        return "redirect:/teacher/attendance";
    }

    @GetMapping("/student/attendance")
    public String studentAttendance(Model model) {
        model.addAttribute("records", attendanceRepository.findByStudent(currentUserService.currentUser()));
        return "student-attendance";
    }
}
