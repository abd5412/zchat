package com.abd.imserver.group.controller;

import com.abd.imserver.auth.context.UserContext;
import com.abd.imserver.group.dto.CreateGroupRequest;
import com.abd.imserver.group.dto.UpdateGroupRequest;
import com.abd.imserver.group.dto.InviteMemberRequest;
import com.abd.imserver.group.model.Group;
import com.abd.imserver.group.model.GroupMember;
import com.abd.imserver.group.service.GroupService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    // 创建群组
    @PostMapping
    public ResponseEntity<Map<String, Object>> createGroup(@Valid @RequestBody CreateGroupRequest request) {
        Long userId = UserContext.get().getId();
        Long groupId = groupService.createGroup(
                request.getName(),
                request.getDescription(),
                userId,
                request.getAvatarUrl()
        );
        Map<String, Object> response = new HashMap<>();
        response.put("groupId", groupId);
        response.put("message", "群组创建成功");
        return ResponseEntity.ok(response);
    }

    // 获取群组列表
    @GetMapping
    public ResponseEntity<Map<String, Object>> getGroupList() {
        Long userId = UserContext.get().getId();
        List<Group> groups = groupService.getGroupList(userId);
        Map<String, Object> response = new HashMap<>();
        response.put("groups", groups);
        return ResponseEntity.ok(response);
    }

    // 获取群组详情
    @GetMapping("/{groupId}")
    public ResponseEntity<Map<String, Object>> getGroupDetail(@PathVariable Long groupId) {
        Long userId = UserContext.get().getId();
        Group group = groupService.getGroupDetail(groupId, userId);
        Map<String, Object> response = new HashMap<>();
        response.put("group", group);
        return ResponseEntity.ok(response);
    }

    // 获取群成员列表
    @GetMapping("/{groupId}/members")
    public ResponseEntity<Map<String, Object>> getGroupMembers(@PathVariable Long groupId) {
        Long userId = UserContext.get().getId();
        List<GroupMember> members = groupService.getGroupMembers(groupId, userId);
        Map<String, Object> response = new HashMap<>();
        response.put("members", members);
        return ResponseEntity.ok(response);
    }

    // 邀请成员入群
    @PostMapping("/{groupId}/members")
    public ResponseEntity<Map<String, Object>> inviteMember(
            @PathVariable Long groupId,
            @Valid @RequestBody InviteMemberRequest request) {
        Long inviterId = UserContext.get().getId();
        groupService.inviteMember(groupId, inviterId, request.getUserId(), request.getGroupNickname());
        Map<String, Object> response = new HashMap<>();
        response.put("message", "成员邀请成功");
        return ResponseEntity.ok(response);
    }

    // 移除群成员
    @DeleteMapping("/{groupId}/members/{userId}")
    public ResponseEntity<Map<String, Object>> removeMember(
            @PathVariable Long groupId,
            @PathVariable Long userId) {
        Long operatorId = UserContext.get().getId();
        groupService.removeMember(groupId, operatorId, userId);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "成员已移除");
        return ResponseEntity.ok(response);
    }

    // 退出群组
    @DeleteMapping("/{groupId}/quit")
    public ResponseEntity<Map<String, Object>> quitGroup(@PathVariable Long groupId) {
        Long userId = UserContext.get().getId();
        groupService.quitGroup(groupId, userId);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "已退出群组");
        return ResponseEntity.ok(response);
    }

    // 解散群组
    @DeleteMapping("/{groupId}")
    public ResponseEntity<Map<String, Object>> dissolveGroup(@PathVariable Long groupId) {
        Long userId = UserContext.get().getId();
        groupService.dissolveGroup(groupId, userId);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "群组已解散");
        return ResponseEntity.ok(response);
    }

    // 更新群组信息
    @PutMapping("/{groupId}")
    public ResponseEntity<Map<String, Object>> updateGroup(
            @PathVariable Long groupId,
            @Valid @RequestBody UpdateGroupRequest request) {
        Long userId = UserContext.get().getId();
        groupService.updateGroup(groupId, userId, request.getName(), request.getDescription(), request.getAvatarUrl());
        Map<String, Object> response = new HashMap<>();
        response.put("message", "群组信息已更新");
        return ResponseEntity.ok(response);
    }

    // 设置管理员
    @PutMapping("/{groupId}/members/{userId}/admin")
    public ResponseEntity<Map<String, Object>> setAdmin(
            @PathVariable Long groupId,
            @PathVariable Long userId,
            @RequestParam boolean isAdmin) {
        Long ownerId = UserContext.get().getId();
        groupService.setAdmin(groupId, ownerId, userId, isAdmin);
        Map<String, Object> response = new HashMap<>();
        response.put("message", isAdmin ? "已设置为管理员" : "已取消管理员权限");
        return ResponseEntity.ok(response);
    }

    // 转让群主
    @PutMapping("/{groupId}/transfer")
    public ResponseEntity<Map<String, Object>> transferOwner(
            @PathVariable Long groupId,
            @RequestParam Long newOwnerId) {
        Long currentOwnerId = UserContext.get().getId();
        groupService.transferOwner(groupId, currentOwnerId, newOwnerId);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "群主转让成功");
        return ResponseEntity.ok(response);
    }
}
