package com.certiflow.api.rest.v1.me;

import com.certiflow.application.service.UserService;
import com.certiflow.domain.entity.User;
import com.certiflow.shared.tenant.TenantContext;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("/api/v1/me")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Current User", description = "Current user endpoints")
public class MeResource {

    private final UserService userService;

    @Inject
    public MeResource(UserService userService) {
        this.userService = userService;
    }

    @GET
    @Operation(summary = "Get current user info", description = "Returns the authenticated user's profile")
    @APIResponse(responseCode = "200", description = "User info retrieved")
    public Response getCurrentUser() {
        String userId = TenantContext.getUserId();
        User user = userService.findById(userId);

        Map<String, Object> response = new HashMap<>();
        response.put("id", user.getId());
        response.put("email", user.getEmail());
        response.put("displayName", user.getDisplayName());
        response.put("tenantId", user.getTenantId());
        response.put("supplierId", user.getSupplierId());
        response.put("status", user.getStatus().name());
        response.put("roles", user.getRoles().stream().map(Enum::name).toList());
        response.put("createdAt", user.getCreatedAt() != null ? user.getCreatedAt().toString() : null);

        return Response.ok(response).build();
    }

    @GET
    @Path("/permissions")
    @Operation(summary = "Get current user permissions", description = "Returns the authenticated user's roles and permissions")
    @APIResponse(responseCode = "200", description = "Permissions retrieved")
    public Response getPermissions() {
        String userId = TenantContext.getUserId();
        User user = userService.findById(userId);

        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.getId());
        response.put("roles", user.getRoles().stream().map(Enum::name).toList());
        response.put("permissions", resolvePermissions(user.getRoles()));

        return Response.ok(response).build();
    }

    private List<String> resolvePermissions(List<com.certiflow.domain.enumeration.RoleType> roles) {
        return roles.stream()
            .flatMap(role -> switch (role) {
                case TENANT_ADMIN -> List.of(
                    "tenant:read", "tenant:write", "users:manage", "users:invite",
                    "suppliers:manage", "documents:manage", "reviews:manage",
                    "audit:read", "dashboard:read", "settings:manage"
                ).stream();
                case COMPLIANCE_ANALYST -> List.of(
                    "suppliers:read", "documents:read", "documents:review",
                    "reviews:manage", "compliance:read", "dashboard:read"
                ).stream();
                case APPROVER -> List.of(
                    "documents:read", "documents:approve", "documents:reject",
                    "reviews:read", "dashboard:read"
                ).stream();
                case AUDITOR -> List.of(
                    "audit:read", "documents:read", "suppliers:read",
                    "compliance:read", "dashboard:read"
                ).stream();
                case SUPPLIER_ADMIN -> List.of(
                    "documents:upload", "documents:read", "supplier:read",
                    "supplier:write", "compliance:read"
                ).stream();
                case SUPPLIER_MEMBER -> List.of(
                    "documents:upload", "documents:read", "supplier:read",
                    "compliance:read"
                ).stream();
                case PLATFORM_SUPPORT -> List.of(
                    "tenant:read", "users:read", "suppliers:read",
                    "documents:read", "audit:read", "dashboard:read"
                ).stream();
            })
            .distinct()
            .sorted()
            .toList();
    }
}
