package com.certiflow.api.rest.v1.audit;

import com.certiflow.application.service.AuditService;
import com.certiflow.domain.entity.AuditEvent;
import com.certiflow.shared.tenant.TenantContext;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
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

@Path("/api/v1/audit-events")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Audit", description = "Audit event endpoints")
public class AuditResource {

    private final AuditService auditService;

    @Inject
    public AuditResource(AuditService auditService) {
        this.auditService = auditService;
    }

    @GET
    @Operation(summary = "List audit events", description = "List all audit events for the current tenant")
    @APIResponse(responseCode = "200", description = "Events listed")
    public Response listEvents() {
        String tenantId = TenantContext.getTenantId();
        List<AuditEvent> events = auditService.listEvents(tenantId);
        return Response.ok(events.stream().map(this::eventToMap).toList()).build();
    }

    @GET
    @Path("/{eventId}")
    @Operation(summary = "Get audit event", description = "Get a specific audit event by ID")
    @APIResponse(responseCode = "200", description = "Event retrieved")
    @APIResponse(responseCode = "404", description = "Event not found")
    public Response getEvent(@PathParam("eventId") String eventId) {
        AuditEvent event = auditService.getEvent(eventId);
        return Response.ok(eventToMap(event)).build();
    }

    private Map<String, Object> eventToMap(AuditEvent event) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", event.getId());
        map.put("tenantId", event.getTenantId());
        map.put("eventType", event.getEventType());
        map.put("action", event.getAction());
        map.put("actorId", event.getActorId());
        map.put("actorEmail", event.getActorEmail());
        map.put("targetId", event.getTargetId());
        map.put("targetType", event.getTargetType());
        map.put("details", event.getDetails());
        map.put("ipAddress", event.getIpAddress());
        map.put("occurredAt", event.getOccurredAt() != null ? event.getOccurredAt().toString() : null);
        return map;
    }
}
