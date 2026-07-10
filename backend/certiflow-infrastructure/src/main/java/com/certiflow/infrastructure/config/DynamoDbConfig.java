package com.certiflow.infrastructure.config;

import com.certiflow.shared.config.AwsConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@ApplicationScoped
public class DynamoDbConfig {

    @Produces
    @Singleton
    public DynamoDbClient dynamoDbClient() {
        return AwsConfig.dynamoDbBuilder().build();
    }
}
