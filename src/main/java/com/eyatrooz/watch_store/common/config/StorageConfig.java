package com.eyatrooz.watch_store.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;

/**
 * S3 client for image storage: MinIO in dev, Cloudflare R2 in prod (R-14)
 */

@Configuration
public class StorageConfig {

    @Value("${app.storage.endpoint}")
    private String endpoint;

    @Value("${app.storage.access-key}")
    private String accessKey;

    @Value("${app.storage.secret-key}")
    private String secretKey;

    @Bean
    S3Client s3Client(){
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                // MinIO ignores the region and R2 treats us-east-1 as "auto", but the SDK requires one
                .region(Region.US_EAST_1)
                .credentialsProvider(
                        StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                // bucket in the path (http://host/bucket/key): MinIO needs it, R2 supports it
                .forcePathStyle(true)
                .build();
    }
}
