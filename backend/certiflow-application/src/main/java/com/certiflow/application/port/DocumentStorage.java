package com.certiflow.application.port;

import java.net.URL;
import java.util.Map;
import java.util.Optional;

public interface DocumentStorage {
    URL generatePresignedUploadUrl(String tenantId, String supplierId, String documentId,
                                    int version, String filename, String contentType, long maxSize);
    URL generatePresignedDownloadUrl(String s3Key, int expirationMinutes);
    void confirmUpload(String s3Key);
    Map<String, String> getObjectMetadata(String s3Key);
    Optional<String> calculateChecksum(String s3Key);
    void deleteObject(String s3Key);
}
