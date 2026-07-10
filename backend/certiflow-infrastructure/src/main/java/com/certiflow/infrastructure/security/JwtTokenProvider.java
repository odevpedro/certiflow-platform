package com.certiflow.infrastructure.security;

import com.certiflow.domain.entity.Tenant;
import com.certiflow.domain.entity.User;
import com.certiflow.domain.enumeration.RoleType;
import io.smallrye.jwt.build.Jwt;
import io.smallrye.jwt.build.JwtClaimsBuilder;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.jwt.Claims;
import org.jose4j.jwt.JwtClaims;
import org.jose4j.jwt.MalformedClaimException;
import org.jose4j.jwt.consumer.InvalidJwtException;
import org.jose4j.jwt.consumer.JwtConsumer;
import org.jose4j.jwt.consumer.JwtConsumerBuilder;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class JwtTokenProvider {

    private static final String ISSUER = "certiflow-local";
    private static final int TOKEN_LIFESPAN_SECONDS = 3600;

    public String generateToken(User user, Tenant tenant) {
        JwtClaimsBuilder claimsBuilder = Jwt.claims();

        claimsBuilder.issuer(ISSUER);
        claimsBuilder.subject(user.getId());
        claimsBuilder.upn(user.getEmail());
        claimsBuilder.claim("tenant_id", user.getTenantId());
        claimsBuilder.claim("tenant_name", tenant != null ? tenant.getName() : "");
        claimsBuilder.claim("email", user.getEmail());
        claimsBuilder.claim("name", user.getDisplayName());
        claimsBuilder.claim("supplier_id", user.getSupplierId() != null ? user.getSupplierId() : "");
        claimsBuilder.claim("user_status", user.getStatus().name());
        claimsBuilder.expiresAt(Instant.now().plusSeconds(TOKEN_LIFESPAN_SECONDS));
        claimsBuilder.issuedAt(Instant.now());

        if (user.getRoles() != null && !user.getRoles().isEmpty()) {
            List<String> roleStrings = user.getRoles().stream()
                .map(RoleType::name)
                .collect(Collectors.toList());
            claimsBuilder.groups(roleStrings);
        }

        return claimsBuilder.sign();
    }

    public String generateTokenWithClaims(Map<String, Object> customClaims) {
        JwtClaimsBuilder claimsBuilder = Jwt.claims();
        claimsBuilder.issuer(ISSUER);
        claimsBuilder.expiresAt(Instant.now().plusSeconds(TOKEN_LIFESPAN_SECONDS));
        claimsBuilder.issuedAt(Instant.now());

        for (Map.Entry<String, Object> entry : customClaims.entrySet()) {
            claimsBuilder.claim(entry.getKey(), entry.getValue());
        }

        return claimsBuilder.sign();
    }

    public JwtClaims validateToken(String token) {
        try {
            JwtConsumer jwtConsumer = new JwtConsumerBuilder()
                .setRequireExpirationTime()
                .setMaxFutureValidityInMinutes(TOKEN_LIFESPAN_SECONDS / 60 + 5)
                .setAllowedClockSkewInSeconds(30)
                .setRequireSubject()
                .setExpectedIssuer(ISSUER)
                .setSkipSignatureVerification()
                .build();

            return jwtConsumer.processToClaims(token);
        } catch (InvalidJwtException | MalformedClaimException e) {
            throw new SecurityException("Invalid or expired JWT token: " + e.getMessage(), e);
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
            throw new SecurityException("Failed to extract claims from token: " + e.getMessage(), e);
        }
    }

    public String getTenantIdFromToken(String token) {
        try {
            JwtClaims claims = extractClaims(token);
            return claims.getStringClaimValue("tenant_id");
        } catch (MalformedClaimException e) {
            throw new SecurityException("Failed to extract tenant_id from token", e);
        }
    }

    public String getUserIdFromToken(String token) {
        try {
            JwtClaims claims = extractClaims(token);
            return claims.getSubject();
        } catch (MalformedClaimException e) {
            throw new SecurityException("Failed to extract subject from token", e);
        }
    }

    public Set<String> getRolesFromToken(String token) {
        try {
            JwtClaims claims = extractClaims(token);
            List<String> groups = claims.getStringListClaimValue("groups");
            if (groups == null) {
                String group = claims.getStringClaimValue("groups");
                if (group != null) {
                    return new HashSet<>(Arrays.asList(group.split(",")));
                }
                return Collections.emptySet();
            }
            return new HashSet<>(groups);
        } catch (MalformedClaimException e) {
            return Collections.emptySet();
        }
    }

    public String refreshToken(String token) {
        JwtClaims existingClaims = extractClaims(token);
        try {
            JwtClaimsBuilder claimsBuilder = Jwt.claims();
            claimsBuilder.issuer(ISSUER);
            claimsBuilder.subject(existingClaims.getSubject());
            claimsBuilder.expiresAt(Instant.now().plusSeconds(TOKEN_LIFESPAN_SECONDS));
            claimsBuilder.issuedAt(Instant.now());

            String upn = existingClaims.getStringClaimValue("upn");
            if (upn != null) claimsBuilder.upn(upn);

            for (String claimName : existingClaims.getClaimNames()) {
                if (!List.of("exp", "iat", "iss", "sub", "upn", "groups").contains(claimName)) {
                    Object value = existingClaims.getClaimValue(claimName);
                    if (value != null) {
                        claimsBuilder.claim(claimName, value);
                    }
                }
            }

            List<String> groups = existingClaims.getStringListClaimValue("groups");
            if (groups != null && !groups.isEmpty()) {
                claimsBuilder.groups(groups);
            }

            return claimsBuilder.sign();
        } catch (MalformedClaimException e) {
            throw new SecurityException("Failed to refresh token", e);
        }
    }
}
