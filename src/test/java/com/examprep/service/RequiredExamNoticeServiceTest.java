package com.examprep.service;

import com.examprep.dao.DiagnosticSubjectScoreDao;
import com.examprep.dao.EmailOutboxDao;
import com.examprep.dao.UserDao;
import com.examprep.dao.UserFollowUpDao;
import com.examprep.dao.WeeklyRegimenDao;
import com.examprep.model.DiagnosticSubjectScore;
import com.examprep.model.EmailOutbox;
import com.examprep.model.ExamAttempt;
import com.examprep.model.ExamLevel;
import com.examprep.model.Question;
import com.examprep.model.RequiredExamKind;
import com.examprep.model.RequiredExamNotice;
import com.examprep.model.RequiredExamSeverity;
import com.examprep.model.User;
import com.examprep.model.UserFollowUpKind;
import com.examprep.model.WeeklyRegimen;
import com.examprep.model.WeeklyRegimenStatus;
import com.examprep.support.ConfigOverrides;
import com.examprep.support.DatabaseTestSupport;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers {@link RequiredExamNoticeService#listOutstanding(long)} priority and
 * diagnostic follow-up dedupe via {@link RequiredExamNoticeService#sweepDiagnosticFollowUps(long)}.
 * Compiles only after Agents A–C land schema/DTO/service/mail APIs.
 */
class RequiredExamNoticeServiceTest extends DatabaseTestSupport {

    private final RequiredExamNoticeService noticeService = new RequiredExamNoticeService();
    private final WeeklyRegimenService weeklyService = new WeeklyRegimenService();
    private final AccessGrantService accessGrantService = new AccessGrantService();
    private final DiagnosticService diagnosticService = new DiagnosticService();
    private final ExamService examService = new ExamService();
    private final UserDao userDao = new UserDao();
    private final WeeklyRegimenDao regimenDao = new WeeklyRegimenDao();
    private final DiagnosticSubjectScoreDao diagnosticScoreDao = new DiagnosticSubjectScoreDao();
    private final EmailOutboxDao outboxDao = new EmailOutboxDao();
    private final UserFollowUpDao userFollowUpDao = new UserFollowUpDao();

    @Test
    void incompleteDiagnosticListsDiagnosticOnlyWithoutPractice() throws Exception {
        User user = incompleteUser("diag");
        // Practice attempt must never surface as a required notice.
        examService.startExam(user.getId(), 1L);

        List<RequiredExamNotice> notices = noticeService.listOutstanding(user.getId());

        assertEquals(1, notices.size(), notices.toString());
        RequiredExamNotice notice = notices.get(0);
        assertEquals(RequiredExamKind.DIAGNOSTIC, notice.getKind());
        assertEquals(RequiredExamSeverity.INCOMPLETE, notice.getSeverity());
        assertEquals("/user/diagnostic", notice.getCtaPath());
        assertTrue(notices.stream().noneMatch(n -> n.getKind() == RequiredExamKind.WEEKLY_EXAM));
        assertTrue(notices.stream().noneMatch(n -> n.getKind() == RequiredExamKind.CHECKPOINT));
        assertTrue(notices.stream().noneMatch(n ->
                n.getCtaPath() != null && n.getCtaPath().contains("practice")));
    }

    @Test
    void completedDiagnosticWithOpenWeeklyListsWeeklyDue() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 5, 1, 8, 0);
        User user = readyUser(start, 28);
        Clock fixed = clockAt(start);
        weeklyService.setClock(fixed);
        noticeService.setClock(fixed);
        WeeklyRegimen week = weeklyService.ensureCurrentWeek(user.getId());
        assertEquals(WeeklyRegimenStatus.OPEN, week.getStatus());
        assertFalse(week.hasOfficialScore());

        List<RequiredExamNotice> notices = noticeService.listOutstanding(user.getId());

        assertFalse(notices.isEmpty(), notices.toString());
        assertTrue(notices.stream().noneMatch(n -> n.getKind() == RequiredExamKind.DIAGNOSTIC));
        RequiredExamNotice weekly = notices.stream()
                .filter(n -> n.getKind() == RequiredExamKind.WEEKLY_EXAM)
                .findFirst()
                .orElseThrow(() -> new AssertionError("expected WEEKLY_EXAM: " + notices));
        assertEquals(RequiredExamSeverity.DUE, weekly.getSeverity());
        assertEquals("/user/weekly", weekly.getCtaPath());
        assertEquals(week.getId(), weekly.getRegimenId());
    }

    @Test
    void completedDiagnosticWithMissedWeeklyListsWeeklyMissed() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 5, 8, 8, 0);
        User user = readyUser(start, 28);
        Clock fixed = clockAt(start);
        weeklyService.setClock(fixed);
        noticeService.setClock(fixed);
        WeeklyRegimen week = weeklyService.ensureCurrentWeek(user.getId());
        regimenDao.markMissed(week.getId());
        assertEquals(WeeklyRegimenStatus.MISSED, regimenDao.findById(week.getId()).orElseThrow().getStatus());

        List<RequiredExamNotice> notices = noticeService.listOutstanding(user.getId());

        assertTrue(notices.stream().noneMatch(n -> n.getKind() == RequiredExamKind.DIAGNOSTIC));
        RequiredExamNotice weekly = notices.stream()
                .filter(n -> n.getKind() == RequiredExamKind.WEEKLY_EXAM
                        && n.getSeverity() == RequiredExamSeverity.MISSED
                        && week.getId().equals(n.getRegimenId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("expected WEEKLY_EXAM MISSED for week "
                        + week.getId() + ": " + notices));
        assertEquals("/user/weekly", weekly.getCtaPath());
    }

    @Test
    void sweepDiagnosticFollowUpsInsertsUserFollowUpOnce() throws Exception {
        String previous = ConfigOverrides.set("required.diagnostic.followup.after.days", "0");
        try {
            User user = incompleteUser("sweep");
            backdateGrantRedeemed(user.getId(), LocalDateTime.now().minusDays(2));

            noticeService.sweepDiagnosticFollowUps(user.getId());
            noticeService.sweepDiagnosticFollowUps(user.getId());

            assertTrue(userFollowUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE));
            assertEquals(1, countUserFollowUps(user.getId()));
            List<EmailOutbox> mail = outboxDao.findByUserId(user.getId());
            assertEquals(1, mail.size(), mail.toString());
            assertTrue(mail.get(0).getBody().contains("/user/diagnostic"));
        } finally {
            ConfigOverrides.restore("required.diagnostic.followup.after.days", previous);
        }
    }

    private User incompleteUser(String prefix) throws Exception {
        String stamp = String.valueOf(System.nanoTime());
        String tag = prefix + stamp.substring(stamp.length() - 6);
        AccessGrantService.CreatedAccessToken token = accessGrantService.createToken(
                LocalDateTime.now().plusDays(21), null, "prep", tag, ExamLevel.PROFESSIONAL);
        User user = accessGrantService.registerWithToken(
                token.rawToken(), "u" + tag, "u" + tag + "@example.com", "password123");
        assertFalse(diagnosticService.isDiagnosticCompleted(user.getId()));
        return userDao.findById(user.getId()).orElseThrow();
    }

    private User readyUser(LocalDateTime diagnosticAt, int grantDays) throws Exception {
        String stamp = String.valueOf(System.nanoTime());
        AccessGrantService.CreatedAccessToken token = accessGrantService.createToken(
                LocalDateTime.now().plusDays(Math.max(grantDays, 14)), null, "prep", stamp, ExamLevel.PROFESSIONAL);
        User user = accessGrantService.registerWithToken(
                token.rawToken(), "u" + stamp.substring(stamp.length() - 8),
                "u" + stamp.substring(stamp.length() - 8) + "@example.com", "password123");
        completeDiagnostic(user.getId());
        userDao.setDiagnosticCompletedAt(user.getId(), diagnosticAt);
        new com.examprep.dao.AccessGrantDao().updateExpiresAt(
                token.grant().getId(), diagnosticAt.plusDays(grantDays));
        return userDao.findById(user.getId()).orElseThrow();
    }

    private void completeDiagnostic(Long userId) throws Exception {
        ExamAttempt attempt = diagnosticService.startDiagnostic(userId);
        diagnosticService.beginDiagnostic(attempt.getId());
        Map<Long, String> answers = new HashMap<>();
        for (Question q : diagnosticService.getAttemptQuestions(attempt.getId())) {
            answers.put(q.getId(), q.getCorrectOption());
        }
        diagnosticService.submitDiagnostic(attempt.getId(), answers);
        List<DiagnosticSubjectScore> scores = diagnosticScoreDao.findLatestByUserId(userId);
        assertFalse(scores.isEmpty());
    }

    private static void backdateGrantRedeemed(long userId, LocalDateTime redeemedAt) throws SQLException {
        String sql = "UPDATE access_grants SET redeemed_at = ? WHERE user_id = ?";
        try (Connection conn = com.examprep.config.DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, java.sql.Timestamp.valueOf(redeemedAt));
            ps.setLong(2, userId);
            assertEquals(1, ps.executeUpdate());
        }
    }

    private static int countUserFollowUps(long userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM user_follow_ups WHERE user_id = ?";
        try (Connection conn = com.examprep.config.DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }

    private static Clock clockAt(LocalDateTime time) {
        return Clock.fixed(time.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    }
}
