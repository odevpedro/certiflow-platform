package com.certiflow.domain.entity;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public record TenantSettings(
    List<String> allowedDomains,
    boolean autoBlockEnabled,
    int autoBlockGracePeriodDays,
    List<Integer> expirationAlertDays,
    String language,
    String timezone
) {
    public TenantSettings {
        allowedDomains = allowedDomains != null ? Collections.unmodifiableList(allowedDomains) : List.of();
        if (expirationAlertDays == null || expirationAlertDays.isEmpty()) {
            expirationAlertDays = List.of(60, 30, 15, 7, 1);
        }
        expirationAlertDays = Collections.unmodifiableList(expirationAlertDays);
        if (language == null || language.isBlank()) {
            language = "pt-BR";
        }
        if (timezone == null || timezone.isBlank()) {
            timezone = "America/Sao_Paulo";
        }
    }

    public static TenantSettings createDefault() {
        return new TenantSettings(
            List.of(),
            false,
            30,
            Arrays.asList(60, 30, 15, 7, 1),
            "pt-BR",
            "America/Sao_Paulo"
        );
    }
}
