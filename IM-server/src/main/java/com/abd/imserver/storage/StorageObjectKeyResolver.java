package com.abd.imserver.storage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class StorageObjectKeyResolver {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private StorageObjectKeyResolver() {
    }

    public static String buildWebsitePackageKey(String rootPrefix, String platform, String originalFileName) {
        String extension = extensionOf(originalFileName);
        String fileName = platform + "-" + UUID.randomUUID().toString().replace("-", "") + extension;
        return join(
                cleanSegment(rootPrefix),
                StorageFolderType.WEBSITE_PACKAGE.getFolder(),
                cleanSegment(platform),
                LocalDate.now().format(DATE_FORMATTER),
                fileName
        );
    }

    public static String buildChatFileKey(String rootPrefix, Long userId, String originalFileName) {
        String extension = extensionOf(originalFileName);
        String fileName = UUID.randomUUID().toString().replace("-", "") + extension;
        return join(
                cleanSegment(rootPrefix),
                StorageFolderType.CHAT_FILE.getFolder(),
                "user-" + (userId == null ? "anonymous" : userId),
                LocalDate.now().format(DATE_FORMATTER),
                fileName
        );
    }

    private static String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) {
            return "";
        }
        String extension = fileName.substring(index);
        return extension.length() > 12 ? "" : extension;
    }

    private static String join(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append('/');
            }
            builder.append(part);
        }
        return builder.toString();
    }

    private static String cleanSegment(String value) {
        if (value == null) {
            return "";
        }
        return value.trim()
                .replace("\\", "/")
                .replaceAll("^/+", "")
                .replaceAll("/+$", "")
                .replaceAll("/+", "/");
    }
}
