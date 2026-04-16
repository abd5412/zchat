package com.abd.imserver.friend.repository;

import com.abd.imserver.friend.model.Friend;
import com.abd.imserver.friend.model.FriendRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class FriendRepository {

    private final JdbcTemplate jdbcTemplate;

    public FriendRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final RowMapper<Friend> FRIEND_MAPPER = (rs, rowNum) -> {
        Friend friend = new Friend();
        friend.setId(rs.getLong("id"));
        friend.setUserId(rs.getLong("user_id"));
        friend.setFriendId(rs.getLong("friend_id"));
        friend.setRemark(rs.getString("remark"));
        friend.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        // 好友用户信息
        friend.setFriendEmail(rs.getString("friend_email"));
        friend.setFriendDisplayName(rs.getString("friend_display_name"));
        friend.setFriendAvatarUrl(rs.getString("friend_avatar_url"));
        friend.setFriendStatus(rs.getShort("friend_status"));
        return friend;
    };

    private static final RowMapper<FriendRequest> REQUEST_MAPPER = (rs, rowNum) -> {
        FriendRequest request = new FriendRequest();
        request.setId(rs.getLong("id"));
        request.setFromUserId(rs.getLong("from_user_id"));
        request.setToUserId(rs.getLong("to_user_id"));
        request.setMessage(rs.getString("message"));
        request.setStatus(rs.getShort("status"));
        request.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        request.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        // 申请人信息
        request.setFromUserEmail(rs.getString("from_email"));
        request.setFromUserDisplayName(rs.getString("from_display_name"));
        request.setFromUserAvatarUrl(rs.getString("from_avatar_url"));
        // 被申请人信息
        request.setToUserEmail(rs.getString("to_email"));
        request.setToUserDisplayName(rs.getString("to_display_name"));
        request.setToUserAvatarUrl(rs.getString("to_avatar_url"));
        return request;
    };

    // 获取好友列表
    public List<Friend> findFriendsByUserId(Long userId) {
        String sql = "SELECT f.*, u.email as friend_email, u.display_name as friend_display_name, " +
                "u.avatar_url as friend_avatar_url, u.status as friend_status " +
                "FROM im_friend f " +
                "JOIN im_user u ON f.friend_id = u.id " +
                "WHERE f.user_id = ? ORDER BY f.created_at DESC";
        return jdbcTemplate.query(sql, FRIEND_MAPPER, userId);
    }

    // 检查是否已经是好友
    public boolean isFriend(Long userId, Long friendId) {
        String sql = "SELECT COUNT(*) FROM im_friend WHERE user_id = ? AND friend_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId, friendId);
        return count != null && count > 0;
    }

    // 添加好友关系
    public void addFriend(Long userId, Long friendId, String remark) {
        String sql = "INSERT INTO im_friend(user_id, friend_id, remark) VALUES (?, ?, ?)";
        jdbcTemplate.update(sql, userId, friendId, remark);
    }

    // 删除好友关系
    public void removeFriend(Long userId, Long friendId) {
        String sql = "DELETE FROM im_friend WHERE user_id = ? AND friend_id = ?";
        jdbcTemplate.update(sql, userId, friendId);
    }

    // 更新好友备注
    public void updateRemark(Long userId, Long friendId, String remark) {
        String sql = "UPDATE im_friend SET remark = ? WHERE user_id = ? AND friend_id = ?";
        jdbcTemplate.update(sql, remark, userId, friendId);
    }

    // 发送好友申请
    public void sendFriendRequest(Long fromUserId, Long toUserId, String message) {
        String sql = "INSERT INTO im_friend_request(from_user_id, to_user_id, message) VALUES (?, ?, ?) " +
                "ON CONFLICT (from_user_id, to_user_id) DO UPDATE SET message = ?, status = 0, updated_at = CURRENT_TIMESTAMP";
        jdbcTemplate.update(sql, fromUserId, toUserId, message, message);
    }

    // 获取收到的好友申请
    public List<FriendRequest> findReceivedRequests(Long userId) {
        String sql = "SELECT r.*, " +
                "u1.email as from_email, u1.display_name as from_display_name, u1.avatar_url as from_avatar_url, " +
                "u2.email as to_email, u2.display_name as to_display_name, u2.avatar_url as to_avatar_url " +
                "FROM im_friend_request r " +
                "JOIN im_user u1 ON r.from_user_id = u1.id " +
                "JOIN im_user u2 ON r.to_user_id = u2.id " +
                "WHERE r.to_user_id = ? AND r.status = 0 ORDER BY r.created_at DESC";
        return jdbcTemplate.query(sql, REQUEST_MAPPER, userId);
    }

    // 获取发送的好友申请
    public List<FriendRequest> findSentRequests(Long userId) {
        String sql = "SELECT r.*, " +
                "u1.email as from_email, u1.display_name as from_display_name, u1.avatar_url as from_avatar_url, " +
                "u2.email as to_email, u2.display_name as to_display_name, u2.avatar_url as to_avatar_url " +
                "FROM im_friend_request r " +
                "JOIN im_user u1 ON r.from_user_id = u1.id " +
                "JOIN im_user u2 ON r.to_user_id = u2.id " +
                "WHERE r.from_user_id = ? ORDER BY r.created_at DESC";
        return jdbcTemplate.query(sql, REQUEST_MAPPER, userId);
    }

    // 处理好友申请
    public void handleFriendRequest(Long requestId, Short status) {
        String sql = "UPDATE im_friend_request SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        jdbcTemplate.update(sql, status, requestId);
    }

    // 根据ID获取好友申请
    public Optional<FriendRequest> findRequestById(Long requestId) {
        String sql = "SELECT r.*, " +
                "u1.email as from_email, u1.display_name as from_display_name, u1.avatar_url as from_avatar_url, " +
                "u2.email as to_email, u2.display_name as to_display_name, u2.avatar_url as to_avatar_url " +
                "FROM im_friend_request r " +
                "JOIN im_user u1 ON r.from_user_id = u1.id " +
                "JOIN im_user u2 ON r.to_user_id = u2.id " +
                "WHERE r.id = ?";
        List<FriendRequest> results = jdbcTemplate.query(sql, REQUEST_MAPPER, requestId);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    // 检查是否已发送申请
    public boolean hasPendingRequest(Long fromUserId, Long toUserId) {
        String sql = "SELECT COUNT(*) FROM im_friend_request WHERE from_user_id = ? AND to_user_id = ? AND status = 0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, fromUserId, toUserId);
        return count != null && count > 0;
    }
}
