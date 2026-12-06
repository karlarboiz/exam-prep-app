package com.examprep.util;

import com.examprep.model.Question;
import com.examprep.model.Subject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CseSubjectOrderTest {

    @Test
    void sortsSubjectsInCseSubtestOrder() {
        List<Subject> subjects = new ArrayList<>();
        subjects.add(subject(1, "General Knowledge"));
        subjects.add(subject(2, "Clerical Ability"));
        subjects.add(subject(3, "Verbal Ability"));
        subjects.add(subject(4, "Numerical Ability"));
        subjects.add(subject(5, "Analytical Ability"));
        subjects.add(subject(6, "General Information"));

        CseSubjectOrder.sortSubjects(subjects);

        assertEquals(List.of(
                "Verbal Ability",
                "Numerical Ability",
                "Analytical Ability",
                "Clerical Ability",
                "General Information",
                "General Knowledge"
        ), subjects.stream().map(Subject::getName).toList());
    }

    @Test
    void constitutionAliasGroupsWithGeneralInformation() {
        assertEquals(
                CseSubjectOrder.rank("General Information"),
                CseSubjectOrder.rank("Philippine 1987 Constitution"));
        assertTrue(CseSubjectOrder.rank("Verbal Ability") < CseSubjectOrder.rank("Philippine Constitution"));
    }

    @Test
    void groupsQuestionIdsIntoSubjectBlocksPreservingRelativeOrder() {
        List<Question> resolved = List.of(
                question(10, "Numerical Ability"),
                question(11, "Verbal Ability"),
                question(12, "Numerical Ability"),
                question(13, "Verbal Ability"),
                question(14, "General Information")
        );
        // Checkbox / pick order was Numerical, Verbal, Numerical, GI, Verbal
        List<Long> picked = List.of(10L, 11L, 12L, 14L, 13L);

        List<Long> grouped = CseSubjectOrder.groupQuestionIds(picked, resolved);

        assertEquals(List.of(11L, 13L, 10L, 12L, 14L), grouped);
    }

    @Test
    void distinctSubjectNamesFollowCseOrder() {
        List<Question> questions = List.of(
                question(1, "General Knowledge"),
                question(2, "Verbal Ability"),
                question(3, "Numerical Ability"),
                question(4, "Verbal Ability")
        );

        assertEquals(
                List.of("Verbal Ability", "Numerical Ability", "General Knowledge"),
                CseSubjectOrder.distinctSubjectNames(questions));
    }

    private static Subject subject(long id, String name) {
        Subject subject = new Subject();
        subject.setId(id);
        subject.setName(name);
        return subject;
    }

    private static Question question(long id, String subjectName) {
        Question question = new Question();
        question.setId(id);
        question.setSubjectName(subjectName);
        return question;
    }
}
