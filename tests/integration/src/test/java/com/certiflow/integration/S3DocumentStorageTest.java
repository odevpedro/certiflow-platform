package com.certiflow.integration;

import com.amazonaws.HttpMethod;
import com.amazonaws.services.s3.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class S3DocumentStorageTest extends BaseIntegrationTest {

    private String bucketName;

    @BeforeEach
    void setUp() {
        bucketName = NAMESPACE + "-docs-" + java.util.UUID.randomUUID();
        createBucket(bucketName);
    }

    private byte[] download(String key) throws IOException {
        try (S3Object object = s3Client.getObject(bucketName, key)) {
            return object.getObjectContent().readAllBytes();
        }
    }

    @Test
    void shouldUploadFileToS3() throws IOException {
        String key = "tenant-1/documents/doc-upload-1.pdf";
        byte[] content = "conteudo do documento PDF".getBytes(StandardCharsets.UTF_8);

        s3Client.putObject(bucketName, key, new ByteArrayInputStream(content), new ObjectMetadata());

        assertTrue(s3Client.doesObjectExist(bucketName, key));

        byte[] retrieved = download(key);
        assertArrayEquals(content, retrieved);
    }

    @Test
    void shouldGeneratePresignedUploadUrl() {
        String key = "tenant-1/documents/doc-presigned-upload.pdf";

        Date expiration = new Date(System.currentTimeMillis() + 3600_000);
        URL url = s3Client.generatePresignedUrl(bucketName, key, expiration, HttpMethod.PUT);

        assertNotNull(url);
        assertTrue(url.toString().contains(bucketName));
        assertTrue(url.toString().contains(key));
        assertTrue(url.getQuery().contains("X-Amz-Credential="));
        assertTrue(url.getQuery().contains("X-Amz-Signature="));
    }

    @Test
    void shouldGeneratePresignedDownloadUrl() {
        String key = "tenant-1/documents/doc-presigned-download.pdf";
        byte[] content = "conteudo para download".getBytes(StandardCharsets.UTF_8);
        s3Client.putObject(bucketName, key, new ByteArrayInputStream(content), new ObjectMetadata());

        Date expiration = new Date(System.currentTimeMillis() + 3600_000);
        URL url = s3Client.generatePresignedUrl(bucketName, key, expiration, HttpMethod.GET);

        assertNotNull(url);
        assertTrue(url.toString().contains(bucketName));
        assertTrue(url.toString().contains(key));
    }

    @Test
    void shouldConfirmUploadByCheckingExistence() {
        String key = "tenant-1/documents/doc-confirm-upload.pdf";
        assertFalse(s3Client.doesObjectExist(bucketName, key));

        s3Client.putObject(bucketName, key, new ByteArrayInputStream("test".getBytes()), new ObjectMetadata());

        assertTrue(s3Client.doesObjectExist(bucketName, key));
    }

    @Test
    void shouldCalculateChecksum() throws Exception {
        String key = "tenant-1/documents/doc-checksum.pdf";
        byte[] content = "conteudo para checksum SHA-256".getBytes(StandardCharsets.UTF_8);

        PutObjectRequest putRequest = new PutObjectRequest(bucketName, key,
            new ByteArrayInputStream(content), new ObjectMetadata());
        PutObjectResult putResult = s3Client.putObject(putRequest);

        assertNotNull(putResult.getContentMd5());

        String expectedMd5 = Base64.getEncoder().encodeToString(
            MessageDigest.getInstance("MD5").digest(content));
        assertEquals(expectedMd5, putResult.getContentMd5());
    }

    @Test
    void shouldDeleteFile() {
        String key = "tenant-1/documents/doc-delete.pdf";
        s3Client.putObject(bucketName, key, new ByteArrayInputStream("delete me".getBytes()), new ObjectMetadata());
        assertTrue(s3Client.doesObjectExist(bucketName, key));

        s3Client.deleteObject(bucketName, key);
        assertFalse(s3Client.doesObjectExist(bucketName, key));
    }

    @Test
    void shouldListObjectsWithPrefix() {
        s3Client.putObject(bucketName, "tenant-1/documents/doc-a.pdf", new ByteArrayInputStream("a".getBytes()), new ObjectMetadata());
        s3Client.putObject(bucketName, "tenant-1/documents/doc-b.pdf", new ByteArrayInputStream("b".getBytes()), new ObjectMetadata());
        s3Client.putObject(bucketName, "tenant-2/documents/doc-c.pdf", new ByteArrayInputStream("c".getBytes()), new ObjectMetadata());

        ObjectListing listing = s3Client.listObjects(bucketName, "tenant-1/");
        assertEquals(2, listing.getObjectSummaries().size());
    }

    @Test
    void shouldSetObjectTags() {
        String key = "tenant-1/documents/doc-tags.pdf";
        s3Client.putObject(bucketName, key, new ByteArrayInputStream("tags".getBytes()), new ObjectMetadata());

        s3Client.setObjectTagging(new SetObjectTaggingRequest(bucketName, key,
            new ObjectTagging(java.util.List.of(
                new Tag("tenantId", "tenant-1"),
                new Tag("documentType", "CERTIFICATE")
            ))));

        GetObjectTaggingResult tags = s3Client.getObjectTagging(new GetObjectTaggingRequest(bucketName, key));
        assertEquals(2, tags.getTagSet().size());
        assertTrue(tags.getTagSet().stream().anyMatch(t -> "tenantId".equals(t.getKey())));
    }

    @Test
    void shouldGetObjectMetadata() {
        String key = "tenant-1/documents/doc-metadata.pdf";

        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType("application/pdf");
        byte[] payload = "metadata test".getBytes(StandardCharsets.UTF_8);
        metadata.setContentLength(payload.length);
        metadata.addUserMetadata("document-id", "doc-123");

        s3Client.putObject(bucketName, key,
            new ByteArrayInputStream(payload), metadata);

        ObjectMetadata retrieved = s3Client.getObjectMetadata(bucketName, key);
        assertEquals(payload.length, retrieved.getContentLength());
        assertEquals("application/pdf", retrieved.getContentType());
        assertEquals("doc-123", retrieved.getUserMetaDataOf("document-id"));
    }

    @Test
    void shouldEnforceTenantKeyIsolation() throws IOException {
        String tenant1Key = "tenant-s3-a/documents/secret.pdf";
        String tenant2Key = "tenant-s3-b/documents/secret.pdf";

        s3Client.putObject(bucketName, tenant1Key,
            new ByteArrayInputStream("tenant A secret".getBytes()), new ObjectMetadata());
        s3Client.putObject(bucketName, tenant2Key,
            new ByteArrayInputStream("tenant B secret".getBytes()), new ObjectMetadata());

        String content1 = new String(download(tenant1Key), StandardCharsets.UTF_8);
        assertEquals("tenant A secret", content1);

        String content2 = new String(download(tenant2Key), StandardCharsets.UTF_8);
        assertEquals("tenant B secret", content2);
    }

    @Test
    void shouldCopyObjectWithinBucket() {
        String sourceKey = "tenant-1/documents/doc-source.pdf";
        String destKey = "tenant-1/archive/doc-source.pdf";

        s3Client.putObject(bucketName, sourceKey,
            new ByteArrayInputStream("copy test".getBytes()), new ObjectMetadata());

        s3Client.copyObject(bucketName, sourceKey, bucketName, destKey);

        assertTrue(s3Client.doesObjectExist(bucketName, sourceKey));
        assertTrue(s3Client.doesObjectExist(bucketName, destKey));
    }
}
