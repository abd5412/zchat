package com.abd.imserver.message.service;

import com.abd.imserver.auth.context.CurrentUser;
import com.abd.imserver.auth.context.UserContext;
import com.abd.imserver.conversation.service.ConversationService;
import com.abd.imserver.group.repository.GroupRepository;
import com.abd.imserver.im.OnlineUserManager;
import com.abd.imserver.message.model.Message;
import com.abd.imserver.message.repository.MessageRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ConversationService conversationService;
    @Mock
    private OnlineUserManager onlineUserManager;
    @Mock
    private GroupRepository groupRepository;
    @Mock
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void sendPrivateMessageUpdatesBothConversations() {
        MessageService service = new MessageService(messageRepository, conversationService, onlineUserManager, groupRepository, jdbcTemplate);
        UserContext.set(new CurrentUser(1L, "a@test.com", "A", "", "", (short) 1));
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(1L), eq(2L), eq((short) 1), eq("hi"), eq((short) 0))).thenReturn(99L);

        Map<String, Object> result = service.sendMessage(2L, (short) 1, "hi");

        assertEquals(99L, result.get("messageId"));
        verify(conversationService).createConversationIfAbsent(1L, 2L, (short) 1);
        verify(conversationService).createConversationIfAbsent(2L, 1L, (short) 1);
        verify(conversationService).incrementUnreadCountForUser(2L, 1L, (short) 1);
    }

    @Test
    void sendGroupMessageUpdatesEachMemberUnreadExceptSender() {
        MessageService service = new MessageService(messageRepository, conversationService, onlineUserManager, groupRepository, jdbcTemplate);
        UserContext.set(new CurrentUser(1L, "a@test.com", "A", "", "", (short) 1));
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(1L), eq(9L), eq((short) 2), eq("hi"), eq((short) 0))).thenReturn(100L);
        when(groupRepository.findMemberIdsByGroupId(9L)).thenReturn(Arrays.asList(1L, 2L, 3L));

        service.sendMessage(9L, (short) 2, "hi");

        verify(conversationService).incrementUnreadCountForUser(2L, 9L, (short) 2);
        verify(conversationService).incrementUnreadCountForUser(3L, 9L, (short) 2);
        verify(conversationService, never()).incrementUnreadCountForUser(1L, 9L, (short) 2);
    }

    @Test
    void getMessageListMarksPrivateMessagesAsReadAndMapsResult() {
        MessageService service = new MessageService(messageRepository, conversationService, onlineUserManager, groupRepository, jdbcTemplate);
        UserContext.set(new CurrentUser(1L, "a@test.com", "A", "", "", (short) 1));
        Message message = new Message();
        message.setId(5L);
        message.setSenderId(1L);
        message.setReceiverId(2L);
        message.setContent("hello");
        message.setStatus((short) 0);
        message.setCreatedAt(LocalDateTime.now());
        when(messageRepository.findByUserIdAndTargetId(1L, 2L, (short) 1, 20, 0)).thenReturn(Arrays.asList(message));

        List<Map<String, Object>> result = service.getMessageList(2L, (short) 1, 20, 0);

        assertEquals(Boolean.TRUE, result.get(0).get("me"));
        verify(messageRepository).markAsRead(1L, 2L, (short) 1);
        verify(conversationService).clearUnreadCount(2L, (short) 1);
    }
}
