package com.abd.imserver.message.controller;

import com.abd.imserver.message.service.MessageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    // 获取消息列表
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getMessageList(
            @RequestParam Long targetId,
            @RequestParam Short type,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        List<Map<String, Object>> messages = messageService.getMessageList(targetId, type, limit, offset);
        return ResponseEntity.ok(messages);
    }

    // 发送消息
    @PostMapping
    public ResponseEntity<Map<String, Object>> sendMessage(
            @RequestBody Map<String, Object> params) {
        Long receiverId = Long.valueOf(params.get("receiverId").toString());
        Short type = Short.valueOf(params.get("type").toString());
        String content = params.get("content").toString();
        Map<String, Object> result = messageService.sendMessage(receiverId, type, content);
        return ResponseEntity.ok(result);
    }

    // 清空未读消息
    @PutMapping("/{targetId}/read")
    public ResponseEntity<Void> clearUnreadCount(
            @PathVariable Long targetId,
            @RequestParam Short type) {
        messageService.clearUnreadCount(targetId, type);
        return ResponseEntity.ok().build();
    }

    // 发送已读回执
    @PostMapping("/read-receipt")
    public ResponseEntity<Void> sendReadReceipt(
            @RequestBody Map<String, Object> params) {
        Long messageId = Long.valueOf(params.get("messageId").toString());
        Long senderId = Long.valueOf(params.get("senderId").toString());
        Long receiverId = Long.valueOf(params.get("receiverId").toString());
        messageService.sendReadReceipt(messageId, senderId, receiverId);
        return ResponseEntity.ok().build();
    }
}
