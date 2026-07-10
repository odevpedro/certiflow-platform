package com.certiflow.application.service;

import com.certiflow.application.port.EventPublisher;
import com.certiflow.domain.entity.User;
import com.certiflow.domain.entity.UserInvitation;
import com.certiflow.domain.enumeration.RoleType;
import com.certiflow.domain.enumeration.UserStatus;
import com.certiflow.domain.event.DomainEventEnvelope;
import com.certiflow.domain.repository.UserRepository;
import com.certiflow.shared.exception.ConflictException;
import com.certiflow.shared.exception.ForbiddenException;
import com.certiflow.shared.exception.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@ApplicationScoped
public class UserService {

    private final UserRepository userRepository;
    private final EventPublisher eventPublisher;

    @Inject
    public UserService(UserRepository userRepository, EventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public User inviteUser(InviteUserCommand command) {
        if (userRepository.findByEmailAndTenantId(command.email(), command.tenantId()).isPresent()) {
            throw ConflictException.duplicateResource("User", "email", command.email());
        }

        User user = new User(
            command.tenantId(),
            command.email(),
            hashPassword(generateTemporaryPassword()),
            command.displayName(),
            command.invitedBy()
        );
        if (command.roles() != null) {
            command.roles().forEach(user::addRole);
        }
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);

        eventPublisher.publish(new DomainEventEnvelope(
            "USER_INVITED", "com.certiflow", "User", user.getId(),
            command.tenantId(), command.invitedBy(),
            "{\"userId\":\"" + user.getId() + "\",\"email\":\"" + user.getEmail() + "\"}"
        ));

        return user;
    }

    @Transactional
    public User activateUser(String userId, String password) {
        User user = findById(userId);
        if (user.getStatus() != UserStatus.INVITED) {
            throw new ConflictException("User is not in INVITED status");
        }
        user.setPasswordHash(hashPassword(password));
        user.setStatus(UserStatus.ACTIVE);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        return user;
    }

    public List<User> listUsers(String tenantId) {
        return userRepository.findByTenantId(tenantId);
    }

    @Transactional
    public User updateRoles(String userId, List<RoleType> newRoles, String updatedBy) {
        User user = findById(userId);
        user.setRoles(newRoles);
        user.setUpdatedAt(Instant.now());
        user.setUpdatedBy(updatedBy);
        userRepository.save(user);

        eventPublisher.publish(new DomainEventEnvelope(
            "USER_ROLES_UPDATED", "com.certiflow", "User", user.getId(),
            user.getTenantId(), updatedBy,
            "{\"userId\":\"" + user.getId() + "\",\"roles\":" + newRoles + "}"
        ));

        return user;
    }

    @Transactional
    public User changeStatus(String userId, UserStatus newStatus, String updatedBy) {
        User user = findById(userId);
        UserStatus current = user.getStatus();
        if (current == newStatus) return user;

        if (current == UserStatus.INVITED && newStatus != UserStatus.ACTIVE) {
            throw ForbiddenException.missingPermission("Cannot transition from INVITED to " + newStatus);
        }
        if (current == UserStatus.ACTIVE && newStatus == UserStatus.INVITED) {
            throw ForbiddenException.missingPermission("Cannot transition from ACTIVE to INVITED");
        }

        user.setStatus(newStatus);
        user.setUpdatedAt(Instant.now());
        user.setUpdatedBy(updatedBy);
        userRepository.save(user);
        return user;
    }

    public User findById(String userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("User", userId));
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new NotFoundException("User with email", email));
    }

    public User findByEmailAndTenantId(String email, String tenantId) {
        return userRepository.findByEmailAndTenantId(email, tenantId)
            .orElseThrow(() -> new NotFoundException("User with email " + email + " in tenant " + tenantId));
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    private String generateTemporaryPassword() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public boolean verifyPassword(String rawPassword, String storedHash) {
        String computedHash = hashPassword(rawPassword);
        return MessageDigest.isEqual(computedHash.getBytes(), storedHash.getBytes());
    }

    public record InviteUserCommand(
        String tenantId,
        String email,
        String displayName,
        String invitedBy,
        List<RoleType> roles
    ) {}
}
