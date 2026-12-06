package com.examprep.dao;

import com.examprep.model.ExamLevel;
import com.examprep.model.Role;
import com.examprep.model.User;
import com.examprep.model.UserFollowUpKind;
import com.examprep.support.DatabaseTestSupport;
import com.examprep.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers {@link UserFollowUpDao} uniqueness for diagnostic mail dedupe.
 * Compiles only after Agent A lands {@code user_follow_ups} + DAO/kind types.
 */
class UserFollowUpDaoTest extends DatabaseTestSupport {

    private final UserFollowUpDao followUpDao = new UserFollowUpDao();
    private final UserDao userDao = new UserDao();

    @Test
    void insertRecordsOncePerUserAndKind() throws Exception {
        User user = student("follow");
        LocalDateTime sentAt = LocalDateTime.of(2026, 3, 1, 9, 0);

        assertFalse(followUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE));
        followUpDao.insert(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE, sentAt);
        assertTrue(followUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE));
        assertEquals(1, countRows(user.getId()));

        assertThrows(SQLException.class, () ->
                followUpDao.insert(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE, sentAt.plusHours(1)));
        assertEquals(1, countRows(user.getId()));
        assertTrue(followUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE));
    }

    @Test
    void differentKindsAreIndependent() throws Exception {
        User user = student("kinds");
        LocalDateTime sentAt = LocalDateTime.of(2026, 3, 2, 10, 0);

        followUpDao.insert(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE, sentAt);
        followUpDao.insert(user.getId(), UserFollowUpKind.DIAGNOSTIC_ABANDONED, sentAt.plusMinutes(5));

        assertTrue(followUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE));
        assertTrue(followUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_ABANDONED));
        assertEquals(2, countRows(user.getId()));
        assertThrows(SQLException.class, () ->
                followUpDao.insert(user.getId(), UserFollowUpKind.DIAGNOSTIC_ABANDONED, sentAt));
    }

    @Test
    void missingUserOrKindIsAbsent() throws Exception {
        User user = student("absent");
        assertFalse(followUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_DUE));
        assertFalse(followUpDao.exists(user.getId(), UserFollowUpKind.DIAGNOSTIC_ABANDONED));
        assertFalse(followUpDao.exists(999_999L, UserFollowUpKind.DIAGNOSTIC_DUE));
    }

    private User student(String prefix) throws Exception {
        String stamp = String.valueOf(System.nanoTime());
        String username = prefix + stamp.substring(stamp.length() - 6);
        return userDao.create(username, username + "@example.com", PasswordUtil.hash("password123"),
                Role.USER, ExamLevel.PROFESSIONAL);
    }

    private static int countRows(long userId) throws SQLException {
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
}
