package com.hrmanager.integration.storage;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import javax.annotation.PreDestroy;
import java.net.URI;
import java.time.Duration;

/**
 * S3 协议实现. 只使用建桶, 上传, 下载和删除这类基础接口, 便于更换存储服务.
 */
@Component
@EnableConfigurationProperties(StorageProperties.class)
public class S3FileStorage implements FileStorage {

    private final S3Client client;
    private final String bucket;
    private volatile boolean bucketReady;

    public S3FileStorage(StorageProperties properties) {
        if (!StringUtils.hasText(properties.getAccessKey()) || !StringUtils.hasText(properties.getSecretKey())) {
            throw new IllegalStateException(
                    "缺少对象存储密钥: 设置 HRMS_S3_ACCESS_KEY 和 HRMS_S3_SECRET_KEY, 本地开发执行 bash scripts/ops/storage.sh");
        }
        this.bucket = properties.getBucket();
        this.client = S3Client.builder()
                .endpointOverride(URI.create(properties.getEndpoint()))
                .region(Region.of(properties.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.getAccessKey(), properties.getSecretKey())))
                // 自建服务一般只支持路径风格, 也不一定支持新版默认的校验和
                .forcePathStyle(true)
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .httpClientBuilder(ApacheHttpClient.builder()
                        .connectionTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                        .socketTimeout(Duration.ofMillis(properties.getReadTimeoutMs())))
                .overrideConfiguration(config -> config
                        .apiCallAttemptTimeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                        .apiCallTimeout(Duration.ofMillis(properties.getCallTimeoutMs())))
                .build();
    }

    @Override
    public void put(String key, byte[] content, String contentType) {
        ensureBucket();
        client.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
                RequestBody.fromBytes(content));
    }

    @Override
    public byte[] get(String key) {
        try {
            return client.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(key).build()).asByteArray();
        } catch (NoSuchKeyException ex) {
            return null;
        }
    }

    @Override
    public void delete(String key) {
        client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
    }

    @PreDestroy
    public void close() {
        client.close();
    }

    /** 首次写入时建桶, 存储服务暂时不可用不影响应用启动. */
    private void ensureBucket() {
        if (bucketReady) {
            return;
        }
        try {
            client.headBucket(builder -> builder.bucket(bucket));
        } catch (NoSuchBucketException ex) {
            client.createBucket(builder -> builder.bucket(bucket));
        }
        bucketReady = true;
    }
}
