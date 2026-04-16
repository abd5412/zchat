package com.abd.imserver.group.service;

import com.abd.imserver.common.BusinessException;
import com.abd.imserver.group.model.Group;
import com.abd.imserver.group.model.GroupMember;
import com.abd.imserver.group.repository.GroupRepository;
import com.abd.imserver.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final UserRepository userRepository;

    public GroupService(GroupRepository groupRepository, UserRepository userRepository) {
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
    }

    // 创建群组
    @Transactional
    public Long createGroup(String name, String description, Long ownerId, String avatarUrl) {
        // 创建群组
        Long groupId = groupRepository.createGroup(name, description, ownerId, avatarUrl);
        // 添加群主为成员
        groupRepository.addGroupMember(groupId, ownerId, (short) 2, "");
        return groupId;
    }

    // 获取用户加入的群组列表
    public List<Group> getGroupList(Long userId) {
        return groupRepository.findGroupsByUserId(userId);
    }

    // 获取群组详情
    public Group getGroupDetail(Long groupId, Long userId) {
        // 检查用户是否在群中
        if (!groupRepository.isGroupMember(groupId, userId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "您不是该群成员");
        }
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "群组不存在"));
    }

    // 获取群成员列表
    public List<GroupMember> getGroupMembers(Long groupId, Long userId) {
        // 检查用户是否在群中
        if (!groupRepository.isGroupMember(groupId, userId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "您不是该群成员");
        }
        return groupRepository.findMembersByGroupId(groupId);
    }

    // 邀请成员入群
    @Transactional
    public void inviteMember(Long groupId, Long inviterId, Long userId, String groupNickname) {
        // 检查群组是否存在
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "群组不存在"));

        // 检查邀请人是否在群中
        if (!groupRepository.isGroupMember(groupId, inviterId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "您不是该群成员");
        }

        // 检查邀请人权限（群主或管理员）
        Optional<Short> inviterRole = groupRepository.getUserRole(groupId, inviterId);
        if (!inviterRole.isPresent() || inviterRole.get() < 1) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只有群主或管理员可以邀请成员");
        }

        // 检查被邀请用户是否存在
        if (!userRepository.findById(userId).isPresent()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "用户不存在");
        }

        // 检查是否已在群中
        if (groupRepository.isGroupMember(groupId, userId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该用户已在群中");
        }

        // 检查群成员数量
        List<GroupMember> members = groupRepository.findMembersByGroupId(groupId);
        if (members.size() >= group.getMaxMembers()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "群成员已满");
        }

        // 添加成员
        groupRepository.addGroupMember(groupId, userId, (short) 0, groupNickname != null ? groupNickname : "");
    }

    // 移除群成员
    @Transactional
    public void removeMember(Long groupId, Long operatorId, Long userId) {
        // 检查群组是否存在
        groupRepository.findById(groupId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "群组不存在"));

        // 检查操作人权限
        Optional<Short> operatorRole = groupRepository.getUserRole(groupId, operatorId);
        if (!operatorRole.isPresent()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "您不是该群成员");
        }

        // 群主可以移除任何人，管理员只能移除普通成员
        Optional<Short> targetRole = groupRepository.getUserRole(groupId, userId);
        if (targetRole.isPresent() && targetRole.get() >= operatorRole.get()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "权限不足");
        }

        // 不能移除群主
        if (targetRole.isPresent() && targetRole.get() == 2) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "不能移除群主");
        }

        groupRepository.removeMember(groupId, userId);
    }

    // 退出群组
    @Transactional
    public void quitGroup(Long groupId, Long userId) {
        // 检查群组是否存在
        groupRepository.findById(groupId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "群组不存在"));

        // 检查用户是否在群中
        if (!groupRepository.isGroupMember(groupId, userId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "您不在该群中");
        }

        // 检查用户角色
        Optional<Short> role = groupRepository.getUserRole(groupId, userId);
        if (role.isPresent() && role.get() == 2) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "群主不能退出群组，请先转让群主或解散群组");
        }

        groupRepository.quitGroup(groupId, userId);
    }

    // 解散群组
    @Transactional
    public void dissolveGroup(Long groupId, Long userId) {
        // 检查群组是否存在
        groupRepository.findById(groupId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "群组不存在"));

        // 检查是否是群主
        Optional<Short> role = groupRepository.getUserRole(groupId, userId);
        if (!role.isPresent() || role.get() != 2) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只有群主可以解散群组");
        }

        groupRepository.dissolveGroup(groupId);
    }

    // 更新群组信息
    @Transactional
    public void updateGroup(Long groupId, Long userId, String name, String description, String avatarUrl) {
        // 检查群组是否存在
        groupRepository.findById(groupId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "群组不存在"));

        // 检查权限（群主或管理员）
        Optional<Short> role = groupRepository.getUserRole(groupId, userId);
        if (!role.isPresent() || role.get() < 1) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只有群主或管理员可以修改群组信息");
        }

        groupRepository.updateGroup(groupId, name, description, avatarUrl);
    }

    // 设置管理员
    @Transactional
    public void setAdmin(Long groupId, Long ownerId, Long userId, boolean isAdmin) {
        // 检查群组是否存在
        groupRepository.findById(groupId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "群组不存在"));

        // 检查是否是群主
        Optional<Short> ownerRole = groupRepository.getUserRole(groupId, ownerId);
        if (!ownerRole.isPresent() || ownerRole.get() != 2) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只有群主可以设置管理员");
        }

        // 检查目标用户是否在群中
        if (!groupRepository.isGroupMember(groupId, userId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该用户不在群中");
        }

        // 设置角色
        Short newRole = isAdmin ? (short) 1 : (short) 0;
        groupRepository.updateMemberRole(groupId, userId, newRole);
    }

    // 转让群主
    @Transactional
    public void transferOwner(Long groupId, Long currentOwnerId, Long newOwnerId) {
        // 检查群组是否存在
        groupRepository.findById(groupId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "群组不存在"));

        // 检查是否是群主
        Optional<Short> currentRole = groupRepository.getUserRole(groupId, currentOwnerId);
        if (!currentRole.isPresent() || currentRole.get() != 2) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只有群主可以转让群主身份");
        }

        // 检查新群主是否在群中
        if (!groupRepository.isGroupMember(groupId, newOwnerId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该用户不在群中");
        }

        // 更新群主
        groupRepository.transferOwner(groupId, newOwnerId);

        // 更新角色
        groupRepository.updateMemberRole(groupId, currentOwnerId, (short) 1); // 原群主变为管理员
        groupRepository.updateMemberRole(groupId, newOwnerId, (short) 2); // 新成员变为群主
    }
}
