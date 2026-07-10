package com.certiflow.config;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.net.URI;

public record LambdaConfig(
        DynamoDbClient dynamoDbClient,
        EventBridgeClient eventBridgeClient,
        SqsClient sqsClient
) {

    public static LambdaConfig load() {
        var endpointOverride = env("AWS_ENDPOINT_URL");
        var regionStr = envOrDefault("AWS_REGION", "us-east-1");
        var region = Region.of(regionStr);
        var useLocalStack = endpointOverride != null
                && (endpointOverride.contains("localhost") || endpointOverride.contains("localstack"));

        var credsProvider = useLocalStack
                ? StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test"))
                : DefaultCredentialsProvider.create();

        var dynamoBuilder = DynamoDbClient.builder()
                .region(region)
                .credentialsProvider(credsProvider);

        var eventBridgeBuilder = EventBridgeClient.builder()
                .region(region)
                .credentialsProvider(credsProvider);

        var sqsBuilder = SqsClient.builder()
                .region(region)
                .credentialsProvider(credsProvider);

        if (endpointOverride != null) {
            var uri = URI.create(endpointOverride);
            dynamoBuilder.endpointOverride(uri);
            eventBridgeBuilder.endpointOverride(uri);
            sqsBuilder.endpointOverride(uri);
        }

        return new LambdaConfig(
                dynamoBuilder.build(),
                eventBridgeBuilder.build(),
                sqsBuilder.build()
        );
    }

    private static String env(String key) {
        return System.getenv(key);
    }

    private static String envOrDefault(String key, String def) {
        var val = System.getenv(key);
        return val != null ? val : def;
    }
}
