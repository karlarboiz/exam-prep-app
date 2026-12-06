package com.examprep.model;

/**
 * One diagnostic follow-up email per user. Due means the diagnostic is still
 * incomplete after the configured delay. Abandoned means an in-progress attempt
 * was left unfinished.
 */
public enum UserFollowUpKind {
    DIAGNOSTIC_DUE,
    DIAGNOSTIC_ABANDONED;

    public static UserFollowUpKind fromString(String value) {
        return UserFollowUpKind.valueOf(value);
    }
}
