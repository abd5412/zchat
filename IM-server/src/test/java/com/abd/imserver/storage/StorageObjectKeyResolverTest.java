package com.abd.imserver.storage;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageObjectKeyResolverTest {

    @Test
    void buildWebsitePackageKeyUsesExpectedFolderConvention() {
        String key = StorageObjectKeyResolver.buildWebsitePackageKey("im", "macos", "ZChat.dmg");

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        assertTrue(key.startsWith("im/packages/macos/" + today + "/"));
        assertTrue(key.endsWith(".dmg"));
        assertTrue(key.contains("/macos-"));
    }

    @Test
    void buildChatFileKeyUsesUserScopedFolderConvention() {
        String key = StorageObjectKeyResolver.buildChatFileKey("im", 123L, "photo.png");

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        assertTrue(key.startsWith("im/chat-files/user-123/" + today + "/"));
        assertTrue(key.endsWith(".png"));
    }

    @Test
    void buildChatFileKeySupportsAnonymousUserFallback() {
        String key = StorageObjectKeyResolver.buildChatFileKey("im", null, "voice.aac");

        assertTrue(key.contains("/chat-files/user-anonymous/"));
        assertTrue(key.endsWith(".aac"));
    }
}
