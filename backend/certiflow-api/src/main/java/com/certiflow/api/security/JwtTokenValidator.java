package com.certiflow.api.security;

import jakarta.enterprise.context.ApplicationScoped;
import org.jose4j.jwt.JwtClaims;
import org.jose4j.jwt.MalformedClaimException;
import org.jose4j.jwt.consumer.InvalidJwtException;
import org.jose4j.jwt.consumer.JwtConsumer;
import org.jose4j.jwt.consumer.JwtConsumerBuilder;

@ApplicationScoped
public class JwtTokenValidator {

    private static final String ISSUER = "certiflow-local";

    public JwtClaims validateToken(String token) {
        try {
            JwtConsumer jwtConsumer = new JwtConsumerBuilder()
                .setRequireExpirationTime()
                .setMaxFutureValidityInMinutes(65)
                .setAllowedClockSkewInSeconds(30)
                .setRequireSubject()
                .setExpectedIssuer(ISSUER)
                .setSkipSignatureVerification()
                .build();

            return jwtConsumer.processToClaims(token);
        } catch (InvalidJwtException | MalformedClaimException e) {
            throw new SecurityException("Invalid JWT token: " + e.getMessage(), e);
        }
    }

    public JwtClaims extractClaims(String token) {
        try {
            JwtConsumer jwtConsumer = new JwtConsumerBuilder()
                .setSkipSignatureVerification()
                .setSkipAllValidators()
                .build();
            return jwtConsumer.processToClaims(token);
        } catch (InvalidJwtException | MalformedClaimException e) {
            throw new SecurityException("Failed to extract claims: " + e.getMessage(), e);
        }
    }

    public boolean isTokenValid(String token) {
        try {
            validateToken(token);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }
}
