package com.abd.imserver.conversation.service;

import com.abd.imserver.auth.context.CurrentUser;
import com.abd.imserver.auth.context.UserContext;
import com.abd.imserver.conversation.model.Conversation;
import com.abd.imserver.conversation.repository.ConversationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {

    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void createConversationIfAbsentBuildsDefaultConversation() {
        ConversationService service = new ConversationService(conversationRepository, jdbcTemplate);

        service.createConversationIfAbsent(1L, 2L, (short) 1);

        ArgumentCaptor<Conversation> captor = ArgumentCaptor.forClass(Conversation.class);
        verify(conversationRepository).createIfNotExists(captor.capture());
        assertEquals(Long.valueOf(1L), captor.getValue().getUserId());
        assertEquals(Long.valueOf(2L), captor.getValue().getTargetId());
        assertEquals(Integer.valueOf(0), captor.getValue().getUnreadCount());
    }

    @Test
    void createOrGetConversationReturnsExistingConversationWithFriendInfo() {
        ConversationService service = new ConversationService(conversationRepository, jdbcTemplate);
        UserContext.set(new CurrentUser(1L, "a@test.com", "A", "", "", (short) 1));
        Conversation conversation = new Conversation();
        conversation.setId(10L);
        conversation.setTargetId(2L);
        conversation.setType((short) 1);
        when(conversationRepository.findByUserIdAndTargetId(1L, 2L, (short) 1)).thenReturn(Optional.of(conversation));
        Map<String, Object> friendInfo = new HashMap<String, Object>();
        friendInfo.put("displayName", "B");
        friendInfo.put("avatarUrl", "avatar");
        friendInfo.put("status", (short) 1);
        when(jdbcTemplate.queryForObject(any(String.class), any(org.springframework.jdbc.core.RowMapper.class), eq(2L))).thenReturn(friendInfo);

        Map<String, Object> result = service.createOrGetConversation(2L, (short) 1);

        assertEquals(10L, result.get("id"));
        assertEquals("B", result.get("targetName"));
    }

    @Test
    void clearUnreadCountUsesCurrentUser() {
        ConversationService service = new ConversationService(conversationRepository, jdbcTemplate);
        UserContext.set(new CurrentUser(5L, "a@test.com", "A", "", "", (short) 1));

        service.clearUnreadCount(9L, (short) 2);

        verify(conversationRepository).clearUnreadCount(5L, 9L, (short) 2);
    }
}
