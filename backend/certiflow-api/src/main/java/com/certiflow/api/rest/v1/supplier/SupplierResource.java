package com.certiflow.api.rest.v1.supplier;

import com.certiflow.application.service.ComplianceService;
import com.certiflow.application.service.SupplierService;
import com.certiflow.domain.entity.ComplianceSnapshot;
import com.certiflow.domain.entity.Supplier;
import com.certiflow.shared.tenant.TenantContext;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PATCH;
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
import java.util.Optional;

@Path("/api/v1/suppliers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Suppliers", description = "Supplier management endpoints")
public class SupplierResource {

    private final SupplierService supplierService;
    private final ComplianceService complianceService;

    @Inject
    public SupplierResource(SupplierService supplierService, ComplianceService complianceService) {
        this.supplierService = supplierService;
        this.complianceService = complianceService;
    }

    @GET
    @Operation(summary = "List suppliers", description = "List all suppliers in the current tenant")
    @APIResponse(responseCode = "200", description = "Suppliers listed")
    public Response listSuppliers() {
        String tenantId = TenantContext.getTenantId();
        List<Supplier> suppliers = supplierService.listSuppliers(tenantId);
        return Response.ok(suppliers.stream().map(this::supplierToMap).toList()).build();
    }

    @POST
    @Operation(summary = "Create supplier", description = "Register a new supplier")
    @APIResponse(responseCode = "201", description = "Supplier created")
    public Response createSupplier(@Valid CreateSupplierRequest request) {
        String tenantId = TenantContext.getTenantId();
        Supplier supplier = supplierService.createSupplier(new SupplierService.CreateSupplierCommand(
            tenantId, request.legalName(), request.tradingName(), request.documentNumber(),
            request.email(), request.phone(), request.website(), request.categoryId(),
            TenantContext.getUserId(), request.street(), request.number(), request.complement(),
            request.neighborhood(), request.city(), request.state(), request.zipCode(), request.country()
        ));
        return Response.status(Response.Status.CREATED).entity(supplierToMap(supplier)).build();
    }

    @GET
    @Path("/{supplierId}")
    @Operation(summary = "Get supplier", description = "Get supplier details by ID")
    @APIResponse(responseCode = "200", description = "Supplier retrieved")
    @APIResponse(responseCode = "404", description = "Supplier not found")
    public Response getSupplier(@PathParam("supplierId") String supplierId) {
        Supplier supplier = supplierService.findById(supplierId);
        return Response.ok(supplierToMap(supplier)).build();
    }

    @PATCH
    @Path("/{supplierId}")
    @Operation(summary = "Update supplier", description = "Update supplier information")
    @APIResponse(responseCode = "200", description = "Supplier updated")
    public Response updateSupplier(@PathParam("supplierId") String supplierId, @Valid UpdateSupplierRequest request) {
        Supplier supplier = supplierService.updateSupplier(supplierId, new SupplierService.UpdateSupplierCommand(
            request.legalName(), request.tradingName(), request.email(), request.phone(),
            request.website(), request.categoryId(), TenantContext.getUserId(),
            request.street(), request.number(), request.complement(), request.neighborhood(),
            request.city(), request.state(), request.zipCode(), request.country(),
            request.contacts() != null ? request.contacts().stream()
                .map(c -> new SupplierService.ContactCommand(c.name(), c.email(), c.phone(), c.position(), c.isPrimary()))
                .toList() : null
        ));
        return Response.ok(supplierToMap(supplier)).build();
    }

    @POST
    @Path("/{supplierId}/invite")
    @Operation(summary = "Invite supplier", description = "Send invitation to a supplier to start onboarding")
    @APIResponse(responseCode = "200", description = "Supplier invited")
    public Response inviteSupplier(@PathParam("supplierId") String supplierId) {
        Supplier supplier = supplierService.inviteSupplier(supplierId);
        return Response.ok(supplierToMap(supplier)).build();
    }

    @POST
    @Path("/{supplierId}/block")
    @Operation(summary = "Block supplier", description = "Block a supplier")
    @APIResponse(responseCode = "200", description = "Supplier blocked")
    public Response blockSupplier(@PathParam("supplierId") String supplierId, BlockRequest request) {
        Supplier supplier = supplierService.blockSupplier(supplierId, request.reason());
        return Response.ok(supplierToMap(supplier)).build();
    }

    @POST
    @Path("/{supplierId}/unblock")
    @Operation(summary = "Unblock supplier", description = "Unblock a previously blocked supplier")
    @APIResponse(responseCode = "200", description = "Supplier unblocked")
    public Response unblockSupplier(@PathParam("supplierId") String supplierId) {
        Supplier supplier = supplierService.unblockSupplier(supplierId);
        return Response.ok(supplierToMap(supplier)).build();
    }

    @GET
    @Path("/{supplierId}/compliance")
    @Operation(summary = "Get supplier compliance", description = "Get current compliance status and history for a supplier")
    @APIResponse(responseCode = "200", description = "Compliance data retrieved")
    public Response getCompliance(@PathParam("supplierId") String supplierId) {
        Optional<ComplianceSnapshot> snapshot = supplierService.getCompliance(supplierId);
        if (snapshot.isEmpty()) {
            snapshot = Optional.of(complianceService.recalculateCompliance(supplierId));
        }
        return Response.ok(complianceToMap(snapshot.get())).build();
    }

    @POST
    @Path("/{supplierId}/recalculate-compliance")
    @Operation(summary = "Recalculate compliance", description = "Force recalculation of compliance for a supplier")
    @APIResponse(responseCode = "200", description = "Compliance recalculated")
    public Response recalculateCompliance(@PathParam("supplierId") String supplierId) {
        ComplianceSnapshot snapshot = complianceService.recalculateCompliance(supplierId);
        return Response.ok(complianceToMap(snapshot)).build();
    }

    private Map<String, Object> supplierToMap(Supplier supplier) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", supplier.getId());
        map.put("tenantId", supplier.getTenantId());
        map.put("legalName", supplier.getLegalName());
        map.put("tradingName", supplier.getTradingName());
        map.put("documentNumber", supplier.getDocumentNumber());
        map.put("email", supplier.getEmail());
        map.put("phone", supplier.getPhone());
        map.put("website", supplier.getWebsite());
        map.put("status", supplier.getStatus().name());
        map.put("categoryId", supplier.getCategoryId());
        map.put("complianceStatus", supplier.getComplianceStatus().name());
        map.put("blockedAt", supplier.getBlockedAt() != null ? supplier.getBlockedAt().toString() : null);
        map.put("blockedReason", supplier.getBlockedReason());
        map.put("city", supplier.getCity());
        map.put("state", supplier.getState());
        map.put("createdAt", supplier.getCreatedAt() != null ? supplier.getCreatedAt().toString() : null);
        return map;
    }

    private Map<String, Object> complianceToMap(ComplianceSnapshot snapshot) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", snapshot.getId());
        map.put("supplierId", snapshot.getSupplierId());
        map.put("status", snapshot.getStatus().name());
        map.put("score", snapshot.getScore());
        map.put("totalRequirements", snapshot.getTotalRequirements());
        map.put("fulfilledRequirements", snapshot.getFulfilledRequirements());
        map.put("pendingRequirements", snapshot.getPendingRequirements());
        map.put("expiredRequirements", snapshot.getExpiredRequirements());
        map.put("nonCompliantRequirements", snapshot.getNonCompliantRequirements());
        map.put("calculatedAt", snapshot.getCalculatedAt() != null ? snapshot.getCalculatedAt().toString() : null);
        return map;
    }

    public record CreateSupplierRequest(
        @NotBlank String legalName, String tradingName,
        @NotBlank String documentNumber, @NotBlank String email,
        String phone, String website, String categoryId,
        String street, String number, String complement, String neighborhood,
        String city, String state, String zipCode, String country
    ) {}

    public record UpdateSupplierRequest(
        String legalName, String tradingName, String email, String phone,
        String website, String categoryId,
        String street, String number, String complement, String neighborhood,
        String city, String state, String zipCode, String country,
        List<ContactRequest> contacts
    ) {}

    public record ContactRequest(String name, String email, String phone, String position, boolean isPrimary) {}

    public record BlockRequest(String reason) {}
}
