package com.examprep.service;

import com.examprep.dao.EmailOutboxDao;
import com.examprep.dao.UserDao;
import com.examprep.dao.UserFollowUpDao;
import com.examprep.model.EmailOutbox;
import com.examprep.model.ExamLevel;
import com.examprep.model.Role;
import com.examprep.model.User;
import com.examprep.model.UserFollowUpKind;
import com.examprep.support.ConfigOverrides;
import com.examprep.support.DatabaseTestSupport;
import com.examprep.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers {@link MailService#sendDiagnosticFollowUp(User, UserFollowUpKind)} outbox shape
 * and caller-side dedupe via {@link UserFollowUpDao}.
 * Compiles only after Agents A + C land kind/DAO + mail API.
 */
class DiagnosticFollowUpMailTest extends DatabaseTestSupport {

    private final MailService mailService = new MailService();
    private final UserDao userDao = new UserDao();
    private final EmailOutboxDao outboxDao = new EmailOutboxDao();
    private final UserFollowUpDao followUpDao = new UserFollowUpDao();

    @Test
    void sendDiagnosticFollowUpWritesOutboxWithDiagnosticCta() throws Exception {
        User user = student("mail");
        String previous = ConfigOverrides.set("app.public.url", "http://exam.test");
        try {
            assertTrue(mailService.sendDiagnosticFollowUp(user, UserFollowUpKind.DIAGNOSTIC_DUE));
            assertTrue(mailService.sendDiagnosticFollowUp(user, UserFollowUpKind.DIAGNOSTIC_ABANDONED));
        } finally {
            ConfigOverrides.restore("app.public.url", previous);
        }

        List<EmailOutbox> rows = outboxDao.findByUserId(user.getId());
        assertEquals(2, rows.size(), rows.toString());
        assertTrue(rows.stream().allMatch(row -> row.getRegimenId() == null));
        assertTrue(rows.stream().anyMatch(row -> row.getSubject().toLowerCase().contains("diagnostic")
                && row.getSubject().toLowerCase().contains("open")));
        assertTrue(rows.stream().anyMatch(row -> row.getSubject().toLowerCase().contains("retake")
                || row.getBody().toLowerCase().contains("abandoned")
                || row.getBody().toLowerCase().contains("expired")));
        assertTrue(rows.stream().allMatch(row -> row.getBody().contains("/user/diagnostic")));
        assertTrue(rows.stream().anyMatch(row -> row.getBody().contains("http://exam.test/user/diagnostic")));
    }

    @Test
    void sendDiagnosticFollowUpSkipsBlankRecipients() throws Exception {
        assertFalse(mailService.sendDiagnosticFollowUp(null, UserFollowUpKind.DIAGNOSTIC_DUE));

        User user = student("blank");
        user.setEmail(null);
        assertFalse(mailService.sendDiagnosticFollowUp(user, UserFollowUpKind.DIAGNOSTIC_DUE));
        user.setEmail("  ");
        assertFalse(mailService.sendDiagnosticFollowUp(user, UserFollowUpKind.DIAGNOSTIC_DUE));
        assertFalse(mailService.sendDiagnosticFollowUp(user, null));
        assertTrue(outboxDao.findByUserId(user.getId()).isEmpty());
    }

    @Test
    void callerDedupeKeepsOneUserFollowUpRowPerKind() throws Exception {
        User user = student("dedupe");
        LocalDateTime sentAt = LocalDateTime.of(2026, 4, 1, 12, 0);

        assertTrue(mailService.sendDiagnosticFollowUp(user, UserFollowUpKind.DIAGNOSTIC_DUE));
        followUpDao.insert(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE, sentAt);

        // Second sweep path: mail may still be callable, but unique (user_id, kind) blocks a second row.
        assertTrue(followUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE));
        assertEquals(1, countFollowUps(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE));
        org.junit.jupiter.api.Assertions.assertThrows(SQLException.class, () ->
                followUpDao.insert(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE, sentAt.plusHours(1)));
        assertEquals(1, countFollowUps(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE));
    }

    private User student(String prefix) throws Exception {
        String stamp = String.valueOf(System.nanoTime());
        String username = prefix + stamp.substring(stamp.length() - 6);
        return userDao.create(username, username + "@example.com", PasswordUtil.hash("password123"),
                Role.USER, ExamLevel.PROFESSIONAL);
    }

    private static int countFollowUps(long userId, UserFollowUpKind kind) throws SQLException {
        String sql = "SELECT COUNT(*) FROM user_follow_ups WHERE user_id = ? AND kind = ?";
        try (var conn = com.examprep.config.DatabaseManager.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, kind.name());
            try (var rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }
}
