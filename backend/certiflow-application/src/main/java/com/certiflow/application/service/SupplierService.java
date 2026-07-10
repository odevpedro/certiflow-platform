package com.certiflow.application.service;

import com.certiflow.application.port.EventPublisher;
import com.certiflow.domain.entity.ComplianceSnapshot;
import com.certiflow.domain.entity.Supplier;
import com.certiflow.domain.entity.SupplierContact;
import com.certiflow.domain.enumeration.SupplierStatus;
import com.certiflow.domain.event.DomainEventEnvelope;
import com.certiflow.domain.repository.ComplianceSnapshotRepository;
import com.certiflow.domain.repository.SupplierRepository;
import com.certiflow.shared.exception.ConflictException;
import com.certiflow.shared.exception.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final ComplianceSnapshotRepository complianceSnapshotRepository;
    private final EventPublisher eventPublisher;

    @Inject
    public SupplierService(SupplierRepository supplierRepository,
                           ComplianceSnapshotRepository complianceSnapshotRepository,
                           EventPublisher eventPublisher) {
        this.supplierRepository = supplierRepository;
        this.complianceSnapshotRepository = complianceSnapshotRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Supplier createSupplier(CreateSupplierCommand command) {
        if (supplierRepository.findByDocumentNumber(command.documentNumber()).isPresent()) {
            throw ConflictException.duplicateResource("Supplier", "documentNumber", command.documentNumber());
        }
        if (supplierRepository.findByEmail(command.email()).isPresent()) {
            throw ConflictException.duplicateResource("Supplier", "email", command.email());
        }

        Supplier supplier = new Supplier(
            command.tenantId(),
            command.legalName(),
            command.tradingName(),
            command.documentNumber(),
            command.email(),
            command.createdBy()
        );
        supplier.setPhone(command.phone());
        supplier.setWebsite(command.website());
        supplier.setCategoryId(command.categoryId());
        supplier.setCreatedAt(Instant.now());
        supplier.setUpdatedAt(Instant.now());

        if (command.street() != null) supplier.setStreet(command.street());
        if (command.number() != null) supplier.setNumber(command.number());
        if (command.complement() != null) supplier.setComplement(command.complement());
        if (command.neighborhood() != null) supplier.setNeighborhood(command.neighborhood());
        if (command.city() != null) supplier.setCity(command.city());
        if (command.state() != null) supplier.setState(command.state());
        if (command.zipCode() != null) supplier.setZipCode(command.zipCode());
        if (command.country() != null) supplier.setCountry(command.country());

        supplierRepository.save(supplier);

        eventPublisher.publish(new DomainEventEnvelope(
            "SUPPLIER_CREATED", "com.certiflow", "Supplier", supplier.getId(),
            command.tenantId(), command.createdBy(),
            "{\"supplierId\":\"" + supplier.getId() + "\",\"legalName\":\"" + supplier.getLegalName() + "\"}"
        ));

        return supplier;
    }

    @Transactional
    public Supplier inviteSupplier(String supplierId) {
        Supplier supplier = findById(supplierId);
        supplier.changeStatus(SupplierStatus.ONBOARDING);
        supplier.setUpdatedAt(Instant.now());
        supplierRepository.save(supplier);

        eventPublisher.publish(new DomainEventEnvelope(
            "SUPPLIER_INVITED", "com.certiflow", "Supplier", supplierId,
            supplier.getTenantId(), "system",
            "{\"supplierId\":\"" + supplierId + "\"}"
        ));

        return supplier;
    }

    @Transactional
    public Supplier updateSupplier(String supplierId, UpdateSupplierCommand command) {
        Supplier supplier = findById(supplierId);
        if (command.legalName() != null) supplier.setLegalName(command.legalName());
        if (command.tradingName() != null) supplier.setTradingName(command.tradingName());
        if (command.email() != null) supplier.setEmail(command.email());
        if (command.phone() != null) supplier.setPhone(command.phone());
        if (command.website() != null) supplier.setWebsite(command.website());
        if (command.categoryId() != null) supplier.setCategoryId(command.categoryId());
        if (command.street() != null) supplier.setStreet(command.street());
        if (command.number() != null) supplier.setNumber(command.number());
        if (command.complement() != null) supplier.setComplement(command.complement());
        if (command.neighborhood() != null) supplier.setNeighborhood(command.neighborhood());
        if (command.city() != null) supplier.setCity(command.city());
        if (command.state() != null) supplier.setState(command.state());
        if (command.zipCode() != null) supplier.setZipCode(command.zipCode());
        if (command.country() != null) supplier.setCountry(command.country());
        if (command.contacts() != null) {
            List<SupplierContact> contacts = command.contacts().stream()
                .map(c -> new SupplierContact(c.name(), c.email(), c.phone(), c.position(), c.isPrimary()))
                .toList();
            supplier.setContacts(contacts);
        }
        supplier.setUpdatedAt(Instant.now());
        supplier.setUpdatedBy(command.updatedBy());
        supplierRepository.save(supplier);
        return supplier;
    }

    @Transactional
    public Supplier blockSupplier(String supplierId, String reason) {
        Supplier supplier = findById(supplierId);
        supplier.changeStatus(SupplierStatus.BLOCKED);
        supplier.setBlockedReason(reason);
        supplier.setBlockedAt(Instant.now());
        supplier.setUpdatedAt(Instant.now());
        supplierRepository.save(supplier);

        eventPublisher.publish(new DomainEventEnvelope(
            "SUPPLIER_BLOCKED", "com.certiflow", "Supplier", supplierId,
            supplier.getTenantId(), "system",
            "{\"supplierId\":\"" + supplierId + "\",\"reason\":\"" + reason + "\"}"
        ));

        return supplier;
    }

    @Transactional
    public Supplier unblockSupplier(String supplierId) {
        Supplier supplier = findById(supplierId);
        if (supplier.getStatus() != SupplierStatus.BLOCKED) {
            throw new ConflictException("Supplier is not blocked");
        }
        supplier.changeStatus(SupplierStatus.APPROVED);
        supplier.setBlockedReason(null);
        supplier.setBlockedAt(null);
        supplier.setUpdatedAt(Instant.now());
        supplierRepository.save(supplier);

        eventPublisher.publish(new DomainEventEnvelope(
            "SUPPLIER_UNBLOCKED", "com.certiflow", "Supplier", supplierId,
            supplier.getTenantId(), "system",
            "{\"supplierId\":\"" + supplierId + "\"}"
        ));

        return supplier;
    }

    public Optional<ComplianceSnapshot> getCompliance(String supplierId) {
        return complianceSnapshotRepository.findLatestBySupplierId(supplierId);
    }

    public List<Supplier> listSuppliers(String tenantId) {
        return supplierRepository.findByTenantId(tenantId);
    }

    public List<Supplier> listSuppliersByStatus(String tenantId, SupplierStatus status) {
        return supplierRepository.findByTenantIdAndStatus(tenantId, status);
    }

    public Supplier findById(String supplierId) {
        return supplierRepository.findById(supplierId)
            .orElseThrow(() -> new NotFoundException("Supplier", supplierId));
    }

    public long countByTenantId(String tenantId) {
        return supplierRepository.countByTenantId(tenantId);
    }

    public record CreateSupplierCommand(
        String tenantId, String legalName, String tradingName, String documentNumber,
        String email, String phone, String website, String categoryId, String createdBy,
        String street, String number, String complement, String neighborhood,
        String city, String state, String zipCode, String country
    ) {}

    public record UpdateSupplierCommand(
        String legalName, String tradingName, String email, String phone, String website,
        String categoryId, String updatedBy,
        String street, String number, String complement, String neighborhood,
        String city, String state, String zipCode, String country,
        List<ContactCommand> contacts
    ) {}

    public record ContactCommand(String name, String email, String phone, String position, boolean isPrimary) {}
}
