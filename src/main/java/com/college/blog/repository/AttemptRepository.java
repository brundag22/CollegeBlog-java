package com.college.blog.repository;
import com.college.blog.entity.Attempt;
import com.college.blog.entity.Quiz;
import com.college.blog.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AttemptRepository extends JpaRepository<Attempt, Long> {
    List<Attempt> findByQuizOrderBySubmittedAtDesc(Quiz quiz);
    List<Attempt> findByStudentOrderByStartedAtDesc(User student);
    org.springframework.data.domain.Page<Attempt> findByStudentOrderByStartedAtDesc(User student,
            org.springframework.data.domain.Pageable pageable);
    List<Attempt> findByQuizAndStudent(Quiz quiz, User student);
    List<Attempt> findByQuiz_Subject_Id(Long subjectId);
    long countByQuizAndStudent(Quiz quiz, User student);
    boolean existsByMigratedFromResultId(Long migratedFromResultId);
    Attempt findFirstByQuizAndStudentAndStatus(Quiz quiz, User student, com.college.blog.entity.AttemptStatus status);
}
