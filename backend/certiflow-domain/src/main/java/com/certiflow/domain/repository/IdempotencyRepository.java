package com.certiflow.domain.repository;

import com.certiflow.domain.entity.IdempotencyRecord;

import java.util.Optional;

public interface IdempotencyRepository {
    IdempotencyRecord save(IdempotencyRecord record);
    Optional<IdempotencyRecord> findById(String idempotencyKey);
    void complete(String idempotencyKey, String responseHash);
    void fail(String idempotencyKey);
}
