package com.abd.imserver.storage;

import com.abd.imserver.common.BusinessException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.InputStream;

@Service
public class ObjectStorageService {

    private static final Logger log = LoggerFactory.getLogger(ObjectStorageService.class);

    private final ObjectStorageProperties properties;
    private final MinioClient minioClient;

    public ObjectStorageService(ObjectStorageProperties properties) {
        this.properties = properties;
        this.minioClient = MinioClient.builder()
                .endpoint(normalizeEndpoint(properties))
                .credentials(properties.getAccessKey(), properties.getSecretKey())
                .build();
    }

    public void upload(String objectKey, InputStream inputStream, long size, String contentType) {
        try {
            ensureBucket();
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(properties.getBucket())
                            .object(objectKey)
                            .stream(inputStream, size, -1)
                            .contentType(contentType == null || contentType.trim().isEmpty() ? "application/octet-stream" : contentType)
                            .build()
            );
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("object storage upload failed, endpoint={}, bucket={}, objectKey={}",
                    properties.getEndpoint(), properties.getBucket(), objectKey, e);
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "上传文件到对象存储失败");
        }
    }

    public ObjectStorageFile getObject(String objectKey) {
        try {
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(properties.getBucket())
                            .object(objectKey)
                            .build()
            );
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(properties.getBucket())
                            .object(objectKey)
                            .build()
            );
            return new ObjectStorageFile(inputStream, stat.size(), stat.contentType());
        } catch (Exception e) {
            log.error("object storage get failed, endpoint={}, bucket={}, objectKey={}",
                    properties.getEndpoint(), properties.getBucket(), objectKey, e);
            throw new BusinessException(HttpStatus.NOT_FOUND, "对象存储文件不存在");
        }
    }

    private void ensureBucket() throws Exception {
        boolean exists = minioClient.bucketExists(
                BucketExistsArgs.builder()
                        .bucket(properties.getBucket())
                        .build()
        );
        if (!exists && properties.isAutoCreateBucket()) {
            minioClient.makeBucket(
                    MakeBucketArgs.builder()
                            .bucket(properties.getBucket())
                            .build()
            );
            return;
        }
        if (!exists) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "对象存储 bucket 不存在");
        }
    }

    private String normalizeEndpoint(ObjectStorageProperties properties) {
        String endpoint = properties.getEndpoint();
        if (endpoint == null || endpoint.trim().isEmpty()) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "对象存储 endpoint 未配置");
        }
        String trimmed = endpoint.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        return (properties.isSecure() ? "https://" : "http://") + trimmed;
    }
}
