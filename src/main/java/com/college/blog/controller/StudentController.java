package com.college.blog.controller;

import com.college.blog.entity.Note;
import com.college.blog.repository.AssignmentRepository;
import com.college.blog.repository.NoteRepository;
import com.college.blog.service.CurrentUserService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Controller
public class StudentController {

    private final NoteRepository noteRepository;
    private final AssignmentRepository assignmentRepository;
    private final CurrentUserService currentUserService;

    public StudentController(NoteRepository noteRepository, AssignmentRepository assignmentRepository,
                             CurrentUserService currentUserService) {
        this.noteRepository = noteRepository;
        this.assignmentRepository = assignmentRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/student/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("student", currentUserService.currentUser());
        return "student-dashboard";
    }

    @GetMapping("/student/notes")
    public String notes(Model model) {
        model.addAttribute("notes", noteRepository.findAll());
        return "student-notes";
    }

    // Download one note file (looked up by id, so no user-supplied file paths)
    @GetMapping("/student/notes/download/{id}")
    public ResponseEntity<Resource> downloadNote(@PathVariable("id") Long id) {
        Note note = noteRepository.findById(id).orElse(null);
        if (note == null || note.getFileName() == null) {
            return ResponseEntity.notFound().build();
        }
        Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads").toAbsolutePath().normalize();
        Path file = uploadDir.resolve(note.getFileName()).normalize();
        if (!file.startsWith(uploadDir) || !Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(note.getFileName())
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new FileSystemResource(file));
    }

    @GetMapping("/student/assignments")
    public String assignments(Model model) {
        model.addAttribute("assignments", assignmentRepository.findAll());
        return "student-assignments";
    }
}
