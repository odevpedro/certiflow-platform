package com.certiflow.infrastructure.storage.s3;

import com.certiflow.application.port.DocumentStorage;
import com.certiflow.shared.util.SanitizationUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URL;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class S3DocumentStorage implements DocumentStorage {

    private static final String BUCKET_NAME = "certiflow-documents";
    private static final int DEFAULT_EXPIRATION_MINUTES = 60;
    private static final long MAX_FILE_SIZE_BYTES = 50 * 1024 * 1024L;

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Inject
    public S3DocumentStorage(S3Client s3Client) {
        this.s3Client = s3Client;
        this.s3Presigner = S3Presigner.builder()
            .credentialsProvider(s3Client.serviceClientConfiguration().credentialsProvider())
            .region(s3Client.serviceClientConfiguration().region())
            .endpointOverride(s3Client.serviceClientConfiguration().endpointOverride().orElse(null))
            .build();
    }

    private String buildKey(String tenantId, String supplierId, String documentId) {
        String sanitizedTenant = SanitizationUtil.sanitizePathSegment(tenantId);
        String sanitizedSupplier = SanitizationUtil.sanitizePathSegment(supplierId);
        String sanitizedDoc = SanitizationUtil.sanitizePathSegment(documentId);
        return "tenants/" + sanitizedTenant + "/suppliers/" + sanitizedSupplier + "/documents/" + sanitizedDoc;
    }

    @Override
    public URL generatePresignedUploadUrl(String tenantId, String supplierId, String documentId,
                                           int version, String filename, String contentType, long maxSize) {
        if (maxSize > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File size exceeds maximum allowed size of " + MAX_FILE_SIZE_BYTES + " bytes");
        }

        String sanitizedFilename = SanitizationUtil.sanitizeFilename(filename);
        String s3Key = buildKey(tenantId, supplierId, documentId) + "/v" + version + "/" + sanitizedFilename;

        Map<String, String> metadata = Map.of(
            "tenant-id", tenantId,
            "supplier-id", supplierId,
            "document-id", documentId,
            "version", String.valueOf(version),
            "original-filename", filename,
            "content-type", contentType
        );

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
            .bucket(BUCKET_NAME)
            .key(s3Key)
            .contentType(contentType)
            .metadata(metadata)
            .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
            .putObjectRequest(putObjectRequest)
            .signatureDuration(Duration.ofMinutes(DEFAULT_EXPIRATION_MINUTES))
            .build();

        PresignedPutObjectRequest presignedRequest = s3Presigner.presignPutObject(presignRequest);
        return presignedRequest.url();
    }

    @Override
    public URL generatePresignedDownloadUrl(String s3Key, int expirationMinutes) {
        if (expirationMinutes <= 0) {
            expirationMinutes = DEFAULT_EXPIRATION_MINUTES;
        }

        var getObjectRequest = software.amazon.awssdk.services.s3.model.GetObjectRequest.builder()
            .bucket(BUCKET_NAME)
            .key(s3Key)
            .build();

        var presignRequest = software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest.builder()
            .getObjectRequest(getObjectRequest)
            .signatureDuration(Duration.ofMinutes(expirationMinutes))
            .build();

        var presignedRequest = s3Presigner.presignGetObject(presignRequest);
        return presignedRequest.url();
    }

    @Override
    public void confirmUpload(String s3Key) {
        try {
            HeadObjectResponse metadata = s3Client.headObject(HeadObjectRequest.builder()
                .bucket(BUCKET_NAME)
                .key(s3Key)
                .build());
        } catch (NoSuchKeyException e) {
            throw new IllegalStateException("Upload not confirmed: object not found at key: " + s3Key);
        }
    }

    @Override
    public Map<String, String> getObjectMetadata(String s3Key) {
        try {
            HeadObjectResponse response = s3Client.headObject(HeadObjectRequest.builder()
                .bucket(BUCKET_NAME)
                .key(s3Key)
                .build());
            return response.metadata();
        } catch (NoSuchKeyException e) {
            return Map.of();
        }
    }

    @Override
    public Optional<String> calculateChecksum(String s3Key) {
        try {
            HeadObjectResponse response = s3Client.headObject(HeadObjectRequest.builder()
                .bucket(BUCKET_NAME)
                .key(s3Key)
                .build());
            String eTag = response.eTag();
            if (eTag != null) {
                eTag = eTag.replace("\"", "");
            }
            return Optional.ofNullable(eTag);
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        }
    }

    @Override
    public void deleteObject(String s3Key) {
        s3Client.deleteObject(DeleteObjectRequest.builder()
            .bucket(BUCKET_NAME)
            .key(s3Key)
            .build());
    }
}
