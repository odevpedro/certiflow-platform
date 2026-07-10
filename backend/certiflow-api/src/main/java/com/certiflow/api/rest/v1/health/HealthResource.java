package com.certiflow.api.rest.v1.health;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.time.Instant;
import java.util.Map;

@Path("/api/v1/health")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Health", description = "Health check endpoint")
public class HealthResource {

    @GET
    @Operation(summary = "Health check", description = "Returns the health status of the application")
    @APIResponse(responseCode = "200", description = "Application is healthy")
    public Response health() {
        Map<String, Object> status = Map.of(
            "status", "UP",
            "application", "certiflow-api",
            "timestamp", Instant.now().toString()
        );
        return Response.ok(status).build();
    }
}
