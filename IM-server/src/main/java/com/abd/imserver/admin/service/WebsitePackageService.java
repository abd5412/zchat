package com.abd.imserver.admin.service;

import com.abd.imserver.admin.model.ReleasePackage;
import com.abd.imserver.admin.repository.ReleasePackageRepository;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.storage.ObjectStorageFile;
import com.abd.imserver.storage.ObjectStorageProperties;
import com.abd.imserver.storage.ObjectStorageService;
import com.abd.imserver.storage.StorageObjectKeyResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class WebsitePackageService {

    private static final List<String> SUPPORTED_PLATFORMS = Arrays.asList("macos", "windows", "android", "ios");
    private static final ZoneId DISPLAY_ZONE_ID = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ReleasePackageRepository releasePackageRepository;
    private final ObjectStorageService objectStorageService;
    private final ObjectStorageProperties objectStorageProperties;
    private final Path legacyPackageDir;

    public WebsitePackageService(
            ReleasePackageRepository releasePackageRepository,
            ObjectStorageService objectStorageService,
            ObjectStorageProperties objectStorageProperties,
            @Value("${app.website.package-dir:./uploads/releases}") String packageDir
    ) {
        this.releasePackageRepository = releasePackageRepository;
        this.objectStorageService = objectStorageService;
        this.objectStorageProperties = objectStorageProperties;
        this.legacyPackageDir = Paths.get(packageDir).toAbsolutePath().normalize();
    }

    @Transactional
    public Map<String, Object> publishPackage(
            String platform,
            String version,
            String buildNumber,
            String changelog,
            MultipartFile file,
            Long operatorUserId
    ) {
        String normalizedPlatform = normalizePlatform(platform);
        String trimmedVersion = version == null ? "" : version.trim();

        if (trimmedVersion.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "版本号不能为空");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "上传文件不能为空");
        }

        String sourceName = safeFileName(file.getOriginalFilename());
        String objectKey = StorageObjectKeyResolver.buildWebsitePackageKey(
                objectStorageProperties.getRootPrefix(),
                normalizedPlatform,
                sourceName
        );

        try {
            objectStorageService.upload(objectKey, file.getInputStream(), file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "保存安装包文件失败");
        }

        String downloadPath = "/public/releases/files?key=" + UriUtils.encode(objectKey, StandardCharsets.UTF_8);

        releasePackageRepository.clearLatestFlag(normalizedPlatform);
        ReleasePackage saved = releasePackageRepository.insert(
                normalizedPlatform,
                trimmedVersion,
                buildNumber == null ? "" : buildNumber.trim(),
                changelog == null ? "" : changelog.trim(),
                sourceName,
                objectKey,
                file.getSize(),
                file.getContentType(),
                downloadPath,
                operatorUserId
        );
        return toItem(saved);
    }

    public Map<String, Object> latestPackage(String platform) {
        String normalizedPlatform = normalizePlatform(platform);
        Optional<ReleasePackage> latest = releasePackageRepository.findLatestByPlatform(normalizedPlatform);
        return latest.map(this::toItem).orElse(null);
    }

    public List<Map<String, Object>> listPackages(String platform, int limit) {
        int safeLimit = limit <= 0 ? 20 : Math.min(limit, 100);
        List<ReleasePackage> rows = releasePackageRepository.listByPlatform(platform, safeLimit);
        return rows.stream().map(this::toItem).collect(java.util.stream.Collectors.toList());
    }

    public Resource loadPackageFile(String storedFileName) {
        Optional<ReleasePackage> pkg = releasePackageRepository.findByStoredFileName(storedFileName);
        if (!pkg.isPresent()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "安装包不存在");
        }
        try {
            ObjectStorageFile objectFile = objectStorageService.getObject(storedFileName);
            return new InputStreamResource(objectFile.getInputStream());
        } catch (BusinessException ex) {
            Resource legacyResource = loadLegacyPackageFile(storedFileName);
            if (legacyResource != null) {
                return legacyResource;
            }
            throw ex;
        }
    }

    public String contentType(String storedFileName) {
        Optional<ReleasePackage> pkg = releasePackageRepository.findByStoredFileName(storedFileName);
        return pkg.map(ReleasePackage::getContentType).orElse("application/octet-stream");
    }

    public String originalFileName(String storedFileName) {
        Optional<ReleasePackage> pkg = releasePackageRepository.findByStoredFileName(storedFileName);
        return pkg.map(ReleasePackage::getFileName).orElse(storedFileName);
    }

    private Map<String, Object> toItem(ReleasePackage pkg) {
        Map<String, Object> item = new HashMap<String, Object>();
        item.put("id", pkg.getId());
        item.put("platform", pkg.getPlatform());
        item.put("version", pkg.getVersion());
        item.put("buildNumber", pkg.getBuildNumber());
        item.put("changelog", pkg.getChangelog());
        item.put("fileName", pkg.getFileName());
        item.put("fileSize", pkg.getFileSize());
        item.put("contentType", pkg.getContentType());
        item.put("downloadPath", pkg.getDownloadPath());
        item.put("isLatest", pkg.getLatest());
        item.put("publishedAt", formatTime(pkg.getPublishedAt()));
        item.put("createdAt", formatTime(pkg.getCreatedAt()));
        return item;
    }

    private String formatTime(OffsetDateTime time) {
        if (time == null) {
            return "";
        }
        return time.atZoneSameInstant(DISPLAY_ZONE_ID).format(DATE_FORMATTER);
    }

    private String normalizePlatform(String platform) {
        String value = platform == null ? "" : platform.trim().toLowerCase(Locale.ROOT);
        if (!SUPPORTED_PLATFORMS.contains(value)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不支持的平台类型");
        }
        return value;
    }

    private String safeFileName(String originalName) {
        if (originalName == null || originalName.trim().isEmpty()) {
            return "package.bin";
        }
        String name = Paths.get(originalName).getFileName().toString();
        return name.isEmpty() ? "package.bin" : name;
    }

    private Resource loadLegacyPackageFile(String storedFileName) {
        Path filePath = legacyPackageDir.resolve(storedFileName).normalize();
        if (!filePath.startsWith(legacyPackageDir)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "文件名不合法");
        }
        FileSystemResource resource = new FileSystemResource(filePath.toFile());
        if (!resource.exists() || !resource.isReadable()) {
            return null;
        }
        return resource;
    }
}
