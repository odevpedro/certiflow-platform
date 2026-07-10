package com.certiflow.application.service;

import com.certiflow.application.port.EventPublisher;
import com.certiflow.domain.entity.Subscription;
import com.certiflow.domain.entity.Tenant;
import com.certiflow.domain.entity.UsageCounter;
import com.certiflow.domain.event.DomainEventEnvelope;
import com.certiflow.domain.repository.SubscriptionRepository;
import com.certiflow.domain.repository.TenantRepository;
import com.certiflow.domain.repository.UsageCounterRepository;
import com.certiflow.shared.exception.ConflictException;
import com.certiflow.shared.exception.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class TenantService {

    private final TenantRepository tenantRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final UsageCounterRepository usageCounterRepository;
    private final EventPublisher eventPublisher;

    @Inject
    public TenantService(TenantRepository tenantRepository, SubscriptionRepository subscriptionRepository,
                         UsageCounterRepository usageCounterRepository, EventPublisher eventPublisher) {
        this.tenantRepository = tenantRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.usageCounterRepository = usageCounterRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Tenant createTenant(CreateTenantCommand command) {
        if (tenantRepository.findByEmail(command.email()).isPresent()) {
            throw ConflictException.duplicateResource("Tenant", "email", command.email());
        }
        if (tenantRepository.findByDocumentNumber(command.documentNumber()).isPresent()) {
            throw ConflictException.duplicateResource("Tenant", "documentNumber", command.documentNumber());
        }

        Tenant tenant = new Tenant(
            command.name(),
            command.legalName(),
            command.documentNumber(),
            command.email(),
            command.phone(),
            command.createdBy()
        );
        tenant.setCreatedAt(Instant.now());
        tenant.setUpdatedAt(Instant.now());
        tenantRepository.save(tenant);

        Subscription subscription = new Subscription(tenant.getId(), Subscription.PlanCode.FREE);
        subscription.setStartDate(Instant.now());
        subscription.setCreatedAt(Instant.now());
        subscription.setCreatedBy(command.createdBy());
        subscriptionRepository.save(subscription);

        eventPublisher.publish(new DomainEventEnvelope(
            "TENANT_CREATED", "com.certiflow", "Tenant", tenant.getId(),
            tenant.getId(), command.createdBy(),
            "{\"tenantId\":\"" + tenant.getId() + "\",\"name\":\"" + tenant.getName() + "\"}"
        ));

        return tenant;
    }

    public Tenant getTenant(String tenantId) {
        return tenantRepository.findById(tenantId)
            .orElseThrow(() -> new NotFoundException("Tenant", tenantId));
    }

    @Transactional
    public Tenant updateTenant(String tenantId, UpdateTenantCommand command) {
        Tenant tenant = getTenant(tenantId);
        if (command.name() != null) tenant.setName(command.name());
        if (command.legalName() != null) tenant.setLegalName(command.legalName());
        if (command.email() != null) tenant.setEmail(command.email());
        if (command.phone() != null) tenant.setPhone(command.phone());
        tenant.setUpdatedAt(Instant.now());
        tenant.setUpdatedBy(command.updatedBy());
        tenantRepository.save(tenant);
        return tenant;
    }

    public List<UsageCounter> getUsage(String tenantId) {
        return usageCounterRepository.findByTenantId(tenantId);
    }

    public Subscription getSubscription(String tenantId) {
        return subscriptionRepository.findByTenantId(tenantId)
            .orElseThrow(() -> new NotFoundException("Subscription for tenant", tenantId));
    }

    @Transactional
    public Subscription changePlan(String tenantId, String planCode) {
        Subscription subscription = getSubscription(tenantId);
        Subscription.PlanCode newPlan = Subscription.PlanCode.valueOf(planCode);
        subscription.setPlanCode(newPlan);
        subscription.setUpdatedAt(Instant.now());
        subscriptionRepository.save(subscription);

        eventPublisher.publish(new DomainEventEnvelope(
            "PLAN_CHANGED", "com.certiflow", "Subscription", subscription.getId(),
            tenantId, "system",
            "{\"tenantId\":\"" + tenantId + "\",\"planCode\":\"" + planCode + "\"}"
        ));

        return subscription;
    }

    public record CreateTenantCommand(
        String name,
        String legalName,
        String documentNumber,
        String email,
        String phone,
        String createdBy
    ) {}

    public record UpdateTenantCommand(
        String name,
        String legalName,
        String email,
        String phone,
        String updatedBy
    ) {}
}
