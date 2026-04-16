package com.abd.imserver.admin.service;

import com.abd.imserver.admin.model.ReleasePackage;
import com.abd.imserver.admin.repository.ReleasePackageRepository;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.storage.ObjectStorageFile;
import com.abd.imserver.storage.ObjectStorageProperties;
import com.abd.imserver.storage.ObjectStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebsitePackageServiceTest {

    @Mock
    private ReleasePackageRepository releasePackageRepository;

    @Mock
    private ObjectStorageService objectStorageService;

    private ObjectStorageProperties objectStorageProperties;
    private WebsitePackageService websitePackageService;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        objectStorageProperties = new ObjectStorageProperties();
        objectStorageProperties.setRootPrefix("im");
        websitePackageService = new WebsitePackageService(
                releasePackageRepository,
                objectStorageService,
                objectStorageProperties,
                tempDir.toString()
        );
    }

    @Test
    void publishPackageUploadsToObjectStorageAndPersistsMetadata() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "ZChat Installer.dmg",
                "application/octet-stream",
                "hello".getBytes(StandardCharsets.UTF_8)
        );
        ReleasePackage saved = buildReleasePackage(
                "im/packages/macos/20260416/macos-abc123.dmg",
                "/public/releases/files?key=im%2Fpackages%2Fmacos%2F20260416%2Fmacos-abc123.dmg"
        );
        when(releasePackageRepository.insert(
                eq("macos"),
                eq("1.0.0"),
                eq("100"),
                eq("first release"),
                eq("ZChat Installer.dmg"),
                any(String.class),
                eq(5L),
                eq("application/octet-stream"),
                any(String.class),
                eq(88L)
        )).thenReturn(saved);

        Map<String, Object> item = websitePackageService.publishPackage(
                "macos",
                "1.0.0",
                "100",
                "first release",
                file,
                88L
        );

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(objectStorageService).upload(keyCaptor.capture(), any(java.io.InputStream.class), eq(5L), eq("application/octet-stream"));
        verify(releasePackageRepository).clearLatestFlag("macos");
        String objectKey = keyCaptor.getValue();
        assertTrue(objectKey.startsWith("im/packages/macos/"));
        assertTrue(objectKey.endsWith(".dmg"));
        assertEquals(saved.getDownloadPath(), item.get("downloadPath"));
        assertEquals("macos", item.get("platform"));
        assertEquals("1.0.0", item.get("version"));
    }

    @Test
    void publishPackageRejectsUnsupportedPlatform() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "app.apk",
                "application/vnd.android.package-archive",
                new byte[]{1}
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> websitePackageService.publishPackage("linux", "1.0.0", null, null, file, 1L)
        );

        assertEquals("不支持的平台类型", exception.getMessage());
    }

    @Test
    void loadPackageFileReadsFromObjectStorageFirst() {
        ReleasePackage pkg = buildReleasePackage("im/packages/windows/20260416/windows-abc.exe", "/public/releases/files?key=test");
        when(releasePackageRepository.findByStoredFileName(pkg.getStoredFileName())).thenReturn(Optional.of(pkg));
        when(objectStorageService.getObject(pkg.getStoredFileName())).thenReturn(
                new ObjectStorageFile(new ByteArrayInputStream("cloud".getBytes(StandardCharsets.UTF_8)), 5L, "application/octet-stream")
        );

        Resource resource = websitePackageService.loadPackageFile(pkg.getStoredFileName());

        assertInstanceOf(org.springframework.core.io.InputStreamResource.class, resource);
        assertNotNull(resource);
    }

    @Test
    void loadPackageFileFallsBackToLegacyFileWhenObjectStorageMisses(@TempDir Path tempDir) throws IOException {
        ObjectStorageProperties properties = new ObjectStorageProperties();
        properties.setRootPrefix("im");
        WebsitePackageService service = new WebsitePackageService(
                releasePackageRepository,
                objectStorageService,
                properties,
                tempDir.toString()
        );
        ReleasePackage pkg = buildReleasePackage("legacy-installer.exe", "/public/releases/files/legacy-installer.exe");
        Path legacyFile = tempDir.resolve("legacy-installer.exe");
        Files.write(legacyFile, "legacy".getBytes(StandardCharsets.UTF_8));

        when(releasePackageRepository.findByStoredFileName("legacy-installer.exe")).thenReturn(Optional.of(pkg));
        when(objectStorageService.getObject("legacy-installer.exe")).thenThrow(new BusinessException(org.springframework.http.HttpStatus.NOT_FOUND, "对象存储文件不存在"));

        Resource resource = service.loadPackageFile("legacy-installer.exe");

        assertTrue(resource.exists());
        assertEquals(legacyFile.toFile().getAbsolutePath(), resource.getFile().getAbsolutePath());
    }

    @Test
    void loadPackageFileThrowsWhenPackageRecordDoesNotExist() {
        when(releasePackageRepository.findByStoredFileName("missing")).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> websitePackageService.loadPackageFile("missing")
        );

        assertEquals("安装包不存在", exception.getMessage());
    }

    @Test
    void publishPackageConvertsMultipartReadFailureToBusinessException() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "broken.dmg",
                "application/octet-stream",
                new byte[]{1, 2}
        ) {
            @Override
            public java.io.InputStream getInputStream() throws IOException {
                throw new IOException("boom");
            }
        };

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> websitePackageService.publishPackage("macos", "1.0.0", null, null, file, 1L)
        );

        assertEquals("保存安装包文件失败", exception.getMessage());
    }

    private ReleasePackage buildReleasePackage(String storedFileName, String downloadPath) {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-16T10:20:30+08:00");
        return new ReleasePackage(
                1L,
                "macos",
                "1.0.0",
                "100",
                "first release",
                "installer.dmg",
                storedFileName,
                5L,
                "application/octet-stream",
                downloadPath,
                true,
                88L,
                now,
                now
        );
    }
}
