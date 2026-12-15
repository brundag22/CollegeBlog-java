package com.college.blog.repository;

import com.college.blog.entity.Assignment;
import com.college.blog.entity.AssignmentSubmission;
import com.college.blog.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, Long> {
    List<AssignmentSubmission> findByAssignment(Assignment assignment);
    List<AssignmentSubmission> findByAssignmentOrderBySubmittedAtDesc(Assignment assignment);
    List<AssignmentSubmission> findByStudentOrderBySubmittedAtDesc(User student);
    Optional<AssignmentSubmission> findByAssignmentAndStudent(Assignment assignment, User student);
    Page<AssignmentSubmission> findByAssignment(Assignment assignment, Pageable pageable);
}
