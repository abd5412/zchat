package com.abd.imserver.user.repository;

import com.abd.imserver.user.model.UserProfile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public class UserRepository {

    private static final RowMapper<UserProfile> USER_MAPPER = (rs, rowNum) -> new UserProfile(
            rs.getLong("id"),
            rs.getString("email"),
            rs.getString("password_hash"),
            rs.getString("display_name"),
            rs.getString("phone"),
            rs.getString("avatar_url"),
            rs.getShort("status"),
            rs.getObject("last_login_at", OffsetDateTime.class),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class)
    );

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UserProfile> findByEmail(String email) {
        String sql = "SELECT * FROM im_user WHERE email = ? LIMIT 1";
        return jdbcTemplate.query(sql, USER_MAPPER, email).stream().findFirst();
    }

    public Optional<UserProfile> findById(Long id) {
        String sql = "SELECT * FROM im_user WHERE id = ? LIMIT 1";
        return jdbcTemplate.query(sql, USER_MAPPER, id).stream().findFirst();
    }

    public Long create(String email, String passwordHash, String displayName, String phone) {
        String sql = "INSERT INTO im_user(email, password_hash, display_name, phone) VALUES (?, ?, ?, ?) RETURNING id";
        return jdbcTemplate.queryForObject(
                sql,
                Long.class,
                email,
                passwordHash,
                defaultString(displayName),
                defaultString(phone)
        );
    }

    public void updateLastLoginAt(Long userId) {
        String sql = "UPDATE im_user SET last_login_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        jdbcTemplate.update(sql, userId);
    }

    public void updatePassword(Long userId, String passwordHash) {
        String sql = "UPDATE im_user SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        jdbcTemplate.update(sql, passwordHash, userId);
    }

    public void updateProfile(Long userId, String displayName, String phone, String avatarUrl) {
        String sql = "UPDATE im_user SET display_name = COALESCE(?, display_name), phone = COALESCE(?, phone), avatar_url = COALESCE(?, avatar_url), updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        jdbcTemplate.update(sql, blankToNull(displayName), blankToNull(phone), blankToNull(avatarUrl), userId);
    }

    private String blankToNull(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        return value.trim();
    }

    private String defaultString(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return value.trim();
    }
}