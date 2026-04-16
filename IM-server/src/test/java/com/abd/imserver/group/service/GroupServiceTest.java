package com.abd.imserver.group.service;

import com.abd.imserver.common.BusinessException;
import com.abd.imserver.group.model.Group;
import com.abd.imserver.group.model.GroupMember;
import com.abd.imserver.group.repository.GroupRepository;
import com.abd.imserver.user.model.UserProfile;
import com.abd.imserver.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock
    private GroupRepository groupRepository;
    @Mock
    private UserRepository userRepository;

    @Test
    void createGroupAddsOwnerAsMember() {
        GroupService service = new GroupService(groupRepository, userRepository);
        when(groupRepository.createGroup("test", "desc", 1L, "avatar")).thenReturn(9L);

        Long groupId = service.createGroup("test", "desc", 1L, "avatar");

        assertEquals(Long.valueOf(9L), groupId);
        verify(groupRepository).addGroupMember(9L, 1L, (short) 2, "");
    }

    @Test
    void inviteMemberRejectsWhenGroupIsFull() {
        GroupService service = new GroupService(groupRepository, userRepository);
        Group group = new Group();
        group.setId(3L);
        group.setMaxMembers(1);
        when(groupRepository.findById(3L)).thenReturn(Optional.of(group));
        when(groupRepository.isGroupMember(3L, 1L)).thenReturn(true);
        when(groupRepository.getUserRole(3L, 1L)).thenReturn(Optional.of((short) 2));
        when(userRepository.findById(2L)).thenReturn(Optional.of(new UserProfile(2L, "u@test.com", "h", "U", "", "", (short) 1, null, null, null)));
        when(groupRepository.isGroupMember(3L, 2L)).thenReturn(false);
        when(groupRepository.findMembersByGroupId(3L)).thenReturn(Arrays.asList(new GroupMember()));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.inviteMember(3L, 1L, 2L, "nick"));

        assertEquals("群成员已满", ex.getMessage());
    }

    @Test
    void transferOwnerRejectsNonMemberTarget() {
        GroupService service = new GroupService(groupRepository, userRepository);
        when(groupRepository.findById(3L)).thenReturn(Optional.of(new Group()));
        when(groupRepository.getUserRole(3L, 1L)).thenReturn(Optional.of((short) 2));
        when(groupRepository.isGroupMember(3L, 2L)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.transferOwner(3L, 1L, 2L));

        assertEquals("该用户不在群中", ex.getMessage());
    }

    @Test
    void setAdminUpdatesRole() {
        GroupService service = new GroupService(groupRepository, userRepository);
        when(groupRepository.findById(3L)).thenReturn(Optional.of(new Group()));
        when(groupRepository.getUserRole(3L, 1L)).thenReturn(Optional.of((short) 2));
        when(groupRepository.isGroupMember(3L, 2L)).thenReturn(true);

        service.setAdmin(3L, 1L, 2L, true);

        verify(groupRepository).updateMemberRole(3L, 2L, (short) 1);
    }
}
