package com.examprep.model;

/**
 * View/DTO for one outstanding required exam the student must still answer.
 * Not a persisted entity; used by dashboard / diagnostic landing attributes.
 */
public class RequiredExamNotice {

    private RequiredExamKind kind;
    private RequiredExamSeverity severity;
    private String ctaPath;
    private Long regimenId;
    private Long attemptId;
    private boolean followUpSent;
    private String followUpEmail;

    public RequiredExamKind getKind() {
        return kind;
    }

    public void setKind(RequiredExamKind kind) {
        this.kind = kind;
    }

    public RequiredExamSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(RequiredExamSeverity severity) {
        this.severity = severity;
    }

    public String getCtaPath() {
        return ctaPath;
    }

    public void setCtaPath(String ctaPath) {
        this.ctaPath = ctaPath;
    }

    public Long getRegimenId() {
        return regimenId;
    }

    public void setRegimenId(Long regimenId) {
        this.regimenId = regimenId;
    }

    public Long getAttemptId() {
        return attemptId;
    }

    public void setAttemptId(Long attemptId) {
        this.attemptId = attemptId;
    }

    public boolean isFollowUpSent() {
        return followUpSent;
    }

    public void setFollowUpSent(boolean followUpSent) {
        this.followUpSent = followUpSent;
    }

    public String getFollowUpEmail() {
        return followUpEmail;
    }

    public void setFollowUpEmail(String followUpEmail) {
        this.followUpEmail = followUpEmail;
    }
}
