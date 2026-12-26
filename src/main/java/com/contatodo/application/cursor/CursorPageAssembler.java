package com.contatodo.application.cursor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Turns the window fetched by a keyset query into a cursor page.
 *
 * <p>The window is requested with one extra item so the assembler can tell
 * whether there is another page in the navigation direction. When moving
 * backwards the repository returns the nearest items in reverse order, so the
 * assembler reverses them again to keep the display order stable.</p>
 */
public final class CursorPageAssembler {

    private CursorPageAssembler() {
    }

    /**
     * Builds a cursor page from the fetched window.
     *
     * @param fetched Items returned by the repository, at most {@code size + 1}.
     * @param size Page size requested by the caller.
     * @param forward True when the window moves forward, false when it moves back.
     * @param hasBoundary Whether the request carried a cursor, so there is at
     *                    least one item on the opposite side.
     * @param cursorOf Builds the opaque cursor of an item.
     * @param <T> Item type.
     * @return Assembled content and navigation metadata.
     */
    public static <T> Assembly<T> assemble(
            List<T> fetched,
            int size,
            boolean forward,
            boolean hasBoundary,
            Function<T, String> cursorOf
    ) {
        boolean hasExtra = fetched.size() > size;
        List<T> content = new ArrayList<>(fetched.subList(0, Math.min(size, fetched.size())));

        boolean hasNext;
        boolean hasPrevious;
        if (forward) {
            hasNext = hasExtra;
            hasPrevious = hasBoundary;
        } else {
            Collections.reverse(content);
            hasNext = hasBoundary;
            hasPrevious = hasExtra;
        }

        String nextCursor = hasNext && !content.isEmpty()
                ? cursorOf.apply(content.get(content.size() - 1))
                : null;
        String previousCursor = hasPrevious && !content.isEmpty()
                ? cursorOf.apply(content.get(0))
                : null;

        return new Assembly<>(content, hasNext, hasPrevious, nextCursor, previousCursor);
    }

    /**
     * Content of a cursor page plus its navigation metadata.
     *
     * @param content Items of the page in display order.
     * @param hasNext Whether there is a page in the forward direction.
     * @param hasPrevious Whether there is a page in the backward direction.
     * @param nextCursor Cursor of the forward page, or null.
     * @param previousCursor Cursor of the backward page, or null.
     * @param <T> Item type.
     */
    public record Assembly<T>(
            List<T> content,
            boolean hasNext,
            boolean hasPrevious,
            String nextCursor,
            String previousCursor
    ) {
    }
}
