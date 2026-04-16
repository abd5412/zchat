package com.abd.imserver.admin.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class AdminDashboardRepository {

    private final JdbcTemplate jdbcTemplate;

    public AdminDashboardRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long countDailyMessages() {
        String sql = "SELECT COUNT(*) FROM im_message WHERE created_at >= date_trunc('day', CURRENT_TIMESTAMP)";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return count == null ? 0L : count;
    }

    public long countNewUsersToday() {
        String sql = "SELECT COUNT(*) FROM im_user WHERE created_at >= date_trunc('day', CURRENT_TIMESTAMP)";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return count == null ? 0L : count;
    }

    public List<Map<String, Object>> hourlyMessageTrend() {
        String sql = "SELECT to_char(date_trunc('hour', created_at), 'HH24:00') AS hour, COUNT(*) AS online "
                + "FROM im_message "
                + "WHERE created_at >= date_trunc('day', CURRENT_TIMESTAMP) "
                + "GROUP BY date_trunc('hour', created_at) "
                + "ORDER BY date_trunc('hour', created_at)";
        return jdbcTemplate.queryForList(sql);
    }

    public long countTotalUsers() {
        String sql = "SELECT COUNT(*) FROM im_user";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return count == null ? 0L : count;
    }

    public List<Map<String, Object>> listUsers(String keyword) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT u.id, u.display_name, u.phone, u.email, u.status, u.last_login_at, ");
        sql.append("CASE WHEN a.status = 1 THEN a.role ELSE NULL END AS admin_role ");
        sql.append("FROM im_user u LEFT JOIN im_admin a ON a.user_id = u.id ");

        Object[] args;
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = "%" + keyword.trim() + "%";
            sql.append("WHERE CAST(u.id AS TEXT) LIKE ? OR u.display_name ILIKE ? OR u.phone ILIKE ? OR u.email ILIKE ? ");
            args = new Object[]{kw, kw, kw, kw};
        } else {
            args = new Object[]{};
        }

        sql.append("ORDER BY u.id DESC LIMIT 200");
        return jdbcTemplate.queryForList(sql.toString(), args);
    }

    public void updateUserStatus(Long userId, Short status) {
        String sql = "UPDATE im_user SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        jdbcTemplate.update(sql, status, userId);
    }
}
