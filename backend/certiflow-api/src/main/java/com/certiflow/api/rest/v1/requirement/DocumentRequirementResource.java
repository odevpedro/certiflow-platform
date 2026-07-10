package com.certiflow.api.rest.v1.requirement;

import com.certiflow.domain.entity.DocumentRequirement;
import com.certiflow.domain.repository.DocumentRequirementRepository;
import com.certiflow.shared.exception.NotFoundException;
import com.certiflow.shared.tenant.TenantContext;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("/api/v1")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Document Requirements", description = "Document requirement management endpoints")
public class DocumentRequirementResource {

    private final DocumentRequirementRepository requirementRepository;

    @Inject
    public DocumentRequirementResource(DocumentRequirementRepository requirementRepository) {
        this.requirementRepository = requirementRepository;
    }

    @GET
    @Path("/supplier-categories/{categoryId}/requirements")
    @Operation(summary = "List requirements", description = "List all document requirements for a category")
    @APIResponse(responseCode = "200", description = "Requirements listed")
    public Response listRequirements(@PathParam("categoryId") String categoryId) {
        List<DocumentRequirement> requirements = requirementRepository.findByCategoryId(categoryId);
        return Response.ok(requirements.stream().map(this::requirementToMap).toList()).build();
    }

    @POST
    @Path("/supplier-categories/{categoryId}/requirements")
    @Operation(summary = "Create requirement", description = "Create a new document requirement for a category")
    @APIResponse(responseCode = "201", description = "Requirement created")
    public Response createRequirement(@PathParam("categoryId") String categoryId, @Valid CreateRequirementRequest request) {
        String tenantId = TenantContext.getTenantId();
        DocumentRequirement requirement = new DocumentRequirement(
            tenantId, categoryId, request.name(), request.description(),
            request.isRequired(), request.validityDays(), request.requiresValidation(),
            TenantContext.getUserId()
        );
        if (request.allowedContentTypes() != null && !request.allowedContentTypes().isEmpty()) {
            requirement.setAllowedContentTypes(request.allowedContentTypes());
        }
        if (request.maxFileSizeMB() > 0) {
            requirement.setMaxFileSizeMB(request.maxFileSizeMB());
        }
        requirement.setCreatedAt(Instant.now());
        requirement.setUpdatedAt(Instant.now());
        requirementRepository.save(requirement);
        return Response.status(Response.Status.CREATED).entity(requirementToMap(requirement)).build();
    }

    @PUT
    @Path("/document-requirements/{requirementId}")
    @Operation(summary = "Update requirement", description = "Update a document requirement")
    @APIResponse(responseCode = "200", description = "Requirement updated")
    public Response updateRequirement(@PathParam("requirementId") String requirementId, @Valid UpdateRequirementRequest request) {
        DocumentRequirement requirement = requirementRepository.findById(requirementId)
            .orElseThrow(() -> new NotFoundException("DocumentRequirement", requirementId));
        if (request.name() != null) requirement.setName(request.name());
        if (request.description() != null) requirement.setDescription(request.description());
        if (request.isRequired() != null) requirement.setRequired(request.isRequired());
        if (request.allowedContentTypes() != null) requirement.setAllowedContentTypes(request.allowedContentTypes());
        if (request.maxFileSizeMB() != null) requirement.setMaxFileSizeMB(request.maxFileSizeMB());
        if (request.validityDays() != null) requirement.setValidityDays(request.validityDays());
        if (request.requiresValidation() != null) requirement.setRequiresValidation(request.requiresValidation());
        requirement.setUpdatedAt(Instant.now());
        requirement.setUpdatedBy(TenantContext.getUserId());
        requirementRepository.save(requirement);
        return Response.ok(requirementToMap(requirement)).build();
    }

    @DELETE
    @Path("/document-requirements/{requirementId}")
    @Operation(summary = "Delete requirement", description = "Delete a document requirement")
    @APIResponse(responseCode = "204", description = "Requirement deleted")
    public Response deleteRequirement(@PathParam("requirementId") String requirementId) {
        DocumentRequirement requirement = requirementRepository.findById(requirementId)
            .orElseThrow(() -> new NotFoundException("DocumentRequirement", requirementId));
        requirementRepository.deleteById(requirementId);
        return Response.noContent().build();
    }

    private Map<String, Object> requirementToMap(DocumentRequirement req) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", req.getId());
        map.put("categoryId", req.getCategoryId());
        map.put("name", req.getName());
        map.put("description", req.getDescription());
        map.put("isRequired", req.isRequired());
        map.put("allowedContentTypes", req.getAllowedContentTypes());
        map.put("maxFileSizeMB", req.getMaxFileSizeMB());
        map.put("validityDays", req.getValidityDays());
        map.put("requiresValidation", req.isRequiresValidation());
        map.put("createdAt", req.getCreatedAt() != null ? req.getCreatedAt().toString() : null);
        return map;
    }

    public record CreateRequirementRequest(
        @NotBlank String name, String description, boolean isRequired,
        List<String> allowedContentTypes, int maxFileSizeMB,
        Integer validityDays, boolean requiresValidation
    ) {}

    public record UpdateRequirementRequest(
        String name, String description, Boolean isRequired,
        List<String> allowedContentTypes, Integer maxFileSizeMB,
        Integer validityDays, Boolean requiresValidation
    ) {}
}
