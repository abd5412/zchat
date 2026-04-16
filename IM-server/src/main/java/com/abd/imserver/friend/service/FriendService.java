package com.abd.imserver.friend.service;

import com.abd.imserver.common.BusinessException;
import com.abd.imserver.friend.model.Friend;
import com.abd.imserver.friend.model.FriendRequest;
import com.abd.imserver.friend.repository.FriendRepository;
import com.abd.imserver.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class FriendService {

    private final FriendRepository friendRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;

    public FriendService(FriendRepository friendRepository, UserRepository userRepository, JdbcTemplate jdbcTemplate) {
        this.friendRepository = friendRepository;
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    // 获取好友列表
    public List<Friend> getFriendList(Long userId) {
        return friendRepository.findFriendsByUserId(userId);
    }

    // 搜索用户
    public List<Map<String, Object>> searchUsers(String keyword, Long currentUserId) {
        // 根据邮箱或昵称搜索用户
        String searchPattern = "%" + keyword + "%";
        String sql = "SELECT id, email, display_name, avatar_url, status FROM im_user " +
                "WHERE (email LIKE ? OR display_name LIKE ?) AND id != ? AND status = 1 " +
                "LIMIT 20";
        
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> user = new HashMap<>();
            user.put("id", rs.getLong("id"));
            user.put("email", rs.getString("email"));
            user.put("displayName", rs.getString("display_name"));
            user.put("avatarUrl", rs.getString("avatar_url"));
            user.put("status", rs.getShort("status"));
            return user;
        }, searchPattern, searchPattern, currentUserId);
    }

    // 发送好友申请
    @Transactional
    public void sendFriendRequest(Long fromUserId, Long toUserId, String message) {
        // 检查目标用户是否存在
        if (!userRepository.findById(toUserId).isPresent()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "用户不存在");
        }

        // 不能添加自己为好友
        if (fromUserId.equals(toUserId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能添加自己为好友");
        }

        // 检查是否已经是好友
        if (friendRepository.isFriend(fromUserId, toUserId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "已经是好友关系");
        }

        // 检查是否已发送过申请
        if (friendRepository.hasPendingRequest(fromUserId, toUserId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "已发送过好友申请");
        }

        // 检查对方是否已发送申请给自己
        if (friendRepository.hasPendingRequest(toUserId, fromUserId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "对方已发送好友申请给您，请查看申请列表");
        }

        friendRepository.sendFriendRequest(fromUserId, toUserId, message != null ? message : "");
    }

    // 获取收到的好友申请
    public List<FriendRequest> getReceivedRequests(Long userId) {
        return friendRepository.findReceivedRequests(userId);
    }

    // 获取发送的好友申请
    public List<FriendRequest> getSentRequests(Long userId) {
        return friendRepository.findSentRequests(userId);
    }

    // 处理好友申请
    @Transactional
    public void handleFriendRequest(Long requestId, Long userId, Short status) {
        FriendRequest request = friendRepository.findRequestById(requestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "申请记录不存在"));

        // 检查是否是处理人
        if (!request.getToUserId().equals(userId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "无权处理此申请");
        }

        // 检查状态
        if (request.getStatus() != 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该申请已处理");
        }

        // 更新申请状态
        friendRepository.handleFriendRequest(requestId, status);

        // 如果同意，建立双向好友关系
        if (status == 1) {
            friendRepository.addFriend(request.getFromUserId(), request.getToUserId(), "");
            friendRepository.addFriend(request.getToUserId(), request.getFromUserId(), "");
        }
    }

    // 删除好友
    @Transactional
    public void removeFriend(Long userId, Long friendId) {
        // 检查是否是好友
        if (!friendRepository.isFriend(userId, friendId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不是好友关系");
        }

        // 删除双向好友关系
        friendRepository.removeFriend(userId, friendId);
        friendRepository.removeFriend(friendId, userId);
    }

    // 更新好友备注
    public void updateRemark(Long userId, Long friendId, String remark) {
        // 检查是否是好友
        if (!friendRepository.isFriend(userId, friendId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不是好友关系");
        }

        friendRepository.updateRemark(userId, friendId, remark != null ? remark : "");
    }
}
