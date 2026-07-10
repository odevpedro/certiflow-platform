package com.certiflow.infrastructure.config;

import com.certiflow.shared.config.AwsConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import software.amazon.awssdk.services.sqs.SqsClient;

@ApplicationScoped
public class SqsConfig {

    @Produces
    @Singleton
    public SqsClient sqsClient() {
        return AwsConfig.sqsBuilder().build();
    }
}
