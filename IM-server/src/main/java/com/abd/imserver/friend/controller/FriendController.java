package com.abd.imserver.friend.controller;

import com.abd.imserver.auth.context.UserContext;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.friend.dto.*;
import com.abd.imserver.friend.model.Friend;
import com.abd.imserver.friend.model.FriendRequest;
import com.abd.imserver.friend.service.FriendService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/friends")
public class FriendController {

    private final FriendService friendService;

    public FriendController(FriendService friendService) {
        this.friendService = friendService;
    }

    // 获取好友列表
    @GetMapping
    public ResponseEntity<Map<String, Object>> getFriendList() {
        Long userId = UserContext.get().getId();
        List<Friend> friends = friendService.getFriendList(userId);
        Map<String, Object> response = new HashMap<>();
        response.put("friends", friends);
        return ResponseEntity.ok(response);
    }

    // 搜索用户
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchUsers(@RequestParam String keyword) {
        Long currentUserId = UserContext.get().getId();
        List<Map<String, Object>> users = friendService.searchUsers(keyword, currentUserId);
        Map<String, Object> response = new HashMap<>();
        response.put("users", users);
        return ResponseEntity.ok(response);
    }

    // 发送好友申请
    @PostMapping("/requests")
    public ResponseEntity<Map<String, Object>> sendFriendRequest(
            @Valid @RequestBody SendFriendRequest request) {
        Long fromUserId = UserContext.get().getId();
        friendService.sendFriendRequest(fromUserId, request.getToUserId(), request.getMessage());
        Map<String, Object> response = new HashMap<>();
        response.put("message", "好友申请已发送");
        return ResponseEntity.ok(response);
    }

    // 获取收到的好友申请
    @GetMapping("/requests/received")
    public ResponseEntity<Map<String, Object>> getReceivedRequests() {
        Long userId = UserContext.get().getId();
        List<FriendRequest> requests = friendService.getReceivedRequests(userId);
        Map<String, Object> response = new HashMap<>();
        response.put("requests", requests);
        return ResponseEntity.ok(response);
    }

    // 获取发送的好友申请
    @GetMapping("/requests/sent")
    public ResponseEntity<Map<String, Object>> getSentRequests() {
        Long userId = UserContext.get().getId();
        List<FriendRequest> requests = friendService.getSentRequests(userId);
        Map<String, Object> response = new HashMap<>();
        response.put("requests", requests);
        return ResponseEntity.ok(response);
    }

    // 处理好友申请
    @PutMapping("/requests/{requestId}")
    public ResponseEntity<Map<String, Object>> handleFriendRequest(
            @PathVariable Long requestId,
            @Valid @RequestBody HandleFriendRequest request) {
        Long userId = UserContext.get().getId();
        friendService.handleFriendRequest(requestId, userId, Short.parseShort(request.getStatus()));
        Map<String, Object> response = new HashMap<>();
        response.put("message", Short.parseShort(request.getStatus()) == 1 ? "已同意好友申请" : "已拒绝好友申请");
        return ResponseEntity.ok(response);
    }

    // 删除好友
    @DeleteMapping("/{friendId}")
    public ResponseEntity<Map<String, Object>> removeFriend(@PathVariable Long friendId) {
        Long userId = UserContext.get().getId();
        friendService.removeFriend(userId, friendId);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "好友已删除");
        return ResponseEntity.ok(response);
    }

    // 更新好友备注
    @PutMapping("/{friendId}/remark")
    public ResponseEntity<Map<String, Object>> updateRemark(
            @PathVariable Long friendId,
            @Valid @RequestBody UpdateRemarkRequest request) {
        Long userId = UserContext.get().getId();
        friendService.updateRemark(userId, friendId, request.getRemark());
        Map<String, Object> response = new HashMap<>();
        response.put("message", "备注已更新");
        return ResponseEntity.ok(response);
    }
}
