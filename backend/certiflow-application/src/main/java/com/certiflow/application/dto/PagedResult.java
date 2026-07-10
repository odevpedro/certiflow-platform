package com.certiflow.application.dto;

import java.util.Collections;
import java.util.List;

public record PagedResult<T>(
    List<T> items,
    String nextCursor,
    long total,
    int pageSize
) {
    public PagedResult {
        items = items != null ? Collections.unmodifiableList(items) : Collections.emptyList();
    }

    public PagedResult(List<T> items) {
        this(items, null, items != null ? items.size() : 0, items != null ? items.size() : 0);
    }

    public PagedResult(List<T> items, long total) {
        this(items, null, total, items != null ? items.size() : 0);
    }

    public PagedResult(List<T> items, String nextCursor, long total) {
        this(items, nextCursor, total, items != null ? items.size() : 0);
    }

    public boolean hasMore() {
        return nextCursor != null && !nextCursor.isBlank();
    }
}
