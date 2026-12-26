package com.contatodo.domain.model;

/**
 * Catalog item that may carry the default flag of its company.
 *
 * @param <T> Concrete item type returned by {@link #clearDefault()}.
 */
public interface Defaultable<T extends Defaultable<T>> {

    /**
     * Gets the item identifier.
     *
     * @return Identifier, or null when the item has not been persisted.
     */
    String getId();

    /**
     * Resolves whether this item is currently the default.
     *
     * @return True when the default flag is set.
     */
    boolean isDefault();

    /**
     * Returns a copy without the default flag.
     *
     * @return Non-default item, or this same instance when it was not default.
     */
    T clearDefault();
}
