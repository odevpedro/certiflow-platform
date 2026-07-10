package com.certiflow.domain.entity;

public record Feature(
    String code,
    String name,
    String description,
    boolean isEnabled
) {
}
