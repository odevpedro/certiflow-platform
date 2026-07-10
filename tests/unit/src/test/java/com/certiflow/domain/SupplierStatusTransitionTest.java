package com.certiflow.domain;

import com.certiflow.domain.exception.SupplierStatusTransitionException;
import com.certiflow.domain.model.SupplierStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static com.certiflow.domain.model.SupplierStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class SupplierStatusTransitionTest {

    @ParameterizedTest
    @MethodSource("validTransitions")
    void shouldAllowValidTransitions(SupplierStatus from, SupplierStatus to) {
        assertDoesNotThrow(() -> from.transitionTo(to));
        assertEquals(to, from.transitionTo(to));
    }

    @ParameterizedTest
    @MethodSource("invalidTransitions")
    void shouldThrowWhenTransitionIsInvalid(SupplierStatus from, SupplierStatus to) {
        assertThrows(SupplierStatusTransitionException.class, () -> from.transitionTo(to));
    }

    @Test
    void shouldHaveNoOutgoingTransitionsFromRejected() {
        for (SupplierStatus target : SupplierStatus.values()) {
            if (target != REJECTED) {
                assertThrows(SupplierStatusTransitionException.class, () -> REJECTED.transitionTo(target));
            }
        }
    }

    @Test
    void shouldSelfTransitionBeInvalidForAll() {
        for (SupplierStatus status : SupplierStatus.values()) {
            assertThrows(SupplierStatusTransitionException.class, () -> status.transitionTo(status));
        }
    }

    @Test
    void shouldTransitionFromBlockedOnlyToInvited() {
        assertDoesNotThrow(() -> BLOCKED.transitionTo(INVITED));
        for (SupplierStatus target : SupplierStatus.values()) {
            if (target != INVITED) {
                assertThrows(SupplierStatusTransitionException.class, () -> BLOCKED.transitionTo(target));
            }
        }
    }

    static Stream<Arguments> validTransitions() {
        return Stream.of(
            Arguments.of(INVITED, ONBOARDING),
            Arguments.of(ONBOARDING, DOCUMENTS_PENDING),
            Arguments.of(DOCUMENTS_PENDING, DOCUMENTS_SUBMITTED),
            Arguments.of(DOCUMENTS_SUBMITTED, UNDER_REVIEW),
            Arguments.of(UNDER_REVIEW, APPROVED),
            Arguments.of(UNDER_REVIEW, REJECTED),
            Arguments.of(APPROVED, ACTIVE),
            Arguments.of(ACTIVE, UNDER_REVIEW),
            Arguments.of(ACTIVE, BLOCKED),
            Arguments.of(ACTIVE, EXPIRED),
            Arguments.of(EXPIRED, ACTIVE),
            Arguments.of(EXPIRED, INVITED),
            Arguments.of(BLOCKED, INVITED)
        );
    }

    static Stream<Arguments> invalidTransitions() {
        return Stream.of(
            Arguments.of(INVITED, ACTIVE),
            Arguments.of(INVITED, REJECTED),
            Arguments.of(INVITED, APPROVED),
            Arguments.of(INVITED, BLOCKED),
            Arguments.of(INVITED, EXPIRED),
            Arguments.of(ONBOARDING, INVITED),
            Arguments.of(ONBOARDING, APPROVED),
            Arguments.of(ONBOARDING, ACTIVE),
            Arguments.of(DOCUMENTS_PENDING, ONBOARDING),
            Arguments.of(DOCUMENTS_PENDING, APPROVED),
            Arguments.of(DOCUMENTS_SUBMITTED, ACTIVE),
            Arguments.of(DOCUMENTS_SUBMITTED, APPROVED),
            Arguments.of(UNDER_REVIEW, INVITED),
            Arguments.of(UNDER_REVIEW, ACTIVE),
            Arguments.of(UNDER_REVIEW, DOCUMENTS_PENDING),
            Arguments.of(APPROVED, ONBOARDING),
            Arguments.of(APPROVED, UNDER_REVIEW),
            Arguments.of(APPROVED, REJECTED),
            Arguments.of(ACTIVE, ONBOARDING),
            Arguments.of(ACTIVE, REJECTED),
            Arguments.of(ACTIVE, APPROVED),
            Arguments.of(BLOCKED, ACTIVE),
            Arguments.of(BLOCKED, ONBOARDING),
            Arguments.of(BLOCKED, APPROVED),
            Arguments.of(BLOCKED, REJECTED),
            Arguments.of(BLOCKED, EXPIRED),
            Arguments.of(REJECTED, INVITED),
            Arguments.of(REJECTED, ONBOARDING),
            Arguments.of(REJECTED, ACTIVE),
            Arguments.of(REJECTED, APPROVED),
            Arguments.of(REJECTED, BLOCKED),
            Arguments.of(REJECTED, EXPIRED),
            Arguments.of(EXPIRED, ONBOARDING),
            Arguments.of(EXPIRED, APPROVED),
            Arguments.of(EXPIRED, UNDER_REVIEW),
            Arguments.of(EXPIRED, REJECTED),
            Arguments.of(EXPIRED, BLOCKED)
        );
    }
}
