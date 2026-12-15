package com.college.blog.controller;

import com.college.blog.entity.Assignment;
import com.college.blog.entity.Note;
import com.college.blog.entity.User;
import com.college.blog.repository.AssignmentRepository;
import com.college.blog.repository.NoteRepository;
import com.college.blog.service.CurrentUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/teacher")
public class TeacherController {

    private static final Logger log = LoggerFactory.getLogger(TeacherController.class);

    private final NoteRepository noteRepository;
    private final AssignmentRepository assignmentRepository;
    private final CurrentUserService currentUserService;

    public TeacherController(NoteRepository noteRepository, AssignmentRepository assignmentRepository,
                             CurrentUserService currentUserService) {
        this.noteRepository = noteRepository;
        this.assignmentRepository = assignmentRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("teacher", currentUserService.currentUser());
        return "teacher-dashboard";
    }

    @GetMapping("/assignments")
    public String manageAssignments(Model model) {
        model.addAttribute("assignments", assignmentRepository.findAll());
        return "teacher-assignments";
    }

    @PostMapping("/assignments/create")
    public String createAssignment(@RequestParam("title") String title,
                                   @RequestParam(value = "description", required = false) String description,
                                   @RequestParam(value = "dueDate", required = false)
                                   @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate) {
        Assignment assignment = new Assignment();
        assignment.setTitle(title);
        assignment.setDescription(description);
        assignment.setDueDate(dueDate);
        assignment.setTeacher(currentUserService.currentUser());
        assignmentRepository.save(assignment);
        return "redirect:/teacher/assignments";
    }

    @GetMapping("/notes")
    public String manageNotes(Model model) {
        List<Note> notes = noteRepository.findAll();
        model.addAttribute("notes", notes);
        return "teacher-notes";
    }

    @PostMapping("/notes/upload")
    public String uploadNote(@RequestParam("title") String title,
                             @RequestParam("file") MultipartFile file) {
        try {
            String uploadDir = System.getProperty("user.dir") + "/uploads/";
            Files.createDirectories(Paths.get(uploadDir));
            String fileName = Paths.get(file.getOriginalFilename()).getFileName().toString();
            Path filePath = Paths.get(uploadDir).resolve(fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            Note note = new Note();
            note.setTitle(title);
            note.setFileName(fileName);
            note.setTeacher(currentUserService.currentUser());
            noteRepository.save(note);
        } catch (Exception e) {
            log.error("Failed to upload note '{}'", title, e);
        }
        return "redirect:/teacher/notes";
    }
}
