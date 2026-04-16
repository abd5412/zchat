package com.abd.imserver.friend.service;

import com.abd.imserver.common.BusinessException;
import com.abd.imserver.friend.model.FriendRequest;
import com.abd.imserver.friend.repository.FriendRepository;
import com.abd.imserver.user.model.UserProfile;
import com.abd.imserver.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FriendServiceTest {

    @Mock
    private FriendRepository friendRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private JdbcTemplate jdbcTemplate;

    @Test
    void sendFriendRequestRejectsSelf() {
        FriendService service = new FriendService(friendRepository, userRepository, jdbcTemplate);
        when(userRepository.findById(1L)).thenReturn(Optional.of(new UserProfile(1L, "a@test.com", "h", "A", "", "", (short) 1, null, null, null)));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.sendFriendRequest(1L, 1L, "hi"));

        assertEquals("不能添加自己为好友", ex.getMessage());
    }

    @Test
    void sendFriendRequestRejectsWhenAlreadyFriends() {
        FriendService service = new FriendService(friendRepository, userRepository, jdbcTemplate);
        when(userRepository.findById(2L)).thenReturn(Optional.of(new UserProfile(2L, "b@test.com", "h", "B", "", "", (short) 1, null, null, null)));
        when(friendRepository.isFriend(1L, 2L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.sendFriendRequest(1L, 2L, "hi"));

        assertEquals("已经是好友关系", ex.getMessage());
    }

    @Test
    void handleFriendRequestCreatesBidirectionalFriendshipWhenAccepted() {
        FriendService service = new FriendService(friendRepository, userRepository, jdbcTemplate);
        FriendRequest request = new FriendRequest(9L, 1L, 2L, "hi", (short) 0, OffsetDateTime.now(), OffsetDateTime.now());
        when(friendRepository.findRequestById(9L)).thenReturn(Optional.of(request));

        service.handleFriendRequest(9L, 2L, (short) 1);

        verify(friendRepository).handleFriendRequest(9L, (short) 1);
        verify(friendRepository).addFriend(1L, 2L, "");
        verify(friendRepository).addFriend(2L, 1L, "");
    }

    @Test
    void removeFriendDeletesBothDirections() {
        FriendService service = new FriendService(friendRepository, userRepository, jdbcTemplate);
        when(friendRepository.isFriend(1L, 2L)).thenReturn(true);

        service.removeFriend(1L, 2L);

        verify(friendRepository).removeFriend(1L, 2L);
        verify(friendRepository).removeFriend(2L, 1L);
    }
}
