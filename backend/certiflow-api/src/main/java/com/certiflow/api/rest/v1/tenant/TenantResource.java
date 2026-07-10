package com.certiflow.api.rest.v1.tenant;

import com.certiflow.application.service.TenantService;
import com.certiflow.domain.entity.Subscription;
import com.certiflow.domain.entity.Tenant;
import com.certiflow.domain.entity.UsageCounter;
import com.certiflow.shared.tenant.TenantContext;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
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

@Path("/api/v1/tenant")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Tenant", description = "Tenant management endpoints")
public class TenantResource {

    private final TenantService tenantService;

    @Inject
    public TenantResource(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @POST
    @Operation(summary = "Create tenant", description = "Register a new tenant")
    @APIResponse(responseCode = "201", description = "Tenant created")
    public Response createTenant(@Valid CreateTenantRequest request) {
        Tenant tenant = tenantService.createTenant(new TenantService.CreateTenantCommand(
            request.name(), request.legalName(), request.documentNumber(),
            request.email(), request.phone(), TenantContext.getUserId()
        ));
        return Response.status(Response.Status.CREATED).entity(tenantToMap(tenant)).build();
    }

    @GET
    @Operation(summary = "Get current tenant", description = "Returns the authenticated tenant's settings")
    @APIResponse(responseCode = "200", description = "Tenant retrieved")
    public Response getTenant() {
        String tenantId = TenantContext.getTenantId();
        Tenant tenant = tenantService.getTenant(tenantId);
        return Response.ok(tenantToMap(tenant)).build();
    }

    @PATCH
    @Operation(summary = "Update tenant", description = "Update tenant information")
    @APIResponse(responseCode = "200", description = "Tenant updated")
    public Response updateTenant(@Valid UpdateTenantRequest request) {
        String tenantId = TenantContext.getTenantId();
        Tenant tenant = tenantService.updateTenant(tenantId, new TenantService.UpdateTenantCommand(
            request.name(), request.legalName(), request.email(),
            request.phone(), TenantContext.getUserId()
        ));
        return Response.ok(tenantToMap(tenant)).build();
    }

    @GET
    @Path("/usage")
    @Operation(summary = "Get tenant usage", description = "Returns usage metrics for the current tenant")
    @APIResponse(responseCode = "200", description = "Usage data retrieved")
    public Response getUsage() {
        String tenantId = TenantContext.getTenantId();
        List<UsageCounter> usage = tenantService.getUsage(tenantId);
        return Response.ok(Map.of("metrics", usage.stream().map(this::usageToMap).toList())).build();
    }

    @GET
    @Path("/subscription")
    @Operation(summary = "Get subscription", description = "Returns the current subscription plan")
    @APIResponse(responseCode = "200", description = "Subscription retrieved")
    public Response getSubscription() {
        String tenantId = TenantContext.getTenantId();
        Subscription subscription = tenantService.getSubscription(tenantId);
        return Response.ok(subscriptionToMap(subscription)).build();
    }

    @PATCH
    @Path("/subscription")
    @Operation(summary = "Change plan", description = "Change the subscription plan")
    @APIResponse(responseCode = "200", description = "Plan changed")
    public Response changePlan(@Valid ChangePlanRequest request) {
        String tenantId = TenantContext.getTenantId();
        Subscription subscription = tenantService.changePlan(tenantId, request.planCode());
        return Response.ok(subscriptionToMap(subscription)).build();
    }

    private Map<String, Object> tenantToMap(Tenant tenant) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", tenant.getId());
        map.put("name", tenant.getName());
        map.put("legalName", tenant.getLegalName());
        map.put("documentNumber", tenant.getDocumentNumber());
        map.put("email", tenant.getEmail());
        map.put("phone", tenant.getPhone());
        map.put("status", tenant.getStatus().name());
        map.put("createdAt", tenant.getCreatedAt() != null ? tenant.getCreatedAt().toString() : null);
        return map;
    }

    private Map<String, Object> subscriptionToMap(Subscription subscription) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", subscription.getId());
        map.put("planCode", subscription.getPlanCode().name());
        map.put("status", subscription.getStatus().name());
        map.put("maxSuppliers", subscription.getMaxSuppliers());
        map.put("maxDocuments", subscription.getMaxDocuments());
        map.put("maxUsers", subscription.getMaxUsers());
        map.put("storageLimitBytes", subscription.getStorageLimitBytes());
        map.put("startDate", subscription.getStartDate() != null ? subscription.getStartDate().toString() : null);
        map.put("endDate", subscription.getEndDate() != null ? subscription.getEndDate().toString() : null);
        return map;
    }

    private Map<String, Object> usageToMap(UsageCounter usage) {
        Map<String, Object> map = new HashMap<>();
        map.put("metricType", usage.getMetricType().name());
        map.put("currentValue", usage.getCurrentValue());
        map.put("limitValue", usage.getLimitValue());
        map.put("period", usage.getPeriod());
        map.put("periodKey", usage.getPeriodKey());
        map.put("remaining", usage.getRemaining());
        return map;
    }

    public record CreateTenantRequest(
        @NotBlank String name,
        String legalName,
        String documentNumber,
        @NotBlank String email,
        String phone
    ) {}

    public record UpdateTenantRequest(
        String name,
        String legalName,
        String email,
        String phone
    ) {}

    public record ChangePlanRequest(@NotBlank String planCode) {}
}
