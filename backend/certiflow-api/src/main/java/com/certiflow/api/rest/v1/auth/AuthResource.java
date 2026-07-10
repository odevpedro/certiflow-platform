package com.certiflow.api.rest.v1.auth;

import com.certiflow.application.service.UserService;
import com.certiflow.domain.entity.User;
import com.certiflow.infrastructure.security.JwtTokenProvider;
import com.certiflow.shared.exception.ForbiddenException;
import com.certiflow.shared.exception.NotFoundException;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.Map;

@Path("/api/v1/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Authentication", description = "Authentication endpoints")
public class AuthResource {

    private final UserService userService;
    private final JwtTokenProvider jwtTokenProvider;

    @Inject
    public AuthResource(UserService userService, JwtTokenProvider jwtTokenProvider) {
        this.userService = userService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @POST
    @Path("/login")
    @Operation(summary = "Authenticate user", description = "Authenticate with email and password, returns JWT token")
    @APIResponse(responseCode = "200", description = "Authentication successful")
    @APIResponse(responseCode = "401", description = "Invalid credentials")
    public Response login(@Valid AuthRequest request) {
        try {
            User user = userService.findByEmail(request.email());

            if (!userService.verifyPassword(request.password(), user.getPasswordHash())) {
                throw new ForbiddenException("Invalid credentials");
            }

            com.certiflow.domain.entity.Tenant tenant = null;
            String token = jwtTokenProvider.generateToken(user, tenant);

            AuthResponse.UserInfo userInfo = new AuthResponse.UserInfo(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getTenantId(),
                user.getSupplierId(),
                user.getRoles().stream().map(Enum::name).toList()
            );

            AuthResponse response = new AuthResponse(token, 3600, userInfo);
            return Response.ok(response).build();
        } catch (NotFoundException e) {
            throw new ForbiddenException("Invalid credentials");
        }
    }

    @POST
    @Path("/refresh")
    @Operation(summary = "Refresh JWT token", description = "Refresh an existing valid JWT token")
    @APIResponse(responseCode = "200", description = "Token refreshed successfully")
    @APIResponse(responseCode = "401", description = "Invalid token")
    public Response refresh(@Valid RefreshRequest request) {
        try {
            String newToken = jwtTokenProvider.refreshToken(request.token());
            var claims = jwtTokenProvider.extractClaims(newToken);

            AuthResponse response = new AuthResponse(
                newToken,
                3600,
                new AuthResponse.UserInfo(
                    claims.getSubject(),
                    claims.getStringClaimValue("email"),
                    claims.getStringClaimValue("name"),
                    claims.getStringClaimValue("tenant_id"),
                    claims.getStringClaimValue("supplier_id"),
                    jwtTokenProvider.getRolesFromToken(newToken).stream().toList()
                )
            );
            return Response.ok(response).build();
        } catch (Exception e) {
            throw new ForbiddenException("Invalid or expired refresh token");
        }
    }

    public record RefreshRequest(String token) {}
}
