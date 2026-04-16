package com.abd.imserver.im.model;

public enum MessageType {
    LOGIN(1),           // 登录消息
    LOGOUT(2),          // 登出消息
    CHAT(3),            // 聊天消息
    STATUS_CHANGE(4),   // 状态变更消息
    ERROR(5),           // 错误消息
    HEARTBEAT(6),       // 心跳消息
    READ_RECEIPT(7);    // 已读回执消息

    private final int value;

    MessageType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public static MessageType fromValue(int value) {
        for (MessageType type : MessageType.values()) {
            if (type.value == value) {
                return type;
            }
        }
        return ERROR;
    }
}
