package com.college.blog.controller;

import com.college.blog.entity.Assignment;
import com.college.blog.entity.AssignmentSubmission;
import com.college.blog.entity.User;
import com.college.blog.repository.AssignmentRepository;
import com.college.blog.repository.AssignmentSubmissionRepository;
import com.college.blog.service.CurrentUserService;
import com.college.blog.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;

@Controller
public class AssignmentSubmissionController {

    private static final Logger log = LoggerFactory.getLogger(AssignmentSubmissionController.class);

    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final CurrentUserService currentUserService;
    private final FileStorageService fileStorageService;

    public AssignmentSubmissionController(AssignmentRepository assignmentRepository,
                                          AssignmentSubmissionRepository submissionRepository,
                                          CurrentUserService currentUserService,
                                          FileStorageService fileStorageService) {
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.currentUserService = currentUserService;
        this.fileStorageService = fileStorageService;
    }

    // ---- Student: submit a file for an assignment --------------------------
    @PostMapping("/student/assignments/{assignmentId}/submit")
    public String submit(@PathVariable Long assignmentId, @RequestParam("file") MultipartFile file,
                         RedirectAttributes redirect) {
        Assignment assignment = assignmentRepository.findById(assignmentId).orElseThrow();
        User student = currentUserService.currentUser();
        try {
            FileStorageService.StoredFile stored = fileStorageService.store(file, "submissions");
            AssignmentSubmission submission = submissionRepository
                    .findByAssignmentAndStudent(assignment, student).orElseGet(AssignmentSubmission::new);
            submission.setAssignment(assignment);
            submission.setStudent(student);
            submission.setStoredFileName(stored.storedFileName());
            submission.setOriginalFileName(stored.originalFileName());
            submission.setSubmittedAt(LocalDateTime.now());
            submissionRepository.save(submission);
            redirect.addFlashAttribute("message", "Submitted '" + assignment.getTitle() + "'");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Assignment submission failed for student {}", student == null ? null : student.getUsername(), e);
            redirect.addFlashAttribute("error", "Submission failed, please try again");
        }
        return "redirect:/student/assignments";
    }

    // ---- Teacher: list + review submissions --------------------------------
    @GetMapping("/teacher/assignments/{assignmentId}/submissions")
    public String submissions(@PathVariable Long assignmentId,
                              @RequestParam(defaultValue = "0") int page, Model model) {
        Assignment assignment = assignmentRepository.findById(assignmentId).orElseThrow();
        model.addAttribute("assignment", assignment);
        model.addAttribute("submissions",
                submissionRepository.findByAssignment(assignment, PageRequest.of(page, 10)));
        return "teacher-submissions";
    }

    @PostMapping("/teacher/submissions/{submissionId}/review")
    public String review(@PathVariable Long submissionId,
                         @RequestParam(required = false) Integer marks,
                         @RequestParam(required = false) String feedback) {
        submissionRepository.findById(submissionId).ifPresent(s -> {
            s.setMarks(marks);
            s.setFeedback(feedback);
            submissionRepository.save(s);
        });
        AssignmentSubmission s = submissionRepository.findById(submissionId).orElseThrow();
        return "redirect:/teacher/assignments/" + s.getAssignment().getId() + "/submissions";
    }

    @GetMapping("/teacher/submissions/{submissionId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long submissionId) {
        AssignmentSubmission submission = submissionRepository.findById(submissionId).orElseThrow();
        Path file = fileStorageService.resolveForDownload("submissions", submission.getStoredFileName());
        if (file == null) return ResponseEntity.notFound().build();
        return downloadResponse(file, submission.getOriginalFileName());
    }

    static ResponseEntity<Resource> downloadResponse(Path file, String downloadName) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(downloadName == null ? file.getFileName().toString() : downloadName).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new FileSystemResource(file));
    }
}
