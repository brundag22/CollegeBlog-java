package com.college.blog.dto;

import com.college.blog.entity.QuestionType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Form backing object for the teacher quiz editor (indexed questions/options). */
public class QuizForm {

    private Long id;
    private String title;
    private String subjectName;
    private Integer timeLimitMinutes;
    private LocalDateTime openAt;
    private LocalDateTime closeAt;
    private Integer maxAttempts = 1;
    private boolean shuffleQuestions;
    private boolean shuffleOptions;
    private double negativeMarking;
    private boolean published;
    private boolean showExplanations = true;
    private List<QuestionForm> questions = new ArrayList<>();

    public static class QuestionForm {
        private String text;
        private QuestionType type = QuestionType.SINGLE_CORRECT;
        private double marks = 1.0;
        private String difficulty = "MEDIUM";
        private String bloomLevel;
        private String courseOutcome;
        private String explanation;
        private List<OptionForm> options = new ArrayList<>();

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public QuestionType getType() { return type; }
        public void setType(QuestionType type) { this.type = type; }
        public double getMarks() { return marks; }
        public void setMarks(double marks) { this.marks = marks; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public String getBloomLevel() { return bloomLevel; }
        public void setBloomLevel(String bloomLevel) { this.bloomLevel = bloomLevel; }
        public String getCourseOutcome() { return courseOutcome; }
        public void setCourseOutcome(String courseOutcome) { this.courseOutcome = courseOutcome; }
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
        public List<OptionForm> getOptions() { return options; }
        public void setOptions(List<OptionForm> options) { this.options = options; }
    }

    public static class OptionForm {
        private String text;
        private boolean correct;
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public boolean isCorrect() { return correct; }
        public void setCorrect(boolean correct) { this.correct = correct; }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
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
    public List<QuestionForm> getQuestions() { return questions; }
    public void setQuestions(List<QuestionForm> questions) { this.questions = questions; }
}
