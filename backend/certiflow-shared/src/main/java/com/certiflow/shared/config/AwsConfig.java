package com.certiflow.shared.config;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.awscore.client.builder.AwsClientBuilder;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.EventBridgeClientBuilder;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.SesClientBuilder;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;

import java.net.URI;

public final class AwsConfig {

    private AwsConfig() {
    }

    /**
     * Configure access to document storage.
     *
     * @return a configured client builder
     */
    public static S3ClientBuilder s3Builder() {
        return configure(S3Client.builder());
    }

    /**
     * Configure access to application tables.
     *
     * @return a configured client builder
     */
    public static DynamoDbClientBuilder dynamoDbBuilder() {
        return configure(DynamoDbClient.builder());
    }

    /**
     * Configure access to message queues.
     *
     * @return a configured client builder
     */
    public static SqsClientBuilder sqsBuilder() {
        return configure(SqsClient.builder());
    }

    /**
     * Configure the domain event bus client.
     *
     * @return a configured client builder
     */
    public static EventBridgeClientBuilder eventBridgeBuilder() {
        return configure(EventBridgeClient.builder());
    }

    /**
     * Configure the email delivery client.
     *
     * @return a configured client builder
     */
    public static SesClientBuilder sesBuilder() {
        return configure(SesClient.builder());
    }

    /**
     * Read the region from the environment or JVM settings.
     *
     * @return the configured region or us-east-1
     */
    public static Region resolveRegion() {
        String region = System.getenv("AWS_REGION");
        if (region == null || region.isBlank()) {
            region = System.getProperty("aws.region", "us-east-1");
        }
        return Region.of(region);
    }

    /**
     * Use explicit credentials or the SDK provider chain.
     *
     * @return provider used by application clients
     */
    public static AwsCredentialsProvider resolveCredentials() {
        String accessKey = System.getenv("AWS_ACCESS_KEY_ID");
        String secretKey = System.getenv("AWS_SECRET_ACCESS_KEY");
        if (accessKey == null) {
            accessKey = System.getProperty(
                "aws.credentials.static-provider.access-key-id");
        }
        if (secretKey == null) {
            secretKey = System.getProperty(
                "aws.credentials.static-provider.secret-access-key");
        }
        if (accessKey != null && secretKey != null
                && !accessKey.isEmpty() && !secretKey.isEmpty()) {
            return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey));
        }
        return DefaultCredentialsProvider.create();
    }

    private static <B extends AwsClientBuilder<B, ?>> B configure(
            final B builder) {
        builder.region(resolveRegion())
            .credentialsProvider(resolveCredentials());
        URI endpoint = resolveEndpoint("aws.endpoint-url");
        if (endpoint != null) {
            builder.endpointOverride(endpoint);
        }
        return builder;
    }

    private static URI resolveEndpoint(final String propertyKey) {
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
