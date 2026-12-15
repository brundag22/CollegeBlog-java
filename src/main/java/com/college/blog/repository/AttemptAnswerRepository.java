package com.college.blog.repository;
import com.college.blog.entity.Attempt;
import com.college.blog.entity.AttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {
    List<AttemptAnswer> findByAttempt(Attempt attempt);
}
