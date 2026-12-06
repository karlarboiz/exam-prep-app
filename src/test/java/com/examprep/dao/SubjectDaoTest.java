package com.examprep.dao;

import com.examprep.model.ExamLevel;
import com.examprep.model.Subject;
import com.examprep.support.DatabaseTestSupport;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubjectDaoTest extends DatabaseTestSupport {

    private final SubjectDao subjectDao = new SubjectDao();

    @Test
    void seedSubjectIsVisibleToBothExamLevels() throws Exception {
        List<Subject> professional = subjectDao.findByExamLevel(ExamLevel.PROFESSIONAL);
        List<Subject> subProfessional = subjectDao.findByExamLevel(ExamLevel.SUB_PROFESSIONAL);

        assertFalse(professional.isEmpty(), "seed subject should appear for PROFESSIONAL");
        assertFalse(subProfessional.isEmpty(), "seed subject should appear for SUB_PROFESSIONAL");
        assertTrue(professional.stream().anyMatch(s -> "General Knowledge".equals(s.getName())));
        assertTrue(subProfessional.stream().anyMatch(s -> "General Knowledge".equals(s.getName())));
    }

    @Test
    void findByExamLevelUsesCseSubtestOrder() throws Exception {
        List<Subject> professional = subjectDao.findByExamLevel(ExamLevel.PROFESSIONAL);
        List<String> names = professional.stream().map(Subject::getName).toList();

        int verbal = names.indexOf("Verbal Ability");
        int numerical = names.indexOf("Numerical Ability");
        int analytical = names.indexOf("Analytical Ability");
        int generalInfo = names.indexOf("General Information");

        assertTrue(verbal >= 0 && numerical > verbal, "Verbal before Numerical");
        assertTrue(analytical > numerical, "Numerical before Analytical");
        assertTrue(generalInfo > analytical, "Analytical before General Information");
        assertFalse(names.contains("Clerical Ability"), "Clerical is Subprofessional-only");
    }
}
