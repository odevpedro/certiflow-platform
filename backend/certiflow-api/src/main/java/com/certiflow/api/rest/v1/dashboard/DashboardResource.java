package com.certiflow.api.rest.v1.dashboard;

import com.certiflow.application.service.DashboardService;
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

import java.util.Map;

@Path("/api/v1/dashboard")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Dashboard", description = "Dashboard and analytics endpoints")
public class DashboardResource {

    private final DashboardService dashboardService;

    @Inject
    public DashboardResource(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GET
    @Path("/summary")
    @Operation(summary = "Get dashboard summary", description = "Returns a summary of key metrics")
    @APIResponse(responseCode = "200", description = "Summary retrieved")
    public Response getSummary() {
        String tenantId = TenantContext.getTenantId();
        Map<String, Object> summary = dashboardService.getSummary(tenantId);
        return Response.ok(summary).build();
    }

    @GET
    @Path("/compliance")
    @Operation(summary = "Get compliance overview", description = "Returns compliance statistics across all suppliers")
    @APIResponse(responseCode = "200", description = "Compliance data retrieved")
    public Response getCompliance() {
        String tenantId = TenantContext.getTenantId();
        Map<String, Object> compliance = dashboardService.getComplianceOverview(tenantId);
        return Response.ok(compliance).build();
    }

    @GET
    @Path("/expirations")
    @Operation(summary = "Get expiring documents", description = "Returns documents expiring within the next 30 days")
    @APIResponse(responseCode = "200", description = "Expirations data retrieved")
    public Response getExpirations() {
        String tenantId = TenantContext.getTenantId();
        var expirations = dashboardService.getExpirations(tenantId);
        return Response.ok(Map.of("expiringDocuments", expirations)).build();
    }

    @GET
    @Path("/review-performance")
    @Operation(summary = "Get review performance", description = "Returns review task performance metrics")
    @APIResponse(responseCode = "200", description = "Performance data retrieved")
    public Response getReviewPerformance() {
        String tenantId = TenantContext.getTenantId();
        Map<String, Object> performance = dashboardService.getReviewPerformance(tenantId);
        return Response.ok(performance).build();
    }
}
