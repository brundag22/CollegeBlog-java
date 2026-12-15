package com.college.blog.repository;
import com.college.blog.entity.Attendance;
import com.college.blog.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByStudent(User student);
    Page<Attendance> findByStudent(User student, Pageable pageable);
    Page<Attendance> findAllByOrderByDateDescIdDesc(Pageable pageable);
    boolean existsByStudentAndDateAndSubjectIgnoreCase(User student, LocalDate date, String subject);
    long countByStudentAndStatusIgnoreCase(User student, String status);
    long countByStudentAndSubjectIgnoreCaseAndStatusIgnoreCase(User student, String subject, String status);
    long countByStudentAndSubjectIgnoreCase(User student, String subject);
    List<Attendance> findByStudentAndSubjectIgnoreCase(User student, String subject);
}
