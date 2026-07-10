package com.certiflow.shared.config;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.net.URI;

public final class AwsConfig {

    private AwsConfig() {}

    public static S3Client.Builder s3Builder() {
        return S3Client.builder()
            .region(resolveRegion())
            .credentialsProvider(resolveCredentials())
            .endpointOverride(resolveEndpoint("aws.endpoint-url"));
    }

    public static DynamoDbClient.Builder dynamoDbBuilder() {
        return DynamoDbClient.builder()
            .region(resolveRegion())
            .credentialsProvider(resolveCredentials())
            .endpointOverride(resolveEndpoint("aws.endpoint-url"));
    }

    public static SqsClient.Builder sqsBuilder() {
        return SqsClient.builder()
            .region(resolveRegion())
            .credentialsProvider(resolveCredentials())
            .endpointOverride(resolveEndpoint("aws.endpoint-url"));
    }

    public static EventBridgeClient.Builder eventBridgeBuilder() {
        return EventBridgeClient.builder()
            .region(resolveRegion())
            .credentialsProvider(resolveCredentials())
            .endpointOverride(resolveEndpoint("aws.endpoint-url"));
    }

    public static SesClient.Builder sesBuilder() {
        return SesClient.builder()
            .region(resolveRegion())
            .credentialsProvider(resolveCredentials())
            .endpointOverride(resolveEndpoint("aws.endpoint-url"));
    }

    public static Region resolveRegion() {
        String region = System.getenv("AWS_REGION");
        if (region == null || region.isBlank()) {
            region = System.getProperty("aws.region", "us-east-1");
        }
        return Region.of(region);
    }

    public static AwsCredentialsProvider resolveCredentials() {
        String accessKey = System.getenv("AWS_ACCESS_KEY_ID");
        String secretKey = System.getenv("AWS_SECRET_ACCESS_KEY");
        if (accessKey == null) {
            accessKey = System.getProperty("aws.credentials.static-provider.access-key-id");
        }
        if (secretKey == null) {
            secretKey = System.getProperty("aws.credentials.static-provider.secret-access-key");
        }
        if (accessKey != null && secretKey != null && !accessKey.isEmpty() && !secretKey.isEmpty()) {
            return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
        }
        return DefaultCredentialsProvider.create();
    }

    private static URI resolveEndpoint(String propertyKey) {
        String endpoint = System.getenv("AWS_ENDPOINT_URL");
        if (endpoint == null || endpoint.isBlank()) {
            endpoint = System.getProperty(propertyKey);
        }
        if (endpoint != null && !endpoint.isBlank()) {
            return URI.create(endpoint);
        }
        return null;
    }
}
