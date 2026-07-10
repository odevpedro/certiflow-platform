package com.certiflow.infrastructure.config;

import com.certiflow.shared.config.AwsConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import software.amazon.awssdk.services.s3.S3Client;

@ApplicationScoped
public class S3Config {

    @Produces
    @Singleton
    public S3Client s3Client() {
        return AwsConfig.s3Builder().build();
    }
}
