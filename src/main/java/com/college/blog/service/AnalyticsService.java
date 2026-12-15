package com.college.blog.service;

import com.college.blog.entity.Attempt;
import com.college.blog.entity.AttemptAnswer;
import com.college.blog.entity.AttemptStatus;
import com.college.blog.entity.Question;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/** All aggregation lives here (never in templates); controllers only fetch + display. */
@Service
public class AnalyticsService {

    public record QuestionStat(Question question, int answered, double accuracyPercent, double avgMarksAwarded) {}
    public record GroupStat(String key, int answers, double accuracyPercent, boolean attained) {}
    public record RankedAttempt(Attempt attempt, double percent) {}
    public record QuizStats(int attempts, double averagePercent, double highestPercent, double lowestPercent,
                            double medianPercent, int[] distribution,
                            List<QuestionStat> perQuestion, List<QuestionStat> mostMissed,
                            List<GroupStat> byDifficulty, List<GroupStat> byBloom, List<GroupStat> byCourseOutcome,
                            List<RankedAttempt> ranked) {}
    public record StudentStats(List<Attempt> history, List<Double> trendPercents,
                               double myAveragePercent, double classAveragePercent,
                               List<GroupStat> byCourseOutcome,
                               List<GroupStat> strongTopics, List<GroupStat> weakTopics) {}

    public static double percent(Attempt attempt) {
        if (attempt.getMaxScore() <= 0) return 0.0;
        return attempt.getScore() * 100.0 / attempt.getMaxScore();
    }

    public static List<Attempt> submittedOnly(List<Attempt> attempts) {
        return attempts.stream().filter(a -> a.getStatus() != AttemptStatus.IN_PROGRESS).toList();
    }

    public QuizStats summarize(List<Attempt> attempts, List<Question> questions, double thresholdPercent) {
        List<Attempt> done = submittedOnly(attempts);
        List<Double> percents = done.stream().map(AnalyticsService::percent).sorted().toList();

        double avg = percents.isEmpty() ? 0 : percents.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double highest = percents.isEmpty() ? 0 : percents.get(percents.size() - 1);
        double lowest = percents.isEmpty() ? 0 : percents.get(0);
        double median = percents.isEmpty() ? 0 : median(percents);

        int[] distribution = new int[10];
        for (double p : percents) {
            int bucket = Math.min(9, (int) (p / 10));
            distribution[bucket]++;
        }

        Map<Long, List<AttemptAnswer>> answersByQuestion = new HashMap<>();
        for (Attempt a : done) {
            for (AttemptAnswer ans : a.getAnswers()) {
                answersByQuestion.computeIfAbsent(ans.getQuestion().getId(), k -> new ArrayList<>()).add(ans);
            }
        }
        List<QuestionStat> perQuestion = new ArrayList<>();
        for (Question q : questions) {
            List<AttemptAnswer> answers = answersByQuestion.getOrDefault(q.getId(), List.of());
            long full = answers.stream().filter(ans -> ans.getMarksAwarded() >= q.getMarks() - 0.001).count();
            double accuracy = answers.isEmpty() ? 0 : full * 100.0 / answers.size();
            double avgMarks = answers.isEmpty() ? 0
                    : answers.stream().mapToDouble(AttemptAnswer::getMarksAwarded).average().orElse(0);
            perQuestion.add(new QuestionStat(q, answers.size(), accuracy, avgMarks));
        }
        List<QuestionStat> mostMissed = perQuestion.stream()
                .filter(s -> s.answered() > 0)
                .sorted(Comparator.comparingDouble(QuestionStat::accuracyPercent))
                .limit(5).toList();

        List<AttemptAnswer> allAnswers = done.stream().flatMap(a -> a.getAnswers().stream()).toList();
        List<RankedAttempt> ranked = done.stream()
                .map(a -> new RankedAttempt(a, percent(a)))
                .sorted(Comparator.comparingDouble(RankedAttempt::percent).reversed())
                .toList();

        return new QuizStats(done.size(), avg, highest, lowest, median, distribution,
                perQuestion, mostMissed,
                groupBy(allAnswers, ans -> ans.getQuestion().getDifficulty(), thresholdPercent),
                groupBy(allAnswers, ans -> ans.getQuestion().getBloomLevel(), thresholdPercent),
                groupBy(allAnswers, ans -> ans.getQuestion().getCourseOutcome(), thresholdPercent),
                ranked);
    }

    public StudentStats summarizeStudent(List<Attempt> mine, List<Attempt> allSubmitted, double thresholdPercent) {
        List<Attempt> history = submittedOnly(mine).stream()
                .sorted(Comparator.comparing(Attempt::getStartedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        List<Double> trend = history.stream().map(AnalyticsService::percent).toList();
        double myAvg = trend.isEmpty() ? 0 : trend.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        List<Double> classPercents = submittedOnly(allSubmitted).stream().map(AnalyticsService::percent).toList();
        double classAvg = classPercents.isEmpty() ? 0
                : classPercents.stream().mapToDouble(Double::doubleValue).average().orElse(0);

        List<AttemptAnswer> myAnswers = history.stream().flatMap(a -> a.getAnswers().stream()).toList();
        List<GroupStat> byCo = groupBy(myAnswers, ans -> ans.getQuestion().getCourseOutcome(), thresholdPercent);
        List<GroupStat> strong = byCo.stream().filter(GroupStat::attained)
                .sorted(Comparator.comparingDouble(GroupStat::accuracyPercent).reversed()).toList();
        List<GroupStat> weak = byCo.stream().filter(g -> !g.attained())
                .sorted(Comparator.comparingDouble(GroupStat::accuracyPercent)).toList();
        return new StudentStats(history, trend, myAvg, classAvg, byCo, strong, weak);
    }

    static double median(List<Double> sorted) {
        int n = sorted.size();
        if (n % 2 == 1) return sorted.get(n / 2);
        return (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }

    static List<GroupStat> groupBy(List<AttemptAnswer> answers,
                                   java.util.function.Function<AttemptAnswer, String> keyFn,
                                   double thresholdPercent) {
        Map<String, List<AttemptAnswer>> groups = new LinkedHashMap<>();
        for (AttemptAnswer ans : answers) {
            String key = keyFn.apply(ans);
            if (key == null || key.isBlank()) key = "Untagged";
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(ans);
        }
        return groups.entrySet().stream().map(e -> {
            double totalMarks = e.getValue().stream().mapToDouble(a -> a.getQuestion().getMarks()).sum();
            double awarded = e.getValue().stream().mapToDouble(AttemptAnswer::getMarksAwarded).sum();
            double accuracy = totalMarks <= 0 ? 0 : Math.max(0, awarded * 100.0 / totalMarks);
            return new GroupStat(e.getKey(), e.getValue().size(), accuracy, accuracy >= thresholdPercent);
        }).sorted(Comparator.comparingDouble(GroupStat::accuracyPercent).reversed()).collect(Collectors.toList());
    }
}
