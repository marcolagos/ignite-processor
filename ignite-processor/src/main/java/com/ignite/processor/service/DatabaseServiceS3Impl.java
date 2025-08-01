package com.ignite.processor.service;

import com.ignite.processor.common.Job;
import com.ignite.processor.config.AppConfig;
import com.ignite.processor.interfaces.DatabaseService;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import javax.inject.Inject;

import javax.inject.Singleton;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.util.logging.Logger;

@Singleton
public class DatabaseServiceS3Impl implements DatabaseService {
    private static final Logger logger = Logger.getLogger(DatabaseServiceS3Impl.class.getName());

    private final S3Client s3Client;
    private final AppConfig appConfig;

    @Inject
    public DatabaseServiceS3Impl(AppConfig appConfig) {
        this.appConfig = appConfig;
        this.s3Client = createS3Client();
    }

    private S3Client createS3Client() {
        S3ClientBuilder builder = S3Client.builder();
        String environment = appConfig.getAws().getEnvironment();
        if ("dev".equalsIgnoreCase(environment)) {
            builder.endpointOverride(URI.create(appConfig.getAws().getS3().getEndpoint()));
            builder.region(Region.US_EAST_1);
            builder.serviceConfiguration(
                S3Configuration.builder()
                    .pathStyleAccessEnabled(true)
                    .build()
            );
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create("accessKey", "secretKey")
            ));
        }
        return builder.build();
    }

    @Override
    public byte[] download(Job job) {
        String bucket = job.getJobRequest().getBucket();
        String key = job.getJobRequest().getKey();

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        try (
            ResponseInputStream<GetObjectResponse> s3Object = s3Client.getObject(getObjectRequest);
            ByteArrayOutputStream baos = new ByteArrayOutputStream()
        ) {

            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = s3Object.read(buffer)) != -1) {
                baos.write(buffer, 0, bytesRead);
            }

            byte[] data = baos.toByteArray();
            logger.info(String.format("Downloaded %d bytes from s3://%s/%s", data.length, bucket, key));
            return data;
        } catch (Exception e) {
            logger.severe("Failed to download from S3: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }
}
