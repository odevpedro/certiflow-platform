package com.certiflow.domain.entity;

import java.time.Instant;

public record ReviewDecision(
    Decision decision,
    String reason,
    String decidedBy,
    Instant decidedAt
) {
    public ReviewDecision {
        if (decision == Decision.REJECTED && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("Reason is required when decision is REJECTED");
        }
    }

    public enum Decision {
        APPROVED,
        REJECTED
    }

    public static ReviewDecision approve(String decidedBy, Instant decidedAt) {
        return new ReviewDecision(Decision.APPROVED, null, decidedBy, decidedAt);
    }

    public static ReviewDecision reject(String reason, String decidedBy, Instant decidedAt) {
        return new ReviewDecision(Decision.REJECTED, reason, decidedBy, decidedAt);
    }
}
