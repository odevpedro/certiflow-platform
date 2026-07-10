package com.certiflow.domain;

import com.certiflow.domain.exception.ReviewTaskStatusTransitionException;
import com.certiflow.domain.model.ReviewTaskStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static com.certiflow.domain.model.ReviewTaskStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class ReviewTaskStatusTransitionTest {

    @ParameterizedTest
    @MethodSource("validTransitions")
    void shouldAllowValidTransitions(ReviewTaskStatus from, ReviewTaskStatus to) {
        assertDoesNotThrow(() -> from.transitionTo(to));
        assertEquals(to, from.transitionTo(to));
    }

    @ParameterizedTest
    @MethodSource("invalidTransitions")
    void shouldThrowWhenTransitionIsInvalid(ReviewTaskStatus from, ReviewTaskStatus to) {
        assertThrows(ReviewTaskStatusTransitionException.class, () -> from.transitionTo(to));
    }

    @ParameterizedTest
    @MethodSource("allStatusPairs")
    void shouldOnlyAllowDefinedTransitions(ReviewTaskStatus from, ReviewTaskStatus to) {
        boolean isValid = isValidTransition(from, to);
        if (isValid) {
            assertDoesNotThrow(() -> from.transitionTo(to));
        } else {
            assertThrows(ReviewTaskStatusTransitionException.class, () -> from.transitionTo(to));
        }
    }

    private boolean isValidTransition(ReviewTaskStatus from, ReviewTaskStatus to) {
        return switch (from) {
            case PENDING_REVIEW -> to == IN_REVIEW || to == CANCELLED;
            case IN_REVIEW -> to == APPROVED || to == REJECTED || to == CHANGES_REQUESTED;
            case CHANGES_REQUESTED -> to == IN_REVIEW || to == CANCELLED;
            case APPROVED, REJECTED, CANCELLED -> false;
        };
    }

    static Stream<Arguments> validTransitions() {
        return Stream.of(
            Arguments.of(PENDING_REVIEW, IN_REVIEW),
            Arguments.of(PENDING_REVIEW, CANCELLED),
            Arguments.of(IN_REVIEW, APPROVED),
            Arguments.of(IN_REVIEW, REJECTED),
            Arguments.of(IN_REVIEW, CHANGES_REQUESTED),
            Arguments.of(CHANGES_REQUESTED, IN_REVIEW),
            Arguments.of(CHANGES_REQUESTED, CANCELLED)
        );
    }

    static Stream<Arguments> invalidTransitions() {
        return Stream.of(
            Arguments.of(PENDING_REVIEW, APPROVED),
            Arguments.of(PENDING_REVIEW, REJECTED),
            Arguments.of(PENDING_REVIEW, CHANGES_REQUESTED),
            Arguments.of(IN_REVIEW, PENDING_REVIEW),
            Arguments.of(IN_REVIEW, CANCELLED),
            Arguments.of(APPROVED, PENDING_REVIEW),
            Arguments.of(APPROVED, IN_REVIEW),
            Arguments.of(APPROVED, REJECTED),
            Arguments.of(APPROVED, CHANGES_REQUESTED),
            Arguments.of(APPROVED, CANCELLED),
            Arguments.of(REJECTED, PENDING_REVIEW),
            Arguments.of(REJECTED, IN_REVIEW),
            Arguments.of(REJECTED, APPROVED),
            Arguments.of(REJECTED, CHANGES_REQUESTED),
            Arguments.of(REJECTED, CANCELLED),
            Arguments.of(CANCELLED, PENDING_REVIEW),
            Arguments.of(CANCELLED, IN_REVIEW),
            Arguments.of(CANCELLED, APPROVED),
            Arguments.of(CANCELLED, REJECTED),
            Arguments.of(CANCELLED, CHANGES_REQUESTED)
        );
    }

    static Stream<Arguments> allStatusPairs() {
        Stream.Builder<Arguments> builder = Stream.builder();
        for (ReviewTaskStatus from : ReviewTaskStatus.values()) {
            for (ReviewTaskStatus to : ReviewTaskStatus.values()) {
                if (from != to) {
                    builder.add(Arguments.of(from, to));
                }
            }
        }
        return builder.build();
    }
}
