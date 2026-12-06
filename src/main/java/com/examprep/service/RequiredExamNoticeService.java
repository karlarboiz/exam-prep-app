package com.examprep.service;

import com.examprep.config.AppConfig;
import com.examprep.dao.AccessGrantDao;
import com.examprep.dao.AttemptDao;
import com.examprep.dao.ExamDao;
import com.examprep.dao.RegimenFollowUpDao;
import com.examprep.dao.UserDao;
import com.examprep.dao.UserFollowUpDao;
import com.examprep.dao.WeeklyRegimenDao;
import com.examprep.model.AccessGrant;
import com.examprep.model.AttemptKind;
import com.examprep.model.AttemptStatus;
import com.examprep.model.Exam;
import com.examprep.model.ExamAttempt;
import com.examprep.model.FollowUpKind;
import com.examprep.model.RequiredExamKind;
import com.examprep.model.RequiredExamNotice;
import com.examprep.model.RequiredExamSeverity;
import com.examprep.model.Role;
import com.examprep.model.User;
import com.examprep.model.UserFollowUpKind;
import com.examprep.model.WeeklyDashboard;
import com.examprep.model.WeeklyRegimen;
import com.examprep.model.WeeklyRegimenStatus;

import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Aggregates outstanding required exams (diagnostic, weekly, checkpoint).
 * Never includes optional practice.
 */
public class RequiredExamNoticeService {

    private static final String CTA_DIAGNOSTIC = "/user/diagnostic";
    private static final String CTA_WEEKLY = "/user/weekly";
    private static final String CTA_CHECKPOINT = "/user/checkpoint";

    private final UserDao userDao = new UserDao();
    private final AccessGrantDao accessGrantDao = new AccessGrantDao();
    private final ExamDao examDao = new ExamDao();
    private final AttemptDao attemptDao = new AttemptDao();
    private final RegimenFollowUpDao regimenFollowUpDao = new RegimenFollowUpDao();
    private final UserFollowUpDao userFollowUpDao = new UserFollowUpDao();
    private final WeeklyRegimenDao weeklyRegimenDao = new WeeklyRegimenDao();
    private final WeeklyRegimenService weeklyRegimenService = new WeeklyRegimenService();
    private final MailService mailService = new MailService();

    private Clock clock = Clock.systemDefaultZone();

    public void setClock(Clock clock) {
        this.clock = clock != null ? clock : Clock.systemDefaultZone();
        weeklyRegimenService.setClock(this.clock);
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /**
     * Outstanding required exams in priority order: diagnostic → weekly → checkpoint.
     */
    public List<RequiredExamNotice> listOutstanding(long userId) throws SQLException {
        List<RequiredExamNotice> notices = new ArrayList<>();
        User user = userDao.findById(userId).orElse(null);
        if (user == null) {
            return notices;
        }

        if (!user.isDiagnosticCompleted()) {
            notices.add(buildDiagnosticNotice(user));
            return notices;
        }

        WeeklyDashboard dashboard;
        try {
            dashboard = weeklyRegimenService.resolveDashboard(userId);
        } catch (IllegalStateException e) {
            return notices;
        }

        addWeeklyNotices(notices, user, dashboard);
        addCheckpointNotices(notices, user, dashboard);
        return notices;
    }

    /**
     * Sends diagnostic due / abandoned follow-up email at most once per kind when the
     * student is a USER with an active grant, incomplete diagnostic, and delay elapsed.
     */
    public void sweepDiagnosticFollowUps(long userId) throws SQLException {
        User user = userDao.findById(userId).orElse(null);
        if (user == null || user.getRole() != Role.USER || user.isDiagnosticCompleted()) {
            return;
        }

        Optional<AccessGrant> activeGrant = accessGrantDao.findActiveByUserId(userId);
        if (activeGrant.isEmpty()) {
            return;
        }

        if (!diagnosticFollowUpDelayElapsed(user, activeGrant.get())) {
            return;
        }

        sendDiagnosticKindOnce(user, UserFollowUpKind.DIAGNOSTIC_DUE);

        if (hasAbandonedDiagnosticAttempt(userId)) {
            sendDiagnosticKindOnce(user, UserFollowUpKind.DIAGNOSTIC_ABANDONED);
        }
    }

    private RequiredExamNotice buildDiagnosticNotice(User user) throws SQLException {
        RequiredExamNotice notice = new RequiredExamNotice();
        notice.setKind(RequiredExamKind.DIAGNOSTIC);
        notice.setSeverity(RequiredExamSeverity.INCOMPLETE);
        notice.setCtaPath(CTA_DIAGNOSTIC);
        findResumableDiagnosticAttemptId(user.getId()).ifPresent(notice::setAttemptId);

        boolean dueSent = userFollowUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE);
        boolean abandonedSent = userFollowUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_ABANDONED);
        if (dueSent || abandonedSent) {
            notice.setFollowUpSent(true);
            notice.setFollowUpEmail(blankToNull(user.getEmail()));
        }
        return notice;
    }

    private void addWeeklyNotices(List<RequiredExamNotice> notices, User user, WeeklyDashboard dashboard)
            throws SQLException {
        WeeklyRegimen current = dashboard.getCurrent();
        boolean addedMissed = false;

        if (current != null && !current.hasOfficialScore()) {
            boolean missed = current.getStatus() == WeeklyRegimenStatus.MISSED
                    || (current.getWeekEnd() != null && now().isAfter(current.getWeekEnd()));
            if (missed) {
                notices.add(weeklyNotice(user, current, RequiredExamSeverity.MISSED,
                        dashboard.isMissedExamFollowUpSent()
                                || regimenFollowUpDao.exists(current.getId(), FollowUpKind.WEEKLY_EXAM_MISSED),
                        null));
                addedMissed = true;
            } else if (dashboard.isCanStartWeekly() || dashboard.isCanContinueWeekly()) {
                Long attemptId = dashboard.isCanContinueWeekly()
                        ? dashboard.getInProgressWeeklyAttemptId()
                        : null;
                notices.add(weeklyNotice(user, current, RequiredExamSeverity.DUE,
                        dashboard.isExamFollowUpSent(), attemptId));
            }
        }

        if (dashboard.isMissedWeekNotice() && !addedMissed) {
            WeeklyRegimen missedRegimen = findMissedRegimen(user.getId()).orElse(current);
            notices.add(weeklyNotice(user, missedRegimen, RequiredExamSeverity.MISSED,
                    dashboard.isMissedExamFollowUpSent(), null));
        }
    }

    private Optional<WeeklyRegimen> findMissedRegimen(long userId) throws SQLException {
        for (WeeklyRegimen week : weeklyRegimenDao.findByUserId(userId)) {
            if (week.getStatus() == WeeklyRegimenStatus.MISSED) {
                return Optional.of(week);
            }
        }
        return Optional.empty();
    }

    private void addCheckpointNotices(List<RequiredExamNotice> notices, User user, WeeklyDashboard dashboard)
            throws SQLException {
        WeeklyRegimen current = dashboard.getCurrent();

        if (dashboard.isCanContinueCheckpoint() || dashboard.isCheckpointAvailable()) {
            Long attemptId = dashboard.isCanContinueCheckpoint()
                    ? dashboard.getInProgressCheckpointAttemptId()
                    : null;
            RequiredExamNotice notice = checkpointNotice(user, current, RequiredExamSeverity.DUE,
                    dashboard.isCheckpointFollowUpSent(), attemptId);
            notices.add(notice);
            return;
        }

        if (current == null || !current.hasOfficialScore() || current.getWeekEnd() == null
                || !now().isAfter(current.getWeekEnd())) {
            return;
        }
        if (attemptDao.hasTerminalCheckpoint(user.getId(), current.getId())) {
            return;
        }

        boolean wasRequired = dashboard.isCheckpointMissedFollowUpSent()
                || regimenFollowUpDao.exists(current.getId(), FollowUpKind.CHECKPOINT_DUE)
                || regimenFollowUpDao.exists(current.getId(), FollowUpKind.CHECKPOINT_MISSED);
        if (!wasRequired) {
            return;
        }

        notices.add(checkpointNotice(user, current, RequiredExamSeverity.MISSED,
                dashboard.isCheckpointMissedFollowUpSent()
                        || regimenFollowUpDao.exists(current.getId(), FollowUpKind.CHECKPOINT_MISSED),
                null));
    }

    private RequiredExamNotice weeklyNotice(User user, WeeklyRegimen regimen, RequiredExamSeverity severity,
                                            boolean followUpSent, Long attemptId) {
        RequiredExamNotice notice = new RequiredExamNotice();
        notice.setKind(RequiredExamKind.WEEKLY_EXAM);
        notice.setSeverity(severity);
        notice.setCtaPath(CTA_WEEKLY);
        if (regimen != null) {
            notice.setRegimenId(regimen.getId());
        }
        notice.setAttemptId(attemptId);
        notice.setFollowUpSent(followUpSent);
        if (followUpSent) {
            notice.setFollowUpEmail(blankToNull(user.getEmail()));
        }
        return notice;
    }

    private RequiredExamNotice checkpointNotice(User user, WeeklyRegimen regimen, RequiredExamSeverity severity,
                                                boolean followUpSent, Long attemptId) {
        RequiredExamNotice notice = new RequiredExamNotice();
        notice.setKind(RequiredExamKind.CHECKPOINT);
        notice.setSeverity(severity);
        notice.setCtaPath(CTA_CHECKPOINT);
        if (regimen != null) {
            notice.setRegimenId(regimen.getId());
        }
        notice.setAttemptId(attemptId);
        notice.setFollowUpSent(followUpSent);
        if (followUpSent) {
            notice.setFollowUpEmail(blankToNull(user.getEmail()));
        }
        return notice;
    }

    private Optional<Long> findResumableDiagnosticAttemptId(long userId) throws SQLException {
        Optional<Exam> exam = examDao.findActiveDiagnostic();
        if (exam.isEmpty()) {
            return Optional.empty();
        }
        Optional<ExamAttempt> inProgress = attemptDao.findInProgress(userId, exam.get().getId());
        if (inProgress.isEmpty()) {
            return Optional.empty();
        }
        ExamAttempt attempt = inProgress.get();
        LocalDateTime deadline = attempt.getStartedAt().plusMinutes(attempt.getDurationMinutes());
        if (now().isAfter(deadline)) {
            return Optional.empty();
        }
        return Optional.of(attempt.getId());
    }

    private boolean hasAbandonedDiagnosticAttempt(long userId) throws SQLException {
        for (ExamAttempt attempt : attemptDao.findByUserId(userId)) {
            if (attempt.getAttemptKind() == AttemptKind.DIAGNOSTIC
                    && attempt.getStatus() == AttemptStatus.EXPIRED) {
                return true;
            }
        }
        return false;
    }

    private boolean diagnosticFollowUpDelayElapsed(User user, AccessGrant grant) {
        LocalDateTime anchor = grant.getRedeemedAt() != null ? grant.getRedeemedAt() : user.getCreatedAt();
        if (anchor == null) {
            return false;
        }
        int days = Math.max(1, AppConfig.getInt("required.diagnostic.followup.after.days", 1));
        return !now().isBefore(anchor.plusDays(days));
    }

    private void sendDiagnosticKindOnce(User user, UserFollowUpKind kind) throws SQLException {
        if (userFollowUpDao.exists(user.getId(), kind)) {
            return;
        }
        if (mailService.sendDiagnosticFollowUp(user, kind)) {
            userFollowUpDao.insert(user.getId(), kind, now());
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}
