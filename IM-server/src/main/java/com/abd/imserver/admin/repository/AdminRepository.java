package com.abd.imserver.admin.repository;

import com.abd.imserver.admin.model.AdminAccount;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class AdminRepository {

    private static final RowMapper<AdminAccount> ADMIN_MAPPER = (rs, rowNum) -> new AdminAccount(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getShort("role"),
            rs.getShort("status"),
            rs.getObject("last_login_at", OffsetDateTime.class),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class)
    );

    private final JdbcTemplate jdbcTemplate;

    public AdminRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<AdminAccount> findByUserId(Long userId) {
        String sql = "SELECT * FROM im_admin WHERE user_id = ? LIMIT 1";
        List<AdminAccount> rows = jdbcTemplate.query(sql, ADMIN_MAPPER, userId);
        return rows.isEmpty() ? Optional.<AdminAccount>empty() : Optional.of(rows.get(0));
    }

    public Optional<AdminAccount> findActiveByUserId(Long userId) {
        String sql = "SELECT * FROM im_admin WHERE user_id = ? AND status = 1 LIMIT 1";
        List<AdminAccount> rows = jdbcTemplate.query(sql, ADMIN_MAPPER, userId);
        return rows.isEmpty() ? Optional.<AdminAccount>empty() : Optional.of(rows.get(0));
    }

    public void upsertAdmin(Long userId, Short role) {
        String sql = "INSERT INTO im_admin (user_id, role, status, created_at, updated_at) VALUES (?, ?, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
                + "ON CONFLICT (user_id) DO UPDATE SET role = EXCLUDED.role, status = 1, updated_at = CURRENT_TIMESTAMP";
        jdbcTemplate.update(sql, userId, role == null ? (short) 1 : role);
    }

    public void deactivateAdmin(Long userId) {
        String sql = "UPDATE im_admin SET status = 0, updated_at = CURRENT_TIMESTAMP WHERE user_id = ?";
        jdbcTemplate.update(sql, userId);
    }

    public void updateLastLoginAt(Long userId) {
        String sql = "UPDATE im_admin SET last_login_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP WHERE user_id = ?";
        jdbcTemplate.update(sql, userId);
    }

    public long countActiveAdmins() {
        String sql = "SELECT COUNT(*) FROM im_admin WHERE status = 1";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return count == null ? 0L : count;
    }
}
