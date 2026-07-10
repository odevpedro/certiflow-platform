package com.certiflow.infrastructure.config;

import com.certiflow.shared.config.AwsConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;

@ApplicationScoped
public class EventBridgeConfig {

    @Produces
    @Singleton
    public EventBridgeClient eventBridgeClient() {
        return AwsConfig.eventBridgeBuilder().build();
    }
}
