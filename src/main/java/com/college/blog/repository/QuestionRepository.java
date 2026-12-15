package com.college.blog.repository;
import com.college.blog.entity.Question;
import com.college.blog.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByQuiz(Quiz quiz);
    long countByQuiz(Quiz quiz);
    List<Question> findByQuiz_CreatedBy_Id(Long teacherId);
}
