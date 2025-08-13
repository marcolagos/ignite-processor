package com.ignite.processor.service;

import com.ignite.processor.common.Job;
import com.ignite.processor.interfaces.FileProvider;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.io.ByteArrayOutputStream;
import java.util.logging.Logger;

@Singleton
public class S3FileProvider implements FileProvider {
    private static final Logger logger = Logger.getLogger(S3FileProvider.class.getName());

    private final S3Client s3Client;

    @Inject
    public S3FileProvider() {
        String forcePathStyle = System.getenv("AWS_S3_FORCE_PATH_STYLE");
        if ("true".equalsIgnoreCase(forcePathStyle)) {
            logger.info("Using path-style access for S3");
            S3Configuration s3Config = S3Configuration.builder()
                    .pathStyleAccessEnabled(true)
                    .build();
            
            this.s3Client = S3Client.builder()
                    .serviceConfiguration(s3Config)
                    .build();
        } else {
            this.s3Client = S3Client.create();
        }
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
