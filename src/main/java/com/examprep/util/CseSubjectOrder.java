package com.examprep.util;

import com.examprep.model.Question;
import com.examprep.model.Subject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Canonical CSE-PPT subtest (subject) order for sampling and exam presentation.
 * Matches the app convention in docs/content/cse-question-blueprint.md.
 * Philippine Constitution items belong under General Information, not a separate subtest.
 */
public final class CseSubjectOrder {

    private static final List<String> CANONICAL = List.of(
            "Verbal Ability",
            "Numerical Ability",
            "Analytical Ability",
            "Clerical Ability",
            "General Information",
            "General Knowledge"
    );

    private static final Map<String, Integer> RANK_BY_KEY = buildRankMap();

    private CseSubjectOrder() {
    }

    public static int rank(String subjectName) {
        if (subjectName == null || subjectName.isBlank()) {
            return CANONICAL.size() + 1_000;
        }
        Integer known = RANK_BY_KEY.get(normalize(subjectName));
        if (known != null) {
            return known;
        }
        return CANONICAL.size() + Math.floorMod(normalize(subjectName).hashCode(), 900);
    }

    public static void sortSubjects(List<Subject> subjects) {
        if (subjects == null || subjects.size() < 2) {
            return;
        }
        subjects.sort(Comparator
                .comparingInt((Subject s) -> rank(s.getName()))
                .thenComparing(s -> s.getName() == null ? "" : s.getName(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(s -> s.getId() == null ? 0L : s.getId()));
    }

    public static void sortQuestions(List<Question> questions) {
        if (questions == null || questions.size() < 2) {
            return;
        }
        List<Question> copy = new ArrayList<>(questions);
        Map<Long, Integer> originalIndex = new HashMap<>();
        for (int i = 0; i < copy.size(); i++) {
            Question q = copy.get(i);
            if (q.getId() != null) {
                originalIndex.putIfAbsent(q.getId(), i);
            }
        }
        questions.sort(Comparator
                .comparingInt((Question q) -> rank(q.getSubjectName()))
                .thenComparingInt(q -> originalIndex.getOrDefault(q.getId(), 0))
                .thenComparing(q -> q.getId() == null ? 0L : q.getId()));
    }

    /**
     * Reorders question ids into CSE subject blocks while keeping relative order
     * within each subject (stable with respect to {@code questionIds}).
     */
    public static List<Long> groupQuestionIds(List<Long> questionIds, List<Question> resolved) {
        if (questionIds == null || questionIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Question> byId = new LinkedHashMap<>();
        if (resolved != null) {
            for (Question q : resolved) {
                if (q.getId() != null) {
                    byId.put(q.getId(), q);
                }
            }
        }
        List<Question> ordered = new ArrayList<>();
        List<Long> missing = new ArrayList<>();
        for (Long id : questionIds) {
            if (id == null) {
                continue;
            }
            Question q = byId.get(id);
            if (q != null) {
                ordered.add(q);
            } else {
                missing.add(id);
            }
        }
        sortQuestions(ordered);
        List<Long> result = new ArrayList<>(ordered.size() + missing.size());
        for (Question q : ordered) {
            result.add(q.getId());
        }
        result.addAll(missing);
        return List.copyOf(result);
    }

    public static List<String> distinctSubjectNames(List<Question> questions) {
        if (questions == null || questions.isEmpty()) {
            return List.of();
        }
        Map<String, Boolean> seen = new LinkedHashMap<>();
        List<Question> sorted = new ArrayList<>(questions);
        sortQuestions(sorted);
        for (Question q : sorted) {
            String name = q.getSubjectName();
            if (name != null && !name.isBlank()) {
                seen.putIfAbsent(name, Boolean.TRUE);
            }
        }
        return List.copyOf(seen.keySet());
    }

    private static Map<String, Integer> buildRankMap() {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < CANONICAL.size(); i++) {
            map.put(normalize(CANONICAL.get(i)), i);
        }
        // Common aliases / topic-as-subject mistakes → General Information block
        int gi = map.get(normalize("General Information"));
        map.put(normalize("Philippine 1987 Constitution"), gi);
        map.put(normalize("Philippine Constitution"), gi);
        map.put(normalize("1987 Constitution"), gi);
        map.put(normalize("Constitution"), gi);
        return Map.copyOf(map);
    }

    private static String normalize(String name) {
        return name.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
