package com.certiflow.api.error;

import com.certiflow.shared.exception.BusinessException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Provider
public class GlobalExceptionHandler implements ExceptionMapper<Throwable> {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Context
    HttpHeaders headers;

    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof BusinessException be) {
            LOG.debug("Business exception: {} - {}", be.getCode(), be.getMessage());
            return buildResponse(be.getStatus(), be.getCode(), be.getMessage(), be.getDetails());
        }

        if (exception instanceof jakarta.ws.rs.WebApplicationException wae) {
            Response response = wae.getResponse();
            int status = response.getStatus();
            String message = wae.getMessage() != null ? wae.getMessage() : getReasonForStatus(status);
            return buildResponse(status, "HTTP_" + status, message, null);
        }

        if (exception instanceof jakarta.validation.ValidationException ve) {
            return buildResponse(400, "VALIDATION_ERROR", ve.getMessage(), null);
        }

        if (exception instanceof IllegalArgumentException iae) {
            return buildResponse(400, "BAD_REQUEST", iae.getMessage(), null);
        }

        if (exception instanceof SecurityException se) {
            return buildResponse(401, "UNAUTHORIZED", se.getMessage(), null);
        }

        LOG.error("Unhandled exception", exception);
        return buildResponse(500, "INTERNAL_ERROR", "An unexpected error occurred", null);
    }

    private Response buildResponse(int status, String code, String message, java.util.Map<String, Object> details) {
        ErrorResponse errorResponse = new ErrorResponse(code, message, status, details);
        return Response.status(status)
            .type(MediaType.APPLICATION_JSON)
            .entity(errorResponse)
            .build();
    }

    private String getReasonForStatus(int status) {
        Response.StatusType statusType = Response.Status.fromStatusCode(status);
        return statusType != null ? statusType.getReasonPhrase() : "Unknown";
    }
}
