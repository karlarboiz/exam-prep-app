package com.examprep.service;

import com.examprep.dao.QuestionDao;
import com.examprep.model.Question;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

/**
 * Ad-hoc export of the question bank (prompts, options, correct answers, explanations)
 * to the same Excel shape used by admin import/export.
 */
public class QuestionExportService {

    private final QuestionDao questionDao;
    private final QuestionImportService importService;

    public QuestionExportService() {
        this(new QuestionDao(), new QuestionImportService());
    }

    QuestionExportService(QuestionDao questionDao, QuestionImportService importService) {
        this.questionDao = questionDao;
        this.importService = importService;
    }

    /**
     * Load questions with the same filters as {@code GET /admin/questions?action=export}.
     *
     * @param subjectId   optional subject id, or {@code null} for all subjects
     * @param batchFilter optional batch label; {@link QuestionImportService#UNLABELED_FILTER}
     *                    selects unlabeled rows; blank means no batch filter
     */
    public List<Question> loadQuestions(Long subjectId, String batchFilter) throws SQLException {
        if (QuestionImportService.UNLABELED_FILTER.equals(batchFilter)) {
            return questionDao.findFiltered(subjectId, null, true);
        }
        String batchLabel = (batchFilter == null || batchFilter.isBlank()) ? null : batchFilter;
        return questionDao.findFiltered(subjectId, batchLabel, false);
    }

    public void exportQuestions(List<Question> questions, OutputStream out) throws IOException, SQLException {
        importService.exportQuestions(questions, out);
    }

    /**
     * Write the filtered bank to {@code outputPath} and return how many rows were written.
     */
    public int exportToFile(Path outputPath, Long subjectId, String batchFilter)
            throws IOException, SQLException {
        List<Question> questions = loadQuestions(subjectId, batchFilter);
        Path parent = outputPath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (OutputStream out = Files.newOutputStream(outputPath)) {
            exportQuestions(questions, out);
        }
        return questions.size();
    }
}
