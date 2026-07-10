package com.certiflow.api.security;

import com.certiflow.shared.tenant.TenantContext;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

@Provider
@Priority(Priorities.AUTHORIZATION)
public class TenantContextFilter implements ContainerRequestFilter, ContainerResponseFilter {

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String tenantId = (String) requestContext.getProperty("tenantId");
        if (tenantId != null) {
            TenantContext.setTenantId(tenantId);
        }
        String userId = (String) requestContext.getProperty("userId");
        if (userId != null) {
            TenantContext.setUserId(userId);
        }
        String email = (String) requestContext.getProperty("email");
        if (email != null) {
            TenantContext.setUserEmail(email);
        }
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        TenantContext.clear();
    }
}
