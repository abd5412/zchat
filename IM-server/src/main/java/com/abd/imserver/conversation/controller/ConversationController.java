package com.abd.imserver.conversation.controller;

import com.abd.imserver.conversation.service.ConversationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    // 获取会话列表
    @GetMapping
    public ResponseEntity<Map<String, Object>> getConversationList() {
        List<Map<String, Object>> conversations = conversationService.getConversationList();
        Map<String, Object> response = new HashMap<>();
        response.put("conversations", conversations);
        return ResponseEntity.ok(response);
    }

    // 创建或获取会话
    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrGetConversation(
            @RequestBody Map<String, Object> params) {
        Long targetId = Long.valueOf(params.get("targetId").toString());
        Short type = Short.valueOf(params.get("type").toString());
        Map<String, Object> conversation = conversationService.createOrGetConversation(targetId, type);
        return ResponseEntity.ok(conversation);
    }

    // 清空未读消息
    @PutMapping("/{targetId}/read")
    public ResponseEntity<Void> clearUnreadCount(
            @PathVariable Long targetId,
            @RequestParam Short type) {
        conversationService.clearUnreadCount(targetId, type);
        return ResponseEntity.ok().build();
    }

    // 设置置顶
    @PutMapping("/{targetId}/pin")
    public ResponseEntity<Void> setPinned(
            @PathVariable Long targetId,
            @RequestParam Short type,
            @RequestParam Boolean isPinned) {
        conversationService.setPinned(targetId, type, isPinned);
        return ResponseEntity.ok().build();
    }

    // 设置免打扰
    @PutMapping("/{targetId}/mute")
    public ResponseEntity<Void> setMuted(
            @PathVariable Long targetId,
            @RequestParam Short type,
            @RequestParam Boolean isMuted) {
        conversationService.setMuted(targetId, type, isMuted);
        return ResponseEntity.ok().build();
    }

    // 删除会话
    @DeleteMapping("/{targetId}")
    public ResponseEntity<Void> deleteConversation(
            @PathVariable Long targetId,
            @RequestParam Short type) {
        conversationService.deleteConversation(targetId, type);
        return ResponseEntity.ok().build();
    }
}
