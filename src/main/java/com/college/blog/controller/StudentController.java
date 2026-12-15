package com.college.blog.controller;

import com.college.blog.entity.AssignmentSubmission;
import com.college.blog.entity.Note;
import com.college.blog.entity.User;
import com.college.blog.repository.AssignmentRepository;
import com.college.blog.repository.AssignmentSubmissionRepository;
import com.college.blog.repository.NoteRepository;
import com.college.blog.service.CurrentUserService;
import com.college.blog.service.FileStorageService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Controller
public class StudentController {

    private final NoteRepository noteRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final CurrentUserService currentUserService;
    private final FileStorageService fileStorageService;

    public StudentController(NoteRepository noteRepository, AssignmentRepository assignmentRepository,
                             AssignmentSubmissionRepository submissionRepository,
                             CurrentUserService currentUserService, FileStorageService fileStorageService) {
        this.noteRepository = noteRepository;
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.currentUserService = currentUserService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/student/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("student", currentUserService.currentUser());
        return "student-dashboard";
    }

    @GetMapping("/student/notes")
    public String notes(@org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("notes", noteRepository.findAll(PageRequest.of(page, 10)));
        return "student-notes";
    }

    @GetMapping("/student/notes/download/{id}")
    public ResponseEntity<Resource> downloadNote(@PathVariable("id") Long id) {
        Note note = noteRepository.findById(id).orElse(null);
        if (note == null) return ResponseEntity.notFound().build();
        Path file = note.getStoredFileName() != null
                ? fileStorageService.resolveForDownload("notes", note.getStoredFileName())
                : fileStorageService.resolveLegacy(note.getFileName());
        if (file == null) return ResponseEntity.notFound().build();
        String downloadName = note.getFileName() == null ? file.getFileName().toString() : note.getFileName();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(downloadName).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new FileSystemResource(file));
    }

    @GetMapping("/student/assignments")
    public String assignments(Model model) {
        User student = currentUserService.currentUser();
        model.addAttribute("assignments", assignmentRepository.findAll());
        Map<Long, AssignmentSubmission> mine = new HashMap<>();
        if (student != null) {
            for (AssignmentSubmission s : submissionRepository.findByStudentOrderBySubmittedAtDesc(student)) {
                mine.put(s.getAssignment().getId(), s);
            }
        }
        model.addAttribute("mySubmissions", mine);
        return "student-assignments";
    }
}
