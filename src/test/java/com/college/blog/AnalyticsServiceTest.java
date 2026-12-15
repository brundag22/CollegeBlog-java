package com.college.blog;

import com.college.blog.entity.*;
import com.college.blog.service.AnalyticsService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsServiceTest {

    private final AnalyticsService analytics = new AnalyticsService();

    private Question question(long id, String difficulty, String bloom, String co, double marks) {
        Question q = new Question();
        q.setId(id);
        q.setText("Q" + id);
        q.setDifficulty(difficulty);
        q.setBloomLevel(bloom);
        q.setCourseOutcome(co);
        q.setMarks(marks);
        return q;
    }

    private Attempt attempt(double score, double max, Question q, double awarded) {
        Attempt a = new Attempt();
        a.setStatus(AttemptStatus.SUBMITTED);
        a.setScore(score);
        a.setMaxScore(max);
        a.setStartedAt(LocalDateTime.now());
        AttemptAnswer ans = new AttemptAnswer();
        ans.setAttempt(a);
        ans.setQuestion(q);
        ans.setMarksAwarded(awarded);
        a.setAnswers(new java.util.ArrayList<>(List.of(ans)));
        return a;
    }

    @Test
    void computesAverageMedianHighLowAndDistribution() {
        Question q = question(1, "EASY", "REMEMBER", "CO1", 10);
        List<Attempt> attempts = List.of(
                attempt(0, 10, q, 0),
                attempt(5, 10, q, 5),
                attempt(9, 10, q, 9),
                attempt(10, 10, q, 10));
        var stats = analytics.summarize(attempts, List.of(q), 60);
        assertEquals(4, stats.attempts());
        assertEquals(60.0, stats.averagePercent(), 0.001);
        assertEquals(100.0, stats.highestPercent(), 0.001);
        assertEquals(0.0, stats.lowestPercent(), 0.001);
        assertEquals(70.0, stats.medianPercent(), 0.001); // median of 0,50,90,100
        assertEquals(1, stats.distribution()[0]);
        assertEquals(1, stats.distribution()[5]);
        assertEquals(2, stats.distribution()[9]);
    }

    @Test
    void perQuestionAccuracyAndMostMissed() {
        Question easy = question(1, "EASY", "REMEMBER", "CO1", 2);
        Question hard = question(2, "HARD", "ANALYZE", "CO2", 2);
        Attempt a1 = attempt(4, 4, easy, 2);
        a1.getAnswers().add(answer(a1, hard, 0));
        Attempt a2 = attempt(2, 4, easy, 2);
        a2.getAnswers().add(answer(a2, hard, 0));
        var stats = analytics.summarize(List.of(a1, a2), List.of(easy, hard), 60);
        assertEquals(100.0, stats.perQuestion().get(0).accuracyPercent(), 0.001);
        assertEquals(0.0, stats.perQuestion().get(1).accuracyPercent(), 0.001);
        assertEquals(2L, stats.mostMissed().get(0).question().getId());
        // difficulty: HARD group accuracy 0
        assertEquals(0.0, stats.byDifficulty().stream()
                .filter(g -> g.key().equals("HARD")).findFirst().orElseThrow().accuracyPercent(), 0.001);
    }

    @Test
    void bloomAndCoAttainmentUseThreshold() {
        Question q = question(1, "MEDIUM", "APPLY", "CO1", 10);
        List<Attempt> attempts = List.of(attempt(8, 10, q, 8), attempt(4, 10, q, 4));
        var stats = analytics.summarize(attempts, List.of(q), 60);
        // 12/20 = 60% -> attained at exactly the threshold
        var bloom = stats.byBloom().get(0);
        assertEquals("APPLY", bloom.key());
        assertTrue(bloom.attained());
        var stricter = analytics.summarize(attempts, List.of(q), 61);
        assertFalse(stricter.byCourseOutcome().get(0).attained());
    }

    @Test
    void studentStatsStrongWeakAndClassAverage() {
        Question co1 = question(1, "EASY", "REMEMBER", "CO1", 10);
        Question co2 = question(2, "HARD", "ANALYZE", "CO2", 10);
        Attempt mine1 = attempt(10, 20, co1, 10);
        mine1.getAnswers().add(answer(mine1, co2, 0));
        mine1.setStartedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        Attempt other = attempt(5, 10, co1, 5);
        var stats = analytics.summarizeStudent(List.of(mine1), List.of(mine1, other), 60);
        assertEquals(50.0, stats.myAveragePercent(), 0.001);
        assertEquals(50.0, stats.classAveragePercent(), 0.001);
        assertEquals(List.of("CO1"), stats.strongTopics().stream().map(g -> g.key()).toList());
        assertEquals(List.of("CO2"), stats.weakTopics().stream().map(g -> g.key()).toList());
    }

    @Test
    void inProgressAttemptsAreExcluded() {
        Question q = question(1, "EASY", "REMEMBER", "CO1", 10);
        Attempt live = attempt(10, 10, q, 10);
        live.setStatus(AttemptStatus.IN_PROGRESS);
        var stats = analytics.summarize(List.of(live), List.of(q), 60);
        assertEquals(0, stats.attempts());
    }

    private AttemptAnswer answer(Attempt a, Question q, double awarded) {
        AttemptAnswer ans = new AttemptAnswer();
        ans.setAttempt(a);
        ans.setQuestion(q);
        ans.setMarksAwarded(awarded);
        return ans;
    }
}
