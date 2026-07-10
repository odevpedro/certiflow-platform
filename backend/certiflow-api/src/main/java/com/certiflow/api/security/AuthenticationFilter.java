package com.certiflow.api.security;

import com.certiflow.shared.tenant.TenantContext;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.jose4j.jwt.JwtClaims;
import org.jose4j.jwt.MalformedClaimException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class AuthenticationFilter implements ContainerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(AuthenticationFilter.class);
    private static final Set<String> PUBLIC_PATHS = Set.of(
        "/api/v1/auth/login",
        "/api/v1/auth/refresh",
        "/api/v1/health",
        "/openapi",
        "/swagger"
    );

    private final JwtTokenValidator jwtTokenValidator;

    @Inject
    public AuthenticationFilter(JwtTokenValidator jwtTokenValidator) {
        this.jwtTokenValidator = jwtTokenValidator;
    }

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();
        if (isPublicPath(path)) {
            return;
        }

        String authorizationHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            requestContext.abortWith(
                Response.status(Response.Status.UNAUTHORIZED)
                    .entity("{\"code\":\"UNAUTHORIZED\",\"message\":\"Missing or invalid Authorization header\"}")
                    .build()
            );
            return;
        }

        String token = authorizationHeader.substring("Bearer ".length()).trim();
        try {
            JwtClaims claims = jwtTokenValidator.validateToken(token);
            String tenantId = claims.getStringClaimValue("tenant_id");
            String userId = claims.getSubject();
            String email = claims.getStringClaimValue("email");

            TenantContext.setTenantId(tenantId);
            TenantContext.setUserId(userId);
            TenantContext.setUserEmail(email);

            requestContext.setProperty("userId", userId);
            requestContext.setProperty("tenantId", tenantId);
            requestContext.setProperty("email", email);

            try {
                requestContext.setProperty("roles", claims.getStringListClaimValue("groups"));
            } catch (MalformedClaimException e) {
                requestContext.setProperty("roles", java.util.Collections.emptyList());
            }
        } catch (SecurityException e) {
            LOG.warn("Invalid JWT token: {}", e.getMessage());
            requestContext.abortWith(
                Response.status(Response.Status.UNAUTHORIZED)
                    .entity("{\"code\":\"INVALID_TOKEN\",\"message\":\"" + e.getMessage() + "\"}")
                    .build()
            );
        }
    }

    private boolean isPublicPath(String path) {
        if (path == null) return false;
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        for (String publicPath : PUBLIC_PATHS) {
            if (normalizedPath.equals(publicPath) || normalizedPath.startsWith(publicPath + "/")) {
                return true;
            }
        }
        return false;
    }
}
