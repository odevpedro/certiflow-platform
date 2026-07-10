package com.certiflow.api.rest.v1.user;

import com.certiflow.application.service.UserService;
import com.certiflow.domain.entity.User;
import com.certiflow.domain.enumeration.RoleType;
import com.certiflow.domain.enumeration.UserStatus;
import com.certiflow.shared.tenant.TenantContext;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("/api/v1/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Users", description = "User management endpoints")
public class UserResource {

    private final UserService userService;

    @Inject
    public UserResource(UserService userService) {
        this.userService = userService;
    }

    @GET
    @Operation(summary = "List users", description = "List all users in the current tenant")
    @APIResponse(responseCode = "200", description = "Users listed")
    public Response listUsers() {
        String tenantId = TenantContext.getTenantId();
        List<User> users = userService.listUsers(tenantId);
        return Response.ok(users.stream().map(this::userToMap).toList()).build();
    }

    @POST
    @Path("/invitations")
    @Operation(summary = "Invite user", description = "Invite a new user to the tenant")
    @APIResponse(responseCode = "201", description = "User invited")
    public Response inviteUser(@Valid InviteUserRequest request) {
        String tenantId = TenantContext.getTenantId();
        User user = userService.inviteUser(new UserService.InviteUserCommand(
            tenantId, request.email(), request.displayName(),
            TenantContext.getUserId(), request.roles()
        ));
        return Response.status(Response.Status.CREATED).entity(userToMap(user)).build();
    }

    @PATCH
    @Path("/{userId}/roles")
    @Operation(summary = "Update user roles", description = "Update roles for a specific user")
    @APIResponse(responseCode = "200", description = "Roles updated")
    public Response updateRoles(@PathParam("userId") String userId, @Valid UpdateRolesRequest request) {
        User user = userService.updateRoles(userId, request.roles(), TenantContext.getUserId());
        return Response.ok(userToMap(user)).build();
    }

    @PATCH
    @Path("/{userId}/status")
    @Operation(summary = "Update user status", description = "Change user status (ACTIVE, INACTIVE, BLOCKED)")
    @APIResponse(responseCode = "200", description = "Status updated")
    public Response updateStatus(@PathParam("userId") String userId, @Valid UpdateStatusRequest request) {
        User user = userService.changeStatus(userId, request.status(), TenantContext.getUserId());
        return Response.ok(userToMap(user)).build();
    }

    private Map<String, Object> userToMap(User user) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", user.getId());
        map.put("email", user.getEmail());
        map.put("displayName", user.getDisplayName());
        map.put("status", user.getStatus().name());
        map.put("roles", user.getRoles().stream().map(Enum::name).toList());
        map.put("supplierId", user.getSupplierId());
        map.put("createdAt", user.getCreatedAt() != null ? user.getCreatedAt().toString() : null);
        return map;
    }

    public record InviteUserRequest(
        @NotBlank @Email String email,
        @NotBlank String displayName,
        List<RoleType> roles
    ) {}

    public record UpdateRolesRequest(@Valid List<RoleType> roles) {}

    public record UpdateStatusRequest(@NotBlank UserStatus status) {}
}
