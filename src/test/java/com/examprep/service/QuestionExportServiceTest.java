package com.examprep.service;

import com.examprep.config.DatabaseManager;
import com.examprep.dao.QuestionDao;
import com.examprep.dao.SubjectDao;
import com.examprep.importing.ExcelQuestionParser;
import com.examprep.importing.QuestionImportRow;
import com.examprep.model.Question;
import com.examprep.model.Subject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionExportServiceTest {

    private QuestionExportService exportService;
    private SubjectDao subjectDao;
    private QuestionDao questionDao;

    @BeforeEach
    void setUp() {
        DatabaseManager.reinitForTesting();
        exportService = new QuestionExportService();
        subjectDao = new SubjectDao();
        questionDao = new QuestionDao();
    }

    @Test
    void exportToFileWritesAllQuestionsAndAnswers(@TempDir Path tempDir) throws Exception {
        Subject subject = subjectDao.create("Civics Export Only", null, true, true);
        Question question = new Question();
        question.setSubjectId(subject.getId());
        question.setPrompt("What is the capital of the Philippines?");
        question.setOptionA("Cebu");
        question.setOptionB("Manila");
        question.setOptionC("Davao");
        question.setOptionD("Baguio");
        question.setCorrectOption("B");
        question.setDifficulty("EASY");
        question.setExplanation("Manila is the capital.");
        question.setBatchLabel("adhoc-export-test");
        questionDao.create(question);

        Path out = tempDir.resolve("bank.xlsx");
        int count = exportService.exportToFile(out, subject.getId(), "adhoc-export-test");

        assertEquals(1, count);
        assertTrue(Files.isRegularFile(out));

        List<QuestionImportRow> rows = new ExcelQuestionParser().parse(
                new ByteArrayInputStream(Files.readAllBytes(out)));
        assertEquals(1, rows.size());
        QuestionImportRow row = rows.get(0);
        assertEquals("Civics Export Only", row.getSubject());
        assertEquals("What is the capital of the Philippines?", row.getPrompt());
        assertEquals("Manila", row.getOptionB());
        assertEquals("B", row.getCorrectOption());
        assertEquals("Manila is the capital.", row.getExplanation());
        assertEquals("adhoc-export-test", row.getBatchLabel());
    }

    @Test
    void loadQuestionsHonorsSubjectAndBatchFilters() throws Exception {
        Subject civics = subjectDao.create("Civics Filter Only", null, true, true);
        Subject math = subjectDao.create("Math Filter Only", null, true, true);

        createQuestion(civics.getId(), "Civics Q1", "batch-a");
        createQuestion(civics.getId(), "Civics Q2", "batch-b");
        createQuestion(math.getId(), "Math Q1", "batch-a");
        createQuestion(math.getId(), "Math unlabeled", null);

        assertTrue(exportService.loadQuestions(null, null).size() >= 4);
        assertEquals(2, exportService.loadQuestions(civics.getId(), null).size());
        assertEquals(2, exportService.loadQuestions(null, "batch-a").size());
        assertEquals(1, exportService.loadQuestions(civics.getId(), "batch-a").size());
        assertEquals(1, exportService.loadQuestions(math.getId(), QuestionImportService.UNLABELED_FILTER).size());
    }

    private void createQuestion(Long subjectId, String prompt, String batchLabel) throws Exception {
        Question question = new Question();
        question.setSubjectId(subjectId);
        question.setPrompt(prompt);
        question.setOptionA("A1");
        question.setOptionB("B1");
        question.setOptionC("C1");
        question.setOptionD("D1");
        question.setCorrectOption("A");
        question.setDifficulty("MEDIUM");
        question.setExplanation("Because.");
        question.setBatchLabel(batchLabel);
        questionDao.create(question);
    }
}
