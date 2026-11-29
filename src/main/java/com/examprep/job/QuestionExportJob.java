package com.examprep.job;

import com.examprep.config.DatabaseManager;
import com.examprep.service.QuestionExportService;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;

/**
 * Ad-hoc CLI to dump questions and answers from the configured H2 database to Excel.
 *
 * <pre>
 * mvn -q exec:java -Dexec.mainClass=com.examprep.job.QuestionExportJob \
 *   -Dexec.args="path/to/questions.xlsx"
 * mvn -q exec:java -Dexec.mainClass=com.examprep.job.QuestionExportJob \
 *   -Dexec.args="path/to/questions.xlsx 3 cse-import-2026-08-23"
 * </pre>
 */
public final class QuestionExportJob {

    private QuestionExportJob() {
    }

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 3 || args[0].isBlank()) {
            printUsage();
            System.exit(2);
            return;
        }

        Path output = Path.of(args[0]);
        if (!output.getFileName().toString().toLowerCase().endsWith(".xlsx")) {
            System.err.println("Only .xlsx output is supported");
            System.exit(1);
            return;
        }

        Long subjectId;
        try {
            subjectId = parseSubjectId(args.length >= 2 ? args[1] : null);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
            return;
        }

        String batchFilter = args.length >= 3 ? args[2].trim() : null;
        if (batchFilter != null && batchFilter.isBlank()) {
            batchFilter = null;
        }

        DatabaseManager.init();
        try {
            int count = new QuestionExportService().exportToFile(output, subjectId, batchFilter);
            System.out.println("Exported: " + count);
            System.out.println("Wrote: " + output.toAbsolutePath());
            System.exit(0);
        } catch (IOException e) {
            System.err.println("Failed to write Excel: " + e.getMessage());
            System.exit(1);
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            System.exit(1);
        } finally {
            DatabaseManager.shutdown();
        }
    }

    private static Long parseSubjectId(String raw) {
        if (raw == null || raw.isBlank() || "-".equals(raw)) {
            return null;
        }
        try {
            long id = Long.parseLong(raw);
            if (id < 1) {
                throw new IllegalArgumentException("subjectId must be a positive number or -");
            }
            return id;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("subjectId must be a positive number or -");
        }
    }

    private static void printUsage() {
        System.err.println("Usage: QuestionExportJob <path-to-output.xlsx> [subjectId|-] [batchLabel]");
        System.err.println("  subjectId   optional numeric id, or - for all subjects");
        System.err.println("  batchLabel  optional; use __unlabeled__ for rows with no batch");
    }
}
