package com.certiflow.api.rest.v1.document;

import com.certiflow.application.service.DocumentService;
import com.certiflow.domain.entity.Document;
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

import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("/api/v1")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Documents", description = "Document management endpoints")
public class DocumentResource {

    private final DocumentService documentService;

    @Inject
    public DocumentResource(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GET
    @Path("/suppliers/{supplierId}/documents")
    @Operation(summary = "List documents", description = "List all documents for a supplier")
    @APIResponse(responseCode = "200", description = "Documents listed")
    public Response listDocuments(@PathParam("supplierId") String supplierId) {
        List<Document> documents = documentService.listDocuments(supplierId);
        return Response.ok(documents.stream().map(this::documentToMap).toList()).build();
    }

    @POST
    @Path("/suppliers/{supplierId}/documents/upload-url")
    @Operation(summary = "Request upload URL", description = "Request a presigned URL for document upload")
    @APIResponse(responseCode = "200", description = "Upload URL generated")
    public Response requestUploadUrl(@PathParam("supplierId") String supplierId, @Valid UploadUrlRequest request) {
        String tenantId = TenantContext.getTenantId();
        URL uploadUrl = documentService.requestUploadUrl(new DocumentService.RequestUploadCommand(
            tenantId, supplierId, request.requirementId(), request.categoryId(),
            request.filename(), request.contentType(), request.maxSize(), TenantContext.getUserId()
        ));

        Map<String, Object> response = new HashMap<>();
        response.put("uploadUrl", uploadUrl.toString());
        response.put("expiresInMinutes", 60);
        return Response.ok(response).build();
    }

    @POST
    @Path("/suppliers/{supplierId}/documents/{documentId}/complete")
    @Operation(summary = "Confirm upload", description = "Confirm that a document has been uploaded")
    @APIResponse(responseCode = "200", description = "Upload confirmed")
    public Response confirmUpload(@PathParam("supplierId") String supplierId,
                                   @PathParam("documentId") String documentId) {
        String tenantId = TenantContext.getTenantId();
        Document document = documentService.confirmUpload(documentId, tenantId);
        return Response.ok(documentToMap(document)).build();
    }

    @GET
    @Path("/documents/{documentId}")
    @Operation(summary = "Get document", description = "Get document details by ID")
    @APIResponse(responseCode = "200", description = "Document retrieved")
    public Response getDocument(@PathParam("documentId") String documentId) {
        Document document = documentService.getDocument(documentId);
        return Response.ok(documentToMap(document)).build();
    }

    @GET
    @Path("/documents/{documentId}/download-url")
    @Operation(summary = "Get download URL", description = "Get a presigned download URL for a document")
    @APIResponse(responseCode = "200", description = "Download URL generated")
    public Response getDownloadUrl(@PathParam("documentId") String documentId) {
        URL downloadUrl = documentService.getDownloadUrl(documentId, 60);
        Map<String, Object> response = new HashMap<>();
        response.put("downloadUrl", downloadUrl.toString());
        response.put("expiresInMinutes", 60);
        return Response.ok(response).build();
    }

    @GET
    @Path("/documents/{documentId}/versions")
    @Operation(summary = "List versions", description = "List all versions of a document")
    @APIResponse(responseCode = "200", description = "Versions listed")
    public Response listVersions(@PathParam("documentId") String documentId) {
        List<Document> versions = documentService.listVersions(documentId);
        return Response.ok(versions.stream().map(this::documentToMap).toList()).build();
    }

    @POST
    @Path("/documents/{documentId}/replace")
    @Operation(summary = "Replace document", description = "Replace a document with a new version")
    @APIResponse(responseCode = "200", description = "Document replaced")
    public Response replaceDocument(@PathParam("documentId") String documentId, @Valid ReplaceDocumentRequest request) {
        Document newVersion = documentService.replaceDocument(documentId,
            new DocumentService.ReplaceDocumentCommand(request.filename(), TenantContext.getUserId()));
        return Response.ok(documentToMap(newVersion)).build();
    }

    private Map<String, Object> documentToMap(Document doc) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", doc.getId());
        map.put("supplierId", doc.getSupplierId());
        map.put("requirementId", doc.getRequirementId());
        map.put("categoryId", doc.getCategoryId());
        map.put("filename", doc.getFilename());
        map.put("fileSize", doc.getFileSize());
        map.put("contentType", doc.getContentType());
        map.put("currentVersion", doc.getCurrentVersion());
        map.put("status", doc.getStatus().name());
        map.put("expiresAt", doc.getExpiresAt() != null ? doc.getExpiresAt().toString() : null);
        map.put("uploadedAt", doc.getUploadedAt() != null ? doc.getUploadedAt().toString() : null);
        map.put("uploadedBy", doc.getUploadedBy());
        map.put("createdAt", doc.getCreatedAt() != null ? doc.getCreatedAt().toString() : null);
        return map;
    }

    public record UploadUrlRequest(
        @NotBlank String requirementId, String categoryId,
        @NotBlank String filename, @NotBlank String contentType,
        long maxSize
    ) {}

    public record ReplaceDocumentRequest(@NotBlank String filename) {}
}
