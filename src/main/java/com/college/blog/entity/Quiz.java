package com.college.blog.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "quizzes")
public class Quiz {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String title;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id")
    private User createdBy;

    private Integer timeLimitMinutes; // null = no timer
    private LocalDateTime openAt;
    private LocalDateTime closeAt;
    private Integer maxAttempts = 1;
    private boolean shuffleQuestions;
    private boolean shuffleOptions;
    private double negativeMarking;
    private boolean published;
    private boolean showExplanations = true;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<Question> questions = new ArrayList<>();

    // ---- Legacy single-question columns (pre-redesign) --------------------
    // Kept nullable so ddl-auto=update adds the new columns without touching
    // existing rows; LegacyQuizMigration copies each legacy row into a
    // Question + QuizOptions. New code must not read these fields.
    @Deprecated private String question;
    @Deprecated private String optionA;
    @Deprecated private String optionB;
    @Deprecated private String optionC;
    @Deprecated private String optionD;
    @Deprecated private String correctOption;

    public double totalMarks() {
        return questions.stream().mapToDouble(Question::getMarks).sum();
    }

    public boolean isOpenNow(LocalDateTime now) {
        return published
                && (openAt == null || !now.isBefore(openAt))
                && (closeAt == null || now.isBefore(closeAt));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public Integer getTimeLimitMinutes() { return timeLimitMinutes; }
    public void setTimeLimitMinutes(Integer timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; }
    public LocalDateTime getOpenAt() { return openAt; }
    public void setOpenAt(LocalDateTime openAt) { this.openAt = openAt; }
    public LocalDateTime getCloseAt() { return closeAt; }
    public void setCloseAt(LocalDateTime closeAt) { this.closeAt = closeAt; }
    public Integer getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(Integer maxAttempts) { this.maxAttempts = maxAttempts; }
    public boolean isShuffleQuestions() { return shuffleQuestions; }
    public void setShuffleQuestions(boolean shuffleQuestions) { this.shuffleQuestions = shuffleQuestions; }
    public boolean isShuffleOptions() { return shuffleOptions; }
    public void setShuffleOptions(boolean shuffleOptions) { this.shuffleOptions = shuffleOptions; }
    public double getNegativeMarking() { return negativeMarking; }
    public void setNegativeMarking(double negativeMarking) { this.negativeMarking = negativeMarking; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public boolean isShowExplanations() { return showExplanations; }
    public void setShowExplanations(boolean showExplanations) { this.showExplanations = showExplanations; }
    public List<Question> getQuestions() { return questions; }
    public void setQuestions(List<Question> questions) { this.questions = questions; }

    @Deprecated public String getQuestion() { return question; }
    @Deprecated public void setQuestion(String question) { this.question = question; }
    @Deprecated public String getOptionA() { return optionA; }
    @Deprecated public void setOptionA(String optionA) { this.optionA = optionA; }
    @Deprecated public String getOptionB() { return optionB; }
    @Deprecated public void setOptionB(String optionB) { this.optionB = optionB; }
    @Deprecated public String getOptionC() { return optionC; }
    @Deprecated public void setOptionC(String optionC) { this.optionC = optionC; }
    @Deprecated public String getOptionD() { return optionD; }
    @Deprecated public void setOptionD(String optionD) { this.optionD = optionD; }
    @Deprecated public String getCorrectOption() { return correctOption; }
    @Deprecated public void setCorrectOption(String correctOption) { this.correctOption = correctOption; }
}
