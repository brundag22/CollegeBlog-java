package com.college.blog.controller;

import com.college.blog.entity.Attendance;
import com.college.blog.entity.User;
import com.college.blog.repository.AttendanceRepository;
import com.college.blog.repository.UserRepository;
import com.college.blog.service.CurrentUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class AttendanceController {

    private final AttendanceRepository attendanceRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final double lowThreshold;

    public AttendanceController(AttendanceRepository attendanceRepository, UserRepository userRepository,
                                CurrentUserService currentUserService,
                                @Value("${app.attendance.low-threshold:75}") double lowThreshold) {
        this.attendanceRepository = attendanceRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
        this.lowThreshold = lowThreshold;
    }

    @GetMapping("/teacher/attendance")
    public String teacherAttendance(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("students", userRepository.findByRole("STUDENT"));
        Page<Attendance> records = attendanceRepository.findAllByOrderByDateDescIdDesc(PageRequest.of(page, 10));
        model.addAttribute("records", records);
        model.addAttribute("subjects", distinctSubjects());
        return "teacher-attendance";
    }

    @PostMapping("/teacher/attendance/mark")
    public String markAttendance(@RequestParam("studentId") Long studentId,
                                 @RequestParam("status") String status,
                                 @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                 @RequestParam("subject") String subject,
                                 RedirectAttributes redirect) {
        if (subject == null || subject.isBlank()) {
            redirect.addFlashAttribute("error", "Subject is required");
            return "redirect:/teacher/attendance";
        }
        User student = userRepository.findById(studentId).orElse(null);
        if (student != null) {
            if (attendanceRepository.existsByStudentAndDateAndSubjectIgnoreCase(student, date, subject.trim())) {
                redirect.addFlashAttribute("error",
                        "Attendance already marked for this student on " + date + " for " + subject.trim());
                return "redirect:/teacher/attendance";
            }
            Attendance attendance = new Attendance();
            attendance.setStudent(student);
            attendance.setStatus(status);
            attendance.setDate(date);
            attendance.setSubject(subject.trim());
            attendanceRepository.save(attendance);
            redirect.addFlashAttribute("message", "Attendance saved");
        }
        return "redirect:/teacher/attendance";
    }

    @GetMapping("/student/attendance")
    public String studentAttendance(@RequestParam(defaultValue = "0") int page, Model model) {
        User student = currentUserService.currentUser();
        List<Attendance> all = student == null ? List.of() : attendanceRepository.findByStudent(student);
        long present = all.stream().filter(a -> "Present".equalsIgnoreCase(a.getStatus())).count();
        double percent = all.isEmpty() ? 100.0 : present * 100.0 / all.size();

        Map<String, double[]> bySubject = new LinkedHashMap<>(); // subject -> [present, total]
        for (Attendance a : all) {
            String key = a.getSubject() == null || a.getSubject().isBlank() ? "General" : a.getSubject();
            double[] counts = bySubject.computeIfAbsent(key, k -> new double[2]);
            counts[1]++;
            if ("Present".equalsIgnoreCase(a.getStatus())) counts[0]++;
        }
        Map<String, Double> subjectPercents = new LinkedHashMap<>();
        bySubject.forEach((k, v) -> subjectPercents.put(k, v[1] == 0 ? 100.0 : v[0] * 100.0 / v[1]));

        model.addAttribute("records", student == null ? Page.empty()
                : attendanceRepository.findByStudent(student, PageRequest.of(page, 10)));
        model.addAttribute("percent", percent);
        model.addAttribute("subjectPercents", subjectPercents);
        model.addAttribute("lowThreshold", lowThreshold);
        model.addAttribute("lowAttendance", !all.isEmpty() && percent < lowThreshold);
        return "student-attendance";
    }

    private List<String> distinctSubjects() {
        return attendanceRepository.findAll().stream()
                .map(Attendance::getSubject)
                .filter(s -> s != null && !s.isBlank())
                .distinct().sorted().toList();
    }
}
