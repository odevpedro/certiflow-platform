package com.certiflow.api.rest.v1.review;

import com.certiflow.application.service.ReviewService;
import com.certiflow.domain.entity.ReviewTask;
import com.certiflow.shared.tenant.TenantContext;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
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

@Path("/api/v1/review-tasks")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Review Tasks", description = "Document review task management endpoints")
public class ReviewResource {

    private final ReviewService reviewService;

    @Inject
    public ReviewResource(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GET
    @Operation(summary = "List review tasks", description = "List all review tasks for the current tenant")
    @APIResponse(responseCode = "200", description = "Tasks listed")
    public Response listTasks() {
        String tenantId = TenantContext.getTenantId();
        List<ReviewTask> tasks = reviewService.listTasks(tenantId);
        return Response.ok(tasks.stream().map(this::taskToMap).toList()).build();
    }

    @GET
    @Path("/{taskId}")
    @Operation(summary = "Get task", description = "Get a review task by ID")
    @APIResponse(responseCode = "200", description = "Task retrieved")
    @APIResponse(responseCode = "404", description = "Task not found")
    public Response getTask(@PathParam("taskId") String taskId) {
        ReviewTask task = reviewService.getTask(taskId);
        return Response.ok(taskToMap(task)).build();
    }

    @POST
    @Path("/{taskId}/assign")
    @Operation(summary = "Assign task", description = "Assign a review task to a user")
    @APIResponse(responseCode = "200", description = "Task assigned")
    public Response assignTask(@PathParam("taskId") String taskId, @Valid AssignTaskRequest request) {
        ReviewTask task = reviewService.assignTask(taskId, request.assigneeId(), TenantContext.getUserId());
        return Response.ok(taskToMap(task)).build();
    }

    @POST
    @Path("/{taskId}/approve")
    @Operation(summary = "Approve document", description = "Approve the document in the review task")
    @APIResponse(responseCode = "200", description = "Document approved")
    public Response approveTask(@PathParam("taskId") String taskId) {
        ReviewTask task = reviewService.approveDocument(taskId, TenantContext.getUserId());
        return Response.ok(taskToMap(task)).build();
    }

    @POST
    @Path("/{taskId}/reject")
    @Operation(summary = "Reject document", description = "Reject the document in the review task")
    @APIResponse(responseCode = "200", description = "Document rejected")
    public Response rejectTask(@PathParam("taskId") String taskId, @Valid RejectTaskRequest request) {
        ReviewTask task = reviewService.rejectDocument(taskId, request.reason(), TenantContext.getUserId());
        return Response.ok(taskToMap(task)).build();
    }

    private Map<String, Object> taskToMap(ReviewTask task) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", task.getId());
        map.put("documentId", task.getDocumentId());
        map.put("supplierId", task.getSupplierId());
        map.put("assignedTo", task.getAssignedTo());
        map.put("assignedBy", task.getAssignedBy());
        map.put("status", task.getStatus().name());
        if (task.getDecision() != null) {
            Map<String, Object> decisionMap = new HashMap<>();
            decisionMap.put("decision", task.getDecision().decision().name());
            decisionMap.put("reason", task.getDecision().reason());
            decisionMap.put("decidedBy", task.getDecision().decidedBy());
            decisionMap.put("decidedAt", task.getDecision().decidedAt().toString());
            map.put("decision", decisionMap);
        }
        map.put("notes", task.getNotes());
        map.put("assignedAt", task.getAssignedAt() != null ? task.getAssignedAt().toString() : null);
        map.put("completedAt", task.getCompletedAt() != null ? task.getCompletedAt().toString() : null);
        map.put("createdAt", task.getCreatedAt() != null ? task.getCreatedAt().toString() : null);
        return map;
    }

    public record AssignTaskRequest(@NotBlank String assigneeId) {}
    public record RejectTaskRequest(@NotBlank String reason) {}
}
