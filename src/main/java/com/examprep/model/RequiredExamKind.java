package com.examprep.model;

/**
 * Kind of required exam a student still needs to answer.
 * Optional practice is never represented here.
 */
public enum RequiredExamKind {
    DIAGNOSTIC,
    WEEKLY_EXAM,
    CHECKPOINT;

    public static RequiredExamKind fromString(String value) {
        return RequiredExamKind.valueOf(value);
    }
}
