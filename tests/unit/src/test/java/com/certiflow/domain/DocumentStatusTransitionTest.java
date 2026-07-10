package com.certiflow.domain;

import com.certiflow.domain.exception.DocumentStatusTransitionException;
import com.certiflow.domain.model.DocumentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static com.certiflow.domain.model.DocumentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class DocumentStatusTransitionTest {

    @ParameterizedTest
    @MethodSource("validTransitions")
    void shouldAllowValidTransitions(DocumentStatus from, DocumentStatus to) {
        assertDoesNotThrow(() -> from.transitionTo(to));
        assertEquals(to, from.transitionTo(to));
    }

    @ParameterizedTest
    @MethodSource("invalidTransitions")
    void shouldThrowWhenTransitionIsInvalid(DocumentStatus from, DocumentStatus to) {
        assertThrows(DocumentStatusTransitionException.class, () -> from.transitionTo(to));
    }

    @Test
    void shouldPENDINGBeInitialStatus() {
        assertEquals(PENDING, DocumentStatus.initial());
    }

    @Test
    void shouldNonRecyclableStatusesHaveNoUploadAllowed() {
        assertFalse(UPLOADED.canTransitionTo(PENDING));
        assertFalse(APPROVED.canTransitionTo(PENDING));
        assertFalse(REJECTED.canTransitionTo(UPLOADED));
    }

    static Stream<Arguments> validTransitions() {
        return Stream.of(
            Arguments.of(PENDING, UPLOAD_REQUESTED),
            Arguments.of(UPLOAD_REQUESTED, UPLOADED),
            Arguments.of(UPLOADED, UNDER_REVIEW),
            Arguments.of(UNDER_REVIEW, APPROVED),
            Arguments.of(UNDER_REVIEW, REJECTED),
            Arguments.of(REJECTED, UPLOAD_REQUESTED),
            Arguments.of(APPROVED, EXPIRING),
            Arguments.of(APPROVED, EXPIRED),
            Arguments.of(EXPIRING, EXPIRED),
            Arguments.of(EXPIRED, UPLOAD_REQUESTED)
        );
    }

    static Stream<Arguments> invalidTransitions() {
        return Stream.of(
            Arguments.of(PENDING, UPLOADED),
            Arguments.of(PENDING, UNDER_REVIEW),
            Arguments.of(PENDING, APPROVED),
            Arguments.of(PENDING, REJECTED),
            Arguments.of(PENDING, EXPIRING),
            Arguments.of(PENDING, EXPIRED),
            Arguments.of(UPLOAD_REQUESTED, PENDING),
            Arguments.of(UPLOAD_REQUESTED, UNDER_REVIEW),
            Arguments.of(UPLOAD_REQUESTED, APPROVED),
            Arguments.of(UPLOAD_REQUESTED, REJECTED),
            Arguments.of(UPLOADED, PENDING),
            Arguments.of(UPLOADED, APPROVED),
            Arguments.of(UPLOADED, REJECTED),
            Arguments.of(UPLOADED, EXPIRING),
            Arguments.of(UNDER_REVIEW, PENDING),
            Arguments.of(UNDER_REVIEW, UPLOAD_REQUESTED),
            Arguments.of(UNDER_REVIEW, UPLOADED),
            Arguments.of(UNDER_REVIEW, EXPIRING),
            Arguments.of(APPROVED, PENDING),
            Arguments.of(APPROVED, UPLOAD_REQUESTED),
            Arguments.of(APPROVED, UPLOADED),
            Arguments.of(APPROVED, UNDER_REVIEW),
            Arguments.of(APPROVED, REJECTED),
            Arguments.of(REJECTED, PENDING),
            Arguments.of(REJECTED, UPLOADED),
            Arguments.of(REJECTED, UNDER_REVIEW),
            Arguments.of(REJECTED, APPROVED),
            Arguments.of(REJECTED, EXPIRING),
            Arguments.of(REJECTED, EXPIRED),
            Arguments.of(EXPIRING, PENDING),
            Arguments.of(EXPIRING, UPLOAD_REQUESTED),
            Arguments.of(EXPIRING, UPLOADED),
            Arguments.of(EXPIRING, UNDER_REVIEW),
            Arguments.of(EXPIRING, APPROVED),
            Arguments.of(EXPIRING, REJECTED),
            Arguments.of(EXPIRED, PENDING),
            Arguments.of(EXPIRED, UPLOADED),
            Arguments.of(EXPIRED, UNDER_REVIEW),
            Arguments.of(EXPIRED, APPROVED),
            Arguments.of(EXPIRED, REJECTED),
            Arguments.of(EXPIRED, EXPIRING)
        );
    }
}
