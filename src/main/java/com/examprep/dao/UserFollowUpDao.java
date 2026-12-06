package com.examprep.dao;

import com.examprep.config.DatabaseManager;
import com.examprep.model.UserFollowUpKind;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class UserFollowUpDao {

    public boolean exists(Long userId, UserFollowUpKind kind) throws SQLException {
        String sql = "SELECT 1 FROM user_follow_ups WHERE user_id = ? AND kind = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, kind.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insert(Long userId, UserFollowUpKind kind, LocalDateTime sentAt) throws SQLException {
        String sql = "INSERT INTO user_follow_ups (user_id, kind, sent_at) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, kind.name());
            ps.setTimestamp(3, Timestamp.valueOf(sentAt));
            ps.executeUpdate();
        }
    }
}
