package com.college.blog.repository;
import com.college.blog.entity.Quiz;
import com.college.blog.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByPublishedTrue();
    List<Quiz> findByCreatedBy(User createdBy);
    Page<Quiz> findByCreatedBy(User createdBy, Pageable pageable);
}
