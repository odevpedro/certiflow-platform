package com.certiflow.api.rest.v1.category;

import com.certiflow.domain.entity.SupplierCategory;
import com.certiflow.domain.repository.SupplierCategoryRepository;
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

@Path("/api/v1/supplier-categories")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Supplier Categories", description = "Supplier category management endpoints")
public class SupplierCategoryResource {

    private final SupplierCategoryRepository categoryRepository;

    @Inject
    public SupplierCategoryResource(SupplierCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GET
    @Operation(summary = "List categories", description = "List all supplier categories")
    @APIResponse(responseCode = "200", description = "Categories listed")
    public Response listCategories() {
        String tenantId = TenantContext.getTenantId();
        List<SupplierCategory> categories = categoryRepository.findByTenantId(tenantId);
        return Response.ok(categories.stream().map(this::categoryToMap).toList()).build();
    }

    @POST
    @Operation(summary = "Create category", description = "Create a new supplier category")
    @APIResponse(responseCode = "201", description = "Category created")
    public Response createCategory(@Valid CreateCategoryRequest request) {
        String tenantId = TenantContext.getTenantId();
        SupplierCategory category = new SupplierCategory(tenantId, request.name(), request.description(), TenantContext.getUserId());
        category.setCreatedAt(Instant.now());
        category.setUpdatedAt(Instant.now());
        categoryRepository.save(category);
        return Response.status(Response.Status.CREATED).entity(categoryToMap(category)).build();
    }

    @GET
    @Path("/{categoryId}")
    @Operation(summary = "Get category", description = "Get a supplier category by ID")
    @APIResponse(responseCode = "200", description = "Category retrieved")
    @APIResponse(responseCode = "404", description = "Category not found")
    public Response getCategory(@PathParam("categoryId") String categoryId) {
        SupplierCategory category = categoryRepository.findById(categoryId)
            .orElseThrow(() -> new NotFoundException("SupplierCategory", categoryId));
        return Response.ok(categoryToMap(category)).build();
    }

    @PUT
    @Path("/{categoryId}")
    @Operation(summary = "Update category", description = "Update a supplier category")
    @APIResponse(responseCode = "200", description = "Category updated")
    public Response updateCategory(@PathParam("categoryId") String categoryId, @Valid UpdateCategoryRequest request) {
        SupplierCategory category = categoryRepository.findById(categoryId)
            .orElseThrow(() -> new NotFoundException("SupplierCategory", categoryId));
        if (request.name() != null) category.setName(request.name());
        if (request.description() != null) category.setDescription(request.description());
        if (request.isActive() != null) category.setActive(request.isActive());
        category.setUpdatedAt(Instant.now());
        category.setUpdatedBy(TenantContext.getUserId());
        categoryRepository.save(category);
        return Response.ok(categoryToMap(category)).build();
    }

    @DELETE
    @Path("/{categoryId}")
    @Operation(summary = "Delete category", description = "Delete a supplier category")
    @APIResponse(responseCode = "204", description = "Category deleted")
    public Response deleteCategory(@PathParam("categoryId") String categoryId) {
        SupplierCategory category = categoryRepository.findById(categoryId)
            .orElseThrow(() -> new NotFoundException("SupplierCategory", categoryId));
        category.setActive(false);
        category.setUpdatedAt(Instant.now());
        category.setUpdatedBy(TenantContext.getUserId());
        categoryRepository.save(category);
        return Response.noContent().build();
    }

    private Map<String, Object> categoryToMap(SupplierCategory category) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", category.getId());
        map.put("tenantId", category.getTenantId());
        map.put("name", category.getName());
        map.put("description", category.getDescription());
        map.put("isActive", category.isActive());
        map.put("createdAt", category.getCreatedAt() != null ? category.getCreatedAt().toString() : null);
        return map;
    }

    public record CreateCategoryRequest(@NotBlank String name, String description) {}
    public record UpdateCategoryRequest(String name, String description, Boolean isActive) {}
}
