package com.abd.imserver.admin.repository;

import com.abd.imserver.admin.model.ReleasePackage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Repository
public class ReleasePackageRepository {

    private static final RowMapper<ReleasePackage> MAPPER = (rs, rowNum) -> new ReleasePackage(
            rs.getLong("id"),
            rs.getString("platform"),
            rs.getString("version"),
            rs.getString("build_number"),
            rs.getString("changelog"),
            rs.getString("file_name"),
            rs.getString("stored_file_name"),
            rs.getLong("file_size"),
            rs.getString("content_type"),
            rs.getString("download_path"),
            rs.getBoolean("is_latest"),
            rs.getObject("created_by") == null ? null : rs.getLong("created_by"),
            rs.getObject("published_at", OffsetDateTime.class),
            rs.getObject("created_at", OffsetDateTime.class)
    );

    private final JdbcTemplate jdbcTemplate;

    public ReleasePackageRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ReleasePackage insert(
            String platform,
            String version,
            String buildNumber,
            String changelog,
            String fileName,
            String storedFileName,
            long fileSize,
            String contentType,
            String downloadPath,
            Long createdBy
    ) {
        String sql = "INSERT INTO im_release_package("
                + "platform, version, build_number, changelog, file_name, stored_file_name, file_size, content_type, download_path, is_latest, created_by, published_at, created_at, updated_at"
                + ") VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, platform);
            ps.setString(2, version);
            ps.setString(3, buildNumber == null ? "" : buildNumber);
            ps.setString(4, changelog == null ? "" : changelog);
            ps.setString(5, fileName);
            ps.setString(6, storedFileName);
            ps.setLong(7, fileSize);
            ps.setString(8, contentType == null ? "" : contentType);
            ps.setString(9, downloadPath);
            if (createdBy == null) {
                ps.setObject(10, null);
            } else {
                ps.setLong(10, createdBy);
            }
            return ps;
        }, keyHolder);

        Long id = extractGeneratedId(keyHolder);
        if (id == null) {
            throw new IllegalStateException("新增安装包记录失败");
        }

        return findById(id).orElseThrow(() -> new IllegalStateException("读取新增的安装包记录失败"));
    }

    public void clearLatestFlag(String platform) {
        String sql = "UPDATE im_release_package SET is_latest = FALSE, updated_at = CURRENT_TIMESTAMP WHERE platform = ? AND is_latest = TRUE";
        jdbcTemplate.update(sql, platform);
    }

    public Optional<ReleasePackage> findLatestByPlatform(String platform) {
        String sql = "SELECT * FROM im_release_package WHERE platform = ? AND is_latest = TRUE ORDER BY published_at DESC LIMIT 1";
        List<ReleasePackage> rows = jdbcTemplate.query(sql, MAPPER, platform);
        return rows.isEmpty() ? Optional.<ReleasePackage>empty() : Optional.of(rows.get(0));
    }

    public Optional<ReleasePackage> findByStoredFileName(String storedFileName) {
        String sql = "SELECT * FROM im_release_package WHERE stored_file_name = ? LIMIT 1";
        List<ReleasePackage> rows = jdbcTemplate.query(sql, MAPPER, storedFileName);
        return rows.isEmpty() ? Optional.<ReleasePackage>empty() : Optional.of(rows.get(0));
    }

    public List<ReleasePackage> listByPlatform(String platform, int limit) {
        StringBuilder sql = new StringBuilder("SELECT * FROM im_release_package ");
        List<Object> args = new ArrayList<Object>();
        if (platform != null && !platform.trim().isEmpty()) {
            sql.append("WHERE platform = ? ");
            args.add(platform.trim().toLowerCase(Locale.ROOT));
        }
        sql.append("ORDER BY published_at DESC LIMIT ?");
        args.add(limit);
        return jdbcTemplate.query(sql.toString(), MAPPER, args.toArray());
    }

    private Optional<ReleasePackage> findById(Long id) {
        String sql = "SELECT * FROM im_release_package WHERE id = ? LIMIT 1";
        List<ReleasePackage> rows = jdbcTemplate.query(sql, MAPPER, id);
        return rows.isEmpty() ? Optional.<ReleasePackage>empty() : Optional.of(rows.get(0));
    }

    private Long extractGeneratedId(KeyHolder keyHolder) {
        Number key = keyHolder.getKey();
        if (key != null) {
            return key.longValue();
        }

        Map<String, Object> keys = keyHolder.getKeys();
        if (keys == null || keys.isEmpty()) {
            return null;
        }

        Object idValue = keys.get("id");
        if (idValue == null) {
            return null;
        }
        if (idValue instanceof Number) {
            return ((Number) idValue).longValue();
        }
        return Long.valueOf(String.valueOf(idValue));
    }
}
