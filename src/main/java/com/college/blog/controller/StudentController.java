package com.college.blog.controller;

import com.college.blog.entity.Note;
import com.college.blog.entity.User;
import com.college.blog.repository.AssignmentRepository;
import com.college.blog.repository.NoteRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private NoteRepository noteRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    // Returns the logged-in student, or null if not logged in / not a student
    private User currentStudent(HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null || !"STUDENT".equals(user.getRole())) {
            return null;
        }
        return user;
    }

    @GetMapping("/student/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User user = currentStudent(session);
        if (user == null) return "redirect:/login";
        model.addAttribute("student", user);
        return "student-dashboard";
    }

    // Show all notes uploaded by teachers
    @GetMapping("/student/notes")
    public String notes(HttpSession session, Model model) {
        if (currentStudent(session) == null) return "redirect:/login";
        model.addAttribute("notes", noteRepository.findAll());
        return "student-notes";
    }

    // Download one note file (looked up by id, so no user-supplied file paths)
    @GetMapping("/student/notes/download/{id}")
    public ResponseEntity<Resource> downloadNote(@PathVariable("id") Long id, HttpSession session) {
        if (currentStudent(session) == null) {
            return ResponseEntity.status(302).header(HttpHeaders.LOCATION, "/login").build();
        }

        Note note = noteRepository.findById(id).orElse(null);
        if (note == null || note.getFileName() == null) {
            return ResponseEntity.notFound().build();
        }

        Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads").toAbsolutePath().normalize();
        Path file = uploadDir.resolve(note.getFileName()).normalize();

        // Safety: file must live inside the uploads folder and must exist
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

    // Show assignments posted by teachers
    @GetMapping("/student/assignments")
    public String assignments(HttpSession session, Model model) {
        if (currentStudent(session) == null) return "redirect:/login";
        model.addAttribute("assignments", assignmentRepository.findAll());
        return "student-assignments";
    }
}
