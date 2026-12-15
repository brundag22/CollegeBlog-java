package com.college.blog.service;

import com.college.blog.dto.QuizForm;
import com.college.blog.entity.*;
import com.college.blog.repository.QuizRepository;
import com.college.blog.repository.SubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class TeacherQuizService {

    private final QuizRepository quizRepository;
    private final SubjectRepository subjectRepository;

    public TeacherQuizService(QuizRepository quizRepository, SubjectRepository subjectRepository) {
        this.quizRepository = quizRepository;
        this.subjectRepository = subjectRepository;
    }

    public record ImportResult(Quiz quiz, List<String> errors, int imported) {}

    @Transactional
    public Quiz save(QuizForm form, User teacher) {
        Quiz quiz = form.getId() == null ? new Quiz() : quizRepository.findById(form.getId())
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found"));
        quiz.setTitle(required(form.getTitle(), "Quiz title is required"));
        if (form.getSubjectName() != null && !form.getSubjectName().isBlank()) {
            Subject subject = subjectRepository.findByNameIgnoreCase(form.getSubjectName().trim())
                    .orElseGet(() -> {
                        Subject s = new Subject();
                        s.setName(form.getSubjectName().trim());
                        return subjectRepository.save(s);
                    });
            quiz.setSubject(subject);
        }
        quiz.setCreatedBy(teacher);
        quiz.setTimeLimitMinutes(form.getTimeLimitMinutes());
        quiz.setOpenAt(form.getOpenAt());
        quiz.setCloseAt(form.getCloseAt());
        quiz.setMaxAttempts(form.getMaxAttempts() == null || form.getMaxAttempts() < 1 ? 1 : form.getMaxAttempts());
        quiz.setShuffleQuestions(form.isShuffleQuestions());
        quiz.setShuffleOptions(form.isShuffleOptions());
        quiz.setNegativeMarking(Math.max(0, form.getNegativeMarking()));
        quiz.setPublished(form.isPublished());
        quiz.setShowExplanations(form.isShowExplanations());

        quiz.getQuestions().clear();
        int questionCount = 0;
        for (QuizForm.QuestionForm qf : form.getQuestions()) {
            if (qf.getText() == null || qf.getText().isBlank()) continue;
            Question q = toQuestion(qf);
            q.setQuiz(quiz);
            quiz.getQuestions().add(q);
            questionCount++;
        }
        if (questionCount == 0) {
            throw new IllegalArgumentException("Add at least one question");
        }
        return quizRepository.save(quiz);
    }

    @Transactional(readOnly = true)
    public QuizForm toForm(Quiz quiz) {
        QuizForm form = new QuizForm();
        form.setId(quiz.getId());
        form.setTitle(quiz.getTitle());
        form.setSubjectName(quiz.getSubject() == null ? "" : quiz.getSubject().getName());
        form.setTimeLimitMinutes(quiz.getTimeLimitMinutes());
        form.setOpenAt(quiz.getOpenAt());
        form.setCloseAt(quiz.getCloseAt());
        form.setMaxAttempts(quiz.getMaxAttempts());
        form.setShuffleQuestions(quiz.isShuffleQuestions());
        form.setShuffleOptions(quiz.isShuffleOptions());
        form.setNegativeMarking(quiz.getNegativeMarking());
        form.setPublished(quiz.isPublished());
        form.setShowExplanations(quiz.isShowExplanations());
        for (Question q : quiz.getQuestions()) {
            QuizForm.QuestionForm qf = new QuizForm.QuestionForm();
            qf.setText(q.getText());
            qf.setType(q.getType());
            qf.setMarks(q.getMarks());
            qf.setDifficulty(q.getDifficulty());
            qf.setBloomLevel(q.getBloomLevel());
            qf.setCourseOutcome(q.getCourseOutcome());
            qf.setExplanation(q.getExplanation());
            for (QuizOption o : q.getOptions()) {
                QuizForm.OptionForm of = new QuizForm.OptionForm();
                of.setText(o.getText());
                of.setCorrect(o.isCorrect());
                qf.getOptions().add(of);
            }
            form.getQuestions().add(qf);
        }
        return form;
    }

    /** Deep-copies a bank question into a quiz (the reusable question bank). */
    @Transactional
    public void reuseQuestion(Question source, Quiz quiz) {
        QuizForm.QuestionForm copy = new QuizForm.QuestionForm();
        copy.setText(source.getText());
        copy.setType(source.getType());
        copy.setMarks(source.getMarks());
        copy.setDifficulty(source.getDifficulty());
        copy.setBloomLevel(source.getBloomLevel());
        copy.setCourseOutcome(source.getCourseOutcome());
        copy.setExplanation(source.getExplanation());
        for (QuizOption o : source.getOptions()) {
            QuizForm.OptionForm of = new QuizForm.OptionForm();
            of.setText(o.getText());
            of.setCorrect(o.isCorrect());
            copy.getOptions().add(of);
        }
        Question q = toQuestion(copy);
        q.setQuiz(quiz);
        quiz.getQuestions().add(q);
        quizRepository.save(quiz);
    }

    @Transactional
    public ImportResult importCsv(MultipartFile file, String title, String subjectName, User teacher) throws Exception {
        List<String> errors = new ArrayList<>();
        Quiz quiz = new Quiz();
        quiz.setTitle(title == null || title.isBlank() ? "Imported quiz" : title);
        quiz.setCreatedBy(teacher);
        if (subjectName != null && !subjectName.isBlank()) {
            Subject subject = subjectRepository.findByNameIgnoreCase(subjectName.trim())
                    .orElseGet(() -> {
                        Subject s = new Subject();
                        s.setName(subjectName.trim());
                        return subjectRepository.save(s);
                    });
            quiz.setSubject(subject);
        }

        int imported = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) continue;
                List<String> cols = splitCsv(line);
                if (lineNo == 1 && cols.get(0).equalsIgnoreCase("question")) continue; // header
                try {
                    QuizForm.QuestionForm qf = fromCsvRow(cols);
                    Question q = toQuestion(qf);
                    q.setQuiz(quiz);
                    quiz.getQuestions().add(q);
                    imported++;
                } catch (IllegalArgumentException e) {
                    errors.add("Line " + lineNo + ": " + e.getMessage());
                }
            }
        }
        if (imported == 0) {
            return new ImportResult(null, errors, 0);
        }
        return new ImportResult(quizRepository.save(quiz), errors, imported);
    }

    private QuizForm.QuestionForm fromCsvRow(List<String> cols) {
        // question,type,marks,difficulty,bloom,co,opt1,opt2,opt3,opt4,correct(; sep, 1-based),explanation
        while (cols.size() < 12) cols.add("");
        QuizForm.QuestionForm qf = new QuizForm.QuestionForm();
        qf.setText(cols.get(0).trim());
        try {
            qf.setType(cols.get(1).isBlank() ? QuestionType.SINGLE_CORRECT : QuestionType.valueOf(cols.get(1).trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown type '" + cols.get(1) + "'");
        }
        try {
            qf.setMarks(cols.get(2).isBlank() ? 1.0 : Double.parseDouble(cols.get(2).trim()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("marks is not a number");
        }
        qf.setDifficulty(cols.get(3).isBlank() ? "MEDIUM" : cols.get(3).trim().toUpperCase());
        qf.setBloomLevel(blankToNull(cols.get(4)));
        qf.setCourseOutcome(blankToNull(cols.get(5)));
        java.util.Set<Integer> correct = new java.util.HashSet<>();
        for (String part : cols.get(10).split("[;]")) {
            if (!part.isBlank()) correct.add(Integer.parseInt(part.trim()));
        }
        for (int i = 0; i < 4; i++) {
            QuizForm.OptionForm of = new QuizForm.OptionForm();
            of.setText(cols.get(6 + i).trim());
            of.setCorrect(correct.contains(i + 1));
            qf.getOptions().add(of);
        }
        qf.setExplanation(blankToNull(cols.get(11)));
        return qf;
    }

    private Question toQuestion(QuizForm.QuestionForm qf) {
        required(qf.getText(), "Question text is required");
        Question q = new Question();
        q.setText(qf.getText().trim());
        q.setType(qf.getType() == null ? QuestionType.SINGLE_CORRECT : qf.getType());
        q.setMarks(qf.getMarks() <= 0 ? 1.0 : qf.getMarks());
        q.setDifficulty(qf.getDifficulty() == null ? "MEDIUM" : qf.getDifficulty().toUpperCase());
        q.setBloomLevel(blankToNull(qf.getBloomLevel()));
        q.setCourseOutcome(blankToNull(qf.getCourseOutcome()));
        q.setExplanation(blankToNull(qf.getExplanation()));

        int optionCount = 0;
        int correctCount = 0;
        int index = 0;
        for (QuizForm.OptionForm of : qf.getOptions()) {
            if (of.getText() == null || of.getText().isBlank()) continue;
            QuizOption o = new QuizOption();
            o.setText(of.getText().trim());
            o.setCorrect(of.isCorrect());
            o.setOrderIndex(index++);
            q.addOption(o);
            optionCount++;
            if (of.isCorrect()) correctCount++;
        }
        if (optionCount < 2) throw new IllegalArgumentException("Question '" + qf.getText() + "' needs at least 2 options");
        if (correctCount < 1) throw new IllegalArgumentException("Question '" + qf.getText() + "' has no correct option");
        if (q.getType() != QuestionType.MULTI_CORRECT && correctCount != 1) {
            throw new IllegalArgumentException("Question '" + qf.getText() + "' must have exactly 1 correct option");
        }
        return q;
    }

    static List<String> splitCsv(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else inQuotes = false;
                } else cur.append(c);
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                out.add(cur.toString()); cur.setLength(0);
            } else cur.append(c);
        }
        out.add(cur.toString());
        return out;
    }

    private String required(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
