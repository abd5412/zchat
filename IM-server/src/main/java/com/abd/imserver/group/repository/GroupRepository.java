package com.abd.imserver.group.repository;

import com.abd.imserver.group.model.Group;
import com.abd.imserver.group.model.GroupMember;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class GroupRepository {

    private final JdbcTemplate jdbcTemplate;

    public GroupRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final RowMapper<Group> GROUP_MAPPER = (rs, rowNum) -> {
        Group group = new Group();
        group.setId(rs.getLong("id"));
        group.setName(rs.getString("name"));
        group.setAvatarUrl(rs.getString("avatar_url"));
        group.setDescription(rs.getString("description"));
        group.setOwnerId(rs.getLong("owner_id"));
        group.setMaxMembers(rs.getInt("max_members"));
        group.setStatus(rs.getShort("status"));
        group.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        group.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        // 群主信息
        group.setOwnerEmail(rs.getString("owner_email"));
        group.setOwnerDisplayName(rs.getString("owner_display_name"));
        // 成员数量
        group.setMemberCount(rs.getInt("member_count"));
        return group;
    };

    private static final RowMapper<GroupMember> MEMBER_MAPPER = (rs, rowNum) -> {
        GroupMember member = new GroupMember();
        member.setId(rs.getLong("id"));
        member.setGroupId(rs.getLong("group_id"));
        member.setUserId(rs.getLong("user_id"));
        member.setRole(rs.getShort("role"));
        member.setGroupNickname(rs.getString("group_nickname"));
        member.setJoinTime(rs.getObject("join_time", OffsetDateTime.class));
        member.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        member.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        // 用户信息
        member.setUserEmail(rs.getString("user_email"));
        member.setUserDisplayName(rs.getString("user_display_name"));
        member.setUserAvatarUrl(rs.getString("user_avatar_url"));
        return member;
    };

    // 创建群组
    public Long createGroup(String name, String description, Long ownerId, String avatarUrl) {
        String sql = "INSERT INTO im_group(name, description, owner_id, avatar_url) VALUES (?, ?, ?, ?) RETURNING id";
        return jdbcTemplate.queryForObject(sql, Long.class, name, description, ownerId, avatarUrl);
    }

    // 添加群成员
    public void addGroupMember(Long groupId, Long userId, Short role, String groupNickname) {
        String sql = "INSERT INTO im_group_member(group_id, user_id, role, group_nickname) VALUES (?, ?, ?, ?)";
        jdbcTemplate.update(sql, groupId, userId, role, groupNickname);
    }

    // 获取用户加入的群组列表
    public List<Group> findGroupsByUserId(Long userId) {
        String sql = "SELECT g.*, u.email as owner_email, u.display_name as owner_display_name, " +
                "(SELECT COUNT(*) FROM im_group_member WHERE group_id = g.id) as member_count " +
                "FROM im_group g " +
                "JOIN im_group_member gm ON g.id = gm.group_id " +
                "JOIN im_user u ON g.owner_id = u.id " +
                "WHERE gm.user_id = ? AND g.status = 1 ORDER BY g.created_at DESC";
        return jdbcTemplate.query(sql, GROUP_MAPPER, userId);
    }

    // 根据ID获取群组
    public Optional<Group> findById(Long groupId) {
        String sql = "SELECT g.*, u.email as owner_email, u.display_name as owner_display_name, " +
                "(SELECT COUNT(*) FROM im_group_member WHERE group_id = g.id) as member_count " +
                "FROM im_group g " +
                "JOIN im_user u ON g.owner_id = u.id " +
                "WHERE g.id = ? AND g.status = 1";
        List<Group> results = jdbcTemplate.query(sql, GROUP_MAPPER, groupId);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    // 获取群成员列表
    public List<GroupMember> findMembersByGroupId(Long groupId) {
        String sql = "SELECT gm.*, u.email as user_email, u.display_name as user_display_name, u.avatar_url as user_avatar_url " +
                "FROM im_group_member gm " +
                "JOIN im_user u ON gm.user_id = u.id " +
                "WHERE gm.group_id = ? ORDER BY gm.role DESC, gm.join_time ASC";
        return jdbcTemplate.query(sql, MEMBER_MAPPER, groupId);
    }

    // 检查用户是否在群中
    public boolean isGroupMember(Long groupId, Long userId) {
        String sql = "SELECT COUNT(*) FROM im_group_member WHERE group_id = ? AND user_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, groupId, userId);
        return count != null && count > 0;
    }

    // 获取用户在群中的角色
    public Optional<Short> getUserRole(Long groupId, Long userId) {
        String sql = "SELECT role FROM im_group_member WHERE group_id = ? AND user_id = ?";
        List<Short> results = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getShort("role"), groupId, userId);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    // 获取群组所有成员 ID
    public List<Long> findMemberIdsByGroupId(Long groupId) {
        String sql = "SELECT user_id FROM im_group_member WHERE group_id = ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getLong("user_id"), groupId);
    }

    // 更新群成员角色
    public void updateMemberRole(Long groupId, Long userId, Short role) {
        String sql = "UPDATE im_group_member SET role = ? WHERE group_id = ? AND user_id = ?";
        jdbcTemplate.update(sql, role, groupId, userId);
    }

    // 移除群成员
    public void removeMember(Long groupId, Long userId) {
        String sql = "DELETE FROM im_group_member WHERE group_id = ? AND user_id = ?";
        jdbcTemplate.update(sql, groupId, userId);
    }

    // 更新群组信息
    public void updateGroup(Long groupId, String name, String description, String avatarUrl) {
        String sql = "UPDATE im_group SET name = COALESCE(?, name), description = COALESCE(?, description), " +
                "avatar_url = COALESCE(?, avatar_url), updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        jdbcTemplate.update(sql, name, description, avatarUrl, groupId);
    }

    // 解散群组
    public void dissolveGroup(Long groupId) {
        String sql = "UPDATE im_group SET status = 0, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        jdbcTemplate.update(sql, groupId);
    }

    // 退出群组
    public void quitGroup(Long groupId, Long userId) {
        String sql = "DELETE FROM im_group_member WHERE group_id = ? AND user_id = ?";
        jdbcTemplate.update(sql, groupId, userId);
    }

    // 转让群主
    public void transferOwner(Long groupId, Long newOwnerId) {
        String sql = "UPDATE im_group SET owner_id = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        jdbcTemplate.update(sql, newOwnerId, groupId);
    }
}
