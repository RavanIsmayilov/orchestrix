package com.ravan.orchestrix.common.pagination;

import java.util.List;

public record CursorPage<T>(List<T> items, String nextCursor, boolean hasMore) {

    public static <T> CursorPage<T> of(List<T> items, int limit, java.util.function.Function<T, String> cursorFn) {
        boolean hasMore = items.size() > limit;
        List<T> page = hasMore ? items.subList(0, limit) : items;
        String next = hasMore ? cursorFn.apply(page.get(page.size() - 1)) : null;
        return new CursorPage<>(page, next, hasMore);
    }
}
