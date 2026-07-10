package com.certiflow.api.config;

import io.smallrye.jwt.auth.principal.DefaultJWTCallerPrincipal;
import io.smallrye.jwt.auth.principal.JWTAuthContextInfo;
import io.smallrye.jwt.auth.principal.JWTCallerPrincipal;
import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.config.JWTAuthContextInfoProvider;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jose4j.jwt.consumer.JwtConsumer;
import org.jose4j.jwt.consumer.JwtConsumerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.stream.Collectors;

@ApplicationScoped
public class JwtConfig {

    private static final Logger LOG = LoggerFactory.getLogger(JwtConfig.class);

    private final String publicKeyLocation;
    private final String issuer;

    @Inject
    public JwtConfig(@ConfigProperty(name = "mp.jwt.verify.publickey.location") String publicKeyLocation,
                     @ConfigProperty(name = "mp.jwt.verify.issuer") String issuer) {
        this.publicKeyLocation = publicKeyLocation;
        this.issuer = issuer;
    }

    @Produces
    @ApplicationScoped
    public JWTAuthContextInfo produceJWTAuthContextInfo() {
        JWTAuthContextInfo contextInfo = new JWTAuthContextInfo();
        contextInfo.setIssuedBy(issuer);
        contextInfo.setExpirationGracePeriodInSecs(30);

        try {
            String publicKeyPEM = readPublicKey();
            if (publicKeyPEM != null) {
                contextInfo.setPublicKeyContent(publicKeyPEM);
            } else {
                LOG.warn("No public key found at {}, using default unsecured mode", publicKeyLocation);
            }
        } catch (Exception e) {
            LOG.warn("Could not load public key from {}: {}. Using default configuration.", publicKeyLocation, e.getMessage());
        }

        return contextInfo;
    }

    @Produces
    @ApplicationScoped
    public JwtConsumer produceJwtConsumer() {
        return new JwtConsumerBuilder()
            .setSkipSignatureVerification(true)
            .setSkipAllValidators()
            .build();
    }

    private String readPublicKey() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(publicKeyLocation)) {
            if (is != null) {
                return new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))
                    .lines()
                    .collect(Collectors.joining("\n"));
            }
        } catch (IOException e) {
            LOG.warn("Failed to read public key from {}: {}", publicKeyLocation, e.getMessage());
        }
        return null;
    }
}
