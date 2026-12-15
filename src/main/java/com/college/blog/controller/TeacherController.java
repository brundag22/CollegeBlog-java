package com.college.blog.controller;

import com.college.blog.entity.Assignment;
import com.college.blog.entity.Note;
import com.college.blog.entity.User;
import com.college.blog.repository.AssignmentRepository;
import com.college.blog.repository.AssignmentSubmissionRepository;
import com.college.blog.repository.NoteRepository;
import com.college.blog.service.CurrentUserService;
import com.college.blog.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/teacher")
public class TeacherController {

    private static final Logger log = LoggerFactory.getLogger(TeacherController.class);

    private final NoteRepository noteRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final CurrentUserService currentUserService;
    private final FileStorageService fileStorageService;

    public TeacherController(NoteRepository noteRepository, AssignmentRepository assignmentRepository,
                             AssignmentSubmissionRepository submissionRepository,
                             CurrentUserService currentUserService, FileStorageService fileStorageService) {
        this.noteRepository = noteRepository;
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.currentUserService = currentUserService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("teacher", currentUserService.currentUser());
        return "teacher-dashboard";
    }

    @GetMapping("/assignments")
    public String manageAssignments(Model model) {
        model.addAttribute("assignments", assignmentRepository.findAll());
        model.addAttribute("submissionCounts", submissionCounts());
        return "teacher-assignments";
    }

    private java.util.Map<Long, Long> submissionCounts() {
        java.util.Map<Long, Long> counts = new java.util.HashMap<>();
        for (Assignment a : assignmentRepository.findAll()) {
            counts.put(a.getId(), (long) submissionRepository.findByAssignment(a).size());
        }
        return counts;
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
    public String manageNotes(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("notes", noteRepository.findAll(PageRequest.of(page, 10)));
        return "teacher-notes";
    }

    @PostMapping("/notes/upload")
    public String uploadNote(@RequestParam("title") String title,
                             @RequestParam("file") MultipartFile file,
                             RedirectAttributes redirect) {
        try {
            FileStorageService.StoredFile stored = fileStorageService.store(file, "notes");
            Note note = new Note();
            note.setTitle(title);
            note.setFileName(stored.originalFileName());
            note.setStoredFileName(stored.storedFileName());
            note.setTeacher(currentUserService.currentUser());
            noteRepository.save(note);
            redirect.addFlashAttribute("message", "Note uploaded");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Failed to upload note '{}'", title, e);
            redirect.addFlashAttribute("error", "Upload failed, please try again");
        }
        return "redirect:/teacher/notes";
    }
}
