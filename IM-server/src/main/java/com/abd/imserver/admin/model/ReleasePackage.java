package com.abd.imserver.admin.model;

import java.time.OffsetDateTime;

public class ReleasePackage {

    private final Long id;
    private final String platform;
    private final String version;
    private final String buildNumber;
    private final String changelog;
    private final String fileName;
    private final String storedFileName;
    private final Long fileSize;
    private final String contentType;
    private final String downloadPath;
    private final Boolean latest;
    private final Long createdBy;
    private final OffsetDateTime publishedAt;
    private final OffsetDateTime createdAt;

    public ReleasePackage(
            Long id,
            String platform,
            String version,
            String buildNumber,
            String changelog,
            String fileName,
            String storedFileName,
            Long fileSize,
            String contentType,
            String downloadPath,
            Boolean latest,
            Long createdBy,
            OffsetDateTime publishedAt,
            OffsetDateTime createdAt
    ) {
        this.id = id;
        this.platform = platform;
        this.version = version;
        this.buildNumber = buildNumber;
        this.changelog = changelog;
        this.fileName = fileName;
        this.storedFileName = storedFileName;
        this.fileSize = fileSize;
        this.contentType = contentType;
        this.downloadPath = downloadPath;
        this.latest = latest;
        this.createdBy = createdBy;
        this.publishedAt = publishedAt;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }

    public String getPlatform() { return platform; }

    public String getVersion() { return version; }

    public String getBuildNumber() { return buildNumber; }

    public String getChangelog() { return changelog; }

    public String getFileName() { return fileName; }

    public String getStoredFileName() { return storedFileName; }

    public Long getFileSize() { return fileSize; }

    public String getContentType() { return contentType; }

    public String getDownloadPath() { return downloadPath; }

    public Boolean getLatest() { return latest; }

    public Long getCreatedBy() { return createdBy; }

    public OffsetDateTime getPublishedAt() { return publishedAt; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
}
