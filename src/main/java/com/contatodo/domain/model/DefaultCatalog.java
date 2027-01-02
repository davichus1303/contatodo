package com.contatodo.domain.model;

import java.util.List;
import java.util.Objects;

/**
 * Domain collection enforcing the single-default invariant of a company catalog.
 *
 * <p>Given a catalog and a target item, the collection decides which other
 * items must lose their default flag. Persistence remains an application
 * concern: this class only resolves the transitions required by the rule.</p>
 *
 * @param <T> Type of item held by the catalog.
 */
public final class DefaultCatalog<T extends Defaultable<T>> {

    private final List<T> items;

    private DefaultCatalog(List<T> items) {
        this.items = List.copyOf(items);
    }

    /**
     * Creates a catalog from the items of one company.
     *
     * @param items Items belonging to the same company.
     * @param <T> Type of item held by the catalog.
     * @return Domain catalog.
     */
    public static <T extends Defaultable<T>> DefaultCatalog<T> of(List<T> items) {
        return new DefaultCatalog<>(items);
    }

    /**
     * Resolves the items whose default flag must be cleared so the target is
     * the only default of the catalog.
     *
     * <p>An unpersisted item (null identifier) is never treated as the target,
     * preserving the rule that only already saved siblings are compared by
     * identifier. When the target is not default, nothing must be cleared.</p>
     *
     * @param target Item that should become the only default.
     * @return New non-default instances for the other previous defaults.
     */
    public List<T> defaultsToClearFor(T target) {
        if (target == null || !target.isDefault()) {
            return List.of();
        }
        return items.stream()
                .filter(item -> !isTarget(item, target.getId()))
                .filter(Defaultable::isDefault)
                .map(Defaultable::clearDefault)
                .toList();
    }

    private boolean isTarget(T item, String targetId) {
        return item.getId() != null && Objects.equals(item.getId(), targetId);
    }
}
