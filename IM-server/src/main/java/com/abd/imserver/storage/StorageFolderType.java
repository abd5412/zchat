package com.abd.imserver.storage;

public enum StorageFolderType {
    WEBSITE_PACKAGE("packages"),
    CHAT_FILE("chat-files");

    private final String folder;

    StorageFolderType(String folder) {
        this.folder = folder;
    }

    public String getFolder() {
        return folder;
    }
}
