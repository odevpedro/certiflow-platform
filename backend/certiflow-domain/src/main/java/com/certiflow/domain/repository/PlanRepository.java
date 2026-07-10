package com.certiflow.domain.repository;

import com.certiflow.domain.entity.Plan;

import java.util.List;
import java.util.Optional;

public interface PlanRepository {
    List<Plan> findAll();
    Optional<Plan> findByCode(Plan.Code code);
    Optional<Plan> findById(String id);
}
