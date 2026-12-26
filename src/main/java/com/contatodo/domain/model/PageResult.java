package com.contatodo.domain.model;

import java.util.List;

/**
 * A single page of domain entities together with the total number of
 * matching elements across every page.
 *
 * @param <T> Entity type.
 */
public record PageResult<T>(List<T> items, long totalElements, int page, int size) {

    /**
     * Computes the number of pages needed to hold every matching element.
     *
     * @return Total page count, or zero when the page size is not positive.
     */
    public int totalPages() {
        if (size <= 0) {
            return 0;
        }
        return (int) Math.ceil((double) totalElements / size);
    }
}
