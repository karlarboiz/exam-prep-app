package com.examprep.model;

/**
 * How urgent an outstanding required exam is for the student.
 */
public enum RequiredExamSeverity {
    /** Still within the window; nudge. */
    DUE,
    /** Week ended without completion (weekly / checkpoint). */
    MISSED,
    /** Diagnostic gate still open (includes expired attempts that require retake). */
    INCOMPLETE;

    public static RequiredExamSeverity fromString(String value) {
        return RequiredExamSeverity.valueOf(value);
    }
}
